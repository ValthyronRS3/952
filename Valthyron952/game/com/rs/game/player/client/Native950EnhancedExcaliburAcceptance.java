package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.BodyDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Real950 encrypted inventory/worn Activate, shared healing cooldown and live channel retention. */
public final class Native950EnhancedExcaliburAcceptance {
    private static int checks,frames;
    private static void check(boolean value,String why){if(!value)throw new AssertionError(why);checks++;System.out.println("ok "+checks+" "+why);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{BodyDefinitions.init();try(Fixture f=new Fixture()){pulses(f);menus(f);refusals(f);shared(f);augmented(f);channel(f);}return null;}).get(240,TimeUnit.SECONDS);
        System.out.println("PASS Native950EnhancedExcaliburAcceptance "+checks+" checks, "+frames+" parsed950 frames");
        System.out.println("LIMIT: elite Seers entitlement, relog grace, additional ultimate owners and item AV require separate verified contracts.");System.exit(0);
    }
    private static void pulses(Fixture f){
        Player p=f.p;f.reset();p.setHitpoints(100);Native950Abilities.setAdrenaline(p,600);int slot=f.give(new Item(14632));
        p.getSkills().set(Skills.DEFENCE,99);f.button(1,1473,5,slot,14632);
        check(Native950EnhancedExcalibur.healing(p)&&Native950EnhancedExcalibur.remaining(p)==500,"inventory Activate starts five-pulse effect and500tick cooldown");
        check(p.getSkills().getLevel(Skills.DEFENCE)==113&&Native950Abilities.adrenaline(p)==600,"activation boosts base Defence15percent without spending adrenaline");
        check(!Native950Abilities.globalBlocked(p)&&p.getHitpoints()==100,"activation has no GCD or immediate healing");
        f.ticks(6);check(p.getHitpoints()==100,"first six ticks do not heal");p.resetMasks();f.ticks(1);
        check(p.getHitpoints()==139,"first heal occurs exactly seven ticks after activation");
        check(!p.getNextHits().isEmpty()&&p.getNextHits().get(0).getLook()==com.rs.game.Hit.HitLook.HEALED_DAMAGE,"healing publishes native green splat");
        p.getInventory().items.set(slot,null);p.setLocation(new WorldTile(3260,3235,0));World.updateEntityRegion(p);f.ticks(28);
        check(p.getHitpoints()==298&&!Native950EnhancedExcalibur.healing(p),"all five pulses total20percent with fractional carry after item removal and teleport");
        f.ticks(35);check(p.getHitpoints()==298,"completed effect has no sixth pulse");
        f.reset();p.setHitpoints(p.getMaxHitpoints());slot=f.give(new Item(14632));f.button(1,1473,5,slot,14632);f.ticks(7);
        check(Native950EnhancedExcalibur.healing(p),"full HP at first pulse preserves later healing");p.setHitpoints(100);f.ticks(28);
        check(p.getHitpoints()==259,"remaining four pulses retain fractional percentage without early cancellation");
        f.reset();p.setHitpoints(100);slot=f.give(new Item(14632));f.button(1,1473,5,slot,14632);p.getEquipment().setEquipmentHpIncrease(210);f.ticks(35);
        check(p.getHitpoints()==340,"pulses use current boosted maximum HP");p.getEquipment().setEquipmentHpIncrease(0);
    }
    private static void menus(Fixture f){
        Player p=f.p;f.reset();int slot=f.give(new Item(14632));p.getVarsManager().setVarBit(54934,1);f.button(1,1473,5,slot,14632);
        check(p.getEquipment().getItem(Equipment.SLOT_SHIELD)!=null&&p.getEquipment().getItem(Equipment.SLOT_SHIELD).getId()==14632,"configured first inventory caption Wield equips actual offhand");
        check(!Native950EnhancedExcalibur.healing(p)&&Native950EnhancedExcalibur.remaining(p)==0,"configured Wield cannot activate healing");
        int operation=3;
        check(f.eventMask(1462,31,Equipment.SLOT_SHIELD)==1036,"worn offhand mask arms authored operations2/3 without nonexistent operation1");
        f.button(operation,1462,31,Equipment.SLOT_SHIELD,14632);
        check(Native950EnhancedExcalibur.healing(p)&&Native950EnhancedExcalibur.remaining(p)==500,"encrypted worn Activate starts same item owner");
        f.button(1,1462,31,Equipment.SLOT_SHIELD,14632);check(p.getEquipment().getItem(Equipment.SLOT_SHIELD)!=null,"forged worn operation1 cannot remove Excalibur");
        f.button(2,1462,31,Equipment.SLOT_SHIELD,14632);check(p.getEquipment().getItem(Equipment.SLOT_SHIELD)==null,"configured worn Remove operation2 remains available during healing");
        check(f.eventMask(1462,31,Equipment.SLOT_SHIELD)==1026,"removing Excalibur restores offhand Remove/Examine mask");
        f.reset();slot=f.give(new Item(14632));p.getVarsManager().setVarBit(54934,1);f.button(2,1473,5,slot,14632);
        check(Native950EnhancedExcalibur.healing(p)&&p.getInventory().getItem(slot)!=null,"configured second inventory caption Activate does not equip");p.getVarsManager().setVarBit(54934,0);
        f.reset();slot=f.give(new Item(14632));f.button(2,1473,5,slot,14632);f.button(2,1462,31,Equipment.SLOT_SHIELD,14632);
        check(Native950EnhancedExcalibur.healing(p),"default worn operation2 activates while preserving equipped item");
        f.button(3,1462,31,Equipment.SLOT_SHIELD,14632);check(p.getEquipment().getItem(Equipment.SLOT_SHIELD)==null,"default worn operation3 removes through normal transactional owner");
        f.reset();slot=f.give(new Item(14632));f.button(2,1473,5,slot,14632);slot=f.give(new Item(1173));f.button(2,1473,5,slot,1173);
        check(p.getEquipment().getItem(Equipment.SLOT_SHIELD)!=null&&p.getEquipment().getItem(Equipment.SLOT_SHIELD).getId()==1173&&p.getInventory().items.getNumberOf(14632)==1,"normal shield equip can displace Excalibur using its proven Remove permission");
    }
    private static void refusals(Fixture f){
        Player p=f.p;f.reset();int slot=f.give(new Item(14632));p.lock();f.button(1,1473,5,slot,14632);p.unlock();
        check(!Native950EnhancedExcalibur.healing(p)&&Native950EnhancedExcalibur.remaining(p)==0,"locked activation preserves effect and cooldown");
        p.setStunDelay(com.rs.utils.Utils.currentTimeMillis()+60000);f.button(1,1473,5,slot,14632);p.setStunDelay(0);
        check(!Native950EnhancedExcalibur.healing(p),"stunned activation is refused");
        p.getControlerManager().startControler(new Controller(){public void start(){}public boolean processButtonClick(int face,int component,int slot,int id,int packet){return false;}});
        f.button(1,1473,5,slot,14632);p.getControlerManager().forceStop();check(Native950EnhancedExcalibur.remaining(p)==0,"controller veto precedes item cooldown commit");
        p.getControlerManager().startControler(new Controller(){public void start(){}public boolean processButtonClick(int face,int component,int slot,int id,int packet){player.getInventory().items.set(slot,new Item(14632));return true;}});
        f.button(1,1473,5,slot,14632);p.getControlerManager().forceStop();check(Native950EnhancedExcalibur.remaining(p)==0,"controller item replacement is revalidated before commit");
        p.getInventory().items.set(slot,new Item(35));f.button(1,1473,5,slot,14632);check(Native950EnhancedExcalibur.remaining(p)==0,"stale item identity cannot activate enhanced healing");
        f.button(1,1473,5,slot,35);check(!Native950EnhancedExcalibur.healing(p),"normal Excalibur does not inherit enhanced effect");
        p.getInventory().items.set(slot,new Item(14632));p.getSkills().set(Skills.DEFENCE,120);f.button(1,1473,5,slot,14632);
        check(p.getSkills().getLevel(Skills.DEFENCE)==120,"activation preserves an existing stronger Defence boost");
        f.ticks(499);f.button(1,1473,5,slot,14632);check(Native950EnhancedExcalibur.remaining(p)==1,"item cannot reactivate one tick before cooldown expiry");
        f.ticks(1);f.button(1,1473,5,slot,14632);check(Native950EnhancedExcalibur.remaining(p)==500,"item reactivates exactly at500ticks");
        Native950UtilityAbilities.reset(p,false);check(!Native950EnhancedExcalibur.healing(p)&&Native950EnhancedExcalibur.remaining(p)==500,"resurrection-style reset clears healing while preserving cooldown");
    }
    private static void shared(Fixture f){
        Player p=f.p;f.reset();int slot=f.give(new Item(14632));p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(1173));
        f.button(1,1473,5,slot,14632);Native950Abilities.setAdrenaline(p,1000);f.cast("Rejuvenate");
        check(Native950Abilities.adrenaline(p)==1000&&Native950DefensiveAbilities.remaining(p,Native950AbilityBook.byName("Rejuvenate"))==500,"Enhanced Excalibur prevents immediate Rejuvenate without spending adrenaline");
        f.reset();slot=f.give(new Item(14632));p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(1173));Native950Abilities.setAdrenaline(p,1000);f.cast("Rejuvenate");
        check(Native950DefensiveAbilities.remaining(p,Native950AbilityBook.byName("Rejuvenate"))==500&&Native950Abilities.adrenaline(p)==0,"actual Rejuvenate activation spends ultimate energy");
        f.button(1,1473,5,slot,14632);check(Native950EnhancedExcalibur.remaining(p)==500&&!Native950EnhancedExcalibur.healing(p),"Rejuvenate reciprocally blocks Enhanced Excalibur for500ticks");
    }
    private static void augmented(Fixture f){
        Player p=f.p;f.reset();Item item=Native950InventionPerksAcceptance.augmented(14632,0);check(item.getId()==36619,"paired cache resolves actual augmented Enhanced Excalibur");int slot=f.give(item);
        Native950FeatureState.put(p,8,new Native950ChargePack.Balance(true,0).encode());f.button(1,1473,5,slot,36619);
        check(Native950EnhancedExcalibur.remaining(p)==0,"augmented activation refuses an empty charge pack");
        Native950FeatureState.put(p,8,new Native950ChargePack.Balance(true,Native950ChargePack.START).encode());f.button(1,1473,5,slot,36619);
        check(Native950EnhancedExcalibur.healing(p),"charged augmented variant activates the same five-pulse effect");
        f.reset();slot=f.give(new Item(36620));f.button(1,1473,5,slot,36620);check(!Native950EnhancedExcalibur.healing(p),"uncharged variant cannot activate despite retained cache caption");
    }
    private static void channel(Fixture f){
        Player p=f.p;f.reset();int slot=f.give(new Item(14632));p.setLocation(new WorldTile(3259,3235,0));World.updateEntityRegion(p);
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(1307));p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,null);Native950Abilities.setAdrenaline(p,1000);
        NPC n=NPC.createNative950(12353,new WorldTile(3258,3235,0),1);World.addNative950Npc(n);World.updateEntityRegion(n);
        try{
            f.combat.register(n,new Native950NpcCombatProfile(12353,1,126,10000,1,1,0,10,3,3,-1,-1,-1,0,0,"Excalibur channel target",false,false,false,3,0,0,1,-1,new int[]{90,90,90,90},0,1,false),true);
            check(f.combat.attack(p,n)==null,"real sword selects admitted Assault target");f.cast("Assault");
            for(int i=0;i<12&&!Native950OffensiveAbilities.channelling(p);i++)f.combatTick();
            check(Native950OffensiveAbilities.channelling(p),"actual Assault channel is active before item activation");int hits=Native950OffensiveAbilities.channelHitsLeft(p),adrenaline=Native950Abilities.adrenaline(p);
            f.button(1,1473,5,slot,14632);check(Native950EnhancedExcalibur.healing(p)&&Native950OffensiveAbilities.channelHitsLeft(p)==hits&&Native950OffensiveAbilities.channelling(p),"inventory activation preserves the actual running channel and its remaining hits");
            check(Native950Abilities.adrenaline(p)==adrenaline,"channel-time item activation spends no adrenaline");int hp=n.getHitpoints();f.combatTick();check(n.getHitpoints()<hp,"scheduled Assault damage still lands after Excalibur activation");
        }finally{f.combat.clear();World.removeNative950Npc(n);}
    }
    private static final class Fixture implements AutoCloseable{
        final int[] incoming={9,5,0,3},outgoing={59,55,50,53};final Native950Isaac client=new Native950Isaac(incoming),server=new Native950Isaac(outgoing);
        final Native950GameTransport transport=new Native950GameTransport(new Native950Isaac(incoming),new Native950Isaac(outgoing),Thread.currentThread());
        final EmbeddedChannel channel=new EmbeddedChannel(transport);final List<Native950Packets.Packet> packets=new ArrayList<>();final Player p;final Native950Interactions input;final Native950MeleeCombat combat;
        Fixture(){
            p=Player.createNative950("excalprobe",new WorldTile(3259,3235,0),channel);p.setActive(true);p.setRunning(true);Native950World.installVarpSink(p);World.addNative950Player(p,1);World.updateEntityRegion(p);p.loadMapRegions();p.setClientHasLoadedMapRegion();p.setNextWorldTile(null);
            Native950ItemCatalog catalog=new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
            Native950Content.BankUi bank=new Native950Content.BankUi(517,201,15,317,39,new int[11],new int[11],Collections.emptyList(),Collections.emptyList());
            Native950Content.EquipmentUi equipment=new Native950Content.EquipmentUi(1462,31,94,Collections.emptyList());
            input=new Native950Interactions(p,channel,new Native950Content(catalog,bank,null,equipment,new Native950Appearance(new int[]{0,0,0,0,0,0,0,0,0,0,0,0,1,1,0,0,0,1,0})),null,null);
            combat=new Native950MeleeCombat(Thread.currentThread(),new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int max){return 0;}public double unit(){return .5;}public double round(){return 1;}},new Native950MeleeCombat.Rewards(){public void hit(Player p,NPC n,int d){}public void death(NPC n,Player p){}});combat.attach(p);Native950Abilities.attach(p);
            for(int skill:new int[]{Skills.ATTACK,Skills.STRENGTH,Skills.DEFENCE,Skills.HITPOINTS,Skills.INVENTION}){p.getSkills().setXpWithoutRefresh(skill,Skills.getXPForLevel(skill,99));p.getSkills().set(skill,99);}p.setHitpoints(p.getMaxHitpoints());
            input.bootstrap();Native950Abilities.bootstrap(p);p.getInterfaceManager().registerNativeOpen(1430,1477,71);drain();
        }
        void reset(){Native950Abilities.reset(p);combat.clear();p.setNextWorldTile(null);p.resetWalkSteps();p.setStunDelay(0);p.unlock();p.getVarsManager().setVarBit(54934,0);p.getSkills().set(Skills.DEFENCE,99);p.setHitpoints(p.getMaxHitpoints());for(int i=0;i<28;i++)p.getInventory().items.set(i,null);for(int i=0;i<19;i++)p.getEquipment().getItems().set(i,null);input.beginTick();drain();}
        int give(Item item){int slot=p.getInventory().items.getFreeSlot();if(slot<0)throw new AssertionError("Fixture inventory full");p.getInventory().items.set(slot,item);return slot;}
        // Publish injected fixture inventory first, then admit input on a fresh transaction tick.
        void button(int option,int face,int component,int slot,int item){input.beginTick();drain();input.beginTick();int[] codes={18,122,89,100,81};int hash=(face<<16)|component;ByteBuf b=Unpooled.buffer(10);b.writeByte((codes[option-1]+client.getAsInt())&255);b.writeMedium(item);b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);b.writeShort(slot);channel.writeInbound(b);channel.runPendingTasks();if(transport.drainActions(input::handle)!=1)throw new AssertionError("Encrypted click was not dispatched");drain();}
        void cast(String name){Native950ActionBar.command(p,new String[]{"1",name});button(1,1430,66,-1,-1);}
        void ticks(int count){for(int i=0;i<count;i++){World.currentTime++;Native950Abilities.tick(p);drain();}}
        void combatTick(){ticks(1);combat.beforeMovement();combat.afterMovement();drain();}
        int eventMask(int face,int component,int slot){int mask=-1;for(Native950Packets.Packet packet:packets)if(packet.type()==ServerPacket.IF_SETEVENTS){byte[] raw=packet.payload();ByteBuf b=Unpooled.wrappedBuffer(raw);try{if(raw.length==12&&b.getIntLE(8)==((face<<16)|component)){int from=(b.getUnsignedByte(6)<<8)|((b.getUnsignedByte(7)-128)&255),to=b.getUnsignedShort(4);if(from==slot&&to==slot)mask=(raw[1]&255)|((raw[0]&255)<<8)|((raw[3]&255)<<16)|((raw[2]&255)<<24);}}finally{b.release();}}return mask;}
        void drain(){channel.flush();channel.runPendingTasks();Object message;while((message=channel.readOutbound())!=null)try{ByteBuf b=(ByteBuf)message;while(b.isReadable()){int opcode=(b.readUnsignedByte()-server.getAsInt())&255;if(opcode>=128)opcode=((opcode-128)<<8)|((b.readUnsignedByte()-server.getAsInt())&255);ServerPacket kind=null;for(ServerPacket row:ServerPacket.values())if(row.opcode()==opcode){kind=row;break;}if(kind==null)throw new AssertionError("Unknown native frame");int length=kind.size();if(length==-1)length=b.readUnsignedByte();else if(length==-2)length=b.readUnsignedShort();if(length<0||length>b.readableBytes())throw new AssertionError("Invalid native frame length");byte[] body=new byte[length];b.readBytes(body);packets.add(Native950Packets.packet(kind,body));frames++;}}finally{ReferenceCountUtil.release(message);}channel.checkException();if(!channel.isActive()||transport.terminalFailure()!=null)throw new AssertionError("Excalibur transport failed");}
        public void close(){Native950Abilities.close(p);combat.detach(p);combat.clear();input.close();World.removeNative950Player(p);channel.finishAndReleaseAll();}
    }
}
