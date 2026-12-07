package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.Graphics;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;

import java.util.HashMap;
import java.util.Map;

/**
 * Runesphere (RS3 wiki "Runesphere", fetched 27 Sep 2026): a D&D inside the Runespan (Native950Runespan).
 *
 * <ul>
 *   <li>A runesphere appears about every 2 hours 30 minutes 50 seconds on a random floor of the Runespan ("A runesphere
 *       has spawned on the ... Floor!"). It starts at soul on the top floor, law on the middle floor and cosmic on the
 *       bottom floor, then sheds its layers down to air (each layer's wiki duration), then becomes pure energy until
 *       1 hour 20 seconds after it spawned.</li>
 *   <li>Siphoning (rune essence -> the layer's Runespan rune) needs the layer's Runecrafting level and gives the layer's
 *       XP; a success also gives 1-6 rune dust, a failure 1. At most 1,000 dust per runesphere per player.</li>
 *   <li>The pure energy takes up to 1,000 dust a day for 25 Runecrafting XP each (bonus XP and outfits apply).</li>
 * </ul>
 * APPROXIMATIONS: the runesphere NPC forms 15436-15449 are taken as air..soul in the order the Runespan creatures use;
 * the sphere stands on a free island tile near the floor's arrival point; the success chance is the Runespan node rule.
 */
public final class Native950DndRunesphere implements Native950BossModule {
    static final String KEY = "dnd:runesphere";
    // 2h 30m 50s / 0.6s = 15083 ticks (the former 9083 value was one hour short).
    static final int FIRST_FORM = 15436, PURE_ENERGY = 15450, CADENCE = 15083, LIFETIME = 6034, DUST_CAP = 1000;
    /** Layers air..soul: level, XP, duration (ticks), rune. */
    static final int[] LEVEL = {1, 8, 15, 22, 29, 36, 42, 50, 57, 64, 71, 78, 85, 92};
    static final double[] XP = {19, 20, 25.3, 28.6, 34.8, 46.2, 53.2, 61.5, 71.33, 87, 107.5, 120, 146.3, 213};
    static final int[] DURATION = {203, 212, 222, 232, 243, 250, 263, 282, 293, 305, 317, 328, 340, 352};
    static final Native950Runespan.Rune[] RUNE = {Native950Runespan.Rune.AIR, Native950Runespan.Rune.MIND, Native950Runespan.Rune.WATER, Native950Runespan.Rune.EARTH,
            Native950Runespan.Rune.FIRE, Native950Runespan.Rune.BODY, Native950Runespan.Rune.COSMIC, Native950Runespan.Rune.CHAOS, Native950Runespan.Rune.ASTRAL,
            Native950Runespan.Rune.NATURE, Native950Runespan.Rune.LAW, Native950Runespan.Rune.DEATH, Native950Runespan.Rune.BLOOD, Native950Runespan.Rune.SOUL};
    static final String[] NAMES = {"air", "mind", "water", "earth", "fire", "body", "cosmic", "chaos", "astral", "nature", "law", "death", "blood", "soul"};
    static final String[] FLOORS = {"", "Bottom", "Middle", "Top"};

    long tick, nextSpawn = -1, spawnedAt, layerEnds; int layer = -1, floor; boolean schedule = true;
    NPC sphere;
    final Map<String, Integer> dust = new HashMap<>();
    Native950BossRandom random;

    Native950DndRunesphere() { }
    private Native950BossRandom random() { return random != null ? random : Native950BossRandom.live(); }
    static Native950DndRunesphere live() { return Native950BSysDistractions.activity(Native950DndRunesphere.class); }

    public String key() { return KEY; }

    public void verifyCacheBindings() {
        for (int i = 0; i < 14; i++) Native950Dnd.requireNpc(FIRST_FORM + i, "Runesphere");
        Native950Dnd.requireNpc(PURE_ENERGY, "Pure energy"); Native950Dnd.requireItem(Native950Runespan.DUST, "Rune dust");
    }

    public int[] npcIds() { int[] ids = new int[15]; for (int i = 0; i < 14; i++) ids[i] = FIRST_FORM + i; ids[14] = PURE_ENERGY; return ids; }

