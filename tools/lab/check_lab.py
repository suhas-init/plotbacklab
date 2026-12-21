"""Run offline browser acceptance. --capture refreshes the documented gallery."""
import json
from pathlib import Path
import shutil
import sys

from playwright.sync_api import sync_playwright

ROOT = Path(__file__).resolve().parents[2]
MEDIA = ROOT / 'docs/media'
HTML = (MEDIA / 'evidence-lab.html').read_bytes()
URL = 'https://plotback.invalid/'
CASES = dict(failed='repeat', confirmed='keep', missing='clarify', conflicting='clarify',
             light='correct', shade='repeat', circuit='correct', switch='keep', meter='clarify',
             density='correct', lever='correct', wave='correct', spring='correct',
             resonance='correct', parallel='correct', cooling='correct')


def check(browser):
    errors = []
    page = browser.new_page(offline=True, reduced_motion='reduce')
    page.set_default_timeout(3200)
    page.route(URL, lambda r: r.fulfill(content_type='text/html;charset=utf-8', body=HTML))
    page.on('request', lambda r: errors.append(r.url) if r.url != URL else None)
    page.on('pageerror', lambda e: errors.append(str(e)))
    page.goto(URL)
    loc, js = page.locator, page.evaluate

    def size(w, h=850):
        page.set_viewport_size(dict(width=w, height=h))

    def fits():
        assert not errors, errors
        assert js('document.documentElement.scrollWidth <= innerWidth'), (js('page'), js('innerWidth'),
            js('[...document.querySelectorAll("body *")].filter(e=>e.getBoundingClientRect().right>innerWidth+1).slice(0,3).map(e=>e.outerHTML.slice(0,120))'))

    def snap(name):
        fits()
        if '--capture' in sys.argv:
            (MEDIA / 'lab').mkdir(exist_ok=True)
            page.screenshot(path=MEDIA / 'lab' / (name+'.png'))

    def press(css, key='Enter'):
        loc(css).first.press(key)
        assert not errors, errors

    def to(panel):
        press('#home')
        press('main [data-go="'+panel+'"]')
        fits()

    def vote(choice):
        press('input[name=vote][value="'+choice+'"]', 'Space')

    def finish():
        loc('#viva').fill('Compare with a second clock.')
        press('#proceed')
        press('#confirmSave', 'Space')
        press('#proceed')
        assert js('!draft && page==="done"')

    size(1100)
    snap('home')
    for lang in ['en','hi']:
        if lang=='hi':
            press('#lang')
        size(360 if lang=='hi' else 940, 940)
        for i,(case,action) in enumerate(CASES.items()):
            if not i:
                press('#begin')
                snap('investigation-'+lang)
            else:
                to('library')
                press('main [data-lesson="'+case+'"]')
            fits()
            assert js('draft.id') == case
            if not i:
                press('#plot summary')
                js("graphMove('next');graphMove('next');graphMove('stop')")
                assert js('draft.picked') == 2
                press('#plot summary')
            loc('#prediction').fill('माप · <img src=x onerror=alert(1)>')
            vote('keep')
            press('#proceed')
            if case=='conflicting' and lang=='en':
                snap('disagreement')
            vote(action)
            loc('#reason').fill('Inspect the instrument log. · रिकॉर्ड जाँचें।')
            press('#proceed')
            fits()
            assert js('draft.stage') == 2
            finish()
            assert js('records.length') == 1+i+(16 if lang=='hi' else 0)
            r=js('records[0]')
            assert r['original'] == js('lesson(draftId).original'.replace('draftId',json.dumps(case)))
            if action in ('clarify','repeat'):
                assert r['revised'][-1] is None
            if action=='keep':
                assert r['original']==r['revised']
            if action=='correct':
                assert r['original'][-1]!=r['revised'][-1]
            fits()
            if not i and lang=='en':
                press('main [data-go=teacher]')
                snap('replay')
                assert loc('main img').count()==0
                approve=page.get_by_label('I checked this copy',exact=False)
                approve.check()
                with page.expect_download() as dl:
                    page.get_by_text('Export selected content').click()
                passport=dl.value.path()
                payload=json.loads(passport.read_bytes())['payload']
                assert 'reason' not in payload and payload['original']==[1.42,1.45,1.91]
                file=loc('main input[type=file]').first
                file.set_input_files(passport)
                page.get_by_text('Imported copy',exact=True).wait_for()
                file.set_input_files(dict(name='bad.json',mimeType='application/json',buffer=b'{}'))
                page.get_by_text('Cannot open file',exact=False).first.wait_for()
        press('#home')
    press('#lang')
    size(1000)
    to('twin')
    for i in range(9):
        loc('#variant').select_option(str(i))
        assert 'Δ' in loc('#difference').inner_text()
    loc('#variant').select_option('2')
    snap('model')
    for b in ('sync','pause','resetModel'):
        press('#'+b)
    to('fit')
    for i in range(4):
        loc('#relation').select_option(str(i))
        assert 'R²' in loc('#math').inner_text()
        press('#residual')
        press('#both')
    loc('#runs').fill('1,2\n1,3\n1,4')
    press('#calculate')
    assert not loc('#omit').count()
    press('#restoreRuns')
    to('measure')
    snap('measure')
    js('document.querySelectorAll("main details").forEach(e=>e.open=true)')
    loc('#inst-duration').fill('19.1')
    loc('#inst-cycles').fill('10')
    press('#inst-add')
    press('#inst-manual')
    assert abs(js('draft.custom.original[0]')-1.91)<1e-9
    page.on('dialog',lambda d:d.accept())
    press('#home')
    press('#discard')
    to('builder')
    page.get_by_text('Try investigation',exact=True).click()
    assert js('draft.custom.expected')=='correct'
    press('#home')
    press('#discard')
    to('exam')
    press('main input[type=checkbox]','Space')
    press('main form button')
    assert js('draft.exam') and 'Rule-based' not in loc('main').inner_text()
    vote('keep')
    press('#proceed')
    vote('repeat')
    loc('#calculation').fill('19.1 / N, N unknown')
    loc('#reason').fill('Count failed')
    press('#proceed')
    assert not loc('#hint').count()
    finish()
    to('help')
    loc('#query').fill('unknown')
    press('#query')
    assert 'cannot resolve' in loc('#answer').inner_text()
    press('main details summary')
    loc('#cycles').fill('20')
    loc('#periodAnswer').fill('1.91')
    press('#periodAnswer')
    assert 'numerator' in loc('#attempts').inner_text()
    loc('#formula').select_option('t / N')
    loc('#cycles').fill('10')
    press('#periodAnswer')
    assert 'Correct' in loc('#attempts').inner_text()
    to('privacy')
    press('#save')
    press('#home')
    press('#begin')
    loc('#prediction').fill('Retain my first thought.')
    press('#lang')
    page.reload()
    press('#resume')
    assert loc('#prediction').input_value()=='Retain my first thought.'
    press('#lang')
    vote('correct')
    press('#proceed')
    vote('correct')
    loc('#reason').fill('Use the mean.')
    press('#proceed')
    assert js('draft.stage===1 && draft.attempts.length===1')
    vote('repeat')
    loc('#reason').fill('Repeat the timing.')
    press('#proceed')
    finish()
    assert 'Use the mean.' in js('records[0].reason')
    to('privacy')
    press('#clear')
    assert js('records.length===0 && draft===null')
    for panel in ['duo','cost']:
        to(panel)
        snap(panel)
    size(320,760)
    for language in ('en','hi'):
        for scale in [100,200]:
            js(f'document.documentElement.style.fontSize="{scale}%"')
            for panel in ('home','teacher','duo','cost','fit','twin','library','measure','builder','device','exam','help','privacy'):
                js('go("'+panel+'")')
                fits()
        press('#lang')
    js('document.documentElement.style.fontSize="100%"')
    size(420,860)
    press('#home')
    js("document.querySelector('#atheme').value='night'; document.querySelector('#atheme').dispatchEvent(new Event('change',{bubbles:true}))")
    snap('night')
    js("document.querySelector('#asize').value='200'; document.querySelector('#asize').dispatchEvent(new Event('change',{bubbles:true}))")
    size(660,960)
    press('#begin')
    snap('large')
    js("localStorage.setItem('pb-lab-1','bad')")
    page.reload()
    assert js('storageError && !draft')
    page.add_init_script('window.AudioContext=undefined;window.speechSynthesis=undefined')
    page.reload()
    press('#begin')
    press('#plot button')
    vote('keep')
    press('#proceed')
    assert js('draft.stage===1') and not errors, errors
    page.close()
    print('32 bilingual journeys, exam, recovery, redacted round trip, measurement, models and layout checks passed')


if __name__=='__main__':
    with sync_playwright() as pw:
        browser=pw.chromium.launch(executable_path=shutil.which('google-chrome') or shutil.which('chromium'))
        check(browser)
        browser.close()
