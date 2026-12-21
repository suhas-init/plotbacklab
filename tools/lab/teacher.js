// Local classroom handoff. Only named fields cross the sharing boundary.
(function () {
  'use strict'
  const LIMIT = 256 * 1024
  const size = s => new TextEncoder().encode(s).length
  const numeric = v => Number.isFinite(v) && Math.abs(v) <= 1e12
  const string = v => text(v, 4096)
  const text = (v, limit) => typeof v === 'string' && v.length <= limit && !/[\x00-\x08\x0B\x0C\x0E-\x1F\u202A-\u202E\u2066-\u2069]/u.test(v)
  const nonempty = v => string(v) && v.trim().length > 0
  const series = arr => Array.isArray(arr) && arr.length > 0 && arr.length <= 200 &&
    arr.every(x => numeric(x) || x === null)
  function check(pass) { if (!pass) throw Error('Invalid data') }
  function shape(obj, required, optional = []) {
    check(obj && typeof obj === 'object' && !Array.isArray(obj))
    check(required.every(k => Object.hasOwn(obj, k)) &&
      Object.keys(obj).every(k => required.includes(k) || optional.includes(k)))
  }

  const core = ['subject', 'source', 'unit', 'original', 'revised']
  const fields = ['prediction', 'initial', 'assistant', 'evidence', 'decision', 'reason',
    'viva', 'result', 'calibration', 'uncertainty', 'events', 'date']
  function passport(record, selected) {
    const data = {}
    for (const k of [...core, ...selected]) {
      if (Object.hasOwn(record, k) && record[k] !== undefined) data[k] = record[k]
    }
    validateRecord(data)
    return data
  }
  function validateRecord(p) {
    shape(p, core, fields)
    check([p.subject, p.unit, p.source].every(nonempty))
    check(series(p.original) && series(p.revised) && p.original.length === p.revised.length)
    for (const k of fields) {
      if (!Object.hasOwn(p, k)) continue
      if (k === 'events') check(Array.isArray(p.events) && p.events.length <= 200 && p.events.every(string))
      else if (k === 'evidence') check(text(p.evidence, 49152))
      else if (k === 'date') check(string(p.date) && new Date(p.date).toISOString() === p.date)
      else check(string(p[k]))
    }
  }

  const scenarioFields = ['title', 'objective', 'unit', 'source', 'instructions', 'question', 'evidence']
  function validateScenario(p) {
    shape(p, [...scenarioFields, 'relationship', 'original', 'expected'], ['correction'])
    check(scenarioFields.every(k => nonempty(p[k])) && string(p.relationship))
    check(series(p.original) && p.original.length >= 3 && p.original.length <= 20)
    check(['keep', 'repeat', 'clarify', 'correct'].includes(p.expected))
    if (p.expected === 'correct') check(numeric(p.correction) && p.correction !== p.original.at(-1))
    else check(!Object.hasOwn(p, 'correction'))
    if (p.expected === 'keep') check(p.original.at(-1) !== null)
  }
  const RECORD = 'plotback-passport'
  const SCENARIO = 'plotback-scenario'
  function validate(type, payload) {
    if (type === RECORD) validateRecord(payload)
    else if (type === SCENARIO) validateScenario(payload)
    else check(false)
  }
  // Digest covers the exact compact JSON representation, including field order.
  async function digest(p) {
    const bytes = new TextEncoder().encode(JSON.stringify(p))
    const sum = await globalThis.crypto.subtle.digest('SHA-256', bytes)
    return Array.from(new Uint8Array(sum), x => x.toString(16).padStart(2, '0')).join('')
  }
  async function encode(format, payload, checksum = !!globalThis.crypto?.subtle) {
    validate(format, payload)
    const packet = {format, version: 1, payload}
    if (checksum) packet.sha256 = await digest(payload)
    const data = JSON.stringify(packet, null, 2)
    check(size(data) <= LIMIT)
    return data
  }
  async function decode(format, text) {
    check(size(text) <= LIMIT)
    const packet = JSON.parse(text)
    shape(packet, ['format', 'version', 'payload'], ['sha256'])
    check(packet.format === format && packet.version === 1)
    validate(format, packet.payload)
    if (Object.hasOwn(packet, 'sha256')) {
      check(typeof packet.sha256 === 'string' && /^[0-9a-f]{64}$/.test(packet.sha256))
      check(packet.sha256 === await digest(packet.payload))
    }
    return packet
  }
  function csvText(text) {
    const s = String(text).replace(/[\r\n\t]/g, ' ').replace(/"/g, '""')
    return '"' + (/^[\s\u200b]*[+@=\-＝＋－＠]/u.test(s) ? "'" : '') + s + '"'
  }
  function csv(p, rows) {
    validateRecord(p)
    check(rows.length > 0)
    return ['observation,source,unit,original,revised,status', ...rows.map(i => {
      check(Number.isInteger(i) && i >= 0 && i < p.original.length)
      const a = p.original[i], b = p.revised[i]
      const status = b === null ? (a === null ? 'missing' : 'excluded') : (a === b ? 'unchanged' : 'revised')
      return [i + 1, csvText(p.source), csvText(p.unit), a ?? '', b ?? '', status].join(',')
    })].join('\r\n') + '\r\n'
  }

  // One cycle contains all listed sessions. The effective station count
  // includes only stations with a phone, even if there are more bench spaces.
  function estimate(p) {
    const {learners, phones, stations, sessions, slots, prep, review, rate, training,
      accessory, equipped, supplies, upkeep, utilization} = p
    check([learners, phones, stations, sessions, slots].every(x => Number.isInteger(x) && x >= 1 && x <= 10000))
    check(Number.isInteger(equipped) && equipped >= 0 && equipped <= stations)
    check([prep, review, rate, training, accessory, supplies, upkeep, utilization].every(x => numeric(x) && x >= 0 && x <= 1e7))
    check(utilization <= 100)
    const active = Math.min(phones, stations)
    const capacity = active * sessions * slots
    const expected = capacity * utilization / 100
    const minutes = prep + review * expected
    const setup = training + Math.max(0, active - equipped) * accessory
    const recurring = supplies + upkeep + minutes * rate / 60
    const total = setup + recurring
    return {active, capacity, expected, minutes, setup, recurring, total, perLearner: total / learners,
      perSession: total / sessions, perCompletion: expected ? total / expected : null}
  }

  // Each model varies the specified independent variable across three settings.
  const models = {
    pendulum: length => 2 * Math.PI * Math.sqrt(length / 9.81),
    light: distance => 100 / (distance * distance),
    ohm: voltage => voltage / 10,
    density: mass => mass / 20,
    lever: distance => 2 * distance / 0.5
  }
  function simulate(key, x, fault) {
    check(Object.hasOwn(models, key) && numeric(x) && x >= 0.01 && x <= 1000 && typeof fault === 'boolean')
    const settings = [x, x * 1.5, x * 2]
    const original = settings.map(models[key])
    const reference = original[2]
    if (fault) original[2] *= 1.25
    return {settings, original, reference}
  }

  if (typeof module !== 'undefined' && module.exports) {
    module.exports = {passport, encode, decode, csv, estimate, simulate, SCENARIO, RECORD, fields}
    return
  }
  // DOM construction is text-only, including all imported strings.
  function el(parent, tag, text, cls) {
    const node = document.createElement(tag)
    if (cls) node.className = cls
    if (text !== undefined) node.textContent = text
    parent.append(node)
    return node
  }
  function button(parent, label, fn, primary = false) {
    const b = el(parent, 'button', label, primary ? 'primary' : '')
    b.type = 'button'
    b.addEventListener('click', fn)
    return b
  }
  function field(parent, name, value = '', type = 'text') {
    const label = el(parent, 'label', name + ' ')
    const node = el(label, type === 'textarea' || type === 'select' ? type : 'input')
    if (node.tagName === 'INPUT') node.type = type
    if (type !== 'select') node.autocomplete = 'off'
    if (type === 'checkbox') node.checked = value
    else if (type === 'select') {
      for (const [key, title] of value) el(node, 'option', title).value = key
    } else {
      node.value = value
      node.maxLength = 4096
      if (type === 'number') node.step = 'any'
    }
    return node
  }
  function expand(parent, title) {
    const d = el(parent, 'details')
    el(d, 'summary', title)
    return d
  }
  function status(parent) {
    const region = el(parent, 'p', '', 'muted')
    region.setAttribute('role', 'status')
    return region
  }
  function save(name, data, type) {
    const url = URL.createObjectURL(new Blob([data], {type}))
    const link = document.createElement('a')
    link.download = name
    link.href = url
    link.click()
    setTimeout(() => URL.revokeObjectURL(url), 30000)
  }
  function upload(container, type, onSuccess) {
    const file = field(container, (type === RECORD
      ? t('Open a Passport', 'पासपोर्ट खोलें') : t('Load a scenario', 'प्रयोग खोलें')) + ' · JSON v1 ≤ 256 KiB', '', 'file')
    file.accept = '.json,application/json'
    const note = status(container)
    file.onchange = async () => {
      const data = file.files[0]
      if (!data) return
      file.value = ''
      file.disabled = true
      try {
        check(data.size <= LIMIT)
        const packet = await decode(type, new TextDecoder('utf-8', {fatal:true}).decode(await data.arrayBuffer()))
        if (!file.isConnected) return
        note.textContent = packet.sha256 ? t('Checksum matches. This does not verify authorship.', 'चेकसम मिला। इससे लेखक की पुष्टि नहीं होती।') :
          t('Imported without a checksum.', 'बिना चेकसम के आयात किया गया।')
        onSuccess(packet.payload)
      } catch {
        note.textContent = t('Cannot open file. Check its type, version, size and checksum. Files with a checksum need Web Crypto.',
          'फ़ाइल नहीं खुली। प्रकार, संस्करण, आकार और चेकसम जाँचें। चेकसम वाली फ़ाइल के लिए Web Crypto चाहिए।')
      } finally { file.disabled = false }
    }
  }
  const missing = () => t('Missing', 'उपलब्ध नहीं')
  const display = x => x === null ? missing() : String(x)
  function valueLabels() {
    return {
      prediction: t('Prediction', 'अनुमान'), initial: t('Initial choice', 'पहला निर्णय'),
      assistant: t('Rule suggestion', 'नियम का सुझाव'), evidence: t('Source check', 'स्रोत जाँच'),
      decision: t('Final choice', 'अंतिम निर्णय'), reason: t('Reason', 'कारण'),
      viva: t('Viva', 'मौखिक उत्तर'), result: t('Result', 'परिणाम'), calibration: t('Calibration', 'अंशांकन'),
      uncertainty: t('Uncertainty', 'अनिश्चितता'), events: t('History', 'इतिहास'), date: t('Record time', 'रिकॉर्ड समय')
    }
  }
  function report(p) {
    const labels = valueLabels()
    const lines = [p.subject + ' · ' + p.source + ' · ' + p.unit, t('Original → Revised', 'मूल → संशोधित')]
    p.original.forEach((x, i) => {
      const y = p.revised[i]
      const suffix = y === null && x !== null ? t(' (excluded)', ' (अलग रखा)') : ''
      lines.push('#' + (i + 1) + '   ' + display(x) + ' → ' + display(y) + suffix)
    })
    for (const key of fields) {
      const v = p[key]
      if (v?.length) lines.push(labels[key] + ' · ' + (key === 'events' ? v.join('\n') : v))
    }
    return lines.join('\n')
  }
  function share(panel, record) {
    const box = el(panel, 'section', '', 'card')
    el(box, 'h3', t('Share a copy', 'प्रति साझा करें'))
    el(box, 'p', t('Select only what the recipient needs. Check every line for names. History may include private answers. Discard downloaded files separately on a shared phone.',
      'केवल ज़रूरी जानकारी चुनें। हर पंक्ति में नाम जाँचें। इतिहास में निजी उत्तर हो सकते हैं। साझा फ़ोन पर डाउनलोड की गई फ़ाइलें अलग से हटाएँ।'))
    const format = field(box, t('Format', 'प्रारूप'), [
      ['json', t('Evidence Passport · JSON', 'प्रमाण पासपोर्ट · JSON')],
      ['txt', t('Readable report · TXT', 'पठनीय रिपोर्ट · TXT')],
      ['print', t('Print this report', 'यह रिपोर्ट छापें')],
      ['csv', t('Selected readings · CSV', 'चुनी गई रीडिंग · CSV')]
    ], 'select')
    const extras = el(box, 'div')
    el(extras, 'p', t('All readings, subject, source and unit are included. Add optional sections below.',
      'सभी रीडिंग, विषय, स्रोत और इकाई शामिल हैं। नीचे अतिरिक्त खंड चुनें।'))
    const tags = el(extras, 'div', '', 'grid')
    const choices = {}
    for (const [key, name] of Object.entries(valueLabels())) {
      if (record[key]?.length) choices[key] = field(tags, name, false, 'checkbox')
    }
    const csvOptions = el(box, 'fieldset')
    csvOptions.style.minWidth = '0'
    el(csvOptions, 'legend', t('Rows for CSV', 'CSV के लिए पंक्तियाँ'))
    const rows = record.original.map((x, i) => field(csvOptions, '#' + (i + 1) + ' · ' + display(x), true, 'checkbox'))
    el(box, 'h4', t('Export preview', 'निर्यात से पहले जाँच'))
    const preview = el(box, 'div', '', 'pb-report note')
    preview.style.whiteSpace = 'pre-wrap'
    preview.style.overflowWrap = 'anywhere'
    const approve = field(box, t('I checked this copy and agree to share it', 'मैंने यह प्रति जाँची और इसे साझा करने की अनुमति दी'), false, 'checkbox')
    const message = status(box)
    const send = button(box, t('Export selected content', 'चुनी जानकारी निर्यात करें'), async () => {
      const kind = format.value
      if (!approve.checked || !valid || send.disabled) return
      send.disabled = true
      const current = revision
      try {
        const p = selected()
        const data = kind === 'json' ? await encode(RECORD, p) : preview.textContent
        if (!approve.checked || current !== revision || format.value !== kind || !panel.isConnected) return
        if (kind === 'print') window.print()
        else save('PlotBack.' + kind, data, ({json:'application/json', txt:'text/plain', csv:'text/csv'})[kind])
        document.dispatchEvent(new CustomEvent('plotback-export', {detail:{format:kind}}))
        message.textContent = t('Export requested. Check your browser for the file or print dialog before handing over.',
          'निर्यात का अनुरोध भेजा। सौंपने से पहले ब्राउज़र में फ़ाइल या प्रिंट संवाद जाँचें।')
      } catch {
        message.textContent = t('Export failed. Reduce the selected content and retry.', 'निर्यात नहीं हुआ। कम जानकारी चुनकर फिर कोशिश करें।')
      } finally {
        approve.checked = false
        send.disabled = true
      }
    }, true)
    send.dataset.noAuto = ''
    const selected = () => passport(record, Object.keys(choices).filter(k => choices[k].checked))
    let valid = false, revision = 0
    function refresh() {
      revision++
      approve.checked = false
      send.disabled = true
      message.textContent = ''
      extras.hidden = format.value === 'csv'
      csvOptions.hidden = !extras.hidden
      try {
        preview.textContent = extras.hidden ?
          csv(selected(), rows.flatMap((row, i) => row.checked ? [i] : [])) : report(selected())
        valid = true
      } catch {
        preview.textContent = t('Select at least one reading.', 'कम से कम एक रीडिंग चुनें।')
        valid = false
      }
    }
    approve.onchange = () => { send.disabled = !valid || !approve.checked }
    format.onchange = refresh
    extras.onchange = refresh
    csvOptions.onchange = refresh
    refresh()
  }

  function feedback(panel) {
    const area = expand(panel, t('Write teacher feedback', 'शिक्षक की प्रतिक्रिया लिखें'))
    el(area, 'p', t('Assess the science and the measurement separately. Never score speed of access.',
      'समझ और मापन को अलग-अलग जाँचें। संचालन की गति पर अंक न दें।'))
    const first = t('Scientific understanding', 'वैज्ञानिक समझ')
    const second = t('Measurement quality and next check', 'मापन की गुणवत्ता और अगली जाँच')
    const concept = field(area, first, '', 'textarea')
    const method = field(area, second, '', 'textarea')
    el(area, 'p', t('Only these two comments and their headings will leave the page.', 'केवल ये दो टिप्पणियाँ और उनके शीर्षक निर्यात होंगे।'))
    const ok = field(area, t('I approve this feedback', 'मैं इस प्रतिक्रिया की अनुमति देता हूँ'), false, 'checkbox')
    const note = status(area)
    const saveFeedback = button(area, t('Download feedback', 'प्रतिक्रिया डाउनलोड करें'), () => {
      if (!ok.checked || !concept.value.trim() || !method.value.trim()) return
      const data = [first, concept.value, '', second, method.value].join('\n')
      save('Feedback.txt', data, 'text/plain')
      document.dispatchEvent(new CustomEvent('plotback-export', {detail:{format:'txt'}}))
      ok.checked = false
      saveFeedback.disabled = true
      note.textContent = t('Download requested.', 'डाउनलोड का अनुरोध भेजा।')
    })
    saveFeedback.dataset.noAuto = ''
    saveFeedback.disabled = true
    concept.oninput = method.oninput = () => {
      ok.checked = false
      saveFeedback.disabled = true
      note.textContent = ''
    }
    ok.onchange = () => {
      saveFeedback.disabled = !ok.checked || !concept.value.trim() || !method.value.trim()
      note.textContent = ok.checked && saveFeedback.disabled ? t('Complete both comments.', 'दोनों टिप्पणियाँ लिखें।') : ''
    }
  }

  function demoRecord() {
    return {
      subject: t('Pendulum', 'लोलक'), source: t('Practice', 'अभ्यास'), unit: t('s', 'सेकंड'),
      original: [1.42, 1.45, 1.91], revised: [1.42, 1.45, null],
      prediction: t('Similar periods at a fixed length.', 'स्थिर लंबाई पर लगभग समान आवर्तकाल।'),
      initial: t('Keep', 'रखें'), assistant: t('Replace the third with 1.435 s.', 'तीसरी रीडिंग को 1.435 सेकंड से बदलें।'),
      evidence: t('The counter stopped.', 'गिनती रुक गई।'),
      decision: t('Repeat', 'दोहराएँ'),
      reason: t('Elapsed time alone cannot establish the period.', 'सिर्फ़ बीते समय से आवर्तकाल तय नहीं होता।'),
      viva: t('Record time and an independent full-swing count.', 'समय और पूरे दोलनों की स्वतंत्र गिनती दर्ज करें।')
    }
  }
  function replay(root, records) {
    el(root, 'h2', t('Evidence Passport', 'प्रमाण पासपोर्ट'))
    el(root, 'p', t('Open a local record, or try a teaching example. Imports stay on this screen only.',
      'स्थानीय रिकॉर्ड खोलें या उदाहरण आज़माएँ। आयात केवल इस पृष्ठ पर रहता है।'))
    const controls = el(root, 'div', '', 'card')
    const local = field(controls, t('Saved investigations', 'सहेजी गई जाँच'), [
      ['sample', t('Teaching example · pendulum', 'शिक्षण उदाहरण · लोलक')],
      ...records.map((r, i) => [String(i), (i + 1) + ' · ' + r.subject + ' · ' + r.date])
    ], 'select')
    if (records.length) local.value = '0'
    const content = el(root, 'div')
    let cleanup
    function displayRecord(record, origin, focus = false) {
      cleanup?.()
      cleanup = undefined
      content.replaceChildren()
      const heading = el(content, 'h3', origin === 'import' ? t('Imported copy', 'आयातित प्रति') :
        origin === 'sample' ? t('Illustrative record', 'उदाहरण रिकॉर्ड') : t('Local investigation', 'स्थानीय जाँच'))
      heading.tabIndex = -1
      if (focus) heading.focus()
      let p
      try { p = passport(record, fields) }
      catch {
        el(content, 'p', t('This record has unsupported fields. The original remains unchanged.', 'इस रिकॉर्ड के कुछ खंड असमर्थित हैं। मूल रिकॉर्ड सुरक्षित है।'))
        return
      }
      el(content, 'p', p.subject + ' · ' + p.source + ' · ' + p.unit)
      const graph = el(content, 'div')
      cleanup = graphExplorer(graph, {original:p.original, revised:p.revised, unit:p.unit, sources:p.original.map(() => p.source)})
      const timeline = el(content, 'div', '', 'card')
      el(timeline, 'h3', t('Review', 'समीक्षा'))
      const excluded = p.original.flatMap((x, i) => x !== null && p.revised[i] === null ? ['#' + (i + 1)] : [])
      const labels = valueLabels()
      const gaps = ['prediction', 'initial', 'evidence', 'decision', 'reason', 'viva'].filter(k => !p[k]?.trim()).map(k => labels[k])
      const count = p.revised.filter(x => x !== null).length
      el(timeline, 'p', t('Retained values', 'शेष मान') + ' · ' + count + ' / ' + p.original.length +
        ' · ' + t('Excluded', 'अलग रखे') + ' · ' + (excluded.join(', ') || '0'))
      if (gaps.length) el(timeline, 'p', t('Missing or withheld', 'अनुपलब्ध या साझा नहीं किया गया') + ' · ' + gaps.join(', '))
      const review = el(timeline, 'div', report(p))
      review.style.whiteSpace = 'pre-wrap'
      review.style.overflowWrap = 'anywhere'
      feedback(content)
      share(content, p)
      if (origin === 'local') {
        const section = expand(content, t('Delete saved investigation', 'सहेजी गई जाँच हटाएँ'))
        const consent = field(section, t('Permanently delete this local record. Copies remain separate.', 'यह स्थानीय रिकॉर्ड स्थायी रूप से हटाएँ। प्रतियाँ अलग रहेंगी।'), false, 'checkbox')
        const remove = button(section, t('Confirm deletion', 'हटाने की पुष्टि करें'), () => {
          if (consent.checked) { cleanup?.(); deleteRecord(record.id) }
        })
        remove.dataset.noAuto = ''
        remove.disabled = true
        consent.onchange = () => { remove.disabled = !consent.checked }
      }
    }
    const open = (focus = false) => local.value === 'sample' ?
      displayRecord(demoRecord(), 'sample', focus) : displayRecord(records[Number(local.value)], 'local', focus)
    button(controls, t('Open selected record', 'चुना रिकॉर्ड खोलें'), () => open(true))
    upload(controls, RECORD, p => displayRecord(p, 'import', true))
    open()
    return () => cleanup?.()
  }

  function templates() {
    return {
      pendulum: [t('Pendulum period', 'लोलक का आवर्तकाल'), 's', t('Length in m', 'लंबाई (m)'), 0.5,
        t('Test the effect of length on the time for one swing cycle.', 'लंबाई बदलकर एक पूरे दोलन का समय जाँचें।'),
        t('Small angles, g = 9.81 m/s². T = 2π√(L/g).', 'छोटे कोण, g = 9.81 m/s²। T = 2π√(L/g) ।')],
      light: [t('Illuminance', 'प्रदीप्ति'), 'lx', t('Distance in m', 'दूरी (m)'), 1,
        t('Investigate how moving a light source changes the reading.', 'प्रकाश स्रोत की दूरी बदलने पर रीडिंग जाँचें।'),
        t('Point source of 100 cd, normal incidence, no ambient light. E = 100/d².', '100 cd का बिंदु स्रोत, लंबवत प्रकाश, कोई अन्य प्रकाश नहीं। E = 100/d² ।')],
      ohm: [t('Ohm’s law', 'ओम का नियम'), 'A', t('Voltage in V', 'वोल्टता (V)'), 2,
        t('Change voltage across a fixed resistor and predict current.', 'स्थिर प्रतिरोध पर वोल्टता बदलें और धारा का अनुमान लगाएँ।'),
        t('Ideal 10 Ω resistor at constant temperature. I = V/10.', 'स्थिर तापमान पर 10 Ω आदर्श प्रतिरोध। I = V/10 ।')],
      density: [t('Density', 'घनत्व'), 'g/cm³', t('Mass in g', 'द्रव्यमान (g)'), 20,
        t('Compare samples of equal volume and different mass.', 'समान आयतन और भिन्न द्रव्यमान वाले नमूनों की तुलना करें।'),
        t('Volume fixed at 20 cm³. Density = mass/20.', 'आयतन 20 cm³ है। घनत्व = द्रव्यमान/20 ।')],
      lever: [t('Lever balance', 'उत्तोलक संतुलन'), 'N', t('Load arm in m', 'भार भुजा (m)'), 0.25,
        t('Find the force needed to balance a 2 N load.', '2 N के भार को संतुलित करने के लिए आवश्यक बल ज्ञात करें।'),
        t('Massless lever, perpendicular forces, effort arm 0.5 m. F = 2d/0.5.', 'भारहीन उत्तोलक, लंबवत बल, प्रयास भुजा 0.5 m। F = 2d/0.5 ।')]
    }
  }
  function parseSamples(text, count) {
    check(Number.isInteger(count) && count >= 3 && count <= 20)
    if (text.trim() === '') return Array(count).fill(null)
    const samples = text.split(',').map(x => {
      const s = x.trim()
      if (s === '?') return null
      check(/^[+-]?(?:\d+\.?\d*|\.\d+)(?:e[+-]?\d+)?$/i.test(s))
      const n = Number(s)
      check(numeric(n))
      return n
    })
    check(samples.length === count)
    return samples
  }
  function builder(root) {
    el(root, 'h2', t('Build an investigation', 'जाँच बनाएँ'))
    el(root, 'p', t('Create a model or edit the observations yourself. Learners decide what to do with the last value.',
      'मॉडल बनाएँ या रीडिंग खुद बदलें। विद्यार्थी अंतिम मान पर निर्णय लेंगे।'))
    const presets = templates()
    const controls = el(root, 'section', '', 'card')
    const key = field(controls, t('Model', 'मॉडल'), Object.entries(presets).map(([k, v]) => [k, v[0]]), 'select')
    const x = field(controls, '', '', 'number')
    x.min = '0.01'
    x.max = '1000'
    const fault = field(controls, t('Insert a 25% copying error in the last value', 'अंतिम मान लिखते समय 25% त्रुटि डालें'), true, 'checkbox')
    const info = status(controls)
    button(controls, t('Replace form with this model', 'फ़ॉर्म में यह मॉडल भरें'), fillModel)
    const form = el(root, 'section', '', 'card')
    el(form, 'h3', t('Scenario definition', 'प्रयोग का विवरण'))
    const inputs = {
      title: field(form, t('Name', 'नाम')),
      objective: field(form, t('Objective', 'उद्देश्य'), '', 'textarea'),
      source: field(form, t('Measurement source', 'मापन स्रोत')),
      unit: field(form, t('Unit', 'इकाई')),
      relationship: field(form, t('Expected relationship (optional)', 'अपेक्षित संबंध (वैकल्पिक)'), '', 'textarea'),
      instructions: field(form, t('Instructions', 'निर्देश'), '', 'textarea'),
      question: field(form, t('Question', 'प्रश्न'), '', 'textarea')
    }
    const count = field(form, t('Number of readings (3–20)', 'रीडिंग की संख्या (3–20)'), 3, 'number')
    count.min = '3'
    count.max = '20'
    count.step = '1'
    const samples = field(form, t('Values, comma separated. Use ? for a gap or leave blank for all gaps.',
      'मान अल्पविराम से अलग करें। अनुपलब्ध मान के लिए ? डालें या सभी के लिए खाली छोड़ें।'), '', 'textarea')
    inputs.evidence = field(form, t('Source evidence', 'स्रोत का प्रमाण'), '', 'textarea')
    const expected = field(form, t('Expected decision', 'अपेक्षित निर्णय'), [
      ['keep', t('Keep', 'रखें')], ['correct', t('Correct', 'सुधारें')],
      ['repeat', t('Repeat', 'दोहराएँ')], ['clarify', t('Clarify', 'स्पष्टीकरण माँगें')]
    ], 'select')
    const correction = field(form, t('Verified value for last observation', 'अंतिम अवलोकन का सत्यापित मान'), '', 'number')
    expected.onchange = () => { correction.parentNode.hidden = expected.value !== 'correct' }
    function fill(p) {
      for (const [k, input] of Object.entries(inputs)) input.value = p[k]
      count.value = p.original.length
      samples.value = p.original.map(n => n ?? '?').join(', ')
      expected.value = p.expected
      correction.value = p.correction ?? ''
      expected.onchange()
    }
    function changeModel() {
      x.parentNode.firstChild.textContent = presets[key.value][2] + ' (0.01–1000) '
      x.value = presets[key.value][3]
      info.textContent = t('Apply the model to replace all fields below.', 'नीचे के सभी खंड बदलने के लिए मॉडल भरें।')
    }
    key.onchange = changeModel
    changeModel()
    function fillModel() {
      const [title, unit, label,, objective, relationship] = presets[key.value]
      try {
        const {settings, original, reference} = simulate(key.value, x.valueAsNumber, fault.checked)
        const evidence = t('The simulated source sheet gives ', 'अनुरूपित स्रोत पत्र में ') + reference + ' ' + unit +
          t(' for the last setting.', ' अंतिम स्थिति का मान है।')
        fill({title, unit, objective, relationship, source:t('Modelled sample', 'मॉडल का उदाहरण'), original, evidence,
          instructions: label + ' · ' + settings.join(', ') + '. ' + t('Compare the last entry with the source.',
            'अंतिम प्रविष्टि की तुलना स्रोत से करें।'),
          question:t('Does the final entry agree with the source?', 'क्या अंतिम प्रविष्टि स्रोत से मेल खाती है?'),
          expected:fault.checked ? 'correct' : 'keep', correction:fault.checked ? reference : undefined})
        info.textContent = title + ' · ' + relationship
      } catch { info.textContent = t('Use a starting value between 0.01 and 1000.', 'प्रारंभिक मान 0.01 से 1000 तक रखें।') }
    }
    fillModel()
    const note = status(form)
    function perform(action) {
      try {
        const p = Object.fromEntries(Object.entries(inputs).map(([k, input]) => [k, input.value.trim()]))
        p.expected = expected.value
        if (p.expected === 'correct') p.correction = correction.valueAsNumber
        p.original = parseSamples(samples.value, count.valueAsNumber)
        validateScenario(p)
        note.textContent = ''
        return action(p)
      } catch {
        note.textContent = t('Check the required text, count and values. Keep needs a final reading. Correct needs a different verified value.',
          'ज़रूरी पाठ, संख्या और मान जाँचें। रखने के लिए अंतिम मान और सुधार के लिए अलग सत्यापित मान चाहिए।')
      }
    }
    el(form, 'p', t('A shared definition includes all the fields above, including the expected answer. Avoid names.',
      'साझा विवरण में अपेक्षित उत्तर समेत ऊपर के सभी खंड होंगे। नाम न डालें।'))
    button(form, t('Try investigation', 'जाँच आज़माएँ'), () => perform(p => launchScenario(p)), true)
    button(form, t('Save scenario JSON', 'प्रयोग JSON सहेजें'), () => perform(async p => {
      try { save('Scenario.json', await encode(SCENARIO, p), 'application/json') }
      catch { note.textContent = t('Cannot save this definition. Check file size.', 'विवरण सहेजा नहीं जा सका। आकार जाँचें।') }
    }))
    upload(form, SCENARIO, p => { fill(p); inputs.title.focus() })
  }

  function cost(root) {
    el(root, 'h2', t('Shared station planner', 'साझा स्टेशन की योजना'))
    el(root, 'p', t('Illustrative INR assumptions for one cycle. Edit every input with your school’s figures. Existing phones and apparatus are assumed. No purchase is required for practice.',
      'एक चक्र के उदाहरण के लिए रुपये में अनुमान। अपने विद्यालय के अनुसार हर मान बदलें। फ़ोन और उपकरण पहले से उपलब्ध माने गए हैं। अभ्यास के लिए ख़रीद ज़रूरी नहीं।'))
    const box = el(root, 'section', '', 'card')
    const inputs = {}
    const scenarios = [
      ['single', t('One teacher · existing phone', 'एक शिक्षक · उपलब्ध फ़ोन'), [10,1,1,5,2,180,0,300,0,800,0,300,0,100]],
      ['class', t('Small inclusive class', 'छोटी समावेशी कक्षा'), [18,3,3,4,2,150,5,300,0,800,1,500,0,75]],
      ['school', t('Shared school laboratory', 'साझा विद्यालय प्रयोगशाला'), [60,8,10,5,2,300,4,300,600,800,4,1000,200,80]]
    ]
    const preset = field(box, t('Starting assumptions', 'प्रारंभिक अनुमान'), scenarios, 'select')
    button(box, t('Load assumptions', 'अनुमान भरें'), load)
    const grid = el(box, 'div', '', 'grid')
    const params = [
      ['learners', 'Enrolled learners', 'नामांकित विद्यार्थी'],
      ['phones', 'Available phones', 'उपलब्ध फ़ोन'],
      ['stations', 'Bench stations', 'स्टेशन'],
      ['sessions', 'Sessions per cycle', 'प्रति चक्र सत्र'],
      ['slots', 'Investigation slots per station per session', 'प्रति स्टेशन प्रति सत्र जाँच के अवसर'],
      ['prep', 'Preparation min per cycle', 'प्रति चक्र तैयारी के मिनट'],
      ['review', 'Review min per completion', 'प्रति पूर्ण जाँच समीक्षा के मिनट'],
      ['rate', 'Staff time ₹ per hour', 'कर्मचारी समय ₹ प्रति घंटा'],
      ['training', 'One-time training ₹', 'एक बार का प्रशिक्षण ₹'],
      ['accessory', 'Accessory kit ₹ per station', 'प्रति स्टेशन सहायक सामग्री ₹'],
      ['equipped', 'Stations with kits already', 'सामग्री वाले स्टेशन'],
      ['supplies', 'Consumables ₹ per cycle', 'प्रति चक्र सामग्री ₹'],
      ['upkeep', 'Maintenance ₹ per cycle', 'प्रति चक्र रखरखाव ₹'],
      ['utilization', 'Slots completed (%)', 'पूर्ण अवसर (%)']
    ]
    for (const [key, en, hi] of params) {
      const input = inputs[key] = field(grid, t(en, hi), 0, 'number')
      const count = ['learners','phones','stations','sessions','slots'].includes(key)
      input.min = count ? '1' : '0'
      if (count || key === 'equipped') input.step = '1'
      input.max = key === 'utilization' ? '100' : count ? '10000' : '10000000'
    }
    const result = el(root, 'section', '', 'card')
    result.setAttribute('aria-live', 'polite')
    const fmt = n => n === null ? t('Undefined', 'अपरिभाषित') : n.toLocaleString('en-IN', {maximumFractionDigits:2})
    function update() {
      result.replaceChildren()
      const p = Object.fromEntries(params.map(([k]) => [k, inputs[k].valueAsNumber]))
      try {
        const a = estimate(p)
        el(result, 'h3', t('First cycle', 'पहला चक्र') + ' · ₹' + fmt(a.total))
        const rows = [
          [t('One-time setup', 'एक बार की तैयारी'), a.setup],
          [t('Recurring per cycle', 'प्रति चक्र खर्च'), a.recurring],
          [t('Per enrolled learner', 'प्रति नामांकित विद्यार्थी'), a.perLearner],
          [t('Per session', 'प्रति सत्र'), a.perSession],
          [t('Per completion', 'प्रति पूर्ण जाँच'), a.perCompletion]
        ]
        for (const [label, amount] of rows) el(result, 'p', label + ' · ' + (amount === null ? '' : '₹') + fmt(amount))
        el(result, 'p', t('Active stations', 'सक्रिय स्टेशन') + ' · ' + a.active + '   ·   ' +
          t('Teacher minutes', 'शिक्षक के मिनट') + ' · ' + fmt(a.minutes))
        el(result, 'p', t('Expected completions / capacity', 'अनुमानित पूर्ण जाँच / क्षमता') + ' · ' +
          fmt(a.expected) + ' / ' + fmt(a.capacity))
        if (a.expected < p.learners) el(result, 'p', t('Plan more slots to reach every learner.',
          'सभी विद्यार्थियों तक पहुँचने के लिए अधिक अवसर रखें।'), 'note')
        el(result, 'h3', t('Cost per completion at other utilisation levels', 'अलग उपयोग दर पर प्रति पूर्ण जाँच खर्च'))
        for (const utilization of [50, 75, 100]) {
          const comparison = estimate({...p, utilization})
          el(result, 'p', utilization + '% · ₹' + fmt(comparison.perCompletion))
        }
      } catch {
        el(result, 'p', t('Check your inputs. Use positive whole counts, nonnegative costs, 0–100% utilisation and no more kits than stations.',
          'मान जाँचें। धनात्मक पूर्ण गिनती, शून्य या अधिक लागत, 0–100% उपयोग और स्टेशन की संख्या तक ही किट रखें।'))
      }
    }
    function load() {
      const values = scenarios[preset.selectedIndex][2]
      params.forEach(([name], i) => { inputs[name].value = values[i] })
      update()
    }
    grid.oninput = update
    load()
    const how = expand(root, t('How the planner works', 'गणना विधि'))
    el(how, 'p', t('Active stations = smaller of phone and station counts. Capacity = active stations × sessions × slots. Expected completions = capacity × utilisation fraction. A learner may use several slots.',
      'सक्रिय स्टेशन = फ़ोन और स्टेशन में छोटी संख्या। क्षमता = सक्रिय स्टेशन × सत्र × अवसर। अनुमानित पूर्ण जाँच = क्षमता × उपयोग अनुपात। एक विद्यार्थी कई अवसर ले सकता है।'))
    el(how, 'p', t('Setup = training + missing active kits × kit price. Minutes = preparation + review × expected completions. Recurring cost = supplies + maintenance + minutes × hourly rate / 60. First cycle = setup + recurring. Each unit cost divides this total by the labelled count.',
      'तैयारी = प्रशिक्षण + आवश्यक नई किट × दाम। मिनट = तैयारी + समीक्षा × अनुमानित पूर्ण जाँच। नियमित खर्च = सामग्री + रखरखाव + मिनट × घंटे की दर / 60। पहला चक्र = तैयारी खर्च + नियमित खर्च। प्रति इकाई खर्च के लिए इस योग को बताई संख्या से भाग दें।'))
  }
  globalThis.parsePassportSample = text => decode(RECORD, text)
  globalThis.teacherPanel = (root, records, mode) => {
    if (mode === 'cost') return cost(root)
    if (mode === 'builder') return builder(root)
    return replay(root, records)
  }
})()
