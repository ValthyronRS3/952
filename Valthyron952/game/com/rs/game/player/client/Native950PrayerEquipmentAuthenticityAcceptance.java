package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.ChargesManagerNew.ChargesData;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Prayer;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Real cache identities and prayer state changes, health-cap lifecycle, incoming mitigation and outgoing healing. */
public final class Native950PrayerEquipmentAuthenticityAcceptance {
    private static int checks;
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;System.out.println("ok "+checks+" "+why);}
    private static final class Rolls implements Native950MeleeCombat.Rolls {
        double unit;
        public boolean accurate(long a,long d){return true;}public int damage(int maximum){return 0;}
        public double unit(){return unit;}public double round(){return 1;}
    }
    public static void main(String[] args)throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);
        System.out.println("PASS Native950PrayerEquipmentAuthenticityAcceptance "+checks+" checks");System.exit(0);
    }
    private static void run() {
        Native950PrayerCombatEquipment.verify();
        try(Native950ProductionUiAcceptance.Fixture fixture=new Native950ProductionUiAcceptance.Fixture()) {
            Player p=fixture.player;
            for(int skill:new int[]{Skills.ATTACK,Skills.STRENGTH,Skills.DEFENCE,Skills.HITPOINTS,Skills.PRAYER,Skills.RANGE,Skills.MAGIC,28})fixture.level(skill,99);
            p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(1277));
            p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,null);
            p.getEquipment().getItems().set(Equipment.SLOT_AMULET,null);
            fortitude(p);
            Rolls rolls=new Rolls();Native950MeleeCombat combat=new Native950MeleeCombat(Thread.currentThread(),rolls,new Native950MeleeCombat.Rewards(){public void hit(Player p,NPC n,int damage){}public void death(NPC n,Player p){}});
            NPC target=NPC.createNative950(12353,new WorldTile(3258,3235,0),1);World.addNative950Npc(target);World.updateEntityRegion(target);
            try {
                p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetWalkSteps();World.updateEntityRegion(p);combat.attach(p);
                // ProductionUi's fixture has no combat owner and never attaches combat HUD state.
                Native950Abilities.attach(p);Native950Abilities.bootstrap(p);
                check(Native950BuffBar.mounted(p),"native combat HUD attached and mounted for the production-only fixture");
                Native950BossFight fight=combat.attachEncounter(target,new Native950NpcCombatProfile(12353,1,126,10000,1,99,0,10,3,3,-1,-1,-1,0,0,"Prayer equipment target",false,false,false,3,1000,0,1,-1,new int[]{50,50,50,50},0,1,false),new Native950BossEncounter(){},null);
                check(combat.attack(p,target)==null,"select admitted encounter target");
                p.getPrayer().closeAllPrayers();
                for(int defence:new int[]{1,50,99}) {
                    fixture.level(Skills.DEFENCE,defence);
                    int expected=(int)Math.floor(1000*(1-defence*.001));
                    for(int style=0;style<4;style++)check(Native950DefensiveAbilities.ordinary(p,target,1000,style,false)==expected,"ordinary typed damage honours base Defence "+defence+" style"+style);
                    check(Native950DefensiveAbilities.ordinary(p,target,1000,-1,false)==1000,"typeless damage ignores Defence "+defence);
                }
                fixture.level(Skills.DEFENCE,99);
                prayer(p,false,13);
                check(Native950CombatPrayer.incoming(p,0,100)==50,"ordinary protection without jewellery blocks half");
                int[] active={31875,31877,41963,41964,50465,50467,50471,50472,51051,51053,51055,51057,51059,51061,51063,51065,51067,51069,51071,51073,51075,51077};
                for(int id:active){equip(p,id);check(Native950CombatPrayer.incoming(p,0,100)==40,"charged neckwear improves protection to60percent: "+id);}
                for(int id:new int[]{31876,35380,41965,50466,50468,50473,51052,51054,51056,51058,51060,51062,51064,51066,51068,51070,51072,51074,51076,51078}){equip(p,id);check(Native950CombatPrayer.incoming(p,0,100)==50,"noted/broken neckwear has no protection effect: "+id);}
                Item exhausted=new Item(31877);exhausted.setChargesData(new ChargesData(31875,31877,35380,100000,0));p.getEquipment().getItems().set(Equipment.SLOT_AMULET,exhausted);
                check(Native950CombatPrayer.incoming(p,0,100)==50,"zero persisted charges disable passive before broken morph");exhausted.getChargesData().setChargesLeft(1);
                check(Native950CombatPrayer.incoming(p,0,100)==40,"one remaining persisted charge retains passive");
                equip(p,31875);check(Native950CombatPrayer.incoming(p,1,100)==100,"jewellery does not protect the wrong style");
                check(Native950PrayerCombatEquipment.protectionReduction(p,.5,false)==.5,"attack prayer-modifier opt-out preserves base protection");
                check(Native950PrayerCombatEquipment.protectionReduction(p,0,true)==0,"prayer-ignoring attack remains unprotected");
                check(Native950PrayerCombatEquipment.protectionReduction(p,.95,true)==1,"protection bonus never exceeds100percent");
                Native950BossAttack eligible=Native950BossAttack.of(Native950BossAttack.Type.MELEE).name("Jewellery eligible strike").range(1000,1000).accuracy(Native950BossAttack.Accuracy.ALWAYS).deflectable(false).build();
                p.setHitpoints(900);int before=p.getHitpoints();fight.hit(p,eligible);int protectedDamage=before-p.getHitpoints();
                Native950BossAttack optedOut=Native950BossAttack.of(Native950BossAttack.Type.MELEE).name("Jewellery modifier exception").range(1000,1000).accuracy(Native950BossAttack.Accuracy.ALWAYS).prayerModifiers(false).deflectable(false).build();
                before=p.getHitpoints();fight.hit(p,optedOut);int exceptionDamage=before-p.getHitpoints();
                check(protectedDamage>=35&&protectedDamage<=37&&exceptionDamage>=44&&exceptionDamage<=46,"boss pipeline applies60percent or50percent protection before Defence: "+protectedDamage+"/"+exceptionDamage);
                prayer(p,true,Native950CombatPrayer.SOUL_SPLIT);rolls.unit=0;p.setHitpoints(300);p.resetMasks();p.getTemporaryAttributtes().remove("native950.prayer.soulsplit.carry");
                check(combat.abilityHit(p,target,100,true)==100&&p.getHitpoints()==312,"successful jewellery roll heals125LP with fractional engine carry");
                check(combat.abilityHit(p,target,100,true)==100&&p.getHitpoints()==325,"two125LP jewellery heals restore250LP exactly");
                rolls.unit=.5;p.resetMasks();check(combat.abilityHit(p,target,100,true)==100&&p.getHitpoints()==335,"50percent boundary is an unsuccessful jewellery roll");
                equip(p,35380);rolls.unit=0;p.resetMasks();check(combat.abilityHit(p,target,100,true)==100&&p.getHitpoints()==345,"broken jewellery never boosts Soul Split even on successful RNG");
                check(p.getNextHits().size()==1&&Native950BossHitDisplay.kind(p.getNextHits().get(0))==Native950BossHitDisplay.Kind.HEAL,"jewellery healing uses native HEAL mark");
                check(Native950PrayerCombatEquipment.soulSplitMultiplier(0,1)==1.5,"successful proc upper endpoint supplies50percent extra healing");
                // The preceding passive-negative case deliberately equipped a broken necklace;
                // it has no wearable950 metadata and cannot form a subsequent combat loadout.
                p.getEquipment().getItems().set(Equipment.SLOT_AMULET,null);
                eclipsedSoul(p);
                defensiveCriticals(fixture,combat,target,rolls);
                rejuvenate(fixture);
                resonance(fixture,target);
                fortitudeDamage(combat,fight,p,target);
                flankingDrain(p,target);
                prayer(p,true,Native950CombatPrayer.SOUL_SPLIT);Native950NecromancyAbilityExpansion.haunt(p,target,1000);p.setHitpoints(300);p.resetMasks();
                check(combat.abilityHit(p,target,100,true)==110&&p.getHitpoints()==310,"Haunted boosts personal boss damage but ordinary Soul Split still heals pre-Haunted100LP");
                fixture.drain();check(fixture.transport.terminalFailure()==null,"native prayer health and hit packets remain healthy");
            }finally{combat.detach(p);combat.clear();World.removeNative950Npc(target);Native950BossHitDisplay.clear();}
        }
    }
    private static void resonance(Native950ProductionUiAcceptance.Fixture fixture,NPC target) {
        Player p=fixture.player;p.getPrayer().closeAllPrayers();p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(1173));
        Native950BossAttack strike=Native950BossAttack.of(Native950BossAttack.Type.MELEE).name("Resonance LP boundary").range(1,1).accuracy(Native950BossAttack.Accuracy.ALWAYS).build();
        Native950Abilities.reset(p);Native950Abilities.setAdrenaline(p,1000);p.setHitpoints(300);p.resetMasks();
        cast(fixture,"Resonance");check(Native950DefensiveAbilities.resonance(p),"Resonance armed before inherent1LP hit");
        double remaining=Native950PlayerDefensives.active().incoming(p,target,strike,.901,1);
        check(remaining==1&&!Native950DefensiveAbilities.resonance(p)&&p.getHitpoints()==300&&p.getNextHits().isEmpty(),"inherent1LP consumes Resonance, deals1LP and does not heal");
        Native950Abilities.reset(p);Native950Abilities.setAdrenaline(p,1000);cast(fixture,"Resonance");
        remaining=Native950PlayerDefensives.active().incoming(p,target,strike,901,1000);
        check(remaining==1&&!Native950DefensiveAbilities.resonance(p)&&p.getHitpoints()==352,"normal Resonance uses pre-armour heal basis and leaves1LP hit");
        Native950Abilities.reset(p);Native950Abilities.setAdrenaline(p,1000);prayer(p,true,Native950Fortitude.FORTITUDE);p.setHitpoints(300);cast(fixture,"Resonance");
        remaining=Native950PlayerDefensives.active().incoming(p,target,strike,901,1000);
        check(remaining==1&&p.getHitpoints()==350,"Resonance healing retains Fortitude's prayer reduction while excluding primary armour");
        Native950Abilities.reset(p);Native950Abilities.setAdrenaline(p,1000);Native950AbilityUnlocks.grant(p,"devotion");prayer(p,false,13);cast(fixture,"Devotion");
        for(int i=0;i<3;i++)Native950Abilities.tick(p);cast(fixture,"Resonance");
        remaining=Native950PlayerDefensives.active().incoming(p,target,strike,901,1000);
        check(remaining==1&&Native950DefensiveAbilities.resonance(p),"Devotion-reduced1LP preserves pending Resonance");
        Native950Abilities.reset(p);p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,null);
    }
    private static void cast(Native950ProductionUiAcceptance.Fixture fixture,String ability) {
        Native950ActionBar.command(fixture.player,new String[]{"1",ability});fixture.nativeButton(1430,66,-1,-1);fixture.drain();
    }
    private static void fortitudeDamage(Native950MeleeCombat combat,Native950BossFight fight,Player p,NPC target) {
        Native950Abilities.reset(p);prayer(p,true,Native950Fortitude.FORTITUDE);p.setHitpoints(1000);p.resetMasks();
        int ordinary=combat.scriptedNpcHit(target,p,1000,0,false,Hit.HitLook.MELEE_DAMAGE,true);
        check(ordinary==874&&p.getHitpoints()==126,"ordinary prayer-ignoring hit still applies base Defence then Fortitude exactly once");
        p.setHitpoints(1000);p.resetMasks();
        Native950BossAttack a=Native950BossAttack.of(Native950BossAttack.Type.MELEE).name("Fortitude parity strike").range(10000,10000).accuracy(Native950BossAttack.Accuracy.ALWAYS).prayer(0).deflectable(false).build();
        fight.hit(p,a);check(Math.abs((1000-p.getHitpoints())-874)<=1,"boss and ordinary non-protection paths retain the same Fortitude mitigation");
    }
    private static void flankingDrain(Player p,NPC target) {
        Item original=p.getEquipment().getItems().get(Equipment.SLOT_WEAPON);
        Item whip=Native950InventionPerksAcceptance.augmented(4151,0,Native950InventionPerksAcceptance.perk(Native950InventionPerks.FLANKING,4));
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,whip);p.getInventionManager().setHasChargePack(true);
        check(p.getInventionManager().hasPerk(com.rs.game.player.actions.invention.InventionConstants.Perks.FLANKING)!=null,"active charged Flanking gizmo reaches legacy perk reader regression condition");
        target.resetCombat();target.increasePrayerDebuff(p,Native950CombatPrayer.DEFENCE_LEVEL,2,6);target.increasePrayerDebuff(p,Native950CombatPrayer.DEFENCE_LEVEL,2,6);
        check(target.getPrayerDebuff(Native950CombatPrayer.DEFENCE_LEVEL)==3,"Flanking never doubles native NPC curse-drain progression");
        io.netty.channel.embedded.EmbeddedChannel peerChannel=new io.netty.channel.embedded.EmbeddedChannel();
        try {
            Player peer=Player.createNative950("prayer-pvp-guard",new WorldTile(p),peerChannel);
            peer.increasePrayerDebuff(p,Native950CombatPrayer.DEFENCE_LEVEL,2,6);peer.increasePrayerDebuff(p,Native950CombatPrayer.DEFENCE_LEVEL,2,6);
            check(peer.getPrayerDebuff(Native950CombatPrayer.DEFENCE_LEVEL)==4,"existing player-target PvP drain behavior is preserved by NPC-only guard");
        } finally {peerChannel.finishAndReleaseAll();p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,original);target.resetCombat();}
    }
    private static void rejuvenate(Native950ProductionUiAcceptance.Fixture fixture) {
        Player p=fixture.player;p.getPrayer().closeAllPrayers();Native950EclipsedSoul.clear(p);Native950Abilities.reset(p);Native950Abilities.setAdrenaline(p,1000);
        p.setHitpoints(100);p.resetMasks();p.getSkills().set(Skills.ATTACK,80);
        Native950ActionBar.command(p,new String[]{"1","Rejuvenate"});fixture.nativeButton(1430,66,-1,-1);fixture.drain();
        check(p.getHitpoints()==124&&p.getSkills().getLevel(Skills.ATTACK)==99,"first Rejuvenate pulse heals2.5percent and restores drained combat stats");
        for(int i=0;i<15;i++)Native950Abilities.tick(p);
        check(p.getHitpoints()==495,"sixteen floored247LP Rejuvenate pulses total3952LP, represented as3950LP by the engine");
        Native950Abilities.tick(p);check(p.getHitpoints()==495,"expired Rejuvenate has no seventeenth heal");
        Native950Abilities.reset(p);Native950Abilities.setAdrenaline(p,1000);p.setHitpoints(100);
        fixture.nativeButton(1430,66,-1,-1);fixture.drain();p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,null);Native950Abilities.tick(p);
        check(p.getHitpoints()==124&&Native950DefensiveAbilities.effectRemaining(p,11)==0,"removing shield stops Rejuvenate and its fractional continuation");
    }
    private static void defensiveCriticals(Native950ProductionUiAcceptance.Fixture fixture,Native950MeleeCombat combat,NPC target,Rolls rolls) {
        Player p=fixture.player;p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(45528));p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(1173));p.getInterfaceManager().registerNativeOpen(1430,1477,71);
        prayer(p,false,Prayer.ECLIPSED_SOUL);rolls.unit=.12;
        for(String name:new String[]{"Bash","Debilitate"}) {
            Native950EclipsedSoul.clear(p);Native950Abilities.reset(p);Native950Abilities.setAdrenaline(p,1000);target.resetMasks();p.resetMasks();
            Native950AbilityLoadout l=combat.abilityLoadout(p,target);check(l!=null,"critical Defence fixture resolves its verified rune sword");double base=l.base;
            if(name.equals("Bash"))base+=Native950CacheItems.definition(1173).getCSOpcode(2870,0)/10.0+p.getSkills().getLevel(Skills.DEFENCE);
            int expected=(int)Math.floor(base*.296*l.chance*l.prayer*1.5/10);
            int before=target.getHitpoints();Native950ActionBar.command(p,new String[]{"1",name});fixture.nativeButton(1430,66,-1,-1);fixture.drain();
            check(before-target.getHitpoints()==expected,"Eclipsed Soul converts12percent roll into real "+name+" critical damage: "+expected);
            check(Native950EclipsedSoul.remaining(p)==10,"critical "+name+" starts Eclipsed Soul healing");
            check(target.getNextHits().size()==1&&target.getNextHits().get(0).isCriticalHit(),"critical "+name+" publishes primary critical splat");
            check(Native950EclipsedSoul.takeCriticals()==0,"critical "+name+" leaves no pending global critical counter");
        }
    }
    private static void eclipsedSoul(Player p) {
        p.getPrayer().unlockCodexPrayer(Native950PrayerCodex.ECLIPSED_SOUL);prayer(p,false,Prayer.ECLIPSED_SOUL);
        check(Native950BuffBar.shown(p,Native950EclipsedSoul.BUFF)==0,"active Eclipsed Soul displays its verified untimed prayer icon");
        p.setHitpoints(300);p.resetMasks();Native950EclipsedSoul.criticalStrike(p);
        check(Native950BuffBar.shown(p,Native950EclipsedSoul.BUFF)==10,"critical strike publishes verified ten-tick Eclipsed timer");
        Native950EclipsedSoul.tick(p);check(p.getHitpoints()==309&&Native950EclipsedSoul.remaining(p)==9,"first Eclipsed tick heals1percent maximum with retained integer rounding");
        check(p.getNextHits().size()==1&&Native950BossHitDisplay.kind(p.getNextHits().get(0))==Native950BossHitDisplay.Kind.HEAL,"Eclipsed healing is a native HEAL splat");
        p.getPrayer().closeAllPrayers();check(Native950BuffBar.shown(p,Native950EclipsedSoul.BUFF)==-1,"turning prayer off hides the timer");
        p.resetMasks();Native950EclipsedSoul.tick(p);check(p.getHitpoints()==319&&Native950EclipsedSoul.remaining(p)==8,"Eclipsed healing continues after turning prayer off");
        prayer(p,false,Prayer.ECLIPSED_SOUL);check(Native950BuffBar.shown(p,Native950EclipsedSoul.BUFF)==8,"reactivating prayer restores remaining eight-tick timer");
        p.setHitpoints(p.getMaxHitpoints());p.resetMasks();Native950EclipsedSoul.tick(p);
        check(p.getNextHits().isEmpty()&&Native950EclipsedSoul.remaining(p)==7,"full health creates no heal splat but timer continues");
        for(int i=0;i<7;i++)Native950EclipsedSoul.tick(p);
        check(Native950EclipsedSoul.remaining(p)==0&&Native950BuffBar.shown(p,Native950EclipsedSoul.BUFF)==0,"heal expiry retains the active prayer icon without a countdown");
        p.setHitpoints(300);Native950EclipsedSoul.clear(p);
        for(int i=0;i<10;i++){Native950EclipsedSoul.criticalStrike(p);Native950EclipsedSoul.tick(p);}
        check(p.getHitpoints()==399&&Native950EclipsedSoul.remaining(p)==9,"ten consecutive critical refreshes preserve all99HP of fractional1percent healing");
        Native950EclipsedSoul.clear(p);p.setHitpoints(300);Native950EclipsedSoul.criticalStrike(p);Native950EclipsedSoul.tick(p);
        p.getEquipment().setEquipmentHpIncrease(210);Native950EclipsedSoul.criticalStrike(p);Native950EclipsedSoul.tick(p);
        check(p.getHitpoints()==321,"refreshed heal uses current boosted maximum without discarding previous fractional carry");p.getEquipment().setEquipmentHpIncrease(0);
        Native950EclipsedSoul.clear(p);p.setHitpoints(300);Native950EclipsedSoul.criticalStrike(p);Native950EclipsedSoul.tick(p);
        check(p.getHitpoints()==309,"clearing the effect also clears previous fractional healing");Native950EclipsedSoul.clear(p);
    }
    private static void fortitude(Player p) {
        p.getPrayer().closeAllPrayers();int base=p.getMaxHitpoints();p.setHitpoints(300);p.resetMasks();
        prayer(p,true,Native950Fortitude.FORTITUDE);
        check(p.getMaxHitpoints()==base+100&&p.getHitpoints()==300,"Fortitude adds1000LP maximum at99 Constitution without healing");
        p.getEquipment().setEquipmentHpIncrease(40);Native950Powerbursts.state(p).vitalityBonus=70;
        check(p.getMaxHitpoints()==base+210,"Fortitude remains additive with equipment and Powerburst maximum bonuses");
        p.setHitpoints(p.getMaxHitpoints());p.getPrayer().setPrayerBook(false);
        check(p.getMaxHitpoints()==base+110&&p.getHitpoints()==base+110,"book switch removes only Fortitude maximum and clamps current health");
        p.getEquipment().setEquipmentHpIncrease(0);Native950Powerbursts.state(p).vitalityBonus=0;
        p.setHitpoints(base+25);prayer(p,false,13);
        check(p.getHitpoints()==base+25,"unrelated prayer change preserves existing overheal");
        prayer(p,true,Native950Fortitude.FORTITUDE);p.setHitpoints(p.getMaxHitpoints());p.getPrayer().setPrayerpoints(0);
        check(p.getMaxHitpoints()==base&&p.getHitpoints()==base,"prayer exhaustion immediately removes Fortitude maximum");
        prayer(p,true,Native950Fortitude.FORTITUDE);p.setHitpoints(1);p.getPrayer().closeAllPrayers();
        check(p.getHitpoints()==1&&!p.isDead(),"removing Fortitude never turns a living1HP player into a death");
        prayer(p,true,Native950Fortitude.FORTITUDE);p.setHitpoints(0);p.getPrayer().closeAllPrayers();
        check(p.isDead(),"removing Fortitude does not revive a dead player");p.setHitpoints(300);
        check(p.getNextHits().isEmpty(),"maximum-health transitions publish no damage or healing splats");
    }
    private static void equip(Player p,int id){p.getEquipment().getItems().set(Equipment.SLOT_AMULET,new Item(id));}
    private static void prayer(Player p,boolean curses,int index){p.getPrayer().closeAllPrayers();p.getPrayer().setPrayerBook(curses);p.getPrayer().setPrayerpoints(990);p.setPrayerDelay(-1);p.getPrayer().switchPrayer(index,false);check(p.getPrayer().usingPrayer(curses?1:0,index),"prayer activated "+index);}
}
