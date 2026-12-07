# SKILLS11P2 hunter: build hunter-implings-950.tsv rows from the 12 "<X> impling jar" wiki pages (main tables).
import re, sys, math
from fractions import Fraction
import os; sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from wikiids import ids, names, noted
W = r'C:\Users\developer\Desktop\950RevTest\temp\skills11p2\wiki'
# name, jar item, level, gielinor xp, puro xp, npc ids (Gielinor, Puro-Puro) - wiki "Implings"/"Impling netting" tables,
# npc ids = each creature page infobox "id" (checked by name in dumps/npcs.txt)
IMPS = [('Baby', 11238, 17, 25, 20, '1028,6055'), ('Young', 11240, 22, 65, 48, '1029,6056'),
        ('Gourmet', 11242, 28, 113, 82, '1030,6057'), ('Earth', 11244, 36, 177, 126, '1031,6058'),
        ('Essence', 11246, 42, 225, 160, '1032,6059'), ('Eclectic', 11248, 50, 289, 205, '1033,6060'),
        ('Spirit', 15513, 54, 321, 227, '7866,7904'), ('Nature', 11250, 58, 353, 250, '1034,6061'),
        ('Magpie', 11252, 65, 409, 289, '1035,6062'), ('Ninja', 11254, 74, 481, 339, '6053,6063'),
        ('Dragon', 11256, 83, 553, 390, '6054,6064'), ('Kingly', 15517, 91, 617, 434, '7903,7906')]
cache = {}
def resolve(name, isnoted):
    if name not in cache:
        found = ids(name)
        good = [i for i, a in found if names.get(i) == name]
        if not good:
            stem = re.sub(r' [(].*[)]$', '', name)
            good = [i for i, a in found if names.get(i) == stem]
            if good: print('STEM %s -> %s %s' % (name, good, found), file=sys.stderr)
        if not good:
            cands = sorted(i for i, n in names.items() if n == name and i not in noted.values())
            withnote = [i for i in cands if i in noted]
            good = withnote or cands
            print('FALLBACK %s -> %s (candidates %s)' % (name, good[:1], cands), file=sys.stderr)
            if not good: raise SystemExit('NO ID for ' + name)
        cache[name] = good[0]
    base = cache[name]
    if isnoted:
        if base not in noted: raise SystemExit('NO NOTE for ' + name)
        return noted[base]
    return base
LINE = re.compile(r'\{\{DropsLineReward\|name=([^|}]+)\|quantity=([^|}]+)\|rarity=([^|}]+?)(?:\||\}\})')
out = []
for imp, jar, lvl, xp, puro, npcs in IMPS:
    text = open(os.path.join(W, imp + '_impling_jar.wikitext'), encoding='utf-8').read()
    body = text.split('==Loot==')[1].split('==Drop sources')[0]
    rows = []
    section = 'main'
    for raw in body.split('\n'):
        h = re.match(r'===\s*(.+?)\s*===', raw)
        if h: section = h.group(1).lower(); continue
        m = LINE.search(raw)
        if not m: continue
        name, qty, rar = m.group(1).strip(), m.group(2).strip(), m.group(3).strip()
        if name == 'Impling jar': continue
        if section == 'rare':  # kingly: 1/28 rare table, inner weights 20/10/5/1 of 36 (page prose + #expr)
            inner = int(re.search(r'1/28 \* (\d+)/36', rar).group(1)); p = Fraction(1, 28) * Fraction(inner, 36)
        else:
            p = Fraction(rar)
        isnoted = 'noted' in qty
        q = qty.replace('(noted)', '').strip()
        qs = [x.strip() for x in q.split(',')]
        for qq in qs:
            lo, hi = (qq.split('-') + [qq])[:2] if '-' in qq else (qq, qq)
            rows.append([p / len(qs), resolve(name, isnoted), int(lo), int(hi), name])
    total = sum(r[0] for r in rows)
    den = 1
    for r in rows: den = den * r[0].denominator // math.gcd(den, r[0].denominator)
    giel, puroid = npcs.split(',')
    out.append('IMPLING\t%s impling\t%d\t%d\t%d\t%s\t%d\t%s' % (imp, jar, lvl, xp, giel, puro, puroid))
    for r in rows:
        out.append('MAIN\t%d\t%d\t%d\t%d\t%d\t%s' % (jar, int(r[0] * den), r[1], r[2], r[3], r[4]))
    if imp == 'Kingly':
        out.append('TERT\t%d\t100\tTRISKELION\t1\t1\tCrystal triskelion fragment' % jar)
    sys.stderr.write('%s total=%s den=%d rows=%d\n' % (imp, total, den, len(rows)))
sys.stdout.buffer.write(('\n'.join(out) + '\n').encode('ascii'))
