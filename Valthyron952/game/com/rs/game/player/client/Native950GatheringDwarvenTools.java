package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.TemporaryAttributes.Key;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Dwarven gathering tools: exact charged instances, merged charges, and saved per-family mode. */
public final class Native950GatheringDwarvenTools {
    public static final int TAG=196;
    public static final int CHAINAXE=0,RAMHAMMER=1,EXTRACTOR=2,XP=1,RESOURCE=2;
    private static final int[] ACTIVE={34518,34519,34520},INACTIVE={34523,34524,34525},ANIMATION={26261,26264,26263};
    private static final String[] NAME={"Dwarven chainaxe","Dwarven ramhammer","Dwarven fish extractor"};
    private static final String[] ITEM_PIN={
        "ec65a6c8954453ead04e5237d0a9f691fba03d1426335b32d34fe162cb8c841b",
        "590b241c056bac1076acc93c6cb88d9ee653af0b661bef6002be94fdf1b6bd83",
        "3e7003fdec708865a44c91e526873d0a811298032c897f3d1081b2deac655fa3",
        "eda592beec4a5d8c34f6347506b83b77a0f5f65798b789621509651e1bb7a7b3",
        "69d032b7fcdeb901c9850d09899d4baf623c03e4e6383896cd73fa96cd6ab700",
        "cf679ddee42f0b2f11a20cdf32cb8766b7660c6637d14e9ed0884ffb1b54c957"};
    private static final String[] SEQUENCE_PIN={
        "6dcc9b678b5cacf123a8f2191cdd69e5c9f6dbc4af7207ec7bdafe8787879154",
        "77420ea1f2f420cb26d6b7a62d6cc6e72e4a2cd724179914826d7d2e8ab2d1f8",
        "ad5ae4f5cc5d94769fcf67bc900a9adfa59919af3cade7574b8844bd11730fdd"};
    private static Object verified;
    static java.util.function.DoubleSupplier jujuRolls=()->java.util.concurrent.ThreadLocalRandom.current().nextDouble();
    private Native950GatheringDwarvenTools(){}
    static int family(int id){for(int i=0;i<3;i++)if(id==ACTIVE[i]||id==INACTIVE[i])return i;return -1;}
    static boolean validSaved(byte[] raw){return raw!=null&&raw.length==2&&raw[0]==1&&(raw[1]&~7)==0;}
    private static int flags(Player p){byte[] raw=Native950FeatureState.stored(p).get(TAG);return raw==null?0:validSaved(raw)?raw[1]:-1;}
    public static int mode(Player p,int family){int flags=p==null?-1:flags(p);return family<0||family>2||flags<0?0:(flags&(1<<family))==0?XP:RESOURCE;}
    public static boolean handles(int id,String option){int family=family(id);return family>=0&&(id==INACTIVE[family]?"Power-up".equalsIgnoreCase(option):"Check charges".equalsIgnoreCase(option)||"Change mode".equalsIgnoreCase(option));}
    private static boolean live(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&!p.isLocked()
            &&!p.closeInterfaceLocked&&!p.isNative950ForceMovementActive()&&p.getNextWorldTile()==null&&p.getNextForceMovement()==null
            &&p.getRealChannel()!=null&&p.getRealChannel().isActive()&&Native950Skilling.containers(p)!=null;}
    static int charge(Item item){
        if(item==null||item.getAmount()!=1||family(item.getId())<0)return -1;
        try{
            Native950ItemState.capture(item);
            if(item.getAttributes()!=null)for(Key key:item.getAttributes().keySet())if(key!=Key.ITEM_UUID)return -1;
            int n=item.getCharges();return n==0?100:n>0?n:-1;
        }catch(IllegalArgumentException invalid){return -1;}
    }
    private static Item charged(Item source,int id,int charges){
        Item out=new Item(id,1,charges);
        if(source!=null&&source.getAttributes()!=null)out.setAttributes(new java.util.concurrent.ConcurrentHashMap<Key,Object>(source.getAttributes()));
        out.generateUUID();return out;
    }
    private static final class Anchor {
        final Player p;final Object controller,action;final io.netty.channel.Channel channel;final WorldTile origin;final byte[] state;
        Anchor(Player p){this.p=p;controller=p.getControlerManager().getControler();action=p.getActionManager().getAction();channel=p.getRealChannel();origin=new WorldTile(p);state=Native950FeatureState.stored(p).get(TAG);}
        boolean current(){return live(p)&&controller==p.getControlerManager().getControler()&&action==p.getActionManager().getAction()&&channel==p.getRealChannel()&&origin.matches(p)&&Arrays.equals(state,Native950FeatureState.stored(p).get(TAG));}
    }
    public static final class Claim {
        private final Anchor anchor;private final int family;private final int[] slots,ids,amounts;private final Item[] selected;private final Native950ItemState[] states;
        public final int mode,charges;
        public int banked;
        private boolean spent;
        private Claim(Player p,int family,List<Integer> selectedSlots,List<Item> items,int total){
            anchor=new Anchor(p);this.family=family;mode=mode(p,family);charges=total;
            slots=new int[items.size()];ids=new int[items.size()];amounts=new int[items.size()];selected=items.toArray(new Item[0]);states=new Native950ItemState[items.size()];
            for(int i=0;i<items.size();i++){slots[i]=selectedSlots.get(i);ids[i]=ACTIVE[family];amounts[i]=1;states[i]=Native950ItemState.capture(selected[i]);}
        }
        public boolean current(){
            if(spent||!anchor.current())return false;
            try{for(int i=0;i<slots.length;i++)if(anchor.p.getInventory().getItem(slots[i])!=selected[i]||!states[i].equals(Native950ItemState.capture(selected[i])))return false;}
            catch(IllegalArgumentException invalid){return false;}
            return true;
        }
        private Item[] outputs(Item[] rewards){
            List<Item> out=new ArrayList<>();
            if(charges>1)out.add(charged(selected[0],ACTIVE[family],charges-1));
            for(Item reward:rewards){
                if(reward==null||reward.getAmount()<1||!Native950ItemState.capture(reward).isEmpty())return null;
                if(Native950CacheItems.definition(reward.getId()).isStackable())out.add(reward);
                else for(int n=0;n<reward.getAmount();n++){out.add(new Item(reward.getId()));if(out.size()>28)return null;}
            }
            return out.size()>28?null:out.toArray(new Item[0]);
        }
        private Native950Containers.EquipmentChange prepare(Item[] rewards){Item[] out=outputs(rewards);return out==null?null:Native950Skilling.containers(anchor.p).prepareItemExchange(slots,ids,amounts,out);}
        public boolean canReceive(Item[] rewards){if(!current())return false;Native950Containers.EquipmentChange change=prepare(rewards);return change!=null&&change.result.moved>0;}
        /** All output, tool merging and one charge are a single staged inventory transaction. */
        public boolean commit(Item[] rewards){
            if(!current())return false;Native950Containers.EquipmentChange change=prepare(rewards);if(change==null||change.result.moved==0)return false;
            Player p=anchor.p;for(Item reward:rewards)if(!p.getControlerManager().canAddInventoryItem(reward.getId(),reward.getAmount()))return false;
            if(charges==1&&!p.getControlerManager().canDeleteInventoryItem(ACTIVE[family],1))return false;
            if(!current()||change.commit().moved==0)return false;spent=true;p.getInventory().refresh();
            if(charges==1)p.sendMessage("<col=ff0000>After sustained use, the "+NAME[family].toLowerCase(java.util.Locale.ROOT)+" breaks apart in your hands.");
            return true;
        }
        /** Wood spirits are consumed in the same transaction as the tool charge and resulting logs. */
        Native950Containers.EquipmentChange combined(Item[] rewards,int extraSlot,int extraId,int extraAmount){
            if(!current())return null;if(extraAmount==0)return prepare(rewards);
            if(extraSlot<0||extraSlot>=28||extraAmount<1)return null;
            for(int slot:slots)if(slot==extraSlot)return null;
            Item[] out=outputs(rewards);if(out==null)return null;
            int[] allSlots=Arrays.copyOf(slots,slots.length+1),allIds=Arrays.copyOf(ids,ids.length+1),allAmounts=Arrays.copyOf(amounts,amounts.length+1);
            allSlots[slots.length]=extraSlot;allIds[ids.length]=extraId;allAmounts[amounts.length]=extraAmount;
            return Native950Skilling.containers(anchor.p).prepareItemExchange(allSlots,allIds,allAmounts,out);
        }
        boolean commitCombined(Native950Containers.EquipmentChange change,Item[] rewards,int spirit,int used,java.util.function.BooleanSupplier guard){
            if(!current()||change==null||change.container!=Native950Skilling.containers(anchor.p)||change.result.moved==0)return false;
            Player p=anchor.p;for(Item reward:rewards)if(!p.getControlerManager().canAddInventoryItem(reward.getId(),reward.getAmount()))return false;
            if(used>0&&!p.getControlerManager().canDeleteInventoryItem(spirit,used))return false;
            if(charges==1&&!p.getControlerManager().canDeleteInventoryItem(ACTIVE[family],1))return false;
            if(!current()||!guard.getAsBoolean()||change.commit().moved==0)return false;
            spent=true;p.getInventory().refresh();if(charges==1)p.sendMessage("<col=ff0000>After sustained use, the "+NAME[family].toLowerCase(java.util.Locale.ROOT)+" breaks apart in your hands.");return true;
        }
        /** Commit catches first; defer sign expiration callbacks until banked output has left the backpack. */
        public boolean commitGathered(Item[] rewards){
            Player p=anchor.p;boolean port=true;
            for(Item reward:rewards)if(!p.getControlerManager().canDeleteInventoryItem(reward.getId(),reward.getAmount()))port=false;
            if(!commit(rewards))return false;
            int tier=Native950DivinationPorter.activeTier(p);
            if(!port||tier<0||p.getBank()==null)return true;
            java.util.Map<Integer,Integer> totals=new java.util.LinkedHashMap<>();
            for(Item reward:rewards)totals.merge(reward.getId(),reward.getAmount(),Math::addExact);
            List<Item> individual=new ArrayList<>();
            for(java.util.Map.Entry<Integer,Integer> reward:totals.entrySet()){
                Item held=p.getBank().getItem(reward.getKey());if(held!=null&&(long)held.getAmount()+reward.getValue()>Integer.MAX_VALUE)return true;
                if(reward.getValue()>28)individual.add(new Item(reward.getKey(),reward.getValue()));
                else for(int n=0;n<reward.getValue();n++)individual.add(new Item(reward.getKey()));
            }
            Item[] offered=individual.toArray(new Item[0]),kept=Native950DivinationPorter.bank(p,offered,false);
            if(kept==offered)return true;
            List<Item> removed=new ArrayList<>();
            for(java.util.Map.Entry<Integer,Integer> reward:totals.entrySet()){int remaining=0;for(Item item:kept)if(item.getId()==reward.getKey())remaining+=item.getAmount();
                int n=reward.getValue()-remaining;if(n>0){removed.add(new Item(reward.getKey(),n));banked+=n;}}
            if(!removed.isEmpty()&&!Native950Skilling.containers(p).exchangeItems(removed.toArray(new Item[0]),new Item[0]))throw new IllegalStateException("Committed dwarven output disappeared before porter transfer");
            if(Native950DivinationPorter.charges(p)==0)Native950DivinationPorter.expire(p,tier);
            p.getInventory().refresh();return true;
        }
    }
    public static Claim claim(Player p,int family){
        if(!live(p)||family<0||family>2||mode(p,family)==0)return null;
        List<Integer> slots=new ArrayList<>();List<Item> items=new ArrayList<>();long total=0;
        for(int slot=0;slot<28;slot++){Item item=p.getInventory().getItem(slot);if(item==null||item.getId()!=ACTIVE[family])continue;int charges=charge(item);if(charges<1)return null;total+=charges;if(total>Integer.MAX_VALUE)return null;slots.add(slot);items.add(item);}
        if(items.isEmpty())return null;verify();return new Claim(p,family,slots,items,(int)total);
    }
    /** A matching shark set in consume mode takes priority over the extractor. */
    public static Claim extractor(Player p){
        return p!=null&&Native950FishingOutfit.consumeSelected(p)&&Native950FishingBoosts.sharkSet(p)>0?null:claim(p,EXTRACTOR);
    }
    /** Current ordinary tree table excludes crystal trees, ivy, idol vines, jade roots and bloodwood. */
    public static Claim chainaxe(Player p,Native950WoodcuttingTables.Family family){
        return family!=null&&family.yieldsLog()?claim(p,CHAINAXE):null;
    }
    /** The tool's paired cache exposes level1/power100. A stronger available hatchet remains preferred. */
    public static Native950WoodcuttingTables.Hatchet chainHatchet(){
        verify();ItemDefinitions item=Native950CacheItems.definition(ACTIVE[CHAINAXE]);
        if(item.getCSOpcode(771,0)!=1||item.getCSOpcode(485,0)!=100)throw new IllegalStateException("Changed chainaxe cutting parameters");
        return new Native950WoodcuttingTables.Hatchet(new String[]{"34518",NAME[CHAINAXE],"1","100","26261","26261","0","0","0"});
    }
    public static boolean perfectLog(Player p){return p.jujuPotions!=null&&p.jujuPotions.isActive(com.rs.game.player.content.Pots.Effects.PERFECT_WOODCUTTING_JUJU)&&jujuRolls.getAsDouble()<.05;}
    public static int animation(int family){verify();return ANIMATION[family];}
    public static void item(Player p,int slot,String option){
        if(!live(p)||slot<0||slot>=28)return;Item item=p.getInventory().getItem(slot);if(item==null||!handles(item.getId(),option))return;verify();int family=family(item.getId());
        if(flags(p)<0){p.sendMessage("Your saved dwarven tool mode is unavailable.");return;}
        if("Power-up".equalsIgnoreCase(option)){power(p,slot,item,family);return;}
        if(charge(item)<1)return;
        if("Check charges".equalsIgnoreCase(option)){p.sendMessage("This item has "+charge(item)+" charges remaining.");return;}
        int flags=flags(p)^(1<<family);Native950FeatureState.put(p,TAG,new byte[]{1,(byte)flags});p.getInventory().refresh();
        p.sendMessage("<col=00ff00>The dwarven tool has changed mode and will now give you "+((flags&(1<<family))==0?"double XP but no "+(family==RAMHAMMER?"damage.":"resources."):"double "+(family==RAMHAMMER?"damage":"resources")+" but no XP."));
    }
    private static void power(Player p,int slot,Item selected,int family){
        if(!Native950ItemState.capture(selected).isEmpty())return;Anchor anchor=new Anchor(p);List<Integer> slots=new ArrayList<>(),ids=new ArrayList<>(),amounts=new ArrayList<>();
        slots.add(slot);ids.add(INACTIVE[family]);amounts.add(1);long total=100;Item first=null;
        for(int s=0;s<28;s++){Item item=p.getInventory().getItem(s);if(item==null||item.getId()!=ACTIVE[family])continue;int n=charge(item);if(n<1)return;total+=n;if(total>Integer.MAX_VALUE){p.sendMessage("That tool cannot hold any more charges.");return;}slots.add(s);ids.add(ACTIVE[family]);amounts.add(1);if(first==null)first=item;}
        Item output=charged(first,ACTIVE[family],(int)total);
        Native950Containers.EquipmentChange change=Native950Skilling.containers(p).prepareItemExchange(ints(slots),ints(ids),ints(amounts),new Item[]{output});
        if(change.result.moved==0){p.sendMessage("You need more room to power up the tool.");return;}
        for(int i=0;i<ids.size();i++)if(!p.getControlerManager().canDeleteInventoryItem(ids.get(i),amounts.get(i)))return;
        if(!p.getControlerManager().canAddInventoryItem(ACTIVE[family],1)||!anchor.current()||p.getInventory().getItem(slot)!=selected||change.commit().moved==0)return;
        p.getInventory().refresh();p.sendMessage("<col=63d21d>You activate your "+NAME[family].toLowerCase(java.util.Locale.ROOT)+". It has "+total+" charges.");
    }
    private static int[] ints(List<Integer> values){int[] a=new int[values.size()];for(int i=0;i<a.length;i++)a[i]=values.get(i);return a;}
    private static void pin(int index,int id,int shift,String expected){
        try{byte[] bytes=Cache.STORE.getIndexes()[index].getFile(id>>>shift,id&((1<<shift)-1));if(bytes==null)throw new IllegalStateException("Missing dwarven tool asset");StringBuilder hash=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(bytes))hash.append(String.format("%02x",b&255));if(!hash.toString().equals(expected))throw new IllegalStateException("Changed dwarven tool asset "+index+":"+id);}catch(java.security.NoSuchAlgorithmException impossible){throw new AssertionError(impossible);}
    }
    static synchronized void verify(){
        if(verified==Cache.STORE&&verified!=null)return;if(Cache.STORE==null||!Cache.isFlatReadOnly())throw new IllegalStateException("Paired cache required");
        for(int i=0;i<3;i++){
            pin(19,ACTIVE[i],8,ITEM_PIN[i]);pin(19,INACTIVE[i],8,ITEM_PIN[i+3]);pin(20,ANIMATION[i],7,SEQUENCE_PIN[i]);
            ItemDefinitions active=Native950CacheItems.definition(ACTIVE[i]),inactive=Native950CacheItems.definition(INACTIVE[i]);AnimationDefinitions animation=AnimationDefinitions.getAnimationDefinitions(ANIMATION[i]);
            if(!NAME[i].equals(active.name)||!(NAME[i]+" (inactive)").equals(inactive.name)||!"Check charges".equals(active.inventoryOptions[2])||!"Change mode".equals(active.inventoryOptions[3])||!"Power-up".equals(inactive.inventoryOptions[0])||animation.leftHandItem!=ACTIVE[i])throw new IllegalStateException("Changed dwarven tool contract");
        }
        pin(19,34521,8,"535348bb566a27486aecd138842e29b98fafd5214462b5418001e21fd82ea4a3");verified=Cache.STORE;
    }
}
