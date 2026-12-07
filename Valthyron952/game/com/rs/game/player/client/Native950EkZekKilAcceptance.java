package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.TemporaryAttributes.Key;
import com.rs.game.player.actions.invention.InventionData;
import com.rs.game.player.client.Native950AbilityBook.Ability;
import java.nio.file.Paths;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/** Exact950 equipment, encrypted special inputs and actual ordinary/boss transactions. */
public final class Native950EkZekKilAcceptance {
    private static int checks;
    private static final Ability SHOWDOWN=Native950MeleeWeaponSpecials.IGNEOUS_SHOWDOWN;
    private static void check(boolean yes,String why){checks++;if(!yes)throw new AssertionError(why);}
    private static final Native950MeleeCombat.Rolls ROLLS=new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int m){return 0;}public double unit(){return .5;}public double round(){return 1;}};
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS Native950EkZekKilAcceptance "+checks+" equipment, real Showdown casts, repeat/refund, personal mark, ordinary/boss damage, lifecycle and typed950 effects checks; headless does not assert rendered/audio playback.");System.exit(0);
    }
    private static void run(){try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
        Player p=f.player;for(int skill:new int[]{Skills.ATTACK,Skills.STRENGTH,Skills.DEFENCE,Skills.HITPOINTS,Skills.PRAYER})f.level(skill,99);
        Native950MeleeCombat c=new Native950MeleeCombat(Thread.currentThread(),ROLLS,new Native950MeleeCombat.Rewards(){public void hit(Player p,NPC n,int d){}public void death(NPC n,Player p){}});
        NPC n=NPC.createNative950(12353,new WorldTile(3258,3235,0),1),other=NPC.createNative950(12353,new WorldTile(3258,3236,0),1);
        Native950NpcCombatProfile profile=new Native950NpcCombatProfile(12353,1,126,50000,1,1,0,10,3,3,-1,-1,-1,0,0,"EZK target",false,false,false,3,0,0,1,-1,new int[]{90,90,90,90},0,1,false);
        World.addNative950Npc(n);World.addNative950Npc(other);World.updateEntityRegion(n);World.updateEntityRegion(other);
        try{
            p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetWalkSteps();World.updateEntityRegion(p);p.setHitpoints(990);
            c.attach(p);c.register(n,profile,true);c.register(other,profile,true);Native950Abilities.attach(p);Native950BuffBar.bootstrap(p);Native950PowersUi.bootstrap(p);
            p.getInterfaceManager().registerNativeOpen(1430,1477,71);Native950ActionBar.command(p,new String[]{"1","Weapon Special Attack"});
            Native950FeatureState.put(p,Native950ChargePack.TAG,new Native950ChargePack.Balance(true,Native950ChargePack.START).encode());
            for(int id:Native950EkZekKil.WEAPONS){p.getEquipment().getItems().set(3,held(id));check(Native950EkZekKil.physical(p)&&Native950WeaponSpecials.selected(p)==SHOWDOWN,"Functional physical950 variant "+id);}
            for(int id:new int[]{52512,52514,52517,52520,52523,52526,52529,52534,52536,52538,52540,52542,52544,54338,54340,55139,55141}){p.getEquipment().getItems().set(3,new Item(id));check(!Native950EkZekKil.physical(p)&&Native950WeaponSpecials.selected(p)!=SHOWDOWN,"Noted/broken/uncharged variant refused "+id);}
            p.getEquipment().getItems().set(3,new Item(52511,2));check(!Native950EkZekKil.physical(p),"Stacked forged weapon refused");
            p.getEquipment().getItems().set(3,new Item(52543));check(!Native950EkZekKil.physical(p),"Missing augmentation metadata refused");
            p.getEquipment().getItems().set(3,held(52543));Native950FeatureState.put(p,Native950ChargePack.TAG,new Native950ChargePack.Balance(true,0).encode());check(!Native950EkZekKil.physical(p),"Unpowered augmented weapon refused");
            Native950FeatureState.put(p,Native950ChargePack.TAG,new Native950ChargePack.Balance(true,Native950ChargePack.START).encode());p.getEquipment().getItems().set(3,new Item(52511));
            check(c.attack(p,n)==null,"Real Showdown encounter acquired");Native950AbilityLoadout load=c.abilityLoadout(p,n);check(load!=null,"Actual EZK combat loadout resolves");
            cast(f,c,n);int first=boosted(load,0);
            check(n.getNextHits().size()==1&&50000-n.getHitpoints()==first,"First cast marks before one260to300percent hit, with exactly12percent increase");
            check(Native950Abilities.adrenaline(p)==500&&Native950OffensiveAbilities.remaining(p,SHOWDOWN)==100,"First cast spends50percent and starts60second cooldown");
            check(Native950BuffBar.shown(p,Native950BuffBar.IGNEOUS_SHOWDOWN_COOLDOWN)==100,"Showdown publishes its verified native cooldown timer");
            check(Native950EkZekKil.rival(p,n)&&!Native950EkZekKil.rival(p,other),"Rival belongs to one exact NPC");presentation(p,n);
            Native950TargetHud.select(p,n);check(p.getVarsManager().getBitValue(58068)==1,"Real rival publishes Flamebound Rival in selected-target HUD");
            ready(f,c,n);cast(f,c,n);
            check(n.getNextHits().size()==4&&50000-n.getHitpoints()==first+3*boosted(load,1),"Repeated cast adds three independent245to265percent hits on the same tick");
            check(Native950Abilities.adrenaline(p)==650,"Repeat cast refunds15percent");
            ready(f,c,n);greaterFury(f,c,n);ready(f,c,n);cast(f,c,n);
            check(n.getNextHits().size()==4&&n.getNextHits().get(0).isCriticalHit(),"Greater Fury guarantees the first repeated Showdown hit");
            for(int i=1;i<4;i++)check(!n.getNextHits().get(i).isCriticalHit(),"Greater Fury does not leak into Showdown bonus hit "+i);
            // A real Natural Instinct activation doubles the later refund, not its cost.
            ready(f,c,n);Native950AbilityUnlocks.grant(p,"natural_instinct");Native950ActionBar.command(p,new String[]{"1","Natural Instinct"});f.nativeButton(1430,66,-1,-1);f.drain();
            check(Native950DefensiveAbilities.adrenalineGain(p,100)==200,"Natural Instinct activated through the native bar");
            Native950ActionBar.command(p,new String[]{"1","Weapon Special Attack"});for(int i=0;i<3;i++)step(f,c,n);c.stop(p);n.setHitpoints(50000);Native950Abilities.setAdrenaline(p,1000);check(c.attack(p,n)==null,"Repeat target reacquired under Natural Instinct");cast(f,c,n);
            check(Native950Abilities.adrenaline(p)==800&&n.getNextHits().size()==4,"Natural Instinct doubles only the15percent Showdown refund to30percent");
            Native950DefensiveAbilities.reset(p,false);c.stop(p);
            p.getEquipment().getItems().set(3,new Item(1215));check(!Native950EkZekKil.rival(p,n),"Physical weapon removal suspends Ashen Vow");Native950TargetHud.select(p,n);check(p.getVarsManager().getBitValue(58068)==0,"Offweapon clears native rival visibility");
            p.getEquipment().getItems().set(3,new Item(52511));check(Native950EkZekKil.rival(p,n),"Re-equipping restores the saved personal rival");Native950TargetHud.select(p,n);check(p.getVarsManager().getBitValue(58068)==1,"Re-equipped rival returns to native HUD");
            Native950Abilities.resurrect(p);check(Native950EkZekKil.rival(p,n),"Player resurrection preserves the mark");
            verifyDamage(p,c,n,other,"ordinary");c.stop(p);Native950BossFight fight=c.attachEncounter(n,profile,new Native950BossEncounter(){},null);check(c.attack(p,n)==null,"Scripted encounter admitted");verifyDamage(p,c,n,other,"boss");
            for(Native950BossAttack.Type type:Native950BossAttack.Type.values()){
                Native950BossAttack.Builder b=Native950BossAttack.of(type).name("EZK incoming "+type).range(1000,1000).accuracy(Native950BossAttack.Accuracy.ALWAYS);
                if(type==Native950BossAttack.Type.TYPELESS)b.hardness(Native950BossAttack.Hardness.SOFT);
                p.setHitpoints(990);int before=p.getHitpoints();check(fight.hit(p,b.build()).applied(),"Boss incoming admitted");int delta=before-p.getHitpoints();check(type==Native950BossAttack.Type.TYPELESS?delta==88:delta>=79&&delta<=80,"Rival incoming reduction applies across every soft combat style: "+type+" damage="+delta);
            }
            p.setHitpoints(990);fight.hit(p,Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("hard exception").range(1000,1000).hardness(Native950BossAttack.Hardness.HARD).build());check(p.getHitpoints()==890,"Hard typeless preserves its explicit bypass");
            Native950EkZekKil.targetGone(n);check(!Native950EkZekKil.rival(p,n),"Completed NPC life invalidates the rival even if its object is reused");Native950TargetHud.select(p,n);check(p.getVarsManager().getBitValue(58068)==0,"Ended NPC life clears native target status");n.setHitpoints(50000);Native950EkZekKil.prepare(p,n,SHOWDOWN);check(!Native950EkZekKil.repeatedCast(p,n),"Respawned same object is a first cast");
            Native950EkZekKil.prepare(p,other,SHOWDOWN);check(Native950EkZekKil.rival(p,other)&&!Native950EkZekKil.rival(p,n)&&!Native950EkZekKil.repeatedCast(p,other),"New target replaces the rival without repeated-cast bonus");
            Native950Abilities.reset(p);check(!Native950EkZekKil.rival(p,other),"Full death/reset clears the personal mark");
            f.drain();check(f.transport.terminalFailure()==null,"Encrypted native transport remains healthy");
        }finally{c.detach(p);c.clear();Native950BossCombat.detach(n);Native950Abilities.close(p);World.removeNative950Npc(n);World.removeNative950Npc(other);}
    }}
    private static void verifyDamage(Player p,Native950MeleeCombat c,NPC n,NPC other,String mode){
        n.setHitpoints(50000);other.setHitpoints(50000);p.setHitpoints(990);p.getPrayer().closeAllPrayers();
        check(c.abilityHit(p,n,100,true,Hit.HitLook.MELEE_DAMAGE,Native950CombatStyles.MELEE)==112,mode+" ordinary melee gains12percent once");
        check(c.abilityDotHit(p,n,100,true,Hit.HitLook.MELEE_DAMAGE,Native950CombatStyles.MELEE)==100,mode+" bleed damage does not gain Ashen Vow");
        for(int style=1;style<4;style++)check(c.abilityHit(p,n,100,true,Native950MeleeCombat.attackLook(style),style)==100,mode+" nonmelee outgoing excluded "+style);
        check(c.abilityHit(p,n,3000,true)==3000,mode+" boosted per-hit damage retains30000LP cap");
        if(mode.equals("ordinary")){
            check(c.abilityHit(p,other,100,false)==100,"Other area target gets no rival boost");
            for(int style=0;style<4;style++){p.setHitpoints(990);int dealt=c.scriptedNpcHit(n,p,100,style,true,Native950MeleeCombat.attackLook(style),false);check(dealt>=79&&dealt<=80,"Ordinary incoming12percent before99Defence reduction: "+style+" damage="+dealt);}
        }
        p.getEquipment().getItems().set(3,new Item(1215));check(c.abilityHit(p,n,100,true)==100,mode+" impact after weapon swap has no passive");p.getEquipment().getItems().set(3,new Item(52511));
    }
    private static int boosted(Native950AbilityLoadout l,int hit){int[] w=Native950MeleeWeaponSpecials.window(SHOWDOWN,hit);int raw=Native950OffensiveAbilities.hit(l.base,l.chance,.5,.5,.1,l.critLevel,w[0],w[1],1,l.prayer,1,0,l.precise);return Math.min(3000,(int)Math.floor(raw*1.12));}
    private static void greaterFury(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n){Native950AbilityUnlocks.grant(f.player,"greater_fury");Native950ActionBar.command(f.player,new String[]{"1","Fury"});f.nativeButton(1430,66,-1,-1);f.drain();check(Native950OffensiveAbilities.pendingAbility(f.player)!=null&&Native950OffensiveAbilities.pendingAbility(f.player).row==10,"Real Greater Fury is queued");for(int i=0;i<8&&Native950OffensiveAbilities.pending(f.player);i++)step(f,c,n);check(!Native950OffensiveAbilities.pending(f.player)&&Native950BuffBar.shown(f.player,Native950BuffBar.GREATER_FURY)==25,"Real Greater Fury has landed");c.stop(f.player);Native950ActionBar.command(f.player,new String[]{"1","Weapon Special Attack"});}
    private static void cast(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n){Native950Abilities.setAdrenaline(f.player,1000);f.nativeButton(1430,57,-1,-1);f.drain();check(Native950OffensiveAbilities.pendingAbility(f.player)==SHOWDOWN,"Native energy meter queues actual Showdown");for(int i=0;i<8&&Native950OffensiveAbilities.pending(f.player);i++)step(f,c,n);check(!Native950OffensiveAbilities.pending(f.player),"Accepted Showdown consumed");c.stop(f.player);}
    private static void ready(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n){c.stop(f.player);for(int i=0;i<3;i++)step(f,c,n);n.setHitpoints(50000);n.resetMasks();Native950OffensiveAbilities.setCooldown(f.player,SHOWDOWN,0);Native950Abilities.setAdrenaline(f.player,1000);check(c.attack(f.player,n)==null,"Next Showdown encounter acquired");}
    private static void step(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n){f.player.resetMasks();n.resetMasks();Native950Abilities.tick(f.player);c.beforeMovement();c.afterMovement();f.drain();}
    private static void presentation(Player p,NPC n){
        check(p.getNextAnimation()!=null&&p.getNextAnimation().getIds()[0]==18540,"Wiki-shared Pulverise animation resolves real EZK profile to18540");
        check(p.getNextGraphics1()!=null&&p.getNextGraphics1().getId()==9079&&Native950CombatGraphics.allows(p,p.getNextGraphics1()),"Authored cast9079 has typed native ownership");
        check(n.getNextGraphics1()!=null&&n.getNextGraphics1().getId()==9080&&Native950CombatGraphics.allows(n,n.getNextGraphics1()),"Authored impact9080 belongs to the victim");
        com.rs.network.protocol.modern950.Native950PlayerMasks.Builder b=com.rs.network.protocol.modern950.Native950PlayerMasks.builder();check(Native950PlayerEffects.append(p,b).graphicsCount()==1,"Exactly one cast9079 survives serialization");
        com.rs.network.protocol.modern950.Native950NpcMasks.Update m=Native950EntityMasks.npcMasks(n,false,p);check(m!=null&&(m.mask()&com.rs.network.protocol.modern950.Native950NpcMasks.MASK_SPOTANIMS)!=0,"Impact9080 survives native NPC serialization");
    }
    private static Item held(int id){Item item=new Item(id);ItemDefinitions d=Native950CacheItems.definition(id);if(d.getCSOpcode(5524,0)==1){InventionData data=new InventionData(0);data.setOriginalItemId(d.getCSOpcode(5525,-1));ConcurrentHashMap<Key,Object> a=new ConcurrentHashMap<>();a.put(Key.ITEM_UUID,UUID.randomUUID());a.put(Key.ITEM_INVENTION_DATA,data);item.setAttributes(a);}return item;}
}
