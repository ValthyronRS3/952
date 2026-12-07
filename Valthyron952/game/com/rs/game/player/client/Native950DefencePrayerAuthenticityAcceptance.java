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

/** Live-Wiki arithmetic through actual cache gear, encrypted Defence casts, combat hits and native heal marks. */
public final class Native950DefencePrayerAuthenticityAcceptance {
    private static int checks;
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;System.out.println("ok "+checks+" "+why);}
    public static void main(String[] args)throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
        com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);
        System.out.println("PASS Native950DefencePrayerAuthenticityAcceptance "+checks+" checks");System.exit(0);
    }
    private static void run(){
        Native950DefensiveAbilities.verify();Native950CombatUnits.verifyCacheBindings();
        try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            Player p=f.player;
            Native950MeleeCombat c=new Native950MeleeCombat(Thread.currentThread(),new Native950MeleeCombat.Rolls(){
                public boolean accurate(long a,long d){return true;}public int damage(int maximum){return 0;}
                public double unit(){return .5;}public double round(){return 1;}
            },new Native950MeleeCombat.Rewards(){public void hit(Player p,NPC n,int damage){}public void death(NPC n,Player p){}});
            NPC n=NPC.createNative950(12353,new WorldTile(3258,3235,0),1);
            NPC other=NPC.createNative950(12353,new WorldTile(3258,3236,0),1);
            World.addNative950Npc(n);World.updateEntityRegion(n);World.addNative950Npc(other);World.updateEntityRegion(other);
            try{
                for(int skill:new int[]{Skills.ATTACK,Skills.STRENGTH,Skills.DEFENCE,Skills.HITPOINTS,Skills.PRAYER})f.level(skill,99);
                p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetWalkSteps();World.updateEntityRegion(p);
                p.setHitpoints(p.getMaxHitpoints());p.getCombatDefinitions().setAutoRetaliate(false);
                p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(1277));
                p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(1173));
                p.getInterfaceManager().registerNativeOpen(1430,1477,71);
                c.attach(p);c.register(n,profile(),true);c.register(other,profile(),true);
                p.setAtMultiArea(true);n.setAtMultiArea(true);other.setAtMultiArea(true);
                check(c.attack(p,n)==null,"ordinary target selected for native Defence input");

                Native950AbilityLoadout l=c.abilityLoadout(p,n);
                check(l!=null&&l.chance>0&&l.chance<.8,"armoured fixture has partial damage potential: "+(l==null?-1:l.chance));
                double armour=Native950CacheItems.definition(1173).getCSOpcode(2870,0)/10.0;
                check(armour>0,"paired shield carries positive armour in tenths");
                int expected=(int)Math.floor((l.base+armour+99)*.6*l.chance/10);
                int before=n.getHitpoints();cast(f,"Bash");
                check(before-n.getHitpoints()==expected,"Bash adds shield armour once in life points: expected="+expected+" actual="+(before-n.getHitpoints()));
                check(p.getNextAnimation()!=null&&p.getNextAnimation().getIds()[0]==18080,"Bash uses direct cache sequence 18080, including its authored audio");

                prayer(p,true,Native950Fortitude.FORTITUDE);
                check(Native950Fortitude.active(p),"Fortitude activates through current prayer owner");
                check(Math.abs(Native950Fortitude.defensiveHitChance(p,.4)-.44)<1e-10,"Fortitude boosts a 40% defensive hit chance to 44%");
                check(Native950Fortitude.defensiveHitChance(p,.99)==1,"Fortitude caps defensive hit chance at 100%");
                l=c.abilityLoadout(p,n);before=n.getHitpoints();
                expected=(int)Math.floor((l.base+armour+99)*.6*Math.min(1,l.chance*1.1)/10);
                cast(f,"Bash");check(before-n.getHitpoints()==expected,"Fortitude affects real Bash damage potential");
                l=c.abilityLoadout(p,n);before=n.getHitpoints();
                expected=(int)Math.floor(l.base*.6*Math.min(1,l.chance*1.1)/10);
                cast(f,"Debilitate");check(before-n.getHitpoints()==expected,"Fortitude affects real Debilitate damage potential");

                prayer(p,true,Native950CombatPrayer.SOUL_SPLIT);Native950Abilities.reset(p);p.setHitpoints(300);p.resetMasks();
                before=p.getHitpoints();check(c.abilityHit(p,n,100,true)==100,"primary personal hit lands");
                check(p.getHitpoints()==before+10,"primary Soul Split heals 10% of a 1000-LP hit");healMark(p,10);
                p.resetMasks();before=p.getHitpoints();check(c.abilityHit(p,other,100,false)==100,"secondary personal hit lands");
                check(p.getHitpoints()==before+5,"secondary Soul Split heals half");healMark(p,5);
                check(c.attack(p,other)==null,"changing the current target is accepted");
                p.resetMasks();before=p.getHitpoints();check(c.abilityHit(p,n,100,false)==100,"old-target delayed personal hit lands");
                check(p.getHitpoints()==before+5,"old target becomes secondary at impact");healMark(p,5);
                p.resetMasks();before=p.getHitpoints();Native950CombatPrayer.outgoing(p,other,0,0,10000,200);
                check(p.getHitpoints()==before+20,"Soul Split retains pre-reduction healing when actual damage is zero");healMark(p,20);
                p.resetMasks();before=p.getHitpoints();Native950CombatPrayer.outgoing(p,other,0,0,10000,0);
                check(p.getHitpoints()==before&&p.getNextHits().isEmpty(),"zero personal damage creates no healing or splat");
                p.resetMasks();p.setHitpoints(p.getMaxHitpoints()-2);Native950CombatPrayer.outgoing(p,other,100,0,10000,100);
                check(p.getHitpoints()==p.getMaxHitpoints(),"Soul Split caps at actual maximum HP");healMark(p,2);

                check(c.attack(p,n)==null,"ordinary target selected for Classic Soul Split");
                Native950ActionBar.selectMode(p,Native950ActionBar.MODE_CLASSIC);p.setHitpoints(300);p.resetMasks();
                check(c.abilityHit(p,n,400,true)==400&&p.getHitpoints()==340,"ordinary Classic personal4000LP hit heals10percent without diminishing returns");healMark(p,40);
                p.resetMasks();before=p.getHitpoints();check(c.abilityHit(p,other,400,false)==400&&p.getHitpoints()==before+20,"Classic secondary target still receives half healing");healMark(p,20);
                Native950ActionBar.selectMode(p,Native950ActionBar.MODE_REVOLUTION);p.setHitpoints(300);p.resetMasks();
                check(c.abilityHit(p,n,400,true)==400&&p.getHitpoints()==330,"switching to Revolution restores diminishing returns on the same ordinary path");healMark(p,30);
                Native950ActionBar.selectMode(p,Native950ActionBar.MODE_FULL_MANUAL);

                check(c.attack(p,n)==null,"ordinary target selected for overkill healing");n.setHitpoints(100);p.setHitpoints(300);p.resetMasks();
                check(c.abilityHit(p,n,200,true)==100,"ordinary lethal hit clamps actual damage to remaining HP");
                check(p.getHitpoints()==320,"ordinary Soul Split uses personal damage before overkill clamp");healMark(p,20);
                c.stop(p);Native950BossFight boss=c.attachEncounter(other,profile(),new Native950BossEncounter(){},null);
                check(c.attack(p,other)==null,"boss target selected through encounter admission");
                boss.setDefences(Native950BossDefences.builder().hardCap(100).build());p.setHitpoints(300);p.resetMasks();
                check(c.abilityHit(p,other,200,true)==10,"boss hard cap reduces 2000 LP to 100 LP");
                check(p.getHitpoints()==320,"boss Soul Split heals from personal damage before hard cap");healMark(p,20);
                Native950ActionBar.selectMode(p,Native950ActionBar.MODE_CLASSIC);p.setHitpoints(300);p.resetMasks();
                check(c.abilityHit(p,other,400,true)==10&&p.getHitpoints()==340,"Classic boss hard cap reduces actual hit without reducing10percent personal healing");healMark(p,40);
                Native950ActionBar.selectMode(p,Native950ActionBar.MODE_FULL_MANUAL);p.setHitpoints(320);
                boss.setDefences(Native950BossDefences.builder().immune(Native950CombatStyles.MELEE).build());p.resetMasks();
                check(c.abilityHit(p,other,200,true)==0,"boss style immunity prevents actual damage");
                check(p.getHitpoints()==340,"admitted immune boss hit still heals from personal damage");healMark(p,20);
                boss.setUntargetable(true);p.resetMasks();
                check(c.abilityHit(p,other,200,true)==0&&p.getHitpoints()==340&&p.getNextHits().isEmpty(),"untargetable boss rejects attack before any Soul Split healing");
                boss.setUntargetable(false);boss.setDefences(Native950BossDefences.NOTHING);

                prayer(p,false,Native950CombatPrayer.REDEMPTION);p.setHitpoints(49);p.resetMasks();
                check(Native950CombatPrayer.redemption(p,1,1000),"Redemption triggers from a damaging hit below 10%");
                check(p.getHitpoints()==296&&p.getPrayer().getPrayerpoints()==0,"Redemption heals 25 times Prayer and consumes all points");healMark(p,247);
                prayer(p,false,Native950CombatPrayer.REDEMPTION);p.setHitpoints(49);p.resetMasks();
                check(!Native950CombatPrayer.redemption(p,1,60999)&&p.getNextHits().isEmpty(),"Redemption cooldown prevents a second heal splat");
                check(Native950CombatPrayer.redemption(p,1,61000),"Redemption cooldown ends after exactly 60 seconds");healMark(p,247);
                f.drain();check(f.transport.terminalFailure()==null,"encrypted cast and output transport remain healthy");
            }finally{c.detach(p);c.clear();World.removeNative950Npc(n);World.removeNative950Npc(other);Native950BossHitDisplay.clear();}
        }
    }
    private static Native950NpcCombatProfile profile(){
        return new Native950NpcCombatProfile(12353,1,126,10000,1,99,0,10,3,3,-1,-1,-1,0,0,
                "Defence arithmetic target",false,false,false,3,1000,0,1,-1,new int[]{50,50,50,50},0,1,false);
    }
    private static void cast(Native950ProductionUiAcceptance.Fixture f,String name){
        Native950Abilities.reset(f.player);Native950Abilities.setAdrenaline(f.player,1000);f.player.resetMasks();
        Native950ActionBar.command(f.player,new String[]{"1",name});f.nativeButton(1430,66,-1,-1);f.drain();
        check(Native950Abilities.remaining(f.player,Native950AbilityBook.byName(name))>0,"encrypted action bar activates "+name);
    }
    private static void prayer(Player p,boolean curses,int index){
        p.getPrayer().closeAllPrayers();p.getPrayer().setPrayerBook(curses);p.getPrayer().setPrayerpoints(990);p.setPrayerDelay(0);
        p.getPrayer().switchPrayer(index,false);check(p.getPrayer().usingPrayer(curses?1:0,index),"prayer activated "+index);
    }
    private static void healMark(Player p,int expected){
        check(p.getNextHits().size()==1,"one healing hit is published");Hit h=p.getNextHits().get(0);
        check(h.getLook()==Hit.HitLook.HEALED_DAMAGE&&h.getDamage()==expected&&Native950BossHitDisplay.kind(h)==Native950BossHitDisplay.Kind.HEAL,"native HEAL mark reports actual restored HP "+expected);
        check(Native950Hits.from(p).size()==1&&Native950Hits.from(p).refusals()==0,"verified cache hitmark admits healing");
    }
}
