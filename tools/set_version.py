#!/usr/bin/env python3
"""Sets the pack's version everywhere it's written down, so the game always shows the real one:

    pack.toml                                                         what the pack is called and says it is
    config/fancymenu/customization/eternal_blade_2_title_screen.txt   the title screen's top left corner

    python3 tools/set_version.py 0.2.0     sets it (then run packwiz refresh)
    python3 tools/set_version.py           says what each file has, and fails if they differ

Carried over from The Eternal Blade (jdelano/eternal-blade, tools/set_version.py), without its Better Compatibility
Checker config, which this pack doesn't have.
"""
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
PACK = ROOT / "pack.toml"
TITLE = ROOT / "config/fancymenu/customization/eternal_blade_2_title_screen.txt"

NAME = "The Eternal Blade 2"
VERSION = r"\d+\.\d+\.\d+"
# The one line of each file that holds the version: what's before it, the version, what's after.
LINES = {
    PACK: re.compile(rf'^(version = ")({VERSION})(")$', re.M),
    TITLE: re.compile(rf"^(  source = {NAME} )({VERSION})()$", re.M),
}


def read(path):
    found = LINES[path].findall(path.read_text())
    if len(found) != 1:
        sys.exit(f"{path.relative_to(ROOT)}: expected one version line, found {len(found)}")
    return found[0][1]


def write(path, version):
    read(path)
    path.write_text(LINES[path].sub(rf"\g<1>{version}\g<3>", path.read_text()), newline="\n")


def main():
    if len(sys.argv) > 2:
        sys.exit(__doc__)
    if len(sys.argv) == 2:
        version = sys.argv[1]
        if not re.fullmatch(VERSION, version):
            sys.exit(f"Not a version like 0.2.0: {version}")
        for path in LINES:
            write(path, version)
    versions = {path: read(path) for path in LINES}
    for path, version in versions.items():
        print(f"{version}  {path.relative_to(ROOT)}")
    if len(set(versions.values())) > 1:
        sys.exit("The versions differ: run tools/set_version.py with the right one.")


if __name__ == "__main__":
    main()
