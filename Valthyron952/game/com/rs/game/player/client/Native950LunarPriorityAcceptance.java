package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
import java.util.*;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.*;

/** Actual incoming transactions with simultaneously armed Lunar spells and defensive abilities. */
public final class Native950LunarPriorityAcceptance {
    private static int checks;
    private static void check(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
    private static final Native950MeleeCombat.Rolls ROLLS=new Native950MeleeCombat.Rolls(){
        public boolean accurate(long a,long d){return true;}public int damage(int maximum){return 0;}public double unit(){return .5;}public double round(){return 1;}
    };
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.5));
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS Native950LunarPriorityAcceptance: "+checks+" ordinary/boss Disruption, Resonance, Devotion, Vengeance and spirit-shield transaction checks");System.exit(0);
    }
    private static void run(){try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
        Player p=f.player;for(int s:new int[]{Skills.ATTACK,Skills.STRENGTH,Skills.DEFENCE,Skills.MAGIC,Skills.HITPOINTS,Skills.PRAYER})f.level(s,99);
        List<Native950Packets.Packet> packets=new ArrayList<>();
        f.channel.pipeline().addLast("lunar-status-evidence",new ChannelOutboundHandlerAdapter(){public void write(ChannelHandlerContext ctx,Object msg,ChannelPromise promise)throws Exception{if(msg instanceof Native950Packets.Packet)packets.add((Native950Packets.Packet)msg);super.write(ctx,msg,promise);}});
        Native950MeleeCombat c=new Native950MeleeCombat(Thread.currentThread(),ROLLS);
        NPC n=NPC.createNative950(12353,new WorldTile(3258,3235,0),1);World.addNative950Npc(n);World.updateEntityRegion(n);
        Native950NpcCombatProfile profile=new Native950NpcCombatProfile(12353,1,126,50000,1,1,0,10,3,3,-1,-1,-1,0,0,"Lunar priority target",false,false,false,3,0,0,1,-1,new int[]{90,90,90,90},0,1,false);
        try{
            p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetWalkSteps();World.updateEntityRegion(p);
            c.attach(p);c.register(n,profile,true);Native950Abilities.attach(p);Native950Abilities.bootstrap(p);p.getInterfaceManager().registerNativeOpen(1430,1477,71);
            Native950AbilityUnlocks.grant(p,"devotion");
            for(int mode=0;mode<2;mode++){
                c.stop(p);if(mode==1)c.attachEncounter(n,profile,new Native950BossEncounter(){},null);ready(p,n);check(c.attack(p,n)==null,"incoming fixture admitted "+mode);
                cast(f,"Resonance");check(Native950DefensiveAbilities.resonance(p),"encrypted Resonance is active "+mode);
                packets.clear();Native950LunarCombat.armShield(p);Native950LunarCombat.armVengeance(p);int hp=p.getHitpoints(),prayer=p.getPrayer().getPrayerpoints();
                check(Native950BuffBar.shown(p,Native950BuffBar.DISRUPTION_SHIELD)==0&&Native950BuffBar.shown(p,Native950BuffBar.VENGEANCE)==0
                        &&Native950BuffBar.shown(p,Native950BuffBar.VENGEANCE_COOLDOWN)==50,"paired native armed icons and exact50tick Vengeance countdown "+mode);
                check(packet(packets,Native950Packets.runClientScript(10624,14865,1))&&packet(packets,Native950Packets.runClientScript(10624,39026,1))
                        &&packet(packets,Native950Packets.runClientScript(4252,39029,50)),"authored native Lunar icon and timer packets "+mode);
                check(packet(packets,Native950Packets.runClientScript(6570,14865,0,100,1,1)),"Disruption casts start its authored spell cooldown independently of untimed buff "+mode);
                check(hit(c,n,p,mode,2,1000)==0&&p.getHitpoints()==hp,"Disruption blocks the first typed hit "+mode);
                check(!Native950LunarCombat.shieldActive(p)&&Native950DefensiveAbilities.resonance(p)&&Native950LunarCombat.vengeanceActive(p),"Disruption consumes before Resonance and Vengeance "+mode);
                check(Native950BuffBar.shown(p,Native950BuffBar.DISRUPTION_SHIELD)<0&&Native950BuffBar.shown(p,Native950BuffBar.VENGEANCE)==0,"only consumed Disruption icon clears "+mode);
                check(p.getPrayer().getPrayerpoints()==prayer,"blocked hit has no spirit-shield Prayer debit "+mode);
                hit(c,n,p,mode,2,1000);check(p.getHitpoints()>hp&&!Native950DefensiveAbilities.resonance(p),"next real hit consumes and heals with retained Resonance "+mode);
                check(Native950LunarCombat.vengeanceActive(p)&&p.getPrayer().getPrayerpoints()==prayer,"Resonance preserves Vengeance and has no spirit debit "+mode);
                int targetHp=n.getHitpoints();int actual=hit(c,n,p,mode,2,1000);
                check(actual>0&&!Native950LunarCombat.vengeanceActive(p)&&n.getHitpoints()<targetHp,"later damage triggers Vengeance against real source "+mode);
                check(Native950BuffBar.shown(p,Native950BuffBar.VENGEANCE)<0&&Native950BuffBar.shown(p,Native950BuffBar.VENGEANCE_COOLDOWN)>0,"consumed Vengeance clears armed icon but retains independent cooldown "+mode);
                check(targetHp-n.getHitpoints()>=(int)Math.floor(actual*.75)&&targetHp-n.getHitpoints()<=(int)Math.ceil(actual*.75),"Vengeance reflects75percent actual damage "+mode);
                ready(p,n);Native950LunarCombat.armVengeance(p);targetHp=n.getHitpoints();
                check(hit(c,n,p,mode,-1,1000)>0&&Native950LunarCombat.vengeanceActive(p)&&n.getHitpoints()==targetHp,"soft typeless damage cannot trigger Vengeance "+mode);
                // setPrayerDelay(0) stores NOW, and the production guard deliberately uses
                // >=NOW. Clear the fixture's injury instead of depending on a millisecond elapsing.
                ready(p,n);p.getPrayer().setPrayerBook(false);p.getTemporaryAttributtes().remove("PrayerBlocked");p.getPrayer().switchPrayer(11,false);check(p.getPrayer().usingPrayer(0,11),"Protect from Magic active "+mode+" refusal="+Native950CombatPrayer.encounterRefusal(p)+" points="+p.getPrayer().getPrayerpoints()+" active="+p.isActive()+" failed="+f.transport.terminalFailure());
                cast(f,"Devotion");check(Native950DefensiveAbilities.effectRemaining(p,14)>0,"Devotion armed "+mode);Native950LunarCombat.armShield(p);prayer=p.getPrayer().getPrayerpoints();
                check(hit(c,n,p,mode,2,1000)==0&&!Native950LunarCombat.shieldActive(p),"Disruption takes priority over Devotion's1LP reduction "+mode);
                check(p.getPrayer().getPrayerpoints()==prayer,"Devotion/Disruption first hit has no spirit debit "+mode);
                ready(p,n);Native950LunarCombat.armShield(p);check(hit(c,n,p,mode,2,0)==0&&Native950LunarCombat.shieldActive(p),"zero damage cannot consume Disruption "+mode);
            }
            ready(p,n);Native950LunarCombat.armShield(p);Native950LunarCombat.armVengeance(p);int prayer=p.getPrayer().getPrayerpoints();
            Native950BossAttack hard=Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("hard Lunar bypass").hardness(Native950BossAttack.Hardness.HARD).range(1000,1000).accuracy(Native950BossAttack.Accuracy.ALWAYS).build();
            check(c.fight(n).hit(p,hard).lifePoints()==1000&&Native950LunarCombat.shieldActive(p)&&Native950LunarCombat.vengeanceActive(p),"hard typeless bypasses both Lunar effects");
            check(p.getPrayer().getPrayerpoints()==prayer,"hard typeless cannot charge spirit shield");
            ready(p,n);Native950LunarCombat.armVengeance(p);int targetHp=n.getHitpoints();c.fight(n).setDefences(Native950BossDefences.builder().deflectImmune(true).build());
            check(hit(c,n,p,1,2,1000)>0&&n.getHitpoints()==targetHp,"reflection-immune boss takes no Vengeance damage");
            Native950LunarCombat.armVengeance(p);packets.clear();Native950LunarCombat.refresh(p);check(packets.isEmpty(),"unchanged armed state and absolute cooldown send no redundant packets");
            p.getTemporaryAttributtes().put(Native950LunarCombat.VENGEANCE_READY,com.rs.utils.Utils.currentTimeMillis()+9000L);
            Native950BuffBar.bootstrap(p);packets.clear();Native950LunarCombat.refresh(p);
            check(packet(packets,Native950Packets.runClientScript(4252,39029,15)),"remount restores fifteen remaining ticks, not original fifty");
            p.getTemporaryAttributtes().put(Native950LunarCombat.VENGEANCE_READY,0L);packets.clear();Native950LunarCombat.refresh(p);
            check(packet(packets,Native950Packets.runClientScript(10624,39029,0))&&Native950BuffBar.shown(p,39026)==0,"cooldown expiry removes only cooldown and preserves unspent Vengeance");
            f.drain();check(f.transport.terminalFailure()==null,"encrypted native output remains valid");
        }finally{c.detach(p);c.clear();Native950Abilities.close(p);World.removeNative950Npc(n);}
    }}
    private static void ready(Player p,NPC n){
        Native950Abilities.reset(p);p.getTemporaryAttributtes().remove(Native950LunarCombat.SHIELD);p.getTemporaryAttributtes().remove(Native950LunarCombat.VENGEANCE);
        p.getTemporaryAttributtes().remove(Native950LunarCombat.SHIELD_READY);p.getTemporaryAttributtes().remove(Native950LunarCombat.VENGEANCE_READY);
        Native950LunarCombat.refresh(p);
        p.getPrayer().closeAllPrayers();p.getPrayer().setPrayerpoints(990);p.setHitpoints(400);n.setHitpoints(50000);Native950Abilities.setAdrenaline(p,1000);
        p.getEquipment().getItems().set(3,new Item(1215));p.getEquipment().getItems().set(5,new Item(13738));
    }
    private static void cast(Native950ProductionUiAcceptance.Fixture f,String name){Native950ActionBar.command(f.player,new String[]{"1",name});f.nativeButton(1430,66,-1,-1);f.drain();}
    private static boolean packet(List<Native950Packets.Packet> packets,Native950Packets.Packet expected){for(Native950Packets.Packet p:packets)if(p.type()==expected.type()&&Arrays.equals(p.payload(),expected.payload()))return true;return false;}
    private static int hit(Native950MeleeCombat c,NPC n,Player p,int mode,int style,int lp){
        if(mode==0)return c.scriptedNpcHit(n,p,lp/10,style,true,style<0?Hit.HitLook.REGULAR_DAMAGE:Native950MeleeCombat.attackLook(style),true);
        Native950BossAttack.Type type=style<0?Native950BossAttack.Type.TYPELESS:Native950BossAttack.Type.values()[style];
        Native950BossAttack.Builder b=Native950BossAttack.of(type).name("Lunar precedence").range(lp,lp).accuracy(Native950BossAttack.Accuracy.ALWAYS).deflectable(false);
        if(style<0)b.hardness(Native950BossAttack.Hardness.SOFT);int before=p.getHitpoints();c.fight(n).hit(p,b.build());return before-p.getHitpoints();
    }
}
