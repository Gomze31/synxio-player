"""Release gates for the local GitHub APK set, Wear and the Play bundle."""
import json
from pathlib import Path
import shutil
import xml.etree.ElementTree as ET
import zipfile

from common import ABIS, BUILD, CACHE, REPO, ROOT, clean_source, gh, git, gradle, output, require, run, sha
from native_tools import compile_native
from quality import quality
from remote import remote_sign, remove_transfer
from signing import PACKAGES, sign, verify_apk, verify_signed
from versioning import read_version, rank


def bundle_check(file, version, code):
    jar = CACHE.parent/'bundletool-all-1.18.3.jar'
    jar.parent.mkdir(exist_ok=True, parents=True)
    checksum = 'a099cfa1543f55593bc2ed16a70a7c67fe54b1747bb7301f37fdfd6d91028e29'
    if not jar.exists() or sha(jar) != checksum:
        temp = jar.with_suffix('.part')
        run('curl', '-fsSL', '--proto', '=https', '--proto-redir', '=https', '--retry', '3',
            '-o', temp, 'https://github.com/google/bundletool/releases/download/1.18.3/'+jar.name)
        require(sha(temp) == checksum, 'bundletool non conforme')
        temp.replace(jar)
    run('java', '-jar', jar, 'validate', '--bundle='+str(file))
    manifest = ET.fromstring(output('java', '-jar', jar, 'dump', 'manifest', '--bundle='+str(file)))
    android = '{http://schemas.android.com/apk/res/android}'
    require(manifest.get('package') == 'fr.synxio.player' and
            manifest.get(android+'versionName') == version and
            manifest.get(android+'versionCode') == str(code), 'Version incorrecte dans le bundle')


def compile_packages(target, version, code):
    unsigned = '-Psynxio.unsigned=true'
    gradle(unsigned, ':app:assembleGithubRelease', ':wear:assembleRelease')
    # ABI splits must not be enabled while producing the bundle.
    gradle(unsigned, ':app:bundlePlayRelease')
    target.mkdir(parents=True, exist_ok=True)
    for abi in ('universal', *ABIS):
        shutil.copyfile(f'app/build/outputs/apk/github/release/app-github-{abi}-release-unsigned.apk',
                        target/(abi+'.apk'))
    shutil.copyfile('wear/build/outputs/apk/release/wear-release-unsigned.apk', target/'wear.apk')
    shutil.copyfile('app/build/outputs/bundle/playRelease/app-play-release.aab', target/'play.aab')
    for name in PACKAGES:
        if name.endswith('.apk'):
            verify_apk(target/name, name, version, code, signed=False)
    bundle_check(target/'play.aab', version, code)
    run('java', 'scripts/CheckNotices.java', 'github', *(target/name for name in PACKAGES[:-2]))
    run('java', 'scripts/CheckNotices.java', 'play', target/'play.aab')


def archive_names(revision):
    return [f'synxio-{revision}-source.zip', 'synxio-native-source.zip', 'synxio-ffmpeg-source.zip']


def names(version):
    tag = 'v'+version
    files = {f'synxio-player-{tag}.apk':'universal.apk',
             f'synxio-player-universal-{tag}.apk':'universal.apk',
             f'synxio-player-wear-{tag}.apk':'wear.apk'}
    files.update({f'synxio-player-{tag}-{abi}.apk':abi+'.apk' for abi in ABIS})
    return files


def release_title(version, notes):
    base = 'Synxio Player '+version
    heading = notes.read_text(encoding='utf-8').splitlines()[0].removeprefix('# ')
    return heading if heading.startswith(base+' — ') else base


def screenshots(version, public):
    """Ship the tagged gallery only when explicitly linked from this version's notes."""
    notes = Path('docs/release-notes')/f'v{version}.md'
    name = f'synxio-player-v{version}-screenshots.zip'
    if not notes.is_file() or name not in notes.read_text(encoding='utf-8'):
        return []
    root = Path('site/assets/screens')
    index = root/'index.html'
    html = index.read_text(encoding='utf-8')
    pages = sorted((root/'fr').glob('*.png'))
    tracked = set(git('ls-files', '--', 'site/assets/screens/fr/*.png', 'site/assets/screens/index.html').splitlines())
    require(tracked == {p.as_posix() for p in [index, *pages]}, 'Galerie différente du dépôt')
    require(pages and len(pages) == html.count('<img '), 'Galerie incomplète')
    output = public/name
    with zipfile.ZipFile(output, 'w') as archive:
        for page in [index, *pages]:
            relative = page.relative_to(root).as_posix()
            data = page.read_bytes()
            if page != index:
                require(f'src="{relative}"' in html and data.startswith(b'\x89PNG\r\n\x1a\n'),
                        'Capture invalide '+relative)
            # Fixed ZIP metadata keeps the checksum identical on retry.
            archive.writestr(zipfile.ZipInfo(relative), data)
    with zipfile.ZipFile(output) as archive:
        require(archive.testzip() is None, 'Archive des captures invalide')
    return [output]


def release_folder(version, revision):
    return ROOT/'dist'/('v'+version)/revision[:12]


