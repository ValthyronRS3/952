from pathlib import Path
import sys,hashlib
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as c
stage=root/'tools/skills-authenticity/archaeology-travel-stage';src=root/'Valthyron952/game/com/rs/game/player/client'
def read(n):return (src/n).read_bytes().decode('latin1').replace('\r\n','\n')
def write(n,s):(stage/n).write_bytes(s.replace('\r\n','\n').replace('\n','\r\n').encode('latin1'))
s=read('Native950ArchaeologyTravel.java');a=s.index('    static List<Native950ProductionMenu.Choice> digSiteChoices');b=s.index('    public static boolean handlesItem',a);s=s[:a]+s[b:]
a=s.index('    public static boolean item(Player p, int itemId)');b=s.index('    public static boolean isDigSitesMap',a)
s=s[:a]+'''    public static boolean item(Player p, int itemId) { return item(p,itemId==TELEPORT?p.getInventory().items.lookupSlot(TELEPORT):-1,itemId); }
    public static boolean item(Player p,int slot,int itemId) {
        if(itemId==JOURNAL)return teleport(p,site("Archaeology Campus"),"the Archaeology Campus");
        return itemId==TELEPORT&&Native950ArchaeologyTeleportUi.open(p,Native950ArchaeologyTeleportUi.TOKEN,slot);
    }
'''+s[b:]
s=s.replace('''        if (Native950ArchaeologyMapUi.open(p, Native950ArchaeologyMapUi.FREE)) return; // BIG8P2: the retail dig sites map 667
        if (menu != null) menu.openChoices("Archaeological dig sites", digSiteChoices(p, null));''','''        Native950ArchaeologyMapUi.open(p, Native950ArchaeologyMapUi.FREE);''')
s=s.replace(''' * Dig-site landings are the tiles beside the hotspots this port actually places (the 950 map's dig sites), collector
 * landings are the collectors' 950 spawn tiles; each landing is the nearest free tile. APPROXIMATION: the retail
 * dig-site map interface is not bound, so the destinations are offered as a chooser.''',''' * Historical hotspot anchors below remain in use by mystery reachability checks. Actual travel uses the separately
 * verified Native950ArchaeologyDestinations entrance arrivals. Guild map667 and item/outfit selector720 are
 * distinct native interfaces. Saved quick-destination ordinals retain their historical meaning.''')
write('Native950ArchaeologyTravel.java',s)
s=read('Native950ArchaeologyItems.java').replace('return Native950ArchaeologyTravel.item(p, itemId);','return Native950ArchaeologyTravel.item(p, slot, itemId);');write('Native950ArchaeologyItems.java',s)
s=read('Native950ArchaeologyWorn.java').replace('return Native950ArchaeologyMapUi.open(p, Native950ArchaeologyMapUi.FREE) || chooser(p, false);','return Native950ArchaeologyTeleportUi.open(p,Native950ArchaeologyTeleportUi.HAT,-1);').replace('return chooser(p, true);','return Native950ArchaeologyTeleportUi.open(p,Native950ArchaeologyTeleportUi.CONFIGURE,-1);').replace('return quick(p);','return Native950ArchaeologyTeleportUi.quick(p);')
a=s.index('    // ------------------------------------------------------------------ destinations');b=s.index('    // ------------------------------------------------------------------ cape',a);s=s[:a]+s[b:]
s=s.replace('Teleport opens the dig sites map (667); Configure picks the','Teleport opens the standalone destination selector (720); Configure picks the')
write('Native950ArchaeologyWorn.java',s)
s=read('Native950ArchaeologyMapUi.java').replace('public static boolean open(Player p, int mode) { return Native950ArchaeologyUi.open(p, new Native950ArchaeologyMapUi(mode)); }','public static boolean open(Player p, int mode) { return mode==TOKEN?Native950ArchaeologyTeleportUi.open(p,Native950ArchaeologyTeleportUi.TOKEN,p.getInventory().items.lookupSlot(Native950ArchaeologyTravel.TELEPORT)):Native950ArchaeologyUi.open(p, new Native950ArchaeologyMapUi(FREE)); }')
s=s.replace('Native950ArchaeologyTravel.site(n + " Dig Site")','Native950ArchaeologyDestinations.site(n + " Dig Site")')
s=s.replace(''' * network's 560x320 map) for the Guild's dig sites map (free), the master archaeologist's hat "Teleport" (free with the
 * full outfit) and the single-use Archaeology teleport (RS3 wiki [[Dig sites map]], [[Master archaeologist's hat]],
 * [[Archaeology teleport]]).''',''' * network's 560x320 map) for the Guild's free dig sites map. The hat and single-use token use their separate
 * original720 destination selector. Arrivals are the Wiki entrance locations mapped through this cache.''')
