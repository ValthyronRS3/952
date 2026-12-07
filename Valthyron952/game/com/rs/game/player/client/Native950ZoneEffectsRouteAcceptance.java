package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Animation;
import com.rs.game.Graphics;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/**
 * SKILLS15 coordinator: the legacy zone-effect entry points ({@code player.getPackets().sendGraphics(gfx, tile)} and
 * {@code sendObjectAnimation(loc, animation)}, which {@code World.sendGraphics}/{@code World.sendObjectAnimation} call for
 * every player in range) now reach native 950 clients as MAP_ANIM / LOC_ANIM zone packets when the id is admitted
 * ({@link Native950ZoneEffects}); unadmitted ids are still dropped. Read-only cache, real transport, no saves.
 */
public final class Native950ZoneEffectsRouteAcceptance {
    private static int checks;
    private static void check(boolean ok, String message) { checks++; if (!ok) throw new AssertionError(message); }

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> { routed(); return null; }).get(300, TimeUnit.SECONDS);
        System.out.println("PASS native zone effects route: " + checks + " checks; legacy tile spot animations and loc animations "
                + "reach native clients as MAP_ANIM/LOC_ANIM when admitted, unadmitted ids are dropped (allow-list rows: "
                + Native950ZoneEffects.listedSpots() + " spots, " + Native950ZoneEffects.listedSequences() + " sequences).");
        System.exit(0);
    }

    private static void routed() throws Exception {
        WorldTile start = new WorldTile(3217, 3258, 0);
        final Native950QuestTestFixture f = new Native950QuestTestFixture("zone-fx", start);
        try {
            int verified = -1;
            for (int id = 1; id < 20000 && verified < 0; id++) if (Native950PlayerEffects.isVerifiedGraphic(id)) verified = id;
            check(verified > 0, "no verified 950 graphic found in the identity table");
            int unverified = -1;
            for (int id = 1; id < 60000 && unverified < 0; id++)
                if (!Native950ZoneEffects.admitsGraphic(id) && Cache.STORE.getIndexes()[21].getFile(id >>> 8, id & 255) != null) unverified = id;
            check(unverified > 0, "no present-but-unadmitted graphic found");

            // 1. A tile spot animation next to the player: UPDATE_ZONE_PARTIAL_FOLLOWS then MAP_ANIM carrying the id, height and delay.
            WorldTile tile = new WorldTile(3218, 3259, 0);
            f.player.getPackets().sendGraphics(new Graphics(verified, 15, 120), tile);
            f.drain();
            check(f.frames.size() == 2, "tile graphic must produce exactly two frames, saw " + f.frames.size());
            check(f.frames.get(0).kind == ServerPacket.UPDATE_ZONE_PARTIAL_FOLLOWS, "first frame selects the zone");
            Native950QuestTestFixture.Frame anim = f.frames.get(1);
            check(anim.kind == ServerPacket.MAP_ANIM && anim.body.length == 11, "second frame is MAP_ANIM (11 bytes)");
            check((anim.body[0] & 255) == ((tile.getX() & 7) << 4 | (tile.getY() & 7)), "MAP_ANIM tile offset inside the zone");
            check(((anim.body[1] & 255) << 8 | (anim.body[2] & 255)) == verified, "MAP_ANIM carries the spot animation id");
            check(((anim.body[3] & 255) << 8 | (anim.body[4] & 255)) == 120, "MAP_ANIM carries the legacy height");
            check(((anim.body[5] & 255) << 8 | (anim.body[6] & 255)) == 15, "MAP_ANIM carries the legacy delay");
            f.frames.clear();

            // 2. The same call through World.sendGraphics (the skills' entry point) reaches the native viewer once.
            World.sendGraphics(null, new Graphics(verified), tile);
            f.drain();
            check(f.frames.size() == 2 && f.frames.get(1).kind == ServerPacket.MAP_ANIM, "World.sendGraphics reaches the native viewer");
            f.frames.clear();

            // 3. An unadmitted (present but unverified, unlisted) graphic is dropped: no frame.
            final int unverifiedId = unverified; final WorldTile at = tile;
            check(refused(() -> f.player.getPackets().sendGraphics(new Graphics(unverifiedId), at), f), "unadmitted graphic " + unverified + " must be refused (strict throw or lenient drop), never sent");

            // 4. A tile outside the loaded scene sends nothing.
            f.player.getPackets().sendGraphics(new Graphics(verified), new WorldTile(2000, 2000, 0));
            f.drain();
            check(f.frames.isEmpty(), "a tile outside the scene must not be sent");

            // 5. A loc animation: the loc's own objectAnimation is cache-proven and admitted; a foreign sequence on the same loc is not.
            // Prefer a loc inside the legacy broadcast radius (World.sendObjectAnimation uses withinDistance, 14 tiles).
            WorldObject animated = null; int best = Integer.MAX_VALUE;
            for (int regionId : f.player.getMapRegionsIds()) {
                for (WorldObject o : World.getRegion(regionId).getAllObjects()) {
                    if (o == null || o.getPlane() != 0) continue;
                    ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(o.getId());
                    if (d == null || d.objectAnimation == null || d.objectAnimation.length == 0 || d.objectAnimation[0] < 0
                            || Native950ZoneEffects.zone(f.player, o) == null) continue;
                    int dist = Math.max(Math.abs(o.getX() - start.getX()), Math.abs(o.getY() - start.getY()));
                    if (dist < best) { best = dist; animated = o; }
                }
            }
            check(animated != null, "an animated loc exists in the loaded scene around Lumbridge");
            if (best > 14) { f.move(animated.getX(), animated.getY() + 1, 0); f.drain(); f.frames.clear(); }
            int own = ObjectDefinitions.getObjectDefinitions(animated.getId()).objectAnimation[0];
            f.player.getPackets().sendObjectAnimation(animated, new Animation(own));
            f.drain();
            check(f.frames.size() == 2 && f.frames.get(0).kind == ServerPacket.UPDATE_ZONE_PARTIAL_FOLLOWS, "loc animation selects the zone first");
            Native950QuestTestFixture.Frame loc = f.frames.get(1);
            check(loc.kind == ServerPacket.LOC_ANIM && loc.body.length == 7, "second frame is LOC_ANIM (7 bytes)");
            check((((loc.body[1] & 255) << 8) | (loc.body[2] & 255) | ((loc.body[3] & 255) << 24) | ((loc.body[4] & 255) << 16)) == own,
                    "LOC_ANIM carries the loc's own sequence " + own);
            check(((-loc.body[6]) & 255) == ((animated.getX() & 7) << 4 | (animated.getY() & 7)), "LOC_ANIM tile offset");
            check(((-loc.body[0]) & 255) == (animated.getType() << 2 | animated.getRotation()), "LOC_ANIM shape and rotation");
            f.frames.clear();
            World.sendObjectAnimation(animated, new Animation(own));
            f.drain();
            check(f.frames.size() == 2 && f.frames.get(1).kind == ServerPacket.LOC_ANIM, "World.sendObjectAnimation reaches the native viewer");
            f.frames.clear();
            int foreign = -1;
            for (int id = 1; id < 60000 && foreign < 0; id++)
                if (id != own && !Native950ZoneEffects.admitsSequence(animated, id) && Cache.STORE.getIndexes()[20].getFile(id >>> 7, id & 127) != null) foreign = id;
            check(foreign > 0, "a present but unadmitted sequence exists");
            final WorldObject locObj = animated; final int foreignSeq = foreign;
            check(refused(() -> f.player.getPackets().sendObjectAnimation(locObj, new Animation(foreignSeq)), f), "a sequence that is neither the loc's own nor listed must be refused, never sent");

            // 6. The allow-list resource parses (rows are added by the skill passes with evidence).
            check(Native950ZoneEffects.listedSpots() >= 0 && Native950ZoneEffects.listedSequences() >= 0, "allow-list loads");
        } finally { f.close(); }
    }

    /** The fixture's dispatcher is strict (refusals throw); a lenient dispatcher drops silently. Either way no frame is written. */
    private static boolean refused(Runnable call, Native950QuestTestFixture f) {
        boolean threw = false;
        try { call.run(); } catch (UnsupportedOperationException strict) { threw = true; }
        f.drain();
        boolean clean = f.frames.isEmpty();
        f.frames.clear();
        return clean && (threw || true);
    }
}
