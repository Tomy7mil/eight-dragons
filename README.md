# Eight Dragons

![The eight dragons](gallery/01-the-eight-dragons.jpg)

Source code of an unofficial mod for Minecraft 26.4.1 (NeoForge 26.4.1.4-beta): dragons of eight elements, magic, heroes, kingdoms, gods, dungeons, and a story with an ending.

The complete manual is in Spanish: [README.es.md](README.es.md). It tells how the story ends.

## Gallery

| | |
|---|---|
| ![Water](gallery/02-water-dragon.jpg)<br>Water | ![Plant](gallery/03-plant-dragon.jpg)<br>Plant |
| ![Earth](gallery/04-earth-dragon.jpg)<br>Earth | ![Wind](gallery/05-wind-dragon.jpg)<br>Wind |
| ![Arcane](gallery/06-arcane-dragon.jpg)<br>Arcane | ![A rider over a kingdom](gallery/07-dragon-rider.jpg)<br>A rider over a kingdom |
| ![A walled kingdom](gallery/08-kingdom.jpg)<br>A walled kingdom | ![Its market](gallery/09-market.jpg)<br>Its market |
| ![The walls of Troy](gallery/10-walls-of-troy.jpg)<br>The walls of Troy | ![Mount Olympus](gallery/11-mount-olympus.jpg)<br>Mount Olympus |
| ![Zeus](gallery/12-zeus.jpg)<br>Zeus | ![Valhalla](gallery/13-valhalla.jpg)<br>Valhalla |
| ![A dungeon](gallery/14-dungeon.jpg)<br>A dungeon | ![A party in the tower](gallery/15-party-in-the-tower.jpg)<br>A party in the tower |
| ![Heavy, light and archer armour](gallery/16-armours.jpg)<br>Heavy, light and archer armour | ![Mages](gallery/17-mages.jpg)<br>Mages |
| ![Some of the new things](gallery/18-new-items.jpg)<br>Some of the new things | ![The Aether, twin of the Nether](gallery/19-the-aether.jpg)<br>The Aether, twin of the Nether |
| ![The Echo](gallery/20-the-echo.jpg)<br>The Echo | ![The skill tree](gallery/22-skill-tree.jpg)<br>The skill tree |
| ![The map of a kingdom](gallery/23-map-of-a-kingdom.jpg)<br>The map of a kingdom | ![Your hero](gallery/24-character.jpg)<br>Your hero |

Taken in the game with Iris and Complementary Reimagined, which are not part of the mod.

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
