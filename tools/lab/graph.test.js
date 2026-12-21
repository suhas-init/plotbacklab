// node --test tools/lab/graph.test.js
const { test } = require('node:test');
const assert = require('node:assert/strict');
const { bounds,filter,quality,scale,crossing,clean }=require('./graph');

test('missing and non-numeric values cannot become zero',()=>{
  assert.deepEqual(clean([0,NaN,Infinity,undefined,'',false,null,'9']),[0,null,null,null,null,null,null,null]);
  assert.deepEqual(bounds([null,null]),{min:null,max:null,change:null,gap:0});
  assert.deepEqual(bounds([]),{min:null,max:null,change:null,gap:null});
});
test('largest adjacent absolute change excludes gaps and resolves ties by first occurrence',()=>{
  assert.deepEqual(bounds([3,1,null,-5,-1,3]),{min:3,max:0,change:4,gap:2});
  assert.deepEqual(bounds([3,null,0]),{min:2,max:0,change:null,gap:1});
  assert.deepEqual(bounds([1.42,1.45,1.91]),{min:0,max:2,change:2,gap:null});
});
test('shared scale handles negative values, zero range and missing entries',()=>{
  const ratio=scale([-3,1,null],[5,-1,null]);
  assert.deepEqual([-3,-1,1,5,null].map(ratio),[0,.25,.5,1,null]);
  assert.equal(scale([0,0,null])(0),.5);
  assert.equal(scale([null])(null),null);
});
test('filters do not change the original or extrapolate through gaps',()=>{
  const src=Object.freeze([1,10,1,null,2,3,4]);
  assert.deepEqual(filter(src,'mean'),[null,null,4,null,null,null,3]);
  assert.deepEqual(filter(src,'median'),[null,null,1,null,null,null,3]);
  assert.deepEqual(filter([null,1,null],'median'),[null,null,null]);
});
test('equal values and segment crossings are distinct from missing pairs',()=>{
  const before=[0,1,2,null,5], after=[1,0,2,3,7];
  assert.deepEqual(before.map((_,i)=>crossing(before,after,i)),[false,true,true,false,false]);
  assert.equal(crossing([1],null,0),false);
});
test('raw diagnostics flag clipping, adjacent timing failures and peaks conservatively',()=>{
  const q=quality([0,0,10,0,0,null,1],[0,1,1,0,2,null,4],[-10,10]);
  assert.deepEqual(q.peaks,[3]);
  assert.deepEqual(q.rails,[3]);
  assert.deepEqual([q.duplicates,q.backwards,q.missing,q.identical],[1,1,1,2]);
  assert.equal(q.drift,1);
  assert.equal(q.interval,1.5);
  assert.equal(q.jitter,Math.sqrt(.5));
  assert.equal(q.baseline,Math.sqrt(20));
  assert.ok(Math.abs(q.variation-Math.sqrt(97/6)) < 1e-12);
});
test('insufficient evidence is distinguished from zero variation',()=>{
  for (const raw of [[null],[null,-1],[]]) {
    const q=quality(raw);
    assert.deepEqual([q.variation,q.drift,q.baseline,q.interval,q.jitter],Array(5).fill(null));
  }
  assert.equal(quality([0,0,0]).variation,0);
});
