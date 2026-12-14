// Produce source sidecars only. No signing, upload or GitHub API calls.
const fs = require('node:fs')
const {execFileSync} = require('node:child_process')
const path = require('node:path')
const {createHash} = require('node:crypto')
const {pipeline} = require('node:stream/promises')
const assert = require('node:assert/strict')
const variant = process.argv[2]
assert(['github','play'].includes(variant), 'Specify github or play')
const output = path.resolve('build/distribution', variant)
const git = (...args) => execFileSync('git', args, {encoding:'utf8'}).trim()
const revision = git('rev-parse','HEAD')
const catalog = git('show','HEAD:gradle/libs.versions.toml')
const sha256 = value => createHash('sha256').update(value).digest('hex')

async function prepare() {
  const sources = path.join(output,'synxio-' + revision + '-source.zip')
  fs.mkdirSync(output, {recursive:true})
  if (variant === 'github') {
    // FFmpeg is now built here. The other runtime payloads require a separate review.
    execFileSync(process.execPath, ['native/stage.cjs'], {stdio:'inherit'})
    execFileSync(process.execPath, ['native/pack.cjs'], {stdio:'inherit'})
    const manifest = 'distribution/native-sources.json'
    assert(fs.existsSync(manifest), 'Missing reviewed native sources. See docs/RELINK.md')
    const record = JSON.parse(git('show','HEAD:' + manifest))
    assert.equal(record.catalogSha256, sha256(catalog.replaceAll('\r\n','\n')), 'Dependency catalog changed')
    assert.equal(record.binariesSha256, sha256(git('show','HEAD:native/binaries.sha256').replaceAll('\r\n','\n')), 'Native binaries changed')
    assert.match(record.sha256, /^[a-f0-9]{64}$/)
    assert.equal(new URL(record.url).protocol, 'https:')
    assert(record.review && record.review.trim(), 'Missing native source review reference')
    const res = await fetch(record.url, {redirect:'error', signal:AbortSignal.timeout(600000)})
    assert.equal(res.status, 200, 'Source archive unavailable')
    const native = path.join(output, 'synxio-native-source.zip')
    const temp = native + '.part'
    const hash = createHash('sha256')
    let length = 0
    await pipeline(res.body, async function* (stream) {
      for await (const chunk of stream) {
        length += chunk.length
        assert(length < 2_000_000_000, 'Archive exceeds release asset limit')
        hash.update(chunk)
        yield chunk
      }
    }, fs.createWriteStream(temp))
    assert.equal(hash.digest('hex'), record.sha256, 'Native source checksum mismatch')
    const listing = execFileSync('jar', ['tf', temp], {encoding:'utf8', maxBuffer:32*1024*1024}).split(/\r?\n/)
    for (const dir of ['python','quickjs','yt-dlp','dependencies','scripts','licenses']) {
      assert(listing.some(name => name.startsWith(dir + '/') && !name.endsWith('/')), 'Missing ' + dir)
    }
    assert(listing.includes('BUILD.md'), 'Missing build instructions')
    fs.renameSync(temp, native)
  }
  git('archive','--format=zip','--prefix=synxio-' + revision + '/','-o',sources,revision)
  console.log('Prepared source files for', variant, revision)
}
prepare().catch(e => {console.error(e.message); process.exitCode = 1})
