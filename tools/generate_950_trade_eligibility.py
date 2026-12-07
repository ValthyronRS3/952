#!/usr/bin/env python3
"""Reproduce the strict Java definition-policy audit and pin its complete current950 transfer set."""
import csv,hashlib,json,subprocess,sys
from pathlib import Path
sys.dont_write_bytecode=True
import verify_950_components as cache
import dis950
ROOT=Path(__file__).resolve().parents[1]
JDK=Path(r'C:\Program Files\Eclipse Adoptium\jdk-8.0.472.8-hotspot\bin')
OUT=ROOT/'temp/top50-trade-eligibility'
OUT.mkdir(parents=True,exist_ok=True)
cp=(ROOT/'Valthyron952/build/runtime-classpath.txt').read_text(encoding='utf8').strip()
source=ROOT/'Valthyron952/game/com/rs/game/player/client/Native950TradeEligibility.java'
audit=ROOT/'protocol-analysis/trade-eligibility-950-audit.tsv'
subprocess.run([str(JDK/'javac.exe'),'-encoding','UTF-8','-proc:none','-sourcepath',str(OUT),'-cp',cp,'-d',str(OUT),str(source),str(ROOT/'tools/TradeEligibilityAudit.java')],check=True)
subprocess.run([str(JDK/'java.exe'),'-Xmx2g','-cp',str(OUT)+';'+str(ROOT/'Valthyron952/resources')+';'+cp,'com.rs.game.player.client.TradeEligibilityAudit',str(ROOT/'cache'),str(audit)],check=True)
rows=list(csv.DictReader(audit.open(encoding='utf8'),delimiter='\t'))
accepted={int(r['id']):int(r['canonical']) for r in rows if int(r['canonical'])>=0}
# Certificates use exactly this pinned template. Refused witnesses are pinned too.
witnesses=[799,23097,12158,29492,29494,13444,20937,36393,1127,12179,52312,30372,10033,4860]
manifest=dict(accepted)
for id in witnesses:manifest.setdefault(id,-1)
lines=['# Current950 definition-policy audit: id\tcanonical ordinary base (-1=dependency/refused witness)\tSHA256']
for id,base in sorted(manifest.items()):
 raw=cache.archive(19,id>>8)[id&255]
 lines.append('%d\t%d\t%s'%(id,base,hashlib.sha256(raw).hexdigest()))
resource=ROOT/'Valthyron952/resources/native950/trade-eligibility-950.tsv'
resource.write_bytes(('\r\n'.join(lines)+'\r\n').encode('utf8'))
image=dis950.Image(dis950.EXE_950)
assert image.read(0x14036f4ca,8).hex()=='41c6861902000001'
assert image.read(0x14037356b,7).hex()=='0fb68819020000'
proof=dict(definitions=len(rows),positiveOpcode65=sum(r['flag65']=='true' for r in rows),ordinaryBases=sum(i==b for i,b in accepted.items()),reciprocalNotes=sum(i!=b for i,b in accepted.items()),eligible=len(accepted),pins=len(manifest),
 policy='Positive raw opcode65 plus ordinary Drop, no template except exact reciprocal certificate799, no nonzero31/59/1047/3757/3758/3759 markers, no dungeon identities, valid named strict definition; pinned995 Coins exception; no instance state and valid quantity. This conservative subset deliberately does not assert completeness of retail trading.',
 legacy='ItemConstants.isTradeable910 ends with a permissive default after custom name/ID exceptions. Its ID/name policy is not used for current950 transfer authorization.',
 native=dict(binarySha256=hashlib.sha256(Path(dis950.EXE_950).read_bytes()).hexdigest(),opcode65Writer='0x14036f4ca writes ObjType+0x219=true; Java legacy field unnoted',writerHex=image.read(0x14036f4ca,13).hex(),templateCopy='0x14037356b copies ObjType+0x219 from linked source',copyHex=image.read(0x14037356b,13).hex()),
 sources=['https://runescape.wiki/w/Trading#Tradeability','https://runescape.wiki/w/Bond_price'],
 auditSha256=hashlib.sha256(audit.read_bytes()).hexdigest(),manifestSha256=hashlib.sha256(resource.read_bytes()).hexdigest(),
 note='flag178 and opcode69 are audited but never used as trade permission. Marker31 is not assumed to universally mean quest/untradeable; conservative exclusion also omits some otherwise tradeable special-disposal rows.')
(ROOT/'protocol-analysis/trade-eligibility-950-evidence.json').write_text(json.dumps(proof,indent=2)+'\n',encoding='utf8')
print('PASS generated trade eligibility: %d bases + %d notes = %d eligible identities; %d raw pins'%(proof['ordinaryBases'],proof['reciprocalNotes'],proof['eligible'],proof['pins']))
