from pathlib import Path
import sys, hashlib
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2]
source=root/'Valthyron952/game/com/rs/game/player/client'
stage=root/'tools/skills-authenticity/fairy-network-stage'
stage.mkdir(exist_ok=True)
def read(n): return (source/n).read_bytes().decode('latin1').replace('\r\n','\n')
def write(n,s): (stage/n).write_bytes(s.replace('\r\n','\n').replace('\n','\r\n').encode('latin1'))

s=read('Native950FairyRingUi.java')
s=s.replace('private static final Object KEY=new Object();','private static final Object KEY=new Object(), BUSY=new Object();')
s=s.replace('&&!Native950Thieving.underCombat(p);','&&!Native950Thieving.underCombat(p)&&p.getActionManager().getAction()==null&&!p.getDialogueManager().hasDialogue();')
s=s.replace('    static final class Claim {','''    interface Source {
        boolean current(Player p);
        boolean travel(Player p,String code,View window);
    }
    static final class Claim implements Source {''')
s=s.replace('        boolean current(Player p){return owner==Thread.currentThread()', '        public boolean current(Player p){return owner==Thread.currentThread()')
s=s.replace('    static final class View {','''    static final class Place implements Source {
        final com.rs.game.WorldObject object;
        final Player houseOwner;
        final int placement;
        final Object controller;
        final io.netty.channel.Channel channel;
        final Thread thread=Thread.currentThread();
        final WorldTile origin;
        Place(Player p,com.rs.game.WorldObject object,Player houseOwner,int placement){
            this.object=object;this.houseOwner=houseOwner;this.placement=placement;
            controller=p.getControlerManager().getControler();channel=p.getRealChannel();origin=new WorldTile(p);
        }
        public boolean current(Player p){
            if(thread!=Thread.currentThread()||!ready(p)||controller!=p.getControlerManager().getControler()||channel!=p.getRealChannel()||!origin.matches(p))return false;
            return houseOwner==null?Native950FairyRings.ready(p,object):Native950HousingFurniture.ready(p,houseOwner,object,placement);
        }
        public boolean travel(Player p,String code,View window){return placeTravel(p,this,code,window);}
    }
    static final class View {''')
s=s.replace('final Claim claim;final long opened','final Source claim;final long opened')
s=s.replace('View(Player p,int at){claim=new Claim(p,at);','View(Player p,Source claim){this.claim=claim;')
s=s.replace('    static final class Place implements Source {','''        // Portable source settlement is deliberately separate from the no-charge world source.
    static final class Place implements Source {''')
