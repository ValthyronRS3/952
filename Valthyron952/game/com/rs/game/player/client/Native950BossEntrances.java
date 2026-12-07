package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;

/**
 * BOSSES foundation (C0 skeleton; instances fills): boss encounter entrances (FOUNDATION 2.9). An {@link Entrance} row
 * pins an object id, its tile and its option labels 1..5 (verified against the 950 cache), with the {@link Kind} of each
 * option its owner claims ({@code null} = an option another module owns - split ownership, e.g. a GWD1 chamber door's
 * "Open" belongs to {@code sys:gwd1-dungeon}; the audit fails when two modules claim one (object, option)).
 * {@link #use} routes START_PRIVATE to the instance UI, JOIN_PRIVATE to the instances stream's own name prompt (the reply
 * arrives through H1), REJOIN_PRIVATE to {@code Native950BossInstances.rejoin}, ENTER_PUBLIC/QUICK_START to the module's
 * {@link PublicEntry}; every refusal names its reason.
 *
 * <p>Option ownership is pinned by both the entrance row and the live cache label. {@code START_PRIVATE} opens the
 * instance window 1591 ({@link Native950BossInstanceWindow}, DIALOGUE-UI) when the spec names a cache instance struct,
 * otherwise the accepted default-instance route from DECISIONS #10. The group-name prompt is session-bound and routed
 * through H1.
 */
final class Native950BossEntrances {
    enum Kind { ENTER_PUBLIC, START_PRIVATE, JOIN_PRIVATE, REJOIN_PRIVATE, QUICK_START, EXIT, CUSTOM }

    private Native950BossEntrances() { }

    /**
     * "Public encounter", "Private encounter", "Join private encounter", "Rejoin last private encounter", "Join instance",
     * "Rejoin last instance", "Instanced encounter", "Quick instanced encounter" map to their kinds; "Quick traverse" is
     * CUSTOM until the instances stream settles it; option-1 verbs ("Activate", "Enter", ...) are mapped per entrance
     * row, so any other label answers null.
     */
    static Kind kindOf(String cacheLabel) {
        if (cacheLabel == null) return null;
        switch (cacheLabel.trim()) {
            case "Public encounter": return Kind.ENTER_PUBLIC;
            case "Private encounter": case "Instanced encounter": return Kind.START_PRIVATE;
            case "Join private encounter": case "Join instance": return Kind.JOIN_PRIVATE;
            case "Rejoin last private encounter": case "Rejoin last instance": return Kind.REJOIN_PRIVATE;
            case "Quick instanced encounter": return Kind.QUICK_START;
            case "Quick traverse": return Kind.CUSTOM;
            default: return null;
        }
    }

    static final class Entrance {
        final int objectId;
        final WorldTile tile;
        /** Pinned 1..5 labels. */
        final String[] expectedOptions;
        /** Per option; null = not claimed. */
        final Kind[] kinds;

        Entrance(int objectId, WorldTile tile, String[] expectedOptions, Kind[] kinds) {
            if (objectId < 0 || tile == null) throw new IllegalArgumentException("An entrance needs an object id and a tile");
            if (expectedOptions == null || kinds == null || expectedOptions.length == 0 || expectedOptions.length > 5 || kinds.length != expectedOptions.length)
                throw new IllegalArgumentException("An entrance lists 1..5 option labels and one kind (or null) per label");
            boolean claims = false;
            for (int i = 0; i < kinds.length; i++) {
                if (expectedOptions[i] == null) throw new IllegalArgumentException("Option " + (i + 1) + " of object " + objectId + " has no label");
                if (kinds[i] != null) claims = true;
            }
            if (!claims) throw new IllegalArgumentException("Entrance " + objectId + " claims no option");
            this.objectId = objectId; this.tile = new WorldTile(tile); this.expectedOptions = expectedOptions.clone(); this.kinds = kinds.clone();
        }

        /** The kind of 1-based {@code option}, or null when this row does not claim it. */
        Kind kind(int option) { return option < 1 || option > kinds.length ? null : kinds[option - 1]; }
    }

    /** Quest gates, skills, KC, keys, Teleport Block, items. */
    interface Requirements { String refusal(Player p, Kind kind); }
    /** Walk/teleport into the real lair, remembering the entrance used. */
    interface PublicEntry { void enter(Player p, Entrance via); }

    /** Only options whose kind is non-null and whose pinned label still matches the live object. */
    static boolean accepts(Native950BossModule owner, Entrance[] rows, Player p, WorldObject o, int option) {
        return find(rows, o, option) != null;
    }

