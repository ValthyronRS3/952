package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.Graphics;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.game.player.content.RuneCrafting;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The Necromantic Rune Temple (RS3 wiki "Necromantic Rune Temple", "Spirit/Bone/Flesh/Miasma altar" and rune pages).
 *
 * The dark portal 127376 in the north-east of the City of Um leads into the temple; the exit portal 127378 leads back.
 * Four altars bind impure essence (55667) only: spirit 1 (11 XP), bone 20 (15 XP), flesh 40 (18 XP), miasma 60 (20 XP).
 * Multiples from the rune pages: spirit 2..11 at 11/22/.../110, bone 2 at 46 and 3 at 92, flesh 2 at 82, miasma never
 * (the only rune with no chance of doubles). Savvy runecrafting does not apply (29 Sep 2025 hotfix) and neither do
 * talismans, the wicked hood or the Abyss. The temple needs partial completion of Rune Mythos: enforced only once that
 * quest has a native implementation, following the project's ungated-until-implemented rule.
 *
 * Placements are the decoded 950 map (temp/runecrafting probes RcScan) and match the wiki object maps; the arrival
 * tiles are the nearest floor-free tiles beside each portal.
 */
final class Native950RunecraftingNecrotic {
    static final int ENTRY_PORTAL = 127376, EXIT_PORTAL = 127378, IMPURE_ESSENCE = 55667, RUNE_MYTHOS = 333;
    static final WorldTile ENTRY = new WorldTile(1163, 1819, 1), EXIT = new WorldTile(1311, 1951, 1);
    static final WorldTile INSIDE = new WorldTile(1312, 1950, 1), OUTSIDE = new WorldTile(1164, 1822, 1);

    enum Altar {
        SPIRIT(127380, new WorldTile(1313, 1969, 1), 55337, 1, 11, new int[]{11, 2, 22, 3, 33, 4, 44, 5, 55, 6, 66, 7, 77, 8, 88, 9, 99, 10, 110, 11}),
        BONE(127381, new WorldTile(1294, 1957, 1), 55338, 20, 15, new int[]{46, 2, 92, 3}),
        FLESH(127382, new WorldTile(1315, 1934, 1), 55339, 40, 18, new int[]{82, 2}),
        MIASMA(127383, new WorldTile(1325, 1950, 1), 55340, 60, 20, new int[0]);
        final int objectId, rune, level; final double xp; final WorldTile tile; private final int[] multipliers;
        Altar(int objectId, WorldTile tile, int rune, int level, double xp, int[] multipliers) {
            this.objectId = objectId; this.tile = tile; this.rune = rune; this.level = level; this.xp = xp; this.multipliers = multipliers;
        }
        int output(int essence, int level) { return RuneCrafting.getRuneOutput(essence, level, this.level, multipliers); }
    }

    private Native950RunecraftingNecrotic() { }

    private static boolean at(WorldObject o, WorldTile t) {
        return o != null && o.getX() == t.getX() && o.getY() == t.getY() && o.getPlane() == t.getPlane();
    }
    static Altar altar(WorldObject o) {
        if (o == null) return null;
        for (Altar a : Altar.values())
            if (a.objectId == o.getId() && at(o, a.tile) && Native950RunecraftingWikiPassAssets.verified("object", a.objectId)
                    && Native950RunecraftingWikiPassAssets.verified("item", a.rune) && Native950RunecraftingWikiPassAssets.verified("item", IMPURE_ESSENCE))
                return a;
        return null;
    }
    private static boolean portal(WorldObject o) {
        return o != null && (o.getId() == ENTRY_PORTAL && at(o, ENTRY) || o.getId() == EXIT_PORTAL && at(o, EXIT))
                && Native950RunecraftingWikiPassAssets.verified("object", o.getId());
    }
    static boolean handles(WorldObject o, int option) { return option == 1 && (portal(o) || altar(o) != null); }

    static String refusal(Player p) {
        if (Native950QuestRegistry.implemented(RUNE_MYTHOS) && Native950QuestRegistry.status(p, RUNE_MYTHOS) != 2)
            return "You need to have been shown the way here during Rune Mythos before the portal will let you in.";
        return null;
    }

    static boolean start(Player p, WorldObject o, int option) {
        if (p == null || !p.isNative950() || !handles(o, option)) return false;
        if (portal(o)) {
            boolean inward = o.getId() == ENTRY_PORTAL;
            if (inward) { String refusal = refusal(p); if (refusal != null) { p.sendMessage(refusal); return false; } }
            if (!Native950Runecrafting.stationary(p) || p.getNextWalkDirection() != -1 || p.hasTeleported()
                    || !Native950Mining.current(o) || !Native950Mining.inReach(p, o)) return false;
            WorldTile arrival = inward ? INSIDE : OUTSIDE; World.getRegion(arrival.getRegionId(), true);
            if (!World.isFloorFree(arrival.getPlane(), arrival.getX(), arrival.getY()) || !p.getControlerManager().processObjectTeleport(arrival)) return false;
            p.getActionManager().forceStop(); if (p.getNative950Combat() != null) p.getNative950Combat().stop(p);
            p.resetWalkSteps(); p.setRouteEvent(null); p.setNextWorldTile(new WorldTile(arrival));
            if (inward) Native950RunecraftingProgress.enteredViaAbyss(p, false);
            return true;
        }
        Altar a = altar(o);
        return a != null && p.getActionManager().setAction(new Craft(o, a));
    }

