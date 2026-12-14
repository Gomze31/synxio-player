// Run from the repository root with Node.js. Do not print candidate credentials.
const fs = require('node:fs')
const cp = require('node:child_process')
const assert = require('node:assert/strict')
const files = cp.execFileSync('git', ['ls-files', '-z'], {encoding: 'utf8'}).split('\0').filter(Boolean)
const read = f => fs.readFileSync(f, 'utf8')
const matches = (file, patterns) => patterns.some(re => re.test(file))
const candidates = []
const flags = [
  /-----BEGIN (?:RSA |EC |OPENSSH |DSA )?PRIVATE KEY-----/,
  /\bgh[pousr]_[A-Za-z0-9]{35,}\b/,
  /\bgithub_pat_[A-Za-z0-9_]{45,}/,
  /\bAIza[0-9A-Za-z_-]{35}\b/,
  /\bAKIA[A-Z0-9]{16}\b/,
  /(?:storePassword|keyPassword|lastfmSecret)\s*=\s*["'][^"'$]{12,}["']/i
]
const keys = {}
const forbidden = []
for (const f of files) {
  if (matches(f, [/\.(keystore|jks|pfx|p12|pem|key)$/i, /(^|\/)(keystore\.properties|\.env|local\.properties)$/])) candidates.push(f)
  if (!/\.(kt|kts|xml|toml|js|cjs|java|properties|yml|yaml|html|json|css|sh|md)$/i.test(f)) continue
  const body = read(f)
  if (matches(body,flags)) candidates.push(f)
  if (f.startsWith('synxio-design/src/') && f.endsWith('.kt') && /fr\.synxio\.player\./.test(body)) forbidden.push(f)
  const folder = f.match(/^(app|wear)\/src\/main\/res\/(values|values-en)\/strings[^/]*\.xml$/)
  if (!folder) continue
  const group = folder[1] + '/' + folder[2]
  keys[group] ??= new Set()
  for (const match of body.matchAll(/<(?:string|plurals|string-array)\b[^>]*\bname="([^"]+)"/g)) {
    if (!match[0].includes('translatable="false"')) keys[group].add(match[1])
  }
}
for (const mod of ['app','wear']) {
  const first = keys[mod+'/values'], second = keys[mod+'/values-en']
  assert.ok(first?.size && second?.size)
  assert.deepEqual(first,second,mod+' FR/EN')
  console.log(mod,first.size,'FR/EN keys')
}
assert.deepEqual(candidates, [], 'Review file names only: '+candidates.join(', '))
assert.deepEqual(forbidden, [], 'Design module must stay independent')
const css = read('site/assets/synxio.css').toLowerCase()
const tokens = read('synxio-design/src/main/java/fr/synxio/design/Signature.kt')
for (const [,hex] of tokens.matchAll(/Color\(0xFF([0-9A-F]{6})\)/g)) assert.ok(css.includes('#'+hex.toLowerCase()), 'Missing web token '+hex)
for (const f of files.filter(f=>f.startsWith('site/')&&f.endsWith('.html'))) {
  const path = require('node:path')
  for (const [,url] of read(f).matchAll(/(?:src|href)="([^"]+)"/g)) {
    const target = url.split(/[?#]/)[0]
    if (target && !target.includes(':') && !target.startsWith('/')) assert.ok(fs.existsSync(path.resolve(path.dirname(f),target)),target)
  }
}
console.log(files.length, 'tracked files checked. No candidate in the selected patterns. This check is not a complete secrets audit.')
