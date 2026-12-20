import sys
from common import gradle, run


def quality():
    run('node', 'scripts/verify-signature.cjs')
    run(sys.executable, '-m', 'unittest', 'discover', '-s', 'scripts/local')
    gradle('-Psynxio.unsigned=true', '-I', 'scripts/release-inventory.gradle',
           ':app:signatureInventory', ':wear:signatureInventory', cache=False)
    run('node', 'scripts/audit-licenses.cjs', '--check')
    # Hilt regenerates Play sources while Lint reads the other variant's source roots.
    gradle(':app:testGithubDebugUnitTest', ':app:testPlayDebugUnitTest',
           ':wear:testDebugUnitTest', ':synxio-design:testDebugUnitTest', ':wear-protocol:test')
    gradle(':app:lintGithubDebug', ':app:lintPlayDebug', ':wear:lintDebug', ':synxio-design:lintDebug')
