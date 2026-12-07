package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;

/** Crystal tinderbox: per-item charges, cached actions, and the Prifddinas half-degradation rate. */
public final class Native950FiremakingTinderbox {
    public static final int NEW=32637,USED=32638,SEED=32208,FULL=5600,COST=200;
    private static Object verifiedStore;
    private Native950FiremakingTinderbox() { }
    public static boolean tinderbox(int id){return id==NEW||id==USED;}
    public static boolean handles(int id,String option){return tinderbox(id)&&"Check charges".equalsIgnoreCase(option);}
    static Item active(Player p){Item item=p==null||p.getEquipment()==null?null:p.getEquipment().getItem(Equipment.SLOT_WEAPON);return item!=null&&tinderbox(item.getId())?item:null;}
    static int remaining(Item item){
        if(item==null||!tinderbox(item.getId())||item.getAmount()!=1)return -1;
        try{Native950ItemState.capture(item);}catch(IllegalArgumentException invalid){return -1;}
        // Historical native saves used zero for an uninitialised item, including the used cache id.
        int stored=item.getCharges();return stored==0?FULL:stored>0&&stored<=FULL?stored:-1;
    }
    static Item charged(Item source,int left){
        if(left<1||left>FULL)throw new IllegalArgumentException("Invalid tinderbox charge");
        Item next=Native950ItemState.capture(source).materialize(USED,1);next.setCharges(left);next.generateUUID();return next;
    }
    public static String description(Item item){
        int left=remaining(item);if(left<0)return null;
        return item.getId()==NEW&&left==FULL?"Your item hasn't been used yet.":"Your item has "+((left*100+FULL-1)/FULL)+"% of its charges left.";
    }
    public static void check(Player p,Item item){verifyCacheBindings();String text=description(item);if(text!=null)p.sendMessage(text);}
    /** Equipping marks a new tinderbox used only after the ordinary equipment transaction succeeds. */
    public static void equipped(Player p){
        Item item=active(p);if(item==null||item.getId()!=NEW||remaining(item)<0)return;verifyCacheBindings();
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,charged(item,remaining(item)));p.getEquipment().refresh(Equipment.SLOT_WEAPON);
    }
    static void spend(Player p){
        Item item=active(p);int left=remaining(item);if(left<0)return;verifyCacheBindings();
        left-=Native950CrystalTools.inPrifddinas(p)?COST/2:COST;
        if(left>0)p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,charged(item,left));
        else{
            p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,null);
            if(!Native950Skilling.giveItem(p,SEED,1))World.addGroundItem(new Item(SEED),new WorldTile(p),p,true,60,0,false);
            p.sendMessage("Your crystal tinderbox has run out of charge and reverts to a crystal tool seed.");
        }
        p.getEquipment().refresh(Equipment.SLOT_WEAPON);if(p.getAppearence()!=null)p.getAppearence().generateAppearenceData();
    }
    static synchronized void verifyCacheBindings(){
        if(Cache.STORE!=null&&verifiedStore==Cache.STORE)return;
        for(int id:new int[]{NEW,USED,SEED})if(!Native950FiremakingCatalog.pinned("item",id))throw new IllegalStateException("Changed crystal tinderbox "+id);
        ItemDefinitions a=Native950CacheItems.definition(NEW),b=Native950CacheItems.definition(USED);
        if(!"Crystal tinderbox".equals(a.name)||!"Crystal tinderbox".equals(b.name)||a.getCSOpcode(3382,-1)!=USED||b.getCSOpcode(3382,-1)!=SEED
                ||b.getCSOpcode(3385,-1)!=FULL||!"Check charges".equals(b.inventoryOptions[2])||!"Check charges".equals(b.getEquipmentOptions()[1]))throw new IllegalStateException("Changed crystal tinderbox lifecycle");
        verifiedStore=Cache.STORE;
    }
}
