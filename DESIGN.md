# The Eternal Blade 2: design

The sequel to The Eternal Blade, for NeoForge 26.1.2. Where the first pack was a climb through dozens of mods toward one
fight, this one starts at the top: the player begins with the Eternal Armor, the Eternal Blade and the Eternium Paxel,
trapped in the Fold, and the game is about putting those tools, and the systems the player takes back, to use.

This is a working draft. Names, order and numbers are all open to change. Decisions marked **(to confirm)** were
made to get started and wait on John.

## The story

### Where it picks up

The Eternal Blade ends with the player and Ada Vane stepping out of the Fold, Entropy in pieces behind a lock it can
never open. Its epilogue, *Pieces of Entropy*, sends players back in to break it again for its Cores.

The Eternal Blade 2 opens on one of those trips. *You'd broken it a dozen times. The last time, it
left something running.* Entropy had a failsafe: a last order, armed to fire if it ever fell for good.

- The Fold Gate and Ada's lock unmake themselves. There's no way out.
- A wave of unmaking strips everything the player carries, except what's made of Eternium, the one alloy Entropy
  can't unmake. So the player keeps exactly the Eternal Armor, the Eternal Blade and the Eternium Paxel, and nothing
  else.
- The Fold, which was only ever everything Entropy unmade, packed small, unfolds into a world.

*Built: the opening telling.* The first time a player joins, the story so far plays as title cards, before they take
a step: *The Failsafe*, then nine cards, each a picture and a line (drafts, for John to rewrite), to the first pack's
theme, keeping time to it: Entropy in pieces behind Ada's lock, the player going back in for its Cores, the failsafe
waking, the Fold Gate and the lock unmade, the wave that leaves only the Eternium, the Fold unfolding, the nine
generals, Ada's broken signal, and the pack's key art. The cards are painted by tools/gen/telling_art.py in the
ending's style; a painting put in tools/gen/telling/ stands in for its card (PROMPTS.md there has a prompt for each).
Space moves on a card and Escape ends it; `/eternalblade2 telling` plays it again, for anyone. It's the first pack's
telling screen, ported. In single player it pauses the game; on a server nothing hurts the player until it's over (or
four minutes have passed), and Ada's first fragment waits for it.

### Ada, on the outside

Ada's lock is gone, so she can't come in, but she's the pack's voice from the first minute: she builds a way out from her
side while the player builds one from theirs, and guides them the way her notes in the margins did in the first pack.

- **At first, a broken signal.** Right after the wave, she reaches the player only in fragments. That's enough to tell
  them they're alive and to point them at the Stokehold: *"...power... get the power on... I can't hold this..."*
- **Then, the relay.** The Stokehold's power (the first fortress) brings its relay alive, and from then on she's clear.
- *Built:* her first fragment comes ten seconds after a player arrives, the second (with which way the stacks are)
  thirty seconds later, then a reminder every five minutes until the relay is lit. Her lines are drafts in the lang
  file, for John to rewrite.

### The failsafe

Entropy's generals carried it out. Without its Cores Entropy can't unmake anything, so it gave each of nine generals a
Core of its own: the failsafe was Entropy splitting itself so it could outlive its own death. The generals ran its
installations, and each holds a fortress in the unfolded Fold.

After each general's fight the player finds Entropy's orders to it. Like the journals in the first pack, each points to
the next fortress, and together they reveal the failsafe's last step: the generals are wearing down the Fold's walls
from inside, and when the walls go, everything in the Fold spills out.

### The end

