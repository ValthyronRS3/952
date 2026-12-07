package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.utils.Utils;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.concurrent.TimeUnit;

/** Encrypted ladder and NPC Attack inputs through the real native session and production world ticks. */
public final class Native950BDagannothKingsAcceptance {
    private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception {
        try {
            System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
            Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(0));
            Native950World world=Native950World.getInstance();world.manualTicksForTest(true);
            Native950SaveStore saves=new Native950SaveStore(Files.createTempDirectory("950-dk-acceptance-"));
            world.execute(()->{run(world,saves);return null;}).get(900,TimeUnit.SECONDS);
            System.out.println("PASS Native950BDagannothKingsAcceptance: "+checks+" checks. Encrypted public ladder, two Attack inputs on one Supreme, per-King style immunities including Necromancy, independent HP, private three-King lair and encrypted exit; cache pins and 950 frames decoded. Spinolyps and exact secondary target/flight geometry are declared limits.");System.exit(0);
        }catch(Throwable failure){failure.printStackTrace();System.exit(1);}
    }
    private static void run(Native950World world,Native950SaveStore saves)throws Exception {
        Native950BossHooks.preload();Native950BossModule found=Native950BossRegistry.module(Native950BDagannothKings.KEY);
        check(found instanceof Native950BDagannothKings,"Dagannoth Kings module must be discovered");Native950BDagannothKings module=(Native950BDagannothKings)found;module.verifyCacheBindings();
        Native950Content content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC banker=NPC.createNative950Diagnostic(494,new WorldTile(3217,3257,0));world.addAuthoredNpc(banker,null,0);
        Native950BossSeamAcceptance.Client a=new Native950BossSeamAcceptance.Client(world,"dka",1,new int[]{51,11,17,19},Native950BDagannothKings.EXIT,content,saves,banker);
        Native950BossSeamAcceptance.Client b=new Native950BossSeamAcceptance.Client(world,"dkb",2,new int[]{53,13,19,21},Native950BDagannothKings.EXIT,content,saves,banker);
        world.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        try {
            tick(2);WorldObject ladder=Native950BossSeamAcceptance.objectAt(10230,new WorldTile(1911,4367,0));check(ladder!=null,"entrance ladder in cache");
            a.object(ladder,2,10230);b.object(ladder,2,10230);tick(5);
            check(Native950BDagannothKings.LAIR.contains(a.player)&&Native950BDagannothKings.LAIR.contains(b.player),"encrypted public encounter enters island");
            NPC[] kings=kings(world,null);check(kings.length==3,"three public Kings");
            for(NPC n:kings){check(n.getHitpoints()==3500,"wiki 35000 LP "+n.getId());check(n.getNative950CombatProfile().attackSpeed==4,"four-tick cadence");check(Native950CombatUnits.npcMaxHitLifePoints(n.getNative950CombatProfile())==1788,"wiki max overrides Prime cache4000");}
            NPC supreme=byId(kings,2881);a.npc(supreme,2);b.npc(supreme,2);tick(8);
            check(world.nativeCombat().engagedTarget(a.player)==supreme&&world.nativeCombat().engagedTarget(b.player)==supreme,"two encrypted Attack clicks share Supreme");
            for(NPC n:kings){int allowed=n.getId()==2881?0:n.getId()==2882?1:2;for(int style=0;style<4;style++){
                int before=n.getHitpoints();Hit.HitLook look=style==0?Hit.HitLook.MELEE_DAMAGE:style==1?Hit.HitLook.RANGE_DAMAGE:Hit.HitLook.MAGIC_DAMAGE;
                int actual=world.nativeCombat().abilityHit(a.player,n,10,false,look,style);check((style==allowed?actual>0:actual==0),"style immunity matrix "+n.getId()+" style "+style);check(n.getHitpoints()==before-actual,"actual HP debit");}}
            int primeBefore=byId(kings,2882).getHitpoints();world.nativeCombat().stop(a.player);check(world.nativeCombat().engagedTarget(b.player)==supreme,"one participant leaving preserves the other");check(byId(kings,2882).getHitpoints()==primeBefore,"other king HP independent");
            int supremeKc=Native950BossKillCount.kills(a.player,Native950BDagannothKings.KEY);
            int killed=world.nativeCombat().abilityHit(a.player,supreme,3000,false,Hit.HitLook.MELEE_DAMAGE,0);killed+=world.nativeCombat().abilityHit(a.player,supreme,3000,false,Hit.HitLook.MELEE_DAMAGE,0);
            check(supreme.isDead(),"Supreme kill reaches actual death owner: damage="+killed+" HP="+supreme.getHitpoints()+" playerHP="+a.player.getHitpoints()+" active="+a.player.isActive()+" admits="+Native950BossCombat.admits(world.nativeCombat().fight(supreme),a.player));check(Native950BossKillCount.kills(a.player,Native950BDagannothKings.KEY)==supremeKc+1,"one King increments shared boss KC once");
            for(int t=0;t<132;t++){a.player.setHitpoints(a.player.getMaxHitpoints());b.player.setHitpoints(b.player.getMaxHitpoints());tick(1);}
            check(!supreme.isDead()&&supreme.getHitpoints()==3500,"independent Standard respawn restores Supreme");check(byId(kings,2882).getHitpoints()==primeBefore,"Supreme respawn does not reset Prime HP");
            world.nativeCombat().abilityHit(a.player,supreme,3000,false,Hit.HitLook.MELEE_DAMAGE,0);world.nativeCombat().abilityHit(a.player,supreme,3000,false,Hit.HitLook.MELEE_DAMAGE,0);check(Native950BossKillCount.kills(a.player,Native950BDagannothKings.KEY)==supremeKc+2,"respawn clears once-only reward guard for next kill");
            WorldObject exit=Native950BossSeamAcceptance.objectAt(10229,new WorldTile(2899,4446,0));check(exit!=null,"public exit ladder");
            a.player.setNextWorldTile(Native950BDagannothKings.ARRIVAL);tick(2);a.object(exit,1,10229);tick(4);check(a.player.matches(Native950BDagannothKings.EXIT),"encrypted public exit returns to ladder nook");
            a.player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_CHEST,new com.rs.game.item.Item(10822));a.player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_LEGS,new com.rs.game.item.Item(10824));a.player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_SHIELD,new com.rs.game.item.Item(10826));a.player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_WEAPON,new com.rs.game.item.Item(27412));a.object(ladder,3,10230);Native950BossInstanceWindowAcceptance.startOpen(a);tick(5);Native950BossInstances.Session privateRoom=Native950BossInstances.of(a.player);check(privateRoom!=null&&Native950BDagannothKings.KEY.equals(privateRoom.key()),"encrypted private option creates timed lair");
            check(kings(world,privateRoom).length==3,"private encounter contains all three Kings");check(privateRoom.settings().spawnSpeed==0,"default Standard spawn speed");privateRoom.settings().maxPlayers=1;check(Boolean.TRUE.equals(Native950AchievementDagannoth.trace(privateRoom.battle()).yak.get(a.player)),"entry captures full yak equipment before combat");for(NPC king:kings(world,privateRoom)){king.setHitpoints(1);int style=king.getId()==2881?0:king.getId()==2882?1:2;Hit.HitLook look=style==0?Hit.HitLook.MELEE_DAMAGE:style==1?Hit.HitLook.RANGE_DAMAGE:Hit.HitLook.MAGIC_DAMAGE;world.nativeCombat().abilityHit(a.player,king,100,false,look,style);}check(Native950Achievements.complete(a.player,1284),"accepted private kill awards full-visit yak armour challenge");check(a.player.getVarsManager().getBitValue(37109)==1,"Supreme with cobalt Balmung records its own checklist bit");check(Native950Achievements.complete(a.player,1286),"three accepted private deaths in one tick award They All Fell Down");a.player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_CHEST,null);Native950CombatPreferences.equipmentChanged(a.player,false);a.player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_CHEST,new com.rs.game.item.Item(10822));Native950CombatPreferences.equipmentChanged(a.player,false);check(Boolean.FALSE.equals(Native950AchievementDagannoth.trace(privateRoom.battle()).yak.get(a.player)),"remove-and-restore during a visit keeps yak challenge disqualified");
            WorldTile privateExit=privateRoom.instance().tileOf(new WorldTile(2899,4446,0));a.player.setNextWorldTile(privateRoom.instance().tileOf(Native950BDagannothKings.ARRIVAL));tick(2);
            WorldObject mappedExit=Native950BossSeamAcceptance.objectAt(10229,privateExit);check(mappedExit!=null,"copied exit ladder");a.object(mappedExit,1,10229);tick(4);check(Native950BossInstances.of(a.player)==null&&a.player.matches(Native950BDagannothKings.EXIT),"encrypted private exit releases membership");
            a.healthy("after DK routes and combat");b.healthy("after two-player combat");check(!a.frames.isEmpty()&&!b.frames.isEmpty(),"server frames decoded");
        }finally {world.releaseForTest(a.session);a.released=true;world.releaseForTest(b.session);b.released=true;}
    }
    private static void tick(int n){Native950BossSeamAcceptance.tick(n);}
    private static NPC byId(NPC[] all,int id){for(NPC n:all)if(n.getId()==id)return n;throw new AssertionError("Missing king "+id);}
    private static NPC[] kings(Native950World world,Native950BossInstances.Session session){ArrayList<NPC> list=new ArrayList<NPC>();for(NPC n:world.nativeNpcs())if(n.getId()>=2881&&n.getId()<=2883){Native950BossBattle b=Native950BossBattle.of(n);if(b!=null&&(session==null?b.session()==null:b.session()==session))list.add(n);}return list.toArray(new NPC[0]);}
}
