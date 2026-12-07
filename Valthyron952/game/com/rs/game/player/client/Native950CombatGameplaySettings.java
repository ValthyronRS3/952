package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Packets;

/** Gameplay's native Combat settings use struct identities from DB31, not guessed varbit ids.
 * The generic settings owner persists raw CS2526 values; legacy bar/XP data stays authoritative.
 */
public final class Native950CombatGameplaySettings {
    private static final int[][] XP = {{41605,41606,41607},{41608,41609},{41610,41611},{48003,48004}};
    private static final int[][] XP_BITS = {{33076,33077,33078},{33079,33080},{33081,33082},{53221,53222}};
    private static final Object REGENERATE = new Object();
    private static final class Regenerate {
        final io.netty.channel.Channel owner;long tick=-1,carry;boolean combat,active,manual,queued;
        Regenerate(Player p){owner=p.getRealChannel();combat=Native950Abilities.inCombatStance(p);}
    }
    private static final int[] REVO = {41506,41507,15425,41508};
    private static final int[] KINDS = {Native950ActionBar.KIND_BASIC,Native950ActionBar.KIND_THRESHOLD,
            Native950ActionBar.KIND_ENHANCED,Native950ActionBar.KIND_ULTIMATE};
    private Native950CombatGameplaySettings() { }

    public static int defaultValue(int struct) {
        for(int style=0;style<XP.length;style++)for(int index=0;index<XP[style].length;index++)
            if(XP[style][index]==struct)return style==3&&index==1?0:1;
        if(struct==41505)return Native950ActionBar.SLOTS;
        if(struct==41507||struct==15425||struct==41508)return 1;
        if(struct==38945)return 1; // Existing characters' auto-setup action was immediate.
        return 0;
    }

    /** Current legacy-owned raw values remain authoritative over duplicated generic saved values. */
    public static Integer current(Player p,int struct) {
        if(p==null)return null;
        if(struct>=41497&&struct<=41500)return 0; // Four additional HUDs have no live native owner yet.
        for(int style=0;style<3;style++)for(int index=0;index<XP[style].length;index++)
            if(XP[style][index]==struct)return selections(p,style)[index]?1:0;
        if(struct==41505)return Native950ActionBar.revolutionSlots(p);
        for(int i=0;i<REVO.length;i++)if(REVO[i]==struct)
            return (Native950ActionBar.revolutionKinds(p)&KINDS[i])==0?1:0;
        return Native950CombatPreferences.settingValue(p,struct);
    }

    /** Called before persistence. Keep at least one training skill selected in each combat style. */
    public static boolean validate(Player p,int struct,int value) {
        for(int style=0;style<XP.length;style++)for(int index=0;index<XP[style].length;index++)if(XP[style][index]==struct){
            if(value<0||value>1)return false;
            if(value==1)return true;
            for(int other=0;other<XP[style].length;other++)if(other!=index&&xp(p,style,other))return true;
            p.sendMessage("Select at least one combat XP skill for this style.");return false;
        }
        if(struct==41505)return value>=1&&value<=Native950ActionBar.SLOTS;
        if(struct>=41497&&struct<=41500&&value!=0){
            p.sendMessage("Additional action bars are not available yet. Your main bar and named presets are unchanged.");return false;
        }
        return Native950CombatPreferences.validateSetting(p,struct,value);
    }

    /** The generic owner has committed the new raw value before invoking this callback. */
    public static void changed(Player p,int struct,int oldValue,int newValue) {
        for(int style=0;style<3;style++)for(int index=0;index<XP[style].length;index++)if(XP[style][index]==struct){
            selections(p,style)[index]=newValue!=0;return;
        }
        if(struct==41505){Native950ActionBar.selectRevolution(p,newValue,Native950ActionBar.revolutionKinds(p));return;}
        for(int i=0;i<REVO.length;i++)if(REVO[i]==struct){
            int kinds=Native950ActionBar.revolutionKinds(p);
            kinds=newValue==0?kinds|KINDS[i]:kinds&~KINDS[i];
            Native950ActionBar.selectRevolution(p,Native950ActionBar.revolutionSlots(p),kinds);return;
        }
        if(struct==41504&&newValue!=0)Native950OffensiveAbilities.clearQueue(p);
        Native950CombatPreferences.settingChanged(p,struct,newValue);
    }

    /** Apply saved magic selections as well as the older saved melee/ranged byte after profile restoration. */
    public static void bootstrap(Player p) {
        // Melee/ranged are already restored from the historical combat byte. Magic's
        // two choices were never in that byte and are restored from this new block.
        for(int struct:XP[2]){Integer saved=Native950GameSettings.savedValue(p,struct);if(saved!=null)changed(p,struct,0,saved);}
        // A fresh profile has no generic entries. Publish actual XP choices as well as saved ones.
        for(int style=0;style<XP.length;style++)for(int index=0;index<XP[style].length;index++){
            int value=xp(p,style,index)?1:0,bit=XP_BITS[style][index];
            p.getVarsManager().setVarBit(bit,value);p.getRealChannel().write(Native950Packets.varbitSmall(bit,value));
        }
    }

