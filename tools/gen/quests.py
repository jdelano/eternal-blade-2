# The Eternal Blade 2's quest book. Run from the repo's root: python3 tools/gen/quests.py
# It writes config/ftbquests/quests (FTB Quests' own files, and their text in lang/en_us). Change this script, not those.
#
# The book follows the story (DESIGN.md): a prologue, a chapter for each of the nine fortresses in the order they fall,
# the way out, and home; and a side chapter on living in the Fold, open from the start. Every chapter reads left to
# right: a quest is never left of another quest in its chapter that it depends on (build() checks this). What the book
# can't see for itself (Ada's relay lit, a vault opened, the last stand begun, the gate opened wide) the companion mod
# marks with hidden advancements (story/Milestones), which these quests check.
import os, shutil, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from quests_lib import *

EB = "eternalblade2:"
ch = []

def fan(cx, cy, r, n, a0, a1):
    """n places on an arc of radius r round (cx, cy), from angle a0 to a1 (degrees, 0 is right, 90 is down): a hub's
    quests fanned out so no dependency line runs through another quest."""
    import math
    return [(round(cx + r * math.cos(math.radians(a)), 2), round(cy + r * math.sin(math.radians(a)), 2))
            for a in ([a0] if n == 1 else [a0 + (a1 - a0) * k / (n - 1) for k in range(n)])]

def milestone(name, title, icon):
    return advancement(EB + "story/" + name, title, icon)

def core(general): return EB + general + "_core"
def pylon(general): return EB + general + "_pylon"

def fall(c, x, y, general, name, desc, deps):
    """The general's Core: everyone who fought it gets one."""
    return c.q("fall", x, y, f"{name}'s Core", desc, [item(core(general), title=f"{name}'s Core")], deps=deps,
               rewards=[levels(5)], shape="hexagon", size=1.25, icon=core(general))

def vault(c, x, y, general, relic, relic_item, desc, deps):
    """The fortress's vault opened with the Core: its Relic wakes in the Crown."""
    return c.q("vault", x, y, f"The Vault: {relic}", desc, [milestone("vault_" + general, "Open the vault with the Core", core(general))],
               deps=deps, rewards=[levels(10)], shape="gear", size=1.5, icon=EB + relic_item)

def orders(c, x, y, item_id, desc, deps):
    return c.q("orders", x, y, "Entropy's Orders", desc, [item(EB + item_id, title="Entropy's orders")], deps=deps,
               rewards=[levels(3)], icon=EB + item_id)

# ---------------------------------------------------------------- Prologue
p = Chapter("prologue", "prologue", "Prologue: Empty-Handed", "Trapped in the Fold, with everything drained.", EB + "eternal_blade", 0)
ch.append(p)
p.q("welcome", 0, 0, "The Eternal Blade 2", [
    "Entropy is gone, but it left a failsafe. Its last wave of unmaking caught you crossing home and threw you into the Fold, the pocket of the world Entropy was sealed in, and stripped everything you carried that wasn't Eternium.",
    "",
    "You have the Eternal Armor, the Eternal Blade and the Eternium Paxel, and every joule in them is gone. Somewhere outside, Ada Vane is trying to reach you.",
    "",
    "This book follows the way home: nine fortresses held by Entropy's generals, nine Relics to wake, and a gate to build."],
    [check("Begin")], shape="gear", size=1.5, subtitle="Drained, and a long way from home.",
    icon=EB + "eternal_blade")
p.q("gear", 2, 0, "Drained", [
    "Empty, the Blade hits like a good sword and the armor is only armor. Charged, the Blade's hits land for 10,000, enough to break Entropy's generals and its constructs, and nothing else can. Every fortress you bring back online makes your gear more itself.",
    "",
    "The Eternal Crown's core is cracked, too: its nine Relics are asleep. Each general that falls wakes one."],
    [item(EB + "eternal_blade", title="The Eternal Blade"), item(EB + "eternium_paxel", title="The Eternium Paxel")], deps=["welcome"],
    rewards=[levels(1)], icon=EB + "eternal_crown")
p.q("fold", 4, 0, "The Ashen Reach", [
    "Most of the Fold is grey ash over ashstone, rolling hills and sharp dunes under a pale sky. There's coal, iron, copper and a little gold in the stone, and dry grass and dead bushes on it.",
    "",
    "The Fold has no overworld to mine, and nothing to eat until you hunt it: the Fold's own animals, the ones the unmaking couldn't finish. The rest you take back from Entropy."],
    [biome(EB + "ashen_reach", "Stand in the Ashen Reach")], deps=["gear"], rewards=[levels(1)], icon=EB + "ash")
p.q("signal", 6, 0, "A Broken Signal", [
    "Ada's voice comes through in pieces. Listen: she's found a relay of hers in a fortress nearby, the Stokehold, and her fragments tell you which way it lies.",
    "",
    "Biomes beyond the Ashen Reach will kill you without the right Relic. Each Relic you wake opens one."],
    [check("Head for the Stokehold")], deps=["fold"], rewards=[levels(1)], shape="diamond", icon="minecraft:compass")
p.q("jei", 2, -2, "Look It Up", [
    "Just Enough Items lists every item beside your inventory. Hover over one and press R to see how it's made, or U to see what it's used in."],
    [check("Got it")], deps=["welcome"], optional=True, icon="minecraft:knowledge_book")
p.q("map", 2, 2, "Never Get Lost", [
    "JourneyMap maps the Fold as you go. Press J for the full map, and mark each fortress you find."],
    [check("Got it")], deps=["welcome"], optional=True, icon="minecraft:filled_map")

