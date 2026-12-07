package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.Animation;
import com.rs.game.Graphics;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.actions.Action;
import com.rs.game.player.content.Magic;
import com.rs.game.player.dialogue.Dialogue;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Properties;
import java.util.function.LongSupplier;

/** RS3 modified skilling headpieces: exact addon exchanges and three daily item teleports per skill. */
public final class Native950ProductionHeadwear {
    public static final int TAG = 195;
    /** base, addon, modified, Wiki teleport-map x/y. Ordering is part of the saved state. */
    static final int[][] ROWS = {{25180,34920,34924,3143,3442},{25185,32277,32281,2933,3290},
            {25190,34919,34923,2790,3463},{25195,32276,32280,3034,3339},{31347,34922,34926,3598,3523},{29865,32275,32279,3135,3231}};
    static final String[] DESTINATIONS = {"the Cooking Guild","the Crafting Guild","the Catherby herb patch","the Artisans' Workshop","the Morytania allotment patch","the divination camp"};
    static LongSupplier clock = System::currentTimeMillis;
    private static Object verified;
    private Native950ProductionHeadwear() { }
    static int day() { return (int)Math.floorDiv(clock.getAsLong(),86400000L); }
    static final class State {
        boolean valid = true; int day; final int[] used = new int[7];
        State(int day) { this.day=day; }
        byte[] encode() { ByteBuffer b=ByteBuffer.allocate(12).put((byte)4).putInt(day);for(int n:used)b.put((byte)n);return b.array(); }
    }
    static State state(Player p) {
        State s=new State(day());byte[] bytes=Native950FeatureState.stored(p).get(TAG);
        if(bytes==null)return s;
        if(bytes.length<9||bytes.length>12||bytes[0]!=bytes.length-8){s.valid=false;return s;}
        ByteBuffer b=ByteBuffer.wrap(bytes);b.get();int saved=b.getInt();
        if(saved<0||saved>day()){s.valid=false;return s;}
        for(int i=0;i<bytes.length-5;i++){int n=b.get()&255;if(n>3)s.valid=false;s.used[i]=saved==s.day?n:0;}
        return s;
    }
    static int row(int id,int column) { for(int i=0;i<ROWS.length;i++)if(ROWS[i][column]==id)return i;return -1; }
    static boolean divinationHead(int id) { return id==35963||id==35968||id==35973||id==35978; }
    static int teleportRow(int id) { return divinationHead(id)?5:row(id,2); }
    static boolean unlimited(Anchor a) { return a.worn&&divinationHead(a.id)&&Native950DivinationBoosts.outfitSet(a.p)>0; }
    static boolean allowed(Anchor a) { return !divinationHead(a.id)||a.worn&&(unlimited(a)||Native950SkillingOutfitHistory.modifiedDivinerOwned(a.p)); }
    public static boolean handles(int id,String option) {
        return id==35978&&"Colony teleport".equalsIgnoreCase(option)||teleportRow(id)>=0&&("Teleport".equalsIgnoreCase(option)||id==35978&&"Chronicle teleport".equalsIgnoreCase(option))
                ||row(id,1)>=0&&option!=null&&option.startsWith("Add to ");
    }
    public static boolean pair(int a,int b) {
        for(int[] r:ROWS)if(a==r[0]&&b==r[1]||b==r[0]&&a==r[1])return true;return false;
    }
    static final class Anchor {
        final Player p;final int slot,id;final boolean worn;final Item item;final Native950ItemState itemState;
        final Object controller;final io.netty.channel.Channel channel;final WorldTile origin;
        Anchor(Player p,int slot,boolean worn){
            this.p=p;this.slot=slot;this.worn=worn;
            item=slot<0||slot>=(worn?15:28)?null:worn?p.getEquipment().getItem(slot):p.getInventory().getItem(slot);
            id=item==null?-1:item.getId();itemState=Native950ItemState.capture(item);
            controller=p.getControlerManager().getControler();channel=p.getRealChannel();origin=new WorldTile(p);
        }
        boolean current(){
            return item!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&channel!=null&&channel.isActive()
                    &&channel==p.getRealChannel()&&controller==p.getControlerManager().getControler()
                    &&origin.matches(p)&&item==(worn?p.getEquipment().getItem(slot):p.getInventory().getItem(slot))
                    &&item.getId()==id&&item.getAmount()==1&&itemState.equals(Native950ItemState.capture(item));
        }
    }
    public static void item(Player p,int slot,int id,String option,boolean worn) {
        if(!handles(id,option))return;if(id==35978&&"Colony teleport".equalsIgnoreCase(option)){Native950DivinationOutfitTeleports.open(p,slot,worn);return;}verify();Anchor a=new Anchor(p,slot,worn);if(!a.current()||a.id!=id)return;
        int index=teleportRow(id);
        if(index<0){
            if(worn)return;int r=row(id,1),base=-1;
            for(int s=0;s<28;s++){Item item=p.getInventory().getItem(s);if(item!=null&&item.getId()==ROWS[r][0]){base=s;break;}}
            if(base<0){p.sendMessage("Carry the matching headwear in your backpack to attach this add-on.");return;}
            combine(p,base,ROWS[r][0],slot,id);return;
        }
        if(!allowed(a)){p.sendMessage("Wear a complete Divination outfit or own modified diviner's headwear to use this teleport.");return;}
        final boolean unlimited=unlimited(a);State s=state(p);if(!unlimited&&!s.valid){p.sendMessage("Your saved daily teleport allowance is unavailable.");return;}
        int remaining=unlimited?3:3-s.used[index];if(remaining==0){p.sendMessage("This headwear has no teleports left today. It will recharge tomorrow.");return;}
        final int r=index;
        p.getDialogueManager().startDialogue(new Dialogue(){
            public void start(){sendOptionsDialogue("Teleport to "+destinationLabel(player,r)+"?",unlimited?"Yes, teleport.":"Yes, teleport. ("+remaining+" remaining)","No thanks.");}
            public void run(int face,int button){if(face!=1188)return;end();if(button==OPTION_1)startTrip(a,r);}
            public void finish(){ }
        });
    }
    public static boolean combine(Player p,int aSlot,int aId,int bSlot,int bId) {
        if(!pair(aId,bId)||aSlot==bSlot||!Native950Production.Recipe.ready(p))return false;verify();
        Anchor a=new Anchor(p,aSlot,false),b=new Anchor(p,bSlot,false);
        if(!a.current()||!b.current()||a.id!=aId||b.id!=bId)return false;
        Anchor base=row(aId,0)>=0?a:b,addon=base==a?b:a;int r=row(base.id,0);
        if(!addon.itemState.isEmpty())return false;
        Item output=base.itemState.materialize(ROWS[r][2],1);
        Native950Containers c=Native950Skilling.containers(p);if(c==null)return false;
        Native950Containers.EquipmentChange change=c.prepareItemExchange(new int[]{aSlot,bSlot},new int[]{aId,bId},new int[]{1,1},new Item[]{output});
        if(change.result.moved==0)return false;
        if(!p.getControlerManager().canDeleteInventoryItem(aId,1)||!p.getControlerManager().canDeleteInventoryItem(bId,1)
                ||!p.getControlerManager().canAddInventoryItem(output.getId(),1))return false;
        if(!a.current()||!b.current()||!Native950Production.Recipe.ready(p)||change.commit().moved==0)return false;
        p.getInventory().refresh();p.sendMessage("You attach the add-on to your headwear.");return true;
    }
    static boolean morytania(Player p){return Native950QuestRegistry.status(p,84)==2;}
    /** Exact Morytania map tile; Taverley fallback uses the Wiki-mapped Farming tutor pending an exact retail arrival capture. */
    static WorldTile destination(Player p,int r){return r==4&&!morytania(p)?new WorldTile(2889,3468,0):r==5&&Native950QuestRegistry.status(p,197)==2?new WorldTile(1923,5987,0):new WorldTile(ROWS[r][3],ROWS[r][4],0);}
    /** Elder full-set Chronicle teleport was moved closer to each hand-in NPC on 21 October 2019. */
    static WorldTile destination(Anchor a,int r){
        if(r==5&&a.id==35978&&Native950DivinationBoosts.outfitSet(a.p)==2)
            return Native950QuestRegistry.status(a.p,197)==2?new WorldTile(1935,5987,0):new WorldTile(3134,3234,0);
        return destination(a.p,r);
    }
    static String destinationLabel(Player p,int r){return r==4&&!morytania(p)?"the Taverley Farming patch":r==5&&Native950QuestRegistry.status(p,197)==2?"Guthix's Shrine":DESTINATIONS[r];}
    static boolean startTrip(Anchor a,int r) {
        Player p=a.p;String refusal=Native950MagicTeleports.refusal(p);
        if(refusal!=null){p.sendMessage(refusal);return false;}
        State s=state(p);if(!a.current()||!allowed(a)||!unlimited(a)&&(!s.valid||s.used[r]>=3))return false;
        WorldTile to=destination(a,r);World.getRegion(to.getRegionId(),true);
        if(!World.isFloorFree(to.getPlane(),to.getX(),to.getY(),1)){p.sendMessage("The arrival point is blocked.");return false;}
        p.resetWalkSteps();p.setRouteEvent(null);return p.getActionManager().setAction(new Trip(a,r,to));
    }
    static final class Trip extends Action {
        final Anchor a;final int row;final WorldTile to;final byte[] before;final int day;final boolean unlimited;
        int stage;long lock;
        Trip(Anchor a,int row,WorldTile to){this.a=a;this.row=row;this.to=to;before=Native950FeatureState.stored(a.p).get(TAG);day=day();unlimited=unlimited(a);}
        boolean unchanged(){State s=state(a.p);return a.current()&&allowed(a)&&unlimited==unlimited(a)&&(unlimited||day==day()&&s.valid&&s.used[row]<3)
                &&destination(a,row).matches(to)&&Arrays.equals(before,Native950FeatureState.stored(a.p).get(TAG));}
        public boolean start(Player p){
            if(!unchanged()||Native950MagicTeleports.refusal(p)!=null||!p.getControlerManager().processItemTeleport(to)||!unchanged())return false;
            if(p.getNative950Combat()!=null)p.getNative950Combat().stop(p);
            p.setNextAnimation(new Animation(Native950MagicTeleports.RISE_ANIMATION));p.setNextGraphics(new Graphics(Native950MagicTeleports.RISE_GRAPHIC));
            p.lock(Native950MagicTeleports.DEPARTURE_TICKS+2);lock=p.getLockDelay();setActionDelay(p,0);return true;
        }
        public boolean process(Player p){return p.isActive()&&!p.hasFinished()&&!p.isDead();}
        public int processWithDelay(Player p){
            if(stage++==0)return Native950MagicTeleports.DEPARTURE_TICKS-1;
            if(stage==2){
                if(!unchanged()||p.getLockDelay()!=lock||p.getNextWorldTile()!=null||p.hasWalkSteps()
                        ||!World.isFloorFree(0,to.getX(),to.getY(),1)||!p.getControlerManager().processItemTeleport(to)||!unchanged())return -1;
                State s=state(p);if(!unlimited){s.used[row]++;byte[] after=s.encode();Native950FeatureState.stored(p).with(TAG,after);
                Native950FeatureState.put(p,TAG,after);}p.setNextWorldTile(new WorldTile(to));
                p.getControlerManager().magicTeleported(Magic.ITEM_TELEPORT);
                p.setNextAnimation(new Animation(Native950MagicTeleports.LAND_ANIMATION));p.setNextGraphics(new Graphics(Native950MagicTeleports.LAND_GRAPHIC));
                int left=3-s.used[row];if(!unlimited)p.sendMessage("You have "+left+" teleport"+(left==1?"":"s")+" left to use today.");return 1;
            }
            unlock(p);return -1;
        }
        public void stop(Player p){p.setNextAnimation(new Animation(-1));Native950PlayerEffects.queueClear(p);unlock(p);}
        private void unlock(Player p){if(lock!=0&&p.getLockDelay()==lock)p.unlock();lock=0;}
    }
    public static synchronized void verify(){
        if(verified==Cache.STORE&&verified!=null)return;
        Properties pins=new Properties();
        try(InputStream in=Native950ProductionHeadwear.class.getResourceAsStream("/native950/production-headwear-950.properties")){
            if(in==null)throw new IllegalStateException("Missing production headwear pins");pins.load(in);
            for(String key:pins.stringPropertyNames())if(key.startsWith("item.")){
                int id=Integer.parseInt(key.substring(5));byte[] raw=Cache.STORE.getIndexes()[19].getFile(id>>>8,id&255);StringBuilder hash=new StringBuilder();
                for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));
                if(!hash.toString().equals(pins.getProperty(key)))throw new IllegalStateException("Changed950 headwear "+id);
            }
            for(int[] row:ROWS)for(int column=0;column<3;column++){
                int id=row[column];if(!pins.containsKey("item."+id))throw new IllegalStateException("Missing headwear pin "+id);
                if(column==2){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);if(!"Teleport".equals(d.inventoryOptions[3])||!"Teleport".equals(d.getEquipmentOptions()[4]))throw new IllegalStateException("Changed headwear menus "+id);}
            }
            for(int id:new int[]{35963,35968,35973,35978}){
                if(!pins.containsKey("item."+id))throw new IllegalStateException("Missing Divination head pin "+id);
                String[] options=ItemDefinitions.getItemDefinitions(id).getEquipmentOptions();
                if(!(id==35978?"Chronicle teleport".equals(options[3]):"Teleport".equals(options[1])))throw new IllegalStateException("Changed Divination teleport "+id);
            }
        }catch(Exception e){throw new IllegalStateException("Cannot verify production headwear",e);}
        verified=Cache.STORE;
    }
}