package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.EntityStrategy;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.*;

/** Shared durable leprechaun / tool-elf supplies and produce notes. Every changed item must be ordinary;
 * unrelated inventory objects (including their metadata) remain the same objects.
 * World placement is the wiki NPC overlays plus {@link Native950LeprechaunSpawns} for harvest gaps. */
public final class Native950Leprechaun {
    public static final int FEATURE_TAG=5;
    // [[Farming training#Tool leprechauns]]: one can, 255 bucket/compost/cure/planks,
    // 2000 super/ultracompost/patch bombs, five scarecrows. Automatic service credits/preferences are a separate bounded record.
    static final int[] ITEMS={5331,1925,6032,6034,43966,6036,6059,960,41087,5341,5343,952,5325,5329};
    static final int[] CAPS={1,255,255,2000,2000,255,5,255,2000,1,1,1,1,1};
    private static final Properties PINS=new Properties();
    private static Object verifiedStore;
    static {
        try(InputStream in=Native950Leprechaun.class.getResourceAsStream("/native950/farming-leprechaun-950.properties")) {
            if(in==null)throw new IllegalStateException("Missing leprechaun identities");PINS.load(in);
        } catch(Exception e){throw new ExceptionInInitializerError(e);}
    }
    private Native950Leprechaun(){}
    public static synchronized void verifyCacheBindings(){
        if(verifiedStore==Cache.STORE)return;
        if(!Cache.isFlatReadOnly())throw new IllegalStateException("Leprechauns require the selected cache");
        try {
            for(String key:PINS.stringPropertyNames()) {
                String[] p=key.split("\\.");int id=Integer.parseInt(p[1]),index=p[0].equals("npc")?18:19,shift=index==18?7:8;
                byte[] raw=Cache.STORE.getIndexes()[index].getFile(id>>>shift,id&((1<<shift)-1));
                if(raw==null)throw new IllegalStateException("Missing "+key);
                StringBuilder hash=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));
                if(!PINS.getProperty(key).equals(hash.toString()))throw new IllegalStateException("Cache drift: "+key);
                if(index==18) {
                    NPCDefinitions d=NPCDefinitions.decodeStrict947(id,raw,null);
                    if(d.transformTo!=null||!"Exchange".equals(d.menuOptions[0])||!"Note produce".equals(d.menuOptions[3]))throw new IllegalStateException("Changed leprechaun menu");
                }
            }
        }catch(Exception e){throw new IllegalStateException("Leprechaun cache verification failed",e);}
        verifiedStore=Cache.STORE;
    }
    public static boolean isLeprechaun(NPC n){return n!=null&&n.isNative950()&&PINS.containsKey("npc."+n.getId());}
    public static boolean handles(NPC n,int option){return isLeprechaun(n)&&((option==1&&"Exchange".equals(n.getNative950MenuOption(option)))||(option==4&&"Note produce".equals(n.getNative950MenuOption(option)))||"Compost".equals(n.getNative950MenuOption(option))||"Talk to".equals(n.getNative950MenuOption(option)));}
    static boolean ready(Player p,NPC n){
        return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&!p.isLocked()&&!p.closeInterfaceLocked
            &&p.getNextWorldTile()==null&&!p.isNative950ForceMovementActive()&&p.getNextForceMovement()==null&&!p.hasWalkSteps()
            &&isLeprechaun(n)&&!n.hasFinished()&&!n.isDead()&&!n.isCantInteract()&&World.containsNPC(n)&&p.getPlane()==n.getPlane()
            &&p.withinDistance(n,3)&&RouteFinder.findRoute(0,p.getX(),p.getY(),p.getPlane(),p.getSize(),new EntityStrategy(n),false)==0&&!RouteFinder.lastIsAlternative()
            &&Native950Skilling.containers(p)!=null&&Native950Skilling.containers(p).ownsInventory(p);
    }
    public static void interact(Player p,NPC n,int option){
        if(!handles(n,option)||!ready(p,n))return;verifyCacheBindings();
        if("Talk to".equals(n.getNative950MenuOption(option))){Native950FarmingComposting.talk(p,n);return;}
        if(option==1&&n.getId()==Native950LeprechaunPotions.NPC_ID){Native950LeprechaunPotions.choose(p,n,false);return;}
        if(option==4){note(p,n,-1,-1);return;}
        if("Compost".equals(n.getNative950MenuOption(option))){Native950FarmingComposting.open(p,n);return;}
        if(read(p)==null){p.sendMessage("Your stored farming supplies could not be read; no items were changed.");return;}
        Native950LeprechaunUi.open(p,n);
    }
    /** The native router validates the selected inventory slot and published NPC before entering. */
    public static void useItem(Player p,NPC n,int slot,int id){useItem(p,n,slot,id,()->true);}
    private static void useItem(Player p,NPC n,int slot,int id,java.util.function.BooleanSupplier live){
        if(!live.getAsBoolean()||!ready(p,n)||slot<0||slot>=28)return;verifyCacheBindings();
        Item item=p.getInventory().getItem(slot);if(item==null||item.getId()!=id||!ordinary(item))return;
        int family=family(id);
        if(family>=0)store(p,n,family,Integer.MAX_VALUE,slot,id,live);
        else if(PINS.containsKey("produce."+id))note(p,n,slot,id,live);
        else noteSpeech(p,n,"Nay, I've got no banknotes to exchange for that item.");
    }
    private static final Object USE_KEY=new Object();
    /** A clicked item/actor pair remains authoritative while the existing NPC route approaches it. */
    static final class UseClaim {
        final Player player;final NPC npc;final int index,slot,id,amount;final Item item;
        final WorldTile actorAt;final Object controller,channel;final Native950Containers containers;
        final java.util.function.BooleanSupplier visible;final long created=System.nanoTime();boolean done;
        UseClaim(Player p,NPC n,int slot,int id,java.util.function.BooleanSupplier visible){
            player=p;npc=n;index=n.getIndex();this.slot=slot;this.id=id;item=p.getInventory().getItem(slot);
            amount=item==null?0:item.getAmount();actorAt=new WorldTile(n);controller=p.getControlerManager().getControler();
            channel=p.getRealChannel();containers=Native950Skilling.containers(p);this.visible=visible;
        }
        void retire(){done=true;if(player.getTemporaryAttributtes().get(USE_KEY)==this)player.getTemporaryAttributtes().remove(USE_KEY);}
        boolean current(){return !done&&player.getTemporaryAttributtes().get(USE_KEY)==this&&System.nanoTime()-created<=60000000000L&&player.isActive()&&!player.hasFinished()&&!player.isDead()
            &&!player.isLocked()&&!player.closeInterfaceLocked&&player.getNextWorldTile()==null&&!player.isNative950ForceMovementActive()&&player.getNextForceMovement()==null
            &&containers!=null&&containers==Native950Skilling.containers(player)&&controller==player.getControlerManager().getControler()&&channel==player.getRealChannel()
            &&isLeprechaun(npc)&&World.getNPCs().get(index)==npc&&!npc.hasFinished()&&!npc.isDead()&&!npc.isCantInteract()&&actorAt.matches(npc)
            &&player.getPlane()==npc.getPlane()&&visible.getAsBoolean()&&player.getInventory().getItem(slot)==item&&ordinary(item)&&item.getId()==id&&item.getAmount()==amount;}
        void complete(java.util.function.BooleanSupplier owner){
            if(!owner.getAsBoolean()||!current()||!ready(player,npc))return;
            Object dialogue=player.getDialogueManager().getDialogue(),action=player.getActionManager().getAction();
            java.util.function.BooleanSupplier live=()->owner.getAsBoolean()&&current()&&ready(player,npc)
                &&dialogue==player.getDialogueManager().getDialogue()&&action==player.getActionManager().getAction();
            if(player.getControlerManager().processItemOnNPC(npc,item)&&live.getAsBoolean())useItem(player,npc,slot,id,live);
            retire();
        }
    }
    static UseClaim claim(Player p,NPC n,int slot,int id,java.util.function.BooleanSupplier visible){
        if(p==null||!p.isNative950()||!isLeprechaun(n)||slot<0||slot>=28)return null;
        UseClaim claim=new UseClaim(p,n,slot,id,visible);p.getTemporaryAttributtes().put(USE_KEY,claim);
        if(claim.current())return claim;claim.retire();return null;
    }
    static boolean ordinary(Item item){return item!=null&&item.getAmount()>0&&item.getCharges()==0&&item.getAttributes()==null&&item.getInventionData()==null;}
    private static boolean can(int id){return id==5331||id>=5333&&id<=5340||id==18682;}
    /** Only pinned reciprocal note links can cross the storage boundary. */
    static int unnoted(int id){
        if(!PINS.containsKey("item."+id))return -1;ItemDefinitions d=Native950CacheItems.definition(id);if(d==null)return -1;
        if(!d.noted)return id;ItemDefinitions base=Native950CacheItems.definition(d.certId);
        return base!=null&&!base.noted&&base.certId==id?d.certId:-1;
    }
    static int family(int id){int base=unnoted(id);if(can(base))return 0;if(base==7409)return 13;for(int i=1;i<ITEMS.length;i++)if(ITEMS[i]==base)return i;return -1;}
    static int noteId(int id){
        if(!PINS.containsKey("produce."+id))return -1;ItemDefinitions d=Native950CacheItems.definition(id);if(d==null||d.noted||d.certId<0||!PINS.containsKey("item."+d.certId))return -1;
        ItemDefinitions n=Native950CacheItems.definition(d.certId);return n!=null&&n.noted&&n.certId==id&&n.stackable==1?d.certId:-1;
    }
    static final class Stock {
        int can;final int[] counts=new int[13];
        Stock copy(){Stock s=new Stock();s.can=can;System.arraycopy(counts,0,s.counts,0,13);return s;}
        int count(int row){return row==0?(can==0?0:1):row==13?(counts[12]==0?0:1):counts[row-1];}
        int item(int row){return row==0?(can==0?5331:can):row==13&&counts[12]!=0?counts[12]:ITEMS[row];}
    }
    // The entire bounded value participates in the normal atomic character checkpoint.
    static Stock decode(byte[] bytes){
        Stock s=new Stock();if(bytes==null)return s;
        if(!((bytes.length==19&&bytes[0]==1)||(bytes.length==29&&bytes[0]==2)))return null;
        s.can=(bytes[1]&255)<<8|(bytes[2]&255);if(s.can!=0&&!can(s.can))return null;
        for(int i=0;i<(bytes.length-3)/2;i++){s.counts[i]=(bytes[3+i*2]&255)<<8|(bytes[4+i*2]&255);if(i==12){if(s.counts[i]!=0&&s.counts[i]!=5329&&s.counts[i]!=7409)return null;}else if(s.counts[i]>CAPS[i+1])return null;}
        return s;
    }
    static byte[] encode(Stock s){
        if(s.can!=0&&!can(s.can))throw new IllegalArgumentException("Invalid stored watering can");
        for(int i=0;i<13;i++)if(s.counts[i]<0||(i==12?s.counts[i]!=0&&s.counts[i]!=5329&&s.counts[i]!=7409:s.counts[i]>CAPS[i+1]))throw new IllegalArgumentException("Invalid stored farming supply");
        byte[] b=new byte[29];b[0]=2;b[1]=(byte)(s.can>>>8);b[2]=(byte)s.can;boolean empty=s.can==0;
        for(int i=0;i<13;i++){b[3+i*2]=(byte)(s.counts[i]>>>8);b[4+i*2]=(byte)s.counts[i];empty&=s.counts[i]==0;}
        if(decode(b)==null)throw new IllegalArgumentException("Invalid leprechaun stock");return empty?null:b;
    }
    static Stock read(Player p){return decode(Native950FeatureState.stored(p).get(FEATURE_TAG));}
    static int stored(Player p,int row){Stock s=read(p);return s==null?-1:s.count(row);}
    static boolean store(Player p,NPC n,int row,int requested,int selectedSlot,int expectedId){return store(p,n,row,requested,selectedSlot,expectedId,()->true);}
    static boolean store(Player p,NPC n,int row,int requested,int selectedSlot,int expectedId,java.util.function.BooleanSupplier live){
        if(!ready(p,n)||row<0||row>=ITEMS.length||requested<1)return false;Stock old=read(p);if(old==null)return false;
        Tx tx=new Tx(p,()->ready(p,n)&&live.getAsBoolean());Stock next=old.copy();int room=CAPS[row]-old.count(row),left=Math.min(room,requested),moved=0;
        if(selectedSlot>=0&&(selectedSlot>=28||tx.before[selectedSlot]==null||tx.ids[selectedSlot]!=expectedId||family(expectedId)!=row||!ordinary(tx.before[selectedSlot])))return false;
        for(int slot=0;slot<28&&left>0;slot++){
            Item item=tx.next[slot];if(item==null||family(item.getId())!=row||!ordinary(item))continue;
            int id=item.getId(),base=unnoted(id);
            // A shared can slot preserves the precise charged form supplied, including magic cans.
            if((row==0||row==13)&&selectedSlot>=0&&slot!=selectedSlot)continue;
            int count=Math.min(left,item.getAmount());if(!tx.remove(slot,count))return false;
            if(row==0)next.can=base;else if(row==13)next.counts[12]=base;else next.counts[row-1]+=count;left-=count;moved+=count;
        }
        if(moved==0){p.sendMessage(room==0?"There is no room for more of that supply.":"You have no ordinary supplies of that kind to store.");return false;}
        if(!tx.commit(next,true))return false;p.sendMessage("Stored "+moved+" farming suppl"+(moved==1?"y.":"ies."));return true;
    }
    static boolean withdraw(Player p,NPC n,int row,int requested){return withdraw(p,n,row,requested,false,()->true);}
    static int storageNote(int id){ItemDefinitions d=Native950CacheItems.definition(id);if(d==null||d.noted||!PINS.containsKey("item."+d.certId))return -1;ItemDefinitions note=Native950CacheItems.definition(d.certId);return note!=null&&note.noted&&note.certId==id&&note.stackable==1?d.certId:-1;}
    static boolean withdraw(Player p,NPC n,int row,int requested,boolean noted,java.util.function.BooleanSupplier live){
        if(!ready(p,n)||row<0||row>=ITEMS.length||requested<1)return false;Stock old=read(p);if(old==null)return false;
        int amount=Math.min(requested,old.count(row)),id=old.item(row);if(amount<1){p.sendMessage("None of that supply is stored.");return false;}
        if(noted){id=storageNote(id);if(id<0)return false;}
        Native950ItemCatalog.Entry type=Native950Skilling.itemType(p,id);if(type==null)return false;Tx tx=new Tx(p,()->ready(p,n)&&live.getAsBoolean());
        if(!type.stackable){int free=0;for(Item item:tx.next)if(item==null)free++;amount=Math.min(amount,free);}
        if(amount<1||!tx.add(id,amount)){p.sendMessage("Make room in your backpack for those supplies.");return false;}
        Stock next=old.copy();if(row==0)next.can=0;else if(row==13)next.counts[12]=0;else next.counts[row-1]-=amount;
        if(!tx.commit(next,true))return false;p.sendMessage("Withdrew "+amount+" farming suppl"+(amount==1?"y.":"ies."));return true;
    }
    static boolean note(Player p,NPC n,int selectedSlot,int expectedId){return note(p,n,selectedSlot,expectedId,()->true);}
    private static boolean note(Player p,NPC n,int selectedSlot,int expectedId,java.util.function.BooleanSupplier live){
        if(!live.getAsBoolean()||!ready(p,n))return false;
        final Object controller=p.getControlerManager().getControler(),channel=p.getRealChannel(),conversation=p.getDialogueManager().getDialogue();
        Tx tx=new Tx(p,()->live.getAsBoolean()&&ready(p,n)&&controller==p.getControlerManager().getControler()&&channel==p.getRealChannel()&&conversation==p.getDialogueManager().getDialogue());
        if(selectedSlot>=0&&(selectedSlot>=28||tx.before[selectedSlot]==null||tx.ids[selectedSlot]!=expectedId||!ordinary(tx.before[selectedSlot])||noteId(expectedId)<0))return false;
        Map<Integer,Integer> outputs=new TreeMap<>();int moved=0;boolean refusedCabbage=false;
        for(int slot=0;slot<28;slot++){
            Item item=tx.next[slot];if(item==null||!ordinary(item)||(selectedSlot>=0&&item.getId()!=expectedId))continue;
            int note=noteId(item.getId());if(note<0)continue;if(item.getId()==1965&&n.getId()==7557&&n.getPlane()==0&&n.getX()>=3040&&n.getX()<=3070&&n.getY()>=3295&&n.getY()<=3325){refusedCabbage=true;continue;}int amount=item.getAmount();
            long total=(long)outputs.getOrDefault(note,0)+amount;if(total>Integer.MAX_VALUE)return false;
            if(!tx.remove(slot,amount))return false;outputs.put(note,(int)total);moved+=amount;
        }
        if(moved==0){noteSpeech(p,n,refusedCabbage?"A cabbage? Don't ye go showing me yer cabbage; this whole farm stinks of the things! Take it away and get it exchanged somewhere else.":"There's nothing for me to exchange.");return false;}
        for(Map.Entry<Integer,Integer> out:outputs.entrySet())if(!tx.add(out.getKey(),out.getValue())){p.sendMessage("There is no room for those notes.");return false;}
        if(!tx.commit(null,false))return false;
        Native950LeaguesGlobal.noted(p);
        if(selectedSlot<0)noteSpeech(p,n,"Here's some banknotes for ye.");
        else {String body="<col=00FF00>The leprechaun exchanges your "+(moved==1?"item":"items")+" for: "+moved+" x "+(moved==1?"banknote":"banknotes")+".</col>";p.sendMessage(body);Native950GatheringPopups.backpack(p,selectedSlot,body,false);}
        return true;
    }
    private static void noteSpeech(Player p,NPC n,String text){
        if(!ready(p,n))return;
        p.getDialogueManager().startDialogue(new Dialogue(){
            final WorldTile at=new WorldTile(p);final Object controller=p.getControlerManager().getControler(),channel=p.getRealChannel();
            @Override public void start(){if(current())sendNPCDialogue(n.getId(),NORMAL,text);else end();}
            boolean current(){return player.getDialogueManager().getDialogue()==this&&ready(player,n)&&at.matches(player)&&controller==player.getControlerManager().getControler()&&channel==player.getRealChannel();}
            @Override public void run(int face,int component){if(!current()||face==1184&&component==15)end();}
            @Override public void finish(){ }
        });
    }
    /** Small two-phase inventory edit: callbacks run before identity revalidation and commit. */
    static final class Tx {
        final Player p;final java.util.function.BooleanSupplier context;final WorldTile origin;final Item[] before,next;final int[] ids=new int[28],amounts=new int[28];
        final Map<Integer,Integer> removed=new TreeMap<>(),added=new TreeMap<>();final Set<Integer> touched=new HashSet<>();
        final Native950FeatureState state;
        Tx(Player p,NPC npc){this(p,()->ready(p,npc));}
        Tx(Player p,java.util.function.BooleanSupplier context){this.p=p;this.context=context;origin=new WorldTile(p);before=p.getInventory().items.getItems().clone();next=before.clone();state=Native950FeatureState.stored(p);
            for(int i=0;i<28;i++){ids[i]=before[i]==null?-1:before[i].getId();amounts[i]=before[i]==null?0:before[i].getAmount();}}
        boolean remove(int slot,int n){Item source=next[slot];if(!ordinary(source)||n<1||n>source.getAmount())return false;
            Native950ItemCatalog.Entry type=Native950Skilling.itemType(p,source.getId());if(type==null||!type.stackable&&source.getAmount()!=1)return false;
            long total=(long)removed.getOrDefault(source.getId(),0)+n;if(total>Integer.MAX_VALUE)return false;removed.put(source.getId(),(int)total);
            touched.add(slot);next[slot]=n==source.getAmount()?null:new Item(source.getId(),source.getAmount()-n);return true;}
        boolean add(int id,int n){Native950ItemCatalog.Entry type=Native950Skilling.itemType(p,id);if(type==null||n<1)return false;
            long sum=(long)added.getOrDefault(id,0)+n;if(sum>Integer.MAX_VALUE)return false;
            if(type.stackable){int target=-1;for(int i=0;i<28;i++)if(next[i]!=null&&next[i].getId()==id){if(!ordinary(next[i]))return false;target=i;break;}
                if(target<0)for(int i=0;i<28;i++)if(next[i]==null){target=i;break;}
                if(target<0)return false;long total=(long)(next[target]==null?0:next[target].getAmount())+n;if(total>Integer.MAX_VALUE)return false;
                next[target]=new Item(id,(int)total);touched.add(target);
            }else{int remaining=n;for(int i=0;i<28&&remaining>0;i++)if(next[i]==null){next[i]=new Item(id);touched.add(i);remaining--;}if(remaining!=0)return false;}
            added.put(id,(int)sum);return true;}
        boolean commit(Stock stock,boolean save){
            return commit(FEATURE_TAG,save?encode(stock):null,save);
        }
        boolean commit(int tag,byte[] encoded,boolean save){
            try{if(save)state.with(tag,encoded);}catch(IllegalArgumentException full){return false;}
            for(Map.Entry<Integer,Integer> e:removed.entrySet())if(!p.getControlerManager().canDeleteInventoryItem(e.getKey(),e.getValue()))return false;
            for(Map.Entry<Integer,Integer> e:added.entrySet())if(!p.getControlerManager().canAddInventoryItem(e.getKey(),e.getValue()))return false;
            if(Native950FeatureState.stored(p)!=state||!context.getAsBoolean()||!origin.matches(p))return false;
            for(int i=0;i<28;i++){Item live=p.getInventory().getItem(i);if(live!=before[i]||(live!=null&&(live.getId()!=ids[i]||live.getAmount()!=amounts[i])))return false;
                if(touched.contains(i)&&live!=null&&!ordinary(live))return false;}
            for(int slot:touched)p.getInventory().items.set(slot,next[slot]);
            if(save)Native950FeatureState.put(p,tag,encoded);
            p.getInventory().refresh();return true;
        }
    }
}
