"""Puts all the mods of this repository into one jar, Eight Dragons, that NeoForge opens by itself: python3 bundle.py <version> <out folder>
The mods inside are the same as the loose ones, with their own ids: worlds and settings are not affected."""
import json, re, sys, zipfile
from pathlib import Path
R = Path(__file__).resolve().parents[2]
version, out = sys.argv[1], Path(sys.argv[2])
MODS = 'uranus jupiter iceandfire spartanweaponry spartanfire elements grimoires skills motion relics olympus arsenal dungeons packs heroes realms legends beasts deep aether thevoid'.split()
jars, about = [], []
for m in MODS:
    found = [f for f in (R / m / 'build/libs').glob('*.jar') if not re.search(r'-(sources|javadoc|all|api)\.jar$', f.name)]
    assert len(found) == 1, (m, found)
    f = found[0]
    with zipfile.ZipFile(f) as z:
        toml = z.read('META-INF/neoforge.mods.toml').decode()
        assert not any(n.startswith('META-INF/jarjar/') and n.endswith('.jar') for n in z.namelist()), m
    id = re.search(r'^\s*modId\s*=\s*"([^"]+)"', toml[toml.index('[[mods]]'):], re.M)[1]
    v = re.search(r'^\s*version\s*=\s*"([^"]+)"', toml[toml.index('[[mods]]'):], re.M)[1]
    if '$' in v: v = '1.0.0'
    jars.append((f, id, v))
meta = {'jars': [{'identifier': {'group': 'worldofdragons', 'artifact': id}, 'version': {'range': f'[{v},)', 'artifactVersion': v}, 'path': f'META-INF/jarjar/{f.name}', 'isObfuscated': False} for f, id, v in jars]}
toml = f'''modLoader = "javafml"
loaderVersion = "[4,)"
license = "LGPL-3.0-or-later; see licencias/"

[[mods]]
modId = "world_of_dragons"
version = "{version}"
displayName = "Eight Dragons"
authors = "Tomy7mil"
credits = "Ice and Fire: Alexthe666, TheBv. Community Edition, Uranus, Jupiter: IAFEnvoy. Spartan Weaponry: ObliviousSpartan, xwerffx. Spartan Weaponry: Ice and Fire: KreloX, ChoglixVT. Ports: Mai-xiyu, Oculifelis. Modified, unofficial."
description = \'\'\'
Dragones, magia, reliquias, mazmorras, dioses, héroes y reinos en un solo mod.
Dragons, magic, relics, dungeons, gods, heroes and realms in one mod.
\'\'\'
bannerFile = "logo.png"
'''
deps = [('neoforge', '[26.4.1.4-beta,)'), ('minecraft', '[26.4.1,26.5)'), ('curios', '[18.0.0-beta,)')]
for id, r in deps: toml += f'\n[[dependencies.world_of_dragons]]\nmodId = "{id}"\ntype = "required"\nversionRange = "{r}"\nordering = "NONE"\nside = "BOTH"\n'
out.mkdir(parents=True, exist_ok=True)
target = out / f'eight_dragons-26.4.1-{version}.jar'
with zipfile.ZipFile(target, 'w', zipfile.ZIP_DEFLATED) as z:
    z.writestr('META-INF/MANIFEST.MF', 'Manifest-Version: 1.0\nImplementation-Title: Eight Dragons\n')
    z.writestr('META-INF/neoforge.mods.toml', toml)
    z.writestr('META-INF/jarjar/metadata.json', json.dumps(meta, indent=2))
    z.writestr('pack.mcmeta', json.dumps({'pack': {'description': 'Eight Dragons', 'min_format': 90, 'max_format': 9999}}))
    logo = Path(__file__).with_name('logo.png')
    if logo.exists(): z.write(logo, 'logo.png')
    for name in ('LICENSE', 'LICENSE.md', 'NOTICE.md', 'README.md'):
        if (R / name).exists(): z.write(R / name, name)
    # whoever gets the file gets the licence of every part with it
    for f in sorted(Path(__file__).with_name('licencias').glob('*.txt')): z.write(f, f'licencias/{f.name}')
    for m in MODS: z.write(R / m / 'LICENSE', f'licencias/{m}.txt')
    for f, _, _ in jars: z.write(f, f'META-INF/jarjar/{f.name}', zipfile.ZIP_STORED)
print(target, len(jars), 'mods', target.stat().st_size // 1048576, 'MB', [j[1:] for j in jars])
