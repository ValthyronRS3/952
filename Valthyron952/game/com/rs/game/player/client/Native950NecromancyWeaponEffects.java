package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;

/** Current Death Spark, Soul Reave, Haunting Vigour and Fortified Bones; cache param8928 identifies the effect.
 * Sources and verified item/struct chains are recorded in the combat-authenticity report. */
public final class Native950NecromancyWeaponEffects {
    static final int DEATH_SPARK=48396,SOUL_REAVE=52076,HAUNTING_VIGOUR=52075,FORTIFIED_BONES=49089;
    private static final Object KEY=new Object();
    private Native950NecromancyWeaponEffects(){}
    static final class State {
        Item main,nexus;int mainId=-1,nexusId=-1,mainAmount,nexusAmount,spark,reave;boolean observed,reaving;
        long nexusSince,nexusEpoch,deathEssenceUntil,soulCrushUntil;
    }
    private static State state(Player p){Object o=p.getTemporaryAttributtes().get(KEY);if(o instanceof State)return (State)o;State s=new State();p.getTemporaryAttributtes().put(KEY,s);return s;}
    private static int id(Item i){return i==null?-1:i.getId();}
    private static int amount(Item i){return i==null?0:i.getAmount();}
    private static int effect(Item item){
        if(item==null||item.getAmount()!=1||Cache.STORE==null||!Cache.isFlatReadOnly())return 0;
        ItemDefinitions d=Native950CacheItems.definition(item.getId());if(d==null||d.isNoted())return 0;
        int effect=d.getCSOpcode(8928,0);
        // Uncharged guards retain the passive reference in the cache but have no combat stats.
        if(effect==DEATH_SPARK||effect==SOUL_REAVE)return d.equipSlot==Equipment.SLOT_WEAPON&&d.getCSOpcode(8898,0)==1&&d.getCSOpcode(8879,0)>0?effect:0;
        return (effect==HAUNTING_VIGOUR||effect==FORTIFIED_BONES)&&d.equipSlot==Equipment.SLOT_ARROWS?effect:0;
    }
    /** Called after equipment mutations as well as on combat ticks; identity catches identical-item swaps. */
    public static void equipmentChanged(Player p){
        if(p==null)return;State s=state(p);Item main=p.getEquipment().getItem(Equipment.SLOT_WEAPON),nexus=p.getEquipment().getItem(Equipment.SLOT_ARROWS);
        observe(s,main,nexus,Native950Abilities.clock(p));
    }
    static void observe(State s,Item main,Item nexus,long tick){
        if(!s.observed||main!=s.main||id(main)!=s.mainId||amount(main)!=s.mainAmount){s.spark=0;s.reaving=false;s.deathEssenceUntil=0;s.soulCrushUntil=0;s.main=main;s.mainId=id(main);s.mainAmount=amount(main);}
        if(!s.observed||nexus!=s.nexus||id(nexus)!=s.nexusId||amount(nexus)!=s.nexusAmount){s.nexus=nexus;s.nexusId=id(nexus);s.nexusAmount=amount(nexus);s.nexusSince=tick;s.nexusEpoch++;}
        s.observed=true;
    }
    public static void tick(Player p){equipmentChanged(p);publish(p);Native950NecromancyWeaponSpecials.tick(p);}
    public static void reset(Player p){if(p!=null){p.getTemporaryAttributtes().remove(KEY);Native950BuffBar.necromancyWeaponCounts(p,0,0);for(int entry:new int[]{Native950BuffBar.DEATH_SPARK,Native950BuffBar.SOUL_REAVE,Native950BuffBar.DEATH_ESSENCE,Native950BuffBar.SOUL_CRUSH})Native950BuffBar.clear(p,entry);Native950NecromancyWeaponSpecials.reset(p);}}
    private static void publish(Player p){State s=state(p);int effect=effect(s.main),spark=effect==DEATH_SPARK?s.spark:0,reave=effect==SOUL_REAVE?s.reave:0;
        Native950BuffBar.necromancyWeaponCounts(p,spark,reave);
        if(spark>0)Native950BuffBar.show(p,Native950BuffBar.DEATH_SPARK,0);else Native950BuffBar.clear(p,Native950BuffBar.DEATH_SPARK);
        if(reave>0)Native950BuffBar.show(p,Native950BuffBar.SOUL_REAVE,0);else Native950BuffBar.clear(p,Native950BuffBar.SOUL_REAVE);
        Native950BuffBar.until(p,Native950BuffBar.DEATH_ESSENCE,s.deathEssenceUntil);Native950BuffBar.until(p,Native950BuffBar.SOUL_CRUSH,s.soulCrushUntil);
    }
    static void activated(Player p,Native950AbilityBook.Ability a){equipmentChanged(p);State s=state(p);long now=Native950Abilities.clock(p);
        if(a==Native950NecromancyWeaponSpecials.DEATH_ESSENCE){s.deathEssenceUntil=now+50;s.spark=5;}
        else if(a==Native950NecromancyWeaponSpecials.SOUL_CRUSH){s.soulCrushUntil=now+50;s.reave=4;}
        else if(s.deathEssenceUntil>now&&(a.row==2||a.row==3||a.row==13))s.spark=5;
        else if(s.soulCrushUntil>now&&(a.row==5||a.row==6||a.row==7||a.row==12))s.reave=4;
        publish(p);
    }
    /** Called once before rolling one basic activation, never again for mirrored targets. */
    public static double beforeBasicDamage(Player p,int style){
        equipmentChanged(p);State s=state(p);s.reaving=false;
        double multiplier=style==Native950CombatStyles.NECROMANCY?advanceBasic(s,effect(s.main)):1;publish(p);return multiplier;
    }
    static double advanceBasic(State s,int effect){
        s.reaving=false;
        if(effect==DEATH_SPARK){if(s.spark>=5){s.spark=0;return 2;}s.spark++;}
        if(effect==SOUL_REAVE){if(s.reave>=4){s.reave=0;s.reaving=true;}else s.reave++;}
        return 1;
    }
    /** Soul Reave grants one soul for every target actually hit, including Threads of Fate. */
    static void afterBasicHit(Player p,int actual){if(actual>0&&state(p).reaving)Native950NecromancyAbilityExpansion.gainSouls(p,1);}
    static int spark(Player p){equipmentChanged(p);return state(p).spark;}
    static int reave(Player p){equipmentChanged(p);return state(p).reave;}
    static long nexusEpoch(Player p){equipmentChanged(p);return state(p).nexusEpoch;}
    static boolean nexusReady(Player p){equipmentChanged(p);State s=state(p);return effect(s.nexus)==HAUNTING_VIGOUR&&Native950Abilities.clock(p)-s.nexusSince>=15;}
    /** Zemouregal's nexus37065810: worn for nine seconds before its15 shield tiers apply. */
    static boolean fortifiedBonesReady(Player p){if(p==null||!p.isNative950())return false;equipmentChanged(p);State s=state(p);return effect(s.nexus)==FORTIFIED_BONES&&Native950Abilities.clock(p)-s.nexusSince>=15;}
    static boolean nexusActive(Player p,long epoch){equipmentChanged(p);State s=state(p);return s.nexusEpoch==epoch&&effect(s.nexus)==HAUNTING_VIGOUR;}
}
