package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.dialogue.Dialogue;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.util.*;

/** Current shared compost mound (2022 onward), and independently saved flower-patch scarecrows. */
public final class Native950FarmingExtras {
    public static final int FEATURE_TAG=6,BIN=12229,DRAGON_MANURE=43965;
    static final long PERIOD=300000L,MAX_TIME=4102444800000L;
    static final int LIMIT=1000;
    static java.util.function.IntUnaryOperator perkRolls=bound->java.util.concurrent.ThreadLocalRandom.current().nextInt(bound);
    static final int[] OUTPUTS={6032,6034,43966},FLOWERS={7847,7848,7849,7850,134120,136763};
    private static final String[] NAMES={"Compost","Supercompost","Ultracompost"};
    private static final Properties PINS=new Properties();
    private static final Map<Integer,Input> INPUTS=new TreeMap<>();
    private static Object verifiedStore;
    static {
        try(InputStream in=Native950FarmingExtras.class.getResourceAsStream("/native950/farming-extras-950.properties")){
            if(in==null)throw new IllegalStateException("Missing farming extras identities");PINS.load(in);
        }catch(Exception e){throw new ExceptionInInitializerError(e);}
        for(String[] row:Native950FarmingConstructionAssets.rows("compost-inputs-950.tsv")){
            Input i=new Input(Integer.parseInt(row[0]),Integer.parseInt(row[1]),Integer.parseInt(row[2]));
            if(i.id<1||i.tier<0||i.tier>2||i.cost<1||i.cost>50||INPUTS.put(i.id,i)!=null)throw new IllegalStateException("Invalid compost input");
        }
        // r6 skillingfix: wiki Ultracompost, "A bucket of dragon manure or Infernus pyroclasts will fill the compost by
        // one unit". Pinned in skillingfix-950.properties (this class's own pin file is left untouched).
        if(INPUTS.put(DRAGON_MANURE,new Input(DRAGON_MANURE,2,1))!=null)throw new IllegalStateException("Duplicate dragon manure input");
    }
    private Native950FarmingExtras(){}
    static final class Input{final int id,tier,cost;Input(int id,int tier,int cost){this.id=id;this.tier=tier;this.cost=cost;}}
    public static synchronized void verifyCacheBindings(){
        if(verifiedStore==Cache.STORE)return;if(!Cache.isFlatReadOnly())throw new IllegalStateException("Selected cache required");
        try{
            for(String key:PINS.stringPropertyNames()){
                String[] p=key.split("\\.");int id=Integer.parseInt(p[1]),index=p[0].equals("object")?16:19;
                byte[] b=Cache.STORE.getIndexes()[index].getFile(id>>>8,id&255);if(b==null)throw new IllegalStateException("Missing "+key);
                StringBuilder h=new StringBuilder();for(byte v:MessageDigest.getInstance("SHA-256").digest(b))h.append(String.format("%02x",v&255));
                if(!PINS.getProperty(key).equals(h.toString()))throw new IllegalStateException("Changed "+key);
            }
            ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(BIN);
            if(d.transforms!=null||!"Compost bin".equals(d.name)||!"Take compost".equals(d.options[0])||!"Check contents".equals(d.options[1])||!"Add all weeds".equals(d.options[2]))throw new IllegalStateException("Changed modern compost bin");
            for(int id:FLOWERS){int[] children=ObjectDefinitions.getObjectDefinitions(id).transforms;for(int stage=33;stage<=36;stage++)if(children[stage]!=7951-stage)throw new IllegalStateException("Changed scarecrow stage");}
        }catch(Exception e){throw new IllegalStateException("Farming extras cache verification failed",e);}verifiedStore=Cache.STORE;
    }
    static final class State{
        final int[] pending=new int[3],ready=new int[3];long processedAt;boolean noAsk;final long[] scarecrows=new long[6];
        State copy(){State s=new State();System.arraycopy(pending,0,s.pending,0,3);System.arraycopy(ready,0,s.ready,0,3);System.arraycopy(scarecrows,0,s.scarecrows,0,6);s.processedAt=processedAt;s.noAsk=noAsk;return s;}
        boolean processing(){for(int n:pending)if(n>0)return true;return false;}
    }
    static State decode(byte[] data){
        State s=new State();if(data==null)return s;if((data.length!=69||data[0]!=1)&&(data.length!=70||data[0]!=2))return null;
        ByteBuffer b=ByteBuffer.wrap(data);b.get();for(int i=0;i<3;i++){s.pending[i]=b.getShort()&65535;if(s.pending[i]>LIMIT)return null;}
        for(int i=0;i<3;i++){s.ready[i]=b.getShort()&65535;if(s.ready[i]>LIMIT)return null;}
        s.processedAt=b.getLong();if(s.processedAt<0||s.processedAt>=MAX_TIME||s.processing()!=(s.processedAt>0))return null;
        for(int i=0;i<6;i++){s.scarecrows[i]=b.getLong();if(s.scarecrows[i]<0||s.scarecrows[i]>=MAX_TIME)return null;}int noAsk=b.hasRemaining()?b.get()&255:0;if(noAsk>1)return null;s.noAsk=noAsk==1;return s;
    }
    static byte[] encode(State s){
        for(int n:s.pending)if(n<0||n>LIMIT)throw new IllegalArgumentException("Invalid pending compost");for(int n:s.ready)if(n<0||n>LIMIT)throw new IllegalArgumentException("Invalid prepared compost");
        ByteBuffer b=ByteBuffer.allocate(70);b.put((byte)2);for(int n:s.pending)b.putShort((short)n);for(int n:s.ready)b.putShort((short)n);b.putLong(s.processedAt);
        boolean empty=!s.processing()&&!s.noAsk;for(int n:s.ready)empty&=n==0;for(long t:s.scarecrows){b.putLong(t);empty&=t==0;}
        b.put((byte)(s.noAsk?1:0));byte[] data=b.array();if(decode(data)==null)throw new IllegalArgumentException("Invalid farming extras state");return empty?null:data;
    }
    /** Each five-minute batch processes up to three items from the highest waiting tier.
     * A full output queue blocks processing until room exists; blocked time is not banked. */
    static State advance(State before,long now){return advance(before,now,0,null);}
    /** Bully for You: one chance per completed batch; half the processed inputs stay, rounded up. */
    static State advance(State before,long now,int bully,java.util.function.IntUnaryOperator rolls){
        State s=before.copy();if(!s.processing()){s.processedAt=0;return s;}if(now<s.processedAt)return s;
        for(int guard=0;guard<3000&&now-s.processedAt>=PERIOD;guard++){
            int tier=2;while(tier>0&&s.pending[tier]==0)tier--;
            int count=Math.min(3,Math.min(s.pending[tier],LIMIT-s.ready[tier]));
            if(count==0){s.processedAt=now;break;}
            int saved=bully>0&&rolls.applyAsInt(bully==2?3:5)==0?(count+1)/2:0;
            s.pending[tier]-=count-saved;s.ready[tier]+=count;s.processedAt+=PERIOD;
            if(!s.processing()){s.processedAt=0;break;}
        }return s;
    }
    static State read(Player p){return decode(Native950FeatureState.stored(p).get(FEATURE_TAG));}
    static State current(Player p){
        State old=read(p);if(old==null)return null;
        byte[] farm=Native950FeatureState.stored(p).get(Native950PofState.TAG);
        int bully=farm!=null&&!Native950PofState.validSaved(farm)?0:Native950PofPerks.tier(p,Native950PofPerks.Perk.BULLY);
        State s=advance(old,System.currentTimeMillis(),bully,perkRolls);byte[] bytes=encode(s);
        if(!Arrays.equals(bytes,encode(old)))try{Native950FeatureState.put(p,FEATURE_TAG,bytes);}catch(IllegalArgumentException full){return null;}return s;
    }
    public static boolean handles(WorldObject o,int option){return o!=null&&o.getId()==BIN&&o.getType()==10&&option>=1&&option<=3;}
    static boolean ready(Player p,WorldObject o){return Native950Production.Recipe.ready(p)&&p.getNextWorldTile()==null&&!p.hasWalkSteps()
        &&o!=null&&o.getId()==BIN&&o.getType()==10&&Native950Mining.current(o)&&Native950Mining.inReach(p,o)
        &&Native950Skilling.containers(p)!=null&&Native950Skilling.containers(p).ownsInventory(p);}
    static Input input(int item){
        if(item==DRAGON_MANURE){Native950SkillingfixPins.verifyCacheBindings();return Native950SkillingfixPins.pinned("item",item)?INPUTS.get(item):null;}
        if(!PINS.containsKey("item."+item))return null;ItemDefinitions d=Native950CacheItems.definition(item);if(d==null)return null;
        if(!d.noted)return INPUTS.get(item);ItemDefinitions base=Native950CacheItems.definition(d.certId);
        return base!=null&&!base.noted&&base.certId==item?INPUTS.get(d.certId):null;
    }
    public static boolean acceptsItem(WorldObject o,int id){return Native950FarmingSupplies.acceptsHay(o,id)||handles(o,1)&&(id==1925||input(id)!=null||Native950FarmingSupplies.potion(id));}
    public static void use(Player p,WorldObject o,int option){
        if(!handles(o,option)||!ready(p,o))return;verifyCacheBindings();State s=current(p);
        if(s==null){p.sendMessage("Your compost mound state is unavailable; no items were changed.");return;}
        if(option==2){Native950FarmingBinUi.contents(p,o,s);return;}
        if(option==3){boolean weeds=false;for(Item item:p.getInventory().items.getItems())if(item!=null&&item.getId()==6055&&Native950Leprechaun.ordinary(item)){weeds=true;break;}if(!weeds){Native950FarmingBinUi.warning(p,"You do not have any weeds to add to the compost bin.",false);return;}deposit(p,o,-1,6055,Integer.MAX_VALUE);return;}
        Native950FarmingBinUi.take(p,o);
    }
    public static void useItem(Player p,WorldObject o,int slot,int id){
        if(Native950FarmingSupplies.acceptsHay(o,id)){Native950FarmingSupplies.fillSack(p,o,slot,id);return;}
        if(!acceptsItem(o,id)||!ready(p,o)||slot<0||slot>=28)return;Item selected=p.getInventory().getItem(slot);
        if(selected==null||selected.getId()!=id||!Native950Leprechaun.ordinary(selected))return;verifyCacheBindings();
        if(Native950FarmingSupplies.potion(id)){convert(p,o,slot,id);return;}
        if(id==1925){Native950FarmingBinUi.take(p,o);return;}
        State state=current(p);if(state==null)return;if(state.noAsk)deposit(p,o,slot,id,Integer.MAX_VALUE);else Native950FarmingBinUi.deposit(p,o,slot,id);
    }
    /** A dose upgrades 15 units, taking unprocessed ordinary compost before already processed compost. */
    static boolean convert(Player p,WorldObject o,int slot,int id){
        if(!ready(p,o)||slot<0||slot>=28||!Native950FarmingSupplies.potion(id))return false;
        Native950FarmingSupplies.verifyCacheBindings();State old=current(p);if(old==null)return false;
        if(old.pending[0]+old.ready[0]<15){p.sendMessage("You need at least 15 units of ordinary compost in the mound.");return false;}
        if(old.ready[1]>LIMIT-15){p.sendMessage("Make room for 15 supercompost in the processed queue first.");return false;}
        final Object owner=p.getControlerManager().getControler();final io.netty.channel.Channel channel=p.getRealChannel();
        Native950Leprechaun.Tx tx=new Native950Leprechaun.Tx(p,()->ready(p,o)&&owner==p.getControlerManager().getControler()&&channel==p.getRealChannel());
        if(tx.before[slot]==null||tx.ids[slot]!=id||!tx.remove(slot,1)||!tx.add(Native950FarmingSupplies.nextDose(id),1))return false;
        State next=old.copy();int pending=Math.min(15,next.pending[0]);next.pending[0]-=pending;next.ready[0]-=15-pending;
        next.ready[1]+=15;if(!next.processing())next.processedAt=0;
        if(!tx.commit(FEATURE_TAG,encode(next),true))return false;
        p.sendMessage("One dose turns 15 units of ordinary compost into ready-to-use supercompost.");return true;
    }
    static boolean deposit(Player p,WorldObject o,int selectedSlot,int id,int requested){return deposit(p,o,selectedSlot,id,requested,false,()->true);}
    static boolean depositItems(Player p,WorldObject o,int selectedSlot,int id,int itemCount,boolean noAsk,java.util.function.BooleanSupplier live){Input in=input(id);return in!=null&&deposit(p,o,selectedSlot,id,itemCount/in.cost,noAsk,live);}
    private static boolean deposit(Player p,WorldObject o,int selectedSlot,int id,int requested,boolean noAsk,java.util.function.BooleanSupplier live){
        if(!ready(p,o)||requested<1||!live.getAsBoolean())return false;Input in=input(id);if(in==null)return false;State old=current(p);if(old==null)return false;
        Object controller=p.getControlerManager().getControler();io.netty.channel.Channel channel=p.getRealChannel();
        Native950Leprechaun.Tx tx=new Native950Leprechaun.Tx(p,()->ready(p,o)&&live.getAsBoolean()&&controller==p.getControlerManager().getControler()&&channel==p.getRealChannel());
        if(selectedSlot>=0&&(selectedSlot>=28||tx.before[selectedSlot]==null||tx.ids[selectedSlot]!=id||!Native950Leprechaun.ordinary(tx.before[selectedSlot])))return false;
        long available=0;for(Item item:tx.next)if(item!=null&&item.getId()==id&&Native950Leprechaun.ordinary(item))available+=item.getAmount();
        int units=(int)Math.min(Math.min((long)requested,LIMIT-old.pending[in.tier]),available/in.cost);
        if(units<=0){p.sendMessage(old.pending[in.tier]>=LIMIT?"Your compost bin is full, so you were unable to add any more items to it.":"You do not have enough of that material.");return false;}
        int needed=units*in.cost;for(int slot=0;slot<28&&needed>0;slot++){Item item=tx.next[slot];if(item==null||item.getId()!=id||!Native950Leprechaun.ordinary(item))continue;int n=Math.min(needed,item.getAmount());if(!tx.remove(slot,n))return false;needed-=n;}
        if(needed!=0)return false;State next=old.copy();next.noAsk|=noAsk;next.pending[in.tier]+=units;if(!old.processing())next.processedAt=System.currentTimeMillis();
        if(!tx.commit(FEATURE_TAG,encode(next),true))return false;
        p.getSkills().addXp(Skills.FARMING,1);p.sendMessage("You add material for "+units+" "+NAMES[in.tier].toLowerCase(Locale.ROOT)+" to the shared mound.");
        Native950LeaguesGlobal.composted(p);return true;
    }
    static boolean collect(Player p,WorldObject o,int tier,int requested){return collect(p,o,tier,requested,()->true);}
    static boolean collect(Player p,WorldObject o,int tier,int requested,java.util.function.BooleanSupplier live){
        if(!ready(p,o)||tier<0||tier>2||requested<1||!live.getAsBoolean())return false;State old=current(p);if(old==null)return false;
        Object controller=p.getControlerManager().getControler();io.netty.channel.Channel channel=p.getRealChannel();
        Native950Leprechaun.Tx tx=new Native950Leprechaun.Tx(p,()->ready(p,o)&&live.getAsBoolean()&&controller==p.getControlerManager().getControler()&&channel==p.getRealChannel());int available=0;
        boolean free=Native950FarmingGarden.unlocked(p,Native950FarmingGarden.BUCKETS);
        for(Item item:tx.next)if(free?item==null:item!=null&&item.getId()==1925&&Native950Leprechaun.ordinary(item))available+=free?1:item.getAmount();
        int count=Math.min(Math.min(requested,old.ready[tier]),available);
        if(count==0){if(old.ready[tier]>0&&free&&available==0){Native950FarmingBinUi.warning(p,"You do not have enough free space to take compost from a compost bin.",true);return false;}p.sendMessage(old.ready[tier]==0?"That compost is not ready yet.":free?"Make room in your backpack for the compost.":"Bring empty buckets to collect your compost.");return false;}
        int left=free?0:count;for(int slot=0;slot<28&&left>0;slot++){Item item=tx.next[slot];if(item==null||item.getId()!=1925||!Native950Leprechaun.ordinary(item))continue;int n=Math.min(left,item.getAmount());if(!tx.remove(slot,n))return false;left-=n;}
        if(left!=0||!tx.add(OUTPUTS[tier],count))return false;State next=old.copy();next.ready[tier]-=count;
        if(!tx.commit(FEATURE_TAG,encode(next),true))return false;p.sendMessage("You fill "+count+" bucket(s) with "+NAMES[tier].toLowerCase(Locale.ROOT)+".");return true;
    }
    static int flower(int id){for(int i=0;i<FLOWERS.length;i++)if(FLOWERS[i]==id)return i;return -1;}
    public static boolean occupied(Player p,int id){State s=read(p);int i=flower(id);return s!=null&&i>=0&&s.scarecrows[i]>0;}
    public static int scarecrowValue(Player p,int id){State s=read(p);int i=flower(id);if(s==null||i<0||s.scarecrows[i]==0)return -1;return 36-(int)Math.min(3,Math.max(0,System.currentTimeMillis()-s.scarecrows[i])/PERIOD);}
    static boolean scarecrow(Player p,WorldObject o,boolean place,boolean returnItem){
        if(!Native950Farming.inReach(p,o))return false;int row=flower(o.getId());State old=current(p);if(row<0||old==null||(old.scarecrows[row]>0)==place)return false;
        Native950Leprechaun.Tx tx=new Native950Leprechaun.Tx(p,()->Native950Farming.inReach(p,o));
        if(place){int slot=-1;for(int i=0;i<28;i++)if(tx.next[i]!=null&&tx.ids[i]==6059&&Native950Leprechaun.ordinary(tx.next[i])){slot=i;break;}if(slot<0||!tx.remove(slot,1))return false;}
        else if(returnItem&&!tx.add(6059,1)){p.sendMessage("Make room in your backpack to recover the scarecrow.");return false;}
        State next=old.copy();next.scarecrows[row]=place?System.currentTimeMillis():0;return tx.commit(FEATURE_TAG,encode(next),true);
    }
    static boolean rakeScarecrow(Player p,WorldObject o){
        if(!Native950Farming.inReach(p,o)||!Native950Farming.hasTool(p,5341))return false;int row=flower(o.getId());State old=current(p);int value=scarecrowValue(p,o.getId());
        if(row<0||old==null||value<33||value>=36)return false;
        Native950Leprechaun.Tx tx=new Native950Leprechaun.Tx(p,()->Native950Farming.inReach(p,o)&&Native950Farming.hasTool(p,5341));
        if(!tx.add(6055,1))return false;State next=old.copy();next.scarecrows[row]=System.currentTimeMillis()-(35-value)*PERIOD;
        if(!tx.commit(FEATURE_TAG,encode(next),true))return false;p.getSkills().addXp(Skills.FARMING,4);return true;
    }
}
