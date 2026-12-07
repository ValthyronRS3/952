package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.cores.CoresManager;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import com.rs.network.protocol.modern950.Native950Packets;
import java.io.*;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Actual ISAAC workbench choices and engine restoration, seven complete sets, full save codec and title Apply. */
public final class Native950AchievementArchaeologyExpertsAcceptance {
    static int checks,restorations,inputs;
    static void check(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
    static Native950QuestTestFixture fixture(String name)throws Exception{Native950QuestTestFixture f=new Native950QuestTestFixture(name,new WorldTile(3217,3258,0));Native950ArchaeologyQualificationsAcceptance.intern(f.player);return f;}
    static Native950Production.Recipe recipe(int id){for(Native950Production.Recipe r:Native950Archaeology.recipes())if(r.produced()[0].getId()==id)return r;throw new AssertionError("Missing recipe "+id);}
    static boolean done(Player p,int task){return Native950Achievements.complete(p,task);}
    static WorldObject bench(Native950QuestTestFixture f){
        for(int y=3255;y<3290;y++)for(int x=3205;x<3250;x++){
            WorldObject o=new WorldObject(115421,10,0,x,y,0);boolean clear=true;
            for(int dx=-1;dx<=o.getDefinitions().sizeX;dx++)for(int dy=-1;dy<=o.getDefinitions().sizeY;dy++)if(!World.isFloorFree(0,x+dx,y+dy,1))clear=false;
            if(!clear)continue;World.spawnObject(o);f.approach(o);return o;
        }throw new AssertionError("No workbench fixture tile");
    }
    static void supplies(Native950QuestTestFixture f,Native950Production.Recipe r){
        f.input.walking();f.clearInventory();f.level(Skills.ARCHAEOLOGY,120);int[] stock=new int[64];
        for(Item in:r.consumed()){int slot=Native950Archaeology.materialSlot(in.getId());if(slot>=0)stock[slot]+=in.getAmount();else f.give(in.getId(),in.getAmount());}
        Native950Archaeology.restoreMaterials(f.player,stock);f.run(2);
    }
    static void select(Native950QuestTestFixture f,WorldObject o,Native950Production.Recipe r){
        String label=Native950Production.name(r.produced()[0].getId())+" (level "+r.level+")";
        List<Native950ProductionMenu.Choice> list=Native950Archaeology.choices(f.player,o);int at=-1;
        for(int i=0;i<list.size();i++)if(list.get(i).label.equals(label))at=i;
        check(at>=0,"Actual workbench offers "+r.produced()[0].getId());
        f.objectClick(o,1,o.getId());f.run(1);
        check(f.player.getNative950Dialogues().isOpen(1188),"Encrypted workbench opens actual production choices");
        for(int page=0;page<at/3;page++)f.response(1188,23);
        f.response(1188,8+(at%3)*5);f.response(1188,8);
        check(f.player.getActionManager().getAction()!=null,"Encrypted Make1 starts actual restoration");
    }
    static void restore(Native950QuestTestFixture f,WorldObject o,int id){
        Native950Production.Recipe r=recipe(id);supplies(f,r);double xp=f.xp(Skills.ARCHAEOLOGY);int previous=Native950ArchaeologyState.progress(f.player).restored;
        select(f,o,r);f.run(3);
        check(f.amount(id)==1,"Actual restored output "+id);for(Item in:r.consumed())check(f.amount(in.getId())==0,"Backpack ingredients consumed "+id+"/"+in.getId());
        for(int amount:Native950Archaeology.materials(f.player))check(amount==0,"Material store consumed once "+id);
        check(Math.abs(f.xp(Skills.ARCHAEOLOGY)-xp-r.xp)<0.1,"Actual XP once "+id);
        check(Native950ArchaeologyState.progress(f.player).restored==previous+1,"Lifetime restored counter once "+id);restorations++;
    }
    static void title(Native950QuestTestFixture f,int struct){
        List<Native950Packets.Packet> ribbon=Arrays.asList(Native950Packets.openSub(1477,65,1431,true));
        Native950World.mirrorBootstrapInterfaces(f.player,ribbon);for(Native950Packets.Packet p:ribbon)f.channel.write(p);
        f.button(1431,0,1,1,-1);f.run(1);f.button(1477,715,1,19,-1);f.run(1);
        check(f.player.getVarsManager().getBitValue(673)==3,"Encrypted Titles page opens");
        RS3ClientScriptMap map=RS3ClientScriptMap.getMap(5991);int row=-1;
        for(int i=0;i<map.getSize();i++)if(map.getIntValue(i)==struct)row=i;
        check(row>=0,"Exact cache title row "+struct);
        int grid=RS3ClientScriptMap.getMap(5961).getIntValue(GeneralRequirementMap.getMap(struct).getIntValue(2532))&65535;
        f.button(1311,grid,1,row*3,-1);f.run(1);f.button(1311,478,1,-1,-1);f.run(1);f.closeModal();f.run(1);
    }
    static void allCultures()throws Exception{
        Native950QuestTestFixture f=fixture("expert-all");WorldObject o=bench(f);
        try{
            for(Native950AchievementArchaeologyExperts.Culture c:Native950AchievementArchaeologyExperts.cultures()){
                check(!done(f.player,c.task)&&!Native950AchievementTitles.owned(f.player,c.title),"Expert begins unearned "+c.task);
                title(f,c.title);check(f.player.getAppearence().getTitleId()!=GeneralRequirementMap.getMap(c.title).getIntValue(2543),"Locked title Apply refuses "+c.task);
                for(int index=0;index<c.items.length;index++){
                    restore(f,o,c.items[index]);check(Native950AchievementArchaeologyExperts.count(f.player,c)==index+1,"One distinct receipt "+c.task+"/"+index);
                    check(done(f.player,c.task)==(index==c.items.length-1),"Requires every distinct artefact "+c.task+"/"+index);
                    if(index==0){byte[] before=Native950FeatureState.stored(f.player).get(301);restore(f,o,c.items[index]);check(Arrays.equals(before,Native950FeatureState.stored(f.player).get(301)),"Duplicate restore earns XP/output but no extra distinct receipt "+c.task);}
                    if(index==c.items.length/2){inputs+=f.inputs;f=f.relog("expert-half");check(Native950AchievementArchaeologyExperts.count(f.player,c)==index+1&&!done(f.player,c.task),"Partial distinct set survives complete codec "+c.task);}
                }
                VarBitDefinitions bit=VarBitDefinitions.getClientVarpBitDefinitions(c.bit);f.drain();
                check(((f.varps.getOrDefault(bit.baseVar,0)>>>bit.startBit)&1)==1,"Parsed native parent varp publishes Expert bit "+c.task);
                title(f,c.title);int appearance=GeneralRequirementMap.getMap(c.title).getIntValue(2543);
                check(Native950AchievementTitles.owned(f.player,c.title)&&f.player.getAppearence().getTitleId()==appearance,"Earned exact Expert title applies "+c.task);
                inputs+=f.inputs;f=f.relog("expert-title");Native950CustomizationsUi.bootstrap(f.player);f.drain();check(done(f.player,c.task)&&f.player.getAppearence().getTitleId()==appearance,"Full codec preserves completed set and applied title "+c.task);
            }
            for(Native950AchievementArchaeologyExperts.Culture c:Native950AchievementArchaeologyExperts.cultures())check(done(f.player,c.task),"All seven completed sets persist together "+c.task);
            check(Native950ArchaeologyState.progress(f.player).restored==228,"221 unique and seven duplicate successful restorations");
            inputs+=f.inputs;
        }finally{World.removeObject(o);f.close();}
    }
    static int size(Player p)throws Exception{ByteArrayOutputStream b=new ByteArrayOutputStream();Native950FeatureState.stored(p).encode(new DataOutputStream(b));return b.size();}
    static void fill(Player p,int leave)throws Exception{
        int remain=Native950FeatureState.MAX_BYTES-size(p)-leave,tag=64000;
        while(remain>=6){int n=Math.min(Native950FeatureState.MAX_FIELD_BYTES,remain-6),left=remain-6-n;if(left>0&&left<6)n-=6-left;Native950FeatureState.put(p,tag++,new byte[n]);remain-=n+6;}
    }
    static void refused()throws Exception{
        Native950AchievementArchaeologyExperts.Culture c=Native950AchievementArchaeologyExperts.cultures().get(0);Native950Production.Recipe r=recipe(c.items[0]);
        try(Native950QuestTestFixture f=fixture("expert-fakes")){
            f.give(c.items[0],1);Native950ArchaeologyState.Progress s=Native950ArchaeologyState.progress(f.player);s.restored=100000;Native950ArchaeologyState.store(f.player,s);
            Native950AchievementSources.publish(f.player);check(Native950AchievementArchaeologyExperts.count(f.player,c)==0&&!done(f.player,c.task),"Owned artefact and huge lifetime counter cannot grant distinct Expert credit");
            Native950ArchaeologyCollections.Collection collection=null;for(Native950ArchaeologyCollections.Collection x:Native950ArchaeologyCollections.all())if(x.name.equals("Museum - "+c.name+" I"))collection=x;
            f.clearInventory();for(int id:collection.artefacts)f.give(id,1);check(Native950ArchaeologyCollections.handIn(f.player,collection),"Actual collection hand-in succeeds");
            check(Native950AchievementArchaeologyExperts.count(f.player,c)==0&&!done(f.player,c.task),"Donating a full collection cannot impersonate restoring it");inputs+=f.inputs;
        }
        for(int mode=0;mode<10;mode++)try(Native950QuestTestFixture f=fixture("expert-refusal"+mode)){
            WorldObject o=bench(f);try{
                supplies(f,r);byte[] before=Native950FeatureState.stored(f.player).get(301);int[] stock=Native950Archaeology.materials(f.player);double xp=f.xp(Skills.ARCHAEOLOGY);final int mutation=mode;
                if(mode==4){TreeMap<Integer,Integer> full=new TreeMap<>();for(int i=0;i<Native950AchievementEvents.MAX_ENTRIES;i++)full.put(i+1,1);Native950FeatureState.put(f.player,301,Native950AchievementEvents.encode(full));before=Native950FeatureState.stored(f.player).get(301);}
                if(mode==5)fill(f.player,0);
                if(mode==9){Native950FeatureState.put(f.player,80,null);Native950FeatureState.put(f.player,301,Native950AchievementEvents.encode(new TreeMap<Integer,Integer>(){{put(c.key(c.items[0]),1);}}));fill(f.player,150);before=Native950FeatureState.stored(f.player).get(301);}
                if(mode==2||mode==3||mode==6||mode==7||mode==8)f.player.getControlerManager().startControler(new Controller(){public void start(){}
                    public boolean canDeleteInventoryItem(int id,int amount){if(mutation==2)return false;if(mutation==3)Native950FeatureState.put(player,63999,new byte[]{1});if(mutation==6)player.getActionManager().forceStop();if(mutation==7)player.getControlerManager().removeControlerWithoutCheck();return true;}
                    public boolean canAddInventoryItem(int id,int amount){return mutation!=8;}
                });
                select(f,o,r);
                if(mode==0)f.input.walking();if(mode==1)f.player.getSkills().setLevelWithoutRefresh(Skills.ARCHAEOLOGY,1);
                f.run(3);
                check(f.amount(c.items[0])==0&&f.xp(Skills.ARCHAEOLOGY)==xp,"Refused/cancelled restoration awards no output/XP "+mode);
                for(Item in:Native950Archaeology.backpackInputs(r))check(f.amount(in.getId())==in.getAmount(),"Refused restoration preserves damaged artefact "+mode);
                check(Arrays.equals(stock,Native950Archaeology.materials(f.player))&&Arrays.equals(before,Native950FeatureState.stored(f.player).get(301)),"Refused restoration preserves material store and receipt journal "+mode);
                check(Native950ArchaeologyState.progress(f.player).restored==0&&!done(f.player,c.task),"Refusal cannot award lifetime count/completion "+mode);inputs+=f.inputs;
                if(mode==3)check(Arrays.equals(Native950FeatureState.stored(f.player).get(63999),new byte[]{1}),"Controller feature mutation retained without overwritten state");
            }finally{World.removeObject(o);f.player.getControlerManager().removeControlerWithoutCheck();}
        }
    }
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{check(Native950AchievementArchaeologyExperts.cultures().size()==7,"All seven verified culture tables");allCultures();refused();return null;}).get(300,TimeUnit.SECONDS);
        check(CoresManager.getNative950Scheduler().failed()==0,"Native scheduler remains healthy");
        System.out.println("PASS Archaeology Experts: "+checks+" checks; "+restorations+" actual paid restores; "+inputs+" encrypted inputs; seven distinct sets/titles, refusal and full codec relogs");System.exit(0);
    }
}
