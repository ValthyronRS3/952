package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Christmas Village hub in the Land of Snow (wiki Christmas Village, ~5207,9777) + GE portal.
 * Live only while {@link Native950ChristmasEvents#isActive()}.
 * <p>
 * Hub NPCs: Noel, Clementine, Not-So-Secret-Santa, Holly, Buddy, Cole, Diango, Ru/Dolph/Felix.
 * Santa / Head snow imp / city reps stay with It's Snow Bother on the same map.
 * Access: GE portal {@code 134724} -> village; Gate to Gielinor {@code 128777} -> GE.
 */
public final class Native950ChristmasVillage {

    /** Land of Snow Christmas Village (WorldTile region for Santa's clearing). */
    public static final int HUB_REGION = ((5207 >> 6) << 8) + (9777 >> 6);

    public static final WorldTile HUB = t(5207, 9777, 0);
    /** Walkable stand tile south of Santa - never the scenery square itself. */
    public static final WorldTile ARRIVAL = t(5208, 9775, 0);
    /** Static GE portal scenery (blocked). Interactions use this tile; stand beside it. */
    public static final WorldTile GE_PORTAL_TILE = t(3179, 3476, 0);
    /** Free stand tile west of the GE portal - leaveVillage / login-safe. */
    public static final WorldTile GE_RETURN = t(3165, 3487, 0);
    public static final WorldTile GATE_TILE = t(5202, 9761, 0);

    public static final int NOEL = 30746, CLEMENTINE = 30747, NSSS = 30751, BUDDY = 30752;
    public static final int HOLLY = 30753, COLE = 30775, DIANGO = 18878;
    public static final int RU = 30748, DOLPH = 30749, FELIX = 30750;

    /** Seasonal Christmas Village portal (no static pin in 950). Prefer not spawning over the GE. */
    public static final int PORTAL_ENTER = 134724;
    /** Static GE north "Portal" already at {@link #GE_PORTAL_TILE} (type 11) - use this, do not overlay 134724. */
    public static final int GE_PORTAL_STATIC = 59463;
    public static final int GATE_EXIT = 128777;    // Gate to Gielinor
    public static final int POSTBOX = 128708;
    public static final int POSTBOX_SIMPLE = 128709;
    public static final int BANK_CHEST = 129031;
    public static final int GIANT_PRESENT = 128790;
    public static final int IMPISH_PRESENT = 118609;

    private static final List<NpcPin> NPCS;
    private static final List<ObjPin> OBJECTS;
    private static final List<NPC> population = new ArrayList<>();
    private static final List<WorldObject> authoredObjects = new ArrayList<>();

    static {
        // harvest-950 pins where available; Buddy/Felix/Diango/Cole filled beside the lodge/workshop
        List<NpcPin> n = new ArrayList<>();
        n.add(new NpcPin(NOEL, 5208, 9823, 0));
        n.add(new NpcPin(CLEMENTINE, 5214, 9829, 0));
        n.add(new NpcPin(NSSS, 5206, 9796, 0));
        n.add(new NpcPin(HOLLY, 5221, 9792, 0));
        n.add(new NpcPin(BUDDY, 5210, 9831, 0));
        n.add(new NpcPin(COLE, 5204, 9790, 0));
        n.add(new NpcPin(DIANGO, 5258, 9778, 0)); // east of decoration bench / workshop
        n.add(new NpcPin(RU, 5212, 9833, 0));
        n.add(new NpcPin(DOLPH, 5220, 9833, 0));
        n.add(new NpcPin(FELIX, 5216, 9833, 0));
        NPCS = Collections.unmodifiableList(n);

        List<ObjPin> o = new ArrayList<>();
        // Do NOT spawn PORTAL_ENTER on GE_PORTAL_TILE: cache already has GE_PORTAL_STATIC 59463 there.
        // Overlaying 134724 (wrong type/rot) hangs clients loading the Grand Exchange on login.
        // Static map already has postbox / impish / gate; author only missing village props
        o.add(new ObjPin(BANK_CHEST, t(5200, 9792, 0), 10, 0));
        o.add(new ObjPin(GIANT_PRESENT, t(5203, 9795, 0), 10, 0)); // near NSSS
        OBJECTS = Collections.unmodifiableList(o);
    }

    private Native950ChristmasVillage() { }

    static WorldTile t(int x, int y, int z) { return new WorldTile(x, y, z); }

    public static boolean live() {
        return Native950ChristmasEvents.isActive();
    }

    public static int populateRegion(int regionId) {
        if (!live()) return 0;
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return 0;
        try {
            int placed = 0;
            for (NpcPin pin : NPCS) {
                if (pin.tile.getRegionId() != regionId) continue;
                if (placeNpc(pin)) placed++;
            }
            for (ObjPin pin : OBJECTS) {
                if (pin.tile.getRegionId() != regionId) continue;
                if (placeObject(pin)) placed++;
            }
            if (placed > 0)
                System.out.println("[christmas] region " + regionId + ": placed " + placed + " village rows");
            return placed;
        } catch (Throwable t) {
            System.err.println("[christmas] populateRegion " + regionId + " failed: " + t);
            return 0;
        }
    }

    private static boolean placeNpc(NpcPin pin) {
        forgetNpcs();
        for (NPC npc : population) {
            if (npc.getId() == pin.id
                    && npc.getRespawnTile().getX() == pin.tile.getX()
                    && npc.getRespawnTile().getY() == pin.tile.getY()
                    && npc.getRespawnTile().getPlane() == pin.tile.getPlane())
                return false;
        }
        try {
            NPC npc = NPC.createNative950Diagnostic(pin.id, pin.tile);
            Native950World.getInstance().addAuthoredNpc(npc, null, 2);
            population.add(npc);
            return true;
        } catch (RuntimeException e) {
            System.out.println("[christmas] NPC " + pin.id + " refused at " + pin.tile.getX() + ","
                    + pin.tile.getY() + ": " + e.getMessage());
            return false;
        }
    }

    private static boolean placeObject(ObjPin pin) {
        try {
            ObjectDefinitions defs = ObjectDefinitions.getObjectDefinitions(pin.id);
            if (defs == null) {
                System.out.println("[christmas] object " + pin.id + " missing definitions; skip");
                return false;
            }
            World.getRegion(pin.tile.getRegionId(), true);
            if (World.getObjectWithId(pin.tile, pin.id) != null) return false;
            WorldObject obj = new WorldObject(pin.id, pin.type, pin.rot,
                    pin.tile.getX(), pin.tile.getY(), pin.tile.getPlane());
            World.spawnObject(obj);
            authoredObjects.add(obj);
            return true;
        } catch (RuntimeException e) {
            System.out.println("[christmas] object " + pin.id + " refused at " + pin.tile.getX() + ","
                    + pin.tile.getY() + ": " + e.getMessage());
            return false;
        }
    }

    /** GE north portal tile: static 59463, or authored 134724 if ever present. */
    private static boolean isGePortal(WorldObject o) {
        if (o == null) return false;
        int id = o.getId();
        if (id != PORTAL_ENTER && id != GE_PORTAL_STATIC) return false;
        return o.getX() == GE_PORTAL_TILE.getX()
                && o.getY() == GE_PORTAL_TILE.getY()
                && o.getPlane() == GE_PORTAL_TILE.getPlane();
    }

    private static void forgetNpcs() {
        for (Iterator<NPC> it = population.iterator(); it.hasNext(); )
            if (it.next().hasFinished()) it.remove();
    }

    // ------------------------------------------------------------------ interactions

    public static boolean handlesNpc(NPC npc, int option) {
        if (!live() || npc == null || option < 1) return false;
        if (!isVillageNpc(npc.getId())) return false;
        String label = npc.getNative950MenuOption(option);
        if (label == null) return false;
        int id = npc.getId();
        if (id == HOLLY)
            return eq(label, "Talk to") || eq(label, "Open Christmas Spirit Shop");
        if (id == NSSS)
            return eq(label, "Talk to") || eq(label, "Donate gift") || eq(label, "Claim gift");
        if (id == NOEL)
            return eq(label, "Talk to") || eq(label, "Exchange paper") || eq(label, "Present info");
        if (id == CLEMENTINE)
            return eq(label, "Talk to") || eq(label, "Christmas Village info");
        if (id == BUDDY)
            return eq(label, "Talk to") || eq(label, "Transmog");
        if (id == DIANGO)
            return eq(label, "Talk to") || eq(label, "Trade") || eq(label, "Holiday items")
                    || eq(label, "Redeem code");
        if (id == COLE)
            return eq(label, "Talk to");
        return false;
    }

    public static void interactNpc(Player p, NPC npc, int option) {
        if (!handlesNpc(npc, option) || p == null || !Native950QuestReach.nearNpc(p, npc)) return;
        String label = npc.getNative950MenuOption(option);
        int id = npc.getId();
        if (id == HOLLY && eq(label, "Open Christmas Spirit Shop")) {
            Native950ChristmasActions.openHollyShop(p, npc);
            return;
        }
        if (id == NSSS && eq(label, "Donate gift")) {
            Native950ChristmasActions.donateMenu(p, npc);
            return;
        }
        if (id == NSSS && eq(label, "Claim gift")) {
            Native950ChristmasActions.claimGift(p, npc);
            return;
        }
        if (id == NOEL && eq(label, "Exchange paper")) {
            Native950ChristmasActions.exchangePaper(p, npc);
            return;
        }
        if (id == NOEL && eq(label, "Present info")) {
            Native950ChristmasActions.presentInfo(p, npc);
            return;
        }
        if (id == CLEMENTINE && eq(label, "Christmas Village info")) {
            p.getDialogueManager().startDialogue(new Native950QuestScript(
                    () -> clementineInfo(p, id), () -> Native950QuestReach.nearNpc(p, npc)));
            return;
        }
        if (id == BUDDY && eq(label, "Transmog")) {
            Native950ChristmasActions.transmog(p);
            return;
        }
        if (id == DIANGO && (eq(label, "Trade") || eq(label, "Holiday items"))) {
            Native950ChristmasActions.openDiango(p, npc);
            return;
        }
        if (id == DIANGO && eq(label, "Redeem code")) {
            p.sendMessage("Holiday redeem codes aren't accepted on this world.");
            return;
        }
        p.getDialogueManager().startDialogue(new Native950QuestScript(
                () -> talk(p, npc), () -> Native950QuestReach.nearNpc(p, npc)));
    }

    public static boolean acceptsObject(Player p, WorldObject o, int option) {
        if (!live() || p == null || o == null || option < 1) return false;
        int id = o.getId();
        if (isGePortal(o) && (opt(o, option, "Teleport") || opt(o, option, "Quick Teleport"))) return true;
        if (id == GATE_EXIT && (opt(o, option, "Exit") || opt(o, option, "Enter")
                || opt(o, option, "Open") || opt(o, option, "Pass-through"))) return true;
        if ((id == POSTBOX || id == POSTBOX_SIMPLE)
                && (opt(o, option, "Post letter") || opt(o, option, "Check progress"))) return true;
        if (id == BANK_CHEST && (opt(o, option, "Use") || opt(o, option, "Collect")
                || opt(o, option, "Load Last Preset"))) return true;
        if (id == GIANT_PRESENT && opt(o, option, "Open")) return true;
        if (id == IMPISH_PRESENT && opt(o, option, "Open")) return true;
        return false;
    }

    public static void useObject(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option)) return;
        int id = o.getId();
        if (isGePortal(o)) {
            enterVillage(p);
            return;
        }
        if (id == GATE_EXIT) {
            leaveVillage(p);
            return;
        }
        if (id == POSTBOX || id == POSTBOX_SIMPLE) {
            if (opt(o, option, "Check progress")) Native950ChristmasActions.checkPostProgress(p);
            else Native950ChristmasActions.postLetter(p);
            return;
        }
        if (id == BANK_CHEST) {
            p.getBank().openBank();
            return;
        }
        if (id == GIANT_PRESENT) {
            Native950ChristmasActions.openGiantPresent(p);
            return;
        }
        if (id == IMPISH_PRESENT) {
            Native950ChristmasActions.openImpishPresent(p);
        }
    }

    public static void enterVillage(Player p) {
        if (!live()) {
            p.sendMessage("The Christmas Village portal is inactive right now.");
            return;
        }
        p.setNextWorldTile(ARRIVAL);
        p.sendMessage("You step through into Christmas Village in the Land of Snow.");
    }

    public static void leaveVillage(Player p) {
        // Must not land on GE_PORTAL_TILE itself - that scenery square fails World.isFloorFree and blocks login.
        p.setNextWorldTile(GE_RETURN);
        p.sendMessage("You leave Christmas Village for the Grand Exchange.");
    }

    // ------------------------------------------------------------------ dialogue

    private static List<Step> talk(Player p, NPC npc) {
        int id = npc.getId();
        if (id == NOEL) return noelTalk(p, npc);
        if (id == CLEMENTINE) return clementineTalk(id);
        if (id == NSSS) return nsssTalk(p, npc);
        if (id == HOLLY) return hollyTalk(p, npc);
        if (id == BUDDY) return buddyTalk(p, id);
        if (id == COLE) return coleTalk(id);
        if (id == DIANGO) return diangoTalk(p, npc);
        return steps(say(id, "Happy Christmas!"));
    }

    private static List<Step> noelTalk(Player p, NPC npc) {
        int id = npc.getId();
        return steps(
                say(id, "Welcome to Christmas Village! Skilling earns wrapping paper - bring me "
                        + Native950ChristmasActions.PAPER_COST + " for a present."),
                menu("Noel", labels("Exchange paper", "Present info", "Never mind."),
                        steps(perform(() -> Native950ChristmasActions.exchangePaper(p, npc)), END),
                        steps(perform(() -> Native950ChristmasActions.presentInfo(p, npc)), END),
                        steps(END)));
    }

    private static List<Step> clementineTalk(int id) {
        return steps(
                say(id, "Isn't the village lovely? Hot chocolate, snow, and plenty to do."),
                say(id, "If you're new here, talk to me for Christmas Village info!"));
    }

    private static List<Step> clementineInfo(Player p, int id) {
        return steps(
                say(id, "Christmas Village is Santa's seasonal home away from Gielinor."),
                say(id, "Use the portal by the Grand Exchange to come and go. There's a bank chest nearby."),
                say(id, "Talk to Santa for It's Snow Bother, Holly for the Spirit Shop, and Noel about presents."),
                say(id, "You currently have " + Native950ChristmasActions.spirit(p) + " Christmas Spirit."),
                say(id, "Have a wonderful Christmas!"));
    }

    private static List<Step> nsssTalk(Player p, NPC npc) {
        int id = npc.getId();
        return steps(
                say(id, "Psst - donate a gift or claim one every three hours."),
                menu("Not-So-Secret-Santa", labels("Donate gift", "Claim gift", "Never mind."),
                        steps(perform(() -> Native950ChristmasActions.donateMenu(p, npc)), END),
                        steps(perform(() -> Native950ChristmasActions.claimGift(p, npc)), END),
                        steps(END)));
    }

    private static List<Step> hollyTalk(Player p, NPC npc) {
        int id = npc.getId();
        return steps(
                say(id, "Welcome to the Christmas Spirit Shop! You have "
                        + Native950ChristmasActions.spirit(p) + " Spirit."),
                menu("Holly", labels("Open shop", "Never mind."),
                        steps(perform(() -> Native950ChristmasActions.openHollyShop(p, npc)), END),
                        steps(END)));
    }

    private static List<Step> buddyTalk(Player p, int id) {
        return steps(
                say(id, "So, ye wanna look like me do ya?"),
                me("No? I never said that."),
                say(id, "I 'erd you did."),
                perform(() -> Native950ChristmasActions.transmog(p)),
                say(id, "Beauty!"),
                END);
    }

    private static List<Step> coleTalk(int id) {
        return steps(
                say(id, "Name's Cole. I keep the village fires going so nobody freezes their toes off."),
                say(id, "Pull up a seat by the chocolate pot if you need warming up."));
    }

    private static List<Step> diangoTalk(Player p, NPC npc) {
        int id = npc.getId();
        return steps(
                say(id, "Diango at your service! Holiday toys, old favourites, and festive bits."),
                menu("Diango", labels("Trade", "Never mind."),
                        steps(perform(() -> Native950ChristmasActions.openDiango(p, npc)), END),
                        steps(END)));
    }

    // ------------------------------------------------------------------ helpers

    private static boolean isVillageNpc(int id) {
        return id == NOEL || id == CLEMENTINE || id == NSSS || id == HOLLY || id == BUDDY
                || id == COLE || id == DIANGO;
    }

    private static boolean eq(String a, String b) {
        return a != null && b != null && a.equalsIgnoreCase(b);
    }

    private static boolean opt(WorldObject o, int option, String label) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(o.getId());
        if (d == null || d.options == null || option < 1 || option > d.options.length) return false;
        return eq(d.options[option - 1], label);
    }

    private static final class NpcPin {
        final int id;
        final WorldTile tile;
        NpcPin(int id, int x, int y, int z) {
            this.id = id;
            this.tile = t(x, y, z);
        }
    }

    private static final class ObjPin {
        final int id, type, rot;
        final WorldTile tile;
        ObjPin(int id, WorldTile tile, int type, int rot) {
            this.id = id;
            this.tile = tile;
            this.type = type;
            this.rot = rot;
        }
    }
}
