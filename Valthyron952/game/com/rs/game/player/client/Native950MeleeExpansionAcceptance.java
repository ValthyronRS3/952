package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950AbilityBook.Ability;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.buffer.ByteBuf;
import io.netty.util.ReferenceCountUtil;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Cache-backed ability admission, real combat phases and emitted native variable packets.
 * Disposable actors only; no account/save is loaded. This does not claim client-render validation. */
public final class Native950MeleeExpansionAcceptance {
    private static int checks,ticks,packets;
    private static void require(boolean ok,String message){checks++;if(!ok)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception{
        if(args.length!=1)throw new IllegalArgumentException("Pass paired cache-950 directory");
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));Native950Abilities.verify();Native950AbilityUnlockBindings.verify();
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{unlockAndCharges();recasts();chaosBleed();greaterFury();meteorAndPulverise();bargeStatuses();passageGloves();agonyGloves();passageAreaTargets();channelBoundaries();movingChannel();bladedAdmission();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS melee expansion: "+checks+" checks, "+ticks+" actual combat ticks, "+packets+" native packets; cache pins, codex UI, charge admission, all three recasts, stacked DoTs, Chaos bleed multiplier, Greater Fury next-hit critical, Meteor50 payments, Pulverise reduction/expiry. No live rendering claim.");
    }
    private static void unlockAndCharges(){try(Fixture f=new Fixture()){
        Player p=f.p;Native950Abilities.setAdrenaline(p,1000);
        f.select(15);require(!Native950OffensiveAbilities.pending(p),"locked Chaos Roar never queues");
        require(Native950Abilities.adrenaline(p)==1000,"locked cast spends nothing");
        Native950AbilityUnlocks.grant(p,"chaos_roar");Native950AbilityUnlocks.grant(p,"greater_fury");
        f.out.clear();Native950AbilityUnlockBindings.refresh(p);f.drain();
        require(Integer.valueOf(1).equals(f.bit(51565)),"learned Chaos reaches verified native unlock bit");
        require(Integer.valueOf(1).equals(f.bit(41437)),"learned Greater Fury reaches native morph bit");
        f.out.clear();Native950AbilityUnlockBindings.refresh(p);f.drain();require(f.out.isEmpty(),"unchanged unlock refresh is silent");
        Ability backhand=Native950AbilityBook.byRow(1,3);require(Native950AbilityCharges.available(p,backhand)==2,"level99 Backhand has two independent charges");
        f.cast(3);require(Native950AbilityCharges.available(p,backhand)==1&&Native950OffensiveAbilities.remaining(p,backhand)==0,"first Backhand leaves second usable");
        f.cast(3);require(Native950AbilityCharges.available(p,backhand)==0&&Native950OffensiveAbilities.remaining(p,backhand)>0,"second Backhand recharges independently");
        int adrenaline=Native950Abilities.adrenaline(p);f.select(3);require(Native950OffensiveAbilities.pending(p)&&Native950Abilities.adrenaline(p)==adrenaline,"third Backhand waits for its internal cooldown without spending");
    }}
    private static void recasts(){try(Fixture f=new Fixture()){
        Player p=f.p;p.setHitpoints(300);Native950Abilities.setAdrenaline(p,1000);Ability dismember=Native950AbilityBook.byRow(1,8);
        f.cast(8);require(Native950MeleeAbilityExpansion.resolve(p,dismember).struct==52788,"Dismember advances to Slaughter");
        require(Integer.valueOf(1).equals(f.varp(12643)),"Slaughter icon morph flag emitted");
        require(Native950OffensiveAbilities.remaining(p,dismember)==0,"recast is immediately eligible outside global cooldown");
        f.cast(8);require(Native950MeleeAbilityExpansion.resolve(p,dismember).struct==52789,"Slaughter advances to Massacre");
        require(Integer.valueOf(0).equals(f.varp(12643))&&Integer.valueOf(1).equals(f.varp(12646)),"only Massacre morph flag is active");
        f.cast(8);require(Native950MeleeAbilityExpansion.resolve(p,dismember).struct==44244,"Massacre returns to Dismember");
        require(Native950OffensiveAbilities.remaining(p,dismember)>0,"first-cast cooldown remains after final recast");
        require(Integer.valueOf(0).equals(f.varp(12646)),"final recast clears its morph flag");
        f.combat.stop(p);int health=f.n.getHitpoints();int playerHealth=p.getHitpoints();f.steps(8);
        require(f.n.getHitpoints()<health,"multiple remaining DoTs continue without an active autoattack");
        require(p.getHitpoints()>playerHealth,"remaining bleed damage heals the caster");
    }}
    private static void chaosBleed(){try(Fixture f=new Fixture()){
        Player p=f.p;Native950AbilityUnlocks.grant(p,"chaos_roar");Native950Abilities.setAdrenaline(p,1000);
        f.cast(15);Native950AbilityLoadout load=f.combat.abilityLoadout(p,f.n);
        int first=f.cast(8);int expected=Native950OffensiveAbilities.bleedHit(load.base*1.75,1,Native950AbilityBook.byRow(1,8),1);
        require(first==expected,"Chaos multiplies primary Dismember without prayer/critical: "+first+" vs "+expected);
        int before=f.n.getHitpoints();f.steps(2);require(before-f.n.getHitpoints()==expected,"Chaos snapshot also multiplies the next Dismember tick");
        require(Native950MeleeAbilityExpansion.multiplier(p,Native950AbilityBook.byRow(1,16),f.n)==1,"Chaos was consumed exactly once");
    }}
    private static void greaterFury(){try(Fixture f=new Fixture()){
        Player p=f.p;Native950AbilityUnlocks.grant(p,"greater_fury");Native950Abilities.setAdrenaline(p,1000);
        require(Native950MeleeAbilityExpansion.resolve(p,Native950AbilityBook.byRow(1,10)).struct==40941,"learned Fury resolves cache variant");
        f.cast(10);require(Native950BuffBar.shown(p,Native950BuffBar.GREATER_FURY)==25,"Greater Fury emits verified25tick status");Native950AbilityLoadout load=f.combat.abilityLoadout(p,f.n);
        int damage=f.cast(16);int expected=Native950OffensiveAbilities.hit(load.base,load.chance,1,1,1.1,load.critLevel,135,165,1,load.prayer,1);
        require(damage==expected,"Greater Fury makes next Rend critical: "+damage+" vs "+expected);
        require(Native950MeleeAbilityExpansion.criticalBonus(p,Native950AbilityBook.byRow(1,9))==0,"Greater Fury is consumed by one hit");
        require(Native950BuffBar.shown(p,Native950BuffBar.GREATER_FURY)<0,"Greater Fury status clears on consumption");
    }}
    private static void meteorAndPulverise(){try(Fixture f=new Fixture()){
        Player p=f.p;Native950Abilities.setAdrenaline(p,1000);f.cast(6);require(Native950BuffBar.shown(p,Native950BuffBar.METEOR_STRIKE)==50,"Meteor publishes current50tick native status");f.combat.stop(p);
        for(int i=0;i<50;i++){Native950Abilities.setAdrenaline(p,0);f.step();require(Native950Abilities.adrenaline(p)==45,"Meteor passive payment "+(i+1));}
        Native950Abilities.setAdrenaline(p,0);f.step();require(Native950Abilities.adrenaline(p)==0,"Meteor does not pay a51st tick");require(Native950BuffBar.shown(p,Native950BuffBar.METEOR_STRIKE)<0,"Expired Meteor status clears");
        require(f.combat.attack(p,f.n)==null,"reengaged test creature");Native950Abilities.setAdrenaline(p,1000);f.cast(14);
        require(Native950MeleeAbilityExpansion.incoming(p,f.n,100)==75,"Pulverise reduces target damage by25percent");
        f.combat.stop(p);f.steps(50);require(Native950MeleeAbilityExpansion.incoming(p,f.n,100)==100,"Pulverise expires after50ticks");
    }}
    private static void bargeStatuses(){try(Fixture f=new Fixture()){
        Player p=f.p;Native950AbilityUnlocks.grant(p,"greater_barge");f.combat.stop(p);f.steps(7);
        require(Native950BuffBar.shown(p,Native950BuffBar.GREATER_BARGE_READY)<0,"Greater Barge readiness waits eight off-target ticks");f.step();
        require(Native950BuffBar.shown(p,Native950BuffBar.GREATER_BARGE_READY)==0,"Greater Barge publishes untimed readiness after eight ticks");
        require(f.combat.attack(p,f.n)==null,"Barge status encounter");Native950Abilities.setAdrenaline(p,1000);f.cast(1);
        require(Native950BuffBar.shown(p,Native950BuffBar.GREATER_BARGE_READY)<0&&Native950BuffBar.shown(p,Native950BuffBar.ENDLESS_ASSAULT)==10,"Accepted Barge replaces readiness with ten-tick Endless Assault");
        require(Native950MeleeAbilityExpansion.consumeBargeChannel(p,Native950AbilityBook.byRow(1,11)),"Next melee channel consumes Endless Assault");
        require(Native950BuffBar.shown(p,Native950BuffBar.ENDLESS_ASSAULT)<0,"Endless Assault native status clears immediately on consumption");
    }}
    private static void passageGloves(){try(Fixture f=new Fixture()){
        Player p=f.p;Native950Abilities.setAdrenaline(p,1000);p.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_HANDS,new Item(40320));
        f.cast(16);require(Native950MeleeAbilityModifiers.bleedMultiplier(f.n)==1.20,"successful Rend applies Corrupted Wounds");
        NPC other=NPC.createNative950Diagnostic(12353,new WorldTile(f.n));
        require(Native950MeleeAbilityModifiers.takeNextAttackMultiplier(p,other,Native950CombatStyles.MELEE)==1,"Rend passive is target-specific");
        require(Native950MeleeAbilityModifiers.takeNextAttackMultiplier(p,f.n,Native950CombatStyles.MAGIC)==1,"non-melee cannot consume Rend passive");
        p.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_HANDS,null);
        require(Native950MeleeAbilityModifiers.takeNextAttackMultiplier(p,f.n,Native950CombatStyles.MELEE)==1.10,"glove removal preserves armed Enduring Ruin");
        require(Native950MeleeAbilityModifiers.takeNextAttackMultiplier(p,f.n,Native950CombatStyles.MELEE)==1,"next-attack buff consumed once");
        int hit=f.cast(8);Native950AbilityLoadout load=f.combat.abilityLoadout(p,f.n);
        int expected=(int)(Native950OffensiveAbilities.bleedHit(load.base,1,Native950AbilityBook.byRow(1,8),1)*1.20);
        require(Math.abs(hit-expected)<=1,"Corrupted Wounds boosts actual initial bleed: "+hit+" vs "+expected);
        f.combat.stop(p);f.steps(17);require(Native950MeleeAbilityModifiers.bleedMultiplier(f.n)==1,"target bleed debuff expires without snapshotting the duration into each DoT");
    }}
    private static void agonyGloves(){try(Fixture f=new Fixture()){
        Player p=f.p;f.combat.stop(p);Native950AbilityUnlocks.grant(p,"enchantment_of_agony");
        p.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_HANDS,new Item(52028));
        Native950MeleeAbilityModifiers.tick(p);f.steps(14);
        Ability rend=Native950AbilityBook.byRow(1,16);
        Native950MeleeAbilityModifiers.onHit(p,f.n,rend,1);
        require(Native950MeleeAbilityModifiers.takeNextAttackMultiplier(p,f.n,Native950CombatStyles.MELEE)==1.10,"Agony requires fifteen full equipped ticks");
        require(Native950MeleeAbilityModifiers.bleedMultiplier(f.n)==1.20,"pre-warm Agony retains ordinary bleed bonus");
        f.step();Native950MeleeAbilityModifiers.onHit(p,f.n,rend,1);
        require(Native950MeleeAbilityModifiers.takeNextAttackMultiplier(p,f.n,Native950CombatStyles.MELEE)==1.16,"Agony boosts the next melee attack to sixteen percent after nine seconds outside combat");
        require(Native950MeleeAbilityModifiers.bleedMultiplier(f.n)==1.25,"warm Agony raises actual target bleed modifier to twenty-five percent");
        p.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_HANDS,new Item(52030));f.step();
        Native950MeleeAbilityModifiers.onHit(p,f.n,rend,1);
        require(Native950MeleeAbilityModifiers.takeNextAttackMultiplier(p,f.n,Native950CombatStyles.MELEE)==1.16,"enhanced glove degradation preserves continuous wear");
        p.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_HANDS,null);f.step();
        p.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_HANDS,new Item(52028));f.step();
        Native950MeleeAbilityModifiers.onHit(p,f.n,rend,1);
        require(Native950MeleeAbilityModifiers.takeNextAttackMultiplier(p,f.n,Native950CombatStyles.MELEE)==1.10,"removing the gloves resets the Agony wear timer");
        p.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_HANDS,new Item(40320));f.steps(16);
        Native950MeleeAbilityModifiers.onHit(p,f.n,rend,1);
        require(Native950MeleeAbilityModifiers.bleedMultiplier(f.n)==1.20,"ordinary gloves never gain the enhanced enchantment");
    }}
    private static void passageAreaTargets(){for(int row:new int[]{6,12})for(boolean agony:new boolean[]{false,true})try(Fixture f=new Fixture()){
        Player p=f.p;f.combat.stop(p);
        p.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_HANDS,new Item(agony?52028:40320));
        if(agony){Native950AbilityUnlocks.grant(p,"enchantment_of_agony");Native950MeleeAbilityModifiers.tick(p);f.steps(15);}
        Native950Abilities.setAdrenaline(p,1000);f.select(13);
        require(Native950OffensiveAbilities.berserk(p)>0,"AoE Passage regression has a common Berserk damage bonus");
        Native950Abilities.setAdrenaline(p,1000);require(f.combat.attack(p,f.n)==null,"reengaged Rend target for area regression");
        NPC other=NPC.createNative950(12353,new WorldTile(p.getX(),p.getY()+1,p.getPlane()),1);World.addNative950Npc(other);World.updateEntityRegion(other);
        try{
            f.combat.register(other);other.setHitpoints(50000);
            require(f.combat.supports(other)&&Native950MeleeReach.canReachAdjacent(p,other),"second real NPC admitted in melee ability area");
            f.cast(16);Native950AbilityLoadout primary=f.combat.abilityLoadout(p,f.n),secondary=f.combat.abilityLoadout(p,other);
            int before=other.getHitpoints(),actual=f.cast(row),otherDamage=before-other.getHitpoints();double bonus=agony?1.16:1.10;
            Ability area=Native950AbilityBook.byRow(1,row);
            int expected=areaHit(primary,area.minPercent,area.maxPercent,bonus);
            int expectedOther=row==6?areaHit(secondary,area.minPercent,area.maxPercent,1):0;
            if(row==12){expected+=areaHit(primary,area.min2,area.max2,bonus)+areaHit(primary,area.min3,area.max3,bonus);
                expectedOther+=areaHit(secondary,area.min2,area.max2,1)+areaHit(secondary,area.min3,area.max3,1);}
            require(actual==expected,"Rend-marked "+area.name+" primary keeps Passage/Agony bonus: "+actual+" vs "+expected);
            require(otherDamage==expectedOther,area.name+" secondary keeps Berserk but receives no other target's Passage bonus: "+otherDamage+" vs "+expectedOther);
            require(Native950MeleeAbilityModifiers.takeNextAttackMultiplier(p,f.n,Native950CombatStyles.MELEE)==1,"area cast consumes primary Passage once");
        }finally{World.removeNative950Npc(other);}
    }}
    private static int areaHit(Native950AbilityLoadout load,int min,int max,double passage){return Native950OffensiveAbilities.hit(load.base,load.chance,1,1,.10,load.critLevel,min,max,1,load.prayer*1.75*passage,1);}
    private static void channelBoundaries(){for(int variant=0;variant<3;variant++)try(Fixture f=new Fixture()){
        Player p=f.p;int row=variant==0?11:4,duration=variant==0?7:8;
        if(variant>0){p.getEquipment().getItems().set(3,new Item(1277));p.getEquipment().getItems().set(5,new Item(25716));}
        if(variant==2)Native950AbilityUnlocks.grant(p,"greater_flurry");
        require(Native950GameSettings.set(p,49438,1)&&!Native950CombatGameplaySettings.automaticBasic(p),"Exact channel fixture disables automatic basic attacks");
        p.getSkills().setXp(Skills.PRAYER,Skills.getXPForLevel(Skills.PRAYER,99));p.getSkills().set(Skills.PRAYER,99);p.getPrayer().unlockCodexPrayer(Native950PrayerCodex.ECLIPSED_SOUL);p.getPrayer().setPrayerBook(false);p.getPrayer().setPrayerpoints(990);p.setPrayerDelay(-1);p.getPrayer().switchPrayer(com.rs.game.player.Prayer.ECLIPSED_SOUL,false);
        require(Native950EclipsedSoul.active(p),"Channel fixture has Eclipsed Soul active");
        Native950MeleeAbilityExpansion.activated(p,Native950MeleeAbilityExpansion.GREATER_FURY,f.n);p.setHitpoints(300);Native950Abilities.setAdrenaline(p,1000);
        int before=f.n.getHitpoints();f.select(row);require(Native950OffensiveAbilities.pending(p),"Channel is queued before its cast tick");f.step();
        require(!Native950OffensiveAbilities.pending(p)&&Native950OffensiveAbilities.channelling(p),"Channel cast enters channelling");
        require(f.n.getHitpoints()==before&&p.getHitpoints()==300&&Native950EclipsedSoul.remaining(p)==0,"Cast tick has no damage, healing, or critical-heal proc");
        require(Native950ChannelBar.mounted(p)&&Native950ChannelBar.remaining(p)==duration,"Native channel countdown matches sourced duration");
        int count=0;
        for(int tick=1;tick<=duration;tick++){
            int hp=f.n.getHitpoints();f.step();boolean lands=variant>0||tick%2==1;
            require((f.n.getHitpoints()<hp)==lands,"Channel variant "+variant+" exact damage boundary tick "+tick);
            if(lands){count++;require(f.n.getNextHits().size()==1,"One channel hit at each boundary");if(tick==1){require(f.n.getNextHits().get(0).isCriticalHit(),"Greater Fury critical belongs to first channel hit");require(Native950EclipsedSoul.remaining(p)==10,"Critical healing starts on first landed channel tick");}}
            require(Native950OffensiveAbilities.channelling(p)==(tick<duration),"Channel retains ownership through its final hit");
        }
        require(count==(variant==0?4:8)&&Native950ChannelBar.remaining(p)==0,"All sourced channel hits complete and native countdown ends");
    }}
    private static void movingChannel(){try(Fixture f=new Fixture()){
        Player p=f.p;Native950Abilities.setAdrenaline(p,1000);f.cast(11);
        require(Native950OffensiveAbilities.channelling(p),"Assault starts a live channel");
        f.combat.walkAway(p);require(Native950OffensiveAbilities.channelling(p)&&f.combat.engagedTarget(p)==f.n,"walk input preserves melee channel and target ownership");
        int hp=f.n.getHitpoints();f.steps(2);require(f.n.getHitpoints()<hp,"melee channel continues while remaining in attack range");
        p.setLocation(p.getX()+8,p.getY(),p.getPlane());World.updateEntityRegion(p);f.step();
        require(!Native950OffensiveAbilities.channelling(p),"melee channel ends after movement out of weapon range");
    }}
    private static void bladedAdmission(){try(Fixture f=new Fixture()){
        Player p=f.p;Native950AbilityUnlocks.grant(p,"bladed_dive");
        // Level is rechecked after arming, not just by the initial action-bar admission.
        p.getSkills().set(Skills.ATTACK,64);require(Native950MeleeAbilityExpansion.refusal(p,Native950MeleeAbilityExpansion.BLADED).contains("65 Attack"),"Bladed Dive rechecks drained Attack before deferred movement/damage");
        p.getSkills().set(Skills.ATTACK,99);p.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_FEET,null);
        require(!Native950MeleeAbilityExpansion.canUseBladed(p),"two-handed weapon without laceration boots cannot retain an armed Bladed Dive");
    }}
    private static final class Fixture implements AutoCloseable{
        final int[] incoming={3,5,7,11},outgoing={53,55,57,61};
        final Native950Isaac server=new Native950Isaac(outgoing);
        final Native950GameTransport transport=new Native950GameTransport(new Native950Isaac(incoming),new Native950Isaac(outgoing),Thread.currentThread());
        final EmbeddedChannel channel=new EmbeddedChannel(transport);final List<Native950Packets.Packet> out=new ArrayList<>();
        final Player p;final NPC n;final Native950MeleeCombat combat;
        Fixture(){
            p=Player.createNative950("meleefixture",new WorldTile(3259,3235,0),channel);p.setActive(true);p.setRunning(false);
            World.addNative950Player(p,1);World.updateEntityRegion(p);Native950World.installVarpSink(p);
            p.loadMapRegions();p.setClientHasLoadedMapRegion();p.setNextWorldTile(null);p.resetMasks();
            for(int skill:new int[]{Skills.ATTACK,Skills.STRENGTH,Skills.DEFENCE,Skills.HITPOINTS,Skills.AGILITY}){p.getSkills().setXp(skill,Skills.getXPForLevel(skill,99));p.getSkills().set(skill,99);}
            p.setHitpoints(990);p.getEquipment().getItems().set(3,new Item(1307));p.getPrayer().closeAllPrayers();
            if(p.getCombatDefinitions().isAutoRetaliate())p.getCombatDefinitions().switchAutoRelatie();
            Native950Abilities.attach(p);Native950BuffBar.bootstrap(p);p.getInterfaceManager().registerNativeOpen(1430,1477,71);
            Native950NpcCombatProfile profile=Native950NpcCombatCatalog.fromRunningCache(12353);
            n=NPC.createNative950(12353,new WorldTile(3258,3235,0),profile.size);World.addNative950Npc(n);World.updateEntityRegion(n);n.setHitpoints(50000);
            require(Native950MeleeReach.canReachAdjacent(p,n),"cache collision admits fixture");
            combat=new Native950MeleeCombat(Thread.currentThread(),new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return false;}public int damage(int max){return 0;}public double unit(){return 1;}public double round(){return 1;}});
            combat.attach(p);combat.register(n);n.setHitpoints(50000);require(combat.attack(p,n)==null,"fixture admitted to combat");drain();out.clear();
        }
        void select(int row){Ability base=Native950AbilityBook.byRow(1,row);Native950ActionBar.command(p,new String[]{"1",base.name});out.clear();Native950OffensiveAbilities.activateFromBar(p,base,66);drain();}
        int cast(int row){select(row);require(Native950OffensiveAbilities.pending(p),"queued melee row "+row);
            for(int i=0;i<12;i++){int before=n.getHitpoints();step();if(!Native950OffensiveAbilities.pending(p)){if(Native950AbilityBook.byRow(1,row).channelled()){require(n.getHitpoints()==before,"Channel activation has no instant hit");step();}require(n.getHitpoints()<before,"row "+row+" actually dealt damage");return before-n.getHitpoints();}}
            throw new AssertionError("Melee row never executed: "+row);
        }
        void step(){p.resetMasks();n.resetMasks();Native950Abilities.tick(p);combat.beforeMovement();combat.afterMovement();ticks++;drain();}
        void steps(int count){for(int i=0;i<count;i++)step();}
        void drain(){channel.flush();channel.runPendingTasks();Object next;
            while((next=channel.readOutbound())!=null)try{require(next instanceof ByteBuf,"encrypted native output");ByteBuf b=(ByteBuf)next;
                while(b.isReadable()){int opcode=(b.readUnsignedByte()-server.getAsInt())&255;if(opcode>=128)opcode=((opcode-128)<<8)|((b.readUnsignedByte()-server.getAsInt())&255);
                    ServerPacket type=null;for(ServerPacket known:ServerPacket.values())if(known.opcode()==opcode){type=known;break;}
                    require(type!=null,"known native opcode");int size=type.size();if(size==-1)size=b.readUnsignedByte();else if(size==-2)size=b.readUnsignedShort();
                    require(size>=0&&size<=b.readableBytes(),"native packet boundary");byte[] body=new byte[size];b.readBytes(body);out.add(Native950Packets.packet(type,body));packets++;
                }
            }finally{ReferenceCountUtil.release(next);}channel.checkException();require(transport.terminalFailure()==null,"native transport healthy");}
        Integer bit(int id){Integer value=null;for(Native950Packets.Packet packet:out)if(packet.type()==ServerPacket.VARBIT_SMALL){byte[] b=packet.payload();if(((b[1]&255)|((b[2]&255)<<8))==id)value=((b[0]&255)-128)&255;}return value;}
        Integer varp(int id){Integer value=null;for(Native950Packets.Packet packet:out)if(packet.type()==ServerPacket.VARP_LARGE){byte[] b=packet.payload();if((((b[0]&255)-128)&255|((b[1]&255)<<8))==id)value=((b[2]&255)<<8)|(b[3]&255)|((b[4]&255)<<24)|((b[5]&255)<<16);}return value;}
        public void close(){combat.detach(p);combat.clear();Native950Abilities.close(p);World.removeNative950Npc(n);World.removeNative950Player(p);channel.finishAndReleaseAll();}
    }
}
