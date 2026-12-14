// Run after the signatureInventory tasks. Node 20+, no tokens or project credentials.
const fs = require('node:fs')
const path = require('node:path')
const home = process.env.GRADLE_USER_HOME || path.join(require('node:os').homedir(), '.gradle')
const cache = path.join(home, 'caches/modules-2/files-2.1')
const reports = 'build/reports/dependencies'
const variants = { githubRelease: 'githubRelease', playRelease: 'playRelease', wearRelease: 'release' }
const entries = Object.entries(variants).flatMap(([variant, name]) =>
  fs.readFileSync(path.join(reports, name + 'RuntimeClasspath.txt'), 'utf8')
    .trim().split(/\r?\n/).filter(Boolean).map(id => [variant, id]))
// In CI, compare the exact resolved coordinates without depending on external POM availability.
if (process.argv.includes('--check')) {
  const csv = fs.readFileSync('docs/dependencies-8.1.0.csv','utf8').trim().split(/\r?\n/).slice(1)
  const expected = csv.map(line => {
    const row = line.match(/^"([^"]+)","([^"]+)","([^"]+)","https:\/\/[^"]+"$/)
    if (!row) throw Error('Invalid or incomplete license record')
    return [row[1],row[2]]
  })
  require('node:assert/strict').deepEqual(entries, expected, 'Review and regenerate docs/dependencies-8.1.0.csv')
  for (const [variant, id] of entries) {
    if (variant !== 'githubRelease' && id.startsWith('io.github.junkfood02.youtubedl-android:')) {
      throw Error('Unexpected GitHub-only dependency in ' + variant)
    }
  }
  console.log(entries.length, 'production dependency records match')
  process.exit(0)
}
const coords = [...new Set(entries.map(row => row[1]))]
const resolved = new Map()
const field = (xml, tag) => xml.match(new RegExp('<' + tag + '>([^<]+)</' + tag + '>'))?.[1].trim()
async function license(id, depth = 0) {
  if (depth > 4 || !/^[\w.-]+:[\w.-]+:[\w.-]+$/.test(id)) throw Error('Invalid POM reference ' + id)
  const [group, name, version] = id.split(':')
  const base = /^(androidx\.|com\.android\.|com\.google\.(android|mlkit|firebase))/.test(group)
    ? 'https://dl.google.com/dl/android/maven2'
    : group === 'com.github.Adonai' ? 'https://jitpack.io' : 'https://repo.maven.apache.org/maven2'
  const filename = name + '-' + version + '.pom'
  const url = [base, group.replaceAll('.', '/'), name, version, filename].join('/')
  const dir = path.join(cache, group, name, version)
  const local = fs.existsSync(dir) && fs.readdirSync(dir).sort().map(hash => path.join(dir, hash, filename)).find(f => fs.existsSync(f))
  let xml
  if (local) xml = fs.readFileSync(local, 'utf8')
  else {
    const response = await fetch(url, { signal: AbortSignal.timeout(20000) })
    if (!response.ok) throw Error(response.status + ' ' + url)
    xml = await response.text()
  }
  xml = xml.replace(/<!--[\s\S]*?-->/g, '')
  const block = xml.match(/<licenses>([\s\S]*?)<\/licenses>/)?.[1]
  const labels = [...(block || '').matchAll(/<license>([\s\S]*?)<\/license>/g)]
    .map(match => field(match[1], 'name')).filter(Boolean).join(' / ').replace(/\s+/g,' ')
  if (labels && !labels.includes('$') && !/^[=+@-]/.test(labels)) return [labels, url]
  const parent = xml.match(/<parent>([\s\S]*?)<\/parent>/)?.[1]
  if (!block && parent) return license(['groupId','artifactId','version'].map(tag => field(parent, tag)).join(':'), depth + 1)
  throw Error('Review POM ' + url)
}
async function worker() {
  while (coords.length) {
    const id = coords.pop()
    try { resolved.set(id, await license(id)) }
    catch (e) { console.error(id, e.message); process.exitCode = 1 }
  }
}
Promise.all(Array.from({length: 5}, worker)).then(() => {
  console.log(entries.length, 'entries,', resolved.size, 'coordinates verified')
  if (process.exitCode) return
  const rows = [['Variante','Composant','LicenceDeclaree','Source'], ...entries.map(([v,id]) => [v,id,...resolved.get(id)])]
  const csv = rows.map(row => row.map(s => '"' + s.replaceAll('"','""') + '"').join(',')).join('\n') + '\n'
  fs.writeFileSync(path.join(reports, 'licenses.csv'), '\uFEFF' + csv)
})
