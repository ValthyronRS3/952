package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Real collection UI input at each Contributor boundary, including repeat completions. */
public final class Native950AchievementContributorAcceptance {
    private static int checks;
    private static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);checks++;}
    private static boolean done(Native950QuestTestFixture f,int id){Native950Achievements.refresh(f.player);return Native950Achievements.complete(f.player,id);}
    private static void run()throws Exception{
        Native950QuestTestFixture f=new Native950QuestTestFixture("contributor",new WorldTile(3217,3258,0));
        NPC lowse=NPC.createNative950Diagnostic(26921,new WorldTile(3218,3258,0));World.addNative950Npc(lowse);World.updateEntityRegion(lowse);
        try{
            Native950ArchaeologyCollections.Collection c=Native950ArchaeologyCollections.byName("Armadylean I");
            for(int id=2277;id<=2284;id++){
                int target=(int)Native950AchievementDefinitions.get(id).completion.get(0).target;
                Map<Integer,Native950ArchaeologyState.CollectionRow> state=new TreeMap<>();
                Native950ArchaeologyState.CollectionRow row=new Native950ArchaeologyState.CollectionRow();row.completions=target-1;state.put(c.id,row);
                // Unknown saved rows must not inflate the supported collection total.
                Native950ArchaeologyState.CollectionRow unknown=new Native950ArchaeologyState.CollectionRow();unknown.completions=65535;state.put(65000,unknown);
                Native950ArchaeologyState.storeCollections(f.player,state);f.clearInventory();
                check(!done(f,id),"One below milestone, ignoring unknown collection "+id);
                f.approachNpc(lowse);f.npcClick(lowse,5);f.run(2);
                check(Native950ArchaeologyUi.isOpen(f.player,656),"Real collector opens collection UI");
                f.button(656,22,1,-1,-1);f.run(1);check(!done(f,id),"Empty contribution does not count "+id);
                for(int i=0;i<c.artefacts.length-1;i++)f.give(c.artefacts[i],1);
                f.button(656,22,1,-1,-1);f.run(1);check(!done(f,id),"Partial collection does not count "+id);
                f.give(c.artefacts[c.artefacts.length-1],1);f.button(656,22,1,-1,-1);f.run(1);
                check(Native950ArchaeologyCollections.complete(f.player,c)&&!done(f,id),"Complete collection waits for claim "+id);
                f.clearInventory();for(int slot=0;slot<28;slot++)f.give(1511,1);
                f.button(656,22,1,-1,-1);f.run(1);check(!done(f,id)&&Native950ArchaeologyCollections.complete(f.player,c),"Full backpack prevents claim and achievement "+id);
                f.clearInventory();f.button(656,22,1,-1,-1);f.run(1);
                check(done(f,id)&&Native950ArchaeologyCollections.completions(f.player,c.name)==target,"Actual successful reward crosses threshold "+id);
                f.button(656,22,1,-1,-1);f.run(1);check(Native950ArchaeologyCollections.completions(f.player,c.name)==target,"Replayed claim cannot increment "+id);
                check(!done(f,1080),"Repeated same collection stays one unique collection "+id);
                f=f.relog("contrib-save");check(done(f,id),"Contributor achievement survives actual save codec "+id);
            }
            Map<Integer,Native950ArchaeologyState.CollectionRow> state=new TreeMap<>();int n=0;
            for(Native950ArchaeologyCollections.Collection c2:Native950ArchaeologyCollections.all()){
                Native950ArchaeologyState.CollectionRow row=new Native950ArchaeologyState.CollectionRow();row.completions=1;state.put(c2.id,row);if(++n==5)break;
            }
            Native950ArchaeologyState.storeCollections(f.player,state);
            check(done(f,2278)&&!done(f,2279),"Completions across distinct collections sum exactly");
        }finally{World.removeNative950Npc(lowse);f.close();}
    }
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS: Eight Contributor achievements, "+checks+" collection input, failure and relog checks");System.exit(0);
    }
}
