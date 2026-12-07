package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import java.util.function.IntSupplier;

/** Crystal chisel's ordinary gem duplication and per-instance charge lifecycle (RS3 Wiki, 30 Sep 2026). */
public final class Native950CraftingChisel {
    public static final int NEW=32642, USED=32643, SEED=32208, FULL=5600, COST=200;
    private static final int[][] GEMS={{1625,1609},{1627,1611},{1629,1613},{1623,1607},{1621,1605},{1619,1603},{1617,1601},{1631,1615}};
    static IntSupplier rolls=()->com.rs.utils.Utils.random(10000);
    private Native950CraftingChisel(){ }
    public static boolean chisel(int id){return id==NEW||id==USED;}
    public static boolean handles(int id,String option){return chisel(id)&&"Check charges".equalsIgnoreCase(option);}
    static boolean alias(int tool,int id){return tool==1755&&chisel(id);}
    static boolean substitutes(Player p,int tool){return tool==1755&&active(p)!=null;}
    /** Zero is the existing fresh/legacy sentinel; malformed per-instance metadata never refills a tool. */
    static boolean valid(Item item){return item!=null&&item.getAmount()==1&&chisel(item.getId())
            &&Native950ItemState.supported(item)&&item.getInventionData()==null&&item.getChargesData()==null
            &&item.getCharges()>=0&&item.getCharges()<=FULL;}
    static Item active(Player p){
        if(p==null)return null;Item worn=p.getEquipment()==null?null:p.getEquipment().getItem(Equipment.SLOT_WEAPON);
        if(valid(worn))return worn;
        if(p.getInventory()!=null)for(Item item:p.getInventory().getItems().getItems())if(valid(item))return item;
        return null;
    }
    static int remaining(Item item){if(!valid(item))return 0;int stored=item.getCharges();return stored==0?FULL:stored;}
    static Item charged(Item source,int left){Item item=Native950ItemState.capture(source).materialize(USED,1);item.setCharges(left);item.generateUUID();return item;}
    public static String description(Item item){
        if(item==null||!chisel(item.getId()))return null;
        return item.getId()==NEW&&remaining(item)==FULL?"Your item hasn't been used yet.":"Your item has "+((remaining(item)*100+FULL-1)/FULL)+"% of its charges left.";
    }
    public static void check(Player p,Item item){String text=description(item);if(text!=null)p.sendMessage(text);}
    public static void equipped(Player p){
        Item item=p.getEquipment().getItem(Equipment.SLOT_WEAPON);if(item==null||item.getId()!=NEW||!valid(item))return;
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,charged(item,remaining(item)));p.getEquipment().refresh(Equipment.SLOT_WEAPON);
    }
    static int gem(Native950Production.Recipe recipe){
        if(recipe==null||!recipe.label.startsWith("Cut gem:"))return -1;
        Item[] inputs=recipe.consumed(),outputs=recipe.produced();if(inputs.length!=1||outputs.length!=1||inputs[0].getAmount()!=1||outputs[0].getAmount()!=1)return -1;
        for(int[] row:GEMS)if(row[0]==inputs[0].getId()&&row[1]==outputs[0].getId())return row[1];return -1;
    }
    /** Only the first successful cut can proc; Crafting cape's bulk follow-up does not call this. */
    static void completed(Player p,Native950Production.Recipe recipe){
        int gem=gem(recipe);if(gem<0||active(p)==null||rolls.getAsInt()>=200)return;
        if(!Native950Skilling.giveItem(p,gem,1))Native950CookingBoosts.bankOrDrop(p,gem);
        spend(p);p.sendFilteredMessage("Your crystal chisel produces an extra "+Native950Production.name(gem).toLowerCase(java.util.Locale.ROOT)+".");
    }
    static void spend(Player p){
        Item item=active(p);if(item==null)return;int left=remaining(item)-(Native950CrystalTools.inPrifddinas(p)?COST/2:COST);Item next=left<=0?new Item(SEED):charged(item,left);
        if(p.getEquipment().getItem(Equipment.SLOT_WEAPON)==item){
            p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,left<=0?null:next);
            if(left<=0&&!Native950Skilling.giveItem(p,SEED,1))World.addGroundItem(new Item(SEED),new WorldTile(p),p,true,60,0,false);
            p.getEquipment().refresh(Equipment.SLOT_WEAPON);if(p.getAppearence()!=null)p.getAppearence().generateAppearenceData();
        }else{
            for(int slot=0;slot<28;slot++)if(p.getInventory().getItem(slot)==item){p.getInventory().getItems().set(slot,next);break;}p.getInventory().refresh();
        }
        if(left<=0)p.sendMessage("Your crystal chisel has run out of charges and reverts to a crystal tool seed.");
    }
    static void verifyCacheBindings(){
        for(int id:new int[]{NEW,USED,SEED})if(!Native950CraftingAssets.item(id))throw new IllegalStateException("Changed950 crystal chisel "+id);
        ItemDefinitions fresh=Native950CacheItems.definition(NEW),used=Native950CacheItems.definition(USED);
        if(!"Crystal chisel".equals(fresh.name)||!"Crystal chisel".equals(used.name)||fresh.getCSOpcode(3382,-1)!=USED
                ||used.getCSOpcode(3382,-1)!=SEED||used.getCSOpcode(3385,-1)!=FULL||!"Check charges".equals(used.inventoryOptions[2])
                ||!"Check charges".equals(used.getEquipmentOptions()[1]))throw new IllegalStateException("Changed950 crystal chisel lifecycle");
    }
}
