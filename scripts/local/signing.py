"""Sign outside Gradle. No passwords in files, arguments, or build caches."""
import getpass
import os
from pathlib import Path
import re
import zipfile

from common import ABIS, PIN, require, run, tool, output

PACKAGES = ['universal.apk', *(a+'.apk' for a in ABIS), 'wear.apk', 'play.aab']


def sign(source, target, key, lineage, alias='synxio', hosted=False):
    require(key.is_file() and lineage.is_file(), 'Clé et lignée officielles requises')
    env = os.environ.copy()
    if not hosted:
        require(os.isatty(0), 'Utiliser un terminal interactif pour la signature locale')
        env['KEYSTORE_PASSWORD'] = getpass.getpass('Mot de passe de la clé PKCS12 Synxio : ')
        env['KEY_PASSWORD'] = env['KEYSTORE_PASSWORD']
    require(env.get('KEYSTORE_PASSWORD') and env.get('KEY_PASSWORD'), 'Mot de passe absent')
    target.mkdir(exist_ok=True, parents=True)
    for name in PACKAGES:
        file = source / name
        dst = target / name
        if name.endswith('.aab'):
            run('jarsigner', '-keystore', key, '-storepass:env', 'KEYSTORE_PASSWORD',
                '-keypass:env', 'KEY_PASSWORD', '-signedjar', dst, file, alias, env=env)
        else:
            run(tool('apksigner'), 'sign', '--ks', key, '--ks-key-alias', alias,
                '--ks-pass', 'env:KEYSTORE_PASSWORD', '--key-pass', 'env:KEY_PASSWORD',
                '--lineage', lineage, '--min-sdk-version', '28', '--rotation-min-sdk-version', '28',
                '--v1-signing-enabled', 'false', '--v2-signing-enabled', 'false',
                '--v4-signing-enabled', 'false', '--out', dst, file, env=env)


def payload(path):
    import hashlib
    with zipfile.ZipFile(path) as archive:
        result = {}
        for entry in archive.infolist():
            if entry.is_dir() or re.fullmatch(r'META-INF/(MANIFEST.MF|[^/]+\.(SF|RSA|DSA|EC))',
                                               entry.filename, re.I):
                continue
            require(entry.filename not in result, 'Entrée ZIP en double')
            with archive.open(entry) as stream:
                result[entry.filename] = hashlib.file_digest(stream, 'sha256').digest()
        require(result, 'Paquet vide')
        return result


def verify_apk(path, name, version, code, signed=True):
    info = output(tool('aapt2'), 'dump', 'badging', path).splitlines()
    expected = f"package: name='fr.synxio.player' versionCode='{code}' versionName='{version}'"
    require(info[0].startswith(expected), f'Identité ou version invalide pour {path}')
    if name != 'wear.apk':
        arch = next(line for line in info if line.startswith('native-code:'))
        expected_abis = set(ABIS) if name == 'universal.apk' else {Path(name).stem}
        require(set(re.findall("'([^']+)'", arch)) == expected_abis, 'ABI incorrecte '+name)
    if signed:
        cert = output(tool('apksigner'), 'verify', '--verbose', '--print-certs', path)
        fingerprints = re.findall(r'certificate SHA-256 digest: ([0-9a-f]{64})', cert, re.I)
        require(fingerprints and fingerprints[0].lower() == PIN and
                re.search(r'Verified using v3 .*: true', cert), 'Certificat inattendu '+name)


def verify_signed(source, signed, version, code):
    for name in PACKAGES:
        file = signed/name
        require(payload(file) == payload(source/name), f'Contenu changé pendant la signature de {name}')
        if name.endswith('.apk'):
            verify_apk(file, name, version, code)
        else:
            run('java', 'scripts/local/CheckBundle.java', file, PIN)


if __name__ == '__main__':
    require(os.getenv('GITHUB_ACTIONS') == 'true', 'Utiliser synxio.ps1')
    keydir = Path(os.environ['RUNNER_TEMP'])
    sign(Path('incoming'), Path('signed'), keydir/'sign.jks', keydir/'sign.lineage',
         os.environ['KEY_ALIAS'], hosted=True)
