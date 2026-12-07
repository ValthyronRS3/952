package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import com.rs.utils.Utils;
import com.rs.utils.data.parsers.npcs.NPCSpawnsDataParser;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Cache-backed native-input proof. No direct encounter-method invocation is used. */
public final class Native950BossKingBlackDragonAcceptance {
    private static final String KEY="king-black-dragon";
    private static int checks;
    private static final WorldTile HOME=new WorldTile(2269,4697,0), ARRIVAL=new WorldTile(2273,4681,0), EXIT=new WorldTile(2273,4680,0);
    private static final Native950MeleeCombat.Rolls HARMLESS=new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int max){return 0;}};
    private static final Native950MeleeCombat.Rolls LETHAL=new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int max){return 100000;}public double round(){return 0.0;}};
    public static void main(String[] args)throws Exception{
        try{
            System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"true");System.clearProperty(Native950SpawnScope.PROPERTY);
            System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();NPCSpawnsDataParser.init();
            Native950World world=Native950World.getInstance();world.manualTicksForTest(true);
            Native950SaveStore store=new Native950SaveStore(Files.createTempDirectory("950-kbd-module-"));
            world.execute(()->{run(world,store);return null;}).get(600,TimeUnit.SECONDS);
            System.out.println("PASS native KBD module: "+checks+" checks; real encrypted public/private entry, adopted profile, breath wire output, instance exit/rejoin and death rewards");System.exit(0);
        }catch(Throwable failure){System.out.println("FAIL native KBD module after "+checks+" checks: "+failure);failure.printStackTrace(System.out);System.exit(1);}
    }
    private static void run(Native950World world,Native950SaveStore store)throws Exception{
        Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(0.1));
        Native950BossModule module=Native950BossRegistry.module(KEY);check(module!=null,"module registered");module.verifyCacheBindings();
        check(!Native950BossRegistry.dataProblems().containsKey(KEY+" presentation"),"manifest registered");
        Native950Content content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC banker=NPC.createNative950Diagnostic(394,new WorldTile(3217,3257,0));world.addAuthoredNpc(banker,null,0);
        Native950BossSeamAcceptance.Client a=new Native950BossSeamAcceptance.Client(world,"kbda",1,new int[]{21,5,9,3},new WorldTile(3051,3519,0),content,store,banker);
        Native950BossSeamAcceptance.Client b=new Native950BossSeamAcceptance.Client(world,"kbdb",2,new int[]{23,7,11,5},new WorldTile(3052,3519,0),content,store,banker);
        prepare(a.player);prepare(b.player);world.nativeCombat().rollsForTest(HARMLESS);tick(3);
        WorldObject edge=object(77834,new WorldTile(3051,3521,0));check(edge!=null,"Edgeville artefact placed");
        a.player.setTeleBlockDelay(Utils.currentTimeMillis()+60000);a.object(edge,2,edge.getId());tick(12);
        check(!same(a.player,ARRIVAL)&&a.said("teleport blocked"),"encrypted entry respects teleport block");a.player.setTeleBlockDelay(0);
        a.object(edge,2,edge.getId());for(int i=0;i<20&&!same(a.player,ARRIVAL);i++)tick(1);check(same(a.player,ARRIVAL),"encrypted public entry");
        b.object(edge,2,edge.getId());for(int i=0;i<20&&!same(b.player,ARRIVAL);i++)tick(1);check(same(b.player,ARRIVAL),"second encrypted public entry");
        NPC publicBoss=find(world,HOME);check(publicBoss!=null,"standing KBD is populated");
        Native950BossFight publicFight=world.nativeCombat().fight(publicBoss);check(publicFight!=null&&publicFight.battle()!=null&&KEY.equals(publicFight.battle().key().key),"public KBD adopted by module");
        check(publicBoss.getMaxHitpoints()==4500&&publicFight.profile()==Native950BossProfiles.profile(KEY,50),"authored 45,000 LP profile adopted");
        a.move(new WorldTile(2273,4691,0));b.move(new WorldTile(2274,4691,0));int out=a.frames.size();tickHealed(a,b,20);
        check(projectiles(a,out)>0&&projectiles(b,0)>0,"both native viewers receive breath projectiles");
        check(publicBoss.getX()==HOME.getX()&&publicBoss.getY()==HOME.getY(),"stationary KBD stays at home");
        a.move(ARRIVAL);WorldObject exit=object(1817,EXIT);a.object(exit,1,1817);tick(3);check(same(a.player,Native950KingBlackDragon.EDGEVILLE_RETURN),"public exit returns to Edgeville");
        a.move(new WorldTile(3051,3520,0));a.object(edge,3,edge.getId());tick(3);Native950BossInstanceWindowAcceptance.startSolo(a);tick(3);
        Native950BossInstances.Session session=Native950BossInstances.of(a.player);check(session!=null&&KEY.equals(session.key()),"encrypted private option creates timed instance");
        check(same(a.player,session.instance().tileOf(ARRIVAL)),"private arrival maps to lair");
        NPC privateBoss=find(world,session.instance().tileOf(HOME));check(privateBoss!=null&&privateBoss!=publicBoss,"private boss isolated from public NPC");
        check(world.nativeCombat().fight(privateBoss)!=null,"private boss has encounter");
        WorldObject privateExit=object(1817,session.instance().tileOf(EXIT));check(privateExit!=null,"copied exit artefact exists");a.object(privateExit,1,1817);tick(3);
        check(Native950BossInstances.of(a.player)==null&&same(a.player,Native950KingBlackDragon.EDGEVILLE_RETURN),"encrypted private exit");
        a.move(new WorldTile(3051,3520,0));a.object(edge,5,edge.getId());tick(3);
        check(Native950BossInstances.of(a.player)==session&&find(world,session.instance().tileOf(HOME))==privateBoss,"encrypted rejoin keeps encounter identity");
        a.move(session.instance().tileOf(new WorldTile(2273,4696,0)));int before=Native950BossKillCount.kills(a.player,KEY);world.nativeCombat().rollsForTest(LETHAL);
        privateBoss.setHitpoints(1);tick(2);a.npc(privateBoss,2);for(int i=0;i<20&&!privateBoss.isDead();i++)tick(1);
        check(privateBoss.isDead(),"encrypted Attack defeats private KBD");check(Native950BossKillCount.kills(a.player,KEY)==before+1,"completed encounter grants exactly one KC");
        tick(2);check(Native950BossKillCount.kills(a.player,KEY)==before+1,"death ticks cannot duplicate KC");
        tick(22);check(!privateBoss.isDead()&&privateBoss.getHitpoints()==4500,"engine respawn restores full boss life points");
        b.move(Native950KingBlackDragon.EDGEVILLE_RETURN);world.nativeCombat().rollsForTest(HARMLESS);
        breath(world,a,b,edge,0.1,"fire");breath(world,a,b,edge,0.5,"freeze");breath(world,a,b,edge,0.7,"shock");breath(world,a,b,edge,0.9,"poison");
        a.healthy("after native boss lifecycle");b.healthy("after multiplayer public combat");
        check(Native950BossHooks.failures().isEmpty(),"boss hooks isolated no failure: "+Native950BossHooks.failures());
        world.releaseForTest(a.session);a.released=true;world.releaseForTest(b.session);b.released=true;
    }
    private static void breath(Native950World world,Native950BossSeamAcceptance.Client a,Native950BossSeamAcceptance.Client b,WorldObject edge,double sample,String kind){
        Native950BossInstances.Session previous=Native950BossInstances.of(a.player);
        if(previous!=null){a.move(previous.instance().tileOf(ARRIVAL));tick(2);a.object(object(1817,previous.instance().tileOf(EXIT)),1,1817);tick(3);}
        a.move(new WorldTile(3051,3520,0));tick(2);prepare(a.player);Native950KingBlackDragonAcceptance.wear(a.player,1540);a.player.addFireImmune(3600000L);
        Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(sample));a.object(edge,3,edge.getId());tick(3);Native950BossInstanceWindowAcceptance.startSolo(a);tick(3);
        Native950BossInstances.Session session=Native950BossInstances.of(a.player);check(session!=null,"new private instance for "+kind);
        NPC boss=find(world,session.instance().tileOf(HOME));Native950BossFight f=world.nativeCombat().fight(boss);
        int from=a.frames.size();a.move(session.instance().tileOf(new WorldTile(2273,4691,0)));
        check(Native950BossStatus.walkRefusal(a.player)==null&&a.player.getSkills().getLevel(Skills.ATTACK)==99&&!f.dot(a.player,"poison").active(),"special effects wait for breath landing: "+kind);
        tickHealed(a,b,12);check(projectiles(a,from)>0,"native breath projectile: "+kind);
        if("fire".equals(kind))check(a.player.getHitpoints()==a.player.getMaxHitpoints(),"shield plus antifire blocks ordinary breath");
        if("freeze".equals(kind))check(Native950BossStatus.walkRefusal(a.player)!=null,"freezing breath binds at landing now="+Native950BossClock.now()+" random="+f.random()+" dist="+f.distance(a.player)+" immune="+a.player.isFreezeImmune()+" selected="+Native950BossAttacks.load(KEY).pick(f.random(),"outOfReach")+" hooks="+Native950BossHooks.failures());
        if("shock".equals(kind))check(a.player.getSkills().getLevel(Skills.ATTACK)<99&&a.player.getSkills().getLevel(Skills.HITPOINTS)==99&&a.player.getSkills().getLevel(Skills.PRAYER)==99&&a.player.getSkills().getLevel(Skills.SUMMONING)<99,"shocking breath drains eligible stats only");
        if("poison".equals(kind)){check(f.dot(a.player,"poison").active(),"poisonous breath starts poison");tickHealed(a,b,20);check(f.dot(a.player,"poison").hitsLanded()>0,"repeated poison breath preserves poison damage cadence");}
        if("freeze".equals(kind)){a.move(session.instance().tileOf(new WorldTile(2273,4679,0)));tick(25);check(Native950BossStatus.walkRefusal(a.player)==null,"11-tick bind expires after leaving breath range");}
    }
    private static void prepare(Player p){for(int skill:new int[]{Skills.ATTACK,Skills.STRENGTH,Skills.HITPOINTS,Skills.RANGE,Skills.MAGIC,Skills.PRAYER,Skills.SUMMONING})Native950KingBlackDragonAcceptance.level(p,skill,99);Native950KingBlackDragonAcceptance.level(p,Skills.DEFENCE,1);p.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_WEAPON,new com.rs.game.item.Item(1277,1));p.getAppearence().generateAppearenceData();p.getPrayer().setPrayerpoints(990);p.getCombatDefinitions().setAutoRetaliate(false);}
    private static void tick(int n){Native950BossSeamAcceptance.tick(n);}
    private static void tickHealed(Native950BossSeamAcceptance.Client a,Native950BossSeamAcceptance.Client b,int n){for(int i=0;i<n;i++){a.player.setHitpoints(a.player.getMaxHitpoints());b.player.setHitpoints(b.player.getMaxHitpoints());tick(1);}}
    private static int projectiles(Native950BossSeamAcceptance.Client c,int from){int n=0;for(int i=from;i<c.frames.size();i++)if(c.frames.get(i).kind.name().contains("MAP_PROJ"))n++;return n;}
    private static NPC find(Native950World w,WorldTile at){for(NPC n:w.nativeNpcs())if(n.getId()==50&&same(n,at))return n;return null;}
    private static boolean same(WorldTile a,WorldTile b){return a!=null&&b!=null&&a.getX()==b.getX()&&a.getY()==b.getY()&&a.getPlane()==b.getPlane();}
    private static WorldObject object(int id,WorldTile at){return Native950BossSeamAcceptance.objectAt(id,at);}
    private static void check(boolean pass,String message){if(!pass)throw new AssertionError(message);checks++;System.out.println("ok "+checks+" "+message);}
}
