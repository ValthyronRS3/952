package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950PlayerMasks;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Disposable native actor, encrypted activation, real payments/channel cancellation and damage. */
public final class Native950OnslaughtAcceptance {
    private static int checks;
    private static void check(boolean yes,String why){if(!yes)throw new AssertionError(why);System.out.println("ok "+(++checks)+" "+why);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);
        System.out.println("PASS Native950OnslaughtAcceptance "+checks+" checks");System.exit(0);
    }
    private static void run(){Native950Onslaught.verify();try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
        Player p=f.player;for(int skill=0;skill<Skills.SKILL_COUNT;skill++)f.level(skill,99);for(int slot=0;slot<19;slot++)p.getEquipment().getItems().set(slot,null);
        Native950MeleeCombat c=new Native950MeleeCombat(Thread.currentThread(),new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int max){return 0;}public double unit(){return .5;}public double round(){return 1;}},new Native950MeleeCombat.Rewards(){public void hit(Player p,NPC n,int d){}public void death(NPC n,Player p){}});
        NPC n=NPC.createNative950(12353,new WorldTile(3258,3235,0),1);World.addNative950Npc(n);World.updateEntityRegion(n);
        try{
            p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetWalkSteps();p.resetMasks();World.updateEntityRegion(p);p.setHitpoints(p.getMaxHitpoints());p.getCombatDefinitions().setAutoRetaliate(false);
            c.attach(p);c.register(n,profile(100),true);Native950Abilities.attach(p);Native950Abilities.bootstrap(p);Native950PowersUi.bootstrap(p);p.getInterfaceManager().registerNativeOpen(1430,1477,71);
            equipment(f,0);check(c.attack(p,n)==null,"actual combat target admitted");unlock(f);payment(f,c,n);styles(f,c,n);miss(f,c,n);precision(f,c,n);cancellation(f,c,n);prayer(f,c,n);barricade(f,c,n);portent(f,c,n);chinchompa(f,c,n);boss(f,c,n);
            f.drain();check(f.transport.terminalFailure()==null,"Onslaught preserves native encrypted transport");
        }finally{Native950BossRandom.overrideForTests(null);Native950Abilities.close(p);c.detach(p);c.clear();World.removeNative950Npc(n);Native950BossHitDisplay.clear();}
    }}
    private static void unlock(Native950ProductionUiAcceptance.Fixture f){Player p=f.player;Native950Abilities.setAdrenaline(p,1000);cast(f,"Onslaught");check(!Native950Onslaught.active(p)&&cooldown(p)==0&&Native950Abilities.adrenaline(p)==1000,"locked ability preserves adrenaline and cooldown");
        f.give(35153,2);f.input.beginTick();f.drain();f.input.beginTick();f.button(35153,1);f.drain();check(Native950AbilityUnlocks.has(p,"onslaught")&&f.amount(35153)==1,"actual codex Read consumes one and saves unlock");f.input.beginTick();f.button(35153,1);f.drain();check(f.amount(35153)==1,"duplicate codex remains intact");
    }
    private static void payment(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n){Player p=f.player;reset(p,n);Native950Abilities.setAdrenaline(p,999);cast(f,"Onslaught");check(!Native950Onslaught.active(p)&&Native950Abilities.adrenaline(p)==999,"ultimate requires full100percent before first hit");
        Native950Abilities.setAdrenaline(p,1000);int before=n.getHitpoints(),hp=p.getHitpoints();cast(f,"Onslaught");
        check(Native950Onslaught.active(p)&&Native950Onslaught.hits(p)==1&&Native950Abilities.adrenaline(p)==750,"first hit is immediate and spends25percent rather than100percent");
        check(n.getHitpoints()<before&&p.getHitpoints()==hp&&cooldown(p)==200,"first shot damages target without health payment and starts120second cooldown");
        check(p.getNextAnimation()!=null&&p.getNextAnimation().getIds()[0]==26960,"authored default body sequence26960 published");
        com.rs.game.Graphics cast=p.getNextGraphics1();check(cast!=null&&cast.getId()==5697&&Native950CombatGraphics.allows(p,cast),"authored caster5697 retains native owner admission");
        Native950PlayerMasks.Builder mask=Native950PlayerMasks.builder();check(Native950PlayerEffects.append(p,mask).graphicsCount()>0,"typed Onslaught caster survives actual player wire serializer");
        check(Native950ChannelBar.remaining(p)==50&&Native950BuffBar.shown(p,31984)<0,"current channel uses50tickChannelBar");
        ticks(f,1);check(Native950Onslaught.hits(p)==1,"no duplicate hit on the intervening tick");ticks(f,1);check(Native950Onslaught.hits(p)==2&&Native950Abilities.adrenaline(p)==500,"second attack arrives exactlytwo ticks later");
        ticks(f,4);check(Native950Onslaught.hits(p)==4&&Native950Abilities.adrenaline(p)==0&&p.getHitpoints()==hp,"four paid attacks exhaust100percent without health payment");
        before=n.getHitpoints();ticks(f,2);int raw=before-n.getHitpoints();check(Native950Onslaught.hits(p)==5&&hp-p.getHitpoints()==raw/4,"fifth attack pays one-quarter of its pre-targetdamage");
        for(int i=5;i<26;i++){p.setHitpoints(100000);n.setHitpoints(n.getMaxHitpoints());ticks(f,2);if(i<25)check(Native950Onslaught.active(p)&&Native950Onslaught.hits(p)==i+1,"accepted channel pulse "+(i+1));}
        check(!Native950Onslaught.active(p)&&Native950ChannelBar.remaining(p)==0,"channel completes afterexactly26attacks");int last=n.getHitpoints();p.setHitpoints(p.getMaxHitpoints());ticks(f,4);check(n.getHitpoints()==last,"completed channel cannot emit a27thattack");
        reset(p,n);p.getEquipment().getItems().set(Equipment.SLOT_RING,new Item(19669));cast(f,"Onslaught");check(Native950Abilities.adrenaline(p)==750,"Ring of Vigour does not refund Onslaught payment");Native950Abilities.setAdrenaline(p,140);hp=p.getHitpoints();before=n.getHitpoints();ticks(f,2);check(Native950Abilities.adrenaline(p)==0&&hp-p.getHitpoints()==(before-n.getHitpoints())/4,"14percent remainder is drained and health still pays");p.getEquipment().getItems().set(Equipment.SLOT_RING,null);
    }
    private static void styles(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n){Player p=f.player;
        for(int style=0;style<4;style++){reset(p,n);equipment(f,style);check(c.attack(p,n)==null,"style"+style+" target admitted");int hp=n.getHitpoints();cast(f,"Onslaught");check(Native950Onslaught.active(p)&&n.getHitpoints()<hp&&Native950Abilities.adrenaline(p)==750,"real Onslaught attacks with style"+style);Native950Onslaught.cancel(p);}
        reset(p,n);equipment(f,0);p.getEquipment().getItems().set(3,null);check(c.attack(p,n)==null,"barehand target admitted");int hp=n.getHitpoints();cast(f,"Onslaught");check(Native950Onslaught.active(p)&&n.getHitpoints()<hp,"equipmentAny includes barehands with validtier0damage");
        reset(p,n);equipment(f,1);p.getEquipment().getItems().set(13,null);cast(f,"Onslaught");check(!Native950Onslaught.active(p)&&Native950Abilities.adrenaline(p)==1000&&cooldown(p)==0,"missing ammunition refuses before first payment");
    }
    private static void cancellation(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n){Player p=f.player;reset(p,n);equipment(f,0);check(c.attack(p,n)==null,"cancellation target admitted");cast(f,"Onslaught");int energy=Native950Abilities.adrenaline(p);c.walkAway(p);ticks(f,3);check(!Native950Onslaught.active(p)&&Native950Abilities.adrenaline(p)==energy,"walking immediately stops channel and futurepayments");
        reset(p,n);check(c.attack(p,n)==null,"targetreselected");cast(f,"Onslaught");p.getEquipment().getItems().set(0,new Item(22482));ticks(f,2);check(Native950Onslaught.active(p)&&Native950Onslaught.hits(p)==2,"nonweapon armour change preserves channel");p.getEquipment().getItems().set(3,new Item(45528));ticks(f,1);check(!Native950Onslaught.active(p),"weapon replacement cancels channel even sameitemID");p.getEquipment().getItems().set(0,null);
        reset(p,n);check(c.attack(p,n)==null,"defensive cancellation target");cast(f,"Onslaught");cast(f,"Rejuvenate");check(Native950Onslaught.active(p),"refused ultimate preserves the running channel");ticks(f,3);cast(f,"Freedom");check(!Native950Onslaught.active(p),"accepted Freedom cancels Onslaught");
        reset(p,n);cast(f,"Onslaught");p.getEquipment().getItems().set(5,new Item(1173));ticks(f,2);check(Native950Onslaught.active(p),"equipping a physical shield is not a weapon swap");p.getEquipment().getItems().set(5,null);ticks(f,2);check(Native950Onslaught.active(p),"removing a physical shield preserves Onslaught");
        reset(p,n);cast(f,"Onslaught");p.setHitpoints(400);f.give(385,1);f.input.beginTick();f.drain();f.input.beginTick();f.button(385,1);f.drain();check(!Native950Onslaught.active(p)&&f.amount(385)==0,"actual successful food input consumes shark and cancels channel");
    }
    private static void miss(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n){Player p=f.player;reset(p,n);equipment(f,0);c.fighters.get(n).profile=profile(0);check(c.attack(p,n)==null,"zero-potential target admitted");int before=n.getHitpoints();cast(f,"Onslaught");ticks(f,2);check(Native950Onslaught.hits(p)==2&&n.getHitpoints()==before&&Native950Abilities.adrenaline(p)==1000,"misses advance the channel ramp without payment");c.fighters.get(n).profile=profile(100);check(c.attack(p,n)==null,"target defence changed during channel");ticks(f,2);check(Native950Onslaught.hits(p)==3&&n.getHitpoints()<before&&Native950Abilities.adrenaline(p)==750,"next pulse uses current target defence with captured caster gear");}
    private static void precision(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n){
        Player p=f.player;reset(p,n);equipment(f,0);p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,null);check(c.attack(p,n)==null,"barehand precision target admitted");
        Native950AbilityLoadout l=Native950UtilityAbilities.sacrificeLoadout(p,c.loadouts.get(p),n);double raw=0;
        for(int armour=100;armour<=100000;armour+=10){c.fighters.get(n).profile=profile(100,armour);double chance=c.hitChance(p,n,l);raw=Native950OffensiveAbilities.hitLifePoints(l.base,chance,.5,.5,0,l.critLevel,100,120,1,l.prayer,0,0);if(raw>0&&raw<10)break;}
        check(raw>0&&raw<10,"real nonzero damage potential produces sub10LP hit before engine rounding: "+raw);int before=n.getHitpoints();cast(f,"Onslaught");
        check(Native950Onslaught.active(p)&&n.getHitpoints()==before&&Native950Abilities.adrenaline(p)==750,"admitted positive sub10LP hit still spends25percent despite zero engine HP damage");
        Native950Onslaught.cancel(p);c.fighters.get(n).profile=profile(100);
    }
    private static void portent(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n){Player p=f.player;reset(p,n);equipment(f,0);check(c.attack(p,n)==null,"portent target admitted");f.give(29257,1);cast(f,"Onslaught");p.setHitpoints(500);Native950Abilities.setAdrenaline(p,0);int before=n.getHitpoints();ticks(f,2);check(p.getHitpoints()==500-(before-n.getHitpoints())/4&&p.getHitpoints()<p.getMaxHitpoints()/2&&f.amount(29257)==1,"actual recoil crossing50percent does not consume a restoration portent");}
    private static void chinchompa(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n){Player p=f.player;reset(p,n);equipment(f,1);p.getEquipment().getItems().set(3,new Item(10033,1));p.getEquipment().getItems().set(13,null);NPC other=NPC.createNative950(12353,new WorldTile(3258,3236,0),1);World.addNative950Npc(other);World.updateEntityRegion(other);p.setAtMultiArea(true);n.setAtMultiArea(true);other.setAtMultiArea(true);c.register(other,profile(100),true);
        try{check(c.attack(p,n)==null,"chinchompa target admitted");int before=n.getHitpoints(),second=other.getHitpoints();cast(f,"Onslaught");check(Native950Onslaught.active(p)&&n.getHitpoints()<before&&other.getHitpoints()<second&&Native950Abilities.adrenaline(p)==500,"each chinchompa splash victim pays its own25percent");Native950Abilities.setAdrenaline(p,0);p.setHitpoints(990);n.setHitpoints(1);second=other.getHitpoints();ticks(f,2);check(n.isDead()&&other.getHitpoints()<second&&!Native950Onslaught.active(p)&&p.getHitpoints()<990,"lethal primary preserves its admitted splash volley and both recoil payments");}
        finally{p.setAtMultiArea(false);n.setAtMultiArea(false);World.removeNative950Npc(other);c.fighters.remove(other);c.fighters.get(n).respawnAt=0;n.setHitpoints(n.getMaxHitpoints());}
    }
    private static void barricade(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n){Player p=f.player;reset(p,n);equipment(f,0);p.getEquipment().getItems().set(5,new Item(1173));check(c.attack(p,n)==null,"Barricade target admitted");cast(f,"Barricade");check(Native950DefensiveAbilities.effectRemaining(p,10)>0,"real Barricade active");ticks(f,3);Native950Abilities.setAdrenaline(p,1000);cast(f,"Onslaught");Native950Abilities.setAdrenaline(p,0);int hp=p.getHitpoints();ticks(f,2);check(Native950Onslaught.active(p)&&p.getHitpoints()==hp,"Barricade blocks actual Onslaught recoil");p.getEquipment().getItems().set(5,null);}
    private static void prayer(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n){Player p=f.player;reset(p,n);equipment(f,0);check(c.attack(p,n)==null,"Soul Split target admitted");p.getPrayer().setPrayerBook(true);p.getPrayer().setPrayerpoints(990);p.setPrayerDelay(-1);p.getPrayer().switchPrayer(30,false);check(p.getPrayer().usingPrayer(1,30),"real Soul Split active");cast(f,"Onslaught");p.setHitpoints(400);Native950CombatPrayer.outgoing(p,n,500,0,n.getHitpoints(),500);check(p.getHitpoints()==400,"Soul Split from independent damage is suppressed whilechannelled");Native950PrayerHit pending=new Native950PrayerHit();int landed=c.abilityDamage(p,n,500,com.rs.game.Hit.HitLook.MELEE_DAMAGE,0,false,pending);Native950Onslaught.cancel(p);pending.apply(p,n,landed,0);check(p.getHitpoints()==400,"admitted prayer snapshot remains suppressed after nested channel cancellation");Native950CombatPrayer.outgoing(p,n,500,0,n.getHitpoints(),500);check(p.getHitpoints()>400,"Soul Split resumes when Onslaught ends");p.getPrayer().closeAllPrayers();}
    private static void boss(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n){Player p=f.player;reset(p,n);equipment(f,0);final boolean[] absorb={false};Native950BossFight fight=c.attachEncounter(n,profile(100),new Native950BossEncounter(){public void incoming(Native950BossFight fight,Native950BossFight.Incoming incoming){if(absorb[0])incoming.setLifePoints(0);}},null);check(c.attack(p,n)==null,"actual boss target admitted");cast(f,"Onslaught");Native950Abilities.setAdrenaline(p,0);int hp=p.getHitpoints(),before=n.getHitpoints();ticks(f,2);check(hp-p.getHitpoints()==(before-n.getHitpoints())/4,"boss personal snapshot pays the same raw recoil");absorb[0]=true;hp=p.getHitpoints();before=n.getHitpoints();ticks(f,2);check(n.getHitpoints()==before&&p.getHitpoints()<hp,"boss immunity does not erase the personal recoil obligation");Native950Onslaught.cancel(p);}
    private static void equipment(Native950ProductionUiAcceptance.Fixture f,int style){Player p=f.player;for(int slot:new int[]{3,5,13})p.getEquipment().getItems().set(slot,null);if(style==0)p.getEquipment().getItems().set(3,new Item(45528));if(style==1){p.getEquipment().getItems().set(3,new Item(9185));p.getEquipment().getItems().set(13,new Item(9245,100));}if(style==2){p.getEquipment().getItems().set(3,new Item(1381));Native950MagicBooks.setBook(p,0);Native950Magic.setAutocast(p,14745);f.give(556,100);f.give(558,100);}if(style==3){p.getEquipment().getItems().set(3,new Item(55540));p.getEquipment().getItems().set(5,new Item(55542));}}
    private static void reset(Player p,NPC n){Native950Abilities.reset(p);p.resetMasks();p.resetWalkSteps();p.setHitpoints(p.getMaxHitpoints());n.setHitpoints(n.getMaxHitpoints());n.resetMasks();Native950Abilities.setAdrenaline(p,1000);}
    private static void cast(Native950ProductionUiAcceptance.Fixture f,String name){f.input.beginTick();Native950ActionBar.command(f.player,new String[]{"1",name});f.nativeButton(1430,66,-1,-1);f.drain();}
    private static void ticks(Native950ProductionUiAcceptance.Fixture f,int count){for(int i=0;i<count;i++){World.currentTime++;f.player.resetMasks();Native950Abilities.tick(f.player);f.drain();}}
    private static int cooldown(Player p){return Native950UtilityAbilities.remaining(p,Native950AbilityBook.byName("Onslaught"));}
    private static Native950NpcCombatProfile profile(int affinity){return profile(affinity,0);}
    private static Native950NpcCombatProfile profile(int affinity,int armour){return new Native950NpcCombatProfile(12353,1,126,100000,1,1,0,10,3,3,-1,-1,-1,0,0,"Onslaught target",false,false,false,3,armour,0,1,-1,new int[]{affinity,affinity,affinity,affinity},0,1,false);}
}


