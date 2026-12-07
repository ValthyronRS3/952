package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.*;

/**
 * Manual decanting: the dose arithmetic of revision 950 potions, flasks and crystal flasks.
 *
 * <p>Retail rules (RuneScape Wiki "Decanting" and "Potion flask"): using a partly used potion on another of
 * the same kind moves doses into the target until it is full (four in a vial, six in a flask); an emptied
 * vial becomes a {@code Vial}, an emptied flask or crystal flask shatters. Using a potion on an empty vial
 * splits it (4 -&gt; 2+2, 3 -&gt; 2+1, 2 -&gt; 1+1); using the empty vial on the potion instead is refused with
 * the retail message. An empty {@code Potion flask} is filled from vials of one potion, and vials can never
 * be poured into a flask that already holds a dose.</p>
 *
 * <p>The chains come from {@code resources/native950/herblore-doses-950.tsv}, derived from the cache by
 * {@link Native950HerbloreAssetDump}; every id is SHA-256 pinned in the Herblore pin file. No experience is
 * awarded and no action is scheduled: decanting is a single atomic inventory exchange, like retail.</p>
 */
public final class Native950HerbloreDoses {
    private Native950HerbloreDoses(){}
    private static final Object BUSY=new Object();

    public static final int VIAL=229,JUJU_VIAL=19996,POTION_FLASK=23191;
    /** The retail refusal for every combination the dose rules do not allow. */
    public static final String REFUSAL="You can not combine those two items.";

    /** One container's dose ladder: {@code ids[n-1]} holds n doses. */
    public static final class Chain {
        public final String family,container;
        public final int cap,empty;
        public final int[] ids;
        Chain(String family,String container,int cap,int empty,int[] ids){
            this.family=family;this.container=container;this.cap=cap;this.empty=empty;this.ids=ids;
        }
        public boolean vial(){return "vial".equals(container)||"juju".equals(container);}
        /** The id holding {@code doses}, or 0 when the cache has no such item. */
        public int at(int doses){return doses<1||doses>ids.length?0:ids[doses-1];}
    }

    private static List<Chain> chains;
    private static Map<Integer,Chain> byId;
    private static Map<Integer,Integer> doses;
    private static Map<String,Chain> flasks;

    /** Parse the chain table. It is a fixed resource, so a malformed line is a hard fault. */
    public static synchronized List<Chain> chains(){
        if(chains!=null)return chains;
        List<Chain> parsed=new ArrayList<>();
        Map<Integer,Chain> owners=new HashMap<>();
        Map<Integer,Integer> amounts=new HashMap<>();
        Map<String,Chain> byFamily=new HashMap<>();
        try(InputStream in=Native950HerbloreDoses.class.getResourceAsStream("/native950/herblore-doses-950.tsv")){
            if(in==null)throw new IllegalStateException("Missing 950 Herblore dose table");
            BufferedReader reader=new BufferedReader(new InputStreamReader(in,"ISO-8859-1"));
            for(String line;(line=reader.readLine())!=null;){
                while(line.endsWith("\r")||line.endsWith("\n"))line=line.substring(0,line.length()-1);
                if(line.trim().isEmpty()||line.charAt(0)=='#')continue;
                String[] parts=line.split("\t",-1);
                if(parts.length!=5)throw new IllegalStateException("Malformed Herblore dose row: "+line);
                String family=parts[0].trim(),container=parts[1].trim();
                int cap=Integer.parseInt(parts[2].trim()),empty=Integer.parseInt(parts[3].trim());
                if(!container.equals("vial")&&!container.equals("juju")&&!container.equals("flask")&&!container.equals("crystal"))
                    throw new IllegalStateException("Unknown dose container: "+container);
                if(cap<2||cap>6||empty<0||empty>65534)throw new IllegalStateException("Dose row out of range: "+line);
                String[] cells=parts[4].trim().split(",",-1);
                if(cells.length!=cap)throw new IllegalStateException("Dose row has "+cells.length+" ids for cap "+cap+": "+line);
                int[] ids=new int[cap];
                for(int i=0;i<cap;i++){
                    ids[i]=Integer.parseInt(cells[i].trim());
                    if(ids[i]<1||ids[i]>65534)throw new IllegalStateException("Dose id out of range: "+line);
                }
                Chain chain=new Chain(family,container,cap,empty,ids);
                for(int i=0;i<cap;i++){
                    if(owners.put(ids[i],chain)!=null)throw new IllegalStateException("Item "+ids[i]+" is in two dose chains");
                    amounts.put(ids[i],i+1);
                }
                if(byFamily.put(family+"/"+container,chain)!=null)throw new IllegalStateException("Duplicate dose family: "+family);
                parsed.add(chain);
            }
        }catch(java.io.IOException e){throw new IllegalStateException(e);}
        chains=Collections.unmodifiableList(parsed);
        byId=Collections.unmodifiableMap(owners);
        doses=Collections.unmodifiableMap(amounts);
        Map<String,Chain> counterparts=new HashMap<>();
        for(Chain chain:parsed)if(chain.vial()){
            Chain flask=byFamily.get(chain.family+" flask/flask");
            if(flask!=null)counterparts.put(chain.family,flask);
        }
        flasks=Collections.unmodifiableMap(counterparts);
        return chains;
    }

