package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.TemporaryAttributes.Key;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.concurrent.ConcurrentHashMap;

/** Wiki Swordfish gloves/Shark gloves: 100 Fishing XP per matching catch, for 1,000 catches. */
public final class Native950FishingGloves {
    public static final int SWORDFISH=12860, SHARK=12861, FULL=1000;
    private static final int[] IDS={SWORDFISH,SHARK};
    private static final String[] NAMES={"Swordfish gloves","Shark gloves"};
    private static final String[] PINS={"35331d33db3ee3fc7981c5b4e041f92380a2a13f9cfb9e8685128d2abc58c9c1",
            "b587936207a50207b6f61a2d0ccb0a3c5b341e71c4981c840db616140b6dccef"};
    private static Object verified;
    private Native950FishingGloves(){ }
    public static boolean handles(int id,String option){return (id==SWORDFISH||id==SHARK)&&"Inspect".equalsIgnoreCase(option);}
    static int remaining(Item item){
        if(item==null||(item.getId()!=SWORDFISH&&item.getId()!=SHARK)||item.getAmount()!=1)return -1;
        int left=item.getCharges();if(left<0||left>FULL)return -1;
        try{
            if(item.getAttributes()!=null)for(Key key:item.getAttributes().keySet())if(key!=Key.ITEM_UUID)return -1;
            Native950ItemState.capture(item);
        }catch(IllegalArgumentException|ClassCastException invalid){return -1;}
        // Unmodified historical/new items have zero stored charges; exhausted gloves are removed immediately.
        return left==0?FULL:left;
    }
    public static void inspect(Player p,Item item){
        if(p==null||!p.isNative950()||item==null||!handles(item.getId(),"Inspect"))return;
        verify();int left=remaining(item);
        p.sendMessage(left<0?"Your fishing gloves' charges could not be read.":"Your "+ItemDefinitions.getItemDefinitions(item.getId()).name.toLowerCase(java.util.Locale.ROOT)+" have "+left+" charges remaining.");
    }
    /** Called only after an XP-bearing catch commits. No charge is spent for a failed or resource-only catch. */
    static double caught(Player p,int fish){
        int id=fish==371?SWORDFISH:fish==383?SHARK:-1;
        if(id<0||p==null||!p.isNative950()||p.isDead()||p.hasFinished()||p.getEquipment()==null)return 0;
        Item item=p.getEquipment().getItem(Equipment.SLOT_HANDS);
        if(item==null||item.getId()!=id||p.getSkills().getXp(Skills.FISHING)<Skills.getXPForLevel(Skills.FISHING,id==SWORDFISH?65:90))return 0;
        verify();int left=remaining(item);Native950Containers containers=Native950Skilling.containers(p);
        if(left<1||containers==null)return 0;
        Native950Containers.EquipmentChange change=containers.prepareStateCheck();
        if(left==1)change.nextEquipment[Equipment.SLOT_HANDS]=null;
        else{
            Item next=new Item(id,1,left-1);
            if(item.getAttributes()!=null)next.setAttributes(new ConcurrentHashMap<Key,Object>(item.getAttributes()));
            else next.generateUUID();
            change.nextEquipment[Equipment.SLOT_HANDS]=next;
        }
        if(change.commit().moved==0)return 0;
        p.getEquipment().refresh(Equipment.SLOT_HANDS);
        if(left==1){p.getAppearence().generateAppearenceData();p.sendMessage("The charges in your gloves have been used up and they crumble to dust.");}
        return 100;
    }
    static synchronized void verify(){
        if(verified==Cache.STORE&&verified!=null)return;
        if(Cache.STORE==null||!Cache.isFlatReadOnly())throw new IllegalStateException("Fishing gloves require the paired cache");
        try{
            for(int i=0;i<IDS.length;i++){
                byte[] bytes=Cache.STORE.getIndexes()[19].getFile(IDS[i]>>>8,IDS[i]&255);
                StringBuilder hash=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(bytes))hash.append(String.format("%02x",b&255));
                ItemDefinitions d=ItemDefinitions.getItemDefinitions(IDS[i]);
                if(!PINS[i].equals(hash.toString())||!NAMES[i].equals(d.name)||d.getEquipSlot()!=Equipment.SLOT_HANDS
                        ||!Arrays.asList(d.inventoryOptions).contains("Inspect")||!Arrays.asList(d.getEquipmentOptions()).contains("Inspect"))
                    throw new IllegalStateException("Changed Fishing gloves "+IDS[i]);
            }
            verified=Cache.STORE;
        }catch(RuntimeException e){throw e;}catch(Exception e){throw new IllegalStateException("Fishing gloves cache",e);}
    }
}
