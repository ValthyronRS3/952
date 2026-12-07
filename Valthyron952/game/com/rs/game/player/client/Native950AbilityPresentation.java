package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950AbilityBook.Ability;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Map;
import java.util.Properties;

/** Ability presentation from the paired cache's typed cast/impact/projectile references.
 * SEQ opcode13 and the spot animation's own SEQ carry frame-timed audio; sending a second
 * synthetic SOUND_SYNTH packet would duplicate those sounds. Every referenced definition and
 * sound archive is pinned by tools/ability-pass/AbilityPresentationPins.java. */
final class Native950AbilityPresentation {
    private static final String PINS="/native950/ability-presentation-950.properties";
    private static Object verifiedStore;
    private Native950AbilityPresentation() { }

    static final class Visual {
        final int sequence,cast,impact,projectile;
        Visual(int sequence,int cast,int impact,int projectile){this.sequence=sequence;this.cast=cast;this.impact=impact;this.projectile=projectile;}
    }
    static boolean supported(Ability a){return a!=null&&(a.book==1||a.book==3||a.book==5||a.book==6||a.book==29
            ||a.book==4&&(a.row==10&&a.struct==24188||a.row==14&&a.struct==28179||a.row==30&&a.struct==31982||a.row==31&&a.struct==31983||a.row==32&&a.struct==31984))&&a.kind!=0;}
    /** The inherited ActionBar.triggerAbility explicitly names both movement roles. On 950 these
     * same SEQs still publish their original cast graphics in typed param2920; both chains are pinned. */
    static int movementAnimation(Ability a){return a.book==6&&a.row==2?18358:a.book==5&&a.row==3?18527:-1;}
    /** The sequence overrides a struct reference when the weapon-specific animation publishes one. */
    static Visual resolve(Ability a,int sequence){
        return resolve(a,sequence,a==null?0:a.struct);
    }
    /** Dynamic rows must retain the struct selected before activation advances their state. */
    static Visual resolve(Ability a,int sequence,int structId){
        if(!supported(a)||Cache.STORE==null||!Cache.isFlatReadOnly())return new Visual(sequence,-1,-1,-1);
        verify();GeneralRequirementMap struct=GeneralRequirementMap.getMap(structId);
        Map<Integer,Object> params=sequence>0?AnimationDefinitions.getAnimationDefinitions(sequence).clientScriptData:null;
        return new Visual(sequence,graphic(value(params,struct,2920)),graphic(value(params,struct,2933)),graphic(value(params,struct,2940)));
    }
    private static int value(Map<Integer,Object> params,GeneralRequirementMap struct,int key){
        Object v=params==null?null:params.get(key);if(!(v instanceof Integer))v=struct.getValue(key);
        return v instanceof Integer?(Integer)v:-1;
    }
    private static int graphic(int id){
        if(id<=0||id>=65535)return -1;
        byte[] raw=Cache.STORE.getIndexes()[21].getFile(id>>>8,id&255);
        return raw!=null&&raw.length>1?id:-1;
    }
    /** Called once on an accepted cast, after resource and controller checks. */
    static void cast(Player p,Ability a,NPC target,int sequence){
        cast(p,a,target,sequence,a==null?0:a.struct);
    }
    static void cast(Player p,Ability a,NPC target,int sequence,int structId){
        Visual v=resolve(a,sequence,structId);
        if(v.cast>0)Native950CombatGraphics.queue(p,v.cast,0,Native950MeleeSpecialPresentation.castHeight(a));
        if(target!=null&&v.projectile>0)Native950Projectiles.launch(p,target,v.projectile);
        // Self-targeted abilities publish their effect in either cast or impact, depending on row.
        if(target==null&&a!=null&&a.targetless&&v.impact>0&&v.impact!=v.cast)Native950CombatGraphics.queue(p,v.impact,0,0);
    }
    /** The hit effect is on the target, never on the caster. A channel does not restart its cast SEQ. */
    static void impact(Player p,Ability a,NPC target,int sequence){
        impact(p,a,target,sequence,a==null?0:a.struct);
    }
    /** A channel's later shot uses the same authored projectile without restarting its actor/cast effect. */
    static void projectile(Player p,Ability a,NPC target,int sequence){
        if(target==null)return;Visual v=resolve(a,sequence);
        if(v.projectile>0)Native950Projectiles.launch(p,target,v.projectile);
    }
    static void impact(Player p,Ability a,NPC target,int sequence,int structId){
        if(target==null)return;Visual v=resolve(a,sequence,structId);
        if(v.impact>0)Native950CombatGraphics.queue(target,v.impact,0,Native950MeleeSpecialPresentation.impactHeight(a));
    }
    static synchronized void verify(){
        if(Cache.STORE==null||!Cache.isFlatReadOnly())throw new IllegalStateException("Ability presentation requires the paired cache");
        if(verifiedStore==Cache.STORE)return;
        Native950QuestPinFile.verify("/native950/storm-shards-presentation-950.properties");
        Native950QuestPinFile.verify("/native950/ice-asylum-presentation-950.properties");
        Native950QuestPinFile.verify("/native950/onslaught-presentation-950.properties");
        try(InputStream in=Native950AbilityPresentation.class.getResourceAsStream(PINS)){
            if(in==null)throw new IllegalStateException("Missing ability presentation pins");
            Properties pins=new Properties();pins.load(in);MessageDigest digest=MessageDigest.getInstance("SHA-256");
            for(String key:pins.stringPropertyNames()){
                String[] k=key.split("\\.");byte[] raw=Cache.STORE.getIndexes()[Integer.parseInt(k[0])].getFile(Integer.parseInt(k[1]),Integer.parseInt(k[2]));
                if(raw==null||!pins.getProperty(key).equals(hex(digest.digest(raw))))throw new IllegalStateException("Changed ability presentation asset "+key);
            }
            verifiedStore=Cache.STORE;
        }catch(java.io.IOException|java.security.NoSuchAlgorithmException e){throw new IllegalStateException("Unable to verify ability presentation",e);}
    }
    static String hex(byte[] bytes){StringBuilder out=new StringBuilder();for(byte b:bytes)out.append(String.format("%02x",b&255));return out.toString();}
}
