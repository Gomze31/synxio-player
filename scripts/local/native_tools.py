"""FFmpeg builds survive Gradle clean. Nothing is signed here."""
from concurrent.futures import ThreadPoolExecutor
import hashlib
from pathlib import Path
import shutil
import tempfile
import subprocess
import os


from common import ABIS, CACHE, BUILD, ROOT, run


def fingerprint():
    names = ['build.sh', 'sources.sh', 'binaries.sha256', 'SHA256SUMS', 'Dockerfile', 'stage.cjs']
    return hashlib.sha256(b''.join((ROOT/'native'/n).read_bytes() for n in names)).hexdigest()


def compile_native(force=False):
    key = fingerprint()
    folder = CACHE / key
    folder.mkdir(parents=True, exist_ok=True)
    missing = [abi for abi in ABIS if force or not (folder/abi/(abi+'.tar.xz')).is_file()]
    if missing:
        if os.name == 'nt' and subprocess.run(['docker', 'info'], capture_output=True).returncode:
            run('docker', 'desktop', 'start')
        image = 'synxio-player-ndk:r29'
        run('docker', 'build', '-t', image, 'native')

        def compile_one(abi):
            with tempfile.TemporaryDirectory(dir=CACHE) as tmp:
                run('docker', 'run', '--rm', '--cpus=5', '-e', 'JOBS=5',
                    '--mount', f'type=bind,source={ROOT / "native"},target=/work/native,readonly',
                    '--mount', f'type=bind,source={tmp},target=/work/build/native', image, abi)
                result = folder/abi
                # Update the archive last. An interrupted build must never become a valid cache hit.
                result.mkdir(exist_ok=True)
                name = abi+'.tar.xz'
                shutil.copytree(Path(tmp)/abi, result, dirs_exist_ok=True,
                                ignore=shutil.ignore_patterns('bin', name))
                shutil.copyfile(Path(tmp)/abi/name, result/(name+'.part'))
                (result/(name+'.part')).replace(result/name)

        with ThreadPoolExecutor(max_workers=2) as pool:
            list(pool.map(compile_one, missing))
    run('node', 'native/stage.cjs', folder)
    (BUILD/'ffmpeg'/'.recipe').write_text(key)
    return folder


def prepare():
    marker = BUILD/'ffmpeg'/'.recipe'
    if not (marker.is_file() and marker.read_text() == fingerprint()
            and (marker.parent/'SHA256SUMS').is_file()
            and all((marker.parent/(a+'.tar.xz')).is_file() for a in ABIS)):
        compile_native()
