package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.Graphics;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.*;
import io.netty.channel.embedded.EmbeddedChannel;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Actual encrypted bars/codex plus core damage, source snapshots, isolation and life transitions. */
public final class Native950StormShardsAcceptance {
    private static int checks;
    private static void check(boolean v,String why){if(!v)throw new AssertionError(why);System.out.println("ok "+(++checks)+" "+why);}
    private static final class Rolls implements Native950MeleeCombat.Rolls {double crit=.5;public boolean accurate(long a,long d){return true;}public int damage(int max){return 0;}public double unit(){return crit;}public double round(){return 1;}}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);System.out.println("PASS Native950StormShardsAcceptance "+checks+" checks");System.exit(0);
    }
    private static void run(){try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
        Player p=f.player;for(int k:new int[]{Skills.ATTACK,Skills.STRENGTH,Skills.DEFENCE,Skills.HITPOINTS,Skills.RANGE,Skills.MAGIC})f.level(k,99);
        Rolls rolls=new Rolls();int[] credits={0};Native950MeleeCombat c=new Native950MeleeCombat(Thread.currentThread(),rolls,new Native950MeleeCombat.Rewards(){public void hit(Player p,NPC n,int d){credits[0]+=d;}public void death(NPC n,Player p){}});
        NPC a=npc(c,3258,0),b=npc(c,3260,100000000);
        List<Native950Packets.Packet> packets=new ArrayList<>();f.channel.pipeline().addLast("shards-hud-proof",new ChannelOutboundHandlerAdapter(){public void write(ChannelHandlerContext context,Object value,ChannelPromise promise)throws Exception{if(value instanceof Native950Packets.Packet)packets.add((Native950Packets.Packet)value);super.write(context,value,promise);}});
        try{
            p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetWalkSteps();p.setHitpoints(p.getMaxHitpoints());World.updateEntityRegion(p);
            c.attach(p);Native950Abilities.attach(p);Native950Abilities.bootstrap(p);p.getInterfaceManager().registerNativeOpen(1430,1477,71);
            p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(45528));check(c.attack(p,a)==null,"ordinary target admitted");
            cast(f,"Storm Shards");check(Native950StormShards.count(p,a)==0&&cooldown(p,"Storm Shards")==0,"locked Storm Shards has no state or cooldown");
            f.give(35150,2);f.input.beginTick();f.drain();f.input.beginTick();f.button(35150,1);f.drain();
            check(Native950AbilityUnlocks.has(p,"storm_shards")&&f.amount(35150)==1,"actual codex atomically unlocks both abilities");
            f.input.beginTick();f.button(35150,1);check(f.amount(35150)==1,"duplicate Read preserves remaining codex");
            Native950Abilities.reset(p);Native950Abilities.setAdrenaline(p,500);Native950AbilityLoadout l=c.abilityLoadout(p,a);double one=l.base*.85*l.prayer;
            int hp=a.getHitpoints(),mine=p.getHitpoints();p.resetMasks();a.resetMasks();f.output.clear();cast(f,"Storm Shards");av(f,a,"Storm Shards");
            check(Native950StormShards.count(p,a)==1&&near(Native950StormShards.stored(p,a),one),"first shard stores exact85percent personal life points");
            hud(f,a,1,packets);
            check(a.getHitpoints()==hp&&p.getHitpoints()==mine&&credits[0]==0,"stacking has no fabricated damage, healing or damage credit");
            check(Native950Abilities.adrenaline(p)==590&&cooldown(p,"Storm Shards")==50,"basic shard grants9percent and starts30second cooldown");
            cast(f,"Storm Shards");check(Native950StormShards.count(p,a)==1&&Native950Abilities.adrenaline(p)==590,"recharging shard cannot add a stack or adrenaline");
            for(int i=1;i<10;i++){ticks(f,50);cast(f,"Storm Shards");}
            check(Native950StormShards.count(p,a)==10&&near(Native950StormShards.stored(p,a),10*one),"ten actual casts accumulate independent stored source damage");
            hud(f,a,10,packets);c.stop(p);check(c.attack(p,b)==null,"HUD changes to a target without stored shards");hud(f,b,0,packets);c.stop(p);check(c.attack(p,a)==null,"HUD returns to the original shard target");hud(f,a,10,packets);
            ticks(f,50);Native950Abilities.setAdrenaline(p,600);cast(f,"Storm Shards");
            check(Native950StormShards.count(p,a)==10&&Native950Abilities.adrenaline(p)==600&&cooldown(p,"Storm Shards")==0,"ten-stack refusal spends no resources or cooldown");
            double stored=Native950StormShards.stored(p,a);p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(4151));
            check(c.abilityLoadout(p,a).base!=l.base,"detonation weapon has different ability damage");hp=a.getHitpoints();Native950Abilities.setAdrenaline(p,500);p.resetMasks();a.resetMasks();f.output.clear();cast(f,"Shatter");av(f,a,"Shatter");
            check(hp-a.getHitpoints()==(int)Math.floor(stored/10)&&Native950StormShards.count(p,a)==0,"Shatter uses stored damage after a weapon switch and consumes all stacks");
            hud(f,a,0,packets);
            check(Native950Abilities.adrenaline(p)==350&&cooldown(p,"Shatter")==200,"pop threshold costs15percent and starts120second cooldown");
            ticks(f,200);Native950Abilities.setAdrenaline(p,500);hp=a.getHitpoints();cast(f,"Shatter");
            check(Native950Abilities.adrenaline(p)==350&&cooldown(p,"Shatter")==0&&a.getHitpoints()==hp,"empty Shatter spends adrenaline without damage or cooldown");
            ticks(f,3);Native950Abilities.setAdrenaline(p,499);cast(f,"Shatter");check(Native950Abilities.adrenaline(p)==499,"threshold admission still requires50percent");
            Native950Abilities.reset(p);Native950Abilities.setAdrenaline(p,1000);Native950StormShards.add(p,a,100000);hp=a.getHitpoints();cast(f,"Shatter");
            check(hp-a.getHitpoints()==3000,"stored burst is capped at30000 life points in the real target pipeline");
            Native950Abilities.reset(p);Native950StormShards.add(p,a,1000);Native950Abilities.setAdrenaline(p,500);rolls.crit=0;hp=a.getHitpoints();cast(f,"Shatter");rolls.crit=.5;
            check(hp-a.getHitpoints()==150,"Shatter can critically strike the whole stored amount");
            finalAmmunition(f,c,a);refusal(f,c,a,b);phase(f,c,a,b);lifecycle(f,c,a);
            check(f.transport.terminalFailure()==null,"native Shards packets retain healthy transport");
        }finally{Native950Abilities.close(p);c.detach(p);c.clear();World.removeNative950Npc(a);World.removeNative950Npc(b);f.channel.pipeline().remove("shards-hud-proof");}
    }}
    private static NPC npc(Native950MeleeCombat c,int x,int armour){NPC n=NPC.createNative950(12353,new WorldTile(x,3235,0),1);World.addNative950Npc(n);World.updateEntityRegion(n);
        c.register(n,new Native950NpcCombatProfile(12353,1,126,100000,1,1,0,10,3,3,-1,-1,-1,0,0,"Shard target",false,false,false,3,armour,0,1,-1,new int[]{50,50,50,50},0,1,false),true);return n;}
    private static void finalAmmunition(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC a){
        Player p=f.player;Native950Abilities.reset(p);c.stop(p);p.setLocation(new WorldTile(3255,3235,0));World.updateEntityRegion(p);
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(863,1));check(c.attack(p,a)==null,"final thrown weapon target admitted beyond bare-hand reach");
        Native950Abilities.setAdrenaline(p,500);cast(f,"Storm Shards");
        check(p.getEquipment().getWeaponId()==-1&&Native950StormShards.count(p,a)==1&&Native950Abilities.adrenaline(p)==590,"last knife pays once and admitted Storm Shards retains its captured range");
        Native950Abilities.reset(p);p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(863,1));Native950StormShards.add(p,a,1000);Native950Abilities.setAdrenaline(p,500);int hp=a.getHitpoints();cast(f,"Shatter");
        check(p.getEquipment().getWeaponId()==-1&&hp-a.getHitpoints()==100&&Native950StormShards.count(p,a)==0&&Native950Abilities.adrenaline(p)==350,"last knife Shatter applies stored damage and exact payment at captured range");
        Native950Abilities.reset(p);p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(863,1));p.setLocation(new WorldTile(3252,3235,0));World.updateEntityRegion(p);Native950Abilities.setAdrenaline(p,500);cast(f,"Storm Shards");
        check(p.getEquipment().getWeaponId()==863&&p.getEquipment().getItem(Equipment.SLOT_WEAPON).getAmount()==1&&Native950Abilities.adrenaline(p)==500&&Native950StormShards.count(p,a)==0,"out-of-range Storm Shards preserves the final knife and adrenaline");
        p.setLocation(new WorldTile(3259,3235,0));World.updateEntityRegion(p);p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(45528));
    }
    private static void refusal(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC a,NPC b){
        Player p=f.player;Native950Abilities.reset(p);c.stop(p);check(c.attack(p,b)==null,"resistant second target admitted");Native950Abilities.setAdrenaline(p,600);cast(f,"Storm Shards");
        check(Native950StormShards.count(p,b)==0&&Native950Abilities.adrenaline(p)==690,"below-one-percent shard misses but pays its admitted basic cast");
        Native950StormShards.add(p,b,1000);ticks(f,3);Native950Abilities.setAdrenaline(p,500);cast(f,"Shatter");
        check(Native950StormShards.count(p,b)==1&&Native950Abilities.adrenaline(p)==350&&cooldown(p,"Shatter")==200,"missed Shatter pays threshold but retains unhit stacks");
        Native950Abilities.reset(p);Native950AbilityUnlocks.grant(p,"ingenuity");cast(f,"Ingenuity of the Humans");cast(f,"Storm Shards");
        check(Native950StormShards.count(p,b)==1&&!Native950Ingenuity.active(p),"Ingenuity boosts the admitted Storm Shards stack");
        Native950Abilities.reset(p);c.stop(p);check(c.attack(p,a)==null,"return to ordinary target");Native950Abilities.setAdrenaline(p,500);
        p.getControlerManager().startControler(new Controller(){public void start(){}public boolean processButtonClick(int a,int b,int c,int d,int e){return false;}});cast(f,"Storm Shards");p.getControlerManager().forceStop();
        check(Native950StormShards.count(p,a)==0&&Native950Abilities.adrenaline(p)==500,"controller veto preserves resources and zero stack state");
        Native950ActionBar.command(p,new String[]{"mode","classic"});cast(f,"Storm Shards");check(Native950StormShards.count(p,a)==0,"Classic refuses Storm Shards");Native950ActionBar.command(p,new String[]{"mode","full"});
    }
    private static void phase(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC a,NPC b){
        Player p=f.player;Native950Abilities.reset(p);for(int i=0;i<5;i++)Native950StormShards.add(p,a,1000+i*100);
        Native950StormShards.phase(a,b,true);check(Native950StormShards.count(p,a)==0&&Native950StormShards.count(p,b)==2&&near(Native950StormShards.stored(p,b),2400),"halved phase transfer floors odd stack count and preserves mean stored damage");
        Native950StormShards.phase(b,a,false);check(Native950StormShards.count(p,a)==2&&near(Native950StormShards.stored(p,a),2400),"ordinary phase transfer keeps count and damage");
        Native950StormShards.clear(a);check(Native950StormShards.count(p,a)==0,"explicit clearing phase retires all caster stacks");
        EmbeddedChannel channel=new EmbeddedChannel();Player other=Player.createNative950("shard-owner",new WorldTile(p),channel);other.setActive(true);other.setHitpoints(other.getMaxHitpoints());
        try{c.attach(other);Native950Abilities.attach(other);Native950StormShards.add(p,a,1000);Native950StormShards.add(other,a,2000);
            check(Native950StormShards.count(p,a)==1&&Native950StormShards.count(other,a)==1,"caster sessions keep independent stacks on one NPC");
            Native950StormShards.take(p,a);check(Native950StormShards.count(other,a)==1,"one caster's detonation cannot take another caster's stored damage");
        }finally{Native950Abilities.close(other);c.detach(other);channel.finishAndReleaseAll();}
        check(Native950StormShards.count(other,a)==0,"caster session close removes its target-owned record");
    }
    private static void lifecycle(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC a){Player p=f.player;
        Native950StormShards.add(p,a,1000);c.stop(p);ticks(f,20);check(Native950StormShards.count(p,a)==0,"leaving combat clears pending PvM shards");
        check(c.attack(p,a)==null,"death fixture target admitted");Native950StormShards.add(p,a,1000);a.setHitpoints(1);c.abilityHit(p,a,1000000,true,com.rs.game.Hit.HitLook.MELEE_DAMAGE,Native950CombatStyles.MELEE);
        check(Native950StormShards.count(p,a)==0,"actual target death retires stacks before a later NPC life");
    }
    private static int cooldown(Player p,String name){return Native950UtilityAbilities.remaining(p,Native950AbilityBook.byName(name));}
    private static void av(Native950ProductionUiAcceptance.Fixture f,NPC target,String name){
        Native950AbilityBook.Ability a=Native950AbilityBook.byName(name);int expected=RS3ClientScriptMap.getMap(a.animationEnum).getDefaultIntValue();
        check(expected>0&&f.player.getNextAnimation()!=null&&f.player.getNextAnimation().getIds()[0]==expected,"actual "+name+" publishes its authored default-only body sequence");
        Native950AbilityPresentation.Visual v=Native950AbilityPresentation.resolve(a,expected);
        if(v.cast>0)check(graphic(f.player,v.cast),"actual "+name+" publishes its typed caster graphic");
        if(v.impact>0){check(graphic(target,v.impact),"actual "+name+" publishes its typed target impact");com.rs.network.protocol.modern950.Native950NpcMasks.Update masks=Native950EntityMasks.npcMasks(target,false);check(masks!=null&&(masks.mask()&com.rs.network.protocol.modern950.Native950NpcMasks.MASK_SPOTANIMS)!=0,"authored "+name+" impact survives the native NPC serializer");}
        check(v.projectile>0&&f.output.contains(com.rs.network.protocol.modern950.Native950Protocol.ServerPacket.MAP_PROJANIM),"actual "+name+" emits its typed projectile on native transport");
    }
    private static boolean graphic(com.rs.game.Entity actor,int id){for(Graphics g:new Graphics[]{actor.getNextGraphics1(),actor.getNextGraphics2(),actor.getNextGraphics3(),actor.getNextGraphics4()})if(g!=null&&g.getId()==id&&Native950CombatGraphics.allows(actor,g))return true;return false;}
    private static void hud(Native950ProductionUiAcceptance.Fixture f,NPC target,int count,List<Native950Packets.Packet> packets){
        packets.clear();int dirty=f.player.getVarsManager().getValue(895);Native950TargetHud.tick(f.player);f.drain();
        check(Native950TargetHud.target(f.player)==target&&f.player.getVarsManager().getBitValue(28639)==(count>0?1:0)&&f.player.getVarsManager().getBitValue(28640)==count,"selected target HUD publishes authored Storm Shards presence and count "+count);
        Native950Packets.Packet expected=Native950Packets.varbitSmall(28640,count);boolean sent=false;for(Native950Packets.Packet packet:packets)if(packet.type()==expected.type()&&Arrays.equals(packet.payload(),expected.payload()))sent=true;
        check(sent&&f.player.getVarsManager().getValue(895)!=dirty,"changed Storm Shards count and repaint listener reach native transport "+count);
        packets.clear();Native950TargetHud.tick(f.player);check(packets.isEmpty(),"unchanged shard target sends no redundant UI updates");
    }
    private static boolean near(double a,double b){return Math.abs(a-b)<1e-6;}
    private static void cast(Native950ProductionUiAcceptance.Fixture f,String name){f.input.beginTick();Native950ActionBar.command(f.player,new String[]{"1",name});f.nativeButton(1430,66,-1,-1);f.drain();}
    private static void ticks(Native950ProductionUiAcceptance.Fixture f,int count){for(int i=0;i<count;i++){World.currentTime++;Native950Abilities.tick(f.player);f.drain();}}
}
