"""Common, fail-closed process and file handling. Python 3.11+."""
import hashlib
import os
from pathlib import Path
import subprocess

ROOT = Path(__file__).resolve().parents[2]
os.chdir(ROOT)
BUILD = ROOT / 'build'
CACHE = Path(os.environ.get('LOCALAPPDATA', Path.home() / '.cache')) / 'SynxioPlayer' / 'native'
REPO = 'Gomze31/synxio-player'
ABIS = ('arm64-v8a', 'armeabi-v7a', 'x86', 'x86_64')
PIN = 'fdec0635fbf76f8629159098b52b1cc0c886c80ea29d83726429b96ffaebd39b'


def require(ok, message):
    if not ok:
        raise RuntimeError(message)


def run(*args, capture=False, env=None, **kw):
    cmd = [str(x) for x in args]
    proc = subprocess.run(cmd, check=True, env=env, text=True, encoding='utf-8', errors='replace',
                          stdout=subprocess.PIPE if capture else kw.pop("stdout", None), **kw)
    return proc.stdout.strip() if capture else None


def output(*args):
    return run(*args, capture=True)


def git(*args):
    return output('git', *args)


def gh(*args):
    return output('gh', *args, '--repo', REPO)


def sha(path):
    with open(path, 'rb') as f:
        return hashlib.file_digest(f, 'sha256').hexdigest()


def sdk():
    settings = ROOT / 'local.properties'
    if settings.exists():
        for line in settings.read_text().splitlines():
            if line.startswith('sdk.dir='):
                return Path(line.split('=', 1)[1].replace('\\:', ':').replace('\\\\', '\\'))
    return Path(os.environ.get('ANDROID_HOME', Path(os.getenv('LOCALAPPDATA', '')) / 'Android/Sdk'))


def tool(name):
    exe = name + ('.bat' if name == 'apksigner' else '.exe') if os.name == 'nt' else name
    versions = [d for d in (sdk() / 'build-tools').iterdir() if (d / exe).is_file()
                and all(part.isdigit() for part in d.name.split('.'))]
    require(versions, 'Android Build Tools manquants')
    return max(versions, key=lambda d: tuple(map(int, d.name.split('.')))) / exe


def gradle(*tasks, cache=True, rebuild=False):
    wrapper = ROOT / ('gradlew.bat' if os.name == 'nt' else 'gradlew')
    args = [wrapper, '--console=plain', '--configuration-cache' if cache else '--no-configuration-cache']
    if rebuild:
        args += ['--rerun-tasks', '--no-build-cache']
    run(*args, *tasks)


def clean_source():
    require(not git('status', '--porcelain', '--untracked-files=all'),
            'Enregistrer ou isoler les modifications avant une distribution.')
    require(not git('ls-files', '--deleted'), 'Fichiers suivis absents')
    return git('rev-parse', 'HEAD')
