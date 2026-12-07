package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Real prayer activation and earned cape identities on the native regeneration/stance clock. */
public final class Native950PrayerRegenerationAuthenticityAcceptance {
    private static int checks;
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;System.out.println("ok "+checks+" "+why);}
    public static void main(String[] args)throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);
        System.out.println("PASS Native950PrayerRegenerationAuthenticityAcceptance "+checks+" checks");System.exit(0);
    }
    private static void run(){try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()) {
        Player p=f.player;f.level(Skills.HITPOINTS,99);f.level(Skills.PRAYER,99);p.getEquipment().getItems().set(Equipment.SLOT_CAPE,null);
        check(cycles(p,false,-1,false,100)==9,"natural regeneration retains90LP in100ticks at9900LP maximum");
        check(cycles(p,false,8,false,100)==18,"Rapid Heal doubles regeneration frequency out of combat");
        check(cycles(p,false,18,false,100)==45,"Rapid Renewal uses2tick intervals out of combat");
        check(cycles(p,false,18,true,100)==0,"Rapid Renewal alone never heals during combat");
        // Master cape variants require120 mastery; keep current Constitution99 for a stable9900LP baseline.
        p.getSkills().setXpWithoutRefresh(Skills.HITPOINTS,200_000_000);
        for(int id:new int[]{9768,9769,31276,34262,34263,53776,53804,53833}) {
            p.getEquipment().getItems().set(Equipment.SLOT_CAPE,new Item(id));
            check(Native950Vitals.constitutionCape(p),"earned verified Constitution cape enables its perk: "+id);
        }
        p.getEquipment().getItems().set(Equipment.SLOT_CAPE,new Item(9768));
        check(cycles(p,false,-1,true,100)==18,"Constitution cape adds0.1percent base healing and permits combat regeneration");
        check(cycles(p,false,18,true,100)==90,"Constitution cape lets Rapid Renewal heal at2tick cadence during combat");
        check(cycles(p,false,8,true,100)==18,"Rapid Heal remains out-of-combat even with Constitution cape");
        check(cycles(p,true,Native950Fortitude.FORTITUDE,true,100)==30,"Fortitude and cape additively restore0.3percent of10900LP baseline each10ticks");
        p.getEquipment().getItems().set(Equipment.SLOT_CAPE,null);
        check(cycles(p,true,Native950Fortitude.FORTITUDE,true,100)==20,"Fortitude alone restores0.2percent of10900LP baseline in combat");
        p.getPrayer().setPrayerpoints(0);Native950Vitals.State s=Native950Vitals.state(p);s.ticks=0;s.carriedLifePoints=0;p.setHitpoints(300);
        for(int i=0;i<100;i++){Native950Abilities.tick(p);Native950Abilities.combatMark(p);Native950Vitals.tick(p);}
        check(p.getHitpoints()==300,"exhausted Fortitude flag cannot regenerate in combat before prayer cleanup");
        p.getEquipment().getItems().set(Equipment.SLOT_CAPE,new Item(9768));f.level(Skills.HITPOINTS,98);p.getSkills().setLevelWithoutRefresh(Skills.HITPOINTS,99);
        check(!Native950Vitals.constitutionCape(p),"temporary99 does not substitute for earned Constitution mastery");f.level(Skills.HITPOINTS,99);
        p.getEquipment().getItems().set(Equipment.SLOT_CAPE,new Item(9768,2));check(!Native950Vitals.constitutionCape(p),"impossible stacked cape cannot grant passive");
        p.getEquipment().getItems().set(Equipment.SLOT_CAPE,new Item(9762));check(!Native950Vitals.constitutionCape(p),"Magic cape does not grant Constitution perk");
        bank(p);
        f.drain();check(f.transport.terminalFailure()==null,"native regeneration and prayer packets stay healthy");Native950Abilities.close(p);
    }}
    private static int cycles(Player p,boolean curses,int prayer,boolean combat,int ticks) {
        p.getPrayer().closeAllPrayers();p.getPrayer().setPrayerBook(curses);p.getPrayer().setPrayerpoints(990);p.setPrayerDelay(-1);
        if(prayer>=0){p.getPrayer().switchPrayer(prayer,false);check(p.getPrayer().usingPrayer(curses?1:0,prayer),"regeneration prayer activated "+prayer);}
        Native950Abilities.close(p);Native950Abilities.attach(p);Native950Vitals.State s=Native950Vitals.state(p);s.ticks=s.restTicks=s.cycles=s.healedLifePoints=0;s.carriedLifePoints=0;p.setHitpoints(300);
        for(int i=0;i<ticks;i++){Native950Abilities.tick(p);if(combat)Native950Abilities.combatMark(p);Native950Vitals.tick(p);}
        return p.getHitpoints()-300;
    }
    private static void bank(Player p) {
        p.getPrayer().closeAllPrayers();Native950Abilities.tick(p);Native950Abilities.combatMark(p);p.setHitpoints(300);
        WorldObject chest=new WorldObject(Native950ActionRouter.BANK_CHEST_ID,10,0,p.getX()+1,p.getY(),p.getPlane());World.spawnObject(chest);
        try {
            check(Native950BankHealing.inBank(p),"actual bank chest supplies bank area fixture");p.getEquipment().getItems().set(Equipment.SLOT_CAPE,null);Native950BankHealing.tick(p);
            check(p.getHitpoints()==300,"combat without cape blocks bank healing");p.getEquipment().getItems().set(Equipment.SLOT_CAPE,new Item(9768));Native950BankHealing.tick(p);
            check(p.getHitpoints()==399,"earned Constitution cape permits normal10percent bank heal while in combat");
        } finally {World.removeObject(chest);}
    }
}
