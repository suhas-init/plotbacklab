"""Offline checks against the assembled companion. No microphone or student data."""
from pathlib import Path
import shutil

from playwright.sync_api import sync_playwright

LAB = Path(__file__).resolve().parents[2] / 'docs/media/evidence-lab.html'


def check(browser):
    errors = []
    page = browser.new_page(offline=True, viewport={'width': 320, 'height': 700},
                            reduced_motion='reduce')
    page.on('pageerror', lambda error: errors.append(str(error)))
    url='https://plotback.invalid/'
    page.route(url, lambda route: route.fulfill(content_type='text/html;charset=utf-8', body=LAB.read_bytes()))
    page.on('request', lambda req: errors.append(req.url) if req.url != url else None)
    page.set_default_timeout(4000)
    page.clock.install()
    page.goto(url)
    page.clock.pause_at(page.evaluate('new Date(Date.now()+2000).toISOString()'))
    page.add_style_tag(content='*{scroll-behavior:auto!important}')
    page.on('dialog', lambda dialog: dialog.dismiss())
    key = page.keyboard.press

    def click(css):
        page.locator(css).press('Enter')

    def command(text):
        page.fill('#typedCommand', text)
        key('Enter')

    def fits():
        assert page.evaluate('document.documentElement.scrollWidth <= innerWidth')

    def settings():
        click('#accessPanel > summary')
        click('#accessPanel details:has(#asize) > summary')

    def advance_to(css):
        for _ in range(50):
            if page.locator(css + '.aCurrent').count():
                return
            page.clock.run_for(1000)
        raise AssertionError(f'Cannot scan to {css}')

    def confirm():
        key('Space')
        assert page.locator('.aPending').count() == 1
        key('Space')  # Suppressed rapid duplicate.
        assert page.locator('.aPending').count() == 1
        page.clock.run_for(500)
        key('Space')

    settings()
    page.select_option('#asize', '200')
    page.select_option('#atheme', 'night')
    page.select_option('#aspeechRate', '1.25')
    page.check('#avibrate')
    page.check('#areduced')
    page.check('#asilent')
    click('#aSpeak')
    assert 'Silent' in page.inner_text('#accessStatus')
    assert page.evaluate('accessPrefs().speechRate === 1.25 && accessPrefs().silent')
    assert page.evaluate('document.body.classList.contains("night")')
    fits()
    page.select_option('#atheme', 'contrast')
    page.click('#aRemember')
    page.reload()
    assert page.evaluate('accessPrefs().theme === "contrast" && accessPrefs().size === 200')
    settings()
    fits()
    click('#aReset')
    assert page.evaluate('accessPrefs().size === 100 && localStorage.getItem("plotback.access.v1") === null')
    command('do not submit')
    assert 'Nothing changed' in page.inner_text('#accessStatus')
    command('where am I?')
    assert page.inner_text('#accessStatus') == page.inner_text('main h1')
    command('What can I do?')
    assert page.evaluate('document.querySelector("#aHelp").open')
    click('#aHelp > summary')
    click('#aSwitch > summary')
    page.select_option('#ainterval', '1000')
    page.check('#aDwell')
    page.hover('#begin')
    page.clock.run_for(1200)
    assert page.locator('#begin:focus').count() == 1
    key('Escape')
    assert not page.is_checked('#aDwell')

    click('#aStart')
    assert page.locator('.aCurrent').count() == 1
    key('Space')
    assert page.locator('.aPending').count() == 1
    key('Escape')
    assert not page.locator('.aCurrent').count()
    click('#aStart')
    click('#aSkip')
    click('#aPause')
    assert page.locator('#aStart:focus').count() == 1
    click('#aStart')
    advance_to('#begin')
    confirm()
    assert page.locator('#begin').count() == 0
    assert page.locator('main h1').is_visible()
    # Select a scientific decision, compose text by keyboard, then confirm
    # the review with the switch. A text field must pause scanning.
    for css in ['input[value=keep]', '#proceed', 'input[value=repeat]', '#reason',
                '#proceed', '#viva', '#proceed', '#confirmSave', '#proceed']:
        advance_to(css)
        confirm()
        if css in ('#reason', '#viva'):
            assert page.locator(css+':focus').count() == 1
            page.keyboard.insert_text('Repeat with an independent count.')
            click('#aStart')
    assert page.evaluate("page==='done' && records.length===1")
    page.clock.run_for(1200)
    key('Tab')
    assert not page.locator('.aCurrent').count()
    command('Stop')
    click('#home')
    click('#lang')
    assert page.locator('html').get_attribute('lang') == 'hi'
    assert 'आदेश' in page.inner_text('#accessPanel > summary')
    if not page.evaluate('document.querySelector("#accessPanel").open'):
        click('#accessPanel > summary')
    command('मैं कहाँ हूँ?')
    assert page.inner_text('#accessStatus') == page.inner_text('main h1')
    command('submit mat karo')
    assert 'नहीं बदला' in page.inner_text('#accessStatus')
    fits()
    click('main [data-go="device"]')
    click('#aBenchmark')
    page.clock.run_for(1200)
    assert page.locator('#aScores tbody tr').count() == 6
    assert 'उपलब्ध नहीं' not in page.inner_text('#aScores')
    fits()
    page.add_init_script('''Object.defineProperty(window,'localStorage',{get(){throw Error('blocked')}})
        window.speechSynthesis = undefined
        window.AudioContext = undefined''')
    page.reload()
    settings()
    page.click('#aRemember')
    assert not page.is_checked('#aRemember')
    assert 'Storage unavailable' in page.inner_text('#accessStatus')
    command('start investigation')
    assert page.locator('#begin').count() == 0
    assert not errors, errors
    page.close()


if __name__ == '__main__':
    with sync_playwright() as pw:
        chrome = shutil.which('google-chrome') or shutil.which('chromium')
        instance = pw.chromium.launch(executable_path=chrome)
        check(instance)
        instance.close()
    print('Offline controls passed. Checked typed commands, switch confirmation and cancellation, '
          'dwell, settings, fallback and six timing rows. No physical-device or human test.')