# ---------------------------------------------------------------- 1. The Stokehold
s = Chapter("stokehold", "chapter_1_stokehold", "1. The Stokehold", "Fire the generators, and let Ada through.", EB + "relay", 1)
ch.append(s)
s.q("arrive", 0, 0, "The Stokehold", [
    "A walled forecourt, a boiler hall of cold Mekanism Heat Generators cabled to Ada's relay, and behind it the furnace core. The walls are Fold brick, which can't be broken; the machines and chests are yours.",
    "",
    "The Stoker lives in the furnace core. It comes out the first time you walk in."],
    [check("Walk into the Stokehold")], deps=["prologue/signal"], rewards=[levels(2)], icon=EB + "relay")
fall(s, 2, 0, "stoker", "The Stoker", [
    "The Stoker is a walking furnace, and only your Blade can hurt it, and only charged: an empty Blade barely dents it.",
    "",
    "Its trial is the heat. Four vent grates are set in the core's floor, and the heat runs out unless someone holds a grate; it goes for whoever does. When the heat's gone, everyone in the core is unmade, and the Stoker goes back into its furnace, whole.",
    "",
    "Beat it and everyone who fought it gets its Core."], ["arrive"])
s.q("relay", 4, 0, "Light the Relay", [
    "Feed the Heat Generators coal from the bunkers by the door: each burns about 340 FE from a coal. Once the relay has held 20,000 FE (about sixty coal), and the Stoker has fallen, it lights, and Ada comes through clearly.",
    "",
    "Lit, the relay charges the Eternal gear of anyone standing within four blocks of it, from what the generators send: what you hold first, then what you wear, then the rest. A charged hit costs 10,000 FE."],
    [milestone("relay_lit", "Light Ada's relay", EB + "relay")], deps=["fall"], rewards=[levels(5)], shape="diamond", size=1.25, icon=EB + "relay")
vault(s, 6, 0, "stoker", "Purity Censer", "purity_censer", [
    "A vault has stood up somewhere in the Stokehold: a cube of Fold brick with a Core lock for a door. Touch the lock with the Stoker's Core. It reads the Core and gives it back, wakes the Purity Censer in your Crown and hands you the vault's spoils.",
    "",
    "The Purity Censer shields you from the Blight's spores. That's where the next fortress is."], ["relay"])
orders(s, 8, 0, "stoker_orders", [
    "The Stoker dropped Entropy's orders to it. Read them: they name the Quartermaster, holding Entropy's stores in the Blight, and Ada can tell you which way."], ["vault"])
s.q("charge", 4, -2, "Charged", [
    "Stand by the relay with the Blade in your hand and watch its charge climb. Every charged hit takes 10,000 FE of it, so keep the generators fed and come back to top it up.",
    "",
    "What you wear charges too, the chestplate's shield with it, a little at a time."],
    [check("Charge the Blade")], deps=["relay"], optional=True, icon="minecraft:redstone")

# ---------------------------------------------------------------- 2. The Hoard
h = Chapter("hoard", "chapter_2_hoard", "2. The Hoard", "Entropy's stores, deep in the Blight.", "ironvault:terminal", 2)
ch.append(h)
h.q("blight", 0, 0, "The Blight", [
    "Mycelium and mud, huge mushrooms, murky pools and a sickly green sky. Without the Purity Censer its spores give you Blight, a point of damage a second through armor that can kill. With it, you breathe easy."],
    [biome(EB + "blight", "Enter the Blight")], deps=["stokehold/orders"], rewards=[levels(2)], icon=EB + "purity_censer")
h.q("arrive", 2, 0, "The Hoard", [
    "A walled warehouse on a plinth above the marsh. The front office's requisition chest holds a Flux Plug and a Flux Point; the vault hall has an Iron Vault network against its back wall, four drives of salvage, a terminal and a power cell, all dead."],
    [check("Find the Hoard")], deps=["blight"], rewards=[levels(2)], icon="ironvault:terminal")
h.q("flux", 4, -1.5, "A Flux Link", [
    "Take the Stokehold's power to the Hoard. Put the Flux Plug on the Stokehold's cable, the Flux Point on the Hoard's, and set them to the same network: the Hoard's terminal comes alive, and with it everything Entropy hoarded."],
    [item("fluxnetworks:flux_plug", title="A Flux Plug"), item("fluxnetworks:flux_point", title="A Flux Point")], deps=["arrive"],
    rewards=[levels(3)], icon="fluxnetworks:flux_point")
fall(h, 6, 0, "quartermaster", "The Quartermaster", [
    "The Quartermaster keeps the Hoard's books from its counting room. It throws crates, and its clerks scuttle about flicking quills.",
    "",
    "Its trial is its books: break its clerks for the pages they carry and enter them in the ledger stands, and it slumps over its torn ledger, dazed. That's when your Blade lands."], ["arrive"])
vault(h, 8, 0, "quartermaster", "Tidewalker's Astrolabe", "tidewalkers_astrolabe", [
    "The Hoard's vault stands where the Quartermaster's strongbox was. Touch its lock with the Core.",
    "",
    "The Tidewalker's Astrolabe keeps the Static Sea's still water from holding you."], ["fall"])
orders(h, 10, 0, "quartermaster_orders", [
    "Its orders name the Drowned Smith, in a fortress sunk in the Static Sea."], ["vault"])

# ---------------------------------------------------------------- 3. The Drowned Foundry
f = Chapter("foundry", "chapter_3_foundry", "3. The Drowned Foundry", "Ore works and the Remaker, under the still sea.", EB + "remaker", 3)
ch.append(f)
f.q("sea", 0, 0, "The Static Sea", [
    "A sunken sea of dead-still water, its waves frozen mid-break, drowned towers on its floor. Without the Tidewalker's Astrolabe the water holds you: four times the weight and a fifth of the stroke, so you sink even swimming up. A boat breaks up on it.",
    "",
    "A saddled Tideskate, the sea's own ray, will carry you over it out of the water's hold (see Living in the Fold)."],
    [biome(EB + "static_sea", "Reach the Static Sea")], deps=["hoard/orders"], rewards=[levels(2)], icon=EB + "tidewalkers_astrolabe")