needle='    static final class Claim implements Source {'
start=s.index(needle); end=s.index('        // Portable source settlement',start)
claim=s[start:end]
claim=claim.replace('\n    }\n', '\n        public boolean travel(Player p,String code,View window){return Native950FairyRingUi.travel(p,this,code,window);}\n    }\n')
s=s[:start]+claim+s[end:]
start=s.index('    public static void open(Player p,int at){');end=s.index('    static void render(',start)
s=s[:start]+'''    static boolean busy(Player p){return p.getTemporaryAttributtes().containsKey(BUSY);}
    public static void open(Player p,int at){if(!ready(p)||!ring(item(p,at)))return;open(p,new Claim(p,at));}
    static void open(Player p,Source source){
        if(busy(p)||!source.current(p)||state(p)==null)return;
        if(!staff(p)){p.sendMessage("You need to wield a dramen or lunar staff to use the fairy rings.");return;}
        Object token=new Object();p.getTemporaryAttributtes().put(BUSY,token);
        try {
            verify();p.stopAll();if(!source.current(p)||state(p)==null)return;
            close(p);Native950InventionScreens.openCentral(p,FACE,800,455);View v=new View(p,source);p.getTemporaryAttributtes().put(KEY,v);
            for(int component:new int[]{7,8,16,17,25,26,23,57,59,70})send(p,Native950Packets.interfaceEvents(FACE,component,-1,-1,2));
            for(int component:new int[]{44,48})send(p,Native950Packets.interfaceEvents(FACE,component,0,66,2));
            send(p,Native950Packets.interfaceEvents(FACE,42,-1,-1,2046));render(p,v,true);
        } finally {if(p.getTemporaryAttributtes().get(BUSY)==token)p.getTemporaryAttributtes().remove(BUSY);}
    }
    static void object(Player p,com.rs.game.WorldObject object,Player owner,int placement,String option){
        if(!ready(p)||busy(p))return;Source source=new Place(p,object,owner,placement);if(!source.current(p))return;
        if("Configure".equals(option)){open(p,source);return;}
        String code="Zanaris".equals(option)?"AIP":Native950FairyRings.decode(p.getNativeFairyRingLast());
        if(code==null){p.sendMessage("You have not travelled to a fairy ring destination yet.");return;}
        direct(p,source,code);
    }
''' +s[end:]
s=s.replace('if(v.busy||a.itemId()', 'if(v.busy||busy(p)||a.itemId()')
s=s.replace('        v.busy=true;\n        try{','        v.busy=true;p.getTemporaryAttributtes().put(BUSY,v);\n        try{')
s=s.replace('}finally{v.busy=false;}', '}finally{v.busy=false;if(p.getTemporaryAttributtes().get(BUSY)==v)p.getTemporaryAttributtes().remove(BUSY);}')
s=s.replace('static boolean travel(Player p,View v,String code){return current(p,v)&&travel(p,v.claim,code,v);}', 'static boolean travel(Player p,View v,String code){return current(p,v)&&v.claim.travel(p,code,v);}')
s=s.replace('public static boolean travel(Player p,int at,String code){if(!ready(p)||!ring(item(p,at))||state(p)==null)return false;verify();return travel(p,new Claim(p,at),code,null);}', '''public static boolean travel(Player p,int at,String code){if(!ready(p)||!ring(item(p,at))||state(p)==null)return false;return direct(p,new Claim(p,at),code);}
    static boolean direct(Player p,Source source,String code){
        if(busy(p)||!source.current(p))return false;Object token=new Object();p.getTemporaryAttributtes().put(BUSY,token);
        try{verify();return source.travel(p,code,null);}finally{if(p.getTemporaryAttributtes().get(BUSY)==token)p.getTemporaryAttributtes().remove(BUSY);}
    }
    static boolean cleanup(Player p,Source source,View window,Native950FeatureState before){
        View existing=view(p);Native950InventionScreens.Central central=Native950InventionScreens.central(p);
        p.stopAll();
        return source.current(p)&&Native950FeatureState.stored(p)==before&&staff(p)
            &&(view(p)==null||view(p)==existing)
            &&(Native950InventionScreens.central(p)==null||Native950InventionScreens.central(p)==central);
    }
    static Native950FeatureState visited(Player p,Native950FeatureState before,Row row){
        State state=state(p);if(state==null)return null;if(row!=null)state.visit(row);
        try{Native950FeatureState after=before.with(TAG,state.encode());return Native950FarmingPlanterPurchase.saveFits(p,after,TAG)?after:null;}catch(RuntimeException full){return null;}
    }
    static boolean placeTravel(Player p,Place source,String code,View window){
        if(!source.current(p)||!staff(p)||Native950FairyRings.encode(code)<0)return false;
        Row row=row(code);Native950FairyRings.Node node=Native950FairyRings.NODES.get(code);
        // Preserve the existing own-house entry route; it has no item charge to settle.
        if("AKP".equals(code)&&Native950HousingTeleports.hasHouseFairyRing(p)){
            if(Native950HousingScene.owner(p)==p){p.sendMessage("You are already at your house's fairy ring.");return false;}
            Native950FeatureState before=Native950FeatureState.stored(p),after=visited(p,before,row);
            if(after==null||!cleanup(p,source,window,before)||!Native950HousingTeleports.hasHouseFairyRing(p))return false;
            if(!Native950HousingTeleports.fairyRingHome(p))return false;
            // House entry does not alter the fairy record; merge only this already-staged bounded section.
            Native950FeatureState.put(p,TAG,after.get(TAG));p.setNativeFairyRingLast(Native950FairyRings.encode(code));close(p);return true;
        }
        if(node!=null&&!requirements(p,row.key)){p.sendMessage("You don't have permission to access this location.");return false;}
        Native950FairyRings.Node landing=node==null?Native950FairyRings.HUB:node;
        com.rs.game.WorldObject destination=landing.object();WorldTile tile=node==null?Native950FairyRings.INVALID_LANDING:node.arrival;
        if(!landing(landing,destination,tile,node!=null))return false;
        Native950FeatureState before=Native950FeatureState.stored(p),after=visited(p,before,node==null?null:row);if(after==null)return false;
        if(!p.getControlerManager().processObjectTeleport(new WorldTile(tile))||!source.current(p)||Native950FeatureState.stored(p)!=before||(window!=null&&!current(p,window)))return false;
        if(!cleanup(p,source,window,before)||!landing(landing,destination,tile,node!=null)||node!=null&&!requirements(p,row.key))return false;
        after.commit(p);if(node!=null)p.setNativeFairyRingLast(Native950FairyRings.encode(code));close(p);
        if(p.getNative950Combat()!=null)p.getNative950Combat().stop(p);
        p.useStairs(-1,new WorldTile(tile),0,1);p.sendMessage(landing==Native950FairyRings.HUB?"You travel to Zanaris.":"You travel through fairy ring "+code+".");return true;
    }
    static boolean landing(Native950FairyRings.Node node,com.rs.game.WorldObject object,WorldTile tile,boolean normal){
        return normal?Native950FairyRings.landing(node,object):node.matches(object)&&node.object()==object&&com.rs.game.World.isFloorFree(tile.getPlane(),tile.getX(),tile.getY(),1);
    }''')
