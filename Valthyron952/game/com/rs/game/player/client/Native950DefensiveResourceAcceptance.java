package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Encrypted damaging Defence casts pay the actual main hand's ammunition and selected spell. */
public final class Native950DefensiveResourceAcceptance {
    private static int checks;
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;System.out.println("ok "+checks+" "+why);}
    private static final class Rolls implements Native950MeleeCombat.Rolls {
        double unit;public boolean accurate(long a,long d){return true;}public int damage(int max){return 0;}
        public double unit(){return unit;}public double round(){return 1;}
    }
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);
        System.out.println("PASS Native950DefensiveResourceAcceptance "+checks+" checks");System.exit(0);
    }
    private static void run(){try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
        Player p=f.player;for(int s:new int[]{Skills.ATTACK,Skills.STRENGTH,Skills.DEFENCE,Skills.HITPOINTS,Skills.RANGE,Skills.MAGIC})f.level(s,99);
        Rolls rolls=new Rolls();Native950MeleeCombat c=new Native950MeleeCombat(Thread.currentThread(),rolls,new Native950MeleeCombat.Rewards(){public void hit(Player p,NPC n,int d){}public void death(NPC n,Player p){}});
        NPC n=NPC.createNative950(12353,new WorldTile(3258,3235,0),1);World.addNative950Npc(n);World.updateEntityRegion(n);
        try{
            p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetWalkSteps();p.setHitpoints(p.getMaxHitpoints());World.updateEntityRegion(p);
            c.attach(p);Native950Abilities.attach(p);Native950Abilities.bootstrap(p);p.getInterfaceManager().registerNativeOpen(1430,1477,71);
            Native950AbilityUnlocks.grant(p,"sacrifice");
            c.register(n,new Native950NpcCombatProfile(12353,1,126,10000,1,1,0,10,3,3,-1,-1,-1,0,0,"Defence resource target",false,false,false,3,0,0,1,-1,new int[]{90,90,90,90},0,1,false),true);
            p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(9185));p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(1173));p.getEquipment().getItems().set(Equipment.SLOT_ARROWS,new Item(9245,20));
            check(c.attack(p,n)==null,"real ranged gear selects admitted target");
            for(String name:new String[]{"Bash","Debilitate","Sacrifice"}){
                p.getEquipment().getItems().set(Equipment.SLOT_ARROWS,null);int hp=n.getHitpoints();cast(f,name);
                refused(p,n,name,hp,"empty crossbow");
                p.getEquipment().getItems().set(Equipment.SLOT_ARROWS,new Item(882,20));cast(f,name);refused(p,n,name,hp,"wrong ammunition family");
                check(p.getEquipment().getItem(Equipment.SLOT_ARROWS).getAmount()==20,"refused "+name+" preserves incompatible arrows");
                p.getEquipment().getItems().set(Equipment.SLOT_ARROWS,new Item(9245,20));rolls.unit=0;cast(f,name);
                check(Native950Abilities.remaining(p,Native950AbilityBook.byName(name))>0&&n.getHitpoints()<hp,"paid ranged "+name+" deals damage");
                check(p.getEquipment().getItem(Equipment.SLOT_ARROWS).getAmount()==19,"ranged "+name+" spends exactly one main-hand bolt");
            }
            p.getEquipment().getItems().set(Equipment.SLOT_ARROWS,new Item(9245,20));int beforeController=n.getHitpoints();
            p.getControlerManager().startControler(new com.rs.game.player.controllers.Controller(){public void start(){}public boolean processButtonClick(int face,int component,int slot,int item,int packet){player.getEquipment().getItems().set(Equipment.SLOT_ARROWS,null);return true;}});
            try{cast(f,"Bash");refused(p,n,"Bash",beforeController,"ammunition removed by controller before commit");}finally{p.getControlerManager().forceStop();}
            p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(863));n.resetMasks();int thrownHp=n.getHitpoints();rolls.unit=0;cast(f,"Debilitate");
            check(p.getEquipment().getItem(Equipment.SLOT_WEAPON)==null&&n.getHitpoints()<thrownHp,"last thrown weapon pays once and retains captured Debilitate damage");
            check(!n.getNextHits().isEmpty()&&n.getNextHits().get(0).getLook()==com.rs.game.Hit.HitLook.RANGE_DAMAGE,"last thrown weapon retains ranged damage style");
            p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(25648));p.getEquipment().getItems().set(Equipment.SLOT_ARROWS,null);
            check(Native950Magic.setAutocast(p,14738),"select actual Air Strike spell");
            Native950Magic.Spell spell=Native950Magic.selected(p);check(spell!=null,"selected spell is available");
            for(String name:new String[]{"Bash","Debilitate","Sacrifice"}){
                clearInventory(p);int hp=n.getHitpoints();cast(f,name);refused(p,n,name,hp,"missing selected-spell runes");
                p.getInventory().items.set(0,new Item(556,20));p.getInventory().items.set(1,new Item(558,20));
                Item[] cost=Native950Magic.cost(p,spell);check(cost!=null&&cost.length>0,"paired spell has payable rune cost");
                int[] before=new int[cost.length];for(int i=0;i<cost.length;i++)before[i]=p.getInventory().getNumberOf(cost[i].getId());
                rolls.unit=0;cast(f,name);check(Native950Abilities.remaining(p,Native950AbilityBook.byName(name))>0&&n.getHitpoints()<hp,"paid magic "+name+" deals damage");
                for(int i=0;i<cost.length;i++)check(p.getInventory().getNumberOf(cost[i].getId())==before[i]-cost[i].getAmount(),"magic "+name+" consumes exactly selected rune cost "+cost[i].getId());
                before=new int[cost.length];for(int i=0;i<cost.length;i++)before[i]=p.getInventory().getNumberOf(cost[i].getId());
                rolls.unit=.5;cast(f,name);check(Native950Abilities.remaining(p,Native950AbilityBook.byName(name))>0,"magic "+name+" accepts nonconsumption roll");
                for(int i=0;i<cost.length;i++)check(p.getInventory().getNumberOf(cost[i].getId())==before[i],"magic "+name+" keeps runes outside15percent roll");
            }
            p.getEquipment().getItems().set(Equipment.SLOT_RING,new Item(19669));p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(45528));
            Native950Abilities.reset(p);Native950Abilities.setAdrenaline(p,999);Native950ActionBar.command(p,new String[]{"1","Rejuvenate"});f.nativeButton(1430,66,-1,-1);f.drain();
            check(Native950Abilities.remaining(p,Native950AbilityBook.byName("Rejuvenate"))==0&&Native950Abilities.adrenaline(p)==999,"Vigour does not reduce defensive ultimate activation requirement");
            Native950Abilities.setAdrenaline(p,1000);f.nativeButton(1430,66,-1,-1);f.drain();
            check(Native950Abilities.remaining(p,Native950AbilityBook.byName("Rejuvenate"))>0&&Native950Abilities.adrenaline(p)==100,"successful Rejuvenate retains exactly10percent with Vigour");
            asylum(f);boosts(f,c,n,rolls);criticals(f,c,n,rolls);precise(f,c,n,rolls);sacrifice(f,c,n,rolls);missedDebilitate(f,c,n,rolls);
            f.drain();check(f.transport.terminalFailure()==null,"Defence resource routes preserve native packet transport");
        }finally{Native950Abilities.close(p);c.detach(p);c.clear();World.removeNative950Npc(n);}
    }}
    private static void asylum(Native950ProductionUiAcceptance.Fixture f){
        Player p=f.player;java.util.Random previous=Native950InventionCombatPerks.random;
        Native950InventionCombatPerks.random=new java.util.Random(){public double nextDouble(){return 0;}};
        try{
            for(int i=0;i<3;i++){
                if(i==2)for(int tick=0;tick<50;tick++)Native950Abilities.tick(p);
                p.getEquipment().getItems().set(Equipment.SLOT_RING,new Item(i==0?32525:44564));Native950Abilities.reset(p);Native950Abilities.setAdrenaline(p,1000);
                Native950ActionBar.command(p,new String[]{"1","Rejuvenate"});f.nativeButton(1430,66,-1,-1);f.drain();
                check(Native950DefensiveAbilities.remaining(p,Native950AbilityBook.byName("Rejuvenate"))>0,"Asylum defensive ultimate cast accepted variant"+i);
                check(Native950Abilities.adrenaline(p)==(i==1?0:150),i==1?"ring swap and ability reset preserve Asylum internal cooldown":"Asylum reduces successful defensive ultimate payment by15points variant"+i);
                check(Native950AdrenalineCost.remaining(p)==50,"Asylum uses exactly fifty-tick internal cooldown variant"+i);
            }
        }finally{Native950InventionCombatPerks.random=previous;p.getEquipment().getItems().set(Equipment.SLOT_RING,null);}
    }
    private static void criticals(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n,Rolls rolls){
        Player p=f.player;rolls.unit=0;p.getEquipment().getItems().set(Equipment.SLOT_RING,null);
        for(boolean smoke:new boolean[]{false,true}){
            if(smoke)Native950TargetModifiers.apply(n,Native950TargetModifiers.SMOKE_CLOUD,"smoke-cloud",Native950TargetModifiers.Stat.CRITICAL_DAMAGE,1.15,120000);
            for(String name:new String[]{"Bash","Debilitate","Sacrifice"}){
                n.resetMasks();Native950AbilityLoadout l=c.abilityLoadout(p,n);check(l!=null&&l.chance>=.01,"critical fixture resolves valid "+name+" potential");
                double base=l.base;if(name.equals("Bash"))base+=Native950CacheItems.definition(1173).getCSOpcode(2870,0)/10.0+p.getSkills().getLevel(Skills.DEFENCE);
                int expected=(int)Math.floor(base*(name.equals("Sacrifice")?.65:.20)*l.chance*l.prayer*(smoke?1.56:1.50)/10);
                int hp=n.getHitpoints();cast(f,name);
                check(hp-n.getHitpoints()==expected,"real "+name+" includes exact melee critical multiplier smoke="+smoke);
                check(n.getNextHits().size()==1&&n.getNextHits().get(0).isCriticalHit(),"real "+name+" publishes one primary critical mark smoke="+smoke);
                check(Native950EclipsedSoul.takeCriticals()==0,"real "+name+" consumes its critical counter smoke="+smoke);
            }
        }
        Native950TargetModifiers.clear(n);
    }
    private static void boosts(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n,Rolls rolls){
        Player p=f.player;rolls.unit=.5;
        Native950AbilityUnlocks.grant(p,"sunshine");Native950AbilityUnlocks.grant(p,"deaths_swiftness");
        for(int style=0;style<3;style++)for(String name:new String[]{"Bash","Debilitate"}){
            Native950Abilities.reset(p);p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(new int[]{45528,9185,25648}[style]));
            p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(1173));
            p.getEquipment().getItems().set(Equipment.SLOT_ARROWS,style==1?new Item(9245,20):null);
            if(style==2){p.getInventory().items.set(0,new Item(556,100));p.getInventory().items.set(1,new Item(558,100));check(Native950Magic.setAutocast(p,14738),"boost fixture selects verified Air Strike");}
            String ultimate=new String[]{"Berserk","Death's Swiftness","Sunshine"}[style];
            Native950Abilities.setAdrenaline(p,1000);Native950ActionBar.command(p,new String[]{"1",ultimate});f.nativeButton(1430,66,-1,-1);f.drain();
            check(Native950OffensiveAbilities.remaining(p,Native950AbilityBook.byName(ultimate))>0,"actual "+ultimate+" activation precedes "+name);
            for(int tick=0;tick<3;tick++){Native950Abilities.tick(p);f.drain();}
            double boost=style==0?1.75:1.5;
            check(style==0?Native950OffensiveAbilities.berserk(p)>0:Native950RangedMagicAbilityExpansion.basicMultiplier(p,style,n)==boost,"personal damage boost is live for "+name);
            Native950AbilityLoadout l=c.abilityLoadout(p,n);check(l!=null,"boosted "+name+" resolves its captured loadout");
            double base=l.base;if(name.equals("Bash"))base+=Native950CacheItems.definition(1173).getCSOpcode(2870,0)/10.0+p.getSkills().getLevel(Skills.DEFENCE);
            int expected=(int)Math.floor(base*.6*l.chance*l.prayer*boost/10),before=n.getHitpoints();
            Native950Abilities.setAdrenaline(p,500);Native950ActionBar.command(p,new String[]{"1",name});f.nativeButton(1430,66,-1,-1);f.drain();
            check(before-n.getHitpoints()==expected,name+" applies "+ultimate+" exactly once to its main-hand damage class");
        }
        Native950Abilities.reset(p);p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(45528));p.getEquipment().getItems().set(Equipment.SLOT_ARROWS,null);
    }
    private static void sacrifice(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n,Rolls rolls){
        Player p=f.player;p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,null);p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,null);rolls.unit=.5;
        p.setHitpoints(100);int before=n.getHitpoints();cast(f,"Sacrifice");int actual=before-n.getHitpoints();
        check(actual>0&&p.getHitpoints()==100+actual/4,"unarmed Sacrifice lands and heals one quarter of its own damage");
        p.setHitpoints(100);n.setHitpoints(10);cast(f,"Sacrifice");
        check(n.isDead()&&p.getHitpoints()==110,"lethal Sacrifice heals all ten removed engine HP");
    }
    private static void precise(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n,Rolls rolls){
        Player p=f.player;f.level(Skills.INVENTION,120);rolls.unit=0;
        Native950FeatureState.put(p,8,new Native950ChargePack.Balance(true,Native950ChargePack.START).encode());
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,Native950InventionPerksAcceptance.augmented(4151,0,Native950InventionPerksAcceptance.perk(Native950InventionPerks.PRECISE,5)));
        for(String name:new String[]{"Bash","Debilitate","Sacrifice"}){
            Native950AbilityLoadout l=c.abilityLoadout(p,n);check(l!=null&&Math.abs(l.precise-.075)<1e-9,"powered Precise5 is captured by "+name);
            double base=l.base;if(name.equals("Bash"))base+=Native950CacheItems.definition(1173).getCSOpcode(2870,0)/10.0+p.getSkills().getLevel(Skills.DEFENCE);
            double minimum=name.equals("Sacrifice")?.70625:.275;
            int expected=(int)Math.floor(base*minimum*l.chance*l.prayer*1.5/10),hp=n.getHitpoints();cast(f,name);
            check(hp-n.getHitpoints()==expected,"real "+name+" uses caster Precise5 minimum window");
        }
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(45528));
    }
    private static void missedDebilitate(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n,Rolls rolls){
        Player p=f.player;p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(45528));p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(1173));
        Native950NpcCombatProfile resistant=new Native950NpcCombatProfile(12353,1,126,10000,1,99,0,10,3,3,-1,-1,-1,0,0,"One-percent boundary target",false,false,false,3,100000000,0,1,-1,new int[]{50,50,50,50},0,1,false);
        c.attachEncounter(n,resistant,new Native950BossEncounter(){},null);check(c.attack(p,n)==null,"live resistant boss target admitted after prior lethal fixture");
        Native950AbilityLoadout l=c.abilityLoadout(p,n);check(l!=null&&l.chance<.01,"resistant boss has below1percent damage potential");
        rolls.unit=0;n.resetMasks();int hp=n.getHitpoints();cast(f,"Debilitate");
        check(n.getHitpoints()==hp&&Native950DefensiveAbilities.remaining(p,Native950AbilityBook.byName("Debilitate"))>0,"missed Debilitate consumes its cooldown without damage");
        check(!Native950DefensiveAbilities.debilitatedBy(p,n)&&Native950DefensiveAbilities.effectRemaining(p,8)==0,"missed Debilitate installs no damage reduction or timer");
        check(Native950EclipsedSoul.takeCriticals()==0,"zero-potential defensive hit produces no critical proc");
        for(com.rs.game.Hit h:n.getNextHits())check(!h.isCriticalHit(),"zero-potential defensive hit publishes no critical mark");
    }
    private static void clearInventory(Player p){for(int i=0;i<28;i++)p.getInventory().items.set(i,null);}
    private static void cast(Native950ProductionUiAcceptance.Fixture f,String name){Native950Abilities.reset(f.player);Native950Abilities.setAdrenaline(f.player,500);f.player.resetMasks();Native950ActionBar.command(f.player,new String[]{"1",name});f.nativeButton(1430,66,-1,-1);f.drain();}
    private static void refused(Player p,NPC n,String name,int hp,String why){check(Native950Abilities.remaining(p,Native950AbilityBook.byName(name))==0&&Native950Abilities.adrenaline(p)==500&&n.getHitpoints()==hp,name+" rejects "+why+" without damage/cooldown/adrenaline");}
}
