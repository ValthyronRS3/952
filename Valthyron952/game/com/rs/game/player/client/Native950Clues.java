package com.rs.game.player.client;

import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.actions.Action;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.EntityStrategy;
import java.io.*;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BooleanSupplier;
import java.util.function.IntUnaryOperator;

/** Bounded current easy Treasure Trails: six published steps on existing map ground.
 * A single active trail and FIFO preselected casket rewards share the player's atomic feature state.
 * No legacy randomized reward arrays, hidden item metadata, sidecar files or fabricated quest state. */
public final class Native950Clues {
    public static final int FEATURE_TAG=14, SEALED=42006, CASKET=42001, BOX=19005;
    static final int MAX_CASKETS=128, NPC_STEP=0, SEARCH=1, DIG=2;
    static final class Step{
        final int item,kind,target,x,y,plane;final String text;
        Step(int item,int kind,int target,int x,int y,int plane,String text){this.item=item;this.kind=kind;this.target=target;this.x=x;this.y=y;this.plane=plane;this.text=text;}
        WorldTile tile(){return new WorldTile(x,y,plane);}
    }
    static final Step[] STEPS={
        new Step(2681,NPC_STEP,0,3223,3225,0,"Speak to Hans to solve the clue."),
        new Step(2698,NPC_STEP,284,2959,3439,0,"Speak to Doric, who lives north of Falador."),
        new Step(2683,NPC_STEP,541,3288,3190,0,"Talk to Zeke in Al Kharid."),
        new Step(2677,SEARCH,135601,3209,3218,1,"Search the chest in the Duke of Lumbridge's bedroom."),
        new Step(2679,SEARCH,46237,3247,3244,0,"Search the boxes in the goblin house near Lumbridge."),
        new Step(3510,DIG,-1,2459,3505,0,"Dig near some giant mushrooms, behind the Grand Tree.")
    };
    private static final Map<NPC,Boolean> DEATHS=new IdentityHashMap<>();
    private static final List<FloorItem> DROPS=new ArrayList<>();
    private Native950Clues(){}
    public static void verifyCacheBindings(){Native950ClueAssets.verify();}
    static final class State{
        int phase,index=-1,total,done,completed;final List<Item[]> caskets=new ArrayList<>();
        State copy(){State s=new State();s.phase=phase;s.index=index;s.total=total;s.done=done;s.completed=completed;s.caskets.addAll(caskets);return s;}
        int item(){return phase==0?-1:phase==2?BOX:STEPS[index].item;}
        void clear(){phase=total=done=0;index=-1;}
    }
    static State decode(byte[] bytes){
        State s=new State();if(bytes==null)return s;
        try(DataInputStream in=new DataInputStream(new ByteArrayInputStream(bytes))){
            if(in.readUnsignedByte()!=1)return null;s.phase=in.readUnsignedByte();s.index=in.readByte();s.total=in.readUnsignedByte();s.done=in.readUnsignedByte();s.completed=in.readInt();int count=in.readUnsignedShort();
            if(s.phase<0||s.phase>2||s.completed<0||count>MAX_CASKETS)return null;
            if(s.phase==0){if(s.index!=-1||s.total!=0||s.done!=0)return null;}
            else if(s.index<0||s.index>=STEPS.length||s.total<3||s.total>5||s.done>=s.total||s.phase==2&&s.done==0)return null;
            for(int c=0;c<count;c++){int n=in.readUnsignedByte();if(n<2||n>8)return null;Item[] items=new Item[n];for(int i=0;i<n;i++){items[i]=new Item(in.readInt(),in.readInt());if(!Native950ClueRewards.valid(items[i]))return null;}s.caskets.add(items);}
            return in.available()==0?s:null;
        }catch(IOException|RuntimeException invalid){return null;}
    }
    static byte[] encode(State s){
        if(s==null||s.phase<0||s.phase>2||s.index<-1||s.index>=STEPS.length||s.total<0||s.total>5||s.done<0||s.done>4||s.completed<0||s.caskets.size()>MAX_CASKETS)throw new IllegalArgumentException("Invalid easy trail");
        try{ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(bytes);out.writeByte(1);out.writeByte(s.phase);out.writeByte(s.index);out.writeByte(s.total);out.writeByte(s.done);out.writeInt(s.completed);out.writeShort(s.caskets.size());for(Item[] items:s.caskets){if(items==null||items.length>8)throw new IllegalArgumentException("Invalid clue casket");out.writeByte(items.length);for(Item i:items){if(!Native950ClueRewards.valid(i))throw new IllegalArgumentException("Invalid clue reward");out.writeInt(i.getId());out.writeInt(i.getAmount());}}byte[] result=bytes.toByteArray();if(decode(result)==null)throw new IllegalArgumentException("Noncanonical easy trail");return s.phase==0&&s.completed==0&&s.caskets.isEmpty()?null:result;}catch(IOException impossible){throw new IllegalStateException(impossible);}
    }
    public static void validateSaved(byte[] data)throws IOException{if(decode(data)==null)throw new IOException("Invalid native easy-clue economic state");}
    static State read(Player p){return decode(Native950FeatureState.stored(p).get(FEATURE_TAG));}
    static boolean ready(Player p){return Native950Production.Recipe.ready(p);}
    private static Native950Leprechaun.Tx transaction(Player p,BooleanSupplier context){
        Object controller=p.getControlerManager().getControler();
        return new Native950Leprechaun.Tx(p,()->controller==p.getControlerManager().getControler()&&context.getAsBoolean());
    }
    static long countOwned(Player p,int id){long n=0;for(Item i:p.getInventory().items.getItems())if(i!=null&&i.getId()==id)n+=i.getAmount();for(Item i:p.getBank().generateContainer())if(i!=null&&i.getId()==id)n+=i.getAmount();return n;}
    private static int source(Player p,State s){if(s==null||s.phase==0)return -1;int slot=-1;for(int i=0;i<28;i++){Item item=p.getInventory().getItem(i);if(item!=null&&item.getId()==s.item()){if(slot>=0||item.getAmount()!=1||!Native950Leprechaun.ordinary(item))return -1;slot=i;}}return slot;}
    private static boolean selected(Player p,int slot,int id){Item i=slot<0||slot>=28?null:p.getInventory().getItem(slot);return i!=null&&i.getId()==id&&Native950Leprechaun.ordinary(i);}
    private static int stepFor(int id){for(int i=0;i<STEPS.length;i++)if(STEPS[i].item==id)return i;return -1;}
    public static boolean handlesItem(Player p,int id,int option){return (id==SEALED||id==BOX||id==CASKET)&&option==1||stepFor(id)>=0&&(option==1||id==3510&&option==2)||id==952&&option==1&&activeDig(p);}
    private static boolean activeDig(Player p){State s=p==null?null:read(p);return s!=null&&s.phase==1&&STEPS[s.index].kind==DIG&&source(p,s)>=0;}
    public static void item(Player p,int slot,int id,int option){
        if(!handlesItem(p,id,option)||!ready(p)||!selected(p,slot,id))return;verifyCacheBindings();State s=read(p);if(s==null){p.sendMessage("Your saved easy trail is unavailable.");return;}
        if(id==SEALED){start(p,slot,ThreadLocalRandom.current()::nextInt);return;}
        if(id==CASKET){openCasket(p,slot);return;}
        if(id==952||id==3510&&option==2){dig(p);return;}
        if(s.phase==0||s.item()!=id||source(p,s)!=slot){
            // A step scroll with no trail (old void-shard loot gave 2677 without starting one) is
            // adopted here so Read works and a sealed scroll is no longer blocked forever.
            if(s.phase==0&&adopt(p,slot,id,ThreadLocalRandom.current()::nextInt))return;
            p.sendMessage("That clue does not belong to your active easy trail.");return;
        }
        if(id==BOX){State next=s.copy();next.phase=1;Native950Leprechaun.Tx tx=transaction(p,()->ready(p));if(tx.remove(slot,1)&&tx.add(STEPS[next.index].item,1)&&tx.commit(FEATURE_TAG,encode(next),true))p.sendMessage("Inside the scroll box you find another easy clue.");return;}
        p.getDialogueManager().startDialogue(new ItemDialogue(slot,id));
    }
    /**
     * Turns an orphaned catalogue step scroll into the active easy trail. The backpack item stays;
     * only the feature state is written. Other easy clues or a scroll box still have to be cleared
     * first, matching {@link #start}.
     */
    static boolean adopt(Player p,int slot,int id,IntUnaryOperator random){
        if(!ready(p)||!selected(p,slot,id))return false;int index=stepFor(id);if(index<0)return false;
        State old=read(p);if(old==null||old.phase!=0)return false;
        Item held=p.getInventory().getItem(slot);if(held==null||held.getAmount()!=1||!Native950Leprechaun.ordinary(held))return false;
        for(Step step:STEPS)if(step.item!=id&&countOwned(p,step.item)>0){p.sendMessage("Finish or destroy your existing easy clue first.");return false;}
        if(countOwned(p,BOX)>0){p.sendMessage("Open or destroy your existing easy scroll box first.");return false;}
        for(int i=0;i<28;i++)if(i!=slot){Item other=p.getInventory().getItem(i);if(other!=null&&other.getId()==id){p.sendMessage("Finish or destroy your existing easy clue first.");return false;}}
        State next=old.copy();next.phase=1;next.total=Native950LeagueRelics.clueTrailSteps(p,3,6,3+random.applyAsInt(3));next.index=index;next.done=0;
        try{Native950FeatureState.put(p,FEATURE_TAG,encode(next));}catch(IllegalArgumentException full){return false;}
        p.getDialogueManager().startDialogue(new ItemDialogue(slot,id));return true;
    }
    static boolean start(Player p,int slot,IntUnaryOperator random){
        if(!ready(p)||!selected(p,slot,SEALED))return false;State old=read(p);if(old==null)return false;
        if(old.phase!=0){p.sendMessage("You already have an active easy trail. Check your backpack and bank.");return false;}
        for(Step step:STEPS)if(countOwned(p,step.item)>0){p.sendMessage("Finish or destroy your existing easy clue first.");return false;}
        if(countOwned(p,BOX)>0){p.sendMessage("Open or destroy your existing easy scroll box first.");return false;}
        State next=old.copy();next.phase=1;next.total=Native950LeagueRelics.clueTrailSteps(p,3,6,3+random.applyAsInt(3));next.index=random.applyAsInt(STEPS.length);Native950Leprechaun.Tx tx=transaction(p,()->ready(p));
        if(!tx.remove(slot,1)||!tx.add(next.item(),1)||!tx.commit(FEATURE_TAG,encode(next),true))return false;p.sendMessage("You open the sealed scroll. Read the clue to begin your easy Treasure Trail.");return true;
    }
    static boolean complete(Player p,BooleanSupplier place,IntUnaryOperator random){
        if(!ready(p)||!place.getAsBoolean())return false;State old=read(p);int slot=source(p,old);if(old==null||old.phase!=1||slot<0)return false;
        State next=old.copy();next.done++;boolean last=next.done==next.total;int output;
        if(last){if(next.caskets.size()>=MAX_CASKETS&&!Native950LeagueRelics.clueConnoisseur(p)){p.sendMessage("Open some of your saved reward caskets before finishing another trail.");return false;}next.caskets.add(Native950ClueRewards.roll(p,random));if(Native950LeagueRelics.clueExtraCasket(p))next.caskets.add(Native950ClueRewards.roll(p,random));next.completed=Math.min(Integer.MAX_VALUE-1,next.completed)+1;next.clear();output=CASKET;}
        else{next.index=random.applyAsInt(STEPS.length-1);if(next.index>=old.index)next.index++;next.phase=STEPS[old.index].kind==DIG?2:1;output=next.item();}
        Native950Leprechaun.Tx tx=transaction(p,()->ready(p)&&place.getAsBoolean());
        if(!tx.remove(slot,1)||!tx.add(output,1)||!tx.commit(FEATURE_TAG,encode(next),true))return false;
        Native950LeaguesGlobal.clueStep(p);
        if(last)Native950LeaguesGlobal.easyClue(p);
        p.sendMessage(last?"Well done! You have completed an easy Treasure Trail. Open your reward casket to claim its treasure.":"You have completed a clue step and found "+(output==BOX?"a scroll box.":"another clue."));return true;
    }
    private static boolean target(NPC n,Step s){return n!=null&&n.isNative950()&&(n.getId()==s.target||s.target==284&&n.getId()==15946)&&n.getPlane()==s.plane&&n.withinDistance(s.tile(),s.target==0?18:6);}
    public static boolean handlesNpc(Player p,NPC n,int option){State s=p==null?null:read(p);return s!=null&&s.phase==1&&source(p,s)>=0&&STEPS[s.index].kind==NPC_STEP&&target(n,STEPS[s.index])&&option==1&&"Talk to".equals(n.getNative950MenuOption(option));}
    private static boolean npcReady(Player p,NPC n){return ready(p)&&handlesNpc(p,n,1)&&World.containsNPC(n)&&!n.hasFinished()&&!n.isDead()&&!n.isCantInteract()&&p.getPlane()==n.getPlane()&&p.withinDistance(n,3)&&Native950NpcReach.canInteract(p,n);} // r7 reach: across a counter too
    public static void interactNpc(Player p,NPC n,int option){if(!handlesNpc(p,n,option)||!npcReady(p,n))return;verifyCacheBindings();complete(p,()->npcReady(p,n),ThreadLocalRandom.current()::nextInt);}
    private static boolean objectTarget(WorldObject o,Step s,int option){return o!=null&&s.kind==SEARCH&&o.matches(s.tile())&&o.getType()==10&&(o.getId()==s.target||s.target==135601&&o.getId()==135602)&&("Search".equals(o.getDefinitions().options[option-1])||s.target==135601&&"Open".equals(o.getDefinitions().options[option-1]));}
    public static boolean acceptsObject(Player p,WorldObject o,int option){State s=p==null?null:read(p);return option>=1&&option<=5&&s!=null&&s.phase==1&&source(p,s)>=0&&objectTarget(o,STEPS[s.index],option);}
    public static boolean useObject(Player p,WorldObject o,int option){if(!acceptsObject(p,o,option))return false;verifyCacheBindings();complete(p,()->ready(p)&&acceptsObject(p,o,option)&&Native950Mining.current(o)&&Native950Mining.inReach(p,o),ThreadLocalRandom.current()::nextInt);return true;}
    private static boolean digPlace(Player p){State s=read(p);if(s==null||s.phase!=1||STEPS[s.index].kind!=DIG||!p.matches(STEPS[s.index].tile()))return false;WorldTile mushroom=new WorldTile(2459,3504,0);WorldObject o=World.getObjectWithSlot(mushroom,2);return o!=null&&o.getId()==1169&&World.isFloorFree(0,p.getX(),p.getY());}
    public static void dig(Player p){
        if(!ready(p)||!activeDig(p))return;if(!Native950Toolbelt.has(p,952)&&!p.getInventory().containsItem(952,1)){p.sendMessage("You need a spade in your backpack or tool belt.");return;}
        if(!digPlace(p)){p.sendMessage("You find nothing of interest here.");return;}
        p.getActionManager().setAction(new Action(){WorldTile origin;Native950FeatureState state;Object controller;boolean finished;
            @Override public boolean start(Player player){origin=new WorldTile(player);state=Native950FeatureState.stored(player);controller=player.getControlerManager().getControler();player.setNextAnimation(new Animation(830));setActionDelay(player,1);return true;}
            @Override public boolean process(Player player){return !finished&&ready(player)&&origin.matches(player)&&state==Native950FeatureState.stored(player)&&controller==player.getControlerManager().getControler()&&activeDig(player)&&digPlace(player)&&(Native950Toolbelt.has(player,952)||player.getInventory().containsItem(952,1));}
            @Override public int processWithDelay(Player player){if(!process(player))return -1;complete(player,()->process(player),ThreadLocalRandom.current()::nextInt);finished=true;return -1;}
            @Override public void stop(Player player){player.setNextAnimation(new Animation(-1));setActionDelay(player,1);}
        });
    }
    static boolean openCasket(Player p,int slot){
        if(!ready(p)||!selected(p,slot,CASKET))return false;State old=read(p);if(old==null||old.caskets.isEmpty()||countOwned(p,CASKET)>old.caskets.size()){p.sendMessage("No saved reward belongs to that casket.");return false;}
        if(p.getInventory().getFreeSlots()<10){p.sendMessage("Free at least ten backpack spaces before opening this reward casket.");return false;}
        final long ownedBiscuits=countOwned(p,19467),ownedCaskets=countOwned(p,CASKET);
        Native950Leprechaun.Tx tx=transaction(p,()->ready(p)&&p.getInventory().getFreeSlots()>=10&&countOwned(p,19467)==ownedBiscuits&&countOwned(p,CASKET)==ownedCaskets);if(!tx.remove(slot,1))return false;
        Item[] loot=old.caskets.get(0);List<Item> granted=new ArrayList<>();long biscuits=ownedBiscuits;
        for(Item i:loot){if(i.getId()==19467){int keep=(int)Math.min(i.getAmount(),Math.max(0,200-biscuits));if(keep>0)granted.add(new Item(19467,keep));if(keep<i.getAmount())granted.add(new Item(10476,i.getAmount()-keep));biscuits+=keep;}else granted.add(i);}
        for(Item i:granted)if(!tx.add(i.getId(),i.getAmount())){p.sendMessage("There is not enough room for all of this casket's rewards.");return false;}
        State next=old.copy();next.caskets.remove(0);if(!tx.commit(FEATURE_TAG,encode(next),true))return false;
        for(Item i:granted)Native950LeaguesGlobal.clueItem(p,i.getId());
        p.sendMessage("Your easy Treasure Trail rewards:");for(Item i:granted)p.sendMessage(i.getAmount()+" x "+Native950Production.name(i.getId()));return true;
    }
    /** r6 systemsui: clue items whose destruction changes the saved trail (sealed clue, scroll box, casket, every step). */
    public static boolean tracksDestroy(int id){return id==SEALED||id==BOX||id==CASKET||stepFor(id)>=0;}
    /** The confirmed Destroy of clue items. Retail answers Destroy with the shared confirm-destroy box (1183; wiki
     * Clue scroll (easy): "Are you sure you want to destroy this item? This item cannot be reclaimed."), so
     * Native950InventoryDestroy owns the prompt and the backpack transaction; the trail follows it: a readable trail is
     * required before anything is removed, and after the removal an active clue or box ends the trail and each
     * destroyed casket drops its FIFO reward, exactly what the old per-item destroy did. */
    static boolean destroyReadable(Player p){return read(p)!=null;}
    static boolean afterDestroyed(Player p,int id,int count){
        State old=read(p);if(old==null||count<1)return false;State next=old.copy();
        if(id==next.item())next.clear();if(id==CASKET)for(int i=0;i<count&&!next.caskets.isEmpty();i++)next.caskets.remove(0);
        try{Native950FeatureState.put(p,FEATURE_TAG,encode(next));}catch(IllegalArgumentException full){return false;}return true;
    }
    private static final class ItemDialogue extends Dialogue{
        final int slot,id;Item item;Native950FeatureState state;WorldTile origin;Object controller;boolean menu;
        ItemDialogue(int slot,int id){this.slot=slot;this.id=id;}
        @Override public void start(){item=player.getInventory().getItem(slot);state=Native950FeatureState.stored(player);origin=new WorldTile(player);controller=player.getControlerManager().getControler();State s=read(player);if(s==null||s.phase!=1){end();return;}sendDialogue(STEPS[s.index].text);}
        @Override public void run(int face,int component){if(!ready(player)||!origin.matches(player)||controller!=player.getControlerManager().getControler()||state!=Native950FeatureState.stored(player)||player.getInventory().getItem(slot)!=item||!selected(player,slot,id)){end();return;}
            if(!menu){if(face==1186&&component==8){menu=true;sendOptionsDialogue("Easy Treasure Trail","Read the clue again","Check progress","Close");}return;}
            if(face!=1188)return;if(component==8){menu=false;sendDialogue(STEPS[read(player).index].text);}else if(component==13){State s=read(player);player.sendMessage("Easy trail: "+s.done+" steps completed. Easy trails contain 3 to 5 steps. Completed trails: "+s.completed+".");end();}else if(component==18)end();
        }
        @Override public void finish(){}
    }
    /** Fills only genuinely missing current clue NPCs at source-backed clear anchors. */
    /** True when this exact (id, tile) is a clue-step NPC {@link #populateRegion} authors. */
    static boolean isAuthoredRow(int npcId,int x,int y,int plane){
        for(Step s:STEPS)if(s.kind==NPC_STEP&&s.target==npcId&&s.x==x&&s.y==y&&s.plane==plane)return true;
        return false;
    }
    public static int populateRegion(int region){int added=0;for(Step s:STEPS){if(s.kind!=NPC_STEP||s.tile().getRegionId()!=region)continue;verifyCacheBindings();boolean found=false;for(NPC n:World.getNPCs())if(n!=null&&!n.hasFinished()&&target(n,s)){found=true;break;}if(found)continue;if(!World.isFloorFree(s.plane,s.x,s.y))throw new IllegalStateException("Clue NPC anchor blocked "+s.target);if(Native950AuthoredSources.placeAuthored(NPC.createNative950Diagnostic(s.target,s.tile()),null,0,"clues"))added++;}return added;}
    public static void worldTick(){DEATHS.keySet().removeIf(n->n==null||n.hasFinished()||!World.containsNPC(n)||!n.isDead());DROPS.removeIf(f->!World.getRegion(f.getTile().getRegionId(),true).getGroundItemsSafe().contains(f));}
    /** r6 drops: every placed identity whose harvested wiki drop table (drops-950.tsv) lists "Sealed clue scroll (easy)"
     * as a tertiary drop, at that page's rate (e.g. Goblin (Lumbridge) and Man 1/128). */
    static boolean dropSource(int id){Native950DropTables.Row r=Native950DropTables.easyClue(id);return r!=null&&r.denominator>0&&r.denominator<=Integer.MAX_VALUE;}
    public static void onDeath(Player p,NPC n){onDeath(p,n,ThreadLocalRandom.current()::nextInt);}
    static FloorItem onDeath(Player p,NPC n,IntUnaryOperator random){
        if(p==null||!p.isNative950()||n==null||!n.isNative950()||!n.isDead()||!World.containsNPC(n)||!dropSource(n.getId())||!Native950DropTables.pinnedNpc(n.getId())||DEATHS.containsKey(n))return null;
        if(!Native950DropSocialSettings.receivesClue(p,SEALED))return null;
        Native950DropTables.Row rate=Native950DropTables.easyClue(n.getId());
        verifyCacheBindings();worldTick();DEATHS.put(n,Boolean.TRUE);long owned=countOwned(p,SEALED);for(FloorItem f:DROPS)if(p.getUsername().equals(f.getOwner()))owned+=f.getAmount();int cap=Native950LeagueRelics.clueSealedCap(p);if(owned>=cap||!Native950LeagueRelics.clueSealedDrop(p,random.applyAsInt((int)rate.denominator),rate.denominator,rate.numerator))return null;
        FloorItem floor=World.addGroundItem(new Item(SEALED),new WorldTile(n.getCoordFaceX(n.getSize()),n.getCoordFaceY(n.getSize()),n.getPlane()),p,true,Native950Loot.PRIVATE_SECONDS,2,Native950Loot.PUBLIC_SECONDS,false);if(floor!=null){floor.setPublicTransferAllowed(false);DROPS.add(floor);}return floor;
    }
}
