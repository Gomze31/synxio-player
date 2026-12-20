"""Render the production composables with the existing isolated Robolectric fixtures."""
from pathlib import Path
import os
import tempfile
from html import escape
from common import ROOT, gradle, require

LABELS = {
    'home':'Accueil', 'player':'Lecteur', 'lyrics':'Paroles', 'library':'Bibliothèque',
    'album':'Album', 'search':'Recherche', 'queue':'File d’attente', 'playlists':'Playlists',
    'books':'Livres audio', 'songs':'Titres', 'artists':'Artistes', 'genres':'Genres',
    'search-idle':'Explorer', 'folders':'Dossiers', 'history':'Historique', 'stats':'Statistiques',
    'you':'Toi', 'equalizer':'Égaliseur', 'radios':'Radios', 'recents':'Ajouts récents',
    'settings':'Réglages', 'settings-appearance':'Apparence', 'settings-library':'Gestion de la bibliothèque',
    'settings-connections':'Connexions', 'settings-lyrics':'Réglages des paroles', 'settings-privacy':'Confidentialité',
    'settings-playback':'Réglages de lecture', 'settings-sound':'Son', 'tags':'Métadonnées',
    'tablet':'Accueil sur tablette', 'split':'Lecteur sur tablette', 'large':'Texte agrandi',
    'compact':'Petit écran', 'flow':'Sélection Flow', 'collection':'Sélections personnelles',
    'player-paused':'En pause', 'quick-player':'Ajout rapide', 'watch':'Montre', 'watch-ambient':'Montre au repos',
    'watch-launch':'Lancement sur montre', 'watch-wide':'Grande montre', 'watch-offline':'Montre hors ligne',
    'alarms':'Alarmes', 'backup':'Sauvegarde', 'advanced':'Recherche avancée', 'drive':'Conduite',
    'duplicates':'Doublons', 'natural':'Création de playlist', 'recap':'Bilan', 'rules':'Règles de playlist',
    'party':'Soirée', 'repair':'Réparation', 'run':'Course', 'download':'Téléchargement',
    'trim':'Découpe', 'update-offer':'Mise à jour', 'update-progress':'Progression',
    'welcome':'Bienvenue', 'denied':'Autorisation', 'about':'À propos', 'components':'Composants',
    'empty':'État vide', 'loading':'Chargement', 'error':'Erreur',
}


def index(folder):
    photos = sorted((folder/'fr').glob('*.png'))
    require(photos, 'Aucune capture')
    tiles = []
    for key, title in LABELS.items():
        for photo in photos:
            if photo.stem.rsplit('-', 1)[0] != key:
                continue
            mode = 'Clair' if photo.stem.endswith('-light') else 'Sombre'
            group = 'Montre' if key.startswith('watch') else 'Tablette' if key in ['tablet','split'] else mode
            tiles.append(f'<a href="fr/{photo.name}" data-group="{group}"><img loading="lazy" '
                         f'src="fr/{photo.name}" alt="{escape(title)}"><b>{escape(title)}</b><small>{mode}</small></a>')
    require(len(tiles) == len(photos), 'Libellé de capture absent')
    (folder/'index.html').write_text("""<!doctype html><html lang="fr"><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1"><title>Synxio Player · Aurora</title>
<style>
*{box-sizing:border-box}body{margin:0 auto;padding:4vw;max-width:1550px;background:#090b12;color:#f4f4fa;font:16px system-ui}
h1{font-size:clamp(36px,6vw,82px);letter-spacing:-.05em;margin:.1em 0}span{color:#22d3ee}
nav{display:flex;flex-wrap:wrap;gap:8px;margin:32px 0}
button{color:inherit;background:#171923;border:none;padding:14px 20px;font:inherit;border-radius:32px;cursor:pointer}
button[aria-pressed=true]{background:#22d3ee;color:#090b12}
main{display:grid;grid-template-columns:repeat(auto-fill,minmax(min(240px,100%),1fr));gap:36px 22px}
a{color:inherit;text-decoration:none}a:hover b{color:#22d3ee}
img{display:block;width:100%;border-radius:18px;border:1px solid #303344;margin-bottom:12px}
p,small{color:#babed1}small{display:block;margin-top:3px}
@media(min-width:650px){a[data-group=Tablette]{grid-column:span 2}}
</style><header><span>SYNXIO PLAYER</span><h1>Aurora</h1>
<p>Rendus Android avec bibliothèque de démonstration. Sélectionnez une capture pour l’ouvrir en pleine taille.</p>
<nav aria-label="Filtrer les captures"></nav></header><main>""" + '\n'.join(tiles) + """
</main><script>
const nav=document.querySelector('nav')
for(const group of ['Tout','Sombre','Clair','Tablette','Montre']){
 const b=document.createElement('button')
 b.textContent=group
 b.setAttribute('aria-pressed',group==='Tout')
 b.onclick=()=>{
  for(const item of document.querySelectorAll('a'))item.hidden=group!=='Tout'&&item.dataset.group!==group
  for(const button of nav.children)button.setAttribute('aria-pressed',button===b)
 }
 nav.append(b)
}
</script></html>""", encoding='utf-8')


def gallery():
    output = ROOT/'dist/aurora'
    output.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=output) as temp:
        os.environ['SYNXIO_GALLERY'] = temp
        gradle('-Psynxio.screenshots=true', ':app:testGithubDebugUnitTest',
               '--tests', '*ShowcaseScreenshotsFrTest*', '--tests', '*ShowcaseScreenshotsStoreTest*',
               ':wear:testDebugUnitTest', '--tests', '*WatchShowcaseTest*')
        folder = Path(temp)
        index(folder)
        (output/'fr').mkdir(exist_ok=True)
        for file in (folder/'fr').glob('*.png'):
            file.replace(output/'fr'/file.name)
        (folder/'index.html').replace(output/'index.html')
    print(output/'index.html')
