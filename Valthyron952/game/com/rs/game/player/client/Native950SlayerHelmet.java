package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;

/** Slayer Spirit on the basic, full and upgraded helmets. No implicit spectral-lens unlock.
 * Rules: https://runescape.wiki/w/Full_slayer_helmet (7.5% damage, 12.5% accuracy; no bleeds).
 * SKILLS11 slayer: the upgrade line ([[Reinforced slayer helmet]] 13%/8%, [[Strong slayer helmet]] 13.5%/8.5%,
 * [[Mighty slayer helmet]] 14%/9%, [[Corrupted slayer helmet]] 14.5%/9.5%) and every cache variant named
 * "Full slayer helmet" (recolours, fused (f)) - the variants share the passive.
 * 13277 is Masked earmuffs in cache 950, not an enchanted Slayer helmet. */
public final class Native950SlayerHelmet {
    private Native950SlayerHelmet() { }
    /** Tier by cache name: -1 not a Slayer helmet, 0 basic (melee only), 1 full, 2 reinforced, 3 strong, 4 mighty, 5 corrupted. */
    static int tier(String name){
        if(name==null)return -1;
        String n=name.endsWith(" (f)")?name.substring(0,name.length()-4):name;
        switch(n){
            case "Slayer helmet":return 0;
            case "Full slayer helmet":return 1;
            case "Reinforced slayer helmet":return 2;
            case "Strong slayer helmet":return 3;
            case "Mighty slayer helmet":return 4;
            case "Corrupted slayer helmet":return 5;
            default:return -1;
        }
    }
    /** Wiki accuracy / damage multipliers by tier (index = tier). */
    static final double[] ACCURACY={1.125,1.125,1.13,1.135,1.14,1.145}, DAMAGE={1.075,1.075,1.08,1.085,1.09,1.095};
    /** The wiki-pinned ids of each tier (base and fused lines); other variants resolve by their cache name. */
    private static final java.util.Map<Integer,Integer> KNOWN=new java.util.HashMap<>();
    static{
        KNOWN.put(13263,0);
        for(int id:new int[]{15492,15496,15497,30641})KNOWN.put(id,1);
        KNOWN.put(30656,2);KNOWN.put(30671,2);KNOWN.put(30686,3);KNOWN.put(30701,3);
        KNOWN.put(30716,4);KNOWN.put(30731,4);KNOWN.put(40377,5);
    }
    static int tier(int item){
        Integer known=KNOWN.get(item);
        if(known!=null)return known;
        if(com.rs.cache.Cache.STORE==null)return -1;
        try{
            com.rs.cache.loaders.ItemDefinitions d=Native950CacheItems.definition(item);
            return d==null?-1:tier(d.name);
        }catch(IllegalStateException noCache){return -1;}
    }
    static boolean supports(int item,int style){
        if(style<Native950CombatStyles.MELEE||style>Native950CombatStyles.MAGIC)return false;
        int t=tier(item);
        return t==0?style==Native950CombatStyles.MELEE:t>0;
    }
    static boolean onTask(Player p,int npcId){
        if(p==null||!p.isNative950()||!p.getNative950Slayer().hasTask())return false;
        Native950SlayerAssets.Monster monster=Native950SlayerAssets.monster(npcId);
        return monster!=null&&(Native950SlayerAssets.credits(p.getNative950Slayer().categoryId(),monster.categoryId)
                ||Native950SlayerTaskCredit.credits(p.getNative950Slayer().categoryId(),npcId));
    }
    static boolean applies(Player p,int npcId,int style){
        if(style==Native950CombatStyles.NECROMANCY)return npcId!=24765&&necromancyTier(p)>=0&&onTask(p,npcId); // NECROFEATURES: spectral lens / ensouled helmet
        if(npcId!=24765&&style>=Native950CombatStyles.MELEE&&style<=Native950CombatStyles.MAGIC&&Native950SlayerMasks.boosts(p,npcId))return true; // SKILLS11P2 slayer: Slayer mask 12.5%
        if(relicHelm(p,npcId,style))return true;
        if(npcId==24765||!worn(p)||!onTask(p,npcId))return false;
        return supports(p.getEquipment().getItem(Equipment.SLOT_HAT).getId(),style);
    }
    /** The worn helmet's tier, or -1. */
    static int wornTier(Player p){
        if(!worn(p))return -1;
        return tier(p.getEquipment().getItem(Equipment.SLOT_HAT).getId());
    }
    static boolean worn(Player p){
        if(p==null||!p.isNative950())return false;
        Item helm=p.getEquipment().getItem(Equipment.SLOT_HAT);
        if(helm==null||!supports(helm.getId(),Native950CombatStyles.MELEE))return false;
        com.rs.cache.loaders.ItemDefinitions d=Native950CacheItems.definition(helm.getId());
        return d!=null&&d.getEquipSlot()==Equipment.SLOT_HAT&&!d.noted&&d.certTemplateId==-1
                &&d.lendTemplateId==-1&&d.bindTemplateId==-1&&tier(d.name)>=0;
    }
    /** Corrupted slayer helmet accuracy and damage, on task, without the helmet. */
    static boolean relicHelm(Player p,int npcId,int style){
        return style>=Native950CombatStyles.MELEE&&style<=Native950CombatStyles.MAGIC&&Native950LeagueRelics.assassinsInsight(p)&&onTask(p,npcId);
    }
    static double accuracy(Player p,int npcId,int style){
        if(relicHelm(p,npcId,style))return ACCURACY[5];
        if(style==Native950CombatStyles.NECROMANCY)return applies(p,npcId,style)?ACCURACY[necromancyTier(p)]:1;
        return applies(p,npcId,style)?(wornTier(p)<0?Native950SlayerMasks.BOOST:ACCURACY[wornTier(p)]):1;
    }
    static double chance(double chance,double multiplier){return Math.max(0,Math.min(1,chance*multiplier));}
    static int damage(Player p,int npcId,int style,int damage,boolean dot,double round){
        if(damage<=0||dot||!applies(p,npcId,style))return damage;
        // The final target pipeline owns the hit cap; restoration keeps the uncapped personal hit.
        double boost=relicHelm(p,npcId,style)?DAMAGE[5]:style==Native950CombatStyles.NECROMANCY?DAMAGE[necromancyTier(p)]:wornTier(p)<0?Native950SlayerMasks.BOOST:DAMAGE[wornTier(p)];
        return Native950CombatUnits.engine(damage*10.0*boost,round);
    }
    // NECROFEATURES: Slayer Spirit for Necromancy. https://runescape.wiki/w/Spectral_lens and /w/Ensouled_spectral_lens: the
    // (ensouled) spectral lens gives Necromancy 12.5% accuracy / 7.5% damage on task. /w/Full_slayer_helmet: "once an ensouled
    // spectral lens is consumed by using it on any full slayer helmet variant" Necromancy gets the helmet's "equivalent" boosts,
    // and the upgrade "applies to all variants of full slayer helmet the player owns, including any crafted afterwards".
    static final int SLAYER_SPIRIT=51050,ENSOULED_LENS=57873;
    static final String LENS_UNLOCK="slayer_helmet_ensouled_lens";
    /** Necromancy boost tier (index into ACCURACY/DAMAGE): 1 for a worn lens, the helmet's tier once a lens was attached, else -1. */
    static int necromancyTier(Player p){
        if(p==null||!p.isNative950()||com.rs.cache.Cache.STORE==null)return -1;
        Item head=p.getEquipment().getItem(Equipment.SLOT_HAT);if(head==null||head.getAmount()!=1)return -1;
        com.rs.cache.loaders.ItemDefinitions d=Native950CacheItems.definition(head.getId());
        if(d!=null&&!d.noted&&d.certTemplateId==-1&&d.getEquipSlot()==Equipment.SLOT_HAT&&d.getCSOpcode(8928,0)==SLAYER_SPIRIT)return 1;
        int t=wornTier(p);return t>=1&&Native950AbilityUnlocks.has(p,LENS_UNLOCK)?t:-1;
    }
    static boolean handlesLens(int a,int b){return a==ENSOULED_LENS&&tier(b)>=1||b==ENSOULED_LENS&&tier(a)>=1;}
    /** Consumes one ensouled lens from the backpack and records the permanent, account-wide helmet upgrade. */
    static boolean attachLens(Player p,int lensSlot){
        if(Native950AbilityUnlocks.has(p,LENS_UNLOCK)){p.sendMessage("Your slayer helmets have already been imbued with an ensouled spectral lens.");return false;}
        Item lens=p.getInventory().getItem(lensSlot);if(lens==null||lens.getId()!=ENSOULED_LENS)return false;
        if(!Native950Skilling.exchangeSlot(p,lensSlot,ENSOULED_LENS,1,new Item[0]))return false;
        Native950AbilityUnlocks.grant(p,LENS_UNLOCK);
        p.sendMessage("You attach the ensouled spectral lens. Your full slayer helmets now boost your Necromancy against your Slayer assignment.");
        return true;
    }
}
