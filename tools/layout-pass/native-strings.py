import re,sys
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2]
b=(root/'OpenNXT/data/clients/950/win64/original/rs2client.exe').read_bytes()
for m in re.finditer(rb'[ -~]{5,}',b):
 s=m.group().decode('ascii')
 if any(x in s.lower() for x in ('serverperm','perm_var','permvar','varc','layout')):print(hex(m.start()),s[:500])
