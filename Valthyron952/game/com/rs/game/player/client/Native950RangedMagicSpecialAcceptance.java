package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950AbilityBook.Ability;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Encrypted universal-special inputs, real equipment/loadouts and independent tick assertions. */
public final class Native950RangedMagicSpecialAcceptance {
    private static int checks;private static double unit=.5;
    private static final java.util.List<com.rs.network.protocol.modern950.Native950Packets.Packet> packets=new java.util.ArrayList<>();
    private static final Native950MeleeCombat.Rolls ROLLS=new Native950MeleeCombat.Rolls(){
        public boolean accurate(long a,long d){return true;}public int damage(int max){return 0;}
        public double unit(){return unit;}public double round(){return 1;}};
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);
        System.out.println("PASS Native950RangedMagicSpecialAcceptance: "+checks+" exact weapon, encrypted selection, damage, critical, channel/UI and captured Ingenuity checks; no playback claim");System.exit(0);
    }
    private static void run(){try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
        Player p=f.player;Native950MeleeCombat c=new Native950MeleeCombat(Thread.currentThread(),ROLLS);
        f.channel.pipeline().addLast("special-channel-proof",new io.netty.channel.ChannelOutboundHandlerAdapter(){
            public void write(io.netty.channel.ChannelHandlerContext context,Object message,io.netty.channel.ChannelPromise promise)throws Exception{
                if(message instanceof com.rs.network.protocol.modern950.Native950Packets.Packet)packets.add((com.rs.network.protocol.modern950.Native950Packets.Packet)message);super.write(context,message,promise);
            }});
        NPC n=NPC.createNative950(12353,new WorldTile(3258,3235,0),1);World.addNative950Npc(n);World.updateEntityRegion(n);
        try{
            // Ring of Vigour's paired item19669 requires Attack62 (params749/750).
            for(int skill:new int[]{Skills.ATTACK,Skills.RANGE,Skills.MAGIC,Skills.DEFENCE,Skills.HITPOINTS,Skills.PRAYER})f.level(skill,99);
            c.attach(p);c.register(n);Native950Abilities.attach(p);Native950Abilities.bootstrap(p);
            p.getInterfaceManager().registerNativeOpen(1430,1477,71);Native950ActionBar.selectMode(p,Native950ActionBar.MODE_FULL_MANUAL);
            Native950GameSettings.set(p,41504,0);for(int rune:new int[]{556,558,554,565})f.give(rune,10000);
            for(int id:new int[]{11235,15701,15702,15703,15704,36609,21777,36605}){
                prepare(p,c,n,id);Ability a=id==21777||id==36605?Native950RangedMagicWeaponSpecials.TEMPEST_OF_ARMADYL:Native950RangedMagicWeaponSpecials.DESCENT_OF_DARKNESS;
                check(Native950WeaponSpecials.selected(p)==a,"exact functional special selection "+id);
                Native950AbilityLoadout load=c.abilityLoadout(p,n);use(f,c,n,a,false);
                check(Native950Abilities.adrenaline(p)==1000-a.cost,"accepted special spends its current cost "+id);
                if(a==Native950RangedMagicWeaponSpecials.DESCENT_OF_DARKNESS){
                    check(n.getNextHits().size()==2&&50000-n.getHitpoints()==2*expected(load,190,230,.1),"Dark Bow has two190-230% hits on acceptance, variant"+id);
                    c.cease(p);int hp=n.getHitpoints();effect(f,c,n);check(n.getHitpoints()==hp,"Dark Bow has no delayed third hit");
                }else{
                    check(n.getNextHits().size()==1&&50000-n.getHitpoints()==expected(load,45,55,.1),"Tempest first45-55% hit lands at acceptance0");
                    check(Native950ChannelBar.remaining(p)==5&&Native950RangedMagicAbilityExpansion.channelling(p),"Tempest starts the named native five-tick channel");
                    check(has(com.rs.network.protocol.modern950.Native950Packets.runClientScript(18766,1,5,0xffffff,"Tempest of Armadyl")),"native channel script transmits the exact five-tick duration and authored label");
                    for(int tick=1;tick<=5;tick++){
                        int hp=n.getHitpoints();effect(f,c,n);
                        check(hp-n.getHitpoints()==(tick<5?expected(load,45+5*tick,55+5*tick,.1):0),"Tempest exact impact window on relative tick"+tick);
                        check(Native950ChannelBar.remaining(p)==5-tick&&Native950RangedMagicAbilityExpansion.channelling(p)==(tick<5),"channel owner and UI lifetime agree on tick"+tick);
                    }
                }
            }
            prepare(p,c,n,11235);p.getEquipment().getItems().set(Equipment.SLOT_RING,new Item(19669));Native950Abilities.setAdrenaline(p,585);
            use(f,c,n,Native950RangedMagicWeaponSpecials.DESCENT_OF_DARKNESS,true);
            check(Native950Abilities.adrenaline(p)==0,"native special meter honours Vigour's58.5% activation requirement and cost");
            for(int id:new int[]{11236,21778,36606,36610,34158}){
                p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(id));
                check(Native950RangedMagicWeaponSpecials.selected(p)==null,"noted, uncharged or unrelated special form is refused "+id);
            }
            prepare(p,c,n,21777);Native950Abilities.startGlobal(p);queue(f,false);
            check(Native950OffensiveAbilities.pendingAbility(p)==Native950RangedMagicWeaponSpecials.TEMPEST_OF_ARMADYL,"Tempest can wait behind GCD");
            p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(1381));int hp=n.getHitpoints();
            for(int i=0;i<5;i++)step(f,c,n);
            check(Native950Abilities.adrenaline(p)>=1000&&!Native950RangedMagicAbilityExpansion.channelling(p),"queued special rechecks actual matching weapon before payment; ordinary attacks may resume");
            cancellations(f,c,n);criticalChannel(f,c,n);greaterChain(f,c,n);ingenuity(f,c);
            f.drain();check(f.transport.terminalFailure()==null,"all special inputs preserve encrypted transport");
        }finally{unit=.5;Native950Abilities.close(p);c.detach(p);World.removeNative950Npc(n);f.channel.pipeline().remove("special-channel-proof");packets.clear();}
    }}
    private static void cancellations(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n){
        Player p=f.player;
        for(int mode=0;mode<3;mode++){
            prepare(p,c,n,21777);use(f,c,n,Native950RangedMagicWeaponSpecials.TEMPEST_OF_ARMADYL,false);int hp=n.getHitpoints();
            if(mode==0)c.walkAway(p);else if(mode==1)p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(1381));else Native950Abilities.reset(p);
            effect(f,c,n);
            check(!Native950RangedMagicAbilityExpansion.channelling(p)&&Native950ChannelBar.remaining(p)==0&&n.getHitpoints()==hp,"walking, weapon change or reset ends actual channel and UI: "+mode);
        }
    }
    private static void criticalChannel(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n){
        Player p=f.player;prepare(p,c,n,21777);p.getEquipment().getItems().set(Equipment.SLOT_RING,new Item(51467));unit=.15;
        use(f,c,n,Native950RangedMagicWeaponSpecials.TEMPEST_OF_ARMADYL,false);
        check(n.getNextHits().size()==1&&!n.getNextHits().get(0).isCriticalHit(),"first Tempest roll15% exceeds Channeller14% chance");
        for(int i=1;i<=4;i++){effect(f,c,n);check(n.getNextHits().size()==1&&n.getNextHits().get(0).isCriticalHit(),"Tempest hit"+(i+1)+" carries its own increasing Channeller critical flag");}
        unit=.5;
    }
    private static void ingenuity(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c){
        Player p=f.player;NPC n=NPC.createNative950(12353,new WorldTile(3258,3235,0),1);World.addNative950Npc(n);World.updateEntityRegion(n);
        c.register(n,new Native950NpcCombatProfile(12353,1,126,50000,1,99,0,10,3,3,-1,-1,-1,0,0,"Resistant special target",false,false,false,3,100000000,0,1,-1,new int[]{50,50,50,50},0,1,false),true);
        try{
            prepare(p,c,n,21777);Native950AbilityUnlocks.grant(p,"ingenuity");Native950AbilityLoadout load=c.abilityLoadout(p,n);
            check(load.chance<.01,"special Ingenuity fixture has under1% normal potential");
            Native950ActionBar.command(p,new String[]{"1","Ingenuity of the Humans"});f.nativeButton(1430,66,-1,-1);f.drain();check(Native950Ingenuity.active(p),"actual Ingenuity activation");
            use(f,c,n,Native950RangedMagicWeaponSpecials.TEMPEST_OF_ARMADYL,false);
            check(!Native950Ingenuity.active(p)&&50000-n.getHitpoints()==expected(load.withIngenuity(),45,55,.1),"accepted special consumes entitlement and uses full primary potential");
            for(int i=1;i<=4;i++){int hp=n.getHitpoints();effect(f,c,n);check(hp-n.getHitpoints()==expected(load.withIngenuity(),45+5*i,55+5*i,.1),"entitlement remains captured for Tempest followup"+i);}
        }finally{c.stop(p);Native950Abilities.reset(p);World.removeNative950Npc(n);}
    }
    private static void greaterChain(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC primary){
        Player p=f.player;NPC second=NPC.createNative950(12353,new WorldTile(3258,3236,0),1);World.addNative950Npc(second);World.updateEntityRegion(second);c.register(second);
        try{
            prepare(p,c,primary,21777);second.setHitpoints(50000);Native950AbilityUnlocks.grant(p,"greater_chain");
            Ability chain=Native950AbilityBook.byName("Chain");Native950ActionBar.command(p,new String[]{"1",chain.name});f.nativeButton(1430,66,-1,-1);f.drain();
            check(Native950OffensiveAbilities.pendingAbility(p)==chain,"encrypted Greater Chain queues before Tempest");
            for(int i=0;i<12&&Native950OffensiveAbilities.pending(p);i++)step(f,c,primary);
            check(second.getHitpoints()<50000,"real Chain finds the adjacent secondary");int before=second.getHitpoints();Native950AbilityLoadout load=c.abilityLoadout(p,primary);
            use(f,c,primary,Native950RangedMagicWeaponSpecials.TEMPEST_OF_ARMADYL,false);
            check(before-second.getHitpoints()==expected(load,45,55,.1)/2,"Greater Chain copies Tempest's first attack at half damage");
            for(int i=1;i<=4;i++){before=second.getHitpoints();effect(f,c,primary);check(before-second.getHitpoints()==expected(load,45+5*i,55+5*i,.1)/2,"Greater Chain copies Tempest channel impact"+i);}
        }finally{c.stop(p);Native950Abilities.reset(p);World.removeNative950Npc(second);}
    }
    private static boolean has(com.rs.network.protocol.modern950.Native950Packets.Packet expected){
        for(com.rs.network.protocol.modern950.Native950Packets.Packet packet:packets)if(packet.type()==expected.type()&&java.util.Arrays.equals(packet.payload(),expected.payload()))return true;return false;
    }
    private static int expected(Native950AbilityLoadout l,int min,int max,double critical){return Native950OffensiveAbilities.hit(l.base,l.chance,unit,unit,critical,l.critLevel,min,max,1,l.prayer,1,0,l.precise);}
    private static void prepare(Player p,Native950MeleeCombat c,NPC n,int weapon){
        c.stop(p);Native950Abilities.reset(p);p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetWalkSteps();p.resetMasks();World.updateEntityRegion(p);p.setHitpoints(990);n.setHitpoints(50000);n.resetMasks();
        for(int slot:new int[]{Equipment.SLOT_HAT,Equipment.SLOT_CHEST,Equipment.SLOT_LEGS,Equipment.SLOT_HANDS,Equipment.SLOT_FEET,Equipment.SLOT_AMULET,Equipment.SLOT_RING,Equipment.SLOT_SHIELD})p.getEquipment().getItems().set(slot,null);
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,weapon==36605?Native950InventionPerksAcceptance.augmented(21777,0):weapon==36609?Native950InventionPerksAcceptance.augmented(11235,0):new Item(weapon));
        Native950FeatureState.put(p,8,new Native950ChargePack.Balance(true,Native950ChargePack.START).encode());
        p.getEquipment().getItems().set(Equipment.SLOT_ARROWS,new Item(882,10000));Native950Magic.setAutocast(p,-1);Native950Abilities.setAdrenaline(p,1000);
        String reason=c.attack(p,n);check(reason==null,"special encounter admitted: "+reason);
    }
    private static void queue(Native950ProductionUiAcceptance.Fixture f,boolean meter){Native950ActionBar.command(f.player,new String[]{"1","Weapon Special Attack"});f.nativeButton(1430,meter?57:66,-1,-1);f.drain();}
    private static void use(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n,Ability a,boolean meter){
        queue(f,meter);check(Native950OffensiveAbilities.pendingAbility(f.player)==a,"encrypted universal input selects "+a.name);
        for(int i=0;i<12&&Native950OffensiveAbilities.pending(f.player);i++)step(f,c,n);
        check(!Native950OffensiveAbilities.pending(f.player),"combat commits "+a.name);
    }
    private static void step(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n){f.player.resetMasks();n.resetMasks();Native950Abilities.tick(f.player);c.beforeMovement();c.afterMovement();f.drain();}
    private static void effect(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n){f.player.resetMasks();n.resetMasks();Native950Abilities.tick(f.player);c.beforeMovement();Native950AbilityExpansion.tick(f.player,c,ROLLS);f.drain();}
}
