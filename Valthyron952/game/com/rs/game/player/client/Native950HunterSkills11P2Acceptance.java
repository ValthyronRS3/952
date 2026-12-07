package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import com.rs.game.tasks.WorldTasksManager;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/**
 * SKILLS11P2 hunter acceptance (29 Sep 2026): the second wiki pass, on the real 950 (2721) scene through the Hunter routes
 * with pinned RNG, reusing the pass-1 fixture ({@link Native950HunterSkills11Acceptance.Fixture}).
 * <ul>
 *   <li>Implings: an ordinary impling caught barehanded without a jar in Gielinor pays its wiki jar-page loot straight into
 *       the backpack and the wiki Gielinor XP; with a jar the filled jar; the Puro-Puro id needs net + jar and pays the
 *       Puro-Puro XP; a jar loots from its wiki table (the 910 FlyingEntities buckets are gone).</li>
 *   <li>Provoked creatures: a teased spined larupia attacks its teaser through native combat (the player cannot hit it back),
 *       keeps attacking after jumping over the pit, and a teased larupia that falls in stops.</li>
 *   <li>Anachronia Big Game Hunter: the arcane apoterrasaur arena (bait pad 113804) end to end - level gates, detection and
 *       flight, cut jungle logs and vines, fletch spears, tip them at the poison frogs, build the pressure plate and three
 *       scorpions, arm, bait (7,500 / 15,000 / 30,000 poison damage, 90,000 life points), a second round, skin for the wiki
 *       6,000 Hunter / 800 Slayer XP, the wiki primary drops and a Hunter mark; leaving removes the hunt items.</li>
 * </ul>
 * Fails on master f15ca7d: the ordinary implings still need a net and a jar and loot the 910 buckets; teased creatures never
 * attack (no Native950HunterProvoked).
 */
public final class Native950HunterSkills11P2Acceptance {

    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Usage: Native950HunterSkills11P2Acceptance <cache>");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World owner = Native950World.getInstance();
        owner.execute(() -> {
            try (Native950HunterSkills11Acceptance.Fixture f = new Native950HunterSkills11Acceptance.Fixture()) {
                implings(f);
                provoked(f);
                bigGame(f);
                charmSprites(f);
                hunterCape(f);
                impBox(f);
                taverley(f);
            }
            return null;
        }).get(300, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Scheduler failed");
        System.out.println("PASS: SKILLS11P2 hunter");
    }

    // ------------------------------------------------------------------ implings

    static void implings(Native950HunterSkills11Acceptance.Fixture f) {
        f.clear();
        require(Native950HunterRareImplings.drifted().isEmpty(), "Impling loot names drifted: " + Native950HunterRareImplings.drifted());
        f.moveTo(new WorldTile(2330, 3570, 0));
        f.level(Skills.HUNTER, 36);
        Native950HunterRareImplings.Kind earth = Native950HunterRareImplings.forJar(11244);
        require(earth != null && earth.level == 36 && earth.xp == 177 && earth.puroXp == 126, "Earth impling row is not the wiki 36 / 177 / 126");
        // Gielinor, barehanded, no jar: the loot comes straight out ("Without an empty jar the player will immediately receive
        // the loot from the impling, instead of the impling itself").
        NPC imp = f.spawn(1031, new WorldTile(f.player.getX() + 1, f.player.getY(), 0));
        require(Native950Hunter.isCatchable(imp, 1), "Earth impling Catch not routed");
        require(Native950Hunter.start(f.player, imp, 1), "Barehanded jarless catch refused (910 rule: net + jar)");
        f.player.getActionManager().forceStop();
        double before = f.xp();
        // catch roll 0; main roll 40 = the fifth 1/10 row (mithril stone spirit x1)
        final int[] seq = {0, 40};
        final int[] at = {0};
        require(f.player.getActionManager().setAction(new Native950HunterRareImplings.CatchAction(imp, 1, earth, b -> at[0] < seq.length ? seq[at[0]++] : 0)), "Catch start");
        f.ticks(4);
        require(f.xp() - before == 177.0, "Earth impling Gielinor XP is not the wiki 177: " + (f.xp() - before));
        require(f.count(44805) == 1 && f.count(11244) == 0, "Earth impling direct loot is not the wiki row (mithril stone spirit)");
        // Puro-Puro id: net + jar, 126 XP.
        NPC puro = f.spawn(6058, new WorldTile(f.player.getX() + 1, f.player.getY(), 0));
        f.give(11260, 1);
        require(!Native950Hunter.start(f.player, puro, 1), "Puro-Puro impling caught without a net");
        f.give(10010, 1);
        require(f.items.equip(f.slotOf(10010), 10010).moved == 1, "Net equip failed");
        before = f.xp();
        require(f.player.getActionManager().setAction(new Native950HunterRareImplings.CatchAction(puro, 1, earth, b -> 0)), "Puro-Puro catch start");
        f.ticks(4);
        require(f.xp() - before == 126.0 && f.count(11244) == 1 && f.count(11260) == 0, "Puro-Puro catch is not the jar + 126 XP");
        // The jar loots from the Earth impling jar page (roll 90 = first 1/100 row, iron stone spirit), jar kept (9/10).
        final int[] jseq = {90, 1};
        final int[] jat = {0};
        require(Native950Implings.loot(f.player, f.slotOf(11244), 11244, 3, b -> jat[0] < jseq.length ? jseq[jat[0]++] : 1), "Earth jar loot refused");
        require(f.count(44801) == 1 && f.count(11260) == 1 && f.count(11244) == 0, "Earth jar loot is not the wiki row");
        System.out.println("PASS: implings - earth impling 36, barehanded jarless Gielinor catch = wiki jar-page loot + 177 XP, "
                + "Puro-Puro id needs net + jar and pays 126 XP, jar loot from the jar page");
    }

