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
- Textures drawn by a script in `tools/gen/` (the Fold's ash and ashstone: `fold_blocks.py`) are changed in the
  script, not the PNG files; run it from the repo's root.
- Write player-facing text in the lang file (`assets/eternalblade2/lang/en_us.json`), not in code.
- Keep the pack small: a mod comes in because a fortress hands its system to the player, the gear needs it, or it makes
  the game run or read better (MODS.md says which).
