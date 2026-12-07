package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.utils.Utils;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Encrypted dungeon entry and Attack, authentic final-boss deaths, ordered durable receipts. */
public final class Native950AchievementTrilogyAcceptance {
    static Native950World world;static Native950Content content;static Native950SaveStore saves;static NPC banker;
    static Native950BossSeamAcceptance.Client a,b;static int checks;
    static void check(boolean yes,String why){if(!yes)throw new AssertionError(why);System.out.println("ok "+(++checks)+" "+why);}
    static void tick(int n){for(int i=0;i<n;i++){for(Native950BossSeamAcceptance.Client c:Arrays.asList(a,b))if(c!=null&&!c.player.isDead())c.player.setHitpoints(50000);Native950BossSeamAcceptance.tick(1);}}
    static Native950BossSeamAcceptance.Client login(String name,int index)throws Exception{
        Native950BossSeamAcceptance.Client c=new Native950BossSeamAcceptance.Client(world,name,index,new int[]{21+index,31,43,59},Native950BTempleOfAminishi.EXIT,content,saves,banker);
        Native950BossAminishiAcceptance.prepare(c.player);return c;
    }
    static void fixtures(){
        Native950AchievementSeiryuAcceptance.world=world;Native950AchievementSeiryuAcceptance.content=content;Native950AchievementSeiryuAcceptance.saves=saves;Native950AchievementSeiryuAcceptance.banker=banker;
        Native950AchievementSeiryuAcceptance.a=a;Native950AchievementSeiryuAcceptance.b=b;Native950AchievementSeiryuAcceptance.module=(Native950BTempleOfAminishi)Native950BossRegistry.module("temple-of-aminishi");
        Native950AchievementEliteSpeedAcceptance.world=world;Native950AchievementEliteSpeedAcceptance.content=content;Native950AchievementEliteSpeedAcceptance.saves=saves;Native950AchievementEliteSpeedAcceptance.banker=banker;
        Native950AchievementEliteSpeedAcceptance.a=a;Native950AchievementEliteSpeedAcceptance.b=b;
    }
    static void clear(Player p){
        Native950BossState.setInt(p,Native950BSysEliteDungeons.KEY,0,2,0);Native950BossState.setInt(p,Native950BSysEliteDungeons.KEY,0,4,0);
        TreeMap<Integer,Integer> journal=Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(301));journal.remove(1563<<16);Native950FeatureState.put(p,301,Native950AchievementEvents.encode(journal));Native950AchievementSources.bit(p,43518,0);
    }
    static boolean complete(Player p){Native950Achievements.refresh(p);return Native950Achievements.complete(p,1563);}
    static int chests(Player p){int n=0;for(Item i:Native950BossRewardContainers.contents(p,Native950BSysEliteDungeons.KEY))if(i.getId()==47530||i.getId()==47531)n+=i.getAmount();return n;}
    static void state(Player p,int legacy,int verified,boolean award){check(Native950BSysEliteDungeons.trilogy(p)==legacy&&Native950AchievementTrilogy.stage(p)==verified&&complete(p)==award,
        p.getUsername()+" trilogy legacy="+legacy+" verified="+verified+" award="+award+" actual="+Native950BSysEliteDungeons.trilogy(p)+"/"+Native950AchievementTrilogy.stage(p));}
    static void relog()throws Exception{
        Native950BossSeamAcceptance.Client old=a;Native950BossInstances.leave(a.player);world.releaseForTest(a.session);old.released=true;a=login("trilogy",1);fixtures();
    }
    static Native950AminishiSeiryu seiryu(boolean story,boolean practice,boolean group){
        fixtures();Native950AminishiSeiryu s=Native950AchievementSeiryuAcceptance.fresh(story,group);s.run.battle.setPractice(practice);
        Native950AchievementSeiryuAcceptance.finish(s);check(s.done&&s.crystalReceipts==7,"All three real crystal deaths free Seiryu");return s;
    }
    static Native950AchievementEliteSpeedAcceptance.Attempt start(int dungeon,boolean story,boolean practice,boolean group){
        fixtures();Native950AchievementEliteSpeedAcceptance.Attempt t=Native950AchievementEliteSpeedAcceptance.fresh(dungeon==2?2:5,story);t.battle.setPractice(practice);
        if(group){check(Native950BossInstances.join(b.player,t.key,a.name),"Actual final-boss guest admission");b.move(new WorldTile(a.player));tick(2);
            check(world.nativeCombat().abilityHit(b.player,t.f.npc(),100,false)>0,"Guest actually damages final boss");}
        world.nativeCombat().cancelAttack(a.player);world.nativeCombat().cancelAttack(b.player);t.f.setNextAttack(1000000);return t;
    }
    static void dragon(Native950AchievementEliteSpeedAcceptance.Attempt t){
        Native950LaboratoryDragon d=(Native950LaboratoryDragon)t.lab;
        Native950BossAminishiAcceptance.damage(world,a,d.f.npc());check(d.f.lifePoints()==d.f.maxLifePoints()*80/100,"Damage reaches actual first Dragon phase threshold");
        d.f.setNextAttack(0);tick(2);check(d.phase==2&&d.hands.size()==4,"Actual phase creates four owned Black Hands");
        for(NPC n:new ArrayList<>(d.hands))Native950BossAminishiAcceptance.damage(world,a,n);tick(4);d.f.setNextAttack(1000000);
        check(d.phase==3&&!d.f.invulnerable(),"Four actual hand deaths remove Dragon invulnerability");
        Native950BossAminishiAcceptance.damage(world,a,d.f.npc());d.f.setNextAttack(0);tick(2);check(d.phase==4,"Actual damage starts Dragon Outrage");
        for(int i=0;i<110&&d.phase==4;i++){a.move(d.clearNear(new WorldTile(d.f.npc().getX()-2,d.f.npc().getY(),d.f.npc().getPlane()),1));tick(1);}
        check(d.flights==8&&d.phase==3&&!d.f.invulnerable(),"Eight scheduled Outrage flights return damage window");
        if(Native950BossInstances.of(b.player)==d.run.session){b.move(new WorldTile(a.player));tick(1);}
        d.f.setNextAttack(1000000);Native950BossAminishiAcceptance.damage(world,a,d.f.npc());check(d.done&&d.f.npc().isDead(),"Actual Black Stone Dragon death");
    }
    static void ambassador(Native950AchievementEliteSpeedAcceptance.Attempt t){
        Native950ShadowReefAmbassador e=(Native950ShadowReefAmbassador)t.reef;
        // Incoming combat still performs the real death and owned completion callback; no completion state is seeded.
        Native950BossAminishiAcceptance.damage(world,a,e.f.npc());check(e.done&&e.f.npc().isDead(),"Actual Ambassador death");
    }
    static void ordered()throws Exception{
        clear(a.player);clear(b.player);
        Native950BSysEliteDungeons.completed(a.player,1);Native950BSysEliteDungeons.completed(a.player,2);
        int before=chests(a.player);ambassador(start(3,false,false,false));check(chests(a.player)>before,"Legacy ordered chest still delivers");state(a.player,0,0,false);
        seiryu(false,false,false);state(a.player,1,1,false);relog();state(a.player,1,1,false);
        dragon(start(2,true,false,false));state(a.player,1,1,false);
        dragon(start(2,false,true,false));state(a.player,1,1,false);
        dragon(start(2,false,false,false));state(a.player,2,2,false);relog();state(a.player,2,2,false);
        ambassador(start(3,true,false,false));state(a.player,2,2,false);
        before=chests(a.player);ambassador(start(3,false,true,false));check(chests(a.player)==before,"Practice does not deliver or consume pending trilogy chest");state(a.player,2,2,false);
        Native950AchievementEliteSpeedAcceptance.Attempt end=start(3,false,false,false);before=chests(a.player);ambassador(end);
        check(chests(a.player)>before,"Verified ordered trilogy delivers an actual elite chest");state(a.player,0,0,true);
        byte[] journal=Native950FeatureState.stored(a.player).get(301);end.reef.died(end.f,a.player);
        check(Arrays.equals(journal,Native950FeatureState.stored(a.player).get(301)),"Duplicate death cannot change completion journal");
        check(!Native950BSysEliteDungeons.completed(a.player,3,end.f),"Consumed final receipt cannot replay");
        Native950AchievementAminishiMasteryAcceptance.roundtrip(a.player,1563);relog();state(a.player,0,0,true);
    }
    static void orderAndForgery(){
        clear(a.player);dragon(start(2,false,false,false));state(a.player,0,0,false);
        seiryu(false,false,false);seiryu(false,false,false);state(a.player,1,1,false);
        dragon(start(2,false,false,false));state(a.player,2,2,false);dragon(start(2,false,false,false));state(a.player,0,0,false);
        ambassador(start(3,false,false,false));state(a.player,0,0,false);
        Native950AchievementEliteSpeedAcceptance.Attempt living=start(2,false,false,false);living.lab.died(living.f,a.player);
        check(!living.lab.done&&living.lab.started&&living.lab.trilogy==null,"Living forged Dragon death cannot progress dungeon or create receipt");state(a.player,0,0,false);
        Native950BossFight other=living.lab.run.verak.f;living.lab.died(other,a.player);check(!living.lab.done,"Wrong boss fight callback refuses Dragon completion");
    }
    static void group(){
        clear(a.player);clear(b.player);seiryu(false,false,true);state(a.player,1,1,false);state(b.player,1,1,false);
        dragon(start(2,false,false,true));state(a.player,2,2,false);state(b.player,2,2,false);
        ambassador(start(3,false,false,true));state(a.player,0,0,true);state(b.player,0,0,true);
    }
    static void failedImpacts(){
        clear(a.player);fixtures();Native950AminishiSeiryu s=Native950AchievementSeiryuAcceptance.fresh(false,false);
        Native950AchievementSeiryuAcceptance.collapse(s);Native950AchievementSeiryuAcceptance.jump(s,true);
        for(int i=0;i<3;i++){
            NPC n=s.crystals[i];a.move(Native950BossAminishiAcceptance.adjacent(n));tick(2);a.npc(n,2);tick(2);Native950AchievementSeiryuAcceptance.halt(s);
            if(i<2)Native950BossAminishiAcceptance.damage(world,a,n);
            else{Native950BossFight f=s.run.battle.fight(n);try{Native950AchievementImpact.resolve(f,()->{Native950BossAminishiAcceptance.damage(world,a,n);throw new IllegalStateException("expected interrupted receipt");});}
                catch(IllegalStateException expected){check("expected interrupted receipt".equals(expected.getMessage()),"Injected failure follows real final crystal damage");}}
            tick(2);
        }
        check(s.done&&s.crystalReceipts==7,"Failed impact still performs owned Seiryu cleanup");state(a.player,0,0,false);
        seiryu(false,false,false);dragon(start(2,false,false,false));Native950AchievementEliteSpeedAcceptance.Attempt end=start(3,false,false,false);int before=chests(a.player);
        try{Native950AchievementImpact.resolve(end.f,()->{Native950BossAminishiAcceptance.damage(world,a,end.f.npc());throw new IllegalStateException("expected interrupted receipt");});}
        catch(IllegalStateException expected){check("expected interrupted receipt".equals(expected.getMessage()),"Injected failure follows real Ambassador damage");}
        check(end.reef.done&&end.f.npc().isDead()&&chests(a.player)==before,"Failed final impact cleans owner without final chest");state(a.player,2,2,false);
    }
    static int bytes(Native950FeatureState state)throws Exception{java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();state.encode(new java.io.DataOutputStream(out));return out.size();}
    static void pad(int free)throws Exception{
        Native950FeatureState next=Native950FeatureState.stored(a.player);int target=Native950FeatureState.MAX_BYTES-free;
        for(int tag=60000;bytes(next)<target;tag++){int amount=Math.min(Native950FeatureState.MAX_FIELD_BYTES,target-bytes(next)-6);check(amount>=0,"Envelope padding has valid final field");next=next.with(tag,new byte[amount]);}
        next.commit(a.player);check(bytes(next)==target,"Exact feature envelope boundary with "+free+" bytes free");
    }
    static int floorChests(WorldTile tile){int n=0;for(com.rs.game.item.floor.FloorItem item:World.getRegion(tile.getRegionId()).getGroundItemsSafe())if(item.getId()==47530||item.getId()==47531)n+=item.getAmount();return n;}
    static void fullJournal()throws Exception{for(int free:new int[]{8,12}){
        clear(a.player);seiryu(false,false,false);dragon(start(2,false,false,false));
        Native950AchievementEliteSpeedAcceptance.Attempt end=start(3,false,false,false);
        TreeMap<Integer,Integer> full=new TreeMap<>();for(int i=1;full.size()<Native950AchievementEvents.MAX_ENTRIES;i++)if(i!=1563)full.put(i<<16,1);
        Native950FeatureState.put(a.player,301,Native950AchievementEvents.encode(full));int before=chests(a.player);ambassador(end);
        check(chests(a.player)==before,"Full journal preflight prevents final chest delivery");
        check(Native950BSysEliteDungeons.trilogy(a.player)==2&&Native950AchievementTrilogy.stage(a.player)==2,"Full journal preserves both pending sequences");
        TreeMap<Integer,Integer> small=new TreeMap<>();small.put(1562<<16,1);Native950FeatureState.put(a.player,301,Native950AchievementEvents.encode(small));Native950AchievementSources.bit(a.player,43518,0);
        List<Item> contents=new ArrayList<>(Native950BossRewardContainers.contents(a.player,Native950BSysEliteDungeons.KEY));contents.removeIf(i->i.getId()==47530||i.getId()==47531);
        Native950BossRewardContainers.replaced(Native950FeatureState.stored(a.player),Native950BSysEliteDungeons.KEY,contents).commit(a.player);pad(free);
        check(Native950AchievementTrilogy.preflight(a.player,3,end.f),"Achievement alone fits near-full envelope");
        List<Item> bare=new ArrayList<>(contents);bare.add(new Item(47531,1));
        check(bytes(Native950BossRewardContainers.replaced(Native950FeatureState.stored(a.player),Native950BSysEliteDungeons.KEY,bare))<=Native950FeatureState.MAX_BYTES,"Chest alone fits the same near-full envelope");
        check(!Native950BSysEliteDungeons.completed(a.player,3,end.f),"A valid final receipt cannot award without actual chest delivery");
        WorldTile tile=new WorldTile(a.player);before=floorChests(tile);
        check(Native950ShadowReefLoot.trilogy(end.reef.run,a.player,tile),"Undelivered final reward can retry its authentic unconsumed receipt");
        check(chests(a.player)==(free==12?1:0),"Combined plan stores chest only when the whole transaction fits");
        check(floorChests(tile)==before+(free==8?1:0),"Authored ground fallback safely delivers when combined custody cannot fit");
        check(bytes(Native950FeatureState.stored(a.player))<=Native950FeatureState.MAX_BYTES,"Completed state stays within full envelope bound");
        for(int tag=60000;tag<60020;tag++)Native950FeatureState.put(a.player,tag,null);
        state(a.player,0,0,true);
    }}
    static void run()throws Exception{
        Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.5));world.nativeCombat().rollsForTest(Native950BossAminishiAcceptance.HARMLESS);tick(1000);
        content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());banker=NPC.createNative950Diagnostic(3418,new WorldTile(3215,3255,0));
        a=login("trilogy",1);b=login("trilogyguest",2);fixtures();Native950AchievementTrilogy.verify();ordered();orderAndForgery();group();failedImpacts();fullJournal();
        check(Native950BossHooks.failures().isEmpty(),"No boss callback failures "+Native950BossHooks.failures());
        for(Native950BossSeamAcceptance.Client c:Arrays.asList(a,b)){Native950BossInstances.leave(c.player);world.releaseForTest(c.session);c.released=true;}
    }
    public static void main(String[]args){try{
        System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        world=Native950World.getInstance();world.manualTicksForTest(true);saves=new Native950SaveStore(Files.createTempDirectory("950-trilogy-"));world.execute(()->{run();return null;}).get(900,TimeUnit.SECONDS);
        System.out.println("PASS Native950AchievementTrilogyAcceptance: "+checks+" own checks + "+Native950AchievementSeiryuAcceptance.checks+" Seiryu route checks");System.exit(0);
    }catch(Throwable t){t.printStackTrace();System.exit(1);}}
}
