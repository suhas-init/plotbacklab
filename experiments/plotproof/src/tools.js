let sounds=[null,null],peakIndex=0,slot=0;
function soundPage(){
  return heading(t('sound'))+msg(bi('Experimental · estimates from the first usable window, 45–6000 Hz. Try 440 Hz with strong harmonics. Generated signals last two seconds.','प्रायोगिक · पहले नमूने से 45–6000 Hz अनुमान। 440 Hz के साथ प्रबल हार्मोनिक आज़माएँ। बने संकेत दो सेकंड के हैं।'))+
    '<div class="grid">'+panel('<h2>'+bi('Capture two signals','दो संकेत लें')+'</h2>'+
      options('slot',bi('Measure into','स्थान चुनें'),['A','B'],slot?'B':'A')+
      '<div class="cols">'+num('freq',bi('Tone (Hz)','सुर (Hz)'),440)+num('freqB',bi('Second tone (Hz)','दूसरा सुर (Hz)'),444)+'</div>'+
      row(btn('measure',bi('Analyse tone','सुर जाँचें'),'primary'),btn('harmonic',bi('Strong harmonics','प्रबल हार्मोनिक')),btn('playTone',bi('Play tone','सुर बजाएँ')))+
      row(btn('beat',bi('Play beats','बीट सुनें')),btn('mute',t('stop')))+
      '<p id="beatResult" role="status"></p>'+fileInput('wav',bi('Local WAV','स्थानीय WAV'),'.wav,audio/wav')+
      row(btn('mic',bi('Sample microphone','माइक्रोफ़ोन से मापें')),btn('endMic',t('stop')))+
      msg(bi('Use a steady tone in a quiet space. Only estimated peaks and spectrum are kept in this tab. No audio is saved.','शांत जगह में स्थिर सुर लें। केवल अनुमानित शिखर और स्पेक्ट्रम इस टैब में रहते हैं। ध्वनि सहेजी नहीं जाती।')))+
    panel('<h2>'+bi('Frequency spectrum','आवृत्ति स्पेक्ट्रम')+'</h2><div id="spectrum" class="stack"></div>'+
    row(btn('previous'),btn('next'))+'<p id="peak" role="status"></p><div id="compareSound"></div>')+'</div>';
}
const hz=f=>Number(f.toFixed(2))+' Hz';
function drawSpectrum(){
  const item=sounds[slot];
  $('previous').disabled=!item||peakIndex===0;
  $('next').disabled=!item||peakIndex>=item.peaks.length-1;
  $('spectrum').textContent=bi('Analyse a tone or choose a WAV file.','सुर जाँचें या WAV चुनें।');
  $('peak').textContent='';
  if(item){
    const key=item.origin===0?bi('Generated tone','बना सुर'):item.origin===1?bi('Generated harmonics','बने हार्मोनिक'):item.origin===2?bi('Local WAV','स्थानीय WAV'):bi('Microphone','माइक्रोफ़ोन');
    $('spectrum').innerHTML='<p class="coord">'+(slot?'B':'A')+' · '+key+'</p><p>'+
      bi('Dominant ','सबसे प्रबल ')+hz(item.peak)+' · '+bi('Fundamental estimate ','मूल आवृत्ति ')+hz(item.root)+
      ' · '+item.note+' ('+item.cents+bi(' cents',' सेंट')+')</p>';
    const c=canvas(600,210);c.className='graph';c.setAttribute('aria-hidden','true');
    const ctx=c.getContext('2d');
    ctx.fillStyle='#0b2337';ctx.fillRect(0,0,600,210);ctx.fillStyle='#83f2d7';
    const maxFreq=Math.min(6000,item.bins.length*item.binHz),step=maxFreq/(600*item.binHz);
    for(let x=0;x<600;x++){
      const val=Math.max(...item.bins.slice(Math.floor(step*x),Math.ceil(step*(x+1))));
      const height=160*val/item.peaks[0].amp;
      ctx.fillRect(x,175-height,2,height);
    }
    ctx.font='16px sans-serif';ctx.fillText('0 Hz',6,201);ctx.fillText(hz(maxFreq),510,201);$('spectrum').append(c);
    const p=item.peaks[peakIndex];
    $('peak').textContent=bi('Peak ','शिखर ')+(peakIndex+1)+' / '+item.peaks.length+' · '+hz(p.hz)+' · '+
      (p.harmonic?bi('Harmonic ','हार्मोनिक ')+p.harmonic:bi('Unrelated peak','अलग शिखर'))+' · '+Math.round(100*p.amp/item.peaks[0].amp)+'%';
  }
  $('compareSound').textContent=sounds.every(Boolean)?'A '+hz(sounds[0].root)+' · B '+hz(sounds[1].root)+' · |Δ| '+hz(Math.abs(sounds[1].root-sounds[0].root)):
    bi('Measure both A and B to compare.','तुलना के लिए A और B दोनों मापें।');
}
function getFreq(id){
  const v=numeric($(id).value);
  if(v<50||v>1800)throw Error(bi('Use 50–1800 Hz.','50–1800 Hz चुनें।'));
  return v;
}
function analyse(data,rate,origin){
  sounds[slot]={...spectrum(data,rate),origin};
  peakIndex=0;drawSpectrum();say($('peak').textContent);
}
async function wav(file){
  const key=++revision;
  if(file.size>12000000)throw Error(t('fileError'));
  const bytes=await file.arrayBuffer();
  const header=new TextDecoder().decode(bytes.slice(0,12));
  if(!header.startsWith('RIFF')||!header.endsWith('WAVE'))throw Error(t('fileError'));
  const ctx=await soundOn();
  const data=await ctx.decodeAudioData(bytes);
  if(revision===key)analyse(data.getChannelData(0),data.sampleRate,2);
}
async function microphone(){
  disconnect();silence();window.speechSynthesis?.cancel();
  const key=deviceSession;
  const ctx=await soundOn();
  if(key!==deviceSession)return;
  const stream=await navigator.mediaDevices.getUserMedia({audio:{autoGainControl:false,echoCancellation:false,noiseSuppression:false}});
  if(key!==deviceSession){stream.getTracks().forEach(tr=>tr.stop());return}
  activeStream=stream;
  const input=ctx.createMediaStreamSource(stream),meter=ctx.createAnalyser();
  meter.fftSize=32768;input.connect(meter);
  $('status').textContent=bi('Measuring one window…','एक नमूना लिया जा रहा है…');
  try{
    await new Promise(resolve=>setTimeout(resolve,1000*meter.fftSize/ctx.sampleRate+220));
    if(key!==deviceSession)return;
    const data=new Float32Array(meter.fftSize);meter.getFloatTimeDomainData(data);
    disconnect();analyse(data,ctx.sampleRate,3);
  }finally{input.disconnect();meter.disconnect();stream.getTracks().forEach(tr=>tr.stop())}
}
const shortcuts=['place','up','hear','test','question','repeat','undo','help'];
function expressions(){
  return [['±',bi('plus or minus','धन या ऋण')],['Δ',bi('change in','परिवर्तन')],['²',bi('squared','वर्ग')],['√',bi('square root','वर्गमूल')],['×',bi('times','गुणा')],['÷',bi('divided by','भाग')],['≈',bi('approximately','लगभग')],['m/s',bi('metres per second','मीटर प्रति सेकंड')],['Hz',bi('hertz','हर्ट्ज़')],['°C',bi('degrees Celsius','डिग्री सेल्सियस')],['Ω',bi('ohms','ओम')]];
}
function phrase(i){
  return prefs.phrases[i]||[
    bi('I question this point.','मुझे इस बिंदु पर संदेह है।'),
    bi('Repeat the measurement.','माप दोहराएँ।'),
    bi('The evidence is incomplete.','प्रमाण अधूरा है।')][i];
}
function quickBoard(){
  return `<label>${bi('Scientific note','वैज्ञानिक टिप्पणी')}<textarea rows="3" maxlength="700" id="note">${esc(note)}</textarea></label>`+
    row(...expressions().map(([symbol,label],i)=>btn('symbol-'+i,symbol,'','aria-label="'+symbol+' · '+label+'"')))+
    row(...[0,1,2].map(i=>btn('phrase-'+i,phrase(i),'soft')))+row(btn('readNote',t('read')),btn('clearNote',bi('Clear note','टिप्पणी हटाएँ')));
}
function accessPage(){
  return heading(t('access'))+'<div class="grid">'+panel('<h2>'+bi('Editor shortcuts','संपादक की कुंजियाँ')+'</h2>'+
    msg(bi('Assign one letter or digit per action. Shortcuts work only in the editor, outside typing fields. Leave blank to disable.','हर काम के लिए एक अक्षर या अंक चुनें। कुंजियाँ संपादक के लिखने वाले खानों के बाहर चलेंगी। खाली छोड़कर बंद करें।'))+
    '<div class="cols">'+shortcuts.map(k=>field('key-'+k,t(k),prefs.keys[k]||'','text','maxlength="1"')).join('')+'</div>'+
    [0,1,2].map(i=>field('custom-'+i,bi('Phrase ','वाक्य ')+(i+1),prefs.phrases[i]||'','text','maxlength="100" placeholder="'+esc(phrase(i))+'"')).join('')+
    msg(bi('Custom phrases and settings are saved on this device when possible. Avoid personal details.','सेटिंग और वाक्य संभव होने पर इसी उपकरण पर सहेजे जाते हैं। निजी जानकारी न दें।'))+
    row(btn('save',t('save'),'primary'),btn('clearPrefs',bi('Reset settings','सेटिंग रीसेट करें'))))+
    panel('<h2>'+bi('Expression & phrase board','सूत्र और वाक्य')+'</h2>'+quickBoard())+'</div>';
}
function setKeys(){
  const keys={};
  for(const k of shortcuts){
    const v=$('key-'+k).value.trim().toLowerCase();
    if(!v)continue;
    if(!/^[\p{L}\d]$/u.test(v)||Object.values(keys).includes(v))throw Error(bi('Use a different letter or digit for each shortcut.','हर काम के लिए अलग अक्षर या अंक चुनें।'));
    keys[k]=v;
  }
  prefs.keys=keys;prefs.phrases=[0,1,2].map(i=>$('custom-'+i).value.trim());
  say(bi('Settings updated.','सेटिंग बदली गई।'));savePrefs();render();
}
