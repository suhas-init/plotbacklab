// Test-only image maker. The pixel reader never receives the seed or mutation.
const cases=['clean','negative','gaps','moveY','moveX','remove','extra','scale','mirror','crop','blur','noise','brightness','perspective','overlap','contrast'];
function rng(seed){
  let a=seed;
  return ()=>{a=(1664525*a+1013904223)>>>0;return a/4294967296}
}
function fixture(seed,type){
  const rand=rng(seed);
  rand(); // Mix adjacent seed values before drawing the point count.
  const n=4+Math.floor(rand()*4);
  const offset=type==='negative'?-5:0;
  const s={x:{name:'Time',unit:'s',min:offset,max:offset+10,step:1},
    y:{name:'Position',unit:'m',min:-4,max:6,step:1},kind:modes[seed%3]};
  const p=Array.from({length:n},(_,i)=>({x:round(offset+.5+9*i/(n-1)),y:round(rand()*7-3)}));
  if(type==='gaps')p[1].y=null;
  const draw=cp(p),scale=cp(s),j=Math.floor(rand()*n);
  if(type==='moveY')draw[j].y=round(draw[j].y+.2+rand());
  if(type==='moveX')draw[j].x=round(draw[j].x+.4);
  if(type==='remove')draw.splice(j,1);
  if(type==='extra')draw.push({x:1,y:5.5});
  if(type==='scale')scale.y.max=7;
  if(type==='overlap')draw.push({x:round(draw[j].x+.08),y:draw[j].y});
  const mult=[.5,1,2,5][Math.floor(rand()*4)];
  for(const a of [s,scale])for(const k of ['min','max','step'])a.x[k]*=mult;
  for(const v of [...p,...draw])v.x=round(v.x*mult);
  return {s,p,draw,scale,rand};
}
// Deliberately weaker comparison: count x bands without registration or y information.
function baseline(img,expected){
  let runs=0,was=false;
  for(let x=0;x<img.width;x++){
    let bright=0;
    for(let k=x*4;k<img.data.length;k+=img.width*4)
      if(img.data[k]-img.data[k+1]>65&&img.data[k]-img.data[k+2]>42)bright++;
    if(bright>=3&&!was)runs++;
    was=bright>=3;
  }
  return runs===expected?'verified':'disputed';
}
function transform(c,type,rand){
  let ctx=c.getContext('2d',{willReadFrequently:true});
  if(type==='crop')ctx.clearRect(0,0,60,60);
  if(['noise','brightness','contrast','perspective'].includes(type)){
    const img=ctx.getImageData(0,0,800,600);
    const dst=ctx.createImageData(800,600);
    const tilt=.035+rand()*.045;
    for(let y=0;y<600;y++)for(let x=0;x<800;x++){
      let from=(y*800+x)*4,to=from;
      if(type==='perspective'){
        // Inverse projective warp independent of reader homography.
        const f=1-tilt*y/600;
        const a=Math.round((x-24-.015*y)/(.91*f)),b=Math.round((y-18)/(.90*f));
        from=a<0||b<0||a>=800||b>=600?-1:4*(800*b+a);
      }
      const noise=type==='noise'?Math.round((rand()-.5)*30):0;
      for(let k=0;k<3;k++){
        let v=from<0?255:img.data[from+k];
        dst.data[to+k]=type==='contrast'?120+v*.16:type==='brightness'?v*.69+23:v+noise;
      }
      dst.data[to+3]=255;
    }
    ctx.putImageData(dst,0,0);
  }
  if(type==='mirror'||type==='blur'){
    const copy=canvas();copy.getContext('2d').drawImage(c,0,0);
    ctx.save();ctx.fillStyle='white';ctx.fillRect(0,0,800,600);
    if(type==='mirror'){ctx.translate(800,0);ctx.scale(-1,1)}
    else ctx.filter='blur(6px)';
    ctx.drawImage(copy,0,0);ctx.restore();
  }
}
async function runCase(seed,type){
  const {s,p,draw,scale,rand}=fixture(seed,type);
  const c=await raster(svgBlob(scale,draw));
  transform(c,type,rand);
  const encoded=await png(c);
  const input=await readPNG(encoded);
  const img=input.getContext('2d').getImageData(0,0,800,600);
  const raw=Reader.decode(img,type==='perspective');
  const report=compare(raw,s,p);
  const expected=['mirror','crop','blur','overlap','contrast'].includes(type)?'refused':
    ['moveX','moveY','scale','remove','extra'].includes(type)?'disputed':'verified';
  let error=null;
  if(raw.marks?.length===draw.length){
    const sorted=[...raw.marks].sort((a,b)=>a.x-b.x);
    const truth=draw.slice().sort((a,b)=>a.x-b.x);
    error=+Math.max(...sorted.map((a,i)=>Math.hypot((a.x-truth[i].x)*624/(scale.x.max-scale.x.min),
      (a.y-truth[i].y)*360/(scale.y.max-scale.y.min)))).toFixed(5);
  }
  return {seed,type,kind:s.kind,points:p.length,bytes:encoded.size,expected,actual:report.state,
    reason:report.reason||'',baseline:baseline(img,p.length),max_error_px:error};
}
