package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Properties;

/** PvM primary damage reduction, from current Armour (37178488) and paired950 equipment metadata. */
public final class Native950TankArmour {
    private static final int[] TANK_SLOTS={Equipment.SLOT_HAT,Equipment.SLOT_CHEST,Equipment.SLOT_LEGS,
            Equipment.SLOT_HANDS,Equipment.SLOT_FEET};
    private static Object verified;
    private Native950TankArmour() { }

    /** Five eligible tank pieces add 0.02 percent per effective equipment tier each. */
    public static double tankReduction(Player p) {
        if(p==null||!p.isNative950()||Cache.STORE==null||!Cache.isFlatReadOnly())return 0;
        boolean equipped=false;for(int slot:TANK_SLOTS)if(p.getEquipment().getItems().get(slot)!=null){equipped=true;break;}
        if(!equipped)return 0;
        verify();int tiers=0;
        for(int slot:TANK_SLOTS) {
            ItemDefinitions d=worn(p,slot);
            if(d==null||d.getCSOpcode(2824,0)==1||!armourClass(d)||power(d))continue;
            tiers+=tier(d,slot);
        }
        return tiers*.0002;
    }

    /** A physical shield (including a cache-authored shieldbow) supplies 0.1 percent per tier. */
    public static double shieldReduction(Player p) {
        if(p==null||!p.isNative950()||Cache.STORE==null||!Cache.isFlatReadOnly())return 0;
        if(p.getEquipment().getItems().get(Equipment.SLOT_SHIELD)==null&&p.getEquipment().getItems().get(Equipment.SLOT_WEAPON)==null)return 0;
        verify();int tier=0;
        for(int slot:new int[]{Equipment.SLOT_SHIELD,Equipment.SLOT_WEAPON}) {
            ItemDefinitions d=worn(p,slot);
            // Defenders have weapon flags, not shield2832: their separate parry passive is not this reduction.
            if(d!=null&&d.getCSOpcode(2832,0)==1)tier=Math.max(tier,tier(d,Equipment.SLOT_SHIELD));
        }
        return tier*.001;
    }

    /**
     * NPC-only entry point. Cache CS8465 sums tank22841 + shield22842 + base Defence for the PvM
     * reduction display. Treating those as one primary source is an inference from that native UI;
     * protection prayers and ability reductions multiply this source separately. Typeless hits bypass it.
     */
    public static double primaryMultiplier(Player p,int style) {
        if(p==null||!p.isNative950()||style<0||style>3)return 1;
        double defence=Math.max(0,Math.min(99,p.getSkills().getLevelForXp(Skills.DEFENCE)))*.001;
        return Math.max(0,1-defence-tankReduction(p)-shieldReduction(p));
    }

    private static boolean armourClass(ItemDefinitions d) {
        return d.getCSOpcode(2821,0)==1||d.getCSOpcode(2822,0)==1
                ||d.getCSOpcode(2823,0)==1||d.getCSOpcode(8897,0)==1;
    }
    private static boolean power(ItemDefinitions d) {
        return d.getCSOpcode(641,0)>0||d.getCSOpcode(643,0)>0||d.getCSOpcode(965,0)>0
                ||d.getCSOpcode(8897,0)==1&&d.getCSOpcode(8881,0)>0;
    }
    private static int tier(ItemDefinitions d,int slot) {
        int explicit=d.getCSOpcode(4596,0);
        return explicit>0?Math.min(120,explicit):Math.max(0,Native950MeleeFormulas.tierFromArmour(slot,d.getCSOpcode(2870,0)));
    }
    private static ItemDefinitions worn(Player p,int slot) {
        Item item=p.getEquipment().getItems().get(slot);
        if(item==null||item.getAmount()!=1||item.getChargesData()!=null&&item.getChargesData().getChargesLeft()<=0)return null;
        ItemDefinitions d=Native950CacheItems.definition(item.getId());
        return d==null||!d.loaded||d.certTemplateId!=-1||d.getEquipSlot()!=slot
                ||d.getCSOpcode(3793,0)==1||d.getCSOpcode(2870,0)<=0?null:d;
    }
    static synchronized void verify() {
        if(verified!=null&&verified==Cache.STORE)return;
        if(!Cache.isFlatReadOnly())throw new IllegalStateException("Tank armour requires paired950 cache");
        try(InputStream in=Native950TankArmour.class.getResourceAsStream("/native950/tank-armour-950.properties")) {
            if(in==null)throw new IllegalStateException("Missing tank armour metadata pins");
            Properties pins=new Properties();pins.load(in);
            for(String key:pins.stringPropertyNames()) {
                String[] k=key.split("\\.");byte[] raw=Cache.STORE.getIndexes()[Integer.parseInt(k[0])].getFile(Integer.parseInt(k[1]),Integer.parseInt(k[2]));
                StringBuilder hash=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));
                if(!pins.getProperty(key).equals(hash.toString()))throw new IllegalStateException("Changed tank armour witness "+key);
            }
        }catch(Exception e){throw new IllegalStateException("Tank armour metadata verification failed",e);}
        verified=Cache.STORE;
    }
}