s=s.replace('after.commit(p);if(node!=null)p.setNativeFairyRingLast(Native950FairyRings.encode(code));close(p);', 'after.commit(p);if(node!=null&&window!=null)p.setNativeFairyRingLast(Native950FairyRings.encode(code));close(p);')
s=s.replace('        p.stopAll();if(!claim.current(p)||Native950FeatureState.stored(p)!=before||!staff(p))return false;', '        if(!cleanup(p,claim,window,before))return false;')
s=s.replace('p.useStairs(-1,new WorldTile(tile),0,1);p.sendMessage', 'if(source.houseOwner!=null)Native950Housing.leave(p);p.lock(1);p.setNextWorldTile(new WorldTile(tile));p.sendMessage')
s=s.replace('&&Native950FairyRings.NODES.containsKey(row.code)&&requirements(p,row.key);', '&&(Native950FairyRings.NODES.containsKey(row.code)||"AKP".equals(row.code)&&Native950HousingTeleports.hasHouseFairyRing(p))&&requirements(p,row.key);')
s=s.replace('case 20:return bit(p,61256)!=0;', 'case 20:return Native950HousingTeleports.hasHouseFairyRing(p);')
s=s.replace('static void render(Player p,View v,boolean initial){State s=state(p);if(s==null)return;', 'static void render(Player p,View v,boolean initial){State s=state(p);if(s==null)return;\n        Native950ArchaeologyUi.varbit(p,61256,Native950HousingTeleports.hasHouseFairyRing(p)?1:0);')
start=s.index('        // Preserve the existing own-house entry route;');end=s.index('        if(node!=null&&!requirements',start)
s=s[:start]+'''        if("AKP".equals(code)&&Native950HousingTeleports.hasHouseFairyRing(p))return houseTravel(p,source,window);
'''+s[end:]
start=s.index('    static boolean travel(Player p,Claim claim,String code,View window){')
point=s.index('        Row row=row(code);',start)
s=s[:point]+'''        if("AKP".equals(code)&&Native950HousingTeleports.hasHouseFairyRing(p))return houseTravel(p,claim,window);
'''+s[point:]
point=s.index('    /** Activates one selected stack member')
s=s[:point]+'''    /** Shared prepared house entry settles earned history and, for a portable source, its exact charge. */
    static boolean houseTravel(Player p,Source source,View window){
        if(Native950HousingScene.owner(p)==p){p.sendMessage("You are already at your house's fairy ring.");return false;}
        final Native950FeatureState before=Native950FeatureState.stored(p),after=visited(p,before,row("AKP"));if(after==null)return false;
        final Claim charged=source instanceof Claim?(Claim)source:null;
        final Native950Containers.EquipmentChange exchange;
        final Item next;
        if(charged!=null){
            Native950Containers c=Native950Skilling.containers(p);if(c==null||!c.ownsInventory(p))return false;
            exchange=c.prepareStateCheck();next=charged.item.getCharges()==1?null:Native950ItemState.copy(charged.item);
            if(next!=null)next.setCharges(next.getCharges()-1);
            if(charged.at>=100)exchange.nextEquipment[charged.at-100]=next;else exchange.nextInventory[charged.at]=next;
            if(charged.at<100&&!p.getControlerManager().canDeleteInventoryItem(charged.item.getId(),1))return false;
        }else{exchange=null;next=null;}
        java.util.function.BooleanSupplier custody=()->source.current(p)&&staff(p)&&Native950HousingTeleports.hasHouseFairyRing(p)&&Native950FeatureState.stored(p)==before;
        if(!custody.getAsBoolean()||(window!=null&&!current(p,window)))return false;
        boolean entered=Native950Housing.enterWithPayment(p,charged!=null,custody,()->window==null||current(p,window),()->{
            if(exchange!=null&&exchange.commit().moved==0)return false;
            after.commit(p);p.setNativeFairyRingLast(Native950FairyRings.encode("AKP"));return true;
        });
        if(!entered)return false;close(p);
        if(charged!=null){if(charged.at>=100)p.getEquipment().refresh(charged.at-100);else p.getInventory().refresh(charged.at);
            p.sendMessage(next==null?"As your portable fairy ring runs out of charges, it crumbles to dust.":"You use a charge from your portable fairy ring.");}
        return true;
    }
'''+s[point:]
s=s.replace('    static boolean activate(Player p,int at,int inactive,int active){','''    static boolean activate(Player p,int at,int inactive,int active){
        if(p==null||busy(p))return false;Object token=new Object();p.getTemporaryAttributtes().put(BUSY,token);
        try{return activateUnlocked(p,at,inactive,active);}finally{if(p.getTemporaryAttributtes().get(BUSY)==token)p.getTemporaryAttributtes().remove(BUSY);}
    }
    static boolean activateUnlocked(Player p,int at,int inactive,int active){''')
