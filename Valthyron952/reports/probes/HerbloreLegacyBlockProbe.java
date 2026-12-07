package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/**
 * Replays the Herblore block of Native950ProductionAcceptance (lines 78-90), which the program's own
 * pre-existing Fletching failure at line 48 never reaches, so the fourth-pass edit there is verified.
 */
public class HerbloreLegacyBlockProbe {
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{
            try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
                f.level(Skills.HERBLORE,3);f.give(199,1);double herb=f.xp(Skills.HERBLORE);
                f.button(199,1);f.run(8);
                req(f.amount(199)==0&&f.amount(249)==1&&f.xp(Skills.HERBLORE)>herb,"Clean option did not use original herb action/XP");
                f.give(227,1);f.use(249,227);f.choose(0);f.choose(0);f.run(8);
                req(f.amount(249)==0&&f.amount(227)==0&&f.amount(91)==1,"Unfinished guam potion conversion failed");
                f.give(221,1);herb=f.xp(Skills.HERBLORE);f.use(221,91);f.choose(0);f.choose(0);f.run(8);
                req(f.amount(91)==0&&f.amount(221)==0&&f.amount(121)==1&&f.xp(Skills.HERBLORE)>herb&&f.hasStat(Skills.HERBLORE),"Attack potion conversion/XP failed");
                f.give(233,1);f.give(1973,1);herb=f.xp(Skills.HERBLORE);double cooking=f.xp(Skills.COOKING);
                f.use(233,1973);f.choose(0);f.choose(0);f.run(8);
                req(f.amount(1973)==0&&f.amount(1975)==1&&f.amount(233)==1&&f.xp(Skills.HERBLORE)==herb&&f.xp(Skills.COOKING)>cooking,"Chocolate grind quantities/tool/Cooking XP failed");
                System.out.println("PASS: Native950ProductionAcceptance Herblore block (lines 78-90) holds with the fourth-pass table");
            }
            return null;
        }).get(600,TimeUnit.SECONDS);
    }
    private static void req(boolean v,String m){if(!v)throw new AssertionError(m);}
}