f.q("veil", 2, 0, "Through the Tide Veil", [
    "The Foundry's gate is hung with a tide veil, a shimmer you walk straight through but the sea can't. Inside it's flooded: the sluice's ore bins, the ore hall's Mekanism machines, the Remaker at the back, and the forge hall where the Drowned Smith works."],
    [check("Find the Drowned Foundry")], deps=["sea"], rewards=[levels(2)], icon=EB + "tide_veil")
fall(f, 4, 0, "smith", "The Drowned Smith", [
    "The Drowned Smith slams its hammer and drives rivets into the floor that heat from dull red to white.",
    "",
    "Its trial is its rivets: stand in one as it sets and you shatter it; leave it and it turns into a magma vent. Shatter its rivets to crack its plating."], ["veil"])
f.q("drained", 6, -1.5, "Pumped Dry", [
    "When the Smith falls the Foundry's pumps wake and drain it a layer a second from the roof down; the tide veil keeps it dry after. Bring the Stokehold's power here over another Flux Point, and the ore hall runs: Enrichment Chambers, Energized Smelters, a Crusher and a Metallurgic Infuser."],
    [check("Run the ore hall")], deps=["fall"], rewards=[levels(3)], icon="mekanism:enrichment_chamber")
vault(f, 8, 0, "smith", "Ember Core", "ember_core", [
    "Open the Foundry's vault with the Smith's Core. The Ember Core keeps the Cinderfields' heat from setting you alight."], ["fall"])
f.q("remaker", 8, 2, "The Remaker", [
    "The Remaker is Entropy's unmaking run backwards. Feed it ash, the Fold's unmade ground, and power, and it remakes each ash into a little of what it was. There's no end of ash, so there's no end of what it makes."],
    [item(EB + "ash", 64, title="Gather ash")], deps=["drained"], rewards=[levels(3)], icon=EB + "remaker")
orders(f, 10, 0, "smith_orders", [
    "Its orders name the Crucible Lord, in the Cinderfields."], ["vault"])

# ---------------------------------------------------------------- 4. The Crucible
c4 = Chapter("crucible", "chapter_4_crucible", "4. The Crucible", "A smelting line and autocrafting, in the heat.", "sfm:manager", 4)
ch.append(c4)
c4.q("cinders", 0, 0, "The Cinderfields", [
    "A plain of dark cinders, basalt and blackstone, cut by canyons of lava. Without the Ember Core you're set alight there and kept burning, and water boils away, as in the Nether."],
    [biome(EB + "cinderfields", "Enter the Cinderfields")], deps=["foundry/orders"], rewards=[levels(2)], icon=EB + "ember_core")
c4.q("arrive", 2, 0, "The Crucible", [
    "A works of Fold brick banded with glowing magma. Down one wall, a smelting line run by an empty Super Factory Manager; down the other, Iron Vault's autocrafting; in the casting hall, the Crucible Lord and its feed valves."],
    [check("Find the Crucible")], deps=["cinders"], rewards=[levels(2)], icon=EB + "feed_valve")
fall(c4, 4, 0, "crucible_lord", "The Crucible Lord", [
    "The Crucible Lord is fed molten metal by its valves, and while any feed runs, it mends.",
    "",
    "Its trial is the order it calls: the valves show numerals, and closing them in the order it called shuts its feeds and opens a window to hurt it. Get the order wrong and the floor floods."], ["arrive"])
vault(c4, 6, 0, "crucible_lord", "Leadheart Filter", "leadheart_filter", [
    "Open the Crucible's vault with the Lord's Core. It holds the smelting line's program disk. The Leadheart Filter keeps the Glow's sickness off you."], ["fall"])
c4.q("line", 8, -1.5, "The Smelting Line", [
    "Put the program disk in the line's manager. It shares the ore out among the blast furnaces, keeps them in fuel and takes the metal to the store."],
    [item("sfm:disk", title="The program disk")], deps=["vault"], rewards=[levels(3)], icon="sfm:disk")
c4.q("autocraft", 8, 1.5, "Autocrafting", [
    "Power the autocrafting wall, write patterns at the pattern terminal and let the autocrafters work. The gate's hardest part, its lattice, is hundreds of steps deep: this is how you'll make it."],
    [check("Set up an autocrafting pattern")], deps=["vault"], rewards=[levels(3)], icon="ironvault:terminal")
orders(c4, 10, 0, "crucible_orders", [
    "Its orders name the Gardener, in the Glow."], ["vault"])

# ---------------------------------------------------------------- 5. The Sealed Garden
g = Chapter("garden", "chapter_5_garden", "5. The Sealed Garden", "Farms under glass, in the Glow.", "mysticalagriculture:inferium_essence", 5)
ch.append(g)
g.q("glow", 0, 0, "The Glow", [
    "Still flats of glowing stone and crystal. Building or staying there gives you glow sickness, which builds up until it kills, unless you have the Leadheart Filter."],
    [biome(EB + "glow", "Enter the Glow")], deps=["crucible/orders"], rewards=[levels(2)], icon=EB + "leadheart_filter")
g.q("arrive", 2, 0, "The Sealed Garden", [
    "A glasshouse sealed under tinted glass: the potting room's infusion altar and stores, and beds of farmland lying bare in the dark, since no crop lives without light."],
    [check("Find the Sealed Garden")], deps=["glow"], rewards=[levels(2)], icon="mysticalagriculture:infusion_altar")
fall(g, 4, 0, "gardener", "The Gardener", [
    "The Gardener burrows, bursts up under you and sows briars and seed pods. It mends in the dark, and its bark turns your blows.",
    "",
    "Its trial is light: carry the sun lamp from its pedestal in the potting room into the fight. In its light the Gardener can't mend, its bark gives, and its briars wither."], ["arrive"])