    // ------------------------------------------------------------------ provoked creatures

    static void tick(Native950HunterSkills11Acceptance.Fixture f, Native950MeleeCombat combat, NPC npc) {
        combat.beforeMovement(); f.player.processEntity(); npc.processNative950Movement(); combat.afterMovement();
        WorldTasksManager.processTasks(); Native950HunterSkills11.tick();
        f.player.processEntityUpdate(); f.player.resetMasks(); npc.resetMasks();
        f.channel.flush(); f.channel.runPendingTasks(); while (f.channel.readOutbound() != null) { }
    }

    static void provoked(Native950HunterSkills11Acceptance.Fixture f) {
        f.clear();
        Native950HunterPitfall.forget();
        Native950MeleeCombat combat = Native950World.getInstance().nativeCombat();
        combat.rollsForTest(new Native950MeleeCombat.Rolls() {
            public boolean accurate(long attack, long defence) { return true; }
            public int damage(int maximum) { return maximum; }
        });
        try {
            for (int skill : new int[]{Skills.ATTACK, Skills.STRENGTH, Skills.DEFENCE, Skills.HITPOINTS}) f.level(skill, 99);
            f.player.setHitpoints(9900);
            combat.attach(f.player);
            for (Native950HunterProvoked.Row r : Native950HunterProvoked.rows().values())
                require(Native950HunterProvoked.profile(r.npcId) != null, "Provoked row drifted from the cache: " + r.name);
            require(Native950HunterProvoked.profile(5104).maxHitLifePoints() == 384, "Larupia max hit is not the cache store 384");
            WorldObject pit = f.scenery(19261, 2538, 2899);
            int varbit = pit.getDefinitions().configFileId;
            f.moveTo(new WorldTile(2536, 2899, 0));
            f.level(Skills.HUNTER, 31);
            f.give(1511, 2); f.give(946, 1); f.give(10029, 1);
            require(f.click(pit, 3), "Pit build refused");
            NPC larupia = f.spawn(5104, new WorldTile(2533, 2899, 0));
            require(Native950Hunter.start(f.player, larupia, 1), "Tease refused");
            require(Native950HunterProvoked.engaged(larupia, f.player), "The teased larupia is not attacking its teaser");
            require(combat.targets.get(f.player) == null, "The player can fight back a creature that cannot be attacked");
            int hp = f.player.getHitpoints();
            for (int i = 0; i < 12 && f.player.getHitpoints() == hp; i++) tick(f, combat, larupia);
            int lost = hp - f.player.getHitpoints();
            require(lost > 0, "The teased larupia never hit its teaser");
            // Pinned max-damage rolls: one hit = the profile maximum (384 LP = 38 engine units of 10 LP).
            require(lost == Native950HunterProvoked.profile(5104).maxHit, "Larupia hit is not its 384 LP maximum: " + lost);
            require(larupia.getHitpoints() > 0 && !larupia.isDead(), "Larupia damaged");
            // Jump fails: it jumps over the pit and attacks again once the jump has landed.
            f.player.setNextWorldTile(null);
            Native950HunterPitfall.rolls = bound -> bound - 1;
            require(f.click(pit, 1), "Jump refused");
            f.player.setNextWorldTile(null);
            require(f.player.getX() == 2540, "Player did not jump across: " + f.player.getX());
            require(f.player.getVarsManager().getBitValue(varbit) == Native950HunterPitfall.SPIKED, "Pit changed on a jump-over");
            require(Native950HunterPitfall.chase(larupia) != null, "The chase ended when the larupia jumped the pit");
            for (int i = 0; i < 4; i++) tick(f, combat, larupia);
            require(Native950HunterProvoked.engaged(larupia, f.player), "The larupia did not attack again after jumping the pit");
            hp = f.player.getHitpoints();
            for (int i = 0; i < 20 && f.player.getHitpoints() == hp; i++) tick(f, combat, larupia);
            require(f.player.getHitpoints() < hp, "The larupia did not hit after jumping the pit");
            // A fresh larupia falls in and stops attacking.
            Native950HunterPitfall.rolls = bound -> 0;
            f.moveTo(new WorldTile(2536, 2899, 0));
            NPC second = f.spawn(5104, new WorldTile(2535, 2898, 0));
            require(Native950Hunter.start(f.player, second, 1), "Second tease refused");
            require(Native950HunterProvoked.engaged(second, f.player) && !Native950HunterProvoked.engaged(larupia, f.player), "Teasing a second larupia did not move the attack");
            require(f.click(pit, 1), "Second jump refused");
            f.player.setNextWorldTile(null);
            require(f.player.getVarsManager().getBitValue(varbit) == Native950HunterPitfall.CAUGHT, "Larupia not caught");
            require(!Native950HunterProvoked.engaged(second, f.player), "A caught larupia still attacks");
            double before = f.xp();
            require(f.click(pit, 2), "Dismantle refused");
            require(f.xp() - before == 165.0, "Spined larupia XP is not the wiki 165");
            System.out.println("PASS: provoked creatures - teased spined larupia attacks through native combat (max 384, no player "
                    + "target), keeps attacking after jumping the pit, a caught larupia stops; kyatt/graahk rows verified");
        } finally {
            combat.detach(f.player);
            combat.rollsForTest(null);
            Native950HunterPitfall.rolls = bound -> java.util.concurrent.ThreadLocalRandom.current().nextInt(bound);
        }
    }

