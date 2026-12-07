package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Properties;

/** Souls/Finality prayer passives. Live Wiki revisions 37006628 and 37188757, paired 950 item identities. */
final class Native950PrayerCombatEquipment {
    private static Object verified;
    private Native950PrayerCombatEquipment() { }

    /** Exact new/used/ornamented/dyed definitions; noted and broken forms never provide a passive. */
    static boolean activeId(int id) {
        return id==31875||id==31877||id==41963||id==41964||id==50465||id==50467||id==50471||id==50472
                ||id>=51051&&id<=51077&&(id&1)==1;
    }

    static boolean active(Player player) {
        if(player==null||!player.isNative950())return false;
        Item item=player.getEquipment().getItems().get(Equipment.SLOT_AMULET);
        if(item==null||item.getAmount()!=1||!activeId(item.getId()))return false;
        verify();
        // Used items may carry persisted charge data before the broken-item morph is applied.
        return item.getChargesData()==null||item.getChargesData().getChargesLeft()>0;
    }

    /** Add ten percentage points to an existing protection effect, respecting attack exceptions. */
    static double protectionReduction(Player player,double base,boolean modifiers) {
        double reduction=Math.max(0,Math.min(1,base));
        return reduction>0&&modifiers&&active(player)?Math.min(1,reduction+.1):reduction;
    }

    static double soulSplitMultiplier(Player player) {
        if(!active(player))return 1;
        Native950MeleeCombat combat=player.getNative950Combat();
        double chance=combat==null?Math.random():combat.rolls.unit();
        if(chance>=.5)return 1;
        return soulSplitMultiplier(chance,combat==null?Math.random():combat.rolls.unit());
    }

    static double soulSplitMultiplier(double chance,double amount) {
        return chance<.5?1.25+.25*Math.max(0,Math.min(1,amount)):1;
    }

    static synchronized void verify() {
        if(verified!=null&&verified==Cache.STORE)return;
        if(!Cache.isFlatReadOnly())throw new IllegalStateException("Prayer combat equipment requires paired950 cache");
        Properties pins=new Properties();
        try(InputStream in=Native950PrayerCombatEquipment.class.getResourceAsStream("/native950/prayer-combat-equipment-950.properties")) {
            if(in==null)throw new IllegalStateException("Missing prayer combat equipment pins");
            pins.load(in);
            for(String key:pins.stringPropertyNames()) {
                String[] k=key.split("\\.");int group=Integer.parseInt(k[1]),file=Integer.parseInt(k[2]);
                byte[] raw=Cache.STORE.getIndexes()[Integer.parseInt(k[0])].getFile(group,file);
                StringBuilder hash=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));
                if(!pins.getProperty(key).equals(hash.toString()))throw new IllegalStateException("Changed prayer combat equipment "+key);
                int id=(group<<8)|file;
                if(activeId(id)) {
                    ItemDefinitions d=Native950CacheItems.definition(id);
                    if(d==null||d.certTemplateId!=-1||d.getEquipSlot()!=Equipment.SLOT_AMULET||d.name.contains("broken")||d.getCSOpcode(3385,0)!=100000)
                        throw new IllegalStateException("Invalid prayer combat neckwear "+id);
                }
            }
        }catch(Exception e){throw new IllegalStateException("Prayer combat equipment verification failed",e);}
        verified=Cache.STORE;
    }
}