vault(g, 6, 0, "gardener", "Stormeye Anchor", "stormeye_anchor", [
    "Open the Garden's vault with the Gardener's Core. When it falls the glass clears, a row a second, and the beds sprout. The Stormeye Anchor holds you steady in the Endless Gale."], ["fall"])
g.q("tend", 8, -1.5, "Tend the Garden", [
    "The garden is yours: inferium mostly, and coal, iron, copper and the elements. Harvest its essence and infuse your own seeds at the altar."],
    [item("mysticalagriculture:inferium_essence", 32, title="Inferium essence")], deps=["vault"], rewards=[levels(3)],
    icon="mysticalagriculture:inferium_essence")
orders(g, 10, 0, "gardener_orders", [
    "Its orders name the Beastmaster, in the Endless Gale."], ["vault"])

# ---------------------------------------------------------------- 6. The Menagerie
m = Chapter("menagerie", "chapter_6_menagerie", "6. The Menagerie", "A lab and pens, in the storm.", "hostilenetworks:deep_learner", 6)
ch.append(m)
m.q("gale", 0, 0, "The Endless Gale", [
    "A rugged moor under storms that never stop: wind that throws you about, lightning and tornadoes. The Stormeye Anchor keeps you on your feet, and the storms can't touch you."],
    [biome(EB + "endless_gale", "Enter the Endless Gale")], deps=["garden/orders"], rewards=[levels(2)], icon=EB + "stormeye_anchor")
m.q("arrive", 2, 0, "The Menagerie", [
    "A beast-house of Fold brick: a lab of Hostile Neural Networks' machines, and a hall of pens, empty, where the Beastmaster keeps its dais."],
    [check("Find the Menagerie")], deps=["gale"], rewards=[levels(2)], icon="hostilenetworks:sim_chamber")
fall(m, 4, 0, "beastmaster", "The Beastmaster", [
    "The Beastmaster cracks its whip and throws open its pens, letting out Gale hounds and ravagers, and charges whoever keeps their distance. Its hide turns every blow unless it's dazed.",
    "",
    "Its trial is its brands: herd its branded stags into the pens. A stag killed in a pen breaks its brand clean and the Beastmaster reels, dazed. One killed out in the hall makes it rage."], ["arrive"])
vault(m, 6, 0, "beastmaster", "Lumen Lens", "lumen_lens", [
    "Open the Menagerie's vault with the Beastmaster's Core: it holds the deep learner. The Lumen Lens lets you see in the Lightless.",
    "",
    "When the Beastmaster falls the Fold's animals it kept are let into its pens, a pair of each."], ["fall"])
m.q("lab", 8, -1.5, "The Lab", [
    "Train data models with the deep learner by fighting with it, then run them in the simulation chambers for predictions, and the loot fabricators turn predictions into drops."],
    [item("hostilenetworks:deep_learner", title="The deep learner")], deps=["vault"], rewards=[levels(3)], icon="hostilenetworks:deep_learner")
orders(m, 10, 0, "beastmaster_orders", [
    "Its orders name the Siegebreaker, holding the Bastion in the Lightless."], ["vault"])

# ---------------------------------------------------------------- 7. The Bastion
b = Chapter("bastion", "chapter_7_bastion", "7. The Bastion", "Force fields and walls, in the dark.", EB + "sentry", 7)
ch.append(b)
b.q("lightless", 0, 0, "The Lightless", [
    "A basin no light comes into, day or night: black sky, black fog, pits that drop away unseen. Without the Lumen Lens you're blind there. Its only light is the Lanternmoths'."],
    [biome(EB + "lightless", "Enter the Lightless")], deps=["menagerie/orders"], rewards=[levels(2)], icon=EB + "lumen_lens")
b.q("arrive", 2, 0, "The Bastion", [
    "A walled keep lit by soul lanterns. Eight sentries stand on its wall walks looking into the courtyard, and the keep holds a ward room of Modular Force Field Systems' machines."],
    [check("Find the Bastion")], deps=["lightless"], rewards=[levels(2)], icon=EB + "sentry")
fall(b, 4, 0, "siegebreaker", "The Siegebreaker", [
    "The Siegebreaker is a walking siege engine behind a tower shield that turns every blow from in front, and it fires shells from its mortar. You can turn its sentries by hand: turned, their bolts break its guard.",
    "",
    "Its trial is its barrage: when the countdown runs out it shells the whole Bastion. Get something solid between you and it, a breastwork, a wall, or take the hit."], ["arrive"])
vault(b, 6, 0, "siegebreaker", "Skyward Gyroscope", "skyward_gyroscope", [
    "Open the Bastion's vault with the Siegebreaker's Core: it holds the ward room's ID card. Every sentry turns to your side for good. The Skyward Gyroscope keeps you from falling into the void of the Shattered Heights."], ["fall"])
b.q("wards", 8, -1.5, "The Ward Room", [
    "Use the ID card with the ward room's biometric identifier and raise the Bastion's force fields: your defences, against the waves to come."],
    [item("mffs:id_card", title="The ID card")], deps=["vault"], rewards=[levels(3)], icon="mffs:id_card")
orders(b, 10, 0, "siegebreaker_orders", [
    "Its orders name the Wayfinder, at the Waystation over the Shattered Heights."], ["vault"])

# ---------------------------------------------------------------- 8. The Waystation
w = Chapter("waystation", "chapter_8_waystation", "8. The Waystation", "A road between every fortress, over the void.", "waystones:warp_stone", 8)
ch.append(w)
w.q("heights", 0, 0, "The Shattered Heights", [
    "Islands broken off the world, hung over the void. Without the Skyward Gyroscope a fall is the end of you."],
    [biome(EB + "shattered_heights", "Reach the Shattered Heights")], deps=["bastion/orders"], rewards=[levels(2)], icon=EB + "skyward_gyroscope")