    // ------------------------------------------------------------------ Anachronia Big Game Hunter

    static int vb(WorldObject o) { return o.getDefinitions().configFileId; }
    static void activity(Native950HunterSkills11Acceptance.Fixture f, boolean started, String what) {
        require(started, what + " refused");
        Native950ProductionMenu menu=f.player.getInterfaceManager().getNative950ProductionMenu();
        if(menu!=null&&menu.isNativeOpen()){
            require(menu.currentCategoryId()==15266,"BGH Fletch uses original spear category");
            menu.handle((com.rs.network.protocol.modern950.Native950Actions.InterfaceAction)com.rs.network.protocol.modern950.Native950Actions.decode(18,new byte[]{(byte)255,(byte)255,(byte)255,91,5,20,0,0,0}));
            menu.handle((com.rs.network.protocol.modern950.Native950Actions.DialogueClickAction)com.rs.network.protocol.modern950.Native950Actions.decode(101,new byte[]{5,90,0,30,(byte)255,127}));
        }
        for (int i = 0; i < 25 && f.player.getActionManager().getAction() != null; i++) f.ticks(1);
        require(f.player.getActionManager().getAction() == null, what + " did not finish");
    }

    static void nearTrap(Native950HunterSkills11Acceptance.Fixture f,WorldObject o){
        for(int dx=-2;dx<=3;dx++)for(int dy=-2;dy<=3;dy++){int x=o.getX()+dx,y=o.getY()+dy;if(!com.rs.game.World.isFloorFree(o.getPlane(),x,y,1))continue;f.moveTo(new WorldTile(x,y,o.getPlane()));if(Native950Mining.inReach(f.player,o))return;}throw new AssertionError("No valid scorpion approach");
    }
    static void bigGame(Native950HunterSkills11Acceptance.Fixture f) {
        if(f.player.getNative950Dialogues()==null)f.player.setNative950Dialogues(new Native950Dialogues(f.player,f.channel,()->{}));
        if(f.player.getInterfaceManager().getNative950ProductionMenu()==null)new Native950ProductionMenu(f.player,f.player.getNative950Dialogues());
        f.clear();
        Native950HunterBigGame.forget();
        require(Native950HunterBigGame.drifted().isEmpty(), "Big Game Hunter loot names drifted: " + Native950HunterBigGame.drifted());
        Native950HunterBigGame.Dino arcane = Native950HunterBigGame.dinos().get("Arcane apoterrasaur");
        require(arcane != null && arcane.playable() && arcane.hunter == 75 && arcane.slayer == 55 && arcane.hunterXp == 6000 && arcane.slayerXp == 800
                && arcane.bait == 383, "Arcane apoterrasaur row is not the wiki 75/55, 6,000/800, raw shark");
        WorldObject pad = f.scenery(113804, 5333, 2315);
        WorldObject plate = f.scenery(113837, 5343, 2335);
        WorldObject tree = f.scenery(113822, 5317, 2332), vine = f.scenery(113825, 5356, 2314);
        WorldObject[] rubble = {f.scenery(113832, 5334, 2328), f.scenery(113830, 5343, 2345), f.scenery(113831, 5353, 2329)};
        f.moveTo(new WorldTile(5333, 2317, 0));
        require(Native950HunterTraps.handles(pad, 1) && Native950HunterTraps.handles(plate, 1) && Native950HunterTraps.handles(rubble[0], 1),
                "Big Game Hunter objects are not routed through the Hunter object route");
        f.level(Skills.HUNTER, 74); f.level(Skills.SLAYER, 55); f.level(Skills.WOODCUTTING, 60);
        f.give(383, 3); f.give(1351, 1);
        Native950HunterBigGame.rolls = b -> b == 160 ? 50 : 0; // 5 hunts, golden weak / phantasmal average / sky-blue resisted, one dinosaur
        require(!Native950HunterTraps.interact(f.player, pad, 1) && Native950HunterBigGame.encounter(f.player) == null, "Encounter started below Hunter 75");
        f.level(Skills.HUNTER, 75);
        require(Native950HunterTraps.interact(f.player, pad, 1), "Start encounter refused");
        Native950HunterBigGame.Encounter e = Native950HunterBigGame.encounter(f.player);
        require(e != null && e.active && e.dinosaurs == 1 && e.hp == 90000, "Encounter not started with one 90,000 life point dinosaur");
        require(f.player.getVarsManager().getBitValue(vb(tree)) == 1 && f.player.getVarsManager().getBitValue(vb(vine)) == 2
                && f.player.getVarsManager().getBitValue(vb(rubble[0])) == 1 && f.player.getVarsManager().getBitValue(vb(plate)) == 1,
                "Arena multilocs not published (tree/vine/rubble/plate)");
        NPC dino = Native950HunterBigGame.dino(e);
        require(dino != null && dino.getId() == 26430 && Native950QuestNpcs.visible(f.player, dino), "Private arcane apoterrasaur not spawned");
        // Detection: 10 ticks inside its circle and it flees; the next encounter has a single dinosaur.
        f.moveTo(new WorldTile(dino.getX(), dino.getY() - 3, 0));
        for (int i = 0; i < 10; i++) Native950HunterBigGame.tick();
        require(!e.active && e.failedLast, "The dinosaur did not flee after 10 ticks in its detection circle");
        f.moveTo(new WorldTile(5333, 2317, 0));
        Native950HunterBigGame.rolls = b -> 0; // would be a triple, but a failed hunt forces a single
        require(Native950HunterTraps.interact(f.player, pad, 1) && e.active && e.dinosaurs == 1, "Restart after a flight is not a single dinosaur");
        // Materials: 9 jungle logs, 3 vines, 5 spears.
        f.player.getSkills().setXpWithoutRefresh(Skills.WOODCUTTING, Skills.getXPForLevel(Skills.WOODCUTTING, 60));
        double wc = f.player.getSkills().getXp(Skills.WOODCUTTING);
        require(Native950HunterBigGame.object(f.player, tree, 1), "Cut tree refused");
        for (int i = 0; i < 80 && f.count(47942) < 9; i++) f.ticks(1);
        f.player.getActionManager().forceStop();
        require(f.count(47942) == 9, "Jungle logs not cut: " + f.count(47942));
        require(f.player.getSkills().getXp(Skills.WOODCUTTING) - wc == 9 * 60, "Woodcutting XP is not the level per log");
        require(Native950HunterBigGame.object(f.player, vine, 1), "Cut vines refused");
        for (int i = 0; i < 40 && f.count(47943) < 3; i++) f.ticks(1);
        f.player.getActionManager().forceStop();
        require(f.count(47943) == 3, "Vines not cut");
        double fl = f.player.getSkills().getXp(Skills.FLETCHING);
        activity(f, Native950HunterBigGame.fletch(f.player, f.slotOf(47942), 47942, "Fletch-3"), "Fletch-3");
        activity(f, Native950HunterBigGame.fletch(f.player, f.slotOf(47942), 47942, "Fletch"), "Fletch");
        activity(f, Native950HunterBigGame.fletch(f.player, f.slotOf(47942), 47942, "Fletch"), "Fletch");
        require(f.count(47944) == 5 && f.count(47942) == 4 && f.player.getSkills().getXp(Skills.FLETCHING) - fl == 50, "Wooden spears not fletched at 10 XP each");
        // Poison: golden x2, phantasmal x2, sky-blue x1.
        int[] want = {26439, 26439, 26440, 26440, 26441};
        for (int w : want) {
            NPC frog = null;
            java.util.List<NPC> frogs = Native950HunterBigGame.frogs(f.player);
            for (NPC n : frogs) if (n.getId() == w) { frog = n; break; }
            require(frog != null, "No fresh frog " + w + " among " + frogs.size());
            int slot = Native950HunterBigGame.frogSlot(f.player, frog);
            f.moveTo(new WorldTile(frog.getX() + 1, frog.getY(), 0));
            activity(f, Native950HunterBigGame.npc(f.player, frog, 1), "Extract poison " + w);
            NPC green = Native950QuestNpcs.find(f.player, Native950HunterBigGame.TAG_FROG + slot);
            require(green != null && green.getId() == 26442 && e.depletedUntil.containsKey(slot), "The frog did not turn green (depleted)");
            require(!Native950HunterBigGame.npc(f.player, green, 1), "A depleted frog gave poison");
        }
        require(f.count(47945) == 2 && f.count(47946) == 2 && f.count(47947) == 1 && f.count(47944) == 0, "Poison spears wrong");
        f.moveTo(new WorldTile(5333, 2317, 0));
        double hunter = f.xp();
        activity(f, Native950HunterBigGame.object(f.player, plate, 1), "Build pressure plate");
        require(f.player.getVarsManager().getBitValue(vb(plate)) == Native950HunterBigGame.PLATE_BUILT, "Pressure plate not built");
        for (WorldObject r : rubble) activity(f, Native950HunterBigGame.object(f.player, r, 1), "Build scorpion");
        require(f.count(47942) == 0 && f.count(47943) == 0, "Scorpions/plate did not use 4 logs + 3 vines");
        // Discovery round: golden, phantasmal, sky-blue = 30,000 + 15,000 + 7,500.
        nearTrap(f,rubble[0]); activity(f, Native950HunterBigGame.object(f.player, rubble[0], 2), "Arm (golden)");
        nearTrap(f,rubble[1]); activity(f, Native950HunterBigGame.object(f.player, rubble[1], 3), "Arm (phantasmal)");
        nearTrap(f,rubble[2]); activity(f, Native950HunterBigGame.object(f.player, rubble[2], 4), "Arm (sky-blue)");
        require(f.player.getVarsManager().getBitValue(vb(rubble[2])) == Native950HunterBigGame.ARMED, "Scorpion not armed");
        activity(f, Native950HunterBigGame.object(f.player, plate, 1), "Bait");
        require(e.hp == 90000 - 52500 && f.count(383) == 2, "Discovery round is not 52,500 damage / one raw shark: " + e.hp);
        require(f.player.getVarsManager().getBitValue(vb(rubble[0])) == 1 && f.player.getVarsManager().getBitValue(vb(rubble[1])) == 2, "Scorpion destroy/keep states wrong");
        // Second round: the two standing scorpions, golden + phantasmal = 45,000 >= 37,500.
        nearTrap(f,rubble[1]); activity(f, Native950HunterBigGame.object(f.player, rubble[1], 2), "Arm (golden) 2");
        nearTrap(f,rubble[2]); activity(f, Native950HunterBigGame.object(f.player, rubble[2], 3), "Arm (phantasmal) 2");
        activity(f, Native950HunterBigGame.object(f.player, plate, 1), "Bait 2");
        require(e.dead && e.corpse != null && e.corpse.getId() == 113852, "The arcane apoterrasaur was not slain / no carcass");
        require(f.xp() - hunter == 250 * 11, "Trap XP is not 250 per plate/scorpion/arm/bait: " + (f.xp() - hunter));
        // Skin: wiki XP, primary drops (pinned minimums), first secondary row, no tertiary, one Hunter mark.
        Native950HunterBigGame.rolls = b -> b == 101 || b == 100 || b == 20 || b == 65 || b == 150 ? b - 1 : 0;
        hunter = f.xp(); double slayer = f.player.getSkills().getXp(Skills.SLAYER);
        f.moveTo(new WorldTile(e.corpse.getX()+1,e.corpse.getY(),0));
        activity(f, Native950HunterBigGame.object(f.player, e.corpse, 1), "Skin");
        require(f.xp() - hunter == 6000 && f.player.getSkills().getXp(Skills.SLAYER) - slayer == 800, "Skinning XP is not the wiki 6,000 Hunter / 800 Slayer");
        require(f.count(48024) == 1 && f.count(47948) == 1 && f.count(48075) == 3 && f.count(48028) == 50 && f.count(1620) == 5 && f.count(49566) == 0,
                "Arcane apoterrasaur drops are not the wiki primary + secondary rows");
        require(Native950HunterBigGame.marks(f.player) == 1 && Native950HunterBigGame.skinned(f.player) == 1, "No Hunter mark saved (tag 125)");
        require(!e.active && e.corpse == null, "Encounter not complete after skinning");
        // Leaving the arena ends it and removes the hunt items.
        f.give(47942, 2);
        f.moveTo(new WorldTile(5333, 2260, 0));
        Native950HunterBigGame.tick();
        require(Native950HunterBigGame.encounter(f.player) == null && f.count(47942) == 0 && f.player.getVarsManager().getBitValue(vb(plate)) == 0,
                "Leaving the arena did not end the hunt / remove the jungle logs / reset the arena");
        Native950HunterBigGame.rolls = b -> java.util.concurrent.ThreadLocalRandom.current().nextInt(b);
        System.out.println("PASS: Big Game Hunter - arcane apoterrasaur arena 113804: 75/55 gate, detection (10 ticks) and flight, "
                + "logs/vines/spears/frog poison, plate + 3 scorpions, 52,500 + 45,000 of 90,000, 250 XP per trap step, skin 6,000 / 800 XP, "
                + "wiki drops, Hunter mark saved, leaving clears the hunt items");
    }

