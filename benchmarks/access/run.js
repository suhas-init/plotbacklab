// Typed phrase regression corpus. No recognition engine is involved.
'use strict'
const assert = require('node:assert/strict')
const fs = require('node:fs')
const {parseCommand} = require('../../tools/lab/access.js')
const rows = fs.readFileSync(__dirname + '/corpus.tsv','utf8').trim().split(/\r?\n/).map(line => line.split('\t'))
const languages = rows.shift().slice(1)
for (const [i,lang] of languages.entries()) {
  let accepted = 0, rejected = 0
  const seen = new Set()
  for (const row of rows) {
    assert.equal(row.length,4)
    const phrase = row[i+1]
    assert(!seen.has(phrase))
    seen.add(phrase)
    const target = row[0] === '-' ? null : row[0]
    assert.equal(parseCommand(phrase), target, lang + ' / ' + phrase)
    if (target) accepted++
    else rejected++
  }
  console.log(lang + ': ' + accepted + ' matched, ' + rejected + ' rejected as expected, ' + seen.size + ' typed phrases')
}
for (const value of [undefined,null,1,[],{},'',' ','\n','<keep>', ' '.repeat(121)+'keep','__proto__','toString','go\u200b back']) {
  assert.equal(parseCommand(value),null)
}
