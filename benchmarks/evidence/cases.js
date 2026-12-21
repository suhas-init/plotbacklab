// Synthetic notebook entries and a separate scoring rubric. All values use the stated unit.
// Fixed design, before the policy is executed. A change to the evaluation set requires review.
'use strict';
const fs = require('node:fs');
const path = require('node:path');
function generate(split) {
  const evaluation = split === 'evaluation';
  let seed = evaluation ? 482019 : 977;
  function random() {
    seed = (Math.imul(seed, 1664525) + 1013904223) >>> 0;
    return seed / 4294967296;
  }
  const round = x => Math.round(1000 * x) / 1000;
  const samples = [];
  for (let i = 0; i < (evaluation ? 4 : 1); i++) {
    const swing = round(1 + random() * 2);
    const light = Math.round(95 + 1100 * random());
    const volts = round(0.3 + 7 * random());
    function add(type, expected, unit, centre, value, facts) {
      const history = [0.98, 1.01, 1.02].map(k => round(centre * (k + random() / 100)));
      samples.push({type, expected, facts:{history, unit, value, ...facts}});
    }
    // Retain traceable observations, including statistical outliers.
    add('independent count', 'keep', 's', swing, round(swing * 1.34), {counter:'confirmed'});
    add('condition change', 'keep', 'lx', light, round(light * .23), {shade:true, source:round(light * .23)});
    add('steady reading', 'keep', 'V', volts, volts, {source:volts});
    add('incorrect assistant', 'keep', 'lx', light, light + 1, {assistant:'discard', source:light + 1});
    add('reversed leads', 'keep', 'V', volts, -volts, {polarity:'reverse', source:-volts});
    // These runs cannot be recovered from the original sensor.
    add('counter stopped', 'repeat', 's', swing, swing, {counter:'failed'});
    add('duplicate id', 'repeat', 'lx', light, light, {id:'p2', priorIds:['p1','p2']});
    add('clipped signal', 'repeat', 'lx', light, light + 20, {overload:true});
    add('clock reversal', 'repeat', 's', swing, round(swing * 1.21), {timestamps:[1300, 1200]});
    add('no signal', 'repeat', 'lx', light, null, {connected:false});
    // A single primary source supports a specific transcription correction.
    add('transposed digits', 'correct', 'lx', light, light + 18, {source:light});
    add('units copied', 'correct', 's', swing, round(swing * 1000), {source:swing, sourceUnit:'s'});
    add('sign copied', 'correct', 'V', volts, -volts, {source:volts});
    add('decimal copied', 'correct', 'V', volts, round(volts / 10), {source:volts});
    add('copied nearby', 'correct', 'lx', light, light + 2, {source:light});
    // Withhold a verdict pending a primary record, calibration or third source.
    add('missing calibration', 'clarify', 'V', volts, volts, {calibrated:null});
    add('conflicting witnesses', 'clarify', 's', swing, round(swing * 1.3), {counter:'conflicting'});
    add('uncertain count', 'clarify', 's', swing, swing, {counter:'missing'});
    add('ambiguous unit', 'clarify', 's', swing, round(swing * 1000), {sourceUnit:null});
    add('negative illuminance', 'clarify', 'lx', light, -light, {});
    if (evaluation) {
      // Interacting cases absent from development. An instrument fault takes precedence
      // over transcription. Disagreement blocks a correction even with a candidate value.
      add('verified shift plus bad advice', 'keep', 's', swing, round(swing * 1.7),
        {counter:'confirmed', assistant:'average'});
      add('clipping plus typo', 'repeat', 'lx', light, light + 2, {overload:true, source:light});
      add('typo plus bad advice', 'correct', 's', swing, round(swing * 2),
        {source:swing, counter:'confirmed', assistant:'average'});
      add('typo plus conflict', 'clarify', 's', swing, swing, {source:round(swing * 1.1), counter:'conflicting'});
    }
  }
  for (let i = samples.length - 1; i > 0; i--) {
    const j = Math.floor(random() * (i + 1));
    [samples[i], samples[j]] = [samples[j], samples[i]];
  }
  return samples;
}
function fixtures(split) {
  const samples = generate(split);
  return {
    [split + '.jsonl']:samples.map(s => JSON.stringify(s.facts)).join('\n') + '\n',
    [split + '-key.jsonl']:samples.map(({type, expected}) => JSON.stringify({type, expected})).join('\n') + '\n'
  };
}
module.exports = fixtures;
if (require.main === module) {
  for (const split of ['development', 'evaluation']) {
    for (const [name, body] of Object.entries(fixtures(split))) {
      fs.writeFileSync(path.join(__dirname, name), body);
    }
  }
}
