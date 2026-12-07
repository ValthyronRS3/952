package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.game.player.client.Native950AbilityBook.Ability;

/** Nine named weapon roles corroborated by950's typed SEQ cast/impact references.
 * Their sequences carry frame-timed audio; no duplicate synthetic sound is sent.
 * Rampage retains only its inherited named body1056, whose950 frames are pinned;
 * its unlinked cast effect and audio are deliberately not inferred. */
final class Native950MeleeSpecialPresentation {
    static final String PINS="/native950/melee-special-presentation-950.properties";
    private static Object verified;
    private Native950MeleeSpecialPresentation(){}
    /** Retained offsets from the inherited named cast branches; the950 typed effect is unchanged. */
    static int castHeight(Ability a){return a==Native950MeleeWeaponSpecials.DRACONIC_PUNCTURE?100:a==Native950MeleeWeaponSpecials.DRACONIC_CLEAVE?75:0;}
    static int impactHeight(Ability a){return a==Native950MeleeWeaponSpecials.ENERGY_DRAIN?100:Native950Projectiles.IMPACT_HEIGHT;}
    static int sequence(Ability a){
        int sequence=a==Native950MeleeWeaponSpecials.SHOVE?12017:a==Native950MeleeWeaponSpecials.SLICE_AND_DICE?24010:
                a==Native950MeleeWeaponSpecials.DRACONIC_PUNCTURE?1062:
                a==Native950MeleeWeaponSpecials.DRACONIC_CLEAVE?12033:
                a==Native950MeleeWeaponSpecials.HEALING_BLADE?23933:
                a==Native950MeleeWeaponSpecials.DRACONIC_BLOW?1060:
                a==Native950MeleeWeaponSpecials.ARMADYLS_JUDGEMENT?11989:
                a==Native950MeleeWeaponSpecials.RAMPAGE?1056:
                a==Native950MeleeWeaponSpecials.ENERGY_DRAIN?11971:
                a==Native950MeleeWeaponSpecials.IGNEOUS_SHOWDOWN?18540:
                a==Native950MeleeWeaponSpecials.POWERSTAB?2876:-1;
        if(sequence>0)verify();return sequence;
    }
    static synchronized void verify(){
        if(verified==Cache.STORE&&verified!=null)return;
        Native950QuestPinFile.verify(PINS);
        for(int[] pair:new int[][]{{12017,2116,2920},{24010,1950,2920},{1062,252,2920},{12033,2117,2920},{23933,2109,2920},{1060,251,2920},{11989,2113,2920},{11971,2108,2933},{2876,479,2920},{18540,9079,2920},{18540,9080,2933}}){
            AnimationDefinitions d=AnimationDefinitions.getAnimationDefinitions(pair[0]);
            if(d.decodeFailure!=null||d.clientScriptData==null||!Integer.valueOf(pair[1]).equals(d.clientScriptData.get(pair[2])))throw new IllegalStateException("Changed melee special presentation "+pair[0]);
        }
        AnimationDefinitions rampage=AnimationDefinitions.getAnimationDefinitions(1056);
        if(rampage.decodeFailure!=null||rampage.anIntArray2139==null||rampage.anIntArray2139.length==0)throw new IllegalStateException("Changed inherited Rampage body1056");
        verified=Cache.STORE;
    }
}
