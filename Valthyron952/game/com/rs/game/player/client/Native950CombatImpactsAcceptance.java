package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import io.netty.channel.embedded.EmbeddedChannel;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Real cache/items/HP/rewards; isolated native world thread, no accounts or listener. */
public final class Native950CombatImpactsAcceptance {
    private static int checks;
    private static void check(boolean value,String reason){checks++;if(!value)throw new AssertionError(reason);}
    public static void main(String[] args)throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            check(Native950Hits.verifyCache(),"all native hitmark root/transform/zero-sprite pins");
            ranged();magic();retarget();terminal();npcLanding();multi();display();return null;
        }).get(180,TimeUnit.SECONDS);
        System.out.println("PASS combat impacts: "+checks+" native checks. No rendered-client assertion.");
    }
    private static void ranged(){
        try(F f=new F(0)){
            f.equip(841,882,30);int hp=f.n.getHitpoints();
            Native950CombatProjectiles.Flight shot=Native950CombatProjectiles.prepare(f.p,f.n,Native950MeleeCombat.loadout(f.p));
            check(shot!=null&&shot.graphic>0&&shot.ticks>=1,"arrow presentation resolved before payment");
            check(f.c.attack(f.p,f.n)==null,"ranged attack admitted");f.tick();
            check(f.n.getHitpoints()==hp&&f.n.getNextHits().isEmpty(),"ranged launch does not damage");
            check(f.p.getEquipment().getItem(Equipment.SLOT_ARROWS).getAmount()==29,"one paid arrow at launch");
            f.c.walkAway(f.p);f.advance(shot.ticks);
            check(f.n.getHitpoints()<hp&&f.n.getNextHits().size()==1,"walk preserves exactly one committed arrow");
            int after=f.n.getHitpoints();f.advance(5);check(f.n.getHitpoints()==after,"walking does not launch another arrow");
        }
        try(F f=new F(0)){
            f.equip(806,-1,1);f.p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(806,1));
            int hp=f.n.getHitpoints();check(f.c.attack(f.p,f.n)==null,"last dart attack admitted");f.tick();
            check(f.p.getEquipment().getItem(Equipment.SLOT_WEAPON)==null,"last thrown weapon consumed on launch");
            check(f.n.getHitpoints()==hp,"last dart still in flight");f.advance(Native950CombatProjectiles.ticks(f.p,f.n));
            check(f.n.getHitpoints()<hp&&f.n.getNextHits().size()==1,"last paid dart lands after equipment emptied");
        }
    }
    private static void magic(){
        try(F f=new F(0)){
            f.p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(1381,1));
            int hp=f.n.getHitpoints();Native950MeleeCombat.Loadout load=Native950MeleeCombat.loadout(f.p);
            Native950CombatProjectiles.Flight shot=Native950CombatProjectiles.prepare(f.p,f.n,load);
            check(shot!=null&&shot.graphic>0&&shot.impact>0&&shot.animation>=0,"selected air spell sequence supplies projectile and impact");
            check(f.c.attack(f.p,f.n)==null,"magic admitted with native unlimited-air staff");f.tick();check(f.n.getHitpoints()==hp,"magic launch deferred");
            f.c.walkAway(f.p);f.advance(shot.ticks);check(f.n.getHitpoints()<hp,"magic landed");
            check(f.n.getNextGraphics1()!=null||f.n.getNextGraphics2()!=null,"magic impact graphic on landing");
        }
    }
    private static void retarget(){
        try(F f=new F(0)){
            f.equip(841,882,30);NPC second=f.add(0);f.p.setAtMultiArea(true);f.n.setAtMultiArea(true);second.setAtMultiArea(true);
            int hp=f.n.getHitpoints(),hp2=second.getHitpoints();check(f.c.attack(f.p,f.n)==null,"first target admitted");f.tick();
            check(f.c.attack(f.p,second)==null,"explicit multi-area target switch admitted");f.advance(Native950CombatProjectiles.ticks(f.p,f.n));
            check(f.n.getHitpoints()<hp&&second.getHitpoints()==hp2,"old committed shot lands on its captured target");
            check(f.c.engagedTarget(f.p)==second,"old impact preserves new selection");
            f.n.setHitpoints(0);f.c.npcDied(f.c.fighters.get(f.n),null);check(f.c.engagedTarget(f.p)==second,"old target death preserves new selection");
        }
        try(F f=new F(0)){
            f.equip(841,882,30);f.c.attack(f.p,f.n);f.tick();f.n.setHitpoints(0);f.c.npcDied(f.c.fighters.get(f.n),f.p);
            int deaths=f.deaths;f.advance(Native950CombatProjectiles.ticks(f.p,f.n));
            check(f.n.getNextHits().isEmpty()&&f.deaths==deaths,"dead target arrival causes no hit or duplicate reward");
        }
    }
    private static void terminal(){
        for(int policy=0;policy<4;policy++)try(F f=new F(0)){
            f.equip(841,882,30);int hp=f.n.getHitpoints();f.c.attack(f.p,f.n);f.tick();
            if(policy==0)f.c.detach(f.p);
            if(policy==1)f.p.setNextWorldTile(f.p.transform(1,0,0));
            if(policy==2){f.p.setHitpoints(0);f.c.playerDied(f.p);}
            if(policy==3)World.removeNative950Npc(f.n);
            f.advance(Native950CombatProjectiles.ticks(f.p,f.n)+1);
            check(f.n.getHitpoints()==hp,"committed player impact invalidated by terminal policy "+policy);
        }
    }
    private static void npcLanding()throws Exception {
        try(F f=new F(1)){
            f.equip(841,882,30);int hp=f.p.getHitpoints();f.c.attack(f.p,f.n);f.tick();
            check(f.p.getHitpoints()==hp,"ranged NPC launch deferred");
            prayer(f.p,12);f.c.walkAway(f.p);f.advance(Native950CombatProjectiles.ticks(f.n,f.p));
            check(f.p.getHitpoints()==hp-5,"protection switched on in flight affects landing");
            check(f.p.getNextHits().size()==1,"one NPC impact display");
        }
        try(F f=new F(1)){
            f.equip(841,882,30);int hp=f.p.getHitpoints();f.c.attack(f.p,f.n);f.tick();f.c.detach(f.p);f.advance(4);
            check(f.p.getHitpoints()==hp,"logout cancels incoming projectile");
        }
    }
    private static void multi(){
        try(F f=new F(0)){
            Player other=f.other();f.equip(1277,-1,1);other.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(1277,1));
            check(f.c.attack(f.p,f.n)==null&&f.c.attack(other,f.n)!=null,"single-combat admission remains exclusive");
            f.p.setAtMultiArea(true);f.n.setAtMultiArea(true);check(f.c.attack(other,f.n)!=null,"both players must be in multi");
            other.setAtMultiArea(true);check(f.c.attack(other,f.n)==null,"second attacker admitted only in multi");
            f.tick();check(f.n.getNextHits().size()==2,"both owners launch one melee attack");
            check(f.c.fighters.get(f.n).creditedDamage.size()==2,"separate real-damage XP shares");
            f.c.walkAway(other);f.advance(3);check(f.n.getNextHits().size()==1,"secondary walking pauses only that attacker");
            f.c.stop(f.p);check(f.c.fighters.get(f.n).target==other,"retaliation moves to remaining admitted owner");
            check(f.c.attack(other,f.n)==null,"remaining owner resumes");f.tick();check(f.c.engagedTarget(other)==f.n,"retained secondary selection");
        }
    }
    private static void display()throws Exception {
        try(F f=new F(0)){
            int[] own={133,136,139,477,480,144,142,143,134,458},observer={150,153,156,477,480,161,159,160,151,464};
            Native950BossHitDisplay.Kind[] kinds={Native950BossHitDisplay.Kind.MELEE,Native950BossHitDisplay.Kind.RANGED,Native950BossHitDisplay.Kind.MAGIC,Native950BossHitDisplay.Kind.NECROMANCY,Native950BossHitDisplay.Kind.CONJURE,Native950BossHitDisplay.Kind.TYPELESS,Native950BossHitDisplay.Kind.POISON,Native950BossHitDisplay.Kind.HEAL,Native950BossHitDisplay.Kind.CRITICAL,Native950BossHitDisplay.Kind.BLOCKED};
            java.lang.reflect.Field type=com.rs.network.protocol.modern950.Native950NpcMasks.Hit.class.getDeclaredField("type");type.setAccessible(true);
            for(int i=0;i<kinds.length;i++){
                f.n.getNextHits().clear();Hit h=new Hit(f.p,17,Hit.HitLook.REGULAR_DAMAGE);Native950BossHitDisplay.mark(h,kinds[i]);f.n.getNextHits().add(h);
                Native950Hits.Snapshot snap=Native950Hits.fromRunningCache(f.n);check(snap.size()==1&&snap.refusals()==0,"native display admits "+kinds[i]);
                check(type.getInt(snap.npcHits(f.p.getIndex()).get(0))==own[i]&&type.getInt(snap.npcHits(99).get(0))==observer[i],"viewer kind "+kinds[i]);
                h.setDamage(99);Native950BossHitDisplay.clear();check(type.getInt(snap.npcHits(99).get(0))==observer[i],"snapshot preserves mark "+kinds[i]);
            }
            f.n.getNextHits().clear();f.n.getNextHits().add(new Hit(f.p,1,Hit.HitLook.POISON_DAMAGE));f.n.getNextHits().add(new Hit(f.p,1,Hit.HitLook.HEALED_DAMAGE));
            check(Native950Hits.from(f.n).refusals()==2,"unmarked legacy poison/heal remain fail closed");
            for(Native950BossHitDisplay.Kind kind:new Native950BossHitDisplay.Kind[]{Native950BossHitDisplay.Kind.MELEE,Native950BossHitDisplay.Kind.RANGED,Native950BossHitDisplay.Kind.MAGIC,Native950BossHitDisplay.Kind.NECROMANCY}){
                f.n.getNextHits().clear();Hit h=new Hit(f.p,1,Hit.HitLook.MAGIC_DAMAGE);h.setCriticalMark();Native950BossHitDisplay.mark(h,kind);f.n.getNextHits().add(h);
                check(Native950Hits.from(f.n).size()==1&&Native950Hits.from(f.n).refusals()==0,"typed critical admitted "+kind);
            }
        }
    }
    private static void prayer(Player p,int index)throws Exception {
        java.lang.reflect.Field on=Prayer.class.getDeclaredField("onPrayers");on.setAccessible(true);boolean[][] flags={new boolean[22],new boolean[38]};flags[0][index]=true;on.set(p.getPrayer(),flags);
        java.lang.reflect.Field count=Prayer.class.getDeclaredField("onPrayersCount");count.setAccessible(true);count.setInt(p.getPrayer(),1);p.getPrayer().setPrayerpoints(990);p.getPrayer().refreshStaticPrayerBuffs();
    }
    private static final class F implements AutoCloseable {
        final List<EmbeddedChannel> channels=new ArrayList<>();final List<Player> players=new ArrayList<>();final List<NPC> npcs=new ArrayList<>();
        final Player p;final NPC n;final Native950MeleeCombat c;int deaths;
        F(int style){
            Native950MeleeCombat.Access a=new Native950MeleeCombat.Access(){public void activate(NPC n){}public boolean player(Player p){return players.contains(p)&&p.getRealChannel().isActive();}public boolean npc(NPC n){return World.containsNPC(n);}public boolean clear(WorldTile t){return true;}public boolean reach(Entity a,Entity b){return a.getPlane()==b.getPlane();}public boolean approach(Player p,NPC n){return true;}public Iterable<Player> players(){return players;}public boolean follow(NPC n,WorldTile t){return true;}};
            c=new Native950MeleeCombat(Thread.currentThread(),a,new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int m){return m;}},Native950MeleeCombat::loadout,new Native950MeleeCombat.Rewards(){public void hit(Player p,NPC n,int d){}public void death(NPC n,Player p){deaths++;}});
            p=other();n=add(style);
        }
        Player other(){EmbeddedChannel ch=new EmbeddedChannel();channels.add(ch);Player p=Player.createNative950("impact"+channels.size(),new WorldTile(3217,3258,0),ch);p.setActive(true);World.addNative950Player(p,players.size()+1);World.updateEntityRegion(p);p.loadMapRegions();players.add(p);for(int skill:new int[]{Skills.ATTACK,Skills.STRENGTH,Skills.DEFENCE,Skills.RANGE,Skills.MAGIC,Skills.HITPOINTS}){p.getSkills().setXp(skill,Skills.getXPForLevel(skill,99));p.getSkills().set(skill,99);}p.setHitpoints(p.getMaxHitpoints());p.getCombatDefinitions().setAutoRetaliate(false);
            Native950Skilling.attach(p,new Native950Containers(p,new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops()));c.attach(p);return p;}
        NPC add(int style){NPC n=NPC.createNative950(12353,new WorldTile(3218,3258+npcs.size(),0),1);World.addNative950Npc(n);World.updateEntityRegion(n);npcs.add(n);c.register(n,new Native950NpcCombatProfile(12353,1,126,10000,8,8,10,5,3,3,-1,-1,-1,2,12,"impact fixture",false,false,false,3,0,0,1,-1,new int[]{-1,-1,-1,-1},style,7,false),true);return n;}
        void equip(int weapon,int ammo,int count){p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(weapon,1));if(ammo>=0)p.getEquipment().getItems().set(Equipment.SLOT_ARROWS,new Item(ammo,count));}
        void tick(){for(Player p:players)p.resetMasks();for(NPC n:npcs)n.resetMasks();c.beforeMovement();c.afterMovement();}
        void advance(int ticks){for(int i=0;i<ticks;i++)tick();}
        public void close(){for(Player p:players){c.detach(p);Native950Skilling.detach(p);World.removeNative950Player(p);}c.clear();for(NPC n:npcs)if(World.containsNPC(n))World.removeNative950Npc(n);for(EmbeddedChannel ch:channels)ch.finishAndReleaseAll();Native950BossHitDisplay.clear();}
    }
}


