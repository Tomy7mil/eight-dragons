# Eight Dragons

Source code of an unofficial mod for Minecraft 26.4.1 (NeoForge 26.4.1.4-beta): dragons of eight elements, magic, heroes, kingdoms, gods, dungeons, and a story with an ending.

The complete manual is in Spanish: [README.es.md](README.es.md). It tells how the story ends.

## This is a modified version of other people's work

Five of the twenty-one projects here are changed versions of these mods. Their authors have no part in this version; please do not report its problems to them.

| Folder | Original | Licence |
|---|---|---|
| `iceandfire` | [Ice and Fire: Community Edition](https://github.com/IAFEnvoy/IceAndFire-CE) 2.2.3, by IAFEnvoy and contributors, a fork of Ice and Fire by Alexthe666 and TheBv | LGPL-3.0 |
| `uranus`, `jupiter` | [Uranus](https://github.com/IAFEnvoy/Uranus) and [Jupiter](https://github.com/IAFEnvoy/Jupiter), by IAFEnvoy | LGPL-3.0 |
| `spartanweaponry` | Spartan Weaponry, by ObliviousSpartan, ideas and art by xwerffx; from the [port by Oculifelis](https://github.com/Oculifelis/SpartanWeaponryUnofficial-26.1.2), after the one by Mai-xiyu | Apache 2.0 |
| `spartanfire` | Spartan Weaponry: Ice and Fire, by KreloX, textures by ChoglixVT; from the [port by Mai-xiyu](https://github.com/Mai-xiyu/spartanfire-neoforge-1.21.1) | MIT |

**Main changes to them (December 2026):** moved to Minecraft 26.4.1, five more dragon elements, weapons redrawn at 32x32 with animations, two-handed weapons, new behaviour of dragons, English and Spanish texts.

The other sixteen projects are our own, Copyright (c) 2026 Tomy7mil, LGPL-3.0 or later. Each folder has its `LICENSE`. All credits are in [`tools/bundle/licencias/AVISO.txt`](tools/bundle/licencias/AVISO.txt), in Spanish and in English.

## Build

You need JDK 25.

```bash
./build-all.sh
```

```bash
python3 tools/bundle/bundle.py 31.1.0 out
```

The first command builds every project, in the order in which they need each other. The second one puts them into a single jar.

## Run

Put the jar into `mods` together with [Curios](https://www.curseforge.com/minecraft/mc-mods/curios). JEI is recommended.

*Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.*
