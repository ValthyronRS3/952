package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950AbilityBook.Ability;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Disposable actual-cache, encrypted interface input and real combat lifecycle check. */
public final class Native950NecromancyAbilityAcceptance {
    private static int checks;
    private static void check(boolean result,String why){checks++;if(!result)throw new AssertionError(why);}
    private static final Native950MeleeCombat.Rolls ROLLS=new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int m){return 0;}public double unit(){return .5;}};
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);
        System.out.println("PASS Necromancy abilities: "+checks+" checks, all 26 cache rows activated from encrypted action-bar input, all four conjures/commands, resource gates, persistent shield, sourced poison and teleport collision.");
        System.exit(0);
    }
    private static void run(){
        Native950NecromancyAbilityExpansion.verify();Native950BuffBar.verifyCacheBindings();
        try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            Player p=f.player;Native950MeleeCombat combat=new Native950MeleeCombat(Thread.currentThread(),ROLLS);
            NPC npc=NPC.createNative950(12353,new WorldTile(3258,3235,0),1);World.addNative950Npc(npc);World.updateEntityRegion(npc);
            try{
                f.level(Skills.NECROMANCY,120);f.level(Skills.HITPOINTS,99);f.level(Skills.DEFENCE,99);
                p.getEquipment().getItems().set(3,new Item(55540));p.getEquipment().getItems().set(5,new Item(55542));combat.attach(p);combat.register(npc);
                check(combat.supports(npc),"Diagnostic goblin registered");Native950Abilities.attach(p);Native950BuffBar.bootstrap(p);check(Native950BuffBar.mounted(p),"Native status bars mounted with all cache pins");
                for(Native950NecromancyAbilityExpansion.Talent t:Native950NecromancyAbilityExpansion.TALENTS)Native950AbilityUnlocks.grant(p,"necro_talent_"+t.key);
                Native950AbilityUnlocks.grant(p,"necro_lord_of_bones");
                for(int id=55336;id<=55340;id++)f.give(id,10000);
                p.getInterfaceManager().registerNativeOpen(1430,1477,71);
                for(Ability a:Native950NecromancyAbilityExpansion.abilities()){
                    combat.stop(p);Native950Conjures.dismissAll(p);Native950AbilityUnlocks.setCounter(p,"necro_bone_shield",0);Native950Abilities.reset(p);
                    p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetMasks();World.updateEntityRegion(p);p.setHitpoints(990);npc.setHitpoints(50000);npc.resetMasks();
                    Native950NecromancyAbilityExpansion.gainSouls(p,3);Native950NecromancyAbilityExpansion.gainNecrosis(p,6);
                    if(a.row==102)check(Native950Conjures.conjure(p,Native950Conjures.SPIRITS.get(0)),"Life Transfer spirit setup");
                    if(!a.targetless)check(combat.attack(p,npc)==null,"Encounter for "+a.name);
                    Native950Abilities.setAdrenaline(p,1000);
                    String refusal=Native950NecromancyAbilityExpansion.refusal(p,a);check(refusal==null,a.name+" refused: "+refusal);
                    String assigned=Native950ActionBar.command(p,new String[]{"1",a.name});check(Native950ActionBar.ability(p,0)==a,"Assign "+a.name+": "+assigned);
                    int hp=npc.getHitpoints(),ecto=f.amount(55336),spirit=f.amount(55337),flightTicks=Native950CombatProjectiles.ticks(p,npc);
                    f.output.clear();f.nativeButton(1430,66,-1,-1);f.drain();
                    if(!a.targetless){check(Native950OffensiveAbilities.pendingAbility(p)==a,"Queue "+a.name);for(int t=0;t<12&&Native950OffensiveAbilities.pending(p);t++)step(f,combat,npc);
                        check(!Native950OffensiveAbilities.pending(p),"Consume "+a.name);
                        if(a.row==3)check(Native950Achievements.complete(p,3385),"Finger of Death with six actual stacks completes Damage Without Consequences");
                        if(Native950AbilityExpansion.basic(a)){check(npc.getHitpoints()==hp,"Manual Necromancy basic waits for projectile impact");for(int t=1;t<flightTicks;t++){step(f,combat,npc);check(npc.getHitpoints()==hp,"Manual basic cannot land before authored flight");}step(f,combat,npc);}
                        if(a.row==2){check(has(p,7859),"Touch of Death emits cache cast7859");check(has(npc,7860),"Touch of Death emits cache impact7860");}
                        if(a.row==6){check(has(p,7871),"Soul Strike emits cache cast7871");check(has(npc,7872),"Soul Strike emits cache impact7872");check(f.output.contains(com.rs.network.protocol.modern950.Native950Protocol.ServerPacket.MAP_PROJANIM),"Soul Strike emits authored projectile7873 packet");}
                        if(a.row==12)check(has(p,7893),"First Spectral Scythe uses captured stage1 graphic7893");
                        if(a.row==11){check(Native950ChannelBar.mounted(p)&&Native950ChannelBar.remaining(p)==9,"Blood Siphon starts native nine-tick channel bar");for(int t=0;t<9;t++)step(f,combat,npc);check(Native950ChannelBar.remaining(p)==0,"Blood Siphon completes native channel bar");}check(npc.getHitpoints()<hp,a.name+" dealt damage");
                    }else{
                        check(Native950Abilities.globalBlocked(p),"Self activation entered GCD: "+a.name);
                        if(a.row==4||a.row==8||a.row==9||a.row==16)check(f.amount(55336)==ecto-1,"One ectoplasm for "+a.name);
                        if(a.row==15)check(Native950Conjures.activeCount(p)==4&&f.amount(55336)==ecto-8,"Army all four spirits and 8 ectoplasm");
                        if(a.row>=101)check(f.amount(55337)<spirit,"Runes spent for "+a.name);
                        if(a.row==101||a.row==110){WorldTile dest=Native950NecromancyAbilityExpansion.destination(a);check(p.getNextWorldTile()!=null&&p.getNextWorldTile().matches(dest),"Destination "+a.name);World.getRegion(dest.getRegionId(),true);check(World.isFloorFree(dest.getPlane(),dest.getX(),dest.getY(),1),"Clear teleport landing "+a.name);}
                    }
                }
                check(Native950Achievements.complete(p,3392)&&Native950Achievements.complete(p,3433),"Successful Um and Ungael incantations record both teleport achievements");
                Native950NecromancyAbilityExpansion.refresh(p);
                Native950NecromancyAbilityExpansion.self(p,Native950NecromancyAbilityExpansion.ability(14));
                Native950NecromancyAbilityExpansion.refresh(p);
                check(Native950BuffBar.shown(p,Native950BuffBar.LIVING_DEATH)==50,"Native Living Death timer");
                check(p.getVarsManager().getValue(11059)==48324,"Living Death native dynamic sprite/name source");
                Native950AbilityUnlocks.setCounter(p,"necro_bone_shield",0);Native950NecromancyAbilityExpansion.reset(p);
                Native950NecromancyAbilityExpansion.self(p,Native950NecromancyAbilityExpansion.ability(104));Native950NecromancyAbilityExpansion.refresh(p);
                check(Native950BuffBar.shown(p,Native950BuffBar.BONE_SHIELD)==0,"Native Bone Shield status");
                check(p.getVarsManager().getValue(11065)==48327,"Bone Shield client tier uses ability struct rather than guessed mode");
                Native950BuffBar.show(p,Native950BuffBar.BERSERK,33);Native950NecromancyAbilityExpansion.reset(p);
                check(Native950BuffBar.shown(p,Native950BuffBar.BONE_SHIELD)<0,"Necromancy reset clears own statuses");
                check(Native950BuffBar.shown(p,Native950BuffBar.BERSERK)==33,"Necromancy reset preserves other style statuses");
                p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetMasks();Native950Conjures.dismissAll(p);Native950Abilities.reset(p);npc.setHitpoints(50000);check(combat.attack(p,npc)==null,"Command encounter");
                for(int i=0;i<4;i++)check(Native950Conjures.conjure(p,Native950Conjures.SPIRITS.get(i)),"Conjure "+i);
                check(Native950Conjures.commandRefusal(p,0)!=null,"Command refuses before spirit materialises");
                for(int i=0;i<7;i++)step(f,combat,npc);Native950NecromancyAbilityExpansion.refresh(p);
                for(int id:new int[]{Native950BuffBar.SKELETON,Native950BuffBar.ZOMBIE,Native950BuffBar.GHOST,Native950BuffBar.PHANTOM})check(Native950BuffBar.shown(p,id)>0,"Native conjure status "+id);
                for(int i:new int[]{0,2,3,1})check(Native950Conjures.command(p,i),"Command "+i);
                check(Native950Achievements.complete(p,3391),"Successful skeleton command records Command & Calcium");
                for(int i=0;i<5;i++)step(f,combat,npc);
                check(!Native950Conjures.active(p,1),"Zombie explodes after four ticks");
                combat.stop(p);Native950Conjures.dismissAll(p);Native950Abilities.reset(p);npc.setHitpoints(50000);
                NPC secondary=NPC.createNative950(12353,new WorldTile(3258,3236,0),1);World.addNative950Npc(secondary);World.updateEntityRegion(secondary);combat.register(secondary);secondary.setHitpoints(50000);
                try{
                    check(combat.attack(p,npc)==null,"Threads recast encounter");
                    Native950NecromancyAbilityExpansion.self(p,Native950NecromancyAbilityExpansion.ability(105));
                    Native950OffensiveAbilities.Strike bloat=new Native950OffensiveAbilities.Strike(Native950NecromancyAbilityExpansion.ability(10),100,-1,new int[0],1000,1,1,0,120,null);
                    Native950NecromancyAbilityExpansion.afterStrike(p,npc,bloat,100,combat,ROLLS);
                    Native950NecromancyAbilityExpansion.afterStrike(p,npc,bloat,100,combat,ROLLS);
                    int before=secondary.getHitpoints();
                    for(int i=0;i<3;i++){Native950Abilities.tick(p);Native950NecromancyAbilityExpansion.tick(p,combat,ROLLS);}
                    check(before-secondary.getHitpoints()==25,"Threaded Bloat resets one DOT and snapshots the primary 100-damage initial hit (Wiki Bloat revision 37076227)");
                }finally{World.removeNative950Npc(secondary);}
                conjureTimings(f,combat,npc);scytheVisuals(f,combat,npc);weaponPassives(f,combat,npc);loadoutAccuracy(f);weaponSpecials(f,combat,npc);secondaryAccuracy(f,combat,npc);basicThreadsSnapshot(f,combat);armourPassives(f,combat,npc);
                check(Native950Conjures.poisonSusceptible(1),"Wiki Man susceptible");check(!Native950Conjures.poisonSusceptible(0),"Unknown noncombat Hans does not acquire guessed susceptibility");
                combatRings(f,combat,npc);flanking(f,combat);targetStatuses(f,combat);classicIncantations(f,combat,npc);
                spectralConnection(f,combat,npc);
                lifeTransfer(f,combat,npc); // Last: the final case deliberately exercises native death.
            }finally{Native950Conjures.onLogout(p);combat.detach(p);World.removeNative950Npc(npc);}
        }
    }
    private static void flanking(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat combat){
        Player p=f.player;combat.stop(p);Native950Conjures.onLogout(p);Native950Abilities.reset(p);p.setHitpoints(990);p.setNextWorldTile(null);p.getPrayer().closeAllPrayers();
        for(int slot=0;slot<p.getEquipment().getItems().getSize();slot++)p.getEquipment().getItems().set(slot,null);
        p.getEquipment().getItems().set(3,Native950InventionPerksAcceptance.augmented(55540,0,Native950InventionPerksAcceptance.perk(Native950InventionPerks.FLANKING,4)));p.getEquipment().getItems().set(5,new Item(55542));
        Native950FeatureState.put(p,8,new Native950ChargePack.Balance(true,Native950ChargePack.START).encode());
        NPC target=NPC.createNative950(12353,new WorldTile(3258,3235,0),1),other=NPC.createNative950(12353,new WorldTile(3258,3236,0),1),tank=NPC.createNative950(12353,new WorldTile(3258,3234,0),1);
        for(NPC n:new NPC[]{target,other,tank}){World.addNative950Npc(n);World.updateEntityRegion(n);}combat.register(target);combat.register(other);target.setHitpoints(50000);other.setHitpoints(50000);
        Ability soul=Native950NecromancyAbilityExpansion.ability(6);
        try{
            target.setNextFaceEntity(tank);p.setLocation(new WorldTile(3258,3233,0));World.updateEntityRegion(p);
            check(Native950InventionCombatPerks.flankingMultiplier(p,soul,target)==1,"Another actor tanking does not make an attacker standing in front Flanking");
            p.setLocation(new WorldTile(3259,3235,0));World.updateEntityRegion(p);
            check(Math.abs(Native950InventionCombatPerks.flankingMultiplier(p,soul,target)-2.6)<1e-12,"Powered Flanking4 applies at the target's side");
            Native950NecromancyAbilityExpansion.gainSouls(p,1);Native950Abilities.setAdrenaline(p,1000);check(combat.attack(p,target)==null,"Flanking Soul Strike encounter");
            Native950ActionBar.command(p,new String[]{"1","Soul Strike"});f.nativeButton(1430,66,-1,-1);f.drain();check(Native950OffensiveAbilities.pendingAbility(p)==soul,"Flanking Soul Strike queued by native input");target.setNextFaceEntity(tank);
            Native950OffensiveAbilities.Strike strike=Native950OffensiveAbilities.consume(p,target,Native950MeleeCombat.loadout(p),Native950NpcCombatCatalog.fromRunningCache(target.getId()),ROLLS);
            check(strike!=null&&Math.abs(strike.flankingMultiplier-2.6)<1e-12,"Accepted cast captures primary-only Flanking4 multiplier");
            int expected=Native950OffensiveAbilities.hit(strike.base,strike.chance,.5,.5,strike.critChance,strike.strength,135,165,1,strike.prayer,ROLLS.round(),0,strike.loadout.precise);
            check(strike.damage==expected,"Primary Soul Strike damage contains the Flanking bonus exactly once");
            p.getEquipment().getItems().set(3,new Item(55540));target.setNextFaceEntity(p);target.resetMasks();other.resetMasks();
            Native950NecromancyAbilityExpansion.afterStrike(p,target,strike,strike.damage,combat,ROLLS);
            int area=Native950OffensiveAbilities.hit(strike.base,strike.hitChance(combat,p,other),.5,.5,strike.critChance,strike.strength,90,110,1,strike.prayer/2.6,ROLLS.round(),0,strike.loadout.precise);
            check(!target.isStunned()&&!target.isFrozen(),"Flanking Soul Strike loses both stun and bind even after facing/equipment changes");
            check(50000-other.getHitpoints()==area,"Secondary Soul Strike does not inherit primary Flanking bonus");
        }finally{for(NPC n:new NPC[]{target,other,tank}){Native950NecromancyAbilityExpansion.resetNpc(n);World.removeNative950Npc(n);}combat.stop(p);Native950Abilities.reset(p);p.getEquipment().getItems().set(3,new Item(55540));p.setLocation(new WorldTile(3259,3235,0));World.updateEntityRegion(p);}
    }
    private static void spectralConnection(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat combat,NPC target){
        Player p=f.player;combat.stop(p);Native950Abilities.reset(p);Native950Conjures.onLogout(p);p.setHitpoints(990);p.setNextWorldTile(null);p.setLocation(new WorldTile(3259,3235,0));World.updateEntityRegion(p);
        Item saved=p.getEquipment().getItem(5);int prayer=p.getPrayer().getPrayerpoints();f.level(Skills.PRAYER,99);p.getPrayer().closeAllPrayers();p.getPrayer().setPrayerpoints(0);
        try{
            for(int id:new int[]{13744,23700,36453}){
                p.getEquipment().getItems().set(5,new Item(55542));check(Native950Conjures.conjure(p,Native950Conjures.SPIRITS.get(0)),"Spectral fixture conjures with a real conduit");
                Item shield=id==36453?Native950InventionPerksAcceptance.augmented(13744,0):new Item(id);Native950FeatureState.put(p,8,new Native950ChargePack.Balance(true,Native950ChargePack.START).encode());p.getEquipment().getItems().set(5,shield);
                check(Native950Conjures.maintainsConnection(p),"Charged Spectral connection remains active at zero Prayer: "+id);Native950Conjures.tick(p);check(Native950Conjures.active(p,0),"Actual spirit survives functional Spectral switch "+id);
                p.getEquipment().getItems().set(5,new Item(36454));check(!Native950Conjures.maintainsConnection(p),"Uncharged augmented Spectral cannot retain connection");Native950Conjures.tick(p);check(Native950Conjures.activeCount(p)==0,"Actual spirit is dismissed after uncharged Spectral switch");
            }
            p.getEquipment().getItems().set(5,new Item(55542));check(Native950Conjures.conjure(p,Native950Conjures.SPIRITS.get(0)),"Empty pack connection fixture");p.getEquipment().getItems().set(5,Native950InventionPerksAcceptance.augmented(13744,0));Native950FeatureState.put(p,8,new Native950ChargePack.Balance(true,0).encode());
            check(!Native950Conjures.maintainsConnection(p),"A powered item identity still loses connection when its universal charge pack is empty");Native950Conjures.tick(p);check(Native950Conjures.activeCount(p)==0,"Exhausting the pack dismisses the active spirit");
            for(int id:new int[]{13745,36454,13738}){p.getEquipment().getItems().set(5,new Item(id));check(!Native950Conjures.maintainsConnection(p),"Note, uncharged or nonSpectral shield cannot provide a connection: "+id);}
            Native950FeatureState.put(p,8,new Native950ChargePack.Balance(true,Native950ChargePack.START).encode());
            for(int id:new int[]{55211,55212,55332,55334}){
                p.getEquipment().getItems().set(5,new Item(55542));check(Native950Conjures.conjure(p,Native950Conjures.SPIRITS.get(0)),"Dragonfire shroud conjure setup");
                Item shield=id==55332?Native950InventionPerksAcceptance.augmented(55211,0):id==55334?Native950InventionPerksAcceptance.augmented(55212,0):new Item(id);p.getEquipment().getItems().set(5,shield);
                check(Native950Conjures.maintainsConnection(p),"Functional dragonfire shroud keeps connection in either ammo state: "+id);Native950Conjures.tick(p);check(Native950Conjures.active(p,0),"Actual spirit survives functional shroud switch "+id);Native950Conjures.onLogout(p);
            }
            for(int id:new int[]{55213,55333,55335}){p.getEquipment().getItems().set(5,new Item(id));check(!Native950Conjures.maintainsConnection(p),"Noted/divine-uncharged shroud cannot maintain connection: "+id);}
            p.getEquipment().getItems().set(5,Native950InventionPerksAcceptance.augmented(55212,0));Native950FeatureState.put(p,8,new Native950ChargePack.Balance(true,0).encode());check(!Native950Conjures.maintainsConnection(p),"Empty universal pack disables otherwise charged shroud identity");
        }finally{Native950Conjures.onLogout(p);p.getEquipment().getItems().set(5,saved);p.getPrayer().setPrayerpoints(prayer);Native950FeatureState.put(p,8,new Native950ChargePack.Balance(true,Native950ChargePack.START).encode());}
    }
    private static void combatRings(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat combat,NPC ignored){
        NPC target=NPC.createNative950(12353,new WorldTile(3258,3235,0),1);World.addNative950Npc(target);World.updateEntityRegion(target);combat.register(target);target.setHitpoints(50000);
        try {
        Player p=f.player;Native950CombatRings.verify();combat.stop(p);Native950Conjures.onLogout(p);Native950Abilities.reset(p);p.setHitpoints(990);p.setNextWorldTile(null);p.setLocation(new WorldTile(3259,3235,0));p.resetMasks();World.updateEntityRegion(p);p.getPrayer().closeAllPrayers();
        for(int slot=0;slot<p.getEquipment().getItems().getSize();slot++)p.getEquipment().getItems().set(slot,null);
        p.getEquipment().getItems().set(3,new Item(55540));p.getEquipment().getItems().set(5,new Item(55542));
        f.give(Native950CombatRings.HEROISM,2);f.run(2);f.button(Native950CombatRings.HEROISM,1);f.response(1189,20);f.response(1188,13);
        check(!Native950AbilityUnlocks.has(p,"enchantment_of_heroism")&&f.amount(Native950CombatRings.HEROISM)==2,"Declining native Heroism Imbue preserves items and progress");
        f.run(2);f.button(Native950CombatRings.HEROISM,1);f.response(1189,20);f.response(1188,8);
        check(Native950AbilityUnlocks.has(p,"enchantment_of_heroism")&&f.amount(Native950CombatRings.HEROISM)==1,"Native Heroism Imbue consumes exactly one item and persists its effect");
        f.run(2);f.button(Native950CombatRings.HEROISM,1);f.response(1189,20);check(f.amount(Native950CombatRings.HEROISM)==1,"Duplicate Heroism Imbue preserves the copy");
        p.getEquipment().getItems().set(12,new Item(Native950CombatRings.CHAMPION));Native950CombatRings.tick(p);
        for(int i=0;i<15;i++)step(f,combat,target);
        for(Ability a:new Ability[]{Native950MeleeAbilityExpansion.resolve(p,Native950AbilityBook.byRow(1,8)),Native950MeleeAbilityExpansion.SLAUGHTER,Native950MeleeAbilityExpansion.MASSACRE})
            Native950MeleeAbilityExpansion.afterStrike(p,target,new Native950OffensiveAbilities.Strike(a,0,-1,null,1000,1,1,0,99,null),0,combat,ROLLS);
        check(Native950MeleeAbilityExpansion.uniqueMeleeBleeds(target)==3&&Math.abs(Native950CombatRings.criticalDamage(p,target)-.045)<1e-12,"All three actual melee bleed lifecycles contribute unique Heroism bonuses");
        NPC secondary=NPC.createNative950(12353,new WorldTile(3258,3236,0),1);World.addNative950Npc(secondary);World.updateEntityRegion(secondary);combat.register(secondary);secondary.setHitpoints(50000);target.setHitpoints(50000);
        Native950MeleeCombat.Rolls rings=new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int m){return 0;}public double unit(){return .12;}public double round(){return 1;}};
        combat.rollsForTest(rings);
        try{
            Native950NecromancyAbilityExpansion.gainSouls(p,1);check(combat.attack(p,target)==null,"Champion Necromancy area encounter");Native950ActionBar.command(p,new String[]{"1","Soul Strike"});f.nativeButton(1430,66,-1,-1);f.drain();
            check(Native950OffensiveAbilities.pendingAbility(p)==Native950NecromancyAbilityExpansion.ability(6),"Soul Strike queued for target-specific Champion critical checks");
            for(int t=0;t<12&&Native950OffensiveAbilities.pending(p);t++){secondary.resetMasks();step(f,combat,target);}
            boolean primaryCritical=false,secondaryCritical=false;for(com.rs.game.Hit h:target.getNextHits())primaryCritical|=h.isCriticalHit();for(com.rs.game.Hit h:secondary.getNextHits())secondaryCritical|=h.isCriticalHit();
            check(primaryCritical,"Champion applies its critical chance to a Necromancy hit against a bleeding target");check(!secondary.getNextHits().isEmpty()&&!secondaryCritical,"Unbled secondary uses its own critical chance rather than inheriting primary Champion eligibility");
            combat.stop(p);Native950MeleeAbilityExpansion.clearDotsOn(p,target);check(Native950CombatRings.criticalChance(p,target)==0,"Boss-style bleed cleanse removes Champion eligibility immediately");
            p.getEquipment().getItems().set(12,new Item(Native950CombatRings.REAVER));Native950CombatRings.tick(p);check(Math.abs(Native950OffensiveAbilities.basicCritChance(p,Native950CombatStyles.NECROMANCY,target)-.15)<1e-12,"Reaver contributes five critical percentage points to the real Necromancy basic pipeline");
            Native950AbilityLoadout highAccuracy=combat.abilityLoadout(p,target);check(highAccuracy.chance==1,"Reaver permits100percent final chance when uncapped accuracy is sufficient");
        }finally{combat.rollsForTest(ROLLS);p.getEquipment().getItems().set(12,null);Native950CombatRings.tick(p);Native950Abilities.reset(p);World.removeNative950Npc(secondary);}
        }finally{combat.stop(f.player);World.removeNative950Npc(target);}
    }
    private static void targetStatuses(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat combat){
        Player p=f.player;Native950Abilities.reset(p);combat.stop(p);NPC n=NPC.createNative950(12353,new WorldTile(3258,3235,0),1);World.addNative950Npc(n);World.updateEntityRegion(n);combat.register(n);n.setHitpoints(50000);
        try{
            Native950TargetHud.attach(p);Native950TargetHud.bootstrap(p);Native950NecromancyAbilityExpansion.self(p,Native950NecromancyAbilityExpansion.ability(106));
            Native950NecromancyAbilityExpansion.afterStrike(p,n,new Native950OffensiveAbilities.Strike(Native950NecromancyAbilityExpansion.ability(10),100,-1,null,1000,1,1,0,99,null),100,combat,ROLLS);
            Native950NecromancyAbilityExpansion.haunt(p,n,1000);Native950TargetHud.select(p,n);
            check(p.getVarsManager().getBitValue(53245)==1&&p.getVarsManager().getBitValue(53246)==1&&p.getVarsManager().getBitValue(53247)==1,"Native target HUD publishes real Bloat, Haunted and Death Mark states");
            combat.tick+=8;Native950TargetHud.select(p,n);check(p.getVarsManager().getBitValue(53246)==0&&p.getVarsManager().getBitValue(53247)==1,"Haunted expiry clears only its own target status");
            for(int i=0;i<30;i++)Native950Abilities.tick(p);Native950TargetHud.select(p,n);check(p.getVarsManager().getBitValue(53245)==0,"Expired Bloat does not leave a stale target icon even before stale DOT removal");
            combat.tick+=1000;Native950TargetHud.select(p,n);check(p.getVarsManager().getBitValue(53247)==0,"Death Mark target icon checks the authoritative expiry");
            Native950TargetHud.select(p,null);check(p.getVarsManager().getBitValue(53245)==0&&p.getVarsManager().getBitValue(53246)==0&&p.getVarsManager().getBitValue(53247)==0,"Clearing the target leaves no Necromancy status bits");
        }finally{Native950NecromancyAbilityExpansion.resetNpc(n);Native950Abilities.reset(p);Native950TargetHud.reset(p);World.removeNative950Npc(n);}
    }
    private static void classicIncantations(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat combat,NPC target){
        Player p=f.player;combat.stop(p);Native950Conjures.onLogout(p);Native950Abilities.reset(p);p.setHitpoints(990);p.setNextWorldTile(null);
        p.getEquipment().getItems().set(3,new Item(55540));p.getEquipment().getItems().set(5,new Item(55542));Native950PowersUi.bootstrap(p);
        check(Native950ActionBar.selectMode(p,Native950ActionBar.MODE_CLASSIC),"Enter Classic combat for Incantations input");
        try{
            int spiritRunes=f.amount(55337),ecto=f.amount(55336);Native950ActionBar.command(p,new String[]{"1","Darkness"});
            f.nativeButton(1430,66,-1,-1);f.drain();check(f.amount(55337)==spiritRunes&&!Native950Abilities.globalBlocked(p),"Classic refuses an incantation from the action bar without spending");
            f.nativeButton(1219,1,107,-1);f.drain();check(f.amount(55337)==spiritRunes&&!Native950Abilities.globalBlocked(p),"Classic refuses the combined Necromancy panel without spending");
            p.getVarsManager().setVarBit(27169,1);f.nativeButton(1221,1,107,-1);f.drain();check(f.amount(55337)==spiritRunes&&!Native950Abilities.globalBlocked(p),"Classic Interface also refuses forged Incantations panel input");p.getVarsManager().setVarBit(27169,0);
            f.nativeButton(1221,1,107,-1);f.drain();check(f.amount(55337)==spiritRunes-40&&Native950Abilities.globalBlocked(p),"Classic accepts Darkness from the split Incantations panel");
            check(Native950BuffBar.shown(p,Native950BuffBar.DARKNESS)>0,"Classic Darkness publishes its native status timer");
            for(int t=0;t<3;t++)step(f,combat,target);
            int hp=target.getHitpoints();f.nativeButton(1221,1,2,-1);f.drain();check(!Native950OffensiveAbilities.pending(p)&&target.getHitpoints()==hp,"Forged ability row on the Incantations panel remains refused in Classic");
            check(!Native950Conjures.conjure(p,Native950Conjures.SPIRITS.get(0))&&!Native950Conjures.army(p),"Classic also refuses direct conjure and army menu paths");
            check(Native950Conjures.commandRefusal(p,0)!=null&&f.amount(55336)==ecto&&Native950Conjures.activeCount(p)==0,"Classic conjure refusals consume no ectoplasm or create spirits");
        }finally{check(Native950ActionBar.selectMode(p,Native950ActionBar.MODE_FULL_MANUAL),"Restore Full manual after Classic Incantations input");Native950Abilities.reset(p);}
    }
    private static void lifeTransfer(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat combat,NPC target){
        Player p=f.player;combat.stop(p);Native950Conjures.onLogout(p);Native950Abilities.reset(p);p.setHitpoints(990);p.resetMasks();
        p.getEquipment().getItems().set(3,new Item(55540));p.getEquipment().getItems().set(5,new Item(55542));
        for(int i=0;i<4;i++)check(Native950Conjures.conjure(p,Native950Conjures.SPIRITS.get(i)),"Life Transfer summons spirit "+i);
        java.util.List<NPC> spirits=new java.util.ArrayList<>();for(NPC n:World.getNPCs())if(n!=null&&Native950Conjures.isConjure(n))spirits.add(n);
        check(spirits.size()==4,"Four actual world spirits for duration display");
        int[] duration=new int[4],hp=new int[4];for(int i=0;i<4;i++){duration[i]=Native950Conjures.remaining(p,i);hp[i]=spirits.get(i).getHitpoints();spirits.get(i).resetMasks();}
        castLifeTransfer(f);check(p.getHitpoints()==990&&p.getNextHits().isEmpty(),"Life Transfer cast tick does not subtract HP or emit a hit");
        for(int i=0;i<4;i++)check(Native950Conjures.remaining(p,i)==duration[i],"Duration waits for delayed impact "+i);
        step(f,combat,target);check(p.getHitpoints()==495,"Life Transfer lands4950LP on the following tick");
        for(int i=0;i<4;i++){check(Native950Conjures.remaining(p,i)==duration[i]+34,"Spirit gains35ticks minus the elapsed tick "+i);check(spirits.get(i).getHitpoints()==hp[i],"Duration display leaves spirit HP unchanged "+i);durationMask(spirits.get(i),p.getIndex());}
        Native950AbilityUnlocks.setCounter(p,"necro_bone_shield",2);Native950Abilities.reset(p);p.setHitpoints(990);Native950Abilities.setAdrenaline(p,1000);
        Native950ActionBar.command(p,new String[]{"1","Barricade"});f.nativeButton(1430,66,-1,-1);f.drain();check(Native950DefensiveAbilities.effectRemaining(p,10)>0,"Real Bone Shield Barricade for Life Transfer");
        for(int t=0;t<3;t++)step(f,combat,target);p.setHitpoints(495);
        check(Native950NecromancyAbilityExpansion.refusal(p,Native950NecromancyAbilityExpansion.ability(102))!=null,"Barricade does not waive the survival admission requirement");
        p.setHitpoints(990);p.resetMasks();castLifeTransfer(f);step(f,combat,target);check(p.getHitpoints()==990&&p.getNextHits().size()==1&&p.getNextHits().get(0).getDamage()==0,"Barricade blocks the delayed self-hit while retaining the duration grant");
        resonance(f);p.setHitpoints(990);for(int t=0;t<3;t++)step(f,combat,target);p.resetMasks();castLifeTransfer(f);step(f,combat,target);
        check(p.getHitpoints()==495&&Native950DefensiveAbilities.resonance(p),"Life Transfer ignores and does not consume real Resonance");
        Native950Abilities.reset(p);p.setHitpoints(990);f.level(Skills.SUMMONING,99);f.give(Native950Hellhound.POUCH,1);
        check(Native950Familiars.summon(p,f.slot(Native950Hellhound.POUCH),Native950Familiars.profile(Native950Hellhound.POUCH))==null,"Life Transfer summons the actual cache-bound Hellhound");
        NPC familiar=Native950Familiars.activeNpc(p);Native950ArchaeologyState.Relics prior=Native950ArchaeologyState.relics(p);
        try{
            int familiarHp=familiar.getHitpoints();p.resetMasks();castLifeTransfer(f);step(f,combat,target);
            check(p.getHitpoints()==594&&familiar.getHitpoints()==familiarHp-99,"Hellhound transfers990LP and reduces the4950LP cost to3960LP");
            Native950ArchaeologyState.Relics ward=new Native950ArchaeologyState.Relics();ward.unlocked=1L<<5;ward.loadouts[0][0]=5;Native950ArchaeologyState.storeRelics(p,ward);
            Native950Abilities.reset(p);p.setHitpoints(800);familiarHp=familiar.getHitpoints();p.resetMasks();castLifeTransfer(f);step(f,combat,target);
            check(p.getHitpoints()==424&&familiar.getHitpoints()==familiarHp-94,"Life Transfer applies Death Ward once before Hellhound transfer");
        }finally{Native950ArchaeologyState.storeRelics(p,prior);Native950Familiars.dismiss(p,familiar);}
        Native950Abilities.reset(p);p.setHitpoints(990);p.resetMasks();castLifeTransfer(f);p.setHitpoints(400);step(f,combat,target);
        check(p.isDead()&&p.isLocked(),"Intervening damage lets the delayed cost kill through the native death lifecycle");
    }
    private static void castLifeTransfer(Native950ProductionUiAcceptance.Fixture f){Native950ActionBar.command(f.player,new String[]{"1","Life Transfer"});f.nativeButton(1430,66,-1,-1);f.drain();check(Native950Abilities.globalBlocked(f.player),"Encrypted action bar accepts Life Transfer");}
    private static void durationMask(NPC spirit,int viewer){Native950Hits.Snapshot snap=Native950Hits.fromRunningCache(spirit);check(snap.size()==1&&snap.refusals()==0,"Duration display uses verified hitmark496");
        byte[] wire=com.rs.network.protocol.modern950.Native950NpcMasks.maskBlock(new com.rs.network.protocol.modern950.Native950NpcMasks.Update().hits(snap.npcHits(viewer).toArray(new com.rs.network.protocol.modern950.Native950NpcMasks.Hit[0]),new com.rs.network.protocol.modern950.Native950NpcMasks.Hitbar[0]));
        check(java.util.Arrays.equals(wire,new byte[]{0,0,0x20,(byte)0xff,(byte)0x81,(byte)0xf0,21,0,0}),"Exact native496 notification transports21seconds rather than210LP");
    }
    private static void armourPassives(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat combat,NPC target){
        Player p=f.player;int[] slots={0,2,4,7,9,10};Item[] saved=new Item[slots.length];
        for(int i=0;i<slots.length;i++){saved[i]=p.getEquipment().getItem(slots[i]);p.getEquipment().getItems().set(slots[i],null);}
        combat.stop(p);Native950Abilities.reset(p);Native950Conjures.onLogout(p);Native950NecromancyArmour.verify();
        try{
            for(int tier=0;tier<3;tier++){
                int[] tank={55396,55410,55424},power={55438,55452,55466};double chance=.01+tier*.005;
                p.getEquipment().getItems().set(0,new Item(tank[tier]));
                check(Math.abs(Native950NecromancyArmour.chance(p,true)-chance)<1e-12,"Verified tank tier "+tier+" gives its exact single-piece dodge chance");
                check(Native950NecromancyArmour.chance(p,false)==0,"Tank armour does not supply Death Mark");
                p.getEquipment().getItems().set(0,new Item(power[tier]));
                check(Math.abs(Native950NecromancyArmour.chance(p,false)-chance)<1e-12,"Verified power tier "+tier+" gives its exact single-piece mark chance");
                check(Native950NecromancyArmour.chance(p,true)==0,"Power armour does not supply dodge");
            }
            p.getEquipment().getItems().set(0,new Item(55424));p.getEquipment().getItems().set(4,new Item(55420));p.getEquipment().getItems().set(7,new Item(55407));
            check(Math.abs(Native950NecromancyArmour.chance(p,true)-.045)<1e-12,"Mixed t90/t80/t70 augmented tank pieces add their own tiers");
            p.getEquipment().getItems().set(4,new Item(55422));check(Math.abs(Native950NecromancyArmour.chance(p,true)-.03)<1e-12,"Uncharged augmented armour retains its cache set ID but contributes no dodge");
            p.getEquipment().getItems().set(4,null);p.getEquipment().getItems().set(7,null);
            Native950NecromancyAbilityExpansion.self(p,Native950NecromancyAbilityExpansion.ability(107));
            check(Native950NecromancyAbilityExpansion.dodge(p,true,.2199)&&!Native950NecromancyAbilityExpansion.dodge(p,true,.22),"Darkness and t90 head produce a bounded22percent dodge chance");
            check(!Native950NecromancyAbilityExpansion.dodge(p,false,0),"Guaranteed-hit attacks remain ineligible even with a successful random roll");
            p.getEquipment().getItems().set(0,new Item(59932));check(Native950Conjures.firstNecromancerPieces(p)==1,"Misalionar death mask belongs to the cache Rasial set");
            for(int id:new int[]{59934,59936,59942}){p.getEquipment().getItems().set(0,new Item(id));check(Native950Conjures.firstNecromancerPieces(p)==2,"Veil Breach base/dyed head counts twice: "+id);}
            p.getEquipment().getItems().set(2,new Item(56414));check(Math.abs(Native950Conjures.basicMultiplier(p)-1.19)<1e-12,"Two-piece robe14percent and amulet5percent are additive");
            p.getEquipment().getItems().set(4,new Item(56448));p.getEquipment().getItems().set(7,new Item(55499));
            check(Native950Conjures.firstNecromancerPieces(p)==4&&Math.abs(Native950Conjures.durationMultiplier(p)-1.2)<1e-12,"Augmented/dyed armour joins Visage for four-piece duration threshold");
            check(Native950Conjures.conjure(p,Native950Conjures.SPIRITS.get(0)),"Four-piece duration snapshot conjure");int duration=Native950Conjures.remaining(p,0);
            check(duration==125,"Max Spirit Pact100ticks snapshots four-piece20percent and five materialisation ticks");
            p.getEquipment().getItems().set(4,null);p.getEquipment().getItems().set(7,null);check(Native950Conjures.remaining(p,0)==duration,"Removing duration armour leaves the summoned duration snapshot intact");
            check(Math.abs(Native950Conjures.basicMultiplier(p)-1.19)<1e-12,"Basic damage bonus reflects equipment removal dynamically");
            p.getEquipment().getItems().set(0,new Item(59935));check(Native950Conjures.firstNecromancerPieces(p)==0,"A noted Visage cannot supply worn set pieces");
            p.getEquipment().getItems().set(2,new Item(56415));check(Native950Conjures.basicMultiplier(p)==1,"A noted raising amulet cannot supply its passive");
            Native950Conjures.onLogout(p);Native950Abilities.reset(p);p.getEquipment().getItems().set(0,new Item(55466));p.getEquipment().getItems().set(2,null);
            final Native950MeleeCombat.Rolls proc=new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int m){return 0;}public double unit(){return 0;}};
            dodgeIncoming(f,combat,target,proc);
            // Detaching the temporary boss also unregisters its Fighter. Re-admit the
            // ordinary target before testing Death Mark through the real damage core.
            combat.register(target,target.getNative950CombatProfile());check(combat.supports(target),"Deathdealer target is registered after temporary boss cleanup");
            target.setHitpoints(50000);Native950NecromancyAbilityExpansion.resetNpc(target);
            Native950NecromancyAbilityExpansion.afterBasicAttack(p,target,1,combat,proc);
            target.setHitpoints(1);Native950NecromancyAbilityExpansion.onDamage(p,target,1,combat,Native950CombatStyles.MELEE);check(target.getHitpoints()==1,"Deathdealer mark is not executed by melee damage");
            Native950NecromancyAbilityExpansion.onDamage(p,target,1,combat,Native950CombatStyles.NECROMANCY);check(target.getHitpoints()==0,"A damaging Necromancy basic applies Deathdealer mark without Invoke Death");
            target.setHitpoints(50000);Native950NecromancyAbilityExpansion.resetNpc(target);Native950NecromancyAbilityExpansion.afterBasicAttack(p,target,0,combat,proc);
            target.setHitpoints(1);Native950NecromancyAbilityExpansion.onDamage(p,target,1,combat,Native950CombatStyles.NECROMANCY);check(target.getHitpoints()==1,"A zero-damage basic does not roll Deathdealer");
        }finally{Native950Conjures.onLogout(p);Native950NecromancyAbilityExpansion.resetNpc(target);target.setHitpoints(50000);for(int i=0;i<slots.length;i++)p.getEquipment().getItems().set(slots[i],saved[i]);Native950Abilities.reset(p);}
    }
    private static void dodgeIncoming(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat combat,NPC npc,Native950MeleeCombat.Rolls proc){
        Player p=f.player;Item head=p.getEquipment().getItem(0),off=p.getEquipment().getItem(5);
        combat.rollsForTest(proc);p.getEquipment().getItems().set(0,new Item(55424));p.getEquipment().getItems().set(5,new Item(1173));p.getPrayer().closeAllPrayers();npc.setHitpoints(50000);
        try{
            resonance(f);p.setHitpoints(500);p.resetMasks();
            check(combat.scriptedNpcHit(npc,p,100,Native950CombatStyles.MELEE,true,com.rs.game.Hit.HitLook.MELEE_DAMAGE,true,true)==0,"An accuracy-checked ordinary strike can dodge");
            check(p.getHitpoints()==500&&Native950DefensiveAbilities.resonance(p),"Ordinary dodge preserves Resonance without healing or damage");dodgeMask(p);
            p.resetMasks();combat.scriptedNpcHit(npc,p,100,Native950CombatStyles.MELEE,true,com.rs.game.Hit.HitLook.MELEE_DAMAGE,true);
            check(!Native950DefensiveAbilities.resonance(p)&&p.getHitpoints()>500,"A guaranteed script bypasses dodge and consumes Resonance normally");
            resonance(f);p.setHitpoints(500);p.resetMasks();Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(0));
            Native950BossFight boss=combat.attachEncounter(npc,new Native950NpcCombatProfile(12353,1,2,50000,8,8,0,5,3,63,-1,-1,-1,0,0),new Native950BossEncounter(){},null);
            Native950BossAttack attack=Native950BossAttack.of(Native950BossAttack.Type.MELEE).name("verified dodge ordering").range(1000,1000).accuracy(Native950BossAttack.Accuracy.ROLL).accuracyValue(1000).build();
            Native950BossFight.Result result=Native950BossDamage.hit(boss,p,attack);
            check(result.applied()&&result.missed()&&p.getHitpoints()==500&&Native950DefensiveAbilities.resonance(p),"Boss accuracy roll dodges before consuming Resonance");dodgeMask(p);
        }finally{Native950BossRandom.overrideForTests(null);Native950BossCombat.detach(npc);combat.rollsForTest(ROLLS);Native950Abilities.reset(p);p.getEquipment().getItems().set(0,head);p.getEquipment().getItems().set(5,off);p.setHitpoints(990);}
    }
    private static void resonance(Native950ProductionUiAcceptance.Fixture f){
        Native950Abilities.reset(f.player);Native950Abilities.setAdrenaline(f.player,1000);Native950ActionBar.command(f.player,new String[]{"1","resonance"});f.nativeButton(1430,66,-1,-1);f.drain();check(Native950DefensiveAbilities.resonance(f.player),"Encrypted action bar activates real Resonance for dodge ordering");
    }
    private static void dodgeMask(Player p){
        Native950Hits.Snapshot snapshot=Native950Hits.fromRunningCache(p);check(snapshot.size()==1&&snapshot.refusals()==0,"A dodge admits one verified cache hitmark");
        byte[] own=com.rs.network.protocol.modern950.Native950PlayerMasks.encode(com.rs.network.protocol.modern950.Native950PlayerMasks.builder().hits(snapshot.playerHits(p.getIndex()),java.util.Collections.emptyList()).build());
        byte[] other=com.rs.network.protocol.modern950.Native950PlayerMasks.encode(com.rs.network.protocol.modern950.Native950PlayerMasks.builder().hits(snapshot.playerHits(-1),java.util.Collections.emptyList()).build());
        check(java.util.Arrays.equals(own,new byte[]{0x40,(byte)0x81,(byte)0x80,(byte)0x8d,0,0,0})&&java.util.Arrays.equals(other,new byte[]{0x40,(byte)0x81,(byte)0x80,(byte)0x9e,0,0,0}),"Literal own141/other158 Dodged wrappers encode before generic zero-damage hitsplats");
    }
    private static void basicThreadsSnapshot(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat combat){
        Player p=f.player;combat.stop(p);Native950Abilities.reset(p);p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetMasks();
        NPC primary=NPC.createNative950(12353,new WorldTile(3258,3235,0),1),secondary=NPC.createNative950(12353,new WorldTile(3258,3236,0),1);
        World.addNative950Npc(primary);World.updateEntityRegion(primary);World.addNative950Npc(secondary);World.updateEntityRegion(secondary);
        Native950NpcCombatProfile easy=new Native950NpcCombatProfile(12353,1,2,50000,8,8,0,5,3,63,-1,-1,-1,0,0);
        Native950NpcCombatProfile hard=new Native950NpcCombatProfile(12353,1,200,50000,99,120,0,5,3,63,-1,-1,-1,0,0,"basic threads accuracy",false,false,false,0,15000,0,0,-1,null);
        try{
            Native950BossFight boss=combat.attachEncounter(primary,easy,new Native950BossEncounter(){},null);boss.setDefences(Native950BossDefences.builder().hardCap(100).build());combat.register(secondary,hard);
            Native950AbilityLoadout secondaryLoad=combat.abilityLoadout(p,secondary);check(secondaryLoad.chance>0&&secondaryLoad.chance<1,"Basic Threads secondary has its own reduced accuracy");
            Native950NecromancyAbilityExpansion.self(p,Native950NecromancyAbilityExpansion.ability(105));check(combat.attack(p,primary)==null,"Capped basic Threads encounter");
            int basicCount=Native950Abilities.basicAttacks(p);
            for(int tick=0;tick<6&&primary.getHitpoints()==50000;tick++)step(f,combat,primary);
            int expected=Native950OffensiveAbilities.hit(secondaryLoad.base,secondaryLoad.chance,.5,.5,.1,secondaryLoad.critLevel,90,110,1,secondaryLoad.prayer,ROLLS.round());
            check(primary.getHitpoints()==49990,"Real basic primary is capped at100LP");
            check(50000-secondary.getHitpoints()==expected&&expected>10,"Real basic Threads rerolls raw snapshot with secondary accuracy instead of copying primary cap");
            check(Native950Abilities.basicAttacks(p)==basicCount+1,"Threads secondaries do not duplicate basic adrenaline activation");
        }finally{combat.stop(p);Native950BossCombat.detach(primary);World.removeNative950Npc(primary);World.removeNative950Npc(secondary);}
    }
    private static void secondaryAccuracy(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat combat,NPC target){
        Player p=f.player;combat.stop(p);Native950Abilities.reset(p);target.setHitpoints(50000);p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetMasks();
        NPC armoured=NPC.createNative950(12353,new WorldTile(3258,3236,0),1);World.addNative950Npc(armoured);World.updateEntityRegion(armoured);
        Native950NpcCombatProfile profile=new Native950NpcCombatProfile(12353,1,200,50000,99,120,0,5,3,63,-1,-1,-1,0,0,"secondary accuracy",false,false,false,0,15000,0,0,-1,null);
        try{
            combat.register(armoured,profile);check(combat.attack(p,target)==null,"Secondary accuracy encounter");
            double chance=combat.abilityLoadout(p,armoured).chance;check(chance>0&&chance<1,"Secondary fixture has less than full damage potential");
            Native950NecromancyAbilityExpansion.self(p,Native950NecromancyAbilityExpansion.ability(105));
            Ability touch=Native950NecromancyAbilityExpansion.ability(2);
            Native950OffensiveAbilities.Strike strike=new Native950OffensiveAbilities.Strike(touch,100,-1,null,1000,1,1,0,120,null);
            int before=armoured.getHitpoints();Native950NecromancyAbilityExpansion.afterStrike(p,target,strike,100,combat,ROLLS);
            int expected=Native950OffensiveAbilities.hit(1000,chance,.5,.5,0,120,90,110,1,1,ROLLS.round());
            check(before-armoured.getHitpoints()==expected&&expected<100,"Threads secondary uses its own armour instead of primary accuracy");
            check(has(armoured,7860),"Threaded Touch of Death emits verified impact7860 on secondary target");
        }finally{combat.stop(p);World.removeNative950Npc(armoured);}
    }
    private static void weaponSpecials(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat combat,NPC target){
        Player p=f.player;int[] weapons={55540,55480,59354};
        for(int i=0;i<weapons.length;i++){
            combat.stop(p);Native950Abilities.reset(p);Native950Conjures.dismissAll(p);p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetMasks();target.resetMasks();target.setHitpoints(50000);
            p.getEquipment().getItems().set(3,new Item(weapons[i]));p.getEquipment().getItems().set(5,new Item(55482));
            Ability special=Native950NecromancyWeaponSpecials.abilityForRow(201+i);check(Native950NecromancyWeaponSpecials.selected(p)==special,"Cache item selects "+special.name);
            Native950NecromancyAbilityExpansion.gainNecrosis(p,12);Native950NecromancyAbilityExpansion.gainSouls(p,5);Native950Abilities.setAdrenaline(p,1000);
            check(combat.attack(p,target)==null,"Special encounter "+special.name);f.output.clear();f.nativeButton(1430,57,-1,-1);f.drain();
            check(Native950OffensiveAbilities.pendingAbility(p)==special,"Encrypted native special meter queues "+special.name);
            for(int t=0;t<12&&Native950OffensiveAbilities.pending(p);t++)step(f,combat,target);
            check(!Native950OffensiveAbilities.pending(p)&&target.getHitpoints()<50000,"Shared combat pipeline lands "+special.name);
            check(Native950Abilities.adrenaline(p)==1000-special.cost,"Special consumes exact adrenaline "+special.name);
            check(Native950OffensiveAbilities.remaining(p,special)==special.cooldown,"Special has its own cooldown "+special.name);
            check(Native950BuffBar.shown(p,special.struct)==special.cooldown,"Native cooldown debuff for "+special.name);
            if(i==0){check(Native950NecromancyAbilityExpansion.necrosis(p)==0,"Death Grasp consumes all twelve Necrosis stacks");check(target.isStunned(),"Death Grasp applies stun");}
            if(i==1){
                check(Native950NecromancyWeaponEffects.spark(p)==5,"Death Essence immediately readies Death Spark");check(Native950BuffBar.shown(p,Native950BuffBar.DEATH_ESSENCE)==50,"Death Essence native buff timer");
                check(Native950NecromancyWeaponEffects.beforeBasicDamage(p,Native950CombatStyles.NECROMANCY)==2,"Readied Death Essence basic doubles damage");
                Native950NecromancyAbilityExpansion.activated(p,Native950NecromancyAbilityExpansion.ability(2),target);check(Native950NecromancyWeaponEffects.spark(p)==5,"Touch of Death readies Death Spark during Death Essence");
                p.getEquipment().getItems().set(3,new Item(55480));Native950NecromancyWeaponEffects.tick(p);check(Native950BuffBar.shown(p,Native950BuffBar.DEATH_ESSENCE)<0,"Even identical Omni guard replacement ends Death Essence");
            }
            if(i==2){
                check(Native950NecromancyAbilityExpansion.souls(p)==0,"Soul Crush consumes all five residual souls");check(Native950NecromancyWeaponEffects.reave(p)==4,"Soul Crush immediately readies Soul Reave");check(Native950BuffBar.shown(p,Native950BuffBar.SOUL_CRUSH)==50,"Soul Crush native buff timer");
                Native950NecromancyWeaponEffects.beforeBasicDamage(p,Native950CombatStyles.NECROMANCY);Native950NecromancyAbilityExpansion.activated(p,Native950NecromancyAbilityExpansion.ability(5),target);check(Native950NecromancyWeaponEffects.reave(p)==4,"Soul Sap readies Soul Reave during Soul Crush");
                p.getEquipment().getItems().set(3,new Item(59354));Native950NecromancyWeaponEffects.tick(p);check(Native950BuffBar.shown(p,Native950BuffBar.SOUL_CRUSH)<0,"Even identical Devourer guard replacement ends Soul Crush");
            }
        }
        p.getEquipment().getItems().set(3,new Item(55530));check(Native950NecromancyWeaponSpecials.selected(p)==null,"Uncharged Death guard cannot use special");
        p.getEquipment().getItems().set(3,null);check(Native950NecromancyWeaponSpecials.selected(p)==null,"Unarmed special lookup is safe");
        p.getEquipment().getItems().set(3,new Item(55540));p.getEquipment().getItems().set(5,new Item(55542));combat.stop(p);
    }
    private static void loadoutAccuracy(Native950ProductionUiAcceptance.Fixture f){
        Player p=f.player;Native950Abilities.reset(p);p.getEquipment().getItems().set(3,new Item(55540));p.getEquipment().getItems().set(5,new Item(55542));
        Native950NpcCombatProfile profile=new Native950NpcCombatProfile(12353,1,200,50000,99,120,0,5,3,63,-1,-1,-1,0,0,"armour diagnostic",false,false,false,0,15000,0,0,-1,null);
        p.getEquipment().getItems().set(4,null);Native950AbilityLoadout bare=Native950AbilityLoadout.of(p,Native950MeleeCombat.loadout(p),profile);
        check(bare!=null&&bare.dualWield,"Necromancy loadout includes conduit tier as the off hand");
        p.getEquipment().getItems().set(4,new Item(45543));Native950AbilityLoadout melee=Native950AbilityLoadout.of(p,Native950MeleeCombat.loadout(p),profile);
        check(melee.chance<bare.chance,"Melee tank body penalises Necromancy accuracy");
        p.getEquipment().getItems().set(4,new Item(55348));Native950AbilityLoadout necro=Native950AbilityLoadout.of(p,Native950MeleeCombat.loadout(p),profile);
        check(Math.abs(necro.chance-bare.chance)<1e-9,"Own-style Necromancy body has no wrong-style accuracy penalty");
        p.getEquipment().getItems().set(4,new Item(37064));Native950AbilityLoadout hybrid=Native950AbilityLoadout.of(p,Native950MeleeCombat.loadout(p),profile);
        check(Math.abs(hybrid.chance-bare.chance)<1e-9,"Hybrid Sliske body has no Necromancy accuracy penalty");p.getEquipment().getItems().set(4,null);
        double conjureBare=Native950Conjures.abilityDamage(p);p.getEquipment().getItems().set(4,new Item(55490));
        Native950AbilityLoadout rasial=Native950AbilityLoadout.of(p,Native950MeleeCombat.loadout(p),profile);
        // Param8881=356 matches the live Wiki's35.6 bonus: floor35.6 main+floor17.8 off.
        check(Math.abs(rasial.base-bare.base-52)<1e-9,"Rasial robe top contributes its35.6 Necromancy power bonus to player ability damage");
        check(Math.abs(Native950Conjures.abilityDamage(p)-conjureBare-52)<1e-9,"Rasial robe top contributes the same35.6 bonus to conjure snapshot");p.getEquipment().getItems().set(4,null);
    }
    private static void weaponPassives(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat combat,NPC target){
        Player p=f.player;combat.stop(p);Native950Conjures.dismissAll(p);Native950Abilities.reset(p);target.setHitpoints(50000);
        p.getEquipment().getItems().set(3,new Item(55480));
        for(int attack=1;attack<=6;attack++){
            check(Native950NecromancyWeaponEffects.beforeBasicDamage(p,Native950CombatStyles.NECROMANCY)==(attack==6?2:1),"Cache Omni guard empowers exactly sixth basic "+attack);
            check(p.getVarsManager().getValue(11085)==attack%6,"Death Spark publishes native raw stack counter "+attack);
            check((Native950BuffBar.shown(p,Native950BuffBar.DEATH_SPARK)==0)==(attack<6),"Death Spark status visibility "+attack);
        }
        Native950NecromancyWeaponEffects.beforeBasicDamage(p,Native950CombatStyles.NECROMANCY);p.getEquipment().getItems().set(3,new Item(55480));
        check(Native950NecromancyWeaponEffects.spark(p)==0,"Different Omni guard instance clears Death Spark");
        p.getEquipment().getItems().set(3,new Item(55486));for(int i=0;i<6;i++)check(Native950NecromancyWeaponEffects.beforeBasicDamage(p,Native950CombatStyles.NECROMANCY)==1,"Uncharged Omni guard cannot generate Death Spark");
        p.getEquipment().getItems().set(3,new Item(59354));
        for(int attack=1;attack<=4;attack++){Native950NecromancyWeaponEffects.beforeBasicDamage(p,Native950CombatStyles.NECROMANCY);Native950NecromancyWeaponEffects.afterBasicHit(p,100);}
        check(Native950NecromancyAbilityExpansion.souls(p)==0,"Devourer guard readies after four casts without an early soul");
        Native950NecromancyWeaponEffects.beforeBasicDamage(p,Native950CombatStyles.NECROMANCY);Native950NecromancyWeaponEffects.afterBasicHit(p,0);
        check(Native950NecromancyAbilityExpansion.souls(p)==0,"Soul Reave requires damage on its empowered hit");
        Native950NecromancyWeaponEffects.afterBasicHit(p,100);Native950NecromancyWeaponEffects.afterBasicHit(p,100);
        check(Native950NecromancyAbilityExpansion.souls(p)==2,"Soul Reave gives one soul per damaged Threads target");
        p.getEquipment().getItems().set(13,new Item(59360));Native950NecromancyWeaponEffects.equipmentChanged(p);
        for(int i=0;i<14;i++)Native950Abilities.tick(p);check(!Native950NecromancyWeaponEffects.nexusReady(p),"Devourer nexus not ready before nine seconds");
        Native950Abilities.tick(p);check(Native950NecromancyWeaponEffects.nexusReady(p),"Devourer nexus ready after fifteen ticks");
        long epoch=Native950NecromancyWeaponEffects.nexusEpoch(p);Native950NecromancyAbilityExpansion.haunt(p,target,1000,true,epoch);
        check(Native950NecromancyAbilityExpansion.haunted(p,target,100)==115,"Haunting Vigour increases Haunted to fifteen percent");
        check(Native950NecromancyAbilityExpansion.haunted(p,target,1000)==1030,"Haunting Vigour caps bonus at thirty percent of snapshotted ability damage");
        Item nexus=p.getEquipment().getItem(13);p.getEquipment().getItems().set(13,null);Native950NecromancyWeaponEffects.equipmentChanged(p);p.getEquipment().getItems().set(13,nexus);
        check(Native950NecromancyAbilityExpansion.haunted(p,target,100)==110,"Removing and re-equipping nexus permanently removes an existing ghost's bonus");
        Native950AbilityUnlocks.setCounter(p,"necro_bone_shield",2);Native950NecromancyAbilityExpansion.reset(p);
        p.getEquipment().getItems().set(13,new Item(56143));Native950NecromancyWeaponEffects.equipmentChanged(p);
        check(Native950NecromancyAbilityExpansion.boneShieldTier(p)==60,"Zemouregal nexus grants no instantaneous Greater Bone Shield bonus");
        for(int i=0;i<14;i++)Native950Abilities.tick(p);check(Native950NecromancyAbilityExpansion.boneShieldTier(p)==60,"Fortified Bones is still warming at tick14");
        Native950Abilities.tick(p);check(Native950NecromancyAbilityExpansion.boneShieldTier(p)==75,"Fortified Bones adds15tiers at exactly15ticks");
        p.getEquipment().getItems().set(13,new Item(56143));check(Native950NecromancyAbilityExpansion.boneShieldTier(p)==60,"Identical replacement nexus starts a new warmup");
        for(int i=0;i<15;i++)Native950Abilities.tick(p);check(Native950NecromancyAbilityExpansion.boneShieldTier(p)==75,"Replacement completes its own warmup");
        Item fortified=p.getEquipment().getItem(13);fortified.setAmount(2);check(Native950NecromancyAbilityExpansion.boneShieldTier(p)==60,"Invalid equipped quantity cannot grant Fortified Bones");
        fortified.setAmount(1);check(Native950NecromancyAbilityExpansion.boneShieldTier(p)==60,"Correcting quantity does not retain the old warmup");
        for(int i=0;i<15;i++)Native950Abilities.tick(p);fortified.setId(59360);check(Native950NecromancyAbilityExpansion.boneShieldTier(p)==60,"In-place change to Devourer nexus removes the Fortified Bones bonus");
        for(int i=0;i<15;i++)Native950Abilities.tick(p);check(Native950NecromancyWeaponEffects.nexusReady(p)&&Native950NecromancyAbilityExpansion.boneShieldTier(p)==60,"Haunting Vigour has its own warmup and does not inherit Fortified Bones");
        Native950AbilityUnlocks.setCounter(p,"necro_bone_shield",1);Native950NecromancyAbilityExpansion.reset(p);p.getEquipment().getItems().set(13,new Item(56143));Native950NecromancyWeaponEffects.equipmentChanged(p);
        for(int i=0;i<15;i++)Native950Abilities.tick(p);check(Native950NecromancyAbilityExpansion.boneShieldTier(p)==45,"Lesser Bone Shield receives the same15tier passive");
        Native950AbilityUnlocks.setCounter(p,"necro_bone_shield",0);Native950NecromancyAbilityExpansion.reset(p);check(Native950NecromancyAbilityExpansion.boneShieldTier(p)==0,"Fortified Bones does not activate Bone Shield by itself");
        p.getEquipment().getItems().set(13,null);p.getEquipment().getItems().set(3,new Item(55540));Native950NecromancyAbilityExpansion.resetNpc(target);
    }
    private static void scytheVisuals(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat combat,NPC target){
        Player p=f.player;combat.stop(p);Native950Conjures.dismissAll(p);Native950Abilities.reset(p);target.setHitpoints(50000);
        p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetMasks();
        check(combat.attack(p,target)==null,"Scythe visual encounter");Native950ActionBar.command(p,new String[]{"1","Spectral Scythe"});
        for(int stage=1;stage<=3;stage++){
            while(Native950Abilities.globalBlocked(p))Native950Abilities.tick(p);
            p.resetMasks();target.resetMasks();Native950Abilities.setAdrenaline(p,1000);f.nativeButton(1430,66,-1,-1);f.drain();
            check(Native950OffensiveAbilities.pending(p),"Queue Spectral Scythe stage"+stage);
            for(int i=0;i<12&&Native950OffensiveAbilities.pending(p);i++)step(f,combat,target);
            check(!Native950OffensiveAbilities.pending(p),"Consume Spectral Scythe stage"+stage);
            check(p.getNextAnimation()!=null&&p.getNextAnimation().getIds()[0]==35487+stage*2,"Scythe stage"+stage+" body sequence snapshot");
            check(has(p,7892+stage),"Scythe stage"+stage+" cast graphic snapshot");
        }
        combat.stop(p);
    }
    private static boolean has(com.rs.game.Entity actor,int id){for(com.rs.game.Graphics g:new com.rs.game.Graphics[]{actor.getNextGraphics1(),actor.getNextGraphics2(),actor.getNextGraphics3(),actor.getNextGraphics4()})if(g!=null&&g.getId()==id)return true;return false;}
    private static void conjureTimings(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat combat,NPC target){
        Player p=f.player;combat.stop(p);Native950Conjures.dismissAll(p);Native950Abilities.reset(p);target.setHitpoints(50000);
        p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetMasks();
        check(combat.attack(p,target)==null,"Skeleton timing encounter");check(Native950Conjures.conjure(p,Native950Conjures.SPIRITS.get(0)),"Skeleton timing conjure");
        for(int tick=1;tick<=6;tick++)check(conjureStep(p,combat,target)==0,"Skeleton materialisation tick "+tick);
        p.resetMasks();Native950ActionBar.command(p,new String[]{"1","Conjure Skeleton Warrior"});f.nativeButton(1430,66,-1,-1);f.drain();
        check(Native950Abilities.globalBlocked(p),"Skeleton command becomes available tick6 through encrypted input");
        check(p.getNextAnimation()==null&&!has(p,7899),"Command struct does not repeat the player's conjuring animation or graphic");
        for(int tick=7;tick<=19;tick++){
            int damage=conjureStep(p,combat,target);check((damage>0)==(tick!=18),"Skeleton preserves normal tick7, rapid8..17, normal19: tick"+tick);
        }
        combat.stop(p);Native950Conjures.dismissAll(p);Native950Abilities.reset(p);target.setHitpoints(50000);
        check(combat.attack(p,target)==null,"Ghost timing encounter");check(Native950Conjures.conjure(p,Native950Conjures.SPIRITS.get(2)),"Ghost timing conjure");
        for(int tick=1;tick<=5;tick++)check(conjureStep(p,combat,target)==0,"Ghost materialisation tick "+tick);
        check(conjureStep(p,combat,target)>0,"Ghost first hit tick6");
        combat.stop(p);Native950Conjures.dismissAll(p);Native950Abilities.reset(p);target.setHitpoints(50000);
        check(Native950Conjures.conjure(p,Native950Conjures.SPIRITS.get(3)),"Phantom timing conjure");
        for(int tick=1;tick<=6;tick++)conjureStep(p,combat,target);
        check(Native950Conjures.command(p,3),"Phantom command can wait for a target");
        for(int tick=1;tick<=3;tick++)check(conjureStep(p,combat,target)==0,"Phantom waiting without a target");
        check(combat.attack(p,target)==null,"Phantom acquires new target during wait");
        // The next tick acquires the target and starts the four-tick shield-blast wind-up.
        for(int tick=0;tick<4;tick++)check(conjureStep(p,combat,target)==0,"Phantom does not hit before four-tick wind-up");
        check(conjureStep(p,combat,target)>0,"Phantom shield blast lands four ticks after target acquisition");
        Native950Conjures.dismissAll(p);combat.stop(p);
    }
    private static int conjureStep(Player p,Native950MeleeCombat combat,NPC target){
        p.resetMasks();target.resetMasks();Native950Abilities.tick(p);int before=target.getHitpoints();Native950Conjures.tick(p);return before-target.getHitpoints();
    }
    private static void step(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n){f.player.resetMasks();n.resetMasks();Native950Abilities.tick(f.player);c.beforeMovement();c.afterMovement();Native950Conjures.tick(f.player);f.drain();}
}