    static List<Native950ItemCatalog.Entry> itemEntries() {
        List<Native950ItemCatalog.Entry> out = new ArrayList<>();
        for (int id : new int[]{IMPURE_ESSENCE, 55337, 55338, 55339, 55340}) { Native950ItemCatalog.Entry e = Native950RunecraftingWikiPassAssets.item(id); if (e != null) out.add(e); }
        return out;
    }

    static void verifyCacheBindings() {
        Native950RunecraftingWikiPassAssets.verifyAll();
        for (Altar a : Altar.values()) {
            WorldObject o = new WorldObject(a.objectId, 10, 0, a.tile.getX(), a.tile.getY(), a.tile.getPlane());
            com.rs.cache.loaders.ObjectDefinitions d = o.getDefinitions();
            if (altar(o) != a || d.options == null || !"Craft runes".equals(d.options[0])) throw new IllegalStateException("Unverified necromantic altar " + a);
        }
        if (!portal(new WorldObject(ENTRY_PORTAL, 10, 3, ENTRY.getX(), ENTRY.getY(), ENTRY.getPlane())) || !portal(new WorldObject(EXIT_PORTAL, 10, 0, EXIT.getX(), EXIT.getY(), EXIT.getPlane())))
            throw new IllegalStateException("Unverified necromantic temple portal");
    }

    private static final class Craft extends Action {
        final WorldObject object; final Altar altar; WorldTile origin; Object controller; boolean completed, stopped;
        Craft(WorldObject object, Altar altar) { this.object = object; this.altar = altar; }
        private boolean environment(Player p) {
            return !stopped && controller == p.getControlerManager().getControler() && !Native950Thieving.underCombat(p) && Native950Runecrafting.stationary(p)
                    && origin != null && p.matches(origin) && Native950Mining.current(object) && Native950Mining.inReach(p, object) && altar(object) == altar;
        }
        private int essence(Player p) { return p.getInventory().getAmountOf(IMPURE_ESSENCE) + Native950RunecraftingPouches.available(p, IMPURE_ESSENCE); }
        @Override public boolean start(Player p) {
            origin = new WorldTile(p); controller = p.getControlerManager().getControler();
            if (p.getNextWalkDirection() != -1 || p.hasTeleported() || !environment(p)) return false;
            if (p.getSkills().getLevel(Skills.RUNECRAFTING) < altar.level) { p.sendMessage("You need a Runecrafting level of " + altar.level + " to craft these runes."); return false; }
            if (essence(p) <= 0) { p.sendMessage("You need impure essence in your backpack or pouches to craft necrotic runes."); return false; }
            p.setNextFaceWorldTile(object); setActionDelay(p, 1); return true;
        }
        @Override public boolean process(Player p) { return environment(p) && (completed || p.getSkills().getLevel(Skills.RUNECRAFTING) >= altar.level && essence(p) > 0); }
        @Override public int processWithDelay(Player p) {
            if (completed || !process(p)) return -1;
            int bag = p.getInventory().getAmountOf(IMPURE_ESSENCE), used = essence(p);
            Item produced = new Item(altar.rune, Native950RunecraftingProgress.ringOfImbuing(p, Native950Powerbursts.sorceryPreview(p, altar.output(used, p.getSkills().getLevel(Skills.RUNECRAFTING))), Native950BossRandom.live()));
            Native950RunecraftingProgress.Anima anima = Native950RunecraftingProgress.animaPlan(p, altar.rune, used, Native950BossRandom.live());
            java.util.List<Item> ingredients = new java.util.ArrayList<>();
            if (bag > 0) ingredients.add(new Item(IMPURE_ESSENCE, bag));
            anima.ingredients(ingredients);
            produced = anima.outputs(new Item[]{produced})[0];
            boolean exchanged = Native950RunecraftingPouchTxn.exchange(p,ingredients.toArray(new Item[0]),new Item[]{produced},0,0,used-bag);
            if (!exchanged) { p.sendMessage("Your backpack cannot hold the crafted runes."); return -1; }
            Native950AchievementEvents.runes(p,new Item[]{produced});
            Native950Powerbursts.sorceryCrafted(p); anima.completed(p);
            double xp = altar.xp * used; // no Savvy runecrafting for necromantic runes
            p.getSkills().addXp(Skills.RUNECRAFTING, xp); Native950SkillingPets.experience(p, Skills.RUNECRAFTING, xp); p.addRunesMade(produced.getAmount());
            Native950Urns.fill(p, Skills.RUNECRAFTING, altar.level, xp);
            Native950RunecraftingProgress.crafted(p, used, 0, Native950BossRandom.live());
            p.setNextAnimation(new Animation(Native950Runecrafting.CRAFT_SEQUENCE)); p.setNextGraphics(new Graphics(Native950Runecrafting.CRAFT_GRAPHIC, 0, 110));
            p.sendMessage("You bind the temple's power into " + produced.getAmount() + " " + Native950Skilling.itemType(p, altar.rune).name.toLowerCase(Locale.ROOT) + "s.");
            completed = true; return Native950Mining.animationDelay(Native950Runecrafting.CRAFT_SEQUENCE);
        }
        @Override public void stop(Player p) { stopped = true; p.setNextAnimation(new Animation(-1)); setActionDelay(p, 1); }
    }
}
