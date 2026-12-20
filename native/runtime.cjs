const fs = require('node:fs')
const path = require('node:path')
const { createHash } = require('node:crypto')
const { execFileSync } = require('node:child_process')
const assert = require('node:assert/strict')
const records = require('./runtime.json')
const cache = 'build/runtime'
const output = 'build/distribution/github'
const digest = file => createHash('sha256').update(fs.readFileSync(file)).digest('hex')

assert.equal(new Set(records.map(r => r.name)).size, 23, 'Review runtime inventory')
assert.match(fs.readFileSync('gradle/libs.versions.toml','utf8'),
  /ytdlp-library = .*youtubedl-android:library", version = "0\.18\.1"/)
fs.mkdirSync(cache, {recursive:true})
fs.mkdirSync(output, {recursive:true})
const kit = fs.mkdtempSync('build/runtime-kit-')
function put(source, target) {
  const file = path.join(kit, target)
  fs.mkdirSync(path.dirname(file), {recursive:true})
  fs.copyFileSync(source, file)
}
for (const {name, url, sha, pkg} of records) {
  assert.match(name, /^[a-zA-Z0-9][a-zA-Z0-9._-]+$/)
  assert.match(sha, /^[a-f0-9]{64}$/)
  const file = path.join(cache, name)
  if (!fs.existsSync(file) || digest(file) !== sha) {
    execFileSync('curl', ['--proto','=https','--proto-redir','=https','-fsSL','--retry','3',
      '--max-time','180','-o',file+'.part',url], {stdio:'inherit'})
    assert.equal(digest(file+'.part'), sha, name)
    fs.renameSync(file+'.part',file)
  }
  const folder = ['python','quickjs','yt-dlp'].includes(pkg) ? pkg :
    pkg === 'termux' ? 'scripts' : 'dependencies'
  put(file, folder+'/'+name)
  assert.equal(digest(path.join(kit,folder,name)), sha, name)
}
for (const name of ['runtime.json','runtime.sha256','runtime.cjs']) put('native/'+name,'scripts/'+name)
put('native/RUNTIME.md','BUILD.md')
for (const name of ['GPL-3.0.txt','Apache-2.0.txt','runtime.txt']) put('app/src/github/assets/licenses/'+name,'licenses/'+name)
put('app/src/github/assets/licenses/youtubedl-android-0.18.1.zip','scripts/youtubedl-android-0.18.1.zip')
execFileSync('jar',['--create','--no-manifest','--file',output+'/synxio-native-source.zip','-C',kit,'.'])
console.log('Verified and packaged',records.length,'runtime inputs')

fs.rmSync(kit,{recursive:true})