w.q("arrive", 2, 0, "The Waystation", [
    "A round deck hung in the sky on chains, six way-pillars round its rim, and a station house with a chest of Waystones' scrolls."],
    [check("Find the Waystation")], deps=["heights"], rewards=[levels(2)], icon="waystones:blackstone_waystone")
fall(w, 4, 0, "wayfinder", "The Wayfinder", [
    "The Wayfinder blinks across the deck and strikes, and leaves echoes of itself behind.",
    "",
    "Its trial is its stops: it calls runes over its head, and holding every called rune's ward on the deck before the countdown ends makes it lose its standing. Miss and the deck lurches."], ["arrive"])
vault(w, 6, 0, "wayfinder", "Dynamo Heart", "dynamo_heart", [
    "Open the Waystation's vault with the Wayfinder's Core: it holds a warp stone. The network rises: a waystone at every fortress you hold, open to everyone. The Dynamo Heart lets Ada's relay charge your gear wherever you are."], ["fall"])
orders(w, 10, 0, "wayfinder_orders", [
    "Its orders name the Herald, at the Signal Spire in the Seam."], ["vault"])

# ---------------------------------------------------------------- 9. The Signal Spire
sp = Chapter("spire", "chapter_9_spire", "9. The Signal Spire", "The plans for the way out.", EB + "transmitter", 9)
ch.append(sp)
sp.q("seam", 0, 0, "The Seam", [
    "Where the Fold was stitched shut: ridges of shard, cracks of rift, and tears that unmake what's near them. Nothing keeps you safe there but care."],
    [biome(EB + "seam", "Enter the Seam")], deps=["waystation/orders"], rewards=[levels(2)], icon=EB + "seamstone")
sp.q("arrive", 2, 0, "The Signal Spire", [
    "A round broadcast hall open to the Seam's violet sky, a ring of rift in its floor, and the spire rising sixty blocks from its middle. At its foot stands the transmitter."],
    [check("Find the Signal Spire")], deps=["seam"], rewards=[levels(2)], icon=EB + "transmitter")
fall(sp, 4, 0, "herald", "The Herald", [
    "The Herald hovers over the hall behind its broadcast shield, casting glyphs and tearing the Seam open to call the Unmade.",
    "",
    "Its trial is its broadcast: a bar fills while it speaks. Knock its glyphs back at it to set the bar back; let it fill and everyone is wiped."], ["arrive"])
vault(sp, 6, 0, "herald", "Last Breath Locket", "last_breath_locket", [
    "Open the Spire's vault with the Herald's Core. The Last Breath Locket wakes, and the Crown is whole."], ["fall"])
sp.q("last_order", 6, -2, "The Last Order", [
    "The Herald dropped Entropy's last order: the failsafe's own words. Keep it; the Spire's pylon is built round it."],
    [item(EB + "last_order", title="Entropy's last order")], deps=["fall"], rewards=[levels(3)], icon=EB + "last_order")
sp.q("plans", 8, 0, "The Way Out", [
    "Feed the transmitter 500,000 FE. It lights and sends Ada what it held: Entropy's own design for a gate, and she sends back the plans. She builds her half on the other side."],
    [item(EB + "the_way_out", title="The plans")], deps=["vault"], rewards=[levels(10)], shape="gear", size=1.5, icon=EB + "the_way_out")

# ---------------------------------------------------------------- 10. The way out
o = Chapter("way_out", "chapter_10_way_out", "10. The Way Out", "Nine pylons, nine Cores, and a gate.", EB + "the_way_out", 10)
ch.append(o)
o.q("gate", 0, 0, "The Gate", [
    "With the plans sent, the gate lays itself out in the Signal Spire's hall the next time you're there: nine pylon sockets round the ring of rift, one for each general, and the arch over the transmitter, with the Gate Battery in the foot of its left leg.",
    "",
    "Each socket takes its own fortress's pylon, built from what that fortress's system makes, and then its general's Core. Nothing set in a socket comes back out."],
    [check("See the gate laid out")], deps=["spire/plans"], rewards=[levels(3)], icon=EB + "the_way_out")
PYLONS = [("stoker", "The Stokehold's Pylon", "Turbine casings and electromagnetic coils round a heart of seamstone."),
          ("quartermaster", "The Hoard's Pylon", "Cosmic storage disks and advanced vault circuits."),
          ("smith", "The Foundry's Pylon", "Ultimate control circuits, with diamonds and emeralds from the Remaker."),
          ("crucible_lord", "The Crucible's Pylon", "The gate lattice, with iron blocks and magma (see The Gate Lattice)."),
          ("gardener", "The Garden's Pylon", "Supremium blocks and essence."),
          ("beastmaster", "The Menagerie's Pylon", "Eight predictions from the top-tier data models."),
          ("siegebreaker", "The Bastion's Pylon", "Focus matrices and fortron capacitors."),
          ("wayfinder", "The Waystation's Pylon", "Warp stones and warp plates."),
          ("herald", "The Spire's Pylon", "Eight seamstone round the Herald's last order.")]
for n, (general, title, made) in enumerate(PYLONS):
    o.q("pylon_" + general, 3, -6 + n * 1.5, title, [made, "", "Set it in its socket, then the general's Core: it lights."],
        [item(pylon(general), title=title)], deps=["lattice" if general == "crucible_lord" else "gate"], rewards=[levels(3)],
        icon=pylon(general))
o.q("lattice", 1.5, -4.5, "The Gate Lattice", [
    "Four levels deep, each four of the last: a strut is iron, copper and gold ingots and redstone; a node four struts and a diamond; a frame four nodes and four quartz blocks; a lattice four frames, four netherite ingots and a nether star. Sixty-four struts at the root: let the Crucible's autocrafting and smelting line carry it."],
    [item(EB + "gate_lattice", title="A gate lattice")], deps=["gate"], rewards=[levels(5)], icon=EB + "gate_lattice", size=0.75)
