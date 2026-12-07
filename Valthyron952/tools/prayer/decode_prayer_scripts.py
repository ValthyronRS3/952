# Read-only: decodes the client scripts this stream relies on with tools/verify_950_ui_scripts.py and the saved 947->950 opcode map.
# Usage (from C:/Users/developer/Desktop/950RevTest/tools): python <worktree>/tools/prayer/decode_prayer_scripts.py 2300 2299 ...
import sys, json
from pathlib import Path
sys.path.insert(0, r'C:\Users\developer\Desktop\950RevTest\tools')
import verify_950_ui_scripts as v
ev = json.load(open(r'C:\Users\developer\Desktop\950RevTest\protocol-analysis\ui-scripts-950-evidence.json'))
inverse = {int(row['opcode950'],16): int(k,16) for k,row in ev['opcodeMap947to950'].items()}
v.cache.FLAT = Path(r'C:\Users\developer\Desktop\950RevTest\cache')
v.cache.archive.cache_clear(); v.cache.reference.cache_clear()
for sid in [int(a) for a in sys.argv[1:]]:
    data = v.cache.archive(12, sid)[0]
    print('===== script %d (%d bytes) sha256=%s' % (sid, len(data), v.sha(data)))
    try:
        ins, tail = v.decode(data, inverse)
        for line in v.lines(ins): print(line)
    except Exception as e:
        print('DECODE FAILED:', e)
