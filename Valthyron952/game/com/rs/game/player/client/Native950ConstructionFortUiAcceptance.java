package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Real map table and encrypted Make-X inputs, including resource/project transaction boundaries. */
public final class Native950ConstructionFortUiAcceptance {
    static int checks;
    static void check(boolean b,String text){checks++;if(!b)throw new AssertionError(text);}
    static Native950ProductionMenu menu(Native950QuestTestFixture f){return f.player.getInterfaceManager().getNative950ProductionMenu();}
    public static void main(String[] args)throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{try(Native950QuestTestFixture f=new Native950QuestTestFixture("fortnative",new WorldTile(3286,3553,0))){run(f);}return null;}).get(240,TimeUnit.SECONDS);
        System.out.println("PASS Fort native Make-X: "+checks+" checks.");
    }
    static void reset(Native950QuestTestFixture f,WorldObject table){
        f.input.walking();f.player.getControlerManager().removeControlerWithoutCheck();f.clearInventory();
        Native950FeatureState.put(f.player,135,null);Native950ConstructionFort.forget(f.player);
        f.player.getSkills().setXpWithoutRefresh(Skills.CONSTRUCTION,Skills.getXPForLevel(Skills.CONSTRUCTION,110));
        f.player.getSkills().setLevelWithoutRefresh(Skills.CONSTRUCTION,110);f.approach(table);f.run(2);
    }
    static void materials(Native950QuestTestFixture f,Native950ConstructionFort.Plan plan){for(int[] m:plan.materials)f.give(m[1],m[2]);}
    static void open(Native950QuestTestFixture f,WorldObject table){f.objectClick(table,1,table.getId());f.run(2);check(menu(f).isNativeOpen(),"Actual table opens native Make-X");}
    static void select(Native950QuestTestFixture f,int id){
        Native950ProductionUiCatalog.Category cat=Native950ProductionUiCatalog.byId(menu(f).currentCategoryId());
        if(!cat.containsDisplay(id)) {
            boolean wall=Native950ConstructionFort.plan(id).kind==Native950ConstructionFort.Kind.WALL;
            if(wall!=(cat.id==16783)){f.button(1371,14,1,-1,-1);check(menu(f).isToolSelectionOpen(),"Real tool chooser switches blueprint catalogues");f.response(1179,17);}
            cat=Native950ProductionUiCatalog.byId(menu(f).currentCategoryId());
            if(!cat.containsDisplay(id)&&!wall){f.button(1371,28,1,-1,-1);f.button(1477,897,1,id==54443||id==54835?1:0,-1);}
            cat=Native950ProductionUiCatalog.byId(menu(f).currentCategoryId());
        }
        int ordinal=-1;for(int i=0;i<cat.displayIds.length;i++)if(cat.displayIds[i]==id)ordinal=i;
        check(ordinal>=0,"Native blueprint is in selected category "+id);
        f.button(1371,22,1,1+4*ordinal,id);check(menu(f).selectedDisplayId()==id,"Actual product ordinal selects "+id);
    }
    static void run(Native950QuestTestFixture f)throws Exception {
        WorldObject table=Native950ConstructionSkills11P2Acceptance.object(125059,3287,3555);
        check(Native950ConstructionFort.verifyCacheBindings().isEmpty(),"All existing43 cache plans match");
        for(Native950ConstructionFort.Plan plan:Native950ConstructionFort.plans())check(!Native950ProductionUiCatalog.forProduct(plan.item).isEmpty(),"Mapped native plan "+plan.item);
        reset(f,table);f.give(54452,4);f.give(54453,10);f.give(54460,2);f.give(54461,4);double xp=f.player.getSkills().getXp(Skills.CONSTRUCTION);
        open(f,table);check(menu(f).currentCategoryId()==16787,"Buildings category uses real16787");select(f,54419);
        check(menu(f).maximumQuantity()==1,"One project maximum despite excess frames");
        f.button(1371,20,1,9999,-1);check(menu(f).selectedQuantity()==1,"Forged large quantity ignored");
        f.button(1370,30,1,-1,-1);f.response(1188,8);check(Native950ConstructionFort.state(f.player).active()==0,"Wrong packet kinds cannot start blueprint");
        f.response(1370,30);check(Native950ConstructionFort.state(f.player).active()==54419,"Actual Make starts workshop");
        check(f.amount(54452)==0&&f.amount(54453)==6&&f.amount(54460)==0&&f.amount(54461)==0,"Mixed noted inputs consumed exactly");
        check(f.amount(54419)==0&&f.player.getSkills().getXp(Skills.CONSTRUCTION)==xp,"Blueprint is neither carried output nor immediate XP");
        f.response(1370,30);check(f.amount(54453)==6,"Duplicate Make cannot consume again");
        Native950ConstructionFortUi.open(f.player,table);Native950PofDialogue dialogue=Native950PofDialogue.current(f.player);
        check(dialogue!=null,"Active project keeps documented scrap conversation");dialogue.proceed();dialogue.choose(0);f.drain();
        check(menu(f).isNativeOpen()&&Native950ConstructionFort.state(f.player).active()==0&&f.amount(54453)==6,"Scrap removes project without refund and reopens Make-X");
        reset(f,table);Native950ConstructionSkills11P2Acceptance.fort(f.player,"workshop",1);materials(f,Native950ConstructionFort.plan(54431));open(f,table);select(f,54431);f.response(1370,30);
        check(Native950ConstructionFort.state(f.player).active()==54431,"Native wall/gate page starts actual fortification");
        reset(f,table);Native950ConstructionSkills11P2Acceptance.fort(f.player,"workshop",1);materials(f,Native950ConstructionFort.plan(54443));materials(f,Native950ConstructionFort.plan(54419));open(f,table);select(f,54443);f.response(1370,30);
        check(Native950ConstructionFort.state(f.player).active()==54443,"Misc dropdown starts lodestone");
        reset(f,table);materials(f,Native950ConstructionFort.plan(54420));open(f,table);
        int chosen=menu(f).selectedDisplayId();f.button(1371,22,1,5,54420);check(menu(f).selectedDisplayId()==chosen,"Unbuilt previous tier cannot be forged into offer");
        reset(f,table);materials(f,Native950ConstructionFort.plan(54419));open(f,table);select(f,54419);f.move(3200,3200,0);f.response(1370,30);
        check(Native950ConstructionFort.state(f.player).active()==0&&f.amount(54453)==8,"Remote selection cannot debit materials");
        reset(f,table);materials(f,Native950ConstructionFort.plan(54419));open(f,table);select(f,54419);f.closeModal();f.response(1370,30);
        check(Native950ConstructionFort.state(f.player).active()==0&&f.amount(54453)==8,"Closed menu cannot start project");
        for(int mode=0;mode<5;mode++){
            final int test=mode;reset(f,table);materials(f,Native950ConstructionFort.plan(54419));
            f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int amount){
                if(test==0)return false;
                if(test==1){int slot=player.getInventory().items.lookupSlot(id);player.getInventory().items.set(slot,new Item(id,amount));}
                if(test==2)Native950FeatureState.put(player,65000,new byte[]{7});
                if(test==3)player.setLocation(new WorldTile(3200,3200,0));
                if(test==4)check(!Native950ConstructionFort.start(player,Native950ConstructionFort.plan(54419)),"Reentrant blueprint start refused");
                return true;
            }});
            open(f,table);select(f,54419);f.response(1370,30);
            check(Native950ConstructionFort.state(f.player).active()==(test==4?54419:0),"Callback safety mode "+test);
            check(f.amount(54453)==(test==4?0:8)&&f.amount(54461)==(test==4?0:6),"Callback custody mode "+test);
        }
        reset(f,table);materials(f,Native950ConstructionFort.plan(54419));Native950FeatureState baseline=Native950FeatureState.stored(f.player),crowded=baseline;
        for(int tag=60000;tag<60500;tag++){try{crowded=crowded.with(tag,new byte[]{7});}catch(IllegalArgumentException full){break;}}crowded.commit(f.player);
        open(f,table);select(f,54419);f.response(1370,30);
        check(Native950ConstructionFort.state(f.player).active()==0&&f.amount(54453)==8&&f.amount(54461)==6,"Full save envelope keeps all materials and no project");
        baseline.commit(f.player);reset(f,table);materials(f,Native950ConstructionFort.plan(54419));Native950FeatureState.put(f.player,135,new byte[]{99});Native950ConstructionFort.forget(f.player);
        check(!Native950ConstructionFort.start(f.player,Native950ConstructionFort.plan(54419))&&f.amount(54453)==8&&Native950FeatureState.stored(f.player).get(135)[0]==99,"Unknown saved version preserved without debit");
        for(Native950ConstructionFort.Plan plan:Native950ConstructionFort.plans()){
            reset(f,table);Native950ConstructionFort.State state=Native950ConstructionFort.state(f.player);
            for(Native950ConstructionFort.Site site:Native950ConstructionFort.sites())if(site.building())state.built.put(site.key,3);
            if(plan.item==54831)state.built.put("borderwall",1);
            Native950ConstructionFort.save(f.player,state);materials(f,plan);double before=f.player.getSkills().getXp(Skills.CONSTRUCTION);
            open(f,table);select(f,plan.item);check(menu(f).maximumQuantity()==1,"Earned materials admit plan "+plan.item);
            f.response(1370,30);check(state.active()==plan.item,"Encrypted native Make starts every blueprint "+plan.item);
            for(int[] m:plan.materials)check(f.amount(m[1])==0,"Exact material consumption for "+plan.item);
            check(f.amount(plan.item)==0&&f.player.getSkills().getXp(Skills.CONSTRUCTION)==before,"No fake item or immediate XP for "+plan.item);
        }
    }
}
