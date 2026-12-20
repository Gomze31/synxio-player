"""One source of truth for Android versionCode and channel promotion."""
from datetime import date
from pathlib import Path
import re
from common import git, require, run

PROPS = Path('gradle.properties')
PATTERN = re.compile(r'(0|[1-9]\d{0,2})\.(0|[1-9]\d{0,2})\.(0|[1-9]\d{0,2})(?:-(dev|beta)\.([1-9]\d{0,4}))?', re.ASCII)


def rank(name):
    match = PATTERN.fullmatch(name)
    require(match, f'Version invalide {name}')
    major, minor, patch, channel, serial = match.groups()
    return int(major), int(minor), int(patch), {'dev': 0, 'beta': 1, None: 2}[channel], int(serial or 0)


def read_version(text=None):
    if text is None:
        text = PROPS.read_text(encoding='utf-8')
    props = dict(re.findall(r'^synxio\.version(Name|Code)=(\S+)$', text, re.M))
    rank(props['Name'])
    return props['Name'], int(props['Code'])


def next_version(current, bump, channel):
    major, minor, patch, stage, serial = rank(current)
    if bump == 'major':
        base = f'{major+1}.0.0'
    elif bump == 'minor':
        base = f'{major}.{minor+1}.0'
    elif bump == 'patch' or stage == 2:
        base = f'{major}.{minor}.{patch+1}'
    else:
        base = current.split('-')[0]
    name = base
    if channel != 'stable':
        n = serial + 1 if current.startswith(f'{base}-{channel}.') else 1
        name = f'{base}-{channel}.{n}'
    require(rank(name) > rank(current), 'Canal antérieur. Choisir un nouveau cycle avec --bump patch.')
    return name


def bump_version(bump, channel, notes=None):
    current, code = read_version()
    name = next_version(current, bump, channel)
    require(0 < code < 2100000000, 'versionCode Android hors plage')
    require(not git('tag', '--list', 'v'+name), 'Tag déjà utilisé')
    path = Path(f'docs/release-notes/v{name}.md')
    require(not path.exists(), f'{path} existe déjà')
    if notes:
        body = Path(notes).read_text(encoding='utf-8-sig').strip()
    else:
        base = git('describe', '--tags', '--abbrev=0', '--match', 'v[0-9]*')
        body = git('log', '--no-merges', '--pretty=format:- %s', base+'..HEAD')
    require(body, 'Aucune nouveauté. Fournir un fichier Markdown avec --notes.')
    change = Path('CHANGELOG.md')
    heading, rest = change.read_text(encoding='utf-8').split('\n', 1)
    content = PROPS.read_text(encoding='utf-8').replace('versionName='+current, 'versionName='+name)
    content = content.replace('versionCode='+str(code), 'versionCode='+str(code+1))
    path.write_text(f'# Synxio Player {name}\n\n{body}\n', encoding='utf-8')
    change.write_text((f'{heading}\n\n## {name} · {date.today()}\n\n{body}\n\n'+rest.lstrip()).rstrip()+'\n', encoding='utf-8')
    PROPS.write_text(content, encoding='utf-8')
    files = [PROPS, change, path]
    if channel == 'stable':
        for f in (Path('README.md'), Path('site/index.html')):
            text = f.read_text(encoding='utf-8')
            text = re.sub(r'docs/release-notes/v\d+\.\d+\.\d+\.md(?=\)\*\* —|">Nouveautés)', str(path.as_posix()), text)
            text = re.sub(r'(?<=\*\*\[Synxio Player )\d+\.\d+\.\d+', name, text)
            text = re.sub(r'Nouveautés de la \d+\.\d+', f'Nouveautés de la {major_minor(name)}', text)
            f.write_text(text, encoding='utf-8')
            files.append(f)
    git('add', '--', *files)
    git('diff', '--cached', '--check')
    run('node', 'scripts/verify-signature.cjs')
    git('commit', '-m', 'Synxio Player '+name, '--', *files)
    return name


def major_minor(name):
    return '.'.join(name.split('.')[:2])
