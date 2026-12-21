// Finite-amplitude period from the complete elliptic integral via AGM.
function period(length, degrees=0, gravity=9.799) {
  if (!(length>0 && degrees>=0 && degrees<180 && gravity>0)) throw RangeError()
  let a=1,b=Math.cos(degrees*Math.PI/360)
  for(let j=0;j<12;j++) [a,b]=[(a+b)/2, Math.sqrt(a*b)]
  return 2*Math.PI*Math.sqrt(length/gravity)/a
}
function regress(pairs) {
  if(pairs.length<2 || pairs.some(p=>p.length!==2||!p.every(Number.isFinite)))return null
  const sum=fn=>pairs.reduce((s,[x,y])=>s+fn(x,y),0)
  const x0=sum(x=>x)/pairs.length,y0=sum((x,y)=>y)/pairs.length
  const xx=sum(x=>(x-x0)**2),yy=sum((x,y)=>(y-y0)**2)
  if(xx<=1e-18)return null
  const slope=sum((x,y)=>(x-x0)*(y-y0))/xx, intercept=y0-slope*x0
  const residual=pairs.map(([x,y])=>y-(slope*x+intercept))
  const sse=residual.reduce((s,e)=>s+e*e,0)
  const se=pairs.length>2?Math.sqrt(sse/(pairs.length-2)/xx):null
  return {slope,intercept,residual,se,r2:yy?1-sse/yy:null}
}
function modelPanel(root,mode) {
  let timer,clean
  const halt=()=>{clearTimeout(timer);window.speechSynthesis?.cancel()}
  const reset=()=>{halt();clean?.();clean=null}
  const frame='<div id="math" class="card"></div><div id="trace"></div>'
  const source=t('Xu et al. · Damped Pendulum Dataset · air, trial 1 · derived mean periods','Xu आदि · Damped Pendulum Dataset · हवा, प्रयास 1 · औसत आवर्त काल')
  const credit='<p class="muted">'+source+' · Apache 2.0 · cbf8267</p>'
  const plot=(original,revised,unit,sources)=>{clean=graphExplorer(el('trace'),{original,revised,unit,sources})}
  if(mode==='fit'){
    const sets=[
      ['T² (s²) / L (m)',labMeasurements.map(([l,p])=>[l,p*p]),4*Math.PI**2/9.799,'s²','s²/m'],
      ['V (V) / I (A)',[[.01,2],[.02,4.01],[.03,6],[.04,8.2]],200,'V','Ω'],
      ['F (N) / x (m)',[[.1,2],[.2,4],[.3,5.8],[.4,8]],20,'N','N/m'],
      ['m (g) / V (cm³)',[[1,2],[2,4],[3,6.2],[4,8]],2,'g','g/cm³']
    ]
    root.innerHTML=`<label>${t('Vertical / horizontal axis','ऊर्ध्व / क्षैतिज अक्ष')}<select id="relation">${sets.map(([s],i)=>'<option value="'+i+'">'+s+'</option>').join('')}</select></label>
      <p id="origin"></p><label>${t('Runs · one x,y pair per line, 3–40 runs','प्रति पंक्ति एक x,y जोड़ी, 3–40 प्रयास')}<textarea id="runs" rows="5" maxlength="1400"></textarea></label>
      <div class="row">${btn('calculate',t('Fit all runs','सभी प्रयास मिलाएँ'),true)}${btn('restoreRuns',t('Restore example','उदाहरण लौटाएँ'))}</div>${frame}`
    let example
    function load(){
      example=sets[+el('relation').value][1].map(p=>p.join(', ')).join('\n')
      el('runs').value=example;fit()
    }
    function fit(){
      reset()
      const i=+el('relation').value,[,,theory,yUnit,sUnit]=sets[i],raw=el('runs').value
      const origin=raw!==example?t('Edited data','संपादित डेटा'):i===0?source:t('Practice data','अभ्यास डेटा')
      el('origin').textContent=origin+(i===0?' · g = 9.799 m/s²':'')
      const pairs=raw.trim().split(/\n/).map(line=>line.split(',').map(v=>v.trim()?Number(v):NaN))
      const f=regress(pairs)
      if(!f||pairs.length<3||pairs.length>40||pairs.flat().some(x=>x<=0||x>1e6)){
        el('math').textContent=t('Use 3–40 positive x,y pairs up to 10⁶, with distinct x values.','3–40 धनात्मक x,y जोड़ी दें, अधिकतम 10⁶ और अलग x मान रखें।');return
      }
      const slopes=pairs.map((_,j)=>regress(pairs.filter((_,k)=>k!==j))?.slope)
      const delta=slopes.map(m=>m==null?-1:Math.abs(m-f.slope))
      const influential=delta.indexOf(Math.max(...delta))
      el('math').innerHTML=`<h2>y = ${num(f.slope)} x + (${num(f.intercept)})</h2>
        <p>${t('Slope ± standard error','ढाल ± मानक त्रुटि')} · ${num(f.slope)} ± ${num(f.se)} ${sUnit} · R² = ${num(f.r2)}</p>
        ${i===0&&f.slope>0?'<p>g = 4π² / '+t('slope','ढाल')+' ≈ '+num(4*Math.PI**2/f.slope)+' m/s²</p>':''}
        <p>${t('Least squares minimizes squared vertical errors. R² describes fit, not calibration. Slope error assumes independent, equal-variance errors in y and fixed x.','न्यूनतम वर्ग विधि ऊर्ध्व त्रुटियों के वर्गों का योग घटाती है। R² मिलान बताता है, अंशांकन नहीं। ढाल की त्रुटि में x स्थिर और y की स्वतंत्र त्रुटियों का प्रसरण समान माना है।')}</p>
        <p>${t('Largest slope change on omission','हटाने पर सर्वाधिक ढाल बदलाव')} · #${influential+1}. ${t('All original runs remain.','मूल प्रयास सुरक्षित हैं।')}</p>
        <label>${t('Preview slope without run','प्रयास हटाकर ढाल देखें')}<select id="omit">${slopes.map((m,j)=>'<option value="'+j+'">#'+(j+1)+'</option>').join('')}</select></label>
        <p id="impact" role="status"></p>
        <p>${t('Original = observed. Revised = theory, y =','मूल = प्रेक्षित। संशोधित = सिद्धांत, y =')} ${num(theory)} x</p>
        <div class="row">${btn('residual',t('Trace residuals','अवशेष देखें'))}${btn('both',t('Observed vs theory','प्रेक्षण और सिद्धांत'))}</div>`
      const omit=el('omit')
      omit.value=influential
      omit.onchange=()=>el('impact').textContent='Δ '+t('slope','ढाल')+' = '+(slopes[omit.value]==null?'—':num(slopes[omit.value]-f.slope)+' '+sUnit)
      omit.onchange()
      const sources=pairs.map(([x],j)=>origin+' · x = '+x+' · '+t('observed − fit','प्रेक्षित − अनुमान')+' = '+num(f.residual[j])+' '+yUnit)
      const draw=res=>{reset();plot(res?f.residual:pairs.map(p=>p[1]),res?undefined:pairs.map(p=>p[0]*theory),yUnit,sources)}
      el('residual').onclick=()=>draw(true);el('both').onclick=()=>draw(false);draw(false)
    }
    el('relation').onchange=el('restoreRuns').onclick=load;el('calculate').onclick=fit
    el('runs').oninput=()=>{reset();el('math').textContent=t('Refit to see this edit.','बदलाव के बाद फिर गणना करें।');el('origin').textContent=t('Edited data','संपादित डेटा')}
    load()
  }else{
    const variants=[
      [t('Measured vs ideal','माप और आदर्श'),(_,l,p)=>p,t('Five lengths, one recording per length. Compare the mean of five cycles with the ideal small-angle prediction.','पाँच लंबाइयाँ, प्रत्येक का एक रिकॉर्ड। पाँच चक्रों का औसत आदर्श छोटे कोण से मिलाएँ।')],
      [t('Finite angle vs measured','वास्तविक कोण और माप'),(_,l,p)=>p,t('The reference now uses observed amplitude. Check damping and pivot friction independently.','अब संदर्भ प्रेक्षित आयाम पर है। अवमंदन और धुरी का घर्षण अलग जाँचें।')],
      [t('Double length','दोगुनी लंबाई'),(_,l)=>period(2*l),'T ∝ √L. '+t('Check pivot to centre of mass.','धुरी से द्रव्यमान केंद्र तक जाँचें।')],
      [t('Release at 60°','60° से छोड़ें'),(_,l)=>period(l,60),t('Larger angles lengthen the ideal period. Check release angle.','बड़े कोण पर आदर्श आवर्त काल बढ़ता है। कोण जाँचें।')],
      [t('Miss one of ten swings','दस में एक कम गिनें'),p=>10*p/9,'10T / 9 · '+t('Recount full cycles.','पूरे चक्र फिर गिनें।')],
      [t('Count one extra swing','एक अधिक गिनें'),p=>10*p/11,'10T / 11 · '+t('Compare same-direction crossings.','समान दिशा के पारगमन मिलाएँ।')],
      [t('Timing offset','समय में अंतर'),p=>p+.02,t('Timer ends 0.2 s late over ten swings. Check a second clock.','दस दोलन में 0.2 सेकंड की देरी। दूसरी घड़ी से जाँचें।')],
      [t('Missing count','गिनती गायब'),(p,l,m,j)=>j===2?null:p,t('An absent count leaves a gap. Request a new trial.','गिनती के बिना रिक्ति है। नया प्रयास माँगें।')],
      [t('Clock drift','घड़ी का विचलन'),(p,l,m,j)=>p*(1+.01*j),t('Clock gains 1% more each run. Check a reference before and after.','हर प्रयास में घड़ी 1% और आगे। पहले और बाद में संदर्भ देखें।')]
    ]
    root.innerHTML=credit+`<label>${t('Change one assumption','एक धारणा बदलें')}<select id="variant">${variants.map(([s],i)=>'<option value="'+i+'">'+s+'</option>').join('')}</select></label>${frame}`
    function update(){
      reset()
      const v=+el('variant').value,[name,fn,note]=variants[v]
      const a=labMeasurements.map(([l,p,f])=>v===1?f:period(l))
      const b=labMeasurements.map(([l,p],j)=>fn(a[j],l,p,j))
      el('math').innerHTML=`<p class="eyebrow">${v<2?t('EXTERNAL DATA · MODEL → MEASURED','बाहरी डेटा · मॉडल → माप'):t('SIMULATION · IDEAL → MODIFIED','अनुकरण · आदर्श → बदलाव')}</p>
        <p>${note}</p><p id="difference" role="status"></p>
        <div class="row">${btn('sync',t('Replay paired values','जोड़ी सुनें'),true)}${btn('pause',t('Pause','रोकें'))}
        <label><input id="slow" type="checkbox"> ${t('Slow','धीमा')}</label>${btn('resetModel',t('Reset','रीसेट'))}</div>`
      function info(j){
        const d=b[j]===null?null:b[j]-a[j]
        return '#'+(j+1)+' · L = '+labMeasurements[j][0]+' m · '+num(a[j])+' → '+num(b[j])+' s · Δ '+num(d)+' s '+(d===null?t('missing','रिक्त'):'('+num(100*d/a[j])+'%)')
      }
      const select=j=>el('difference').textContent=info(j)
      select(0)
      clean=graphExplorer(el('trace'),{original:a,revised:b,unit:'s',sources:a.map((_,j)=>name+' · '+info(j)),onSelect:select})
      let j=0
      const pause=()=>{halt();stopGraph()}
      function play(){
        if(j===a.length){j=0;return}
        graphMove(j)
        select(j)
        readLocal(info(j++))
        timer=setTimeout(play,el('slow').checked?14000:9500)
      }
      el('sync').onclick=()=>{pause();if(j===a.length)j=0;play()}
      el('pause').onclick=()=>{pause();window.speechSynthesis?.cancel()}
      el('resetModel').onclick=()=>{el('variant').value=0;update()}
    }
    el('variant').onchange=update;update()
  }
  document.addEventListener('plotback-stop',halt)
  el('trace').addEventListener('click',halt)
  return ()=>{reset();document.removeEventListener('plotback-stop',halt)}
}
function answer(query){
  const q=query.toLowerCase().normalize('NFKC')
  const bank=[
    [/double|length|lambai|लंबाई|दोगुन/, 'T = 2π√(L/g)',t('Double the length at small angles and the period grows by √2.','छोटे कोण पर लंबाई दोगुनी करने से आवर्त काल √2 गुना होता है।')],
    [/gravity|गुरुत्व|g value/,'g = 4π²L/T²',t('A timing overestimate makes estimated gravity too small. Check metres and seconds.','अधिक समय से अनुमानित गुरुत्व कम होगा। मीटर और सेकंड जाँचें।')],
    [/counter|गिनती|ginati|ginti|count|रुकी/,'T = t/N',t('Count full swings. If the count stopped, repeat. Elapsed time alone cannot give a period.','पूरे दोलन गिनें। गिनती रुक जाए तो दोहराएँ। केवल समय पर्याप्त नहीं।')],
    [/average|missing|औसत|ausat|delete|हटाना|third observation|outlier/,'Evidence Lab · A/B',t('An average describes known values. It cannot verify a missing one. Check the independent count before excluding an unusual point.','औसत ज्ञात मानों का वर्णन है। गायब मान की पुष्टि नहीं। अलग माप हटाने से पहले स्वतंत्र गिनती देखें।')],
    [/open switch|current|खुला स्विच|धारा/,'I = V/R',t('An open path blocks steady current. With a closed path, 6 V across 200 Ω gives 0.03 A.','खुले पथ में स्थिर धारा नहीं बहती। बंद पथ में 200 Ω पर 6 V से 0.03 A मिलता है।')],
    [/accuracy|repeatability|सटीक|बार बार/,'Calibration · Δ = x − reference',t('Repeated values may agree while all are offset. Compare against a known reference.','दोहराए मान आपस में मिलकर भी गलत हो सकते हैं। ज्ञात संदर्भ से मिलाएँ।')],
    [/period|दोलन|आवर्त/,'T = 2π√(L/g)',t('Check length, release angle and cycle count before inferring a cause.','कारण बताने से पहले लंबाई, कोण और गिनती जाँचें।')]
  ]
  const matches=bank.filter(([re])=>re.test(q))
  if(!matches.length||/contradict|conflict|disagree|विरोध|both stopped|stopped.*confirm|confirm.*stopped|weather|price|cost|दाम/.test(q))return t('These notes cannot resolve that. Check the source with your teacher.','इन नोट्स से उत्तर नहीं मिला। शिक्षक के साथ स्रोत जाँचें।')
  return matches[0][2]+' · '+matches[0][1]
}
function tutor(root){
  root.innerHTML=`<p>${t('Local topic lookup · check each answer against the named law or trial.','स्थानीय विषय खोज · उत्तर का नियम या प्रयास से मिलान करें।')}</p><form><label>${t('Question','सवाल')}<input id="query" maxlength="200" required></label><button class="primary">${t('Find note','नोट खोजें')}</button></form>
    <div class="row meta">${[t('Why not average?','औसत क्यों नहीं?'),t('Double length?','दोगुनी लंबाई?'),t('Open switch?','खुला स्विच?')].map(s=>'<button>'+s+'</button>').join('')}</div>
    <p id="answer" role="status"></p>`
  root.querySelector('form').onsubmit=e=>{e.preventDefault();el('answer').textContent=answer(el('query').value)}
  const coach=document.createElement('div');root.append(coach);periodCoach(coach)
  root.querySelectorAll('.row button').forEach(b=>b.onclick=()=>{el('query').value=b.textContent;root.querySelector('form').requestSubmit()})
}

