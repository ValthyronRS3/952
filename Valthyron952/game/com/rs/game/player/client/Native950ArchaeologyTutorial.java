package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.EntityStrategy;
import java.util.*;
import java.util.function.BooleanSupplier;

/** Archaeology tutorial receipts. Tag85 follows actual actions; rank alone never invents tutorial completion. */
final class Native950ArchaeologyTutorial {
    static final int TAG=85, REINIGER=26930, GUILD=26931, VELUCIA=26843, EZREAL=26937;
    static final int MATTOCK=49534, SOIL=49516, IRON=49444, WOOD=49445, DAMAGED=49741, SWORD=49742, CUP=49588, NOTES=49424, BOX=49538, JOURNAL=49429;
    static final int[] STAGES={0,5,10,15,20,25,40,45,50,60,70,75,80,85,90,95,96,100};
    static final Item[] NONE=new Item[0];private static final Object VENUE=new Object();private static Object verified;
    private Native950ArchaeologyTutorial(){}
    static final class State {int stage,progress,screened,flags;byte[] bytes(){return new byte[]{1,(byte)stage,(byte)progress,(byte)screened,(byte)flags};}}
    static State state(Player p){
        State s=new State();if(p==null){s.stage=-1;return s;}byte[] b=Native950FeatureState.stored(p).get(TAG);if(b==null)return s;
        if(!valid(b)){s.stage=-1;return s;}s.stage=b[1]&255;s.progress=b[2]&255;s.screened=b[3]&255;s.flags=b[4]&255;return s;
    }
    static boolean valid(byte[] b){if(b==null)return true;if(b.length!=5||b[0]!=1||Arrays.binarySearch(STAGES,b[1]&255)<0)return false;
        int stage=b[1]&255,progress=b[2]&255,screened=b[3]&255,flags=b[4]&255;
        return progress<=25&&screened<=10&&flags<=1&&(stage>=15||progress==0)&&(stage<20||progress==25)&&(stage>=25||screened==0)&&(stage<40||screened==10)&&(stage<25||flags==1);}
    static int stage(Player p){return state(p).stage;}
    static boolean legacyQualified(Player p){return Native950FeatureState.stored(p).get(TAG)==null&&Native950ArchaeologyState.progress(p).qualification>=2;}
    static boolean complete(Player p){return p!=null&&(stage(p)==100||legacyQualified(p));}
    static int qualifiedRank(Player p){return complete(p)?Native950ArchaeologyState.progress(p).qualification:0;}
    static boolean qualification(Player p,int id){return id<2268||id>2272||qualifiedRank(p)>=id-2267;}
    static boolean active(Player p){return p!=null&&!complete(p);}
    static boolean tools(Player p){return complete(p)||stage(p)>0;}
    static void sync(Player p){if(p==null||Cache.STORE==null)return;Native950ArchaeologyUi.varbit(p,46463,complete(p)?100:Math.max(0,stage(p)));Native950ArchaeologyUi.varbit(p,46468,qualifiedRank(p));}
    static synchronized void verify(){if(verified==Cache.STORE&&verified!=null)return;Native950QuestPinFile.verify("/native950/archaeology-tutorial-950.properties");
        for(int id=2268;id<=2272;id++){Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(id);if(d==null||!d.name.equals("Qualification - "+Native950ArchaeologyGuild.RANKS[id-2267]))throw new IllegalStateException("Changed Archaeology qualification "+id);}
        com.rs.cache.loaders.ObjectDefinitions storage=com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(115422);
        if(storage.configFileId!=47430||!Arrays.equals(storage.transforms,new int[]{116438,117403,117404,-1}))throw new IllegalStateException("Changed Campus material storage forms");
        verified=Cache.STORE;
    }
    private static final Object STORAGE_VIEWS=new Object();
    static final class StorageView extends WorldObject {
        private static final long serialVersionUID=1L;final WorldObject base;final Player viewer;
        StorageView(WorldObject base,int child,Player viewer){super(child,base.getType(),base.getRotation(),base.getX(),base.getY(),base.getPlane());this.base=base;this.viewer=viewer;}
    }
    static int storageDrawn(Player p,WorldObject base){if(base==null||base.getId()!=115422)return -1;int value=p.getVarsManager().getBitValue(47430);return value==0?116438:value==1?117403:value==2?117404:-1;}
    @SuppressWarnings("unchecked") static WorldObject storageView(Player p,WorldObject base,int child){
        if(p==null||base==null||base.getId()!=115422||storageDrawn(p,base)!=child)return null;verify();
        Map<WorldObject,StorageView> views=(Map<WorldObject,StorageView>)p.getTemporaryAttributtes().get(STORAGE_VIEWS);
        if(views==null){views=new IdentityHashMap<>();p.getTemporaryAttributtes().put(STORAGE_VIEWS,views);}StorageView v=views.get(base);
        if(v==null||v.getId()!=child){v=new StorageView(base,child,p);views.put(base,v);}return v;
    }
    static boolean storageCurrent(WorldObject o){if(!(o instanceof StorageView))return false;StorageView v=(StorageView)o;
        return v.base.matches(v)&&v.base.getType()==v.getType()&&v.base.getRotation()==v.getRotation()&&World.getRegion(v.base.getRegionId()).getObjectWithType(v.base.getPlane(),v.base.getXInRegion(),v.base.getYInRegion(),v.base.getType())==v.base&&storageDrawn(v.viewer,v.base)==v.getId();}
    static boolean ready(Player p){return Native950QuestExchange.ready(p)&&!Native950Thieving.underCombat(p)&&p.getNextWalkDirection()==-1&&!p.hasTeleported();}
    static boolean near(Player p,NPC n){return ready(p)&&n!=null&&n.isNative950()&&World.containsNPC(n)&&!n.hasFinished()&&!n.isDead()&&!n.isCantInteract()&&p.getPlane()==n.getPlane()&&p.withinDistance(n,3)
        &&RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER,p.getX(),p.getY(),p.getPlane(),p.getSize(),new EntityStrategy(n),false)==0&&!RouteFinder.lastIsAlternative();}
    static final class Venue {
        final NPC npc;final int id;final WorldObject object;final WorldTile actor,origin;final Object controller,channel;
        Venue(Player p,NPC n,WorldObject o){npc=n;object=o;id=n!=null?n.getId():o.getId();actor=new WorldTile(n!=null?n:o);origin=new WorldTile(p);controller=p.getControlerManager().getControler();channel=p.getRealChannel();}
        boolean current(Player p){return ready(p)&&p.matches(origin)&&p.getControlerManager().getControler()==controller&&p.getRealChannel()==channel
            &&(npc!=null?near(p,npc)&&npc.getId()==id&&npc.matches(actor):object.getId()==id&&object.matches(actor)&&Native950Archaeology.reach(p,object));}
    }
    static Venue venue(Player p){Object v=p.getTemporaryAttributtes().get(VENUE);return v instanceof Venue?(Venue)v:null;}
    static boolean venue(Player p,int id){Venue v=venue(p);return v!=null&&v.id==id&&v.current(p);}
    /** Reserve all saved fields before invoking inventory permissions; no callback lies between item and receipt commits. */
    static boolean change(Player p,State next,Item[] take,Item[] give,BooleanSupplier owner,Native950ArchaeologyState.Progress progress,Native950ArchaeologyState.Relics relics){
        if(!ready(p)||stage(p)<0||!valid(next.bytes())||!owner.getAsBoolean())return false;verify();Native950FeatureState before=Native950FeatureState.stored(p),after;
        try{after=before.with(TAG,next.bytes());if(progress!=null)after=after.with(80,Native950ArchaeologyState.encodeProgress(progress));if(relics!=null)after=after.with(83,Native950ArchaeologyState.encodeRelics(relics));}
        catch(IllegalArgumentException full){p.sendMessage("Your Archaeology progress could not be saved. Please try again later.");return false;}
        if(!Native950FarmingPlanterPurchase.saveFits(p,after,85,80,83))return false;
        final Native950FeatureState saved=after;boolean ok=Native950QuestExchange.exchange(p,take,give,()->stage(p),()->Native950FeatureState.stored(p)==before&&owner.getAsBoolean(),()->saved.commit(p));
        if(ok)sync(p);else p.sendMessage("Make room for the tutorial supplies and check that you still have the required items.");return ok;
    }
    static boolean change(Player p,State next,Item[] take,Item[] give,BooleanSupplier owner){return change(p,next,take,give,owner,null,null);}
    static State next(Player p,int stage){State s=state(p);s.stage=stage;return s;}
    static Item[] one(int id,int n){return n==0?NONE:new Item[]{new Item(id,n)};}
    static boolean handles(NPC n,int option){if(n==null||option<1||option>5)return false;String label=n.getNative950MenuOption(option);return (n.getId()==REINIGER||n.getId()==GUILD||n.getId()==EZREAL||n.getId()==VELUCIA)&&"Talk to".equals(label);}
    static boolean npc(Player p,NPC n,int option,Native950ProductionMenu menu){
        boolean tutorial=handles(n,option)||active(p)&&(n.getId()==VELUCIA&&"Archaeology collection".equals(n.getNative950MenuOption(option)));
        if(!tutorial)return false;if(!near(p,n))return true;Venue v=new Venue(p,n,null);
        if(!active(p)){if(n.getId()==GUILD||n.getId()==REINIGER)Native950ArchaeologyGuild.qualifications(p,n,menu);else return false;return true;}
        if(n.getId()==VELUCIA){if(stage(p)==60||stage(p)==70){p.getTemporaryAttributtes().put(VENUE,v);Native950ArchaeologyCollectionsUi.openTraining(p);}else guide(p);return true;}
        if(n.getId()==EZREAL){if(soilBoxStep(p))Native950ArchaeologyGuildShop.open(p,n);else guide(p);return true;}
        int s=stage(p);if(s<0){p.sendMessage("Your saved Archaeology tutorial is unavailable.");return true;}
        if(s>=90&&n.getId()!=GUILD||s<90&&n.getId()!=REINIGER){p.sendMessage(s>=90?"Meet Reiniger inside the Archaeology Guild.":"Meet Reiniger by the dock east of the Archaeology Guild.");return true;}
        if(s==0){if(menu!=null)menu.openChoices("Archaeology tutorial",Collections.singletonList(new Native950ProductionMenu.Choice("Begin Archaeology training",()->begin(p,v))));return true;}
        if(s==5&&Native950Toolbelt.has(p,49539)){change(p,next(p,10),NONE,NONE,()->v.current(p));s=stage(p);}
        if(s==20&&(state(p).flags&1)!=0){int soil=Math.max(0,10-p.getInventory().getAmountOf(SOIL));change(p,next(p,25),NONE,one(SOIL,soil),()->v.current(p));}
        else if(s==40){List<Item> give=new ArrayList<>();for(int id:new int[]{IRON,WOOD}){int stored=Native950Archaeology.materials(p)[Native950Archaeology.materialSlot(id)];int need=Math.max(0,5-stored-held(p,id));if(need>0)give.add(new Item(id,need));}change(p,next(p,40),NONE,give.toArray(new Item[0]),()->v.current(p));p.sendMessage("Inspect the material storage container beside the workbench, then restore the sword.");}
        else if(s==50)change(p,next(p,60),NONE,NONE,()->v.current(p));
        else if(s==75)change(p,next(p,80),NONE,NONE,()->v.current(p));
        else if(s==90)change(p,next(p,95),NONE,NONE,()->v.current(p));
        else if(s==96){Native950ArchaeologyState.Progress progress=Native950ArchaeologyState.progress(p);progress.qualification=Math.max(1,progress.qualification);
            if(change(p,next(p,100),NONE,Native950QuestExchange.owns(p,JOURNAL)?NONE:one(JOURNAL,1),()->v.current(p)&&Native950QuestExchange.owns(p,BOX),progress,null)){
                Native950ArchaeologyCertificateUi.show(p,1);p.sendMessage("You complete the Archaeology tutorial and qualify as an Intern. Your journal records the dig sites and mysteries.");return true;}}
        reclaim(p,v);guide(p);return true;
    }
    static boolean begin(Player p,Venue v){if(stage(p)!=0||!v.current(p)||p.getInventory().getFreeSlots()<17){p.sendMessage("Make 17 free backpack spaces before beginning the tutorial.");return false;}
        if(!change(p,next(p,Native950Toolbelt.has(p,49539)?10:5),NONE,Native950Toolbelt.has(p,49539)?NONE:one(MATTOCK,1),()->v.current(p)))return false;
        Native950Toolbelt.sync(p);p.sendMessage("Reiniger adds archaeologist's tools to your tool belt. Add the bronze mattock, then uncover the Senntisten soil by the dock.");return true;}
    static boolean belt(Player p,int slot){
        if(stage(p)!=5||!Native950Toolbelt.ready(p))return true;Native950FeatureState before=Native950FeatureState.stored(p),after;try{after=before.with(TAG,next(p,10).bytes());}catch(IllegalArgumentException full){return true;}
        final Native950FeatureState saved=after;Map<Integer,Integer> belt=Native950Toolbelt.state(p);Map<Integer,Integer> copy=new TreeMap<>(belt);
        if(Native950QuestExchange.exchangeSlot(p,slot,MATTOCK,NONE,()->stage(p),()->Native950FeatureState.stored(p)==before&&belt.equals(copy)&&Native950Toolbelt.ready(p),()->{if(!belt.containsKey(49539))belt.put(49539,49539);saved.commit(p);})){Native950Toolbelt.sync(p);guide(p);}return true;
    }
    static void inspected(Player p,int slot,Item selected){if(stage(p)!=20||p.getInventory().getItem(slot)!=selected||selected.getId()!=DAMAGED)return;State s=state(p);s.flags|=1;change(p,s,NONE,NONE,()->p.getInventory().getItem(slot)==selected&&selected.getId()==DAMAGED);}
    static int held(Player p,int id){long n=p.getInventory().getAmountOf(id);for(Item item:p.getEquipment().getItems().getItems())if(item!=null&&item.getId()==id)n+=item.getAmount();
        if(p.getBank()!=null&&p.getBank().bankTabs!=null)for(Item[] tab:p.getBank().bankTabs)if(tab!=null)for(Item item:tab)if(item!=null&&item.getId()==id)n+=item.getAmount();return (int)Math.min(Integer.MAX_VALUE,n);}
    static void reclaim(Player p,Venue v){
        int s=stage(p),id=s==5?MATTOCK:s>=20&&s<50?DAMAGED:s>=50&&s<70?SWORD:s>=75&&s<85?CUP:-1;List<Item> give=new ArrayList<>();
        if(id>0&&!Native950QuestExchange.owns(p,id))give.add(new Item(id,1));
        if(s==25){int n=Math.max(0,10-state(p).screened-held(p,SOIL));if(n>0)give.add(new Item(SOIL,n));}
        if(s==40||s==45)for(int material:new int[]{IRON,WOOD}){int n=Math.max(0,5-held(p,material)-Native950Archaeology.materials(p)[Native950Archaeology.materialSlot(material)]);if(n>0)give.add(new Item(material,n));}
        if(s>=75&&s<=85){int n=Math.max(0,1000-held(p,NOTES));if(n>0)give.add(new Item(NOTES,n));}
        if(!give.isEmpty())change(p,state(p),NONE,give.toArray(new Item[0]),()->v.current(p));
    }
    static void guide(Player p){int s=stage(p);String line=s==0?"Speak to Reiniger by the dock east of the Archaeology Guild to begin.":s==5?"Add your bronze mattock to the tool belt.":s==10?"Uncover the Senntisten soil beside the Centurion remains.":s==15?"Excavate the Centurion remains to uncover an artefact.":s==20?"Inspect your damaged sword, then speak to Reiniger.":s==25?"Screen all ten heaps of Senntisten soil at the screening mesh.":s==40?"Speak to Reiniger, then inspect the material storage container.":s==45?"Restore the damaged sword at the archaeologist's workbench.":s==50?"Show Reiniger your restored sword.":s==60||s==70?"Take the sword to Velucia, contribute it to Training Weapons, and claim the collection reward.":s==75?"Tell Reiniger about the Mortal Cup.":s==80?"Offer the Mortal Cup to the mysterious monolith.":s==85?"Harness Font of Life at the monolith using your tutorial chronotes.":s==90?"Meet Reiniger inside the Archaeology Guild.":s==95?"Claim a free archaeological soil box from Ezreal's shop.":"Return to Reiniger inside the Guild to complete your tutorial.";p.sendMessage(line);}
    static boolean accepts(WorldObject o,int option){if(o==null||option!=1)return false;return o.getId()==116392&&"Uncover".equals(o.getDefinitions().options[0])||(o.getId()==115419||o.getId()==115420)&&"Screen".equals(o.getDefinitions().options[0]);}
    static boolean object(Player p,WorldObject o,String option,Native950ProductionMenu menu){
        if(o.getId()==116392){if(stage(p)==10&&Native950Archaeology.reach(p,o))p.getActionManager().setAction(new TutorialAction(o,0));else guide(p);return true;}
        if(o.getId()==115419||o.getId()==115420){if(stage(p)==25&&Native950Archaeology.reach(p,o))p.getActionManager().setAction(new TutorialAction(o,2));else if(active(p))guide(p);else p.sendMessage("Use the Archaeology workbench screening menu for other soils.");return true;}
        if(!active(p))return false;
        if(Native950ArchaeologyRelics.isMonolith(o)){
            int s=stage(p);
            // Only stages 80/85 own the click (offer Cup / harness Font). Earlier: guide. Later: fall through to Manage powers.
            if(s!=80&&s!=85){if(s<80)guide(p);return s<80;}
            if(!Native950Archaeology.reach(p,o))return true;p.getTemporaryAttributtes().put(VENUE,new Venue(p,null,o));return false;
        }
        if(Native950Archaeology.isStorage(o)&&stage(p)==40){Venue v=new Venue(p,null,o);if(change(p,next(p,45),NONE,NONE,()->v.current(p))){Native950MaterialTransfer.open(p,o);guide(p);}return true;}
        if(Native950Archaeology.isStation(o)){if(stage(p)!=45){guide(p);return true;}return false;}
        return false;
    }
    static boolean excavate(Player p,WorldObject o){if(p==null||stage(p)!=15){if(p!=null)guide(p);return false;}return p.getActionManager().setAction(new TutorialAction(o,1));}
    static final class TutorialAction extends Action {
        final WorldObject object;final int kind;Venue claim;boolean stopped;
        TutorialAction(WorldObject object,int kind){this.object=object;this.kind=kind;}
        boolean current(Player p){return !stopped&&claim!=null&&claim.current(p)&&stage(p)==(kind==0?10:kind==1?15:25)&&Native950Archaeology.mattock(p)>0;}
        public boolean start(Player p){claim=new Venue(p,null,object);if(!current(p))return false;p.setNextFaceWorldTile(object);setActionDelay(p,kind==0?4:1);return true;}
        public boolean process(Player p){return current(p);}
        public int processWithDelay(Player p){if(!current(p)||p.getActionManager().getAction()!=this)return -1;State s=state(p);Item[] take=NONE,give=NONE;double xp;
            if(kind==0){s.stage=15;xp=40;}
            else if(kind==1){s.progress=Math.min(25,s.progress+Math.max(1,Native950Archaeology.precision(Native950Archaeology.mattock(p))));
                boolean success=com.rs.utils.Utils.random(10000)<Native950Archaeology.successChance(Native950Archaeology.mattock(p));xp=success?8:1;List<Item> loot=new ArrayList<>();
                if(success)loot.add(new Item(com.rs.utils.Utils.random(2)==0?IRON:WOOD,1));if(com.rs.utils.Utils.random(100)<14)loot.add(new Item(SOIL,1));
                if(s.progress==25){s.stage=20;xp+=80;loot.add(new Item(DAMAGED,1));}give=loot.toArray(new Item[0]);}
            else {take=one(SOIL,1);s.screened++;if(s.screened==10)s.stage=40;xp=1;
                if(Native950Archaeology.screeningYields(p.getSkills().getLevel(Skills.ARCHAEOLOGY),com.rs.utils.Utils.random(2550000)))give=one(com.rs.utils.Utils.random(2)==0?IRON:WOOD,1);}
            Native950ArchaeologyState.Progress progress=null;if(kind==1&&s.progress==25){progress=Native950ArchaeologyState.progress(p);if(progress.excavated<Integer.MAX_VALUE)progress.excavated++;}
            if(!change(p,s,take,give,()->current(p)&&p.getActionManager().getAction()==this,progress,null))return -1;
            if(kind<2)p.setNextAnimation(new Animation(830));Native950Archaeology.addXp(p,xp,kind==1);if(kind==1)Native950Archaeology.progressBar(p,Native950ArchaeologyData.hotspot(116393),25-s.progress,false);
            if(s.stage!=(kind==0?10:kind==1?15:25)){guide(p);return -1;}return kind==1?4:3;
        }
        public void stop(Player p){stopped=true;p.setNextAnimation(new Animation(-1));if(kind==1)Native950Archaeology.progressBar(p,Native950ArchaeologyData.hotspot(116393),25-state(p).progress,true);}
    }
    /** The shared real workbench transaction owns the damaged sword/material debit and this saved receipt together. */
    static Native950FeatureState restoration(Player p,Native950Production.Recipe recipe,Native950FeatureState after){
        Item[] out=recipe.produced();if(out.length!=1||out[0].getId()!=SWORD)return after;if(stage(p)!=45)return null;return after.with(TAG,next(p,50).bytes());
    }
    static boolean contribute(Player p){if(stage(p)!=60||!venue(p,VELUCIA)||!Native950ArchaeologyUi.isOpen(p,656))return false;return change(p,next(p,70),one(SWORD,1),NONE,()->venue(p,VELUCIA)&&Native950ArchaeologyUi.isOpen(p,656));}
    static boolean claim(Player p){if(stage(p)!=70||!Native950ArchaeologyUi.isOpen(p,656))return false;if(!claimNear(p)){guide(p);return false;}return change(p,next(p,75),NONE,new Item[]{new Item(CUP,1),new Item(NOTES,1000)},()->claimNear(p)&&Native950ArchaeologyUi.isOpen(p,656));}
    /** Training Weapons stays open after a step, and its Claim button is varbit 46463 == 70. The frozen talk tile and a fresh pathfind are not required again. */
    static boolean claimNear(Player p){
        if(venue(p,VELUCIA))return true;if(!ready(p))return false;Venue v=venue(p);if(v==null||v.id!=VELUCIA)return false;
        NPC n=v.npc;WorldTile at=n!=null&&!n.hasFinished()&&World.containsNPC(n)&&n.getId()==VELUCIA?n:v.actor;return at!=null&&p.getPlane()==at.getPlane()&&p.withinDistance(at,12);
    }
    static boolean monolith(Player p){Venue v=venue(p);return v!=null&&v.object!=null&&Native950ArchaeologyRelics.isMonolith(v.object)&&v.current(p);}
    static boolean offer(Player p){if(stage(p)!=80||!monolith(p))return false;Native950ArchaeologyState.Relics r=Native950ArchaeologyState.relics(p);r.unlocked|=1L;
        boolean ok=change(p,next(p,85),one(CUP,1),NONE,()->monolith(p),null,r);if(ok)Native950ArchaeologyRelicsUi.sync(p);return ok;}
    static boolean harness(Player p,int loadout,int slot){if(stage(p)!=85||!monolith(p)||!Native950ArchaeologyUi.isOpen(p,691)||loadout!=0||slot>2)return false;
        Native950ArchaeologyState.Relics r=Native950ArchaeologyState.relics(p);if((r.unlocked&1L)==0)return false;if(slot<0)slot=0;r.loadouts[0][slot]=0;r.active=0;
        boolean ok=change(p,next(p,90),one(NOTES,1000),NONE,()->monolith(p)&&Native950ArchaeologyUi.isOpen(p,691),null,r);if(ok){Native950ArchaeologyRelicsUi.sync(p);guide(p);}return ok;}
    static boolean soilBoxStep(Player p){return stage(p)==95||stage(p)==96;}
    static boolean soilBox(Player p,BooleanSupplier guard){if(!soilBoxStep(p)||Native950QuestExchange.owns(p,BOX))return false;return change(p,next(p,96),NONE,one(BOX,1),guard);}
    static void populateRegion(int region){if(region!=13365)return;verify();Native950Archaeology.place(region,116392,3386,3394,0);}
}
