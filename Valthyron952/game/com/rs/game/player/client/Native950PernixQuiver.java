package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.TemporaryAttributes.Key;
import com.rs.game.player.dialogue.Dialogue;
import java.io.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Two per-instance ammunition stacks, carried by the existing item-state/save/bank machinery.
 * Wiki: Pernix's quiver, Quiver ammo slot 1/2. Each slot holds 20,000 ordinary arrows or bolts.
 * Container plans stage the full inventory and equipment before committing; no separate balance. */
public final class Native950PernixQuiver {
    public static final int NEW=52495,USED=52532,CAPACITY=20000;
    private Native950PernixQuiver(){}
    public static boolean used(int id){return id==USED||id>=52580&&id<=52586;}
    public static boolean quiver(int id){return id==NEW||used(id);}
    /** Immutable and bounded: safe to copy independently through bank, trade and death custody. */
    public static final class Data {
        private final int[] ids,amounts;public final int selected;
        public Data(int first,int firstAmount,int second,int secondAmount,int selected){
            ids=new int[]{first,second};amounts=new int[]{firstAmount,secondAmount};this.selected=selected;
            if(selected<0||selected>1||first>=0&&first==second)throw new IllegalArgumentException("Invalid quiver slots");
            for(int i=0;i<2;i++)if(amounts[i]<0||amounts[i]>CAPACITY||ids[i]<-1||ids[i]>Native950ItemCatalog.MAX_ITEM_ID||(ids[i]<0)!=(amounts[i]==0))throw new IllegalArgumentException("Invalid quiver ammunition");
        }
        public int id(int slot){return ids[slot];}public int amount(int slot){return amounts[slot];}
        Data select(int slot){return new Data(ids[0],amounts[0],ids[1],amounts[1],slot);}
        Data with(int slot,int id,int amount){return slot==0?new Data(amount==0?-1:id,amount,ids[1],amounts[1],selected):new Data(ids[0],amounts[0],amount==0?-1:id,amount,selected);}
        public void write(DataOutputStream out)throws IOException{out.writeByte(selected);for(int i=0;i<2;i++){out.writeInt(ids[i]);out.writeInt(amounts[i]);}}
        public static Data read(DataInputStream in)throws IOException{int selected=in.readUnsignedByte();return new Data(in.readInt(),in.readInt(),in.readInt(),in.readInt(),selected);}
    }
    public static Data data(Item item){Object d=item==null||item.getAttributes()==null?null:item.getAttributes().get(Key.ITEM_QUIVER_DATA);return d instanceof Data?(Data)d:new Data(-1,0,-1,0,0);}
    static Item copyWith(Item item,Data data){
        Item out=Native950ItemState.copy(item);ConcurrentHashMap<Key,Object> attributes=out.getAttributes()==null?new ConcurrentHashMap<Key,Object>():new ConcurrentHashMap<Key,Object>(out.getAttributes());
        attributes.put(Key.ITEM_QUIVER_DATA,data);out.setAttributes(attributes);return out;
    }
    public static boolean equipped(Player p){Item q=p==null?null:p.getEquipment().getItem(Equipment.SLOT_ARROWS);return q!=null&&used(q.getId())&&Native950ItemState.supported(q);}
    private static boolean live(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&!p.isLocked()&&p.getRealChannel()!=null&&p.getRealChannel().isActive();}
    public static String selectRefusal(Player p,int slot){if(!equipped(p))return "Equip a Pernix's quiver to select its ammunition.";return data(p.getEquipment().getItem(Equipment.SLOT_ARROWS)).amount(slot)<1?"That quiver slot is empty.":null;}
    public static boolean select(Player p,int slot){if(slot<0||slot>1||!live(p))return false;String why=selectRefusal(p,slot);if(why!=null){p.sendMessage(why);return false;}
        Item q=p.getEquipment().getItem(Equipment.SLOT_ARROWS);Data d=data(q);if(d.selected==slot)return true;
        Native950Containers c=Native950Skilling.containers(p);if(c==null)return false;Native950Containers.EquipmentChange plan=c.prepareStateCheck();plan.nextEquipment[Equipment.SLOT_ARROWS]=copyWith(q,d.select(slot));
        if(plan.commit().moved==0)return false;refresh(p);return true;
    }
    /** Reads ammunition through the quiver, automatically selecting a compatible arrow/bolt type. */
    public static Item ammunition(Player p,Native950RangedWeapons.Profile hand){
        Item q=p.getEquipment().getItem(Equipment.SLOT_ARROWS);if(q==null||!used(q.getId()))return q;
        if(!Native950ItemState.supported(q))return null;Data d=data(q);int slot=d.selected;
        if(d.amount(slot)<1||!Native950RangedAmmunition.accepts(hand,d.id(slot))){int other=1-slot;if(d.amount(other)<1||!Native950RangedAmmunition.accepts(hand,d.id(other)))return null;
            if(!select(p,other))return null;d=data(p.getEquipment().getItem(Equipment.SLOT_ARROWS));slot=d.selected;}
        return new Item(d.id(slot),d.amount(slot));
    }
    /** The shot has already passed the ordinary weapon/ammunition rules. */
    public static boolean consume(Player p,int expectedId){
        if(!equipped(p))return false;Item q=p.getEquipment().getItem(Equipment.SLOT_ARROWS);Data d=data(q);int slot=d.selected;
        if(d.id(slot)!=expectedId||d.amount(slot)<1)return false;Native950Containers c=Native950Skilling.containers(p);if(c==null)return false;
        Native950Containers.EquipmentChange plan=c.prepareStateCheck();plan.nextEquipment[Equipment.SLOT_ARROWS]=copyWith(q,d.with(slot,expectedId,d.amount(slot)-1));
        if(plan.commit().moved==0)return false;refresh(p);return true;
    }
    public static boolean handlesItem(int id,String option){return id==NEW&&"Unlock".equalsIgnoreCase(option)||used(id)&&"Ammo".equalsIgnoreCase(option);}
    public static boolean handlesEquipment(int id,String option){return used(id)&&("Cycle ammo".equalsIgnoreCase(option)||"Check ammo".equalsIgnoreCase(option)||"Remove ammo".equalsIgnoreCase(option));}
    public static void equipment(Player p,String option){if(!live(p)||!equipped(p))return;Item q=p.getEquipment().getItem(Equipment.SLOT_ARROWS);
        if("Cycle ammo".equalsIgnoreCase(option))select(p,1-data(q).selected);else if("Remove ammo".equalsIgnoreCase(option))menu(p,-1,q,true);else describe(p,q);
    }
    public static void item(Player p,int slot,int id,String option){if(!live(p)||slot<0||slot>=28)return;Item q=p.getInventory().getItem(slot);if(q==null||q.getId()!=id)return;
        if(id==NEW&&"Unlock".equalsIgnoreCase(option)){
            if(!Native950ItemState.supported(q)||!Native950ItemState.capture(q).isEmpty())return;
            Native950Containers c=Native950Skilling.containers(p);if(c==null)return;
            Native950Containers.EquipmentChange plan=c.prepareItemExchange(new int[]{slot},new int[]{id},new int[]{1},new Item[]{copyWith(new Item(USED,1),new Data(-1,0,-1,0,0))});
            if(plan.result.moved==0)return;Object controller=p.getControlerManager().getControler(),owner=p.getRealChannel();
            if(!p.getControlerManager().canDeleteInventoryItem(id,1)||!p.getControlerManager().canAddInventoryItem(USED,1))return;
            if(!live(p)||controller!=p.getControlerManager().getControler()||owner!=p.getRealChannel()||plan.commit().moved==0)return;
            p.getInventory().refresh();p.sendMessage("You unlock the quiver. Use arrows or bolts on it to fill its two slots.");
        }else if(used(id)&&"Ammo".equalsIgnoreCase(option))menu(p,slot,q,false);
    }
    private static void refresh(Player p){p.getPackets().sendUpdateItems(94,p.getEquipment().getItems(),Equipment.SLOT_ARROWS);}
    private static void describe(Player p,Item q){Data d=data(q);for(int i=0;i<2;i++)p.sendMessage("Quiver slot "+(i+1)+(i==d.selected?" (selected)":"")+": "+(d.amount(i)==0?"empty":d.amount(i)+" x "+Native950Production.name(d.id(i)))+".");}
    private static void menu(Player p,int inventorySlot,Item q,boolean worn){
        describe(p,q);final Native950ItemState before=Native950ItemState.capture(q);final Object owner=p.getRealChannel();
        p.getDialogueManager().startDialogue(new Dialogue(){
            public void start(){sendOptionsDialogue("Quiver ammunition", "Remove slot 1", "Remove slot 2", "Cancel");}
            public void run(int face,int component){if(face!=1188||player.getRealChannel()!=owner||player.getDialogueManager().getDialogue()!=this)return;
                int slot=component==OPTION_1?0:component==OPTION_2?1:-1;if(slot>=0){Item current=worn?player.getEquipment().getItem(Equipment.SLOT_ARROWS):player.getInventory().getItem(inventorySlot);
                    if(current==q&&Native950ItemState.supported(q)&&before.equals(Native950ItemState.capture(q)))withdraw(player,inventorySlot,q,slot,worn);}
                end();}
            public void finish(){}
        });
    }
    static boolean withdraw(Player p,int inventorySlot,Item q,int slot,boolean worn){
        if(!live(p)||q==null||!used(q.getId())||!Native950ItemState.supported(q)||slot<0||slot>1)return false;
        Data d=data(q);if(d.amount(slot)==0){p.sendMessage("That quiver slot is empty.");return false;}
        Native950Containers c=Native950Skilling.containers(p);if(c==null)return false;Item ammo=new Item(d.id(slot),d.amount(slot));Item next=copyWith(q,d.with(slot,-1,0));
        Native950Containers.EquipmentChange plan;
        if(worn){if(p.getEquipment().getItem(Equipment.SLOT_ARROWS)!=q)return false;plan=c.prepareItemExchange(new int[0],new int[0],new int[0],new Item[]{ammo});plan.nextEquipment[Equipment.SLOT_ARROWS]=next;}
        else{if(inventorySlot<0||inventorySlot>=28||p.getInventory().getItem(inventorySlot)!=q)return false;plan=c.prepareItemExchange(new int[]{inventorySlot},new int[]{q.getId()},new int[]{1},new Item[]{next,ammo});}
        if(plan.result.moved==0){p.sendMessage("Make room in your backpack for the ammunition.");return false;}
        Object controller=p.getControlerManager().getControler(),owner=p.getRealChannel();if(!p.getControlerManager().canAddInventoryItem(ammo.getId(),ammo.getAmount()))return false;
        if(!worn&&(!p.getControlerManager().canDeleteInventoryItem(q.getId(),1)||!p.getControlerManager().canAddInventoryItem(q.getId(),1)))return false;
        if(!live(p)||controller!=p.getControlerManager().getControler()||owner!=p.getRealChannel()||plan.commit().moved==0)return false;
        p.getInventory().refresh();if(worn)refresh(p);return true;
    }
    public static boolean handlesUse(int first,int second){return used(first)&&ammunition(second)||used(second)&&ammunition(first);}
    private static boolean ammunition(int id){try{return Native950RangedAmmunition.resolve(id)!=null;}catch(IllegalArgumentException noCache){return false;}}
    public static boolean use(Player p,int firstSlot,int first,int secondSlot,int second){
        if(!live(p)||firstSlot<0||firstSlot>=28||secondSlot<0||secondSlot>=28||firstSlot==secondSlot||!handlesUse(first,second))return false;
        int qSlot=used(first)?firstSlot:secondSlot,aSlot=qSlot==firstSlot?secondSlot:firstSlot;
        Item q=p.getInventory().getItem(qSlot),ammo=p.getInventory().getItem(aSlot);
        if(q==null||ammo==null||q.getId()!=(qSlot==firstSlot?first:second)||ammo.getId()!=(aSlot==firstSlot?first:second)||!Native950ItemState.supported(q)||!Native950ItemState.supported(ammo)||!Native950ItemState.capture(ammo).isEmpty())return false;
        Data d=data(q);int slot=d.id(0)==ammo.getId()?0:d.id(1)==ammo.getId()?1:d.amount(0)==0?0:d.amount(1)==0?1:-1;
        if(slot<0){p.sendMessage("Remove a stored ammunition type before adding another.");return false;}
        int count=Math.min(ammo.getAmount(),CAPACITY-d.amount(slot));if(count<1){p.sendMessage("That quiver slot is full (20,000).");return false;}
        Item output=copyWith(q,d.with(slot,ammo.getId(),d.amount(slot)+count));Native950Containers c=Native950Skilling.containers(p);if(c==null)return false;
        Native950Containers.EquipmentChange plan=c.prepareItemExchange(new int[]{qSlot,aSlot},new int[]{q.getId(),ammo.getId()},new int[]{1,count},new Item[]{output});
        if(plan.result.moved==0)return false;Object controller=p.getControlerManager().getControler(),owner=p.getRealChannel();
        if(!p.getControlerManager().canDeleteInventoryItem(ammo.getId(),count)||!p.getControlerManager().canDeleteInventoryItem(q.getId(),1)||!p.getControlerManager().canAddInventoryItem(output.getId(),1))return false;
        if(!live(p)||controller!=p.getControlerManager().getControler()||owner!=p.getRealChannel()||plan.commit().moved==0)return false;
        p.getInventory().refresh();p.sendMessage("You add "+count+" ammunition to quiver slot "+(slot+1)+".");return true;
    }
}