The nine generals' Cores power a gate that unmakes a hole in the Fold's wall: Entropy's own power, turned to get the
player out, while whatever is left of Entropy tries to stop them. The player builds it from the plans the Signal Spire
sends, out of what every fortress's system makes, and holds it open against the Remnant while it charges ([The way
out](#the-way-out)). Stepping out to Ada mirrors the first pack's ending, and then the player is home ([Home](#home)).
The player stays in the Fold until then.

## The empty start

Endgame gear on day one would make everything trivial, so the failsafe takes two things back.

- **Power.** The wave drained every joule. The armor's shield, its MekaSuit modules and the Blade's 10,000-point hits
  all run on FE. Empty, the Blade hits like a good sword and the armor is only armor. Every fortress brought back
  online makes the gear more itself: that is the pack's real progression.
  - *Built:* a charged Blade's hit does 10,000 and takes 10k FE of its charge (a draft, sized for the
    Stokehold's coal: about thirty coal a hit). An empty Blade does 8, a netherite sword's hit, which armor stops as usual. The Paxel, empty, still digs
    as fast as the Eternium tools it was made from.
- **The Relic Core.** The core fused into the Eternal Crown is cracked, and its nine perks are silent.
  Each general's defeat wakes one Relic, and each Relic opens a biome the player couldn't survive before: a
  metroidvania loop, built from the nine Relics players already know.
  - *Built:* the Crown keeps which Relics are awake, so they go wherever the Crown goes. Its tooltip counts them.
    `/eternalblade2 relics wake|sleep <relic|all>` sets them by hand until the generals exist.

The kit arrives on a player's first login: the armor on, the Blade and Paxel in the inventory, all of it empty.

Still open:

- **Recharging the shield.** In the first pack only the Dynamo Heart filled the chestplate's shield, from the Uplink.
  Here Ada's relay in the Stokehold does, once lit, for anyone standing by it, along with the rest of their Eternal
  gear **(to confirm)**. The other pieces, the Blade and the Paxel also take FE from any charger.
- **Dying.** The Eternal gear stays with the player through death: it's taken out of what they drop and given back
  when they respawn, the armor worn again **(to confirm)**. Losing it for good would end the run.
- **The Relics' perks** came over as the first pack had them. The Purity Censer's is now immunity to the Blight's
  spores. The Dynamo Heart's (the Uplink) referred to something this pack doesn't have; its new perk, with the
  Waystation, is that Ada's relay charges its wearer's gear wherever they are.

## The Fold, unfolded

One dimension, made of half-unmade pieces of Halcyon and stranger things. Each biome is a hazard one Relic answers.

| Biome | Its danger | Relic that lets you in |
|---|---|---|
| The Ashen Reach (start) | None: grey ash dunes and the ruins of unmade Meridian towns | None |
| The Blight | A rotting fungal marsh, poison spores | Purity Censer |
| The Static Sea | Water frozen mid-wave, drowned towers beneath | Tidewalker's Astrolabe |
| The Cinderfields | Rivers of lava | Ember Core |
| The Glow | Irradiated crystal flats | Leadheart Filter |
| The Endless Gale | A storm that never stops (Storms can drive it) | Stormeye Anchor |
| The Lightless | Darkness that blinds | Lumen Lens |
| The Shattered Heights | Floating islands over the void | Skyward Gyroscope (flight) |
| The Seam (finale) | Where the Fold's wall is tearing, home glimpsed through the cracks | The other eight (the ninth wakes inside) |

*Built so far:*

- **The Fold takes the overworld's place.** The companion mod's data replaces the overworld's generator, so every new
  world is the Fold and the player starts in it. There's no Nether or End to reach: no Nether portal lights.
- **The Ashen Reach** is most of the Fold so far, and where every world's spawn is. Grey ash a few blocks deep over
  ashstone, in rolling hills crossed by sharp-crested dunes, under a pale grey sky with drifting ash. Dry grass and
  dead bushes, and coal, iron, copper and a little gold in the ashstone. Herds of Ashgrazers graze the ash, and
  Glassbacks plod among them ([Eternal animals](#eternal-animals)).
- **The Blight** lies in patches beyond it, the nearest usually a few hundred blocks from spawn. One slow noise across
  the Fold decides where; the same noise sinks the dunes into marsh as they near it, so the ground runs down into the
  Blight rather than meeting it at a seam. Mycelium, podzol and mud, murky pools, huge brown and red mushrooms, a
  sickly green sky and fog, spores drifting in the air. Without the Purity Censer its spores give **Blight**, a point
  of damage a second through armor that can kill; Ada's broken voice warns a player off the first time. No creatures
  yet. Each further biome gets a noise of its own.
- **The Static Sea** lies in great basins, a quarter of the Fold or so, the nearest often in sight of spawn (which is
  kept off its shores): a second slow noise sinks the ground from the ash down to a sea floor around y 24, and the
  Fold's sea level (y 48) floods it, about twenty-five blocks deep, so the sea sits sunk below the Ashen Reach with
  long ash slopes running down to it. The water is dead still under a pale steel sky. Its waves stand frozen
  mid-break: ridges of **stilled water**, clear and glassy, capped with **stilled foam**, every one rolling east, the
  great ones curled over a tube a player can walk through, spray hanging frozen before their lips, with small frozen
  swells between, and open still water round them. On its floor of gravel, clay, tuff and dead coral stand **drowned
  Meridian towers**, their broken tops anywhere from deep under the water to breaking its surface, most of them cut
  through by the unmaking. Without the Tidewalker's Astrolabe its water holds a swimmer with **Stillwater**: four
  times the weight and a fifth of the stroke, so even swimming up they sink, and digging slowed to a tenth; it lasts
  only while they're in the water, so they can climb out at a shore or a wave. Ada warns them off the first time. A
  boat breaks up on it, but its own creature, the Tideskate, a broad ray, carries a rider over it, saddled, out of the
  water's hold. The numbers are drafts.
- **The Cinderfields** lie in patches a little higher than the Ashen Reach, on a third slow noise of their own: a
  plain of dark **cinders** (a new block that falls like gravel), basalt, blackstone and smooth basalt, with magma
  showing through, under a smouldering brown sky with ash falling. Rivers of lava wind across them, a few blocks to a
  dozen wide, in gorges cut down to y 63 between walls of columnar basalt, the lava two blocks deep and level, so it
  lies still; any hollow that low fills with lava too. Clusters of basalt spires and smoking vents (a blackstone cone
  ringed with magma round a fire) stand across the plain. Their danger is the heat: without the Ember Core a player is
  set alight there and kept burning while they stay, a point of damage a second through armor; Ada warns them off the
  first time. Water evaporates there, as in the Nether, so a bucket is no way across. They cover a seventh of the Fold
  or so. Cinder goats wander them, the fire nothing to them. The numbers are drafts.
- **The Glow** lies in patches on a fourth slow noise of its own, flattened into still flats a little above the Ashen
  Reach: **fused ash** (ash melted to a pale greenish glass by the light) patched with calcite, a streak of crystal
  showing through here and there, under a sickly pale green sky with bright motes drifting. Its **glow crystal**,
  which glows and lets light through, grows up out of the flats in leaning clusters of prisms, the tallest two blocks
  thick, and **glow shards** stand about like grass; at night the crystal lights the flats round it. Mekanism's
  uranium ore lies in its ashstone. Its danger is **Glow sickness**: without the Leadheart Filter, the light burns
  through armor and the Eternal shield alike, a point of damage every two seconds and a point more for each level, and
  it tires the player as hunger does. It worsens a level every fifteen seconds they stay, up to three, and the screen
  washes pale green, stronger at each level. Out of the Glow it wears off in a few seconds, and what they'd built up
  ebbs at twice the rate it came. Ada warns them off the first time. An unprotected player lasts about half a minute
  there. Glassbacks graze its flats. The numbers are drafts.
- **The Endless Gale** lies in patches on a fifth slow noise of its own, raised into a rugged moor of wet grass,
  scoured through to gravel, coarse earth and tuff, its steep faces bare tuff, with tors of stacked tuff and stone and
  dead trees bent flat (of Storms' twisted wood, with Storms), all leaning north-east, the way the wind blows. It rains
  there, under a dark grey sky. Its dangers are the storm's, and the Stormeye Anchor answers all of them:
  - **The wind:** out under the sky, a gale from the south-west shoves the player toward the north-east, gusting and
    veering, about two and a half blocks a second at its height on the ground (crouching halves it), and it carries
    them further in the air. Storms' wind resistance takes its share off, and the Anchor gives all of it.
  - **Lightning** comes down round anyone out in it without the Anchor, now and then on them. It's marked as a
    storm's lightning, which the Anchor turns aside.
  - **The storms themselves,** with Storms: over each deep patch of the Gale within 600 blocks of a player (on a
    512-block grid), a rain storm and a supercell are pinned by Storms' own commands, the supercell making tornadoes
    of EF1 or worse one after another. Once no player has been near for a minute they're released, to carry on and
    die away, so only the Gale's storms near players are kept. Storms' tornadoes, hail and debris can't touch the
    Anchor's wearer, and its rain doesn't blind them.

  Ada warns them off the first time. Flocks of Stormfinches flit across the moor and fly up before its lightning.
  The numbers are drafts.
- **The Lightless** lies in patches on a sixth slow noise of its own, sunk into a basin a few blocks under the Ashen
  Reach: deepslate patched with sculk and cobbled deepslate, thin spires of polished deepslate, sculk sensors that
  click at whoever passes, and sinkholes a dozen or two blocks deep with sculk at the bottom. No light comes from the
  sky there, day or night (the biome gives none), the sky and the clouds are black and the fog black and close, so
  only what a torch or a lamp lights can be seen. Its danger is the dark: without the Lumen Lens, Blindness is kept on
  a player there, so they see a few blocks at most, can't sprint, and the pits drop away unseen. The Lens blocks
  Blindness and gives night vision, which is what lets anyone see the basin at all. Ada warns them off the first time.
  Its only light is the Lanternmoths', fluttering in the dark.
- **The Shattered Heights** lie at the other end of the Lightless's noise (the six slow noises a world can have are all
  in use), so the two never meet: where the land sinks into the dark at one end, it breaks up into the sky at the other.
  A few blocks inside the Heights the ground breaks off at a ragged, sheer cliff, and beyond it there's nothing, down
  to the bottom of the world, but islands floating in the sky round y 80 to 170: stone, soil and grass, with oaks,
  birches and flowers on their tops and hanging roots and glow-berried vines under them. They're pieces of the world
  before the unmaking, flung loose rather than finished, which is why they're still green. The sky is high and pale
  and the clouds drift down among the islands. A fall there is a fall into the void. The Skyward Gyroscope's flight is
  the answer; the first time a player comes into the Heights without it, Ada warns them. (The Fold has no aquifers, so
  the void would fill with water below the sea level as the land is shaped: a feature drains it first in each chunk.)
- **The Seam** lies at the far end of the Blight's slow noise, so the two never meet, in big rare patches, and it
  wins over every biome but the Blight, its ground over theirs. It's where the Fold's wall is tearing: the ground is
  the wall itself, black glassy **seamstone** veined with faint light, heaved up in long ridges of shards broken into
  teeth, drifted with ash, and split by narrow cracks two dozen blocks deep. At the bottom of each crack, and in tears
  hanging in the air, the wall is open: **rifts**, bright windows onto home, blue sky and drifting clouds over green
  hills, that can't be broken or passed through. The sky is a dark violet. Its danger is the unmaking coming through
  the tears: it eats at anyone whose Crown isn't whole, harder for each of the eight Relics the first eight generals
  wake that's still asleep (a draft: 1.5 every two seconds for each, so with none awake it kills in seconds). The
  ninth, the Last Breath Locket, wakes in the Seam itself. Ada warns them the first time.
- **Where biomes meet, the earlier one wins:** each over all the biomes after it, in the pack's order: the Blight, the
  Seam, the Static Sea, the Cinderfields, the Glow, the Endless Gale, and the Lightless and the Shattered Heights. The
  ground follows suit, so the Blight, needed second, is never crowded out, and the spawn and the first fortresses keep
  clear of the later biomes. Every fortress but the Seam's own keeps clear of the Seam.
- **The Meridian towns' ruins:** houses, tower stumps, colonnades and arches of Meridian stone and brick, half-buried in
  ash. Most are cut through by a clean slant where the unmaking took the rest of them. They gather in towns, a tower
  standing at the middle of each, with lone ruins between.

## The nine fortresses

Each fortress was one of Entropy's installations, so it holds a working system when the player takes it back: the pack
is about using the tools, not climbing through mods. Each has a general to beat, a system to restore and a Relic to
wake, at its vault, with its general's Core ([The Cores and the vaults](#the-cores-and-the-vaults)).

| # | Fortress (biome) | General | What you restore | Relic that wakes |
|---|---|---|---|---|
| 1 | The Stokehold (Ashen Reach) | The Stoker | Generators, cold, to fire back up; Ada's relay comes alive | Purity Censer |
| 2 | The Hoard (Blight) | The Quartermaster | An Iron Vault network stocked with salvage, brought online by a Flux Network link from the Stokehold | Tidewalker's Astrolabe |
| 3 | The Drowned Foundry (Static Sea) | The Drowned Smith | Ore processing, and the Remaker | Ember Core |
| 4 | The Crucible (Cinderfields) | The Crucible Lord | Autocrafting and Super Factory Manager | Leadheart Filter |
| 5 | The Sealed Garden (Glow) | The Gardener | Mystical Agriculture farms under glass | Stormeye Anchor |
| 6 | The Menagerie (Gale) | The Beastmaster | Hostile Neural Networks, and pens for the Fold's animals | Lumen Lens |
| 7 | The Bastion (Lightless) | The Siegebreaker | Force fields and defences | Skyward Gyroscope |
| 8 | The Waystation (Heights) | The Wayfinder | A Waystones network linking every fortress | Dynamo Heart: gear recharges from your grid anywhere |
| 9 | The Signal Spire (Seam) | The Herald | The plans for the way out | Last Breath Locket |

Power comes first: walking into a dead place, you turn the power on before anything else, and a full storage network
is no use without it. The Stokehold's generators are small ones, and the grid grows as the player takes more back, so
the gear's charge comes back as a trickle at first and builds over the game. How fast the grid grows is the pacing to
tune.

*Built: the Stokehold.*

- **Where:** chosen when a world first starts, 112 blocks from the spawn in a direction the seed picks, its gate facing
  the spawn. It's built as soon as its chunks load, so its three smokestacks stand on the horizon from the start.
- **What's there:** a walled forecourt; the boiler hall, with ten Mekanism Heat Generators down its walls, cold, cabled
  to Ada's relay at the far end, and two chests of coal (768) by the door; and the furnace core behind it, the
  Stoker's, with its great furnace. Walls of Fold brick, which can't be broken; the machines and chests are the
  player's.
- **Firing it up:** a Heat Generator makes about 340 FE from a coal. The relay lights once it has held 20k FE (about
  sixty coal), and from then on Ada comes through clearly. Lit, it charges the Eternal gear of anyone within four
  blocks from what the generators send it, the shield included. All the coal in the bunkers makes about 260k FE.
  These numbers are drafts.
- **The Stoker:** it comes out of the furnace core the first time a player walks into the Stokehold, and while it
  lives the relay won't light, so the fight comes first. It's fought with the empty gear, so it's sized for an
  8-damage sword: 240 health, slams that set you alight, a volley of fireballs every seven seconds; below half health
  it speeds up, throws bigger volleys and bursts into rings of fire. Its fire is the danger, since fire goes through
  armor. When it falls it drops Entropy's orders to it, which point to the Quartermaster's Hoard in the Blight; its
  Core goes to everyone who fought it, for the Stokehold's vault, which wakes the Purity Censer ([The Cores and the
  vaults](#the-cores-and-the-vaults)). These numbers are drafts.
- **Its trial, the vents** ([The generals](#the-generals)): the furnace core heats while it lives, forty seconds of
  heat whenever no vent grate is held; four grates are set in the core's floor, and it goes for whoever stands on one.
  When the heat runs out, everyone in the core is unmade, and the Stoker goes back into its furnace.

*Built: the Hoard.*

- **Where:** chosen when a world first starts, the nearest place to the spawn where all of it lies deep in the
  Blight, on its marsh, its gate facing the spawn; built once its chunks load. Ada's clear voice says which way it is,
  from the Stoker's orders.
- **What's there:** a walled warehouse of Fold brick, with merlons and corner towers, on a plinth just above the marsh,
  up a flight of steps; a front office with the requisition chest (a Flux Plug and a Flux Point); the vault hall, lit
  by hanging lanterns and racked with barrels along its walls and down its middle, with an Iron Vault network against
  its back wall: four drives of salvage, a terminal and a power cell; and the counting room behind, the
  Quartermaster's arena, with its ledger stands and its strongbox on a dais. Its doors are five blocks wide and high,
  for the Quartermaster and for carts of stores.
- **The stores** (drafts): metals (iron, copper, gold, osmium, tin, lead), minerals (redstone, coal, lapis, quartz,
  a few diamonds, obsidian, glowstone), building and odds and ends (glass, sand, gravel, string, leather, slime, ender
  pearls, bone) and food. Iron Vault keeps a disk's contents in the world's data, not on the disk, so the companion mod
  fills each disk's file as it builds the Hoard.
- **Bringing it online:** the network is dead until it has power. A Flux Plug on the Stokehold's cables and a Flux
  Point on the Hoard's power cell, on one Flux network, carry the Stokehold's power across.
- **The Quartermaster:** a strongbox on legs, crates of stock strapped on its back, a great key in one hand and its
  ledger in the other. It comes out of its counting room the first time a player walks into the Hoard, and keeps to
  the Hoard, giving up on anyone more than 32 blocks from where it woke. It's the first general on the Eternal scale:
  a body of 60,000, so only the charged Blade really harms it (six landed hits, 60k FE, about 180 coal at the relay);
  any other hit does at most 20, and the first empty-Blade hit brings Ada's word to charge it. Nothing heals it, so
  the power spent on it stays spent. It swings its key, hurls crates at anyone out of reach, and every 25 seconds
  takes its count: it stands still with its ledger open for five seconds while crates fall from the roof round every
  player near, each landing marked in gold. It doesn't fight back while it counts, so that's the time to hit it. Below
  half its body it's stocked up: faster, three crates to a throw, counting more often, two crates at a time. When it
  falls it drops Entropy's orders to it, which point to the Drowned Smith under the Static Sea; its Core goes to
  everyone who fought it, for the vault where the strongbox stood, which wakes the Tidewalker's Astrolabe. These
  numbers are drafts.
- **Its trial, the books** ([The generals](#the-generals)): while its books balance, every blow glances off it and the
  Blade's charge isn't spent, and the first time Ada says what to do. Its clerks, little strongboxes on legs with
  quills behind their lids, come out two at a time (one more for each more player) in the aisles between the vault
  hall's racks and hide among them, flicking quills; each one killed drops a tally, a charge, and another comes out
  five seconds after. Three tallies (two more for each more player) banked in either of the two ledger stands on the
  counting room's dais throw its books out: it stands slumped over its torn ledger for six seconds, when every blow
  lands. Its count is crates to dodge, no longer a time to hit it. Its clerks go when it falls or wins. These numbers
  are drafts.
- **The strongbox** is the Hoard's vault now ([The Cores and the vaults](#the-cores-and-the-vaults)): a Core lock
  where it stood, giving each player who brings the Quartermaster's Core (drafts) a crafting terminal and two more
  storage disks for the network, and a Flux Plug, two Flux Points and Flux dust, to carry power further.

*Built: the Drowned Foundry.*

- **Where:** chosen when a world first starts, the nearest place to the spawn where all of it lies deep in a Static
  Sea, its gate facing the spawn; built on the sea floor once its chunks load. Its chimney rises out of the still water,
  its mouth glowing, so it can be found from the shore. After the Quartermaster falls, Ada says which way it is, and
  that the Astrolabe is what lets a player breathe down there.
- **What's there:** a fortress of Fold brick, flooded. Its gate is hung with a **tide veil**, a shimmer a player walks
  straight through but the sea can't. The sluice holds two ore bins (raw iron, copper, gold, osmium, tin and lead,
  coal and ash: drafts). The ore hall has Mekanism's machines down its walls, three Enrichment Chambers, three
  Energized Smelters, a Crusher and a Metallurgic Infuser, cabled under the floor to a cable stub by the door, where a
  Flux Point brings the Stokehold's power, and the **Remaker** on its own cable at the back. The forge hall behind,
  the Smith's, has the great forge with its glowing mouth, the anvil, quench troughs, and magma vents that drag the
  water down.
- **The Remaker** is the unmaking run backwards: given ash and power, it remakes each ash into a little of what it
  was, mostly nuggets and common stuff (iron, copper, gold, osmium, tin, lead, coal, redstone, quartz, lapis, flint,
  clay, bone meal), now and then nothing, very rarely an emerald or a diamond; two seconds and 2,000 FE an ash. Hoppers
  and pipes put ash in and take the rest out. The Ashen Reach is endless ash, so this is the renewable salvage loop.
  It stays asleep until the Smith falls. The numbers and the table are drafts.
- **The Drowned Smith:** a smith in a diving helmet, verdigris and iron, kelp hanging off it, a great hammer in its
  right hand. It comes out of the forge hall the first time a player walks into the Foundry and keeps to it. It's on
  the Eternal scale: a body of 80,000, eight charged Blade hits. It's heavy: it walks the sea floor, the water doesn't
  slow or push it, and it never drowns. It brings its hammer down on anyone close, flings slag (which the water
  doesn't slow, and which weighs whoever it hits down) at anyone out of reach, and every eighteen seconds works the
  forge's bellows: it stands, and for three seconds a current drags every player near toward it (a block and a half
  a second, which swimming with the Astrolabe can beat), then it slams the floor, a shockwave hurting and throwing back anyone close. It doesn't fight back while it works the bellows, so
  that's the time to hit it, if you can keep out of the slam. Below half its body it's stoked: faster, three globs to a
  throw, the bellows more often, the shockwave wider. These numbers are drafts.
- **Its trial, the rivets** ([The generals](#the-generals)): its plating keeps it whole, every blow glancing off and
  the Blade's charge unspent, and the first time Ada says what to do. Its slam drives a rivet of glowing iron into the
  floor four to eight blocks from it for each player, which heats over six seconds, glowing brighter, and sets. A
  rivet someone stands in as it sets shatters, burning them a little, and a shard of cold iron flies into the Smith;
  three shards crack its plating for eight seconds, when every blow lands, though it fights on. A rivet nobody stood
  in sets into a magma vent, dragging the water down and scalding anyone by it, until the Smith falls or wins. The
  bellows are a current to fight, no longer a time to hit it. These numbers are drafts.
- **When it falls:** it drops Entropy's orders to it, which point to the Crucible Lord in the Cinderfields; its Core
  goes to everyone who fought it, for the Foundry's vault, which wakes the Ember Core; and the Foundry's pumps wake:
  it drains a layer a second, from the roof down, and the tide veil keeps it dry after, a workshop under the sea.

*Built: the Crucible.*

- **Where:** chosen when a world first starts, the nearest place to the spawn where all of it lies well inside the
  Cinderfields, on fairly level ground clear of the lava gorges, its gate facing the spawn; built once its chunks load.
  After the Smith falls, Ada says which way it is, and that with the Ember Core the heat can't touch the player. Its
  two smokestacks smoke from glowing mouths.
- **What's there:** a works of Fold brick, buttressed with Fold stone, slit and banded with glowing magma. The works
  hall has a **smelting line** down one wall, run by a Super Factory Manager: an intake chest (raw iron, copper and
  gold), a fuel chest (coal), four blast furnaces and a store chest, joined by SFM cable. The manager stands empty:
  the Crucible Lord carries its program. Down the other wall is Iron Vault's **autocrafting**: a power cell, a drive
  with an empty disk, crafting, pattern and crafting status terminals, a pattern provider and two autocrafters, cabled
  under the floor, dead until a Flux Point brings power. A chest by the gate holds blank patterns and a Flux Point.
  Behind is the crucible hall, the Lord's: the crucible, a pool of lava in a brick rim, with magma channels running to
  it from four **feed valves** in the walls.
- **The Crucible Lord:** a great iron crucible on four short legs, a figure of molten metal risen from it to the
  waist, a ladle in its fist. It rises out of its crucible the first time a player walks into the Crucible and keeps
  to it. It's on the Eternal scale: a body of 100,000, ten charged Blade hits. But it's **fed**: while any feed valve
  is open, every hit glances off it and the Blade's charge isn't spent, and the first time, Ada says to shut the
  valves. A player shuts a valve by hand. With all four shut, its fire sinks and its crust cracks, and it can be hurt;
  twelve seconds later it stokes the feeds and opens them all again. It swings its ladle at anyone close, casts slag
  at anyone out of reach, and every twenty seconds **pours**: it stands and tips its crucible, and a wave of molten
  metal rolls out across the floor, hurting and throwing back anyone it catches on the ground. Jump it. The Ember Core
  doesn't help there: the pour and the slag are weight as much as heat. Below half its body it's stoked: faster, three
  globs to a cast, pouring more often with two waves, and the feeds stay shut only eight seconds. These numbers are
  drafts.
- **Its trial, the order** ([The generals](#the-generals)): its valves have to be shut in the order it calls. Each
  time its feeds open, their faces light one after another, a numeral from I to IV blazing on each with a bell and
  flames running down its channel to the crucible, a second and a quarter apart; then a bar runs down from sixteen
  seconds (three less for each more player, never under seven). A wrong valve, or the bar running out, floods the
  floor with a ring of molten metal and it stokes the feeds open again, calling a new order. Shut in order, its crust
  cracks for twelve seconds as before (eight when stoked). With nobody in the Crucible its call waits. Ada's first
  word says to watch the order. These numbers are drafts.
- **When it falls:** it drops Entropy's orders to it, which point to the Gardener in the Glow; its Core goes to
  everyone who fought it, for the Crucible's vault, which wakes the Leadheart Filter and holds the line's **program
  disk**, labelled for this Crucible's chests and furnaces: put in the manager, it shares the ore out among the
  furnaces, keeps them in fuel and takes the metal to the store.

*Built: the Sealed Garden.*

- **Where:** chosen when a world first starts, the nearest place to the spawn where all of it lies well inside the
  Glow, on level ground, its gate facing the spawn; built once its chunks load. After the Crucible Lord falls, Ada
  says which way it is, and that with the Leadheart Filter the light can't touch the player there.
- **What's there:** a glasshouse of Fold brick, sealed. The potting room has Mystical Agriculture's infusion altar on
  its ring of eight pedestals and a chest of stores (inferium essence and seeds, prosperity shards, seed bases,
  fertilizer, bone meal: drafts). The glasshouse behind is beds of inferium farmland down both sides of a tiled aisle,
  watered by channels, with walkways across them. Its upper walls and roof are glass between brick ribs, but tinted:
  no light gets through, so the beds lie bare, since a crop can't live in the dark. It's lit only dimly, by glow
  shards along the aisle and soul lanterns high up. At the back, the arbour, the Gardener's: a great tree in a mossy
  planter, its canopy of flowering azalea under the roof hung with glowing berries.
- **The Gardener:** a tall, gaunt figure of wicker and vine, a hood like a closed bud, a crystal heart glowing in its
  chest, a ruff of petals and a pruning hook. It comes out of its arbour the first time a player walks into the
  Garden and keeps to it. It's on the Eternal scale: a body of 120,000, twelve charged Blade hits. It sweeps its hook
  at anyone close and lobs seed pods at anyone out of reach, which sprout **thornbriar** where they land: briars that
  slow and hurt anyone wading through them, until they wither twenty seconds later or are cut. Every sixteen seconds
  it **burrows**: it sinks into the earth, where nothing reaches it, and the ground churns under whoever it's after,
  following them; then the churning stops, marking a spot, and a moment later it bursts up out of it, hurting and
  throwing anyone still there. Coming up it's stuck fast in the ground for three and a half seconds and fights no
  one: the time to hit it. Below half its body it's stoked: faster, three pods to a throw, wider briars, burrowing
  every eleven seconds and stuck for less. These numbers are drafts.
- **Its trial, the light** ([The generals](#the-generals)): in the dark of its glasshouse its bark turns every blow
  and, left unhurt three seconds, it mends, 2.5% of its body a second; Ada's first word says what to do. The sun lamp
  stands on its pedestal beside the infusion altar in the potting room. Within six blocks of the lamp, carried or set
  down, the Gardener can't mend, every blow lands (light flakes off its bark to show it), and its thornbriar withers.
  Carried, the lamp dims over twenty seconds; set down, it shines ten; then it goes home to its pedestal and fills
  again. A Garden built before this gets its pedestal when the Gardener next wakes. These numbers are drafts.
- **When it falls:** it drops Entropy's orders to it, which point to the Beastmaster in the Gale; its Core goes to
  everyone who fought it, for the Garden's vault, which wakes the Stormeye Anchor; and the glasshouse's tinted glass
  clears to green glass, a row a second from the front, each row's beds sprouting a second later: inferium mostly,
  with coal, iron, copper, nature, water, dirt, stone and wood (drafts). The garden is the player's to tend.

*Built: the Menagerie.*

- **Where:** chosen when a world first starts, the nearest place to the spawn where all of it lies inside the Endless
  Gale, on ground not too rough, its gate facing the spawn; built once its chunks load. Its site test is a little looser
  than the other fortresses', since the Gale, last in the biomes' order, is crowded into smaller patches. After the
  Gardener falls, Ada says which way it is, and that with the Stormeye Anchor the storm can't throw the player about.
- **What's there:** a beast-house of Fold brick, buttressed. The lab has Hostile Neural Networks' machines, four
  simulation chambers down one wall and four loot fabricators down the other, each on a Mekanism cable under the floor
  running to a stub by the door, where a Flux Point brings power; and a chest of blank data models and prediction
  matrices (drafts). The pens hall behind has five pens down each side behind fences, each with a gate onto the hall,
  a hay bale and a trough, waiting for the Fold's animals (see When it falls); an open floor of trampled earth down
  the middle with pillars of Fold stone; and the Beastmaster's dais at the back.
- **The Beastmaster:** a huge hunched keeper in furs and leather, a wolf's skull for a helm with horns curling from
  it, a long whip in its fist. It steps down from its dais the first time a player walks into the Menagerie and keeps to
  it. It's on the Eternal scale: a body of 140,000, fourteen charged Blade hits. It lashes its whip at anyone close.
  Every 25 seconds it cracks it and throws open the pen nearest whoever it's after, letting out its beasts: a pack of
  three Gale hounds (tougher wolves, set on that player), or every third time a ravager, never more than six about at
  once. And every 15 seconds, at anyone more than five blocks off, it **charges**: it stamps with its head down for a
  moment, then thunders straight at where they were, trampling whoever's in its way. If the charge ends in a wall, a
  pillar or a fence, it's dazed for three and a half seconds and fights no one: the time to hit it. A charge that hits
  nothing just runs out. Below half its body it's stoked: faster, a ravager every other time, charging every ten
  seconds and dazed for less. These numbers are drafts.
- **Its trial, the brands** ([The generals](#the-generals)): its hide turns every blow except while it's dazed, and
  Ada's first word says what to do. This is narrower than the plan, which let blows land any time **(to confirm)**.
  Each time it throws a pen open, a branded stag for each player bolts out with its beasts (never more than two for
  each player about). The stags are harmless and skittish, so they're herded. While any stag lives, a charge into a
  wall doesn't daze it: it shakes the wall off. A stag driven into a pen has the gate swing shut behind it. Killed in
  a pen, its brand breaks clean and the Beastmaster reels, dazed for five seconds. Killed out in the hall, its brand
  bursts into another hound and the Beastmaster rages, fighting stoked for ten seconds. These numbers are drafts.
- **When it falls:** it drops Entropy's orders to it, which point to the Siegebreaker in the Lightless; its Core goes
  to everyone who fought it, for the Menagerie's vault, which wakes the Lumen Lens and holds Hostile Neural Networks'
  **deep learner** it carried, which trains the data models the lab's chambers run on. Five seconds on, the Fold's
  eternal animals it kept are let into six of its pens, a pair of each (three of the Stormfinches and the
  Lanternmoths): Ashgrazers, Cinder goats and Glassbacks down the west side; down the east, the Tideskates' pen dug
  out into a pool two deep, and the Stormfinches' and the Lanternmoths' caged with iron bars to the roof, each with a
  door (the moths' strewn with flowers); a sign at each gate. Ada says they're all there is, and to look after them
  (in a fragment if the relay isn't lit). The other four pens are left empty, the only ones an echo of the Beastmaster
  opens. In a world where it fell before there were animals, they're let in the next time the Menagerie loads.

*Built: the Bastion.*

- **Where:** chosen when a world first starts, the nearest place to the spawn where all of it lies inside the
  Lightless, on level ground, its gate facing the spawn; built once its chunks load. Like the Menagerie's, its site test
  is looser than the earlier fortresses', since the Lightless, last of the biomes so far, is crowded into small patches.
  After the Beastmaster falls, Ada says which way it is, and that the Lens will let the player see there.
- **What's there:** a walled keep of Fold brick, seen from far off in the dark by the soul lanterns on its corner towers
  and the soul braziers over its barred gate. Its curtain wall has a walk along the top behind merlons, a passage
  through each tower joining the walks, and a flight of steps up to each side walk. Eight **sentries** stand on the
  walks' inner edge looking into the courtyard: a paved yard lit by soul lanterns on posts, with low breastworks of Fold
  stone to duck behind. At the back, the keep holds the ward room: Modular Force Field Systems' machines (a coercion
  deriver on a Mekanism cable running under the floor to a stub by the door, where a Flux Point brings power, a
  fortron capacitor, a force field projector, an interdiction matrix and a biometric identifier). The deriver and the
  capacitor are left running, so the fortron flows as soon as power comes; a chest holds the frequency cards, a
  projector mode, scale modules and an anti-hostile module Entropy pulled out of them (drafts), for the player to set
  up the field they want.
- **The sentries:** bolt-throwers, Entropy's while the Siegebreaker lives. They wake with it and loose a bolt every
  couple of seconds at whoever they can see in front of them; anyone behind one is safe from it. A player can **turn**
  one by hand: it then shoots at the Siegebreaker instead.
- **The Siegebreaker:** a walking siege engine, a hulk of riveted iron plate with a tower shield on its left arm, a
  ram-headed hammer in its right, a mortar on its back and a shut helm with a slit glowing red. It wakes in the
  courtyard the first time a player walks in, every sentry going back to Entropy as it does, and keeps to it. It's on
  the Eternal scale: a body of 160,000, sixteen charged Blade hits.
  - **Its shield** turns every blow from in front of it. It turns to face whoever it's after, but slowly, so a quick
    player can get round to its sides and back, where the blows land.
  - **Its hammer** swings at anyone close.
  - **Its mortar:** every seven or eight seconds it plants its feet, raises the mortar over its shoulder and lobs a
    shell to come down where its target stands, a ring of fire marking the spot while it flies. The shell bursts there,
    hurting and throwing back everyone near; it breaks no blocks. Once a sentry has been turned, every other shell goes
    at the nearest turned sentry instead and knocks it back into Entropy's hand.
  - **A turned sentry's bolt** rocks it back and drops its shield for four seconds, when every blow lands. Then it
    steadies itself and can't be rocked again for five seconds more.
  - Below half its body it's stoked: it walks and turns faster, fires sooner and two shells at once, and is rocked
    for less. These numbers are drafts.
- **Its trial, the barrage** ([The generals](#the-generals)): a bar counts down forty seconds (thirty stoked) to each
  barrage. Then it plants its feet and turns its mortar to the sky. A horn sounds, Ada's first word says what to do,
  and for three seconds each player is told whether they're in cover or in the open. Then shells come down over the
  whole Bastion. Anyone with something solid between them and the Siegebreaker (a breastwork, a lamp post, a wall) is
  safe. Anyone in the open takes 14 damage through armor and is thrown. Every player there wears the Eternal Armor,
  which turns most of an ordinary hit, so this is the one blow it doesn't soften **(to confirm)**. Every turned sentry
  the barrage can see goes back to Entropy; from the walks that's all of them, so sentries are turned again after each
  barrage. Planted for a barrage, it can't be rocked. These numbers are drafts.
- **When it falls:** it drops Entropy's orders to it, which point to the Wayfinder in the Waystation on the Shattered
  Heights; its Core goes to everyone who fought it, for the Bastion's vault, which holds Modular Force Field Systems'
  **ID card** it carried, for the ward room's biometric identifier. Every sentry turns for good and from then on
  shoots any monster that comes in sight: the Bastion's defences, against the waves to come. The vault wakes the
  Skyward Gyroscope.

*Built: the Waystation.*

- **Where:** chosen when a world first starts, the nearest place to the spawn where all of it lies out over the
  Shattered Heights' void, its landing pier facing the spawn; it hangs at y 112 whatever is below, clearing the sky
  (and any island) it hangs in, built once its chunks load. Nothing reaches it but flight. After the Siegebreaker
  falls, Ada says which way it is, and that the Gyroscope will hold the player in the air.
- **What's there:** a round deck of Fold tiles ringed with brick, hung in the sky, a low broken parapet round its rim
  and nothing beyond it, six way-pillars with soul lanterns on them, iron chains rising from its rim into the sky, and
  its underside tapering to a point hung with chains and lanterns; a landing pier out to its gate. At the back, the
  station house: a round tower with a pointed roof, a dais at its hub and a chest of Waystones' scrolls and shards
  (drafts).
- **The Wayfinder:** a tall gaunt figure in a travelling cloak, its face lost in its hood but for two pale lights, a
  staff in its hand with a lantern burning at its head. It steps out of nothing onto the deck the first time a player
  lands there, and keeps to it. It's on the Eternal scale: a body of 180,000, eighteen charged Blade hits.
  - **Its staff** at anyone close.
  - **Its blink:** every six seconds it raises its staff and marks the ground under its target with a ring of light;
    a moment later it steps through nothing onto the mark and brings the staff down, hurting everyone on it and
    knocking them away (the Gyroscope's steadiness holds its wearer on the deck). Off the mark is safe. It won't mark
    the air: over the void it waits.
  - **Its echoes:** every twenty seconds it splits, it and two echoes stepping out round its target, all alike but
    that only its lantern burns. An echo is gone at a touch, strikes weakly, and fades after twelve seconds. Ada tells
    the player the first time.
  - Below half its body it's stoked: faster, blinking more often with less warning, splitting more often and into
    three echoes. These numbers are drafts.
- **Its trial, the stops** ([The generals](#the-generals)): before each of the six way-pillars a ward lies on the
  deck, carved with that pillar's rune. A bar counts down thirty seconds to each **stop**. Then a bell rings, Ada's
  first word says what to do, and its rune burns in the air over the Wayfinder's head; with more players it calls one
  rune for each, side by side. Ten seconds later the deck lurches. If every rune it called has someone on its ward,
  the lurch catches the Wayfinder instead, and it stands lost for five seconds, fighting no one. Otherwise everyone
  not on a ward takes 14 damage through armor (as the Siegebreaker's barrage does, **to confirm**) and is thrown; the
  Gyroscope keeps them on the deck. Its blinks and echoes go on through a stop, and an echo called up during one shows
  a false rune over its dark lantern. A Waystation built before this gets its wards when the Wayfinder next wakes.
  These numbers are drafts.
- **When it falls:** it drops Entropy's orders to it, which point to the Herald at the Signal Spire in the Seam; its
  Core goes to everyone who fought it, for the Waystation's vault, which holds Waystones' **warp stone** it carried.
  The Waystation's network rises: a Waystones waystone at every fortress the player holds (each one's general beaten),
  named for it and open to everyone, so nobody has to find and attune each one first; at the Waystation, on the
  station house's dais. A fortress won afterwards gets its waystone too. The vault wakes the Dynamo Heart.
- **The Dynamo Heart's perk** (its new one, DESIGN.md "The empty start"): Ada's lit relay charges its wearer's
  Eternal gear wherever they are, as if they stood beside it, from whatever feeds it: the player's grid. The relay's
  chunk stays loaded from then on.

*Built: the Signal Spire.*

- **Where:** chosen when a world first starts, the nearest place to the spawn where all of it lies well inside the
  Seam, its gate facing the spawn; built once its chunks load, on a plinth of seamstone at the middle height of the
  shards and cracks under it, clearing its own court through them. After the Wayfinder falls, Ada says which way it is.
- **What's there:** the broadcast hall, a round court of Fold brick open to the Seam's violet sky, its walls set with
  windows of rift, a ring of rift glowing in its floor, soul lanterns on posts; and the spire, rising from the middle of
  the hall sixty blocks into the sky, tapering, veined with rift and tipped with it. At its foot, facing the gate,
  stands the **transmitter**, on a Mekanism cable running under the floor to a stub by the gate, where a Flux Point
  brings power.
- **The Herald:** the voice the failsafe went out in. A tall, faceless shape in tattered robes trailing to nothing, a
  crown of antenna spines, a light burning in its chest where it speaks from. It gathers out of the light over the hall
  the first time a player walks in, and hovers there, circling the spire, speaking Entropy's words as it wakes, as it's
  stoked and as it falls. It's on the Eternal scale: a body of 200,000, twenty charged Blade hits.
  - **Its voice** is a ward: while it speaks, every blow is turned. Ada tells the player the first time.
  - **Its glyphs:** every two and a half seconds it speaks one at whoever it's after, a rune of light that drifts after
    them. Struck back at it, as a ghast's fireball can be, a glyph strikes it **dumb**: its voice breaks, it sinks
    low, and for five seconds every blow lands. Then it finds its voice again, and can't be struck dumb again for
    three seconds more.
  - **Its tears:** every ten seconds it marks the floor under its target, and a pillar of rift bursts up there,
    throwing whoever's on it (never closing round anyone); the pillars close again after eight seconds.
  - **Its call:** every twenty-five seconds it calls up the Unmade, husks of ash, out of the rifts round the hall's
    edge, never more than four.
  - Below half its body it's stoked: two glyphs at a time and sooner, three pillars in a line, a call more often, and
    struck dumb for less. These numbers are drafts.
- **Its trial, the broadcast** ([The generals](#the-generals)): while it speaks (not while it's struck dumb) its
  broadcast fills a bar of its own: seventy-five seconds for one player, half again as fast for each more. Once it's a
  tenth done, Ada says what it means. Every glyph struck back into it, as well as striking it dumb, knocks the
  broadcast back 10%. From 80% the bar turns red and a tone sounds every two seconds. Full, the Herald says the
  failsafe is spoken and the hall is unmade: a wipe, its pillars closing and its husks gone with it. So its glyphs are
  the way to survive it as well as the way to hurt it. These numbers are drafts.
- **When it falls:** it drops Entropy's last order, the failsafe's own words; its Core goes to everyone who fought it,
  for the Spire's vault, which wakes the Last Breath Locket: the Crown is whole. The Spire's waystone rises on the
  Waystation's network.
- **The plans for the way out:** once the Herald has fallen, the transmitter fed 500,000 FE (a draft: the last fortress
  wants a real grid behind it) lights and sends what it held to Ada: Entropy's own design for a gate that unmakes a
  hole in the Fold's wall, powered by the nine generals' Cores. Every player is given the plans, and Ada starts building
  her half. The gate itself, and where the Cores come from, are the end still to build.

### The generals

Mini-bosses, one per fortress, each fought through its fortress's own rooms, with Eternal-scale health (built to take
several Blade hits) and phases that use the fortress. Beyond its own moves, each general's fight is built round a
**trial**: a mechanic, like a raid encounter's, that has to be worked out and worked through to win, and different in
every fortress. The early fights teach the pieces one at a time, and the last stand at the gate asks for all of them
at once.

**The pieces**, shared by the trials (the companion mod builds each once):

- **Wards:** plates of Fold stone in an arena's floor that light while a player stands on one. A fight with wards has
  a **clock**, a bar under the general's: it runs down while a ward that needs holding stands empty, and winds back
  up, twice as fast, while they're all held.
- **Wipes:** when a fight's clock runs out, or every player in its arena is down, the general wins. The unmaking takes
  everyone still in the arena (the Locket can't save them), and the general goes back to where it woke, its body whole
  and its trial reset, until someone walks in again. A wipe is a loss, not a punishment: players come back with
  everything they carried, nothing left on the arena floor **(to confirm)**.
- **Charges:** sparks of the Fold's making, dropped by the foes a trial names. A player carries at most five. They
  can't be dropped or put away anywhere but in their **bank**; each one carried slows its carrier a little and makes
  them glow, so the general goes after them; and one held thirty seconds without being banked burns out, hurting its
  carrier. Dying loses them. Banked, they fill the trial's bar, and a full hand of five banked at once counts as six:
  worth the risk of carrying it.
- **Hiders:** foes that keep cover between themselves and the nearest player, ducking behind the arena's pillars,
  racks and statues, and step out only to throw. They have to be flanked, which pulls a player away from everything
  else.
- **Wanderers:** harmless creatures that mustn't be killed until they're in the right place. Each trial says where,
  what killing one there does, and what killing one anywhere else costs.
- **Burdens:** a heavy thing carried in both hands. Its carrier can't use the Blade or anything else while they hold
  it, and walks slowly. It does one thing while it's carried; set down, it goes on doing it for a while, then goes
  back to where it came from.
- **Mending:** a general left unhurt for a while mends, a little of its body a second, until it's struck again. Any
  blow stops it, even an empty Blade's.

**One player or four.** Every trial is built for one player to beat alone, doing each part in turn. Each more player
in the arena (counted when the general wakes and whenever someone comes or goes) adds half again to its body, up to
four times (as the first pack's Entropy), and makes the trial ask for more at once: another ward to hold, more charges
a bank, another hider or wanderer. Its clocks stay the same. So a team splits between them the same work one player
does alone: holding, hunting, carrying, striking. The numbers below are for one player, and drafts.

**The trials.** Each keeps the general's moves (above) and adds:

1. **The Stoker: the vents.** The furnace core heats while the Stoker lives, and its heat is the clock. Four vent
   grates in its floor are wards: one held vents the heat. The Stoker hates the grates and goes for whoever is on one,
   so the fight is stepping off the grate to strike and getting back before the heat runs out (forty seconds of it).
   The first trial, so it's the only thing new. Teams hold one grate more for each extra player.
2. **The Quartermaster: the books.** Its count keeps it whole: while its books balance, no blow lands (Ada says so the
   first time). Its **clerks**, little strongboxes on legs with quills behind their lids (hiders), work among the
   vault hall's barrel racks; each one killed drops a **tally** (a charge). Three tallies banked in a ledger stand in
   the counting room throw its books out: it stands dazed over its torn ledger for six seconds, when every blow lands.
   Then its books balance again. Two clerks are about at a time; teams get one more each, and need two more tallies a
   bank.
3. **The Drowned Smith: the rivets.** Its slam drives rivets of glowing iron into the floor round it, marks that set
   after six seconds. A rivet someone stands in as it sets (taking a little heat) shatters, and a shard of cold iron
   flies into the Smith; one nobody stood in sets into a **magma vent**, dragging the water down and scalding anyone
   near, until the Smith falls. Three shards, and its plating cracks: eight seconds when every blow lands. It drives
   one rivet a slam for each player.
4. **The Crucible Lord: the order.** Its valves still feed it, but now they have to be shut in order: when it stokes
   them, their channels light one after another, and the valves must be shut in that order within sixteen seconds. A
   wrong valve, or the time running out, floods the floor with slag and opens them all again. Teams get three seconds
   less for each extra player, so they spread out, one by each valve, and call the order.
5. **The Gardener: the light.** In the dark of its glasshouse it roots and mends, and quickly. The **sun lamp** on the
   infusion altar is a burden: its light keeps the Gardener from mending, softens its bark (blows land only in the
   light) and withers any thornbriar it touches. Carried, it dims over twenty seconds; set back on the altar, it fills
   again. Alone, a player carries the lamp to the Gardener, sets it down (it shines there for ten seconds) and strikes
   in its light; in a team one carries while the others strike.
6. **The Beastmaster: the brands.** Each time it throws a pen open, a **branded stag** (a wanderer: Gale stock,
   harmless and skittish, the Beastmaster's brand burning on its flank) bolts out with the hounds. While a branded
   stag lives, the Beastmaster can't be dazed. Driven into an open pen, a stag has its gate swing shut behind it:
   killed there, its brand breaks clean, the bond snaps and the Beastmaster reels, dazed for five seconds. Killed out
   in the hall, its brand bursts into another hound and the Beastmaster is stoked for ten seconds. One stag a pen for
   each player.
7. **The Siegebreaker: the barrage.** Every forty seconds it plants its feet, turns its mortar to the sky and calls
   down a barrage over the whole courtyard: three seconds' warning, then shells everywhere. Anyone with a breastwork
   or a wall between them and the Siegebreaker is safe; anyone in the open is hurt badly and thrown. A turned sentry
   the barrage catches goes back to Entropy. The sentries still rock it as before.
8. **The Wayfinder: the stops.** Each of the deck's six way-pillars has a ward before it, marked with a rune. Every
   thirty seconds it calls a **stop**: its lantern shows a rune, and in ten seconds the deck lurches. If nobody is on
   that pillar's ward, the lurch throws everyone not on a ward and hurts them badly (the Gyroscope keeps them on the
   deck); if someone is, the Wayfinder is caught in its own lurch and stands lost for five seconds. Its echoes still
   come, and an echo's lantern shows a false rune. It calls one stop for each player, all at once.
9. **The Herald: the broadcast.** While it speaks, the failsafe goes out, and the broadcast is its clock: a bar that
   fills while it speaks. Struck dumb by a returned glyph, it stops, and the bar falls back a little. Full, the
   broadcast unmakes the hall: a wipe. So its glyphs are the way to survive it, not only the way to hurt it. Teams
   fill it faster.

*Built: the pieces, and every general's trial.* The companion mod's `trial/` package holds the pieces, each tried in
game:

- **Wards** are a block, a plate of Fold stone two pixels thick (or, in the Stokehold, a vent grate set into the
  floor), lit while held; a trial lights them and runs the **clock** as a bar of its own, named with how many are held
  of how many it needs and the seconds left, ringing a bell each second of the last ten.
- **Wipes** kill everyone taking part with damage of their own that nothing stops, the Locket included. Anyone who
  dies in a trial's arena, by a wipe or not, comes back with their whole inventory, slot for slot, and their levels.
  Players in creative or spectating see the bars but take no part.
- **Charges** are a count a player carries, not items: picked up by walking into one where a foe fell, shown as five
  sparks over the hotbar with a bar to the next burn-out, 6% slower and glowing for each, burning out for 4 damage
  each after thirty seconds, lost on death. A general goes after the nearest carrier. The **bank** is a font of Fold
  stone that takes them all at a touch, whatever is in hand.
- **Hiders** are a goal any foe can have: the **bearer**, one of the Unmade, is the first, keeping a pillar between
  itself and the nearest player, stepping out every four seconds to throw a bolt of unmaking, and dropping two
  charges.
- **Wanderers:** the **stray**, a pale grazer with a glowing brand, shies away from any player within six blocks, so
  it's herded; killed, it tells its trial whether it died on a mark.
- **Burdens:** the **sun lamp** on its **pedestal**. Taken up, it stays the item in hand whatever slot is chosen, its
  carrier walks 35% slower and can't strike, break, use or open anything, and its light runs down over twenty seconds;
  dropped or used, it's set down, lighting where it lies for ten seconds; either way it goes home to its pedestal, as
  it does if its carrier dies or leaves. Its light reaches six blocks.
- **Mending** is part of every Eternal-scale general, off until a trial turns it on: after so long unhurt, so much of
  its body a second, its bar turning green, stopped by any blow (a turned one too) and, if the trial says so, by the
  sun lamp's light.
- **Scaling:** a general's body follows the players in its trial (half again each, up to four times), keeping the
  share that's left; the Stoker's health does the same.
- **The sandbox,** for operators: `/eternalblade2 trial sandbox` builds a walled yard round the player with two wards
  and a bank (a 30-second clock, six charges to fill it), pillars, two bearers, a stray and its pen, the lamp on its
  pedestal, and a frozen Quartermaster that mends (after five seconds unhurt, 2% a second) except in the lamp's light.
  `/eternalblade2 trial end` stops it; `/eternalblade2 trial charges <n>` gives charges.
- **The Stoker's vents:** the four grates in the furnace core's floor (put in when the Stoker next wakes, in a
  Stokehold built before them), the heat's forty seconds, the Stoker going for whoever holds a grate, and Ada's broken
  word about the grates the first time. A wipe sends it back into its furnace, to come out whole for whoever walks in
  next.
- **The Quartermaster's books:** its clerks, a new kind of hider, and the Hoard's two ledger stands, a new kind of
  bank (put in over the old lecterns when it next wakes, in a Hoard built before them); its daze, slumped over its
  torn ledger; and generals now run their trials in general: given their fortress as an arena, each opens its own
  trial over it, scales its body to the players in it, and goes back where it came from on a wipe.
- **The Drowned Smith's rivets:** the rivet, a new block (a plate of dark iron round a stud, heating in four steps
  from dull red to white-hot, keeping the water it's driven into), shattered by whoever stands in it as it sets or
  turned into a magma vent; the Smith's shards, its cracked plating (flame and lava off it) and its vents, taken away
  when it falls or wins.
- **The Crucible Lord's order:** the feed valves' called faces (numerals I to IV, a new state of the valve), the order
  called and watched, the window's bar (trials can now show bars of a general's own), the flood and the new call.
- **The Gardener's light:** the sun lamp's pedestal in the Sealed Garden's potting room, the Gardener's mending in the
  dark, its bark turning blows outside the lamp's light, and its briars withering in it.
- **The Beastmaster's brands:** the branded stags let out with its beasts, pen gates swinging shut behind them, its
  reeling when one dies in a pen and raging when one dies in the hall, and its hide turning blows unless it's dazed.
- **The Siegebreaker's barrage:** the countdown bar, the warning with each player told whether they're covered, cover
  judged by sight of the Siegebreaker, the hit through armor (its own damage type), and turned sentries in sight going
  back to Entropy.
- **The Wayfinder's stops:** the six rune wards on the Waystation's deck, the countdown bar, the called runes drawn
  over its head (and false ones over an echo's), the lurch through armor (its own damage type), and its standing lost
  when every called rune is held.
- **The Herald's broadcast:** the bar filling while it speaks (faster with more players), knocked back by each
  returned glyph, turning red at 80%, and the wipe when it's full.

Still to try with a team: the scaling has only been seen with one player.
### The Cores and the vaults

Each general carries a piece of Entropy, its **Core**: the Stoker's Core, the Quartermaster's Core and so on, each its
own item. When a general falls, every player who fought it gets its Core, straight into their inventory, so nobody
picks up anyone else's. The Relics no longer wake when a general falls: each wakes at its fortress's **vault**.

- **The vault:** a sealed room of Fold brick in each fortress, its door a Core lock that can't be broken. A player who
  holds the fortress general's Core opens it: the lock takes the Core in, reads it, wakes the fortress's Relic in that
  player's Crown and gives the Core back. It opens for each player once, the first time they bring their Core. In the
  Hoard, the strongbox becomes its vault.
- **What's inside:** the fortress's spoils, a set for each player who opens it, so the fall carries the story and the
  vault the reward: the things the generals drop now (the program disk, the deep learner, the ID card, the warp stone,
  the strongbox's stock) and upgrades for the fortress's system (drafts). The orders still drop where the general
  falls.
- **A player who missed a fight** (who joined later, or was elsewhere) has no Core. Bringing none to a fallen
  general's vault wakes an **echo** of it, the whole fight again, which drops a Core only for those who lack one: the
  first pack's *Pieces of Entropy*, in small.
- The Cores are the gate's power too ([The way out](#the-way-out)). A Core set in the gate is spent.

*Built: the Cores, the vaults and the echo fight.* Each general's Core is an item, a shard of Entropy in its colour,
given straight into the inventory of every player who took part in its trial (or struck the last blow), unless they
already hold one or their vault has opened for them. Each fortress's vault is built the first time a player is in it:
a cube of Fold brick three blocks a side on open floor in its back half, backed against a wall where it can be, its
lock facing the gate, a soul lantern on top; in the Hoard, a lone lock where the strongbox stood. The lock tells a
player whether its general still holds the place, which Core it wants, or that it has opened for them already. Opened,
it throws out that player's spoils, for them alone to pick up, and wakes the Relic. The spoils (drafts): the
Stokehold's, Mekanism energy and speed upgrades, an advanced energy cube and control circuits; the Hoard's, the
strongbox's stock; the Foundry's, speed and energy upgrades and infused alloy; the Crucible's, the line's program
disk, an autocrafter upgrade kit, speed upgrades and a label gun; the Garden's, prudentium essence, growth
accelerators and a watering can; the Menagerie's, the deep learner and four blank data models; the Bastion's, the ID
card and scale, speed and capacity modules; the Waystation's, the warp stone, warp scrolls and return scrolls; the
Spire's, ultimate control circuits and Flux Points. **The echo:** a player whose vault hasn't opened, with no Core in
their inventory, who touches the lock empty-handed is told what an echo is, and a second touch within ten seconds
calls one up: the general wakes as it first did, set up for its whole fight and its trial, its bar named an echo. It
drops no orders, and its Core goes only to those who fought it and lack one. The fortress plays its part again: the
Bastion's sentries go back to Entropy for the fight and turn again when it falls. An echo left with no one in its
trial for a minute fades, and only one general, echo or not, can be in a fortress at once.

### Waves

The failsafe keeps sending waves at fortresses the player has retaken, like raids. That's what makes the Bastion
matter, and it gives the late game a reason to automate defence. *Built (fold/Waves); the shape is John's call, the
numbers drafts.*

- **When:** on a night with a player (not in creative or spectating) within 96 blocks of a retaken fortress whose
  vault is built, one chance in three that night that the failsafe strikes it. Nothing happens to fortresses no one is
  at, and a wave doesn't come into a general's fight or an echo's.
- **The wave:** Entropy's constructs ([Entropy's constructs](#entropys-constructs)) at the world's stage, of the kinds
  that stage lets out: three, and one more for each general fallen, two more for each more player, at most sixteen.
  They come through two rifts out beyond the walls (before the gate, for the Waystation over the void), make for the
  vault and turn on a player only for ten seconds after that player hits them; Resonators hunt players, as everywhere.
  A boss bar at the fortress counts what's left and how the vault holds.
- **Its work stops:** while the wave lasts, the failsafe has cut the fortress's power: nothing in it that works by
  itself runs (generators, machines, crafters, hoppers, the relay; every ticking block entity inside its walls and
  under its floor). It all picks up where it left off when the wave ends.
- **Its Relic sleeps:** each construct within four blocks of the vault's lock wears its seal down, half a point of a
  hundred a second (eight at it take a little under half a minute). Once it breaks, the fortress's Relic sleeps for
  everyone until the wave ends, and Ada says so.
- **Defences:** the Bastion's turned sentries are Entropy's own make, so their bolts bite constructs as the Blade
  does, 2,500 a bolt (any other defence still does 20 a hit), and they keep shooting through a power cut. A broken
  wave gives each player there sentries salvaged from it, one and one more for every three generals fallen, to set up
  at their other fortresses: placed by a player, a sentry is theirs from the start, faces away from them, and comes
  down and drops itself as a dispenser would.
- **The end:** the wave is broken with its last construct; the power and the Relic come back. If no one's been there
  for two minutes, it crumbles away instead, and nothing is given. `/eternalblade2 wave <general> start|end` calls one
  up or ends one, for operators.
- **In game:** at the Stokehold at stage 5 a wave was eight constructs; a hopper inside stalled while it lasted and
  moved its ten stones once it ended; eight constructs at the vault broke its seal and Ada named the Purity Censer;
  breaking them all ended the wave with two sentries given; a placed sentry's bolts broke a construct; standing there
  in survival, a wave came by itself on the second night.

## The way out

### The gate

The plans the Signal Spire's transmitter sends are a book of the gate's parts and how they go together, and Ada builds
her half on the other side.

- **Where:** in the Signal Spire's broadcast hall. Nine **pylons** stand on sockets round the ring of rift in its
  floor, and the **arch**, the gate itself, rises over the transmitter at the spire's foot.
- **The pylons:** each built from what its fortress's system makes, so the gate is the last use of everything the
  player took back (drafts):
  1. The Stokehold's: Mekanism Generators' turbine casings and electromagnetic coils.
  2. The Hoard's: Iron Vault's top storage chips.
  3. The Foundry's: Mekanism's ultimate control circuits and the Remaker's rarest remakes.
  4. The Crucible's: a **gate lattice**, a recipe hundreds of steps deep that only autocrafting and the smelting line
     make in reasonable time.
  5. The Garden's: Mystical Agriculture's highest essence.
  6. The Menagerie's: predictions from Hostile Neural Networks' top-tier data models.
  7. The Bastion's: MFFS focus matrices.
  8. The Waystation's: Waystones' warp stones and a warp plate.
  9. The Spire's: Entropy's last order, the Herald's, set in seamstone.
- **The Cores:** a pylon on its socket takes its general's Core and lights. The gate burns a Core set in it.
- **The battery:** the arch's battery wants 100,000,000 FE before the gate can open (a draft: the late game's whole
  grid), from a Flux Point or anything else.
- **Opening it:** with all nine pylons lit and the battery full, a player uses the plans on the arch. The gate starts
  to open, Ada's half meeting it from the other side, and as the Cores burn, what's left of Entropy comes to stop it.

*Built: the gate.* Once the transmitter has sent the plans, the gate is laid out the first
time a player (not spectating) is in the hall: nine **pylon sockets** on the ring of rift, one for each general in
fortress order clockwise from the gate's left, clear of the way in, each with a gem in its general's colour; and the
**arch**, seven blocks wide and seven high, of Fold brick banded with rift, over the transmitter, the **Gate Battery**
in the foot of its left leg. A socket takes only its own fortress's **pylon**, then only its general's Core, and
lights: the pylon blazes in the Core's colour. Nothing set in a socket comes back out. Touched, the battery tells how
many pylons burn and how full it is; it takes power on any side. Touched with the plans before everything is in place,
it says so; after, the gate is ready to open, and Ada says what's coming. The plans' text now lists the parts. The
pylons' recipes (drafts), each round a heart of seamstone: the Stokehold's, turbine casings and electromagnetic coils;
the Hoard's, cosmic storage disks and advanced vault circuits; the Foundry's, ultimate control circuits with diamonds
and emeralds (the Remaker's rarest remakes); the Crucible's, the **gate lattice** with iron blocks and magma; the
Garden's, supremium blocks and essence; the Menagerie's, eight predictions; the Bastion's, focus matrices and fortron
capacitors; the Waystation's, warp stones and warp plates; the Spire's, eight seamstone round the Herald's last order.
The gate lattice is four levels deep, each four of the last: a lattice is four frames, four netherite ingots and a
nether star; a frame four nodes and four quartz blocks; a node four struts and a diamond; a strut iron, copper and
gold ingots and redstone, sixty-four of them at the root.

### The last stand

- **The Remnant:** whatever is left of Entropy, dragged together out of the Seam by its Cores burning: a towering
  patchwork of its generals' broken pieces, the Stoker's furnace for a heart, the Smith's helm, the Siegebreaker's
  shield on one arm, the Wayfinder's lantern in the other hand, the Herald's crown of spines. It can't leave the hall,
  and it fights with all its generals' moves, a few at a time.
- **The hall changes:** shards of seamstone burst up through its floor round the edge (cover), and four **wards**
  light in front of the arch, where Ada's light comes through the opening gate.
- **The clock:** the Seam closes in on the hall. A ward held keeps the gate open; with them all empty, the clock runs
  down (thirty seconds). When it runs out the gate slams shut: a wipe. The Cores aren't lost, and the gate keeps the
  stages it has filled.
- **The bearers:** Unmade rise out of the rifts carrying sparks of the Fold's making, and hide behind the shards
  (hiders), throwing unmaking at whoever holds a ward. Each one killed drops its **charges**.
- **The battery** at the arch banks them, and the gate opens in three stages, ten charges each. As each stage fills,
  the gate flares: the Remnant is caught in its light and held fast, and for fifteen seconds every blow lands. Its
  body is in thirds, one a stage, and no window takes it past the end of its third.
- **Mending:** between windows, the Remnant mends what it lost of its current third, unless a ward is held: the gate's
  light keeps its wounds open.
- **Alone, it's a loop:** hold the ward while the clock winds back, step off to flank a bearer behind a shard, take
  its charges, bank them at the arch beside the ward, and get back on before the clock runs out, with the Remnant
  after you the whole time. **With a team:** another ward held for each player, three more charges a stage, another
  bearer a wave, and half again to its body, as every trial.
- **The end of it:** after the third window the gate opens wide. Its light takes the Remnant, and with it the last of
  the Cores: Entropy's end, for good. Ada stands in the gate.

*Built: the last stand.* The plans on the full battery, every pylon lit, start it: six shards of
seamstone, two blocks across and four or five high, burst up round the hall's edge clear of the lantern posts; four
wards light in a row before the arch, and a bank stands in front of the battery; and the **Remnant** drags itself
together before the arch, a body of 240,000 (scaled with the players, as every general's), drawn half again as big as
its model: a riveted chest with the Stoker's furnace burning behind a grate, the Smith's sea-green helm under the
Herald's violet spines, the Siegebreaker's arm and tower shield, the Wayfinder's sleeve and lantern, one iron leg and
one charred. Its trial is the general kind: the gate's clock (thirty seconds) with its four wards, one held for each
player, and the gate's battery as its bank, ten charges a stage and three more for each more player. Bearers rise
behind the shards in waves of two, one more for each more player, two charges each, the next wave ten seconds after
the last is gone. It fights with its generals' moves, one every five seconds at first and every three by the last
stage: the Siegebreaker's mortar and the Stoker's fire (which burns only what it hits) from the first stage, the
Wayfinder's blink from the second, and from the third a bolt of unmaking at whoever holds a ward. Nothing lands
outside a window, and Ada's first word says so. A full bank holds it fast for fifteen seconds; a blow that would take
it past the end of its third stops there and opens the gate a stage further (kept through a wipe); a window that runs
out before its third is empty just ends. Between windows it mends 1% of its body a second, back to the top of its
third, unless a ward is held. It can't leave the hall: stepped out of it, it's put back. The third third emptied, the
gate's light fills the arch, the Cores burn away in their pylons (dark again), and every player hears that it's over
and Ada say she's there. The plans used on the battery after that say the gate stands open.

### Stepping out

Walking through the gate after Ada plays the ending: the first pack's ending screen and credits, ported, with new
cards (the way out, Ada, home), and then the player is home. Their spawn is at home from then on, and the gate stands
open both ways: the Fold, its fortresses and its farms are still there to go back to **(to confirm)**.

*Built: stepping out.* Walking into the gate's light, once it has
opened wide, takes a player home: a dimension of its own (`eternalblade2:home`), generated as Minecraft's own
overworld. Their spawn is set there. The first time, the ending plays: three cards, each a picture and a line (the
gate opening wide in the Spire's hall with the nine pylons round it, Ada in its light with a hand held out, and a great
house on a hill at dawn; painted by tools/gen/ending_art.py), then the first pack's credits roll, ported: the pack's
name, its last words, Entropy's generals, the credit, and every mod in the pack, to "The Final Homecoming" (the first
pack's song), keeping time to it. Space moves on a card and speeds the roll; Escape ends it. Each later crossing just
goes home, and Ada says welcome home. Home's way back into the Fold is the gate in Eternal Hall's gate room, whose light
leads to the gate in the Signal Spire's hall. Adding home to a world made before it brings up Minecraft's warning about
experimental settings once.

## Home

Ada's side of the wall is home: the place the player built over all those trips into the Fold to break Entropy for its
Cores, kept for them while they were gone. It should feel like coming back to the base a player would have after the
whole first pack: huge, finished, everything running.

- **Where:** a dimension of its own, the real world: an ordinary overworld (Minecraft's own generation), with the
  estate, **Eternal Hall** **(to confirm)**, at its centre.
- **The estate:** on the scale of a woodland mansion, but laid out to be learned at a glance: a great house round a
  courtyard, symmetrical, three floors and a cellar, each wing given to one system, and a great glasshouse behind.
  Built in code, as the fortresses are, so it's the same in every world and can be put back.
  - **The great hall:** the entrance, two floors high, with the gate room off it (the way back into the Fold) and a
    gallery of trophies: the nine generals' broken pieces, the Crown's Relics on their stands, the first pack's
    trophies.
  - **The power hall:** Mekanism's Creative Energy Cubes, the real power, behind a showpiece of Mekanism Generators
    fully built (a formed Industrial Turbine and a Fusion Reactor), and a Flux Network carrying it everywhere.
  - **The server room:** a full Iron Vault network: drives of creative storage disks (room without end), a Creative
    Power Cell, terminals, and autocrafting, a wall of autocrafters with patterns for everything the house uses. Iron
    Vault has no creative disk yet, so one is added to it **(to confirm: Iron Vault is jdelano/ironvault)**.
  - **The ore works:** Mekanism's processing at its full five-times chain in ultimate factories, and the Remaker, all
    fed from and back into the network.
  - **The factory floor:** Super Factory Manager running it all, its managers and programs moving goods between the
    network and the machines.
  - **The glasshouse:** a vast greenhouse behind the house, glass between brick ribs, its beds planted with every
    Mystical Agriculture seed (and Mystical Agradditions' top tier), each in a planter that grows and harvests by
    itself (AgriTech: Evolved's), all of it piped into the network: every resource, growing. The infusion altar and
    its crystals in a potting room.
  - **The lab:** Hostile Neural Networks' simulation chambers and loot fabricators for every data model, at the top
    tier.
  - **The wards:** an MFFS force field over the house and grounds, with interdiction against monsters, run from a ward
    room in a tower.
  - **The travel hall:** Waystones, a waystone to every fortress back in the Fold.
  - **The observatory:** a weather station on the roof, watching the skies (Storms).
  - **The armory:** the Eternal gear's racks, chargers, the MekaSuit's modules and a Modification Station.
  - **The stables and pens:** the Fold's eternal animals, brought home.
  - **Ada's study:** and Ada, home at last, at her desk (her model from the first pack). She has something to say
    about each room the first time the player walks into it.
  - **The library, the kitchen and dining hall, the map room, and bedrooms** for four.
- **New mods** it brings: AgriTech: Evolved and Mystical Agradditions, both in the first pack, so known to work on
  26.1.2. *Added, for the glasshouse.*

*Built: the house.* Eternal Hall stands at the middle of home, built in code (home/Hall) once the gate has opened
wide: home's grounds load a few chunks at a time while the player is still in the Fold, and the hall goes up in one
pass of about two seconds when they're ready (or at the first crossing, if someone is quicker). `/eternalblade2 home
rebuild` puts it back; anyone on the grounds is brought in through the gate room, and whatever clearing the old hall
knocked loose (a ladder, a sign) is swept up. Each room's name shows over the hotbar as the player walks in. What's
there now:

- **The house:** four ranges round a courtyard, 65 blocks wide and 57 deep, three floors under pitched roofs of
  deepslate tile, walls of quartz brick banded with polished deepslate at each floor; a tower at each outer corner
  rising past the ridge to an open lookout under a pyramid cap (the ward room is up the front right one, the
  observatory up the front left), a pillared portico at the front door, and chimneys smoking on the ridges. The lawns
  are levelled round it and slope away into the land.
- **The plan of rooms** **(to confirm)**: on the ground floor, the front range holds the gate room (two floors high,
  with home's gate, where the player arrives and respawns), the great hall (two floors high: a checkered floor,
  quartz pillars, a chandelier) and the travel hall; the west wing is the power hall (two floors high, for the
  turbine and the reactor); the east wing the lab; the back range the ore works, the kitchen and dining hall and the
  factory floor. On the first floor: the map room over the travel hall, the armory over the lab, and the library,
  Ada's study and a spare room along the back. On the top floor: four bedrooms off a corridor at the front, a spare
  room over each wing and one over the great hall, and the long gallery the length of the back range (the first
  pack's trophies). The server room is the cellar, under the back range, in the middle of everything the network
  reaches. A stair hall at the back of each wing climbs from the cellar to the top floor.
- **The courtyard:** lawns, paths, flowers, lamps and a fountain.
- **The glasshouse** *(planted)*: behind the house, joined to it by a glazed passage: a vault of glass between brick
  ribs, 49 wide and 45 deep. Down the middle, four long rows of AgriTech: Evolved's advanced planters, 128 of them, two
  of each of 64 crops: every Mystical Agriculture crop this pack can grow (62) and Mystical Agradditions' nether star
  and dragon egg, each on the soil it wants (insanium farmland, or the star's and the egg's crux), with speed and
  yield modules (Mk3). Each planter grows and harvests by itself and drops its harvest into the Iron Vault interface
  under it, so the essences go straight into the network, where the server room's patterns turn them back into what
  they grew; the interfaces join it through the glasshouse's wireless client. A Mekanism ultimate cable between each
  pair of rows carries the power, fed from the Flux network at both ends. At the back, the infusion altar on its ring
  of pedestals, a chest of crystals by it (a master infusion crystal, supremium and insanium essence; drafts). The
  hand-tended beds stay along the sides, every crop ripe on inferium farmland.
- **The ore works** *(built)*: its machines built into a wall along the back of the room, each standing on an Iron
  Vault slim Advanced Interface that joins it to the network, on a cable behind a steel facade so the wall shows only
  steel panels and machines, and the rest of the room a workshop (a workbench island with stools, barrels, shelves, a
  lectern, a cauldron, a runner before the wall). Each Interface carries an FE Card, powering the machine over it from
  the network's FE disk, and pushes in what that machine needs from the network's disks; whatever a machine makes for
  the network it hands back down into its Interface. Three metal lines, one above another, run Mekanism's processing
  at its full five times: a chemical dissolution chamber, its Interface pushing in every ore, raw ore and raw block of
  the metals Mekanism knows (iron, gold, copper, osmium, tin, lead, uranium; read from their tags) and sulfuric acid;
  a washer (water); a crystallizer; then ultimate injecting (hydrogen chloride), purifying (oxygen), crushing,
  enriching and smelting factories, each machine pushing into the next, and the ingots down into the smelting
  factory's Interface. Beside them, three ultimate enriching factories, one above another, double the gem ores
  (diamond, emerald, redstone, lapis, coal, quartz, fluorite), taking the ores in and giving the gems back through the
  Interface under each; the Remaker, its Interface pushing in the network's ash and pulling out everything it makes;
  and a crafting terminal at the height of a hand. The chemicals and the water are on Iron Vault disks in the server
  room, stocked full: one cosmic chemical disk each of sulfuric acid, hydrogen chloride and oxygen and a cosmic fluid
  disk of water, about 16.7 million buckets apiece, years of running. The cables joining the Interfaces to the room's
  wireless client run inside the wall behind the face, the rest of which is solid, so no cable shows (a cable that had
  to show beside a device would take a facade). Every machine carries eight speed and eight energy upgrades. Placed in
  code, Mekanism's machines start with every side switched off, so the build sets each one's sides (in from the one
  before and from its Interfaces, out to the one after). This needs Iron Vault 0.8.0 (chemical disks and buses; the FE
  Card is from 0.7.0). In game: 64 raw iron and 32 iron ore came back as 370 iron ingots, 4 raw gold blocks as 120
  gold, 16 diamond ore as 32 diamonds, and 32 ash as the Remaker's nuggets, in about six minutes; `/eternalblade2 home
  count <item>` reads the network's count of anything.
- **The factory floor** *(built)*: Super Factory Manager running it all, its managers and programs moving goods
  between the network and the machines. Three lines of machines are built into the back wall as in the ore works, each
  machine on a slim Advanced Interface behind a steel facade. Each Interface carries an FE Card, powering its machine,
  keeps a stack of what that machine takes from the network ready for it (leaving the network a reserve), and takes
  back what it makes until the network has its limit of it; between the Interfaces and the machines, and from machine
  to machine, nothing moves but by SFM. Three Factory Managers stand at a desk in the room, stools before them, one
  for each line, each running its line's program from a disk (open one to read it: every step is commented); SFM cable
  joins them to every Interface and machine, inside the wall and, from the desk to the wall, under the floor behind
  facades of the floor's own planks. The stoneworks: cobblestone crushed to gravel, the gravel to sand, the sand
  smelted to glass; cobblestone smelted to stone, the stone to smooth stone; clay fired to bricks; cobbled deepslate
  to deepslate. The woodworks: oak, spruce and dark oak logs sawn to planks (the sawdust kept), oak planks to sticks,
  oak logs charred to charcoal. The alloy works, Mekanism's parts: diamonds enriched and obsidian milled, a few at a
  time and only while little is waiting; copper infused with redstone to infused alloy, that with enriched diamond to
  reinforced alloy; obsidian dust refined with enriched diamond, and reinforced alloy made atomic with it; osmium
  infused with redstone to basic control circuits. The network's limits (16,384 of each building material, 8,192 of
  each part) and reserves (1,024 cobblestone, 1,000 diamonds, and so on) are drafts. Every machine carries eight speed
  and eight energy upgrades. In game, in six minutes: about 4,000 to 5,000 more each of glass, smooth stone and
  deepslate, 6,000 to 10,000 more planks of each kind until each stopped at its 16,384, infused alloy and circuits up
  to their 8,192, reinforced and atomic alloy coming slowly, and cobblestone stopping at its reserve.
- **The lab** *(built)*: Hostile Neural Networks at its top tier, in two of its Data Centers, the peak of its
  simulation, in place of rows of simulation chambers and loot fabricators **(to confirm)**: each runs 25 Self Aware
  data models at once, turning one prediction matrix a cycle into a model's fabricator drop. They stand along the east
  side of the lab, each a 7-block cube of black glass on an obsidian floor round its controller, which faces the
  walkway, the ghosts of its models turning inside. Between them they run every data model the pack has (36: 25 in
  one, 11 in the other, 14 places left for more), each with all its drops queued, so it makes each in turn. In each
  cube's ceiling three IO ports: power, from a slim Interface with an FE Card; prediction matrices, kept at four
  stacks by a slim Interface whose Autocrafting Card has the network craft more when it runs short (the network starts
  with 16,384, and its patterns make matrices from iron, gold, glass panes and clay, and clay from the glasshouse's
  water and dirt essence); and the outputs, taken into the network by an Importer. Those parts sit on Iron Vault
  cables inside the armory's floor, faced on both sides as its planks, so nothing shows in either room, and the cables
  run under the floor to the armory's wireless client, which the lab shares. A lab bench with brewing stands, shelves
  along the walkway and a lectern furnish the rest. In game: about 36 cycles a minute, 512 rotten flesh, 112 blaze
  rods, 48 ender pearls, 48 ghast tears and 7 nether stars a minute among the rest; the drops are taken in as they
  come, with no limit **(to confirm)**.
- **The armory** *(built)*, over the lab: where the Eternal gear is kept, charged and fitted out. Four gear bays along
  the east wall, one for each bedroom: an armor stand to rack a set on, and a Mekanism chargepad before it, which
  charges whatever a player standing on it wears and carries (a chargepad charges players, not stands). Along the west
  wall the module board: every MekaSuit and Meka-Tool module there is, the Eternal Blade's own Arc Blade unit among
  them (34), each in a glowing frame, fixed so it stays; under it the Modification Station that fits them, and a
  crafting terminal beside it. The network starts with each module stocked to the most the gear can take (8 energy
  units, 4 jetpack units, one elytra unit, and so on). The chargepads take their power from slim Interfaces with FE
  Cards in the floor under them, faced as the floor's planks above and below; the station, which only takes power from
  behind, from one in the board behind it, faced as the board. Those cables join the lab's under the floor, and so the
  network.
- **The travel hall** *(built)*: a way to every fortress back in the Fold. In the middle, a Waystones waystone of
  sandstone on a square of chiseled quartz, "Eternal Hall", open to everyone, so any waystone in the Fold can bring a
  player home. Round it, on an ellipse, a warp plate for each of the nine fortresses, each on a square of its
  fortress's stone (polished blackstone bricks for the Stokehold, prismarine for the Drowned Foundry, end stone for
  the Waystation, seamstone for the Signal Spire, and so on), a glowing sign naming it, and a shard attuned to the
  fortress's waystone on the Waystation's network: stand on the plate and you're there, with no XP to pay (Waystones
  charges only for warps from waystones and warp stones). The plates aren't waystones of their own, so the waystone
  list stays as it was, with Eternal Hall added. A fortress whose waystone isn't up yet gets its plate unbound (the
  log says which); by the time the home is reached, every fortress's is. Rebuilding the hall clears Waystones' records
  of what stood there first, so Eternal Hall is never listed twice.
- **The wards** *(built)*: Modular Force Field Systems' field over the whole of the house and grounds. The ward room
  is the front right tower's lookout, up a ladder from the bedroom under it: a fortron capacitor running on an
  infinite power card, the projector, the interdiction matrix and the biometric identifier, all on one frequency. The
  projector makes a sphere of radius 77, its middle moved by translation modules from the tower down to the ground in
  the middle of the grounds, so the half above ground is a dome over the house and the glasshouse, 13 blocks clear of
  the towers' caps at its lowest (a tornado tears at no more than 12 blocks under the top of whatever it crosses, and
  the top here is the field, which nothing breaks: see the observatory); the buried half is nothing, since a field is
  raised only in air, water and plants. Speed modules raise it in under half a minute, a silence module keeps the room
  quiet, and skylight comes through, so the lawns and the glasshouse keep their light. The interdiction matrix reaches
  the whole dome (121 blocks out from the tower, a cube): with an anti-spawn module nothing spawns in its reach,
  animals included, and with an anti-hostile module any monster that gets in some other way is killed, so nothing
  hostile walks the lawns at night, and the stables and pens, when they come, are stocked by hand and can hold only
  animals **(to confirm)**. (Killing alone, at first, left hundreds of drops lying in the caves under the grounds,
  from monsters spawning there.) The field lets through only those the identifier holds a card for (and a server's
  operators): whoever comes home is given one, with every permission, within a few seconds, for up to ten players.
  Animals and loose items stay on their side. A capacitor on the infinite power card still passes its fortron on at a
  capacitor's usual rate, 250 each half second, and the dome's upkeep is over twenty times that (about 570 fortron a
  tick, for its 400-odd modules), so the companion mod lets one on that card pass on as much as its machines want.
  Rebuilding the hall takes the old field down first. (MFFS's dome module wasn't used: it cuts a field at the
  projector's own height, which from up the tower would leave only a cap over the roofs.) In game: 43,797 field
  blocks, up within 30 seconds; a player walked out through it and back; a husk summoned on the lawn was gone within a
  second, while one beyond the matrix's reach lived; 0 dark places.
- **The observatory** *(built)*: a weather station on the front left tower's lookout, the ward room's twin, up a
  ladder from the bedroom under it. Storms' weather radar stands against the outer parapet with its screen to the
  room, showing the storms round home as a weather service would (rain and hail, hook echoes, tornado markers, each
  storm's heading), with a redstone lamp on it that its warning lights; Storms' tornado siren is on the cap's peak; a
  copper telescope on a stand looks out over the front parapet; and Storms' weather controller stands in the outer
  front corner, so whoever uses it faces out over the land. Home has Storms' weather, but none comes on its own: the
  pack's Storms config adds home to its dimensions at a frequency of nothing, so what the observatory watches is what
  the controller calls up: a tornado of any rating passing by, a supercell, a rain storm, or an earthquake whose fault
  is laid across the view beyond the controller, away from the house (a blizzard, a sand storm, a hurricane or a
  tsunami can't happen there). The dome keeps the weather off the house: a tornado tears only at what's within 12
  blocks under the top of a column, which under the dome is the field; the wind reaches no one under it; debris can't
  pass it. In game: an EF5 put down in the courtyard and an EF4 on the observatory's own tower left the house and
  lawns untouched (no debris or dropped items under the dome, the same from the air before and after), while the EF5's
  track was torn through the woods from the dome's edge out; the radar showed it and raised its warning, the lamp lit
  and the siren wailed. The dome doesn't stop an earthquake, so one called up badly aimed could still crack the
  grounds **(to confirm: leave earthquakes on the controller?)**.
- **The stables and pens** *(built)*: the Fold's eternal animals, brought home, on the lawns either side of the
  glasshouse, under the dome. A door out of each side of the glazed passage leads to a path round the back towers. On
  the east lawn, the stables: a timber barn of spruce on a stone plinth under a tiled roof, open to the rafters, with
  lanterns down a mud-floored aisle. Down one side, three stalls under a hayloft, each with a door, a hay bale, a
  water trough, a lantern and a hanging sign: the Ashgrazers, the Cinder Goats and the Glassbacks. Across the aisle,
  the feed store (hay, barrels, a trough). On the west lawn, the pens along a walk lit by lantern posts: a pond three
  deep for the Tideskates; an aviary of iron bars round an oak for the Stormfinches; and a moth house of glass, with
  flowers, firefly bushes and a hive, for the Lanternmoths. The cages are roofed with glass. Two or three of each
  eternal animal live there. (Until they were made, vanilla animals stood in: sheep, goats, armadillos, nautiluses,
  parrots and bees; each place takes its animal by id, and would fall back to its stand-in.) The wards let nothing
  spawn on the grounds, so the animals are put in by hand each time the hall is built. The stalls are closed in with a
  two-fence-high front under a beam and the hayloft over them, and the hay and water stand clear of the fences between
  stalls: at first the animals climbed onto them and stepped over the fences, and the goats leapt the stall fronts and
  left the barn. In game: after three minutes every animal was in its own stall or pen; 0 dark places. With the
  animals themselves: 14 put in, the same.
- **The trophies** *(built)*: in the great hall, a bay for each of the nine generals, its figure on a plinth of
  chiseled quartz (a Jonn's Trophies trophy of it: its own model, a block and a half tall, on a slab of polished
  blackstone) and, on a stand in front, the Relic its fall woke, hovering and lit, with a sign naming the two. Down
  the west aisle from the door the first four in fortress order (the Stoker and the Purity Censer, the Quartermaster
  and the Tidewalker's Astrolabe, the Drowned Smith and the Ember Core, the Crucible Lord and the Leadheart Filter),
  back up the east aisle the next four (the Gardener and the Stormeye Anchor, the Beastmaster and the Lumen Lens, the
  Siegebreaker and the Skyward Gyroscope, the Wayfinder and the Dynamo Heart), the side doors left clear, and the
  Herald and the Last Breath Locket in the middle of the hall under the chandelier, the carpet parting round them. The
  generals' trophies never drop by chance (Jonn's Trophies' drop rate map), so these are the only ones; other mobs'
  trophies drop as the mod has them, as in the first pack. Jonn's Trophies lit a mob's figure as the world is at its
  origin, deep underground at home, so most of the generals came out black: the companion mod lights each as its
  trophy block is. The first pack's trophies hang in the long gallery along the top floor of the back range: its story
  in eleven paintings (tools/gen/painting_art.py), each two blocks wide and three high in a gilt frame, along the
  courtyard wall between its windows, reading left to right: The First Page (the dig site, the first journal glowing
  in its pit), Salt and Iron (the ocean monument), Root and Rot (the Undergarden), The Shrouded Manor, Ember and Steam
  (the fortress over the lava sea), The Wyrm's Hoard (the dragon over its roost), Half-Life (the reactor hall and the
  Wither), Halcyon (the Maelstrom), Beyond the Sky (the Moon, the Earth over it), The Deep Archive (the Warden in the
  Ancient City) and The Fold (Entropy breaking apart before the Forge's light). They're painting variants of their
  own, not among those a placed painting picks from.
- **Ada's study** *(built)*: on the first floor of the back range, between the library and the spare room, and Ada in
  it, home at last, in the first pack's likeness (its model and texture brought over: tools/gen/ada_art.py,
  client/AdaModel). She sits at her desk before the window wall (drawers either side of its kneehole, a lantern and a
  lit candle on it, her notebook open on the top), the Meridian's violet banner on the wall at her back; her head
  follows whoever comes near, she blinks now and then, and nothing moves or hurts her. Spoken to, she has a word (four
  lines). Round her: bookshelves by both doors, a drafting corner (a cartography table and a lectern), two chairs at a
  little table, a pale blue rug, plants in the corners. She has something to say about each room the first time each
  player walks into it, as its name shows over the hotbar: a line for every one of the hall's 25 rooms, from the gate
  room to the pens, each said once (kept on the player). Her lines are drafts in the lang file
  (`ada.eternalblade2.room.<room>`, `ada.eternalblade2.home.chat.<n>`), for John to rewrite. In game: she sat at her
  desk and stayed put; each room's line came once, however often its room was walked into; 0 dark places.
- **The plainer rooms** *(furnished)* (home/Furnishings). **The library**, on the first floor of the back range:
  bookshelves lining every wall (down to one high under the windows, clear of the doors), an enchanting table in the
  middle in its ring of shelves (enough for the top enchantments), a reading table with chairs, lecterns, and a red
  runner to Ada's study. **The kitchen and dining hall**, on the ground floor, the aisle from the courtyard to the
  glasshouse left clear: a long table with chairs, candles and flowers to the west; to the east the kitchen, a counter
  along the back (smoker, furnace, a sink, a crafting table, cupboards), a pantry and an island with a cake on it.
  **The map room**, over the travel hall: a table that's a map of this world's Fold, 13 blocks by 7, each block in the
  colour of the biome most of its stretch of the Fold is (sampled from the Fold's own biome source, 64 times a block,
  so no chunk is loaded), scaled to take in every fortress the world has chosen (in the test world a block for every
  448), north toward the back of the house as in the Fold, and each general's Core lying on its fortress; the biomes'
  colours are named on the wall beside it. **The four bedrooms** off the top floor's corridor, red, blue, green and
  yellow: a bed under the window, nightstands with a candle and a plant, a rug, a wardrobe and a desk with a lamp, the
  towers' ladders left clear. The spare rooms are left empty, for what the house hasn't thought of yet.
- **Light:** every room is lit so nothing spawns indoors (`/eternalblade2 home dark` counts any spot left dark).
  Outdoors, the wards keep monsters off the lawns.
- **The power hall** *(built)*: an Industrial Turbine nine blocks square and eleven high, formed and running on steam
  from a creative chemical tank, its rotor and steam showing through glass, vents round its upper walls; behind it a
  Fusion Reactor, formed but cold **(to confirm: light it?)**; and at the back the real power, six Creative Energy
  Cubes round a Flux Plug. The turbine's valve feeds a second plug. They make a Flux network, "Eternal Hall", Ada's
  and public, and a Flux Point in each room that will want power gives it out: the server room, the armory, the
  glasshouse and the four spare rooms (so whatever the player brings home is powered); the ore works, the factory
  floor and the lab take theirs from the Iron Vault network's FE disk, through FE Cards. Placed in code, Mekanism's
  machines start with every side switched off, so the build sets the cubes and the tank to push out of their fronts,
  and forms the turbine and the reactor a moment after building them (a multiblock otherwise waits for one of its
  blocks to change); the log says why if one won't form.
- **The server room** *(built)*: a data center under the courtyard, on a full Iron Vault network run by a Creative
  Power Cell, bright and white (concrete walls, a pale tiled floor, a ceiling of lights). The cellar under the back
  range is its operations floor: a console of terminals (plain, crafting, pattern, universal, crafting status, pattern
  access) and an advanced wireless hub, facing a glass wall; an iron security door in the glass, a button either side,
  opens on the data hall, 39 by 31, where rows of racks three high stand either side of a central aisle, capped in
  iron with lights on top. On one side, six rows of advanced disk drives, 360 of them, every bay holding a cosmic
  disk, Iron Vault's largest: 7,200 disks, about 120 billion items (the first drive's first five bays hold the ore
  works' FE disk, chemical disks and water instead). Iron Vault has no creative disk, so this is room without end near
  enough; a creative disk added to Iron Vault itself is still **(to confirm)**. On the other, six rows of advanced
  autocrafters, 360 of them, carrying 57 patterns, each worked out from the game's own recipe so it crafts, with all
  the room in the world for the player's own: Mystical Agriculture's essences turned back into what they grew (iron,
  gold, diamond, osmium, tin, steel, uranium and the rest: the glasshouse's harvest, once it's piped in), the house's
  own stone, wood and fittings, and its machines' parts. The network starts stocked: plenty of every pattern's
  ingredients, and the stores a player home from the Fold would have laid by (metals, gems, stone, wood, food; amounts
  drafts). It costs the server nothing to speak of standing idle. It's all one network, cabled under the floor (a
  cable under every rack, a trunk across the rows and up the aisle to the console and the power cell), so nothing
  shows; `/eternalblade2 home network` reports it as the console sees it, and whether every row and every room is on
  it. At the end of the main aisle, facing the door, stands a wall of 21 advanced wireless hubs, and each room that
  will want the network has an advanced wireless client, linked to a hub of its own: the ore works, the factory floor,
  the armory (the lab shares it, through its floor), the glasshouse and the four spare rooms (the other thirteen hubs
  wait for the player's own). That's how each room's machines join: their interfaces and importers set against the
  room's client, power from the network's FE disk through FE Cards or from a Flux Point. Advanced wireless keeps the
  chunks round each hub and client loaded, so the house keeps running while the player is away in the Fold, as
  intended (John's call). Iron Vault keeps a network's lists (its storages, its blocks, its autocrafters) until
  something changes; before its 0.8.0 release it worked them out afresh each time, which on a network this size held
  the server near half speed, and the companion mod kept them for it in the meantime. On 0.8.0 the hall runs at full
  speed with every room working (P50 about 13 to 17 ms, P95 about 25 to 29 ms).

Every room of the plan is built and furnished.

## Living in the Fold

### Eternal animals

Creatures the unmaking couldn't finish, each feeding a resource loop. *Built (animal/, models in client/, art from
tools/gen/animal_art.py).*

| Animal | Where | What it gives |
|---|---|---|
| Ashgrazer | Ashen Reach | Mutton, and ashwool shorn from it |
| Glassback | Ashen Reach, the Glow | Crystal shell shards, shed now and then: glass and silicon |
| Lanternmoth | The Lightless | Glowstone dust, shed now and then; fed, it lights your way |
| Tideskate | The Static Sea | A ray you can ride across the sea |
| Cinder goat | The Cinderfields | Fireproof hide and milk |
| Stormfinch | The Endless Gale | Feathers; flocks flee before storms, an early warning |

- **The Ashgrazer:** a low, heavy grazer under a shaggy ash-grey fleece with a hump over its shoulders, a soot-dark
  long face and short horns curling back. Shorn (by hand or from a dispenser) it gives one to three ashwool, which
  makes light grey wool; the fleece grows back as it grazes, which it does wherever it stands, taking nothing (there's
  no end of ash). Mutton when hunted. Bred on wheat. Herds of two to four.
- **The Glassback:** a slow, stocky creature under a domed shell of glassy plates, a ridge of crystals along its back
  that faintly glow. It eats ash or sand and sheds a crystal shell shard every five to ten minutes, as a chicken lays,
  and drops one to three when killed. A shard smelts to glass, or in a blast furnace to silicon (**to confirm:**
  nothing in the pack uses silicon yet; it's in the `c:silicon` tag, so Mystical Agriculture's silicon crop can make
  it too). Its shell is armour 6.
- **The Lanternmoth:** a soft grey moth as broad as a hand, its wings marked with pale eyes that glow and its body
  glowing like a lantern's flame. It hovers and flutters; it sheds glowstone dust every five to ten minutes and drops
  one or two when killed. Fed a flower or sugar, it follows whoever fed it for five minutes, keeping by their
  shoulder, and lights their way: the air where it flutters is lit as by a torch (an invisible light block that moves
  with it), and it catches up if they get far ahead. Bred on flowers. Its spawning needs no light, since the Lightless
  has none.
- **The Tideskate:** a broad slate-blue ray speckled with points that flicker like the sea's static, swimming on slow
  wingbeats. A saddle puts it under a rider: it skims the surface with its back just out of the water, steered by
  where the rider looks, at about nine blocks a second, and won't go ashore. A Tideskate's rider is out of the
  Stillwater's hold, so it's the way across the Static Sea before the Tidewalker's Astrolabe (fold/StaticSea). It
  drops its saddle when killed, and nothing else. Bred on fish or kelp. Shoals of one or two; like the Lanternmoth, it
  spawns in the dim depths.
- **The Cinder goat:** a rangy goat with a soot-black coat cracked with glowing embers, a shaggy mane, a beard, and
  long horns sweeping back with tips that burn like coals; embers lift off it. Fire and lava's heat are nothing to it,
  so it walks the canyons' edges. A bucket milks it. Hunted, it gives mutton and up to two cinder hides, which can't
  burn and make leather. Bred on wheat.
- **The Stormfinch:** a small slate-blue finch with a pale breast, a yellow flash like lightning down each wing and a
  ragged crest, in flocks of four to six that flit and settle across the moor and keep together. Whenever lightning
  strikes within 96 blocks (a storm's, not a trident's), every finch rises shrieking and flies hard away from it for
  half a minute, the flock all one way: watch them and you know a storm is coming. Feathers when hunted; bred on
  seeds.
- **In general:** they breed as any animal does, on their own food, and spawn in their own biomes, on the Fold's own
  ground, in daylight (the Lightless's and the sea's in the dark), with the world as it's made and slowly after. Their
  sounds are vanilla ones, pitched to suit. They're kept in the Menagerie's pens once the Beastmaster falls, and at
  home in the stables and pens. The numbers are drafts.

### Entropy's constructs

The Fold's rank-and-file enemies, brought over from The Eternal Blade, where they were built for the Fold but never
let out: creatures Entropy made out of what it unmade, stone split with its violet light, and copper. *Built
(construct/; their models and textures from tools/gen/construct_art.py, which draws exactly what the first pack's
entropy_art.py drew, from John's concept art).*

**They grow with the player's progress** (John's call). Each is made at a **stage**, the number of generals fallen
when it came (0 to 9), and keeps it: its body runs from half its first-pack body to five-quarters of it, and its hit
from about a vanilla zombie's to a little under a general's, since this pack's fights are on vanilla's scale, not the
first pack's (drafts).

| Construct | Out from stage | Body (charged Blade hits), stage 0 to 9 | Hit, stage 0 to 9 | What it does | Drops |
|---|---|---|---|---|---|
| Entropy Zombie | 0 | 10,000 to 25,000 (1 to 3) | 5 to 9 | A zombie half turned to stone; fights like one, and the sun doesn't burn it. | Rotten flesh, ash |
| Entropy Skeleton | 1 | 12,500 to 31,250 (2 to 4) | 6 to 10 | Stone and copper, its right arm a stone blade, so it fights up close. | Bones, copper nuggets, ash |
| Entropy Blaze | 3 | 15,000 to 37,500 (2 to 4) | 5 to 9 up close, 4 to 8 a bolt, 3 to 6 an arc | Hovers; volleys of four violet bolts that don't burn, and now and then a Resonant Arc. | Copper nuggets, ash |
| Entropy Resonator | 5 | 25,000 to 62,500 (3 to 7) | 6 to 11 a punch, 3 to 6 an arc | Flies on a jet pack at 16 blocks a second and punches; its forks hum before it throws an arc. | Copper ingots, ash |

- **Only the charged Blade breaks them:** each has a body, as the generals do, and any other hit does at most 20 (an
  empty Blade's brings Ada's word to charge it). Nothing heals them. Their armour takes a little off a Blade hit, as
  in the first pack. Their bolts and arcs pass through one another, and none turns on another.
- **Paralysis:** a Resonant Arc's hit paralyzes for three seconds: nothing moves, jumps, flies, attacks, mines or uses
  an item, and the player's own keys and clicks are dropped. A shield that blocks the arc blocks it too; another can't
  take hold while one lasts or for two seconds after.
- **Where and when:** none comes until Ada's relay is lit (before that the Blade can't be charged, and nothing else
  breaks them). After that they come out of the dark as monsters do, across the Fold's land (the Ashen Reach, the
  Blight, the Cinderfields, the Glow, the Gale, the Lightless, the Heights and the Seam; never the Static Sea, nor
  home), each kind only from its stage, and rarer than the overworld's: one spawn in four that would come does, never
  more than four within 64 blocks, in ones and twos. Blazes favour the Cinderfields and the Seam, Resonators the
  Heights and the Seam. Their drops include ash, for the Remaker. In game, at stage 4 with the relay lit, 22 had come
  within 128 blocks after a minute and a half of midnight; before the limits, 64. The numbers are drafts.

### Salvage instead of mining

There's no overworld to mine. Each biome has some ore, and ruins and enemies give unmade ash, which the Drowned
Foundry's Remaker turns back into materials: Entropy's unmaking, run backwards. Each fortress's stored goods are a head
start, not the whole economy.

### Food

The player arrives with nothing to eat. Early food is hunting the Fold's animals. Once power is back, the Eternal
Crown's MekaSuit Nutritional Infusion Unit can feed them from nutritional paste.

## How it's built

### The companion mod

`mod/` holds the companion mod, *Eternal Blade 2 Core* (mod ID `eternalblade2`). It starts from the first pack's
companion mod (jdelano/eternal-blade, `mod/`), keeping what the sequel needs and leaving the rest:

- Kept: the Eternal Armor, the Eternal Blade and the Eternium Paxel, the Relics (through the Crown), gear power, the
  telling screen, the music and stings, and the quest and text tools. Entropy's constructs, as the rank-and-file
  enemies ([Entropy's constructs](#entropys-constructs)).
- Left: the vaults, Halcyon, the Breach, the Eternal Forge, the dig sites and the chapter content.

### The quest book

FTB Quests' book, written by `tools/gen/quests.py` (on the first pack's `quests_lib.py`) into `config/ftbquests/quests`,
follows the story, every chapter reading left to right:

- **Prologue: Empty-Handed:** what happened, the drained gear, the Ashen Reach, Ada's broken signal; and two side
  quests on Just Enough Items and JourneyMap.
- **1–9, a chapter a fortress,** in the order they fall, each the same shape: the biome (a biome task) and the fortress
  found, the general's Core (its trial in a line or two: what to hold, break or herd, and when the Blade lands), the
  vault opened, the system it hands over (the relay lit, the Flux link, the ore hall and the Remaker, the program
  disk and autocrafting, the garden, the deep learner, the ID card and the ward room, the network of waystones, the
  plans), and the orders that point to the next.
- **10. The Way Out:** the gate laid out, its nine pylons in a column between the gate and its battery (the
  Crucible's after the gate lattice), the battery charged, the last stand, the Remnant, and home.
- **11. Eternal Hall:** the house, and its rooms fanned round it, one quest a room.
- **Living in the Fold,** open from the start: the eternal animals (one quest each, fanned from a hub), Entropy's
  constructs (one kill each) and the failsafe's waves (a salvaged sentry).

What a task can't see for itself, the companion mod marks with hidden advancements, one criterion each, which only it
grants (`story/Milestones`): `story/relay_lit` for everyone when the relay lights, `story/vault_<general>` as each
player opens each vault, `story/last_stand` and `story/gate_open` for the players there; a player who logs in late is
caught up on the relay and the vaults. The rest are item, biome, dimension, kill and checkmark tasks. Every quest gives
items and levels, more levels for a Core and most for a vault and the end; the items come from one table in the
script, which every quest must be in (drafts, **to confirm**). They're what a stretch of the story is short of and what
the next one needs: wood and food early, since the Fold grows almost none; coal and cable at the Stokehold; a saddle
before the Static Sea, for a Tideskate; seeds and crops once the Garden grows; sugar for the Lightless's moths;
cobblestone to bridge the Heights; seamstone for the Spire's pylon; the lattice's netherite and nether star; golden
apples before each general and a beacon for the Remnant. A vault's quest adds to its spoils, never repeats them. The book loads in a dev run (FTB
Quests, Teams and Library are on its runtime); link `mod/run/config/ftbquests` to the repo's `config/ftbquests` to
read it there, and run the script again before committing, since FTB Quests rewrites the files in its own layout when
it saves or reloads.

### Building it in order

1. **Foundation:** this document, the pack skeleton and the companion mod skeleton. *Done.*
2. **The starting kit:** the gear, ported, and the empty start (drained gear, cracked Relic Core). *Done.*
3. **A playable slice:** the opening telling, the unfolded Fold with the Ashen Reach and the Blight, the Stokehold and
   the Hoard. If the empty-gear loop feels good here, the rest is more of the same. *Built: the opening telling, the
   Fold, the Ashen Reach and the Blight, the Stokehold and its Stoker, and the Hoard and its Quartermaster.* The Static Sea and the
   Drowned Foundry, with its Remaker and its Smith, the Cinderfields, the Crucible and its Lord, the Glow, the Sealed
   Garden and its Gardener, the Endless Gale, the Menagerie and its Beastmaster, the Lightless, the Bastion and its
   Siegebreaker, the Shattered Heights, the Waystation and its Wayfinder, the Seam, and the Signal Spire and its Herald
   are built too: every biome and fortress of step 4.
4. The remaining biomes, fortresses, generals and animals, in fortress order. *Built: the six eternal animals.*
5. **The trials:** the shared pieces (wards and clocks, wipes, charges and banks, hiders, wanderers, burdens, mending,
   the scaling), then each general's trial, in fortress order. *Built: the pieces, and all nine generals' trials; still to try with a team.*
6. **The Cores and the vaults.**
7. **The way out:** the gate's pylons and battery, the Remnant and the last stand, and the ending.
8. **Home:** the dimension and Eternal Hall, room by room, and Ada. *Built: the dimension, the house, every room and
   Ada.*
9. **The quest book.** *Built: a chapter for the prologue, each fortress, the way out and home, and one on living in
   the Fold.*

### To check early

- ~~How Iron Vault stores what's on its drives.~~ In world data, so the companion mod fills each disk as it builds the
  Hoard.
- Whether building the fortresses in creative and saving them as structure files beats building them in code (as the
  first pack's vaults are).
