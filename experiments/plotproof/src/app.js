const $=id=>document.getElementById(id);
const esc=v=>escapeXML(v).replaceAll('"','&quot;').replaceAll("'","&#39;");
let prefs={hi:false,speak:false,vibrate:false,contrast:false,keys:{},phrases:[]};
try{Object.assign(prefs,JSON.parse(localStorage.getItem('plotproof-v1'))||{})}catch{}
const bi=(en,hi)=>prefs.hi?hi:en;
const terms={
  line:['Line','रेखा'],scatter:['Scatter','बिंदु'],bar:['Bar','स्तंभ'],gap:['Gap','रिक्त'],mono:['Monochrome','एक रंग'],
  build:['Build a graph','ग्राफ़ बनाएँ'],verify:['Verify a graph','ग्राफ़ जाँचें'],challenge:['Try a challenge','चुनौती लें'],
  paper:['Paper lab','कागज़ पर प्रयोग'],sound:['Sound lab','ध्वनि प्रयोग'],access:['Keys & phrases','कुंजियाँ और वाक्य'],
  source:['Observations','अवलोकन'],axes:['Axes & units','अक्ष और इकाइयाँ'],plot:['Your graph','आपका ग्राफ़'],
  cursor:['Coordinates','निर्देशांक'],remove:['Remove','हटाएँ'],move:['Move here','यहाँ लाएँ'],place:['Place point','बिंदु रखें'],
  up:['Up','ऊपर'],down:['Down','नीचे'],left:['Left','बाएँ'],right:['Right','दाएँ'],
  undo:['Undo','पूर्ववत'],redo:['Redo','फिर करें'],hear:['Read coordinates','निर्देशांक पढ़ें'],
  test:['Check exported PNG','निर्यातित PNG जाँचें'],inspect:['Inspect','देखें'],result:['Verification','जाँच परिणाम'],
  verified:['Verified','सत्यापित'],disputed:['Disputed','असहमति'],refused:['Cannot verify','जाँच संभव नहीं'],
  edit:['Edit graph','ग्राफ़ बदलें'],help:['Keyboard help','कीबोर्ड सहायता'],save:['Save','सहेजें'],
  demo:['Find the displaced point','गलत जगह रखा बिंदु खोजें'],reset:['Clear points','सभी बिंदु हटाएँ'],
  read:['Read aloud','बोलकर पढ़ें'],stop:['Stop','रोकें'],cancel:['Cancel','रद्द करें'],
  speech:['Speech','वाचन'],buzz:['Vibration','कंपन'],contrastMode:['High contrast','अधिक कंट्रास्ट'],
  labels:['Enter both names (1–22 characters) and units (1–10).','दोनों नाम (1–22 अक्षर) और इकाइयाँ (1–10) लिखें।'],
  ranges:['Use −524 to 524, up to three decimal places. Divide each range into 1–12 equal steps.','−524 से 524 के बीच तीन दशमलव स्थान तक लिखें। हर सीमा को 1–12 बराबर भागों में बाँटें।'],
  bounds:['Coordinate outside the axes or more than three decimal places.','मान अक्षों की सीमा से बाहर है या तीन से अधिक दशमलव स्थान हैं।'],
  zero:['A bar graph needs zero on the vertical axis.','स्तंभ ग्राफ़ के ऊर्ध्व अक्ष में शून्य चाहिए।'],
  limit:['Use at most 40 points.','अधिकतम 40 बिंदु रखें।'],
  fileError:['Unreadable file. Check format and size (12 MB maximum).','फ़ाइल पढ़ी नहीं जा सकी। प्रारूप और आकार जाँचें (अधिकतम 12 MB)।'],
  size:['Use an original 800 × 600 PlotProof PNG. Use Paper lab for photos.','मूल 800 × 600 PlotProof PNG चुनें। फ़ोटो के लिए कागज़ प्रयोग चुनें।'],
  registration:['Registration or scale code unreadable. Use an upright, unmodified template.','पंजीकरण या पैमाने का कोड अस्पष्ट है। मूल शीट सीधी रखें।'],
  contrast:['Low contrast or blur. Use even light and refocus.','चित्र धुँधला है। समान रोशनी में फिर फ़ोकस करें।'],
  framing:['Show all four square markers. Centre the sheet and hold the camera parallel.','चारों चौकोर चिह्न दिखाएँ। कागज़ बीच में रखें और कैमरा समानांतर रखें।'],
  topLeft:['Top left marker missing. Include more of the top left.','ऊपर बायाँ चिह्न नहीं दिखा। ऊपर बायाँ भाग दिखाएँ।'],
  topRight:['Top right marker missing. Include more of the top right.','ऊपर दायाँ चिह्न नहीं दिखा। ऊपर दायाँ भाग दिखाएँ।'],
  bottomLeft:['Bottom left marker missing. Include more of the bottom left.','नीचे बायाँ चिह्न नहीं दिखा। नीचे बायाँ भाग दिखाएँ।'],
  bottomRight:['Bottom right marker missing. Include more of the bottom right.','नीचे दायाँ चिह्न नहीं दिखा। नीचे दायाँ भाग दिखाएँ।'],
  grid:['Grid edges unclear. Check framing and illumination.','ग्रिड के किनारे स्पष्ट नहीं हैं। फ्रेम और रोशनी जाँचें।'],
  ambiguous:['Overlapping or unclear marks. Separate the points or change the scale.','बिंदु पास या अस्पष्ट हैं। इन्हें अलग करें या पैमाना बदलें।'],
  boundsMark:['Mark outside the graph. Check alignment.','बिंदु ग्राफ़ से बाहर है। संरेखण जाँचें।'],
  scaleMismatch:['Axis range, interval, graph type or label code differs. Check the axes.','अक्ष की सीमा, अंतराल, ग्राफ़ प्रकार या नाम कोड अलग है। अक्ष जाँचें।'],
  noSource:['Supply an observation table first.','पहले अवलोकन तालिका भरें।'],
  empty:['No plotted points yet.','अभी कोई बिंदु नहीं है।'],
  noAudio:['Audio unavailable. Use the numerical results.','ध्वनि उपलब्ध नहीं है। संख्याएँ पढ़ें।'],
  denied:['Device unavailable or permission denied. Use local file input.','उपकरण उपलब्ध नहीं या अनुमति नहीं। स्थानीय फ़ाइल चुनें।'],
  shortSignal:['Use a longer sound sample.','लंबा ध्वनि नमूना लें।'],quiet:['No clear peak detected.','स्पष्ट शिखर नहीं मिला।'],
  physics:['Physics · motion','भौतिकी · गति'],chemistry:['Chemistry · cooling','रसायन · शीतलन'],
  image:['PNG pixels','PNG पिक्सेल'],table:['Observation table','अवलोकन तालिका'],description:['Text description','पाठ विवरण'],
  audio:['Stereo audio','स्टीरियो ध्वनि'],record:['Scientific record','वैज्ञानिक रिकॉर्ड'],
  audit:['Check consistency','संगति जाँचें'],next:['Next','अगला'],previous:['Previous','पिछला'],
  repeat:['Read discrepancy','अंतर पढ़ें'],question:['Question this point','इस बिंदु पर प्रश्न'],guide:['60-second guide','60 सेकंड की मार्गदर्शिका'],
  review:['Teacher review','शिक्षक समीक्षा'],missing:['Missing','अनुपलब्ध'],extra:['Extra','अतिरिक्त']
};
const t=k=>terms[k]?bi(...terms[k]):k;
const examples={
 physics:{s:{kind:'line',x:{name:'Time',unit:'s',min:0,max:6,step:1},y:{name:'Position',unit:'m',min:-2,max:4,step:1}},
   p:[{x:1,y:-1},{x:2,y:0},{x:3,y:2.1},{x:4,y:2.5},{x:5,y:3.5}]},
 chemistry:{s:{kind:'scatter',x:{name:'Time',unit:'min',min:0,max:10,step:1},y:{name:'Temperature',unit:'°C',min:10,max:90,step:10}},
   p:[{x:0,y:85},{x:2,y:66},{x:4,y:53},{x:6,y:null},{x:8,y:36},{x:10,y:31}]}
};
let page='home',s=cp(examples.physics.s),source=cp(examples.physics.p),points=[],cursor={x:0,y:0};
let selected=-1,past=[],future=[],attempts=[],task=false,guide=false,lastMessage='',revision=0;
let lastImage=null,lastResult=null,origin='',note='',activeStream=null,deviceSession=0;
function savePrefs(){
  try{localStorage.setItem('plotproof-v1',JSON.stringify(prefs))}catch{say(bi('Preferences last for this session only.','सेटिंग इसी सत्र तक रहेगी।'))}
}
function speak(text,force=false){
  if(!(prefs.speak||force))return;
  if(!window.speechSynthesis){return}
  const u=new SpeechSynthesisUtterance(text);
  u.lang=bi('en-IN','hi-IN');
  {
    const voices=speechSynthesis.getVoices().filter(v=>v.localService&&v.lang.startsWith(bi('en','hi')));
    if(!voices.length)return;
    u.voice=voices[0];
  }
  speechSynthesis.cancel();speechSynthesis.speak(u);
}
function say(message,force=false){
  $('status').textContent=message;
  if(message)speak(message,force);
}
function buzz(){if(prefs.vibrate)navigator.vibrate?.(32)}
function numeric(raw){
  if(!String(raw).trim()||!Number.isFinite(Number(raw)))throw Error(t('bounds'));
  return Number(raw);
}
function pair(p,scale=s){
  return p.x+' '+scale.x.unit+', '+(p.y===null?t('missing'):p.y+' '+scale.y.unit);
}
const axisName=a=>a.name+' ('+a.unit+')';
function btn(id,label=t(id),cls='',attr=''){
  return '<button id="'+id+'" class="'+cls+'" '+attr+'>'+esc(label)+'</button>';
}
const field=(id,label,value,type='text',attr='')=>'<label>'+esc(label)+'<input id="'+id+'" type="'+type+'" value="'+esc(value)+'" '+attr+'></label>';
const num=(id,label,value)=>field(id,label,value,'number','step="any"');
function options(id,label,values,current){
  return '<label>'+esc(label)+'<select id="'+id+'">'+values.map(v=>'<option value="'+v+'" '+(current===v?'selected':'')+'>'+esc(t(v))+'</option>').join('')+'</select></label>';
}
const row=(...items)=>'<div class="row">'+items.join('')+'</div>';
const panel=body=>'<section class="panel stack">'+body+'</section>';
const more=(heading,body,id='')=>'<details '+(id?'id="'+id+'"':'')+'><summary>'+esc(heading)+'</summary><div class="stack">'+body+'</div></details>';
const heading=name=>'<h1 tabindex="-1">'+esc(name)+'</h1>';
const msg=str=>'<p class="muted">'+esc(str)+'</p>';
function icon(d,size=22){
  return '<svg aria-hidden="true" width="'+size+'" height="'+size+'" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="'+d+'"/></svg>';
}
function homePage(){
  const card=(id,d,caption)=>'<button id="'+id+'" class="card">'+icon(d,48)+icon('M4 12h16m-6-6 6 6-6 6')+'<strong>'+t(id)+'</strong><span>'+caption+'</span></button>';
  return `<div class="hero"><div><div class="kicker">${bi('PlotBack Lab  /  Offline science','PlotBack Lab  /  ऑफ़लाइन विज्ञान')}</div>
    <h1>${bi('Plot a graph without looking.','बिना देखे ग्राफ़ बनाएँ।')} <em>${bi('Verify it without guessing.','बिना अनुमान के जाँचें।')}</em></h1>
    <p>${bi('Enter measurements, listen to your graph and check the dots in the exported image.','माप लिखें, ग्राफ़ सुनें और निर्यातित चित्र के बिंदु जाँचें।')}</p></div>
    <svg viewBox="0 0 420 260" aria-hidden="true">
      <defs><pattern id="dots" width="22" height="22" patternUnits="userSpaceOnUse"><circle cx="11" cy="11" r="1.6" fill="#89dad4" opacity=".45"/></pattern></defs>
      <rect x="24" y="20" width="374" height="220" rx="12" fill="url(#dots)"/>
      <path d="M38 30v185h354" stroke="#83b4ba" fill="none" stroke-width="2"/>
      <path d="M49 193L119 161 193 96 268 123 364 45" stroke="#81f1d6" fill="none" stroke-width="4"/>
      <g fill="#0b2635" stroke="#81f1d6" stroke-width="4"><circle cx="49" cy="193" r="7"/><circle cx="119" cy="161" r="7"/><circle cx="193" cy="96" r="7"/><circle cx="268" cy="123" r="7"/><circle cx="364" cy="45" r="7"/></g>
      <path d="M268 123V68H38M268 123v92" stroke="#ffc378" stroke-dasharray="5 6" stroke-width="2" fill="none"/>
      <circle cx="268" cy="68" r="28" fill="#ffc378" fill-opacity=".13" stroke="#ffc378"/><circle cx="268" cy="68" r="10" fill="#ffbe72"/>
    </svg></div>
    <div class="cards">${card('build','M4 3v17h17M8 14l4-5 4 2 4-6',bi('Type a value or move one grid step at a time.','मान लिखें या एक बार में एक कदम चलें।'))}
    ${card('verify','M16 16l5 5M18 10a8 8 0 1 1-16 0 8 8 0 1 1 16 0M7 10l2 2 4-4',bi('Read a PlotProof PNG and compare it with your table.','PlotProof PNG को अपनी तालिका से मिलाएँ।'))}
    ${card('challenge','M12 3a9 9 0 1 0 9 9M12 7a5 5 0 1 0 5 5M12 12L21 3m-4 0h4v4',bi('Rebuild a graph from observations, alone or with a partner.','अकेले या साथी के साथ माप से ग्राफ़ बनाएँ।'))}</div>
    <section class="guide stack"><div class="row spread"><div><b>${t('guide')}</b><p>${bi('Five observations. One moved dot. Can the image prove it?','पाँच माप। एक बिंदु खिसका। क्या चित्र इसे दिखा सकता है?')}</p></div>${btn('demo',t('demo'),'primary')}</div>
    ${msg(bi('Starting the guide replaces the current practice graph.','मार्गदर्शिका शुरू करने पर मौजूदा अभ्यास ग्राफ़ बदल जाएगा।'))}</section>`;
}
function menu(){
  $('menu').innerHTML=row(...['build','verify','challenge','paper','sound','access'].map(k=>btn('menu-'+k,t(k))))+
    row(...['speech','buzz','contrastMode'].map((k,i)=>'<label class="check"><input id="'+k+'" type="checkbox" '+(prefs[['speak','vibrate','contrast'][i]]?'checked':'')+'>'+t(k)+'</label>'),btn('stop'))+
    msg(bi('Speech needs an installed local voice. Touch feedback depends on the device.','वाचन के लिए स्थानीय आवाज़ चाहिए। कंपन उपकरण पर निर्भर है।'));
}
function toggleMenu(open){
  $('menu').hidden=!open;$('tools').setAttribute('aria-expanded',String(open));
}
function disconnect(){
  deviceSession++;
  activeStream?.getTracks().forEach(track=>track.stop());activeStream=null;
  if($('video')){$('video').srcObject=null;$('video').hidden=true}
}
function stopAll(){silence();window.speechSynthesis?.cancel();disconnect()}
function go(next){
  stopAll();revision++;toggleMenu(false);say('');
  page=next;render();$('main').focus();window.scrollTo(0,0);
}
function render(){
  document.documentElement.lang=bi('en','hi');
  $('home').setAttribute('aria-label',bi('PlotProof home','PlotProof मुख्य पृष्ठ'));
  $('language').textContent=bi('हिन्दी','English');$('language').lang=bi('hi','en');
  $('tools').innerHTML=icon('M3 6h18M3 12h18M3 18h18')+bi('Tools','साधन');
  $('tools').setAttribute('aria-controls','menu');
  $('skip').textContent=bi('Skip to content','सामग्री पर जाएँ');
  $('footer').textContent=bi('Offline · No sign-in · Work lasts until reload','ऑफ़लाइन · खाता नहीं चाहिए · पुनः लोड करने तक कार्य सुरक्षित');
  document.body.classList.toggle('high',prefs.contrast);
  menu();
  const body={home:homePage,build:editor,verify:verification,challenge:challengePage,paper:paperPage,sound:soundPage,access:accessPage}[page]();
  $('main').innerHTML='<div class="stack">'+body+'</div>';
  if($('imageView')&&lastImage)$('imageView').append(lastImage);
  if(lastResult&&$('report'))showReport(false);
  if($('spectrum'))drawSpectrum();
}
