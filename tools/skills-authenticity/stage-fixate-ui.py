from pathlib import Path
root=Path(__file__).resolve().parents[2]
base=root/'Valthyron952/game/com/rs/game/player/client'
stage=root/'tools/skills-authenticity/fixate-ui-stage';stage.mkdir(exist_ok=True)
def read(n):return (base/n).read_bytes().decode('latin1').replace('\r\n','\n')
def save(n,s):(stage/n).write_bytes(s.replace('\n','\r\n').encode('latin1'))
s=read('Native950ArchaeologyFixate.java')
s=s.replace(' * dialogue selects the artefact; the retail spellbook supplies the target cursor and tooltip.',' * standalone selector and confirmation select the artefact; the spellbook supplies the target cursor and tooltip.')
anchor='''        if (!p.getControlerManager().processButtonClick(face, grid, row, -1, option == 2 ? PacketRepository.ACTION_BUTTON2_PACKET : PacketRepository.ACTION_BUTTON1_PACKET)) return true;
        if (option == 2) { clear(p); return true; }'''
assert s.count(anchor)==1
s=s.replace(anchor,'''        if (option == 2) { Native950ArchaeologyFixateUi.openClear(p,()->p.getControlerManager().processButtonClick(face,grid,row,-1,PacketRepository.ACTION_BUTTON2_PACKET)); return true; }
        if (!p.getControlerManager().processButtonClick(face,grid,row,-1,PacketRepository.ACTION_BUTTON1_PACKET)) return true;''')
s=s.replace('p.sendMessage("You have no Fixate energy available.")','Native950ArchaeologyFixateUi.noEnergy(p)')
s=s.replace('        Channel channel = p.getRealChannel();','        if (!Native950ArchaeologyFixateUi.validProgress(Native950FeatureState.stored(p).get(80))) return;\n        Channel channel = p.getRealChannel();',1)
s=s.replace('        login(p); Native950ArchaeologyState.Progress s =','        if (!Native950ArchaeologyFixateUi.validProgress(Native950FeatureState.stored(p).get(80))) return 0;\n        login(p); Native950ArchaeologyState.Progress s =',1)
s=s.replace('        verify(); login(p);\n        Native950ArchaeologyState.Progress s =','        if (!Native950ArchaeologyFixateUi.validProgress(Native950FeatureState.stored(p).get(80))) return;\n        verify(); login(p);\n        Native950ArchaeologyState.Progress s =',1)
start=s.index('        if (!p.getControlerManager().processButtonClick(face, 1, ROW, -1, PacketRepository.ACTION_BUTTON1_PACKET)) return true;',s.index('    static boolean target('))
end=s.index('    static boolean targetAllowed(',start)
s=s[:start]+'''        WorldObject o = World.getObjectWithId(new WorldTile(a.x(), a.y(), p.getPlane()), a.objectId());
        Native950ArchaeologyData.Hotspot site = o == null ? null : Native950Archaeology.hotspot(o);
        if (!targetAllowed(p,o,site)) return true;
        Native950ArchaeologyFixateUi.open(p,o,()->p.getControlerManager().processButtonClick(face,1,ROW,-1,PacketRepository.ACTION_BUTTON1_PACKET));
        return true;
    }
'''+s[end:]
save('Native950ArchaeologyFixate.java',s)
s=read('Native950InventionScreens.java')
for old,new in [('        Native950ArchaeologyTeleportUi.close(p);','        Native950ArchaeologyFixateUi.close(p);\n        Native950ArchaeologyTeleportUi.close(p);'),('        if(Native950DivinationHallUi.handle(p,a))return true;','        if(Native950ArchaeologyFixateUi.handle(p,a))return true;\n        if(Native950DivinationHallUi.handle(p,a))return true;'),('        Native950ArchaeologyTeleportUi.tick(p);','        Native950ArchaeologyFixateUi.tick(p);\n        Native950ArchaeologyTeleportUi.tick(p);')]:
 assert s.count(old)==1;s=s.replace(old,new)
save('Native950InventionScreens.java',s)
s=read('Native950Interactions.java');anchor='        if (Native950ArchaeologyTeleportUi.dialogue(player,action)) return;';assert s.count(anchor)==1
s=s.replace(anchor,'        if (Native950ArchaeologyFixateUi.dialogue(player,action)) return;\n'+anchor);save('Native950Interactions.java',s)
s=read('Native950ArchaeologyFixateAcceptance.java')
start=s.index('    static void choice(');end=s.index('    static void casting(',start)
s=s[:start]+'''    static void choice(Native950InventionP2Fixture f,int row) {
        Native950ArchaeologyFixateUi.View v=Native950ArchaeologyFixateUi.view(f.player);
        if(v==null)return;
        if(row>=v.artefacts.length){f.button(720,18,-1,-1,1);return;}
        Native950InventionConfirmUiAcceptance.response(f,720,Native950ArchaeologyFixateUi.BUTTONS[row],-1);
        Native950InventionConfirmUiAcceptance.response(f,848,21,-1);
    }
'''+s[end:]
s=s.replace('            f.button(1461, 1, 206, -1, 2);','            f.button(1461, 1, 206, -1, 2);\n            Native950InventionConfirmUiAcceptance.response(f,848,21,-1);',1)
s=s.replace('Native target + dialogue chooses','Native target +720/848 chooses')
save('Native950ArchaeologyFixateAcceptance.java',s)
s=read('Native950InventionP2Fixture.java')
anchor='            case RUNCLIENTSCRIPT: scripts.add(script(p)); break;'
assert s.count(anchor)==1
s=s.replace(anchor,'''            case MESSAGE_GAME: {
                int at=(p[0]&255)<128?1:2;at+=4;int flags=p[at++]&255;
                if((flags&1)!=0){while(p[at]!=0)at++;at++;}
                if((flags&2)!=0){while(p[at]!=0)at++;at++;}
                int end=at;while(end<p.length&&p[end]!=0)end++;
                messages.add(new String(p,at,end-at,Charset.forName("windows-1252")));break;
            }
'''+anchor)
save('Native950InventionP2Fixture.java',s)
pins={}
for file in ['archaeology-teleport-ui-950.properties','invention-confirm-ui-950.properties']:
 for line in (root/'Valthyron952/resources/native950'/file).read_text().splitlines():
  if '=' in line:
   key,value=line.split('=',1)
   if key.startswith(('3.720.','3.848.','12.')):pins[key]=value
resources=stage/'resources/native950';resources.mkdir(parents=True,exist_ok=True)
(resources/'archaeology-fixate-ui-950.properties').write_text('count='+str(len(pins))+'\n'+'\n'.join(k+'='+v for k,v in pins.items())+'\n')
print('Staged native Fixate selector720, confirmation848, guarded progress mutation and '+str(len(pins))+' template pins')
