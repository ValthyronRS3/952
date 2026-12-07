package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Collections;
import java.util.concurrent.TimeUnit;

/** Real-cache, real-player, encrypted-router acceptance for upgrade projects. No listener or save writes. */
public final class Native950FletchingProjectsAcceptance {
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{
            Native950FletchingProjects.verifyCacheBindings();
            check(Native950FletchingProjects.all().size()==18,"18 projects");
            try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
                WorldObject bench=f.station(131892);
                timingAndDrain(f,bench);
                materialsAndPersistence(f,bench);
                everyProject(f,bench);
                orderedAndLimited(f,bench);
                routing(f,bench);
            }
            return null;
        }).get(180,TimeUnit.SECONDS);
        System.out.println("PASS: 18 Fletching upgrades, persistent item state, four-tick work, level drains, wood-box transaction, session caps, martial XP/donation, and encrypted routing");
    }
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    private static Native950FletchingProjects.Row row(int id){return Native950FletchingProjects.row(id);}
    private static void setup(Native950ProductionUiAcceptance.Fixture f,Native950FletchingProjects.Row row){
        f.clear();f.level(Skills.FLETCHING,row.level);Native950WoodcuttingItems.restore(f.player,new int[0]);
        f.give(row.predecessor,1);
        if(row.logs>27){f.give(58253,1);Native950WoodcuttingItems.restore(f.player,new int[]{58253,1,58250,row.logs});}
        else if(row.logs>0)f.give(58250,row.logs);
        f.run(2);
    }
    private static Item first(Native950ProductionUiAcceptance.Fixture f){int slot=Native950FletchingUnfinished.first(f.player);return slot<0?null:f.player.getInventory().getItem(slot);}
    private static void finish(Native950ProductionUiAcceptance.Fixture f,WorldObject bench){
        for(int ticks=0;ticks<3000;ticks++){
            if(first(f)==null&&!f.player.getActionManager().hasSkillWorking())return;
            if(!f.player.getActionManager().hasSkillWorking())check(Native950FletchingProjects.resume(f.player,bench),"resume");
            f.run(1);
        }
        throw new AssertionError("Project did not finish");
    }
    private static void timingAndDrain(Native950ProductionUiAcceptance.Fixture f,WorldObject bench){
        Native950FletchingProjects.Row r=row(58066);setup(f,r);double before=f.xp(Skills.FLETCHING);
        check(Native950FletchingProjects.start(f.player,bench,r,1),"begin start");f.run(2);
        check(first(f)==null&&f.amount(r.predecessor)==1,"materials consumed before three ticks");f.run(1);
        check(first(f)!=null&&Native950FletchingUnfinished.progress(first(f))==0&&f.xp(Skills.FLETCHING)==before,"project creation gives no XP; first="+first(f)+" plain="+f.amount(58111)+" input="+f.amount(r.predecessor)+" xp="+(f.xp(Skills.FLETCHING)-before)+" action="+f.player.getActionManager().getAction());
        f.run(3);check(Native950FletchingUnfinished.progress(first(f))==0,"work before four ticks");f.run(1);
        check(Native950FletchingUnfinished.progress(first(f))==20,"20 progress per four ticks");check(Math.abs(f.xp(Skills.FLETCHING)-before-68)<1e-6,"per-step XP");
        f.level(Skills.FLETCHING,99);before=f.xp(Skills.FLETCHING);f.run(4);
        check(Native950FletchingUnfinished.progress(first(f))==30&&f.xp(Skills.FLETCHING)==before,"drained level gives 10 progress and no XP");
        f.player.getActionManager().forceStop();int progress=Native950FletchingUnfinished.progress(first(f));f.run(12);
        check(Native950FletchingUnfinished.progress(first(f))==progress,"cancelled work advances");
        f.level(Skills.FLETCHING,100);check(Native950FletchingProjects.resume(f.player,null),"inventory resume non-martial");finish(f,bench);
        check(f.amount(r.product)==1,"resumed final product");
        setup(f,r);check(Native950FletchingProjects.start(f.player,bench,r,1),"cancel begin start");f.run(2);f.player.getActionManager().forceStop();f.run(5);
        check(f.amount(r.predecessor)==1&&f.amount(58250)==2&&first(f)==null,"cancel begin ate materials");
        System.out.println("PASS: 3-tick start, 4-tick progress, level drain, cancellation and resume");
    }
    private static void materialsAndPersistence(Native950ProductionUiAcceptance.Fixture f,WorldObject bench){
        Native950FletchingProjects.Row r=row(58070);setup(f,r);
        check(Native950FletchingProjects.maximum(f.player,r.recipe)==1,"wood-box count missing from Make-X");
        int[] saved=Native950WoodcuttingItems.snapshot(f.player);int box=f.slot(58253);Item held=f.player.getInventory().getItem(box);f.player.getInventory().items.set(box,null);
        check(Native950FletchingProjects.refusal(f.player,r.recipe)!=null&&!Native950FletchingProjects.beginOne(f.player,r),"banked box usable");
        check(Arrays.equals(saved,Native950WoodcuttingItems.snapshot(f.player)),"refused box debit");f.player.getInventory().items.set(box,held);
        check(Native950FletchingProjects.beginOne(f.player,r),"32 logs from carried box");
        check(f.amount(r.predecessor)==0&&Native950WoodcuttingItems.stored(f.player,58253,58250)==0,"materials conserved");
        Item project=first(f);Native950FletchingUnfinished.progress(project,1280);
        Item restored=Native950ItemState.decode(Native950ItemState.capture(project).encode()).materialize(58111,1);
        check(Native950FletchingUnfinished.product(restored)==r.product&&Native950FletchingUnfinished.progress(restored)==1280,"save roundtrip");
        check(Native950FletchingUnfinished.examine(restored).contains("1280/2500"),"progress examine");
        setup(f,r);Native950WoodcuttingItems.restore(f.player,new int[]{58253,1,58250,15});f.give(58250,17);
        check(Native950FletchingProjects.beginOne(f.player,r),"mixed backpack/box logs");
        check(f.amount(58250)==0&&Native950WoodcuttingItems.stored(f.player,58253,58250)==0,"mixed logs conservation");
        System.out.println("PASS: 32-log Mk.5 path, carried-box requirement, mixed inventory/box debit and item-state save roundtrip");
    }
    private static void everyProject(Native950ProductionUiAcceptance.Fixture f,WorldObject bench){
        for(Native950FletchingProjects.Row r:Native950FletchingProjects.all()){
            setup(f,r);double before=f.xp(Skills.FLETCHING);
            check(Native950FletchingProjects.start(f.player,bench,r,1),"start "+r.name);finish(f,bench);
            check(f.amount(r.product)==(r.martial?0:1)&&first(f)==null,"completion "+r.name);
            check(Math.abs(f.xp(Skills.FLETCHING)-before-r.xp)<1e-5,"total XP "+r.name+": "+(f.xp(Skills.FLETCHING)-before));
            if(r.martial){
                for(int level:new int[]{r.crossbow?106:105,r.crossbow?109:108}){
                    setup(f,r);f.level(Skills.FLETCHING,level);before=f.xp(Skills.FLETCHING);
                    check(Native950FletchingProjects.start(f.player,bench,r,1),"martial bonus start");finish(f,bench);
                    check(Math.abs(f.xp(Skills.FLETCHING)-before-r.xp*Native950FletchingProjects.martialMultiplier(r,level))<1e-5,"martial level bonus");
                }
                setup(f,r);check(Native950FletchingProjects.beginOne(f.player,r),"martial prep");
                check(!Native950FletchingProjects.resume(f.player,null),"martial worked without bench");
            }
        }
        System.out.println("PASS: all 18 upgrades complete; martial donation and bow/crossbow XP milestones");
    }
    private static void orderedAndLimited(Native950ProductionUiAcceptance.Fixture f,WorldObject bench){
        for(int level:new int[]{100,104,108}){
            Native950FletchingProjects.Row r=row(58070);setup(f,r);f.level(Skills.FLETCHING,level);
            check(Native950FletchingProjects.beginOne(f.player,r)&&Native950FletchingProjects.resume(f.player,null),"cap setup");
            f.run(500);check(first(f)!=null&&Native950FletchingUnfinished.progress(first(f))==Native950FletchingProjects.sessionProgress(level),"session cap "+level);
        }
        Native950FletchingProjects.Row r=row(58066);setup(f,r);f.give(r.predecessor,1);f.give(58250,2);f.run(2);
        check(Native950FletchingProjects.beginOne(f.player,r)&&Native950FletchingProjects.beginOne(f.player,r),"two projects");
        int slot=Native950FletchingUnfinished.first(f.player);Item first=first(f);Native950FletchingUnfinished.progress(first,480);
        double before=f.xp(Skills.FLETCHING);check(Native950FletchingProjects.resume(f.player,null),"ordered resume");f.run(4);
        check(f.amount(r.product)==1&&Native950FletchingUnfinished.progress(first(f))==0,"first project order");
        check(Math.abs(f.xp(Skills.FLETCHING)-before-136)<1e-6,"documented chained final XP");
        f.player.getActionManager().forceStop();
        System.out.println("PASS: level 100/104/108 session limits and first-backpack-item work order");
    }
    private static void routing(Native950ProductionUiAcceptance.Fixture f,WorldObject bench){
        Native950FletchingProjects.Row r=row(58070);setup(f,r);
        f.object(bench,3);f.run(4);check(f.menu().isOpen(),"encrypted workbench Fletch route");f.menu().close();
        f.menu().openChoices("Fletching workbench",Collections.singletonList(new Native950ProductionMenu.Choice(r.recipe,n->Native950FletchingProjects.start(f.player,bench,r,n))));
        check(f.menu().isNativeOpen()&&f.menu().maximumQuantity()==1,"native Make-X with box logs");
        f.nativeButton(1371,20,0,-1);f.response(1370,30);f.run(3);
        check(first(f)!=null&&f.amount(r.predecessor)==0,"encrypted Make-X creates project");
        f.player.getActionManager().forceStop();f.run(2);int before=Native950FletchingUnfinished.progress(first(f));
        f.button(58111,1);f.run(4);check(Native950FletchingUnfinished.progress(first(f))==before+20,"encrypted backpack Fletch resumes");
        f.player.getActionManager().forceStop();f.run(2);
        f.useObject(58111,f.slot(58111),(1473<<16)|5,bench);f.run(7);
        check(Native950FletchingUnfinished.progress(first(f))>before+20,"encrypted item-on-bench resumes");
        System.out.println("PASS: encrypted workbench, native Make-X, backpack Fletch and item-on-workbench routes");
    }
}
