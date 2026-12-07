package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Prayer;

/** Spirit shield passive36894678: after other defences, before Hellhound/Animate Dead. */
final class Native950SpiritShields {
    private static Object verified;
    private static final int PASSIVE=48356;
    private Native950SpiritShields() { }

    static boolean functionalId(int id){
        return id==13738||id==13740||id==13742||id==13744||id>=23697&&id<=23700
                ||id>=36447&&id<=36453&&(id&1)==1;
    }

    /** Exact paired item6186->struct48356 census, including Lucky and charged augmented forms. */
    static boolean active(Player p){
        if(p==null||!p.isNative950()||Cache.STORE==null||!Cache.isFlatReadOnly())return false;
        Item item=p.getEquipment().getItem(Equipment.SLOT_SHIELD);
        if(item==null||item.getAmount()!=1||!functionalId(item.getId()))return false;
        verify();ItemDefinitions d=Native950CacheItems.definition(item.getId());
        if(!d.loaded||d.certTemplateId!=-1||d.getEquipSlot()!=Equipment.SLOT_SHIELD||!d.isShield()
                ||d.getCSOpcode(6186,-1)!=PASSIVE||d.getCSOpcode(2870,0)<=0)return false;
        if(item.getChargesData()!=null&&item.getChargesData().getChargesLeft()<=0)return false;
        if(item.getId()>=36447&&item.getId()<=36453)return Native950ChargePack.powered(p,item);
        return item.getInventionData()==null;
    }

    /** Spectral37160936: an uncharged augmented shield cannot maintain its Underworld Connection. */
    static boolean spectralConnection(Player p){
        if(!active(p))return false;
        Item item=p.getEquipment().getItem(Equipment.SLOT_SHIELD);int id=item.getId();
        return (id==13744||id==23700||id==36453)&&Native950CacheItems.definition(id).getCSOpcode(8571,0)==1;
    }

    /** Input/output are modern life points; prayer storage is already in current Prayer points.
     * Integer Prayer debits floor the exact6% cost; this rounding is an explicit storage inference
     * because the current source supplies percentages and examples but no fractional rounding rule. */
    static double incoming(Player p,double lifePoints,boolean hardTypeless){
        if(hardTypeless||!(lifePoints>0)||!Double.isFinite(lifePoints)||!active(p))return lifePoints;
        Prayer prayer=p.getPrayer();if(prayer==null||prayer.getPrayerpoints()<=0)return lifePoints;
        int cost=prayerCost(lifePoints);if(prayer.getPrayerpoints()<cost)return lifePoints;
        if(cost>0)prayer.drainPrayer(cost,true);
        if(prayer.getPrayerpoints()==0)prayer.closeAllPrayers();
        return lifePoints*.7;
    }

    static int prayerCost(double lifePoints){
        if(!(lifePoints>0))return 0;
        return (int)Math.min(Integer.MAX_VALUE,Math.floor(lifePoints*.06+1e-9));
    }

    static synchronized void verify(){
        if(verified==Cache.STORE&&verified!=null)return;
        Native950QuestPinFile.verify("/native950/spirit-shields-950.properties");
        String expected="Reduces received damage by 30%, and drains Prayer points by 20% of the amount of damage blocked.";
        if(!expected.equals(GeneralRequirementMap.getMap(PASSIVE).getStringValue(2795)))throw new IllegalStateException("Changed Spirit shield passive");
        for(int id:new int[]{13738,13740,13742,13744,23697,23698,23699,23700,36447,36449,36451,36453}){
            ItemDefinitions d=Native950CacheItems.definition(id);
            if(!d.loaded||d.certTemplateId!=-1||d.getEquipSlot()!=Equipment.SLOT_SHIELD||d.getCSOpcode(6186,-1)!=PASSIVE||d.getCSOpcode(2870,0)<=0)
                throw new IllegalStateException("Changed functional Spirit shield "+id);
        }
        verified=Cache.STORE;
    }
}
