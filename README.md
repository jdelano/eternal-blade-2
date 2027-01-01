# The Eternal Blade 2

The sequel to [The Eternal Blade](https://github.com/jdelano/eternal-blade): a modpack for **Minecraft 26.1.2 on
NeoForge** that picks up where the first one leaves off. Trapped in the Fold with nothing but the Eternal Armor, the
Eternal Blade and the Eternium Paxel, all three drained by Entropy's failsafe, the player takes back nine fortresses
from Entropy's generals, one system at a time, and finds a way home.

- [DESIGN.md](DESIGN.md): the story, the fortresses, the Fold and how it's built.
- [MODS.md](MODS.md): the mod list, and why each mod is there.

It's early: this repo holds the design, the pack's mod list and the companion mod's first pieces: the opening telling
(how the failsafe trapped you in the Fold, as title cards to the first pack's theme, the first time you join), the
starting kit (the Eternal Armor, Blade and Paxel, drained, with the Crown's Relics asleep) and the Fold, which takes the
overworld's place, with all nine of its biomes, the Ashen Reach, the Blight, the Static Sea, the Cinderfields, the
Glow, the Endless Gale, the Lightless, the Shattered Heights and the Seam, and all nine of its fortresses: the
Stokehold, with Ada's relay and the Stoker; the Hoard, with its stocked storage network and the Quartermaster; the
Drowned Foundry under the sea, with its ore works, the Remaker and the Drowned Smith; the Crucible in the
Cinderfields, with its smelting line, its autocrafting and the Crucible Lord; the Sealed Garden in the Glow, with its
farms under glass and the Gardener; the Menagerie in the Gale, with its Hostile Neural Networks lab, its pens (stocked
with the Fold's animals once it falls) and the Beastmaster; the Bastion in the Lightless, with its force field
machines, its wall sentries and the Siegebreaker; the Waystation hung over the Heights' void, with the Wayfinder and
the Waystones network it opens between the fortresses; and the Signal Spire in the Seam, with the Herald and the
transmitter that sends Ada the plans for the way out. Once Ada's relay is lit, Entropy's constructs come out of the
dark, zombies and skeletons of stone and copper, blazes and jet-packed Resonators whose arcs paralyze, only the
charged Blade breaking them, and tougher with every general that falls. On nights a player is there, the failsafe
sends waves of them at retaken fortresses, cutting their power and wearing at their vaults to put their Relics to
sleep; the Bastion's sentries bite them, and every broken wave gives more sentries to defend the rest. The Fold has
its eternal animals: Ashgrazers to shear for ashwool, Glassbacks that shed crystal shards, Lanternmoths that light
your way once fed, Tideskates to ride across the Static Sea, fireproof Cinder goats to milk, and Stormfinches whose
flocks fly up before a storm's lightning. The trials the generals' fights are built round have their shared pieces
(wards and their clock, charges and the bank, hiders, wanderers, burdens, mending) and a sandbox to try them in, and
every general has its trial: the Stoker's vents, the Quartermaster's books, the Drowned Smith's rivets, the Crucible
Lord's called order, the Gardener's sun lamp, the Beastmaster's branded stags, the Siegebreaker's barrage, the
Wayfinder's stops and the Herald's broadcast. Each general's Core goes to everyone who fought it, and opens its
fortress's vault, which wakes the fortress's Relic and holds its spoils. A player who missed a fight can call up an
echo of its general at the vault, for a Core of their own. The way out has begun: once the plans are sent, the gate is
laid out in the Signal Spire's hall, nine pylons, one from each fortress's work and each lit with its general's Core,
and an arch whose battery wants 100,000,000 FE. Opening it starts the last stand against the Remnant, a patchwork of
every general, held fast and hurt only in the gate's light, three stages of it. When it's gone, walking into the
gate's light plays the ending and takes the player home, an ordinary overworld, to Eternal Hall: a great house round a
courtyard with a glasshouse behind it, where 128 self-harvesting planters grow every crop into the network, its power
hall running (a turbine and a fusion reactor before a bank of creative energy cubes, carried through the house by a
Flux network), and its server room, a data center under the courtyard: behind a glass wall and a security door, rows
of racks of drives full of cosmic disks and rows of autocrafters, on an Iron Vault network that starts stocked; its
ore works, a workshop with a wall of machines, each on an Iron Vault Interface that powers and feeds it, running every
ore in the network through Mekanism's five- times chain and back; its factory floor, three lines of machines in a wall
run by Super Factory Manager programs, keeping the house stocked with stone, glass, planks and Mekanism's alloys and
circuits; its lab, two Hostile Neural Networks Data Centers running every data model at the top tier; its armory, gear
bays with chargepads and a board of every MekaSuit module over the Modification Station; its travel hall, a warp plate
to every fortress round a waystone that brings the player home; its wards, a force field over the house and grounds
that lets its people through and kills any monster under it; its observatory, a weather station on a tower where
storms called up with a weather controller can be watched passing by, the dome keeping them off the house; its stables
and pens beside the glasshouse, a barn of stalls, a pond, an aviary and a moth house for the Fold's eternal animals;
its great hall's trophies, a figure of each general with the Relic its fall woke, and a long gallery hung with the
first pack's story in eleven paintings; a library, a kitchen and dining hall, four bedrooms and a map room whose table
is a map of your own Fold; and Ada, home at last, at her desk in her study, with a word for each room the first time
you walk into it. The quest book follows all of it: a prologue, a chapter for each fortress in the order they fall,
the way out, Eternal Hall room by room, and a chapter on living in the Fold, open from the start.

## How this repo works

The pack is managed with [packwiz](https://packwiz.infra.link/). Mods are not stored here: each one is a small
`mods/<name>.pw.toml` file that names its CurseForge project and file. Configs and quests are stored as normal files and
ship in the pack's overrides.

```
pack.toml        name, version, Minecraft and NeoForge versions
index.toml       generated: every file in the pack and its hash
mods/            one .pw.toml per mod
config/          configs the pack ships: config/fml holds the loading screen's art and the theme that sizes it,
                 config/fancymenu the layouts that put the same art behind the title screen, the world and server
                 menus and the world-loading screens
mod/             the companion mod's source (Eternal Blade 2 Core); not part of the pack's files
tools/           set_version.py (below), and gen/, scripts that draw some of the companion mod's textures
```

## Setup

- [packwiz](https://packwiz.infra.link/installation/), to change the mod list.
- A JDK 25, to build the companion mod.

## Everyday tasks

Add or update a mod with packwiz, then refresh the index:

```bash
packwiz curseforge add <project>
packwiz refresh
```

Build the companion mod (the jar lands in `mod/build/libs/`):

```bash
cd mod
./gradlew build
```

Change the pack's version with `tools/set_version.py`, then refresh the index. It sets `version` in `pack.toml` and the
version on the title screen; with no version, it checks that the two agree:

```bash
python3 tools/set_version.py 0.2.0
packwiz refresh
```

The pack's key art is `config/fml/eternal-blade-2-loading.png`. The loading screen, the FancyMenu layouts and (through
a copy `tools/gen/textures.py` makes from it) the companion mod's other menus all show it, so a new picture goes there,
then run the script.

Try it in game. `runClient` starts Minecraft with the companion mod, Curios, Mekanism and JEI:

```bash
cd mod
./gradlew runClient
```

## The companion mod

`mod/` is Eternal Blade 2 Core, mod ID `eternalblade2`, Java package `dev.eternalblade2`. It starts from The Eternal
Blade's companion mod (`mod/` in jdelano/eternal-blade): code is carried over from there as the sequel needs it, renamed
into this mod's namespace.

The mods it builds against are downloaded at exactly the versions the pack ships, from the files in `mods/`, so updating
a mod with packwiz updates it here too.

## License

All rights reserved: see [LICENSE](LICENSE). The other mods in the pack belong to their authors.
