// Coordinates use up to three decimal places. Missing values never become zero.
const W=800, H=600, X=112, Y=108, DX=624, DY=360, NA=80;
const modes=['line','scatter','bar'];
const cp=o=>JSON.parse(JSON.stringify(o));
const round=n=>+n.toFixed(3);
const escapeXML=s=>String(s).replaceAll('&','&amp;').replaceAll('<','&lt;').replaceAll('>','&gt;');
function validateScale(s){
  for(const a of [s.x,s.y]){
    if(!a.name.trim() || !a.unit.trim() || a.name.length>22 || a.unit.length>10 ||
       /[\u0000-\u001f]/.test(a.name+a.unit)) throw Error(t('labels'));
    if(![a.min,a.max,a.step].every(v=>Number.isFinite(v)&&Math.abs(v)<=524&&round(v)===v)
       || a.step<=0 || a.min>=a.max || (a.max-a.min)/a.step>12.000001 ||
       Math.abs((a.max-a.min)/a.step-Math.round((a.max-a.min)/a.step))>1e-7) throw Error(t('ranges'));
  }
  if(!modes.includes(s.kind)) throw Error(t('ranges'));
  if(s.kind==='bar' && (s.y.min>0||s.y.max<0)) throw Error(t('zero'));
}
const inside=(a,n)=>Number.isFinite(n)&&round(n)===n&&a.min<=n&&n<=a.max;
function validatePoints(s,points){
  if(!Array.isArray(points)||points.length>40) throw Error(t('limit'));
  for(const p of points) if(!p || !inside(s.x,p.x) || (p.y!==null&&!inside(s.y,p.y))) throw Error(t('bounds'));
}
function pixels(s,p){
  return [X+(p.x-s.x.min)*DX/(s.x.max-s.x.min),p.y===null?NA:Y+(s.y.max-p.y)*DY/(s.y.max-s.y.min)];
}
function labelCode(s){
  let value=0;
  for(const c of JSON.stringify([s.x.name,s.x.unit,s.y.name,s.y.unit])) value=(value*31+c.charCodeAt(0))&65535;
  return value;
}
// Two optical rows. Signed 20-bit thousandths, version + graph type, label check, sum.
function headerBits(s){
  let bits='';
  const append=(n,w)=>{bits+=(n&((1<<w)-1)).toString(2).padStart(w,'0')};
  for(const a of [s.x,s.y]) for(const v of [a.min,a.max,a.step]) append(Math.round(v*1000),20);
  append(164+modes.indexOf(s.kind),8);
  append(labelCode(s),16);
  let check=17;
  for(const c of bits) check=(check*33+Number(c))&65535;
  append(check,16);
  return bits;
}
function chartSVG(s,points,style='colour'){
  validateScale(s); validatePoints(s,points);
  const mono=style==='mono', blank=style==='blank', data=blank?[]:points;
  const ink='#10283b', mark=mono?'#000':'#bd1642', line=mono?'#111':'#006762';
  let out='<svg xmlns="http://www.w3.org/2000/svg" width="800" height="600" viewBox="0 0 800 600"><rect width="800" height="600" fill="white"/>';
  const rect=(x,y,w,h,c)=>{out+='<rect x="'+x+'" y="'+y+'" width="'+w+'" height="'+h+'" fill="'+c+'"/>'};
  const path=(d,c,width=2)=>{out+='<path d="'+d+'" fill="none" stroke="'+c+'" stroke-width="'+width+'"/>'};
  function text(x,y,str,size=18,extra=''){
    out+='<text x="'+x+'" y="'+y+'" text-anchor="middle" font-family="sans-serif" font-size="'+size+'" font-weight="600" fill="'+ink+'" '+extra+'>'+escapeXML(str)+'</text>';
  }
  for(const x of [28,772]) for(const y of [28,572]) rect(x-17,y-17,34,34,'black');
  [...headerBits(s)].forEach((bit,i)=>{if(bit==='1')rect(80+(i%80)*8,10+Math.floor(i/80)*20,8,16,'black')});
  const count=a=>Math.round((a.max-a.min)/a.step);
  for(const [axis,a] of Object.entries({x:s.x,y:s.y})){
    const n=count(a);
    for(let i=0;i<=n;i++){
      const v=round(a.min+i*a.step),x=X+DX*i/n,y=Y+DY-DY*i/n;
      const bold=v===0||i===0||i===n;
      path(axis==='x'?'M'+x+' '+Y+'v'+DY:'M'+X+' '+y+'h'+DX,bold?ink:mono?'#555':'#829ba6',bold?2.4:1);
      if(axis==='x') text(x,500,v,(''+v).length>4&&n>8?14:18, n>8&&(''+v).length>4?'transform="rotate(-34 '+x+' 500)"':'');
      else text(68,y+6,v,(''+v).length>6?15:18);
    }
  }
  text(424,552,s.x.name+' ('+s.x.unit+')',21);
  text(19,288,s.y.name+' ('+s.y.unit+')',19,'transform="rotate(-90 19 288)"');
  text(57,86,t('gap'),14);
  text(400,585,'PlotProof  /  '+t(s.kind)+(mono?'  /  '+t('mono'):''),14);
  const coords=data.map(p=>pixels(s,p));
  coords.forEach(([x,y],i)=>{
    if(y===NA)return;
    if(s.kind==='line' && i>0 && coords[i-1][1]!==NA) path('M'+coords[i-1].join(' ')+'L'+x+' '+y,line,3);
    if(s.kind==='bar'){
      const base=pixels(s,{x:s.x.min,y:0})[1];
      const width=Math.min(28,...coords.filter((_,j)=>i!==j).map(([xx])=>Math.max(2,Math.abs(xx-x)*.65)));
      rect(x-width/2,Math.min(y,base),width,Math.abs(y-base),line);
    }
  });
  coords.forEach(([x,y],i)=>{
    // A collision gets a visibly oversized mark. Even exact duplicates must not vanish.
    const close=coords.some(([a,b],j)=>i!==j&&Math.hypot(x-a,y-b)<18);
    if(y===NA){
      const r=close?14:10;
      out+='<path fill="'+mark+'" d="M'+x+' '+(y-r)+'l'+r+' '+r+' -'+r+' '+r+' -'+r+' -'+r+'Z"/>';
    }else out+='<circle cx="'+x+'" cy="'+y+'" r="'+(close?13:8)+'" fill="'+mark+'"/>';
  });
  return out+'</svg>';
}
function canvas(w=W,h=H){
  const c=document.createElement('canvas'); c.width=w;c.height=h;return c;
}
async function raster(blob,photo=false){
  if(blob.size>12000000)throw Error(t('fileError'));
  const img=new Image();img.src=URL.createObjectURL(blob);
  try{
    await img.decode();
    if(img.width*img.height>24000000||!img.width||!img.height)throw Error(t('fileError'));
    const ratio=photo?Math.min(1,1400/Math.max(img.width,img.height)):1;
    if(!photo&&(img.width!==W||img.height!==H))throw Error(t('size'));
    const c=canvas(Math.round(img.width*ratio),Math.round(img.height*ratio));
    const ctx=c.getContext('2d',{willReadFrequently:true});
    ctx.fillStyle='white';ctx.fillRect(0,0,c.width,c.height);ctx.drawImage(img,0,0,c.width,c.height);
    return c;
  }finally{URL.revokeObjectURL(img.src)}
}
const svgBlob=(s,p,style)=>new Blob([chartSVG(s,p,style)],{type:'image/svg+xml;charset=utf-8'});
function png(c){return new Promise((ok,fail)=>c.toBlob(b=>b?ok(b):fail(Error(t('fileError'))),'image/png'))}
async function exportPNG(s,p){return png(await raster(svgBlob(s,p)))}
async function readPNG(file){
  const head=new DataView(await file.slice(0,24).arrayBuffer());
  if(head.byteLength<24 || head.getUint32(0)!==0x89504e47 || head.getUint32(4)!==0x0d0a1a0a) throw Error(t('fileError'));
  if(head.getUint32(16)!==800||head.getUint32(20)!==600)throw Error(t('size'));
  return raster(file);
}