    // ------------------------------------------------------------------ charm sprites

    static void charmSprites(Native950HunterSkills11Acceptance.Fixture f) {
        f.clear();
        Native950HunterCharmSprites.forget();
        f.moveTo(new WorldTile(2402, 3374, 0));
        require(com.rs.game.World.isFloorFree(0, 2403, 3374, 1), "Yaktwee's wiki tile 2403,3374 is blocked");
        NPC yaktwee = f.spawn(12337, new WorldTile(2403, 3374, 0));
        require(Native950Hunter.isCatchable(yaktwee, 3) && Native950Hunter.isCatchable(yaktwee, 1), "Yaktwee not routed");
        f.player.getSkills().setXpWithoutRefresh(Skills.HUNTER, Skills.getXPForLevel(Skills.HUNTER, 71));
        f.player.getSkills().setLevelWithoutRefresh(Skills.HUNTER, 71);
        f.give(995, 4000);
        require(!Native950Hunter.start(f.player, yaktwee, 3) && f.count(19808) == 0, "Yaktwee traded below Hunter 72");
        f.player.getSkills().setXpWithoutRefresh(Skills.HUNTER, Skills.getXPForLevel(Skills.HUNTER, 72));
        f.player.getSkills().setLevelWithoutRefresh(Skills.HUNTER, 72);
        require(Native950Hunter.start(f.player, yaktwee, 3) && Native950ShopUi.viewing(f.player) == Native950HunterYaktwee.store(false), "Yaktwee native stall not opened");
        require(Native950ShopTransactions.buy(f.player,Native950ShopUi.viewing(f.player),1,1) && f.count(19808) == 1 && f.count(995) == 2000, "Yaktwee stick not sold for 2,000");
        require(Native950ShopTransactions.buy(f.player,Native950ShopUi.viewing(f.player),0,1) && f.count(19805) == 1 && f.count(995) == 0, "Sprite lure not sold for 2,000");
        f.player.closeInterfaces();f.moveTo(new WorldTile(2402,3372,0));
        WorldObject bush = f.scenery(26808, 2403, 3372);
        require(Native950HunterTraps.handles(bush, 1), "Neverberry bush Target not routed");
        require(!Native950HunterTraps.interact(f.player, bush, 1), "Bush targeted without a wielded yaktwee stick");
        require(f.items.equip(f.slotOf(19808), 19808).moved == 1, "Yaktwee stick would not wield");
        Native950HunterCharmSprites.rolls = b -> 0; // both Hunter rolls pass at 72: three sprites; gold slice + mystical slice each
        require(Native950HunterTraps.interact(f.player, bush, 1) && f.count(19805) == 0, "Lure not thrown");
        f.ticks(3);
        require(f.count(19805) == 1, "Lure not recovered after the explosion");
        NPC g = Native950HunterCharmSprites.sprite(f.player, 0), t = Native950HunterCharmSprites.sprite(f.player, 1), s = Native950HunterCharmSprites.sprite(f.player, 2);
        require(g != null && g.getId() == 12342 && t != null && t.getId() == 12343 && s != null && s.getId() == 12344, "Three sprites (gleaelg, tranart, slithtils) not spawned");
        require(Native950QuestNpcs.visible(f.player, g), "Sprites are not the player's private NPCs");
        double before = f.xp();
        for (NPC n : new NPC[]{g, t, s}) require(Native950Hunter.isCatchable(n, 1) && Native950Hunter.start(f.player, n, 1), "Sprite Target refused " + n.getId());
        require(f.xp() - before == 145.5 + 222 + 400, "Charm sprite XP is not the wiki 145.5 / 222 / 400: " + (f.xp() - before));
        require(f.count(19809) == 3 && f.count(28085) == 3, "Charm slices wrong (gold + mystical each)");
        require(java.util.Arrays.equals(Native950HunterCharmSprites.counts(f.player), new int[]{1, 1, 1}), "Catch counts not saved (tag 126)");
        // One sprite at level 1-roll failure: the Hunter rolls fail -> a single gleaelg.
        Native950HunterCharmSprites.rolls = b -> b - 1;
        require(Native950HunterTraps.interact(f.player, bush, 1), "Second throw refused");
        f.ticks(3);
        require(Native950HunterCharmSprites.sprite(f.player, 0) != null && Native950HunterCharmSprites.sprite(f.player, 1) == null, "Failed rolls did not give a single sprite");
        Native950QuestNpcs.remove(f.player, Native950HunterCharmSprites.TAG_SPRITE);
        // 1,000 sprites: Yaktwee enhances the wielded stick.
        Native950FeatureState.put(f.player, Native950HunterCharmSprites.TAG,
                java.nio.ByteBuffer.allocate(13).put((byte) 1).putInt(500).putInt(300).putInt(200).array());
        f.moveTo(new WorldTile(2402,3374,0));
        require(Native950Hunter.start(f.player, yaktwee, 1) && f.player.getEquipment().getWeaponId() == 19808, "Yaktwee upgrade did not wait for confirmation");
        Native950PofDialogue.current(f.player).proceed();Native950PofDialogue.current(f.player).choose(0);
        require(f.player.getEquipment().getWeaponId() == 28084, "Yaktwee did not enhance the stick at 1,000 sprites");f.player.getDialogueManager().finishDialogue();
        Native950HunterCharmSprites.rolls = b -> java.util.concurrent.ThreadLocalRandom.current().nextInt(b);
        System.out.println("PASS: charm sprites - Yaktwee (72 Hunter) sells stick + lure for 2,000 each, neverberry bush 26808, lure thrown/recovered, "
                + "stat_random rolls -> gleaelg/tranart/slithtils, 145.5/222/400 XP, charm + mystical slices, counts saved, enhanced stick at 1,000");
    }

