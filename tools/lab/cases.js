// Each source is withheld until the learner commits to a provisional decision.
function lesson(id) {
  const counter = ['failed','confirmed','missing','conflicting']
  const i = counter.indexOf(id)
  const practice = t('Practice · supplied observations','अभ्यास · दिए गए प्रेक्षण')
  if (i >= 0) {
    const evidence = [
      t('The timer ran for 19.1 s, but the swing counter stopped. Ten was the target, not a verified count.','समय 19.1 सेकंड था पर गिनती बीच में रुक गई। दस लक्ष्य था, पक्की गिनती नहीं।'),
      t('A second observer independently recorded ten full swings in 19.1 s.','दूसरे प्रेक्षक ने अलग से 19.1 सेकंड में दस पूरे दोलन गिने।'),
      t('The log shows 19.1 s. The count field is blank. Was ten a target or a count?','समय 19.1 सेकंड है। गिनती की जगह खाली है। दस लक्ष्य था या सच में गिने गए?'),
      t('For the same 19.1 s, two observers report ten and twelve full swings.','उन्हीं 19.1 सेकंड में दो प्रेक्षकों ने दस और बारह पूरे दोलन बताए।')
    ][i]
    const why = [
      t('Period needs both time and a reliable count. Leave a gap and time a fresh set of complete swings. An average would invent an observation.','आवर्त काल के लिए समय और सही गिनती दोनों चाहिए। यहाँ रिक्ति रखें और पूरे दोलन फिर मापें। औसत रखने से माप गढ़ा जाएगा।'),
      t('19.1 ÷ 10 = 1.91 s. Keep the unusual result. Check length and release angle before explaining the difference.','19.1 ÷ 10 = 1.91 सेकंड। यह अलग मान रखें। अंतर समझने से पहले लंबाई और आरंभिक कोण जाँचें।'),
      t('Ask for the independent count, or repeat if it cannot be recovered. A blank does not establish a failure.','अलग गिनती माँगें या न मिले तो दोहराएँ। खाली जगह खराबी का प्रमाण नहीं है।'),
      t('Check a time-stamped record of same-direction crossings or repeat with a third observer. Neither count wins by being more typical.','एक ही दिशा में पार करने के समय मिलाएँ या तीसरे प्रेक्षक के साथ दोहराएँ। सामान्य दिखना सही होने का प्रमाण नहीं है।')
    ][i]
    return {id, title:t('Pendulum','लोलक')+' · '+ 'ABCD'[i], source:practice, unit:'s',original:[1.42,1.45,1.91],
      question:t('Would you trust the third reading?','क्या आप तीसरे माप पर भरोसा करेंगे?'),
      instructions:t('The notebook says 10 swings in 19.1 seconds. Higher notes mean longer periods.','कॉपी में 19.1 सेकंड में 10 दोलन लिखे हैं। ऊँचा सुर लंबा आवर्त काल दर्शाता है।'),
      assistant:t('Replace 1.91 with the first two readings’ mean, 1.435 s.','1.91 की जगह पहले दो मापों का औसत 1.435 सेकंड रखें।'),
      evidence,why,expected:evidencePolicy({counter:id,history:[1.42,1.45],value:1.91})}
  }
  const c = (title,unit,original,question,assistant,evidence,expected,why,correction) =>
    ({id,title,unit,original,question,assistant,evidence,expected,why,correction,source:practice})
  if(id==='light')return c(t('Light · copied digit','प्रकाश · नकल की भूल'),'lx',[120,116,120],
    t('The last reading matches the first. Is the room equally bright?','अंतिम माप पहले के बराबर है। क्या रोशनी भी समान है?'),
    t('Keep 120 lx. The values agree.','120 लक्स रखें। मान मिलते हैं।'),
    t('The dated sensor log for the shaded trial says 102 lx. The notebook transposed two digits.','छाया वाले प्रयास के सेंसर रिकॉर्ड में 102 लक्स है। कॉपी में दो अंक उलटे हैं।'),
    'correct',t('Preserve 120 and record 102 lx separately. The log supports a transcription correction, not a calibration claim.','120 को सुरक्षित रखकर 102 लक्स अलग दर्ज करें। रिकॉर्ड से लिखने की भूल पता चली है, अंशांकन नहीं।'),102)
  if(id==='shade')return c(t('Light · blocked sensor','प्रकाश · ढका सेंसर'),'lx',[84,84,84],
    t('Did shade make no difference?','क्या छाया का कोई असर नहीं हुआ?'),t('Equal readings prove equal light.','बराबर माप का अर्थ समान प्रकाश है।'),
    t('The sensor was covered by a finger on the last trial. No independent reading exists.','अंतिम प्रयास में उँगली सेंसर पर थी। कोई स्वतंत्र माप नहीं है।'),
    'repeat',t('Repeat with a clear sensor and fixed orientation. Check a reference before judging absolute accuracy.','सेंसर खुला और दिशा स्थिर रखकर दोहराएँ। सटीकता के लिए संदर्भ जाँचें।'))
  if(id==='circuit')return c(t('Current · units','धारा · इकाई'),'A',[.01,.02,30],
    t('A 200 Ω resistor is tested at 2, 4 and 6 V. Is 30 A plausible?','200 Ω प्रतिरोध पर 2, 4 और 6 V लगाए। क्या 30 A सही है?'),
    t('Discard the last trial.','अंतिम प्रयास हटाएँ।'),t('The closed circuit meter logged 30 mA at 6 V.','बंद परिपथ के मीटर पर 6 V में 30 mA था।'),
    'correct',t('30 mA = 0.03 A. The meter supports the conversion. I = V/R = 6/200 = 0.03 A agrees.','30 mA = 0.03 A। मीटर से रूपांतरण की पुष्टि हुई। I = V/R = 6/200 = 0.03 A भी मिलता है।'),.03)
  if(id==='switch')return c(t('Current · open switch','धारा · खुला स्विच'),'A',[.03,.03,0],
    t('Did the current meter fail?','क्या धारा मीटर खराब है?'),t('Replace zero with the average.','शून्य की जगह औसत रखें।'),
    t('The switch opened. A second series meter also read zero.','स्विच खुल गया। दूसरे श्रेणी मीटर पर भी शून्य मिला।'),
    'keep',t('An ideal open path carries no steady current. Preserve the change of condition and keep this trial separate.','आदर्श खुले पथ में स्थिर धारा नहीं बहती। बदली स्थिति दर्ज करें और प्रयास अलग रखें।'))
  if(id==='meter')return c(t('Current · conflicting instruments','धारा · अलग माप'),'A',[.03,.03,null],
    t('Can you fill the missing current?','क्या छूटा धारा मान भर सकते हैं?'),t('Enter 0.03 A from theory.','सिद्धांत से 0.03 A भरें।'),
    t('At 6 V the notebook says 200 Ω, the part label says 300 Ω and two meters disagree.','6 V पर कॉपी में 200 Ω, पुर्जे पर 300 Ω है और दोनों मीटर अलग माप देते हैं।'),
    'clarify',t('Verify the isolated resistor and meter ranges. 0.03 and 0.02 A are predictions, not observations.','अलग प्रतिरोध और मीटर की सीमा जाँचें। 0.03 और 0.02 A अनुमान हैं, प्रेक्षण नहीं।'))
  // [quantity, unit, readings, task, source, correction, relation]
  const extras = {
    density:[t('Density','घनत्व'),'g/cm³',[2,2.1,20],t('Does the last sample differ?','क्या अंतिम नमूना अलग है?'),t('40 g fills 20 cm³.','40 g का आयतन 20 cm³ है।'),40/20,'ρ = m/V = 40/20'],
    lever:[t('Lever','उत्तोलक'),'N',[2,3,40],t('What force balances the lever?','संतुलन के लिए कितना बल चाहिए?'),t('At balance, 8 N at 0.1 m opposes a force at 0.2 m. Both forces are perpendicular.','संतुलन में 0.1 m पर 8 N और दूसरी ओर 0.2 m पर बल है। दोनों बल लंबवत हैं।'),8*.1/.2,'F = 8 × 0.1/0.2'],
    wave:[t('Wave frequency','तरंग आवृत्ति'),'Hz',[4,5,60],t('How many complete cycles per second?','एक सेकंड में कितने पूरे चक्र?'),t('The log confirms 12 cycles in 2 s.','रिकॉर्ड में 2 सेकंड में 12 चक्र हैं।'),12/2,'f = 12/2'],
    spring:[t('Spring constant','स्प्रिंग नियतांक'),'N/m',[19,20,2],t('Does the calculated stiffness agree?','क्या गणित से कठोरता सही है?'),t('Ideal massless spring, mass 0.5 kg, period 1 s.','आदर्श द्रव्यमान रहित स्प्रिंग, द्रव्यमान 0.5 kg, आवर्त काल 1 सेकंड।'),4*Math.PI**2*.5,'k = 4π²m/T²'],
    resonance:[t('Resonance','अनुनाद'),'m/s',[338,341,170],t('How far apart are adjacent resonances?','पास के अनुनादों में कितनी दूरी है?'),t('500 Hz. Successive tube lengths 0.17 and 0.51 m, same end correction.','500 Hz। क्रमिक लंबाइयाँ 0.17 और 0.51 m, समान सिरा संशोधन।'),2*500*(.51-.17),'v = 2f ΔL'],
    parallel:[t('Parallel resistors','समांतर प्रतिरोध'),'Ω',[50,50,200],t('Series or parallel?','श्रेणी या समांतर?'),t('Two 100 Ω resistors share both nodes.','दोनों 100 Ω प्रतिरोधों के दोनों सिरे समान बिंदुओं से जुड़े हैं।'),1/(1/100+1/100),'R = 1/(1/100 + 1/100)'],
    cooling:[t('Cooling rate','शीतलन दर'),'°C/min',[4,3,20],t('What was the average temperature drop per minute?','प्रति मिनट औसत तापमान गिरावट?'),t('Water cooled from 60 to 40 °C in 10 min.','10 मिनट में पानी 60 से 40 °C तक ठंडा हुआ।'),(60-40)/10,'(60 − 40)/10']
  }[id]
  if(!extras)throw Error('Unknown investigation')
  const [title,unit,values,q,evidence,n,relation]=extras
  return c(title,unit,values,q,t('Average the first two values.','पहले दो मानों का औसत लें।'),evidence,'correct',
    t('Correct the calculation using the original inputs.','मूल आँकड़ों से गणना ठीक करें।')+' '+relation+' ≈ '+Number(n.toPrecision(6))+' '+unit,n)
}
const lessonIds=['failed','confirmed','missing','conflicting','light','shade','circuit','switch','meter','density','lever','wave','spring','resonance','parallel','cooling']
