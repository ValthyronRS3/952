package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.channel.*;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.Arrays;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Encrypted activation, shared cooldowns, six actual healing pulses and multiplayer capacity. */
public final class Native950IceAsylumAcceptance {
    private static int checks;
    private static final List<Native950Packets.Packet> packets=new ArrayList<>();
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;System.out.println("ok "+checks+" "+why);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);
        System.out.println("PASS Native950IceAsylumAcceptance "+checks+" checks");
        System.out.println("LIMIT: crystal graphic/sound identity is unproven; active timer is not replayed on HUD remount.");System.exit(0);
    }
    private static void run(){try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
        f.channel.pipeline().addLast("ice-packet-proof",new ChannelOutboundHandlerAdapter(){public void write(ChannelHandlerContext c,Object value,ChannelPromise promise)throws Exception{if(value instanceof Native950Packets.Packet)packets.add((Native950Packets.Packet)value);super.write(c,value,promise);}});
        Player p=f.player;f.level(Skills.HITPOINTS,99);f.level(Skills.DEFENCE,99);p.setHitpoints(500);
        Native950Abilities.attach(p);Native950Abilities.bootstrap(p);p.getInterfaceManager().registerNativeOpen(1430,1477,71);
        check(Native950BuffBar.mounted(p),"Ice fixture mounts the actual native buff owner");
        try{admission(f);pulses(f);recipients(f);capacity(f);cooldowns(f);lifecycle(f);check(f.transport.terminalFailure()==null,"all Ice packets preserve native transport");}
        finally{Native950Abilities.close(p);}
    }}
    private static void admission(Native950ProductionUiAcceptance.Fixture f){
        Player p=f.player;Native950Abilities.reset(p);Native950Abilities.setAdrenaline(p,1000);click(f,"Ice Asylum");
        refused(p,1000,"locked Ice requires saved Codex Ultimatus entitlement");
        f.give(31379,1);f.input.beginTick();f.drain();f.input.beginTick();f.button(31379,1);f.drain();
        check(f.amount(31379)==0&&Native950AbilityUnlocks.has(p,"ice_asylum")&&Native950AbilityUnlocks.has(p,"shadow_tendrils")&&Native950AbilityUnlocks.has(p,"smoke_tendrils"),"actual Codex Ultimatus consumes once and unlocks all three abilities");
        check(sent(Native950Packets.varbitSmall(22464,1)),"codex publishes exact shared client unlock22464");
        f.give(31379,1);f.input.beginTick();f.drain();f.input.beginTick();f.button(31379,1);f.drain();check(f.amount(31379)==1,"duplicate codex remains in inventory");
        f.level(Skills.HITPOINTS,90);click(f,"Ice Asylum");refused(p,1000,"level90 Constitution refuses Ice");f.level(Skills.HITPOINTS,99);
        Native950Abilities.setAdrenaline(p,999);click(f,"Ice Asylum");refused(p,999,"Ice requires full ultimate adrenaline before refunds");
        Native950Abilities.setAdrenaline(p,1000);Native950Abilities.startGlobal(p);click(f,"Ice Asylum");refused(p,1000,"global cooldown refuses Ice without spending");ticks(f,3);
        Native950ActionBar.selectMode(p,Native950ActionBar.MODE_CLASSIC);click(f,"Ice Asylum");refused(p,1000,"Classic mode refuses Ice");Native950ActionBar.selectMode(p,Native950ActionBar.MODE_FULL_MANUAL);
        p.getEquipment().getItems().set(Equipment.SLOT_RING,new Item(19669));start(f,100);
        check(Native950Abilities.adrenaline(p)==100,"Ice uses shared Ring of Vigour ultimate refund");p.getEquipment().getItems().set(Equipment.SLOT_RING,null);
        check(p.getNextAnimation()!=null&&p.getNextAnimation().getIds()[0]==RS3ClientScriptMap.getMap(8807).getIntValue(14932),"barehand Ice emits its authored body animation");
        check(Native950BuffBar.shown(p,28179)==36,"accepted Ice emits the verified initial36tick buff timer");
    }
    private static void pulses(Native950ProductionUiAcceptance.Fixture f){
        Player p=f.player;start(f,100);int max=p.getMaxHitpoints();long total=3L*max;
        check(Native950Abilities.adrenaline(p)==0&&remaining(p)==500&&Native950IceAsylum.capacity(p)==total,"Ice pays100percent and snapshots300percent healing capacity");
        ticks(f,5);check(p.getHitpoints()==100,"Ice has no heal during first five ticks");p.resetMasks();ticks(f,1);
        check(p.getHitpoints()==100+(int)Math.floor(max*.07)&&p.getNextHits().stream().anyMatch(h->h.getLook()==com.rs.game.Hit.HitLook.HEALED_DAMAGE),"sixth tick heals7percent and emits actual green splat");
        ticks(f,30);check(p.getHitpoints()==100+(int)Math.floor(max*.42+1e-9)&&!Native950IceAsylum.active(p),"six pulses total42percent with fractional carry and expire at36ticks");
        int before=p.getHitpoints();ticks(f,6);check(p.getHitpoints()==before&&Native950BuffBar.shown(p,28179)<0,"no seventh pulse or stale status after expiry");
        start(f,max);ticks(f,6);check(Native950IceAsylum.capacity(p)==total&&Native950IceAsylum.active(p),"full HP consumes no capacity and preserves remaining pulses");p.setHitpoints(100);ticks(f,6);check(p.getHitpoints()>100,"later injury receives the next pulse");
        start(f,100);p.getEquipment().setEquipmentHpIncrease(210);ticks(f,6);
        check(p.getHitpoints()==184&&Native950IceAsylum.capacity(p)==total-84,"pulse uses current recipient maxHP while shared capacity retains cast-time maximum");p.getEquipment().setEquipmentHpIncrease(0);
    }
    private static void recipients(Native950ProductionUiAcceptance.Fixture f){
        Player p=f.player;List<Player> others=new ArrayList<>();WorldTile centre=new WorldTile(p);
        try{
            for(int d=0;d<=8;d++)others.add(recipient(2+d,new WorldTile(centre.getX()+d,centre.getY()+d,centre.getPlane())));
            Player plane=recipient(12,new WorldTile(centre.getX(),centre.getY(),1));others.add(plane);
            Player iron=recipient(13,centre);iron.ironman=true;others.add(iron);
            start(f,p.getMaxHitpoints());ticks(f,6);
            for(int d=0;d<=8;d++){Player q=others.get(d);int heal=d>7?0:(int)Math.floor(q.getMaxHitpoints()*(8-Math.max(1,d))*.01);check(q.getHitpoints()==1+heal,"diagonal square ring"+d+" receives exactly"+heal+"HP");}
            check(plane.getHitpoints()==1&&iron.getHitpoints()==1,"different plane and another player's Ironman are excluded");
            p.ironman=true;start(f,1);ticks(f,6);check(p.getHitpoints()==70,"Ironman caster receives own crystal healing");p.ironman=false;
            // No LOS test is performed by the owner: range is the exact square ring through barriers.
            start(f,1);p.setLocation(new WorldTile(centre.getX()+20,centre.getY(),centre.getPlane()));World.updateEntityRegion(p);Player q=others.get(0);q.setHitpoints(1);ticks(f,6);
            check(p.getHitpoints()==1&&q.getHitpoints()==70,"walking away does not drag the anchored crystal and nearby recipients still heal");
            p.setLocation(centre);World.updateEntityRegion(p);
        }finally{p.ironman=false;p.setLocation(centre);World.updateEntityRegion(p);for(Player q:others)remove(q);}
    }
    private static void capacity(Native950ProductionUiAcceptance.Fixture f){
        Player p=f.player;List<Player> others=new ArrayList<>();try{
            for(int i=0;i<9;i++)others.add(recipient(2+i,new WorldTile(p)));
            start(f,1);int max=p.getMaxHitpoints();ticks(f,30);int healed=p.getHitpoints()-1;for(Player q:others)healed+=q.getHitpoints()-1;
            check(healed==3*max&&!Native950IceAsylum.active(p),"ten recipients share exactly300percent total actual healing and exhaust crystal early");
            ticks(f,6);int after=p.getHitpoints()-1;for(Player q:others)after+=q.getHitpoints()-1;check(after==healed,"exhausted area grants no sixth-pulse healing");
        }finally{for(Player q:others)remove(q);}
    }
    private static void cooldowns(Native950ProductionUiAcceptance.Fixture f){
        Player p=f.player;Item body=Native950InventionPerksAcceptance.augmented(Native950InventionPerksAcceptance.armourBase(),0,new int[]{Native950InventionPerks.BRIEF_RESPITE,4});
        int slot=Native950EquipmentTypes.resolve(body.getId()).slot;p.getEquipment().getItems().set(slot,body);p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(1173));
        Native950ChargePack.close(p);Native950FeatureState.put(p,8,new Native950ChargePack.Balance(true,Native950ChargePack.START).encode());
        check(Native950InventionPerks.rank(p,Native950InventionPerks.BRIEF_RESPITE)==4,"actual charged armour supplies Brief Respite4");
        start(f,100);check(remaining(p)==500&&Native950DefensiveAbilities.remaining(p,Native950AbilityBook.byName("Rejuvenate"))==500&&Native950EnhancedExcalibur.remaining(p)==500,"Ice ignores Brief Respite and starts full500tick cooldown for all three owners");
        Native950Abilities.reset(p);p.setHitpoints(100);Native950Abilities.setAdrenaline(p,1000);click(f,"Rejuvenate");
        check(remaining(p)==400&&Native950DefensiveAbilities.remaining(p,Native950AbilityBook.byName("Rejuvenate"))==400&&Native950EnhancedExcalibur.remaining(p)==500,"actual Rejuvenate shares reduced400tick ability cooldown while Excalibur remains500");
        Native950Abilities.setAdrenaline(p,1000);ticks(f,3);click(f,"Ice Asylum");check(!Native950IceAsylum.active(p)&&Native950Abilities.adrenaline(p)==1000,"Rejuvenate's shared cooldown refuses Ice without spending");
        Native950Abilities.reset(p);Native950DefensiveAbilities.excaliburCooldown(p);Native950EnhancedExcalibur.sharedCooldown(p);
        check(remaining(p)==400&&Native950EnhancedExcalibur.remaining(p)==500,"Excalibur's shared cooldown callback applies Brief Respite only to abilities");
        p.getEquipment().getItems().set(slot,null);p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,null);
    }
    private static void lifecycle(Native950ProductionUiAcceptance.Fixture f){
        Player p=f.player;start(f,100);Native950UtilityAbilities.reset(p,false);ticks(f,6);check(p.getHitpoints()==100&&remaining(p)==494&&!Native950IceAsylum.active(p),"resurrection-style reset removes area while retaining its cooldown");
        start(f,100);p.setHitpoints(0);Native950IceAsylum.tick(p);p.setHitpoints(100);ticks(f,6);check(p.getHitpoints()==100&&!Native950IceAsylum.active(p),"death retires the area before later revival");
        start(f,100);Native950UtilityAbilities.close(p);ticks(f,6);check(p.getHitpoints()==100&&!Native950IceAsylum.active(p),"utility session close cancels all later pulses");Native950UtilityAbilities.attach(p);
    }
    private static boolean sent(Native950Packets.Packet expected){return packets.stream().anyMatch(p->p.type()==expected.type()&&Arrays.equals(p.payload(),expected.payload()));}
    private static Player recipient(int index,WorldTile tile){Player p=Player.createNative950("ice-recipient-"+index,tile,new EmbeddedChannel());p.setActive(true);p.getSkills().setXpWithoutRefresh(Skills.HITPOINTS,Skills.getXPForLevel(Skills.HITPOINTS,99));p.getSkills().setLevelWithoutRefresh(Skills.HITPOINTS,99);p.setHitpoints(1);World.addNative950Player(p,index);World.updateEntityRegion(p);return p;}
    private static void remove(Player p){World.removeNative950Player(p);((EmbeddedChannel)p.getRealChannel()).finishAndReleaseAll();}
    private static int remaining(Player p){return Native950Abilities.remaining(p,Native950AbilityBook.byName("Ice Asylum"));}
    private static void refused(Player p,int energy,String why){check(!Native950IceAsylum.active(p)&&remaining(p)==0&&Native950Abilities.adrenaline(p)==energy,why);}
    private static void start(Native950ProductionUiAcceptance.Fixture f,int hp){Native950Abilities.reset(f.player);f.player.setHitpoints(hp);Native950Abilities.setAdrenaline(f.player,1000);click(f,"Ice Asylum");check(Native950IceAsylum.active(f.player),"real Ice activation starts anchored area");}
    private static void click(Native950ProductionUiAcceptance.Fixture f,String name){Native950ActionBar.command(f.player,new String[]{"1",name});f.nativeButton(1430,66,-1,-1);f.drain();}
    private static void ticks(Native950ProductionUiAcceptance.Fixture f,int count){for(int i=0;i<count;i++){World.currentTime++;Native950Abilities.tick(f.player);f.drain();}}
}
