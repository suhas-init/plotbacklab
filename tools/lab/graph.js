// Offline graph explorer. Keep numeric observations separate from presentation and cues.
(() => {
  'use strict';
  const finite = Number.isFinite;
  const clean = values => Array.from(values, x => finite(x) ? x : null);
  const mean = a => a.reduce((s,x) => s + x / a.length, 0);
  function median(a) {
    const b = [...a].sort((x,y) => x-y);
    const i = Math.floor(b.length / 2);
    return b.length % 2 ? b[i] : (b[i-1] + b[i]) / 2;
  }
  function bounds(a) {
    let min = null, max = null, gap = null, change = null, step = -1;
    a.forEach((x,i) => {
      if (!finite(x)) { gap ??= i; return; }
      if (min === null || x < a[min]) min = i;
      if (max === null || x > a[max]) max = i;
      if (finite(a[i-1]) && Math.abs(x-a[i-1]) > step) {
        step = Math.abs(x-a[i-1]);
        change = i;
      }
    });
    return {min,max,gap,change};
  }
  // Trailing window. Never bridge a gap or invent a value at the beginning.
  function filter(a,method) {
    return a.map((_,i) => {
      const w = a.slice(Math.max(0,i-2),i+1);
      return w.length === 3 && w.every(finite) ? (method === 'median' ? median(w) : mean(w)) : null;
    });
  }
  function quality(a, times, limits) {
    const data = a.filter(finite);
    const sd = b => {
      if (b.length < 2) return null;
      const avg = mean(b);
      return Math.sqrt(b.reduce((s,x)=>s+(x-avg)**2,0)/(b.length-1));
    };
    const center = median(data);
    const mad = median(data.map(x => Math.abs(x-center)));
    const peaks = [], rails = [];
    let identical = 0;
    a.forEach((v,i) => {
      if (!finite(v)) return;
      if (v === a[i-1]) identical++;
      if (limits && (v <= limits[0] || v >= limits[1])) rails.push(i+1);
      if (data.length >= 5 && v > a[i-1] && v > a[i+1] &&
          finite(a[i-1]) && finite(a[i+1]) && v > center + 3*1.4826*mad) peaks.push(i+1);
    });
    const dt = [];
    let duplicates = 0, backwards = 0;
    if (times) times.forEach((v,i) => {
      if (finite(v) && finite(times[i-1])) {
        const d = v-times[i-1];
        if (d > 0) dt.push(d);
        else if (d === 0) duplicates++;
        else backwards++;
      }
    });
    return {
      missing:a.length-data.length, identical, peaks, rails, variation:sd(data),
      baseline:sd(a.slice(0,5).filter(finite)),
      drift:data.length > 1 ? data.at(-1)-data[0] : null,
      duplicates, backwards, interval:dt.length ? mean(dt) : null, jitter:sd(dt)
    };
  }
  function scale(a,b) {
    const both = a.concat(b || []);
    const r = bounds(both), low = both[r.min], high = both[r.max];
    // Divide first if an extreme signed range would overflow.
    const factor = finite(high-low) ? 1 : .5;
    return x => finite(x) ? (high === low ? .5 : (factor*x-factor*low)/(factor*high-factor*low)) : null;
  }
  function crossing(a,b,i) {
    if (!b || !finite(a[i]) || !finite(b[i])) return false;
    if (a[i] === b[i]) return true;
    return finite(a[i-1]) && finite(b[i-1]) && (a[i]-b[i])*(a[i-1]-b[i-1]) < 0;
  }
  if (typeof document === 'undefined' && typeof module !== 'undefined' && module.exports) {
    module.exports = {bounds,filter,quality,scale,crossing,clean};
    return;
  }

  let context, active, playing, volume = 30, pace = 1, vibration = false, cueMode = false;
  function stopGraph() {
    if (playing) playing();
    playing = null;
  }
  document.addEventListener('keydown',event=>{ if(event.key==='Escape')stopGraph(); });
  window.stopGraph = stopGraph;
  window.graphMove = key => active ? active(key) : false;
  window.graphExplorer = (root, options) => {
    if (root.isConnected) stopGraph();
    const {original, revised, unit = '', sources = [], disputed, confirmed, onSelect} = options;
    const a = clean(original), n = a.length;
    const b = revised && revised.length === n ? clean(revised) : null;
    const times = options.times?.length === n ? clean(options.times) : null;
    let limits = options.limits?.length === 2 && options.limits.every(finite)
      && options.limits[0] < options.limits[1] ? options.limits : null;
    const ratio = scale(a,b);
    let values = a, jump = bounds(a);
    const initial = options.initialIndex;
    let index = Number.isInteger(initial) && initial>=0 && initial<n ? initial : 0;
    const make = (parent,tag,label) => {
      const child = document.createElement(tag);
      if (label != null) child.textContent = label;
      parent.append(child);
      return child;
    };
    root.replaceChildren();
    if (root.isConnected) active = null;
    if (n === 0) {
      make(root,'p',t('No observations yet.','अभी कोई अवलोकन नहीं है।'));
      return () => {};
    }
    const wrap = make(root,'div');
    wrap.style.cssText = 'min-width:0;overflow-wrap:anywhere;font-variant-numeric:tabular-nums';
    const row = parent => {
      const el = make(parent,'div');
      el.style.cssText = 'display:flex;gap:.45rem;flex-wrap:wrap;align-items:center;margin:.45rem 0';
      return el;
    };
    const button = (parent,label,fn) => {
      const el = make(parent,'button',label);
      el.type = 'button';
      el.style.cssText = 'min-height:44px;max-width:100%;padding:.55rem .7rem;white-space:normal';
      el.onclick = fn;
      return el;
    };
    const details = (parent,title) => {
      const el = make(parent,'details');
      make(el,'summary',title);
      return el;
    };
    const select = (parent,title,entries) => {
      const label = make(parent,'label',title+' ');
      label.style.cssText = 'min-width:0;max-width:100%';
      const el = make(label,'select');
      el.style.maxWidth = '100%';
      entries.forEach(([id,text]) => { make(el,'option',text).value = id; });
      return el;
    };
    const number = x => finite(x) ? String(Number(x.toPrecision(8))) : '—';
    const missing = t('Gap','अंतराल');
    const measure = x => finite(x) ? number(x)+' '+unit : missing;
    const rawName = t('Original','मूल');
    const revisedName = t('Revised','संशोधित');
    const conflict = t('Disputed','विवादित');
    const verified = t('Confirmed','पुष्ट');
    const source = i => sources[i] || t('No source recorded','स्रोत दर्ज नहीं');
    const currentName = () => series.selectedOptions[0].textContent;
    const axes = t('Observation number across, value up','क्षैतिज अवलोकन क्रम, ऊर्ध्वाधर मान');
    const short = (i,arr=values) => '#'+(i+1)+' · '+measure(arr[i]);
    function step(i,arr) {
      if (!finite(arr[i]) || !finite(arr[i-1])) return '';
      return arr[i] === arr[i-1] ? t('Level','समान') :
        arr[i] > arr[i-1] ? t('Rising','बढ़ता') : t('Falling','घटता');
    }
    function state(i, arr=values) {
      if (!finite(arr[i])) return missing;
      if (arr !== a && arr !== b) return t('Filtered estimate','फ़िल्टर किया गया अनुमान');
      if (arr===b && arr[i]!==a[i]) return revisedName;
      if (i === confirmed) return verified;
      if (i === disputed) return conflict;
      return t('Recorded','दर्ज');
    }
    const seriesLabel = make(wrap,'div');
    seriesLabel.style.cssText='font-weight:650;margin-bottom:.35rem';
    const plot = make(wrap,'div');
    plot.style.cssText = 'width:100%;height:7.6rem;min-height:110px;background:#f0f8f7;border-radius:.8rem;touch-action:pan-y;cursor:crosshair;overflow:hidden';
    plot.setAttribute('aria-hidden','true');
    const info = make(wrap,'div');
    info.style.marginTop = '.45rem';
    info.setAttribute('role','status');
    info.setAttribute('aria-atomic','true');
    const controls = row(wrap);
    const pairs = [row(controls),row(controls)];
    for(const group of pairs) {
      group.style.cssText='display:grid;gap:.45rem;flex:1 1 12.2rem;min-width:0;grid-template-columns:repeat(2,minmax(0,1fr));align-self:stretch';
    }
    const action = (container,label,key) => button(container,label,()=>move(key));
    action(pairs[0],t('Play all','सभी सुनें'),'play').className = 'primary';
    action(pairs[0],t('Stop','रोकें'),'stop');
    const prev = action(pairs[1],t('Previous','पिछला'),'previous');
    const next = action(pairs[1],t('Next','अगला'),'next');
    const feedback = make(wrap,'div');
    feedback.setAttribute('role','status');
    feedback.setAttribute('aria-atomic','true');
    const more = details(wrap,t('Explore & compare','खोजें और तुलना करें'));
    make(more,'p',axes+' ('+unit+'). '+t(
      'Higher notes mean larger values. Slide horizontally on the plot or use the slider and arrow keys. A cross marks a gap.',
      'ऊँचे सुर बड़े मान दिखाते हैं। ग्राफ़ पर आड़ी उँगली चलाएँ या स्लाइडर और तीर कुंजियाँ दबाएँ। क्रॉस अंतराल दिखाता है।'));
    const slider = make(make(more,'label',t('Trace a point','बिंदु खोजें')),'input');
    slider.type='range'; slider.min=1; slider.max=n; slider.value=1;
    slider.style.cssText='width:100%;min-height:44px;accent-color:#006b61';
    slider.oninput = () => choose(+slider.value-1);
    const seriesItems = [['raw',rawName]];
    if (b) seriesItems.push(['revised',revisedName]);
    if (n>=3) seriesItems.push(['mean',t('Moving average','चल औसत')],['median',t('Moving median','चल माध्यिका')]);
    const series = select(more,t('Trace','शृंखला'),seriesItems);
    series.hidden = series.parentElement.hidden = seriesItems.length===1;
    series.onchange = () => switchSeries(series.value);
    const key = make(more,'p');
    const nav = row(more);
    action(nav,t('Play point','बिंदु सुनें'),'point');
    action(nav,t('Read value & source','मान और स्रोत सुनें'),'read');
    action(nav,t('Trend','रुझान'),'trend');
    action(nav,t('Minimum','न्यूनतम'),'min');
    action(nav,t('Maximum','अधिकतम'),'max');
    action(nav,t('Biggest step','सबसे बड़ा बदलाव'),'change');
    action(nav,t('Find gap','अंतराल खोजें'),'gap');
    if (finite(disputed)) action(nav,t('Disputed point','विवादित बिंदु'),'disputed');
    const compare = row(more);
    const entries = a.map((_,i) => [i,'#'+(i+1)]);
    const from = select(compare,t('From','आरंभ'),entries);
    const to = select(compare,t('To','अंत'),entries);
    to.value = n-1;
    action(compare,t('Play range','चयन सुनें'),'range');
    action(compare,t('Compare points','बिंदुओं की तुलना'),'compare');
    if(seriesItems.length>1) action(compare,t('Compare series','शृंखला की तुलना'),'series');
    if(seriesItems.length>1) action(compare,t('Play before & after','पहले और बाद में सुनें'),'both');
    const settings = row(more);
    const vol = make(make(settings,'label',t('Volume','आवाज़')),'input');
    vol.type='range'; vol.min=0; vol.max=100; vol.value=volume;
    vol.style.cssText='min-height:44px;accent-color:#006b61';
    vol.oninput=()=>{stopGraph();volume=+vol.value;};
    const speed = select(settings,t('Speed','गति'),[.5,1,1.5].map(x=>[x,x+'×']));
    speed.value=pace;
    speed.onchange=()=>{stopGraph();pace=+speed.value;};
    if (navigator.vibrate && typeof accessPrefs !== 'function') {
      const label=make(settings,'label');
      const vib=make(label,'input');
      vib.type='checkbox'; vib.checked=vibration;
      label.append(t('Touch cues','स्पर्श संकेत'));
      vib.onchange=()=>{vibration=vib.checked;stopGraph();};
    }
    action(settings,t('Repeat sound','फिर सुनें'),'repeat');
    const guide=make(more,'label');
    const assist=make(guide,'input');
    assist.type='checkbox';assist.checked=cueMode;
    guide.append(t(' Add short sound cues before values',' मान से पहले छोटे संकेत सुनें'));
    assist.onchange=()=>{stopGraph();cueMode=assist.checked;};
    make(more,'p',t('Low and high notes span both series, from 260 to 730 Hz. A constant series uses one middle note. The two low taps for gaps are always included.',
      'दोनों शृंखलाओं का साझा पैमाना 260 से 730 हर्ट्ज़ है। स्थिर मान का सुर बीच में है। अंतराल पर हमेशा दो नीचे सुर हैं।'));
    const rehearsal = details(more,t('Practise the sounds','ध्वनि अभ्यास'));
    make(rehearsal,'p',t('Try each cue, then trace from point 1 to the highest note. The short lead-in identifies the event. The longer note represents the value. A gap has no value note.',
      'हर संकेत सुनें। फिर बिंदु 1 से सबसे ऊँचे सुर तक जाएँ। छोटा संकेत घटना और लंबा सुर मान बताता है। अंतराल में लंबा सुर नहीं है।'));
    const cues = {
      normal:[t('Value','मान'),[]],
      up:[t('Rising','बढ़ता'),[290,400]],
      down:[t('Falling','घटता'),[400,290]],
      gap:[missing,[165,165]],
      selected:[t('Selected','चयनित'),[770]],
      disputed:[conflict,[530,185]],
      confirmed:[verified,[370,560,740]],
      min:[t('Minimum','न्यूनतम'),[205]],
      max:[t('Maximum','अधिकतम'),[900]],
      crossing:[t('Meeting or crossing','मिलन या कटाव'),[580,375,580]]
    };
    const samples=row(rehearsal);
    for (const [id,[title]] of Object.entries(cues))
      button(samples,title,()=>play([{cue:id,label:title}]));
    const diagnostic = details(more,t('Check signal quality','सिग्नल की गुणवत्ता'));
    const range = row(diagnostic);
    const rails = [t('Sensor minimum','सेंसर न्यूनतम'),t('Sensor maximum','सेंसर अधिकतम')].map((name,i)=>{
      const label=make(range,'label',name+' ('+unit+')');
      label.style.cssText='min-width:0;flex:1 1 7rem';
      const input=make(label,'input');
      input.type='text';input.inputMode='decimal';
      input.onkeydown=e=>{if(e.key==='Enter'){e.preventDefault();checkLimits.click();}};
      if(limits)input.value=limits[i];
      return input;
    });
    const report = make(diagnostic,'div');
    const limitStatus=make(diagnostic,'div');
    limitStatus.setAttribute('role','status');
    const checkLimits=button(range,t('Check sensor limits','सेंसर सीमा जाँचें'),()=>{
      const [low,high]=rails.map(input => /^[+-]?(?:[0-9]+\.?[0-9]*|\.[0-9]+)(?:e[+-]?[0-9]+)?$/i.test(input.value.trim()) ? Number(input.value) : NaN);
      if(rails.every(input=>input.value.trim()==='')) limits=null;
      else if(finite(low)&&finite(high)&&high>low) limits=[low,high];
      else {
        limitStatus.textContent=t('Enter both limits in increasing order. Previous result unchanged.','दोनों सीमाएँ बढ़ते क्रम में भरें। पिछला परिणाम नहीं बदला।');
        return;
      }
      inspect();
      limitStatus.textContent=limits?t('At or beyond limits','सीमा पर या बाहर')+' · '+(quality(a,times,limits).rails.join(', ')||'0'):
        t('Limits cleared.','सीमाएँ हटा दी गईं।');
    });
    const tableParent = details(more,t('Data table & sources','तालिका और स्रोत'));
    const table = make(tableParent,'table');
    table.style.cssText='width:100%;table-layout:fixed;font-variant-numeric:tabular-nums';
    function updateTable() {
      table.replaceChildren();
      const view = values === a && b ? b : values;
      make(table,'caption',axes+' ('+unit+')');
      const header=make(make(table,'thead'),'tr');
      const labels=['#',rawName];
      if(view!==a) labels.push(view===b?revisedName:currentName());
      labels.push(t('Source & status','स्रोत व स्थिति'));
      labels.forEach(title=>{make(header,'th',title).scope='col';});
      const body=make(table,'tbody');
      a.forEach((v,i)=>{
        const tr=make(body,'tr');
        make(tr,'th',i+1).scope='row';
        make(tr,'td',finite(v)?number(v):missing);
        if(view!==a) make(tr,'td',finite(view[i])?number(view[i]):missing);
        make(tr,'td',source(i)+' · '+state(i,a)+(view===a?'':' → '+state(i,view)));
      });
    }
    function inspect() {
      report.replaceChildren();
      const q=quality(a,times,limits);
      const units=x=>finite(x)?measure(x):t('unknown','अज्ञात');
      const lines=[
        t('Gaps','अंतराल')+' '+q.missing+'/'+n+' · '+t('Equal neighbours','समान पड़ोसी')+' '+q.identical,
        t('Sample SD','नमूना मानक विचलन')+' '+units(q.variation)+' · '+t('First five slots, sample SD','पहले पाँच स्थान, नमूना मानक विचलन')+' '+units(q.baseline),
        t('Last minus first valid','अंतिम और पहले वैध मान का अंतर')+' '+units(q.drift),
        t('Possible high peaks','संभावित ऊँचे शिखर')+' '+(a.length-q.missing<5?t('need five values','पाँच मान चाहिए'):q.peaks.join(', ')||'0'),
        limits?t('At or beyond sensor limits','सेंसर सीमा पर या बाहर')+' '+(q.rails.join(', ')||'0'):t('Clipping unknown without sensor limits.','सेंसर सीमा बिना संतृप्ति अज्ञात है।'),
        times?t('Mean interval, sample SD in seconds','औसत अंतराल, नमूना मानक विचलन सेकंड में')+' '+number(q.interval)+', '+number(q.jitter)+' · '+t('Repeated / reversed / missing times','दोहराया / उलटा / ग़ायब समय')+' '+q.duplicates+' / '+q.backwards+' / '+times.filter(x=>x===null).length:t('No timestamps to check sampling intervals.','नमूना अंतराल की जाँच के लिए समय उपलब्ध नहीं।')
      ];
      const list = make(report,'ul');
      lines.forEach(text=>make(list,'li',text));
      make(report,'p',t('Original samples only. Variation estimates noise only under steady conditions. A difference can suggest drift. Repeated values may be genuine. Peaks exceed the median by over three scaled median absolute deviations. Check the source before excluding data.',
        'केवल मूल नमूने। स्थिर दशा में ही फैलाव से शोर का अनुमान लगाएँ। अंतर में बहाव संभव है। समान मान सही भी हो सकते हैं। शिखर माध्यिका से तीन मापित माध्यिका निरपेक्ष विचलन से अधिक हैं। हटाने से पहले स्रोत जाँचें।'));
    }
    inspect();

    // The vertical mapping is frozen across all revisions. Neither the drawing
    // nor playback interpolates across gaps.
    const pitch=i=>260+470*i;
    const x=i=>n===1 ? 50 : 12+76*i/(n-1);
    const y=v=>72-48*ratio(v);
    const svgNS='http://www.w3.org/2000/svg';
    const svg=document.createElementNS(svgNS,'svg');
    svg.setAttribute('width','100%'); svg.setAttribute('height','100%');
    plot.append(svg);
    function draw(tag,attrs,text) {
      const el=document.createElementNS(svgNS,tag);
      Object.entries(attrs).forEach(([k,v])=>el.setAttribute(k,v));
      if(text!=null) el.textContent=text;
      svg.append(el);
      return el;
    }
    let marker;
    function render() {
      svg.replaceChildren();
      for (const level of [24,48,72])
        draw('line',{x1:'4%',x2:'96%',y1:level+'%',y2:level+'%',stroke:'#bbd9d5','stroke-dasharray':'3 4'});
      marker=draw('line',{y1:'8%',y2:'82%',stroke:'#95cbc5','stroke-width':10,opacity:.6});
      const show = (arr,ghost) => {
        const stroke=ghost?'#45566b':'#006b61';
        const points=[];
        arr.forEach((v,i)=>{
          const pos=x(i)+'%', gap=!finite(v), top=(gap?48:y(v))+'%';
          if (!gap && i>0 && finite(arr[i-1])) {
            draw('line',{x1:x(i-1)+'%',y1:y(arr[i-1])+'%',x2:pos,y2:top,
              stroke,'stroke-width':ghost?2:3,'stroke-dasharray':ghost?'5 5':'none'});
          }
          if(!ghost) points.push({v,i,pos,gap,top});
        });
        points.forEach(({v,i,pos,gap,top})=>{
          if (n<=5 || i===0 || i===n-1) {
            draw('text',{x:pos,y:'96%','text-anchor':'middle',fill:'#344c5e','font-size':13},'#'+(i+1));
            if (!gap && n<=4 && number(v).length<=6)
              draw('text',{x:pos,y:top,dy:-12,'text-anchor':'middle',fill:'#102d40','font-size':14,'font-weight':700},number(v));
          }
          if (gap) {
            if (n<=50 || !i || finite(arr[i-1]))
              draw('text',{x:pos,y:top,dy:6,'text-anchor':'middle',fill:'#914400','font-size':23},'×');
          } else if (n<=60 || i===disputed || i===confirmed) {
            const disputedPoint=i===disputed && i!==confirmed && (arr===a||arr[i]===a[i]);
            draw('circle',{cx:pos,cy:top,r:n<=30?6:3,fill:disputedPoint?'#ffbf63':'#fff',
              stroke:disputedPoint?'#83420d':stroke,'stroke-width':3});
          }
        });
      };
      if (a!==values) show(a,true);
      show(values,false);
      marker.dot=draw('circle',{r:10,fill:'none',stroke:'#122738','stroke-width':2});
    }
    function status(i,arr=values) {
      const marks=[step(i,arr)];
      if(finite(arr[i])) {
        marks.push(state(i,arr));
        if(i===jump.min && i!==jump.max) marks.push(cues.min[0]);
        if(i===jump.max && i!==jump.min) marks.push(cues.max[0]);
        if(arr!==a && crossing(a,arr,i)) marks.push(cues.crossing[0]);
      }
      return [short(i,arr),...marks,source(i)].filter(Boolean).join(' · ');
    }
    function focusPoint(i) {
      const changed = index!==i;
      index=i;
      const cx=x(i)+'%';
      marker.setAttribute('x1',cx);
      marker.setAttribute('x2',cx);
      marker.dot.setAttribute('cx',cx);
      marker.dot.setAttribute('cy',(finite(values[i])?y(values[i]):48)+'%');
      slider.value=i+1;
      const text=status(i);
      slider.setAttribute('aria-valuetext',text);
      info.textContent=text;
      prev.setAttribute('aria-disabled',i===0);
      next.setAttribute('aria-disabled',i===n-1);
      if (changed && onSelect) onSelect(i);
    }
    function switchSeries(name) {
      if (root.isConnected) stopGraph();
      feedback.textContent='';last=null;
      values=name==='raw'?a:name==='revised'?b:filter(a,name);
      jump=bounds(values);
      seriesLabel.hidden=values===a&&!b;
      seriesLabel.textContent=currentName()+' · '+unit;
      key.textContent=values===a?t('Playing original values.','मूल मान सुन रहे हैं।'):
        t('Dashed line shows the original where connected. Solid line and notes follow the selected series on the same scale.',
          'टूटी रेखा मूल जुड़े मान दिखाती है। ठोस रेखा और सुर चुनी शृंखला के हैं। पैमाना एक है।');
      if (values!==a && values!==b) key.textContent+=' '+t(
        'Each estimate uses this and two preceding original points. A gap resets the window. A moving average delays a steady ramp by one sample. A median can remove a genuine peak. Never substitute either for a measurement.',
        'हर अनुमान वर्तमान और पिछले दो मूल मानों से है। अंतराल पर फिर से शुरू करें। समान बढ़त में औसत एक नमूना पीछे है। माध्यिका असली शिखर छिपा सकती है। अनुमान को माप न मानें।');
      render();focusPoint(index);updateTable();
    }
    function describeTrend() {
      let up=0,down=0,flat=0;
      values.forEach((x,i)=>{
        const before=values[i-1];
        if(finite(x)&&finite(before)) {
          if(x===before) flat++;
          else if(x>before) up++;
          else down++;
        }
      });
      return t('Adjacent pairs','पास के जोड़े')+' · '+t('rising','बढ़ते')+' '+up+
        ', '+t('falling','घटते')+' '+down+', '+t('level','समान')+' '+flat+
        ', '+t('incomplete','अधूरे')+' '+(n-1-up-down-flat)+'.';
    }
    function compareText(v,w) {
      if(!finite(v)||!finite(w)) return t('Cannot compare across a missing value.','मान ग़ायब है, तुलना संभव नहीं।');
      const diff=w-v;
      return t('Change','बदलाव')+' '+measure(diff)+(v!==0?' ('+number(100*diff/Math.abs(v))+'%)':
        t(' · no percentage from zero',' · शून्य से प्रतिशत नहीं निकलता'));
    }
    function prefs() { return typeof accessPrefs==='function'?accessPrefs():{}; }
    function localSpeech(text) {
      stopGraph();
      feedback.textContent=text;
      if(prefs().silent||!volume) return;
      const lang=t('en','hi');
      const synth=window.speechSynthesis;
      const voice=synth?.getVoices().find(v=>v.localService && v.lang.toLowerCase().split(/[-_]/)[0]===lang);
      if(!voice || !window.SpeechSynthesisUtterance) {
        feedback.textContent+=' '+t('Local voice unavailable. Text remains available.','स्थानीय वाणी उपलब्ध नहीं। पाठ पढ़ सकते हैं।');
        return;
      }
      const utter=new SpeechSynthesisUtterance(text);
      utter.voice=voice;utter.lang=voice.lang;
      utter.volume=volume/100;utter.rate=prefs().speechRate||1;
      const cancel=()=>synth.cancel();
      playing=cancel;
      utter.onend=utter.onerror=()=>{if(playing===cancel) playing=null;};
      synth.cancel();synth.speak(utter);
    }
    function sequence(i,arr,selected) {
      const marks=[];
      const v=arr[i];
      if (!finite(v)) return ['gap'];
      if (!cueMode) return marks;
      if (selected) marks.push('selected');
      if(arr===a||(arr===b && arr[i]===a[i])) {
        if(i===confirmed) marks.push('confirmed');
        else if(i===disputed) marks.push('disputed');
      }
      if(arr!==a&&crossing(a,arr,i)) marks.push('crossing');
      const extrema = arr===values ? jump : bounds(arr);
      if(i===extrema.min && i!==extrema.max) marks.push('min');
      if(i===extrema.max && i!==extrema.min) marks.push('max');
      if(finite(arr[i-1]) && arr[i-1]!==v) marks.push(arr[i-1]<v?'up':'down');
      return marks;
    }

    // Only schedule one observation at a time. A new gesture invalidates any
    // pending resume and cancels all currently sounding oscillators.
    let last=null;
    async function play(items) {
      stopGraph();
      window.speechSynthesis?.cancel();
      last=items;
      const oscs=new Set();
      let timer, vibrated=false;
      const cancel=()=>{
        clearTimeout(timer);
        for (const osc of oscs) osc.stop();
        if(vibrated) { try { navigator.vibrate(0); } catch { /* permission changed */ } }
      };
      playing=cancel;
      let sound=!prefs().silent && volume>0;
      if(sound) {
        try {
          context ??= new (window.AudioContext||window.webkitAudioContext)();
          if(context.state==='suspended') await context.resume();
          sound=context.state==='running';
        } catch { sound=false; }
      }
      if(playing!==cancel) return;
      const warning=sound?'':t('Sound off or unavailable. ','ध्वनि बंद या अनुपलब्ध है। ');
      const note=(frequency,start,duration) => {
        if(!sound) return;
        const osc=context.createOscillator(),gain=context.createGain();
        osc.frequency.value=frequency;
        gain.gain.setValueAtTime(0,start);
        gain.gain.linearRampToValueAtTime(.095*volume/100,start+.007);
        gain.gain.linearRampToValueAtTime(0,start+duration);
        osc.connect(gain).connect(context.destination);
        oscs.add(osc);
        osc.onended=()=>{oscs.delete(osc);osc.disconnect();gain.disconnect();};
        osc.start(start); osc.stop(start+duration);
      };
      function tick(k) {
        if(playing!==cancel) return;
        if(!wrap.isConnected) { stopGraph();return; }
        if(k===items.length) {playing=null;return;}
        const {i,arr=values,selected=false,cue,label}=items[k];
        const marks=cue?[cue]:sequence(i,arr,selected);
        if(!cue) {
          if(arr===values) focusPoint(i);
          else feedback.textContent=warning+label+' · '+short(i,arr);
          if(arr===values) feedback.textContent=warning+(label||'');
        } else feedback.textContent=warning+label;
        if(playing!==cancel) return;
        if(navigator.vibrate && (prefs().vibrate??vibration)) {
          try {
            vibrated=navigator.vibrate(marks.includes('gap')?[40,50,40]:marks.includes('disputed')?80:20);
          } catch { /* Vibration may be disallowed. Keep the text and sound active. */ }
        }
        let start=sound?context.currentTime:0;
        let ms=0;
        marks.forEach(mark=>{
          for (const hz of cues[mark][1]) {
            note(hz,start+ms/1000,.065/pace);
            ms+=88/pace;
          }
        });
        if(!marks.includes('gap')) note(cue?495:pitch(ratio(arr[i])),start+ms/1000,.43/pace);
        timer=setTimeout(()=>tick(k+1),ms+590/pace);
      }
      tick(0);
    }
    function choose(i) {
      if(i<0||i>=n) return;
      play([{i,selected:true}]);
    }
    function move(actionName) {
      if (!wrap.isConnected) { if(active===move) active=null; return false; }
      active=move;
      if(Number.isInteger(actionName)&&actionName>=0&&actionName<n){focusPoint(actionName);return true}
      const all=values.map((_,i)=>({i,arr:values}));
      const lo=+from.value,hi=+to.value;
      const message=text=>{stopGraph();feedback.textContent=text;};
      switch(actionName) {
        case 'play':play(all);break;
        case 'range':play(lo<=hi?all.slice(lo,hi+1):all.slice(hi,lo+1).reverse());break;
        case 'point':choose(index);break;
        case 'next':case 'previous':{
          const i=index+(actionName==='next'?1:-1);
          if(i<0||i>=n) message(t('End of range','सीमा पर हैं'));
          else choose(i);
          break;
        }
        case 'stop':window.speechSynthesis?.cancel();message(t('Stopped','रुका'));break;
        case 'repeat':play(last||all);break;
        case 'read':case 'source':localSpeech(currentName()+' · '+status(index));break;
        case 'trend':localSpeech(describeTrend());break;
        case 'compare':localSpeech(short(lo)+' → '+short(hi)+' · '+compareText(values[lo],values[hi]));break;
        case 'both':case 'series':{
          const target=values===a?b:values;
          if(!target) {message(t('Choose a second series first.','पहले दूसरी शृंखला चुनें।'));break;}
          const title=target===b?revisedName:currentName();
          if(actionName==='both') {
            play([...a.map((_,i)=>({i,arr:a,label:rawName})),...target.map((_,i)=>({i,arr:target,label:title}))]);
            break;
          }
          const both=rawName+' '+measure(a[index])+' → '+title+' '+measure(target[index])+' · '+compareText(a[index],target[index]);
          play([{i:index,arr:a,label:both},{i:index,arr:target,label:both}]);break;
        }
        case 'min':case 'max':case 'gap':case 'change':case 'disputed':{
          if(actionName==='gap' && jump.gap===null && b && bounds(b).gap!==null) {
            series.value='revised';switchSeries('revised');
          }
          const i=actionName==='disputed'?disputed:jump[actionName];
          if(!Number.isInteger(i)||i<0||i>=n) {
            message(actionName==='gap'?t('No gaps here.','कोई अंतराल नहीं।'):t('No matching point.','बिंदु नहीं मिला।'));
          } else if(actionName==='change') localStep(i);
          else if(actionName==='gap') play([{i,selected:true,label:currentName()}]);
          else choose(i);
          break;
        }
        case 'rehearsal':
          stopGraph();more.open=true;rehearsal.open=true;rehearsal.querySelector('summary').focus();break;
        default:return false;
      }
      return true;
    }
    function localStep(i) {
      play([{i,selected:true,label:short(i-1)+' → '+short(i)+' · '+compareText(values[i-1],values[i])}]);
    }
    let pointer = null;
    function trace(event) {
      const rect=plot.getBoundingClientRect();
      const pct=(event.clientX-rect.left)/rect.width;
      const i=Math.max(0,Math.min(n-1,Math.round((pct-.12)/.76*(n-1))));
      if(index!==i || event.type==='pointerdown') choose(i);
    }
    plot.onpointerdown=e=>{
      if(!e.isPrimary||e.button!==0) return;
      pointer=e.pointerId;plot.setPointerCapture(pointer);trace(e);
    };
    plot.onpointermove=e=>{if(e.pointerId===pointer)trace(e);};
    plot.onlostpointercapture=plot.onpointercancel=()=>{pointer=null;};
    const activate=()=>{active=move;};
    wrap.addEventListener('focusin',activate);
    wrap.addEventListener('pointerdown',activate);
    if(root.isConnected) activate();
    series.value=b && options.startRevised?'revised':'raw';
    switchSeries(series.value);
    return ()=>{
      if(active===move) { stopGraph();active=null; }
      wrap.remove();
    };
  };
})();
