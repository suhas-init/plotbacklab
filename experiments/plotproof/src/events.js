function insertNote(str,spoken=str){
  const input=$('note');
  if(note.length+str.length>700)return;
  input.setRangeText(str,input.selectionStart,input.selectionEnd,'end');
  note=input.value;say(spoken,true);
}
async function action(id){
  if(id.startsWith('menu-'))id='nav-'+id.slice(5);
  if(id==='home'){go('home');return}
  if(id==='tools'){toggleMenu($('menu').hidden);return}
  if(id==='language'){
    prefs.hi=!prefs.hi;savePrefs();go(page);$('language').focus();return;
  }
  if(id==='stop'||id==='endMic'||id==='mute'||id==='stopCamera'){
    stopAll();say('');if($('guidance'))$('guidance').textContent=t('stop');return;
  }
  if(id.startsWith('nav-')||['build','verify','challenge'].includes(id)){
    go(id.replace('nav-',''));return;
  }
  if(id==='demo'){
    chooseExample('physics',true);points=cp(source);points[2].y=2.4;guide=true;note='';
    go('verify');await check();return;
  }
  if(['physics','chemistry','taskPhysics','taskChem'].includes(id)){
    chooseExample(['physics','taskPhysics'].includes(id)?'physics':'chemistry',id.startsWith('task'));
    note='';go('build');return;
  }
  if(id==='finish'){task=false;guide=false;go('build');return}
  if(id==='review'){go('challenge');$('main').querySelector('section:last-child').scrollIntoView();return}
  if(id==='sourceApply'||id==='pass'){
    const rows=parseSource();
    if(id==='pass'){
      source=rows;past=[];future=[];points=[];selected=-1;task=true;note='';guide=false;
      cursor={x:s.x.min,y:s.y.min};invalidate();go('build');
    }else{
      change(()=>{source=rows});render();say(bi('Updated observations.','माप बदले गए।'));
    }
    return;
  }
  if(id==='apply'){applyAxes();return}
  if(id.startsWith('point-')){
    selected=Number(id.slice(6));const p=points[selected];
    cursor={x:p.x,y:p.y??cursor.y};
    render();$('cx').focus();say(pair(p));return;
  }
  if(['up','down','left','right'].includes(id)){moveCursor(id);return}
  if(['place','gap','move'].includes(id)){plotAction(id);return}
  if(id==='remove'||id==='reset'){
    if(id==='remove'&&selected<0)return;
    change(()=>{if(id==='remove')points.splice(selected,1);else points=[];selected=-1});
    refresh('place',bi('Points remaining ','शेष बिंदु ')+points.length);return;
  }
  if(id==='undo'||id==='redo'){
    const [from,to]=id==='undo'?[past,future]:[future,past];
    if(!from.length)return;
    to.push(snapshot());restore(from.pop());
    refresh(from.length?id:'place',t(id)+' · '+describe(points));return;
  }
  if(id==='hear'){say(pair(cursor),true);return}
  if(id==='listen'||id==='tone'){
    const data=id==='tone'?[cursor]:points;
    if(!data.length)throw Error(t('empty'));
    const a=sonify(s,data);
    say(describe(data));await playChannels(a.channels,a.rate);return;
  }
  if(id==='question'){
    $('note').closest('details').open=true;
    const p=points[selected]||cursor;
    insertNote(phrase(0)+' '+pair(p)+' ');return;
  }
  if(id==='help'){$('helpBox').open=true;$('helpBox').querySelector('summary').focus();return}
  if(id==='readSource'){say(describe(source),true);return}
  if(id==='edit'||id==='editGraph'||id==='toVerify'){go(id==='toVerify'?'verify':'build');return}
  if(id==='repeat'){say(lastMessage||bi('Run a check first.','पहले जाँच चलाएँ।'),true);return}
  if(id==='test'){await check();return}
  if(id==='audit'){await auditCurrent();return}
  if(id==='png'){saveFile(await exportPNG(s,points),'PlotProof.png');return}
  if(id==='json'){saveFile(record(),'PlotProof.json');return}
  if(['svg','mono','worksheet'].includes(id)){
    const style={mono:'mono',worksheet:'blank',svg:'colour'}[id];
    saveFile(svgBlob(s,points,style),'PlotProof-'+style+'.svg');return;
  }
  if(id==='print'){window.print();return}
  if(id==='camera'){await camera();return}
  if(id==='save'){setKeys();return}
  if(id==='clearPrefs'){
    Object.assign(prefs,{keys:{},phrases:[],contrast:false,speak:false,vibrate:false});savePrefs();render();return;
  }
  if(id.startsWith('symbol-')){insertNote(...expressions()[+id.slice(7)]);return}
  if(id.startsWith('phrase-')){insertNote(phrase(+id.slice(7))+' ');return}
  if(id==='readNote'){
    let spoken=note;
    for(const [symbol,label] of expressions())spoken=spoken.replaceAll(symbol,' '+label+' ');
    say(spoken,true);return;
  }
  if(id==='clearNote'){note='';$('note').value='';return}
  if(id==='mic'){await microphone();return}
  if(id==='measure'||id==='harmonic'){analyse(signal(getFreq('freq'),id==='harmonic'),24000,Number(id==='harmonic'));return}
  if(id==='previous'||id==='next'){peakIndex+=id==='next'?1:-1;drawSpectrum();return}
  if(id==='playTone'||id==='beat'){
    const f=getFreq('freq'),b=id==='beat'?getFreq('freqB'):0;
    $('beatResult').textContent=b?bi('Beat frequency ','बीट आवृत्ति ')+hz(Math.abs(f-b)):hz(f);
    await playChannels([signal(f,false,b)],24000);return;
  }
}
function fail(e,device=false){
  if(device)disconnect();
  say(device?t('denied'):e instanceof DOMException||e instanceof SyntaxError?t('fileError'):e.message);
}
function invoke(id){action(id).catch(e=>fail(e,['mic','camera'].includes(id)))}
document.addEventListener('click',e=>{
  const b=e.target.closest('button');if(b&&!b.disabled)invoke(b.id);
});
document.addEventListener('input',e=>{
  const {id,value}=e.target;
  if(id==='note')note=value;
  if(id==='cx'||id==='cy'){
    const k=id[1],v=Number(value);
    if(value!==''&&inside(s[k],v))cursor[k]=v;
    $('position').textContent=['x','y'].every(a=>$('c'+a).value!==''&&inside(s[a],Number($('c'+a).value)))?pair(cursor):t('bounds');
  }
});
async function handleChange(target){
  const id=target.id;
  if(id==='raised'){$('raisedGuide').hidden=!target.checked;return}
  const key={speech:'speak',buzz:'vibrate',contrastMode:'contrast'}[id];
  if(key){
    prefs[key]=target.checked;
    document.body.classList.toggle('high',prefs.contrast);
    if(key==='speak'&&!prefs.speak)window.speechSynthesis?.cancel();
    savePrefs();buzz();say(t(id));return;
  }
  if(id==='slot'){slot=Number(target.value==='B');peakIndex=0;revision++;disconnect();drawSpectrum();return}
  if(id==='recordFile'){revision++;$('auditResult').textContent='';return}
  const file=target.files?.[0];if(!file)return;
  target.value='';
  if(id==='wav'){disconnect();sounds[slot]=null;drawSpectrum();await wav(file);return}
  invalidate();if($('auditResult'))$('auditResult').textContent='';$('report').replaceChildren();$('imageView')?.replaceChildren();
  if(id==='upload')await check(file);
  if(id==='photo'){
    const key=revision;
    if(!['image/png','image/jpeg'].includes(file.type))throw Error(t('fileError'));
    const c=await raster(file,true);
    if(key===revision)accept(Reader.decode(c.getContext('2d').getImageData(0,0,c.width,c.height),true),
      bi('Single photo · experimental','एक फ़ोटो · प्रायोगिक'),null);
  }
}
document.addEventListener('change',e=>handleChange(e.target).catch(err=>fail(err)));
document.addEventListener('keydown',e=>{
  if(e.key==='Escape'){toggleMenu(false);stopAll();return}
  if(page!=='build'||e.altKey||e.ctrlKey||e.metaKey||e.target.matches('input,textarea,select'))return;
  let key=shortcuts.find(k=>prefs.keys[k]===e.key.toLowerCase());
  if(e.key==='Delete')key='remove';
  if(e.target.closest('#pad')){
    if(e.key.startsWith('Arrow'))key=e.key.slice(5).toLowerCase();
    if(e.key==='Enter')key='place';
  }
  if(key){e.preventDefault();if(!e.repeat||['left','right','up','down'].includes(key))invoke(key)}
});
window.addEventListener('pagehide',stopAll);
document.addEventListener('visibilitychange',()=>{if(document.hidden)stopAll()});
toggleMenu(false);render();
