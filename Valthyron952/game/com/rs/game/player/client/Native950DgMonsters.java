package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Room monsters of a Daemonheim floor (RuneScape Wiki, <i>Dungeoneering/Monsters</i>): the all-floor
 * families plus the floor theme's own, from {@code floor-monsters.tsv}. A cache version is used only when
 * the 950 cache names it as listed and native combat admits it with a combat profile; the rest of a family
 * is skipped rather than invented.
 *
 * <p>Monster strength (same page, Overview): scales with the party's combat level, complexity, floor depth
 * and the number of monsters in the room ("If there is only one monster in a room it will have a high
 * combat level"). The page publishes no formula; {@link #targetLevel} is the local approximation.
 */
final class Native950DgMonsters {
    private Native950DgMonsters() { }

    static final class Version {
        final int npcId, level, size; final String name;
        Version(int npcId, int level, int size, String name) { this.npcId = npcId; this.level = level; this.size = size; this.name = name; }
    }
    static final class Family {
        final String name; final boolean[] themes = new boolean[Native950DgRooms.THEMES]; final int[] ids;
        final List<Version> admitted = new ArrayList<Version>();
        Family(String name, String themes, int[] ids) {
            this.name = name; this.ids = ids;
            for (int t = 0; t < this.themes.length; t++) this.themes[t] = "*".equals(themes);
            if (!"*".equals(themes)) for (String t : themes.split(",")) this.themes[Integer.parseInt(t.trim())] = true;
        }
    }
    private static List<Family> families;
    private static final Map<Integer, Native950NpcCombatProfile> PROFILES = new HashMap<Integer, Native950NpcCombatProfile>();

    static synchronized List<Family> families() {
        if (families != null) return families;
        List<Family> out = new ArrayList<Family>();
        try (InputStream in = Native950DgMonsters.class.getResourceAsStream("/native950/dungeoneering/floor-monsters.tsv")) {
            if (in == null) throw new IllegalStateException("Missing /native950/dungeoneering/floor-monsters.tsv");
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line; boolean header = false;
            while ((line = r.readLine()) != null) {
                if (line.isEmpty() || line.startsWith("#")) continue;
                if (!header) { header = true; continue; }
                String[] c = line.split("\t");
                String[] raw = c[2].split(",");
                int[] ids = new int[raw.length];
                for (int i = 0; i < raw.length; i++) ids[i] = Integer.parseInt(raw[i].trim());
                out.add(new Family(c[0], c[1], ids));
            }
        } catch (java.io.IOException e) { throw new IllegalStateException(e); }
        Map<Integer, String[]> stats = stats();
        if (Cache.STORE != null) for (Family f : out) {
            List<NPCDefinitions> pending = new ArrayList<NPCDefinitions>();
            Native950NpcCombatProfile sibling = null;
            for (int id : f.ids) {
                NPCDefinitions d;
                try {
                    byte[] raw = Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127);
                    if (raw == null) continue;
                    d = NPCDefinitions.decodeStrict947(id, raw, null);
                } catch (RuntimeException undecodable) { continue; }
                if (d.name == null || !d.name.equals(f.name) || d.combatLevel <= 0) continue;
                Native950NpcCombatProfile p;
                try { p = Native950NpcCombatCatalog.fromRunningCache(id); } catch (RuntimeException refused) { p = null; }
                if (p == null) { pending.add(d); continue; }
                if (sibling == null || p.attackAnim >= 0 && sibling.attackAnim < 0) sibling = p;
                PROFILES.put(id, p);
                f.admitted.add(new Version(id, d.combatLevel, d.size, d.name));
            }
            // versions the catalogue has no row for fight with their wiki infobox row (monster-stats.tsv)
            for (NPCDefinitions d : pending) {
                String[] row = stats.get(d.getId());
                if (row == null) continue;
                Native950NpcCombatProfile p = wikiProfile(d, row, sibling);
                if (p == null) continue;
                PROFILES.put(d.getId(), p);
                f.admitted.add(new Version(d.getId(), d.combatLevel, d.size, d.name));
                wikiRows++;
            }
            Collections.sort(f.admitted, (x, y) -> Integer.compare(x.level, y.level));
        }
        families = Collections.unmodifiableList(out);
        return families;
    }
    static Native950NpcCombatProfile profile(int npcId) { families(); return PROFILES.get(npcId); }
    static int wikiRows;

    private static Map<Integer, String[]> stats() {
        Map<Integer, String[]> out = new HashMap<Integer, String[]>();
        try (InputStream in = Native950DgMonsters.class.getResourceAsStream("/native950/dungeoneering/monster-stats.tsv")) {
            if (in == null) return out;
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line; boolean header = false;
            while ((line = r.readLine()) != null) {
                if (line.isEmpty() || line.startsWith("#")) continue;
                if (!header) { header = true; continue; }
                String[] c = line.split("	");
                out.put(Integer.parseInt(c[0]), c);
            }
        } catch (java.io.IOException e) { throw new IllegalStateException(e); }
        return out;
    }

    private static Integer param(NPCDefinitions d, int key) {
        Object v = d.clientScriptData == null ? null : d.clientScriptData.get(key);
        return v instanceof Integer ? (Integer) v : null;
    }

    /**
     * A profile from the wiki row plus the cache's own combat parameters (speed 14, accuracy 29/4/3, armour 2865,
     * class 26, weakness 2848, affinities 2849-2852), built the way the catalogue builds a native row. Animations
     * are borrowed from an admitted sibling version of the same family (same model set), else none.
     */
    static Native950NpcCombatProfile wikiProfile(NPCDefinitions d, String[] row, Native950NpcCombatProfile sibling) {
        int level = Integer.parseInt(row[2]), lp = Integer.parseInt(row[3]), style = Integer.parseInt(row[4]), max = Integer.parseInt(row[5]);
        int attack = Integer.parseInt(row[6]), defence = Integer.parseInt(row[7]), speedRow = Integer.parseInt(row[9]);
        if (!row[1].equals(d.name) || level != d.combatLevel || lp < 10 || max < 1) return null;
        Integer speed = param(d, 14), armour = param(d, 2865), combatClass = param(d, 26), weakness = param(d, 2848);
        Integer accuracy = param(d, style == Native950CombatStyles.MELEE ? 29 : style == Native950CombatStyles.RANGED ? 4 : 3);
        if (accuracy == null) accuracy = param(d, 29);
        int[] affinities = new int[4];
        for (int s = 0; s < 4; s++) { Integer a = param(d, 2849 + s); affinities[s] = a == null ? -1 : a; }
        int storeKey = style == Native950CombatStyles.MELEE ? 641 : style == Native950CombatStyles.RANGED ? 643 : 965;
        Integer store = param(d, storeKey);
        int attackSpeed = speed != null && speed > 0 ? speed : speedRow > 0 ? speedRow : 4;
        try {
            return new Native950NpcCombatProfile(d.getId(), d.size, d.combatLevel, Math.max(1, lp / 10), Math.max(1, attack), Math.max(1, defence),
                    Math.max(1, max / 10), attackSpeed, sibling == null ? 3 : sibling.deathTicks, 100000,
                    sibling == null ? -1 : sibling.attackAnim, sibling == null ? -1 : sibling.blockAnim, sibling == null ? -1 : sibling.deathAnim,
                    accuracy == null ? 0 : (int) Math.round(accuracy / com.rs.game.player.combat.rs2.Rs2ValthyronCacheBonuses.NPC_ACCURACY_RATING_DIVISOR),
                    armour == null ? 0 : (int) Math.round(armour / com.rs.game.player.combat.rs2.Rs2ValthyronCacheBonuses.NPC_ARMOUR_RATING_DIVISOR),
                    d.name, speed != null, accuracy != null, armour != null, sibling == null ? 0 : sibling.deathAnimationTicks,
                    armour == null ? 0 : armour, accuracy == null ? 0 : accuracy, combatClass == null ? 0 : combatClass,
                    weakness == null ? -1 : weakness, affinities, style, style == Native950CombatStyles.MELEE ? 1 : 7, "y".equals(row[8]),
                    true, style, store != null && store / 10 == max ? storeKey : 0, max);
        } catch (IllegalArgumentException invalid) { return null; }
    }

    /** The same creature, never aggressive: it fights only when attacked (monolith shades go for the monolith). */
    static Native950NpcCombatProfile passive(Native950NpcCombatProfile p) {
        if (!p.aggressive) return p;
        return new Native950NpcCombatProfile(p.npcId, p.size, p.combatLevel, p.hp, p.attackLevel, p.defenceLevel, p.maxHit, p.attackSpeed,
                p.deathTicks, p.respawnTicks, p.attackAnim, p.blockAnim, p.deathAnim, p.meleeAttackBonus, p.meleeDefenceBonus, p.name,
                p.cacheAttackSpeed, p.cacheAttackBonus, p.cacheDefenceBonus, p.deathAnimationTicks, p.cacheArmour, p.cacheAccuracy,
                p.combatClass, p.weaknessType, p.affinities(), p.attackStyle, p.attackRange, false, p.exactMaxHit, p.damageType,
                p.maxHitParam, p.maxHitLifePoints());
    }
    /** The ghosts room's ghost: half the life points, fighting in melee (its magic cannot hurt; wiki Dungeoneering/Puzzles#Ghosts). */
    static Native950NpcCombatProfile puzzleGhost(Native950NpcCombatProfile p) {
        if (p == null) return null;
        return new Native950NpcCombatProfile(p.npcId, p.size, p.combatLevel, Math.max(1, p.hp / 2), p.attackLevel, p.defenceLevel, p.maxHit, p.attackSpeed,
                p.deathTicks, p.respawnTicks, p.attackAnim, p.blockAnim, p.deathAnim, p.meleeAttackBonus, p.meleeDefenceBonus, p.name,
                p.cacheAttackSpeed, p.cacheAttackBonus, p.cacheDefenceBonus, p.deathAnimationTicks, p.cacheArmour, p.cacheAccuracy,
                p.combatClass, p.weaknessType, p.affinities(), Native950CombatStyles.MELEE, 1, p.aggressive, p.exactMaxHit, Native950CombatStyles.MELEE,
                0, p.maxHitLifePoints());
    }
    /** The admitted version of one family nearest the target level, or null. */
    static Version family(String name, int target) {
        Version best = null;
        for (Family f : families()) if (f.name.equals(name)) for (Version v : f.admitted)
            if (best == null || Math.abs(v.level - target) < Math.abs(best.level - target)) best = v;
        return best;
    }

    /** Versions usable on this map theme. */
    static List<Version> pool(int theme) {
        List<Version> out = new ArrayList<Version>();
        for (Family f : families()) if (f.themes[theme]) out.addAll(f.admitted);
        return out;
    }
    static int admittedCount() { int n = 0; for (Family f : families()) n += f.admitted.size(); return n; }

    /**
     * Target combat level of one monster: the party's average combat level, lowered on low complexity
     * ("even a level 100 player will rarely encounter a monster with a level higher than 60") and on shallow
     * floors, raised when the room holds fewer monsters.
     */
    static int targetLevel(int averageCombat, int floor, boolean high, int monstersInRoom, Random random) {
        double level = averageCombat * (high ? 0.95 : 0.6);
        level *= 0.55 + 0.45 * Math.min(60, Math.max(1, floor)) / 60.0;
        level *= 1.15 - 0.1 * Math.max(0, monstersInRoom - 1);
        level *= 0.9 + 0.2 * random.nextDouble();
        return Math.max(1, (int) Math.round(level));
    }

    /**
     * A random family of the theme whose nearest admitted version is close to the target level (within
     * max(10, 35%)); when no family has one, the version nearest the target of any family.
     */
    static Version pick(int theme, int target, Random random) {
        List<Version> close = new ArrayList<Version>();
        Version nearest = null;
        int tolerance = Math.max(10, (int) (target * 0.35));
        for (Family f : families()) {
            if (!f.themes[theme] || f.admitted.isEmpty()) continue;
            Version best = null;
            for (Version v : f.admitted) if (best == null || Math.abs(v.level - target) < Math.abs(best.level - target)) best = v;
            if (Math.abs(best.level - target) <= tolerance) close.add(best);
            if (nearest == null || Math.abs(best.level - target) < Math.abs(nearest.level - target)) nearest = best;
        }
        return close.isEmpty() ? nearest : close.get(random.nextInt(close.size()));
    }
}
