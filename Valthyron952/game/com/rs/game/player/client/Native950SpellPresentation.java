package com.rs.game.player.client;

import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.Map;

/** Verified950 target-spell visuals. Frame-timed audio is embedded in the pinned cast/impact SEQs. */
final class Native950SpellPresentation {
    private Native950SpellPresentation() { }
    static Native950AbilityPresentation.Visual resolve(Native950Magic.Spell spell,int sequence){
        Native950CombatGraphics.verify();
        GeneralRequirementMap struct=GeneralRequirementMap.getMap(spell.struct);
        Map<Integer,Object> params=sequence>0?AnimationDefinitions.getAnimationDefinitions(sequence).clientScriptData:null;
        return new Native950AbilityPresentation.Visual(sequence,value(params,struct,2920),value(params,struct,2933),value(params,struct,2940));
    }
    private static int value(Map<Integer,Object> params,GeneralRequirementMap struct,int key){
        Object v=params==null?null:params.get(key);if(!(v instanceof Integer))v=struct.getValue(key);
        return v instanceof Integer?(Integer)v:-1;
    }
    static void cast(Player player,NPC npc,Native950Magic.Spell spell,int sequence){
        Native950AbilityPresentation.Visual visual=resolve(spell,sequence);
        if(visual.cast>0)Native950CombatGraphics.queue(player,visual.cast,0,0);
        if(visual.projectile>0)Native950Projectiles.launch(player,npc,visual.projectile);
    }
    static void impact(NPC npc,Native950Magic.Spell spell,int sequence){
        Native950AbilityPresentation.Visual visual=resolve(spell,sequence);
        if(visual.impact>0)Native950CombatGraphics.queue(npc,visual.impact,0,
                spell.book==Native950MagicBooks.ANCIENT?0:Native950Projectiles.IMPACT_HEIGHT);
    }
}