    // ------------------------------------------------------------------ Hunter cape perk

    static int layTicks(Native950HunterSkills11Acceptance.Fixture f, WorldTile tile) {
        f.moveTo(tile);
        require(Native950HunterTraps.lay(f.player, f.slotOf(10008), 10008, 1), "Box trap lay refused");
        int ticks = 0;
        while (Native950HunterTraps.at(tile) == null && ticks < 10) { f.ticks(1); ticks++; }
        require(Native950HunterTraps.at(tile) != null, "Box trap never laid");
        return ticks;
    }

    static void hunterCape(Native950HunterSkills11Acceptance.Fixture f) {
        f.clear();
        Native950HunterTraps.forget();
        Native950HunterCape.forget();
        f.player.getSkills().setXpWithoutRefresh(Skills.HUNTER, Skills.getXPForLevel(Skills.HUNTER, 99));
        f.player.getSkills().setLevelWithoutRefresh(Skills.HUNTER, 99);
        f.give(10008, 2);
        int normal = layTicks(f, f.freeTile(2610, 3100));
        Native950HunterTraps.forget();
        final long[] now={10000};Native950HunterCape.clock=()->now[0];
        try{
            f.give(9948,1);WorldTile target=f.freeTile(2620,3100);f.moveTo(target);
            require(Native950HunterCape.handlesItem(9948, "Activate") && Native950HunterCape.activate(f.player, 9948) && Native950HunterCape.armed(f.player), "Hunter cape Activate refused");
            now[0]++;
            int instant=layTicks(f,target);
            require(instant==1 && !Native950HunterCape.armed(f.player), "Hunter cape instant lay took "+instant+" ticks after its activation tick");
            System.out.println("PASS: Hunter cape - one activation tick and one placement tick, compared with ordinary "+normal+"-tick lay");
        }finally{Native950HunterCape.clock=()->com.rs.game.World.currentTime;Native950HunterTraps.forget();Native950HunterCape.forget();}
    }

