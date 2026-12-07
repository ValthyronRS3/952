package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

/** RS3 crystal hammer: 3,000 strikes; augmented versions use the existing Invention charge pack. */
public final class Native950SmithingHammer {
    public static final int NEW=32640, USED=32641, SEED=32208, FULL=300000, COST=100;
    private static final int[] SPECIAL={NEW,USED,39652,39653,39654,39655,39656,50158,50159,50160};
    private Native950SmithingHammer(){ }
    public static boolean crystal(int id){return id==NEW||id==USED;}
    private static boolean special(int id){for(int candidate:SPECIAL)if(id==candidate)return true;return false;}
    public static boolean handles(int id,String option){return crystal(id)&&"Check charges".equalsIgnoreCase(option);}
    /** Zero is the existing fresh/legacy sentinel; malformed per-instance metadata never refills a tool. */
    static boolean valid(Item item){return item!=null&&item.getAmount()==1&&crystal(item.getId())
            &&Native950ItemState.supported(item)&&item.getInventionData()==null&&item.getChargesData()==null
            &&item.getCharges()>=0&&item.getCharges()<=FULL;}
    /** Wielded specialist tools take precedence over a crystal hammer in the backpack. */
    static Item active(Player p){
        if(p==null)return null;
        Item worn=p.getEquipment()==null?null:p.getEquipment().getItem(Equipment.SLOT_WEAPON);
        if(worn!=null&&special(worn.getId()))return crystal(worn.getId())&&valid(worn)?worn:null;
        if(p.getInventory()!=null)for(Item item:p.getInventory().getItems().getItems())if(valid(item))return item;
        return null;
    }
    static boolean substitutes(Player p,int skill,int tool){
        if(p==null||skill!=Skills.SMITHING||tool!=2347)return false;
        Item worn=p.getEquipment()==null?null:p.getEquipment().getItem(Equipment.SLOT_WEAPON);
        return worn!=null&&special(worn.getId())&&(!crystal(worn.getId())||valid(worn))||active(p)!=null;
    }
    static boolean available(Player p){return p!=null&&(p.getInventory().containsItem(2347,1)||Native950Toolbelt.has(p,2347)||substitutes(p,Skills.SMITHING,2347));}
    /** The paired cache assigns the augmented hammer category0 but its base category3336. */
    static boolean augmentationPair(int base,int target){return base==NEW&&target==39655&&Native950SmithingAssets.item(base)&&Native950SmithingAssets.item(target);}
    static boolean bonus(Player p){
        if(active(p)!=null)return true;
        Item powered=Native950InventionSkillDevices.tool(p,Skills.SMITHING);
        return powered!=null&&powered.getId()==39655;
    }
    static int remaining(Item item){
        if(!valid(item))return 0;
        int stored=item.getCharges();return stored==0?FULL:stored;
    }
    static Item charged(Item source,int left){
        Item item=Native950ItemState.capture(source).materialize(USED,1);
        item.setCharges(left);item.generateUUID();return item;
    }
    public static String description(Item item){
        if(item==null||!crystal(item.getId()))return null;
        if(item.getId()==NEW&&remaining(item)==FULL)return "Your item hasn't been used yet.";
        return "Your item has "+((remaining(item)*100+FULL-1)/FULL)+"% of its charges left.";
    }
    public static void check(Player p,Item item){String text=description(item);if(text!=null)p.sendMessage(text);}
    /** Called only after the ordinary equipment transaction has committed. */
    public static void equipped(Player p){
        Item item=p.getEquipment().getItem(Equipment.SLOT_WEAPON);if(item==null||item.getId()!=NEW||!valid(item))return;
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,charged(item,remaining(item)));
        p.getEquipment().refresh(Equipment.SLOT_WEAPON);
    }
    /** One successful hammer strike, whether or not the double-progress bonus activated. */
    static void strike(Player p){
        Item item=active(p);if(item==null)return;
        int left=remaining(item)-COST;Item next=left<=0?new Item(SEED):charged(item,left);
        if(p.getEquipment().getItem(Equipment.SLOT_WEAPON)==item){
            p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,left<=0?null:next);
            if(left<=0&&!Native950Skilling.giveItem(p,SEED,1))World.addGroundItem(new Item(SEED),new WorldTile(p),p,true,60,0,false);
            p.getEquipment().refresh(Equipment.SLOT_WEAPON);
            if(p.getAppearence()!=null)p.getAppearence().generateAppearenceData();
        }else{
            for(int slot=0;slot<28;slot++)if(p.getInventory().getItem(slot)==item){p.getInventory().getItems().set(slot,next);break;}
            p.getInventory().refresh();
        }
        if(left<=0)p.sendMessage("Your crystal hammer has run out of charges and reverts to a crystal tool seed.");
    }
    static void verifyCacheBindings(){
        for(int id:SPECIAL)if(!Native950SmithingAssets.item(id))throw new IllegalStateException("Changed950 specialist hammer "+id);
        ItemDefinitions fresh=Native950CacheItems.definition(NEW),used=Native950CacheItems.definition(USED);
        if(!"Crystal hammer".equals(fresh.name)||!"Crystal hammer".equals(used.name)||fresh.getCSOpcode(3382,-1)!=USED
                ||used.getCSOpcode(3382,-1)!=SEED||used.getCSOpcode(3385,-1)!=FULL||!"Check charges".equals(used.inventoryOptions[2])
                ||!"Check charges".equals(used.getEquipmentOptions()[1]))throw new IllegalStateException("Changed950 crystal hammer lifecycle");
    }
}
