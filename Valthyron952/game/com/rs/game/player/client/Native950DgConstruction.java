package com.rs.game.player.client;

import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions.InterfaceAction;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.*;

/** Native995 Start Room Modifications, exact floor scenery and shared party facilities. */
final class Native950DgConstruction {
    static final int FACE=995, USE_MODE=189;
    static final int PORTAL=0, FARM=1, RANGE=2, ALTAR=3;
    static final int[] BUTTON={35,49,60,67}, LEVEL={1,25,50,75};
    static final double[] XP={0,9,13.5,29.1};
    static final int[][] MATERIAL={{},{17684,17652},{17688,17656},{17692,17660}};
    static final int[][] IDS={{53124,53125,53126,7528,55606},{53136,53173,53210,53702,55609},
        {53284,53305,53326,53347,55646},{53368,53376,53384,53739,55667}};
    static final int[] NATURAL={51609,51061,52154,55126,55992};
    static final int[] BONES={17670,17672,17674,17676,18830};
    static final double[] BONE_XP={18,21.2,60,288,720};
    static final double[] FIRE_XP={25,44.5,65.6,88.3,112.6,138.5,166,195.1,225.8,258.1};
    private static final Object KEY=new Object(), BUSY=new Object();
    static final Map<Native950DgFloor,Facility> FACILITIES=new IdentityHashMap<>();
    static final Map<Player,Use> USES=new IdentityHashMap<>();
    static final class Facility {
        final Native950DgFloor floor; final WorldObject portal;
        final Map<Player,Integer> prayerSpent=new IdentityHashMap<>();
        WorldObject object; int kind=PORTAL,fuel=-1,life; Player builder;
        Facility(Native950DgFloor f,WorldObject o){floor=f;portal=o;object=o;}
        WorldObject current(){return kind==FARM?Native950DgFarming.current(floor):object;}
    }
    static void verify(){Native950QuestPinFile.verify("/native950/dg-construction-950.properties");}
    // Current Daemonheim tools are supplied by default, as with the native Fletching/Hunter knife.
    static boolean tool(Player p,int id){return Native950DgFloor.of(p)!=null||p.getDungeoneeringToolbelt().containsTool(id)||Native950QuestExchange.ordinaryHeld(p,id,1);}
    static Facility facility(Native950DgFloor f){
        if(f==null||f.ended)return null;
        Facility r=FACILITIES.get(f);
        if(r==null){WorldObject portal=Native950DgSpells.portalObject(f);if(portal==null)return null;
            verify();r=new Facility(f,portal);FACILITIES.put(f,r);}
        return r;
    }
    static void addIds(Set<Integer> ids){for(int[] row:IDS)for(int id:row)ids.add(id);
        for(int b:IDS[RANGE])for(int i=1;i<=20;i++)ids.add(b+i);
        for(int b:NATURAL){ids.add(b);ids.add(b+1);}for(int b:IDS[ALTAR])ids.add(b+1);}
    static boolean original(WorldObject o){return o!=null&&World.getObjectWithType(o,o.getType())==o;}
    static boolean natural(Native950DgFloor f,WorldObject o){if(f==null||o==null||!f.contains(o)||!original(o))return false;
        boolean id=false;for(int n:NATURAL)if(o.getId()==n||o.getId()==n+1)id=true;
        Native950DgLayout.Room room=f.roomAt(o);return id&&room!=null&&f.rooms.get(room).revealed;}
    static boolean owns(Facility r,WorldObject o){return r!=null&&!r.floor.ended&&o!=null&&r.current()==o&&original(o);}
    static boolean claims(Player p,WorldObject o,int option){Facility r=facility(Native950DgFloor.of(p));
        if(r==null||!r.floor.member(p))return false;
        if(natural(r.floor,o))return option==1||option==2;
        if(!owns(r,o))return false;
        return option==5&&r.floor.high&&"Replace".equals(o.getDefinitions().options[4])||r.kind==ALTAR&&(option==1||option==2)||r.kind==RANGE&&option==1;
    }
    static boolean local(Player p,Facility r,boolean combat){return r!=null&&r.floor.member(p)&&Native950DgFloor.of(p)==r.floor&&r.floor.contains(p)
        &&Native950QuestExchange.ready(p)&&Native950Runecrafting.stationary(p)&&(combat||!p.isUnderCombat());}
    static boolean ownsLit(Player p,WorldObject o){Facility r=facility(Native950DgFloor.of(p));return r!=null&&r.floor.member(p)&&owns(r,o)&&r.kind==RANGE&&r.life>0&&o.getId()==IDS[RANGE][r.floor.theme]+11+r.fuel;}
    static boolean lit(Player p,WorldObject o){Facility r=facility(Native950DgFloor.of(p));return local(p,r,false)&&ownsLit(p,o)&&Native950Mining.inReach(p,o);}
    static int rangeTier(WorldObject o){for(Facility r:FACILITIES.values())if(owns(r,o)&&r.kind==RANGE&&r.life>0)return r.fuel;return -1;}
    static void object(Player p,WorldObject o,int option){Facility r=facility(Native950DgFloor.of(p));if(!claims(p,o,option))return;
        if(option==5){open(p,o);return;}
        if(natural(r.floor,o)||r.kind==ALTAR){recharge(p,r,o,option==2);return;}
        if(r.kind==RANGE){if(!local(p,r,false)||!Native950Mining.inReach(p,o))return;
            if(r.life>0){Native950DgCooking.open(p,o,-1);return;}
            if(r.fuel>=0){p.getActionManager().setAction(new Fuel(p,r,o,-1,0));return;}
            int slot=-1;for(int s=0;s<28;s++){Item i=p.getInventory().getItem(s);if(i!=null&&branch(i.getId())>=0){if(slot>=0&&p.getInventory().getItem(slot).getId()!=i.getId()){p.sendMessage("Use the branches you wish to add on the empty range.");return;}slot=s;}}
            if(slot<0){p.sendMessage("Use some dungeon branches on the empty range.");return;}
            p.getActionManager().setAction(new Fuel(p,r,o,slot,p.getInventory().getItem(slot).getId()));
        }
    }
    static final class Context {
        final Facility facility;final WorldObject object;final int id,type,rotation;final WorldTile tile,origin;final Object controller,channel;
        final Native950DgFletching.Context inventory;
        Context(Player p,Facility r,WorldObject o){facility=r;object=o;id=o.getId();type=o.getType();rotation=o.getRotation();tile=new WorldTile(o);origin=new WorldTile(p);
            controller=p.getControlerManager().getControler();channel=p.getRealChannel();inventory=new Native950DgFletching.Context(p);}
        boolean current(Player p,boolean combat){return local(p,facility,combat)&&origin.matches(p)&&channel==p.getRealChannel()&&controller==p.getControlerManager().getControler()
            &&object.getId()==id&&object.getType()==type&&object.getRotation()==rotation&&object.matches(tile)&&original(object)
            &&(owns(facility,object)||natural(facility.floor,object))&&Native950Mining.inReach(p,object);}
        boolean unchanged(Player p){return current(p,false)&&inventory.unchanged(p);}
    }
    static final class View {
        final Context context;Native950InventionScreens.Central central;int settle=2;
        View(Player p,Facility r,WorldObject o){context=new Context(p,r,o);}
    }
    static View view(Player p){Object v=p.getTemporaryAttributtes().get(KEY);return v instanceof View?(View)v:null;}
    static boolean current(Player p,View v){return v!=null&&view(p)==v&&v.context.unchanged(p)&&v.central==Native950InventionScreens.central(p)
        &&Native950InventionScreens.isOpen(p,FACE)&&p.getActionManager().getAction()==null&&!p.getDialogueManager().hasDialogue();}
    static void open(Player p,WorldObject o){Facility r=facility(Native950DgFloor.of(p));if(!local(p,r,false)||!r.floor.high||!owns(r,o)||!Native950Mining.inReach(p,o)||p.getTemporaryAttributtes().containsKey(BUSY))return;
        verify();View v=new View(p,r,o);p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);try{
            Native950InventionScreens.Central before=Native950InventionScreens.central(p);p.stopAll();
            if(!v.context.unchanged(p)||p.getActionManager().getAction()!=null||p.getDialogueManager().hasDialogue()||!Native950InventionScreens.centralFree(p)
                ||Native950InventionScreens.central(p)!=null&&Native950InventionScreens.central(p)!=before)return;
            Native950InventionScreens.openCentral(p,FACE,600,400);v.central=Native950InventionScreens.central(p);p.getTemporaryAttributtes().put(KEY,v);render(p);
        }finally{p.getTemporaryAttributtes().remove(BUSY);}}
    static void render(Player p){for(int c:BUTTON)send(p,Native950Packets.interfaceEvents(FACE,c,-1,-1,2));
        // Existing authored rows remain visible; unsupported photo/profile services cannot consume materials.
        for(int c:new int[]{42,74})send(p,Native950Packets.interfaceEvents(FACE,c,-1,-1,0));
        for(int c:new int[]{34,48,59,66})send(p,Native950Packets.hideInterface(FACE,c,true));
        for(int c:new int[]{41,73})send(p,Native950Packets.hideInterface(FACE,c,false));
        send(p,Native950Packets.interfaceEvents(FACE,30,-1,-1,2));}
    static boolean handle(Player p,InterfaceAction a){if(a.interfaceId()!=FACE)return false;View v=view(p);if(v==null)return false;
        if(!current(p,v)){close(p);return true;}if(a.componentId()==30&&a.option()==1){close(p);return true;}
        if(a.option()!=1||a.slot()!=-1||a.itemId()!=-1||p.getTemporaryAttributtes().containsKey(BUSY))return true;
        int kind=-1;for(int n=0;n<BUTTON.length;n++)if(BUTTON[n]==a.componentId())kind=n;if(kind<0)return true;
        p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);try{
            if(!p.getControlerManager().processButtonClick(FACE,a.componentId(),-1,-1,PacketRepository.ACTION_BUTTON1_PACKET)||!current(p,v))return true;
            if(kind==v.context.facility.kind)return true;
            if(p.getSkills().getLevel(Skills.CONSTRUCTION)<LEVEL[kind]||!tool(p,17883)){p.sendMessage("You need the required Construction level and a hammer.");return true;}
            for(int id:MATERIAL[kind])if(!Native950QuestExchange.ordinaryHeld(p,id,5)){p.sendMessage("You do not have the required dungeon materials.");return true;}
            if(kind==ALTAR&&!Native950DgTasks.prepare(p))return true;
            Build work=new Build(v.context,kind,Native950DgTasks.bytes(p));close(p);
            if(work.valid(p))p.getActionManager().setAction(work);return true;
        }finally{p.getTemporaryAttributtes().remove(BUSY);}}
    static void close(Player p){View v=view(p);if(v==null)return;p.getTemporaryAttributtes().remove(KEY);
        if(v.central==Native950InventionScreens.central(p))Native950InventionScreens.closeCentral(p,FACE);}
    static void tickUi(Player p){View v=view(p);if(v==null)return;if(!current(p,v)){close(p);return;}if(v.settle>0&&--v.settle==0)render(p);}
    static final class Build extends Action {
        final Context context;final int kind;final byte[] tasks;boolean busy,done;
        Build(Context c,int k,byte[] b){context=c;kind=k;tasks=b==null?null:b.clone();}
        boolean valid(Player p){if(done||!context.unchanged(p)||!owns(context.facility,context.object)||!context.facility.floor.high||p.getSkills().getLevel(Skills.CONSTRUCTION)<LEVEL[kind]
            ||!tool(p,17883)||!Arrays.equals(tasks,Native950DgTasks.bytes(p))||!Native950RunecraftingBow.free(p))return false;
            for(int id:MATERIAL[kind])if(!Native950QuestExchange.ordinaryHeld(p,id,5))return false;return true;}
        public boolean start(Player p){if(!valid(p))return false;p.setNextAnimation(new Animation(3683));setActionDelay(p,1);return true;}
        public boolean process(Player p){return p.getActionManager().getAction()==this&&valid(p);}
        public int processWithDelay(Player p){if(busy)return 0;if(!process(p))return -1;busy=true;try{
            Item[] used=new Item[MATERIAL[kind].length];for(int n=0;n<used.length;n++)used[n]=new Item(MATERIAL[kind][n],5);
            boolean ok=Native950QuestExchange.exchange(p,used,new Item[0],()->context.facility.kind,()->process(p),()->{
                replace(context.facility,kind,p);done=true;if(XP[kind]>0)p.getSkills().addXp(Skills.CONSTRUCTION,XP[kind]);if(kind==ALTAR)Native950DgTasks.mark(p,588,1);
            });return p.getActionManager().getAction()==this?-1:0;
        }finally{busy=false;}}
        public void stop(Player p){done=true;p.setNextAnimation(new Animation(-1));}
    }
    static void replace(Facility r,int kind,Player builder){WorldObject old=r.current();Native950DgFarming.unregister(r.floor,old);
        int rot=r.floor.placement[r.floor.layout.start().x][r.floor.layout.start().y].rotation;
        int id=IDS[kind][r.floor.theme];ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(id);int ownRotation=kind==PORTAL?0:1;
        int[] xy=Native950DgRooms.local(3,0,rot,d.sizeX,d.sizeY,ownRotation);
        r.object=kind==PORTAL?r.portal:new WorldObject(id,10,(rot+ownRotation)&3,r.floor.tile(r.floor.layout.start(),xy[0],xy[1]));
        if(!old.matches(r.object)){World.removeObject(old);WorldObject restored=World.getObjectWithType(old,old.getType());if(restored==r.portal)World.removeObject(restored);}
        // Region.spawnObject first restores a removed template object. A second spawn installs our
        // replacement over that original; never retain the requested object unless it is authoritative.
        World.spawnObject(r.object);if(!original(r.object))World.spawnObject(r.object);
        if(!original(r.object))throw new IllegalStateException("Construction scenery was not installed");
        r.kind=kind;r.builder=builder;r.fuel=-1;r.life=0;
        if(kind==FARM&&!Native950DgFarming.register(r.floor,r.object))throw new IllegalStateException("Built patch registration failed");
    }
    static int branch(int id){return id>=17682&&id<=17700&&(id-17682)%2==0?(id-17682)/2:-1;}
    static int bone(int id){for(int n=0;n<BONES.length;n++)if(BONES[n]==id)return n;return -1;}
    static boolean acceptsItem(Player p,WorldObject o,int id){Facility r=facility(Native950DgFloor.of(p));return r!=null&&(bone(id)>=0&&(natural(r.floor,o)||owns(r,o)&&r.kind==ALTAR)
        ||branch(id)>=0&&owns(r,o)&&r.kind==RANGE&&r.fuel<0);}
    static final class Use {final Context context;final int slot,id,amount;final Item item;Use(Player p,Facility r,WorldObject o,int s,int i){context=new Context(p,r,o);slot=s;id=i;item=p.getInventory().getItem(s);amount=item==null?0:item.getAmount();}
        boolean held(Player p){return p.getInventory().getItem(slot)==item&&item!=null&&item.getId()==id&&item.getAmount()==amount&&Native950QuestExchange.ordinary(item);}
        boolean arrived(Player p){return held(p)&&local(p,context.facility,false)&&p.getRealChannel()==context.channel&&p.getControlerManager().getControler()==context.controller
            &&context.object.getId()==context.id&&context.object.getType()==context.type&&context.object.getRotation()==context.rotation&&context.object.matches(context.tile)
            &&original(context.object)&&acceptsItem(p,context.object,id)&&Native950Mining.inReach(p,context.object)&&Native950RunecraftingBow.free(p)
            &&p.getActionManager().getAction()==null&&!p.getDialogueManager().hasDialogue();}}
    static boolean capture(Player p,WorldObject o,int slot,int id){USES.remove(p);if(slot<0||slot>=28||!acceptsItem(p,o,id))return false;Use u=new Use(p,facility(Native950DgFloor.of(p)),o,slot,id);if(!u.held(p))return false;USES.put(p,u);return true;}
    static void use(Player p,WorldObject o,int slot,int id){Use u=USES.remove(p);if(u==null||u.slot!=slot||u.id!=id||u.context.object!=o||!u.arrived(p))return;
        if(branch(id)>=0)p.getActionManager().setAction(new Fuel(p,u.context.facility,o,slot,id));else p.getActionManager().setAction(new Offer(p,new Context(p,u.context.facility,o),slot,id));}
    static final class Fuel extends Action {
        final Context c;final int slot,id,tier;final Item held;boolean done,busy;
        Fuel(Player p,Facility r,WorldObject o,int s,int i){c=new Context(p,r,o);slot=s;id=i;held=s<0?null:p.getInventory().getItem(s);tier=s<0?r.fuel:branch(i);}
        boolean valid(Player p){return !done&&c.unchanged(p)&&owns(c.facility,c.object)&&c.facility.kind==RANGE&&c.facility.life==0&&tier>=0&&tier<10
            &&p.getSkills().getLevel(Skills.FIREMAKING)>=Math.max(1,tier*10)&&Native950RunecraftingBow.free(p)
            &&(slot<0?c.facility.fuel==tier&&tool(p,17678):
                c.facility.fuel<0&&p.getInventory().getItem(slot)==held&&held!=null&&held.getId()==id&&held.getAmount()==1&&Native950QuestExchange.ordinary(held));}
        public boolean start(Player p){if(!valid(p))return false;p.setNextAnimation(new Animation(slot<0?16700:537));setActionDelay(p,0);return true;}
        public boolean process(Player p){return p.getActionManager().getAction()==this&&valid(p);}
        public int processWithDelay(Player p){if(busy)return 0;if(!process(p))return -1;busy=true;try{
            Runnable commit=()->{Facility r=c.facility;done=true;r.fuel=tier;morph(r,IDS[RANGE][r.floor.theme]+(slot<0?11:1)+tier);
                if(slot<0){r.life=(300+tier*100)*3;p.getSkills().addXp(Skills.FIREMAKING,FIRE_XP[tier]);}};
            if(slot<0)Native950QuestExchange.exchange(p,new Item[0],new Item[0],()->c.facility.fuel,()->process(p),commit);
            else Native950QuestExchange.exchangeSlot(p,slot,id,new Item[0],()->c.facility.fuel,()->process(p),commit);
            return p.getActionManager().getAction()==this?-1:0;
        }finally{busy=false;}}
        public void stop(Player p){done=true;p.setNextAnimation(new Animation(-1));}
    }
    static void morph(Facility r,int id){WorldObject old=r.current();r.object=new WorldObject(id,old.getType(),old.getRotation(),old);World.spawnObject(r.object);}
    static void recharge(Player p,Facility r,WorldObject o,boolean quick){if(!local(p,r,quick)||!Native950Mining.inReach(p,o)||!original(o)||!(natural(r.floor,o)||owns(r,o)&&r.kind==ALTAR))return;
        int max=p.getSkills().getLevelForXp(Skills.PRAYER)*10,spent=r.prayerSpent.getOrDefault(p,0),capacity=max*(r.floor.size+1);
        int restored=Math.min(max-p.getPrayer().getPrayerpoints(),capacity-spent);if(restored<=0){p.sendMessage(spent>=capacity?"You have used all of the prayer points available from this dungeon's altars.":"You already have full prayer points.");return;}
        if(!Native950DgTasks.prepare(p))return;Context c=new Context(p,r,o);byte[] tasks=Native950DgTasks.bytes(p);int before=p.getPrayer().getPrayerpoints();
        if(!c.current(p,quick)||!Arrays.equals(tasks,Native950DgTasks.bytes(p)))return;
        r.prayerSpent.put(p,spent+restored);p.getPrayer().restorePrayer(restored);p.setNextAnimation(new Animation(quick?13711:645));
        if(owns(r,o)&&r.kind==ALTAR&&r.builder==p&&before<max&&p.getPrayer().getPrayerpoints()==max)Native950DgTasks.mark(p,588,2);
    }
    static final class Offer extends Action {
        final Context c;final int firstSlot,id;Item selected;boolean first=true,busy,done;
        Offer(Player p,Context c,int slot,int id){this.c=c;firstSlot=slot;this.id=id;selected=p.getInventory().getItem(slot);}
        boolean valid(Player p){return !done&&c.current(p,false)&&bone(id)>=0&&Native950RunecraftingBow.free(p)&&
            (!first||p.getInventory().getItem(firstSlot)==selected&&selected!=null&&selected.getId()==id&&selected.getAmount()==1&&Native950QuestExchange.ordinary(selected));}
        public boolean start(Player p){if(!valid(p))return false;setActionDelay(p,0);return true;}
        public boolean process(Player p){return p.getActionManager().getAction()==this&&valid(p);}
        public int processWithDelay(Player p){if(busy)return 0;if(!process(p))return -1;int slot=first?firstSlot:Native950QuestExchange.findOrdinary(p,id);if(slot<0)return -1;busy=true;try{
            if(!Native950QuestExchange.exchangeSlot(p,slot,id,new Item[0],()->0,()->process(p),()->{}))return p.getActionManager().getAction()==this?-1:0;
            first=false;p.getSkills().addXp(Skills.PRAYER,BONE_XP[bone(id)]);p.setNextAnimation(new Animation(645));return 2;
        }finally{busy=false;}}
        public void stop(Player p){done=true;p.setNextAnimation(new Animation(-1));}
    }
    static void tick(Native950DgFloor f){Facility r=FACILITIES.get(f);if(r==null)return;if(r.life>0&&--r.life==0&&owns(r,r.object)){morph(r,IDS[RANGE][f.theme]);r.fuel=-1;}}
    static void leave(Player p){USES.remove(p);close(p);}
    static void end(Native950DgFloor f){Facility r=FACILITIES.remove(f);if(r!=null)for(Player p:new ArrayList<>(r.prayerSpent.keySet()))USES.remove(p);USES.entrySet().removeIf(e->e.getValue().context.facility.floor==f);}
    static void send(Player p,Native950Packets.Packet packet){Native950InventionScreens.send(p,packet);}
}