def build_release(mode, signer, resume=False):
    revision = clean_source()
    version, code = read_version()
    folder = release_folder(version, revision)
    folder.mkdir(parents=True, exist_ok=True)
    source = folder/'unsigned'
    signed = folder/'signed'
    receipts = folder/'verified.json'
    inputs = [source/name for name in PACKAGES] + [folder/name for name in archive_names(revision)]
    if not resume:
        require(not (folder/'transfer.json').exists(), 'Transfert en attente. Utiliser Resume.')
        receipts.unlink(missing_ok=True)
        cache = compile_native()
        quality()
        compile_packages(source, version, code)
        run('node', 'scripts/prepare-distribution.cjs', 'github', cache)
        for name in archive_names(revision):
            item = BUILD/'distribution/github'/name
            with zipfile.ZipFile(item) as archive:
                require(archive.testzip() is None, 'Archive invalide '+name)
            shutil.copyfile(item, folder/name)
        require(clean_source() == revision, 'Les sources ont changé pendant les contrôles')
        receipts.write_text(json.dumps({f.name:sha(f) for f in inputs}, indent=2))
    require(receipts.is_file() and json.loads(receipts.read_text()) == {f.name:sha(f) for f in inputs},
            'Lot modifié ou contrôles incomplets. Refaire Package.')
    if mode == 'package':
        print('Paquets contrôlés NON SIGNÉS', source)
        return
    if not resume or not all((signed/n).is_file() for n in PACKAGES):
        require(not git('tag','--list','v'+version), 'Ne pas signer une version déjà étiquetée.')
        if signer == 'github':
            check_remote()
            require(clean_source() == revision, 'Sources changed')
            git('push', 'origin', 'main')
            remote_sign(folder, revision)
        else:
            keys = Path.home()/'synxio-keys'
            sign(source, signed, keys/'synxio-release-2.jks', keys/'synxio.lineage')
    verify_signed(source, signed, version, code)
    remove_transfer(folder)
    public = folder/'github'
    public.mkdir(exist_ok=True)
    files = names(version)
    for dest, name in files.items():
        shutil.copyfile(signed/name, public/dest)
    for name in archive_names(revision):
        shutil.copyfile(folder/name, public/name)
    paths = [public/n for n in [*files, *archive_names(revision)]]
    paths.extend(screenshots(version, public))
    sums = public/'SHA256SUMS.txt'
    sums.write_text(''.join(f'{sha(p)}  {p.name}\n' for p in paths), encoding='ascii', newline='\n')
    print('APK signés et sources', public, 'Bundle Play', signed/'play.aab')
    if mode == 'publish':
        require(clean_source() == revision, 'La révision a changé')
        publish(version, code, revision, [*paths, sums])


def check_remote():
    require(git('branch', '--show-current') == 'main', 'Publication depuis main uniquement')
    require(git('remote', 'get-url', '--push', 'origin') in
            [f'https://github.com/{REPO}.git', f'git@github.com:{REPO}.git'], 'Dépôt inattendu')


def publish(version, code, revision, files):
    tag = 'v'+version
    notes = Path('docs/release-notes')/(tag+'.md')
    require(notes.is_file() and notes.read_text(encoding='utf-8').strip(), 'Notes absentes')
    check_remote()
    git('fetch', 'origin', 'main', '--tags')
    git('merge-base', '--is-ancestor', 'origin/main', revision)
    from versioning import PATTERN
    tags = git('tag', '--list', 'v[0-9]*').splitlines()
    known = [t for t in tags if t != tag and PATTERN.fullmatch(t[1:])]
    require(known, 'Historique des versions absent')
    prior = max(known, key=lambda t: rank(t[1:]))
    require(rank(version) > rank(prior[1:]), 'Version non croissante devant '+prior)
    require(code > read_version(git('show', prior+':gradle.properties'))[1], 'versionCode déjà utilisé')
    if git('tag', '--list', tag):
        require(git('rev-list', '-1', tag) == revision, 'Ne jamais déplacer un tag publié')
    else:
        git('tag', '-a', tag, '-m', 'Synxio Player '+version, revision)
    git('push', '--atomic', 'origin', 'main', 'refs/tags/'+tag)
    stable = '-' not in version
    releases = json.loads(gh('release', 'list', '--limit', '100', '--json', 'tagName,isDraft'))
    if not any(r['tagName'] == tag for r in releases):
        gh('release', 'create', tag, '--verify-tag', '--draft', '--title', release_title(version, notes),
           '--notes-file', notes, *([] if stable else ['--prerelease']))

    def status():
        data = json.loads(gh('release', 'view', tag, '--json', 'assets,isDraft,isPrerelease,body'))
        require(data['isDraft'] and data['isPrerelease'] != stable, 'État de publication inattendu')
        require(data['body'].strip().replace('\r','') == notes.read_text(encoding='utf-8').strip(),
                'Notes du brouillon différentes')
        return {a['name']:a['digest'] for a in data['assets']}

    expected = {p.name:'sha256:'+sha(p) for p in files}
    existing = status()
    require(existing.items() <= expected.items(), 'Brouillon différent, ne pas écraser')
    for file in files:  # universal first for old clients
        if file.name not in existing:
            gh('release', 'upload', tag, file)
    require(status() == expected, 'Empreintes GitHub invalides, brouillon conservé')
    print(gh('release', 'edit', tag, '--draft=false', '--latest='+str(stable).lower()))
    final = json.loads(gh('release','view',tag,'--json','assets,isDraft,isPrerelease'))
    require(not final['isDraft'] and final['isPrerelease'] != stable and
            {a['name']:a['digest'] for a in final['assets']} == expected, 'Contrôler la publication distante')