    // ------------------------------------------------------------------ imp-in-a-box

    static void impBox(Native950HunterSkills11Acceptance.Fixture f) {
        f.clear();
        require(f.player.getBank() != null, "No bank on the fixture player");
        f.give(10027, 1); f.give(1511, 1); f.give(314, 50); f.give(29324, 10);
        require(Native950HunterImpBox.handlesUse(1511, 10027) && Native950HunterImpBox.handlesItem(10027, "Bank"), "Imp-in-a-box routes");
        require(!Native950HunterImpBox.use(f.player, f.slotOf(29324), 29324, f.slotOf(10027), 10027) && f.count(29324) == 10, "Divine energy sent by an imp");
        require(Native950HunterImpBox.use(f.player, f.slotOf(1511), 1511, f.slotOf(10027), 10027), "Logs on imp-in-a-box refused");
        require(f.count(1511) == 0 && f.count(10028) == 1 && f.count(10027) == 0 && f.player.getBank().containsItem(1511, 1), "Imp (2) did not bank the logs / become (1)");
        require(Native950HunterImpBox.use(f.player, f.slotOf(10028), 10028, f.slotOf(314), 314), "Feather stack on imp-in-a-box refused");
        require(f.count(314) == 0 && f.count(10025) == 1 && f.player.getBank().containsItem(314, 50), "Imp (1) did not bank the whole stack / revert to a magic box");
        System.out.println("PASS: imp-in-a-box - one item or stack per charge to the bank, (2) -> (1) -> magic box, divine energy refused");
    }

    // ------------------------------------------------------------------ Taverley polar kebbits

    static void taverley(Native950HunterSkills11Acceptance.Fixture f) {
        f.clear();
        f.level(Skills.HUNTER, 1);
        WorldObject hole = f.scenery(66473, 2873, 3488);
        f.moveTo(new WorldTile(2873, 3487, 0));
        require(Native950HunterTraps.handles(hole, 1) && Native950HunterTracking.spot(hole) != null, "Taverley hole not routed as a tracking burrow");
        require(Native950HunterTraps.interact(f.player, hole, 1), "Inspect Taverley hole refused");
        f.ticks(4);
        Native950HunterTracking.Trail t = Native950HunterTracking.trail(f.player);
        require(t != null && t.area.id.equals("taverley") && t.area.xp == 17.5, "No Taverley polar kebbit trail (17.5 XP)");
        Native950HunterTracking.end(f.player);
        System.out.println("PASS: Taverley Hunter area - polar kebbit tracking from the real holes 66473/66474 (1 Hunter, 17.5 XP)");
    }

    static void require(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
