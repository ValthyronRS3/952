from pathlib import Path
import hashlib,json,sys
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as c
stage=root/'tools/skills-authenticity/artefact-stage';res=stage/'resources/native950';res.mkdir(parents=True,exist_ok=True)
data=json.loads((root/'protocol-analysis/skills-authenticity-validation-20260929/artefact-ui-cache.json').read_text())
keys=set()
def pin(i,g,f):
 assert f in c.archive(i,g),(i,g,f)
 keys.add((i,g,f))
def group(i,g):
 for f in c.archive(i,g):pin(i,g,f)
lines=['# A DB89 row, damaged item, restored item; C collection row, native completion bit.']
for rid,row in data['rows'].items():
 if row['table']==89:
  damaged=row['cols'].get('5',[[-1]])[0][0];restored=row['cols'].get('6',[[-1]])[0][0]
  lines.append('A\t%s\t%d\t%d'%(rid,damaged,restored));pin(2,41,int(rid))
  for ident in (damaged,restored):
   if ident>0:pin(19,ident>>8,ident&255)
bound={int(line.split('\t')[1]) for line in (root/'Valthyron952/resources/native950/archaeology/collections-ui-950.tsv').read_text().splitlines() if line.startswith('A\t')}
for rid in sorted(bound):
 row=data['collections'][str(rid)];bit=row['completedBit']
 pin(2,41,rid)
 if bit>=0:lines.append('C\t%d\t%d'%(rid,bit));pin(2,69,bit)
for ident in range(49952,49956):pin(19,ident>>8,ident&255)
for bit in (46463,):pin(2,69,bit)
for rid,row in data['rows'].items():
 if row['table'] in (82,83):pin(2,41,int(rid))
group(3,694)
for comp in (729,730,731):pin(3,1477,comp)
for sid in (8420,14914,14915,14916,14917,14918,14919,14920,14921,14922,14923,14960,14686,14688,14496,14497,14499,14502,14503,14504,14766,14767,14768,7127,7129,14998,11624,10873,11145,1364):group(12,sid)
for n in (14058,7716):pin(17,n>>8,n&255)
for ident in c.enum(14058).values():pin(19,ident>>8,ident&255)
for ident in (38865,21218):pin(22,ident>>5,ident&31)
pin(2,5,885)
(res/'archaeology-artefact-ui-950.tsv').write_text('\n'.join(lines)+'\n',encoding='ascii')
(res/'archaeology-artefact-ui-950.properties').write_text('count=%d\n'%len(keys)+''.join('%d.%d.%d=%s\n'%(*k,hashlib.sha256(c.archive(k[0],k[1])[k[2]]).hexdigest()) for k in sorted(keys)),encoding='ascii')
source=root/'Valthyron952/game/com/rs/game/player/client'
def read(n):return (source/n).read_bytes().decode('latin1').replace('\r\n','\n')
def write(n,s):(stage/n).write_bytes(s.replace('\r\n','\n').replace('\n','\r\n').encode('latin1'))
s=read('Native950ArchaeologyItems.java')
if 'Native950ArchaeologyArtefactUi.handles' not in s:
 s=s.replace('if (option == null) return false;','if (option == null) return false;\n        if (Native950ArchaeologyArtefactUi.handles(itemId, option)) return true;')
 s=s.replace('if (p == null || !handles(itemId, option)) return false;','if (p == null || !handles(itemId, option)) return false;\n        if (Native950ArchaeologyArtefactUi.handles(itemId, option)) return Native950ArchaeologyArtefactUi.open(p, slot, itemId);')
write('Native950ArchaeologyItems.java',s)
s=read('Native950ArchaeologyUi.java')
if 'default void tick(Player p, View v)' not in s:
 s=s.replace('int closeComponent();','int closeComponent();\n        default void tick(Player p, View v) { }')
 s=s.replace('if (v != null && !isOpen(p, v.screen.face())) p.getTemporaryAttributtes().remove(KEY);','if (v != null && !isOpen(p, v.screen.face())) p.getTemporaryAttributtes().remove(KEY);\n        else if (v != null) v.screen.tick(p, v);')
 s=s.replace('relic powers 691, collections 694, research 693,','relic powers 691, collections 656, artefact information 694, research 693,')
write('Native950ArchaeologyUi.java',s)
print('Artefact stage prepared:',len(keys),'pins;',sum(x.startswith('A') for x in lines),'DB89 rows;',sum(x.startswith('C') for x in lines),'completion bits')
