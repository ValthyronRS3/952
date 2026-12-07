package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Properties;

/** Paired950 set identities, including augmented/dyed forms and the two-piece Veil Breach.
 * Current Wiki revisions36744360/36947612/37066172/37043737; full source/cache proof retained. */
final class Native950NecromancyArmour {
    static final int FIRST_NECROMANCER=48420,VEIL_BREACH=52526,RAISING_AMULET=56414;
    private static final int[] ARMOUR_SLOTS={Equipment.SLOT_HAT,Equipment.SLOT_CHEST,Equipment.SLOT_LEGS,Equipment.SLOT_HANDS,Equipment.SLOT_FEET};
    private static Object verified;
    private Native950NecromancyArmour(){}

    private static ItemDefinitions worn(Player p,int slot,boolean armour){
        if(p==null||Cache.STORE==null||!Cache.isFlatReadOnly())return null;
        Item item=p.getEquipment().getItem(slot);if(item==null||item.getAmount()!=1)return null;
        ItemDefinitions d=Native950CacheItems.definition(item.getId());
        if(d==null||d.isNoted()||d.equipSlot!=slot||!wearable(d))return null;
        // Uncharged augmented records retain the set ID but lose armour and the Wear option.
        if(armour&&(d.getCSOpcode(8897,0)!=1||d.getCSOpcode(2870,0)<=0))return null;
        verify();return d;
    }
    private static boolean wearable(ItemDefinitions d){if(d.inventoryOptions!=null)for(String option:d.inventoryOptions)if("Wear".equalsIgnoreCase(option))return true;return false;}
    static double perPieceChance(int set,boolean dodge){int first=dodge?48414:48417;return set>=first&&set<=first+2?(2+set-first)/200.0:0;}
    static double chance(Player p,boolean dodge){double chance=0;for(int slot:ARMOUR_SLOTS){ItemDefinitions d=worn(p,slot,true);if(d!=null)chance+=perPieceChance(d.getCSOpcode(3203,0),dodge);}return Math.min(.1,chance);}
    static int firstNecromancerPieces(Player p){int pieces=0;for(int slot:ARMOUR_SLOTS){ItemDefinitions d=worn(p,slot,true);if(d!=null&&d.getCSOpcode(3203,0)==FIRST_NECROMANCER)pieces+=d.getCSOpcode(8928,0)==VEIL_BREACH?d.getCSOpcode(9374,1):1;}return Math.min(5,pieces);}
    static double basicMultiplier(Player p){ItemDefinitions amulet=worn(p,Equipment.SLOT_AMULET,false);return basicMultiplier(firstNecromancerPieces(p),amulet!=null&&amulet.getId()==RAISING_AMULET);}
    static double basicMultiplier(int pieces,boolean amulet){return 1+(pieces>=2?Math.min(5,pieces)*.07:0)+(amulet?.05:0);}
    static double durationMultiplier(Player p){int pieces=firstNecromancerPieces(p);return pieces>=4?1+pieces*.05:1;}
    static boolean succeeds(double chance,double roll){return roll>=0&&roll<Math.max(0,Math.min(1,chance));}
    /** Both sources add to the same dodge chance; eligibility is resolved by the incoming attack. */
    static double dodgeChance(Player p,boolean darkness){return (darkness?.2:0)+chance(p,true);}

    static synchronized void verify(){
        if(verified==Cache.STORE&&verified!=null)return;
        Properties pins=new Properties();
        try(InputStream in=Native950NecromancyArmour.class.getResourceAsStream("/native950/necro-armour-950.properties")){
            if(in==null)throw new IllegalStateException("Missing Necromancy armour source pins");pins.load(in);
            for(String key:pins.stringPropertyNames()){
                String[] parts=key.split("\\.");byte[] raw=Cache.STORE.getIndexes()[Integer.parseInt(parts[0])].getFile(Integer.parseInt(parts[1]),Integer.parseInt(parts[2]));
                StringBuilder hash=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));
                if(!pins.getProperty(key).equals(hash.toString()))throw new IllegalStateException("Changed Necromancy armour definition "+key);
            }
        }catch(Exception e){throw new IllegalStateException("Necromancy armour source verification failed",e);}
        verified=Cache.STORE;
    }
}
