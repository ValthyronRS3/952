from pathlib import Path
import shutil
root=Path('Valthyron952')
base=root/'game/com/rs/game/player/client'
backup=Path('backups/ability-pass-actionbar-20260929')
for path in [base/'Native950PowersRows.java',base/'Native950AbilityUnlocks.java',base/'Native950AbilityUnlockBindings.java',root/'resources/native950/ability-unlock-bindings-950.properties']:
    dest=backup/path.name
    if not dest.exists(): shutil.copy2(path,dest)
p=base/'Native950PowersRows.java'
s=p.read_text().replace('i <= 264), not i < 264. Row264 is House Teleport.','i <= 265). Cache2721 adds Sanguine offering at row265.').replace('public static final int ROWS = 265;', 'public static final int ROWS = 266;')
p.write_text(s)
p=base/'Native950AbilityUnlocks.java';s=p.read_text().replace('CODEX.put(56068,new String[]{"necro_lord_of_bones"});','CODEX.put(56068,new String[]{"necro_lord_of_bones"});\n        CODEX.put(63964,new String[]{"sanguine_offering"});')
p.write_text(s)
p=base/'Native950AbilityUnlockBindings.java';s=p.read_text().replace('55973,55974));','55973,55974,62141));').replace('FLAGS.put("greater_flurry",41436);','// CS2 15411 reads param9487: struct53444 = 0x0100f2bd, dynamic varbit62141.\n        FLAGS.put("sanguine_offering",62141);\n        FLAGS.put("greater_flurry",41436);').replace('else throw new IllegalStateException("Unknown ability binding pin "+key);','else if(key.startsWith("struct."))raw=Cache.STORE.getIndexes()[22].getFile(id>>5,id&31);\n            else if(key.startsWith("item."))raw=Cache.STORE.getIndexes()[19].getFile(id>>8,id&255);\n            else throw new IllegalStateException("Unknown ability binding pin "+key);')
s=s.replace('verified=Cache.STORE;','if(com.rs.cache.loaders.GeneralRequirementMap.getMap(53444).getIntValue(9487)!=0x0100f2bd)throw new IllegalStateException("Changed Sanguine offering unlock reference");\n        verified=Cache.STORE;')
p.write_text(s)
p=root/'resources/native950/ability-unlock-bindings-950.properties';s=p.read_text();s+='\n# Cache2721 Sanguine offering: CS2 15411 generic var-ref, native 950 opcode05b3.\nstruct.53444=420f49ab44a6981932f2999d56460d770f2212316b032c9305e3206896220ffe\nvarbit.62141=2efe69b5e703393c57023c82dda35a3a8771fd7f0c1b79d9536f0b24f880b20f\nitem.63964=35cffd250bf96480d276c0e4fa8bff3ca1027a9180b323f75a87dd064f566d29\n';p.write_text(s)
p=root/'tests/modern947/Native950ActionBarEventsTest.java';s=p.read_text().replace('0..264','0..265').replace('265 dynamic children per grid", 265','266 dynamic children per grid", 266').replace('0..265", 264','0..265", 265');p.write_text(s)
p=base/'Native950AbilityBarAcceptance.java';s=p.read_text().replace('SLOT_USE_EVENTS==0x200002','SLOT_AUTHORED_USE_EVENTS==0x200002&&Native950ActionBarEvents.SLOT_USE_EVENTS==0xa00002').replace("the bar slots keep the cache's own 0x200000/0x200002 and a Powers row is sent 0x800002",'bar slots carry source/drop/click gates and Powers rows carry source/click gates').replace('Native950PowersRows.ROWS==265&&Native950PowersRows.LAST_ROW==264','Native950PowersRows.ROWS==266&&Native950PowersRows.LAST_ROW==265').replace('265 pre-created children','266 pre-created children').replace('0..263','0..265').replace("use sprite armed with the cache's own 0x200002 (option 1 and the drop bit 21)",'use sprite armed with 0xa00002 (option1, source bit23 and drop bit21)').replace('the action bar slots are deliberately NOT armed as drag sources, so slot-to-slot rearranging by dragging is still out of reach; ','').replace('0x200000/0x200002 (drop bit 21)','0x200000/0xa00002 (drop bit21 plus source bit23 on Use sprites)')
s=s.replace('&&clientSendsOption(Native950ActionBarEvents.SLOT_USE_EVENTS,1),','&&clientSendsOption(Native950ActionBarEvents.SLOT_USE_EVENTS,1)&&clientStartsADrag(Native950ActionBarEvents.SLOT_USE_EVENTS),')
s=s.replace('registry();bar();persistence();','registry();allBookRoutes();bar();persistence();')
s=s.replace('if(args.length!=1)', 'if(args.length<1||args.length>2)')
s=s.replace('registry();allBookRoutes();bar();persistence();','if(args.length==2){allBookRoutes();persistence();}else{registry();allBookRoutes();bar();persistence();}')
marker='    private static void registry(){'
method='''    /** Every positive style ability row must cross the real encrypted opcode12 route from every authored book surface. */
    private static void allBookRoutes(){
        try(Fixture f=new Fixture()){
            Player p=f.player;Native950Abilities.bootstrap(p);p.getInterfaceManager().registerNativeOpen(1430,1477,71);
            Native950PowersUi.bootstrap(p);f.drain();
            check(Native950PowersRows.LAST_ROW==265,"latest cache grid includes Sanguine offering");
            check("Sanguine offering codex".equals(com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(63964).getName()),"current codex item name");
            check(com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(63964).containsOption("Read"),"current codex Read option");
            check(Integer.valueOf(0).equals(f.varbit(62141)),"unlearned Sanguine offering is published as locked");
            f.output.clear();Native950AbilityUnlocks.grant(p,"sanguine_offering");Native950AbilityUnlocks.refresh(p);f.drain();
            check(Integer.valueOf(1).equals(f.varbit(62141)),"learned Sanguine offering publishes its proven dynamic varbit");
            f.output.clear();Native950PowersUi.bootstrap(p);f.drain();
            for(int[] surface:Native950PowersUi.SURFACES)if(surface[3]==1||surface[3]==5||surface[3]==6)
                for(Ability a:Native950AbilityBook.all())if(a.book==surface[3])
                    check(Integer.valueOf(0x800002).equals(f.events(surface[1],surface[2],a.row,a.row)),"docked source mask: "+surface[1]+" "+a.name);
            int count=0;
            for(int[] surface:Native950PowersUi.SURFACES)if(surface[3]==1||surface[3]==5||surface[3]==6)
                for(Ability a:Native950AbilityBook.all())if(a.book==surface[3]){route(f,a,surface[1],surface[2],count++%14);}
            for(int page=1;page<=3;page++){
                int face=page==1?1450:page==2?1456:1459,grid=page==1?3:1,book=page==1?1:page==2?5:6;
                f.output.clear();p.getInterfaceManager().registerNativeOpen(face,1448,3);Native950Abilities.opened(p,2,page);Native950PowersUi.opened(p,2,page);f.drain();
                for(Ability a:Native950AbilityBook.all())if(a.book==book)
                    check(Integer.valueOf(0x800002).equals(f.events(face,grid,a.row,a.row)),"Powers source mask: "+a.name);
                for(Ability a:Native950AbilityBook.all())if(a.book==book){route(f,a,face,grid,count++%14);}
            }
            check(Native950AbilityBook.byRow(6,265)!=null,"new utility row265 is registered");
            System.out.println("PASS all book routes: "+count+" native drags from docked and Powers books");
        }
    }
    private static void route(Fixture f,Ability a,int face,int grid,int slot){
        Native950ActionBar.command(f.player,new String[]{Integer.toString(slot+1),"clear"});
        f.drag(face,grid,a.row,-1,1430,Native950ActionBar.FIRST_USE+Native950ActionBar.STRIDE*slot,-1,-1);
        check(Native950ActionBar.ability(f.player,slot)==a,"native drag routes "+face+":"+a.row+" "+a.name);
        check(Integer.valueOf(Native950ActionBar.packed(a.book,a.row)).equals(f.varp(Native950ActionBar.VARP[slot])),"drag publishes packed slot: "+a.name);
        int[][] saved=Native950ActionBar.decode(Native950FeatureState.stored(f.player).get(Native950ActionBar.TAG));
        check(saved!=null&&saved[0][slot]==a.book&&saved[1][slot]==a.row,"drag persists row identity: "+a.name);
    }
'''
s=s.replace(marker,method+marker)
s=s.replace('f.drag(1430,66+13*13,-1,-1,1430,66+13*10,-1,-1);check', 'f.drag(1430,66+13*13,0,-1,1430,66+13*10,-1,-1);check(Native950ActionBar.ability(p,13)==Native950AbilityBook.byName("anticipation"),"forged dynamic source slot refused");\n            f.drag(1430,65+13*13,-1,-1,1430,66+13*10,-1,-1);check(Native950ActionBar.ability(p,13)==Native950AbilityBook.byName("anticipation"),"drop host cannot source a drag");\n            f.drag(1430,66+13*13,-1,-1,1430,66+13*10,0,-1);check(Native950ActionBar.ability(p,13)==Native950AbilityBook.byName("anticipation"),"forged dynamic target slot refused");\n            f.drag(1430,66+13*13,-1,-1,1430,66+13*10,-1,-1);check')
p.write_text(s)
