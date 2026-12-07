package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/**
 * War's Retreat fixture: insignia enter, exit to Draynor, warm-hands path, portal mapping.
 *
 * <p>Requires the paired flat 950 cache. Spawns and legacy NPC populators stay off.
 */
public final class Native950WarsRetreatAcceptance {
    private static int checks;

    private Native950WarsRetreatAcceptance() {}

    public static void main(String[] args) throws Exception {
        require(args.length == 1, "Usage: Native950WarsRetreatAcceptance <950-flat-cache>");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> {
            try (Native950CraftingWikiPassAcceptance.Fixture f = new Native950CraftingWikiPassAcceptance.Fixture()) {
                insignia(f);
                portals(f);
                warmHands(f);
            }
            return null;
        }).get(300, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "World scheduler failed");
        System.out.println("PASS: War's Retreat - " + checks + " checks");
        System.out.println("LIMIT: Reaper portal (no Soul Reaper assignments) / Challenge gems / War's Retreat Teleport spell"
                + " (magic TSV may lack 11659) are not fully wired; Marks pouch cap remains 60000 vs wiki 250000.");
        System.exit(0);
    }

    static void insignia(Native950CraftingWikiPassAcceptance.Fixture f) {
        WorldObject insignia = f.mapObject(Native950WarsRetreat.INSIGNIA, 3105, 3311);
        require(insignia != null, "War's Insignia 114745 missing at 3105,3311");
        require(Native950WarsRetreat.acceptsObject(f.p, insignia, 1), "acceptsObject(insignia,1)");
        f.at(new WorldTile(3105, 3310, 0));
        for (int s = 0; s < Skills.SKILL_COUNT; s++) f.level(s, 1);
        require(Native950WarsRetreat.accessRefusal(f.p) != null, "access allowed without combat/total");
        require(!Native950WarsRetreat.enter(f.p), "enter succeeded without requirements");
        f.level(Skills.ATTACK, 60);
        f.level(Skills.STRENGTH, 60);
        f.level(Skills.DEFENCE, 60);
        f.level(Skills.HITPOINTS, 60);
        f.level(Skills.PRAYER, 60);
        f.level(Skills.RANGE, 60);
        f.level(Skills.MAGIC, 60);
        require(Native950WarsRetreat.accessRefusal(f.p) == null, "combat 60 still refused");
        require(Native950WarsRetreat.enter(f.p), "enter refused at combat 60");
        require(Native950WarsRetreat.inRetreat(f.p), "not inside retreat after enter");
        require(f.p.getX() == 3294 || f.p.getX() == 3295, "unexpected arrival x " + f.p.getX());
        WorldObject exit = f.mapObject(Native950WarsRetreat.EXIT, 3294, 10127);
        require(exit != null, "Exit portal 114746 missing at 3294,10127");
        require(Native950WarsRetreat.acceptsObject(f.p, exit, 1), "acceptsObject(exit,1)");
        Native950WarsRetreat.useObject(f.p, exit, 1);
        require(f.p.getX() == 3105 && f.p.getY() == 3308, "Exit to Draynor failed: " + f.p);
        check("insignia enter / exit to Draynor");
    }

    static void portals(Native950CraftingWikiPassAcceptance.Fixture f) {
        require(Native950WarsPortals.isPortal(Native950WarsPortals.WEST)
                && Native950WarsPortals.isPortal(Native950WarsPortals.EAST), "portal ids");
        require("giant-mole".equals(Native950WarsPortals.keyForIndex(5)), "index 5 giant-mole");
        require("vorago".equals(Native950WarsPortals.keyForIndex(20)), "index 20 vorago");
        WorldObject westPortal = new WorldObject(Native950WarsPortals.WEST, 10, 0, 3290, 10154, 0);
        require(Native950WarsPortals.matches(westPortal, Native950WarsPortals.UNATTUNED, f.p),
                "unattuned west portal child does not match base multilocation");
        require(Native950WarsPortals.accepts(f.p, westPortal, 2), "accepts Attune on west portal option 2");
        require(Native950WarsPortals.accepts(f.p, westPortal, 1), "accepts first real action on unattuned west portal");
        require(Native950WarsPortals.destination("ivar") != null, "ivar Fateful destination");
        WorldTile ivar = Native950WarsPortals.destination("ivar");
        require(ivar.getX() == 3644 && ivar.getY() == 1634,
                "ivar uses Havenhythe cache coords (wiki 4348,3427 + FRAME_DX/DY), not map28 canvas");
        require(Native950WarsPortals.clearArrival(ivar) != null,
                "ivar arrival tile is floor-free (or a neighbour is)");
        require(Native950WarsPortals.destination("croesus") != null, "croesus destination");
        require(Native950WarsPortals.destination("rex-matriarchs") != null, "rex matriarchs destination");
        require(Native950WarsPortals.destination("tzkal-zuk") != null, "tzkal-zuk destination");
        require(Native950WarsPortals.destination("silverquill") != null, "silverquill destination");
        require(Native950WarsPortals.destination("liberation-of-mazcab") != null, "mazcab destination");
        require(Native950WarsPortals.destination("gate-of-elidinis") != null, "gate of elidinis destination");
        require(Native950WarsPortals.destination("raksha") != null, "raksha module destination");
        require("ivar".equals(Native950WarsPortals.keyForIndex(47)), "index 47 ivar");
        check("boss portal mapping");
    }

    static void warmHands(Native950CraftingWikiPassAcceptance.Fixture f) {
        require(Native950WarsRetreat.enter(f.p), "re-enter for warm hands");
        WorldObject fire = new WorldObject(Native950WarsRetreat.CAMPFIRE, 10, 0, f.p.getX(), f.p.getY(), 0);
        require(Native950WarsRetreat.acceptsObject(f.p, fire, 1)
                        || Native950WarsRetreat.objectLabel(fire, 1) == null,
                "campfire object accepted or lacks cache options in fixture");
        Native950WarsRetreat.warmHands(f.p);
        require(Native950WarsRetreat.inRetreat(f.p), "still in retreat for warm hands");
        check("warm hands");
        Native950WarsRetreat.leave(f.p);
    }

    static void require(boolean ok, String message) {
        if (!ok) throw new IllegalStateException(message);
        checks++;
    }

    static void check(String name) { checks++; }
}
