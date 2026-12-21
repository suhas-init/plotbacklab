// Detector input is pixel data only. No access to editor values, rendering helpers or fixtures.
const Reader=(()=>{
  function refuse(reason){throw Error(reason)}
  function regions(mask,w,h){
    const stack=new Int32Array(mask.length), list=[];
    for(let k=0;k<mask.length;k++){
      if(!mask[k])continue;
      let n=1,count=0,sx=0,sy=0,x0=w,y0=h,x1=0,y1=0;
      stack[0]=k;mask[k]=0;
      function push(j){if(mask[j]){mask[j]=0;stack[n++]=j}}
      while(n){
        const i=stack[--n], x=i%w,y=Math.floor(i/w);
        count++;sx+=x;sy+=y;
        x0=Math.min(x0,x);x1=Math.max(x1,x);y0=Math.min(y0,y);y1=Math.max(y1,y);
        if(x)push(i-1);if(x<w-1)push(i+1);
        push(i-w);push(i+w);
      }
      if(count>=4) list.push({x:sx/count+.5,y:sy/count+.5,w:x1-x0+1,h:y1-y0+1,count});
      if(list.length>6000)refuse('contrast');
    }
    return list;
  }
  // Projective mapping from the unit square to a photographed quadrilateral.
  function project([a,b,c,d]){
    const dx=b.x-c.x,dy=b.y-c.y,ex=d.x-c.x,ey=d.y-c.y;
    const px=a.x-b.x+c.x-d.x,py=a.y-b.y+c.y-d.y,det=dx*ey-ex*dy;
    if(Math.abs(det)<1e-6)refuse('framing');
    const g=(px*ey-ex*py)/det,h=(dx*py-px*dy)/det;
    return (u,v)=>{
      const f=1+g*u+h*v;
      return [(a.x+(b.x*(1+g)-a.x)*u+(d.x*(1+h)-a.x)*v)/f,
              (a.y+(b.y*(1+g)-a.y)*u+(d.y*(1+h)-a.y)*v)/f];
    };
  }
  function decode(image,photo=false){
    try{
      const {width:w,height:h,data}=image;
      if(!photo&&(w!==800||h!==600))refuse('size');
      const total=w*h,gray=new Uint8Array(total),mask=new Uint8Array(total);
      let lo=255,hi=0;
      for(let i=0,j=0;i<total;i++,j+=4){
        const v=(data[j]+2*data[j+1]+data[j+2])>>2;
        gray[i]=v;lo=Math.min(lo,v);hi=Math.max(hi,v);
      }
      if(hi-lo<95)refuse('contrast');
      const cut=lo+(hi-lo)*.32;
      for(let i=0;i<total;i++)mask[i]=gray[i]<cut;
      const boxes=regions(mask,w,h).filter(b=>b.count>total*.00035&&b.count<total*.009&&
        b.count/(b.w*b.h)>.66&&b.w/b.h>.68&&b.w/b.h<1.45);
      const corners=[[0,0],[1,0],[1,1],[0,1]].map(([u,v])=>{
        const found=boxes.filter(b=>Math.abs(b.x/w-u)<.30&&Math.abs(b.y/h-v)<.30)
          .sort((a,b)=>b.count-a.count);
        if(!found.length)refuse(v?(u?'bottomRight':'bottomLeft'):(u?'topRight':'topLeft'));
        if(found[1]&&found[1].count>.65*found[0].count)refuse('framing');
        const b=found[0];
        if(!photo&&(Math.abs(b.x-(u?772:28))>1||Math.abs(b.y-(v?572:28))>1||
          Math.abs(b.count-1156)>65))refuse('registration');
        return b;
      });
      const sizes=corners.map(b=>b.count);
      if(Math.max(...sizes)>Math.min(...sizes)*2.3)refuse('framing');
      const map=project(corners);
      function locate(x,y){
        const [px,py]=photo?map((x-28)/744,(y-28)/544):[x,y];
        if(px<0||py<0||px>=w||py>=h)refuse('framing');
        return Math.floor(py)*w+Math.floor(px);
      }
      let bits='';
      for(let i=0;i<160;i++){
        const x=84+8*(i%80),y=i<80?18:38;
        let avg=0;
        for(let j=-1;j<=1;j++)for(let k=-1;k<=1;k++)avg+=gray[locate(x+j,y+k)]/9;
        const light=(avg-lo)/(hi-lo);
        if(light>.30&&light<.70)refuse('contrast');
        bits+=light<.5?'1':'0';
      }
      const take=(index,len)=>parseInt(bits.slice(index,index+len),2);
      let check=17;
      for(let i=0;i<144;i++)check=(check*33+Number(bits[i]))%65536;
      const flag=take(120,8);
      if(check!==take(144,16)||flag<164||flag>166)refuse('registration');
      function axis(start){
        const vals=[0,20,40].map(k=>{const v=take(start+k,20);return (v>=524288?v-1048576:v)/1000});
        const [min,max,step]=vals, ticks=(max-min)/step;
        if(min>=max||step<=0||ticks>12.001||Math.abs(ticks-Math.round(ticks))>1e-6)refuse('registration');
        return {min,max,step};
      }
      const scale={x:axis(0),y:axis(60),kind:['line','scatter','bar'][flag-164],labels:take(128,16)};
      // Sample the actual axes. Reject a header floating over a blank/cropped plot.
      for(const y of [108,468]){
        let hits=0;
        for(let x=112;x<=736;x+=8){
          if([-1,0,1].some(d=>gray[locate(x,y+d)]<lo+.72*(hi-lo)))hits++;
        }
        if(hits<65)refuse('grid');
      }
      const field=new Uint8Array(800*600);
      for(let y=60;y<488;y++)for(let x=90;x<760;x++){
        const k=4*locate(x+.5,y+.5),r=data[k],g=data[k+1],b=data[k+2];
        field[y*800+x]=r-g>65&&r-b>42&&g<.66*r;
      }
      const marks=[];
      for(const m of regions(field,800,600)){
        if(m.count<9)continue;
        const gap=m.y<94;
        if(m.count<(photo?108:158)||m.count>(photo?295:235)||
           m.w/m.h<.70||m.w/m.h>1.42||m.w>24||m.h>24)refuse('ambiguous');
        if(m.x<110||m.x>738||(!gap&&(m.y<106||m.y>470))||(gap&&Math.abs(m.y-80)>2))refuse('boundsMark');
        const x=scale.x.min+(m.x-112)*(scale.x.max-scale.x.min)/624;
        const y=gap?null:scale.y.max-(m.y-108)*(scale.y.max-scale.y.min)/360;
        marks.push({x,y});
      }
      return {scale,marks,tolerance:photo?3:1.5};
    }catch(e){return {refusal:e.message}}
  }
  return {decode};
})();

