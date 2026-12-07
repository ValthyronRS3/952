package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;

/** Crystal knife identity/charge lifecycle. RS3 Wiki Crystal knife + transcript, read 30 September 2026 UTC. */
public final class Native950FletchingKnife {
    public static final int NEW=32635, USED=32636, SEED=32208, FULL=5600, COST=200;
    private Native950FletchingKnife(){ }
    public static boolean knife(int id){return id==NEW||id==USED;}
    public static boolean handles(int id,String option){return knife(id)&&"Check charges".equalsIgnoreCase(option);}
    /** Zero is the existing fresh/legacy sentinel; malformed per-instance metadata never refills a tool. */
    static boolean valid(Item item){return item!=null&&item.getAmount()==1&&knife(item.getId())
            &&Native950ItemState.supported(item)&&item.getInventionData()==null&&item.getChargesData()==null
            &&item.getCharges()>=0&&item.getCharges()<=FULL;}
    /** The wielded knife is used first; otherwise use the first carried knife. */
    static Item active(Player p){
        if(p==null)return null;
        Item worn=p.getEquipment()==null?null:p.getEquipment().getItem(Equipment.SLOT_WEAPON);
        if(valid(worn))return worn;
        if(p.getInventory()!=null)for(Item item:p.getInventory().getItems().getItems())if(valid(item))return item;
        return null;
    }
    private static int legacyUsed(Player p){return (p.getNative950FletchingUnlocks()>>1)&0x3F;}
    private static void clearLegacy(Player p){p.setNative950FletchingUnlocks(p.getNative950FletchingUnlocks()&~(0x3F<<1));}
    /** Old saves carried one player-wide count. Bind it to the active knife on its first use/wield. */
    static int remaining(Player p,Item item){
        if(!valid(item))return 0;
        int stored=item.getCharges();
        if(stored>0&&stored<=FULL)return stored;
        int legacy=item==active(p)?legacyUsed(p):0;
        return FULL-(legacy<56?legacy:0)*100;
    }
    static int chargesUsed(Player p){Item item=active(p);return item==null?legacyUsed(p):(FULL-remaining(p,item))/100;}
    static Item charged(Item source,int left){
        Item item=Native950ItemState.capture(source).materialize(USED,1);
        item.setCharges(left);item.generateUUID();return item;
    }
    public static String description(Player p,Item item){
        if(item==null||!knife(item.getId()))return null;
        int left=remaining(p,item);
        if(item.getId()==NEW&&left==FULL)return "Your item hasn't been used yet.";
        return "Your item has "+((left*100+FULL-1)/FULL)+"% of its charges left.";
    }
    public static void check(Player p,Item item){String text=description(p,item);if(text!=null)p.sendMessage(text);}
    /** Called only after a successful equipment transaction; an unwielded new knife stays untouched. */
    public static void equipped(Player p){
        Item item=p.getEquipment().getItem(Equipment.SLOT_WEAPON);
        if(item==null||item.getId()!=NEW||!valid(item))return;
        Item used=charged(item,remaining(p,item));
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,used);clearLegacy(p);
        p.getEquipment().refresh(Equipment.SLOT_WEAPON);
        p.sendMessage("Your crystal knife has degraded and is untradeable in this state."); // SKILLS15 fletching: Transcript:Crystal knife "Wield when new"
    }
    /** A successful bonus consumes two charges, or one in Prifddinas. Item-state banking/saves keep each knife independent. */
    static void spend(Player p){
        Item item=active(p);if(item==null)return;
        int left=remaining(p,item)-(Native950CrystalTools.inPrifddinas(p)?COST/2:COST);
        Item next=left<=0?new Item(SEED):charged(item,left);
        boolean equipped=p.getEquipment().getItem(Equipment.SLOT_WEAPON)==item;
        if(equipped){
            p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,left<=0?null:next);
            if(left<=0&&!Native950Skilling.giveItem(p,SEED,1))World.addGroundItem(new Item(SEED),new WorldTile(p),p,true,60,0,false);
            p.getEquipment().refresh(Equipment.SLOT_WEAPON);
            if(p.getAppearence()!=null)p.getAppearence().generateAppearenceData();
        }else{
            for(int slot=0;slot<28;slot++)if(p.getInventory().getItem(slot)==item){p.getInventory().getItems().set(slot,next);break;}
            p.getInventory().refresh();
        }
        clearLegacy(p);
        if(left<=0)p.sendMessage("Your crystal knife has fully degraded and reverts to crystal seed."); // SKILLS15 fletching: Transcript:Crystal knife "Degrading fully"
    }
    public static void verifyCacheBindings(){
        ItemDefinitions fresh=Native950CacheItems.definition(NEW),used=Native950CacheItems.definition(USED),seed=Native950CacheItems.definition(SEED);
        if(fresh==null||used==null||seed==null||!"Crystal knife".equals(fresh.name)||!"Crystal knife".equals(used.name)
                ||!"Crystal tool seed".equals(seed.name)||fresh.getCSOpcode(3382,-1)!=USED||used.getCSOpcode(3382,-1)!=SEED
                ||used.getCSOpcode(3385,-1)!=FULL||!"Check charges".equals(used.inventoryOptions[2])
                ||!"Check charges".equals(used.getEquipmentOptions()[1]))throw new IllegalStateException("Changed 950 crystal knife identities/charges/options");
    }
}