    /** The chain an item belongs to, or null. */
    public static Chain chain(int id){chains();return byId.get(id);}
    /** How many doses an item holds, or 0 when it is not a dose item. */
    public static int doses(int id){chains();Integer value=doses.get(id);return value==null?0:value;}
    /** The six-dose flask ladder a vial family can be poured into, or null. */
    public static Chain flask(Chain vials){chains();return vials==null?null:flasks.get(vials.family);}

    /** Every cache identity the dose table depends on, for pin generation. */
    public static List<String> identities(){
        List<String> keys=new ArrayList<>();
        for(Chain chain:chains()){
            for(int id:chain.ids)keys.add("item."+id);
            if(chain.empty>0)keys.add("item."+chain.empty);
        }
        keys.add("item."+VIAL);keys.add("item."+POTION_FLASK);
        return keys;
    }

    public static synchronized void verifyCacheBindings(){
        if(Cache.STORE==null||!Cache.isFlatReadOnly())return;
        // The SHA-256 pin covers the whole definition, the item's name included, so a renamed or re-dosed
        // ladder rung fails here rather than silently decanting into the wrong potion.
        for(Chain chain:chains()){
            for(int index=0;index<chain.ids.length;index++){
                int id=chain.ids[index];
                if(!Native950HerbloreAssets.pinned("item",id))
                    throw new IllegalStateException("Changed 950 Herblore dose item: "+id);
                ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
                if(d==null||!d.loaded||d.name==null||!d.name.endsWith("("+(index+1)+")"))
                    throw new IllegalStateException("950 dose item "+id+" no longer holds "+(index+1)+" doses");
            }
        }
        if(!Native950HerbloreAssets.pinned("item",VIAL)||!Native950HerbloreAssets.pinned("item",POTION_FLASK)||!Native950HerbloreAssets.pinned("item",JUJU_VIAL))
            throw new IllegalStateException("Changed 950 vial or potion flask identity");
    }

    // ---------------------------------------------------------------- the manual decant

    /** What one item-on-item attempt did, so the router can report it exactly once. */
    public static final class Result {
        public final boolean handled,accepted;
        public final String message;
        Result(boolean handled,boolean accepted,String message){this.handled=handled;this.accepted=accepted;this.message=message;}
    }
    private static final Result IGNORED=new Result(false,false,null);
    /**
     * Refusals travel through the router's {@code reject}, which appends the full stop itself, so the
     * sentence is handed over without one; {@link #REFUSAL} keeps the retail wording the wiki quotes.
     */
    private static Result refuse(String message){
        return new Result(true,false,message!=null&&message.endsWith(".")?message.substring(0,message.length()-1):message);
    }
    private static Result done(String message){return new Result(true,true,message);}

