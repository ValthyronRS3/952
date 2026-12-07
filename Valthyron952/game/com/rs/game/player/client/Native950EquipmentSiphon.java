package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BooleanSupplier;

/** Item-on-item siphoning; one selected item exchange retains UUID, charges and gizmos.
 * Rules: https://runescape.wiki/w/Equipment_siphon and https://runescape.wiki/w/Equipment_level */
public final class Native950EquipmentSiphon {
    public static final int SIPHON=36730,CRYSTAL_SIPHON=38872;
    /** Wiki Crystal tool siphon: augmented crystal pickaxe/hatchet/mattock/fishing rod/hammer/tinderbox, siphoned as tier 90. */
    static final int[] CRYSTAL_TOOLS={32646,32645,49571,35719,32640,32637};
    public static boolean isSiphon(int id){return id==SIPHON||id==CRYSTAL_SIPHON;}
    static boolean crystalTool(Item item){if(item==null||item.getInventionData()==null)return false;int base=item.getInventionData().getOriginalItemId();for(int id:CRYSTAL_TOOLS)if(id==base)return true;return false;}
    private Native950EquipmentSiphon() { }
    static double experience(int level,int tier) {
        if(level<4||level>20||tier<1||tier>120)return 0;
        int[] xp={0,0,9000,27000,54000,108000,144000,198000,270000,378000,540000};
        return Math.floor(xp[Math.min(10,level-2)]*(3*(tier<60?70:tier)-40)/200.0);
    }
    static boolean consumes(int level,double roll) {
        if(level<4||level>20||!Double.isFinite(roll)||roll<0||roll>=1)throw new IllegalArgumentException("Invalid siphon roll");
        return level<13||level<16&&roll<.5;
    }
    private static String refusal(Player p,Item item) {return refusal(p,item,SIPHON);}
    private static String refusal(Player p,Item item,int siphonId) {
        if(!Native950InventionItems.ready(p)||p.isDead()||p.isLocked())return "You cannot siphon equipment right now.";
        // Blueprint ids are DB column 0: equipment siphon 69, crystal tool siphon 95 (72 is the lightbulb hat).
        if(siphonId==CRYSTAL_SIPHON){if(!Native950InventionDiscovery.discoveredId(p,95)||p.getSkills().getLevel(Skills.INVENTION)<54)return "Discover the crystal tool siphon and reach level 54 Invention first.";
            if(!crystalTool(item))return "The crystal tool siphon only works on augmented crystal tools.";}
        else if(!Native950InventionDiscovery.discoveredId(p,69)||p.getSkills().getLevel(Skills.INVENTION)<27)
            return "Discover the equipment siphon and reach level 27 Invention first.";
        if(item==null||item.getAmount()!=1||Native950InventionItems.kind(item.getId())==0
                ||item.getInventionData()==null||!Native950ItemState.supported(item)
                ||item.getInventionData().getOriginalItemId()!=Native950CacheItems.definition(item.getId()).getCSOpcode(5525,0))
            return "You can only siphon supported augmented equipment.";
        if(Native950InternalArmour.depleted(item))return "Recharge this armour before siphoning it.";
        if(Native950ChargePack.itemLevel(p,item)<4)return "Items below level 4 cannot be siphoned.";
        return null;
    }
    static int tier(Item item) {
        com.rs.cache.loaders.ItemDefinitions d=Native950CacheItems.definition(item.getId());
        return d.getCSOpcode(5679,d.getCSOpcode(750,0));
    }
    public static void use(Player p,int aSlot,int aId,int bSlot,int bId) {
        if(aSlot<0||aSlot>=28||bSlot<0||bSlot>=28||aSlot==bSlot)return;
        int source=isSiphon(aId)?aSlot:isSiphon(bId)?bSlot:-1,target=source==aSlot?bSlot:aSlot;
        if(source<0)return;
        Item siphon=p.getInventory().getItem(source),item=p.getInventory().getItem(target);
        if(siphon==null||!isSiphon(siphon.getId())||item==null||item.getId()!=(target==aSlot?aId:bId))return;
        int siphonId=siphon.getId();
        String why=refusal(p,item,siphonId);if(why!=null){p.sendMessage(why);return;}
        Native950ItemState before=Native950ItemState.capture(item);int amount=siphon.getAmount();
        int level=Native950ChargePack.itemLevel(p,item);double xp=experience(level,siphonId==CRYSTAL_SIPHON?90:tier(item));
        if(xp<=0){p.sendMessage("This equipment's siphoning tier is unavailable.");return;}
        BooleanSupplier claim=()->p.getInventory().getItem(source)==siphon&&siphon.getAmount()==amount
                &&p.getInventory().getItem(target)==item&&Native950ItemState.supported(item)
                &&before.equals(Native950ItemState.capture(item))&&Native950ChargePack.itemLevel(p,item)==level;
        Native950InventionConfirmUi.open(p,source,target,"Siphon equipment",
            "Are you sure you want to siphon your item?<br><br>It is currently level <col=ffffff>"+level+"</col>.<br><br>You will gain <col=ffffff>"+(long)xp+"</col> base Invention XP.<br><br>The item's experience will be reset. Its augmentation and gizmos will be preserved.","SIPHON",claim,
            current->siphon(p,source,target,current,ThreadLocalRandom.current().nextDouble(),siphonId));
    }
    static boolean siphon(Player p,int source,int target,BooleanSupplier claim,double roll) {return siphon(p,source,target,claim,roll,SIPHON);}
    static boolean siphon(Player p,int source,int target,BooleanSupplier claim,double roll,int siphonId) {
        if(source<0||source>=28||target<0||target>=28||source==target||!claim.getAsBoolean())return false;
        Item siphon=p.getInventory().getItem(source),item=p.getInventory().getItem(target);
        if(siphon==null||siphon.getId()!=siphonId||!isSiphon(siphonId)||siphon.getAmount()<1||!Native950ItemState.supported(siphon)
                ||!Native950ItemState.capture(siphon).isEmpty()||refusal(p,item,siphonId)!=null)return false;
        int level=Native950ChargePack.itemLevel(p,item);double xp=experience(level,siphonId==CRYSTAL_SIPHON?90:tier(item));if(xp<=0)return false;
        Native950ItemState before=Native950ItemState.capture(item);int count=siphon.getAmount();
        boolean consume=consumes(level,roll);Item output=Native950ItemState.copy(item);output.getInventionData().setXp(0);
        BooleanSupplier unchanged=()->claim.getAsBoolean()&&p.getInventory().getItem(source)==siphon
                &&siphon.getAmount()==count&&p.getInventory().getItem(target)==item&&Native950ItemState.supported(item)
                &&before.equals(Native950ItemState.capture(item))&&refusal(p,item,siphonId)==null&&Native950ChargePack.itemLevel(p,item)==level;
        // Include the siphon in the transaction even when it is saved; callbacks cannot replace it.
        Item[] outputs=consume?new Item[]{output}:new Item[]{output,new Item(siphonId)};
        if(!Native950InventionItems.exchange(p,new int[]{target,source},new int[]{item.getId(),siphonId},new int[]{1,1},outputs,unchanged))return false;
        p.getSkills().addXp(Skills.INVENTION,xp);Native950SkillingPets.experience(p,Skills.INVENTION,xp);
        p.getInventory().refresh();p.sendMessage("You siphon the equipment for "+(long)xp+" base Invention XP. Its item XP is reset; its gizmos are preserved."+(consume?"":" Your siphon was saved."));
        return true;
    }
}
