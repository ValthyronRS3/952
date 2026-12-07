package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Animation;
import com.rs.game.Graphics;
import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.network.protocol.modern950.Native950NpcMasks;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * BOSSES pass: the King Black Dragon on the real 950 cache, in its real public lair, through a real session with
 * encrypted inputs and the production combat reward chain (loot, boss records, Slayer). Seeded rolls pick the attacks;
 * every hit is accurate and rolls its maximum, so each expected number is exact. The clock advances 600 ms a tick.
 *
 * <p>Covers: the native combat row (wiki LP/speed/max, cache sequences), the stationary rule, the attack mix in and out
 * of melee reach, breath animation/launch/projectile/impact and the 2-tick landing, the KBD dragonfire tier, the freeze,
 * shock and poison effects, the kill (kill count on the wire, wiki-table loot), the respawn at the cache home tile, the
 * three artefacts, teleport block and the Wilderness damage bonus. Run: args[0] = the 950 cache.
 */
public final class Native950KingBlackDragonAcceptance {
    static int checks, inputs, ticks;
    static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); System.out.println("PASS: " + why); }

    static final int KBD = Native950KingBlackDragon.NPC_ID, KBD_STRUCT = 28652, KBD_KILLS_BIT = 22948, TWO_HANDED = 1307, ANTI_DRAGON_SHIELD = 1540;
    static final WorldTile HOME = new WorldTile(2269, 4697, 0);

    static final class Scripted implements Native950MeleeCombat.Rolls {
        final Random random = new Random(950050L);
        public boolean accurate(long attack, long defence) { return true; }
        public int damage(int maximum) { return Math.max(0, maximum); }
        public double unit() { return random.nextDouble(); }
        public double round() { return 1.0; }
        public boolean hits(double chance) { return true; }
    }

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
        com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        com.rs.utils.data.parsers.npcs.NPCDropsDataParser.init();
        Native950BossRecords.verify();
        final Path profiles = Files.createTempDirectory("950-kbd-acceptance-");
        final Native950SaveStore store = new Native950SaveStore(profiles);
        try {
            Native950World.getInstance().execute(() -> { run(store); return null; }).get(600, TimeUnit.SECONDS);
        } catch (Throwable t) {
            Throwable cause = t instanceof java.util.concurrent.ExecutionException && t.getCause() != null ? t.getCause() : t;
            System.out.println("FAIL King Black Dragon acceptance after " + checks + " checks: " + cause);
            cause.printStackTrace(System.out);
            System.exit(1);
        }
        System.out.println("PASS King Black Dragon acceptance: " + checks + " checks, " + inputs + " encrypted inputs, " + ticks + " ticks");
        System.exit(0);
    }

    /** What one tick showed. */
    static final class Step {
        int from, animation = -1; final List<Hit> bossHits = new ArrayList<>(); final List<Integer> playerSpots = new ArrayList<>();
        boolean spotMask; int projectiles; WorldTile bossAt;
    }

    static void run(Native950SaveStore store) throws Exception {
        Native950Bindings table = Native950Bindings.tryLoad();
        check(table != null, "950 UI bindings loaded");
        Native950InstanceAcceptance.Fixture f = new Native950InstanceAcceptance.Fixture(table, store);
        Scripted rolls = new Scripted();
        Native950MeleeCombat combat = new Native950MeleeCombat(Thread.currentThread(), rolls);
        Player p = f.player;
        List<NPC> roster = new ArrayList<>();
        NPC boss = null;
        try {
            for (int s : new int[]{Skills.ATTACK, Skills.STRENGTH, Skills.DEFENCE, Skills.HITPOINTS, Skills.PRAYER, Skills.RANGE, Skills.MAGIC, Skills.SUMMONING})
                level(p, s, 99);
            p.getPrayer().setPrayerpoints(990);
            combat.attach(p);
            p.getCombatDefinitions().setAutoRetaliate(false);

            // ------------------------------------------------------------ 1. the combat row
            Native950NpcCombatProfile profile = Native950NpcCombatCatalog.fromRunningCache(KBD);
            check(profile != null, "the catalogue admits npc 50 with a native combat row (it refused it as a special-style creature before)");
            check(profile.hp == 4500 && Native950CombatUnits.npcMaxHitLifePoints(profile) == 864 && profile.attackSpeed == 4
                    && profile.size == 5 && profile.combatLevel == 276 && profile.aggressive,
                    "wiki numbers: 45,000 LP, melee max 864, speed 4, size 5, level 276, aggressive");
            check(profile.attackAnim == 17782 && profile.blockAnim == 17779 && profile.deathAnim == 17780 && profile.respawnTicks == 15,
                    "cache sequences 17782/17779/17780 and the 15-tick respawn");

            // ------------------------------------------------------------ 2. the artefacts (real map objects)
            WorldObject edgeville = object(77834, 3051, 3521), lavaMaze = object(1816, 3069, 10249), lair = object(1817, 2273, 4680);
            check(edgeville != null && lavaMaze != null && lair != null, "the three artefacts load at 3051,3521 / 3069,10249 / 2273,4680");
            check(Native950KingBlackDragon.acceptsObject(p, edgeville, 2) && Native950KingBlackDragon.acceptsObject(p, lavaMaze, 1)
                    && Native950KingBlackDragon.acceptsObject(p, lair, 1) && !Native950KingBlackDragon.acceptsObject(p, lair, 2),
                    "the KBD module claims the artefact options (lair artefact: Activate only)");
            String privateRefusal = Native950KingBlackDragon.useObject(p, edgeville, 3);
            check(privateRefusal != null && privateRefusal.contains("Private") && p.getNextWorldTile() == null, "Private encounter is refused honestly and moves nobody");
            p.setTeleBlockDelay(com.rs.utils.Utils.currentTimeMillis() + 60000);
            String blocked = Native950KingBlackDragon.useObject(p, edgeville, 2);
            check(blocked != null && blocked.contains("teleport blocked") && p.getNextWorldTile() == null, "teleport block refuses entry (patch 3 Aug 2020)");
            p.setTeleBlockDelay(0);
            check(Native950KingBlackDragon.useObject(p, lavaMaze, 1) == null && tileIs(p.getNextWorldTile(), 2273, 4681, 0)
                    && Boolean.TRUE.equals(p.getTemporaryAttributtes().get(Native950KingBlackDragon.BONUS_KEY)),
                    "the Lava Maze artefact enters the lair at 2273,4681 with the Wilderness bonus flag");
            p.setNextWorldTile(null);
            check(Native950KingBlackDragon.useObject(p, lair, 1) == null && tileIs(p.getNextWorldTile(), 3069, 10250, 0)
                    && p.getTemporaryAttributtes().get(Native950KingBlackDragon.BONUS_KEY) == null,
                    "the lair artefact returns to the Lava Maze artefact it came from and drops the bonus");
            p.setNextWorldTile(null);
            WorldObject boulder = object(101305, 3069, 10251);
            check(boulder != null && "Climb-over".equals(boulder.getDefinitions().options[0]) && Native950KingBlackDragon.acceptsObject(p, boulder, 1),
                    "the Lava Maze boulder 101305 (Climb-over) is claimed");
            WorldTile was = new WorldTile(p);
            p.setLocation(new WorldTile(3069, 10252, 0));
            check(Native950KingBlackDragon.useObject(p, boulder, 1) == null && tileIs(p.getNextWorldTile(), 3069, 10250, 0), "climbing the boulder from the corridor reaches the artefact's safe square");
            p.setNextWorldTile(null); p.setLocation(new WorldTile(3069, 10250, 0));
            check(Native950KingBlackDragon.useObject(p, boulder, 1) == null && tileIs(p.getNextWorldTile(), 3069, 10252, 0), "and back over it to the corridor");
            p.setNextWorldTile(null); p.setLocation(was);
            // The real click: stand a few tiles south of the Edgeville artefact, click Activate (option 1) through the
            // encrypted wire, let the router walk the player up and dispatch it.
            WorldTile southOfArtefact = null;
            for (int[] c : new int[][]{{3051, 3517}, {3050, 3517}, {3052, 3517}, {3051, 3518}, {3051, 3520}}) {
                World.getRegion(((c[0] >> 6) << 8) | (c[1] >> 6), true);
                if (Native950MeleeReach.clearFootprint(new WorldTile(c[0], c[1], 0), 1)) { southOfArtefact = new WorldTile(c[0], c[1], 0); break; }
            }
            check(southOfArtefact != null, "a clear tile south of the Edgeville artefact");
            p.setNextWorldTile(southOfArtefact);
            tick(f, combat, roster, null); tick(f, combat, roster, null);
            check(tileIs(new WorldTile(p), southOfArtefact.getX(), southOfArtefact.getY(), 0), "the player stands at " + tile(p) + " in Edgeville");
            int from = f.output.size();
            clickObject(f, edgeville);
            for (int i = 0; i < 25 && !Native950KingBlackDragon.inLair(p); i++) tick(f, combat, roster, null);
            check(tileIs(new WorldTile(p), 2273, 4681, 0) && Native950KingBlackDragon.inLair(p),
                    "an encrypted Activate on the Edgeville artefact walked the player up and put them in the public lair at 2273,4681");
            check(p.getTemporaryAttributtes().get(Native950KingBlackDragon.BONUS_KEY) == null, "Edgeville entry carries no Wilderness bonus");
            check(f.findKind(from, ServerPacket.REBUILD_NORMAL) >= 0, "arriving published REBUILD_NORMAL for the lair");

            // ------------------------------------------------------------ 3. the boss at its cache home
            boss = NPC.createNative950Diagnostic(KBD, new WorldTile(HOME));
            Native950World.getInstance().addAuthoredNpc(boss, profile, 0); roster.add(boss);
            combat.register(boss, profile);
            check(combat.supports(boss), "the production combat owner admitted the KBD at its cache home " + tile(boss));

            // ------------------------------------------------------------ 4. protection tiers (dossier section 4.3)
            protection(p, 4960, 4960, "horribly burnt");
            wear(p, ANTI_DRAGON_SHIELD);
            protection(p, 1000, 1000, "manage to resist");
            p.addFireImmune(3_600_000L);
            protection(p, 0, 400, "fully protect");
            wear(p, -1);
            protection(p, 900, 900, "slightly protects");
            p.addFireImmune(-1);
            prayer(f, combat, roster, true);
            protection(p, 1000, 1000, "Your prayers resist");
            wear(p, ANTI_DRAGON_SHIELD);
            protection(p, 1000, 1000, "manage to resist");
            prayer(f, combat, roster, false);
            wear(p, -1);
            p.addSuperAntiFire(3_600_000L);
            protection(p, 0, 400, "fully protects");
            check(Native950KingBlackDragon.dragonfireShieldName("Dragonfire ward") && Native950KingBlackDragon.dragonfireShieldName("Anti-dragon shield (mole)")
                    && Native950KingBlackDragon.dragonfireShieldName("Dragon bane square shield") && !Native950KingBlackDragon.dragonfireShieldName("Replica Dragonfire Shield")
                    && !Native950KingBlackDragon.dragonfireShieldName("Broken dragon bane square shield") && !Native950KingBlackDragon.dragonfireShieldName("Rune kiteshield"),
                    "the shield family is the Dragonfire page's list (replicas and broken shields excluded)");

            // ------------------------------------------------------------ 5. in melee reach, super antifire on
            WorldTile contact = null;
            for (WorldTile t : Native950MeleeReach.contactTiles(boss, 5)) if (Native950MeleeReach.clearFootprint(t, 1)) { contact = t; break; }
            check(contact != null, "a clear contact tile beside the boss");
            stand(f, combat, roster, contact);
            check(combat.provoke(p, boss) == null, "the boss engages the player");
            Fight near = fight(f, combat, roster, p, boss, 160);
            check(near.melee > 0 && near.breaths[0] > 0 && near.breaths[1] > 0 && near.breaths[2] > 0 && near.breaths[3] > 0,
                    "in reach it used melee (" + near.melee + ") and every breath: fire " + near.breaths[0] + ", freezing " + near.breaths[1]
                            + ", shocking " + near.breaths[2] + ", poisonous " + near.breaths[3]);
            check(near.melee < near.breaths[0] + near.breaths[1] + near.breaths[2] + near.breaths[3], "dragonfire more often than melee (Strategies)");
            check(near.attackGaps.isEmpty(), "one attack every 4 ticks (gaps seen: " + near.attackGaps + ")");
            check(near.moved == 0, "the boss never left its home tile");
            check(near.meleeDamage.size() == near.melee && allEqual(near.meleeDamage, 86), "every melee hit landed the same tick at 864 LP (86): " + near.meleeDamage);
            check(near.fireDamage.size() == near.breaths[0] && allEqual(near.fireDamage, 0), "super antifire nullified every regular breath: " + near.fireDamage);
            check(near.specialDamage.size() == near.breaths[1] + near.breaths[2] + near.breaths[3] && allEqual(near.specialDamage, 40),
                    "special breaths landed 400 LP through super antifire: " + near.specialDamage);
            check(near.lateOrMissing == 0, "every breath landed exactly 2 ticks after its cast, with its impact spot on the player");
            check(near.launchSpots == near.breaths[0] + near.breaths[1] + near.breaths[2] + near.breaths[3], "every breath carried its launch spotanim on the boss mask");
            check(near.projectiles >= near.launchSpots, "every breath sent a MAP_PROJANIM (" + near.projectiles + ")");
            check(near.froze, "the freezing breath bound the player (\"You've been frozen!\")");
            check(near.shocked, "the shocking breath lowered Attack by 2 and left Constitution and Prayer alone");
            check(near.poisonHits > 0 && near.firstPoison == 10, "the poisonous breath poisoned the player: first strike 100 LP (" + near.poisonHits + " strikes)");
            check(message(f, near.from, "You're horribly burnt") == false && message(f, near.from, "You manage to resist some of the dragon fire."),
                    "the transcript lines reached the wire");

            // ------------------------------------------------------------ 6. out of reach, no protection
            p.addSuperAntiFire(-1); p.addFireImmune(-1);
            WorldTile away = new WorldTile(HOME.getX() + 2, HOME.getY() - 7, 0);
            check(Native950MeleeReach.clearFootprint(away, 1), "a clear tile 7 south of the boss");
            stand(f, combat, roster, away);
            Fight ranged = fight(f, combat, roster, p, boss, 80);
            check(ranged.melee == 0 && ranged.breaths[0] + ranged.breaths[1] + ranged.breaths[2] + ranged.breaths[3] >= 18,
                    "out of reach it only breathes (" + ranged.melee + " melee, " + (ranged.breaths[0] + ranged.breaths[1] + ranged.breaths[2] + ranged.breaths[3]) + " breaths)");
            check(ranged.moved == 0, "and it still never walked toward the player");
            check(allEqual(ranged.fireDamage, 496) && allEqual(ranged.specialDamage, 496), "unprotected breaths land 4,960 LP");
            check(message(f, ranged.from, "You're horribly burnt by the dragon fire!"), "the unprotected line reached the wire");

            // ------------------------------------------------------------ 7. the Wilderness bonus
            p.getTemporaryAttributtes().put(Native950KingBlackDragon.BONUS_KEY, Boolean.TRUE);
            check(Native950KingBlackDragon.outgoing(p, boss, 100) == 110, "the Lava Maze entry adds 10% damage against the KBD");
            p.getTemporaryAttributtes().remove(Native950KingBlackDragon.BONUS_KEY);
            check(Native950KingBlackDragon.outgoing(p, boss, 100) == 100, "without it the damage is unchanged");

            // ------------------------------------------------------------ 8. the kill
            p.addSuperAntiFire(3_600_000L);
            stand(f, combat, roster, contact);
            wear(p, -1);
            p.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(TWO_HANDED, 1)); p.getAppearence().generateAppearenceData();
            tick(f, combat, roster, null);
            int killsBefore = Native950BossRecords.kills(p, KBD_STRUCT);
            Set<FloorItem> groundBefore = Collections.newSetFromMap(new IdentityHashMap<FloorItem, Boolean>());
            groundBefore.addAll(World.getRegion(boss.getRegionId(), true).getGroundItemsSafe());
            npcOp(f, boss, 2);
            boss.setHitpoints(1);
            from = f.output.size();
            for (int i = 0; i < 20 && !boss.isDead(); i++) { heal(p); tick(f, combat, roster, null); }
            check(boss.isDead(), "the player's swing killed the boss");
            check(Native950BossRecords.kills(p, KBD_STRUCT) == killsBefore + 1, "the kill counted under Beasts struct 28652");
            Integer wireKills = varbitLarge(f, from, KBD_KILLS_BIT);
            check(wireKills != null && wireKills == killsBefore + 1, "kill varbit 22948 = " + (killsBefore + 1) + " reached the wire");
            check(message(f, from, "You defeat the King Black Dragon"), "the defeat message reached the wire");
            List<Integer> loot = new ArrayList<>();
            for (FloorItem item : World.getRegion(boss.getRegionId(), true).getGroundItemsSafe())
                if (!groundBefore.contains(item) && p.getUsername().equals(item.getOwner())) loot.add(item.getId());
            check(loot.contains(536) && loot.contains(1747), "the 100% drops (dragon bones 536, black dragonhide 1747) fell for the killer: " + loot);
            check(Native950DropTables.table(KBD) != null && Native950DropTables.pinnedNpc(KBD), "the loot table is the pinned wiki harvest");
            int respawned = -1;
            for (int i = 0; i < 40 && respawned < 0; i++) { tick(f, combat, roster, null); if (!boss.isDead() && boss.getHitpoints() == 4500) respawned = i; }
            check(respawned >= 0 && tileIs(new WorldTile(boss), HOME.getX(), HOME.getY(), 0), "the boss respawned at full life points on its home tile");
            f.assertHealthy();
        } finally {
            try { combat.detach(p); combat.clear(); } catch (RuntimeException ignored) { }
            if (boss != null) { Native950World.getInstance().removeAuthoredNpc(boss); World.removeNative950Npc(boss); }
            f.close();
        }
    }

    // ------------------------------------------------------------------ one observed fight window

    static final class Fight {
        int from, melee, launchSpots, projectiles, moved, lateOrMissing, poisonHits, firstPoison = -1;
        final int[] breaths = new int[4];
        final List<Integer> meleeDamage = new ArrayList<>(), fireDamage = new ArrayList<>(), specialDamage = new ArrayList<>(), attackGaps = new ArrayList<>();
        boolean froze, shocked;
    }

    static Fight fight(Native950InstanceAcceptance.Fixture f, Native950MeleeCombat combat, List<NPC> roster, Player p, NPC boss, int length) {
        Fight out = new Fight(); out.from = f.output.size();
        WorldTile home = new WorldTile(boss);
        Native950KingBlackDragon.Breath[] kinds = Native950KingBlackDragon.Breath.values();
        int[] castAt = new int[length + 4]; java.util.Arrays.fill(castAt, -1);
        int lastAttack = -1;
        for (int i = 0; i < length + 2; i++) {
            heal(p);
            p.setFreezeDelay(0);
            int attackBefore = p.getSkills().getLevel(Skills.ATTACK), prayerBefore = p.getSkills().getLevel(Skills.PRAYER);
            Step s = tick(f, combat, roster, boss);
            if (!tileIs(s.bossAt, home.getX(), home.getY(), home.getPlane())) out.moved++;
            if (i >= length) s.animation = -1; // the last two ticks only land breaths already in flight
            if (s.animation >= 0) {
                if (lastAttack >= 0 && i - lastAttack != 4) out.attackGaps.add(i - lastAttack);
                lastAttack = i;
            }
            if (s.animation == 17781 || s.animation == 17782) {
                out.melee++;
                for (Hit h : s.bossHits) if (h.getLook() == Hit.HitLook.MELEE_DAMAGE) out.meleeDamage.add(h.getDamage());
            }
            for (int k = 0; k < kinds.length; k++) if (s.animation == kinds[k].animation) {
                out.breaths[k]++; castAt[i + 2] = k;
                if (s.spotMask) out.launchSpots++;
            }
            out.projectiles += s.projectiles;
            if (castAt[i] >= 0) {
                Native950KingBlackDragon.Breath b = kinds[castAt[i]];
                Hit landed = null;
                for (Hit h : s.bossHits) if (h.getLook() == Hit.HitLook.MAGIC_DAMAGE) landed = h;
                if (landed == null || !s.playerSpots.contains(b.impact)) out.lateOrMissing++;
                else if (b.special) out.specialDamage.add(landed.getDamage()); else out.fireDamage.add(landed.getDamage());
                if (b == Native950KingBlackDragon.Breath.FREEZING && p.getFreezeDelay() > com.rs.utils.Utils.currentTimeMillis()) out.froze = true;
                if (b == Native950KingBlackDragon.Breath.SHOCKING && p.getSkills().getLevel(Skills.ATTACK) == attackBefore - 2
                        && p.getSkills().getLevel(Skills.PRAYER) == prayerBefore) out.shocked = true;
            }
            for (Hit h : s.bossHits) if (h.getLook() == Hit.HitLook.POISON_DAMAGE) { out.poisonHits++; if (out.firstPoison < 0) out.firstPoison = h.getDamage(); }
            p.getSkills().set(Skills.ATTACK, 99);
        }
        return out;
    }

    static void protection(Player p, int fire, int special, String message) {
        Native950KingBlackDragon.Protection a = Native950KingBlackDragon.protection(p, Native950KingBlackDragon.Breath.FIRE);
        Native950KingBlackDragon.Protection b = Native950KingBlackDragon.protection(p, Native950KingBlackDragon.Breath.POISONOUS);
        check(a.maxLifePoints == fire && b.maxLifePoints == special && a.message.contains(message),
                "protection: regular " + a.maxLifePoints + " LP, special " + b.maxLifePoints + " LP, \"" + a.message + "\"");
    }

    // ------------------------------------------------------------------ one tick in Native950World.worldTick's phase order

    static Step tick(Native950InstanceAcceptance.Fixture f, Native950MeleeCombat combat, List<NPC> roster, NPC watched) {
        ticks++;
        try { advanceClock(600); } catch (Exception e) { throw new IllegalStateException(e); }
        Step s = new Step(); s.from = f.output.size();
        Player p = f.player;
        WorldTasksManager.processTasks(); Native950QuestNpcs.worldTick();
        f.session.tickInput();
        combat.beforeMovement();
        f.session.tickMove();
        for (NPC n : roster) n.processNative950Movement();
        combat.afterMovement();
        for (Hit h : p.getNextHits()) if (h.getSource() instanceof NPC) s.bossHits.add(h);
        for (Graphics g : new Graphics[]{p.getNextGraphics1(), p.getNextGraphics2(), p.getNextGraphics3(), p.getNextGraphics4()})
            if (g != null) s.playerSpots.add(g.getId());
        if (watched != null) {
            Animation a = watched.getNextAnimation();
            if (a != null && a.getIds() != null && a.getIds().length > 0) s.animation = a.getIds()[0];
            Native950NpcMasks.Update u = Native950EntityMasks.npcMasks(watched, false, p);
            s.spotMask = u != null && (u.mask() & Native950NpcMasks.MASK_SPOTANIMS) != 0;
            s.bossAt = new WorldTile(watched);
        }
        f.entities.beginFrames(Collections.singletonList(p));
        f.session.tickFrame(f.entities, roster, Collections.singletonList(p));
        f.session.tickEnd();
        f.drain();
        for (int i = s.from; i < f.output.size(); i++) if (f.output.get(i).kind == ServerPacket.MAP_PROJANIM) s.projectiles++;
        for (NPC n : roster) n.resetMasks();
        return s;
    }

    static void stand(Native950InstanceAcceptance.Fixture f, Native950MeleeCombat combat, List<NPC> roster, WorldTile t) {
        Player p = f.player;
        p.setNextWorldTile(null); p.resetWalkSteps(); p.setLocation(new WorldTile(t)); World.updateEntityRegion(p);
        p.resetMasks();
        tick(f, combat, roster, null); tick(f, combat, roster, null);
    }

    static void prayer(Native950InstanceAcceptance.Fixture f, Native950MeleeCombat combat, List<NPC> roster, boolean on) {
        int row = Native950PrayerSlots.catalogueRow(false, 11);
        check(row >= 0, "Protect from Magic has a prayer catalogue row");
        if (f.player.getPrayer().usingPrayer(0, 11) != on) button(f, Native950PrayerBook.BOOK_FACE, Native950PrayerBook.BOOK_SLOTS, 1, row, -1);
        tick(f, combat, roster, null); tick(f, combat, roster, null);
        check(f.player.getPrayer().usingPrayer(0, 11) == on && f.player.getPrayer().isMageProtecting() == on,
                "encrypted prayer click switched Protect from Magic " + (on ? "on" : "off"));
    }

    // ------------------------------------------------------------------ encrypted inputs

    static void npcOp(Native950InstanceAcceptance.Fixture f, NPC n, int option) {
        int[] ops = {60, 92, 27, 107, 13, 36};
        ByteBuf b = Unpooled.buffer(4);
        b.writeByte((ops[option - 1] + f.inputCipher.getAsInt()) & 255); b.writeByte(0);
        b.writeByte(n.getIndex() >>> 8); b.writeByte(n.getIndex() + 128);
        f.send(b); inputs++;
    }

    /** Object option 1 (opcode 34): y+128, y>>8, id BE32, x>>8, x+128, run flag. */
    static void clickObject(Native950InstanceAcceptance.Fixture f, WorldObject o) {
        ByteBuf b = Unpooled.buffer(10);
        b.writeByte((34 + f.inputCipher.getAsInt()) & 255); b.writeByte(o.getY() + 128); b.writeByte(o.getY() >>> 8);
        b.writeInt(o.getId()); b.writeByte(o.getX() >>> 8); b.writeByte(o.getX() + 128); b.writeByte(0);
        f.send(b); inputs++;
    }

    static void button(Native950InstanceAcceptance.Fixture f, int face, int component, int option, int slot, int item) {
        int[] ops = {18, 122, 89, 100, 81, 126, 49, 66, 31, 59};
        int h = (face << 16) | component;
        ByteBuf b = Unpooled.buffer(10);
        b.writeByte((ops[option - 1] + f.inputCipher.getAsInt()) & 255); b.writeMedium(item);
        b.writeByte(h >>> 16); b.writeByte(h >>> 24); b.writeByte(h); b.writeByte(h >>> 8); b.writeShort(slot);
        f.send(b); inputs++;
    }

    // ------------------------------------------------------------------ state

    static void level(Player p, int skill, int level) {
        p.getSkills().setXpWithoutRefresh(skill, Skills.getXPForLevel(skill, level));
        p.getSkills().setLevelWithoutRefresh(skill, level);
        if (skill == Skills.HITPOINTS) { Native950MeleeGear.refreshLifeBonus(p); p.setHitpoints(p.getMaxHitpoints()); }
    }
    static void heal(Player p) { p.setHitpoints(p.getMaxHitpoints()); }
    static void wear(Player p, int shield) {
        p.getEquipment().getItems().set(Equipment.SLOT_SHIELD, shield < 0 ? null : new Item(shield, 1));
        p.getAppearence().generateAppearenceData();
    }
    static WorldObject object(int id, int x, int y) {
        for (WorldObject o : World.getRegion(((x >> 6) << 8) | (y >> 6), true).getObjects().values())
            if (o.getId() == id && o.getX() == x && o.getY() == y) return o;
        return null;
    }
    static boolean allEqual(List<Integer> values, int expected) {
        if (values.isEmpty()) return false;
        for (int v : values) if (v != expected) return false;
        return true;
    }
    static void advanceClock(long ms) throws Exception {
        java.lang.reflect.Field field = com.rs.utils.Utils.class.getDeclaredField("timeCorrection");
        field.setAccessible(true);
        synchronized (com.rs.utils.Utils.class) { field.setLong(null, field.getLong(null) + ms); }
    }

    // ------------------------------------------------------------------ wire readers

    static boolean message(Native950InstanceAcceptance.Fixture f, int from, String part) {
        for (int i = from; i < f.output.size(); i++)
            if (f.output.get(i).kind == ServerPacket.MESSAGE_GAME && new String(f.output.get(i).body, StandardCharsets.ISO_8859_1).contains(part)) return true;
        return false;
    }
    /** VARBIT_LARGE: value BE32 then id LE16. */
    static Integer varbitLarge(Native950InstanceAcceptance.Fixture f, int from, int id) {
        Integer value = null;
        for (int i = from; i < f.output.size(); i++) {
            if (f.output.get(i).kind != ServerPacket.VARBIT_LARGE) continue;
            byte[] b = f.output.get(i).body;
            if (b.length == 6 && ((b[4] & 255) | ((b[5] & 255) << 8)) == id)
                value = ((b[0] & 255) << 24) | ((b[1] & 255) << 16) | ((b[2] & 255) << 8) | (b[3] & 255);
        }
        return value;
    }
    static boolean tileIs(WorldTile t, int x, int y, int plane) { return t != null && t.getX() == x && t.getY() == y && t.getPlane() == plane; }
    static String tile(WorldTile t) { return t == null ? "nowhere" : t.getX() + "," + t.getY() + "," + t.getPlane(); }
}