// Match only after extraction, irrespective of table order. Avoid reusing one dot.
function compare(decoded,s,observations,labels=labelCode(s)){
  if(decoded.refusal)return {state:'refused',reason:decoded.refusal};
  const {marks,scale,tolerance}=decoded;
  const differs=['x','y'].some(k=>['min','max','step'].some(prop=>s[k][prop]!==scale[k][prop]));
  if(differs||scale.kind!==s.kind||scale.labels!==labels)return {state:'disputed',reason:'scaleMismatch'};
  if(!observations.length)return {state:'refused',reason:'noSource'};
  const tx=(s.x.max-s.x.min)/624,ty=(s.y.max-s.y.min)/360;
  const distance=(a,b)=>Math.max(Math.abs(a.x-b.x)/tx,
    a.y===null||b.y===null?a.y===b.y?0:Infinity:Math.abs(a.y-b.y)/ty);
  const remaining=new Set(marks), issues=[],verified=[];
  for(const [i,p] of observations.entries()){
    if(observations.some((q,j)=>j!==i&&distance(q,p)<=2*tolerance))return {state:'refused',reason:'ambiguous'};
    const matches=marks.filter(q=>distance(p,q)<=tolerance);
    if(matches.length>1)return {state:'refused',reason:'ambiguous'};
    if(matches.length){remaining.delete(matches[0]);verified.push(i)}
    else issues.push({i,p});
  }
  for(const item of issues){
    let best=Infinity;
    for(const q of remaining){
      const d=distance(q,item.p);
      const sameX=Math.abs(q.x-item.p.x)/tx<=tolerance;
      const rank=Number.isFinite(d)?d:sameX?1000:Infinity;
      if(rank<best){item.q=q;best=rank}
    }
    if(item.q)remaining.delete(item.q);
  }
  return {state:issues.length||remaining.size?'disputed':'verified',verified,issues,extra:[...remaining],
    tolerance:[tx*tolerance,ty*tolerance]};
}
function consensus(history,frame,stamp){
  if(frame.refusal||!Number.isFinite(stamp)){history.length=0;return false}
  if(history.some(h=>h.stamp===stamp))return false;
  const points=frame.marks;
  const compatible=history.every(h=>JSON.stringify(h.frame.scale)===JSON.stringify(frame.scale)&&
    h.frame.marks.length===points.length&&compare(frame,frame.scale,h.frame.marks,frame.scale.labels).state==='verified');
  if(!compatible)history.length=0;
  history.push({frame,stamp});
  if(history.length>3)history.shift();
  return history.length===3;
}
