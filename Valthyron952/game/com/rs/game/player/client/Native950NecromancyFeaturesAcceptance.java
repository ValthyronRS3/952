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

/** NECROFEATURES (2 Oct 2026): Occultist's ring Infliction and Zorgoth's soul ring Soul Spring through real encrypted
 * action-bar casts, Slayer Spirit for Necromancy (spectral lens, ensouled lens on slayer helmets, accuracy snapshot),
 * the Occultist's hex/blood necklace recipes and the Warpbane equipment rule. The Daemonheim-floor half of Warpbane runs
 * in Native950WarpbaneFloorAcceptance. */
public final class Native950NecromancyFeaturesAcceptance {
    static final int GUARD=55540,SHIELD=13744,OCCULTIST=56878,ZORGOTH=56771,LENS=57871,ENSOULED=57873,FULL_HELM=15492,REINFORCED=30656;
    static final int KURADAL=9085,GARGOYLE=1610,MINOTAUR=4404;
    private static int checks;
    static void check(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}

    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{
            identities();
            // ring, roll, expected necrosis, expected souls after one real Touch of Death
            ring(-1,.05,4,0);ring(OCCULTIST,.05,6,0);ring(OCCULTIST,.10,4,0);ring(OCCULTIST,.5,4,0);
            ring(ZORGOTH,.01,4,1);ring(ZORGOTH,.05,4,0);ring(ZORGOTH,.5,4,0);
            fingerRefund();
            slayer();necklaces();warpbaneGear();
            austin();bloodNecklace(false);bloodNecklace(true);bloodIncoming();
            return null;}).get(300,TimeUnit.SECONDS);
        System.out.println("PASS Native950NecromancyFeaturesAcceptance "+checks+" checks");System.exit(0);
    }

    static void identities(){
        check(Native950CacheItems.definition(OCCULTIST).getCSOpcode(8928,0)==Native950NecromancyRings.INFLICTION,"Occultist's ring carries Infliction 49828");
        check(Native950CacheItems.definition(ZORGOTH).getCSOpcode(8928,0)==Native950NecromancyRings.SOUL_SPRING,"Zorgoth's soul ring carries Soul Spring 49394");
        check(Native950CacheItems.definition(56770).getCSOpcode(8928,0)==0,"Unupgraded Zorgoth's ring has no Soul Spring");
        check(Native950CacheItems.definition(LENS).getCSOpcode(8928,0)==Native950SlayerHelmet.SLAYER_SPIRIT&&Native950CacheItems.definition(ENSOULED).getCSOpcode(8928,0)==Native950SlayerHelmet.SLAYER_SPIRIT,"Both lenses carry Slayer Spirit 51050");
        for(int id:new int[]{61464,61466,61484,61486,61452,61454,61456,61458,61460,61462})check(Native950CacheItems.definition(id).getCSOpcode(8928,0)==Native950Warpbane.WARPBANE,"Ruinous weapon "+id+" carries Warpbane 2908");
        check(Native950CacheItems.definition(61465).getCSOpcode(8928,0)!=Native950Warpbane.WARPBANE,"Broken ruinous guard has no Warpbane");
        check("Occultist's hex necklace".equals(Native950CacheItems.definition(Native950OccultistNecklaces.HEX).getName())&&"Occultist's blood necklace".equals(Native950CacheItems.definition(Native950OccultistNecklaces.BLOOD).getName())
            &&"Saradomin's hum".equals(Native950CacheItems.definition(Native950OccultistNecklaces.HUM).getName())&&"Chaotic remnant".equals(Native950CacheItems.definition(Native950OccultistNecklaces.REMNANT).getName())
            &&"Blood necklace shard".equals(Native950CacheItems.definition(Native950OccultistNecklaces.SHARD).getName()),"Necklace recipe identities");
        com.rs.cache.loaders.ItemDefinitions blood=Native950CacheItems.definition(Native950OccultistNecklaces.BLOOD);
        check(blood.getCSOpcode(2645,0)==80&&blood.getCSOpcode(2655,0)==Native950OccultistNecklaces.HEX&&blood.getCSOpcode(2656,0)==Native950OccultistNecklaces.SHARD&&blood.getCSOpcode(2697,0)==2000,"Blood necklace cache recipe is 80 Crafting, hex + shard, 200 XP");
    }

    private static Native950MeleeCombat.Rolls rolls(double unit){return new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int m){return m;}public double unit(){return unit;}public double round(){return 1;}};}

    /** One real Touch of Death from the encrypted action bar; stacks are read on the tick the cast resolves. */
    static void ring(int ring,double unit,int necrosis,int souls){
        try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            Player p=f.player;Fight fight=fight(f,unit);
            try{
                if(ring>0)p.getEquipment().getItems().set(Equipment.SLOT_RING,new Item(ring));
                Native950ActionBar.command(p,new String[]{"1","Touch of Death"});Native950Abilities.setAdrenaline(p,0);
                f.nativeButton(1430,66,-1,-1);f.drain();check(Native950OffensiveAbilities.pending(p),"Touch of Death queued by native input");
                for(int i=0;i<12&&Native950NecromancyAbilityExpansion.necrosis(p)==0;i++)fight.tick(f);
                String tag="ring="+ring+" roll="+unit;
                check(Native950NecromancyAbilityExpansion.necrosis(p)==necrosis,tag+": necrosis "+Native950NecromancyAbilityExpansion.necrosis(p)+" expected "+necrosis);
                check(Native950NecromancyAbilityExpansion.souls(p)==souls,tag+": souls "+Native950NecromancyAbilityExpansion.souls(p)+" expected "+souls);
                check(f.transport.terminalFailure()==null,"Native transport healthy "+tag);
                System.out.println("NECRO_RING "+tag+" necrosis="+necrosis+" souls="+souls);
            }finally{fight.close(p);}
        }
    }
    /** Finger of Death consumes six stacks first; Infliction then refunds two (wiki: "effectively refunding 2 stacks"). */
    static void fingerRefund(){
        try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            Player p=f.player;Fight fight=fight(f,.05);
            try{
                p.getEquipment().getItems().set(Equipment.SLOT_RING,new Item(OCCULTIST));
                Native950NecromancyAbilityExpansion.gainNecrosis(p,8);
                Native950ActionBar.command(p,new String[]{"1","Finger of Death"});Native950Abilities.setAdrenaline(p,1000);
                f.nativeButton(1430,66,-1,-1);f.drain();
                for(int i=0;i<12&&Native950NecromancyAbilityExpansion.necrosis(p)==8;i++)fight.tick(f);
                check(Native950NecromancyAbilityExpansion.necrosis(p)==4,"Finger of Death 8-6 then Infliction +2 = 4, was "+Native950NecromancyAbilityExpansion.necrosis(p));
            }finally{fight.close(p);}
        }
    }

    static final class Fight{Native950MeleeCombat c;NPC n;Native950MeleeCombat.Rolls rolls;
        void tick(Native950ProductionUiAcceptance.Fixture f){f.player.resetMasks();n.resetMasks();Native950Abilities.tick(f.player);c.beforeMovement();c.afterMovement();f.drain();}
        void close(Player p){Native950Abilities.close(p);c.detach(p);c.clear();World.removeNative950Npc(n);}}
    static Fight fight(Native950ProductionUiAcceptance.Fixture f,double unit){return fight(f,unit,false);}
    static Fight fight(Native950ProductionUiAcceptance.Fixture f,double unit,boolean boss){
        Player p=f.player;for(int skill:new int[]{Skills.NECROMANCY,Skills.HITPOINTS,Skills.DEFENCE,Skills.MAGIC,Skills.PRAYER})f.level(skill,99);
        p.setHitpoints(990);p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetWalkSteps();World.updateEntityRegion(p);
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(GUARD));p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(SHIELD));
        Fight fight=new Fight();fight.rolls=rolls(unit);fight.c=new Native950MeleeCombat(Thread.currentThread(),fight.rolls);
        fight.n=NPC.createNative950(12353,new WorldTile(3258,3235,0),1);World.addNative950Npc(fight.n);World.updateEntityRegion(fight.n);
        Native950NpcCombatProfile profile=new Native950NpcCombatProfile(12353,1,126,50000,1,1,1,30,3,63,-1,-1,-1,0,0,"Necro features target",false,false,false,3,0,0,1,-1,new int[]{90,90,90,90},0,1,false);
        fight.c.attach(p);if(boss)fight.c.attachEncounter(fight.n,profile,new Native950BossEncounter(){},null);else fight.c.register(fight.n,profile,true);Native950Abilities.attach(p);Native950BuffBar.bootstrap(p);p.getInterfaceManager().registerNativeOpen(1430,1477,71);
        check(fight.c.attack(p,fight.n)==null,"Target acquired");return fight;
    }

    static void slayer(){
        try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            Player p=f.player;int necro=Native950CombatStyles.NECROMANCY,melee=Native950CombatStyles.MELEE;
            p.getNative950Slayer().set(46,KURADAL,100);
            p.getEquipment().getItems().set(Equipment.SLOT_HAT,new Item(LENS));
            check(Native950SlayerHelmet.necromancyTier(p)==1,"Worn spectral lens is Slayer Spirit for Necromancy");
            check(Native950SlayerHelmet.accuracy(p,GARGOYLE,necro)==1.125&&Native950SlayerHelmet.damage(p,GARGOYLE,necro,1000,false,1)==1075,"Lens: +12.5% accuracy, +7.5% damage on task");
            check(Native950SlayerHelmet.damage(p,GARGOYLE,necro,1000,true,1)==1000,"Lens does not boost damage over time");
            check(Native950SlayerHelmet.accuracy(p,MINOTAUR,necro)==1&&Native950SlayerHelmet.damage(p,MINOTAUR,necro,1000,false,1)==1000,"Lens gives nothing off task");
            check(Native950SlayerHelmet.accuracy(p,GARGOYLE,melee)==1,"Lens gives nothing to melee");
            check(Native950AccuracySnapshot.Slayer.capture(p,necro).multiplier(GARGOYLE)==1.125,"Ability accuracy snapshot reads the lens");
            p.getEquipment().getItems().set(Equipment.SLOT_HAT,new Item(ENSOULED));
            check(Native950SlayerHelmet.necromancyTier(p)==1&&Native950SlayerHelmet.accuracy(p,GARGOYLE,necro)==1.125,"Worn ensouled lens has the same passive");
            p.getEquipment().getItems().set(Equipment.SLOT_HAT,new Item(FULL_HELM));
            check(Native950SlayerHelmet.necromancyTier(p)==-1&&Native950SlayerHelmet.accuracy(p,GARGOYLE,necro)==1,"Plain full slayer helmet does not boost Necromancy");
            check(Native950SlayerHelmet.accuracy(p,GARGOYLE,melee)==1.125,"Full slayer helmet still boosts melee");
            check(Native950AccuracySnapshot.Slayer.capture(p,necro).multiplier(GARGOYLE)==1,"Snapshot: no Necromancy helmet boost before the lens");
            p.getInventory().getItems().reset();p.getInventory().addItem(ENSOULED,1);int slot=p.getInventory().getItems().getThisItemSlot(ENSOULED);
            check(Native950SlayerHelmet.handlesLens(ENSOULED,FULL_HELM)&&Native950SlayerHelmet.handlesLens(REINFORCED,ENSOULED),"Lens pairs with full and upgraded helmets");
            check(!Native950SlayerHelmet.handlesLens(LENS,FULL_HELM)&&!Native950SlayerHelmet.handlesLens(ENSOULED,13263),"Only the ensouled lens, only on full slayer helmet variants");
            check(Native950SlayerHelmet.attachLens(p,slot)&&!p.getInventory().containsItem(ENSOULED,1),"Attaching consumes the ensouled lens");
            check(Native950AbilityUnlocks.has(p,Native950SlayerHelmet.LENS_UNLOCK),"Permanent helmet upgrade recorded");
            check(Native950SlayerHelmet.necromancyTier(p)==1&&Native950SlayerHelmet.accuracy(p,GARGOYLE,necro)==1.125&&Native950SlayerHelmet.damage(p,GARGOYLE,necro,1000,false,1)==1075,"Upgraded full slayer helmet boosts Necromancy");
            check(Native950AccuracySnapshot.Slayer.capture(p,necro).multiplier(GARGOYLE)==1.125,"Snapshot reads the upgraded helmet");
            p.getEquipment().getItems().set(Equipment.SLOT_HAT,new Item(REINFORCED));
            check(Native950SlayerHelmet.accuracy(p,GARGOYLE,necro)==1.13&&Native950SlayerHelmet.damage(p,GARGOYLE,necro,1000,false,1)==1080,"Reinforced helmet gives its own equivalent Necromancy boost");
            p.getInventory().addItem(ENSOULED,1);slot=p.getInventory().getItems().getThisItemSlot(ENSOULED);
            check(!Native950SlayerHelmet.attachLens(p,slot)&&p.getInventory().containsItem(ENSOULED,1),"A second lens is refused and kept");
        }
    }

    static void necklaces(){
        try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            Player p=f.player;p.getInventory().getItems().reset();
            p.getInventory().addItem(Native950OccultistNecklaces.HUM,1);p.getInventory().addItem(Native950OccultistNecklaces.REMNANT,1);
            check(Native950OccultistNecklaces.pair(Native950OccultistNecklaces.REMNANT,Native950OccultistNecklaces.HUM),"Remnant on hum is a recipe");
            check(Native950OccultistNecklaces.combine(p,Native950OccultistNecklaces.REMNANT,Native950OccultistNecklaces.HUM),"Hex necklace made");
            check(p.getInventory().containsItem(Native950OccultistNecklaces.HEX,1)&&!p.getInventory().containsItem(Native950OccultistNecklaces.HUM,1)&&!p.getInventory().containsItem(Native950OccultistNecklaces.REMNANT,1),"Hum and remnant become the hex necklace");
            p.getInventory().addItem(Native950OccultistNecklaces.SHARD,1);f.level(Skills.CRAFTING,79);
            check(!Native950OccultistNecklaces.combine(p,Native950OccultistNecklaces.HEX,Native950OccultistNecklaces.SHARD)&&p.getInventory().containsItem(Native950OccultistNecklaces.HEX,1)&&p.getInventory().containsItem(Native950OccultistNecklaces.SHARD,1),"79 Crafting refused, items kept");
            f.level(Skills.CRAFTING,80);double xp=p.getSkills().getXp(Skills.CRAFTING);
            check(Native950OccultistNecklaces.combine(p,Native950OccultistNecklaces.SHARD,Native950OccultistNecklaces.HEX),"Blood necklace made at 80 Crafting");
            check(p.getInventory().containsItem(Native950OccultistNecklaces.BLOOD,1)&&!p.getInventory().containsItem(Native950OccultistNecklaces.HEX,1)&&!p.getInventory().containsItem(Native950OccultistNecklaces.SHARD,1),"Hex and shard become the blood necklace");
            check(Math.abs(p.getSkills().getXp(Skills.CRAFTING)-xp-200)<1e-6,"Exactly 200 Crafting XP, was "+(p.getSkills().getXp(Skills.CRAFTING)-xp));
        }
    }

    static void warpbaneGear(){
        try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            Player p=f.player;
            equip(p,61464,61466);check(Native950Warpbane.bothHands(p),"Ruinous guard + lantern");
            equip(p,61484,61466);check(Native950Warpbane.bothHands(p),"Augmented ruinous guard + lantern");
            equip(p,61456,-1);check(Native950Warpbane.bothHands(p),"Ruinous maul alone (two-handed)");
            equip(p,61464,-1);check(!Native950Warpbane.bothHands(p),"Ruinous guard alone is one hand");
            equip(p,61464,SHIELD);check(!Native950Warpbane.bothHands(p),"Ruinous guard + other off-hand");
            equip(p,GUARD,61466);check(!Native950Warpbane.bothHands(p),"Death guard + ruinous lantern");
            equip(p,61465,61466);check(!Native950Warpbane.bothHands(p),"Broken ruinous guard");
            equip(p,61464,61466);check(Native950Warpbane.outgoingMultiplier(p,null,false)==1,"No Daemonheim creature, no boost");
        }
    }

    // ---- round 2: Austin's Place
    static void austin(){
        try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            Player p=f.player;NPC austin=NPC.createNative950Diagnostic(Native950NecromancyAustin.AUSTIN,new WorldTile(1143,1836,1));
            check("Austin".equals(com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(Native950NecromancyAustin.AUSTIN).getName()),"Austin identity");
            check("Ghost impling jar".equals(Native950CacheItems.definition(Native950NecromancyAustin.JAR).getName())&&"Ectoplasm".equals(Native950CacheItems.definition(Native950NecromancyAustin.ECTOPLASM).getName()),"Jar and ectoplasm identities");
            for(int[] row:Native950NecromancyAustin.STOCK)check(Native950CacheItems.definition(row[0]).getName().startsWith("Ritualist's"),"Stock identity "+row[0]);
            f.level(Skills.NECROMANCY,67);check(!Native950NecromancyAustin.visible(p,austin)&&!Native950BossHooks.visible(p,austin),"Austin hidden below 68 Necromancy (module hook)");
            f.level(Skills.NECROMANCY,68);check(Native950NecromancyAustin.visible(p,austin)&&Native950BossHooks.visible(p,austin),"Austin visible at 68");
            p.getInventory().getItems().reset();p.getInventory().addItem(Native950NecromancyAustin.ECTOPLASM,7500);
            check(!Native950NecromancyAustin.buy(p,Native950NecromancyAustin.MASK,1500)&&p.getInventory().getAmountOf(Native950NecromancyAustin.ECTOPLASM)==7500,"No shop before the ghost impling jar");
            check(!Native950NecromancyAustin.giveJar(p),"No jar, nothing given");
            p.getInventory().addItem(Native950NecromancyAustin.JAR,1);int souls=Native950Rituals.souls(p);
            check(Native950NecromancyAustin.giveJar(p)&&!p.getInventory().containsItem(Native950NecromancyAustin.JAR,1),"Jar handed over");
            check(Native950Rituals.souls(p)==souls+25&&Native950NecromancyAustin.paid(p),"25 souls to the Well of Souls, shop unlocked");
            p.getInventory().addItem(Native950NecromancyAustin.JAR,1);check(!Native950NecromancyAustin.giveJar(p)&&p.getInventory().containsItem(Native950NecromancyAustin.JAR,1),"A second jar is not taken");
            for(int i=0;i<5;i++){int[] row=Native950NecromancyAustin.STOCK[i];check(Native950NecromancyAustin.buy(p,row[0],row[1])&&p.getInventory().containsItem(row[0],1),"Bought "+row[0]);}
            check(p.getInventory().getAmountOf(Native950NecromancyAustin.ECTOPLASM)==0,"Exactly 7,500 ectoplasm spent on the five pieces");
            check(!Native950NecromancyAustin.buy(p,57698,1500),"No ectoplasm, refused");
            p.getInventory().addItem(Native950NecromancyAustin.ECTOPLASM,2500);Native950NecromancyStorage.setMothsCaught(p,69);
            check(!Native950NecromancyAustin.buy(p,Native950NecromancyAustin.ADD_ON,2500)&&p.getInventory().getAmountOf(Native950NecromancyAustin.ECTOPLASM)==2500,"Add-on needs 70 moths");
            Native950NecromancyStorage.setMothsCaught(p,70);
            check(Native950NecromancyAustin.buy(p,Native950NecromancyAustin.ADD_ON,2500)&&p.getInventory().containsItem(Native950NecromancyAustin.ADD_ON,1),"Add-on bought at 70 moths");
            check("Add to mask".equals(Native950CacheItems.definition(Native950NecromancyAustin.ADD_ON).inventoryOptions[0]),"Add-on cache option is Add to mask");
            check(Native950NecromancyAustin.addToMask(p)&&p.getInventory().containsItem(Native950NecromancyAustin.MODIFIED_MASK,1)&&!p.getInventory().containsItem(Native950NecromancyAustin.MASK,1)&&!p.getInventory().containsItem(Native950NecromancyAustin.ADD_ON,1),"Mask + add-on = modified ritualist's mask");
        }
    }
    // ---- round 2: blood necklace passive
    static void bloodNecklace(boolean boss){
        for(int id:new int[]{61114,61115,32694,32695})check(Native950CacheItems.definition(id).getCSOpcode(6186,0)==Native950BloodNecklace.PASSIVE,"Blood necklace passive on "+id);
        try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            Player p=f.player;Fight fight=fight(f,.2,boss);
            try{
                p.getEquipment().getItems().set(Equipment.SLOT_AMULET,new Item(61116));check(!Native950BloodNecklace.active(p),"Empty Occultist's blood necklace has no effect");
                p.getEquipment().getItems().set(Equipment.SLOT_AMULET,new Item(61114));check(Native950BloodNecklace.active(p),"Occultist's blood necklace active");
                check(Native950BloodNecklace.exempt(fight.n)==boss,"Ordinary goblin admitted; a boss encounter not on the exception list is immune");
                p.setHitpoints(500);int hp=fight.n.getHitpoints();
                int dealt=fight.c.abilityHit(p,fight.n,100,false,com.rs.game.Hit.HitLook.MAGIC_DAMAGE,Native950CombatStyles.NECROMANCY);
                int extra=hp-fight.n.getHitpoints()-dealt,healed=p.getHitpoints()-500;
                System.out.println("BLOOD boss="+boss+" hit="+dealt+" necklace="+extra+" healed="+healed);
                if(boss)check(extra==0&&healed==0,"No blood necklace against a non-excepted boss");
                else{
                    check(extra==26&&healed==26,"Roll .2: 260 LP to the target and the same healed ("+extra+","+healed+")");
                    hp=fight.n.getHitpoints();dealt=fight.c.abilityHit(p,fight.n,100,false,com.rs.game.Hit.HitLook.MAGIC_DAMAGE,Native950CombatStyles.NECROMANCY);
                    check(hp-fight.n.getHitpoints()==dealt&&p.getHitpoints()==526,"12-second cooldown blocks a second proc");
                    for(int i=0;i<20;i++)Native950Abilities.tick(p);
                    hp=fight.n.getHitpoints();dealt=fight.c.abilityHit(p,fight.n,100,false,com.rs.game.Hit.HitLook.MAGIC_DAMAGE,Native950CombatStyles.NECROMANCY);
                    check(hp-fight.n.getHitpoints()-dealt==26,"Procs again after 20 ticks");
                    hp=fight.n.getHitpoints();for(int i=0;i<20;i++)Native950Abilities.tick(p);
                    int dot=fight.c.abilityDotHit(p,fight.n,100,false,com.rs.game.Hit.HitLook.MAGIC_DAMAGE,Native950CombatStyles.NECROMANCY);
                    check(hp-fight.n.getHitpoints()==dot,"Damage over time does not proc");
                }
            }finally{fight.close(p);}
        }
    }
    static void bloodIncoming(){
        try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            Player p=f.player;Fight fight=fight(f,.2,false);
            try{
                p.getEquipment().getItems().set(Equipment.SLOT_AMULET,new Item(32694));p.setHitpoints(500);int hp=fight.n.getHitpoints();
                int taken=fight.c.scriptedNpcHit(fight.n,p,30,Native950CombatStyles.MELEE,false,com.rs.game.Hit.HitLook.MELEE_DAMAGE,true);
                System.out.println("BLOOD incoming taken="+taken+" necklace="+(hp-fight.n.getHitpoints())+" hp="+p.getHitpoints());
                check(taken>0&&hp-fight.n.getHitpoints()==26&&p.getHitpoints()==500-taken+26,"When damaged: arcane blood necklace hits the attacker and heals");
            }finally{fight.close(p);}
        }
    }
    static void equip(Player p,int main,int off){p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,main>0?new Item(main):null);p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,off>0?new Item(off):null);}
}
