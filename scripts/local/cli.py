"""Entry point for Windows. No automatic release on git push."""
import argparse
import os
import shutil
import subprocess
import sys
import time

from common import ABIS, ROOT, clean_source, git, gradle, require, run, sdk, tool
from native_tools import prepare, compile_native
from quality import quality
from delivery import build_release
from versioning import bump_version, read_version


def doctor():
    require(sys.version_info >= (3, 11), 'Python 3.11+ requis')
    for cmd in ('git', 'gh', 'node', 'java', 'jarsigner', 'docker', 'tar', 'curl'):
        print(cmd, shutil.which(cmd) or 'absent')
    require((sdk()/'platforms/android-37.2/android.jar').is_file(), 'SDK 37.2 manquant')
    print('SDK', sdk(), 'Build Tools', tool('apksigner').parent)
    run('java', '-version')
    run('gh', 'auth', 'status', '--active', '--hostname', 'github.com', stdout=subprocess.DEVNULL)
    print('Version', read_version(), 'CPU logiques', os.cpu_count())
    keys = ROOT.home()/'synxio-keys'
    print('Clé et lignée présentes (mot de passe non testé)' if all((keys/f).is_file()
          for f in ('synxio-release-2.jks','synxio.lineage')) else 'Clé locale ou lignée absente')


def main():
    parser = argparse.ArgumentParser(description='Synxio Player Windows')
    parser.add_argument('mode', type=str.lower, choices=['doctor','fast','dev','clean','test','native',
                        'package','release','publish','resume','version','benchmark','gallery'])
    parser.add_argument('--abi', choices=(*ABIS, 'universal'), default='arm64-v8a')
    parser.add_argument('--module', choices=['app','wear','all','play'], default='app')
    parser.add_argument('--bump', choices=['auto','patch','minor','major'])
    parser.add_argument('--channel', choices=['stable','beta','dev'])
    parser.add_argument('--notes')
    parser.add_argument('--signer', choices=['local','github'], default='local')
    parser.add_argument('--publish', action='store_true', help='Resume uniquement')
    args = parser.parse_args()
    mode = args.mode
    require(not args.publish or mode == 'resume', '--publish réservé à Resume')
    require(not (args.bump or args.notes or args.channel) or mode in ('version','publish','release'),
            'Options de version réservées à Version, Release et Publish')
    if mode == 'doctor':
        return doctor()
    if mode == 'native':
        return compile_native(force=True)
    if mode == 'gallery':
        from gallery import gallery
        prepare()
        return gallery()
    if mode == 'test':
        prepare()
        return quality()
    if mode == 'benchmark':
        prepare()
        return run(sys.executable, 'scripts/local/benchmark.py')
    if mode in ('fast','dev','clean'):
        module = args.module
        if mode == 'clean':
            gradle(':app:clean', ':wear:clean', ':wear-protocol:clean', ':synxio-design:clean')
            module = 'all'
        if module in ('all','app'):
            prepare()
        tasks = {'app':[':app:assembleGithubDebug'], 'wear':[':wear:assembleDebug'],
                 'play':[':app:assemblePlayDebug'],
                 'all':[':app:assembleGithubDebug', ':app:assemblePlayDebug', ':wear:assembleDebug']}[module]
        if mode == 'fast' and module != 'wear' and args.abi != 'universal':
            tasks.append('-Psynxio.debugAbi='+args.abi)
        gradle(*tasks, rebuild=mode == 'clean')
        for task in tasks:
            if task.startswith(':'):
                if task == ':app:assembleGithubDebug':
                    destination = ROOT/'dist/local'
                    destination.mkdir(parents=True, exist_ok=True)
                    abi = args.abi if mode == 'fast' else 'universal'
                    apk = destination/f'synxio-{abi}-debug.apk'
                    shutil.copyfile(ROOT/'app/build/outputs/apk/github/debug/app-github-debug.apk', apk)
                    print(apk)
                else:
                    print(ROOT/task.split(':')[1]/'build/outputs/apk')
        return
    clean_source()
    current = read_version()[0]
    channel = current.partition('-')[2].partition('.')[0] or 'stable'
    tagged = git('tag','--list','v'+current)
    auto = mode == 'publish' and (tagged or channel != (args.channel or 'stable'))
    if mode == 'version' or args.bump or auto or (args.channel and args.channel != channel):
        name = bump_version(args.bump or 'auto', args.channel or 'stable', args.notes)
        print('Version préparée', name)
        if mode == 'version':
            return
    elif args.notes:
        raise RuntimeError('Utiliser --bump auto avec --notes pour créer une version.')
    if mode != 'package':
        require(not git('tag', '--list', 'v'+read_version()[0]) or mode == 'resume',
                'Version déjà utilisée. Passer --bump auto ou utiliser Resume.')
    if mode == 'resume':
        return build_release('publish' if args.publish else 'release', args.signer, resume=True)
    return build_release(mode, args.signer)


if __name__ == '__main__':
    start = time.perf_counter()
    try:
        main()
    except (RuntimeError, subprocess.CalledProcessError, OSError, ValueError) as error:
        print('Arrêt :', error, file=sys.stderr)
        sys.exit(1)
    finally:
        print(f'Durée {time.perf_counter()-start:.2f} s')
