// Local instruments. Absolute event timestamps never span two timing runs.
(() => {
  'use strict';
  const finite = x => Number.isFinite(x) && Math.abs(x) <= 1e12;
  const countOK = n => Number.isInteger(n) && n > 0 && n <= 10000;
  const fmt = x => Number.isFinite(x) ? String(+x.toPrecision(6)) : '—';
  function number(text) {
    const s = text.trim();
    return /^[+-]?(?:\d+\.?\d*|\.\d+)(?:e[+-]?\d+)?$/i.test(s) && finite(+s) ? +s : NaN;
  }
  // Center first to avoid reporting noise from repeated identical readings.
  const mean = xs => xs.length ? xs[0] + xs.reduce((a,b) => a+(b-xs[0]),0) / xs.length : NaN;
  const median = xs => {
    const ys = [...xs].sort((a,b) => a-b);
    return mean([ys[Math.floor((ys.length-1)/2)], ys[Math.floor(ys.length/2)]]);
  };
  function period(seconds, n) {
    if (!finite(seconds) || seconds <= 0 || !countOK(n) || seconds/n <= 0) throw Error('interval');
    return seconds / n;
  }
  function timing(intervals) {
    const periods = intervals.map(([a,b,n]) => {
      if (!finite(a) || !finite(b) || a < 0) throw Error('timestamp');
      return period((b-a)/1000, n);
    });
    const swings = intervals.reduce((s,row) => s+row[2], 0);
    const seconds = intervals.reduce((s,[a,b]) => s+(b-a)/1000, 0);
    const typical = median(periods);
    // These flags are prompts to inspect the source, never automatic edits.
    const flags = periods.map(x => x < 0.15 || x < typical * 0.65 ? -1 :
      x > typical * 1.6 ? 1 : 0);
    return {periods, swings, seconds, average:swings ? seconds / swings : null, flags};
  }
  function signal(samples) {
    if (samples.length < 2) throw Error('samples');
    const gaps = samples.slice(1).map(([ts],i) => ts - samples[i][0]);
    if (!gaps.every(g => finite(g) && g > 0) ||
      !samples.every(row => row.length === 4 && row.every(finite))) throw Error('sensor');
    const values = samples.map(([,x,y,z]) => Math.hypot(x,y,z));
    if (!values.every(finite)) throw Error('range');
    const center = mean(values);
    const typical = median(gaps);
    const vector = [1,2,3].map(i => mean(samples.map(row => row[i])));
    return {values, vector, center, rate:1000/mean(gaps),
      sd:Math.sqrt(mean(values.map(x => (x-center)**2))),
      gapCount:gaps.filter(x => x > typical*1.8).length};
  }
  function angle(a,b) {
    const scale = Math.hypot(...a) * Math.hypot(...b);
    if (scale < 1e-8) return null;
    const cosine = a.reduce((s,x,i) => s+x*b[i],0) / scale;
    return Math.acos(Math.min(1,Math.max(-1,cosine))) * 180/Math.PI;
  }
  function calibrate(raw, zero, factor, ref, uRef, uRaw) {
    if (![raw,zero,factor,ref].every(finite) || factor <= 0 ||
        ![uRef,uRaw].every(x => x===null || (finite(x) && x>=0))) throw Error('calibration');
    const corrected = (raw-zero)*factor;
    if (!finite(corrected)) throw Error('range');
    const delta = corrected - ref;
    const u = uRef===null || uRaw===null ? null : Math.hypot(uRef, uRaw*factor);
    return {corrected, delta, u, check:u===null ? null : Math.abs(delta)>2*u};
  }

  const fields = ['id','time_s','value','unit','source','calibration','confirmation','note'];
  function cells(s) {
    // One observation per physical line. Support doubled quotes and quoted commas.
    const pattern = /(?:"((?:[^"]|"")*)"|([^,"]*))(,|$)/y;
    const result = [];
    for (;;) {
      const match = pattern.exec(s);
      if (!match || result.length >= fields.length) throw Error('csv');
      result.push((match[1]?.replaceAll('""','"') ?? match[2]).trim());
      if (!match[3]) return result;
    }
  }
  function parseCSV(text) {
    if (text.length > 3500 || /[\x00-\x08\x0b\x0c\x0e-\x1f\x7f\u202a-\u202e\u2066-\u2069]/.test(text)) throw Error('size');
    const [header, ...lines] = text.trim().split(/\r?\n/);
    const names = cells(header);
    if (!lines.length || lines.length>100 || names.length<5 ||
        names.some((name,i) => name!==fields[i])) throw Error('header');
    const ids = new Set();
    let unit, last = -1;
    const rows = lines.map(line => {
      const row = cells(line);
      const [id,ts,x,u,source] = row;
      const value = x ? number(x) : null;
      const time = ts ? number(ts) : null;
      if (row.length!==names.length || !id || ids.has(id) || !source || !u || u.length>20 ||
          row.some(cell => cell.length > 250) || (unit && u!==unit) ||
          (time!==null && (!finite(time) || time<=last || time<0)) ||
          (value!==null && (!finite(value) || (u==='s' && value<=0) || (u==='lx' && value<0))))
        throw Error('row');
      ids.add(id);
      if (time!==null) last = time;
      unit = u;
      return {value, time, row};
    });
    if (!rows.some(r => r.value!==null)) throw Error('missing');
    return {unit,rows};
  }
  if (typeof module !== 'undefined' && module.exports) {
    module.exports = {timing, signal, angle, calibrate, parseCSV, period, number};
    return;
  }

  const key = 'pb-measure-v1';
  const fresh = () => ({rows:[], steps:[false,false,false], manual:[], history:[], unit:'s'});
  let draft = fresh();
  globalThis.clearMeasureDraft = () => {
    draft = fresh();
    try { localStorage.removeItem(key); } catch {}
  };
  const sample = fields.join(',')+'\nP1,0,120,lx,practice,,,window\nP2,2,56,lx,practice,,,shade\nP3,4,118,lx,practice,,,window';
  globalThis.measurePanel = root => {
    let active = true, start = null, run = [], cancelSensor, stopPlot;
    let {base, packet} = draft;
    let speech;
    const id = name => root.querySelector('#inst-'+name);
    const click = (name,fn) => {id(name).onclick = fn;};
    const txt = (name,value) => {id(name).textContent = value;};
    const status = name => '<p role="status" id="inst-'+name+'"></p>';
    const button = (name,label,primary=false) => '<button type="button" id="inst-'+name+'"'+(primary?' class="primary"':'')+'>'+label+'</button>';
    const field = (name,label,value='',mode='decimal') =>
      '<label>'+label+'<input id="inst-'+name+'" inputmode="'+mode+'" value="'+value+'" maxlength="32"></label>';
    const bad = () => t('Check the numbers and units. No changes saved.','संख्या और इकाई जाँचें। बदलाव सहेजा नहीं गया।');
    const setup = [
      t('Set the phone on a stable surface clear of the swing. Never attach it to the bob.','फ़ोन को झूले से दूर स्थिर सतह पर रखें। फ़ोन को लोलक से कभी न बाँधें।'),
      t('Check the zero or a known reference. Use a small release angle.','शून्य या ज्ञात मान से जाँचें। छोटे कोण से छोड़ें।'),
      t('Use a safe sound cue or a partner’s signal. Count returns to the same point and direction.','सुरक्षित ध्वनि या साथी के संकेत पर गिनें। एक ही बिंदु और दिशा में वापसी गिनें।')
    ];
    const hasMotion = !!window.DeviceMotionEvent, hasLux = !!window.AmbientLightSensor;
    root.innerHTML = `
      <h2>${t('Measure a real experiment','वास्तविक प्रयोग मापें')}</h2>
      <p>${t('Choose a timer, enter readings or import a file. Only your observations appear here.','घड़ी चुनें, माप भरें या फ़ाइल लाएँ। यहाँ आपके ही माप दिखेंगे।')}</p>
      <details class="card"><summary>${t('Set up a pendulum','लोलक की तैयारी')}</summary>
      ${setup.map((s,i)=>'<label><input type="checkbox" id="inst-step'+i+'">'+(i+1)+'. '+s+'</label>').join('<br>')}
      ${status('ready')}</details>
      <section class="card">
      <h3>${t('Time full swings','पूरे दोलनों का समय')}</h3>
      <p>${t('Start at a reference crossing. Mark each full swing or a batch. Pause discards only the unfinished interval.','संदर्भ बिंदु पर शुरू करें। हर पूरा दोलन या कई एक साथ दर्ज करें। रोकने पर सिर्फ़ अधूरा अंतराल हटता है।')}</p>
      <div class="row">${button('start',t('Start timing','समय शुरू करें'))}${button('mark',t('Mark one swing','एक दोलन दर्ज करें'),true)}${button('pause',t('Pause','रोकें'))}</div>
      <p id="inst-running" class="note" hidden>${t('Timing in progress','समय मापन जारी है')}</p>
      ${status('time')}
      <div class="row">${field('n',t('Batch size (1–10000)','समूह में दोलन (1–10000)'),'10','numeric')}${button('batch',t('Mark batch','समूह दर्ज करें'))}</div>
      <div class="row">${button('undo',t('Undo last mark','पिछला चिह्न हटाएँ'))}${button('finish',t('Finish timing','समय समाप्त करें'))}${button('listen',t('Hear average','औसत सुनें'))}</div>
      <p id="inst-avg"></p>
      <details><summary>${t('Inspect intervals','अंतराल जाँचें')}</summary>
      <p>${t('N marks including the start give N−1 intervals per run. Timestamps use a monotonic clock in ms. Each difference gives elapsed time. Reaction delay at either end can affect timing. Time more cycles to reduce its effect per swing.','शुरुआत सहित N चिह्नों से हर बार N−1 अंतराल मिलते हैं। घड़ी की रीडिंग मिलीसेकंड में हैं। अंतर से बीता समय मिलता है। प्रतिक्रिया की देरी का असर घटाने के लिए कई दोलन मापें।')}</p>
      <ol id="inst-list"></ol></details>
      <div class="row">${button('analyze',t('Investigate timed swings','समय की जाँच करें'),true)}${button('clear',t('Clear timer','घड़ी साफ़ करें'))}</div>
      </section>
      <details class="card"><summary>${t('Enter time, count or lux manually','समय, गिनती या लक्स भरें')}</summary>
      <label>${t('Measurement','माप')}<select id="inst-unit"><option value="s">${t('Period (s)','आवर्तकाल (s)')}</option><option value="lx">${t('Illuminance (lx)','प्रदीप्ति (lx)')}</option></select></label>
      <div class="grid">${field('duration',t('Elapsed seconds','बीता समय सेकंड में'))}${field('cycles',t('Full swings','पूरे दोलन'),'10','numeric')}${field('lux',t('Lux (0 or more)','लक्स (0 या अधिक)'))}</div>
      <div class="row">${button('add',t('Add observation','माप जोड़ें'))}${button('remove',t('Undo entry','प्रविष्टि हटाएँ'))}${button('manual',t('Investigate entries','प्रविष्टियाँ जाँचें'),true)}</div>
      ${status('entered')}</details>
      <details class="card"><summary>${t('Import measurement CSV','माप CSV से लाएँ')}</summary>
      <p>${t('One unit and one observation per line. Include the first five columns, then optional columns in order. Leave unknown time or missing value blank. Use increasing seconds. Up to 100 rows, 3500 characters.','एक इकाई और हर पंक्ति में एक माप। पहले पाँच कॉलम और फिर वैकल्पिक कॉलम क्रम में रखें। अज्ञात समय या अनुपलब्ध मान खाली रखें। समय सेकंड में बढ़ता हो। अधिकतम 100 पंक्तियाँ, 3500 अक्षर।')}</p>
      <code style="overflow-wrap:anywhere">${fields.join(',')}</code>
      <label>${t('Choose CSV','CSV चुनें')}<input type="file" accept=".csv,text/csv" id="inst-file"></label>
      <label>${t('CSV text','CSV पाठ')}<textarea rows="5" id="inst-csv" maxlength="3500"></textarea></label>
      <div class="row">${button('example',t('Load practice CSV','अभ्यास CSV भरें'))}${button('preview',t('Check file','फ़ाइल जाँचें'))}${button('use',t('Investigate CSV','CSV जाँच शुरू करें'),true)}</div>
      <a href="data:text/csv;charset=utf-8,${encodeURIComponent(sample)}" download="PlotBack-practice-light.csv">${t('Download practice CSV','अभ्यास CSV डाउनलोड करें')}</a>
      ${status('import')}</details>
      <details class="card"><summary>${t('Calibrate and compare sources','अंशांकन और स्रोत तुलना')}</summary>
      <p>${t('Use the same unit throughout. Compare (reading − zero) × scale with an independent reference. Leave unknown standard uncertainties blank.','एक ही इकाई रखें। (माप − शून्य) × गुणक की तुलना स्वतंत्र संदर्भ से करें। अज्ञात मानक अनिश्चितता खाली रखें।')}</p>
      <div class="grid">${field('calunit',t('Unit','इकाई'),'s','text')}${field('raw',t('Instrument reading','यंत्र का माप'))}${field('ref',t('Independent reference','स्वतंत्र संदर्भ'))}${field('zero',t('Zero offset','शून्य विचलन'),'0')}${field('factor',t('Scale factor','गुणक'),'1')}${field('uRaw',t('Reading uncertainty','माप की अनिश्चितता'))}${field('uRef',t('Reference uncertainty','संदर्भ अनिश्चितता'))}</div>
      ${button('cal',t('Compare readings','मापों की तुलना करें'))}${status('result')}
      <p>${t('The two-standard-uncertainty check assumes independent errors and fixed offset and scale. Inspect reaction delay, calibration and missed counts before trusting either source. Original data stays unchanged.','दो मानक अनिश्चितता की जाँच में स्वतंत्र त्रुटियाँ, निश्चित शून्य और गुणक माने हैं। प्रतिक्रिया की देरी, अंशांकन और छूटी गिनती जाँचें। मूल माप नहीं बदलते।')}</p>
      <ol id="inst-history"></ol>
      <label><input type="checkbox" id="inst-attach"> ${t('Attach the latest check to this investigation if the unit matches. Do not apply the correction.','इकाई मिलने पर नवीनतम जाँच को इस प्रयोग से जोड़ें। सुधार लागू न करें।')}</label>
      </details>
      <details class="card"><summary>${t('Measure phone stability or light','फ़ोन की स्थिरता या रोशनी मापें')}</summary>
      <p>${t('Keep the phone flat and still. Capture a baseline, then repeat to check tilt and noise. Motion measures the phone, not the pendulum. Light readings depend on sensor placement.','फ़ोन सपाट और स्थिर रखें। आधार माप लें, फिर झुकाव और शोर जाँचने के लिए दोहराएँ। गति फ़ोन की है, लोलक की नहीं। प्रकाश का माप सेंसर की स्थिति पर निर्भर है।')}</p>
      <div class="row">${button('base',t('Capture baseline','आधार माप लें'))}${button('motion',t('Check motion','गति जाँचें'))}${button('light',t('Read light','प्रकाश मापें'))}${button('stop',t('Stop capture','माप रोकें'))}</div>
      <p id="inst-support"></p>${status('sensor')}${status('spokenSensor')}
      <div class="row">${button('hearSensor',t('Read results aloud','परिणाम सुनें'))}</div>
      <div id="inst-plot"></div>
      ${button('inspect',t('Investigate sensor data','सेंसर माप जाँचें'))}</details>
      <details class="card"><summary>${t('Save or resume a draft','मसौदा सहेजें या फिर खोलें')}</summary>
      <p>${t('Timer intervals, manual entries and setup stay in memory unless you save a snapshot. Saving replaces the previous snapshot on this device. Clear it before sharing the phone.','घड़ी के अंतराल, भरे माप और तैयारी स्मृति में रहते हैं। सहेजने पर इस डिवाइस का पिछला मसौदा बदलता है। फ़ोन साझा करने से पहले इसे हटाएँ।')}</p>
      <div class="row">${button('save',t('Save snapshot','मसौदा सहेजें'))}${button('restore',t('Restore snapshot','मसौदा खोलें'))}${button('forget',t('Delete snapshot','मसौदा मिटाएँ'))}</div>
      ${status('saved')}</details>`;

    function send(original,unit,source,evidence,times,calibration) {
      const note = draft.history.at(-1);
      if (id('attach').checked && note?.unit===unit) {
        calibration = [calibration,note.label].filter(Boolean).join(' · ');
        evidence += '\n'+t('Separate calibration check','अलग अंशांकन जाँच')+' · '+note.label;
      }
      const instructions = t('Compare the readings with the source. Keep your raw observations.','मापों का स्रोत से मिलान करें। मूल प्रेक्षण सुरक्षित रखें।');
      launchScenario({title:source,unit,original,source,evidence,times,calibration,instructions,expected:'open'});
    }
    const value = name => number(id(name).value);
    const maybe = name => id(name).value.trim() ? value(name) : null;
    const li = (name,line) => {
      const item = document.createElement('li');
      item.textContent = line;
      id(name).append(item);
    };
    function ready() {
      setup.forEach((s,i) => {
        const box = id('step'+i);
        box.checked = draft.steps[i];
        box.onchange = () => { draft.steps[i] = box.checked; ready(); };
      });
      txt('ready', draft.steps.filter(Boolean).length + '/3 ' + t('confirmed','पुष्टि हुई'));
    }
    const markFlag = f => f<0 ? t('Check for a duplicate mark','दोहरा चिह्न जाँचें') :
      f>0 ? t('Check for a missed mark','छूटा चिह्न जाँचें') : '';
    function refresh(msg) {
      const {rows} = draft;
      const {periods, average, flags, swings} = timing(rows);
      const paused = start===null;
      id('pause').disabled = paused;
      id('start').disabled = !paused || rows.length>=50;
      id('mark').disabled = id('batch').disabled = paused;
      id('finish').disabled = !rows.length && paused;
      id('undo').disabled = !rows.length || (!paused && !run.length);
      id('listen').disabled = !rows.length;
      id('analyze').disabled = !paused || !rows.length;
      id('clear').disabled = !paused || !rows.length;
      txt('start',rows.length ? t('Resume at crossing','संदर्भ बिंदु से फिर शुरू करें') : t('Start timing','समय शुरू करें'));
      txt('avg',rows.length ? t('Full swings','पूरे दोलन')+' '+swings+' · '+
        t('Total time ÷ count','कुल समय ÷ गिनती')+' = '+fmt(average)+' '+t('seconds per swing','सेकंड प्रति दोलन')+
        (flags.some(Boolean)?' · '+t('Check flagged intervals before using the average.','औसत लेने से पहले चिह्नित अंतराल जाँचें।'):'') : '');
      txt('time',msg);
      id('running').hidden=paused;
      id('list').replaceChildren();
      rows.forEach(([a,b,n],i) => li('list', a+' → '+b+' ms · '+fmt((b-a)/1000)+' s ÷ '+n+' = '+fmt(periods[i])+' s '+markFlag(flags[i])));
    }
    function pause(msg) { start = null; run = []; refresh(msg); }
    function mark(n) {
      const now = performance.now();
      if (start===null || !countOK(n) || now<=start) return txt('time',bad());
      const row = [start,now,n];
      draft.rows.push(row);
      run.push(row);
      start = now;
      const {periods,flags} = timing(draft.rows);
      const msg = t('Interval','अंतराल')+' '+periods.length+' · '+fmt(periods.at(-1))+' s '+markFlag(flags.at(-1));
      if (draft.rows.length===50) return pause(msg+t(' · Limit reached',' · सीमा पूरी'));
      refresh(msg);
    }
    ready();
    refresh(draft.rows.length?t('Paused. Check saved intervals before resuming.','रुका है। फिर शुरू करने से पहले सहेजे अंतराल जाँचें।'):'');
    click('start',()=>{
      start = performance.now();
      run=[];
      refresh(t('Timing. Mark the next full return.','समय शुरू। अगली पूरी वापसी दर्ज करें।'));
      id('mark').focus();
    });
    click('mark',()=>mark(1));
    click('batch',()=>mark(value('n')));
    click('pause',()=>pause(t('Paused at the last full mark.','अंतिम पूरे चिह्न पर रुका।')));
    click('finish',()=>pause(t('Finished. Review the average and intervals below.','समाप्त। नीचे औसत और अंतराल जाँचें।')+' '+id('avg').textContent));
    click('undo',()=>{
      const [a] = draft.rows.pop();
      if (run.length) { start=a; run.pop(); }
      refresh(t('Last interval removed.','अंतिम अंतराल हटा।'));
    });
    click('clear',()=>{
      if (confirm(t('Clear all timed intervals from this session?','इस सत्र के सभी अंतराल हटाएँ?'))) {
        draft.rows=[]; pause(t('Timer cleared.','घड़ी साफ़ हुई।'));
      }
    });
    function speak(target) {
      if (typeof stopGraph==='function') stopGraph();
      const lang = t('en','hi');
      const voice = window.speechSynthesis?.getVoices().find(v => v.localService && v.lang.toLowerCase().startsWith(lang));
      const prefs = window.accessPrefs?.();
      if (prefs?.silent || !voice || !window.SpeechSynthesisUtterance) {
        txt(target==='avg'?'time':'spokenSensor', t('Check silent mode and installed voices. The result is available as text.','मौन मोड और स्थानीय आवाज़ जाँचें। परिणाम पाठ में उपलब्ध है।'));
        return;
      }
      speechSynthesis.cancel();
      speech = new SpeechSynthesisUtterance(id(target).textContent);
      speech.voice = voice;
      speech.lang = voice.lang;
      speech.volume = .5;
      speech.rate = prefs?.speechRate || 1;
      txt('spokenSensor','');
      speechSynthesis.speak(speech);
    }
    click('listen',()=>speak('avg'));
    click('hearSensor',()=>speak('sensor'));
    click('analyze',()=>send(timing(draft.rows).periods,'s',t('Manual stopwatch','हाथ से समय मापन'),
      t('Start and end in ms per run, full cycles. Check for missed or duplicate marks.','हर बार शुरुआत व अंत ms में, पूरे दोलन। छूटे या दोहरे चिह्न जाँचें।')+
      ' '+JSON.stringify(draft.rows)));

    function entries() {
      id('unit').value = draft.unit;
      const lux = draft.unit==='lx';
      id('lux').parentElement.hidden = !lux;
      id('duration').parentElement.hidden = id('cycles').parentElement.hidden = lux;
      id('unit').disabled = !!draft.manual.length;
      id('manual').disabled = id('remove').disabled = !draft.manual.length;
      id('add').disabled = draft.manual.length>=50;
      txt('entered',draft.manual.map(([x,n])=>lux?x+' lx':x+' s ÷ '+n+' = '+fmt(x/n)+' s').join(' · '));
    }
    entries();
    id('unit').onchange = () => {draft.unit=id('unit').value; entries();};
    click('add',()=>{
      const lux = draft.unit==='lx';
      const x = value(lux?'lux':'duration'), n = lux?1:value('cycles');
      if (!finite(x) || x<0 || (!lux && (x===0 || !countOK(n) || x/n<=0))) return txt('entered',bad());
      draft.manual.push([x,n]);
      id(lux?'lux':'duration').value='';
      entries();
    });
    click('remove',()=>{draft.manual.pop(); entries();});
    click('manual',()=>send(draft.manual.map(([x,n])=>x/n),draft.unit,t('Manual entry','हाथ से प्रविष्टि'),
      (draft.unit==='s'?t('Seconds and full swings','सेकंड और पूरे दोलन'):t('Lux and divisor 1','लक्स और भाजक 1'))+' '+JSON.stringify(draft.manual)));

    const invalidate = () => {id('use').disabled = true; txt('import','');};
    id('csv').value = draft.csv || '';
    id('csv').oninput = () => {draft.csv = id('csv').value; invalidate();};
    invalidate();
    function preview() {
      try {
        const text = draft.csv = id('csv').value;
        if (text.length>3500) throw Error('size');
        const {unit,rows} = parseCSV(text);
        txt('import',t('Readings','माप')+' '+rows.length+' · '+unit+' · '+
          t('Missing','अनुपलब्ध')+' '+rows.filter(r=>r.value===null).length+
          t(' · Source labels supplied by file.',' · स्रोत फ़ाइल से लिए गए।'));
        id('use').disabled=false;
        return {unit,rows,text};
      } catch {
        id('use').disabled=true;
        txt('import',t('Check header, unique IDs, one unit, numeric values, increasing times and file size.','शीर्षक, अलग पहचान, एक इकाई, संख्याएँ, बढ़ते समय और फ़ाइल आकार जाँचें।'));
      }
    }
    click('example',()=>{
      if (!id('csv').value.trim() || confirm(t('Replace the CSV text with practice data?','CSV पाठ को अभ्यास डेटा से बदलें?'))) {
        id('csv').value=sample; preview();
      }
    });
    id('file').onchange=async()=>{
      const f = id('file').files[0];
      if (!f) return;
      invalidate();
      const before = id('csv').value;
      try {
        if (f.size>14000) throw Error('size');
        const s = await f.text();
        if (!active || f!==id('file').files[0] || id('csv').value!==before) return;
        if (s.length>3500 || s.includes('\uFFFD')) throw Error('data');
        id('csv').value=s;
        preview();
      } catch { if (active) txt('import',t('Use a UTF-8 file up to 3500 characters.','3500 अक्षर तक की UTF-8 फ़ाइल चुनें।')); }
    };
    click('preview',preview);
    click('use',()=>{
      const data = preview();
      if (!data) return;
      const practice = data.rows.some(r=>/practice|अभ्यास/i.test(r.row[4]));
      const calibration = data.rows.some(r=>r.row[5]) ? t('CSV includes unverified calibration notes.','CSV में अपुष्ट अंशांकन टिप्पणियाँ हैं।') : undefined;
      const times = data.rows.every(r=>r.time!==null) ? data.rows.map(r=>r.time) : undefined;
      send(data.rows.map(r=>r.value),data.unit,
        practice?t('Imported CSV · includes practice','आयातित CSV · अभ्यास सहित'):t('Imported CSV · unverified','आयातित CSV · अपुष्ट'),data.text,times,calibration);
    });

    function history() {
      id('attach').disabled = !draft.history.length;
      id('attach').checked = false;
      id('history').replaceChildren();
      draft.history.forEach(({label},i)=>li('history',(i+1)+' · '+label));
    }
    history();
    click('cal',()=>{
      const unit=id('calunit').value.trim();
      if (!unit) return txt('result',bad());
      const raw=value('raw'), zero=value('zero'), factor=value('factor'), ref=value('ref');
      const uRef=maybe('uRef'), uRaw=maybe('uRaw');
      try {
        const {corrected,delta,u,check}=calibrate(raw,zero,factor,ref,uRef,uRaw);
        const prev=draft.history.findLast(h=>h.unit===unit && h.ref===ref && h.zero===zero && h.factor===factor);
        const label = '('+raw+' − '+zero+') × '+factor+' = '+fmt(corrected)+' '+unit+
          ' · '+t('Reference','संदर्भ')+' '+ref+' · u₁ '+fmt(uRaw)+' · u₂ '+fmt(uRef)+' · Δ '+fmt(delta)+' '+unit+
          ' · '+t('Combined uncertainty','संयुक्त अनिश्चितता')+' '+fmt(u)+
          ' · '+(check===null?t('Agreement unknown','सहमति अज्ञात'):check?t('Outside 2u. Recheck both sources.','2u से बाहर। दोनों स्रोत फिर जाँचें।'):t('Within 2u','2u के भीतर'))+
          (prev?' · '+t('Drift since last check','पिछली जाँच से बदलाव')+' '+fmt(delta-prev.delta)+' '+unit:'');
        draft.history.push({unit,ref,raw,uRef,uRaw,zero,factor,delta,label});
        txt('result',label);
        history();
      } catch { txt('result',bad()); }
    });

    const manualFallback = t('Use the stopwatch or enter measurements manually.','घड़ी इस्तेमाल करें या माप हाथ से भरें।');
    txt('support', [!hasMotion && t('Motion API unavailable.','गति API उपलब्ध नहीं।'),
      !hasLux && t('Light API unavailable.','प्रकाश API उपलब्ध नहीं।'),
      (!hasMotion || !hasLux) && manualFallback,
      t('Each capture requests access locally and ends automatically.','प्रत्येक माप के लिए अनुमति माँगी जाती है। माप अपने आप रुकता है।')].filter(Boolean).join(' '));
    function sensorControls(busy=false) {
      id('base').disabled = busy || !hasMotion;
      id('motion').disabled = busy || !hasMotion || !base;
      id('light').disabled = busy || !hasLux;
      id('stop').disabled = !busy;
      id('inspect').disabled = busy || !packet;
      id('hearSensor').disabled = busy || !packet;
    }
    sensorControls();
    function showPacket(original,unit,source,evidence,times) {
      draft.packet = packet = {original,unit,source,evidence,times,msg:id('sensor').textContent};
      stopPlot?.();
      stopPlot = graphExplorer(id('plot'),{original,unit,times,sources:original.map((_,i)=>source+' · '+fmt(times[i])+' s')});
      sensorControls();
    }
    if (packet) {
      txt('sensor',packet.msg);
      showPacket(packet.original,packet.unit,packet.source,packet.evidence,packet.times);
    }
    function motionResult(rows,baseline,rejected) {
      const data = signal(rows);
      const source = baseline?t('Phone motion baseline','फ़ोन गति आधार'):t('Phone motion check','फ़ोन गति जाँच');
      const unit = 'm/s²';
      const tilt = baseline ? null : angle(base.vector,data.vector);
      const msg = [
        source, t('Acceleration including gravity','गुरुत्व सहित त्वरण')+' · '+rows.length+' × '+fmt(data.rate)+' Hz',
        t('Mean','औसत')+' '+fmt(data.center)+' '+unit,
        t('Noise (population SD)','शोर (समष्टि मानक विचलन)')+' '+fmt(data.sd)+' '+unit,
        t('Long gaps (>1.8× median)','लंबे अंतराल (माध्यिका के 1.8 गुना से अधिक)')+' '+data.gapCount,
        t('Rejected samples','अस्वीकृत नमूने')+' '+rejected,
        !baseline && t('Mean change','औसत बदलाव')+' '+fmt(data.center-base.center)+' '+unit,
        !baseline && t('Baseline SD','आधार मानक विचलन')+' '+fmt(base.sd)+' '+unit,
        !baseline && t('Approximate tilt change if still','स्थिर होने पर अनुमानित झुकाव बदलाव')+' '+fmt(tilt)+'°',
        !baseline && tilt>10 && t('Possible repositioning. Recheck baseline.','स्थिति बदली हो सकती है। आधार फिर जाँचें।'),
        (data.sd>.3 || data.gapCount || rejected) && t('Check stability and repeat.','स्थिरता जाँचकर दोहराएँ।')
      ].filter(Boolean).join(' · ');
      if (baseline) draft.base = base = data;
      txt('sensor',msg);
      showPacket(data.values,unit,source,msg+' · [ms,x,y,z] '+JSON.stringify(rows),rows.map(r=>r[0]/1000));
    }
    async function capture(mode) {
      if (cancelSensor) return;
      let sensor, timer, settled=false, rejected=0;
      const rows=[];
      sensorControls(true);
      txt('sensor',t('Requesting readings. Keep the phone still.','माप का अनुरोध। फ़ोन स्थिर रखें।'));
      function end(reason) {
        if (settled) return;
        settled=true;
        clearTimeout(timer);
        window.removeEventListener('devicemotion',receive);
        if (sensor) {
          sensor.onreading=sensor.onerror=null;
          try { sensor.stop(); } catch {}
        }
        cancelSensor=null;
        if (!active) return;
        sensorControls();
        if (reason) {
          txt('sensor',reason+' '+manualFallback+(packet?t(' Earlier graph unchanged.',' पिछला ग्राफ़ नहीं बदला।'):''));
          return;
        }
        if (mode==='light') {
          const original = rows.map(r=>r[1]);
          const source=t('Ambient light sensor','परिवेश प्रकाश सेंसर');
          const msg=source+' · '+original.join(', ')+' lx · '+t('Keep the sensor uncovered. Repeat under the same conditions.','सेंसर खुला रखें। उन्हीं परिस्थितियों में दोहराएँ।');
          txt('sensor',msg);
          showPacket(original,'lx',source,msg+' · [ms,lx] '+JSON.stringify(rows),rows.map(r=>r[0]/1000));
        } else motionResult(rows,mode==='base',rejected);
      }
      function receive(e) {
        if (settled) return;
        const v=e.accelerationIncludingGravity;
        const row=[e.timeStamp,v?.x,v?.y,v?.z];
        if (!row.every(finite) || !finite(Math.hypot(row[1],row[2],row[3])) || (rows.length && row[0]<=rows.at(-1)[0])) {rejected++;return;}
        rows.push(row);
        if (rows.length===32) end();
      }
      const denied = () => end(t('Access denied or sensor unavailable.','अनुमति नहीं मिली या सेंसर उपलब्ध नहीं।'));
      cancelSensor = () => end(t('Capture stopped.','माप रुका।'));
      timer = setTimeout(denied,15000);
      try {
        if (mode==='light') {
          sensor = new AmbientLightSensor({frequency:2});
          sensor.onerror = denied;
          sensor.onreading = () => {
            const v=sensor.illuminance, ts=sensor.timestamp;
            if (settled || !finite(v) || v<0 || !finite(ts) || (rows.length && ts<=rows.at(-1)[0])) return;
            rows.push([ts,v]);
            if (rows.length===5) end();
          };
          sensor.start();
        } else {
          if (typeof DeviceMotionEvent.requestPermission==='function' &&
              await DeviceMotionEvent.requestPermission()!=='granted') return denied();
          if (settled) return;
          window.addEventListener('devicemotion',receive);
        }
        clearTimeout(timer);
        if (!settled) timer=setTimeout(()=>end(rows.length>=(mode==='light'?1:5)?null:
          t('Too few valid samples. Check permission and retry.','वैध नमूने कम हैं। अनुमति जाँचकर फिर प्रयास करें।')),4000);
      } catch {denied();}
    }
    for (const mode of ['base','motion','light']) click(mode,()=>capture(mode));
    click('stop',()=>cancelSensor?.());
    click('inspect',()=>{if(packet) send(packet.original,packet.unit,packet.source,packet.evidence,packet.times);});

    const unavailable=t('Storage unavailable. Keep this tab open.','संग्रह उपलब्ध नहीं। टैब खुला रखें।');
    for (const name of ['clear','forget','save','restore','example','base','motion','light']) id(name).dataset.noAuto='';
    click('save',()=>{
      const {rows,manual,unit,steps}=draft;
      try {
        if (localStorage.getItem(key)!==null && !confirm(t('Replace your saved snapshot?','सहेजा मसौदा बदलें?'))) return;
        localStorage.setItem(key,JSON.stringify({rows,manual,unit,steps}));
        txt('saved',t('Completed intervals, setup and manual entries saved on this device.','पूरे अंतराल, तैयारी और माप इस डिवाइस पर सहेजे गए।'));
      } catch {txt('saved',unavailable);}
    });
    click('restore',()=>{
      let value;
      try { value=localStorage.getItem(key); } catch { return txt('saved',unavailable); }
      if (value===null) return txt('saved',t('No snapshot saved.','कोई मसौदा नहीं है।'));
      try {
        if (value.length>16000) throw Error('size');
        const {rows,manual,steps,unit}=JSON.parse(value);
        if (!Array.isArray(rows) || rows.length>50 || !rows.every(r=>Array.isArray(r) && r.length===3) ||
            !Array.isArray(steps) || steps.length!==3 || !steps.every(v=>typeof v==='boolean') ||
            !Array.isArray(manual) || manual.length>50 || !['s','lx'].includes(unit) ||
            !manual.every(r=>Array.isArray(r) && r.length===2 && (unit==='lx' ?
              (finite(r[0]) && r[0]>=0 && r[1]===1) : period(...r)>0))) throw Error('invalid');
        timing(rows);
        if ((start!==null || draft.rows.length || draft.manual.length || draft.steps.some(Boolean)) &&
            !confirm(t('Replace the current timer, setup and manual entries?','वर्तमान घड़ी, तैयारी और हाथ से भरे माप बदलें?'))) return;
        draft={...draft,rows,manual,unit,steps};
        const msg=t('Restored. Start again at a full crossing.','मसौदा खुला। संदर्भ बिंदु से फिर शुरू करें।');
        pause(msg); ready(); entries(); txt('saved',msg);
      } catch {txt('saved',t('Invalid snapshot. Current work unchanged.','अमान्य मसौदा। वर्तमान कार्य नहीं बदला।'));}
    });
    click('forget',()=>{
      try {
        if (!confirm(t('Delete the saved snapshot from this device?','डिवाइस से सहेजा मसौदा हटाएँ?'))) return;
        localStorage.removeItem(key);
        txt('saved',t('Saved snapshot deleted. Current session remains open.','सहेजा मसौदा हटाया। वर्तमान सत्र खुला है।'));
      } catch {txt('saved',unavailable);}
    });

    function interrupt() {
      if (start!==null) pause(t('Interrupted. Completed intervals retained. Resume at a crossing.','बाधा आई। पूरे अंतराल सुरक्षित हैं। संदर्भ बिंदु से फिर शुरू करें।'));
      cancelSensor?.();
      if (speech) window.speechSynthesis?.cancel();
    }
    function escape(event) {
      if (event.key==='Escape' && speech) window.speechSynthesis?.cancel();
    }
    document.addEventListener('keydown',escape);
    function visibility() {if(document.hidden) interrupt();}
    document.addEventListener('visibilitychange',visibility);
    window.addEventListener('pagehide',interrupt);
    return () => {
      active=false;
      document.removeEventListener('keydown',escape);
      document.removeEventListener('visibilitychange',visibility);
      window.removeEventListener('pagehide',interrupt);
      cancelSensor?.(); stopPlot?.();
      if (speech) window.speechSynthesis?.cancel();
    };
  };
})();
