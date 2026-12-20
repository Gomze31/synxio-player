// Produce the complete FFmpeg source kit from verified inputs, without a network request.
const fs = require('node:fs')
const path = require('node:path')
const { createHash } = require('node:crypto')
const { execFileSync } = require('node:child_process')
const assert = require('node:assert/strict')
const root = process.argv[2] || 'build/native'
const abis = ['arm64-v8a','armeabi-v7a','x86','x86_64']
const dir = 'build/distribution/github'
fs.mkdirSync(dir,{recursive:true})
const temp = fs.mkdtempSync('build/ffmpeg-sources-')
function put(src, dest) {
  const name = path.join(temp,dest)
  fs.mkdirSync(path.dirname(name),{recursive:true})
  fs.copyFileSync(src,name)
}
for (const name of ['build.sh','sources.sh','stage.cjs','SHA256SUMS','binaries.sha256','README.md']) {
  put('native/'+name,'native/'+name)
}
for (const name of ['GPL-3.0.txt','LGPL-2.0.txt','Apache-2.0.txt','zlib.txt']) {
  put('app/src/github/assets/licenses/'+name,'licenses/'+name)
}
for (const abi of abis) {
  const base = [path.join(root,abi),path.join(root,'ffmpeg-'+abi)].find(p=>fs.existsSync(p+'/configuration.txt'))
  assert(base,'Missing build for '+abi)
  for(const script of ['build.sh','sources.sh']) {
    const read = name => fs.readFileSync(name,'utf8').trim().replaceAll('\r\n','\n')
    assert.equal(read(base+'/sources/'+script),read('native/'+script),'Wrong source kit for '+abi)
  }
  for(const name of ['configuration.txt','ffmpeg.elf','ffprobe.elf','binaries.sha256']) {
    put(base+'/'+name,'reports/'+abi+'/'+name)
  }
  for(const line of fs.readFileSync('native/SHA256SUMS','utf8').trim().split(/\r?\n/)){
    const [sha,name] = line.split('  ')
    const src = base+'/sources/'+name
    assert.equal(createHash('sha256').update(fs.readFileSync(src)).digest('hex'),sha)
    if(abi===abis[0]) put(src,'upstream/'+name)
  }
}
execFileSync('jar',['--create','--no-manifest','--file',dir+'/synxio-ffmpeg-source.zip','-C',temp,'.'])
console.log('Verified four source archives and packaged '+dir+'/synxio-ffmpeg-source.zip')

fs.rmSync(temp,{recursive:true})
