package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.TemporaryAttributes.Key;
import java.io.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** RS3 rune pouches. Wiki revisions 37028316/37028318/37028319 (April 2026 capacity).
 * Contents belong to the physical item and travel through the native item-state codec.
 * All resource movements stage inventory and equipment together before publication. */
public final class Native950RunePouches {
    private Native950RunePouches() { }
    public static void verifyCacheBindings(){verify();Native950RunePouchTooltip.verify();}
    static void verify(){if(com.rs.cache.Cache.STORE!=null&&com.rs.cache.Cache.isFlatReadOnly())Native950QuestPinFile.verify("/native950/rune-pouches-950.properties");}
    public static final int CAPACITY=Integer.MAX_VALUE;
    // Sealed, filled, slots, Magic level. Exact pairs checked against the revision 950 cache.
    private static final int[][] ROWS={
        {38450,38451,2,1},{38452,38453,3,66},
        {44389,44390,2,1},{44391,44393,3,66},{44394,44395,2,1},{44396,44398,3,66},
        {44399,44400,2,1},{44401,44403,3,66},{44404,44405,2,1},{44406,44408,3,66},
        {44409,44410,2,1},{44411,44413,3,66},{44414,44415,2,1},{44416,44418,3,66},
        {44419,44420,2,1},{44421,44423,3,66},{44424,44425,2,1},{44426,44428,3,66},
        {52215,52217,4,85},{52218,52220,4,85},{52221,52223,4,85},
        {52224,52226,4,85},{52227,52229,4,85},{52230,52232,4,85},
        {52233,52235,4,85},{52236,52238,4,85},{52239,52241,4,85}
    };
    static int[] row(int id){for(int[] r:ROWS)if(r[0]==id||r[1]==id)return r;return null;}
    public static boolean pouch(int id){return row(id)!=null;}
    static boolean filledState(Item item){return item!=null&&filled(item.getId())&&item.getAmount()==1&&Native950ItemState.supported(item)&&!Native950ItemState.capture(item).isEmpty();}
    public static boolean filled(int id){int[] r=row(id);return r!=null&&r[1]==id;}
    /** Retail leaves an emptied worn pouch in the ammo slot if the backpack cannot receive it.
     * This is a custody exception, not permission to equip an empty pouch from inventory/bank. */
    static boolean emptyWorn(Item item,int slot){int[] r=item==null?null:row(item.getId());return slot==Equipment.SLOT_ARROWS&&r!=null&&r[2]>=3&&item.getId()==r[0]&&item.getAmount()==1&&Native950ItemState.capture(item).isEmpty();}
    /** Ordinary, combination, astral, Armadyl and time runes; never essence or necrotic runes. */
    public static boolean rune(int id){return id>=554&&id<=566||id==9075||id>=4694&&id<=4699||id==21773||id==Native950MagicBooks.TIME_RUNE;}
    public static final class Data {
        private final int[] ids,amounts;
        public Data(int[] ids,int[] amounts){
            if(ids==null||amounts==null||ids.length<2||ids.length>4||ids.length!=amounts.length)throw new IllegalArgumentException("Invalid rune pouch slots");
            this.ids=ids.clone();this.amounts=amounts.clone();Set<Integer> seen=new HashSet<>();
            for(int i=0;i<ids.length;i++)if(amounts[i]<0||(ids[i]==-1)!=(amounts[i]==0)||ids[i]!=-1&&(!rune(ids[i])||!seen.add(ids[i])))throw new IllegalArgumentException("Invalid stored runes");
        }
        static Data empty(int size){int[] ids=new int[size];Arrays.fill(ids,-1);return new Data(ids,new int[size]);}
        public int size(){return ids.length;}
        public int id(int slot){return ids[slot];}
        public int amount(int slot){return amounts[slot];}
        public boolean empty(){for(int n:amounts)if(n>0)return false;return true;}
        int slot(int id){for(int i=0;i<ids.length;i++)if(ids[i]==id)return i;return -1;}
        Data with(int slot,int id,int amount){int[] nextIds=ids.clone(),nextAmounts=amounts.clone();nextIds[slot]=amount==0?-1:id;nextAmounts[slot]=amount;return new Data(nextIds,nextAmounts);}
        public void write(DataOutputStream out)throws IOException{out.writeByte(ids.length);for(int i=0;i<ids.length;i++){out.writeInt(ids[i]);out.writeInt(amounts[i]);}}
        public static Data read(DataInputStream in)throws IOException{int count=in.readUnsignedByte();if(count<2||count>4)throw new IllegalArgumentException("Invalid rune pouch slots");int[] ids=new int[count],amounts=new int[count];for(int i=0;i<count;i++){ids[i]=in.readInt();amounts[i]=in.readInt();}return new Data(ids,amounts);}
    }
    public static boolean acceptsData(int id,Data data){int[] r=row(id);return r!=null&&r[1]==id&&r[2]==data.size()&&!data.empty();}
    public static Data data(Item item){
        int[] r=item==null?null:row(item.getId());if(r==null)return null;
        Object stored=item.getAttributes()==null?null:item.getAttributes().get(Key.ITEM_RUNE_POUCH_DATA);
        return stored instanceof Data?(Data)stored:Data.empty(r[2]);
    }
    static Item with(Item item,Data data){
        int[] r=row(item.getId());if(r==null||r[2]!=data.size())throw new IllegalArgumentException("Wrong pouch capacity");
        if(data.empty())return new Item(r[0],1);
        Item result=new Item(r[1],1);
        ConcurrentHashMap<Key,Object> attrs=new ConcurrentHashMap<>();
        Object uuid=item.getAttributes()==null?null:item.getAttributes().get(Key.ITEM_UUID);
        if(uuid instanceof UUID)attrs.put(Key.ITEM_UUID,uuid);
        attrs.put(Key.ITEM_RUNE_POUCH_DATA,data);result.setAttributes(attrs);return result;
    }
    static boolean usable(Player p,Item item){int[] r=item==null?null:row(item.getId());return r!=null&&filled(item.getId())&&item.getAmount()==1&&Native950ItemState.supported(item)&&p.getSkills().getLevel(Skills.MAGIC)>=r[3];}
    static boolean live(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&!p.isLocked()&&p.getRealChannel()!=null&&p.getRealChannel().isActive();}
    public static long stored(Player p,int rune){
        if(p==null||!p.isNative950()||!rune(rune))return 0;long amount=0;
        for(Item item:p.getInventory().items.getItems())if(usable(p,item)){Data d=data(item);int slot=d.slot(rune);if(slot>=0)amount+=d.amount(slot);}
        Item worn=p.getEquipment().getItem(Equipment.SLOT_ARROWS);if(usable(p,worn)&&row(worn.getId())[2]>=3){Data d=data(worn);int slot=d.slot(rune);if(slot>=0)amount+=d.amount(slot);}return amount;
    }
    public static boolean graspingEquipped(Player p){Item item=p==null?null:p.getEquipment().getItem(Equipment.SLOT_ARROWS);return usable(p,item)&&row(item.getId())[2]==4&&!data(item).empty();}
    public static boolean handlesItem(int id,String option){return filled(id)&&("Check runes".equalsIgnoreCase(option)||"Retrieve runes".equalsIgnoreCase(option));}
    public static void item(Player p,int slot,int id,String option){
        if(!live(p)||slot<0||slot>=28)return;Item item=p.getInventory().getItem(slot);if(item==null||item.getId()!=id||!Native950ItemState.supported(item))return;
        if("Check runes".equalsIgnoreCase(option))describe(p,item);else if("Retrieve runes".equalsIgnoreCase(option))withdraw(p,slot,false);
    }
    public static void equipment(Player p,String option){if(!live(p))return;Item item=p.getEquipment().getItem(Equipment.SLOT_ARROWS);if(item==null||!handlesItem(item.getId(),option)||!Native950ItemState.supported(item))return;if("Check runes".equalsIgnoreCase(option))describe(p,item);else withdraw(p,Equipment.SLOT_ARROWS,true);}
    private static void describe(Player p,Item item){Data data=data(item);boolean any=false;for(int i=0;i<data.size();i++)if(data.amount(i)>0){any=true;p.sendMessage(data.amount(i)+" x "+Native950Production.name(data.id(i))+".");}if(!any)p.sendMessage("Your rune pouch is empty.");}
    public static boolean handlesUse(int a,int b){return pouch(a)&&rune(b)||pouch(b)&&rune(a);}
    public static boolean use(Player p,int aSlot,int a,int bSlot,int b){
        if(!live(p)||aSlot<0||aSlot>=28||bSlot<0||bSlot>=28||aSlot==bSlot||!handlesUse(a,b))return false;
        verify();
        int slot=pouch(a)?aSlot:bSlot,runeSlot=slot==aSlot?bSlot:aSlot;
        Item pouch=p.getInventory().getItem(slot),runes=p.getInventory().getItem(runeSlot);
        if(pouch==null||runes==null||pouch.getId()!=(slot==aSlot?a:b)||runes.getId()!=(runeSlot==aSlot?a:b)||pouch.getAmount()!=1||!Native950ItemState.supported(pouch)||!Native950ItemState.supported(runes)||!Native950ItemState.capture(runes).isEmpty())return false;
        int[] row=row(pouch.getId());if(p.getSkills().getLevel(Skills.MAGIC)<row[3]){p.sendMessage("You need level "+row[3]+" Magic to use this rune pouch.");return false;}
        Data data=data(pouch);int index=data.slot(runes.getId());if(index<0)for(int i=0;i<data.size();i++)if(data.amount(i)==0){index=i;break;}
        if(index<0){p.sendMessage("Retrieve a stored rune type before adding another.");return false;}
        int amount=Math.min(runes.getAmount(),CAPACITY-data.amount(index));if(amount<1){p.sendMessage("That rune stack is full.");return false;}
        Native950Containers c=Native950Skilling.containers(p);if(c==null)return false;
        Native950Containers.EquipmentChange plan=c.prepareStateCheck();plan.nextInventory[slot]=with(pouch,data.with(index,runes.getId(),data.amount(index)+amount));plan.nextInventory[runeSlot]=runes.getAmount()==amount?null:new Item(runes.getId(),runes.getAmount()-amount);
        if(!commit(p,plan,new Item[]{new Item(runes.getId(),amount),new Item(pouch.getId())},new Item[]{plan.nextInventory[slot]}))return false;
        p.sendMessage("You add "+amount+" runes to your pouch.");return true;
    }
    static boolean withdraw(Player p,int slot,boolean worn){
        if(!live(p)||slot<0||slot>=(worn?Native950Containers.EQUIPMENT_SIZE:28))return false;
        Item item=worn?p.getEquipment().getItem(slot):p.getInventory().getItem(slot);if(item==null||!filled(item.getId())||!Native950ItemState.supported(item))return false;
        Native950Containers c=Native950Skilling.containers(p);if(c==null)return false;Data data=data(item);
        Native950Containers.EquipmentChange plan=c.prepareStateCheck();List<Item> outputs=new ArrayList<>();Data next=data;
        // Retrieve every type that fits, including existing stacks in a full backpack.
        for(int i=0;i<data.size();i++)if(data.amount(i)>0){int room=room(plan.nextInventory,data.id(i));int n=Math.min(room,data.amount(i));if(n>0){Item rune=new Item(data.id(i),n);if(!c.addPlannedOutput(plan,rune))return false;outputs.add(rune);next=next.with(i,data.id(i),data.amount(i)-n);}}
        if(outputs.isEmpty()){p.sendMessage("Make room in your backpack for the runes.");return false;}
        Item replacement=with(item,next);if(worn){plan.nextEquipment[slot]=replacement;if(next.empty()&&c.addPlannedOutput(plan,replacement))plan.nextEquipment[slot]=null;}else plan.nextInventory[slot]=replacement;
        return commit(p,plan,new Item[0],outputs.toArray(new Item[0]));
    }
    static int room(Item[] inventory,int id){boolean empty=false;for(Item item:inventory){if(item==null)empty=true;else if(item.getId()==id&&Native950ItemState.capture(item).isEmpty())return Integer.MAX_VALUE-item.getAmount();}return empty?Integer.MAX_VALUE:0;}
    static boolean commit(Player p,Native950Containers.EquipmentChange plan,Item[] inputs,Item[] outputs){
        if(!live(p)||plan==null||plan.result.moved==0)return false;Object owner=p.getRealChannel(),controller=p.getControlerManager().getControler();
        com.rs.game.WorldTile origin=new com.rs.game.WorldTile(p),destination=p.getNextWorldTile();
        int magic=p.getSkills().getLevel(Skills.MAGIC),runecrafting=p.getSkills().getLevel(Skills.RUNECRAFTING);
        for(Item input:inputs)if(!p.getControlerManager().canDeleteInventoryItem(input.getId(),input.getAmount()))return false;
        for(Item output:outputs)if(!p.getControlerManager().canAddInventoryItem(output.getId(),output.getAmount()))return false;
        if(!live(p)||p.getRealChannel()!=owner||p.getControlerManager().getControler()!=controller||!origin.matches(p)||p.getNextWorldTile()!=destination
                ||magic!=p.getSkills().getLevel(Skills.MAGIC)||runecrafting!=p.getSkills().getLevel(Skills.RUNECRAFTING)||Native950Skilling.containers(p)!=plan.container||plan.commit().moved==0)return false;
        if(com.rs.cache.Cache.STORE!=null&&com.rs.cache.Cache.isFlatReadOnly()){p.getInventory().refresh();p.getPackets().sendUpdateItems(94,p.getEquipment().getItems(),Equipment.SLOT_ARROWS);}return true;
    }
}