    boolean energy() { return sphere != null && layer < 0; }

    public void worldTick() {
        tick++;
        if (schedule && nextSpawn < 0) nextSpawn = tick + random().between(200, CADENCE);
        if (schedule && tick >= nextSpawn) { boolean placed = spawn(random().between(1, 3)); nextSpawn = tick + (placed ? CADENCE : 100); }
        if (sphere == null) return;
        if (tick - spawnedAt >= LIFETIME) { clear(); return; }
        if (layer >= 0 && tick >= layerEnds) shed();
    }

    /** A runesphere appears on {@code floor} (1 bottom, 2 middle, 3 top). */
    boolean spawn(int floor) {
        clear();
        WorldTile arrival = floor == 3 ? Native950Runespan.UPPER_ARRIVAL : floor == 2 ? Native950Runespan.MIDDLE_ARRIVAL : Native950Runespan.LOWER_ARRIVAL;
        World.getRegion(arrival.getRegionId(), true);
        WorldTile at = null;
        for (int i = 0; i < 20 && at == null; i++) {
            WorldTile t = Native950DndEvilTree.freeNear(arrival.transform(random().between(-12, 12), random().between(-12, 12), 0), 3);
            if (t != null && Native950Runespan.floor(t) == floor) at = t;
        }
        if (at == null) at = Native950DndEvilTree.freeNear(arrival.transform(2, 2, 0), 4);
        if (at == null) return false;
        this.floor = floor; spawnedAt = tick; dust.clear();
        layer = floor == 3 ? 13 : floor == 2 ? 10 : 6;
        layerEnds = tick + DURATION[layer];
        sphere = Native950Dnd.spawnNpc(FIRST_FORM + layer, at, 0);
        for (Player p : World.getPlayers()) if (p != null && p.isNative950() && !p.hasFinished() && Native950Runespan.inside(p))
            p.sendMessage("<col=ff0000>A runesphere has spawned on the " + FLOORS[floor] + " Floor!");
        return true;
    }

    void shed() {
        WorldTile at = new WorldTile(sphere);
        Native950Dnd.despawnNpc(sphere);
        layer--;
        if (layer >= 0) { sphere = Native950Dnd.spawnNpc(FIRST_FORM + layer, at, 0); layerEnds = tick + DURATION[layer]; }
        else sphere = Native950Dnd.spawnNpc(PURE_ENERGY, at, 0);
        for (Player p : Native950Dnd.playersNear(at, 16)) {
            if (p.getActionManager().getAction() instanceof Siphon) p.getActionManager().forceStop();
            p.sendMessage(layer >= 0 ? "The runesphere has changed its type!" : "The runesphere collapses into a ball of pure energy.");
        }
    }

    void clear() { Native950Dnd.despawnNpc(sphere); sphere = null; layer = -1; }
    public void worldCleared() { clear(); tick = 0; nextSpawn = -1; dust.clear(); }

    // ------------------------------------------------------------------ siphoning and handing in

    public boolean handlesNpc(Player p, NPC n, int option) {
        return n != null && n == sphere && (Native950Dnd.isOption(n, option, "Siphon") || Native950Dnd.isOption(n, option, "Hand in to"));
    }

    public void interactNpc(Player p, NPC n, int option) {
        if (n.getId() == PURE_ENERGY) { handIn(p); return; }
        p.getActionManager().setAction(new Siphon(this, n));
    }

