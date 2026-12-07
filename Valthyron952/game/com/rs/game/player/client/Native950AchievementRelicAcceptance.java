package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Random;
import java.util.concurrent.TimeUnit;

/** Relic acquisition and completed tutorial are fixtures; real encrypted drag, action commits and full save codec. */
public final class Native950AchievementRelicAcceptance {
    private static int checks;
    private static final int[] RARE={43058,43379,47521,53392};
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);System.out.println("ok "+(++checks)+" "+why);}
    private static int count(Player p){return Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(Native950AchievementEvents.TAG)).getOrDefault(1503<<16,0);}
    private static boolean done(Player p){Native950Achievements.refresh(p);return Native950Achievements.complete(p,1503);}
    private static void drag(Native950InventionP2Fixture f,int id){f.drag(1473,5,f.slot(id),id,Native950InventionUi.HASH>>>16,Native950InventionUi.HASH&65535,Native950InventionUi.SLOT,-1);}
    private static Native950InventionP2Fixture inventor(String name){Native950InventionP2Fixture f=new Native950InventionP2Fixture(name);f.inventor();Native950FeatureState.put(f.player,Native950InventionTutorial.TAG,new byte[]{1,Native950InventionTutorial.DONE,31,1});return f;}
    private static Native950InventionP2Fixture relog(Native950InventionP2Fixture f)throws Exception{
        Native950Save base=Native950Skilling.containers(f.player).saveSnapshot(f.player.getUsername(),f.player.getX(),f.player.getY(),f.player.getPlane());
        Native950Save saved=Native950PlayerBinder.capture(f.player,base,1234);
        java.lang.reflect.Method decode=Native950SaveStore.class.getDeclaredMethod("decode",byte[].class,String.class);decode.setAccessible(true);
        Native950Save loaded=(Native950Save)decode.invoke(null,Native950SaveStore.encode(saved),saved.username());f.close();
        Native950InventionP2Fixture next=new Native950InventionP2Fixture(saved.username());Native950Skilling.containers(next.player).restore(loaded);Native950PlayerBinder.restore(next.player,loaded);next.run(2);return next;
    }
    private static void refusedTutorial(){try(Native950InventionP2Fixture f=new Native950InventionP2Fixture("relic-new")){
        for(int skill:new int[]{Skills.CRAFTING,Skills.DIVINATION,Skills.SMITHING})f.level(skill,80);
        check(Native950InventionTutorial.phase(f.player)==0,"Fresh level80 player has not completed Doc's mandatory tutorial");f.give(RARE[0],1);f.run(2);drag(f,RARE[0]);f.run(8);
        check(f.amount(RARE[0])==1&&count(f.player)==0&&f.player.getSkills().getXp(Skills.INVENTION)==0,"Incomplete tutorial prevents relic consumption, XP and achievement");
    }}
    private static void invalid(){try(Native950InventionP2Fixture f=inventor("relic-invalid")){
        for(int id:new int[]{43060,43062,43381,43383,47523,47525,53394,53396,57113}){
            check(!Native950AchievementInvention.rareRelic(id),"Exact rarity/family exclusion "+id);f.clearInventory();f.give(id,1);f.run(2);drag(f,id);f.run(8);check(count(f.player)==0,"Excluded source never advances counter "+id);
        }
        f.clearInventory();f.give(RARE[0],1);f.run(2);drag(f,RARE[0]);f.input.walking();f.run(8);check(f.amount(RARE[0])==1&&count(f.player)==0,"Walking before commit cancels relic disassembly");
        f.drag(1473,5,f.slot(RARE[0]),RARE[1],Native950InventionUi.HASH>>>16,Native950InventionUi.HASH&65535,Native950InventionUi.SLOT,-1);f.run(8);check(f.amount(RARE[0])==1&&count(f.player)==0,"Forged source identity cannot consume or count");
        f.player.lock();drag(f,RARE[0]);f.run(5);check(f.amount(RARE[0])==1&&count(f.player)==0,"Locked action is refused");f.player.unlock();
        f.level(Skills.CRAFTING,79);drag(f,RARE[0]);f.run(8);check(f.amount(RARE[0])==1&&count(f.player)==0,"Earned level requirement remains mandatory");
    }}
    private static void controllers(){
        for(int mode=0;mode<7;mode++)try(Native950InventionP2Fixture f=inventor("relic-control"+mode)){
            f.give(RARE[0],1);f.run(2);int slot=f.slot(RARE[0]);Item original=f.player.getInventory().getItem(slot);double xp=f.player.getSkills().getXp(Skills.INVENTION);final int test=mode;
            f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){
                if(test==0)return false;
                if(test==1)Native950FeatureState.put(player,65000,new byte[]{1});
                if(test==2)player.getInventory().items.set(slot,new Item(id,n));
                if(test==3)player.getControlerManager().removeControlerWithoutCheck();
                if(test==4){int[] stock=Native950Invention.materials(player);stock[0]++;Native950Invention.restoreMaterials(player,stock);}
                if(test==5)player.getActionManager().forceStop();
                if(test==6)player.getActionManager().getAction().processWithDelay(player);
                return true;
            }});
            drag(f,RARE[0]);f.run(8);
            if(mode==6)check(f.amount(RARE[0])==0&&count(f.player)==1,"Reentrant action callback cannot duplicate rare relic receipt");
            else{check(f.amount(RARE[0])==1&&count(f.player)==0&&f.player.getSkills().getXp(Skills.INVENTION)==xp,"Controller refusal or changed state aborts custody and receipt: "+mode);
                if(mode!=2)check(f.player.getInventory().getItem(slot)==original,"Aborted transaction retains selected identity: "+mode);
                if(mode==1)check(Native950FeatureState.stored(f.player).get(65000)!=null,"Controller feature change is preserved, not overwritten");
                if(mode==4)check(Native950Invention.materials(f.player)[0]==1,"Changed material balance is preserved, not overwritten");
            }
        }
    }
    private static void capacity(){try(Native950InventionP2Fixture f=inventor("relic-full")){
        f.give(RARE[0],1);f.run(2);Native950FeatureState before=Native950FeatureState.stored(f.player);
        Native950FeatureState full=Native950FeatureState.EMPTY.with(Native950InventionTutorial.TAG,new byte[]{1,Native950InventionTutorial.DONE,31,1});
        for(int i=0;i<Native950FeatureState.MAX_FIELDS-1;i++)full=full.with(50000+i,new byte[]{1});full.restore(f.player);
        double xp=f.player.getSkills().getXp(Skills.INVENTION);int[] materials=Native950Invention.materials(f.player);drag(f,RARE[0]);f.run(8);
        check(f.amount(RARE[0])==1&&count(f.player)==0&&f.player.getSkills().getXp(Skills.INVENTION)==xp&&Arrays.equals(materials,Native950Invention.materials(f.player)),"Full feature envelope refuses before relic custody, materials and XP commit");
        before.restore(f.player);Native950FeatureState.put(f.player,Native950AchievementEvents.TAG,new byte[]{99});drag(f,RARE[0]);
        // Saved-character validation rejects this journal before login. Probe only the destructive action boundary;
        // ordinary achievement projection intentionally refuses corrupt journal bytes too.
        check(f.player.getActionManager().getAction()!=null,"Encrypted drag reaches action before synthetic corrupt-journal commit probe");f.player.getActionManager().getAction().processWithDelay(f.player);
        check(f.amount(RARE[0])==1&&Arrays.equals(Native950FeatureState.stored(f.player).get(Native950AchievementEvents.TAG),new byte[]{99}),"Unknown journal version preserves both relic and opaque saved bytes");before.restore(f.player);f.input.walking();
    }}
    private static void mixed()throws Exception{
        Native950InventionP2Fixture f=inventor("relic-mixed");try{
            for(int i=0;i<RARE.length;i++){
                int id=RARE[i];ItemDefinitions d=Native950CacheItems.definition(id);
                check(d.name.toLowerCase(java.util.Locale.ROOT).contains("rare")&&Native950Invention.disassembly(id).getRequiredQuantity()==1,"Paired cache rare identity and one-item disassembly quantity "+id);
                int[] beforeMaterials=Native950Invention.materials(f.player);f.give(id,1);f.run(2);drag(f,id);check(f.amount(id)==1,"Normal first-tick delay preserves selected relic "+id);f.run(8);
                int gained=0;int[] afterMaterials=Native950Invention.materials(f.player);for(int k=0;k<afterMaterials.length;k++)gained+=afterMaterials[k]-beforeMaterials[k];check(gained==1&&afterMaterials[Native950Invention.JUNK_SLOT]==beforeMaterials[Native950Invention.JUNK_SLOT],"Real rare relic disassembly gives exactly one component and no junk "+id);
                check(f.amount(id)==0&&count(f.player)==i+1&&!done(f.player),"Actual mixed relic commit advances exactly one "+id);
                if(i==1){f=relog(f);check(count(f.player)==2&&!done(f.player)&&Native950InventionTutorial.phase(f.player)==Native950InventionTutorial.DONE,"Full character codec restores partial count and tutorial access");}
            }
            int[] stock=new int[Native950Invention.MATERIAL_SLOTS];for(int i=0;i<stock.length;i++)stock[i]=Native950Invention.materialCap(i);Native950Invention.restoreMaterials(f.player,stock);
            int fifth=RARE[0];ItemDefinitions base=Native950CacheItems.definition(fifth);if(base.certId>0&&Native950Invention.baseItem(base.certId)==fifth){fifth=base.certId;check(Native950AchievementInvention.rareRelic(fifth),"Actual cache note pair normalizes to rare relic");}
            f.give(fifth,1);f.run(2);drag(f,fifth);f.run(8);
            check(f.amount(fifth)==0&&count(f.player)==5&&done(f.player),"Fifth successful consumption completes even when materials are discarded at cap");check(Arrays.equals(stock,Native950Invention.materials(f.player)),"Material caps remain unchanged after capped consumption");
            f.give(RARE[1],2);f.run(2);drag(f,RARE[1]);f.run(12);check(f.amount(RARE[1])==0&&count(f.player)==5,"Further real relics consume normally with achievement counter capped at5");
            f=relog(f);check(done(f.player)&&count(f.player)==5,"Full character codec preserves completed rare relic achievement");
        }finally{f.close();}
    }
    private static void distribution(){
        for(int id:RARE){
            Native950InventionDisassembly.Row row=Native950InventionDisassembly.row(id);
            check(row!=null&&row.pinned&&Native950InventionPins.item(id)&&row.q==1&&row.n==1&&row.xp==25.5&&row.junk==0&&row.s.length==0,"Current rare row owns pinned identity, exact XP and guaranteed one-component roll "+id);
            int[] expected=new int[Native950Invention.MATERIAL_SLOTS];for(double[] m:row.m)expected[(int)m[0]]=(int)m[1];
            check(Arrays.stream(expected).sum()==1984,"Wiki listed relative frequency weights total1984, not an invented2000 "+id);
            for(boolean cape:new boolean[]{false,true}){
                int[] observed=new int[expected.length];
                for(int ticket=0;ticket<1984;ticket++){
                    final double point=(ticket+.5)/1984;Random random=new Random(0){int calls;public double nextDouble(){return calls++==0?.5:point;}};
                    int[] got=Native950Invention.roll(Native950Invention.disassembly(id),random,0,cape,false);Native950InventionDisassembly.rollSpecials(id,random,got);
                    if(Arrays.stream(got).sum()!=1||got[Native950Invention.JUNK_SLOT]!=0)throw new AssertionError("Rare material outcome multiplied or became junk: "+id);
                    for(int i=0;i<got.length;i++)observed[i]+=got[i];
                }
                check(Arrays.equals(observed,expected),"Deterministic full weighted distribution gives exactly one rare material; cape="+cape+" id="+id);
            }
        }
    }
    private static void dungeonContext(){
        String[] keys={Native950BTempleOfAminishi.KEY,Native950BDragonkinLaboratory.KEY,Native950BTheShadowReef.KEY};
        for(int dungeon=0;dungeon<keys.length;dungeon++)for(boolean story:new boolean[]{true,false}){
            Native950InventionP2Fixture f=inventor("relic-mode"+dungeon+(story?"s":"n"));Native950BossInstances.Session session=null;
            try{
                Native950BossModule module=Native950BossRegistry.module(keys[dungeon]);
                if(module instanceof Native950BTempleOfAminishi)((Native950BTempleOfAminishi)module).create(f.player,story,false);
                else if(module instanceof Native950BDragonkinLaboratory)((Native950BDragonkinLaboratory)module).create(f.player,story,false);
                else ((Native950BTheShadowReef)module).create(f.player,story,false);
                f.run(4);session=Native950BossInstances.of(f.player);
                check(session!=null&&session.key().equals(keys[dungeon])&&session.battle()!=null&&!session.battle().npcs().isEmpty(),"Actual native dungeon scene and authored actors exist: "+keys[dungeon]+" story="+story);
                final Native950EliteDungeonProgress progress=module instanceof Native950BTempleOfAminishi?((Native950BTempleOfAminishi)module).of(f.player).progress
                    :module instanceof Native950BDragonkinLaboratory?((Native950BDragonkinLaboratory)module).of(f.player).progress:((Native950BTheShadowReef)module).of(f.player).progress;
                check(progress.story==story,"Actual admitted dungeon mode matches requested mode");
                f.give(RARE[0],1);f.run(2);int[] before=Native950Invention.materials(f.player);double xp=f.player.getSkills().getXp(Skills.INVENTION);
                byte[] journal=Native950FeatureState.stored(f.player).get(Native950AchievementEvents.TAG);drag(f,RARE[0]);f.run(8);
                int gain=Arrays.stream(Native950Invention.materials(f.player)).sum()-Arrays.stream(before).sum();
                check(f.amount(RARE[0])==0&&gain==1&&f.player.getSkills().getXp(Skills.INVENTION)==xp+25.5,"Story and normal instances both allow actual rare consumption, one component and XP");
                check(count(f.player)==(story?0:1)&&(!story||Arrays.equals(journal,Native950FeatureState.stored(f.player).get(Native950AchievementEvents.TAG))),"Only normal dungeon disassembly advances journal; Story leaves journal unchanged");
                f.give(RARE[1],1);f.run(2);before=Native950Invention.materials(f.player);xp=f.player.getSkills().getXp(Skills.INVENTION);
                f.player.getControlerManager().startControler(new Controller(){boolean changed;public void start(){}public boolean canDeleteInventoryItem(int id,int n){if(!changed){changed=true;progress.story=!progress.story;}return true;}});
                drag(f,RARE[1]);f.run(8);
                check(f.amount(RARE[1])==1&&Arrays.equals(before,Native950Invention.materials(f.player))&&f.player.getSkills().getXp(Skills.INVENTION)==xp&&count(f.player)==(story?0:1),"Callback mode drift aborts item, materials, XP and credit transaction");
                progress.story=story;f.player.getControlerManager().removeControlerWithoutCheck();
                f.player.getControlerManager().startControler(new Controller(){boolean left;public void start(){}public boolean canDeleteInventoryItem(int id,int n){if(!left){left=true;Native950BossInstances.leave(player);}return true;}});
                drag(f,RARE[1]);f.run(8);Native950Instances.sweep(f.player); // P2 input fixture omits the normal session instance sweep.
                check(Native950BossInstances.of(f.player)==null&&f.amount(RARE[1])==1&&Arrays.equals(before,Native950Invention.materials(f.player))&&f.player.getSkills().getXp(Skills.INVENTION)==xp&&count(f.player)==(story?0:1),"Actual callback departure preserves relic and prevents stale-context commit");
                f.player.getControlerManager().removeControlerWithoutCheck();f.place(new com.rs.game.WorldTile(3217,3258,0));drag(f,RARE[1]);f.run(8);
                check(f.amount(RARE[1])==0&&count(f.player)==(story?1:2),"The preserved relic counts when actually disassembled outside the dungeon");
            }finally{Native950BossInstances.leave(f.player);if(session!=null)Native950Instances.release(session.instance());f.close();}
        }
    }
    private static void run()throws Exception{
        Native950AchievementDefinitions.Condition rule=Native950AchievementDefinitions.get(1503).completion.get(0);check(rule.target==5&&rule.ids.length==1&&rule.ids[0]==41513,"Exact cache counter41513 requires5 relics");
        distribution();refusedTutorial();invalid();controllers();capacity();mixed();dungeonContext();
    }
    public static void main(String[] args){try{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{run();return null;}).get(300,TimeUnit.SECONDS);System.out.println("PASS Native950AchievementRelicAcceptance: "+checks+" checks");System.exit(0);}catch(Throwable t){System.out.println("FAIL after "+checks);t.printStackTrace();System.exit(1);}}
}
