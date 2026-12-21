"""Keyboard and reflow checks for the isolated replay panel, using the lab stylesheet."""
from pathlib import Path
from shutil import which

from playwright.sync_api import sync_playwright

HERE = Path(__file__).resolve().parent


def exercise(page, case, language):
    page.get_by_role('combobox').select_option(case)
    buttons = page.get_by_role('button')
    status = page.get_by_role('status')
    for index, expected in [(0, '1/'), (2, '2/'), (1, '1/')]:
        buttons.nth(index).press('Enter')
        assert status.inner_text().startswith(expected)
    buttons.nth(3).press('Enter')
    run = 2 if case in ('interrupted', 'stale') else 1
    check = 'Stored once, run ' if language == 'en' else 'एक बार दर्ज, मापन '
    assert check + str(run) in status.inner_text()
    page.locator('summary').press('Enter')
    assert page.locator('li').first.is_visible()
    if case in ('lostResult', 'lostAck', 'stale'):
        lost = 'Dropped' if language == 'en' else 'खो गया'
        assert lost in page.locator('ol').inner_text()
    assert page.evaluate('document.documentElement.scrollWidth <= innerWidth')
    page.locator('summary').press('Enter')


def main():
    css = (HERE.parents[1] / 'tools/lab/lab.css').read_text(encoding='utf8')
    script = (HERE / 'replay.js').read_text(encoding='utf8')
    errors = []
    count = 0
    with sync_playwright() as p:
        browser = p.chromium.launch(executable_path=which('google-chrome') or which('chromium'))
        page = browser.new_page()
        page.context.set_offline(True)
        page.on('pageerror', lambda error: errors.append(str(error)))
        for width, scale in ((320, 100), (320, 200), (1024, 100)):
            page.set_viewport_size({'width': width, 'height': 900})
            for language in ('en', 'hi'):
                hindi = str(language == 'hi').lower()
                page.set_content(f'''<!doctype html><html lang="{language}">
                  <head><meta charset="UTF-8"><style>{css}html{{font-size:{scale}%}}</style></head>
                  <body><main class="wrap"><div class="card" id="case"></div></main>
                  <script>{script}
                  mountDuo(document.getElementById("case"), {hindi})</script></body></html>''')
                for case in ('normal', 'lostResult', 'lostAck', 'interrupted', 'stale'):
                    exercise(page, case, language)
                    count += 1
        assert not errors, errors
        print(count, 'offline replay checks passed')
        browser.close()


if __name__ == '__main__':
    main()
