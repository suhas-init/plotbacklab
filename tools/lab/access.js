// Exact, local command grammar. Never listen to the contents of answer fields.
(() => {
  'use strict'
  const commands = {
    rehearsal: ['Rehearsal', 'ध्वनि अभ्यास', 'sound abhyas'],
    start: ['Start investigation', 'जाँच शुरू करें', 'janch shuru karo', 'start', 'start the investigation', 'शुरू करें', 'जांच शुरू करो', 'investigation shuru karo'],
    play: ['Hear readings', 'रीडिंग सुनें', 'readings sunao', 'play all', 'hear the readings', 'सभी मान सुनें', 'reading sunao'],
    next: ['Next observation', 'अगला अवलोकन', 'agli reading', 'next', 'next reading', 'अगला', 'अगली रीडिंग', 'agla', 'next dikhao'],
    previous: ['Previous observation', 'पिछला अवलोकन', 'pichli reading', 'previous', 'previous reading', 'पिछला', 'पिछली रीडिंग', 'pichla'],
    repeat: ['Repeat', 'दोबारा सुनें', 'phir sunao', 'repeat reading', 'फिर से सुनें', 'दोहराएँ', 'repeat karo'],
    read: ['Read value', 'मान सुनें', 'value padho', 'read the value', 'read reading', 'मान पढ़ें', 'value sunao'],
    source: ['Read source', 'स्रोत सुनें', 'source padho', 'source', 'read the source', 'स्रोत पढ़ें', 'source sunao'],
    compare: ['Compare', 'तुलना करें', 'compare karo', 'compare readings', 'तुलना', 'tulna karo'],
    explain: ['Explain', 'समझाएँ', 'samjhao', 'explain this', 'व्याख्या करें', 'explain karo'],
    keep: ['Keep', 'रखें', 'rakho', 'keep reading', 'रीडिंग रखें', 'reading rakho'],
    correct: ['Correct', 'सुधारें', 'sudhar karo', 'correct reading', 'सुधार करें', 'correct karo'],
    retry: ['Repeat measurement', 'फिर मापें', 'dobara maapo', 'repeat the measurement', 'measure again', 'माप दोहराएँ', 'दोबारा मापें', 'phir se maapo', 'measurement repeat karo'],
    clarify: ['Request evidence', 'प्रमाण माँगें', 'evidence mango', 'ask for evidence', 'clarify', 'प्रमाण मांगें', 'सबूत माँगें', 'saboot mango'],
    where: ['Where am I', 'मैं कहाँ हूँ', 'main kahan hoon', 'location', 'मैं कहां हूं', 'main kahan hu'],
    help: ['Help', 'मदद', 'madad', 'what can i do', 'मैं क्या कर सकता हूँ', 'मैं क्या कर सकती हूँ', 'kya kar sakta hu', 'help karo'],
    back: ['Go back', 'वापस जाएँ', 'wapas jao', 'back', 'वापस', 'peeche jao'],
    stop: ['Stop', 'रोकें', 'roko', 'stop audio', 'रुकें', 'बंद करें', 'stop karo'],
    cancel: ['Cancel', 'रद्द करें', 'cancel karo', 'cancel selection', 'रद्द', 'radd karo'],
    home: ['Home', 'मुख्य पृष्ठ', 'home kholo'],
    max: ['Maximum', 'अधिकतम', 'sabse bada', 'highest'],
    min: ['Minimum', 'न्यूनतम', 'sabse chhota', 'lowest'],
    gap: ['Find gap', 'अंतराल खोजें', 'gap dikhao', 'missing'],
    change: ['Largest change', 'सबसे बड़ा बदलाव', 'bada badlav'],
    disputed: ['Disputed reading', 'विवादित मान', 'sawal wali reading'],
    trend: ['Trend', 'रुझान', 'trend batao'],
    measure: ['Measure', 'मापें', 'maapo'],
    twin: ['What changed', 'क्या बदला', 'kya badla'],
    teacher: ['Teacher', 'शिक्षक', 'teacher kholo'],
    exam: ['Practice exam', 'अभ्यास परीक्षा', 'exam kholo']
  }
  const clean = str => str.normalize('NFKC').toLowerCase().replace(/[.?!।,？]+$/u,'').trim().replace(/\s+/gu,' ')
  const words = new Map()
  for (const [action, phrases] of Object.entries(commands)) {
    for (const phrase of phrases) {
      const key = clean(phrase)
      if (words.has(key) && words.get(key) !== action) throw Error('Ambiguous command')
      words.set(key, action)
    }
  }
  function parseCommand(text) {
    if (typeof text !== 'string' || text.length > 120) return null
    const phrase = clean(text.trim()).replace(/^(please|कृपया|kripya) /u,'')
    return words.get(phrase) || null
  }
  if (typeof document === 'undefined') {
    if (typeof module !== 'undefined') module.exports = {parseCommand}
    return
  }
  const defaults = {size:100, theme:'day', reduced:false, speechRate:1, vibrate:false, silent:false, interval:2000}
  const key = 'plotback.access.v1'
  let prefs = {...defaults}, remember = false, root, dwell = false, hoverTimer, hovered
  let timer, scanning = false, selected, pending, lastPress = -Infinity
  const $ = id => document.getElementById(id)
  const interactive = 'button,a[href],input,select,textarea,summary'
  const active = el => el?.isConnected && !el.matches(':disabled') && !el.closest('[inert],[hidden],[aria-hidden=true]') &&
      el.getClientRects().length && getComputedStyle(el).visibility === 'visible'
  const labelling = el => (el.getAttribute('aria-label') || el.labels?.[0]?.innerText || el.innerText || el.textContent || el.type || el.tagName).trim()
  const say = text => { $('accessStatus').textContent = text }
  const safeStorage = () => {
    try {
      if (remember) localStorage.setItem(key, JSON.stringify(prefs))
      else localStorage.removeItem(key)
    } catch {
      remember = false
      $('aRemember').checked = false
      say(t('Storage unavailable. Use settings for this visit.', 'संग्रहण उपलब्ध नहीं है। सेटिंग केवल इस बार लागू रहेगी।'))
    }
  }
  const restore = () => {
    try {
      const candidate = JSON.parse(localStorage.getItem(key))
      if (!candidate) return
      for (const [name, value] of Object.entries(defaults)) {
        if (typeof value === 'boolean' && typeof candidate[name] === 'boolean') prefs[name] = candidate[name]
      }
      for (const [name, options] of Object.entries(choices)) {
        if (options.includes(candidate[name])) prefs[name] = candidate[name]
      }
      remember = true
    } catch { /* Session preferences work even with storage disabled. */ }
  }
  const choices = {size:[100,125,150,200], theme:['day','night','contrast'], speechRate:[0.75,1,1.25,1.5], interval:[1000,2000,3000,5000]}
  function apply() {
    const html = document.documentElement
    html.style.fontSize = prefs.size + '%'
    html.classList.toggle('aNight', prefs.theme === 'night')
    document.body.classList.toggle('night', prefs.theme === 'night')
    html.classList.toggle('aContrast', prefs.theme === 'contrast')
    html.classList.toggle('aStill', prefs.reduced)
    if (prefs.silent) hush()
  }
  function hush() {
    if (typeof stopGraph === 'function') stopGraph()
    if ('speechSynthesis' in window) window.speechSynthesis?.cancel()
    if (prefs.vibrate && navigator.vibrate) navigator.vibrate(0)
  }
  function clearDwell() {
    clearTimeout(hoverTimer)
    hovered?.classList.remove('aHover')
    hovered = null
  }
  function resetSelection() {
    clearTimeout(timer)
    selected?.classList.remove('aCurrent','aPending')
    pending = false
    selected = null
  }
  function pause() {
    resetSelection()
    scanning = false
    if ($('aBar')) $('aBar').hidden = true
  }
  function stop() {
    document.dispatchEvent(new Event('plotback-stop'))
    pause()
    clearDwell()
    dwell = false
    if ($('aDwell')) $('aDwell').checked = false
    hush()
    say(t('Stopped. Switch and dwell are off.', 'रोक दिया। स्विच और ठहराव बंद हैं।'))
  }
  // Keep focus with the user. A live region describes each highlighted control.
  function advance() {
    if (!scanning) return
    const items = Array.from(document.querySelectorAll(interactive)).filter(el =>
      !root.contains(el) && el.id !== 'skip' && active(el))
    items.push($('aPause'))
    const next = items[(items.indexOf(selected) + 1) % items.length]
    resetSelection()
    selected = next
    selected.classList.add('aCurrent')
    selected.scrollIntoView({block:'nearest',behavior:'instant'})
    $('aChoice').textContent = labelling(selected)
    timer = setTimeout(advance,prefs.interval)
  }
  function choose() {
    if (!scanning || performance.now() - lastPress < 400) return
    lastPress = performance.now()
    if (!active(selected)) return advance()
    clearTimeout(timer)
    if (!pending) {
      pending = true
      selected.classList.add('aPending')
      $('aChoice').textContent = t('Press again to confirm ', 'पुष्टि के लिए फिर दबाएँ ') + labelling(selected)
      timer = setTimeout(advance,Math.max(4000,2*prefs.interval))
      return
    }
    const control = selected
    if (control.matches('textarea, select, input:not([type=radio],[type=checkbox],[type=button])')) {
      pause()
      control.focus()
      say(t('Paused for input. Restart scanning when ready.', 'इनपुट के लिए रुके। तैयार होने पर स्कैन फिर शुरू करें।'))
      return
    }
    pending = false
    control.click()
    if (scanning) timer = setTimeout(advance,prefs.interval)
  }
  function shortcut(event) {
    if (event.isComposing || event.altKey || event.ctrlKey || event.metaKey) return
    if (event.key === 'Escape') {
      stop()
      return
    }
    if (!scanning) return
    if (event.key === 'Tab' || event.target.matches('input, textarea, select, [contenteditable=true]')) return pause()
    if (event.code === 'Space' || event.key === ' ') {
      event.preventDefault()
      if (!event.repeat) choose()
    }
  }
  function hover(event) {
    if (!dwell || scanning || event.pointerType === 'touch') return
    const button = event.target.closest('button')
    // Dwell requests a second, deliberate selection. It never clicks by itself.
    if (!button || button === hovered || root.contains(button) || !active(button) || button.hasAttribute('data-no-auto')) return
    clearDwell()
    hovered = button
    button.classList.add('aHover')
    hoverTimer = setTimeout(() => {
      if (dwell && active(button) && hovered === button) {
        button.focus({preventScroll:true})
        say(t('Focused. Press Enter to select ', 'फ़ोकस हुआ। चुनने के लिए एंटर दबाएँ ') + labelling(button))
      }
    },1100)
  }
  function command(event) {
    event.preventDefault()
    const input = $('typedCommand')
    const action = parseCommand(input.value)
    if (!action) return say(t('Enter one listed command. Nothing changed.', 'सूची का एक आदेश लिखें। कुछ नहीं बदला।'))
    input.value = ''
    if (action === 'cancel' || action === 'stop') return stop()
    if (action === 'where') return say(document.querySelector('main h1, main h2')?.innerText || document.title)
    if (action === 'help') {
      $('aHelp').open = true
      $('aHelp').querySelector('summary').focus()
      return
    }
    const accepted = action === 'rehearsal' ? graphMove('rehearsal') : appCommand(action)
    say(accepted ? t('Command used. ', 'आदेश लागू हुआ। ') + t(commands[action][0],commands[action][1])
      : t('Unavailable here. Try Help.', 'यहाँ उपलब्ध नहीं है। मदद देखें।'))
  }
  const style = `
    #accessPanel {font-size:1rem; margin:.4rem auto; overflow-wrap:anywhere}
    #accessPanel summary {cursor:pointer; min-height:2.75rem; padding:.55rem 0; font-weight:700}
    #accessPanel label {display:block; margin:.65rem 0; max-width:100%}
    #accessPanel input[type=checkbox] {display:inline; width:1.3rem; height:1.3rem; vertical-align:middle}
    #accessPanel select, #accessPanel input {max-width:100%; font-size:1rem}
    #accessPanel .aFields {display:grid; grid-template-columns:repeat(auto-fit,minmax(min(13rem,100%),1fr)); gap:0 .7rem}
    #aBar:not([hidden]) {display:flex; flex-wrap:wrap; gap:.4rem; align-items:center; border-block:2px solid currentColor; padding:.5rem 0}
    #aChoice {flex-basis:100%;overflow-wrap:anywhere}
    .aCurrent,.aHover {outline:4px dashed #b84800 !important; outline-offset:2px}
    .aPending {outline:5px double #b84800 !important}
    .aStill *, .aStill *::before, .aStill *::after {scroll-behavior:auto!important; animation:none!important; transition:none!important}
    .aNight {color-scheme:dark;--panel:#122234;--fg:#f5f8ff;--edge:#93b5c4;--strong:#9de9d6;--aFocus:#ffca68}
    .aContrast {color-scheme:light;--panel:#fff;--fg:#000;--edge:#000;--strong:#000;--aFocus:#711fbe}
    .aContrast body, .aContrast body *:not(svg,svg *,option) {
      background:var(--panel)!important; color:var(--fg)!important; border-color:var(--edge)!important; box-shadow:none!important
    }
    .aContrast body :is(.primary,[aria-pressed=true],option:checked) {
      background:var(--strong)!important; color:var(--panel)!important
    }
    :is(.aNight,.aContrast) body a {text-decoration:underline}
    :is(.aNight,.aContrast) body :is(.aCurrent,.aHover,:focus-visible,.aPending) {outline-color:var(--aFocus)!important}
    .aContrast .hero svg {background:#0c223c}
    .aContrast :is(button,input,select,textarea) {border:2px solid currentColor!important}
  `
  function setupPanel() {
    const check = (name, label, value=prefs[name]) =>
      '<label><input type="checkbox" id="a'+name+'" '+(value?'checked':'')+'> '+label+'</label>'
    const select = (name, label, options) =>
      '<label>'+label+'<select id="a'+name+'">'+choices[name].map((x,i)=>
        '<option value="'+x+'" '+(prefs[name]===x?'selected':'')+'>'+options[i]+'</option>').join('')+'</select></label>'
    const help = Object.values(commands).map(([en,hi,mix])=>
      '<li><span lang="en">'+en+'</span> · <span lang="hi">'+hi+'</span> · <span lang="hi-Latn">'+mix+'</span></li>').join('')
    root.innerHTML = `
      <details id="accessPanel">
        <summary>${t('Access settings & typed commands','सुलभता और लिखित आदेश')}</summary>
        <form id="commandForm">
          <label for="typedCommand">${t('Type one command, such as “Hear readings”','एक आदेश लिखें, जैसे “रीडिंग सुनें”')}</label>
          <div class="row">
            <input id="typedCommand" maxlength="120" autocomplete="off" spellcheck="false" style="min-width:0;flex:1 1 12rem">
            <button type="submit" class="primary">${t('Run command','आदेश चलाएँ')}</button>
            <button type="button" id="aStop">${t('Stop all cues','सभी संकेत रोकें')}</button>
          </div>
        </form>
        <p id="accessStatus" role="status"></p>
        <details id="aHelp">
          <summary>${t('Command list and shortcuts','आदेश सूची और शॉर्टकट')}</summary>
          <p>${t('Commands work only in this box and when available on the current screen. Use Tab to move, Enter to activate and Esc to stop cues. Answer fields never run commands. For offline voice commands, use the Android app.','आदेश केवल इस बॉक्स में और संबंधित स्क्रीन पर काम करते हैं। टैब से आगे बढ़ें, एंटर से चुनें और Esc से संकेत रोकें। उत्तर के खाने में आदेश नहीं चलते। ऑफ़लाइन आवाज़ के लिए Android ऐप इस्तेमाल करें।')}</p>
          <ul>${help}</ul>
        </details>
        <details>
          <summary>${t('Display, sound and touch','दिखावट, ध्वनि और स्पर्श')}</summary>
          <div class="aFields">
            ${select('size',t('Text size','अक्षर आकार'),['100%','125%','150%','200%'])}
            ${select('theme',t('Appearance','दिखावट'),[t('Light','हल्का'),t('Dark','गहरा'),t('High contrast','उच्च कंट्रास्ट')])}
            ${select('speechRate',t('Local voice speed','स्थानीय आवाज़ की गति'),['0.75×','1×','1.25×','1.5×'])}
            ${check('silent',t('Silent mode','मौन मोड'))}
            ${check('vibrate',t('Vibration if available','उपलब्ध होने पर कंपन'))}
            ${check('reduced',t('Reduce motion','गतिशीलता कम करें'))}
          </div>
          <p>${t('Set tone speed and volume in the graph. To practise, open a graph and choose the sound rehearsal.','ग्राफ़ में सुर की गति और आवाज़ तय करें। अभ्यास के लिए ग्राफ़ खोलें और ध्वनि अभ्यास चुनें।')}</p>
          ${check('Remember',t('Remember these preferences on this browser','इस ब्राउज़र पर ये सेटिंग याद रखें'),remember)}
          <button type="button" id="aSpeak">${t('Read instructions','निर्देश सुनें')}</button>
          <button type="button" id="aReset">${t('Reset preferences','सेटिंग रीसेट करें')}</button>
        </details>
        <details id="aSwitch">
          <summary>${t('Switch scanning and dwell','स्विच स्कैन और ठहराव')}</summary>
          <p>${t('Space selects the highlighted control. Press Space again to confirm or wait to skip it. Tab pauses. Esc stops. For typing or lists, scanning pauses so you can use your keyboard.','हाइलाइट किए नियंत्रण को स्पेस से चुनें। पुष्टि के लिए फिर स्पेस दबाएँ या छोड़ने के लिए प्रतीक्षा करें। टैब से विराम दें। Esc से रोकें। लिखने या सूची के लिए स्कैन रुकता है।')}</p>
          ${select('interval',t('Seconds per item','प्रति विकल्प सेकंड'),['1','2','3','5'])}
          ${check('Dwell',t('Focus a button after hovering for 1.1 s. Press Enter to use it.','1.1 सेकंड ठहरने पर बटन पर फ़ोकस करें। चलाने के लिए एंटर दबाएँ।'),dwell)}
          <button type="button" id="aStart">${t('Start switch scanning','स्विच स्कैन शुरू करें')}</button>
        </details>
      </details>
      <div id="aBar" hidden>
        <span id="aChoice" role="status"></span>
        <button id="aChoose" type="button">${t('Select / confirm','चुनें / पुष्टि करें')}</button>
        <button id="aSkip" type="button">${t('Skip selection','चयन छोड़ें')}</button>
        <button id="aPause" type="button">${t('Pause scanning','स्कैन रोकें')}</button>
      </div>`
    $('commandForm').onsubmit = command
    $('aStop').onclick = stop
    for (const name of Object.keys(defaults)) {
      const field = $('a'+name)
      field.onchange = () => {
        prefs[name] = field.type === 'checkbox' ? field.checked : name === 'theme' ? field.value : Number(field.value)
        apply()
        if (remember) safeStorage()
      }
    }
    $('aRemember').onchange = () => { remember = $('aRemember').checked; safeStorage() }
    $('aSpeak').onclick = () => {
      hush()
      const message = $('aHelp').querySelector('p').textContent
      const synth = window.speechSynthesis
      const voice = synth?.getVoices?.().find(v => v.localService && v.lang.toLowerCase().split(/[-_]/)[0] === language)
      if (prefs.silent || !voice || !window.SpeechSynthesisUtterance) {
        say(t('Silent or no local voice. ', 'मौन मोड या स्थानीय आवाज़ नहीं है। ') + message)
        return
      }
      say(message)
      const utter = new SpeechSynthesisUtterance(message)
      utter.voice = voice
      utter.lang = voice.lang
      utter.rate = prefs.speechRate
      utter.volume = .3
      synth.speak(utter)
    }
    $('aReset').onclick = () => {
      prefs = {...defaults}
      remember = false
      pause()
      dwell = false
      apply()
      setupPanel()
      $('accessPanel').open = true
      $('accessPanel').querySelector('summary').focus()
      say(t('Preferences reset.', 'सेटिंग रीसेट हुई।'))
      safeStorage()
    }
    $('aDwell').onchange = () => { dwell = $('aDwell').checked; clearDwell(); pause() }
    $('aStart').onclick = () => {
      clearDwell()
      dwell = false
      $('aDwell').checked = false
      $('aBar').hidden = false
      scanning = true
      $('aChoose').focus()
      advance()
    }
    $('aChoose').onclick = choose
    $('aSkip').onclick = advance
    $('aPause').onclick = () => {
      pause()
      $('accessPanel').open = true
      $('aSwitch').open = true
      $('aStart').focus()
    }
  }
  let language
  window.accessPrefs = () => ({...prefs})
  window.initAccess = container => {
    root = container
    const styles = document.createElement('style')
    styles.textContent = style
    document.head.append(styles)
    restore()
    apply()
    language = t('en','hi')
    setupPanel()
    document.addEventListener('keydown',shortcut,true)
    document.addEventListener('pointerover',hover)
    document.addEventListener('pointerout',event => {
      if (hovered && !hovered.contains(event.relatedTarget)) clearDwell()
    })
    document.addEventListener('visibilitychange',() => {
      if (document.hidden) stop()
    })
  }
  window.refreshAccess = () => {
    if (!root) return
    clearDwell()
    if (language !== t('en','hi')) {
      const wasOpen = $('accessPanel').open
      language = t('en','hi')
      pause()
      setupPanel()
      $('accessPanel').open = wasOpen
    }
  }
  // A local diagnostic. It never opens an input stream or sends a device report.
  function storageAvailable() {
    const probe = key + '.probe.' + Math.random()
    try {
      localStorage.setItem(probe,'1')
      const ok = localStorage.getItem(probe) === '1'
      localStorage.removeItem(probe)
      return ok
    } catch { return false }
  }
  const sample = {
    subject:'Pendulum',source:'Synthetic',unit:'s',
    original:[1.42,1.45,1.91],revised:[1.42,1.45,null]
  }
  async function timeSamples(table) {
    const input = JSON.stringify(sample)
    const envelope = JSON.stringify({format:'plotback-passport',version:1,payload:sample})
    const tests = [
      [t('Load sample JSON','नमूना पढ़ें'),() => JSON.parse(input)],
      [t('Evidence decision','प्रमाण पर निर्णय'),() => evidencePolicy({counter:'failed',value:1.91})],
      [t('Graph DOM + cleanup','ग्राफ़ बनाना और हटाना'),() => {
        const clean = graphExplorer(document.createElement('div'),sample)
        clean()
      }],
      [t('Import unsigned record','बिना चेकसम के रिकॉर्ड पढ़ें'),() => parsePassportSample(envelope)],
      [t('Ideal period at 0.5 m','0.5 मी पर आदर्श आवर्तकाल'),() => 2*Math.PI*Math.sqrt(.5/9.80665)],
      [t('Prepare 3 test tones','तीन ध्वनि नमूने बनाएँ'),() => {
        const wave = new Float32Array(24000)
        sample.original.forEach((reading,k) => {
          const step = 2*Math.PI*(330+330*reading/1.91)/24000
          for (let j=0;j<8000;j++) wave[k*8000+j]=.1*Math.sin(j*step)
        })
        return wave
      }]
    ]
    for (const [label,test] of tests) {
      if (!table.isConnected) return
      const row = table.insertRow()
      row.insertCell().textContent = label
      try {
        const results = []
        for (let i=0;i<21;i++) {
          const start = performance.now()
          await test()
          results.push(performance.now()-start)
        }
        results.sort((a,b)=>a-b)
        row.insertCell().textContent = results[10].toFixed(3)
        row.insertCell().textContent = results[19].toFixed(3)
      } catch {
        const fail = row.insertCell()
        fail.colSpan = 2
        fail.textContent = t('Unavailable','उपलब्ध नहीं')
      }
      await new Promise(resolve => setTimeout(resolve,0))
    }
  }
  window.devicePanel = panel => {
    const add = (tag,text) => {
      const el = document.createElement(tag)
      el.textContent = text
      panel.append(el)
      return el
    }
    add('h2',t('Browser capabilities','ब्राउज़र क्षमताएँ'))
    add('p',t('Local checks only. An available API does not prove physical operation. This panel does not request permission or record audio.',
      'ये स्थानीय जाँच हैं। सुविधा उपलब्ध होने से उपकरण का सही काम करना सिद्ध नहीं होता। यहाँ अनुमति नहीं माँगी जाती और आवाज़ रिकॉर्ड नहीं होती।'))
    const table = add('table','')
    table.style.tableLayout = 'fixed'
    const row = (name,value) => {
      const line = table.insertRow()
      const title = document.createElement('th')
      title.scope = 'row'
      title.textContent = name
      line.append(title)
      const answer = line.insertCell()
      answer.textContent = value
      return answer
    }
    const status = flag => flag ? t('Available','उपलब्ध') : t('Not detected','नहीं मिला')
    row(t('Browser / OS report','ब्राउज़र और सिस्टम'),navigator.userAgent)
    row(t('Audio API','ध्वनि सुविधा'),status(window.AudioContext || window.webkitAudioContext))
    row(t('Speech synthesis','वाणी संश्लेषण'),status(window.speechSynthesis))
    const en = row(t('Local English voice','स्थानीय अंग्रेज़ी आवाज़'),'')
    const hi = row(t('Local Hindi voice','स्थानीय हिन्दी आवाज़'),'')
    function voices() {
      const list = window.speechSynthesis?.getVoices?.() || []
      en.textContent = status(list.some(v => v.localService && /^en(-|$)/i.test(v.lang)))
      hi.textContent = status(list.some(v => v.localService && /^hi(-|$)/i.test(v.lang)))
    }
    voices()
    const update = add('button',t('Recheck installed voices','स्थापित आवाज़ें फिर जाँचें'))
    update.onclick = voices
    row(t('System reduced motion','सिस्टम में कम गति'),matchMedia('(prefers-reduced-motion: reduce)').matches?t('On','चालू'):t('Off','बंद'))
    row(t('Motion API','गति सुविधा'),status(window.DeviceMotionEvent))
    row(t('Vibration API','कंपन सुविधा'),status(navigator.vibrate))
    row(t('Local storage write','स्थानीय संग्रहण'),status(storageAvailable()))
    row(t('Network indicator','नेटवर्क संकेत'),navigator.onLine?t('Online','ऑनलाइन'):t('Offline','ऑफ़लाइन'))
    row(t('Open local files','स्थानीय फ़ाइल खोलना'),status(window.FileReader && window.File))
    row(t('Download support','डाउनलोड सुविधा'),status(window.Blob && URL.createObjectURL && 'download' in document.createElement('a')))
    for (const [name,title] of [['accelerometer',t('Acceleration permission','त्वरण अनुमति')],['microphone',t('Microphone permission','माइक्रोफ़ोन अनुमति')]]) {
      const cell = row(title,t('Undisclosed','अज्ञात'))
      navigator.permissions?.query({name}).then(info => {
        cell.textContent = ({granted:t('Granted','अनुमति है'),denied:t('Denied','अनुमति नहीं'),prompt:t('Ask first','पहले पूछें')})[info.state] || info.state
      }).catch(() => {})
    }
    add('h2',t('Local processing times','स्थानीय गणना समय'))
    add('p',t('21 calls per task. Median and nearest-rank p95, in milliseconds. Zero can mean below clock resolution. In-memory synthetic data. Excludes file access, display paint, speaker and sensor latency.',
      'प्रति कार्य 21 बार। माध्यिका और 95वाँ प्रतिशतक मिलीसेकंड में। शून्य घड़ी की सीमा से कम समय भी हो सकता है। कृत्रिम डेटा है। फ़ाइल, स्क्रीन पेंट, स्पीकर और सेंसर का विलंब शामिल नहीं है।'))
    const run = add('button',t('Measure processing time','गणना समय मापें'))
    run.id = 'aBenchmark'
    const result = add('p','')
    result.setAttribute('role','status')
    const scores = add('table','')
    scores.id = 'aScores'
    run.onclick = async () => {
      run.disabled = true
      result.textContent = t('Measuring…','माप रहे हैं…')
      scores.replaceChildren()
      const header = scores.createTHead().insertRow()
      for (const name of [t('Task','कार्य'),t('Median','माध्यिका'),'p95']) {
        const th = document.createElement('th')
        th.scope = 'col'
        th.textContent = name
        header.append(th)
      }
      try {
        await timeSamples(scores.createTBody())
        result.textContent = t('Check the results below.','परिणाम नीचे देखें।')
      } finally { run.disabled = false }
    }
  }
})()
