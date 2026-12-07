package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/**
 * SKILLS15 coordinator: every production run opens the retail Make-X progress window 1251 (product varp 1175, total/
 * remaining varcs 2228/2229, ticks-per-item varc 5831, XP tenths varp 1176), updates it per product, closes it when the run
 * ends, and its Cancel button stops the run. Also pins the authentic first-product timing: the first item lands after the
 * recipe's full tick count, not one tick after Make. Read-only cache, real transport, no saves.
 */
public final class Native950ProductionProgressAcceptance {
    private static int checks;
    private static void check(boolean ok, String message) { checks++; if (!ok) throw new AssertionError(message); }

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> { routed(); return null; }).get(300, TimeUnit.SECONDS);
        System.out.println("PASS native Make-X progress window: " + checks + " checks; 1251 opens with product/total/remaining/ticks, "
                + "first product after the recipe's ticks, per-product remaining + XP tenths, closes when done, Cancel stops the run.");
        System.exit(0);
    }

    private static Native950Production.Recipe shafts() {
        Native950Production.Recipe found = null;
        for (Native950Production.Recipe r : Native950Production.recipes()) {
            if (r.skill != Skills.FLETCHING || r.produced().length == 0 || r.produced()[0].getId() != 52 || !r.usesInput(1511)) continue;
            check(found == null, "ambiguous arrow shafts recipe");
            found = r;
        }
        check(found != null, "no Fletching recipe makes arrow shafts 52 from logs 1511");
        return found;
    }

    /** Last varc value written for {@code id} among the captured frames, or null. */
    private static Integer varc(Native950QuestTestFixture f, int id) {
        Integer value = null;
        for (Native950QuestTestFixture.Frame fr : f.frames) {
            byte[] b = fr.body;
            if (fr.kind == ServerPacket.CLIENT_SETVARC_SMALL && b.length == 3 && ((b[0] & 255) | ((b[1] & 255) << 8)) == id) value = 128 - (b[2] & 255);
            if (fr.kind == ServerPacket.CLIENT_SETVARC_LARGE && b.length == 6 && (((b[0] & 255) << 8) | ((b[1] - 128) & 255)) == id)
                value = ((b[2] & 255) << 16) | ((b[3] & 255) << 24) | (b[4] & 255) | ((b[5] & 255) << 8);
        }
        return value;
    }

    private static int count(Native950QuestTestFixture f, int item) { return f.player.getInventory().getNumberOf(item); }

    private static void routed() throws Exception {
        Native950QuestTestFixture f = new Native950QuestTestFixture("make-x-progress", new WorldTile(3217, 3258, 0));
        try {
            Native950Production.Recipe recipe = shafts();
            int ticks = recipe.delay + 1;
            check(ticks >= 2, "arrow shafts take at least two ticks on the wiki (recipe delay " + recipe.delay + ")");
            f.give(1511, 3); f.give(946, 1); f.drain(); f.frames.clear();
            double xp0 = f.player.getSkills().getXp(Skills.FLETCHING);

            // 1. Make: the progress window opens in the central host with the product, total, remaining and ticks per item.
            Native950ProductionAction run = new Native950ProductionAction(recipe, 3);
            check(f.player.getActionManager().setAction(run), "arrow shafts run refused");
            f.run(1); f.drain(); // the window opens on the run's first manager-driven tick (after the Make-X window closed its host)
            check(f.opened(Native950ProductionInterface.ROOT, Native950ProductionInterface.HOST, 1251), "1251 not mounted in root 1477 host 736");
            check(Native950ProductionProgress.shown(f.player) == run, "window not bound to the run");
            check(f.varps.containsKey(1175) && f.varps.get(1175) == 52, "varp 1175 must carry the product 52, saw " + f.varps.get(1175));
            check(Integer.valueOf(3).equals(varc(f, 2228)), "varc 2228 total must be 3, saw " + varc(f, 2228));
            check(Integer.valueOf(3).equals(varc(f, 2229)), "varc 2229 remaining must be 3, saw " + varc(f, 2229));
            check(Integer.valueOf(ticks).equals(varc(f, 5831)) && Integer.valueOf(0).equals(varc(f, 2227)), "ticks per item varc 5831 = " + ticks + ", offset 2227 = 0");
            check(f.varps.containsKey(1176) && f.varps.get(1176) == 0, "XP tenths start at 0");
            f.frames.clear();

            // 2. Authentic timing: nothing is made before the recipe's tick count has passed; the first product lands on that tick.
            if (ticks > 2) f.run(ticks - 2);
            f.drain();
            check(count(f, 52) == 0, "the first product must not land before tick " + ticks + " (made " + count(f, 52) + " after " + (ticks - 1) + ")");
            check(f.player.getActionManager().getAction() == run, "run still active before the first product");
            f.frames.clear();
            f.run(1); f.drain();
            check(count(f, 52) > 0, "the first product lands on tick " + ticks);
            check(Integer.valueOf(2).equals(varc(f, 2229)), "remaining drops to 2 after the first product, saw " + varc(f, 2229));
            double gained = f.player.getSkills().getXp(Skills.FLETCHING) - xp0;
            check(gained > 0 && f.varps.containsKey(1176) && f.varps.get(1176) == Native950ProductionProgress.tenths(gained), "XP tenths follow the real gain " + gained + " -> " + f.varps.get(1176));
            f.frames.clear();

            // 3. The run completes after two more products; the window closes and the remaining varc is reset.
            f.run(ticks * 2 + 1); f.drain();
            check(count(f, 1511) == 0, "all three logs consumed");
            check(f.player.getActionManager().getAction() == null, "run ended");
            check(Native950ProductionProgress.shown(f.player) == null, "window unbound after the run");
            check(f.count(ServerPacket.IF_CLOSESUB) >= 1, "IF_CLOSESUB sent when the run ended");
            check(Integer.valueOf(-1).equals(varc(f, 2229)), "remaining varc reset to -1 on close, saw " + varc(f, 2229));
            f.frames.clear();

            // 4. Cancel on the window stops a run and closes it; the materials of the unfinished items stay.
            f.give(1511, 3); f.drain(); f.frames.clear();
            Native950ProductionAction second = new Native950ProductionAction(recipe, 3);
            check(f.player.getActionManager().setAction(second), "second run refused");
            f.run(1); f.drain(); f.frames.clear();
            f.button(1251, Native950ProductionProgress.CANCEL, 1, -1, -1); f.drain();
            check(f.player.getActionManager().getAction() == null, "Cancel must stop the run");
            check(Native950ProductionProgress.shown(f.player) == null && f.count(ServerPacket.IF_CLOSESUB) >= 1, "Cancel closes the window");
            check(count(f, 1511) == 3, "cancelled run consumed nothing");
            f.frames.clear();

            // 5. The frame's Close button behaves the same; a stray click on another component is swallowed without effect.
            Native950ProductionAction third = new Native950ProductionAction(recipe, 2);
            check(f.player.getActionManager().setAction(third), "third run refused");
            f.run(1); f.drain(); f.frames.clear();
            f.button(1251, 10, 1, -1, -1); f.drain();
            check(f.player.getActionManager().getAction() == third, "a non-button component click does not stop the run");
            f.button(1251, Native950ProductionProgress.CLOSE, 1, -1, -1); f.drain();
            check(f.player.getActionManager().getAction() == null && Native950ProductionProgress.shown(f.player) == null, "Close stops the run");
        } finally { f.close(); }
    }
}
