// Produce source sidecars only. No signing, upload or GitHub API calls.
const fs = require('node:fs')
const {execFileSync} = require('node:child_process')
const path = require('node:path')
const assert = require('node:assert/strict')
const variant = process.argv[2]
assert(['github','play'].includes(variant), 'Specify github or play')
const output = path.resolve('build/distribution', variant)
const git = (...args) => execFileSync('git', args, {encoding:'utf8'}).trim()
const revision = git('rev-parse','HEAD')
async function prepare() {
  const sources = path.join(output,'synxio-' + revision + '-source.zip')
  fs.mkdirSync(output, {recursive:true})
  if (variant === 'github') {
    execFileSync(process.execPath, ['native/stage.cjs',process.argv[3] || 'build/native'], {stdio:'inherit'})
    execFileSync(process.execPath, ['native/pack.cjs',process.argv[3] || 'build/native'], {stdio:'inherit'})
    execFileSync(process.execPath, ['native/runtime.cjs'], {stdio:'inherit'})
  }
  git('archive','--format=zip','--prefix=synxio-' + revision + '/','-o',sources,revision)
  console.log('Prepared source files for', variant, revision)
}
prepare().catch(e => {console.error(e.message); process.exitCode = 1})
