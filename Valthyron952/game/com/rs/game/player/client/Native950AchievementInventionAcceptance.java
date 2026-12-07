package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

public final class Native950AchievementInventionAcceptance {
    private static int checks;
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);checks++;}
    private static void publish(Player p){Native950AchievementSources.publish(p);}
    private static void ancient()throws Exception{
        for(int variant=0;variant<2;variant++)try(Native950InventionP2Fixture f=new Native950InventionP2Fixture("achievement-ancient"+variant)){
            f.inventor();Player p=f.player;
            for(int i=0;i<3;i++){
                int item=Native950InventionBlueprintItems.ITEMS[i][variant==0?0:2];
                f.give(item,1);f.level(Skills.INVENTION,1);
                check(!Native950InventionBlueprintItems.study(p,f.slot(item),item),"Underlevel study refused "+item);
                publish(p);check(!Native950Achievements.complete(p,2746+i),"Refused study does not earn achievement");
                f.inventor();check(Native950InventionItems.handlesItem(item,"Study"),"Both blueprint variants routed "+item);
                Native950InventionItems.inspect(p,f.slot(item),item);
                check(f.amount(item)==0,"Real item route consumes blueprint "+item);
                publish(p);check(Native950Achievements.complete(p,2746+i),"Studied blueprint achievement "+item);
                check(!Native950InventionDiscovery.discoveredId(p,153+i),"Study permission is distinct from discovery");
                check(Native950Achievements.complete(p,2745)==(i==2),"All three studies required for Da Vinci Who");
                f.give(item,1);check(!Native950InventionBlueprintItems.study(p,f.slot(item),item)&&f.amount(item)==1,"Duplicate study retains item");
                f.clearInventory();
            }
            Native950FeatureState.capture(p).commit(p);publish(p);
            check(Native950Achievements.complete(p,2745),"Ancient studies survive state restore");
        }
    }
    private static void technology()throws Exception{
        try(Native950InventionP2Fixture f=new Native950InventionP2Fixture("achievement-tech")){
            f.inventor();Player p=f.player;Native950InventionTechTree.State s=Native950InventionTechTree.state(p);
            check(Native950InventionTechTree.specialise(p,1),"Specialisation succeeds");
            List<Native950InventionTechTree.Cell> cells=new ArrayList<>(Native950InventionTechTree.cells());
            cells.sort(Comparator.comparingInt(c->c.tier));int bought=0;
            for(Native950InventionTechTree.Cell cell:cells){
                s.currency[cell.tree-1]=0;Native950InventionTechTree.save(p,s);
                check(!Native950InventionTechTree.purchase(p,cell.blueprintId),"Unfunded blueprint purchase refused");
                publish(p);check(!Native950Achievements.complete(p,2742),"Incomplete tech trees do not complete");
                s.currency[cell.tree-1]=cell.cost;Native950InventionTechTree.save(p,s);
                check(Native950InventionTechTree.purchase(p,cell.blueprintId)&&s.currency[cell.tree-1]==0,"Blueprint purchased for exact cost");
                bought++;publish(p);check(Native950Achievements.complete(p,2742)==(bought==cells.size()),"Technology achievement at final purchase only");
            }
            check(bought==15,"All fifteen technology blueprints tested");
            Native950FeatureState.capture(p).commit(p);publish(p);check(Native950Achievements.complete(p,2742),"Purchased trees survive restore");
        }
    }
    private static void generator()throws Exception{
        try(Native950InventionP2Fixture f=new Native950InventionP2Fixture("achievement-generator")){
            f.inventor();Player p=f.player;Native950InventionMachines.State s=Native950InventionMachines.state(p);
            s.generator=3;s.charge=490000;Native950InventionMachines.save(p,s);publish(p);
            check(!Native950Achievements.complete(p,2741),"Exactly 490000 does not satisfy over 490000");
            check(Native950InventionMachines.addCharges(p)==0,"No divine charges refuses charge transaction");publish(p);
            check(!Native950Achievements.complete(p,2741),"Refused charge transaction does not award");
            f.give(Native950InventionMachines.DIVINE_CHARGE,1);
            check(Native950InventionMachines.addCharges(p)==1&&s.charge==493000,"Actual charge transaction crosses threshold");
            check(Native950Achievements.complete(p,2741),"Crossing threshold is recorded immediately");
            check(Native950InventionMachines.removeCharges(p)>0,"Actual charge withdrawal succeeds");
            Native950FeatureState.capture(p).commit(p);publish(p);
            check(Native950Achievements.complete(p,2741),"Earned generator achievement survives withdrawal and restore");
        }
    }
    private static void discoveries()throws Exception{
        try(Native950InventionP2Fixture f=new Native950InventionP2Fixture("achievement-discoveries")){
            f.inventor();Player p=f.player;byte[] bits=new byte[Native950InventionDiscovery.SAVED_BYTES];
            int count=0;Set<String> mapped=new HashSet<>();
            for(Native950InventionBlueprints.Blueprint blueprint:Native950InventionBlueprints.table()){
                if(Native950InventionDiscovery.isResearchRow(blueprint.index))Native950InventionResearch.restore(p,blueprint.index-Native950InventionBlueprints.JUNK_FIRST+1);
                else bits[blueprint.index>>3]|=1<<(blueprint.index&7);
                Native950InventionDiscovery.restore(p,bits);publish(p);count++;
                int varp=Native950InventionClientVars.BLUEPRINT_VARPS[blueprint.id/32],shift=blueprint.id%32;
                boolean matched=false;
                for(Native950AchievementDefinitions.Condition c:Native950AchievementDefinitions.get(3274).completion)
                    if(c.ids[0]==varp&&c.shift==shift){matched=true;check(c.width==1,"One bit per blueprint");mapped.add(varp+":"+shift);}
                check(matched,"Actual native blueprint maps to achievement checklist "+blueprint.name);
                check(((p.getVarsManager().getValue(varp)>>>shift)&1)==1,"Saved blueprint publishes actual bit "+blueprint.name);
                check(Native950Achievements.complete(p,3274)==(count==159),"All 159 discoveries required, including signed bit31");
            }
            check(mapped.size()==159,"All 159 cache achievement entries have a native owner");
            // Finish a real discovery after restoring every other blueprint to establish the event-to-publisher path.
            Native950InventionBlueprints.Blueprint last=Native950InventionBlueprints.byId(123);
            bits[last.index>>3]&=~(1<<(last.index&7));Native950InventionDiscovery.restore(p,bits);publish(p);
            check(!Native950Achievements.complete(p,3274),"One missing generator blueprint remains incomplete");
            WorldObject station=Native950InventionDiscoveryUiAcceptance.station(f);
            try{
                check(Native950InventionDiscovery.completeNative(p,station,last.index,5)>=0,"Actual completed native discovery commits blueprint");
                publish(p);check(Native950Achievements.complete(p,3274),"Last real discovery completes checklist");
                byte[] saved=Native950InventionDiscovery.snapshot(p);Native950InventionDiscovery.restore(p,null);publish(p);
                check(!Native950Achievements.complete(p,3274),"Clearing owner state clears published discovery bits");
                Native950InventionDiscovery.restore(p,saved);publish(p);check(Native950Achievements.complete(p,3274),"Discovery restore restores achievement");
            }finally{World.removeObject(station);}
        }
    }
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{ancient();technology();generator();discoveries();return null;}).get(180,TimeUnit.SECONDS);
        check(CoresManager.getNative950Scheduler().failed()==0,"No scheduler failures");System.out.println("PASS: Invention achievements "+checks+" checks");System.exit(0);
    }
}
