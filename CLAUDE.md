# The Eternal Blade 2

README.md explains the repo: the packwiz pack and the companion mod in `mod/`. DESIGN.md is the plan; keep it in step
with what's built, and mark anything decided without John as **(to confirm)**.

## Working on it

- Build the companion mod: `cd mod && ./gradlew build`, with `JAVA_HOME` set to a JDK 25.
- After changing anything the pack ships (mods, config), run `packwiz refresh` so `index.toml` and `pack.toml` match.
- Never commit mod jars: mods are `.pw.toml` files.
- The mod ID is `eternalblade2` and the package `dev.eternalblade2`. Code carried over from The Eternal Blade
  (jdelano/eternal-blade, `mod/src/main/java/dev/eternalblade`) is renamed into them; say in the commit where it came
  from, so fixes can travel between the two.
- Textures drawn by `tools/gen/textures.py` (the Fold's ash and ashstone, Ada's relay, the Stoker, the orders) are
  changed in the script, not the PNG files; run it from the repo's root. The menus' copy of the key art
  (`textures/gui/menu_art.png`) is made by it from `config/fml/eternal-blade-2-loading.png`, which the loading screen
  and the FancyMenu layouts also show: change that picture, then run the script.
- The opening telling's cards are painted by `tools/gen/telling_art.py` (and the ending's by `ending_art.py`): change
  the script, or put a painting in `tools/gen/telling/` to stand in for a card, then run it.
- The quest book (`config/ftbquests/quests`) is written by `tools/gen/quests.py`: change the script, not those files,
  and run it from anywhere. Run it again after testing the book in game, since FTB Quests rewrites the files when it
  reloads.
- Set the pack's version with `tools/set_version.py`: the title screen shows it too.
- Write player-facing text in the lang file (`assets/eternalblade2/lang/en_us.json`), not in code.
- Keep the pack small: a mod comes in because a fortress hands its system to the player, the gear needs it, or it makes
  the game run or read better (MODS.md says which).

## Testing in game

- A world keeps the generator it was made with: try anything about the Fold in a new world.
- `./gradlew runServer` makes one without a player. With RCON switched on in `mod/run/server.properties`, commands
  can be sent to it reliably (the dev client's typed chat drops keys). Set `pause-when-empty-seconds=0` there too:
  an empty server stops ticking after a minute, and force-loaded chunks then never load. `/forceload add` over a
  fortress's chunks builds it (the log says where each will stand, and which way it runs from its gate);
  `/eternalblade2 energy <pos>` shows a block's FE from each side, and `... fill <amount>` pushes FE into it.
- `/execute positioned <x> 64 <z> run locate biome <biome>` answers from the biome source without generating
  anything, so a grid of them over RCON maps where a biome lies (how the Static Sea's size was tuned).
- A general on the Eternal scale (the Quartermaster) keeps its body in its `body` tag. `/damage <it> 10000
  eternalblade2:eternal_blade` lands a charged Blade hit; a charged Blade is
  `eternalblade2:eternal_blade[eternalblade2:energy=60000L]`. The dev client's chat log goes to `run/logs/latest.log`
  (`[CHAT]` lines), which is the way to read a command's answer there.
- Mekanism's blocks placed by code: a Heat Generator gives power only out of its front, and a machine or energy cube
  comes with every side switched off, because Mekanism keeps the default side configuration on the item. Give the
  block entity a fresh stack's components (`applyComponentsFromItemStack`, as fold/Foundry does) to set them.
- `getEntitiesOfClass` without a predicate skips spectators, so messages sent to the players in a fortress don't reach
  a spectating tester.
