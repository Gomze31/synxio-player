"""Optional manual signer. Unsigned inputs stay in a temporary GitHub draft."""
import json
import re
import time
import uuid
import zipfile

from common import REPO, gh, git, require, run, sha
from signing import PACKAGES


def remote_sign(folder, revision):
    source, target = folder/'unsigned', folder/'signed'
    remote = git('ls-remote', 'origin', 'refs/heads/main').split()[0]
    require(remote == revision, 'La signature de secours exige le commit local sur origin/main.')
    state = folder/'transfer.json'
    incoming = folder/'unsigned.zip'
    if not state.exists():
        transfer = 'sign-'+uuid.uuid4().hex
        with zipfile.ZipFile(incoming, 'w') as archive:
            for name in PACKAGES:
                archive.write(source/name, name)
        gh('release', 'create', transfer, '--draft', '--target', revision,
           '--title', transfer, '--notes', 'Lot technique temporaire. Ne pas publier.')
        state.write_text(json.dumps({'name':transfer, 'digest':sha(incoming)}))
    meta = json.loads(state.read_text())
    transfer = meta['name']
    require(re.fullmatch('sign-[a-f0-9]{32}', transfer) and sha(incoming) == meta['digest'],
            'Lot temporaire non conforme')
    draft = json.loads(gh('release', 'view', transfer, '--json', 'isDraft,assets,targetCommitish'))
    require(draft['isDraft'] and draft['targetCommitish'] == revision, 'Brouillon de signature invalide')
    assets = {x['name']: x['digest'] for x in draft['assets']}
    if 'unsigned.zip' not in assets:
        gh('release', 'upload', transfer, incoming)
    else:
        require(assets['unsigned.zip'] == 'sha256:'+meta['digest'], 'Lot différent sur le serveur')
    if 'signed.zip' not in assets:
        def jobs():
            rows = json.loads(gh('run', 'list', '--workflow', 'sign-only.yml', '--limit', '50',
                                 '--json', 'databaseId,displayTitle,status,conclusion,headSha'))
            return [r for r in rows if r['displayTitle'] == 'Signature '+transfer and r['headSha'] == revision]
        previous = jobs()
        if not previous or previous[0]['status'] == 'completed':
            gh('workflow', 'run', 'sign-only.yml', '--ref', 'main', '-f', 'transfer='+transfer,
               '-f', 'digest='+meta['digest'])
            for _ in range(24):
                time.sleep(5)
                current = jobs()
                if current and current[0] not in previous:
                    previous = current
                    break
            else:
                raise RuntimeError('Déclenchement non confirmé, reprendre avec Resume.')
        run('gh', 'run', 'watch', previous[0]['databaseId'], '--exit-status', '--compact',
            '--interval', '10', '--repo', REPO)
    gh('release', 'download', transfer, '--pattern', 'signed.zip', '--dir', folder, '--clobber')
    with zipfile.ZipFile(folder/'signed.zip') as archive:
        require(sorted(archive.namelist()) == sorted(PACKAGES), 'Retour du signataire incomplet')
        require(sum(x.file_size for x in archive.infolist()) < 1200000000, 'Taille excessive')
        archive.extractall(target)


def remove_transfer(folder):
    state = folder/'transfer.json'
    if not state.exists():
        return
    transfer = json.loads(state.read_text())['name']
    require(re.fullmatch('sign-[a-f0-9]{32}', transfer), 'Identifiant de transfert invalide')
    draft = json.loads(gh('release', 'view', transfer, '--json', 'isDraft,name,assets,databaseId'))
    require(draft['isDraft'] and draft['name'] == transfer and
            {a['name'] for a in draft['assets']} == {'unsigned.zip', 'signed.zip'},
            'Le brouillon technique a changé')
    run('gh', 'api', '--method', 'DELETE', f"repos/{REPO}/releases/{draft['databaseId']}")
    state.unlink()