    static final class Siphon extends Action {
        final Native950DndRunesphere module; final NPC npc; final int layer;
        Siphon(Native950DndRunesphere module, NPC npc) { this.module = module; this.npc = npc; this.layer = npc.getId() - FIRST_FORM; }
        private boolean valid(Player p) { return module.sphere == npc && !npc.hasFinished() && p.withinDistance(npc, 6) && p.getPlane() == npc.getPlane(); }
        private String refusal(Player p) {
            if (p.getSkills().getLevel(Skills.RUNECRAFTING) < LEVEL[layer]) return "You need a Runecrafting level of " + LEVEL[layer] + " to siphon from this layer.";
            if (p.getInventory().getAmountOf(Native950Runespan.ESSENCE) < 1) return "You don't have any rune essence to siphon with.";
            return null;
        }
        @Override public boolean start(Player p) {
            String why = refusal(p); if (why != null) { p.sendMessage(why); return false; }
            if (!valid(p)) return false;
            p.setNextFaceEntity(npc); p.setNextAnimation(new Animation(Native950Runespan.SIPHON)); setActionDelay(p, Native950Skilling.cadence(Native950Runespan.CYCLE)); return true;
        }
        @Override public boolean process(Player p) { return valid(p) && refusal(p) == null; }
        @Override public int processWithDelay(Player p) {
            if (!process(p)) return -1;
            module.siphon(p, layer);
            p.setNextAnimation(new Animation(Native950Runespan.SIPHON));
            return Native950Skilling.cadence(Native950Runespan.CYCLE);
        }
        @Override public void stop(Player p) { p.setNextAnimation(new Animation(Native950Runespan.SIPHON_END)); setActionDelay(p, 1); }
    }

    /** One siphon attempt at {@code layer}: rune + XP + 1-6 dust on success, 1 dust on failure (1,000 per sphere). */
    void siphon(Player p, int layer) {
        Native950BossRandom r = random();
        boolean ok = r.chance(Native950Runespan.successChance(p, LEVEL[layer], true));
        int got = dust.getOrDefault(p.getUsername(), 0);
        int add = ok ? r.between(1, 6) : 1;
        add = Math.max(0, Math.min(add, DUST_CAP - got));
        if (ok) {
            if (!Native950Skilling.exchange(p, new Item[]{new Item(Native950Runespan.ESSENCE, 1)}, new Item[]{new Item(RUNE[layer].item, 1)})) return;
            p.getSkills().addXp(Skills.RUNECRAFTING, XP[layer]);
            Native950Urns.fill(p, Skills.RUNECRAFTING, LEVEL[layer], XP[layer]);
            p.setNextGraphics(new Graphics(Native950Runespan.SIPHON_GFX));
        }
        if (add > 0 && Native950Skilling.giveItem(p, Native950Runespan.DUST, add)) {
            dust.put(p.getUsername(), got + add);
            Native950LeaguesDraynor.runeDust(p);
        }
    }

    /** Up to 1,000 dust a day at 25 Runecrafting XP each. */
    int handIn(Player p) {
        long day = Native950Dnd.periodIndex(Native950Dnd.Period.DAILY, Native950Dnd.now());
        long done = Native950Dnd.get(p, "runesphere.day", Long.MIN_VALUE) == day ? Native950Dnd.get(p, "runesphere.handed") : 0;
        int carried = p.getInventory().getAmountOf(Native950Runespan.DUST);
        int n = (int) Math.min(carried, DUST_CAP - done);
        if (n <= 0) { p.sendMessage(carried == 0 ? "You have no rune dust to hand in." : "The pure energy can take no more dust from you today."); return 0; }
        Native950FeatureState before=Native950FeatureState.stored(p);
        if(!Native950QuestExchange.exchange(p,new Item[]{new Item(Native950Runespan.DUST,n)},new Item[0],()->0,
                ()->Native950FeatureState.stored(p)==before&&Native950Dnd.periodIndex(Native950Dnd.Period.DAILY,Native950Dnd.now())==day,()->{}))return 0;
        Native950Dnd.put(p, "runesphere.day", day); Native950Dnd.put(p, "runesphere.handed", done + n);
        // The four tiers count distinct hand-in days, not multiple small exchanges on the same day.
        if(done==0)Native950AchievementEvents.add(p,2832,0,1);
        p.getSkills().addXp(Skills.RUNECRAFTING, 25.0 * n);
        p.sendMessage("You hand " + n + " rune dust to the pure energy.");
        return n;
    }

    public String describe(Player p) { return sphere == null ? "Runesphere: none" : "Runesphere: " + (layer < 0 ? "pure energy" : NAMES[layer]) + " on the " + FLOORS[floor] + " floor"; }
}
