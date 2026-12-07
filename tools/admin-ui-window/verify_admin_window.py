#!/usr/bin/env python3
"""Pin and independently verify the current-cache primitives used by the admin window.

This is a read-only cache probe. --write updates only the derived pins and evidence.
"""
import argparse
import hashlib
import json
import sys
from pathlib import Path

sys.dont_write_bytecode = True
ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "tools"))
import verify_950_components as c


def derive():
    mapping = json.loads((ROOT / "protocol-analysis/ui-scripts-950-evidence.json").read_text())["opcodeMap947to950"]
    inverse = {int(v["opcode950"], 16): int(k, 16) for k, v in mapping.items()}
    pins, components, scripts = {}, {}, {}

    def pin(index, group, file):
        raw = c.archive(index, group)[file]
        pins[f"{index}.{group}.{file}"] = hashlib.sha256(raw).hexdigest()
        return raw

    for child in range(12):
        components[str(child)] = c.decode(pin(3, 1312, child))
    assert components["0"]["type"] == 0 and components["0"]["parent"] == -1
    assert not any(k.startswith("on") for k in components["0"])
    assert components["1"]["parent"] == 0
    assert components["2"]["type"] == 0 and components["2"]["parent"] == 1
    assert components["3"]["type"] == 0 and components["3"]["parent"] == 1
    assert components["4"]["parent"] == components["5"]["parent"] == 3
    assert components["4"]["type"] == 0 and components["4"]["noClickThrough"]
    assert components["7"]["type"] == 0 and components["7"]["parent"] == 1
    assert not any(k.startswith("on") for k in components["7"])
    assert all(not any(k in row for k in ("onTimer", "onVarpTransmit", "onVarcTransmit", "onInvTransmit"))
               for row in components.values())

    pending = [(sid, True) for sid in [11, 152, 11627, 10410, 10413, 10414, 13268, 11145]]
    pending.extend((sid, False) for sid in [1364, 8389, 2026, 1713, 19620, 7791, 31, 36])
    pending.extend((row["onLoad"][0], False) for row in components.values() if "onLoad" in row)
    followed = set()
    while pending:
        sid, recursive = pending.pop()
        if sid in followed or str(sid) in scripts and not recursive:
            continue
        instructions, metadata = c.cs.decode(pin(12, sid, 0), inverse, c.cs.WIDTHS950_CLIENT)
        scripts[str(sid)] = {"metadata": metadata.hex(), "instructions": c.cs.lines(instructions)}
        if recursive:
            followed.add(sid)
            pending.extend((argument, True) for _, _, opcode, argument, _ in instructions if opcode == 0x895)

    def pairs(sid):
        instructions, _ = c.cs.decode(c.archive(12, sid)[0], inverse, c.cs.WIDTHS950_CLIENT)
        return [(opcode, argument) for _, _, opcode, argument, _ in instructions]

    # The text helper appends a type4 child at the current child count, then applies
    # explicit size, absolute position, text, font, shadow and colour.
    assert pairs(152)[:5] == [(0x35e, 0), (0x511, (0, 4)), (0x35e, 0), (0x7b2, 0), (0x691, 0)]
    assert len(pairs(152)) == 24
    assert (0x1f1, 0) in pairs(152) and (0x742, 0) in pairs(152) and (0x08f, 0) in pairs(152)
    # The actor helper creates the caller's precise index and installs op1; it never
    # submits a dialogue response or performs the represented admin operation.
    assert pairs(11627)[4:8] == [(0x35e, 0), (0x511, (0, 4)), (0x35e, 2), (0x691, 0)]
    assert (0x83c, 0) in pairs(11627)
    assert pairs(11) == [(0x35e, 0), (0x005, 0), (0x495, 0)]
    assert pairs(11145) == [(0x35e, i) for i in range(5)] + [(0x055, 0), (0x495, 0)]
    assert pairs(13268) == [(0x35e, i) for i in range(5)] + [(0x7c5, 0), (0x495, 0)]

    styles = {}
    for struct in range(4206, 4213):
        pin(22, struct >> 5, struct & 31)
        styles[str(struct)] = c.cs.cache.params(struct)
    assert styles["4206"][4402] == 4212
    assert styles["4208"][3808] == styles["4208"][3807] == 8
    # Include the nine-slice normal/hover/press/disabled/selected sprites.
    for sprite in range(31606, 31651):
        for file in c.archive(8, sprite):
            pin(8, sprite, file)
    for child in (733, 736):
        pin(3, 1477, child)

    # The native input's nested full-size containers subtract 18 + 16 pixels.
    # CS2026's title/input positioning requires at least 80 pixels after these
    # insets; a 120-pixel host leaves 86 and fits the 20-pixel input line.
    frame_content = c.decode(pin(3, 1418, 2))
    input_content = c.decode(pin(3, 1469, 1))
    assert frame_content["hMode"] == input_content["hMode"] == 1
    assert frame_content["h"] == 18 and input_content["h"] == 16
    input_height = 120 - frame_content["h"] - input_content["h"]
    input_y = (input_height - 80) // 2 + 60
    assert input_y + 20 <= input_height

    facts = {
        "interface": 1312, "size": [800, 540], "canvas": 0, "background": 2,
        "inputHost": 7, "inputRectangle": [480, 267, 293, 120],
        "clickShield": {"component": 4, "parent": 3, "noClickThrough": True,
                        "originalRowsCleared": True, "scrollbar5HiddenAndRetained": True},
        "inputInsets": {"frame": 18, "input": 16, "usableHeight": input_height,
                        "textTop": input_y, "textHeight": 20},
        "centralHost": "1477:736", "centralWrapper": "1477:733",
        "categories": {"physical": [0, 13], "logical": [0, 13]},
        "tools": {"physical": [14, 23], "logical": [20, 29]},
        "controls": {"physical": [24, 32], "logical": [120, 128]},
        "text": "CS152(parent,width,height,x,y,font,colour,text); append after all actors",
        "actor": "CS11627(parent,mode,index,x,y,width,height,primary,alternate,tooltip); mode1 enables op1",
        "backdrop": "CS10410(parent,-1,4206,x,y,width,height,0,selected,label); separate decoration layer",
        "event": "IF_BUTTON option1, interface1312, component0, physical actor slot, absent item -1",
        "limitation": "Independent cache/packet evidence; native pixel appearance requires a connected client.",
    }
    resource = "# Current native admin window primitives; tools/admin-ui-window/verify_admin_window.py\n"
    resource += "count=" + str(len(pins)) + "\n"
    resource += "".join(k + "=" + v + "\n" for k, v in sorted(pins.items()))
    evidence = json.dumps({"facts": facts, "components": components, "styles": styles, "scripts": scripts, "pins": pins}, indent=2) + "\n"
    return resource, evidence


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--write", action="store_true")
    args = parser.parse_args()
    resource, evidence = derive()
    resource_path = ROOT / "Valthyron952/resources/native950/admin-window-950.properties"
    evidence_path = ROOT / "protocol-analysis/admin-window-950-evidence.json"
    if args.write:
        resource_path.write_text(resource)
        evidence_path.write_text(evidence)
    else:
        assert resource_path.read_text() == resource
        assert evidence_path.read_text() == evidence
    print("PASS: native admin window canvas, controls, contiguous actors, style assets and central mount")


if __name__ == "__main__":
    main()


