package com.rs.game.player.client;

import com.rs.game.player.Player;

/** Timed awards use the completed attempt, never a best time lacking mode/party provenance. */
final class Native950AchievementBossSpeed {
    static final class Rule {
        final String boss; final int task,seconds,maxParty; final boolean hard,solo,privateSolo;
        Rule(String boss,int task,int seconds,boolean hard,boolean solo){this(boss,task,seconds,hard,solo,0);}
        Rule(String boss,int task,int seconds,boolean hard,boolean solo,int maxParty){this.boss=boss;this.task=task;this.seconds=seconds;this.hard=hard;this.solo=solo;this.maxParty=maxParty;this.privateSolo=solo&&!"araxxor".equals(boss)&&!"legiones".equals(boss);}
        boolean within(long ticks){return ticks>=0 && ticks<((long)seconds*1000+599)/600;}
    }
    // Additional timings: temp/bosses/wiki/*Speed_Killer.wikitext; Vorkath: runescape.wiki/w/Zemouregal_%26_Vorkath.
    // Reviewed descriptions: runescape.wiki/w/{Kree%27arra,Corporeal_Beast,Araxxi,Solak_achievements}.
    static final Rule[] RULES={
        new Rule("araxxor",3631,300,false,true),
        new Rule("araxxor",3632,180,false,true),
        new Rule("araxxor",3633,102,false,true),
        new Rule("corporeal-beast",3643,60,false,true),
        new Rule("corporeal-beast",3644,30,false,true),
        new Rule("giant-mole",3703,300,false,true),
        new Rule("giant-mole",3704,240,false,true),
        new Rule("giant-mole",3705,360,true,true),
        new Rule("giant-mole",3706,300,true,true),
        new Rule("har-aken",3708,2400,false,false),
        new Rule("har-aken",3709,1800,false,false),
        new Rule("tztok-jad",3715,3600,false,false),
        new Rule("tztok-jad",3716,2700,false,false),
        new Rule("kalphite-king",3719,60,false,false,2),
        new Rule("kalphite-king",3720,30,false,false,2),
        new Rule("kalphite-queen",3726,150,false,true),
        new Rule("kalphite-queen",3727,90,false,true),
        new Rule("king-black-dragon",3729,60,false,true),
        new Rule("king-black-dragon",3730,48,false,true),
        new Rule("legiones",3733,30,false,true),
        new Rule("legiones",3734,18,false,true),
        new Rule("the-magister",3736,45,false,false),
        new Rule("the-magister",3737,30,false,false),
        new Rule("the-magister",3738,12,false,false),
        new Rule("queen-black-dragon",3772,120,false,false),
        new Rule("queen-black-dragon",3773,90,false,false),
        new Rule("rise-of-the-six",3793,60,false,false,4),
        new Rule("rise-of-the-six",3794,18,false,false,4),
        new Rule("rise-of-the-six",3795,6,false,false,4),
        new Rule("solak",3805,360,false,false),
        new Rule("solak",3806,225,false,false),
        new Rule("solak",3807,156,false,false),
        new Rule("zemouregal-vorkath",3918,330,false,false),
        new Rule("zemouregal-vorkath",3919,240,false,false),
        new Rule("zemouregal-vorkath",3920,300,true,false),
        new Rule("zemouregal-vorkath",3921,165,true,false),
        new Rule("zemouregal-vorkath",3922,105,true,false),
        new Rule("general-graardor",3931,42,false,true),
        new Rule("general-graardor",3932,15,false,true),
        new Rule("general-graardor",3933,45,true,true),
        new Rule("general-graardor",3934,24,true,true),
        new Rule("kree-arra",3939,42,false,true),
        new Rule("kree-arra",3940,36,false,true),
        new Rule("kree-arra",3941,60,true,true),
        new Rule("kree-arra",3942,30,true,true),
        new Rule("kril-tsutsaroth",3945,45,false,true),
        new Rule("kril-tsutsaroth",3946,24,false,true),
        new Rule("kril-tsutsaroth",3947,45,true,true),
        new Rule("kril-tsutsaroth",3948,27,true,true),
        new Rule("commander-zilyana",3952,60,false,true),
        new Rule("commander-zilyana",3953,30,false,true),
        new Rule("commander-zilyana",3954,75,true,true),
        new Rule("commander-zilyana",3955,42,true,true),
        // Current Wiki37185177..80/89..92; native Heart admission retains the level80 gates.
        new Rule("gregorovic",3957,120,false,true),
        new Rule("gregorovic",3958,69,false,true),
        new Rule("gregorovic",3959,150,true,false),
        new Rule("gregorovic",3960,108,true,false),
        new Rule("helwyr",3963,120,false,true),
        new Rule("helwyr",3964,45,false,true),
        new Rule("helwyr",3965,150,true,false),
        new Rule("helwyr",3966,90,true,false),
        new Rule("twin-furies",3971,120,false,true),
        new Rule("twin-furies",3972,48,false,true),
        new Rule("twin-furies",3973,60,true,true),
        new Rule("twin-furies",3974,45,true,true),
        new Rule("vindicta-gorvek",3980,105,false,true),
        new Rule("vindicta-gorvek",3981,45,false,true),
        new Rule("vindicta-gorvek",3982,210,true,false),
        new Rule("vindicta-gorvek",3983,120,true,false)
    };
    static final class EnrageRule {
        final String boss;final int task,seconds,enrage;
        EnrageRule(String boss,int task,int seconds,int enrage){this.boss=boss;this.task=task;this.seconds=seconds;this.enrage=enrage;}
    }
    // Wiki Zamorak achievement descriptions and the 29 September 2025 Amascut mastery update.
    static final EnrageRule[] ENRAGE_RULES={
        new EnrageRule("zamorak",3689,390,500),new EnrageRule("zamorak",3690,312,1000),new EnrageRule("zamorak",3691,312,2000),
        new EnrageRule("amascut",4823,600,500),new EnrageRule("amascut",4824,471,1000),new EnrageRule("amascut",4825,471,2000)
    };
    /** Called only after the reward path accepts a real completion and establishes this player's kill credit. */
    static void completed(Player p,Native950BossBattle battle){
        if(p==null||battle==null||battle.closed()||battle.practice()||battle.key()==null||battle.startTick()<0)return;
        Native950AchievementVorago.completed(p,battle);
        long ticks=battle.recordTicks();
        for(Rule rule:RULES)if(rule.boss.equals(battle.key().key)&&rule.hard==battle.hardMode()&&rule.within(ticks)
                &&(!rule.solo||battle.soloAttempt(p))&&(!rule.privateSolo||privateSolo(battle))
                &&(rule.maxParty==0||battle.partyAtMost(p,rule.maxParty)))Native950AchievementEvents.mark(p,rule.task,0);
        int enrage=attemptEnrage(battle);
        for(EnrageRule rule:ENRAGE_RULES)if(rule.boss.equals(battle.key().key)&&enrage>=rule.enrage
                &&ticks>=0&&ticks<((long)rule.seconds*1000+599)/600)Native950AchievementEvents.mark(p,rule.task,0);
        if("amascut".equals(battle.key().key)&&enrage>0)Native950AchievementEvents.atLeast(p,4061,0,enrage);
    }
    private static int attemptEnrage(Native950BossBattle battle){
        Object state=battle.state(Object.class);
        if(state instanceof Native950BZamorakFight)return ((Native950BZamorakFight)state).enrage;
        if(state instanceof Native950BAmascutEncounter)return ((Native950BAmascutEncounter)state).enrage;
        return -1;
    }
    static boolean privateSolo(Native950BossBattle battle){
        return battle.session()!=null&&battle.session().settings().maxPlayers==1;
    }
    private Native950AchievementBossSpeed(){}
}
