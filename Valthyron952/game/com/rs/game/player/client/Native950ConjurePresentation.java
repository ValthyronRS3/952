package com.rs.game.player.client;

import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.game.Animation;
import com.rs.game.npc.NPC;

/** Named sequence/spot mappings corroborated by the paired950 bytes, not guessed numeric neighbours. */
final class Native950ConjurePresentation {
    private static final int[] SPAWN={35216,35256,24724,36213},EXIT={35206,35251,24727,36214};
    private static final int[] SPAWN_GFX={7815,7819,-1,-1},EXIT_GFX={7811,-1,5187,-1};
    static void verify(){Native950QuestPinFile.verify("/native950/combat-presentation-950.properties");Native950QuestPinFile.verify(Native950CombatGraphics.CONJURE_PINS);}
    static void present(NPC npc,int animation,int graphic){
        if(animation>=0)npc.setNextAnimation(new Animation(animation));
        if(graphic>=0)Native950CombatGraphics.queue(npc,graphic,0,0);
    }
    static void spawn(NPC npc,int kind){verify();present(npc,SPAWN[kind],SPAWN_GFX[kind]);}
    static void attack(NPC npc,int kind,boolean rapid){present(npc,kind==0?(rapid?35219:35204):kind==1?35249:-1,-1);}
    static void command(NPC npc,int kind){if(kind==1)present(npc,35257,7818);else if(kind==3)present(npc,36200,-1);}
    static int exit(NPC npc,int kind){present(npc,EXIT[kind],EXIT_GFX[kind]);return animationTicks(EXIT[kind]);}
    static int animationTicks(int id){
        AnimationDefinitions d=AnimationDefinitions.getAnimationDefinitions(id);
        long cycles=Math.max(0,d.modernInt26b);if(d.anIntArray2153!=null)for(int frame:d.anIntArray2153)cycles+=Math.max(0,frame);
        //950 client sequence lengths are20ms cycles; one server tick is600ms.
        return (int)Math.max(1,Math.min(100,(cycles+29)/30));
    }
    private Native950ConjurePresentation(){}
}
