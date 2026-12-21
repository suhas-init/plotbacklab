function testAudio(){
  const raw=[];
  for(const f of [98,146.83,220,261.63,329.63,440,523.25,659.25,880,1046.5,1318.51,1760]){
    for(const level of [0,.02,.08,.16]){
      for(const overtones of [true,false]){
        const seed=raw.length+2048, random=rng(seed);
        const data=signal(f,overtones);
        for(let i=0;i<data.length;i++)data[i]+=level*(2*random()-1);
        const a=spectrum(data,24000);
        raw.push({seed,hz:f,noise:level,overtones,fundamental:a.root,dominant:a.peak,
          fundamental_error:Math.abs(a.root-f),dominant_error:Math.abs(a.peak-f*(overtones?2:1))});
      }
    }
  }
  return raw;
}
function invariants(){
  const base=cp(examples.physics);
  const scale=base.s,obs=base.p,r={format:'PlotProof 1',scale,points:obs,observations:obs},pcm=sonify(scale,obs);
  const img={scale:{...scale,labels:labelCode(scale)},marks:obs,tolerance:1.5};
  const ok=(value,name)=>{if(!value)throw Error(name)};
  const run=(image=img,table=r,text=r,audio=pcm,file=r)=>audit(scale,obs,image,table,text,audio,file);
  ok(run().length===0,'audit clean');
  let broken=cp(r);broken.points.reverse();
  ok(run(img,broken).some(([key])=>key==='table'),'order');
  broken=cp(r);broken.scale.y.unit='kg';
  ok(run(img,r,broken)[0][0]==='description','unit');
  broken=cp(r);broken.points[2].y=2;
  ok(run(img,r,r,pcm,broken)[0][0]==='record','precision');
  broken=cp(r);broken.points.pop();
  ok(run(img,r,r,pcm,broken)[0][0]==='record','missing');
  ok(run({...img,marks:obs.slice(1)})[0][0]==='image','image');
  const silent=sonify(scale,obs);silent.channels[0].fill(0);
  ok(run(img,r,r,silent)[0][0]==='audio','silent');
  const flip=sonify(scale,obs);flip.channels.reverse();
  ok(run(img,r,r,flip)[0][0]==='audio','pan');
  const seq=[];
  ok(!consensus(seq,img,1)&&!consensus(seq,img,1)&&!consensus(seq,img,2),'duplicate frame');
  ok(!consensus(seq,{refusal:'crop'},3)&&seq.length===0,'invalid frame');
  ok(!consensus(seq,img,4)&&!consensus(seq,img,5)&&consensus(seq,img,6),'three frames');
  ok(!consensus(seq,{...img,marks:obs.slice(1)},7),'moved frame');
  ok(!inside(scale.y,4.001)&&inside(scale.y,-2)&&inside(scale.y,4),'bounds');
  const beats=signal(440,false,444);
  const beatPeaks=spectrum(beats,24000).peaks.slice(0,2);
  ok(Math.abs(Math.abs(beatPeaks[1].hz-beatPeaks[0].hz)-4)<.2,'beat separation');
  return true;
}
