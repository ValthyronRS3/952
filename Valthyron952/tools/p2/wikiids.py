# SKILLS11P2 hunter: resolve wiki item names to infobox ids via the Bucket API, cross-checked with dumps/items.txt.
import json, sys, urllib.request, urllib.parse
DUMP = r'C:\Users\developer\Desktop\950RevTest\dumps\items.txt'
names = {}
noted = {}
for line in open(DUMP, encoding='utf-8'):
    if line.startswith('#') or line.startswith('ID\t'): continue
    p = line.rstrip('\n').split('\t')
    if len(p) < 2: continue
    i = int(p[0]); names[i] = p[1]
    if len(p) > 2 and p[2].startswith('noted; base='): noted[int(p[2].split('=')[1])] = i
def bucket(q):
    url = 'https://runescape.wiki/api.php?action=bucket&format=json&query=' + urllib.parse.quote(q)
    req = urllib.request.Request(url, headers={'User-Agent': 'Valthyron952-skills11p2-hunter'})
    return json.load(urllib.request.urlopen(req))
def ids(name):
    q = "bucket('infobox_item').select('page_name','item_id','version_anchor').where('page_name',%s).run()" % json.dumps(name).replace('"', "'") if "'" not in name else None
    if q is None:
        q = 'bucket("infobox_item").select("page_name","item_id","version_anchor").where("page_name",%s).run()' % json.dumps(name)
    r = bucket(q)
    out = []
    for row in r.get('bucket', []):
        v = row.get('item_id')
        if isinstance(v, list): out += [(int(x), row.get('version_anchor','')) for x in v]
        elif v: out.append((int(v), row.get('version_anchor','')))
    return out
if __name__ == '__main__':
    for n in sys.argv[1:]:
        found = ids(n)
        good = [(i, a) for i, a in found if names.get(i) == n]
        print(n, '|', ' '.join('%d%s%s' % (i, ('[' + a + ']') if a else '', '' if names.get(i) == n else '!' + str(names.get(i))) for i, a in found), '| noted:', ' '.join(str(noted.get(i, '-')) for i, a in good))