    static void use(Native950BossModule owner, Entrance[] rows, Player p, WorldObject o, int option,
                    Native950BossInstanceSpec spec, Requirements req, PublicEntry pub) {
        Entrance via = find(rows, o, option);
        if (owner == null || p == null || via == null) return;
        Kind kind = via.kind(option);
        if (kind != Kind.EXIT && req != null) {
            String refusal = req.refusal(p, kind);
            if (refusal != null && !refusal.isEmpty()) { p.sendMessage(refusal); return; }
        }
        switch (kind) {
            case START_PRIVATE:
            case QUICK_START:
                if (spec == null) { p.sendMessage("This boss has no private-instance configuration."); return; }
                Native950BossInstanceUi.open(p, spec, ()->{
                    WorldTile approach=owner.approach(p,o,option);
                    if(!owner.acceptsObject(p,o,option)||approach!=null&&!approach.matches(p))return "This entrance is no longer available.";
                    return req==null?null:req.refusal(p,kind);
                });
                return;
            case JOIN_PRIVATE:
                Native950BossInstanceUi.joinPrompt(p, owner.key());
                return;
            case REJOIN_PRIVATE:
                if (!Native950BossInstances.rejoin(p, owner.key()))
                    p.sendMessage("You have no live private instance of this boss to rejoin.");
                return;
            case EXIT:
                if (Native950BossInstances.leave(p)) return;
                // Public lairs and boss-owned return routes are handled by the owning module.
                if (pub != null) pub.enter(p, via); else p.sendMessage("There is no active boss instance to leave.");
                return;
            case ENTER_PUBLIC:
            case CUSTOM:
                if (pub != null) pub.enter(p, via); else p.sendMessage("This entrance route is not available yet.");
                return;
            default:
                p.sendMessage("This encounter route is not available yet.");
        }
    }

    /** Every row's (id, tile, options) against the 950 cache and loaded map. */
    static void verify(Entrance[] rows) {
        if (Cache.STORE == null || !Cache.isFlatReadOnly())
            throw new IllegalStateException("Boss entrance verification requires the read-only 950 cache");
        if (rows == null || rows.length == 0) throw new IllegalArgumentException("At least one boss entrance is required");
        for (Entrance row : rows) {
            if (row == null) throw new IllegalArgumentException("A boss entrance row is null");
            ObjectDefinitions definitions = ObjectDefinitions.getObjectDefinitions(row.objectId);
            verifyOptions(row, definitions == null ? null : definitions.options);
            World.getRegion(row.tile.getRegionId(), true);
            WorldObject live = null;
            for (int slot = 0; slot < 4 && live == null; slot++) {
                WorldObject candidate = World.getObjectWithSlot(row.tile, slot);
                if (candidate != null && candidate.getId() == row.objectId) live = candidate;
            }
            if (live == null)
                throw new IllegalStateException("Boss entrance " + row.objectId + " is not placed at " + row.tile);
            verifyOptions(row, live.getDefinitions() == null ? null : live.getDefinitions().options);
        }
    }

    private static Entrance find(Entrance[] rows, WorldObject object, int option) {
        if (rows == null || object == null || option < 1 || option > 5) return null;
        for (Entrance row : rows) {
            if (row == null || row.objectId != object.getId() || row.tile.getX() != object.getX()
                    || row.tile.getY() != object.getY() || row.tile.getPlane() != object.getPlane()
                    || row.kind(option) == null) continue;
            String actual = optionLabel(object, option);
            if (actual != null && row.expectedOptions[option - 1].equals(actual)) return row;
        }
        return null;
    }

    private static String optionLabel(WorldObject object, int option) {
        if (object == null || object.getDefinitions() == null || object.getDefinitions().options == null
                || option < 1 || option > object.getDefinitions().options.length) return null;
        return object.getDefinitions().options[option - 1];
    }

    private static void verifyOptions(Entrance row, String[] actual) {
        if (actual == null || actual.length < row.expectedOptions.length)
            throw new IllegalStateException("Boss entrance " + row.objectId + " has fewer live options than its pin");
        for (int i = 0; i < row.expectedOptions.length; i++)
            if (!row.expectedOptions[i].equals(actual[i]))
                throw new IllegalStateException("Boss entrance " + row.objectId + " option " + (i + 1) + " changed from '"
                        + row.expectedOptions[i] + "' to '" + actual[i] + "'");
    }
}
