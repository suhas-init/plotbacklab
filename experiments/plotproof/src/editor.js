function invalidate(){
  revision++;lastImage=null;lastResult=null;lastMessage='';origin='';disconnect();
}
function snapshot(){return cp({s,source,points,cursor,selected})}
function restore(st){({s,source,points,cursor,selected}=cp(st));invalidate()}
function change(fn){
  const before=snapshot();
  fn();
  past.push(before);if(past.length>80)past.shift();future=[];invalidate();
}
function graphFigure(data,style='colour'){
  return `<div class="paper" aria-hidden="true">${chartSVG(s,data,style).replace('<svg ','<svg class="graph" ')}</div>`;
}
function describe(data){
  return data.map((p,i)=>(i+1)+'. '+pair(p)).join(' · ')||t('empty');
}
function table(data,selectable=false,id='obs'){
  return `<table id="${id}"><caption class="sr">${selectable?t('plot'):t('source')}</caption><thead>
  <tr><th>#</th><th>${esc(axisName(s.x))}</th><th>${esc(axisName(s.y))}</th>${selectable?'<th>'+t('inspect')+'</th>':''}</tr></thead>
  <tbody>${data.map((p,i)=>`<tr><td>${i+1}</td><td>${p.x}</td><td>${p.y===null?t('missing'):p.y}</td>${selectable?
    '<td>'+btn('point-'+i,t('inspect'),'','aria-label="'+esc(t('inspect')+' '+(i+1)+', '+pair(p))+'" aria-pressed="'+(selected===i)+'"')+'</td>':''}</tr>`).join('')}</tbody></table>`;
}
function scaleControls(){
  const fields=k=>`<h3>${k.toUpperCase()}</h3><div class="axes">${field(k+'Name',bi('Quantity','राशि'),s[k].name,'text','maxlength="22"')}
    ${field(k+'Unit',bi('Unit','इकाई'),s[k].unit,'text','maxlength="10"')}
    ${num(k+'Min',bi('Minimum','न्यूनतम'),s[k].min)}${num(k+'Max',bi('Maximum','अधिकतम'),s[k].max)}
    ${num(k+'Step',bi('Interval','अंतराल'),s[k].step)}</div>`;
  return more(t('axes')+' · '+s.x.unit+' / '+s.y.unit,msg(t('ranges'))+fields('x')+fields('y')+
    options('kind',bi('Graph type','ग्राफ़ प्रकार'),modes,s.kind)+
    msg(bi('Apply before plotting. Changing axes clears the observation table. All existing dots must fit.','पहले लागू करें। अक्ष बदलने पर अवलोकन तालिका हटेगी। बिंदु सीमा में होने चाहिए।'))+
    btn('apply',bi('Apply axes','अक्ष लागू करें'),'primary'),'scaleBox');
}
function applyAxes(){
  const read=k=>({name:$(k+'Name').value.trim(),unit:$(k+'Unit').value.trim(),min:numeric($(k+'Min').value),max:numeric($(k+'Max').value),step:numeric($(k+'Step').value)});
  const next={kind:$('kind').value,x:read('x'),y:read('y')};
  validateScale(next);validatePoints(next,points);
  const different=['x','y'].some(k=>JSON.stringify(s[k])!==JSON.stringify(next[k]));
  change(()=>{s=next;if(different)source=[];cursor={x:s.x.min,y:s.y.min};selected=-1});
  refresh('cx',bi('Axes applied. ','अक्ष लागू हुए। ')+pair(cursor));
}
function sourceInput(prepare=false){
  const text=source.map(p=>p.x+', '+(p.y??'?')).join('\n');
  const body=msg(bi('One x, y pair per line. Use ? for missing y. Enter the observations independently of your plot.','हर पंक्ति में x, y लिखें। अनुपलब्ध y के लिए ? लिखें। ग्राफ़ से अलग मूल माप लिखें।'))+
    `<label>${t('source')} · ${esc(s.x.unit)}, ${esc(s.y.unit)}<textarea rows="6" id="observations">${esc(text)}</textarea></label>`+
    btn(prepare?'pass':'sourceApply',prepare?bi('Hand over a blank graph','खाली ग्राफ़ साथी को दें'):bi('Use these observations','ये माप लगाएँ'),'primary');
  return prepare?body:more(bi('Edit reference table','मूल तालिका बदलें'),body,'reference');
}
function parseSource(){
  const data=$('observations').value.trim().split(/\r?\n/).filter(x=>x.trim()).map((line,i)=>{
    const cells=line.split(',').map(v=>v.trim());
    if(cells.length!==2)throw Error(bi('Use x, y on row ','x, y लिखें। पंक्ति ')+(i+1));
    return {x:numeric(cells[0]),y:cells[1]==='?'?null:numeric(cells[1])};
  });
  if(!data.length)throw Error(t('noSource'));
  validatePoints(s,data);return data;
}
function chooseExample(key,asTask=false){
  const ex=cp(examples[key]);
  s=ex.s;source=ex.p;
  if(prefs.hi){s.x.name='समय';s.y.name=key==='physics'?'स्थिति':'तापमान'}
  points=asTask?[]:cp(source);task=asTask;guide=false;past=[];future=[];selected=-1;
  cursor={x:s.x.min,y:s.y.min};invalidate();
}
function refresh(id,message){
  render();
  if($(id))$(id).focus({preventScroll:true});
  say(message);
}
function moveCursor(direction){
  const k=['up','down'].includes(direction)?'y':'x';
  const sign=['right','up'].includes(direction)?1:-1;
  const v=round(cursor[k]+s[k].step*sign);
  if(!inside(s[k],v)){say(bi('Boundary. ','सीमा। ')+pair(cursor));return}
  cursor[k]=v;$(k==='x'?'cx':'cy').value=v;
  $('position').textContent=pair(cursor);say(pair(cursor));buzz();
}
function plotAction(k){
  const p={x:numeric($('cx').value),y:k==='gap'?null:numeric($('cy').value)};
  validatePoints(s,[p]);
  if(k!=='move'&&points.length>=40)throw Error(t('limit'));
  if(k==='move'&&selected<0)throw Error(t('inspect'));
  change(()=>{
    if(k==='move')points[selected]=p;
    else{points.push(p);selected=points.length-1}
    cursor={x:p.x,y:p.y??cursor.y};
  });
  const clash=points.some((a,i)=>i!==selected&&Math.hypot(...pixels(s,p).map((v,j)=>v-pixels(s,a)[j]))<18);
  refresh(k,(clash?t('ambiguous')+' ':'')+bi('Point ','बिंदु ')+(selected+1)+' · '+pair(p));buzz();
}
function editor(){
  const disabled=selected<0?'disabled':'';
  const ctrl=panel(`<div class="row spread"><h2>${t('cursor')}</h2><b>${t(s.kind)}</b></div>
    <div class="coord" id="position">${esc(pair(cursor))}</div>
    <div class="cols">${num('cx','X · '+s.x.unit,cursor.x)}${num('cy','Y · '+s.y.unit,cursor.y)}</div>
    <div class="pad" id="pad" role="group" aria-label="${t('cursor')}">${['up','left','place','right','down'].map(k=>btn(k,t(k),k==='place'?'primary':'soft')).join('')}</div>
    ${row(btn('hear'),btn('gap',bi('Mark missing Y','Y अनुपलब्ध रखें')),btn('tone',bi('Hear point','सुर सुनें')))}
    ${msg(selected<0?bi('Select a plotted point to move or remove it.','बिंदु बदलने या हटाने के लिए उसे चुनें।'):bi('Selected point ','चुना बिंदु ')+(selected+1)+' · '+pair(points[selected]))}
    ${row(btn('move',t('move'),'',disabled),btn('remove',t('remove'),'warning',disabled),btn('undo',t('undo'),'',past.length?'':'disabled'),btn('redo',t('redo'),'',future.length?'':'disabled'))}`);
  return heading(task?t('challenge'):t('build'))+
    row(btn('test',t('test'),'primary'),btn('listen',bi('Play graph','ग्राफ़ सुनें')),btn('toVerify',t('verify')),btn('nav-paper',t('paper')))+
    `<div class="grid"><div class="stack">
    ${task?panel('<h2>'+t('source')+'</h2>'+table(source)+btn('readSource',t('read'))):
      more(bi('Load a worked example','उदाहरण खोलें'),msg(bi('Replaces graph and reference.','ग्राफ़ और मूल तालिका बदलेंगे।'))+row(btn('physics'),btn('chemistry')))}
    ${task?'':scaleControls()}${ctrl}
    ${more(t('help'),msg(bi('Focus a direction or Place point. Use arrow keys to step, Enter to place, Delete to remove the selected point. Or enter both values and use Place point. Points connect in entry order. A missing Y breaks a line. X controls stereo balance and Y controls pitch.','दिशा या बिंदु रखें पर जाएँ। तीर कुंजियों से चलें, Enter से रखें, Delete से चयन हटाएँ। मान भी लिख सकते हैं। रेखा दर्ज क्रम में जुड़ती है। अनुपलब्ध Y पर रुकती है। X ध्वनि की दिशा और Y सुर बदलता है।')),'helpBox')}
    ${more(t('access'),quickBoard())}</div>
    <div class="stack">${panel('<h2>'+t('plot')+' · '+points.length+'</h2>'+graphFigure(points)+
    '<div id="textGraph">'+msg(describe(points))+'</div>'+row(btn('png','PNG'),btn('svg','SVG'),btn('json',bi('Save record','रिकॉर्ड सहेजें')),btn('reset',t('reset'),'warning'))+
    (points.length?table(points,true,'plotted'):''))}
    ${task?'':sourceInput()}${task?row(btn('review'),btn('finish',bi('Exit challenge','अभ्यास समाप्त करें'))):''}
    </div></div>`;
}
function challengePage(){
  return heading(t('challenge'))+msg(bi('Use the table or spoken readings. Only your own dots appear. Decisions are saved for this tab, with no time score.','तालिका या बोले मान इस्तेमाल करें। केवल आपके बिंदु दिखेंगे। प्रयास इस टैब में रहेंगे। समय के अंक नहीं हैं।'))+
    `<div class="grid">${panel('<h2>'+bi('Reconstruct a graph','ग्राफ़ फिर बनाएँ')+'</h2>'+row(btn('taskPhysics',t('physics'),'primary'),btn('taskChem',t('chemistry')))+
    msg(bi('Starting a task replaces the current graph.','नया अभ्यास वर्तमान ग्राफ़ बदलेगा।'))+btn('demo',t('demo'),'soft'))}
    ${panel('<h2>'+bi('Two people · one device','दो लोग · एक उपकरण')+'</h2>'+msg(bi('Prepare the observations and pass the device. The next person gets a table and empty axes.','माप तैयार कर उपकरण दें। साथी को तालिका और खाली अक्ष मिलेंगे।'))+scaleControls()+sourceInput(true))}</div>`+
    panel('<h2>'+t('review')+' · '+attempts.length+'</h2>'+reviewText());
}
function reviewText(){
  return attempts.length?attempts.map((a,i)=>more(bi('Attempt ','प्रयास ')+(i+1)+' · '+t(a.result.state),
    msg(reportText(a.result,a.s,a.source))+msg(t('plot')+' · '+a.points.map(p=>pair(p,a.s)).join(' / '))+
    msg(t('source')+' · '+a.source.map(p=>pair(p,a.s)).join(' / '))+msg(a.note))).join(''):msg(bi('No attempts yet.','अभी कोई प्रयास नहीं है।'));
}
function saveFile(blob,name){
  const link=document.createElement('a');link.href=URL.createObjectURL(blob);link.download=name;
  link.click();setTimeout(()=>URL.revokeObjectURL(link.href),45000);
}
function record(){
  return new Blob([JSON.stringify({format:'PlotProof 1',scale:s,points,observations:source,note},null,2)],{type:'application/json'});
}