o.q("battery", 6, 0, "Charge the Gate", [
    "The arch's battery wants 100,000,000 FE before the gate can open: the whole of your late-game grid, from a Flux Point or anything else. Touch it to see how many pylons burn and how full it is."],
    [check("Fill the Gate Battery")], deps=["pylon_" + g for g, _, _ in PYLONS], rewards=[levels(5)], icon="mekanism:ultimate_energy_cube")
o.q("last_stand", 7.5, 0, "The Last Stand", [
    "Every pylon lit and the battery full, use the plans on the battery. The gate starts to open, Ada's half meeting it from the other side, and as the Cores burn, what's left of Entropy drags itself together to stop it: the Remnant.",
    "",
    "Hold the wards before the arch to keep the gate open; with them all empty the clock runs down and the gate slams shut. Break the bearers for their charges and bank them at the battery: each stage of ten flares the gate and holds the Remnant fast, and every blow lands."],
    [milestone("last_stand", "Begin the last stand", EB + "the_way_out")], deps=["battery"], rewards=[levels(5)], shape="diamond", size=1.25, icon=EB + "charge")
o.q("remnant", 9.25, 0, "The Remnant", [
    "After the third window the gate opens wide. Its light takes the Remnant, and with it the last of the Cores: Entropy's end, for good. Ada stands in the gate."],
    [milestone("gate_open", "Open the gate wide", EB + "herald_core")], deps=["last_stand"], rewards=[levels(20)], shape="gear", size=2, icon=EB + "herald_core")
o.q("home", 11, 0, "Home", [
    "Walk into the gate's light."],
    [dimension(EB + "home", "Go home")], deps=["remnant"], rewards=[levels(10)], shape="heart", size=1.5, icon="minecraft:red_bed")

# ---------------------------------------------------------------- 11. Eternal Hall
e = Chapter("home", "chapter_11_eternal_hall", "11. Eternal Hall", "Everything you took back, under one roof.", "minecraft:red_bed", 11)
ch.append(e)
e.q("hall", 0, 0, "Eternal Hall", [
    "A great house round a courtyard, a glasshouse behind it, and Ada at her desk in her study, home at last. Everything you took back from the Fold runs here, already built.",
    "",
    "Walk its rooms: Ada has a word for each the first time you come in."],
    [check("Come home")], deps=["way_out/home"], rewards=[levels(5)], shape="gear", size=1.5, icon="minecraft:red_bed")
ROOMS = [("ada", "Ada's Study", "Ada at her desk, at the back of the house. Talk to her.", "minecraft:writable_book"),
         ("power", "The Power Hall", "A turbine and a fusion reactor before a bank of creative energy cubes, carried through the house by a Flux network.", "mekanism:creative_energy_cube"),
         ("servers", "The Server Room", "Under the courtyard, behind a glass wall: racks of drives full of cosmic disks and rows of autocrafters, on an Iron Vault network that starts stocked.", "ironvault:terminal"),
         ("glasshouse", "The Glasshouse", "128 self-harvesting planters growing every crop into the network.", "minecraft:wheat"),
         ("ore", "The Ore Works", "A wall of machines, each on an Iron Vault Interface, running every ore through Mekanism's five-times chain.", "mekanism:enrichment_chamber"),
         ("factory", "The Factory Floor", "Three lines of machines run by Super Factory Manager programs, keeping the house stocked.", "sfm:manager"),
         ("lab", "The Lab", "Two Data Centers running every data model at the top tier.", "hostilenetworks:sim_chamber"),
         ("armory", "The Armory", "Gear bays with chargepads, and every MekaSuit module over the Modification Station.", "mekanism:modification_station"),
         ("travel", "The Travel Hall", "A warp plate to every fortress, round a waystone that brings you home.", "waystones:warp_plate"),
         ("wards", "The Wards", "A force field over the house and grounds that lets its people through and kills any monster under it.", "mffs:projector"),
         ("observatory", "The Observatory", "A weather station on a tower, where storms called up with a weather controller can be watched passing by.", "minecraft:spyglass"),
         ("stables", "The Stables and Pens", "The Fold's eternal animals, brought home.", "minecraft:hay_block"),
         ("trophies", "The Trophies", "A figure of each general with the Relic its fall woke, and a long gallery of the first pack's story.", EB + "stoker_core")]
for (key, title, desc, icon), (x, y) in zip(ROOMS, fan(0, 0, 6, len(ROOMS), -90, 90)):
    e.q(key, x, y, title, [desc], [check("Visit")], deps=["hall"], rewards=[levels(1)], icon=icon)

# ---------------------------------------------------------------- Living in the Fold (side, open from the start)
l = Chapter("living", "living_in_the_fold", "Living in the Fold", "Its animals, its constructs, and Entropy's waves.", EB + "ashwool", 12)
ch.append(l)
l.q("start", 0, 0, "Living in the Fold", [
    "Whatever the story asks of you, you still have to eat, and the Fold still has teeth. This chapter is open from the start: its animals, Entropy's constructs, and the failsafe's waves."],
    [check("Read on")], deps=["prologue/welcome"], rewards=[levels(1)], shape="gear", size=1.25, icon=EB + "ashwool")
