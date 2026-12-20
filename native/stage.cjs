// Check binaries without executing them. Update the reviewed hashes only with --record.
const fs = require('node:fs')
const path = require('node:path')
const { createHash } = require('node:crypto')
const { execFileSync } = require('node:child_process')
const assert = require('node:assert/strict')
const abis = { 'arm64-v8a': 183, 'armeabi-v7a': 40, x86: 3, x86_64: 62 }
const digest = data => createHash('sha256').update(data).digest('hex')
const read = file => fs.readFileSync(file, 'utf8').trim().replaceAll('\r\n','\n')
const dir = 'build/ffmpeg'
const root = process.argv[2] || 'build/native'
const record = process.argv[3] === '--record'
const sums = []
const archives = []
function checkElf(data, abi) {
  assert.equal(data.readUInt32BE(), 0x7f454c46)
  assert.equal(data[5], 1)
  assert.equal(data.readUInt16LE(16), 3, 'Expected PIE')
  assert.equal(data.readUInt16LE(18), abis[abi], abi)
  const wide = abi.includes('64')
  assert.equal(data[4],wide ? 2 : 1)
  const word = pos => wide ? Number(data.readBigUInt64LE(pos)) : data.readUInt32LE(pos)
  const ph = word(wide ? 32 : 28)
  const size = data.readUInt16LE(wide ? 54 : 42)
  const count = data.readUInt16LE(wide ? 56 : 44)
  let interpreter
  const loads = []
  let dynamic
  for (let i=0; i<count; i++) {
    const p = ph + i*size
    const type = data.readUInt32LE(p)
    const offset = word(p + (wide ? 8 : 4))
    const addr = word(p + (wide ? 16 : 8))
    const length = word(p + (wide ? 32 : 16))
    if (type === 1) {
      assert(word(p+(wide ? 48 : 28)) >= 16384 && (addr-offset)%16384===0, 'Unaligned LOAD')
      loads.push({addr, offset, length})
    }
    if (type === 2) dynamic = {offset, length}
    if (type === 3) interpreter = data.toString('ascii',offset,offset+length-1)
  }
  assert.equal(interpreter, '/system/bin/linker'+(wide?'64':''))
  const needed = []
  let strings
  const stride = wide ? 8 : 4
  for (let p = dynamic.offset; p < dynamic.offset+dynamic.length; p+=2*stride) {
    const tag=word(p), value=word(p+stride)
    if (!tag) break
    if (tag===1) needed.push(value)
    if (tag===5) strings=value
    assert(![15,22,29].includes(tag), 'Unexpected RPATH, TEXTREL or RUNPATH')
  }
  const segment = loads.find(x=>strings>=x.addr && strings<x.addr+x.length)
  assert(segment && needed.length)
  const libs=needed.map(n=>{
    const start=segment.offset+strings-segment.addr+n
    return data.toString('ascii',start,data.indexOf(0,start))
  })
  assert(libs.every(lib=>/^lib(c|m|dl|log)\.so$/.test(lib)), 'Unexpected dependency: '+libs)
  assert(data.includes('%s version 7.1.1'))
  for (const flag of ['--enable-libmp3lame','--enable-openssl','--enable-zlib','--enable-gpl','--enable-version3']) assert(data.includes(flag),flag)
  assert(!data.includes('--enable-nonfree'))
  console.log(abi,interpreter,libs.join(', '),digest(data))
}
for (const abi of Object.keys(abis)) {
  const parent = [abi,'ffmpeg-'+abi].map(name=>path.join(root,name)).find(p=>fs.existsSync(path.join(p,abi+'.tar.xz')))
  assert(parent, 'Missing '+abi+' under '+root)
  for (const script of ['build.sh','sources.sh']) {
    assert.equal(read(path.join(parent,'sources',script)), read('native/'+script), 'Build recipe differs: '+abi)
  }
  const archive = path.join(parent,abi+'.tar.xz')
  archives.push([archive,abi+'.tar.xz'])
  for (const row of read('native/SHA256SUMS').split('\n')) {
    const [sha,name] = row.split('  ')
    assert.equal(digest(fs.readFileSync(path.join(parent,'sources',name))),sha,name)
  }
  for(const name of ['libffmpeg.so','libffprobe.so']) {
    const data=execFileSync('tar',['-xOf',archive,name],{maxBuffer:80*1024*1024})
    checkElf(data,abi)
    sums.push(digest(data)+'  jni/'+abi+'/'+name)
  }
}
const list = sums.join('\n')
if (record) fs.writeFileSync('native/binaries.sha256',list+'\n')
else assert.equal(list, read('native/binaries.sha256'), 'Unreviewed native build')
fs.mkdirSync(dir,{recursive:true})
const checked = archives.map(([src,dest])=>{
  const target=path.join(dir,dest)
  if(!fs.existsSync(target)||digest(fs.readFileSync(target))!==digest(fs.readFileSync(src))) fs.copyFileSync(src,target)
  return digest(fs.readFileSync(src))+'  '+dest
})
const manifest=checked.concat(sums.map(s=>s.replace('  jni/','  '))).join('\n')+'\n'
if(!fs.existsSync(dir+'/SHA256SUMS')||read(dir+'/SHA256SUMS')!==manifest.trim()) fs.writeFileSync(dir+'/SHA256SUMS',manifest)
