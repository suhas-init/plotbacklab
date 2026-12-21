// Views share a single, local notebook. A draft never replaces a completed record.
const el=id=>document.getElementById(id)
const esc=s=>String(s??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]))
const num=n=>n==null?'—':Number(n.toPrecision(6))
let language='en', page='home', dispose, draft=null, records=[], consent=false, storageError=false
const t=(en,hi)=>language==='hi'?hi:en
const main=el('main'), cacheKey='pb-lab-1'
const btn=(id,label,primary=false)=>`<button id="${id}" class="${primary?'primary':''}">${esc(label)}</button>`
const field=(key,label,required=false)=>`<label>${esc(label)}<textarea rows="2" maxlength="600" data-field="${key}" id="${key}" ${required?'required':''}>${esc(draft[key])}</textarea></label>`
const notice=s=>{el('status').textContent=s}
const names=()=>({
  home:t('Home','मुखपृष्ठ'), start:t('Start the investigation','जाँच शुरू करें'),
  library:t('Experiments','प्रयोग'),measure:t('Measure a swing','दोलन मापें'),twin:t('What changed?','क्या बदला?'),
  fit:t('Fit a graph','ग्राफ़ का विश्लेषण'),exam:t('Practical exam','प्रायोगिक परीक्षा'), teacher:t('Teacher replay','शिक्षक समीक्षा'),
  builder:t('Create a lesson','पाठ बनाएँ'),cost:t('School costs','स्कूल की लागत'),duo:t('Duo fault replay','डुओ त्रुटि जाँच'),
  device:t('Device checks','उपकरण जाँच'),privacy:t('Privacy & storage','गोपनीयता और संग्रह'),help:t('Ask the lab','प्रयोग से पूछें')
})
const choices=()=>({keep:t('Keep','रखें'),correct:t('Correct','सुधारें'),repeat:t('Repeat','दोहराएँ'),clarify:t('Request evidence','प्रमाण माँगें')})
const route=(key,more='')=>`<button class="tile" data-go="${key}"><strong>${names()[key]} →</strong>${more?'<span>'+more+'</span>':''}</button>`
function persist(){
  if(!consent)return
  try{localStorage.setItem(cacheKey,JSON.stringify({records,draft,language}))}
  catch{notice(t('Storage unavailable. This tab still has your work. Export before closing.','संग्रह उपलब्ध नहीं। काम इस टैब में है। बंद करने से पहले निर्यात करें।'))}
}
function restore(){
  try{
    const raw=localStorage.getItem(cacheKey)
    if(!raw)return
    const data=JSON.parse(raw),d=data.draft
    const valid=a=>Array.isArray(a)&&a.length>0&&a.length<=200&&a.every(n=>n===null||Number.isFinite(n))
    if(d && (!Number.isFinite(d.begin)||!Array.isArray(d.attempts)||
      d.attempts.some(x=>!Array.isArray(x)||x.length!==2||!Object.hasOwn(choices(),x[0]))||
      (d.custom&&(!valid(d.custom.original)||typeof d.custom.evidence!=='string'||typeof d.custom.source!=='string'))||
      (d.stage>0&&!Object.hasOwn(choices(),d.initial))||(d.stage>1&&!Object.hasOwn(choices(),d.decision))))throw Error()
    if(!Array.isArray(data.records)||data.records.some(r=>!valid(r.original)||!valid(r.revised)||typeof r.subject!=='string'||!Array.isArray(r.events))||
      (d&&(!(lessonIds.includes(d.id)||d.custom&&valid(d.custom.original))||!Array.isArray(d.events)||![0,1,2,3].includes(d.stage))))throw Error()
    records=data.records;draft=d;consent=true;language=data.language==='hi'?'hi':'en'
  }catch{storageError=true}
}
function eventLog(tag){
  if(draft&&draft.events.length<198)draft.events.push(Math.max(0,Date.now()-draft.begin)+' ms · '+draft.stage+' · '+tag)
}
function scenario(){return draft.custom||lesson(draft.id)}
function launchScenario(custom,id='custom',exam=false,minutes=0){
  if(draft&&!confirm(t('Replace your unfinished investigation?','अधूरी जाँच बदलें?')))return
  draft={id,custom,exam,minutes,stage:0,begin:Date.now(),events:[],prediction:'',initial:'',decision:'',reason:'',viva:'',attempts:[],picked:null}
  eventLog('start');eventLog('source selected');go('work')
}
function go(to){
  if(draft?.exam&&!['work','home','privacy','device'].includes(to)){
    notice(t('Finish or discard the exam before opening other tools.','दूसरे साधन खोलने से पहले परीक्षा पूरी करें या हटाएँ।'));return
  }
  if(to==='start'){launchScenario(null,'failed');return}
  page=to;persist();render()
}
function deleteRecord(id){records=records.filter(r=>r.id!==id);persist();render()}
function menu(open=false){
  el('nav').hidden=!open
  el('menu').setAttribute('aria-expanded',String(open))
  el('menu').textContent=t('Tools','साधन')+(open?' −':' +')
}
function render(focus=true){
  if(typeof dispose==='function')dispose()
  dispose=null;stopGraph();menu();notice('')
  document.documentElement.lang=language
  el('skip').textContent=t('Skip to investigation','जाँच पर जाएँ')
  el('lang').textContent=t('हिन्दी','English')
  el('lang').lang=t('hi','en')
  el('nav').innerHTML='<div class="grid">'+Object.keys(names()).filter(k=>!['home','start'].includes(k)).map(k=>route(k)).join('')+'</div>'
  el('foot').innerHTML='<div class="row">'+btn('storage',consent?t('Saved locally','स्थानीय संग्रह'):t('Private session','निजी सत्र'))+t('PlotBack · Offline Evidence Lab','प्लॉटबैक · ऑफ़लाइन प्रमाण प्रयोगशाला')+'</div>'
  el('storage').onclick=()=>go('privacy')
  main.innerHTML='<h1>'+esc(names()[page])+'</h1><div id="panel"></div>'
  const root=el('panel')
  switch(page){
    case 'home':homeView();break
    case 'work':investigate();break
    case 'library':library(root);break
    case 'exam':examView(root);break
    case 'measure':dispose=measurePanel(root);break
    case 'fit':case 'twin':dispose=modelPanel(root,page);break
    case 'teacher':case 'builder':case 'cost':dispose=teacherPanel(root,records,page==='teacher'?'replay':page);break
    case 'device':devicePanel(root);break
    case 'duo':mountDuo(root,language==='hi');break
    case 'help':tutor(root);break
    case 'privacy':privacy(root);break
  }
  refreshAccess()
  document.title=main.querySelector('h1').textContent+' · PlotBack'
  if(focus){const h=main.querySelector('h1');h.tabIndex=-1;h.focus({preventScroll:true});scrollTo(0,0)}
}
function homeView(){
  main.innerHTML=`${storageError?'<p class="note">'+t('Saved work could not be loaded. Check storage settings.','संग्रह नहीं खुला। सेटिंग जाँचें।')+'</p>':''}
    ${draft?'<div class="row card">'+btn('resume',t('Resume investigation','जाँच जारी रखें'),true)+btn('discard',t('Discard draft','मसौदा हटाएँ'))+'</div>':''}
    <section class="hero"><div><p class="eyebrow">${t('EVIDENCE LAB   /   01','प्रमाण प्रयोगशाला   /   01')}</p>
    <h1>${t('Can you hear the mistake?','क्या आपको गलती सुनाई देती है?')}</h1>
    <p>${t('Three pendulum readings. One jumps out. Would you trust it?','लोलक के तीन माप। एक सबसे अलग है। क्या उस पर भरोसा करेंगे?')}</p>
    ${btn('begin',names().start,true)}</div>
    <svg aria-hidden="true" viewBox="0 0 300 245" fill="none">
    <g stroke="#81c6cb" stroke-dasharray="2 6"><path d="M12 168H288M12 116H288M12 64H288M12 12H288"/></g>
    <path d="M18 78L142 75L270 24" stroke="#84efdb" stroke-width="3"/>
    ${[78,75,24].map((y,i)=>`<g transform="translate(${i*124+20} ${y})" stroke="${i===2?'#ffcf79':'#83efdb'}" stroke-linecap="round"><path d="M0 0V${175-y}" stroke-width="4" opacity=".45"/><circle r="8" fill="#103449" stroke-width="4"/></g>`).join('')}
    <g stroke-linecap="round" stroke-width="3">${Array.from({length:49},(_,i)=>{
      const h=2+Math.abs(Math.cos(i*1.4))*Math.pow(Math.sin(i*Math.PI/16),2)*(i>32?23:15)
      return `<path stroke="${i>32?'#ffcf79':'#83efdb'}" d="M${6+6*i} ${211-h}v${2*h}"/>`
    }).join('')}</g></svg></section>
    <p class="meta muted">${t('Practice data · English & Hindi · No account or equipment needed','अभ्यास डेटा · हिन्दी और अंग्रेज़ी · खाता या उपकरण आवश्यक नहीं')}</p>
    <div class="grid">${route('measure',t('Time your own experiment.','अपने प्रयोग का समय लें।'))}
    ${route('teacher',t('Open an Evidence Passport.','प्रमाण पासपोर्ट खोलें।'))}${route('library',t('Explore light, circuits and more.','प्रकाश, परिपथ और अन्य प्रयोग।'))}</div>
    <h2>${t('Explore the science','विज्ञान समझें')}</h2><div class="grid">${['twin','fit','exam','help','builder','cost','device','duo','privacy'].map(k=>route(k)).join('')}</div>`
  el('begin').onclick=()=>go('start')
  if(draft){
    el('resume').onclick=()=>go('work')
    el('discard').dataset.noAuto=''
    el('discard').onclick=()=>{if(confirm(t('Delete the unfinished work?','अधूरा काम हटाएँ?'))){draft=null;go('home')}}
  }
}
function privacy(root){
  root.innerHTML=`<p>${t('Anyone sharing this browser profile may see local work. Save only with consent. File storage varies by browser. Keep a Passport for reliable handoff.','इस ब्राउज़र का उपयोग करने वाले अन्य लोग सहेजा काम देख सकते हैं। सहमति से ही सहेजें। फ़ाइल संग्रह अलग हो सकता है। पासपोर्ट भी रखें।')}</p>
    ${btn('save',consent?t('Remove notebook from disk · keep in tab','संग्रह हटाकर टैब में रखें'):t('Save notebook and resume after reload','कॉपी सहेजें और फिर खोलें'),true)}
    ${btn('clear',t('Clear notebook and timer drafts','कॉपी और टाइमर के मसौदे मिटाएँ'))}
    <p class="meta">${t('Timing drafts use a separate opt-in. Clear does not delete downloaded files.','टाइमर के मसौदे अलग से सहेजें। डाउनलोड की गई फ़ाइलें नहीं मिटेंगी।')}</p>`
  el('clear').dataset.noAuto=''
  if(storageError)el('save').textContent=t('Remove unreadable saved notebook','अपठनीय कॉपी हटाएँ')
  el('save').onclick=()=>{
    if(consent||storageError){
      if(!confirm(t('Remove saved data from storage?','सहेजा डेटा हटाएँ?')))return
      try{localStorage.removeItem(cacheKey);storageError=false}catch{notice(t('Cannot access storage.','संग्रह उपलब्ध नहीं।'));return}
      consent=false
    }else{
      try{localStorage.setItem(cacheKey,JSON.stringify({records,draft,language}));consent=true}catch{notice(t('Storage unavailable. Use this tab.','संग्रह उपलब्ध नहीं। इसी टैब में रहें।'));return}
    }
    render()
  }
  el('clear').onclick=()=>{
    if(confirm(t('Clear all investigations and measurement drafts?','सभी जाँच और माप मसौदे हटाएँ?'))){
      draft=null;records=[];consent=false;clearMeasureDraft()
      try{localStorage.removeItem(cacheKey);storageError=false}catch{storageError=true}
      go('home')
    }
  }
}
function library(root){
  const done=id=>records.filter(r=>r.lesson===id).at(-1)
  const retry=lessonIds.filter(id=>done(id)?.review)
  const card=id=>`<button class="tile" data-lesson="${id}"><strong>${lesson(id).title}</strong><span>${lesson(id).question}</span></button>`
  root.innerHTML=(retry.length?`<h2>${t('Revisit these ideas','फिर से अभ्यास करें')}</h2><div class="grid">${retry.map(card).join('')}</div>`:'')+
    `<h2>${t('Practice library','अभ्यास संग्रह')}</h2><div class="grid">${lessonIds.map(card).join('')}</div>`
}
function examView(root){
  root.innerHTML=`<div class="card"><h2>${t('Time ten full swings','दस पूरे दोलनों का समय लें')}</h2>
    <p>${t('Practice assessment with supplied data. Set up a string, a bob and a timer or use the sample log. Start and finish at the same point in the same direction. Use a small angle and keep the swing path clear.','दिए डेटा से अभ्यास परीक्षा। धागा, गोलक और टाइमर या नमूना रिकॉर्ड लें। एक ही दिशा और स्थान पर शुरू और समाप्त करें। कोण छोटा और रास्ता खाली रखें।')}</p>
    <form><label><input type="checkbox" required> ${t('I checked the setup or sample log.','मैंने व्यवस्था या नमूना रिकॉर्ड जाँचा।')}</label>
    <label>${t('Time allowance in minutes · 0 for untimed, no automatic submission','समय सीमा मिनट में · 0 बिना सीमा, स्वतः जमा नहीं होगा')}<input type="number" id="minutes" value="0" min="0" max="360" required></label>
    <button class="primary">${t('Begin without hints','बिना संकेत शुरू करें')}</button></form></div>`
  root.querySelector('form').onsubmit=e=>{e.preventDefault();launchScenario(null,'failed',true,Number(el('minutes').value))}
}
function revisedSeries(c,d){
  const a=[...c.original],i=a.length-1
  if(d.decision==='repeat'||d.decision==='clarify')a[i]=null
  if(d.decision==='correct'&&Number.isFinite(c.correction))a[i]=c.correction
  return a
}
function investigate(){
  const d=draft,c=scenario(),k=d.stage,a=c.original,last=a.length-1
  const options=choices(),exam=d.exam
  const ask=c.question||t('Can you trust the final observation?','क्या अंतिम माप भरोसेमंद है?')
  const revised=revisedSeries(c,d)
  const stem=k===0?ask:k===1?t('Check the source','स्रोत जाँचें'):k===2?t('Defend your decision','निर्णय समझाएँ'):t('Review before saving','सहेजने से पहले जाँचें')
  const corrected=c.expected==='correct', open=c.expected==='open'
  const supported=open||c.expected===d.decision||d.id==='missing'&&d.decision==='repeat'
  const question=t('Reading','माप')+' #'+a.length+' ('+num(a[last])+' '+c.unit+') · '+(d.decision==='repeat'?t('What will you change when you repeat this trial?','दोहराते समय क्या बदलेंगे?'):
    d.decision==='clarify'?t('Which independent check would settle this?','कौन सी स्वतंत्र जाँच निर्णय में मदद करेगी?'):
    d.decision==='correct'?t('What source justifies a correction rather than a guess?','कौन सा स्रोत सुधार का आधार है?'):
    t('Which new fact would make you reconsider?','किस नए प्रमाण से आपका विचार बदलेगा?'))
  const coach=d.decision==='correct'&&!corrected?t('Look for a documented replacement. A prediction alone cannot correct a record.','सुधार के लिए प्रमाणित मान खोजें। केवल अनुमान से सुधार नहीं कर सकते।'):
    d.decision==='keep'?t('Can you verify both the unit and how the reading was taken?','इकाई और माप लेने का तरीका दोनों जाँचें।'):
    d.decision==='repeat'?t('Before repeating, look for a second observation that already settles the question.','दोहराने से पहले जाँचें कि क्या दूसरा माप पहले ही प्रश्न हल करता है।'):
    t('Which part of the original record is already verified?','मूल रिकॉर्ड का कौन सा हिस्सा प्रमाणित है?')
  const select=key=>`<fieldset><legend>${key==='initial'?t('Your first decision','पहला निर्णय'):t('Your decision after checking','जाँच के बाद निर्णय')}</legend><div class="row">${Object.entries(options).map(([id,label])=>`<label><input type="radio" name="vote" value="${id}" data-field="${key}" ${d[key]===id?'checked':''} required> ${label}</label>`).join('')}</div></fieldset>`
  const log=`<div class="note"><strong>${t('Source record','स्रोत रिकॉर्ड')}</strong><br>${esc(c.evidence)}</div>`
  const mean=revised.filter(Number.isFinite)
  const reason=c.why||t('Compare the final entry with the supplied record. Discuss your justification with a teacher.','अंतिम माप का रिकॉर्ड से मिलान करें। अपना तर्क शिक्षक से साझा करें।')
  const invalid=!open&&!supported
  const checks=[
    t('Source','स्रोत')+' · '+c.source+' · '+c.unit,
    t('Original readings available','मूल माप उपलब्ध')+' '+a.filter(Number.isFinite).length+'/'+a.length,
    t('Calibration','अंशांकन')+' · '+(c.calibration||t('No independent calibration attached','स्वतंत्र अंशांकन संलग्न नहीं')),
    t('Repeatability','पुनरावृत्ति')+' · '+t('Only compare trials with matching conditions.','समान परिस्थितियों के प्रयास ही मिलाएँ।'),
    t('Uncertainty','अनिश्चितता')+' · '+(c.uncertainty||t('Unknown. Do not assume zero.','अज्ञात। शून्य न मानें।'))
  ]
  const outcome=invalid?t('Review the decision with a teacher','शिक्षक के साथ निर्णय जाँचें'):d.decision==='repeat'?t('Repeat measurement','माप दोहराएँ'):
    d.decision==='clarify'||open||revised.includes(null)?t('Additional evidence required','अधिक प्रमाण चाहिए'):t('Ready for review','समीक्षा के लिए तैयार')
  let body=''
  if(k===0){
    body=`${c.objective?'<p>'+esc(c.objective)+'</p>':''}<p>${esc(c.instructions)}</p>
      ${field('prediction',t('What do you expect? (optional)','आपका अनुमान (वैकल्पिक)'))}
      <div id="plot"></div>
      ${!exam&&c.assistant?'<p class="note"><strong>'+t('Rule-based suggestion','नियम का सुझाव')+'</strong> · '+esc(c.assistant)+'</p>':''}
      ${select('initial')}${field('firstReason',t('First thought (optional)','पहला विचार (वैकल्पिक)'))}`
  }else if(k===1){
    body=`<p>${t('First decision','पहला निर्णय')} · ${esc(options[d.initial])} · ${esc(a.map(num).join(' / '))} ${esc(c.unit)}</p>${log}
      ${!exam&&d.attempts.length?'<p role="status">'+coach+'</p>':''}
      ${select('decision')}
      ${exam?field('calculation',t('Show your period calculation and explain its limits.','आवर्त काल की गणना और उसकी सीमा लिखें।'),true):''}
      ${field('reason',t('What does the evidence tell you?','प्रमाण क्या बताता है?'),true)}`
  }else if(k===2){
    body=`${log}<p>${t('Your choice','आपका निर्णय')} · ${options[d.decision]}</p>
      ${!exam&&!open?`<div class="card"><h2>${t('Evidence check','प्रमाण जाँच')} · ${options[c.expected]}</h2>${esc(reason)}</div>`:''}
      <p>${t('Your notebook · original → proposed final value','आपकी कॉपी · मूल → प्रस्तावित अंतिम मान')} <strong>${num(a[last])} → ${num(revised[last])} ${esc(c.unit)}</strong></p>
      ${d.decision==='correct'&&!corrected?'<p class="note">'+t('No documented replacement. The original stays unchanged.','बदला हुआ माप प्रमाणित नहीं है। मूल माप सुरक्षित है।')+'</p>':''}
      <div id="plot"></div>
      ${!exam&&!invalid&&!open&&['failed','confirmed'].includes(d.id)&&mean.length?'<p>'+t('Mean of retained entries','रखे गए मापों का औसत')+' = '+num(mean.reduce((s,x)=>s+x,0)/mean.length)+' s</p>':''}
      <h2>${t('Practical viva','मौखिक परीक्षा')}</h2>${field('viva',question,true)}
      ${btn('speak',t('Hear the question','प्रश्न सुनें'))}
      ${!exam?btn('hint',t('Hint','संकेत'))+'<p id="hintText" role="status"></p>':''}
      ${field('nextTest',t('How would you test this in a different setup? (optional)','दूसरी व्यवस्था में इसे कैसे जाँचेंगे? (वैकल्पिक)'))}`
  }else{
    body=`<div class="card"><h2>${exam?t('Practical record','प्रयोग रिकॉर्ड'):outcome}</h2>
      <ul>${checks.map(x=>'<li>'+esc(x)+'</li>').join('')}</ul>
      <p>${esc(a.map(num).join(' / '))} → ${esc(revised.map(num).join(' / '))} ${esc(c.unit)}</p>
      <strong>${options[d.initial]} → ${options[d.decision]}</strong><p>${esc(d.reason)}</p>
      <p>${esc(d.calculation)} ${esc(question)} ${esc(d.viva)}</p>
      <p>${t('Text answers are for human review. Only share your record after checking it.','लिखित उत्तर शिक्षक जाँचेंगे। रिकॉर्ड जाँचने के बाद ही साझा करें।')}</p></div>
      <label><input id="confirmSave" type="checkbox" required> ${t('I have reviewed this record.','मैंने रिकॉर्ड जाँच लिया है।')}</label>`
  }
  main.innerHTML=`<p class="eyebrow">${esc(c.title)}  /  ${k+1} ${t('of','/')} 4</p><h1>${esc(stem)}</h1>
    <p class="muted">${esc(c.source)} · ${esc(c.unit)} <span id="clock"></span></p>
    <form id="flow">${body}<div class="row meta">
    <button class="primary" id="proceed" type="submit" data-no-auto>${[t('Reveal the source','स्रोत देखें'),t('Check my decision','निर्णय जाँचें'),t('Review my work','समीक्षा करें'),t('Save investigation','जाँच सहेजें')][k]}</button>
    ${k>0&&k!==1?'<button type="button" id="prevStep">'+t('Back','पीछे')+'</button>':''}</div></form>`
  if(k===1&&d.attempts.length)main.querySelector('h1').textContent=t('Review the source and try again','स्रोत जाँचकर फिर प्रयास करें')
  const form=el('flow')
  form.querySelectorAll('button:not(#proceed)').forEach(b=>b.type='button')
  let timer,cleanup
  if(d.minutes){
    const tick=()=>{const left=Math.ceil((d.begin+d.minutes*60000-Date.now())/1000)
      el('clock').textContent=left>0?' · '+left+t(' s left',' सेकंड शेष'):t(' · Time reached. Review before submitting.',' · समय पूरा। जमा करने से पहले जाँचें।')}
    tick();timer=setInterval(tick,1000)
  }
  if(el('plot')){
    cleanup=graphExplorer(el('plot'),{original:a,initialIndex:d.picked,startRevised:k===2,times:c.times,revised:k===2?revised:undefined,unit:c.unit,
      sources:a.map((_,i)=>i===last&&k===2?c.evidence:c.source),disputed:last,confirmed:k===2&&!exam&&c.expected==='keep'?last:undefined,
      onSelect:i=>{d.picked=i;persist()}})
    el('plot').querySelectorAll('button').forEach(b=>b.type='button')

  }
  dispose=()=>{clearInterval(timer);if(typeof cleanup==='function')cleanup();window.speechSynthesis?.cancel()}
  if(el('speak'))el('speak').onclick=()=>readLocal(question)
  let hints=0
  if(el('hint'))el('hint').onclick=()=>{
    eventLog('hint')
    el('hintText').textContent=hints++===0?t('Name one assumption you made.','अपनी एक धारणा बताएँ।'):t('Which independent instrument could test that assumption?','कौन सा स्वतंत्र यंत्र उसे जाँच सकता है?');persist()
  }
  if(el('prevStep'))el('prevStep').onclick=()=>{d.stage--;go('work')}
  form.oninput=e=>{
    const key=e.target.dataset.field
    if(!key)return
    d[key]=e.target.value
    if(key==='initial'||key==='decision')eventLog('choice '+d[key])
    persist()
  }
  form.onsubmit=e=>{
    e.preventDefault()
    if(!form.isConnected||e.submitter?.id!=='proceed')return
    if([...form.querySelectorAll('textarea[required]')].some(x=>!x.value.trim())){
      notice(t('Write your answer before continuing.','आगे बढ़ने से पहले उत्तर लिखें।'));return
    }
    if(k===1&&!exam&&!open&&!d.attempts.length&&d.decision!==c.expected&&!(d.id==='missing'&&d.decision==='repeat')){
      d.attempts.push([d.decision,d.reason]);eventLog('hint after first attempt');go('work');return
    }
    if(k<3){eventLog(['source revealed','decision recorded','viva recorded'][k]);d.stage++;go('work');return}
    eventLog('completed')
    const r={id:String(d.begin),date:new Date().toISOString(),lang:language,lesson:d.id,review:invalid||d.attempts.length>0,
      subject:(exam?t('Exam · ','परीक्षा · '):'')+c.title,source:c.source,unit:c.unit,original:a.slice(),revised,
      initial:options[d.initial]+' · '+(d.firstReason||''),decision:options[d.decision]+' · '+outcome,assistant:exam?'':c.assistant||'',
      prediction:d.prediction,evidence:c.evidence,reason:[...d.attempts.map(([x,y])=>options[x]+' · '+y),d.reason,d.calculation].filter(Boolean).join('\n'),
      viva:[question,d.viva,d.nextTest].filter(Boolean).join('\n'),calibration:checks[2],uncertainty:checks[4],events:d.events}
    if(!records.some(x=>x.id===r.id))records.unshift(r)
    draft=null;persist();renderDone(r)
  }
}
function renderDone(r){
  page='done';dispose?.();dispose=null;stopGraph()
  main.innerHTML=`<h1 tabindex="-1">${t('Investigation saved','जाँच सहेजी गई')}</h1>
    <p>${consent?t('Local notebook','स्थानीय कॉपी'):t('In this tab only. Export before closing.','केवल इस टैब में। बंद करने से पहले निर्यात करें।')}</p>
    <div class="card"><h2>${esc(r.subject)}</h2>${esc(r.decision)}<p>${esc(r.reason)}</p></div>
    <div class="grid">${route('teacher',t('Review and export your Passport.','पासपोर्ट देखें और निर्यात करें।'))}
    ${['failed','confirmed','missing','conflicting'].includes(r.lesson)?'<button class="tile" data-lesson="'+(r.lesson==='failed'?'confirmed':'failed')+'">'+t('Same numbers, different source →','वही अंक, अलग स्रोत →')+'</button>':''}
    <button class="tile" data-lesson="${r.lesson==='light'?'circuit':'light'}">${t('Transfer to another experiment →','दूसरा प्रयोग आज़माएँ →')}</button>${route('library')}</div>`
  main.querySelector('h1').focus();scrollTo(0,0)
}
function readLocal(s){
  stopGraph()
  const voice=window.speechSynthesis?.getVoices().find(v=>v.localService&&v.lang.startsWith(language))
  if(!voice||accessPrefs().silent){notice(t('Use the written question. No local voice selected.','लिखा हुआ प्रश्न पढ़ें। स्थानीय आवाज़ उपलब्ध नहीं।'));return}
  const u=new SpeechSynthesisUtterance(s);u.voice=voice;u.lang=voice.lang;u.rate=accessPrefs().speechRate
  speechSynthesis.cancel();speechSynthesis.speak(u)
}
function appCommand(action){
  if(action==='stop'){stopGraph();window.speechSynthesis?.cancel();return true}
  if(action==='back'){if(el('prevStep'))el('prevStep').click();else go('home');return true}
  if(action==='explain'){if(draft?.exam)return false;go('help');return true}
  if(['home','start','teacher','twin','measure','exam','help'].includes(action)){
    if(draft?.exam&&action!=='home')return false
    if(action==='start'&&draft){go('work');return true}
    go(action);return true
  }
  if(page==='work'&&['keep','correct','retry','clarify'].includes(action)){
    const input=document.querySelector('input[name=vote][value="'+(action==='retry'?'repeat':action)+'"]')
    if(input){input.click();input.focus();return true}
    return false
  }
  return graphMove(action)
}
document.addEventListener('click',e=>{
  const b=e.target.closest('button[data-go],button[data-lesson]')
  if(!b)return
  if(b.dataset.go)go(b.dataset.go)
  else launchScenario(null,b.dataset.lesson)
})
el('home').onclick=()=>go('home')
el('menu').onclick=()=>menu(el('nav').hidden)
el('lang').onclick=()=>{language=t('hi','en');persist();if(page==='done')page='teacher';render()}
restore();initAccess(el('access'));render(false)
