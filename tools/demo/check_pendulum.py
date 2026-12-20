"""Exercise the self-contained browser challenge. Requires Playwright and Chromium."""
from array import array
from itertools import product
from pathlib import Path
import shutil
import wave

from playwright.sync_api import sync_playwright

MEDIA = Path(__file__).resolve().parents[2] / "docs" / "media"


def verify(page):
    errors = []
    page.on("request", lambda request: errors.append(request.url))
    page.on("pageerror", lambda error: errors.append(str(error)))
    page.set_default_timeout(5000)
    page.set_content((MEDIA / "pendulum.html").read_text(encoding="utf-8"))
    page.locator("#play").press("Enter")
    page.wait_for_selector(".point.active")
    samples = page.evaluate("Array.from(source.buffer.getChannelData(0), x => x * 32768)")
    with wave.open(str(MEDIA / "trial-a.wav")) as audio:
        expected = array("h", audio.readframes(audio.getnframes()))
        assert audio.getframerate() == 24000 and len(samples) == len(expected) == 72000
        assert max(abs(x - y) for x, y in zip(samples, expected)) <= 1
    page.locator("#play").press("Space")
    assert not page.locator(".active").count()
    page.locator(".point").last.press("Enter")
    page.wait_for_selector(".point.active:last-child")
    page.locator("#play").press("Enter")

    def fits():
        assert page.evaluate("document.documentElement.scrollWidth <= innerWidth")

    options = page.locator(".actions button")
    for width, lang in [(1280, "en"), (320, "hi")]:
        page.set_viewport_size({"width": width, "height": 740})
        if lang == "hi":
            page.locator("#language").click()
        assert page.locator("html").get_attribute("lang") == lang
        labels = options.all_text_contents()
        assert len(set(labels)) == 3
        fits()
        for start, revised, control in product(range(3), repeat=3):
            options.nth(start).press("Enter")
            assert page.locator("#question:focus").count()
            note = "<b>10?</b> · दोलन"
            page.locator("#why").fill(note)
            options.nth(revised).press("Enter")
            options.nth(control).press("Enter")
            assert page.locator("dd").all_text_contents() == [
                labels[start], labels[revised], note, labels[control]
            ]
            assert not page.locator("dd b").count()
            fits()
            page.locator("#again").press("Enter")
        options.first.press("Enter")
        assert page.locator("#why").input_value() == ""
        page.locator("#why").fill("10?")
        page.locator("#language").click()
        assert page.locator("#why").input_value() == "10?"
        page.locator("#language").click()
        page.locator("#back").press("Enter")
        fits()
    page.evaluate("context = null; window.AudioContext = undefined")
    page.locator("#play").press("Enter")
    assert "ध्वनि उपलब्ध नहीं है" in page.locator("#status").inner_text()
    options.first.press("Enter")
    assert page.locator("#why").is_visible()
    assert not errors, errors


if __name__ == "__main__":
    with sync_playwright() as playwright:
        chrome = shutil.which("google-chrome") or shutil.which("chromium")
        browser = playwright.chromium.launch(executable_path=chrome)
        verify(browser.new_page(offline=True))
        browser.close()
    print("Passed 54 decision paths, keyboard, restart, language, layout and audio checks.")
