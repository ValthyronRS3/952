package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.ChargesManagerNew.ChargesData;

/** Current Staff of light37045766/template36751133 and Staff of darkness37021251.
 * This owns the weapon's complete-bill saving, not the robes' separate catalytic-rune proc. */
final class Native950StaffRuneSaving {
    private Native950StaffRuneSaving() { }

    /** Capture once with the accepted spell bill; later equipment changes cannot rewrite that cast. */
    static double chance(Player p) {
        if(p==null||!p.isNative950()||p.getEquipment()==null||Cache.STORE==null||!Cache.isFlatReadOnly())return 0;
        Item item=p.getEquipment().getItem(Equipment.SLOT_WEAPON);if(item==null)return 0;
        int id=item.getId();boolean light=id==15486||id==22207||id==22209||id==22211||id==22213||id==36627;
        if(!light&&id!=34155&&id!=36629)return 0;
        verify();ItemDefinitions d=worn(p,item,Equipment.SLOT_WEAPON);if(d==null)return 0;
        if(p.getEquipment().hasTwoHandedWeapon()&&p.getEquipment().getItem(Equipment.SLOT_SHIELD)!=null)return 0;
        if(d.getCSOpcode(5524,0)>0) {
            if(item.getInventionData()==null||item.getInventionData().getOriginalItemId()!=d.getCSOpcode(5525,-1)
                    ||item.getChargesData()!=null||!Native950ChargePack.powered(p,item))return 0;
        } else {
            if(item.getInventionData()!=null)return 0;
            ChargesData charges=item.getChargesData();
            if(charges!=null) {
                if(id!=34155||charges.getOrignalId()!=34155||charges.getWornId()!=34155||charges.getBrokenId()!=34153
                        ||charges.getMaxCharges()!=60000||charges.getChargesLeft()<=0)return 0;
            } else if(!Native950ItemState.capture(item).isEmpty())return 0;
        }
        // Only Staff of light has an explicit current source for these enhanced probabilities.
        if(light&&robes(p,new int[]{12866,12873,12880}))return .50;
        if(light&&robes(p,new int[]{12964,12971,12978}))return .20;
        return .125;
    }

    private static boolean robes(Player p,int[] first) {
        int[] slots={Equipment.SLOT_HAT,Equipment.SLOT_CHEST,Equipment.SLOT_LEGS};
        for(int i=0;i<slots.length;i++) {
            Item item=p.getEquipment().getItem(slots[i]);
            if(item==null||item.getId()<first[i]||item.getId()>first[i]+4)return false;
            ItemDefinitions d=worn(p,item,slots[i]);
            // Exact100/80/60/40/20 definitions are charged; the adjacent0 and note are not.
            if(d==null||!Native950ItemState.capture(item).isEmpty()||d.getCSOpcode(1324,0)!=1
                    ||d.getCSOpcode(1097,-1)!=first[i]+5)return false;
        }
        return true;
    }

    private static ItemDefinitions worn(Player p,Item item,int slot) {
        if(item.getAmount()!=1||item.getCharges()!=0||!Native950ItemState.supported(item))return null;
        ItemDefinitions d=Native950CacheItems.definition(item.getId());
        if(d==null||!d.loaded||d.isNoted()||d.equipSlot!=slot||d.certTemplateId>=0||d.lendTemplateId>=0
                ||d.bindTemplateId>=0||d.shardTemplateId>=0||d.getCSOpcode(3793,0)==1||d.getCSOpcode(5527,-1)>=0)return null;
        return Native950EquipmentActions.missingRequirementsFromXp(Native950EquipmentTypes.requirements(d),p.getSkills()::getXp)==null?d:null;
    }

    static void verify(){Native950QuestPinFile.verify("/native950/staff-rune-saving-950.properties");}
}
