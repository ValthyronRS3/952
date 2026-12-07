package com.rs.game.player.client;

import com.rs.cache.Cache;import com.rs.game.*;import com.rs.game.npc.NPC;import com.rs.game.item.Item;
import com.rs.game.player.*;import com.rs.game.player.client.Native950AbilityBook.Ability;
import java.nio.file.Paths;import java.util.*;import java.util.concurrent.TimeUnit;

/** Real basic impacts and encrypted FSOA special inputs, with independently controlled hit rolls. */
public final class Native950RangedMagicWeaponPassiveAcceptance{
 private static int checks;private static double unit=.5;private static final Deque<Double> units=new ArrayDeque<>();
 private static final Native950MeleeCombat.Rolls ROLLS=new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public boolean hits(double chance){return true;}public int damage(int m){return 0;}public double unit(){return units.isEmpty()?unit:units.removeFirst();}public double round(){return 1;}};
 private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
 public static void main(String[]args)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);System.out.println("PASS Native950RangedMagicWeaponPassiveAcceptance: "+checks+" actual Darkfang/Instability/Surging Storm hit, timing and ownership checks");System.exit(0);}
 private static void run(){try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
  Player p=f.player;Native950MeleeCombat c=new Native950MeleeCombat(Thread.currentThread(),ROLLS);NPC n=NPC.createNative950(12353,new WorldTile(3258,3235,0),1);World.addNative950Npc(n);World.updateEntityRegion(n);
  try{
   for(int skill:new int[]{Skills.ATTACK,Skills.RANGE,Skills.MAGIC,Skills.DEFENCE,Skills.HITPOINTS,Skills.PRAYER})f.level(skill,99);
   c.attach(p);c.register(n);Native950Abilities.attach(p);Native950Abilities.bootstrap(p);p.getInterfaceManager().registerNativeOpen(1430,1477,71);Native950ActionBar.selectMode(p,Native950ActionBar.MODE_FULL_MANUAL);Native950GameSettings.set(p,41504,0);for(int rune:new int[]{556,558,554,565})f.give(rune,10000);
   for(int id:new int[]{11235,15701,36609}){
    prepare(p,c,n,id);Native950AbilityLoadout l=c.abilityLoadout(p,n);Native950Abilities.setAdrenaline(p,0);Collections.addAll(units,.5,0.0,.5,.8,.5); // ammunition recovery, then each arrow's critical/window
    for(int t=0;t<10&&n.getHitpoints()==50000;t++)step(f,c,n,true);
    check(n.getNextHits().size()==2,"Darkfang actual basic has exactly two hitmarks, variant"+id);
    check(n.getNextHits().get(0).isCriticalHit()&&!n.getNextHits().get(1).isCriticalHit(),"two arrows carry independent critical flags");
    int first=expected(l,45,55,.5,0,.1,0),second=expected(l,45,55,.5,.8,.1,0);
    check(50000-n.getHitpoints()==first+second,"each actual arrow has45-55%, not one90-110% roll duplicated");
    check(Native950Abilities.adrenaline(p)==90,"two arrows pay one basic adrenaline gain");c.cease(p);
   }
   prepare(p,c,n,11235);Native950AbilityLoadout l=c.abilityLoadout(p,n);
   Native950ActionBar.command(p,new String[]{"1","Imbue: Shadows"});f.nativeButton(1430,66,-1,-1);f.drain();
   check(Native950RangedMagicAbilityExpansion.effectTicks(p,"shadows")>0,"actual Shadow Imbued activation for per-hit proof");
   for(int t=0;t<3;t++)step(f,c,n,false);Native950Abilities.setAdrenaline(p,0);
   for(int t=0;t<10&&n.getHitpoints()==50000;t++)step(f,c,n,true);
   check(n.getNextHits().size()==2&&Native950Abilities.adrenaline(p)==190,"Darkfang triggers Shadow Imbued once per arrow plus one basic gain");
   prepare(p,c,n,11235);l=c.abilityLoadout(p,n);use(f,c,n,Native950AbilityBook.byName("Galeshot"));
   for(int t=0;t<3;t++)step(f,c,n,false);n.setHitpoints(50000);
   for(int t=0;t<10&&n.getHitpoints()==50000;t++)step(f,c,n,true);
   check(n.getNextHits().size()==2&&50000-n.getHitpoints()==2*(expected(l,45,55,.5,.5,.1,0)+(int)Math.floor(l.base*.2/10)),"Searing Winds adds20% ability damage separately to both Darkfang arrows");
   fsoa(f,c,n);unit=.5;units.clear();f.drain();check(f.transport.terminalFailure()==null,"encrypted passive/special transport remains healthy");
  }finally{unit=.5;units.clear();Native950Abilities.close(p);c.detach(p);World.removeNative950Npc(n);}
 }}
 private static void fsoa(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n){Player p=f.player;
  for(int id:new int[]{51772,51774,51819,51821,51823,51825,51827,51829,51831,51833,51835,51837,54320,54322,55121,55123,51856}){
   prepare(p,c,n,id);check(Native950WeaponSpecials.selected(p)==Native950RangedMagicWeaponSpecials.INSTABILITY,"exact functional FSOA family"+id);
  }
  for(int id:new int[]{51773,51775,51857}){p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(id));check(!Native950RangedMagicWeaponSpecials.surgingStorm(p),"noted, broken and unpowered FSOA cannot supply passive"+id);}
  prepare(p,c,n,51772);lattice();Native950AbilityLoadout l=c.abilityLoadout(p,n);check(l.surgingStorm&&l.withIngenuity().surgingStorm,"Surging weapon ownership survives the Ingenuity snapshot copy");
  unit=0;use(f,c,n,Native950RangedMagicWeaponSpecials.INSTABILITY);
  check(n.getNextHits().size()==1&&n.getNextHits().get(0).isCriticalHit(),"Instability commits one initial critical at acceptance");
  check(50000-n.getHitpoints()==expected(l,120,140,0,0,.1,.15),"Instability uses current120-140% and additive15% Surging endpoint");
  check(Native950Abilities.adrenaline(p)==500&&Native950OffensiveAbilities.remaining(p,Native950RangedMagicWeaponSpecials.INSTABILITY)==100,"accepted Instability50% cost and100tick cooldown");
  check(Native950RangedMagicWeaponSpecials.instabilityRemaining(p)==50,"Instability starts exact50tick buff");
  int hp=n.getHitpoints();step(f,c,n,false);
  check(n.getNextHits().size()==1&&hp-n.getHitpoints()==expected(l,70,90,0,0,.1,.15),"source critical produces exactly one70-90% surge one tick later");
  check(n.getNextHits().get(0).isCriticalHit(),"Lightning Surge has its own critical flag");hp=n.getHitpoints();step(f,c,n,false);check(n.getHitpoints()==hp,"critical Lightning Surge cannot recursively create another surge");
  // A different functional magic weapon retains the active special, but loses the weapon passive.
  p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(1381));check(Native950RangedMagicWeaponSpecials.instabilityRemaining(p)==48&&!Native950RangedMagicWeaponSpecials.surgingStorm(p),"switching staff preserves Instability and drops Surging Storm");
  use(f,c,n,Native950AbilityBook.byName("Impact"));check(n.getNextHits().size()==1&&n.getNextHits().get(0).isCriticalHit(),"Air staff supplies the entire selected Air Surge rune bill and still admits a real critical ability");hp=n.getHitpoints();step(f,c,n,false);check(hp>n.getHitpoints(),"a different magic weapon still creates Lightning Surge on a real critical");
  // A primary-target Magic channel crit must trigger; the old generic primary flag is not sufficient.
  Native950AbilityUnlocks.grant(p,"smoke_tendrils");use(f,c,n,Native950AbilityBook.byName("Smoke Tendrils"));step(f,c,n,false);check(n.getNextHits().size()==1&&n.getNextHits().get(0).isCriticalHit(),"Smoke Tendrils source critical occurs on its authored first tick");
  hp=n.getHitpoints();step(f,c,n,false);check(n.getNextHits().size()==1&&hp>n.getHitpoints(),"channel primary critical creates a surge on its intervening tick");
  Native950RangedMagicAbilityExpansion.cancel(p);p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(11235));hp=n.getHitpoints();
  for(int i=0;i<10&&n.getHitpoints()==hp;i++)step(f,c,n,true);
  check(n.getNextHits().size()==2&&n.getNextHits().get(0).isCriticalHit(),"non-Magic critical fixture is a real Darkfang attack while Instability is active");
  hp=n.getHitpoints();step(f,c,n,false);check(n.getHitpoints()==hp,"non-Magic criticals cannot create Lightning Surges");
  c.cease(p);for(int i=0;i<60;i++)step(f,c,n,false);
  check(Native950RangedMagicWeaponSpecials.instabilityRemaining(p)==0,"buff expiry has an exact finite lifetime");
  prepare(p,c,n,51772);unit=.5;use(f,c,n,Native950RangedMagicWeaponSpecials.INSTABILITY);hp=n.getHitpoints();step(f,c,n,false);check(n.getHitpoints()==hp,"noncritical initial special creates no surge");
  // Real secondary-target criticals are excluded even while every roll is critical.
  NPC second=NPC.createNative950(12353,new WorldTile(3258,3236,0),1);World.addNative950Npc(second);World.updateEntityRegion(second);c.register(second);second.setHitpoints(50000);
  try{unit=0;use(f,c,n,Native950AbilityBook.byName("Chain"));int secondary=second.getHitpoints();check(secondary<50000,"real Chain hits secondary target");hp=n.getHitpoints();step(f,c,n,false);check(n.getHitpoints()<hp&&second.getHitpoints()==secondary,"only the actual primary target gets a surge after critical Chain");
   p.setAtMultiArea(true);n.setAtMultiArea(true);second.setAtMultiArea(true);
   check(c.attack(p,second)==null&&c.engagedTarget(p)==second,"selected target changes after the accepted primary cast");
   Ability channel=Native950AbilityBook.byName("Asphyxiate");
   c.abilityHit(p,n,100,false,Hit.HitLook.MAGIC_DAMAGE,Native950CombatStyles.MAGIC,channel,true,null,true);
   c.abilityHit(p,second,100,false,Hit.HitLook.MAGIC_DAMAGE,Native950CombatStyles.MAGIC,channel,true,null,false);
   hp=n.getHitpoints();secondary=second.getHitpoints();step(f,c,n,false);
   check(n.getHitpoints()<hp&&second.getHitpoints()==secondary,"explicit accepted primary produces a surge after switching, while the newly selected secondary does not");
   check(c.attack(p,n)==null,"restore original target for reset check");
  }finally{p.setAtMultiArea(false);n.setAtMultiArea(false);World.removeNative950Npc(second);}
  use(f,c,n,Native950AbilityBook.byName("Impact"));Native950Abilities.reset(p);hp=n.getHitpoints();step(f,c,n,false);check(n.getHitpoints()==hp&&Native950RangedMagicWeaponSpecials.instabilityRemaining(p)==0,"reset clears a real pending surge and buff state");
 }
 private static void lattice(){double sum=0;Set<Integer> distinct=new HashSet<>();for(int i=0;i<=100;i++){double value=Native950RangedMagicWeaponSpecials.criticalDamageRoll(true,(i+.5)/101.0);distinct.add((int)Math.round(value*1000));sum+=value;check(Math.abs(value-(.15+i*.001))<1e-12,"Surging discrete value"+i);}check(distinct.size()==101&&Math.abs(sum/101-.2)<1e-12,"Surging101 equiprobable values have20% mean");check(Native950RangedMagicWeaponSpecials.criticalDamageRoll(false,0)==0,"unowned snapshot has no Surging bonus");}
 private static int expected(Native950AbilityLoadout l,int min,int max,double window,double crit,double chance,double extra){int result=Native950OffensiveAbilities.hit(l.base,l.chance,window,crit,chance,l.critLevel,min,max,1,l.prayer,1,extra,l.precise);Native950EclipsedSoul.takeCriticals();return result;}
 private static void prepare(Player p,Native950MeleeCombat c,NPC n,int weapon){units.clear();unit=.5;c.stop(p);Native950Abilities.reset(p);p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetWalkSteps();p.resetMasks();World.updateEntityRegion(p);p.setHitpoints(990);n.setHitpoints(50000);n.resetMasks();
  for(int slot:new int[]{Equipment.SLOT_HAT,Equipment.SLOT_CHEST,Equipment.SLOT_LEGS,Equipment.SLOT_HANDS,Equipment.SLOT_FEET,Equipment.SLOT_AMULET,Equipment.SLOT_RING,Equipment.SLOT_SHIELD})p.getEquipment().getItems().set(slot,null);
  p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,weapon==36609?Native950InventionPerksAcceptance.augmented(11235,0):weapon==51856?Native950InventionPerksAcceptance.augmented(51772,0):new Item(weapon));Native950FeatureState.put(p,8,new Native950ChargePack.Balance(true,Native950ChargePack.START).encode());p.getEquipment().getItems().set(Equipment.SLOT_ARROWS,new Item(882,10000));Native950Magic.setAutocast(p,-1);Native950Abilities.setAdrenaline(p,1000);String refusal=c.attack(p,n);check(refusal==null,"weapon passive encounter admitted: "+refusal);
 }
 private static void use(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n,Ability a){Native950ActionBar.command(f.player,new String[]{"1",Native950WeaponSpecials.owns(a)?"Weapon Special Attack":a.name});f.nativeButton(1430,66,-1,-1);f.drain();check(Native950OffensiveAbilities.pendingAbility(f.player)==a,"encrypted input queues "+a.name);for(int i=0;i<12&&Native950OffensiveAbilities.pending(f.player);i++)step(f,c,n,true);check(!Native950OffensiveAbilities.pending(f.player),"real combat commits "+a.name);}
 private static void step(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n,boolean basic){f.player.resetMasks();n.resetMasks();Native950Abilities.tick(f.player);c.beforeMovement();if(basic)c.afterMovement();else Native950AbilityExpansion.tick(f.player,c,ROLLS);f.drain();}
}



