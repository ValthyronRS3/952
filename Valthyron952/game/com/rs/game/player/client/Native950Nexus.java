package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Packets;
import java.io.*;
import java.util.*;

/** Wiki Deathwarden nexus 37168954: one shared extra-dimensional store per character.
 * Possessing an attuned nexus permits access; dropping/destroying one never destroys the store.
 * The cache's item-category 5631 tooltip reads container 974 through CS13776 -> CS18330. */
public final class Native950Nexus {
    static final int TAG=222, CONTAINER=974;
    static final int[] IDS={55336,55337,55338,55339,55340};
    private static final Object BUSY=new Object(), SENT=new Object();
    private Native950Nexus() { }

    static boolean nexus(int id) { return id==56142 || id==56143 || id==59360; }
    static int cacheOption(int operation) {int option=Native950InventoryMenu.ordinaryCacheOption(operation);return option==1?2:option==2?1:option;}
    static int index(int id) { return id>=55336&&id<=55340?id-55336:-1; }
    static boolean ordinary(Item item) {
        return item!=null && item.getAmount()>0 && Native950ItemState.supported(item)
                && Native950ItemState.capture(item).isEmpty();
    }
    static boolean accessible(Player p) {
        if(p==null || !p.isNative950())return false;
        Item worn=p.getEquipment().getItem(Equipment.SLOT_ARROWS);
        if(ordinary(worn)&&worn.getAmount()==1&&nexus(worn.getId()))return true;
        for(Item item:p.getInventory().items.getItems())
            if(ordinary(item)&&item.getAmount()==1&&nexus(item.getId()))return true;
        return false;
    }
    static int[] decode(byte[] bytes) {
        int[] counts=new int[5];if(bytes==null)return counts;
        if(bytes.length!=21 || bytes[0]!=1)throw new IllegalArgumentException("Invalid nexus custody");
        try(DataInputStream in=new DataInputStream(new ByteArrayInputStream(bytes))) {
            in.readUnsignedByte();for(int i=0;i<5;i++){counts[i]=in.readInt();if(counts[i]<0)throw new IllegalArgumentException("Negative nexus contents");}
        }catch(IOException e){throw new IllegalArgumentException("Invalid nexus custody",e);}
        return counts;
    }
    static byte[] encode(int[] counts) {
        if(counts==null||counts.length!=5)throw new IllegalArgumentException("Invalid nexus slots");
        try(ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(bytes)) {
            out.writeByte(1);for(int n:counts){if(n<0)throw new IllegalArgumentException("Negative nexus contents");out.writeInt(n);}return bytes.toByteArray();
        }catch(IOException e){throw new IllegalStateException(e);}
    }
    static boolean validSaved(byte[] bytes) {try{decode(bytes);return true;}catch(IllegalArgumentException e){return false;}}
    static int[] contents(Player p) {return decode(Native950FeatureState.stored(p).get(TAG));}
    static long stored(Player p,int id) {int i=index(id);return i>=0&&accessible(p)?contents(p)[i]:0;}
    static long held(Player p,int id) {
        long count=stored(p,id);if(p!=null)for(Item item:p.getInventory().items.getItems())if(ordinary(item)&&item.getId()==id)count+=item.getAmount();return count;
    }
    public static void verify() {if(Cache.STORE!=null&&Cache.isFlatReadOnly())Native950QuestPinFile.verify("/native950/nexus-950.properties");}
    static void tick(Player p) {
        if(p==null||!p.isNative950()||p.getRealChannel()==null||!p.getRealChannel().isActive()||Cache.STORE==null||!Cache.isFlatReadOnly())return;
        byte[] bytes=Native950FeatureState.stored(p).get(TAG);Object previous=p.getTemporaryAttributtes().get(SENT);
        byte[] display=bytes==null?new byte[0]:bytes;
        if(previous instanceof byte[]&&Arrays.equals((byte[])previous,display))return;
        verify();int[] ids=IDS.clone(),counts=decode(bytes);for(int i=0;i<5;i++)if(counts[i]==0)ids[i]=-1;
        p.getRealChannel().write(Native950Packets.inventoryFull(CONTAINER,false,ids,counts));
        p.getTemporaryAttributtes().put(SENT,display.clone());
    }
    static boolean handles(int id,String option) {
        return nexus(id)&&("Fill".equalsIgnoreCase(option)||"Check contents".equalsIgnoreCase(option)||"Retrieve contents".equalsIgnoreCase(option));
    }
    static void action(Player p,int slot,int id,boolean worn,String option) {
        Item selected=slot<0||slot>=(worn?Native950Containers.EQUIPMENT_SIZE:28)?null:worn?p.getEquipment().getItem(slot):p.getInventory().getItem(slot);
        if(!ordinary(selected)||selected.getId()!=id||!nexus(id)||selected.getAmount()!=1||!Native950RunePouches.live(p))return;
        verify();
        if("Fill".equalsIgnoreCase(option))fill(p,-1);
        else if("Retrieve contents".equalsIgnoreCase(option))withdraw(p);
        else if("Check contents".equalsIgnoreCase(option)) {
            int[] counts=contents(p);boolean empty=true;for(int n:counts)empty&=n==0;
            p.sendMessage(empty?"Your nexus is empty.":"Your nexus contains:");
            for(int i=0;i<5;i++)if(counts[i]>0)p.sendMessage("- "+counts[i]+" x "+Native950Production.name(IDS[i]));
        }
    }
    static boolean handlesUse(int a,int b) {return nexus(a)&&index(b)>=0||nexus(b)&&index(a)>=0;}
    static boolean use(Player p,int aSlot,int a,int bSlot,int b) {
        if(!handlesUse(a,b)||aSlot<0||aSlot>=28||bSlot<0||bSlot>=28||aSlot==bSlot)return false;
        Item first=p.getInventory().getItem(aSlot),second=p.getInventory().getItem(bSlot);
        if(!ordinary(first)||!ordinary(second)||first.getId()!=a||second.getId()!=b)return false;
        return fill(p,nexus(a)?bSlot:aSlot);
    }
    static boolean fill(Player p,int onlySlot) {
        if(!Native950RunePouches.live(p)||!accessible(p)||p.getTemporaryAttributtes().containsKey(BUSY))return false;
        Native950Containers c=Native950Skilling.containers(p);if(c==null)return false;
        Native950FeatureState before=Native950FeatureState.stored(p);int[] counts=decode(before.get(TAG));
        Native950Containers.EquipmentChange plan=c.prepareStateCheck();List<Item> inputs=new ArrayList<>();
        for(int slot=0;slot<28;slot++) {
            if(onlySlot>=0&&slot!=onlySlot)continue;Item item=plan.nextInventory[slot];if(!ordinary(item))continue;
            int i=index(item.getId());if(i<0)continue;int moved=Math.min(item.getAmount(),Integer.MAX_VALUE-counts[i]);if(moved==0)continue;
            counts[i]+=moved;inputs.add(new Item(item.getId(),moved));plan.nextInventory[slot]=moved==item.getAmount()?null:new Item(item.getId(),item.getAmount()-moved);
        }
        if(inputs.isEmpty()){p.sendMessage("You have no valid items with space to add to your nexus.");return false;}
        if(!commit(p,plan,before,counts,inputs.toArray(new Item[0]),new Item[0]))return false;
        p.sendMessage("You fill your nexus from your inventory.");return true;
    }
    static boolean withdraw(Player p) {
        if(!Native950RunePouches.live(p)||!accessible(p)||p.getTemporaryAttributtes().containsKey(BUSY))return false;
        Native950Containers c=Native950Skilling.containers(p);if(c==null)return false;
        Native950FeatureState before=Native950FeatureState.stored(p);int[] counts=decode(before.get(TAG));
        Native950Containers.EquipmentChange plan=c.prepareStateCheck();List<Item> outputs=new ArrayList<>();
        for(int i=0;i<5;i++) {
            int amount=Math.min(counts[i],Native950RunePouches.room(plan.nextInventory,IDS[i]));if(amount==0)continue;
            Item item=new Item(IDS[i],amount);if(!c.addPlannedOutput(plan,item))return false;counts[i]-=amount;outputs.add(item);
        }
        if(outputs.isEmpty()){p.sendMessage("Your nexus is empty, or your backpack cannot hold its contents.");return false;}
        if(!commit(p,plan,before,counts,new Item[0],outputs.toArray(new Item[0])))return false;
        p.sendMessage("You retrieve the contents of your nexus.");return true;
    }
    static boolean uses(Player p,Item[] consumed) {
        if(p==null||consumed==null||!accessible(p))return false;
        int[] counts=contents(p);for(Item item:consumed)if(item!=null&&index(item.getId())>=0&&counts[index(item.getId())]>0)return true;return false;
    }
    static final class Cost {
        final Native950FeatureState before;final int[] next;final Native950Containers.EquipmentChange plan;
        Cost(Native950FeatureState before,int[] next,Native950Containers.EquipmentChange plan){this.before=before;this.next=next;this.plan=plan;}
    }
    static Cost cost(Player p,Item[] consumed,Item[] produced) {
        if(p==null||!accessible(p)||consumed==null||produced==null)return null;
        Native950FeatureState before=Native950FeatureState.stored(p);int[] next=decode(before.get(TAG));List<Item> loose=new ArrayList<>();
        for(Item item:consumed) {
            if(!ordinary(item))return null;int amount=item.getAmount(),i=index(item.getId());
            if(i>=0){int take=Math.min(amount,next[i]);next[i]-=take;amount-=take;}
            if(amount>0)loose.add(new Item(item.getId(),amount));
        }
        Native950Containers.EquipmentChange plan=Native950RunePouchCosts.plan(p,loose.toArray(new Item[0]),produced);
        return plan==null?null:new Cost(before,next,plan);
    }
    static boolean canExchange(Player p,Item[] consumed,Item[] produced) {return cost(p,consumed,produced)!=null;}
    static boolean exchange(Player p,Item[] consumed,Item[] produced) {
        Cost cost=cost(p,consumed,produced);return cost!=null&&commit(p,cost.plan,cost.before,cost.next,consumed,produced);
    }
    static boolean commit(Player p,Native950Containers.EquipmentChange plan,Native950FeatureState before,int[] next,Item[] inputs,Item[] outputs) {
        return commit(p,plan,before,next,inputs,outputs,()->true);
    }
    static boolean commit(Player p,Native950Containers.EquipmentChange plan,Native950FeatureState before,int[] next,Item[] inputs,Item[] outputs,java.util.function.BooleanSupplier stillAvailable) {
        return commit(p,plan,before,next,inputs,outputs,stillAvailable,()->{});
    }
    static boolean commit(Player p,Native950Containers.EquipmentChange plan,Native950FeatureState before,int[] next,Item[] inputs,Item[] outputs,java.util.function.BooleanSupplier stillAvailable,Runnable complete) {
        if(!Native950RunePouches.live(p)||!accessible(p)||plan==null||p.getTemporaryAttributtes().containsKey(BUSY))return false;
        verify();byte[] encoded=encode(next);before.with(TAG,encoded); // Validate save capacity before either resource store changes.
        int magic=p.getSkills().getLevel(com.rs.game.player.Skills.MAGIC),necro=p.getSkills().getLevel(com.rs.game.player.Skills.NECROMANCY);
        Object channel=p.getRealChannel(),controller=p.getControlerManager().getControler();WorldTile origin=new WorldTile(p),destination=p.getNextWorldTile();
        p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);
        try {
            for(Item item:inputs)if(!p.getControlerManager().canDeleteInventoryItem(item.getId(),item.getAmount()))return false;
            for(Item item:outputs)if(!p.getControlerManager().canAddInventoryItem(item.getId(),item.getAmount()))return false;
            if(!Native950RunePouches.live(p)||!accessible(p)||p.getRealChannel()!=channel||p.getControlerManager().getControler()!=controller
                    ||!origin.matches(p)||p.getNextWorldTile()!=destination||Native950Skilling.containers(p)!=plan.container
                    ||Native950FeatureState.stored(p)!=before||magic!=p.getSkills().getLevel(com.rs.game.player.Skills.MAGIC)
                    ||necro!=p.getSkills().getLevel(com.rs.game.player.Skills.NECROMANCY)||!stillAvailable.getAsBoolean()||plan.commit().moved==0)return false;
            Native950FeatureState.put(p,TAG,encoded);complete.run();tick(p);
            if(Cache.STORE!=null&&Cache.isFlatReadOnly())p.getInventory().refresh();
            return true;
        }finally{p.getTemporaryAttributtes().remove(BUSY);}
    }
}