// A structured, ungraded check. Free text always stays with the teacher.
function periodCoach(root) {
  root.innerHTML=`<details class="card"><summary>${t('Check my calculation','मेरी गणना जाँचें')}</summary>
  <p>${t('An independent observer timed 10 full cycles in 19.1 seconds. Calculate the period in seconds.','एक स्वतंत्र प्रेक्षक ने 19.1 सेकंड में 10 पूरे दोलन मापे। सेकंड में आवर्त काल निकालें।')}</p>
  <form><label>${t('Formula','सूत्र')}<select id="formula"><option>N / t</option><option>t / N</option></select></label>
  <label>${t('Full cycles','पूर्ण दोलन')}<input required type="number" id="cycles" min="1"></label>
  <label>${t('Period','आवर्त काल')}<input required type="number" step="any" id="periodAnswer"></label>
  <label>${t('Unit','इकाई')}<select id="periodUnit"><option>s</option><option>ms</option><option>Hz</option></select></label>
  <button>${t('Check one step','एक चरण जाँचें')}</button></form>
  <ol id="attempts" role="log"></ol></details>`
  root.querySelector('form').onsubmit=e=>{
    e.preventDefault()
    const n=+el('cycles').value,x=+el('periodAnswer').value,u=el('periodUnit').value
    const hint=el('formula').selectedIndex===0?t('Period is time per cycle. Check the numerator.','आवर्त काल प्रति दोलन समय है। अंश जाँचें।'):
      n!==10?t('Count returns in the same direction. A half-swing is not a cycle.','एक ही दिशा में वापसी गिनें। आधा झूला पूरा चक्र नहीं।'):
      u!=='s'?t('The requested unit is seconds.','माँगी गई इकाई सेकंड है।'):
      x===1.9||x===2?t('Keep both decimals until the final step.','अंतिम चरण तक दोनों दशमलव अंक रखें।'):
      Math.abs(x-1.91)>1e-9?t('Multiply your result by the count to check the elapsed time.','अपना मान गिनती से गुणा करके कुल समय जाँचें।'):''
    const result=document.createElement('li')
    result.textContent=[el('formula').value,'N = '+n,x+' '+u,hint||t('Correct','सही')].join(' · ')
    if(!hint||el('attempts').childElementCount>0)result.textContent+=' · 19.1 / 10 = 1.91 s'
    el('attempts').append(result)
  }
}
