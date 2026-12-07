"""Pin the real universal special-attack row and worn ring of vigour in revision950."""
import hashlib
import sys
from pathlib import Path

sys.dont_write_bytecode = True
ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "tools"))
import cache950 as cache

row = cache.params(28430)
assert cache.enum(6737)[16] == 28430
assert row[2793] == 16 and row[2794] == "Weapon Special Attack"
assert row[2799] == 5 and row[2807] == 1 and row[4329] == 1
assert row[2802] == 26105
keys = [(22, 28430 >> 5, 28430 & 31), (17, 6737 >> 8, 6737 & 255),
        (19, 19669 >> 8, 19669 & 255), (8, 26105, 0), (2, 69, 27169)]
assert cache.archive(2, 69)[27169].hex() == '01000e6002151500'
pins = {"%d.%d.%d" % key: hashlib.sha256(cache.archive(key[0], key[1])[key[2]]).hexdigest() for key in keys}
path = ROOT / "Valthyron952/resources/native950/weapon-special-core-950.properties"
expected = "# Universal Constitution row16 and worn ring19669; current Wiki37070805/37054163.\n" + "".join(f"{k}={v}\n" for k, v in sorted(pins.items()))
if "--write" in sys.argv:
    path.write_text(expected, encoding="ascii")
else:
    assert path.read_text(encoding="ascii") == expected
print("PASS universal weapon special core: 5 cache pins, authored row16 and Classic Interface bit")
