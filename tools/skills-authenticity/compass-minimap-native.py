from pathlib import Path
import sys
sys.dont_write_bytecode = True
root = Path(__file__).resolve().parents[2]
sys.path[:0] = [str(root/'temp/bosses/reverse-libs'), str(root/'tools')]
from dis950 import Image, EXE_950, fmt
img = Image(EXE_950)
for name, va, size, data, executable in img.secs:
    if not executable:
        continue
    start = 0
    while True:
        pos = data.find((1339).to_bytes(4, 'little'), start)
        if pos < 0:
            break
        start = pos + 4
        print('CONTENT1339 immediate', hex(va + pos))
        for instruction in img.dis(va + max(0, pos-20), 80):
            print(fmt(instruction))
