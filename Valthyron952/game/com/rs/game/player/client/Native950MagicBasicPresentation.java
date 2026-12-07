package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.cache.loaders.GeneralRequirementMap;
import java.util.Map;

/** Basic spell actor effects from the exact accepted spell and weapon-specific SEQ.
 * Spell structs supply Aurora/Dart roles when their body sequence carries no override.
 * Embedded actor/spot sequence audio supplies timing without duplicate sound packets. */
final class Native950MagicBasicPresentation {
    static final String PINS="/native950/magic-basic-presentation-950.properties";
    private static Object verifiedStore;
    private Native950MagicBasicPresentation() { }
    static Native950AbilityPresentation.Visual resolve(Native950Magic.Spell spell,int sequence){
        if(spell==null||!Native950Magic.autocastable(spell)||(sequence!=spell.animation&&sequence!=spell.altAnimation)||Cache.STORE==null||!Cache.isFlatReadOnly())
            return new Native950AbilityPresentation.Visual(sequence,-1,-1,-1);
        verify();GeneralRequirementMap struct=GeneralRequirementMap.getMap(spell.struct);
        Map<Integer,Object> params=sequence>0?AnimationDefinitions.getAnimationDefinitions(sequence).clientScriptData:null;
        return new Native950AbilityPresentation.Visual(sequence,value(params,struct,2920),value(params,struct,2933),value(params,struct,2940));
    }
    private static int value(Map<Integer,Object> sequence,GeneralRequirementMap struct,int key){
        Object value=sequence==null?null:sequence.get(key);if(!(value instanceof Integer))value=struct.getValue(key);
        return value instanceof Integer&&(Integer)value>0&&(Integer)value<65535?(Integer)value:-1;
    }
    static synchronized void verify(){
        if(Cache.STORE==null||!Cache.isFlatReadOnly())throw new IllegalStateException("Basic spell presentation requires paired950 cache");
        if(verifiedStore==Cache.STORE)return;Native950QuestPinFile.verify(PINS);verifiedStore=Cache.STORE;
    }
}
