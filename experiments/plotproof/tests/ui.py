"""Exercise the real UI with networking disabled. No external test fixtures."""
import io
import json
import math
import struct
import wave
from pathlib import Path
from xml.etree import ElementTree


def tone():
    with io.BytesIO() as stream:
        with wave.open(stream, 'wb') as wav:
            wav.setparams((1, 2, 24000, 0, 'NONE', ''))
            wav.writeframes(b''.join(struct.pack('<h', round(9000*math.sin(2*math.pi*i*330/24000)))
                                     for i in range(24000)))
        return stream.getvalue()


def verify_ui(browser, app):
    context = browser.new_context(offline=True, viewport=dict(width=1250, height=902),
                                  reduced_motion='reduce', accept_downloads=True)
    p = context.new_page()
    errors, requests, checks = [], [], []
    p.on('pageerror', lambda e: errors.append(str(e)))
    p.on('request', lambda req: requests.append(req.url) if req.url.startswith('http') else None)
    p.set_default_timeout(4500)
    p.set_content(app)
    p.evaluate("""() => {
      window.used = new Set();
      window.buttons = new Set();
      document.addEventListener('click', e => {
        const el=e.target.closest('button');
        if(el) used.add(el.id);
      },true);
      window.scanButtons=()=>document.querySelectorAll('button:not(:disabled)').forEach(b=>buttons.add(b.id));
      new MutationObserver(scanButtons).observe(document.body,{childList:true,subtree:true});
      scanButtons();
    }""")

    def test(expr, msg):
        assert p.evaluate(expr), (msg,p.inner_text('#status')[:170],errors)
        checks.append(msg)

    def click(*ids):
        for key in ids:
            p.click('#'+key)

    def menu(name):
        click('tools','menu-'+name)

    def shot(name):
        p.screenshot(path='screenshots/'+name+'.png',full_page=False)

    def download(key):
        with p.expect_download() as result:
            click(key)
        return result.value.path().read_bytes()

    def upload(key, buffer, ext, mime):
        p.set_input_files('#'+key,dict(name='sample.'+ext,buffer=buffer,mimeType=mime))

    def wait(expr):
        for _ in range(90):
            if p.evaluate("Boolean("+expr+")"):
                return
            p.wait_for_timeout(50)
        raise AssertionError((expr,p.inner_text("#status"),errors))

    def audit(needle):
        click('audit')
        wait("document.getElementById('auditResult').textContent.length>0")
        assert needle in p.inner_text('#auditResult'),p.inner_text('#auditResult')

    def wait_bad():
        wait("$('status').textContent===t('fileError')")

    shot('home')
    click('demo')
    wait("$('outcome')")
    test("""lastResult.state==='disputed' && lastResult.issues[0].i===2 &&
         /2.4 m/.test(lastMessage) && /2.1 m/.test(lastMessage) && lastMessage.includes('Move down')""",
         'Displaced third point with directional hint')
    p.evaluate('window.scrollTo(0,0)')
    shot('discrepancy')
    bad = download('png')
    click('repeat','readSource','edit','point-2')
    p.fill('#cy','2.1')
    click('move')
    p.evaluate('window.scrollTo(0,0)')
    shot('build')
    good = download('png')
    assert good[:8] == b'\x89PNG\r\n\x1a\n' and good != bad
    svg = ElementTree.fromstring(download('svg'))
    assert svg.tag.endswith('svg')
    data = json.loads(download('json'))
    assert data['observations'] == data['points']
    click('test')
    wait("$('outcome')")
    test("lastResult.verified.length===5 && attempts.length===2", 'Correction, PNG, SVG and record downloads')
    audit('All five')
    upload('recordFile',b'{','json','application/json')
    click('audit')
    wait_bad()
    test("!$('auditResult').textContent",'Malformed record clears prior result')
    data['observations'][0]['y']=1
    upload('recordFile',json.dumps(data).encode(),'json','application/json')
    audit('Scientific record')
    p.evaluate("$('auditText').textContent='incorrect'")
    audit('Text description')
    p.evaluate("$('obs').rows[1].cells[2].textContent='0'")
    audit('Observation table')
    checks.append('DOM text, table and modified observation record disagreements')
    upload('upload',bad,'png','image/png')
    wait("lastResult?.state==='disputed'")
    test("points[2].y===2.1 && lastResult.issues[0].q.y>2.39",'Imported corrupted pixels override correct editor')
    audit('PNG pixels')
    click('editGraph','reset','toVerify')
    upload('upload',good,'png','image/png')
    wait("lastResult?.state==='verified'")
    test("!points.length && origin==='Imported PNG'",'Imported correct PNG with empty editor')
    upload('upload',b'bad','png','image/png')
    wait_bad()
    test("!lastResult && !$('outcome')",'Malformed PNG clears prior result')
    click('editGraph','review')
    test("attempts.length===4 && $('main').innerText.includes('Attempt 4')",'Teacher attempt history')
    click('taskChem','readSource')
    test("!points.length && source[3].y===null && !$('reference')",'Chemistry challenge with hidden reference plot')
    click('nav-paper')
    test("!document.querySelector('.sheet')",'Challenge hides answer sheet')
    click('nav-build','finish')
    menu('challenge')
    click('taskPhysics','finish')
    click('home')
    # Focus by tabbing from the start of the document. No pointer events to create the graph.
    for _ in range(40):
        if p.evaluate("document.activeElement.id==='build'"):
            break
        p.keyboard.press('Tab')
    p.keyboard.press('Enter')
    for _ in range(40):
        if p.evaluate("document.activeElement.id==='place'"):
            break
        p.keyboard.press('Tab')
    for key in ('ArrowLeft','ArrowRight','ArrowUp','Enter','Delete','Enter'):
        p.keyboard.press(key)
    test("points.length===1 && points[0].x===1 && points[0].y===-1",'Keyboard-only authoring and Delete')
    click('undo','redo','left','down','right','up','hear','tone','listen','remove')
    p.fill('#cx','6')
    p.fill('#cy','4.001')
    click('place')
    test("!points.length && $('status').textContent===t('bounds')",'Reject outside upper boundary')
    p.fill('#cy','4')
    click('place')
    p.fill('#cx','0')
    p.fill('#cy','-2')
    click('place','gap')
    test("points[0].y===4 && points[1].y===-2 && points[2].y===null",'Both boundary values and missing Y')
    p.click('#reference summary')
    p.fill('#observations','6,4\n0,-2\n0,?')
    click('sourceApply','test')
    wait("lastResult")
    test("lastResult.state==='verified'",'Edge and missing mark pixel recovery')
    audit('All five')
    click('edit','reset')
    p.click('#scaleBox summary')
    p.fill('#xName','Elapsed time')
    p.fill('#xMin','-6')
    p.fill('#xStep','2')
    p.select_option('#kind','bar')
    click('apply')
    test("s.x.min===-6 && s.kind==='bar' && !source.length",'Custom negative bar scale')
    menu('challenge')
    p.fill('#observations','-2,-1\n2,3')
    click('pass')
    test("task && !points.length && source.length===2 && !past.length",'Independent handover without answer dots')
    for x,y in [('-2','-1'),('2','3')]:
        p.fill('#cx',x)
        p.fill('#cy',y)
        click('place')
    click('test')
    wait("lastResult")
    test("lastResult.state==='verified'",'Second-person bar graph reconstruction')
    click('edit','finish')
    for ex in ['chemistry','physics']:
        p.locator('details').first.locator('summary').click()
        click(ex,'test')
        wait("lastResult")
        test("lastResult.state==='verified'",ex+' worked example')
        click('edit')
    menu('paper')
    p.check('#raised')
    test("!$('raisedGuide').hidden && !!document.querySelector('.sheet')",'Raised-line guide and teacher reference')
    for key in ('worksheet','mono'):
        ElementTree.fromstring(download(key))
    p.evaluate('window.print=()=>window.printCalled=true')
    click('print')
    p.emulate_media(media='print')
    test("window.printCalled && !$('camera').offsetWidth && document.querySelector('.sheet').offsetWidth>0",
         'Print CSS and print invocation')
    p.emulate_media(media='screen')
    upload('photo',good,'png','image/png')
    wait("origin.includes('Single photo')")
    test("lastResult.state==='verified'",'Synthetic single-photo upload')
    p.evaluate("""Object.defineProperty(navigator,'mediaDevices',{configurable:true,
       value:{getUserMedia:()=>Promise.reject(new DOMException('Denied','NotAllowedError'))}})""")
    click('camera')
    wait("$('status').textContent===t('denied')")
    test("!activeStream && !lastResult",'Denied camera')
    click('stopCamera')
    menu('sound')
    click('measure','harmonic','next','previous','playTone','beat','mute')
    test("Math.abs(sounds[0].peak-880)<.1 && $('beatResult').textContent.includes('4 Hz')",
         'Harmonic analysis, peak navigation and beat playback')
    p.evaluate('window.scrollTo(0,0)')
    shot('sound')
    p.select_option('#slot','B')
    upload('wav',tone(),'wav','audio/wav')
    wait('sounds[1]')
    test("sounds[1].origin===2 && Math.abs(sounds[1].root-330)<.15 && $('compareSound').textContent.length>0",
         'Independent PCM WAV and two-slot comparison')
    upload('wav',b'not a WAV','wav','audio/wav')
    wait_bad()
    test('!sounds[1]','Malformed WAV')
    click('mic')
    wait("$('status').textContent===t('denied')")
    test('!activeStream','Denied microphone')
    click('endMic')
    p.evaluate('window.AudioContext=undefined')
    click('playTone','measure')
    test("sounds[1].origin===0",'Numerical spectrum without playback')
    click('playTone')
    test("$('status').textContent===t('noAudio')",'Missing Web Audio feedback')
    menu('access')
    for key,v in [('place','p'),('question','q'),('help','h'),('undo','u'),('up','w'),('hear','r'),('test','v'),('repeat','d')]:
        p.fill('#key-'+key,v)
    p.fill('#custom-0','Measure again')
    click('save')
    for key in p.locator('[id^=symbol-],[id^=phrase-]').evaluate_all('xs=>xs.map(x=>x.id)'):
        click(key)
    click('readNote')
    test("note.includes('Measure again') && prefs.keys.place==='p'",'Expression board and personal phrases')
    click('clearNote')
    menu('build')
    for key in 'wprqhuvd':
        p.keyboard.press(key)
        if key=='v':
            wait('lastResult')
            click('edit')
    test("note.includes('Measure again') && points.length===5 && lastResult.state==='verified'",
         'Personalized shortcuts')
    menu('access')
    click('clearPrefs','tools','buzz','speech','contrastMode','stop')
    test("document.body.classList.contains('high') && prefs.vibrate && prefs.speak",'Contrast, speech and vibration controls')
    click('speech','buzz','contrastMode','menu-verify','home','verify','home','challenge','home')
    click('language')
    p.set_viewport_size(dict(width=320,height=730))
    click('demo')
    wait("lastResult")
    test("document.documentElement.lang==='hi' && lastMessage.includes('2.1') && lastMessage.includes('नीचे')",
         'Hindi demonstration')
    p.evaluate('window.scrollTo(0,0)')
    shot('hindi')
    click('edit','point-2')
    p.fill('#cy','2.1')
    click('move','test')
    wait("lastResult")
    test("lastResult.state==='verified'",'Hindi correction and verification')
    for lang in ['hi','en']:
        if lang=='en':
            click('language')
        for size in [100,200]:
            p.evaluate("v=>document.documentElement.style.fontSize=v+'%'",size)
            for page in ['home','build','verify','challenge','access','paper','sound']:
                p.evaluate("""name=>{
                  go(name);toggleMenu(true);
                  document.querySelectorAll('details').forEach(d=>d.open=true);
                }""",page)
                test("""document.documentElement.scrollWidth<=320 &&
                  new Set([...document.querySelectorAll('[id]')].map(e=>e.id)).size===document.querySelectorAll('[id]').length""",
                     f'{lang} {page} reflow and unique IDs at 320 px, {size}% root font')
            p.evaluate("toggleMenu(false)")
    unused=p.evaluate("[...buttons].filter(id=>!used.has(id)&&!id.startsWith('point-'))")
    assert not unused, unused
    assert not errors and not requests,(errors,requests)
    result=dict(browser=browser.version,checks=checks,buttons=p.evaluate('[...used].sort()'),
                network=requests,errors=errors)
    Path('results/ui.json').write_text(json.dumps(result,indent=2)+'\n')
    print(len(checks),'UI checks,',len(result['buttons']),'button IDs exercised',flush=True)
    context.close()
