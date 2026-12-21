import json
import os
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch
import zipfile

from common import git
from delivery import names, publish, screenshots, release_title
from signing import payload
from versioning import bump_version, next_version, read_version, rank


class Pipeline(unittest.TestCase):
    def setUp(self):
        old = Path.cwd()
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.addCleanup(os.chdir, old)
        os.chdir(temp.name)

    def test_channels(self):
        order = ['8.4.0','8.4.1-dev.1','8.4.1-dev.2','8.4.1-beta.1','8.4.1-beta.2','8.4.1']
        for current, expected in zip(order, order[1:]):
            channel = expected.partition('-')[2].partition('.')[0] or 'stable'
            self.assertEqual(next_version(current, 'auto', channel), expected)
            self.assertLess(rank(current), rank(expected))
        self.assertEqual(next_version('8.4.0','minor','beta'), '8.5.0-beta.1')
        self.assertEqual(next_version('8.4.0','major','stable'), '9.0.0')
        with self.assertRaises(RuntimeError):
            next_version('8.4.1-beta.1','auto','dev')
        for bad in ['v1.0.0','8.0.1-alpha','2.1.1-dev.0','1.2.3-beta.100000','1.02.3']:
            with self.assertRaises(RuntimeError):
                rank(bad)

    def test_version_commit(self):
        git('init','-b','main')
        git('config','user.name','Local Test')
        git('config','user.email','test@example.invalid')
        git('config','commit.gpgsign','false')
        Path('docs/release-notes').mkdir(parents=True)
        Path('site').mkdir()
        Path('site/index.html').write_text('Nouveautés de la 8.4.0',encoding='utf-8')
        Path('README.md').write_text('**[Synxio Player 8.4.0](docs/release-notes/v8.4.0.md)** —',encoding='utf-8')
        Path('CHANGELOG.md').write_text('# Log\n')
        Path('gradle.properties').write_text('synxio.versionName=8.4.0\nsynxio.versionCode=17\n')
        git('add','.')
        git('commit','-m','Initial')
        git('tag','v8.4.0')
        git('commit','--allow-empty','-m','Lecture')
        with patch('versioning.run'):
            bump_version('minor', 'stable')
        self.assertEqual(('8.5.0',18),read_version())
        self.assertEqual('',git('status','--porcelain'))
        self.assertIn('Lecture',Path('docs/release-notes/v8.5.0.md').read_text(encoding='utf-8'))
        self.assertIn('v8.5.0.md',Path('README.md').read_text(encoding='utf-8'))
        self.assertEqual('Nouveautés de la 8.5.0', Path('site/index.html').read_text(encoding='utf-8'))

    def test_recovery_refuses_different_asset(self):
        files = [Path(name) for name in names('8.5.0')]
        self.assertEqual(files[0].name, 'synxio-player-v8.5.0.apk')
        for file in files:
            file.write_bytes(b'local')
        notes = Path('docs/release-notes/v8.5.0.md')
        notes.parent.mkdir(parents=True)
        notes.write_text('Notes')
        def fake_git(*args):
            if args[:2] == ('tag','--list') and args[2] == 'v[0-9]*':
                return 'v8.4.0'
            if args[0] == 'show':
                return 'synxio.versionName=8.4.0\nsynxio.versionCode=17'
            return ''
        data = {'isDraft': True, 'isPrerelease': False, 'body':'Notes',
                'assets':[{'name':files[0].name,'digest':'sha256:wrong'}]}
        with patch('delivery.git',side_effect=fake_git), patch('delivery.check_remote'), patch('delivery.gh') as api:
            api.side_effect = [json.dumps([{'tagName':'v8.5.0'}]),json.dumps(data)]
            with self.assertRaisesRegex(RuntimeError,'Brouillon différent'):
                publish('8.5.0',18,'revision',files)
            self.assertEqual(api.call_count,2)

    @patch('delivery.git', return_value='site/assets/screens/index.html\nsite/assets/screens/fr/a.png')
    def test_release_gallery(self, _git):
        notes = Path('docs/release-notes/v9.0.0.md')
        notes.parent.mkdir(parents=True)
        notes.write_text('# Synxio Player 9.0.0 — Aurora\nsynxio-player-v9.0.0-screenshots.zip', encoding='utf-8')
        self.assertEqual('Synxio Player 9.0.0 — Aurora', release_title('9.0.0', notes))
        root = Path('site/assets/screens')
        (root/'fr').mkdir(parents=True)
        (root/'index.html').write_text('<img src="fr/a.png">')
        with self.assertRaises(RuntimeError):
            screenshots('9.0.0', Path.cwd())
        (root/'fr/a.png').write_bytes(b'\x89PNG\r\n\x1a\n')
        first = screenshots('9.0.0', Path.cwd())[0].read_bytes()
        self.assertEqual(first, screenshots('9.0.0', Path.cwd())[0].read_bytes())
        self.assertEqual([], screenshots('9.0.1', Path.cwd()))

    def test_signed_payload_must_match(self):
        for name, value in [('initial',b'one'),('signed',b'one'),('changed',b'two')]:
            with zipfile.ZipFile(name, 'w') as archive:
                archive.writestr('classes.dex',value)
                if name != 'initial':
                    archive.writestr('META-INF/SYNXIO.RSA', b'signature')
        self.assertEqual(payload('initial'),payload('signed'))
        self.assertNotEqual(payload('initial'),payload('changed'))
