package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

/** One admitted personal hit's pre-mitigation values. Dispatch after its credit and hit mark:
 * Split Soul can deal a nested lethal hit, so applying it inside damage resolution loses XP credit. */
final class Native950PrayerHit {
    private int targetHpBefore, personalDamage,restorationDamage;
    private boolean captured;
    private final boolean prayerEffects;
    private int prayerRequest=-1;
    boolean critical,capExempt,rampageEligible=true,internalChargeEligible=true;
    /** Bloat's stored damage already includes the personal Revenge bonus from its initial hit. */
    boolean revengeCaptured;
    boolean onslaught;
    private boolean haunted,hauntedPrayer,soulSplitOnly,suppressSoulSplit;
    /** Preserve the hit's channel state before nested weapon/encounter callbacks can end it. */
    void capturePrayerState(Player p){suppressSoulSplit=onslaught||Native950Onslaught.active(p);}
    void haunt(Player p,int style){haunted=true;hauntedPrayer=includeHaunted(p,style);}
    void conjureHaunt(){haunted=hauntedPrayer=true;}
    void onlySoulSplit(){soulSplitOnly=true;}
    int hauntedBonus(Player p,NPC target,int damage){return haunted?Math.max(0,Native950NecromancyAbilityExpansion.haunted(p,target,damage)-damage):0;}
    int hauntedPrayerBonus(int bonus){return hauntedPrayer?bonus:0;}

    Native950PrayerHit(){this(true);}
    /** Conjure healing uses the same admitted pre-mitigation snapshot without triggering prayers. */
    Native950PrayerHit(boolean prayerEffects){this.prayerEffects=prayerEffects;}
    int personalDamage(){return captured?personalDamage:0;}
    int restorationDamage(){return restorationDamage;}
    void restorationDamage(int value){restorationDamage=Math.max(0,value);}
    void requested(int damage){prayerRequest=Math.max(0,damage);}
    int requestedDamage(int fallback){return prayerRequest<0?Math.max(0,fallback):prayerRequest;}
    static boolean includeHaunted(Player p,int style){return style==Native950CombatStyles.NECROMANCY&&Native950NecromancyAbilityExpansion.splitSoul(p);}

    void capture(int before,int damage){targetHpBefore=before;personalDamage=Math.max(0,damage);captured=true;}

    void apply(Player player,NPC target,int actual,int style){
        if(!captured||!prayerEffects)return;
        captured=false;
        int healingBasis=suppressSoulSplit||onslaught?0:personalDamage;
        if(soulSplitOnly)Native950CombatPrayer.spikeSoulSplit(player,target,healingBasis,targetHpBefore);
        else Native950CombatPrayer.outgoing(player,target,actual,style,targetHpBefore,healingBasis);
    }
}