    /** True when this pair is dose arithmetic rather than a production recipe. */
    public static boolean handles(int sourceId,int targetId){
        chains();
        if(byId.containsKey(sourceId)&&byId.containsKey(targetId))return byId.get(sourceId)==byId.get(targetId);
        if(sourceId==VIAL||sourceId==JUJU_VIAL||targetId==VIAL||targetId==JUJU_VIAL){
            Chain chain=chain(sourceId==VIAL||sourceId==JUJU_VIAL?targetId:sourceId);
            return chain!=null&&chain.vial();
        }
        if(sourceId==POTION_FLASK||targetId==POTION_FLASK){
            Chain chain=chain(sourceId==POTION_FLASK?targetId:sourceId);
            return chain!=null&&chain.vial()&&flask(chain)!=null;
        }
        return false;
    }

    /**
     * Apply the dose rules to one item-on-item use. The returned {@link Result} says whether the pair was
     * dose arithmetic at all, so the router can fall through to its own rejection when it was not.
     */
    public static Result use(Player player,int sourceId,int targetId){
        if(player==null||!handles(sourceId,targetId))return IGNORED;
        int source=-1,target=-1;for(int n=0;n<28;n++){Item i=player.getInventory().getItem(n);if(i!=null&&i.getId()==sourceId){source=n;break;}}
        for(int n=0;n<28;n++){Item i=player.getInventory().getItem(n);if(n!=source&&i!=null&&i.getId()==targetId){target=n;break;}}
        return useSelected(player,source,sourceId,target,targetId,()->{});
    }
    /** Exact two client-selected objects are captured before cleanup or controller decisions. */
    public static Result useSelected(Player player,int sourceSlot,int sourceId,int targetSlot,int targetId,Runnable cleanup){
        if(player==null||!handles(sourceId,targetId))return IGNORED;
        if(player.getTemporaryAttributtes().containsKey(BUSY)||sourceSlot<0||sourceSlot>=28||targetSlot<0||targetSlot>=28||sourceSlot==targetSlot)return refuse(REFUSAL);
        Receipt claim=new Receipt(player,sourceSlot,targetSlot);
        if(!claim.selected(sourceId,targetId))return refuse(REFUSAL);
        player.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);
        try{cleanup.run();if(!claim.unchanged())return refuse("Those items have changed.");claim.captureInteraction();
            Chain source=chain(sourceId),target=chain(targetId);
            if(source!=null&&source==target)return combine(player,source,sourceId,targetId,claim);
            if((sourceId==VIAL||sourceId==JUJU_VIAL)&&target!=null&&target.vial())return refuse(REFUSAL);
            if((targetId==VIAL||targetId==JUJU_VIAL)&&source!=null&&source.vial())return targetId==source.empty?split(player,source,sourceId,claim):refuse(REFUSAL);
            if(targetId==POTION_FLASK&&source!=null&&source.vial())return fill(player,source,sourceId,claim);
            if(sourceId==POTION_FLASK&&target!=null&&target.vial())return fill(player,target,targetId,claim);
            return IGNORED;
        }finally{player.getTemporaryAttributtes().remove(BUSY);}
    }
    private static final class Receipt {
        final Player p;final int source,target,discard;final Native950Containers c;final Item[] identities;
        final Native950Containers.Snapshot backpack;final Object channel,controller;final com.rs.game.WorldTile origin;
        Object action,dialogue,central;
        Receipt(Player p,int source,int target){this.p=p;this.source=source;this.target=target;c=Native950Skilling.containers(p);
            identities=p.getInventory().items.getItems().clone();backpack=snapshot(p,c);channel=p.getRealChannel();controller=p.getControlerManager().getControler();origin=new com.rs.game.WorldTile(p);discard=Native950GameSettings.get(p,41565);}
        boolean selected(int a,int b){Item x=identities[source],y=identities[target];return x!=null&&y!=null&&x.getId()==a&&y.getId()==b&&ordinary(x)&&ordinary(y);}
        boolean unchanged(){if(c==null||Native950Skilling.containers(p)!=c||!c.ownsInventory(p)||!Native950QuestExchange.ready(p)||channel!=p.getRealChannel()||controller!=p.getControlerManager().getControler()||!origin.matches(p)||discard!=Native950GameSettings.get(p,41565)||backpack==null||!backpack.same(snapshot(p,c)))return false;
            for(int n=0;n<28;n++)if(identities[n]!=p.getInventory().getItem(n))return false;return true;}
        void captureInteraction(){action=p.getActionManager().getAction();dialogue=p.getDialogueManager().getDialogue();central=Native950InventionScreens.central(p);}
        boolean current(){return unchanged()&&action==p.getActionManager().getAction()&&dialogue==p.getDialogueManager().getDialogue()&&central==Native950InventionScreens.central(p);}
        boolean exchange(Item[] consumed,Item[] produced){if(!current())return false;Map<Integer,Integer> left=new LinkedHashMap<>();for(Item i:consumed)left.put(i.getId(),left.getOrDefault(i.getId(),0)+i.getAmount());
            List<Integer> slots=new ArrayList<>(),ids=new ArrayList<>(),amounts=new ArrayList<>();
            // Always consume both claimed objects first, including equal-ID vials.
            for(int slot:target<0?new int[]{source}:new int[]{source,target}){Item i=identities[slot];int needed=left.getOrDefault(i.getId(),0);if(needed<1||!ordinary(i))return false;slots.add(slot);ids.add(i.getId());amounts.add(1);left.put(i.getId(),needed-1);}
            for(int slot=0;slot<28;slot++){if(slot==source||slot==target)continue;Item i=identities[slot];if(i==null)continue;int needed=left.getOrDefault(i.getId(),0);if(needed<1)continue;if(!ordinary(i))return false;int n=Math.min(needed,i.getAmount());slots.add(slot);ids.add(i.getId());amounts.add(n);left.put(i.getId(),needed-n);}
            for(int n:left.values())if(n!=0)return false;List<Item> output=new ArrayList<>();for(Item i:produced){if(i.getAmount()<1)return false;if(Native950CacheItems.definition(i.getId()).stackable==1)output.add(i);else{if(i.getAmount()>28)return false;for(int n=0;n<i.getAmount();n++)output.add(new Item(i.getId()));}}
            Native950Containers.EquipmentChange change=c.prepareItemExchange(ints(slots),ints(ids),ints(amounts),output.toArray(new Item[0]));if(change.result.moved==0)return false;
            for(int n=0;n<ids.size();n++)if(!p.getControlerManager().canDeleteInventoryItem(ids.get(n),amounts.get(n))||!current())return false;
            for(Item i:output)if(!p.getControlerManager().canAddInventoryItem(i.getId(),i.getAmount())||!current())return false;
            return current()&&change.commit().moved>0;
        }
        static Native950Containers.Snapshot snapshot(Player p,Native950Containers c){
            if(c==null)return null;for(Item i:p.getInventory().items.getItems())if(i!=null&&!Native950ItemState.supported(i))return null;return c.inventorySnapshot();
        }
        static boolean ordinary(Item i){return Native950QuestExchange.ordinary(i)&&i.getAmount()==1;}
        static int[] ints(List<Integer> x){int[] a=new int[x.size()];for(int n=0;n<a.length;n++)a[n]=x.get(n);return a;}
    }

    /**
     * Doses that move out of a partly used container into another of the same kind. A full target takes
     * nothing ("the same error occurs if you try to use a 2-dose on a 4-dose"), and a full source donating
     * to a partly used one looks like the swap the wiki describes.
     */
    public static int transfer(Chain chain,int from,int into){
        if(chain==null||from<1||from>chain.cap||into<1||into>chain.cap)return 0;
        return Math.max(0,Math.min(from,chain.cap-into));
    }
    /** What a vial potion used on an empty vial leaves behind: {kept, given}. Null below two doses. */
    public static int[] splitDoses(int from){
        if(from<2)return null;
        int keep=(from+1)/2;
        return new int[]{keep,from-keep};
    }

    /** Doses move into the target until it is full; the emptied container is handed back or shatters. */
    private static Result combine(Player player,Chain chain,int sourceId,int targetId,Receipt claim){
        int from=doses(sourceId),into=doses(targetId);
        int moved=transfer(chain,from,into);
        if(moved<1)return refuse(REFUSAL);
        int left=from-moved,filled=chain.at(into+moved);
        if(filled<1)return refuse(REFUSAL);
        List<Item> produced=new ArrayList<>();
        produced.add(new Item(filled,1));
        if(left>0){
            int remainder=chain.at(left);
            if(remainder<1)return refuse(REFUSAL);
            produced.add(new Item(remainder,1));
        }else if(chain.empty>0&&!Native950DropSocialSettings.discard(player,41565,chain.empty))produced.add(new Item(chain.empty,1));
        Item[] consumed=sourceId==targetId?new Item[]{new Item(sourceId,2)}
            :new Item[]{new Item(sourceId,1),new Item(targetId,1)};
        if(!claim.exchange(consumed,produced.toArray(new Item[0])))
            return refuse("You do not have room to decant that.");
        return done(null);
    }

    /** A vial potion used on an empty vial splits: 4 -&gt; 2+2, 3 -&gt; 2+1, 2 -&gt; 1+1. */
    private static Result split(Player player,Chain chain,int sourceId,Receipt claim){
        int[] halves=splitDoses(doses(sourceId));
        if(halves==null)return refuse(REFUSAL);
        int kept=chain.at(halves[0]),given=chain.at(halves[1]);
        if(kept<1||given<1)return refuse(REFUSAL);
        if(!claim.exchange(new Item[]{new Item(sourceId,1),new Item(chain.empty,1)},
                new Item[]{new Item(kept,1),new Item(given,1)}))
            return refuse("You do not have room to decant that.");
        return done(null);
    }

    /**
     * An empty potion flask is filled from the backpack's vials of one potion, largest dose first, while
     * the flask still has room. Retail opens a quantity dialogue for the same operation and refuses to pour
     * vials into a flask that already holds a dose. This legacy single-flask path still lacks the documented quantity choice; its exact native presentation is unresolved.
     */
    private static Result fill(Player player,Chain chain,int sourceId,Receipt claim){
        Chain flask=flask(chain);
        if(flask==null)return refuse("That potion does not come in a flask.");
        List<Item> consumed=new ArrayList<>();
        consumed.add(new Item(POTION_FLASK,1));
        int total=doses(sourceId),taken=1;
        consumed.add(new Item(sourceId,1));
        if(total<1||total>flask.cap)return refuse(REFUSAL);
        // Top the flask up from the rest of the backpack, largest vials first, never past six doses.
        for(int dose=chain.cap;dose>=1&&total<flask.cap;dose--){
            int id=chain.at(dose);
            if(id<1||dose>flask.cap-total)continue;
            int held=player.getInventory().items.getNumberOf(id)-(id==sourceId?1:0);
            while(held>0&&total+dose<=flask.cap){
                consumed.add(new Item(id,1));total+=dose;held--;taken++;
            }
        }
        int filled=flask.at(total);
        if(filled<1)return refuse(REFUSAL);
        Item[] produced=Native950DropSocialSettings.discard(player,41565,chain.empty)?new Item[]{new Item(filled,1)}:new Item[]{new Item(filled,1),new Item(chain.empty,taken)};
        if(!claim.exchange(merge(consumed),produced))
            return refuse("You do not have room to decant that.");
        return done("You fill the flask with "+total+" dose"+(total==1?"":"s")+".");
    }
    private static Item[] merge(List<Item> items){
        LinkedHashMap<Integer,Integer> totals=new LinkedHashMap<>();
        for(Item item:items)totals.put(item.getId(),(totals.containsKey(item.getId())?totals.get(item.getId()):0)+item.getAmount());
        Item[] result=new Item[totals.size()];int i=0;
        for(Map.Entry<Integer,Integer> entry:totals.entrySet())result[i++]=new Item(entry.getKey(),entry.getValue());
        return result;
    }

    /** The backpack {@code Empty} option: a vial potion is poured away and its vial handed back. */
    public static boolean empty(Player player,int slot,int id){
        Chain chain=chain(id);
        if(chain==null||!chain.vial()||chain.empty<1)return false;
        if(player==null||slot<0||slot>=28||player.getTemporaryAttributtes().containsKey(BUSY))return false;
        Receipt claim=new Receipt(player,slot,-1);Item selected=claim.identities[slot];
        if(!Receipt.ordinary(selected)||selected.getId()!=id||!claim.unchanged())return false;claim.captureInteraction();
        player.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);
        try{return claim.exchange(new Item[]{new Item(id,1)},new Item[]{new Item(chain.empty,1)});}
        finally{player.getTemporaryAttributtes().remove(BUSY);}
    }
}
