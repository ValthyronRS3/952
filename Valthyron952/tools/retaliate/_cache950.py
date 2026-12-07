"""Read-only 950 cache access for the retaliate stream's probes.

`inspect_native947_interface_slots` resolves its flat cache from OPENNXT_CACHE_PATH and
otherwise defaults to the 947 cache, which silently shifts every interface component id.
Import this module FIRST; it pins the 950 cache and exposes the decoder handles.
"""
import json, os, sys
from pathlib import Path
sys.dont_write_bytecode = True
ROOT = Path(os.environ.get("REV950_PROJECT", r"C:\Users\developer\Desktop\950RevTest"))
os.environ["OPENNXT_CACHE_PATH"] = str(ROOT / "cache")
HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parent))
import verify_950_components as components          # noqa: E402
scripts = components.cs
assert Path(scripts.cache.FLAT).resolve() == (ROOT / "cache").resolve(), scripts.cache.FLAT
archive = components.archive
decode_component = components.decode
INVERSE = {int(v["opcode950"], 16): int(k, 16)
           for k, v in json.loads((ROOT / "protocol-analysis/ui-scripts-950-evidence.json").read_text())["opcodeMap947to950"].items()}
WIDTHS = dict(scripts.WIDTHS950_CLIENT)


def decode_script(sid):
    return scripts.decode(archive(12, sid)[0], INVERSE, WIDTHS)
