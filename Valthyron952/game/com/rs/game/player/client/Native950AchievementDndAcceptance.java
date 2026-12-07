package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

/** Real D&D actions and reward claims, including distinct-day dust accounting and refusal paths. */
public final class Native950AchievementDndAcceptance {
    private static int checks;
    private static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);checks++;}
    private static void runesphere()throws Exception{
        Native950DndRunesphere sphere=Native950DndRunesphere.live();sphere.schedule=false;sphere.random=Native950BossRandom.scripted(0);
        check(sphere.spawn(1),"Runesphere spawns on actual island");while(sphere.layer>=0)sphere.shed();
        LongSupplier clock=Native950Dnd.clock;long start=Native950Dnd.now();
        Native950QuestTestFixture f=new Native950QuestTestFixture("dust-counts",new WorldTile(sphere.sphere).transform(1,0,0));
        try{
            f.approachNpc(sphere.sphere);f.npcClick(sphere.sphere,1);f.run(3);
            check(!Native950Achievements.complete(f.player,2829),"Empty hand-in cannot award");f.give(Native950Runespan.DUST,1);
            f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){return false;}});
            check(sphere.handIn(f.player)==0&&f.amount(Native950Runespan.DUST)==1&&!Native950Achievements.complete(f.player,2829),"Vetoed dust exchange preserves item and achievement");
            f.player.getControlerManager().forceStop();f.clearInventory();
            int[] ids={2829,2830,2831,2832},thresholds={1,5,10,25};
            for(int day=0;day<25;day++){
                final long now=start+day*Native950Dnd.DAY_MS;Native950Dnd.clock=()->now;
                for(int repeat=0;repeat<2;repeat++){
                    f.give(Native950Runespan.DUST,1);double xp=f.xp(Skills.RUNECRAFTING);
                    f.approachNpc(sphere.sphere);f.npcClick(sphere.sphere,1);f.run(3);
                    check(f.amount(Native950Runespan.DUST)==0&&f.xp(Skills.RUNECRAFTING)==xp+25,"Actual pure-energy click consumes dust for XP");
                    check(f.player.getVarsManager().getBitValue(42425)==day+1,"At most one achievement hand-in per day "+day+":"+repeat);
                    for(int i=0;i<ids.length;i++)check(Native950Achievements.complete(f.player,ids[i])==(day+1>=thresholds[i]),"Exact distinct-day tier "+ids[i]+":"+day);
                }
                if(day%6==0)f=f.relog("dust-counts");
            }
            f.give(Native950Runespan.DUST,1000);check(sphere.handIn(f.player)==998,"Remaining daily capacity honored");
            check(sphere.handIn(f.player)==0&&f.amount(Native950Runespan.DUST)==2,"Daily cap refuses extra dust");
            f=f.relog("dust-save");for(int id:ids)check(Native950Achievements.complete(f.player,id),"Dust tiers survive character relog "+id);
        }finally{Native950Dnd.clock=clock;sphere.clear();f.close();}
    }
    private static void star()throws Exception{
        Native950DndShootingStar stars=Native950DndShootingStar.live();stars.nextFall=Long.MAX_VALUE;stars.random=Native950BossRandom.scripted(.99);
        Native950DndShootingStar.Site site=null;for(Native950DndShootingStar.Site s:Native950DndShootingStar.SITES)if(s.pin.getX()==3231&&s.pin.getY()==3156)site=s;
        Native950DndShootingStar.Star star=stars.land(site,2);check(star!=null,"Real swamp star lands");for(int i=0;i<Native950DndShootingStar.EARLY_WINDOW;i++)stars.worldTick();
        Native950QuestTestFixture f=new Native950QuestTestFixture("star-counts",star.tile.transform(-2,0,0));
        try{
            f.level(Skills.MINING,99);f.give(45467,1);f.approach(star.object);f.objectClick(star.object,1,star.object.getId());
            for(int ticks=0;ticks<1000&&f.amount(Native950DndShootingStar.STARDUST)<200;ticks++){
                stars.worldTick();f.run(1);int dust=f.amount(Native950DndShootingStar.STARDUST);
                check(Native950Achievements.complete(f.player,2786)==(dust>=200),"Star task follows actual delivered dust "+dust);
            }
            check(f.amount(Native950DndShootingStar.STARDUST)==200,"Two hundred real mining yields earned");f.player.getActionManager().forceStop();
            f=f.relog("star-save");check(Native950Achievements.complete(f.player,2786),"Star task survives relog");
            // At the stack limit the doubled roll can deliver only one; the contribution must count that one.
            f.clearInventory();f.give(45467,1);f.give(Native950DndShootingStar.STARDUST,Integer.MAX_VALUE-1);
            Native950DndShootingStar.extendBuff(f.player,60000);stars.random=Native950BossRandom.scripted(0);
            check(stars.swing(f.player,star)&&f.amount(Native950DndShootingStar.STARDUST)==Integer.MAX_VALUE,"One-dust fallback commits at stack limit");
            check(star.dust.get("star-save")==1,"Fallback counts delivered one, not rolled two");
        }finally{stars.clear();f.close();}
    }
    private static void tree()throws Exception{
        Native950DndEvilTree trees=Native950DndEvilTree.live();trees.nextSprout=Long.MAX_VALUE;trees.random=Native950BossRandom.scripted(0);
        Native950DndEvilTree.Site site=null;for(Native950DndEvilTree.Site s:Native950DndEvilTree.SITES)if(s.pin.getX()==3092&&s.pin.getY()==3232)site=s;
        Native950DndEvilTree.Tree tree=trees.plant(site,Native950DndEvilTree.TYPES[0]);
        for(int i=0;i<5*Native950DndEvilTree.STAGE_TICKS+5;i++)trees.worldTick();
        Native950QuestTestFixture f=new Native950QuestTestFixture("tree-counts",tree.centre().transform(-3,0,0));
        try{
            f.level(Skills.WOODCUTTING,99);f.give(1359,1);trees.claim(f.player,tree);
            check(!Native950Achievements.complete(f.player,2933),"Live tree cannot award claim");
            f.approach(tree.roots[2]);f.objectClick(tree.roots[2],1,Native950DndEvilTree.ROOT);
            for(int i=0;i<100&&tree.roots[2]!=null;i++){trees.worldTick();f.run(1);}
            check(tree.roots[2]==null,"Actual root action clears access");
            f.approach(tree.object);f.objectClick(tree.object,1,tree.object.getId());
            for(int i=0;i<30&&tree.share(f.player.getUsername()).points==0;i++){trees.worldTick();f.run(1);}
            check(tree.share(f.player.getUsername()).points>0,"Actual tree action earns participation");tree.hp=1;
            for(int i=0;i<30&&tree.stage!=Native950DndEvilTree.Stage.FALLEN;i++){trees.worldTick();f.run(1);}
            check(tree.stage==Native950DndEvilTree.Stage.FALLEN&&!Native950Achievements.complete(f.player,2933),"Felling alone leaves reward-claim task incomplete");
            f.objectClick(tree.object,1,tree.object.getId());f.run(3);
            check(Native950Achievements.complete(f.player,2933)&&Native950Dnd.get(f.player,"eviltree.felled")==1,"Actual eligible reward claim awards Hacks");
            f.objectClick(tree.object,1,tree.object.getId());f.run(3);check(Native950Dnd.get(f.player,"eviltree.felled")==1,"Repeated reward claim refused");
            f=f.relog("tree-save");check(Native950Achievements.complete(f.player,2933),"Tree achievement survives relog");
        }finally{trees.clear();f.close();}
    }
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{
            if(args.length>1&&"regression".equals(args[1])){
                Native950DndAcceptance.sys=Native950BSysDistractions.live();
                Native950DndAcceptance.shootingStar();Native950DndAcceptance.evilTree();Native950DndAcceptance.runesphere();
                System.out.println("PASS: native star/tree/runesphere regression, "+Native950DndAcceptance.checks+" checks");
            }else{runesphere();star();tree();}
            return null;
        }).get(240,TimeUnit.SECONDS);
        System.out.println("PASS: D&D achievements, "+checks+" action, daily-boundary, delivery and relog checks");System.exit(0);
    }
}
