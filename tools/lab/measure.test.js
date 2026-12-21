// Generated readings exercise the local instrument math, not phone accuracy.
const {test} = require('node:test');
const assert = require('node:assert/strict');
const {timing, period, number, calibrate, signal, angle, parseCSV} = require('./measure.js');
const close = (a,b) => assert.ok(Math.abs(a-b) < 1e-8, a+' vs '+b);

test('only elapsed full-cycle intervals contribute across restarts', () => {
  const result = timing([[150,1150,1],[1150,15150,10],[60000,61400,1]]);
  assert.equal(result.swings,12);
  close(result.average,16.4/12);
  assert.deepEqual(result.periods,[1,1.4,1.4]);
  assert.equal(timing([]).average,null);
});

test('short marks and long intervals are flagged without replacement', () => {
  const intervals=[[0,1000,1],[1000,1010,1],[1010,3010,1],[3010,4010,1],[4010,5010,1]];
  const rows = JSON.stringify(intervals);
  assert.deepEqual(timing(intervals).flags,[0,-1,1,0,0]);
  assert.equal(JSON.stringify(intervals),rows);
});

test('reject invalid elapsed time, reversed or duplicate timestamps and invalid counts', () => {
  for (const row of [[-1,500,1],[0,0,1],[100,0,1],[0,1,null],[0,500,1.5],[0,500,10001]]) {
    assert.throws(()=>timing([row]));
  }
  for (const n of [0,-1,Infinity,NaN]) assert.throws(()=>period(n,1));
  for (const text of ['', '0x40', '1e400', 'NaN', '1,45', '2s']) assert.ok(Number.isNaN(number(text)));
  close(period(number(' 1.42e1 '),10),1.42);
});

test('gravity vector change, motion sample gaps and noise', () => {
  const base = signal([[0,0,0,10],[20,0,0,10],[40,0,0,10],[100,0,0,10]]);
  assert.equal(base.gapCount,1);
  close(base.rate,30);
  close(base.sd,0);
  const tilted = signal([[0,8,0,0],[20,10,0,0]]);
  close(tilted.sd,1);
  close(angle(base.vector,tilted.vector),90);
  close(angle([1,0,0],[-1,0,0]),180);
  assert.equal(angle([0,0,0],base.vector),null);
});

test('reject absent axes, duplicate events and reversed clocks', () => {
  for (const point of [[0,0,0,9], [0.5,null,0,9], [0.5,NaN,0,9], [-1,0,0,9]]) {
    assert.throws(()=>signal([[0,0,0,9],point]));
  }
  assert.throws(()=>signal([]));
});

test('calibration applies offset first and propagates independent uncertainty', () => {
  const known=calibrate(10,1,2,16,.3,.2);
  close(known.corrected,18);
  close(known.u,.5);
  assert.equal(known.check,true);
  assert.equal(calibrate(10,1,2,17,.3,.2).check,false);
  assert.equal(calibrate(10,1,2,17,null,.2).check,null);
  assert.equal(calibrate(10,1,2,17,.3,null).u,null);
  assert.throws(()=>calibrate(10,1,0,17,.3,.2));
  assert.throws(()=>calibrate(10,1,1,17,-.3,.2));
});

const header = 'id,time_s,value,unit,source';
test('CSV accepts quoted text and preserved gaps, including zero lux', () => {
  const {unit,rows} = parseCSV(header+',calibration,confirmation,note\r\n'+
    'a,0,0,lx,"desk, east",offset,,"He said ""zero"""\r\n'+
    'b,,,lx,meter,,,missing\r\nc,2,102,lx,meter,,,ok');
  assert.equal(unit,'lx');
  assert.equal(rows[0].row[7],'He said "zero"');
  assert.equal(rows[0].row[4],'desk, east');
  assert.deepEqual(rows.map(x=>x.value),[0,null,102]);
  assert.deepEqual(rows.map(x=>x.time),[0,null,2]);
});

test('CSV rejects ambiguous sources, repeated IDs, mixed units and unsafe rows', () => {
  for (const text of [
    'a,0,1,s,m\na,1,1,s,m', 'a,0,1,s,m\nb,0,2,s,m', 'a,1,1,s,m\nb,0,2,s,m',
    'a,,1,s,m\nb,,1,lx,m', 'a,,1,s,m,extra', 'a,,1,s,', 'a,,1,s,"open',
    'a,,Infinity,s,m', 'a,0,-1,lx,m', 'a,,0,s,m', 'a,,,A,m', 'a,0,1,s,\0m',
    Array.from({length:101},(_,i)=>i+',,1,s,m').join('\n')
  ]) assert.throws(()=>parseCSV(header+'\n'+text),text);
});