    private static Regenerate regenerateState(Player p){
        Object old=p.getTemporaryAttributtes().get(REGENERATE);long now=Native950Abilities.clock(p);
        Regenerate s=old instanceof Regenerate?(Regenerate)old:null;
        if(s==null||s.owner!=p.getRealChannel()||now<s.tick){s=new Regenerate(p);p.getTemporaryAttributtes().put(REGENERATE,s);}
        return s;
    }
    static void clearRegenerate(Player p){p.getTemporaryAttributtes().remove(REGENERATE);Native950HeartControls.regenerate(p,false);}
    /** Regenerate37076156 permits manual activation with Persistent Rage/Puzzle Box and queuing
     * during combat. An explicit cast does not spend adrenaline until the first healing pulse. */
    static void manualRegenerate(Player p){
        Regenerate s=regenerateState(p);if(!s.active&&!s.queued)s.carry=0;
        s.manual=true;s.combat=Native950Abilities.inCombatStance(p);s.queued=s.combat;s.active=!s.combat;
        Native950HeartControls.regenerate(p,true);
    }
    static boolean regenerating(Player p){Object value=p.getTemporaryAttributtes().get(REGENERATE);return value instanceof Regenerate&&(((Regenerate)value).active||((Regenerate)value).queued);}
    private static void stopRegenerate(Regenerate s){s.active=s.manual=s.queued=false;s.carry=0;}

    /** Regenerate replaces ordinary adrenaline drain while its healing is running.
     * RS3 Wiki Regenerate: 10% adrenaline per tick heals 2% maximum life, or 3/4% with Stubborn;
     * any remaining fraction is proportional. It starts on leaving combat and stops on re-entry.
     * Return -1 when the ordinary adrenaline rules should run instead. */
    static int regenerate(Player p,int adrenaline){
        Native950PuzzleBox.refresh(p);
        Regenerate s=regenerateState(p);long now=Native950Abilities.clock(p);
        if(Native950ActionBar.classic(p)){stopRegenerate(s);Native950HeartControls.regenerate(p,false);return -1;}
        boolean combat=Native950Abilities.inCombatStance(p),left=s.combat&&!combat;s.combat=combat;s.tick=now;
        if(adrenaline<=0||p.getHitpoints()>=p.getMaxHitpoints()){stopRegenerate(s);Native950HeartControls.regenerate(p,false);return -1;}
        if(combat){if(s.active)stopRegenerate(s);Native950HeartControls.regenerate(p,s.queued);return -1;}
        if(s.queued){s.queued=false;s.active=true;}
        if(!s.manual){
            if(Native950GameSettings.get(p,4107)!=1
                    ||Native950ArchaeologyRelicEffects.on(p,Native950ArchaeologyRelicEffects.PERSISTENT_RAGE)
                    ||Native950PuzzleBox.preventsDrain(p)){stopRegenerate(s);Native950HeartControls.regenerate(p,false);return -1;}
            if(left){s.active=true;s.carry=0;}
        }
        if(!s.active){Native950HeartControls.regenerate(p,false);return -1;}
        int spent=Math.min(100,adrenaline),tier=Native950PofPerks.tier(p,Native950PofPerks.Perk.STUBBORN);
        // Carry fractions across pulses: ten2% pulses at990HP must heal198, not190.
        long total=s.carry+(long)p.getMaxHitpoints()*(2+Math.min(2,tier))*spent;
        int healed=(int)(total/10000L);s.carry=total%10000L;
        Native950DefensiveAbilities.heal(p,healed);
        if(adrenaline==spent||p.getHitpoints()>=p.getMaxHitpoints())stopRegenerate(s);
        Native950HeartControls.regenerate(p,s.active);
        return adrenaline-spent;
    }

    public static boolean queueing(Player p){return Native950GameSettings.get(p,41504)==0;}
    /** Auto Attack is scoped to Full Manual in current DB31. Revolution and Classic keep their own fallback. */
    public static boolean automaticBasic(Player p){return Native950ActionBar.mode(p)!=Native950ActionBar.MODE_FULL_MANUAL
            ||Native950GameSettings.get(p,49438)==0;}
    public static boolean xp(Player p,int style,int index){
        if(style<0||style>=XP.length||index<0||index>=XP[style].length)return false;
        if(style<3)return selections(p,style)[index];
        return Native950GameSettings.get(p,XP[style][index])!=0;
    }
    private static boolean[] selections(Player p,int style){return style==0?p.getCombatDefinitions().getMeleeCombatExperienceGain()
            :style==1?p.getCombatDefinitions().getRangedCombatExperienceGain():p.getCombatDefinitions().getMagicCombatExperienceGain();}
}
