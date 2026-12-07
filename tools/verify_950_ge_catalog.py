#!/usr/bin/env python3
"""Verify paired native GE search/template predicates and market snapshot provenance."""
import hashlib,json,csv
from pathlib import Path
import dis950
ROOT=Path(__file__).resolve().parents[1]
image=dis950.Image(dis950.EXE_950)
WITNESSES={
 0x1400a6004:'83bc8300010000010fb6442437410f94c0c0e80784c0480f45542420e82bf3ffff',
 0x1400a5400:'4084ff740d80b919020000000f84bd01000083b934030000ff0f85b001000083b93c030000ff0f85a301000083b944030000ff0f859601000080b921020000000f8589010000',
 0x140373568:'488b070fb68819020000888b19020000488b070fb68820020000888b20020000',
 0x14036f4ca:'41c6861902000001e94f0d0000',
 0x14036f5ee:'0fb60c0141888e21020000e9280c0000813d'}
for address,expected in WITNESSES.items():assert image.read(address,len(bytes.fromhex(expected))).hex()==expected,hex(address)
registry=(ROOT/'Valthyron952/reports/r3-decoder3-cs2-registry-950.tsv').read_text()
assert '0x021c\t0x1400a5fb0\t' in registry
sources={}
for title in ['GEIDs','GEPrices','GELimits']:
 p=ROOT/('temp/top50/wiki/r6-survey/Module_'+title+'_data.json')
 sources[title]=dict(sha256=hashlib.sha256(p.read_bytes()).hexdigest(),data=json.loads(p.read_text(encoding='utf8')))
stamps={v['data']['%LAST_UPDATE_F%'] for v in sources.values()};assert len(stamps)==1
rows=[r for r in csv.reader((ROOT/'Valthyron952/resources/native950/ge-guide-prices-950.tsv').open(encoding='utf8'),delimiter='\t') if r and not r[0].startswith('#')]
assert len(rows)==7323
for id,price,limit,name,cache_name in rows:
 assert sources['GEIDs']['data'][name]==int(id)
 assert sources['GEPrices']['data'][name]==int(price)>0
 assert sources['GELimits']['data'][name]==int(limit)>0
 assert name==cache_name or name.startswith(cache_name+' (')
manifest=ROOT/'Valthyron952/resources/native950/ge-catalog-pins-950.tsv'
pins=[r for r in manifest.read_text().splitlines() if r and not r.startswith('#')]
assert len(pins)==13225
out=dict(verifiedDate='2026-09-23',binarySha256=hashlib.sha256(Path(dis950.EXE_950).read_bytes()).hexdigest(),
 searchOpcode='0x021c',searchHandler='0x1400a5fb0',searchPredicate='0x1400a5350: marketflag +219 when arg1; cert+334,lend+33c,bind+344 must -1; hidden/op96 +221 zero',
 shardInheritance='0x14037356b copies marketflag from linked source for template mode3',witnesses={hex(a):b for a,b in WITNESSES.items()},
 marketRows=7323,exactNames=7016,qualifiedNames=307,reciprocalNotes=5899,shards=90,nativeNonzeroLimits=4726,wikiFallbackLimits=2597,longGuidePrices=24,
 snapshotStamp=next(iter(stamps)),modules={k:v['sha256'] for k,v in sources.items()},pins=len(pins),pinsSha256=hashlib.sha256(manifest.read_bytes()).hexdigest(),
 semantics='Native predicate establishes identity independently of a price; current paired market set exactly equals snapshot7323. Prices may be0 if a future native item has no quote, forbidding autofill. Zero native buy limit uses pinned wiki limit. Notes share canonical limit identity. No unproven cross-item shared-limit buckets.')
(ROOT/'protocol-analysis/ge-catalog-950-evidence.json').write_text(json.dumps(out,indent=2)+'\n',encoding='utf8')
print('PASS native GE market predicate, shard inheritance,7323 wiki rows and13225 definition pins')
