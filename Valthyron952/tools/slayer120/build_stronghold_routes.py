"""Stronghold routes from the RS3 wiki, with landing tiles surveyed in the paired 950 map.

Run NavigationValidate on the generated candidate file before appending its output to the
production navigation table. The local wiki map frames are already established by Slayer11P2.
"""
import pathlib
import sys

# id, cache name, source x/y, option, destination x/y. All endpoints are plane zero.
# The wiki map explicitly identifies both Vault exits and the Famine rope back to Vault.
# Bone Chain explicitly returns to Barbarian Village. Unspecified escape ropes are omitted.
ROUTES = [
    (16154, "Entrance", 3081, 3420, "Climb-down", 1859, 5243),
    (16148, "Ladder", 1859, 5244, "Climb-up", 3081, 3421),
    (16148, "Ladder", 1913, 5226, "Climb-up", 3081, 3421),
    (16149, "Ladder", 1902, 5222, "Climb-down", 2042, 5245),
    (16080, "Ladder", 2042, 5246, "Climb-up", 1902, 5221),
    (16078, "Rope", 2017, 5210, "Climb-up", 1902, 5221),
    (16081, "Ladder", 2026, 5218, "Climb-down", 2123, 5252),
    (16114, "Dripping vine", 2123, 5251, "Climb-up", 2026, 5217),
    (16115, "Dripping vine", 2148, 5284, "Climb-down", 2358, 5215),
    (16049, "Boney ladder", 2358, 5216, "Climb-up", 2148, 5283),
    (16048, "Bone Chain", 2309, 5240, "Climb-up", 3081, 3421),
    (16048, "Bone Chain", 2350, 5215, "Climb-up", 3081, 3421),
]

source = ("Slayer120 Stronghold access: https://runescape.wiki/w/Stronghold_of_Security; "
          "https://runescape.wiki/w/Map:Stronghold_of_Security; "
          "https://runescape.wiki/w/Bone_Chain (fetched 2026-10-03); "
          "950 map surveyed; arrival is a free adjacent tile of the corresponding exit")
out = pathlib.Path(sys.argv[1])
out.parent.mkdir(parents=True, exist_ok=True)
with out.open("w", encoding="utf-8", newline="\n") as stream:
    for npc, name, x, y, option, dx, dy in ROUTES:
        # These floors are separate map squares, not plane changes; ENTER/EXIT are the
        # existing navigation engine's representation of such non-local passages.
        fields = [npc, name, x, y, 0, option, "ENTER" if option == "Climb-down" else "EXIT",
                  dx, dy, 0, "", "", "", "", source]
        stream.write("\t".join(map(str, fields)) + "\n")