write('Native950FairyRingUi.java',s)

s=read('Native950FairyRings.java')
start=s.index('    public static void use(');end=s.index('    static boolean landing(',start)
s=s[:start]+'''    public static void use(Player p,WorldObject o,int option){
        if(!accepts(p,o,option)||!ready(p,o)||p.getDialogueManager().hasDialogue())return;
        Native950FairyRingUi.object(p,o,null,-1,option==1?"Configure":option==2?"Zanaris":"Last-destination");
    }
'''+s[end:]
# Old dialogue is no longer an entry point; remove it and migrate the old acceptance separately.
s=s[:s.index('    static final class Journey extends Dialogue {')]+'}\n'
s=s.replace('/** Ungated local fairy network with current-cache return nodes. Retail quest/staff gates and wheel remain pending.', '/** Pinned world fairy-ring sources using native784 wheels, shared history and validated return nodes.')
write('Native950FairyRings.java',s)
s=read('Native950HousingTeleports.java')
start=s.index('    private static final String[][] LETTERS =');end=s.index('    static boolean free(',start)
s=s[:start]+'''    /** Authored784 wheels and the same saved travel log as ordinary and portable rings. */
    private static void fairyRing(Player p,Player owner,WorldObject object,int placement,String label){
        Native950FairyRingUi.object(p,object,owner,placement,label);
    }

'''+s[end:]
write('Native950HousingTeleports.java',s)
s=read('Native950HousingPohAcceptance.java')
s=s.replace('Cache.initFlatReadOnly(Paths.get(args[0]));','Cache.initFlatReadOnly(Paths.get(args[0]));\n        Native950Homesteads.useStoreForTests(new Native950HomesteadsStore(null));')
s=s.replace('        use(f, 62405, 2); trip(f);','''        f.player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_WEAPON,new Item(772,1));
        use(f,62405,1);check(Native950FairyRingUi.view(f.player)!=null&&!f.player.getDialogueManager().hasDialogue(),"House Configure opens native784 without letter dialogue");
        button(f,784,57,-1,-1,1);
        use(f, 62405, 2); trip(f);''')