s=s.replace('        if (mode == TOKEN && !Native950Skilling.exchange(p, new Item[]{new Item(Native950ArchaeologyTravel.TELEPORT, 1)}, new Item[0])) { p.sendMessage("You need an Archaeology teleport."); return false; }\n','')
write('Native950ArchaeologyMapUi.java',s)
s=read('Native950InventionScreens.java').replace('        Native950InventionConfirmUi.close(p);','        Native950ArchaeologyTeleportUi.close(p);\n        Native950InventionConfirmUi.close(p);').replace('Native950InventionConfirmUi.handle(p,a)','Native950ArchaeologyTeleportUi.handle(p,a) || Native950InventionConfirmUi.handle(p,a)').replace('        Native950InventionConfirmUi.tick(p);','        Native950ArchaeologyTeleportUi.tick(p);\n        Native950InventionConfirmUi.tick(p);');write('Native950InventionScreens.java',s)
s=read('Native950Interactions.java').replace('        if (Native950InventionConfirmUi.dialogue(player,action)) return;','        if (Native950ArchaeologyTeleportUi.dialogue(player,action)) return;\n        if (Native950InventionConfirmUi.dialogue(player,action)) return;');write('Native950Interactions.java',s)
s=read('Native950ArchaeologyPass2Acceptance.java').replace('Native950ArchaeologyUi.isOpen(f.p, 667), "hat Teleport opens the map (free)"','Native950InventionScreens.isOpen(f.p, 720), "hat Teleport opens native destination selector"').replace('''        f.button(667, 27, -1, -1); f.run(1);
        Native950ArchaeologyWorn.pick(f.p, 100, true);''','''        f.button(720,18,-1,-1);f.run(1);
        Native950ArchaeologyState.Progress quick=Native950ArchaeologyState.progress(f.p);quick.flags=(quick.flags&~(255<<8))|(101<<8);Native950ArchaeologyState.store(f.p,quick);''')
write('Native950ArchaeologyPass2Acceptance.java',s)
s=read('Native950ArchaeologyWikiPassAcceptance.java').replace('''        check(Native950ArchaeologyTravel.payOnce(f.p) && f.amount(49935) == 0, "Archaeology teleport is single use");
        check(Native950ArchaeologyTravel.teleport(f.p, moon, "Moonrise"), "teleport to Moonrise");''','''        Native950ArchaeologyTeleportUi.Claim token=new Native950ArchaeologyTeleportUi.Claim(f.p,Native950ArchaeologyTeleportUi.TOKEN,f.p.getInventory().items.lookupSlot(49935));
        check(Native950ArchaeologyTeleportUi.travel(f.p,token,null,9)&&f.amount(49935)==0,"Accepted Moonrise teleport is single use");''').replace('check(f.p.getRegionId() == 14361 || Math.abs(f.p.getX() - moon.getX()) <= 8, "arrived at Moonrise");','WorldTile arrival=Native950ArchaeologyDestinations.site("Moonrise Dig Site");check(Math.abs(f.p.getX()-arrival.getX())<=8&&Math.abs(f.p.getY()-arrival.getY())<=8,"arrived at the documented Moonrise entrance");')
write('Native950ArchaeologyWikiPassAcceptance.java',s)
keys={(3,720,k) for k in c.archive(3,720)}
for n in (10890,10891,10892,10893,10894,12778,10898,2731,8420):keys.add((12,n,0))
for n in (49935,49941,49942,49943,49944,49945):keys.add((19,n>>8,n&255))
keys.add((17,14057>>8,14057&255))
for n in c.enum(14057).values():keys.add((2,41,n))
(stage/'resources/native950/archaeology-teleport-ui-950.properties').write_text('count=%d\n'%len(keys)+''.join('%d.%d.%d=%s\n'%(*k,hashlib.sha256(c.archive(k[0],k[1])[k[2]]).hexdigest()) for k in sorted(keys)),encoding='ascii')
print('Staged Archaeology travel routes and',len(keys),'native pins')