ANIMALS = [("ashgrazer", "Ashgrazers", [item(EB + "ashwool", title="Ashwool")],
            "Shaggy grazers of the Ashen Reach. Shear one (by hand or from a dispenser) for ashwool, which makes light grey wool; the fleece grows back as it grazes. Mutton when hunted; bred on wheat."),
           ("glassback", "Glassbacks", [item(EB + "shell_shard", title="A crystal shell shard")],
            "Slow creatures of the Ashen Reach and the Glow under shells of glassy plates. They eat ash or sand and shed a crystal shell shard now and then: glass when smelted, silicon from a blast furnace."),
           ("cinder_goat", "Cinder Goats", [item(EB + "cinder_hide", title="Cinder hide")],
            "Fire is nothing to them. Milk one with a bucket; hunted, they give mutton and hide that can't burn, which makes leather. Bred on wheat."),
           ("lanternmoth", "Lanternmoths", [check("Feed a Lanternmoth")],
            "The Lightless's only light. They shed glowstone dust now and then. Feed one a flower or sugar and it follows you for five minutes, lighting the air where it flutters."),
           ("tideskate", "Tideskates", [check("Ride a Tideskate")],
            "Rays of the Static Sea. Put a saddle on one and ride it across the sea: it skims the surface with you dry on its back, out of the water's hold. Bred on fish or kelp."),
           ("stormfinch", "Stormfinches", [check("Watch a flock fly")],
            "Flocks of the Endless Gale. When lightning strikes near, every finch rises and flies hard away from it: watch them and you know a storm is coming. Feathers when hunted; bred on seeds.")]
l.q("animals", 2, -2.5, "The Fold's Animals", [
    "The unmaking couldn't finish everything. A few kinds of animal outlasted it, changed by the Fold: food, wool, leather and light, and one to carry you over the Static Sea. Each lives in its own biome, and the Menagerie keeps a pair of each."],
    [check("Read on")], deps=["start"], rewards=[levels(1)], icon=EB + "ashgrazer_spawn_egg")
for (key, title, tasks, desc), (x, y) in zip(ANIMALS, fan(2, -2.5, 4.5, len(ANIMALS), -85, 15)):
    l.q(key, x, y, title, [desc], tasks, deps=["animals"], rewards=[levels(2)], icon=EB + key + "_spawn_egg")
CONSTRUCTS = [("entropy_zombie", "The Entropy Zombie", "A zombie half turned to stone. The first to come out once Ada's relay is lit."),
              ("entropy_skeleton", "The Entropy Skeleton", "Stone and copper, its arm a stone blade. Out after the first general falls."),
              ("entropy_blaze", "The Entropy Blaze", "Hovers and throws violet bolts, and now and then an arc that paralyzes. Out after three generals fall."),
              ("resonator", "The Entropy Resonator", "Flies on a jet pack faster than you can run and punches; its forks hum before it throws an arc. Out after five generals fall.")]
l.q("constructs", 2, 2.5, "Entropy's Constructs", [
    "Once Ada's relay is lit, Entropy's constructs come out of the Fold's dark: stone split with violet light, and copper. Only the charged Blade really harms them, and they grow tougher with every general that falls. They drop ash for the Remaker, and copper."],
    [check("Read on")], deps=["start"], rewards=[levels(1)], icon=EB + "entropy_zombie_spawn_egg")
spots = fan(2, 2.5, 4.5, len(CONSTRUCTS) + 1, -15, 85)
for (key, title, desc), (x, y) in zip(CONSTRUCTS, spots):
    l.q(key, x, y, title, [desc], [kill(EB + key, title=f"Break {title[4:]}", icon=EB + key + "_spawn_egg")], deps=["constructs"], rewards=[levels(3)],
        icon=EB + key + "_spawn_egg")
l.q("waves", *spots[-1], "The Failsafe's Waves", [
    "On nights you're at a fortress you've taken back, the failsafe may strike it. It cuts the fortress's power, so nothing in it runs, and sends constructs at its vault. If they break the vault's seal, its Relic sleeps until the wave is over.",
    "",
    "The Bastion's turned sentries bite constructs as the Blade does. Break a wave, and you salvage sentries from it to defend your other fortresses."],
    [item(EB + "sentry", title="A salvaged sentry")], deps=["constructs"], rewards=[levels(5)], icon=EB + "sentry")

