package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.TemporaryAttributes.Key;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;
import static com.rs.game.player.client.Native950QuestScript.*;

/** Transcript-based trainer and Robin fencing; these are NPC conversations, not reward-shop windows.
 * Tag204 is authoritative. The bag's typed state is only a persistent native-tooltip projection.
 * Exact retail fencing rolls are unpublished: the bounded range fallback below is explicitly approximate.
 */
public final class Native950SafecrackingGuild {
    static final int TRAINER=11295,ROBIN=11280,FIRST_BAG=42611;
    private static final int MARKER=0x40000000;
    private static final long BAG_UUID=0x5341464542414701L;
    private static final Object BUSY=new Object();
    // Observed full-bag ranges from the Safecracking activity page, revision37168582.
    static final int[][] REWARDS={{16850,29250,24750,55000,63,92},{34350,46400,51250,96750,128,171},
        {95350,112350,157500,225250,327,405},{182950,208900,294750,393250,676,757}};
    static IntUnaryOperator rolls=n->ThreadLocalRandom.current().nextInt(n);
    private static Object verified;
    private Native950SafecrackingGuild(){}

    static boolean bagId(int id){return id>=FIRST_BAG&&id<=FIRST_BAG+3;}
    static int projection(Item i){
        if(i==null||!bagId(i.getId())||i.getAmount()!=1||!Native950ItemState.supported(i))return -1;
        Map<Key,Object> a=i.getAttributes();Object u=a==null?null:a.get(Key.ITEM_UUID);
        int n=i.getCharges()^MARKER;
        return a!=null&&a.size()==1&&u instanceof UUID&&((UUID)u).getLeastSignificantBits()==BAG_UUID
            &&n>=0&&n<=Native950Safecracking.capacity(i.getId()-FIRST_BAG)?n:-1;
    }
    static boolean usableBag(Item i){return i!=null&&bagId(i.getId())&&i.getAmount()==1&&(Native950QuestExchange.ordinary(i)||projection(i)>=0);}
    static void stamp(Item i,int loot){
        if(!usableBag(i)||loot<0||loot>Native950Safecracking.capacity(i.getId()-FIRST_BAG))throw new IllegalArgumentException("Invalid loot-bag projection");
        if(projection(i)==loot)return;
        Object old=i.getAttributes()==null?null:i.getAttributes().get(Key.ITEM_UUID);
        UUID uuid=projection(i)>=0?(UUID)old:new UUID(ThreadLocalRandom.current().nextLong(),BAG_UUID);
        ConcurrentHashMap<Key,Object> attrs=new ConcurrentHashMap<>();attrs.put(Key.ITEM_UUID,uuid);
        i.setCharges(0);i.setCharges(MARKER|loot);i.setAttributes(attrs);
    }
    static Item bag(int tier,int loot){Item i=new Item(FIRST_BAG+tier,1);stamp(i,loot);return i;}
    static int[] variables(Item i){verify();int count=projection(i);return count<0?new int[0]:new int[]{1,count};}
    static Item held(Player p,int tier){for(Item i:p.getInventory().items.getItems())if(i!=null&&i.getId()==FIRST_BAG+tier&&usableBag(i))return i;return null;}
    static boolean ownsBag(Player p){for(int i=FIRST_BAG;i<=FIRST_BAG+3;i++)if(Native950QuestExchange.owns(p,i))return true;return false;}
    static void publish(Player p){
        Native950Safecracking.State s=Native950Safecracking.state(p);if(!s.valid)return;
        boolean changed=false;
        for(Item i:p.getInventory().items.getItems())if(i!=null&&i.getId()==FIRST_BAG+s.tier&&usableBag(i)&&projection(i)!=s.loot){stamp(i,s.loot);changed=true;}
        // A legacy ordinary bag may already be banked on first login. Migrate its display too;
        // native bank/withdraw publication then carries the same immutable item variables.
        if(p.getBank()!=null&&p.getBank().bankTabs!=null)for(Item[] tab:p.getBank().bankTabs)if(tab!=null)for(Item i:tab)
            if(i!=null&&i.getId()==FIRST_BAG+s.tier&&usableBag(i)&&projection(i)!=s.loot)stamp(i,s.loot);
        if(changed)p.getInventory().refresh();
        Native950ArchaeologyUi.varbit(p,40240,s.trained?1:0);Native950ArchaeologyUi.varbit(p,40241,s.points);
    }
    static boolean placed(NPC n){return n!=null&&n.isNative950()&&n.getPlane()==0
        &&(n.getId()==TRAINER&&n.withinDistance(new WorldTile(4772,5799,0),2)||n.getId()==ROBIN&&n.withinDistance(new WorldTile(4761,5776,0),2));}
    public static boolean handles(NPC n,int option){return placed(n)&&(n.getId()==TRAINER&&option==1||n.getId()==ROBIN&&(option==1||option==3));}
    static final class Anchor {
        final Player p;final NPC npc;final Object controller;final io.netty.channel.Channel channel;final WorldTile origin;
        Anchor(Player p,NPC n){this.p=p;npc=n;controller=p.getControlerManager().getControler();channel=p.getRealChannel();origin=new WorldTile(p);}
        boolean current(){return placed(npc)&&Native950QuestReach.nearNpc(p,npc,3)&&p.getControlerManager().getControler()==controller&&p.getRealChannel()==channel&&origin.matches(p);}
    }
    public static void interact(Player p,NPC n,int option){
        if(!handles(n,option)||!Native950QuestReach.nearNpc(p,n,3))return;verify();Anchor a=new Anchor(p,n);
        p.getDialogueManager().startDialogue(new Native950QuestScript(()->n.getId()==TRAINER?trainer(a):option==3?fenceSteps(a):robin(a),a::current));
    }
    static List<Step> unavailable(){return steps(box("Your saved safecracking progress is unavailable and has been preserved."),END);}
    static List<Step> trainer(Anchor a){
        Player p=a.p;Native950Safecracking.State s=Native950Safecracking.state(p);if(!s.valid)return unavailable();
        if(!s.trained)return steps(say(TRAINER,"I teach thieves how to open safes. Want to hear more?"),
            menu("Select an Option",labels("With pleasure.","Not interested, thank you."),steps(act(()->lesson(a))),steps(END)));
        if(!ownsBag(p))return steps(say(TRAINER,"Hey there. How can I help you?"),menu("Choose an option:",labels("About cracking safes...","I lost my loot bag.","Nothing."),
            questions(a),steps(act(()->grant(a,true)?steps(say(TRAINER,"Here you go. Try not to lose this one.")):steps(say(TRAINER,"Make room in your backpack so I can return your bag.")))),steps(END)));
        return steps(say(TRAINER,"Hey there. How can I help you?"),menu("Choose an option:",labels("About cracking safes...","Nothing."),questions(a),steps(END)));
    }
    static List<Step> lesson(Anchor a){
        if(!Native950Safecracking.guild(a.p))return steps(say(TRAINER,"Help the guild further before I teach you to open the intricate safes."),END);
        if(ownsBag(a.p))return steps(say(TRAINER,"You already own a loot bag. Bring it here before we continue."),END);
        if(!Native950Skilling.containers(a.p).canReceiveItems(new Item[]{new Item(FIRST_BAG,1),new Item(5560,1)}))return steps(say(TRAINER,"Make some space in your backpack, then we can discuss safecracking."),END);
        return steps(say(TRAINER,"Safes around Gielinor hold valuables you can carry away."),say(TRAINER,"Their noisy locks give the tumblers away."),
            say(TRAINER,"Listen for a click, then click the safe quickly to release that lock."),say(TRAINER,"A stethoscope helps you hear intricate locks and turn the dial faster."),
            say(TRAINER,"Different safes will test your skills to different degrees. Got that?"),me("I think I've cracked it."),
            act(()->grant(a,false)?steps(box("The trainer hands you a loot bag and a stethoscope."),me("What's the loot bag for?"),say(TRAINER,"It holds the valuables you automatically collect from safes."),act(()->questions(a))):steps(say(TRAINER,"I couldn't hand over your equipment. Make room and speak to me again."),END)));
    }
    static List<Step> questions(Anchor a){return steps(menu("What would you like to know?",labels("Are there any rewards?","What do I do with the items I steal?","Do you know where I can find the high-level safes?","That's all, thanks."),
        steps(say(TRAINER,"Take your loot bag to Robin at the entrance. Fencing earns Pilfer Points to spend at Dodgy Derek's shop."),act(()->questions(a))),
        steps(say(TRAINER,"Robin can fence any amount of loot in your bag for coins and Pilfer Points."),act(()->questions(a))),
        steps(say(TRAINER,advice(a.p)),act(()->questions(a))),steps(END)));}
    static String advice(Player p){int l=p.getSkills().getLevel(Skills.THIEVING);return "At your current ability, search "+(l<69?"Misthalin, including Lumbridge and Varrock.":l<76?"the Kharidian desert.":l<83?"Asgarnia, including Falador and Burthorpe.":l<90?"Kandarin, including Ardougne and Seers' Village.":"the furthest reaches of Gielinor for the most valuable safes.");}
    static boolean grant(Anchor a,boolean reclaim){
        Player p=a.p;Native950Safecracking.State s=Native950Safecracking.state(p);
        if(!a.current()||!s.valid||!Native950Safecracking.guild(p)||s.trained!=reclaim||ownsBag(p))return false;
        Native950FeatureState before=Native950FeatureState.stored(p);s.trained=true;s.loot=0;s.clearQuote();
        Native950FeatureState after;try{after=before.with(Native950Safecracking.TAG,s.encode());}catch(IllegalArgumentException full){return false;}
        Item[] out=reclaim?new Item[]{new Item(FIRST_BAG+s.tier,1)}:new Item[]{new Item(FIRST_BAG+s.tier,1),new Item(5560,1)};
        boolean ok=Native950QuestExchange.exchange(p,new Item[0],out,()->0,()->a.current()&&Native950Safecracking.guild(p)&&Native950FeatureState.stored(p)==before&&!ownsBag(p),()->after.commit(p));
        if(ok)publish(p);return ok;
    }
    static List<Step> robin(Anchor a){return steps(say(ROBIN,"Now, what can I do for you?"),menu("Select an Option",labels("Could you help me sell these items?","Bye for now."),steps(act(()->fenceSteps(a))),steps(END)));}
    static String refusal(Player p){Native950Safecracking.State s=Native950Safecracking.state(p);
        if(!s.valid)return "Your saved safecracking progress is unavailable and has been preserved.";
        if(!Native950Safecracking.guild(p))return "Help the guild further before I can fence your items.";
        if(!s.trained)return "Speak to the safe-cracking trainer before I can help fence your loot.";
        if(held(p,s.tier)==null)return "Bring your loot bag so I can see what we can fence.";
        if(s.loot==0)return "Your bag has nothing to fence. Return when you've collected some loot.";
        if(s.points>=60000)return "You can't receive any more pilfer points. Please go spend some at Dodgy Derek's Dirty Deals.";
        return null;
    }
    static List<Step> fenceSteps(Anchor a){String no=refusal(a.p);if(no!=null)return steps(say(ROBIN,no),END);
        return steps(act(()->fence(a)?steps(END):steps(say(ROBIN,"I couldn't complete that sale. Keep your bag and try again when there is room for the rewards."),END)));}
    static void quote(Native950Safecracking.State s){if(s.quoteLoot>0)return;int[] r=REWARDS[s.tier];int capacity=Native950Safecracking.capacity(s.tier);
        s.quoteLoot=s.loot;s.quoteTier=s.tier;s.quoteXp=(r[0]+rolls.applyAsInt(r[1]-r[0]+1))*s.loot/capacity;
        s.quoteCoins=(r[2]+rolls.applyAsInt(r[3]-r[2]+1))*s.loot/capacity;s.quotePoints=Math.max(1,(r[4]+rolls.applyAsInt(r[5]-r[4]+1))*s.loot/capacity);
    }
    static boolean fence(Anchor a){Player p=a.p;if(!a.current()||refusal(p)!=null||p.getTemporaryAttributtes().containsKey(BUSY))return false;
        p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);try{
            Native950Safecracking.State s=Native950Safecracking.state(p);quote(s);try{Native950Safecracking.save(p,s);}catch(IllegalArgumentException full){return false;}
            // Preserve the whole bag instead of discarding points when the remaining currency capacity is too small.
            if(s.points+s.quotePoints>60000)return false;
            Item held=held(p,s.tier);Native950ItemState identity=Native950ItemState.capture(held);
            final long pouch=p.getMoneyPouchValue();if(pouch<0||pouch>Native950MoneyPouch.LIMIT)return false;
            final long credit=Math.min(Native950MoneyPouch.room(p),s.quoteCoins);
            final int overflow=s.quoteCoins-(int)credit,xp=s.quoteXp,coins=s.quoteCoins,points=s.quotePoints;
            Native950FeatureState before=Native950FeatureState.stored(p);s.loot=0;s.points+=points;s.clearQuote();
            final Native950FeatureState after;try{after=before.with(Native950Safecracking.TAG,s.encode());}catch(IllegalArgumentException full){return false;}
            final int tier=s.tier;final Object dialogue=p.getDialogueManager().getDialogue();
            Native950Containers containers=Native950Skilling.containers(p);
            Native950Containers.EquipmentChange transaction=overflow==0?containers.prepareStateCheck():containers.prepareItemExchange(new int[0],new int[0],new int[0],new Item[]{new Item(995,overflow)});
            if(transaction.result.moved==0)return false;
            java.util.function.BooleanSupplier guard=()->a.current()&&Native950Safecracking.guild(p)&&Native950FeatureState.stored(p)==before&&p.getMoneyPouchValue()==pouch&&Native950Skilling.containers(p)==containers&&p.getDialogueManager().getDialogue()==dialogue&&held(p,tier)==held&&Native950ItemState.supported(held)&&Native950ItemState.capture(held).equals(identity);
            if(credit>0&&(!p.getControlerManager().processMoneyPouch()||!guard.getAsBoolean()))return false;
            if(overflow>0&&!p.getControlerManager().canAddInventoryItem(995,overflow))return false;
            if(!guard.getAsBoolean()||transaction.commit().moved==0)return false;
            after.commit(p);p.setMoneyPouchValue(pouch+credit);publish(p);Native950Thieving.addXp(p,xp);
            p.sendMessage("You have received "+xp+" xp, "+coins+" gold and "+points+" pilfer points. You now have "+s.points+" pilfer points.");return true;
        }finally{p.getTemporaryAttributtes().remove(BUSY);}
    }
    public static boolean handlesItem(int id,String option){return bagId(id)&&"Inspect".equalsIgnoreCase(option);}
    public static void inspect(Player p,int slot){Item item=p.getInventory().getItem(slot);Native950Safecracking.State s=Native950Safecracking.state(p);
        if(!s.valid||!s.trained||item==null||item.getId()!=FIRST_BAG+s.tier||!usableBag(item))return;publish(p);p.sendMessage("Your loot bag is "+(s.loot*100/Native950Safecracking.capacity(s.tier))+"% full.");}
    static int destroy(Player p,int slot,Item source,boolean all){
        if(!Native950QuestExchange.ready(p)||slot<0||slot>=28||p.getInventory().getItem(slot)!=source||!usableBag(source)||p.getTemporaryAttributtes().containsKey(BUSY))return 0;
        List<Integer> slots=new ArrayList<>();for(int i=0;i<28;i++){Item held=p.getInventory().getItem(i);if(i==slot||all&&held!=null&&held.getId()==source.getId()){if(!usableBag(held))return 0;slots.add(i);}}
        int[] selected=new int[slots.size()],ids=new int[slots.size()],amounts=new int[slots.size()];for(int i=0;i<slots.size();i++){selected[i]=slots.get(i);ids[i]=source.getId();amounts[i]=1;}
        Native950Containers c=Native950Skilling.containers(p);Native950Containers.EquipmentChange transaction=c.prepareItemExchange(selected,ids,amounts,new Item[0]);if(transaction.result.moved==0)return 0;
        Object controller=p.getControlerManager().getControler(),dialogue=p.getDialogueManager().getDialogue();io.netty.channel.Channel channel=p.getRealChannel();WorldTile origin=new WorldTile(p);
        p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);try{if(!p.getControlerManager().canDeleteInventoryItem(source.getId(),slots.size()))return 0;
            if(!Native950QuestExchange.ready(p)||p.getControlerManager().getControler()!=controller||p.getDialogueManager().getDialogue()!=dialogue||p.getRealChannel()!=channel||!origin.matches(p)||Native950Skilling.containers(p)!=c)return 0;
            return transaction.commit().moved==0?0:slots.size();
        }finally{p.getTemporaryAttributtes().remove(BUSY);}
    }
    public static synchronized void verify(){if(verified==Cache.STORE&&verified!=null)return;Native950QuestPinFile.verify("/native950/thieving-safe-guild-950.properties");
        for(int i=0;i<4;i++)if(!Integer.valueOf(Native950Safecracking.capacity(i)).equals(ItemDefinitions.getItemDefinitions(FIRST_BAG+i).clientScriptData.get(4535)))throw new IllegalStateException("Changed safe loot capacity");
        for(int i=0;i<3;i++){VarBitDefinitions d=VarBitDefinitions.getClientVarpBitDefinitions(40237+i);if(d.varDomain!=5||d.baseVar!=1||d.startBit!=i*10||d.endBit!=i*10+9)throw new IllegalStateException("Changed native loot slices");}verified=Cache.STORE;
    }
}
