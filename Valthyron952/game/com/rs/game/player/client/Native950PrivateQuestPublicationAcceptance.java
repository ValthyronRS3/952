package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import java.lang.reflect.Field;
import java.util.*;

/** Private quest actors may share a published table tile; ordinary authored rows still deduplicate. */
public final class Native950PrivateQuestPublicationAcceptance {
    public static void main(String[] args){
        Native950QuestAcceptanceKit.main(args,"private quest publication",29,new WorldTile(2916,3609,0),k->{
            WorldTile home=new WorldTile(2920,3606,0);Native950World world=Native950World.getInstance();
            k.liveWorld(home);NPC publicDad=k.npc(1125,home);
            int before=Native950QuestNpcs.count(),authored=world.authoredNpcCount();
            Native950QuestTestFixture other=k.viewer("privateother",2917,3609,0);
            Native950NpcCombatProfile profile=Native950QuestKills.bossProfile(1125,23550,55,55,0,1);
            int aTag=Native950QuestKills.tag(Native950QTrollStronghold.module(),14),bTag=Native950QuestKills.tag(Native950QTrollStronghold.module(),15);
            NPC a=Native950QuestNpcs.summon(k.p(),aTag,1125,home,profile,0),b=Native950QuestNpcs.summon(other.player,aTag,1125,home,profile,0);
            k.check(a!=null&&b!=null&&a!=b&&a!=publicDad&&b!=publicDad,"two private owners and the public NPC coexist at the same verified tile");
            k.check(Native950QuestNpcs.owner(a)==k.p()&&Native950QuestNpcs.owner(b)==other.player&&Native950QuestNpcs.owner(publicDad)==null,"ownership stays exact and public actor remains unowned");
            k.expectVisible(a,true).expectVisible(b,false).expectNpcVisible(other,b,true).expectNpcVisible(other,a,false);
            k.check(Native950QuestNpcs.count()==before+2&&world.authoredNpcCount()==authored+2,"both private actors are registered once");
            duplicate(k,world,home);Native950QuestNpcs.remove(k.p(),aTag);
            k.check(!World.containsNPC(a)&&World.containsNPC(b)&&World.containsNPC(publicDad),"retiring one private actor preserves other owner and public row");
            duplicate(k,world,home);
            int owned=Native950QuestNpcs.count(),registered=world.authoredNpcCount();
            Field field=Native950World.class.getDeclaredField("authoredNpcs");field.setAccessible(true);
            @SuppressWarnings("unchecked") Set<NPC> original=(Set<NPC>)field.get(world);
            // Capacity changes between the preflight check and publication: force the real addAuthoredNpc failure.
            Set<NPC> saturated=new AbstractSet<NPC>(){
                int reads;public int size(){return ++reads==1?original.size():Integer.MAX_VALUE;}
                public Iterator<NPC> iterator(){return original.iterator();}
                public boolean remove(Object value){return original.remove(value);}
                public boolean add(NPC value){return original.add(value);}
            };
            boolean failed=false;field.set(world,saturated);
            try{Native950QuestNpcs.summon(k.p(),bTag,1125,home,profile,0);}catch(IllegalStateException expected){failed=expected.getMessage().contains("authored population NPCs");}finally{field.set(world,original);}
            k.check(failed,"real world publication refused its exhausted authored capacity");
            k.check(Native950QuestNpcs.find(k.p(),bTag)==null&&Native950QuestNpcs.count()==owned&&world.authoredNpcCount()==registered,"failed publication rolls back owner, tag and world registration");
            duplicate(k,world,home);
            Native950QuestNpcs.remove(other.player,aTag);
            k.check(Native950QuestNpcs.count()==before&&world.authoredNpcCount()==authored&&World.containsNPC(publicDad),"all private cleanup leaves the original public population intact");
        });
    }
    static void duplicate(Native950QuestAcceptanceKit k,Native950World world,WorldTile home){
        NPC duplicate=NPC.createNative950Diagnostic(1125,home);boolean refused=false;
        try{world.addAuthoredNpc(duplicate,null,0);}catch(IllegalStateException expected){refused=expected.getMessage().contains("Another authored table already placed");}
        k.check(refused&&!World.containsNPC(duplicate),"a second ordinary authored Dad still fails public table deduplication");
    }
}