# ---------------------------------------------------------------- Item rewards
# Every quest's items, beside its levels (drafts, to confirm). What a stretch of the story is short of (the Fold grows
# almost no wood, and food is scarce on purpose), and what the next one needs: a saddle before the Static Sea, sugar for
# the Lightless's moths, cobblestone to bridge the Heights, seamstone for the Spire's pylon, the lattice's netherite and
# nether star. A Core's quest gives golden apples for the fight ahead; a vault's adds to its spoils, never repeats them.
GA = "minecraft:golden_apple"
REWARDS = {
    "prologue": {
        "welcome": [("minecraft:bread", 6), ("minecraft:torch", 16)], "gear": [("minecraft:oak_log", 8)],
        "fold": [("minecraft:cooked_mutton", 4)], "signal": [("minecraft:lantern", 2)],
        "jei": [("minecraft:apple", 3)], "map": [("minecraft:compass", 1)],
    },
    "stokehold": {
        "arrive": [("minecraft:coal", 16)], "fall": [(GA, 2)], "relay": [("mekanism:basic_universal_cable", 16)],
        "vault": [("minecraft:coal_block", 4)], "orders": [("minecraft:cooked_mutton", 8)], "charge": [("minecraft:coal", 16)],
    },
    "hoard": {
        "blight": [("minecraft:bread", 4)], "arrive": [("ironvault:cable", 16)], "flux": [("fluxnetworks:flux_point", 1)],
        "fall": [(GA, 2)], "vault": [("ironvault:iron_storage_disk", 2)], "orders": [("minecraft:saddle", 1)],
    },
    "foundry": {
        "sea": [("minecraft:dried_kelp", 16)], "veil": [("mekanism:basic_universal_cable", 16)], "fall": [(GA, 2)],
        "drained": [("minecraft:raw_iron", 16)], "vault": [("minecraft:iron_block", 2)], "remaker": [("minecraft:diamond", 2)],
        "orders": [("minecraft:baked_potato", 8)],
    },
    "crucible": {
        "cinders": [("minecraft:cooked_mutton", 6)], "arrive": [("minecraft:coal", 32)], "fall": [(GA, 2)],
        "vault": [("ironvault:blank_pattern", 16)], "line": [("minecraft:raw_copper", 16), ("minecraft:raw_gold", 16)],
        "autocraft": [("ironvault:blank_pattern", 16)], "orders": [("minecraft:bread", 6)],
    },
    "garden": {
        "glow": [("minecraft:glowstone_dust", 8)], "arrive": [("minecraft:bone_meal", 16)], "fall": [(GA, 2)],
        "vault": [("mysticalagriculture:prosperity_shard", 8)],
        "tend": [("minecraft:wheat_seeds", 16), ("minecraft:carrot", 8), ("minecraft:potato", 8)],
        "orders": [("minecraft:pumpkin_pie", 2)],
    },
    "menagerie": {
        "gale": [("minecraft:cooked_chicken", 4)], "arrive": [("minecraft:wheat", 16)], "fall": [(GA, 2)],
        "vault": [("hostilenetworks:blank_data_model", 2)], "lab": [("hostilenetworks:prediction_matrix", 16)],
        "orders": [("minecraft:sugar", 8)],
    },
    "bastion": {
        "lightless": [("minecraft:lantern", 4)], "arrive": [("minecraft:shield", 1)], "fall": [(GA, 2)],
        "vault": [("mffs:focus_matrix", 4)], "wards": [("mffs:fortron_capacitor", 1)], "orders": [("minecraft:cobblestone", 64)],
    },
    "waystation": {
        "heights": [("minecraft:golden_carrot", 6)], "arrive": [("waystones:return_scroll", 2)], "fall": [(GA, 2)],
        "vault": [("waystones:warp_plate", 1)], "orders": [("minecraft:golden_carrot", 6)],
    },
    "spire": {
        "seam": [("minecraft:golden_carrot", 6)], "arrive": [("mekanism:ultimate_universal_cable", 16)],
        "fall": [("minecraft:enchanted_golden_apple", 1)], "vault": [("mekanism:elite_energy_cube", 1)],
        "last_order": [(EB + "seamstone", 8)], "plans": [("minecraft:nether_star", 1)],
    },
    "way_out": {
        "gate": [("minecraft:netherite_ingot", 4)], "lattice": [("minecraft:experience_bottle", 16)],
        **{"pylon_" + g: [("minecraft:experience_bottle", 8)] for g, _, _ in PYLONS},
        "battery": [("minecraft:enchanted_golden_apple", 1)], "last_stand": [(GA, 4)],
        "remnant": [("minecraft:beacon", 1)], "home": [("minecraft:cake", 1), ("minecraft:firework_rocket", 16)],
    },
    "home": {
        "hall": [("minecraft:firework_rocket", 16)], "ada": [("minecraft:cookie", 8)], "power": [("fluxnetworks:flux_point", 2)],
        "servers": [("ironvault:speed_upgrade", 2)], "glasshouse": [("minecraft:bone_meal", 32)],
        "ore": [("minecraft:raw_iron", 32)], "factory": [("sfm:disk", 2)], "lab": [("hostilenetworks:prediction_matrix", 16)],
        "armory": [(GA, 2)], "travel": [("waystones:warp_scroll", 4)], "wards": [("mffs:id_card", 1)],
        "observatory": [("minecraft:firework_rocket", 8)], "stables": [("minecraft:lead", 2)],
        "trophies": [("minecraft:item_frame", 4)],
    },
    "living": {
        "start": [("minecraft:bread", 2)], "animals": [("minecraft:shears", 1), ("minecraft:bucket", 1)],
        "ashgrazer": [("minecraft:wheat", 8)], "glassback": [("minecraft:sand", 16)], "cinder_goat": [("minecraft:wheat", 8)],
        "lanternmoth": [("minecraft:sugar", 8)], "tideskate": [("minecraft:cod", 4)], "stormfinch": [("minecraft:wheat_seeds", 8)],
        "constructs": [("minecraft:iron_ingot", 4)], "entropy_zombie": [("minecraft:copper_ingot", 8)],
        "entropy_skeleton": [("minecraft:copper_ingot", 8)], "entropy_blaze": [(GA, 1)], "resonator": [(GA, 2)],
        "waves": [(EB + "sentry", 1)],
    },
}
for c in ch:
    table = REWARDS[c.key]
    assert set(table) == {q["key"] for q in c.quests}, (c.key, set(table) ^ {q["key"] for q in c.quests})
    for q in c.quests:
        # Items first, then the levels.
        q["rewards"] = [give(i, n) for i, n in table[q["key"]]] + q["rewards"]

# ---------------------------------------------------------------- Writing it out
out = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../..")
qdir = os.path.join(out, "config/ftbquests/quests")
shutil.rmtree(qdir, ignore_errors=True)
build(ch, out)
with open(os.path.join(qdir, "data.json5"), "w") as fh:
    fh.write(j5({"version": 13, "default_reward_team": False, "default_consume_items": False, "default_autoclaim_rewards": "disabled",
                 "default_quest_shape": "circle", "default_quest_disable_jei": False, "emergency_items_cooldown": 300,
                 "drop_loot_crates": False, "disable_gui": False, "grid_scale": 0.5, "pause_game": False,
                 "lock_message": "", "progression_mode": "linear", "detection_delay": 20, "show_lock_icons": True,
                 "drop_book_on_death": False, "fallback_locale": "en_us", "icon": {"id": EB + "eternal_crown", "count": 1}}) + "\n")
with open(os.path.join(qdir, "chapter_groups.json5"), "w") as fh:
    fh.write(j5({"chapter_groups": []}) + "\n")
with open(os.path.join(qdir, "lang/en_us/file.json5"), "w") as fh:
    fh.write(j5({"file.0000000000000001.title": "The Eternal Blade 2"}) + "\n")
print(sum(len(c.quests) for c in ch), "quests in", len(ch), "chapters")
