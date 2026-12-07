package com.rs.game.player.client;

import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import com.rs.game.player.actions.Action;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;

/** Original Lay/ground Lay/Take/Skin actors in a generated high-complexity dungeon.
 * Current Wiki gives levels, XP, 3..7 hides, bones and the any-trap rule. The old
 * animation timeline, five party traps, 500-tick lifetime and spawn distribution
 * are retained server policies, not independently established retail timings.
 */
final class Native950DgHunter {
    static final int KNIFE=17754,BONES=17674,SPINE=17764;
    static final int[] LEVEL={1,10,20,30,40,50,60,70,80,90};
    static final double[] XP={55,94.5,164,247,330,435.5,519,599.5,673,745.5};
    static final Map<NPC,Beast> BEASTS=new IdentityHashMap<>();
    static final Map<NPC,Trap> TRAPS=new IdentityHashMap<>();
    static final Map<Item,Made> MADE=new IdentityHashMap<>();
    static final Map<FloorItem,Native950DgFloor> DROPPED=new IdentityHashMap<>();
    private static final Object ITEM_BUSY=new Object();
    static IntUnaryOperator rolls=n->ThreadLocalRandom.current().nextInt(n);
    private Native950DgHunter(){}
    static int tier(int id){return id>=17756&&id<=17774&&(id-17756)%2==0?(id-17756)/2:-1;}
    static int[] items(){int[] ids=new int[10];for(int i=0;i<10;i++)ids[i]=17756+2*i;return ids;}
    static int[] npcs(){int[] ids=new int[30];for(int i=0;i<30;i++)ids[i]=11076+i;return ids;}
    static void verify(){Native950QuestPinFile.verify("/native950/dg-hunter-950.properties");}
    static final class Made {final Player player;final Native950DgFloor floor;Made(Player p,Native950DgFloor f){player=p;floor=f;}}
    static final class Trap {
        final Player owner;final Native950DgFloor floor;final NPC npc;final int tier;final WorldTile tile;
        int life=500;Beast claim;boolean made,hidden;
        Trap(Player p,Native950DgFloor f,NPC n,int t,boolean m){owner=p;floor=f;npc=n;tier=t;tile=new WorldTile(n);made=m;}
    }
    static final class Beast {
        final Native950DgFloor floor;final NPC npc;final int tier;final WorldTile tile;
        Trap trap;int elapsed,hides;boolean success,caught,busy;
        Beast(Native950DgFloor f,NPC n,int t){floor=f;npc=n;tier=t;tile=new WorldTile(n);}
    }
    static boolean floor(Player p,Native950DgFloor f){return p!=null&&f!=null&&f.high&&!f.ended&&f.member(p)&&Native950DgFloor.of(p)==f&&Native950DgTasks.inDungeon(p);}
    static boolean local(Player p,Native950DgFloor f){return floor(p,f)&&f.contains(p)&&Native950QuestExchange.ready(p)&&Native950RunecraftingBow.free(p)&&!p.isUnderCombat();}
    static boolean live(NPC n,Native950DgFloor f){return n!=null&&!n.hasFinished()&&World.getNPCs().get(n.getIndex())==n&&f.contains(n);}
    static boolean original(Beast b){return BEASTS.get(b.npc)==b&&live(b.npc,b.floor)&&b.tile.matches(b.npc)&&b.npc.getId()==11086+b.tier+(b.caught?10:0);}
    static boolean original(Trap t){return TRAPS.get(t.npc)==t&&!t.floor.ended&&(t.hidden?t.claim!=null:live(t.npc,t.floor)&&t.tile.matches(t.npc)&&t.npc.getId()==11076+t.tier);}
    static NPC actor(Native950DgFloor f,int id,WorldTile tile,int size){NPC n=NPC.createNative950(id,tile,size);World.addNative950Npc(n);World.updateEntityRegion(n);Native950World.getInstance().nativeNpcs().add(n);f.extras.add(n);return n;}
    static Beast spawn(Native950DgFloor f,int t,WorldTile tile){verify();if(f==null||!f.high||f.ended||t<0||t>9||!f.contains(tile)||!World.isFloorFree(tile.getPlane(),tile.getX(),tile.getY(),3))return null;NPC n=actor(f,11086+t,tile,3);Beast b=new Beast(f,n,t);BEASTS.put(n,b);return b;}
    static void remove(Native950DgFloor f,NPC n){f.extras.removeIf(x->x==n);Native950World.getInstance().nativeNpcs().remove(n);if(!n.hasFinished())World.removeNative950Npc(n);}
    /** Legacy dummy1957 is a variable NPC in950. Remove the real trap and send its pinned native spot at the same tile. */
    static void burst(Trap t,int graphic){verify();t.hidden=true;remove(t.floor,t.npc);for(Player p:t.floor.members){if(!t.floor.contains(p)||p.getRealChannel()==null||!p.getRealChannel().isActive())continue;int[] origin=Native950QuestPresentation.origin(p);if(origin==null)continue;int x=t.tile.getX()-origin[0],y=t.tile.getY()-origin[1];if(x<0||y<0||x>=Native950Packets.SCENE_SIZE||y>=Native950Packets.SCENE_SIZE)continue;p.getRealChannel().write(Native950Packets.zonePartialFollows(x>>3,y>>3,t.tile.getPlane()));p.getRealChannel().write(Native950QuestPresentation.mapAnimPacket(t.tile.getX()&7,t.tile.getY()&7,graphic,0,0));}}
    static boolean handles(int id,String option){return tier(id)>=0&&("Lay".equalsIgnoreCase(option)||"Drop".equalsIgnoreCase(option));}
    static void item(Player p,int slot,int id,String option){if(!handles(id,option))return;if("Drop".equalsIgnoreCase(option)){drop(p,slot,id);return;}lay(p,slot,id,null);}
    static boolean ground(int id,int option){if(tier(id)<0||option<1||option>5)return false;String[] options=Native950CacheItems.definition(id).groundOptions;return options!=null&&"Lay".equals(options[option-1]);}
    static boolean layGround(Player p,FloorItem item){return item!=null&&tier(item.getId())>=0&&lay(p,-1,item.getId(),item);}
    static boolean made(Player p,Item item,Native950DgFloor f){Made m=MADE.get(item);return m!=null&&m.player==p&&m.floor==f;}
    /** Called only after a successful Fletching receipt; untouched inventory identities survive container publication. */
    static void crafted(Player p,int id,Item[] before){if(id!=SPINE)return;Native950DgFloor f=Native950DgFloor.of(p);if(!floor(p,f))return;for(Item i:p.getInventory().items.getItems())if(i!=null&&i.getId()==SPINE&&Native950QuestExchange.ordinary(i)&&!Native950DgFloor.has(Arrays.asList(before),i)){MADE.put(i,new Made(p,f));Native950DgTasks.mark(p,577,1);}}
    static void transferred(Player p,Item source,Item target){Made m=MADE.remove(source);if(m!=null&&m.player==p&&floor(p,m.floor))MADE.put(target,m);}
    static void taken(Player p,FloorItem source,Item[] before){DROPPED.remove(source);if(!made(p,source,Native950DgFloor.of(p)))return;for(Item i:p.getInventory().items.getItems())if(i!=null&&i.getId()==SPINE&&!Native950DgFloor.has(Arrays.asList(before),i)){transferred(p,source,i);return;}}
    static int count(Native950DgFloor f){int n=0;for(Trap t:TRAPS.values())if(t.floor==f)n++;return n;}
    static boolean clear(Native950DgFloor f,WorldTile tile){if(!f.contains(tile)||!World.isFloorFree(tile.getPlane(),tile.getX(),tile.getY(),1)||World.getObjectWithSlot(tile,Region.OBJECT_SLOT_FLOOR)!=null)return false;for(Trap t:TRAPS.values())if(t.tile.matches(tile))return false;for(Beast b:BEASTS.values())if(b.floor==f&&distance(tile,b.npc)==0)return false;return true;}
    static int distance(WorldTile p,NPC n){if(p.getPlane()!=n.getPlane())return Integer.MAX_VALUE;int size=n.getSize(),dx=Math.max(n.getX()-p.getX(),p.getX()-(n.getX()+size-1)),dy=Math.max(n.getY()-p.getY(),p.getY()-(n.getY()+size-1));return Math.max(0,Math.max(dx,dy));}
    static boolean pile(FloorItem item){return item!=null&&Native950DgFloor.has(World.getRegion(item.getTile().getRegionId()).getGroundItemsSafe(),item);}
    static boolean lay(Player p,int slot,int id,FloorItem ground){Native950DgFloor f=Native950DgFloor.of(p);if(tier(id)<0||!local(p,f)||ground==null&&(slot<0||slot>=28))return false;return p.getActionManager().setAction(new Lay(p,slot,id,ground));}
    static final class Lay extends Action {
        final Native950DgFloor floor;final WorldTile origin;final Object controller,channel;final int slot,id,tier;final Item source;final FloorItem ground;final boolean own;
        boolean stopped,busy;
        Lay(Player p,int slot,int id,FloorItem ground){floor=Native950DgFloor.of(p);origin=new WorldTile(p);controller=p.getControlerManager().getControler();channel=p.getRealChannel();this.slot=slot;this.id=id;tier=tier(id);this.ground=ground;source=ground==null?p.getInventory().getItem(slot):ground;own=made(p,source,floor);}
        boolean valid(Player p){return !stopped&&local(p,floor)&&origin.matches(p)&&p.getRealChannel()==channel&&p.getControlerManager().getControler()==controller&&p.getSkills().getLevel(Skills.HUNTER)>=LEVEL[tier]&&count(floor)<5&&clear(floor,origin)&&source!=null&&source.getId()==id&&source.getAmount()==1&&Native950QuestExchange.ordinary(source)&&(ground==null?p.getInventory().getItem(slot)==source:pile(ground)&&ground.getTile().matches(origin)&&Native950GroundPickup.mayTake(p,ground));}
        public boolean start(Player p){if(!valid(p)){p.sendMessage("You cannot lay that trap here, or your Hunter level is too low.");return false;}verify();p.setNextAnimation(new Animation(827));setActionDelay(p,1);return true;}
        public boolean process(Player p){return p.getActionManager().getAction()==this&&valid(p);}
        public int processWithDelay(Player p){if(busy)return 0;if(!process(p))return end(p);busy=true;try{
            if(own&&!Native950DgTasks.prepare(p))return end(p);final byte[] tasks=Native950DgTasks.bytes(p)==null?null:Native950DgTasks.bytes(p).clone();
            boolean ok;if(ground==null)ok=Native950QuestExchange.exchangeSlot(p,slot,id,new Item[0],()->0,()->process(p)&&Arrays.equals(tasks,Native950DgTasks.bytes(p)),()->place(p));
            else {Native950DgFletching.Context before=new Native950DgFletching.Context(p);
                if(!p.getControlerManager().canTakeItem(ground)||!Native950QuestHooks.canTake(p,ground)||!before.unchanged(p)||!process(p))return end(p);
                ok=Native950QuestExchange.exchange(p,new Item[0],new Item[0],()->0,()->process(p)&&Arrays.equals(tasks,Native950DgTasks.bytes(p)),()->{World.getRegion(ground.getTile().getRegionId()).getGroundItemsSafe().removeIf(i->i==ground);DROPPED.remove(ground);place(p);});}
            return end(p);
        }finally{busy=false;}}
        void place(Player p){stopped=true;MADE.remove(source);NPC n=actor(floor,11076+tier,origin,1);TRAPS.put(n,new Trap(p,floor,n,tier,own));if(own)Native950DgTasks.mark(p,577,3);p.sendMessage("You lay the trap onto the floor.");}
        int end(Player p){stopped=true;return p.getActionManager().getAction()==this?-1:0;}
        public void stop(Player p){stopped=true;}
    }
    static void drop(Player p,int slot,int id){Native950DgFloor f=Native950DgFloor.of(p);if(!local(p,f)||slot<0||slot>=28||p.getTemporaryAttributtes().containsKey(ITEM_BUSY))return;p.getTemporaryAttributtes().put(ITEM_BUSY,Boolean.TRUE);try{Item source=p.getInventory().getItem(slot);if(source==null||source.getId()!=id||source.getAmount()!=1||!Native950QuestExchange.ordinary(source))return;WorldTile tile=new WorldTile(p);final boolean own=made(p,source,f);Object action=p.getActionManager().getAction();Native950DgFletching.Context before=new Native950DgFletching.Context(p);
        if(!p.getControlerManager().canDropItem(source)||!before.unchanged(p)||p.getActionManager().getAction()!=action)return;
        Native950QuestExchange.exchangeSlot(p,slot,id,new Item[0],()->0,()->local(p,f)&&p.getActionManager().getAction()==action&&p.getInventory().getItem(slot)==source&&tile.matches(p),()->{FloorItem g=new FloorItem(new Item(id,1),tile,p,false,true);g.setPublicTransferAllowed(true);World.getRegion(tile.getRegionId()).getGroundItemsSafe().add(g);DROPPED.put(g,f);if(own)transferred(p,source,g);Native950InventoryDrop.scheduleLifetime(g);});
        }finally{p.getTemporaryAttributtes().remove(ITEM_BUSY);}
    }
    /** Scoped ordinary Take: capture dungeon/session/position and exact pile before external callbacks. */
    static Native950Containers.Result pickup(Player p,Native950Containers c,FloorItem item,List<FloorItem> pile,int radius){
        Native950DgFloor f=Native950DgFloor.of(p);if(!local(p,f)||item==null||tier(item.getId())<0||item.getAmount()!=1||!Native950QuestExchange.ordinary(item)||c!=Native950Skilling.containers(p)||!c.ownsInventory(p)||p.getTemporaryAttributtes().containsKey(ITEM_BUSY))return Native950Containers.Result.STALE;
        final int id=item.getId();WorldTile tile=new WorldTile(item.getTile());Object action=p.getActionManager().getAction();Native950DgFletching.Context before=new Native950DgFletching.Context(p);
        java.util.function.BooleanSupplier current=()->local(p,f)&&before.unchanged(p)&&p.getActionManager().getAction()==action&&f.contains(tile)&&item.getTile().matches(tile)&&item.getId()==id&&item.getAmount()==1&&Native950QuestExchange.ordinary(item)&&Native950GroundPickup.mayTake(p,item)&&Native950DgFloor.has(pile,item)&&(radius<0?Native950GroundPickup.reaches(p.getX(),p.getY(),p.getPlane(),tile):p.getPlane()==tile.getPlane()&&Math.abs(p.getX()-tile.getX())<=radius&&Math.abs(p.getY()-tile.getY())<=radius);
        if(!current.getAsBoolean())return Native950Containers.Result.STALE;p.getTemporaryAttributtes().put(ITEM_BUSY,Boolean.TRUE);try{
            if(!p.getControlerManager().canTakeItem(item)||!Native950QuestHooks.canTake(p,item)||!current.getAsBoolean())return Native950Containers.Result.STALE;
            Item[] original=p.getInventory().items.getItems().clone();boolean moved=Native950QuestExchange.exchange(p,new Item[0],new Item[]{new Item(id,1)},()->0,current,()->{pile.removeIf(i->i==item);taken(p,item,original);Native950RuneMetrics.pickup(p,id,1);Native950QuestHooks.taken(p,item);});
            return moved?Native950Containers.Result.consumed(1):Native950Containers.Result.STALE;
        }finally{p.getTemporaryAttributtes().remove(ITEM_BUSY);}
    }
    static boolean handles(Player p,NPC n,int op){Trap t=TRAPS.get(n);if(t!=null)return op==1&&original(t)&&floor(p,t.floor);Beast b=BEASTS.get(n);return b!=null&&b.caught&&op==1&&original(b)&&floor(p,b.floor);}
    static String examine(Player p,NPC n){Beast b=BEASTS.get(n);return b!=null&&original(b)&&floor(p,b.floor)&&!b.caught?"A big, slow creature with a tough leathery hide. You can use a hunter trap to capture these for hides. (Tier "+(b.tier+1)+")":null;}
    static boolean knife(Player p,NPC n,int id){Beast b=BEASTS.get(n);return id==KNIFE&&b!=null&&b.caught&&original(b)&&floor(p,b.floor);}
    static void skin(Player p,NPC n,int knifeSlot){Beast b=BEASTS.get(n);if(b==null||!b.caught||b.busy||!original(b)||!local(p,b.floor)||distance(p,n)>1||p.getSkills().getLevel(Skills.HUNTER)<LEVEL[b.tier])return;
        Item tool=knifeSlot<0?null:p.getInventory().getItem(knifeSlot);if(knifeSlot>=0&&(tool==null||tool.getId()!=KNIFE||tool.getAmount()!=1||!Native950QuestExchange.ordinary(tool)))return;
        if(knifeSlot<0&&p.getVarsManager().getBitValue(3013)!=1&&!Native950QuestExchange.ordinaryHeld(p,KNIFE,1))return;
        final int level=p.getSkills().getLevel(Skills.HUNTER);Object action=p.getActionManager().getAction();b.busy=true;try{Native950QuestExchange.exchange(p,new Item[0],new Item[]{new Item(17424+2*b.tier,b.hides),new Item(BONES,1)},()->b.caught?1:0,
            ()->original(b)&&local(p,b.floor)&&p.getActionManager().getAction()==action&&distance(p,n)<=1&&p.getSkills().getLevel(Skills.HUNTER)==level&&(knifeSlot<0?(p.getVarsManager().getBitValue(3013)==1||Native950QuestExchange.ordinaryHeld(p,KNIFE,1)):p.getInventory().getItem(knifeSlot)==tool&&Native950QuestExchange.ordinary(tool)&&tool.getId()==KNIFE&&tool.getAmount()==1),
            ()->{BEASTS.remove(n);remove(b.floor,n);p.setNextAnimation(new Animation(827));p.sendMessage("You skin the carcass.");});}finally{b.busy=false;}
    }
    static void use(Player p,NPC n,int op){if(!handles(p,n,op))return;Trap t=TRAPS.get(n);if(t==null){skin(p,n,-1);return;}if(t.owner!=p){p.sendMessage("This trap is not yours to remove!");return;}if(t.claim!=null||!local(p,t.floor)||distance(p,n)>1)return;
        Object action=p.getActionManager().getAction();Item[] before=p.getInventory().items.getItems().clone();Native950QuestExchange.exchange(p,new Item[0],new Item[]{new Item(17756+2*t.tier,1)},()->t.life,()->original(t)&&t.claim==null&&local(p,t.floor)&&p.getActionManager().getAction()==action&&distance(p,n)<=1,()->{TRAPS.remove(n);remove(t.floor,n);if(t.made)for(Item i:p.getInventory().items.getItems())if(i!=null&&i.getId()==SPINE&&!Native950DgFloor.has(Arrays.asList(before),i))MADE.put(i,new Made(p,t.floor));p.setNextAnimation(new Animation(827));});
    }
    /** Wiki does not publish this probability. Preserve old equal/higher-tier curve, with a bounded nonzero lower-tier chance. */
    static int chance(int prey,int trap){return Math.max(5,Math.min(90,50+10*(trap-prey)));}
    static void tick(){
        for(Trap t:new ArrayList<>(TRAPS.values())){if(!original(t)||!floor(t.owner,t.floor)){retire(t);continue;}if(t.claim==null&&--t.life<=0)retire(t);}
        for(Beast b:new ArrayList<>(BEASTS.values())){
            if(!original(b)){BEASTS.remove(b.npc);if(b.trap!=null)retire(b.trap);continue;}if(b.caught)continue;
            if(b.trap==null){for(Trap t:new ArrayList<>(TRAPS.values()))if(t.floor==b.floor&&t.claim==null&&original(t)&&floor(t.owner,t.floor)&&t.owner.getSkills().getLevel(Skills.HUNTER)>=LEVEL[b.tier]&&distance(t.tile,b.npc)<=2&&rolls.applyAsInt(4)==0){b.trap=t;t.claim=b;b.elapsed=0;b.success=rolls.applyAsInt(100)<chance(b.tier,t.tier);b.npc.setNextFaceEntity(t.npc);break;}continue;}
            Trap t=b.trap;if(!original(t)||!floor(t.owner,t.floor)||t.owner.getSkills().getLevel(Skills.HUNTER)<LEVEL[b.tier]){retire(t);continue;}int elapsed=++b.elapsed;
            if(!b.success){if(elapsed==5)b.npc.setNextAnimation(new Animation(13264));if(elapsed==8)burst(t,2561+t.tier);if(elapsed>=16)retire(t);}
            else {if(elapsed==9)burst(t,2551+t.tier);if(elapsed==13)b.npc.setNextAnimation(new Animation(13260));if(elapsed>=18){b.hides=3+rolls.applyAsInt(5);b.caught=true;b.npc.setNative950Definition(11096+b.tier);t.owner.getSkills().addXp(Skills.HUNTER,XP[b.tier]);retire(t);}}
        }
    }
    static void retire(Trap t){if(t==null)return;TRAPS.remove(t.npc);if(t.claim!=null){t.claim.trap=null;t.claim.elapsed=0;}t.claim=null;remove(t.floor,t.npc);}
    static void leave(Player p){for(Trap t:new ArrayList<>(TRAPS.values()))if(t.owner==p)retire(t);MADE.entrySet().removeIf(e->e.getValue().player==p);}
    static void end(Native950DgFloor f){for(Trap t:new ArrayList<>(TRAPS.values()))if(t.floor==f)retire(t);for(Beast b:new ArrayList<>(BEASTS.values()))if(b.floor==f){BEASTS.remove(b.npc);remove(f,b.npc);}for(Map.Entry<FloorItem,Native950DgFloor> e:new ArrayList<>(DROPPED.entrySet()))if(e.getValue()==f){FloorItem g=e.getKey();World.getRegion(g.getTile().getRegionId()).getGroundItemsSafe().removeIf(i->i==g);DROPPED.remove(g);}MADE.entrySet().removeIf(e->e.getValue().floor==f);}
    static void forget(){TRAPS.clear();BEASTS.clear();MADE.clear();DROPPED.clear();}
}
