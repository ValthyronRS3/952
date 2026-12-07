package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.*;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Reprisal's real native input, actual HP accounting, locked-target return and authored timer. */
public final class Native950ReprisalAcceptance {
    private static int checks;
    private static void check(boolean value,String why){if(!value)throw new AssertionError(why);System.out.println("ok "+(++checks)+" "+why);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS Native950ReprisalAcceptance "+checks+" native recording/return/lifecycle checks");System.exit(0);
    }
    private static void run(){try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
        Player p=f.player;for(int k:new int[]{Skills.ATTACK,Skills.STRENGTH,Skills.DEFENCE,Skills.HITPOINTS,Skills.PRAYER,Skills.MAGIC})f.level(k,99);
        Native950MeleeCombat c=new Native950MeleeCombat(Thread.currentThread(),new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int m){return 0;}public double unit(){return .5;}public double round(){return 1;}});
        NPC a=npc(c,3258),b=npc(c,3260);List<Native950Packets.Packet> packets=new ArrayList<>();
        f.channel.pipeline().addLast("reprisal-packets",new ChannelOutboundHandlerAdapter(){public void write(ChannelHandlerContext context,Object value,ChannelPromise promise)throws Exception{if(value instanceof Native950Packets.Packet)packets.add((Native950Packets.Packet)value);super.write(context,value,promise);}});
        try{
            p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetWalkSteps();World.updateEntityRegion(p);p.setHitpoints(990);p.getEquipment().getItems().set(3,new Item(1215));
            c.attach(p);Native950Abilities.attach(p);Native950Abilities.bootstrap(p);p.getInterfaceManager().registerNativeOpen(1430,1477,71);
            check(c.attack(p,a)==null,"ordinary native target admitted");Native950Abilities.setAdrenaline(p,500);cast(f);
            check(!Native950Reprisal.active(p)&&energy(p)==500&&cooldown(p)==0,"locked ability has no effect or payment");
            f.level(Skills.HITPOINTS,1);f.give(37630,2);f.input.beginTick();f.drain();f.input.beginTick();f.button(37630,1);f.drain();
            check(Native950AbilityUnlocks.has(p,"reprisal")&&f.amount(37630)==1,"real codex reads below85 and atomically unlocks Reprisal");
            check(packet(packets,Native950Packets.varbitSmall(32628,1)),"exact32628 unlock reaches the native client");
            f.input.beginTick();f.button(37630,1);f.drain();check(f.amount(37630)==1,"duplicate codex preserves remaining item");
            cast(f);check(!Native950Reprisal.active(p)&&energy(p)==500,"level85 still required to activate learned Reprisal");f.level(Skills.HITPOINTS,99);p.setHitpoints(990);
            for(int boss=0;boss<2;boss++){
                if(boss==1){c.stop(p);c.attachEncounter(a,a.getNative950CombatProfile(),new Native950BossEncounter(){},null);check(c.attack(p,a)==null,"scripted boss target admitted");}
                mechanics(f,c,a,b,packets,boss==0?"ordinary":"boss");
            }
            channelCoexistence(f,c,a);ordinaryChannelReplacement(f,c,a);rapidBossRespawn(f,c,a);lifecycle(f,c,a,b);f.drain();check(f.transport.terminalFailure()==null,"all Reprisal native output preserves encrypted transport");
        }finally{Native950TargetModifiers.clear(a);Native950Abilities.close(p);c.detach(p);c.clear();World.removeNative950Npc(a);World.removeNative950Npc(b);f.channel.pipeline().remove("reprisal-packets");}
    }}
    private static NPC npc(Native950MeleeCombat c,int x){NPC n=NPC.createNative950(12353,new WorldTile(x,3235,0),1);World.addNative950Npc(n);World.updateEntityRegion(n);
        c.register(n,new Native950NpcCombatProfile(12353,1,126,50000,1,1,0,10,3,3,-1,-1,-1,0,0,"Reprisal target",false,false,false,3,0,0,1,-1,new int[]{90,90,90,90},0,1,false),true);return n;}
    private static void mechanics(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC a,NPC b,List<Native950Packets.Packet> packets,String label){
        Player p=f.player;prepare(f,c,a);Native950Abilities.setAdrenaline(p,499);cast(f);check(!Native950Reprisal.active(p)&&energy(p)==499,label+" first activation requires50percent threshold");
        Native950Abilities.setAdrenaline(p,500);packets.clear();cast(f);check(Native950Reprisal.active(p)&&energy(p)==350&&cooldown(p)==100,label+" first activation records, costs15percent and starts100tick cooldown");
        check(Native950Abilities.globalBlocked(p),label+" first activation starts global cooldown");
        check(packet(packets,Native950Packets.runClientScript(6570,33650,0,100,1,1))&&packet(packets,Native950Packets.runClientScript(10624,33650,1)),label+" authored accepted-start deadline and buff entry are published");
        int hp=a.getHitpoints();check(c.abilitySelfHit(p,100)==100&&Native950Reprisal.storedDamage(p)==100,label+" actual self damage is stored");
        cast(f);check(Native950Reprisal.active(p)&&a.getHitpoints()==hp&&energy(p)==350,label+" same-tick repeat is refused without spending (documented1tick policy)");
        packets.clear();ticks(f,1);check(Native950Abilities.globalBlocked(p)&&cooldown(p)==99,label+" second world tick is still inside global cooldown");
        c.stop(p);check(c.attack(p,b)==null,label+" player can change targets during recording");int other=b.getHitpoints();Native950Abilities.setAdrenaline(p,0);cast(f);
        check(!Native950Reprisal.active(p)&&hp-a.getHitpoints()==100&&b.getHitpoints()==other,label+" free off-GCD repeat returns only to original target");
        check(energy(p)==0&&cooldown(p)==99&&Native950Abilities.globalBlocked(p),label+" repeat leaves cost, original cooldown and global epoch unchanged");
        check(packet(packets,Native950Packets.runClientScript(10624,33650,0))&&!packet(packets,Native950Packets.runClientScript(6570,33650,0,99,0,1)),label+" repeat clears buff without restarting client cooldown/timer");
        prepare(f,c,a);cast(f);c.abilitySelfHit(p,120);hp=a.getHitpoints();ticks(f,9);check(Native950Reprisal.active(p)&&a.getHitpoints()==hp,label+" automatic return has not happened before10ticks");ticks(f,1);
        check(!Native950Reprisal.active(p)&&hp-a.getHitpoints()==120&&cooldown(p)==90,label+" automatic return resolves at10ticks");
        prepare(f,c,a);cast(f);int dealt=c.scriptedNpcHit(a,p,80,Native950CombatStyles.MELEE,true,Hit.HitLook.MELEE_DAMAGE,true);check(dealt>0&&Native950Reprisal.storedDamage(p)==dealt,label+" incoming strike records acceptedHP only");
        hp=a.getHitpoints();ticks(f,1);cast(f);check(hp-a.getHitpoints()==dealt,label+" return uses actual incomingHP with no ability damage reroll");
        prepare(f,c,a);cast(f);c.abilitySelfHit(p,100);Native950TargetModifiers.apply(a,Native950TargetModifiers.HEX_VULNERABILITY,"vulnerability",Native950TargetModifiers.Stat.DAMAGE_TAKEN,1.1,60000);hp=a.getHitpoints();ticks(f,1);cast(f);
        check(hp-a.getHitpoints()==110,label+" Vulnerability affects fixed return once");Native950TargetModifiers.clear(a);
        prepare(f,c,a);cast(f);for(int i=0;i<6;i++){p.setHitpoints(990);check(c.abilitySelfHit(p,800)==800,label+" actual large stored hit "+i);}hp=a.getHitpoints();ticks(f,1);cast(f);check(hp-a.getHitpoints()==3000,label+" large stored total caps at30000LP");
        prepare(f,c,a);p.getEquipment().getItems().set(3,new Item(1381));cast(f);c.abilitySelfHit(p,100);a.resetMasks();ticks(f,1);cast(f);
        check(a.getNextHits()!=null&&!a.getNextHits().isEmpty()&&a.getNextHits().get(a.getNextHits().size()-1).getLook()==Hit.HitLook.MAGIC_DAMAGE,label+" staff return carries Magic style without requiring runes");p.getEquipment().getItems().set(3,new Item(1215));
        mitigation(f,c,a,label);
        for(int distance:new int[]{15,16}){prepare(f,c,a);cast(f);c.abilitySelfHit(p,100);p.setLocation(new WorldTile(a.getX()+distance,a.getY(),a.getPlane()));World.updateEntityRegion(p);hp=a.getHitpoints();ticks(f,1);cast(f);check(hp-a.getHitpoints()==(distance==15?100:0),label+" fixed return respects"+distance+"tile boundary");}
    }
    private static void mitigation(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC a,String label){
        Player p=f.player;prepare(f,c,a);p.getEquipment().getItems().set(5,new Item(1173));
        f.input.beginTick();Native950ActionBar.command(p,new String[]{"1","Resonance"});f.nativeButton(1430,66,-1,-1);f.drain();
        check(Native950DefensiveAbilities.resonance(p),label+" real native Resonance is active");ticks(f,3);Native950Abilities.setAdrenaline(p,500);cast(f);p.setHitpoints(500);
        int dealt=c.scriptedNpcHit(a,p,100,Native950CombatStyles.MELEE,true,Hit.HitLook.MELEE_DAMAGE,true);
        check(dealt==0&&p.getHitpoints()>500&&Native950Reprisal.storedDamage(p)==0,label+" Resonance healing contributes no stored damage");p.getEquipment().getItems().set(5,null);
        int hp=a.getHitpoints();ticks(f,1);cast(f);check(a.getHitpoints()==hp,label+" empty record emits no return damage");
        Native950BossFight fight=c.fighters.get(a).fight;
        if(fight!=null){
            for(Native950BossAttack.Hardness hardness:Native950BossAttack.Hardness.values()){
                prepare(f,c,a);cast(f);int before=p.getHitpoints();
                Native950BossFight.Result result=fight.hit(p,Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("Reprisal typeless proof").range(700,700).hardness(hardness).accuracy(Native950BossAttack.Accuracy.ALWAYS).build());
                int actual=before-p.getHitpoints();check(result.applied()&&actual>0&&Native950Reprisal.storedDamage(p)==actual,label+" records actual "+hardness+" typeless damage");hp=a.getHitpoints();ticks(f,1);cast(f);check(hp-a.getHitpoints()==actual,label+" returns stored "+hardness+" typeless damage");
            }
            prepare(f,c,a);cast(f);for(int i=0;i<5;i++){p.setHitpoints(990);c.abilitySelfHit(p,800);}fight.setDefences(Native950BossDefences.builder().softCap(1,.5).build());hp=a.getHitpoints();ticks(f,1);cast(f);
            check(hp-a.getHitpoints()==2000,"40000LP stored is mitigated before the global30000LP cap");fight.setDefences(Native950BossDefences.NOTHING);
            prepare(f,c,a);cast(f);c.abilitySelfHit(p,100);fight.setDefences(Native950BossDefences.builder().immune(Native950CombatStyles.MELEE).build());hp=a.getHitpoints();ticks(f,1);cast(f);check(a.getHitpoints()==hp&&!Native950Reprisal.active(p),"boss style immunity rejects return without retaining stale record");fight.setDefences(Native950BossDefences.NOTHING);
        }
    }
    private static void channelCoexistence(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC a){
        Player p=f.player;Native950AbilityUnlocks.grant(p,"onslaught");
        prepare(f,c,a);cast(f);c.abilitySelfHit(p,100);ticks(f,3);Native950Abilities.setAdrenaline(p,1000);other(f,"Onslaught");
        check(Native950Onslaught.active(p)&&Native950Reprisal.active(p),"Onslaught may start while Reprisal records");ticks(f,1);Native950Ingenuity.activate(p);check(Native950Ingenuity.active(p),"manual repeat fixture has a pending Ingenuity token");cast(f);
        check(!Native950Onslaught.active(p)&&!Native950Reprisal.active(p)&&!Native950Ingenuity.active(p),"manual Reprisal recast cancels channel and consumes next-ability token");
        prepare(f,c,a);cast(f);c.abilitySelfHit(p,100);ticks(f,3);Native950Abilities.setAdrenaline(p,1000);other(f,"Onslaught");check(Native950Onslaught.active(p),"automatic return fixture starts a real Onslaught channel");ticks(f,7);
        check(!Native950Reprisal.active(p)&&Native950Onslaught.active(p),"automatic Reprisal return does not interrupt the concurrent channel");Native950Onslaught.cancel(p);
    }
    private static void ordinaryChannelReplacement(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC a){
        Player p=f.player;prepare(f,c,a);p.getEquipment().getItems().set(3,new Item(1307));
        check(Native950GameSettings.set(p,49438,1),"ordinary channel fixture disables automatic basic attacks");
        Native950Abilities.setAdrenaline(p,1000);other(f,"Assault");
        check(Native950OffensiveAbilities.pending(p),"real native Assault input is queued");combatTicks(f,c,1);
        check(Native950OffensiveAbilities.channelAbility(p)!=null,"Assault owns the ordinary channel after activation");
        combatTicks(f,c,3);check(Native950OffensiveAbilities.channelAbility(p)!=null&&!Native950Abilities.globalBlocked(p),"Assault remains active after its global cooldown");
        Native950Abilities.setAdrenaline(p,499);cast(f);check(!Native950Reprisal.active(p)&&Native950OffensiveAbilities.channelAbility(p)!=null,"refused Reprisal preserves the running Assault");
        Native950Abilities.setAdrenaline(p,500);cast(f);
        check(Native950Reprisal.active(p)&&Native950OffensiveAbilities.channelAbility(p)==null,"accepted first Reprisal interrupts the ordinary Assault channel");
        int hp=a.getHitpoints();combatTicks(f,c,5);check(a.getHitpoints()==hp,"cancelled Assault emits no remaining scheduled damage");
        p.getEquipment().getItems().set(3,new Item(1215));
    }
    private static void rapidBossRespawn(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC a){
        Player p=f.player;prepare(f,c,a);cast(f);c.abilitySelfHit(p,100);
        Native950MeleeCombat.Fighter fighter=c.fighters.get(a);Native950BossFight fight=fighter.fight;long life=fighter.life;
        check(fight!=null&&Native950Reprisal.active(p),"rapid respawn fixture records against a real boss fight");
        a.setHitpoints(50);check(c.executionHit(p,a,50)==50&&a.isDead(),"actual execution kills the original boss life");
        fight.respawn();a.setNextWorldTile(null);
        check(!a.isDead()&&fighter.respawnAt==0&&c.fighters.get(a)==fighter,"actual boss respawn reuses the same living fighter before Reprisal ticks");
        check(fighter.life==life+1,"accepted boss respawn advances its combat life epoch exactly once");
        long respawned=fighter.life;fight.respawn();check(fighter.life==respawned,"rejected repeat respawn does not advance a living boss epoch");
        int hp=a.getHitpoints();check(c.attack(p,a)==null,"rapidly respawned boss can be reengaged");ticks(f,1);cast(f);
        check(!Native950Reprisal.active(p)&&a.getHitpoints()==hp,"stored Reprisal cannot return onto the rapidly respawned boss");
    }
    private static void combatTicks(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,int count){for(int i=0;i<count;i++){World.currentTime++;Native950Abilities.tick(f.player);c.beforeMovement();c.afterMovement();f.drain();}}
    private static void other(Native950ProductionUiAcceptance.Fixture f,String name){f.input.beginTick();Native950ActionBar.command(f.player,new String[]{"1",name});f.nativeButton(1430,66,-1,-1);f.drain();}
    private static void lifecycle(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC a,NPC b){Player p=f.player;
        prepare(f,c,a);c.stop(p);cast(f);c.abilitySelfHit(p,100);check(Native950Reprisal.active(p),"targetless activation records damage");check(c.attack(p,b)==null,"targetless caster later selects an enemy");int hp=b.getHitpoints();ticks(f,1);cast(f);check(b.getHitpoints()==hp&&!Native950Reprisal.active(p),"initially-null lock does not acquire an undocumented later target");
        prepare(f,c,a);cast(f);c.abilitySelfHit(p,100);c.fighters.get(a).life++;hp=a.getHitpoints();ticks(f,1);check(!Native950Reprisal.active(p)&&a.getHitpoints()==hp,"changed NPC life epoch invalidates stored return");
        prepare(f,c,a);cast(f);c.abilitySelfHit(p,100);Native950Abilities.reset(p);check(!Native950Reprisal.active(p)&&Native950Reprisal.storedDamage(p)==0,"full combat reset clears stored state");
        prepare(f,c,a);cast(f);c.abilitySelfHit(p,100);Native950UtilityAbilities.close(p);check(!Native950Reprisal.active(p),"session owner close retires recorded damage");Native950UtilityAbilities.attach(p);
        prepare(f,c,a);Native950ActionBar.command(p,new String[]{"mode","classic"});cast(f);check(!Native950Reprisal.active(p)&&energy(p)==500,"Classic cannot activate Reprisal");Native950ActionBar.command(p,new String[]{"mode","full"});
    }
    private static void prepare(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n){Player p=f.player;Native950Abilities.reset(p);p.setHitpoints(990);p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetWalkSteps();World.updateEntityRegion(p);n.setHitpoints(50000);c.stop(p);check(c.attack(p,n)==null,"fresh Reprisal target admitted");Native950Abilities.setAdrenaline(p,500);}
    private static int energy(Player p){return Native950Abilities.adrenaline(p);}
    private static int cooldown(Player p){return Native950UtilityAbilities.remaining(p,Native950AbilityBook.byName("Reprisal"));}
    private static void cast(Native950ProductionUiAcceptance.Fixture f){f.input.beginTick();Native950ActionBar.command(f.player,new String[]{"1","Reprisal"});f.nativeButton(1430,66,-1,-1);f.drain();}
    private static void ticks(Native950ProductionUiAcceptance.Fixture f,int n){for(int i=0;i<n;i++){World.currentTime++;Native950Abilities.tick(f.player);f.drain();}}
    private static boolean packet(List<Native950Packets.Packet> packets,Native950Packets.Packet expected){for(Native950Packets.Packet p:packets)if(p.type()==expected.type()&&Arrays.equals(p.payload(),expected.payload()))return true;return false;}
}
