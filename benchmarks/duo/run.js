// Check frozen traces in plain Node, or compare a fresh Android probe with --fresh.
'use strict';
const {readFileSync, writeFileSync} = require('node:fs');
const {createHash} = require('node:crypto');
const assert = require('node:assert/strict');
const path = require('node:path');
const file = name => path.resolve(__dirname, name);
const read = name => readFileSync(file(name), 'utf8');
const write = (name, data) => writeFileSync(file(name), data);
const source = '../../app/src/main/java/org/plotback/lab/duo/';
const hashes = {};
for (const name of [source+'DuoProtocol.kt',source+'DuoMachines.kt','kotlin/DuoTraceTest.kt','probe.gradle']) {
  hashes[path.basename(name)] = createHash('sha256').update(read(name)).digest('hex');
}
const record = process.argv.includes('--record');
const fresh = process.argv.includes('--fresh') || record;
const probe = fresh && JSON.parse(read('../../app/build/duo-traces.json'));
const marker = /\/\*traces\*\/([\s\S]*?)\/\*end\*\//;
const fingerprint = traces => createHash('sha256').update(JSON.stringify(traces)).digest('hex');
if (record) {
  const traces = Object.fromEntries(Object.keys(probe.replays).sort().map(name => [name, probe.replays[name]]));
  const text = Object.entries(traces).map(([name, rows]) => '    '+JSON.stringify(name)+': [\n'+
    rows.map(row => '      '+JSON.stringify(row)).join(',\n')+'\n    ]').join(',\n');
  write('results.json', JSON.stringify({hashes, fingerprint:fingerprint(traces), asserted:probe.asserted}, null, 2)+'\n');
  write('replay.js',read('replay.js').replace(marker, '/*traces*/{\n'+text+'\n  }/*end*/'));
}
const report = JSON.parse(read('results.json'));
assert.deepEqual(report.hashes, hashes, 'Sources changed. Re-run the Gradle probe before recording.');
const replays = JSON.parse(read('replay.js').match(marker)[1]);
assert.equal(report.fingerprint, fingerprint(replays));
if (fresh) {
  assert.deepEqual(probe.asserted, report.asserted);
  assert.deepEqual(probe.replays, replays);
}
assert.equal(new Set(report.asserted).size, 17);
assert.deepEqual(Object.keys(replays).sort(), ['interrupted','lostAck','lostResult','normal','stale']);
for (const [scenario, rows] of Object.entries(replays)) {
  const interrupted = ['stale','interrupted'].includes(scenario);
  const expectedRun = interrupted ? 2 : 1;
  const last = rows.at(-1);
  assert.equal(last[10], expectedRun);
  assert.equal(last[5], 'DONE');
  assert.equal(last[9], false);
  assert.ok(rows.every(row => row[10] === 0 || row[10] === expectedRun));
  assert.equal(rows.some(row => row[1] === 'DOWN'), interrupted);
  const dropped = rows.find(row => row[1].startsWith('DROP'));
  if (dropped && !interrupted) {
    const retry = rows.find(row => row[0] > dropped[0] && row[1] === 'S RESULT');
    assert.equal(retry[0] - dropped[0], 2000);
  }
}
console.log((fresh ? 'Fresh Kotlin trace match' : 'Recorded Kotlin traces and source digests verified') +
  ' · '+Object.keys(replays).length+' replay paths · '+report.asserted.length+' other checks');
