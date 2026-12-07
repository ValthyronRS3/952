package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;

/** Cache guide28871's Seiryu uses the rig-compatible Deep Breath31934 from guide26437. */
final class Native950ReefIntervention {
    static final int SEQUENCE=31934;private static Object verified;private static int duration;
    static synchronized void verify(){
        if(verified==Cache.STORE)return;
        if(!Integer.valueOf(26067).equals(RS3GeneralRequirementMap.getMap(28871).getValue(4834))
            ||!Integer.valueOf(SEQUENCE).equals(RS3GeneralRequirementMap.getMap(26437).getValue(4835))
            ||!Native950BossPresentation.allows("the-shadow-reef","SEQ",SEQUENCE))throw new IllegalStateException("Changed Seiryu intervention guide");
        NPCDefinitions npc=NPCDefinitions.getNPCDefinitions(26067);
        if(npc.renderEmote!=4255||Native950EliteBossVisuals.skeleton(SEQUENCE)!=4939||!Native950NpcCombatAnimations.compatibleWithRender(npc.renderEmote,SEQUENCE))throw new IllegalStateException("Changed Seiryu intervention rig");
        AnimationDefinitions animation=AnimationDefinitions.decodeStrict947(SEQUENCE,Cache.STORE.getIndexes()[20].getFile(SEQUENCE>>>7,SEQUENCE&127),null);
        long cycles=animation.modernInt26b;if(animation.anIntArray2153!=null)for(int n:animation.anIntArray2153)cycles+=n;
        if(cycles<=0||cycles>Integer.MAX_VALUE-29)throw new IllegalStateException("Invalid Deep Breath duration");duration=(int)((cycles+29)/30);
        if(animation.handledSounds!=null)for(int[] sounds:animation.handledSounds)if(sounds!=null)for(int i=0;i<sounds.length;i++){int sound=i==0?sounds[i]>>>8:sounds[i];if(sound>0&&Cache.STORE.getIndexes()[14].getFile(sound,0)==null)throw new IllegalStateException("Missing Deep Breath sound "+sound);}
        verified=Cache.STORE;
    }
    /** Whole server ticks covering the actual animation, not an asserted retail impact frame. */
    static int durationTicks(){verify();return duration;}
    private Native950ReefIntervention(){}
}
