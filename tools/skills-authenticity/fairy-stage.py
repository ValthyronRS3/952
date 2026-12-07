from pathlib import Path
import sys,json,hashlib
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as c
import verify_950_lodestones as scripts
stage=root/'tools/skills-authenticity/fairy-stage';res=stage/'resources/native950';res.mkdir(parents=True,exist_ok=True)
source=root/'Valthyron952/game/com/rs/game/player/client'
data=json.loads((root/'protocol-analysis/skills-authenticity-validation-20260929/fairy-ui-evidence.json').read_text())
rows=[]
for ident,entry in data['rows'].items():
 d=entry['cols'];ordinal=d['0'][0][0];key=d['1'][0][0]
 code=d['2'][0][0].replace(' ','') if ordinal<64 else d['2'][0][0]
 rows.append((ordinal,key,data['visitedBits'][str(key)],code,d['3'][0][0]))
(res/'fairy-ring-ui-950.tsv').write_text('# Paired DB121: ordinal, native key, visited bit, code, label\n'+''.join('\t'.join(map(str,r))+'\n' for r in sorted(rows)),encoding='utf-8')
keys=set()
for f in c.archive(3,784):keys.add((3,784,f))
for n in (15515,15516,15517,15518,15519,15520,15521,15522,15523,15524,15525,962,963,964,965,966,3101,3102,3104,15320,6540,10989,10990,12398,14141,10444,11145,1364,734,15809):
 keys.add((12,n,0))
 for op in scripts.script(n)[0]:
  if op[2]==0x30:keys.add((2,69,op[3]>>8))
for n in list(data['visitedBits'].values())+list(range(48975,48985))+[12072,12073,12074,12077,22483]:keys.add((2,69,n))
for n in data['rows']:keys.add((2,41,int(n)))
keys.add((2,40,121));keys.add((17,10912>>8,10912&255));keys.add((3,1477,897))
for n in (41075,41076,772,9084):keys.add((19,n>>8,n&255))
(res/'fairy-ring-ui-950.properties').write_text('count=%d\n'%len(keys)+''.join('%d.%d.%d=%s\n'%(*k,hashlib.sha256(c.archive(k[0],k[1])[k[2]]).hexdigest()) for k in sorted(keys)),encoding='ascii')
def read(name):return (source/name).read_bytes().decode('latin1').replace('\r\n','\n')
def write(name,s):(stage/name).write_bytes(s.replace('\r\n','\n').replace('\n','\r\n').encode('latin1'))
s=read('Native950InventionSupportDevices.java')
s=s.replace('            setCharged(p, slot, id == FAIRY_INACTIVE ? FAIRY : ROOTER, TRAVEL_CHARGES);\n            p.sendMessage("You activate the " + Native950Production.name(id == FAIRY_INACTIVE ? FAIRY : ROOTER).toLowerCase(Locale.ROOT) + ".");','            Native950FairyRingUi.activate(p, slot, id, id == FAIRY_INACTIVE ? FAIRY : ROOTER);')
s=s.replace('p.getDialogueManager().startDialogue(new FairyCode(p, slot));','Native950FairyRingUi.open(p, slot);')
start=s.index('    public static boolean fairyTravel(');end=s.index('    /** The re-rooter lists',start)
s=s[:start]+'''    public static boolean fairyTravel(Player p, int slot, String code) {
        return Native950FairyRingUi.travel(p, slot, code);
    }

'''+s[end:]
s=s.replace(' * are not native, so - as the native rings and trees - they are ungated.</li>', ' * are enforced on manufacture. Portable fairy use additionally requires a staff or Fairy Tale III completion.</li>')
write('Native950InventionSupportDevices.java',s)
s=read('Native950InventionScreens.java')
s=s.replace('        Native950InventionDiscoveryUi.close(p);','        Native950FairyRingUi.close(p);\n        Native950InventionDiscoveryUi.close(p);')
s=s.replace('return Native950InventionSpringUi.handle(p,a)', 'return Native950FairyRingUi.handle(p,a) || Native950InventionSpringUi.handle(p,a)')
s=s.replace('        Native950InventionDiscoveryUi.tick(p);','        Native950FairyRingUi.tick(p);\n        Native950InventionDiscoveryUi.tick(p);')
write('Native950InventionScreens.java',s)
s=read('Native950Interactions.java')
needle='        if (!bankOpen && Native950PrayerAttuned.handlesItem(action.itemId(), equippedOption))'
assert needle in s
s=s.replace(needle,'        if (!bankOpen && Native950FairyRingUi.worn(player,action.slot(),action.itemId(),equippedOption)) { observeInventory(); return; }\n'+needle)
write('Native950Interactions.java',s)
s=read('Native950InventionSupportDevicesAcceptance.java')
s=s.replace('// Portable fairy ring: Activate -> 10 charges; a code teleports and spends one.', '// Portable fairy ring: Activate -> 10 charges; a code teleports and spends one.\n        f.player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_WEAPON,new Item(772,1));')
s=s.replace('require(f.player.getDialogueManager().hasDialogue(), "Teleport did not open the code chooser");\n        f.player.getDialogueManager().finishDialogue();','require(Native950InventionScreens.isOpen(f.player,784) && !f.player.getDialogueManager().hasDialogue(), "Teleport did not open the native wheels");\n        Native950FairyRingUi.close(f.player);')
s=s.replace('String code = null; for (String c : Native950FairyRings.NODES.keySet()) if (!c.equals("AIP")) { code = c; break; }', 'String code = "AIQ";')
write('Native950InventionSupportDevicesAcceptance.java',s)
print('Prepared784 native UI',len(rows),'rows,',len(keys),'cache pins and narrow routing overlays')
