// Compile an editable source tree without executing its build scripts.
const fs = require('node:fs')
const path = require('node:path')
const {execFileSync} = require('node:child_process')
const {createHash} = require('node:crypto')
const assert = require('node:assert/strict')
const java = process.env.JAVA_HOME
const sdk = process.env.ANDROID_HOME || process.env.ANDROID_SDK_ROOT
assert(java && sdk, 'Set JAVA_HOME (JDK 21) and ANDROID_HOME')
const android = path.join(sdk, 'platforms/android-37.2/android.jar')
const dir = path.resolve('build/relink')
const source = path.join(dir,'jaudiotagger-2.3.15')
const classes = path.join(dir,'classes')
const tools = name => path.join(java,'bin',name + (process.platform === 'win32' ? '.exe' : ''))
const archive = path.resolve('app/src/main/assets/licenses/jaudiotagger-2.3.15.zip')
const hash = data => createHash('sha256').update(data).digest('hex')
fs.mkdirSync(dir,{recursive:true})
if (process.argv[2] === '--extract') {
  assert(!fs.existsSync(source), 'Existing source directory preserved')
  assert.equal(hash(fs.readFileSync(archive)), 'dabd3d062f7c270090e3e91864f78149684589ac10fb5ded746f4697bfc21819')
  execFileSync(tools('jar'), ['xf',archive],{cwd:dir})
  console.log(source)
} else {
  assert.equal(process.argv[2], '--compile', 'Use --extract or --compile')
  assert(fs.existsSync(android), 'Missing Android SDK 37.2')
  const okio = path.join(dir, 'okio-1.17.3.jar')
  assert.equal(hash(fs.readFileSync(okio)), 'cb18daf3a208ae38ab9d82543ffb93e1f185e863c8a0e52cc372ffe3a58f5549')
  const files = fs.readdirSync(path.join(source,'src'),{recursive:true})
    .filter(x=>x.endsWith('.java')).sort().map(x=>'"src/'+x.replaceAll('\\','/')+'"')
  assert(files.length, 'No sources')
  const list = path.join(dir,'sources.txt')
  fs.writeFileSync(list, files.join('\n'))
  // A fresh directory avoids silently retaining classes deleted by the user.
  const out = fs.mkdtempSync(classes + '-')
  execFileSync(tools('javac'), ['-encoding','UTF-8','-source','8','-target','8',
    '-classpath',[android,okio].join(path.delimiter),'-d',out,'@'+list], {cwd:source,stdio:'inherit'})
  const jar = path.join(dir,'jaudiotagger.jar')
  execFileSync(tools('jar'), ['cf',jar,'-C',out,'.'],{stdio:'inherit'})
  console.log(jar)
}
