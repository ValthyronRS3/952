from pathlib import Path
import sys,hashlib,struct,json
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as c
import verify_950_lodestones as scripts
import verify_950_components as components
stage=root/'tools/skills-authenticity/tetracompass-stage';res=stage/'resources/native950';res.mkdir(parents=True,exist_ok=True)
source=root/'Valthyron952/game/com/rs/game/player/client'
def read(name):return (source/name).read_bytes().decode('latin1').replace('\r\n','\n')
def write(name,value):(stage/name).write_bytes(value.replace('\r\n','\n').replace('\n','\r\n').encode('latin1'))
s=read('Native950ArchaeologyTetracompass.java')
start=s.index('    public static boolean item(');end=s.index('    // ------------------------------------------------------------------- casket',start)
s=s[:start]+(root/'tools/skills-authenticity/tetracompass-core.txt').read_text()+s[end:]
s=s.replace('static final int DIG_RADIUS = 2, DIG_TICKS = 60','static final int DIG_RADIUS = 0, DIG_TICKS = 60')
s=s.replace(' * <p>APPROXIMATIONS: the retail compass arrow interface is not bound, so Observe prints the direction and distance;\n * one dig target is kept per player (every powered tetracompass the player holds points to it until it is dug).\n * Casket rows whose wiki rarity is blank (15 Moonrise artefacts, 5 materials) are left out.</p>',
' * <p>Observe uses the actual996 compass and per-item saved targets. Powering takes ten ticks for970 base XP.\n * The sixty-tick excavation duration is the Wiki\'s explicitly rough estimate. Its existing830 animation is not\n * independently verified. Casket rows whose Wiki rarity is blank remain omitted.</p>')
write('Native950ArchaeologyTetracompass.java',s)
s=read('Native950ArchaeologyWikiPassAcceptance.java')
s=s.replace('check(Native950ArchaeologyTetracompass.power(f.p) && f.amount(Native950ArchaeologyTetracompass.POWERED) == 1, "powered at the monolith");',
'check(Native950ArchaeologyTetracompass.power(f.p), "power action at the monolith");\n        f.run(10);\n        check(f.amount(Native950ArchaeologyTetracompass.POWERED) == 1, "powered after ten ticks at the monolith");')
write('Native950ArchaeologyWikiPassAcceptance.java',s)
s=read('Native950Interactions.java')
if 'Native950ArchaeologyCompassUi.handle' not in s:
 s=s.replace('if(Native950ArchaeologyUi.handle(player,action))return;', 'if(Native950ArchaeologyCompassUi.handle(player,action))return;\n        if(Native950ArchaeologyUi.handle(player,action))return;')
 s=s.replace('Native950ArchaeologyUi.tick(player);','Native950ArchaeologyCompassUi.tick(player);\n        Native950ArchaeologyUi.tick(player);')
 s=s.replace('void close() { grandExchange.close();','void close() { Native950ArchaeologyCompassUi.close(player); grandExchange.close();')
write('Native950Interactions.java',s)
keys=set()
def pin(i,g,f):assert f in c.archive(i,g),(i,g,f);keys.add((i,g,f))
for f in c.archive(3,996):pin(3,996,f)
for f in (289,290,291,293,295,296,297,298):pin(3,1477,f)
for sid in (3338,3499,3500,16641,4005,12909,2458,2459,19628,19629,8323,8310,8862,8841,1364):pin(12,sid,0)
for bit in (47024,27169):pin(2,69,bit)
for ident in (49956,49957,49958):pin(19,ident>>8,ident&255)
pin(22,21299>>5,21299&31);pin(17,7716>>8,7716&255)
(res/'archaeology-compass-ui-950.properties').write_text('count=%d\n'%len(keys)+''.join('%d.%d.%d=%s\n'%(*k,hashlib.sha256(c.archive(k[0],k[1])[k[2]]).hexdigest()) for k in sorted(keys)),encoding='ascii')
research={'components':{f:components.decode(raw) for f,raw in c.archive(3,996).items()},'slot':c.params(21299),'arity':{sid:struct.unpack('>I6H',scripts.script(sid)[1][:16]) for sid in (3338,3499,16641,8310,8862,8841,1364)}}
(root/'protocol-analysis/skills-authenticity-validation-20260929/tetracompass-ui-cache.json').write_text(json.dumps(research,indent=2))
print('Tetracompass stage generated:',len(keys),'cache pins; arities',research['arity'])
