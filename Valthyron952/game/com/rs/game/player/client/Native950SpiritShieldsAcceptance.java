package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Prayer;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Exact twelve-shield census and real ordinary/boss mitigation, prayer payment and exclusions. */
public final class Native950SpiritShieldsAcceptance {
    private static int checks;
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);System.out.println("ok "+(++checks)+" "+why);}
    private static void near(double actual,double expected,String why){check(Math.abs(actual-expected)<1e-8,why+" = "+actual);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);
        System.out.println("PASS Native950SpiritShieldsAcceptance "+checks+" checks");System.exit(0);
    }
    private static void run(){Native950SpiritShields.verify();try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
        Player p=f.player;for(int skill=0;skill<Skills.SKILL_COUNT;skill++)f.level(skill,99);for(int slot=0;slot<19;slot++)p.getEquipment().getItems().set(slot,null);
        Native950MeleeCombat c=new Native950MeleeCombat(Thread.currentThread(),new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int max){return 0;}public double unit(){return .5;}public double round(){return 1;}},new Native950MeleeCombat.Rewards(){public void hit(Player p,NPC n,int d){}public void death(NPC n,Player p){}});
        NPC n=NPC.createNative950(12353,new WorldTile(3258,3235,0),1);World.addNative950Npc(n);World.updateEntityRegion(n);
        try{
            p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetWalkSteps();World.updateEntityRegion(p);p.setHitpoints(p.getMaxHitpoints());p.getCombatDefinitions().setAutoRetaliate(false);
            c.attach(p);c.register(n,profile(),true);Native950Abilities.attach(p);Native950Abilities.bootstrap(p);p.getInterfaceManager().registerNativeOpen(1430,1477,71);
            p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(45528));Native950AbilityUnlocks.grant(p,"devotion");
            identities(p);payment(p);ordinary(f,c,p,n);
            Native950BossFight fight=c.attachEncounter(n,profile(),new Native950BossEncounter(){},null);check(c.attack(p,n)==null,"real spirit-shield boss target admitted");
            Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.5));boss(f,c,p,n,fight);
            f.drain();check(f.transport.terminalFailure()==null,"shield payment, prayer shutdown and combat preserve native transport");
        }finally{Native950Familiars.clear(p);Native950BossRandom.overrideForTests(null);Native950Abilities.close(p);c.detach(p);c.clear();World.removeNative950Npc(n);Native950BossHitDisplay.clear();}
    }}
    private static void identities(Player p){
        Native950FeatureState.put(p,Native950ChargePack.TAG,new Native950ChargePack.Balance(true,Native950ChargePack.START).encode());
        for(int id:new int[]{13738,13740,13742,13744,23697,23698,23699,23700,36447,36449,36451,36453}){
            Item item=id>=36447?Native950InventionPerksAcceptance.augmented(13738+(id-36447),0):new Item(id);
            p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,item);check(item.getId()==id&&Native950SpiritShields.active(p),"exact functional shield "+id);
            p.getPrayer().setPrayerpoints(990);near(Native950SpiritShields.incoming(p,1000,false),700,"thirty-percent reduction "+id);check(p.getPrayer().getPrayerpoints()==930,"sixty Prayer points paid from one-thousandLP "+id);
            check(Native950SpiritShields.spectralConnection(p)==(id==13744||id==23700||id==36453),"typed Underworld Connection identity "+id);
        }
        for(int id:new int[]{13734,13736,13739,13741,13743,13745,36445,36446,36448,36450,36452,36454}){
            p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(id));check(!Native950SpiritShields.active(p),"plain, blessed, noted or uncharged form excluded "+id);
        }
        p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(13738,2));check(!Native950SpiritShields.active(p),"stacked shield cannot grant passive");
        p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(36447));check(!Native950SpiritShields.active(p),"augmented definition without saved item metadata cannot grant passive");
        Item augmented=Native950InventionPerksAcceptance.augmented(13744,0);p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,augmented);
        Native950FeatureState.put(p,Native950ChargePack.TAG,new Native950ChargePack.Balance(true,0).encode());check(!Native950SpiritShields.active(p)&&!Native950SpiritShields.spectralConnection(p),"charge-pack exhaustion immediately disables both augmented effects");
        Native950FeatureState.put(p,Native950ChargePack.TAG,new Native950ChargePack.Balance(true,Native950ChargePack.START).encode());augmented.getInventionData().setOriginalItemId(13738);check(!Native950SpiritShields.active(p),"mismatched saved augmented original cannot activate passive");
        p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(13738));
    }
    private static void payment(Player p){
        p.getPrayer().setPrayerpoints(59);near(Native950SpiritShields.incoming(p,1000,false),1000,"insufficient full payment preserves original damage");check(p.getPrayer().getPrayerpoints()==59,"insufficient payment spends nothing");
        p.getPrayer().setPrayerpoints(0);near(Native950SpiritShields.incoming(p,1,false),1,"zero Prayer disables even a sub-point debit");
        p.getPrayer().setPrayerpoints(60);p.getPrayer().setPrayerBook(false);p.setPrayerDelay(-1);p.getPrayer().switchPrayer(13,false);check(p.getPrayer().usingPrayer(0,13),"real protection prayer active before exact exhaustion");
        near(Native950SpiritShields.incoming(p,1000,false),700,"exactly adequate Prayer still buys the full reduction");check(p.getPrayer().getPrayerpoints()==0&&!p.getPrayer().hasPrayersOn(),"exact payment immediately closes active prayers");
        p.getPrayer().setPrayerpoints(990);near(Native950SpiritShields.incoming(p,1000,true),1000,"hard typeless never receives spirit reduction");near(Native950SpiritShields.incoming(p,0,false),0,"blocked or missed hit remains zero");check(p.getPrayer().getPrayerpoints()==990,"hard and zero hits consume no Prayer");
    }
    private static void ordinary(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,Player p,NPC n){
        Native950Abilities.reset(p);p.getPrayer().closeAllPrayers();check(c.attack(p,n)==null,"ordinary real target admitted with spirit shield");
        for(int style=0;style<4;style++){
            p.setHitpoints(p.getMaxHitpoints());p.getPrayer().setPrayerpoints(990);int before=p.getHitpoints();
            int actual=c.scriptedNpcHit(n,p,100,style,false,style==0?Hit.HitLook.MELEE_DAMAGE:style==1?Hit.HitLook.RANGE_DAMAGE:Hit.HitLook.MAGIC_DAMAGE,true);
            check(actual==57&&before-p.getHitpoints()==57,"ordinary typed hit includes primary then spirit reduction style"+style);
            check(p.getPrayer().getPrayerpoints()==941,"ordinary Prayer payment uses post-primary820LP style"+style);
        }
        p.setHitpoints(p.getMaxHitpoints());p.getPrayer().setPrayerpoints(990);int before=p.getHitpoints();
        c.scriptedNpcHit(n,p,100,-1,false,Hit.HitLook.REGULAR_DAMAGE,false);check(before-p.getHitpoints()==70&&p.getPrayer().getPrayerpoints()==930,"ordinary soft typeless receives shield reduction and full sixty-point debit");
    }
    private static void boss(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,Player p,NPC n,Native950BossFight fight){
        Native950BossAttack soft=attack(Native950BossAttack.Type.TYPELESS,1000,false),hard=attack(Native950BossAttack.Type.TYPELESS,1000,true),typed=attack(Native950BossAttack.Type.MELEE,1000,false);
        reset(p);int before=p.getHitpoints();fight.hit(p,soft);check(before-p.getHitpoints()==70&&p.getPrayer().getPrayerpoints()==930,"real boss soft typeless matches source1000LP to700LP and60Prayer");
        reset(p);before=p.getHitpoints();fight.hit(p,hard);check(before-p.getHitpoints()==100&&p.getPrayer().getPrayerpoints()==990,"real hard boss hit bypasses shield without payment");
        reset(p);p.getPrayer().setPrayerpoints(60);p.getPrayer().setPrayerBook(false);p.setPrayerDelay(-1);p.getPrayer().switchPrayer(13,false);before=p.getHitpoints();fight.hit(p,soft);
        check(before-p.getHitpoints()==70&&p.getPrayer().getPrayerpoints()==0&&!p.getPrayer().hasPrayersOn(),"real boss exact payment mitigates once then immediately shuts prayers off");
        reset(p);before=p.getHitpoints();Native950BossAttack miss=Native950BossAttack.of(Native950BossAttack.Type.MELEE).name("Spirit shield guaranteed miss fixture").accuracy(Native950BossAttack.Accuracy.ROLL).accuracyValue(1).range(1000,1000).build();
        Native950BossFight.Result missed=fight.hit(p,miss);check(missed.missed()&&p.getHitpoints()==before&&p.getPrayer().getPrayerpoints()==990,"real missed boss hit neither reduces health nor spends Spirit Prayer");
        reset(p);p.getPrayer().setPrayerpoints(59);before=p.getHitpoints();fight.hit(p,soft);check(before-p.getHitpoints()==100&&p.getPrayer().getPrayerpoints()==59,"real boss insufficient-Prayer hit is not partially reduced or paid");
        reset(p);click(f,"Barricade");before=p.getHitpoints();fight.hit(p,typed);check(p.getHitpoints()==before&&p.getPrayer().getPrayerpoints()==990,"Barricade full block never pays Spirit Prayer");
        reset(p);click(f,"Resonance");Native950LunarCombat.armShield(p);before=p.getHitpoints();fight.hit(p,typed);
        check(p.getHitpoints()==before&&!Native950LunarCombat.shieldActive(p)&&Native950DefensiveAbilities.resonance(p)&&p.getPrayer().getPrayerpoints()==990,"boss Disruption consumes before Resonance and shields incur no Prayer cost");
        reset(p);click(f,"Revenge");Native950LunarCombat.armShield(p);fight.hit(p,typed);near(Native950DefensiveAbilities.revengeMultiplier(p),1.05,"Disruption-blocked real attack still adds Revenge stack");check(p.getPrayer().getPrayerpoints()==990,"blocked Revenge hit consumes no Spirit Prayer");
        reset(p);p.getPrayer().setPrayerBook(false);p.setPrayerDelay(-1);p.getPrayer().switchPrayer(13,false);click(f,"Devotion");Native950LunarCombat.armShield(p);before=p.getHitpoints();fight.hit(p,typed);
        check(p.getHitpoints()==before&&!Native950LunarCombat.shieldActive(p)&&Native950DefensiveAbilities.effectRemaining(p,14)>0&&p.getPrayer().getPrayerpoints()==990,"Disruption consumes ahead of Devotion without paying Spirit Prayer");
        reset(p);click(f,"Reflect");n.setHitpoints(n.getMaxHitpoints());int npcBefore=n.getHitpoints();fight.hit(p,attack(Native950BossAttack.Type.MELEE,5000,false));
        check(npcBefore-n.getHitpoints()==250,"Reflect rebounded2500LP is resolved before personal Spirit reduction");check(p.getPrayer().getPrayerpoints()==867,"Spirit payment follows primary and Reflect mitigation");
        reset(p);p.getInventory().items.set(0,new Item(Native950Hellhound.POUCH));String refusal=Native950Familiars.summon(p,0,Native950Familiars.profile(Native950Hellhound.POUCH));check(refusal==null,"actual owned Hellhound summoned: "+refusal);
        NPC h=Native950Familiars.current(p);h.setLocation(new WorldTile(p.getX()+1,p.getY(),p.getPlane()));before=p.getHitpoints();int familiarHp=h.getHitpoints();fight.hit(p,soft);
        check(before-p.getHitpoints()==56&&familiarHp-h.getHitpoints()==14&&p.getPrayer().getPrayerpoints()==930,"Spirit debit precedes Hellhound:1000LP to700 then560 with60Prayer and140LP transfer");Native950Familiars.clear(p);
    }
    private static Native950BossAttack attack(Native950BossAttack.Type type,int lp,boolean hard){Native950BossAttack.Builder b=Native950BossAttack.of(type).name("Spirit shield native order").accuracy(Native950BossAttack.Accuracy.ALWAYS).range(lp,lp).prayer(type==Native950BossAttack.Type.TYPELESS?0:.5).deflectable(false);if(type==Native950BossAttack.Type.TYPELESS)b.hardness(hard?Native950BossAttack.Hardness.HARD:Native950BossAttack.Hardness.SOFT);return b.build();}
    private static void reset(Player p){Native950Abilities.reset(p);p.getTemporaryAttributtes().remove(Native950LunarCombat.SHIELD);p.getPrayer().closeAllPrayers();p.getPrayer().setPrayerpoints(990);p.setHitpoints(p.getMaxHitpoints());Native950Abilities.setAdrenaline(p,1000);}
    private static void click(Native950ProductionUiAcceptance.Fixture f,String name){Native950ActionBar.command(f.player,new String[]{"1",name});f.nativeButton(1430,66,-1,-1);f.drain();}
    private static Native950NpcCombatProfile profile(){return new Native950NpcCombatProfile(12353,1,126,10000,99,99,0,10,3,3,-1,-1,-1,0,0,"Spirit shield native target",false,false,false,3,1000,1200,1,-1,new int[]{50,50,50,50},0,1,false);}
}
