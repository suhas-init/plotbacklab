let audioContext,player;
function silence(){
  if(player){player.stop();player.disconnect();player=null}
}
async function soundOn(){
  if(!window.AudioContext)throw Error(t('noAudio'));
  audioContext??=new AudioContext();
  await audioContext.resume();
  if(audioContext.state!=='running')throw Error(t('noAudio'));
  return audioContext;
}
async function playChannels(channels,rate){
  const ctx=await soundOn();
  silence();
  const buffer=ctx.createBuffer(channels.length,channels[0].length,rate);
  channels.forEach((s,i)=>buffer.copyToChannel(s,i));
  player=ctx.createBufferSource();player.buffer=buffer;player.connect(ctx.destination);
  player.start();
}
// A slot for each row, including an explicit rest for missing data.
function sonify(s,points){
  const rate=24000,slot=9600;
  const channels=[new Float32Array(slot*points.length),new Float32Array(slot*points.length)];
  points.forEach(({x,y},idx)=>{
    if(y===null)return;
    const right=.15+.7*(x-s.x.min)/(s.x.max-s.x.min);
    const hz=280+560*(y-s.y.min)/(s.y.max-s.y.min);
    for(let i=0;i<7680;i++){
      const v=.30*Math.min(1,i/160,(7680-i)/320)*Math.sin(2*Math.PI*hz*i/rate);
      channels[0][idx*slot+i]=v*(1-right); channels[1][idx*slot+i]=v*right;
    }
  });
  return {channels,slot,rate};
}
function crossings(samples,rate){
  const hits=[];
  for(let i=1;i<samples.length;i++){
    const a=samples[i-1],b=samples[i];
    if(a<=0&&b>0)hits.push(i-b/(b-a));
  }
  return hits.length<3?0:rate*(hits.length-1)/(hits.at(-1)-hits[0]);
}
function audit(s,observations,decoded,table,description,audio,record){
  const errors=[];
  const result=compare(decoded,s,observations);
  if(result.state!=='verified')errors.push(['image',result.issues?.[0]?.i??-1]);
  for(const [key,data] of [['table',table],['description',description],['record',record]]){
    if(!data||!data.scale||!Array.isArray(data.points)||data.points.length!==observations.length ||
       ['x','y'].some(k=>['name','unit','min','max','step'].some(v=>data.scale[k]?.[v]!==s[k][v]))||
       data.scale.kind!==s.kind){errors.push([key,-1]);continue}
    if(key==='record'&&(data.format!=='PlotProof 1'||!Array.isArray(data.observations)||
      data.observations.length!==observations.length)){errors.push([key,-1]);continue}
    observations.forEach((p,i)=>{
      if((key==='record'&&(data.observations[i]?.x!==p.x||data.observations[i]?.y!==p.y))||
        data.points[i]?.x!==p.x||data.points[i]?.y!==p.y)errors.push([key,i]);
    });
  }
  if(audio.slot!==9600||audio.rate!==24000||audio.channels.length!==2||
    audio.channels.some(ch=>ch.length!==9600*observations.length)) errors.push(['audio',-1]);
  else observations.forEach((p,i)=>{
    const [l,r]=audio.channels.map(ch=>ch.subarray(i*9600,(i+1)*9600));
    let left=0,right=0;
    for(let j=0;j<9600;j++){left+=l[j]*l[j];right+=r[j]*r[j]}
    const pan=Math.sqrt(right)/(Math.sqrt(left)+Math.sqrt(right));
    const f=crossings(l,audio.rate);
    const expectedPan=.15+.7*((p.x-s.x.min)/(s.x.max-s.x.min));
    const pitch=280+560*((p.y-s.y.min)/(s.y.max-s.y.min));
    if(p.y===null?left+right!==0:!(Number.isFinite(pan)&&Math.abs(pan-expectedPan)<.001&&
       Math.abs(f-pitch)<.15&&Math.abs(crossings(r,audio.rate)-pitch)<.15)) errors.push(['audio',i]);
  });
  return errors;
}
function signal(f,harmonic,beat=0){
  const a=new Float32Array(48000);
  for(let i=0;i<a.length;i++){
    const phase=i*Math.PI/12000;
    const sample=harmonic ? .07*Math.sin(f*phase)+.22*Math.sin(2*f*phase)+.10*Math.sin(3*f*phase):
      .18*(Math.sin(f*phase)+(beat?Math.sin(beat*phase):0));
    a[i]=sample*Math.min(1,i/300,(a.length-i)/300);
  }
  return a;
}
// Hann window and iterative radix-2 FFT. Interpolate local maxima in log magnitude.
function spectrum(samples,rate){
  const n=2**Math.floor(Math.log2(Math.min(65536,samples.length)));
  if(n<1024||n/rate<.12)throw Error(t('shortSignal'));
  const re=new Float64Array(n),im=new Float64Array(n);
  for(let i=0;i<n;i++)re[i]=samples[i]*(.5-.5*Math.cos(2*Math.PI*i/(n-1)));
  for(let i=1,j=0;i<n;i++){
    let bit=n>>1;
    while(j&bit){j^=bit;bit>>=1}
    j|=bit;
    if(i<j)[re[i],re[j]]=[re[j],re[i]];
  }
  for(let len=2;len<=n;len*=2){
    for(let j=0;j<len/2;j++){
      const a=Math.cos(-2*Math.PI*j/len),b=Math.sin(-2*Math.PI*j/len);
      for(let l=j;l<n;l+=len){
        const k=l+len/2,r=a*re[k]-b*im[k],v=a*im[k]+b*re[k];
        re[k]=re[l]-r;im[k]=im[l]-v;re[l]+=r;im[l]+=v;
      }
    }
  }
  const bins=Array.from({length:n/2},(_,i)=>4*Math.hypot(re[i],im[i])/n);
  const peaks=[];
  for(let i=Math.ceil(45*n/rate);i<Math.min(bins.length-1,6000*n/rate);i++){
    if(bins[i]<.001||bins[i]<=bins[i-1]||bins[i]<bins[i+1])continue;
    const [l,m,r]=bins.slice(i-1,i+2).map(v=>Math.log(v+1e-15));
    peaks.push({hz:(i+.5*(l-r)/(l-2*m+r))*rate/n,amp:bins[i]});
  }
  peaks.sort((a,b)=>b.amp-a.amp);
  if(!peaks.length)throw Error(t('quiet'));
  const main=peaks[0];
  const top=peaks.filter(v=>v.amp>main.amp*.08).slice(0,12);
  const harmonic=(freq,root)=>Math.abs(freq/root-Math.round(freq/root))<.018&&freq/root<10.1;
  const roots=top.filter(p=>p.hz<=main.hz&&p.amp>=main.amp*.18&&harmonic(main.hz,p.hz));
  const root=roots.sort((a,b)=>a.hz-b.hz)[0].hz;
  const note=Math.round(69+12*Math.log2(root/440));
  const label=['C','C♯','D','D♯','E','F','F♯','G','G♯','A','A♯','B'][note%12]+(Math.floor(note/12)-1);
  return {peak:main.hz,root,note:label,cents:Math.round(1200*Math.log2(root/440)-100*(note-69)),
    peaks:top.map(p=>({...p,harmonic:harmonic(p.hz,root)?Math.round(p.hz/root):0})),
    bins,binHz:rate/n};
}
