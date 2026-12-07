"""Derive candidates from saved Wiki pins and the Wiki's explicit map-30 transforms.

This writes candidates only. Verify cache NPC hashes and full footprints before deployment.
Usage: python build_tarn_spawns.py output.tsv
"""
import json
import pathlib
import re
import sys

evidence = pathlib.Path(__file__).parent / "evidence" / "tarn"
mapping = json.loads((evidence / "map30-transform.json").read_text(encoding="utf-8-sig"))
assert mapping["id"] == 30 and mapping["internal_name"] == "undead_dungeon"


def world(x, y):
    matches = []
    for area in mapping["subarea"]:
        source, target = area["src"], area["dst"]
        if target["x1"] <= x <= target["x2"] and target["y1"] <= y <= target["y2"]:
            matches.append((x + source["x1"] - target["x1"],
                            y + source["y1"] - target["y1"], area["plane"]))
    assert len(matches) == 1, (x, y, matches)
    return matches[0]


raw = (evidence / "Terror_dog.wiki").read_text(encoding="utf-8-sig")
pins = re.findall(r"npcid:(541[78]),x:(\d+),y:(\d+)", raw)
assert len(pins) == 9
output = pathlib.Path(sys.argv[1])
with output.open("w", encoding="utf-8", newline="\n") as stream:
    for npc, local_x, local_y in pins:
        x, y, plane = world(int(local_x), int(local_y))
        stream.write(f"{npc}\t{x}\t{y}\t{plane}\t2\tTerror dog\t"
                     "Terror dog (Tarn's Lair; Wiki map30 x+3104,y+4568, plane0)\n")
assert world(49, 62) == (3185, 4598, 0), "Ring of slaying local pin changed"
print(f"Generated {len(pins)} terror dog candidates; ring arrival = {world(49, 62)}")
