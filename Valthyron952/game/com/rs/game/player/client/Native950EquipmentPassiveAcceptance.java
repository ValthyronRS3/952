package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.ChargesManagerNew.ChargesData;
import com.rs.game.player.client.Native950AbilityBook.Ability;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Exact item forms, actual casts and critical boundaries independently sourced from current set rules. */
public final class Native950EquipmentPassiveAcceptance {
    private static int checks;private static double unit=.5;
    private static final Native950MeleeCombat.Rolls ROLLS=new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int m){return 0;}public double unit(){return unit;}};
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);
        System.out.println("PASS Native950EquipmentPassiveAcceptance: "+checks+" item validity, four-style critical, timing and encrypted effect checks");System.exit(0);
    }
    private static void run(){Native950RangedMagicEquipment.verify();try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
        Player p=f.player;for(int skill:new int[]{Skills.ATTACK,Skills.STRENGTH,Skills.RANGE,Skills.MAGIC,Skills.NECROMANCY,Skills.DEFENCE,Skills.HITPOINTS})f.level(skill,99);
        Native950MeleeCombat combat=new Native950MeleeCombat(Thread.currentThread(),ROLLS);
        NPC npc=NPC.createNative950(12353,new WorldTile(3258,3235,0),1);World.addNative950Npc(npc);World.updateEntityRegion(npc);
        try{
            combat.attach(p);combat.register(npc);Native950Abilities.attach(p);Native950Abilities.bootstrap(p);
            p.getInterfaceManager().registerNativeOpen(1430,1477,71);Native950ActionBar.selectMode(p,Native950ActionBar.MODE_FULL_MANUAL);
            Native950GameSettings.set(p,41504,0);
            for(int rune:new int[]{556,558,554,565})f.give(rune,10000);
            tectonic(f,combat,npc);gloves(f,combat,npc);boots(f,combat,npc);ingenuity(f,combat);
            f.drain();check(f.transport.terminalFailure()==null,"equipment regression inputs preserve encrypted native transport");
        }finally{unit=.5;Native950Abilities.close(p);combat.detach(p);World.removeNative950Npc(npc);}
    }}
    private static void tectonic(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat combat,NPC npc){
        Player p=f.player;String[] names={"Rend","Binding Shot","Impact","Touch of Death"};
        for(int style=0;style<4;style++)for(int scenario=0;scenario<3;scenario++){
            reset(p,combat,npc,style);boolean equipped=scenario>0;unit=scenario==2?.13:.115;
            if(equipped)p.getEquipment().getItems().set(Equipment.SLOT_HAT,new Item(43166));
            check(Math.abs(Native950OffensiveAbilities.basicCritChance(p,style,npc)-(equipped?.12:.10))<1e-9,"one elite Tectonic piece grants exactly2% to basic style"+style);
            check(combat.attack(p,npc)==null,"critical boundary encounter style"+style);use(f,combat,npc,Native950AbilityBook.byName(names[style]));
            check(npc.getNextHits().size()==1&&npc.getNextHits().get(0).isCriticalHit()==(scenario==1),"encrypted "+names[style]+" includes one2% bonus, not zero or two, at roll"+unit);
        }
        unit=.5;reset(p,combat,npc,Native950CombatStyles.MAGIC);
        p.getEquipment().getItems().set(Equipment.SLOT_HAT,new Item(28608));p.getEquipment().getItems().set(Equipment.SLOT_CHEST,new Item(42976));p.getEquipment().getItems().set(Equipment.SLOT_LEGS,new Item(28614));
        check(Math.abs(Native950RangedMagicEquipment.tectonicCriticalChance(p)-.04)<1e-9,"ordinary and dyed elite pieces add1%+2%+1% without a full-set requirement");
        p.getEquipment().getItems().set(Equipment.SLOT_HAT,new Item(56065));p.getEquipment().getItems().set(Equipment.SLOT_LEGS,new Item(28614,2));p.getEquipment().getItems().set(Equipment.SLOT_CHEST,new Item(43185));
        check(Native950RangedMagicEquipment.tectonicCriticalChance(p)==0,"broken, stacked and uninitialised self-charged augmented forms grant no critical bonus");
        Item depleted=new Item(43168);depleted.setChargesData(new ChargesData(43166,43168,56065,100000,0));p.getEquipment().getItems().set(Equipment.SLOT_HAT,depleted);
        check(Native950RangedMagicEquipment.tectonicCriticalChance(p)==0,"an explicit zero-charge used piece cannot contribute before its broken-ID transition");
    }
    private static void gloves(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat combat,NPC npc){
        Player p=f.player;reset(p,combat,npc,Native950CombatStyles.RANGED);
        for(int id:new int[]{39248,39250,52032,52034,39249,39251,52035}){
            p.getEquipment().getItems().set(Equipment.SLOT_HANDS,new Item(id));
            check(Native950RangedMagicEquipment.nightmare(p)==(id==39248||id==39250||id==52032||id==52034),"Nightmare exact functional form "+id);
        }
        p.getEquipment().getItems().set(Equipment.SLOT_HANDS,new Item(52032,2));check(!Native950RangedMagicEquipment.nightmare(p),"stacked Nightmare gloves cannot grant a passive");
        Native950AbilityUnlocks.grant(p,"enchantment_of_flames");Item original=new Item(52036);p.getEquipment().getItems().set(Equipment.SLOT_HANDS,original);Native950RangedMagicEquipment.tick(p);
        ticks(f,14);check(!Native950RangedMagicEquipment.enhancedGloves(p,1,"enchantment_of_flames"),"Flames remains inactive at14 ticks");ticks(f,1);
        check(Native950RangedMagicEquipment.enhancedGloves(p,1,"enchantment_of_flames"),"Flames activates on tick15");
        original.setId(52039);check(Native950RangedMagicEquipment.enhancedGloves(p,1,"enchantment_of_flames"),"same physical glove's normal degradation preserves continuous wear");
        p.getEquipment().getItems().set(Equipment.SLOT_HANDS,new Item(52039));check(!Native950RangedMagicEquipment.enhancedGloves(p,1,"enchantment_of_flames"),"a different same-family copy must recharge");
        ticks(f,15);Item replacement=p.getEquipment().getItem(Equipment.SLOT_HANDS);p.getEquipment().getItems().set(Equipment.SLOT_HANDS,null);Native950RangedMagicEquipment.tick(p);
        p.getEquipment().getItems().set(Equipment.SLOT_HANDS,replacement);Native950RangedMagicEquipment.tick(p);
        check(!Native950RangedMagicEquipment.enhancedGloves(p,1,"enchantment_of_flames"),"remove and re-equip in one game tick still restarts warmup");
        replacement.setChargesData(new ChargesData(52036,52039,52040,60000,0));ticks(f,15);
        check(!Native950RangedMagicEquipment.kerapac(p)&&!Native950RangedMagicEquipment.enhancedGloves(p,1,"enchantment_of_flames"),"depleted gloves provide neither the base effect nor enchantment");
        for(boolean working:new boolean[]{false,true}){
            reset(p,combat,npc,Native950CombatStyles.RANGED);p.getEquipment().getItems().set(Equipment.SLOT_HANDS,new Item(working?39248:39251));
            if(!working){check(combat.attack(p,npc)!=null,"broken Nightmare gloves are refused by actual equipment admission");p.getEquipment().getItems().set(Equipment.SLOT_HANDS,null);}
            check(combat.attack(p,npc)==null,"Nightmare Snipe encounter");use(f,combat,npc,Native950AbilityBook.byName("Snipe"));
            check(Native950RangedMagicAbilityExpansion.channelling(p),"Snipe begins its actual timed cast");combat.walkAway(p);
            check(Native950RangedMagicAbilityExpansion.channelling(p)==working,"only working Nightmare gloves preserve an actual Snipe after walking");
        }
    }
    private static void boots(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat combat,NPC npc){
        Player p=f.player;Ability snipe=Native950AbilityBook.byName("Snipe"),piercing=Native950AbilityBook.byName("Piercing Shot"),wild=Native950AbilityBook.byName("Wild Magic");
        for(int id:new int[]{51082,51084,51088,51085,51089}){
            boolean working=id==51082||id==51084||id==51088;reset(p,combat,npc,Native950CombatStyles.RANGED);p.getEquipment().getItems().set(Equipment.SLOT_FEET,new Item(id));
            check(Native950RangedMagicEquipment.fleeting(p)==working,"Fleeting exact functional form "+id);
            if(!working){check(combat.attack(p,npc)!=null,"broken Fleeting boots cannot start combat "+id);p.getEquipment().getItems().set(Equipment.SLOT_FEET,null);}
            check(combat.attack(p,npc)==null,"Fleeting Piercing Shot encounter");Native950OffensiveAbilities.setCooldown(p,snipe,40);long before=Native950Abilities.clock(p);
            use(f,combat,npc,piercing);int elapsed=(int)(Native950Abilities.clock(p)-before);
            check(Native950OffensiveAbilities.remaining(p,snipe)==40-elapsed-(working?12:8),"two real Piercing Shot hits reduce Snipe by6 or4 ticks per hit for boots"+id);
        }
        for(int id:new int[]{48085,48087,51092,48088,51093}){
            boolean working=id==48085||id==48087||id==51092;reset(p,combat,npc,Native950CombatStyles.MAGIC);p.getEquipment().getItems().set(Equipment.SLOT_FEET,new Item(id));
            check(Native950RangedMagicEquipment.blastDiffusion(p)==working,"Blast Diffusion exact functional form "+id);
            if(!working){check(combat.attack(p,npc)!=null,"broken Blast boots cannot start combat "+id);p.getEquipment().getItems().set(Equipment.SLOT_FEET,null);}
            check(combat.attack(p,npc)==null,"Blast Infused encounter");use(f,combat,npc,wild);
            check(Native950RangedMagicAbilityExpansion.basicWindowBonus(p,Native950CombatStyles.MAGIC)==(working?8:0),"encrypted Wild Magic grants Blast Infused only for working boots"+id);
            ticks(f,10);check(Native950RangedMagicAbilityExpansion.basicWindowBonus(p,Native950CombatStyles.MAGIC)==0,"Blast Infused expires exactly10 ticks after the accepted cast");
        }
    }
    private static void ingenuity(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat combat){
        Player p=f.player;NPC primary=NPC.createNative950(12353,new WorldTile(3258,3235,0),1),secondary=NPC.createNative950(12353,new WorldTile(3258,3236,0),1);
        for(NPC n:new NPC[]{primary,secondary}){World.addNative950Npc(n);World.updateEntityRegion(n);combat.register(n,new Native950NpcCombatProfile(12353,1,126,50000,1,99,0,10,3,3,-1,-1,-1,0,0,"Resistant cast target",false,false,false,3,100000000,0,1,-1,new int[]{50,50,50,50},0,1,false),true);}
        try{
            reset(p,combat,primary,Native950CombatStyles.MAGIC);Native950AbilityUnlocks.grant(p,"ingenuity");check(combat.attack(p,primary)==null,"Ingenuity channel encounter");
            Native950AbilityLoadout l=combat.abilityLoadout(p,primary);check(l.chance<.01,"channel fixture starts below1% damage potential");
            ingenuityClick(f);Native950Abilities.startGlobal(p);Native950ActionBar.command(p,new String[]{"1","Asphyxiate"});f.nativeButton(1430,66,-1,-1);f.drain();
            check(Native950OffensiveAbilities.pendingAbility(p)==Native950AbilityBook.byName("Asphyxiate")&&Native950Ingenuity.active(p),"queuing a channel behind the GCD preserves the live entitlement");
            for(int i=0;i<5&&Native950OffensiveAbilities.pending(p);i++){p.resetMasks();primary.resetMasks();Native950Abilities.tick(p);combat.beforeMovement();combat.afterMovement();f.drain();}
            check(!Native950Ingenuity.active(p)&&Native950RangedMagicAbilityExpansion.channelling(p),"queued Asphyxiate consumes entitlement only when the delayed activation is accepted");
            int expected=Native950OffensiveAbilities.hit(l.base,1,.5,.5,.10,l.critLevel,120,140,1,l.prayer,ROLLS.round(),0,l.precise);
            for(int tick=1;tick<=7;tick++){
                int hp=primary.getHitpoints();effect(f,combat,primary);
                check(hp-primary.getHitpoints()==((tick&1)==1?expected:0),"captured Ingenuity covers Asphyxiate impact timing and full potential on tick"+tick);
            }
            int hp=primary.getHitpoints();use(f,combat,primary,Native950AbilityBook.byName("Impact"));
            check(primary.getHitpoints()==hp,"the next unrelated Magic ability cannot reuse the retired channel entitlement");
            reset(p,combat,primary,Native950CombatStyles.MAGIC);secondary.setHitpoints(50000);secondary.resetMasks();check(combat.attack(p,primary)==null,"Ingenuity Dragon Breath encounter");
            ingenuityClick(f);int hp1=primary.getHitpoints(),hp2=secondary.getHitpoints();use(f,combat,primary,Native950AbilityBook.byName("Dragon Breath"));
            check(hp1-primary.getHitpoints()>0&&hp1-primary.getHitpoints()==hp2-secondary.getHitpoints(),"one accepted Dragon Breath captures100% potential for its resistant secondary target too");
            reset(p,combat,primary,Native950CombatStyles.MAGIC);secondary.setHitpoints(50000);Native950AbilityUnlocks.grant(p,"magma_tempest");ingenuityClick(f);
            Ability magma=Native950AbilityBook.byRow(6,216);Native950ActionBar.command(p,new String[]{"1",magma.name});f.nativeButton(1430,66,-1,-1);f.drain();
            check(Native950RangedMagicAbilityExpansion.consumeTile(p,new WorldTile(3300,3235,0))&&Native950Ingenuity.active(p),"rejected ground destination preserves Ingenuity");
            Native950ActionBar.command(p,new String[]{"1",magma.name});f.nativeButton(1430,66,-1,-1);f.drain();l=combat.weaponLoadout(p);
            check(Native950RangedMagicAbilityExpansion.consumeTile(p,new WorldTile(primary))&&!Native950Ingenuity.active(p),"valid Magma placement captures and consumes its own entitlement");
            hp1=primary.getHitpoints();effect(f,combat,primary);effect(f,combat,primary);
            expected=Native950OffensiveAbilities.hit(l.base,1,.5,.5,0,l.critLevel,35,45,1,l.prayer,ROLLS.round(),0,l.precise);
            check(hp1-primary.getHitpoints()==expected&&expected>0,"delayed Magma field retains its accepted100% potential after buff removal");
        }finally{combat.stop(p);Native950Abilities.reset(p);World.removeNative950Npc(primary);World.removeNative950Npc(secondary);}
    }
    private static void ingenuityClick(Native950ProductionUiAcceptance.Fixture f){Native950ActionBar.command(f.player,new String[]{"1","Ingenuity of the Humans"});f.nativeButton(1430,66,-1,-1);f.drain();check(Native950Ingenuity.active(f.player),"encrypted Ingenuity activation succeeds");}
    private static void effect(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat combat,NPC npc){f.player.resetMasks();npc.resetMasks();Native950Abilities.tick(f.player);combat.beforeMovement();Native950AbilityExpansion.tick(f.player,combat,ROLLS);f.drain();}
    private static void reset(Player p,Native950MeleeCombat combat,NPC npc,int style){
        combat.stop(p);Native950Abilities.reset(p);Native950RangedMagicEquipment.reset(p);p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetWalkSteps();p.resetMasks();World.updateEntityRegion(p);p.setHitpoints(990);npc.setHitpoints(50000);npc.resetMasks();
        for(int slot:new int[]{Equipment.SLOT_HAT,Equipment.SLOT_CHEST,Equipment.SLOT_LEGS,Equipment.SLOT_HANDS,Equipment.SLOT_FEET,Equipment.SLOT_AMULET,Equipment.SLOT_RING,Equipment.SLOT_SHIELD})p.getEquipment().getItems().set(slot,null);
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(new int[]{1307,841,58486,55540}[style]));
        p.getEquipment().getItems().set(Equipment.SLOT_ARROWS,new Item(882,1000));if(style==Native950CombatStyles.NECROMANCY)p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(55542));
        Native950Abilities.setAdrenaline(p,1000);Native950Magic.setAutocast(p,-1);
    }
    private static void use(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat combat,NPC npc,Ability ability){
        check(ability!=null,"regression row exists");Native950ActionBar.command(f.player,new String[]{"1",ability.name});f.nativeButton(1430,66,-1,-1);f.drain();
        check(Native950OffensiveAbilities.pendingAbility(f.player)==ability,"encrypted input queues "+ability.name);
        for(int i=0;i<12&&Native950OffensiveAbilities.pending(f.player);i++){f.player.resetMasks();npc.resetMasks();Native950Abilities.tick(f.player);combat.beforeMovement();combat.afterMovement();f.drain();}
        check(!Native950OffensiveAbilities.pending(f.player),"actual combat loop accepts "+ability.name);
    }
    private static void ticks(Native950ProductionUiAcceptance.Fixture f,int count){for(int i=0;i<count;i++){Native950Abilities.tick(f.player);Native950RangedMagicEquipment.tick(f.player);f.drain();}}
}
