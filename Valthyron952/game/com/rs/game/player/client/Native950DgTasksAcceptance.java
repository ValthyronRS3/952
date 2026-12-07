package com.rs.game.player.client;

import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.player.*;
import com.rs.utils.Utils;
import java.util.*;

/** Earned events through real generated floors, encrypted controls and the character save codec. */
public final class Native950DgTasksAcceptance {
    static int checks;
    static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);System.out.println("ok "+(++checks)+" "+label);Native950AchievementDgAudit.verify();}
    public static void main(String[] args){System.setProperty("dg.only","tasks");Native950DgPass2Acceptance.main(args);}
    static void safe(Player p,int n){Native950DgFloorAcceptance.safe(p,n);}
    static void clearTasks(Player p){byte[] b=new byte[Native950DgTasks.BYTES];b[0]=1;Native950FeatureState.stored(p).with(Native950DgTasks.TAG,b).commit(p);Native950DgTasks.publish(p);}
    static Native950DgFloor start(Native950BossSeamAcceptance.Client c,int floor,int complexity,int size,List<Player> party){
        c.clearInventory();c.move(Native950Dungeoneering.outside());safe(c.player,1);
        final double choose=floor==12?0.5:floor==36?0.9:0;
        Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(choose));
        String result;try{result=Native950Dungeoneering.startFloor(c.player,floor,complexity,size,party,-1,120L+floor);}finally{Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(0));}
        safe(c.player,3);Native950DgFloor f=Native950DgFloorAcceptance.floor(c.player);check(f!=null,"Actual generated floor "+floor+" starts: "+result);return f;
    }
    static void leave(Native950BossSeamAcceptance.Client c){Native950Dungeoneering.exit(c.player,false);safe(c.player,3);}
    static void finish(Native950World w,Native950BossSeamAcceptance.Client c,Native950DgFloor f){
        Native950DgLayout.Room boss=f.layout.boss(),parent=boss.parent();int dir=parent.dirTo(boss);
        f.rooms.get(parent).revealed=true;f.rooms.get(parent).cleared[dir]=true;
        Native950DgFloorAcceptance.standAt(c,f,parent,dir);
        if(!f.rooms.get(boss).revealed){WorldObject o=parent.door(dir)==Native950DgLayout.DOOR_KEY?Native950DgFloorAcceptance.frontObject(f,parent,dir):Native950DgFloorAcceptance.doorObject(f,parent,dir);Native950DgFloorAcceptance.click(c,o);}
        Native950DgFloorAcceptance.click(c,Native950DgFloorAcceptance.doorObject(f,parent,dir));safe(c.player,4);
        Native950DgBossEncounter e=Native950BDungeoneeringFloorBosses.of(c.player);check(e!=null,"Native boss door enters actual encounter");
        if(e.frozen!=null)e.frozen.ate=true;e.npc.setHitpoints(1);Native950DgBossAcceptance.kill(w,c,e);
        if(e.room.key.equals("grave"))for(int phase=0;phase<3&&!e.complete;phase++){safe(c.player,15);e.npc.setHitpoints(1);Native950DgBossAcceptance.kill(w,c,e);}
        check(e.complete&&Native950Dungeoneering.run(c.player).bossDefeated,"Native combat defeats actual floor boss");
        approach(c,e.exit.object());c.object(e.exit.object(),1,e.exit.object().getId());safe(c.player,3);
        Native950DgCompletionAcceptance.reply(c);
        java.util.function.LongSupplier old=Native950DgCompletionUi.clock;
        try{if(!Native950DgCompletionUi.active(c.player)){long deadline=old.getAsLong()+300_000_000_000L;Native950DgCompletionUi.clock=()->deadline;safe(c.player,1);}}finally{Native950DgCompletionUi.clock=old;}
        check(Native950ArchaeologyUi.isOpen(c.player,933),"Actual vote opens original933 completion");
        c.button(933,180,1,-1,-1);safe(c.player,3);check(Native950Dungeoneering.run(c.player)==null,"Actual933 Leave completes floor");
    }
    static void approach(Native950BossSeamAcceptance.Client c,WorldObject object){for(int radius=1;radius<=5;radius++)for(int dx=-radius;dx<=radius;dx++)for(int dy=-radius;dy<=radius;dy++){
        WorldTile t=new WorldTile(object.getX()+dx,object.getY()+dy,object.getPlane());if(!World.isFloorFree(t.getPlane(),t.getX(),t.getY(),1))continue;
        if(com.rs.game.route.RouteFinder.findRoute(0,t.getX(),t.getY(),t.getPlane(),1,new com.rs.game.route.strategy.ObjectStrategy(object),false)==0&&!com.rs.game.route.RouteFinder.lastIsAlternative()){c.move(t);safe(c.player,2);return;}}
        throw new AssertionError("No reachable approach for "+object.getId());}
    static void wear(Native950BossSeamAcceptance.Client c,int id){c.give(id,1);safe(c.player,1);c.button(1473,5,2,c.player.getInventory().items.lookupSlot(id),id);safe(c.player,2);}
    static void equipment(Native950BossSeamAcceptance.Client c){
        Player p=c.player;clearTasks(p);Native950DgFloor f=start(c,1,1,0,Collections.singletonList(p));
        int[] outfit={16691,17239,16669,16273,16339};
        for(int i=0;i<outfit.length;i++){wear(c,outfit[i]);check(Native950DgTasks.done(p,563)==(i==4),"Tier-one wear achievement waits for full actual outfit "+i);}
        leave(c);check(Native950DgTasks.done(p,563),"Earned outfit achievement survives retirement");
        clearTasks(p);Native950DgRewardState s=new Native950DgRewardState();
        int[] ordinary={16935,17341,16691,17239};
        for(int i=0;i<ordinary.length;i++){Native950DgRewardData.Binding bind=Native950DgRewardData.BINDINGS.get(ordinary[i]);check(bind!=null,"Canonical bound form exists");s.pool[i]=bind.bound;s.quantity[i]=1;s.sets[0][i]=i;}
        s.sets[1]=s.sets[0].clone();s.prepare(p).commit(p);start(c,1,1,0,Collections.singletonList(p));
        check(Native950DgTasks.done(p,595),"Four owned bound pieces including shield complete worn task");
        Native950DgBinds.open(p);c.button(116,9,1,-1,-1);safe(p,2);check(!Native950DgTasks.done(p,557),"Reusing unchanged active loadout does not count as switching");
        c.button(116,13,1,-1,-1);safe(p,2);check(Native950DgTasks.done(p,557),"Native116 Use another loadout earns task");
        leave(c);new Native950DgRewardState().prepare(p).commit(p);
    }
    static void ammunition(Native950BossSeamAcceptance.Client c){
        Player p=c.player;clearTasks(p);Native950DgRewardState s=new Native950DgRewardState();s.ammo[0]=16091;s.amount[0]=225;s.prepare(p).commit(p);
        check(Native950DgBinds.ammoCap(p)==125,"Uncompleted quest retains125 ammunition limit");start(c,1,1,0,Collections.singletonList(p));
        check(Native950DgBinds.held(p,16091)==125&&!Native950DgTasks.done(p,581),"Unfinished Salt quest cannot earn225-ammo task");leave(c);
        Native950QuestCatalog.Quest salt=Native950QuestCatalog.get(Native950DgBinds.salt);int done=0;for(int[] row:salt.varps)done=Math.max(done,row[2]);for(int[] row:salt.varbits)done=Math.max(done,row[2]);Native950QuestProgress.set(p,salt.key,done,0);
        start(c,1,1,0,Collections.singletonList(p));check(Native950DgBinds.held(p,16091)==225&&Native950DgTasks.done(p,581),"Solo start with actual quest-authorized225 bound ammo earns Stacked");
        check(Native950DgBinds.held(p,Native950DgStart.RUSTY_COINS)==0,"Newly earned starting task does not retroactively change this floor's coins");leave(c);
        new Native950DgRewardState().prepare(p).commit(p);
    }
    static void party(Native950World w,Native950BossSeamAcceptance.Client a,Native950BossSeamAcceptance.Client b){
        clearTasks(a.player);clearTasks(b.player);a.clearInventory();b.clearInventory();a.move(Native950Dungeoneering.outside());b.move(new WorldTile(3451,3717,0));safe(a.player,1);
        check(Native950DgParty.form(a.player).startsWith("You form")&&Native950DgParty.invite(a.player,b.player.getDisplayName()).startsWith("You invite")&&Native950DgParty.accept(b.player).startsWith("You join"),"Two actual native players form party");
        Native950DgRewardState s=new Native950DgRewardState();s.ammo[0]=16091;s.amount[0]=225;s.prepare(a.player).commit(a.player);
        Native950DgFloor f=start(a,1,1,0,Native950DgParty.members(a.player));
        check(!Native950DgTasks.done(a.player,581),"Party floor does not award solo-only225-ammo task");
        finish(w,a,f);check(Native950DgTasks.done(a.player,552)&&!Native950DgTasks.done(a.player,554)&&!Native950DgTasks.done(a.player,559),"Actual party completion awards party task, no solo tasks");
        check(Native950DgTasks.done(b.player,552)&&Native950ArchaeologyUi.isOpen(b.player,933),"Party vote deadline earns each member once and opens their result");
        b.button(933,180,1,-1,-1);safe(b.player,3);Native950DgParty.leave(b.player);Native950DgParty.leave(a.player);new Native950DgRewardState().prepare(a.player).commit(a.player);
    }
    static WorldObject range(Native950DgFloor floor){for(Native950DgLayout.Room room:floor.layout.rooms()){
        for(int x=0;x<16;x++)for(int y=0;y<16;y++){WorldObject o=World.getObjectWithType(floor.tile(room,x,y),10);if(o!=null&&o.getId()>=49971&&o.getId()<=49991)return o;}}
        throw new AssertionError("Authored generated-floor cooking range missing");}
    static void cooking(Native950BossSeamAcceptance.Client c){
        Player p=c.player;clearTasks(p);Native950DgFloor f=start(c,1,1,0,Collections.singletonList(p));WorldObject stove=range(f);approach(c,stove);
        if(stove.getId()==49971){
            c.give(17682,1);final WorldObject source=stove;
            p.getControlerManager().startControler(new com.rs.game.player.controllers.Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){if(id==17682)source.setId(49982);return true;}});
            c.object(stove,1,stove.getId());safe(p,2);check(c.amount(17682)==1,"Range-fill callback source mutation preserves the branch");
            p.getControlerManager().removeControlerWithoutCheck();source.setId(49971);World.spawnObject(source);
            c.object(stove,1,stove.getId());safe(p,2);stove=World.getObjectWithType(stove,stove.getType());
        }
        if(stove.getId()<49982){c.object(stove,1,stove.getId());safe(p,8);stove=World.getObjectWithType(stove,stove.getType());}
        check(stove.getId()>=49982,"Actual generated-floor range fills and lights through encrypted actions");
        p.getSkills().set(Skills.COOKING,110);c.player.getActionManager().forceStop();c.clearInventory();
        for(int mode=0;mode<6;mode++){
            final int policy=mode;final WorldObject source=stove;final int sourceId=source.getId();c.give(17797,1);final int slot=p.getInventory().items.lookupSlot(17797);double before=p.getSkills().getXp(Skills.COOKING);
            p.getControlerManager().startControler(new com.rs.game.player.controllers.Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){
                if(id!=17797)return true;if(policy==0)return false;if(policy==1)player.setLocation(new WorldTile(player).transform(1,0,0));
                if(policy==2)World.spawnObject(new WorldObject(source.getId(),source.getType(),source.getRotation(),source));
                if(policy==3)player.getInventory().items.set(slot,new Item(17797));
                if(policy==4)player.getSkills().set(Skills.COOKING,0);if(policy==5)source.setId(49971);return true;}});
            approach(c,stove);c.object(stove,1,stove.getId());safe(p,7);
            check(c.amount(17797)==1&&c.amount(18159)==0&&p.getSkills().getXp(Skills.COOKING)==before&&Native950DgTasks.progress(p,592)==0,"Cooking callback mutation preserves materials, XP and achievement "+mode);
            p.getActionManager().forceStop();p.getControlerManager().removeControlerWithoutCheck();p.getSkills().set(Skills.COOKING,110);source.setId(sourceId);World.spawnObject(stove);c.clearInventory();
        }
        for(int tier=0;tier<10;tier++){
            c.give(17797+2*tier,1);approach(c,stove);c.object(stove,1,stove.getId());safe(p,7);p.getActionManager().forceStop();
            check(c.amount(18159+2*tier)==1&&Native950DgTasks.progress(p,592)==(1<<(tier+1))-1,"Successfully cooking distinct fish records native checklist step "+tier);
        }
        check(Native950DgTasks.done(p,592),"All ten actual cooked species complete Any fin is Possible");leave(c);p.getSkills().set(Skills.COOKING,99);
    }
    static void run(Native950World w,Native950BossSeamAcceptance.Client a,Native950BossSeamAcceptance.Client b)throws Exception{
        Player p=a.player;Native950DgTasks.verify();
        for(Native950BossSeamAcceptance.Client c:new Native950BossSeamAcceptance.Client[]{a,b})for(int floor=1;floor<=40;floor++)Native950Dungeoneering.progress(c.player).complete(floor,99);
        clearTasks(p);check(Native950DgTasks.completedTasks(p)==0&&!Native950DgTasks.easyComplete(p),"Blank earned state has no fabricated completions");
        Native950DgFloor f=start(a,1,0,0,Collections.singletonList(p));leave(a);check(Native950DgTasks.completedTasks(p)==0,"Abandoned attempt grants no task");
        f=start(a,1,0,0,Collections.singletonList(p));finish(w,a,f);
        check(Native950DgTasks.done(p,559)&&Native950DgTasks.done(p,554)&&Native950DgTasks.done(p,562),"Actual floor-one solo boss and living completion earn three tasks");
        check(!Native950DgTasks.done(p,552)&&!Native950DgTasks.done(p,569),"Solo low complexity cannot earn party or high-speed tasks");
        int coins=Native950DgTasks.completedTasks(p)*100;start(a,1,1,0,Collections.singletonList(p));
        check(Native950DgBinds.held(p,Native950DgStart.RUSTY_COINS)==coins,"Next floor grants100 rusty coins per earned task");
        safe(p,15);check(Native950DgBinds.held(p,Native950DgStart.RUSTY_COINS)==coins,"Tick replay cannot duplicate starting coins");leave(a);
        p.getControlerManager().startControler(new com.rs.game.player.controllers.Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){return id!=Native950DgStart.RUSTY_COINS;}});
        start(a,1,1,0,Collections.singletonList(p));check(Native950DgBinds.held(p,Native950DgStart.RUSTY_COINS)==0&&!Native950Dungeoneering.run(p).taskCoinsPaid,"Refused coin grant retains unpaid entitlement");
        p.getControlerManager().removeControlerWithoutCheck();safe(p,2);check(Native950DgBinds.held(p,Native950DgStart.RUSTY_COINS)==coins&&Native950Dungeoneering.run(p).taskCoinsPaid,"Removing refusal permits exactly one starting-coin grant");leave(a);
        clearTasks(p);f=start(a,12,1,0,Collections.singletonList(p));finish(w,a,f);
        check(Native950DgTasks.done(p,555)&&Native950DgTasks.done(p,569),"Actual abandoned solo high floor under six minutes earns both tasks");
        clearTasks(p);f=start(a,18,1,0,Collections.singletonList(p));Utils.advanceClockForTests(360000);finish(w,a,f);
        check(Native950DgTasks.done(p,567)&&!Native950DgTasks.done(p,569),"Furnished floor earns its task but six minutes does not earn speed task");
        clearTasks(p);f=start(a,36,1,0,Collections.singletonList(p));p.setHitpoints(1);w.nativeCombat().playerDied(p);Native950DgFloorAcceptance.tick(16);check(Native950Dungeoneering.run(p).deaths==1,"Actual native death records one floor death");finish(w,a,f);
        check(Native950DgTasks.done(p,580)&&!Native950DgTasks.done(p,562),"Occult completion with recorded death does not earn deathless");
        clearTasks(p);a.player.ironman=true;try{f=start(a,1,1,1,Collections.singletonList(p));finish(w,a,f);check(Native950DgTasks.done(p,552),"Ironman actual medium high completion earns alternative party task");}finally{a.player.ironman=false;}
        equipment(a);
        ammunition(a);party(w,a,b);cooking(a);
        Native950Save saved=Native950Skilling.containers(p).saveSnapshot("dg-p2-a",3217,3258,0).withSkillProgress(Native950SkillProgress.capture(p));
        java.lang.reflect.Method decode=Native950SaveStore.class.getDeclaredMethod("decode",byte[].class,String.class);decode.setAccessible(true);
        Native950Save restored=(Native950Save)decode.invoke(null,Native950SaveStore.encode(saved),"dg-p2-a");
        check(saved.changedSections(restored).isEmpty(),"Full character codec preserves earned progress");
        check(Arrays.equals(Native950DgTasks.bytes(p),restored.skillProgress().features().get(Native950DgTasks.TAG)),"Actual earned task payload survives full character codec");
        Map<Integer,Integer> masks=new HashMap<>();for(int task=551;task<=597;task++){com.rs.cache.loaders.VarBitDefinitions d=com.rs.cache.loaders.VarBitDefinitions.getClientVarpBitDefinitions(20482+task-551);int mask=((1<<(d.endBit-d.startBit+1))-1)<<d.startBit;masks.put(d.baseVar,masks.getOrDefault(d.baseVar,0)|mask);}
        for(int parent:masks.keySet())p.getVarsManager().setVar(parent,-1);
        Native950DgTasks.publish(p);for(int task=551;task<=597;task++)check(p.getVarsManager().getBitValue(20482+task-551)==Native950DgTasks.progress(p,task),"Native achievement field "+task+" reflects earned state");
        for(int parent:masks.keySet())check((p.getVarsManager().getValue(parent)&~masks.get(parent))==~masks.get(parent),"Native projection preserves unrelated parent-varp siblings "+parent);
        byte[] valid=Native950DgTasks.bytes(p).clone(),future={2,42,19};Native950FeatureState.stored(p).with(Native950DgTasks.TAG,future).commit(p);
        Native950DgTasks.mark(p,554,1);check(Arrays.equals(future,Native950DgTasks.bytes(p)),"Future save payload remains unchanged");
        String refusal=Native950Dungeoneering.startFloor(p,1,1,0,Collections.singletonList(p),-1,12L);check(Native950Dungeoneering.run(p)==null&&refusal.contains("cannot be saved")&&Arrays.equals(future,Native950DgTasks.bytes(p)),"Unknown progress refuses a new run without rewriting state");
        Native950FeatureState.stored(p).with(Native950DgTasks.TAG,valid).commit(p);
        check(!Native950DgTasks.easyComplete(p)&&!Native950DgTasks.mediumComplete(p),"Partial task progress cannot unlock whole set rewards");
        System.out.println("PASS Native950DgTasksAcceptance: "+checks+" earned task checks");
        System.out.println("Audited completed achievement IDs: "+Native950AchievementDgAudit.observed);
    }
}
