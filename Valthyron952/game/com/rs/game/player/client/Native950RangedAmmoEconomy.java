package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.ChargesManagerNew.ChargesData;
import java.util.Arrays;

/** Blightbound37124787/37031580 and Ranged master cape36961766.
 * Cache24339 protects ammunition from breaking;52774 adds the separate10% save.
 * Independence between these different passives, and intact no-Ava ground drops
 * remaining unaffected by break protection, are documented source inferences.
 * Stored max/expert/rack perks have no native persistence owner and are not inferred. */
public final class Native950RangedAmmoEconomy {
    static final int[] BLIGHTBOUND={42770,42772,42774,42776,42788,42789,42791,42792,42794,42795,42797,42798,
        42800,42801,42803,42804,42806,42807,42809,42810,42812,42813,42815,42816,42819,42821,42823,42825,
        42827,42829,42831,42833,42835,42837,42839,42841,54305,54306,54308,54310,54311,54313,55106,55107,
        55109,55111,55112,55114};
    private Native950RangedAmmoEconomy(){}
    private static boolean nativePlayer(Player p){return p!=null&&p.isNative950()&&p.getEquipment()!=null&&p.getSkills()!=null&&Cache.STORE!=null&&Cache.isFlatReadOnly();}
    static boolean blightbound(Player p,int slot){
        if(!nativePlayer(p)||(slot!=Equipment.SLOT_WEAPON&&slot!=Equipment.SLOT_SHIELD))return false;
        if(slot==Equipment.SLOT_SHIELD&&p.getEquipment().hasTwoHandedWeapon())return false;
        Item item=p.getEquipment().getItem(slot);
        if(item==null||item.getAmount()!=1||Arrays.binarySearch(BLIGHTBOUND,item.getId())<0||!Native950ItemState.supported(item)||item.getCharges()!=0)return false;
        verify();ItemDefinitions d=Native950CacheItems.definition(item.getId());
        if(d.isNoted()||d.equipSlot!=slot||d.getCSOpcode(6186,0)!=24339||d.getCSOpcode(3793,0)!=0||d.getCSOpcode(5527,-1)>=0)return false;
        if(Native950EquipmentActions.missingRequirementsFromXp(Native950EquipmentTypes.requirements(d),p.getSkills()::getXp)!=null)return false;
        if(d.getCSOpcode(5524,0)==1){
            if(item.getInventionData()==null||item.getInventionData().getOriginalItemId()!=d.getCSOpcode(5525,-1)||item.getChargesData()!=null||!Native950ChargePack.powered(p,item))return false;
        }else{
            if(item.getInventionData()!=null)return false;
            ChargesData charges=item.getChargesData();
            if(charges!=null){int original=d.getCSOpcode(5200,item.getId());ItemDefinitions source=Native950CacheItems.definition(original);int worn=source.getCSOpcode(3382,-1);
                if(charges.getOrignalId()!=original||charges.getWornId()!=worn||charges.getBrokenId()!=Native950CacheItems.definition(worn).getCSOpcode(3382,-1)
                    ||charges.getMaxCharges()!=source.getCSOpcode(3385,0)||charges.getChargesLeft()<=0)return false;}
        }
        Native950RangedWeapons.Profile weapon=Native950RangedWeapons.resolve(item.getId());
        return weapon!=null&&weapon.offHand()==(slot==Equipment.SLOT_SHIELD);
    }
    /** Each functional worn hand adds25 percentage points, including mixed families. */
    static double breakProtection(Player p){return (blightbound(p,Equipment.SLOT_WEAPON)?.25:0)+(blightbound(p,Equipment.SLOT_SHIELD)?.25:0);}
    static boolean masterCape(Player p){
        if(!nativePlayer(p))return false;Item item=p.getEquipment().getItem(Equipment.SLOT_CAPE);
        if(item==null||item.getAmount()!=1||(item.getId()!=31271&&item.getId()!=53771)||!Native950ItemState.supported(item)||!Native950ItemState.capture(item).isEmpty())return false;
        verify();ItemDefinitions d=Native950CacheItems.definition(item.getId());
        return d.equipSlot==Equipment.SLOT_CAPE&&!d.isNoted()&&d.getCSOpcode(277,-1)==Skills.RANGE&&d.getCSOpcode(4244,0)==1&&d.getCSOpcode(6186,0)==52774
            &&Native950EquipmentActions.missingRequirementsFromXp(Native950EquipmentTypes.requirements(d),p.getSkills()::getXp)==null;
    }
    /** Reuses the shot's uniform sample; no extra random draw perturbs combat rolls. */
    static Native950RangedShots.Fate fate(Player p,int ammoId,boolean collector,double unit){
        return fate(ammoId,collector,unit,breakProtection(p),masterCape(p));
    }
    static Native950RangedShots.Fate fate(int ammoId,boolean collector,double unit,double protection,boolean cape){
        if(protection==0&&!cape)return Native950RangedShots.fate(ammoId,collector,unit);
        boolean consumed=Native950RangedAmmunition.neverRecovered(ammoId);
        boolean returned=collector||Native950RangedAmmunition.alwaysRecovered(ammoId);
        return distribution(consumed,returned,unit,protection,cape);
    }
    static Native950RangedShots.Fate distribution(boolean consumed,boolean collected,double unit,double protection,boolean cape){
        unit=Math.min(Math.nextDown(1D),Math.max(0,unit));
        double retain=cape?.9:1,breakChance=consumed?1:Native950RangedFormulas.BREAK_CHANCE*(1-Math.max(0,Math.min(.5,protection)));
        double destroyed=breakChance*retain,dropped=consumed||collected?0:(1-Native950RangedFormulas.BREAK_CHANCE)*retain;
        if(unit<destroyed)return Native950RangedShots.Fate.DESTROYED;
        if(unit<destroyed+dropped)return Native950RangedShots.Fate.DROPPED;
        return Native950RangedShots.Fate.RETURNED;
    }
    public static void verify(){Native950QuestPinFile.verify("/native950/ranged-ammo-economy-950.properties");}
}
