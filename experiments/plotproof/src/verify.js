function reportText(r,scale=s,rows=source,brief=false){
  if(r.reason)return t(r.state)+'. '+t(r.reason);
  const estimate=q=>{
    const fmt=(n,k)=>Number(n.toFixed(Math.max(0,Math.min(5,Math.ceil(-Math.log10(r.tolerance[k]))))));
    return pair({x:fmt(q.x,0),y:q.y===null?null:fmt(q.y,1)},scale);
  };
  const txt=[bi(r.verified.length+' of '+rows.length+' observations verified.',rows.length+' में से '+r.verified.length+' अवलोकन सत्यापित।')];
  for(const {i,p,q} of r.issues){
    let str=bi('Point ','बिंदु ')+(i+1)+' · ';
    if(!q)str+=t('missing')+'. ';
    else str+=bi('Plotted ','ग्राफ़ पर ')+estimate(q)+'. ';
    str+=bi('Observed ','मूल माप ')+pair(p,scale)+'. ';
    if(q){
      const hint=k=>bi('Move '+t(k).toLowerCase(),t(k)+' ले जाएँ');
      if(Math.abs(q.x-p.x)>r.tolerance[0])str+=hint(q.x<p.x?'right':'left');
      else if(q.y!==null&&p.y!==null)str+=hint(q.y<p.y?'up':'down');
      else str+=bi('Check the missing mark.','रिक्त चिह्न जाँचें।');
    }
    txt.push(str.trim().replace(/([^।.])$/,'$1.'));
  }
  for(const q of r.extra)txt.push(t('extra')+' · '+estimate(q));
  if(brief)return txt.slice(0,2).join(' ');
  txt.push(bi('Tolerance per axis','प्रति अक्ष सहनशीलता')+' ±'+Number(r.tolerance[0].toPrecision(3))+' '+scale.x.unit+
    ', ±'+Number(r.tolerance[1].toPrecision(3))+' '+scale.y.unit);
  return txt.join(' ');
}
function showReport(focus=true){
  const r=lastResult;
  if($('auditResult'))$('auditResult').textContent='';
  lastMessage=reportText(r);
  $('report').innerHTML=`<div class="callout stack ${r.state==='verified'?'':'problem'}"><h2 tabindex="-1" id="outcome">${t(r.state)} · ${esc(origin)}</h2><p>${esc(lastMessage)}</p>
    ${row(btn('repeat'),btn('edit',t('edit'),'primary'),btn('review'))}</div>`;
  if(focus){
    $('outcome').focus();
    say(t(r.state)+'. '+reportText(r,s,source,true));
  }
}
function accept(decoded,method,c){
  lastImage=c;origin=method;
  lastResult=compare(decoded,s,source);
  attempts.push(cp({s,source,points:decoded.marks?.map(p=>({x:round(p.x),y:p.y===null?null:round(p.y)}))||[],result:lastResult,note}));
  if(page==='build')go('verify');
  if($('imageView'))$('imageView').replaceChildren(...(c?[c]:[]));
  if(c){c.className='graph';c.setAttribute('aria-label',method)}
  if($('report'))showReport();
}
async function check(file){
  const token=++revision;
  lastResult=null;lastMessage='';lastImage=null;
  $('report')?.replaceChildren();$('imageView')?.replaceChildren();
  if($('auditResult'))$('auditResult').textContent='';
  say(bi('Reading pixels…','पिक्सेल पढ़ रहे हैं…'));
  const pngFile=file||await exportPNG(s,points);
  const c=await readPNG(pngFile);
  if(token!==revision)return;
  const raw=Reader.decode(c.getContext('2d').getImageData(0,0,W,H));
  accept(raw,file?bi('Imported PNG','चुना PNG'):bi('Exported PNG','निर्यातित PNG'),c);
}
const fileInput=(id,label,accept)=>`<label>${label}<input type="file" id="${id}" accept="${accept}"></label>`;
function verification(){
  return heading(t('verify'))+
    msg(bi('Checks dot centres and the optical scale code in colour PlotProof PNGs only. Use the same axis labels and units. Lines, bar fills and printed lettering are outside the check.','केवल रंगीन PlotProof PNG के बिंदुओं और पैमाने के कोड की जाँच। अक्ष के नाम और इकाइयाँ मिलाएँ। रेखा, स्तंभ का भराव और छपे शब्द नहीं जाँचे जाते।'))+
    (guide?panel('<h2>'+t('guide')+'</h2>'+msg(bi('0–20 s · Inspect point 3 below. 20–40 s · Choose Edit graph, inspect point 3, type 2.1 for Y and choose Move here. 40–60 s · Check exported PNG again. Open Teacher review to compare attempts.','0–20 सेकंड · बिंदु 3 जाँचें। 20–40 · ग्राफ़ बदलें, बिंदु 3 चुनें, Y में 2.1 लिखें और यहाँ लाएँ चुनें। 40–60 · PNG फिर जाँचें। शिक्षक समीक्षा में प्रयास मिलाएँ।'))):'')+
    '<div id="report"></div><div class="grid"><div class="stack">'+
    panel('<h2>'+t('source')+'</h2>'+table(source)+row(btn('readSource',t('read')),btn('editGraph',t('edit')))+
      (task?msg(bi('Task observations locked. Start a new challenge to replace them.','अभ्यास के माप तय हैं। बदलने के लिए नया अभ्यास लें।')):sourceInput()+scaleControls()))+
    panel('<h2>'+t('audit')+'</h2>'+msg(bi('Compare the latest PNG with the observation table, current graph description, generated audio and record. With no PNG, this exports one first. Optional JSON replaces the record for this audit only.','अंतिम PNG, तालिका, वर्तमान पाठ, बनी ध्वनि और रिकॉर्ड जाँचें। PNG न हो तो नया बनेगा। वैकल्पिक JSON केवल इस जाँच में रिकॉर्ड बदलेगा।'))+
    '<p id="auditText">'+esc(describe(points))+'</p>'+fileInput('recordFile',bi('Optional record','वैकल्पिक रिकॉर्ड'),'.json')+
    btn('audit',t('audit'),'soft')+'<p id="auditResult" role="status"></p>')+
    '</div>'+panel('<h2>'+t('image')+'</h2>'+btn('test',t('test'),'primary')+
    fileInput('upload',bi('Import a local PNG','स्थानीय PNG चुनें'),'image/png')+
    '<div id="imageView"></div>'+row(btn('png',bi('Save current PNG','वर्तमान PNG सहेजें')),btn('nav-paper',t('paper')))+
    btn('demo',t('demo'))+msg(bi('The demonstration replaces the current graph.','प्रदर्शन वर्तमान ग्राफ़ बदलता है।')))+'</div>';
}
async function auditCurrent(){
  const token=++revision;
  $('auditResult').textContent='';
  const f=$('recordFile').files[0];
  if(f&&f.size>100000)throw Error(t('fileError'));
  const exported=JSON.parse(await (f||record()).text());
  const c=lastImage||await readPNG(await exportPNG(s,points));
  if(token!==revision)return;
  const decoded=Reader.decode(c.getContext('2d').getImageData(0,0,W,H));
  const headers=[...$('obs').querySelectorAll('th')].slice(1).map(th=>th.textContent);
  const tab={scale:cp(s),points:[...$('obs').tBodies[0].rows].map(row=>({
    x:Number(row.cells[1].textContent),y:row.cells[2].textContent===t('missing')?null:Number(row.cells[2].textContent)}))};
  if(headers[0]!==axisName(s.x)||headers[1]!==axisName(s.y))tab.scale=null;
  // Validate the visible transcript row-by-row, without parsing user-supplied unit separators.
  const text=$('auditText').textContent;
  let start=0;
  const description={scale:cp(s),points:source.map((p,i)=>{
    const y=p.y===null?t('missing'):p.y+' '+s.y.unit;
    const expected=(i?' · ':'')+(i+1)+'. '+p.x+' '+s.x.unit+', '+y;
    const agrees=text.startsWith(expected,start);
    start+=expected.length;
    return agrees?p:null;
  })};
  if(text.length!==start&&!description.points.includes(null))description.scale=null;
  const errors=audit(s,source,decoded,tab,description,sonify(s,points),exported);
  const message=errors.length?errors.map(([key,i])=>t(key)+(i<0?' · '+bi('structure or scale','प्रारूप या पैमाना'):' · #'+(i+1))).join(' / '):
    bi('All five representations agree. The image check covers positions only.','पाँचों माध्यम सहमत हैं। चित्र में केवल बिंदुओं का स्थान जाँचा गया।');
  $('auditResult').textContent=message;speak(message);
}
function paperPage(){
  return '<div class="noprint stack">'+heading(t('paper'))+msg(bi('Experimental · Use the blank sheet and solid crimson dots about the width of half a corner square. Photograph the entire page upright. This checks a controlled template only.','प्रायोगिक · खाली शीट पर कोने के वर्ग की आधी चौड़ाई जितने गहरे लाल बिंदु बनाएँ। पूरा पृष्ठ सीधा रखें। केवल यह प्रारूप जाँचा जाता है।'))+
    row(btn('print',bi('Print sheets','शीट छापें'),'primary'),btn('worksheet',bi('Blank SVG','खाली SVG')),btn('mono',bi('Tactile preparation SVG','स्पर्श हेतु SVG')),btn('nav-build',t('edit')))+
    panel('<h2>'+bi('Local photo or camera','स्थानीय फ़ोटो या कैमरा')+'</h2>'+
      fileInput('photo',bi('Inspect one photo','एक फ़ोटो जाँचें'),'image/png,image/jpeg')+
      row(btn('camera',bi('Start camera','कैमरा खोलें')),btn('stopCamera',bi('Stop camera','कैमरा बंद करें')))+
      '<video id="video" muted autoplay playsinline hidden></video><p id="guidance" role="status"></p>'+
      msg(bi('Live capture requires three distinct agreeing frames. No frames are saved. Camera access may require HTTPS or localhost.','लाइव जाँच में तीन अलग सहमत फ्रेम चाहिए। चित्र सहेजे नहीं जाते। कैमरा HTTPS या localhost माँग सकता है।')))+
      '<div id="report"></div></div>'+
    panel('<h2>'+bi('Student worksheet','विद्यार्थी कार्यपत्र')+'</h2>'+graphFigure([],'blank')+
      '<label class="check noprint"><input type="checkbox" id="raised">'+bi('Include raised-line instructions','उभरी रेखा के निर्देश जोड़ें')+'</label>'+
      '<p id="raisedGuide" hidden>'+bi('Flat print has no raised lines. With supervision, trace axes with cord and mark measurements with raised stickers. Use a separate texture for missing values. Test spacing by touch. No embosser has been tested.','सादा प्रिंट स्पर्शनीय नहीं है। देखरेख में अक्षों पर डोरी और माप पर उभरे स्टिकर लगाएँ। अनुपलब्ध मान के लिए अलग बनावट लें। दूरी छूकर जाँचें। एम्बॉसर परीक्षण बाकी है।')+'</p>')+
    msg(bi('Flat print is not tactile. Embosser compatibility untested.','सादा प्रिंट स्पर्शनीय नहीं है। एम्बॉसर की जाँच बाकी है।'))+
    (task?msg(bi('Complete or exit the challenge before printing the teacher key.','शिक्षक शीट के लिए अभ्यास से बाहर आएँ।')):
      '<section class="sheet stack"><h2>'+bi('Teacher reference · observations','शिक्षक संदर्भ · माप')+'</h2>'+graphFigure(source,'mono')+table(source)+'</section>');
}
async function camera(){
  invalidate();$('report').replaceChildren();$('guidance').textContent='';
  const key=deviceSession;
  const stream=await navigator.mediaDevices.getUserMedia({video:{facingMode:{ideal:'environment'}},audio:false});
  if(key!==deviceSession){stream.getTracks().forEach(tr=>tr.stop());return}
  activeStream=stream;
  const video=$('video');video.srcObject=stream;video.hidden=false;await video.play();
  const history=[];
  function frame(_,meta){
    if(key!==deviceSession)return;
    if(!stream.getVideoTracks()[0].readyState||stream.getVideoTracks()[0].readyState==='ended'){disconnect();say(t('denied'));return}
    const ratio=Math.min(1,1200/Math.max(video.videoWidth,video.videoHeight));
    const c=canvas(video.videoWidth*ratio,video.videoHeight*ratio);
    const ctx=c.getContext('2d');ctx.drawImage(video,0,0,c.width,c.height);
    const raw=Reader.decode(ctx.getImageData(0,0,c.width,c.height),true);
    if(consensus(history,raw,meta.mediaTime)){
      disconnect();$('guidance').textContent=bi('Three matching frames.','तीन मिलते फ्रेम।');
      accept(raw,bi('Camera · experimental','कैमरा · प्रायोगिक'),null);return;
    }
    const hint=raw.refusal?t(raw.refusal):bi('Hold steady ','स्थिर रखें ')+history.length+'/3';
    if($('guidance').textContent!==hint)$('guidance').textContent=hint;
    setTimeout(()=>{if(key===deviceSession)video.requestVideoFrameCallback(frame)},350);
  }
  if(!video.requestVideoFrameCallback)throw Error(t('denied'));
  video.requestVideoFrameCallback(frame);
}
