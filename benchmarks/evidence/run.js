'use strict';
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const {createHash} = require('node:crypto');
const vm = require('node:vm');
const fixtures = require('./cases.js');
const file = name => path.resolve(__dirname, name);
const read = name => fs.readFileSync(file(name), 'utf8');
const lines = name => read(name).trim().split('\n');
const facts = split => lines(split+'.jsonl').map(line => JSON.parse(line));
const write = (name, body) => {
  if (process.argv.includes('--record')) fs.writeFileSync(file(name), body);
  else assert.ok(read(name) === body, name+' drifted. Review before regenerating.');
};
for (const split of ['development','evaluation']) {
  for (const [name, contents] of Object.entries(fixtures(split))) assert.equal(read(name), contents);
}
for (const row of lines('evaluation.freeze')) {
  const [hash, filename] = row.split('  ');
  assert.equal(createHash('sha256').update(read(filename)).digest('hex'), hash);
}
const all = [...facts('development'), ...facts('evaluation')];
assert.equal(new Set(all.map(f => JSON.stringify(f))).size, all.length);

// Run precisely the same standalone function as the lab. No label or class in the input.
const policy = vm.runInNewContext(read('policy.js')+'\nevidencePolicy');
for (const [counter, action] of Object.entries({
  failed:'repeat', confirmed:'keep', missing:'clarify', conflicting:'clarify'
})) assert.equal(policy({counter, history:[1.42,1.45], value:1.91}), action);

function unusual({history, value}) {
  if (!Number.isFinite(value)) return false;
  const mean = history.reduce((sum, x) => sum+x, 0) / history.length;
  const variance = history.reduce((sum,x) => sum + (x-mean)**2, 0) / (history.length-1);
  return Math.abs(value-mean) > 3 * Math.sqrt(variance);
}
const methods = {
  alwaysKeep: () => 'keep',
  rejectOutlier: f => unusual(f) || f.value === null ? 'repeat' : 'keep',
  replaceMean: f => unusual(f) || f.value === null ? 'replace' : 'keep',
  numericalQC(f) {
    if (!Number.isFinite(f.value) || f.timestamps?.some((t,i,a) => i && t <= a[i-1])) return 'repeat';
    if ((f.unit === 's' && f.value <= 0) || (f.unit === 'lx' && f.value < 0)) return 'clarify';
    return unusual(f) ? 'clarify' : 'keep';
  },
  // A stronger comparator gets the same primary number and unit, without status flags.
  crossCheck(f) {
    if (Number.isFinite(f.source) && Number.isFinite(f.value)) {
      return f.source === f.value ? 'keep' : 'correct';
    }
    return methods.numericalQC(f);
  },
  // Sensitivity check. Remove source values and witness reports, leaving instrument status.
  withoutWitness(f) {
    const {source, counter, ...signals} = f;
    return policy(signals);
  },
  evidence: policy
};

const labels = ['keep','correct','repeat','clarify'];
const responses = [...labels,'replace'];
function metrics(rows, method) {
  const matrix = Object.fromEntries(labels.map(x =>
    [x,Object.fromEntries(responses.map(y => [y,0]))]));
  const byType = {};
  const count = predicate => rows.filter(predicate).length;
  const fraction = (num,den=rows.length) => [num, den];
  const wrong = [];
  const beatsEvidence = [];
  for (const row of rows) {
    const {expected, type, number} = row;
    matrix[expected][row[method]]++;
    const bucket = byType[type] ??= [0,0];
    bucket[1]++;
    if (expected === row[method]) {
      bucket[0]++;
      if (expected !== row.evidence) beatsEvidence.push(number);
    } else wrong.push(number);
  }
  const keep = count(r => r.expected === 'keep');
  const abstain = count(r => r.expected === 'clarify');
  const answered = count(r => r[method] !== 'clarify');
  return {
    correct:fraction(rows.length-wrong.length),
    incorrectAcceptance:fraction(count(r => r[method] === 'keep' && r.expected !== 'keep'), rows.length-keep),
    incorrectRejection:fraction(count(r => r.expected === 'keep' && ['repeat','replace','correct'].includes(r[method])), keep),
    falseAlarm:fraction(keep-matrix.keep.keep, keep),
    fabricatedReplacement:fraction(count(r => r[method] === 'replace')),
    appropriateAbstention:fraction(matrix.clarify.clarify, abstain),
    unnecessaryAbstention:fraction(rows.length-answered-matrix.clarify.clarify, rows.length-abstain),
    coverage:fraction(answered),
    accuracyOnAnswered:fraction(count(r => r[method] === r.expected && r[method] !== 'clarify'), answered),
    matrix, byType, wrong, beatsEvidence
  };
}
const csv = [['split','number','type','expected',...Object.keys(methods)]];
const report = {};
for (const split of ['development','evaluation']) {
  const inputs = facts(split);
  const predictions = inputs.map(input => {
    assert.ok(!('type' in input) && !('expected' in input));
    const before = JSON.stringify(input);
    const decisions = Object.fromEntries(Object.entries(methods).map(([name, method]) => {
      const decision = method(input);
      assert.ok(responses.includes(decision));
      assert.equal(JSON.stringify(input), before);
      return [name, decision];
    }));
    return decisions;
  });
  // Only now join the answer key to score every method.
  const key = lines(split+'-key.jsonl').map(line => JSON.parse(line));
  assert.equal(inputs.length, key.length);
  for (const label of labels) assert.equal(key.filter(k => k.expected === label).length, key.length/4);
  const rows = predictions.map((scores,i) => ({number:i+1, ...key[i], ...scores}));
  for (const row of rows) csv.push([split,row.number,row.type,row.expected,...Object.keys(methods).map(k=>row[k])]);
  report[split] = {};
  for (const method of Object.keys(methods)) {
    const result = report[split][method] = metrics(rows, method);
    console.log(split,method,'correct',result.correct.join('/'),'coverage',result.coverage.join('/'));
  }
}
write('results.json', JSON.stringify(report, null, 2)+'\n');
write('results.csv', csv.map(r => r.join(',')).join('\n')+'\n');

const scores = [
  '| Method | Correct actions | Answered | Correct among answered | Invented replacements |',
  '|---|---:|---:|---:|---:|'
];
const names = {
  alwaysKeep:'Keep everything', rejectOutlier:'Repeat outliers', replaceMean:'Replace with mean',
  numericalQC:'Numerical QC', crossCheck:'Primary number + numerical QC',
  withoutWitness:'Evidence rule without witnesses', evidence:'Full evidence rule'
};
for (const [key, result] of Object.entries(report.evaluation)) {
  scores.push('| '+[names[key], ...[result.correct, result.coverage, result.accuracyOnAnswered,
    result.fabricatedReplacement].map(pair => pair.join('/'))].join(' | ')+' |');
}
const table = '<!-- scores -->\n'+scores.join('\n')+'\n<!-- end -->';
const docs = read('README.md');
const marker = /<!-- scores -->[\s\S]*?<!-- end -->/;
assert.match(docs, marker);
write('README.md', docs.replace(marker, table));
