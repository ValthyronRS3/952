from pathlib import Path
from collections import Counter
p=Path('tools/ability-pass/actionbar-inventory-2721.tsv')
rows=[line.split('\t') for line in p.read_text().splitlines() if line.startswith(('1\t','5\t','6\t'))]
print(Counter((r[0],r[-1]) for r in rows))