s=s.replace('import com.rs.game.player.Skills;', 'import com.rs.game.player.Skills;\nimport com.rs.game.item.Item;')
s=s.replace('f.object(aiq, 1); f.run(2); settle(f); f.choose(0); f.choose(2); f.choose(0); settle(f);', 'f.object(aiq,1);f.run(2);settle(f);check(Native950FairyRingUi.view(f.player)!=null,"World784 opens for own-house code");button(f,784,17,-1,-1,1);button(f,784,17,-1,-1,1);button(f,784,23,-1,-1,1);settle(f);')
s=s.replace('// A world spirit tree lists "Your house" last when', '// Fixture ticks do not advance the wall-clock one-tick fairy travel lock.\n        f.player.unlock();\n        // A world spirit tree lists "Your house" last when')
write('Native950HousingPohAcceptance.java',s)

# Two independent five-bit USED-charge slices consumed by native5828.
sys.path.insert(0,str(root/'tools'));import cache950 as c
res=stage/'resources/native950';res.mkdir(parents=True,exist_ok=True)
keys={(12,5828,0),(2,69,37518),(2,69,37519),(19,41076>>8,41076&255),(19,41078>>8,41078&255)}
(res/'travel-item-variables-950.properties').write_text('count=%d\n'%len(keys)+''.join('%d.%d.%d=%s\n'%(*k,hashlib.sha256(c.archive(k[0],k[1])[k[2]]).hexdigest()) for k in sorted(keys)),encoding='ascii')
s=read('Native950ItemVariables.java').replace('return Native950SafecrackingGuild.bagId(id)', 'return Native950TravelItemVariables.supports(id) || Native950SafecrackingGuild.bagId(id)')
s=s.replace('        verifyCacheBindings();\n', '        if(Native950TravelItemVariables.supports(item.getId()))return Native950TravelItemVariables.of(item);\n        verifyCacheBindings();\n',1)
write('Native950ItemVariables.java',s)
write('Native950TravelItemVariables.java','''package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.item.Item;
/** Native5828 displays10 minus the device's own five-bit used-charge counter. */
final class Native950TravelItemVariables {
    private static Object store;
    static boolean supports(int id){return id==41076||id==41078;}
    static int[] of(Item item){
        if(item==null||!supports(item.getId())||item.getAmount()!=1||item.getCharges()<1||item.getCharges()>10)return new int[0];
        verify();return new int[]{0,(10-item.getCharges())<<(item.getId()==41078?5:0)};
    }
    static synchronized void verify(){
        if(store==Cache.STORE&&store!=null)return;
        Native950QuestPinFile.verify("/native950/travel-item-variables-950.properties");
        for(int[] row:new int[][]{{37518,0,4},{37519,5,9}}){VarBitDefinitions d=VarBitDefinitions.getClientVarpBitDefinitions(row[0]);
            if(d.varDomain!=5||d.baseVar!=0||d.startBit!=row[1]||d.endBit!=row[2])throw new IllegalStateException("Changed travel charge field "+row[0]);}
        store=Cache.STORE;
    }
}
''')
print('Staged world/house784 sources, portable callback guards and exact charge hover variables')
