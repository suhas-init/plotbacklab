'use strict'
const test = require('node:test')
const assert = require('node:assert/strict')
const fs = require('node:fs')
const path = require('node:path')
const {passport, encode, decode, csv, estimate, simulate, SCENARIO, RECORD, fields} = require('./teacher.js')
const record = {
  subject:'Pendulum', unit:'s', source:'Practice', original:[1.42, 1.45, 1.91], revised:[1.42, 1.45, null],
  prediction:'Equal periods', date:'2026-01-01T00:00:00.000Z', reason:'Check the count.',
  initial:'keep', decision:'repeat', events:['First guess', 'Checked source'], viva:'Independent count.',
  assistant:'Use the mean.', uncertainty:'Unknown', calibration:'None', evidence:'Failure'
}
const scenario = {
  title:'Motion', unit:'s', source:'Practice', original:[1, null, 3], objective:'Review the third value.',
  instructions:'Read the source.', evidence:'The log says 2.', question:'What changed?',
  relationship:'', expected:'correct', correction:2
}
const files = path.resolve(__dirname, '../../docs/classroom')
test('published classroom files validate including their digests', async () => {
  for (const [name, format] of [['example', RECORD], ['scenario', SCENARIO]]) {
    const file = fs.readFileSync(path.join(files, name + '.json'), 'utf8')
    assert.ok((await decode(format, file)).sha256)
  }
})
test('explicit selection excludes identifiers and private answers without changing history', () => {
  const r = structuredClone(record)
  const p = passport({...r, id:'private', name:'private', lang:'hi'}, ['initial', 'decision'])
  assert.deepEqual(Object.keys(p), ['subject', 'source', 'unit', 'original', 'revised', 'initial', 'decision'])
  assert.deepEqual(record, r)
  assert.equal(p.original[2], 1.91)
  assert.equal(p.revised[2], null)
  assert.deepEqual(passport(r, fields), record)
})
test('round trip including null, zero and signed data, with or without digest', async () => {
  for (const checksum of [false, true]) {
    const p = {...record, original:[0, null, -3], reason:'जाँच'}
    const packet = await decode(RECORD, await encode(RECORD, p, checksum))
    assert.equal(!!packet.sha256, checksum)
    assert.deepEqual(packet.payload, p)
  }
})
test('detect changed values, invalid checksum, unknown packet keys, version or type', async () => {
  const data = await encode(RECORD, record, true)
  const original = JSON.parse(data)
  for (const bad of [data.replace('1.91','1.92'), '[]', '{', ' '.repeat(262145)]) {
    await assert.rejects(decode(RECORD, bad))
  }
  for (const change of [{sha256:''}, {sha256:null}, {version:0}, {version:'1'}, {format:'unknown'}, {extra:1}]) {
    await assert.rejects(decode(RECORD, JSON.stringify({...original, ...change})))
  }
  await assert.rejects(decode(SCENARIO, data))
})
test('strict schema rejects unsupported dates, fields, numbers and invalid dimensions', async () => {
  const tooLong = 'x'.repeat(4097)
  for (const change of [{subject:null}, {source:''}, {unit:12}, {identifier:'bad'}, {id:'1'},
    {date:'yesterday'}, {reason:tooLong}, {events:[1]}, {events:Array(201).fill('a')}, {evidence:'\u202e'},
    {original:[]}, {revised:[null]}, {original:[1,2,Infinity]}, {revised:[0,'2',1]},
    {original:[1e13,0,1]}, {original:Array(201).fill(null), revised:Array(201).fill(null)}]) {
    await assert.rejects(encode(RECORD, {...record, ...change}))
  }
  await assert.rejects(encode(RECORD, {...record, events:Array(100).fill('क'.repeat(1000))}))
  const text = await encode(RECORD, record, false)
  await assert.rejects(decode(RECORD, text.replace('"unit"', '"__proto__":{}, "unit"')))
})
test('CSV preserves indices and excluded values, neutralizes spreadsheet text and escapes quotes', () => {
  const out = csv({...record, subject:'never exported', source:' =2+3,"x"', unit:'\n@sum'}, [2])
  assert.equal(out, 'observation,source,unit,original,revised,status\r\n3,"\' =2+3,""x""","\' @sum",1.91,,excluded\r\n')
  assert.equal(csv(record,[0]).includes('1.91'), false)
  assert.throws(() => csv(record, []))
  assert.throws(() => csv(record, [3]))
  assert.match(csv({...record, original:[-3.5,null,1.91]},[0]), /,-3.5,1.42,revised/)
})
test('scenario format separates authored text from executable instructions', async () => {
  const data = {...scenario, title:'<img src=x onerror=alert(1)>'}
  assert.deepEqual((await decode(SCENARIO, await encode(SCENARIO, data))).payload, data)
  for (const change of [{script:'1'}, {correction:undefined}, {correction:3}, {expected:'keep'},
    {expected:'execute'}, {original:[1, 2]}, {question:''}, {objective:1}]) {
    await assert.rejects(encode(SCENARIO, {...scenario, ...change}))
  }
})
test('unit-specific models and explicit transcript fault preserve the reference', () => {
  for (const [key, x, y] of [['light', 2, 25], ['pendulum', 1, 2.0060666807106475],
    ['density', 40, 2], ['lever', 0.5, 2], ['ohm', 5, 0.5]]) {
    const a = simulate(key, x, false)
    const b = simulate(key, x, true)
    assert.ok(Math.abs(a.original[0] - y) < 1e-12)
    assert.equal(a.reference, b.reference)
    assert.equal(a.original[2] * 1.25, b.original[2])
    assert.deepEqual(a.settings, [x, 1.5*x, 2*x])
  }
  assert.throws(() => simulate('toString', 1, true))
  assert.throws(() => simulate('light', 0, false))
})
const budget = {learners:10, phones:1, stations:1, sessions:5, slots:2,
  prep:180, review:0, rate:300, training:0, accessory:800, equipped:0, supplies:300, upkeep:0, utilization:100}
test('one shared station reproduces the documented first and later cycle', () => {
  assert.deepEqual(estimate(budget), {active:1, capacity:10, expected:10, minutes:180,
    setup:800, recurring:1200, total:2000, perLearner:200, perSession:400, perCompletion:200})
})
test('consider unavailable phones, existing accessories, review time and unused capacity', () => {
  const r = estimate({...budget, stations:4, equipped:2, utilization:50, review:6})
  assert.equal(r.active, 1)
  assert.equal(r.setup, 0)
  assert.equal(r.minutes, 210)
  assert.equal(r.perCompletion, 270)
  assert.equal(estimate({...budget, utilization:0}).perCompletion, null)
  for (const change of [{stations:0}, {learners:0}, {equipped:2}, {utilization:101}, {rate:-1}, {phones:1.5}]) {
    assert.throws(() => estimate({...budget, ...change}))
  }
})
