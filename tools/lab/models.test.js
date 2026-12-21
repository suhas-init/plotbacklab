const test=require('node:test')
const assert=require('node:assert/strict')
const fs=require('node:fs')
const vm=require('node:vm')
const scope={t:(a,b)=>a}
vm.runInNewContext(['../../benchmarks/evidence/policy','cases','models'].map(s=>fs.readFileSync(__dirname+'/'+s+'.js','utf8')).join('\n'),scope)
const {period,regress,answer,lesson}=scope
test('Nonlinear period, scaling and fit guardrails',()=>{
  assert.equal(period(4)/period(1),2)
  assert.ok(Math.abs(period(1,60)/period(1)-1.0731820071493645)<1e-12)
  assert.throws(()=>period(-1))
  const f=regress([.3,.5,.9,1.2].map(l=>[l,period(l)**2]))
  assert.ok(Math.abs(4*Math.PI**2/f.slope-9.799)<1e-10)
  assert.ok(f.se<1e-12)
  assert.equal(regress([[1,1],[1,2]]),null)
  assert.equal(regress([[1,1],[2,1]]).r2,null)
})
test('Source changes action without changing a single observation',()=>{
  for(const [key,result] of Object.entries({failed:'repeat',confirmed:'keep',conflicting:'clarify',missing:'clarify'})){
    assert.deepEqual(Array.from(lesson(key).original),[1.42,1.45,1.91])
    assert.equal(lesson(key).expected,result)
  }
})
test('Derived quantities with units',()=>{
  for(const [key,n] of Object.entries({circuit:6/200,density:2,lever:4,wave:6,spring:2*Math.PI**2,resonance:340,parallel:50,cooling:2,light:102})){
    assert.ok(Math.abs(lesson(key).correction-n)<1e-9)
    assert.ok(lesson(key).unit)
  }
})
test('Lookup refuses unsupported and conflicting questions',()=>{
  assert.match(answer('Double length?'),/√2/)
  assert.match(answer('ginti'),/t\/N/)
  assert.match(answer('धारा'),/0.03/)
  for(const q of ['tomorrow?','counter stopped and confirmed','length price'])assert.match(answer(q),/cannot resolve/)
})
