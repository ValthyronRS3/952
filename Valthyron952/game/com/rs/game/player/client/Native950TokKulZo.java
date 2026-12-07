package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.utils.Utils;
import io.netty.channel.Channel;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * TokKul-Zo (RS3 wiki, TokKul-Zo, fetched 16 Oct 2026). Charged ring 23643. Backpack Teleport opens the
 * destination window; Check-charge reports the count. Worn options teleport straight to Main Plaza, the Fight
 * Pit, Fight Cave, Fight Kiln or Fight Cauldron, and Check-charges reports the same count.
 *
 * <p>Teleports do not spend a charge and need at least one. A charged ring whose charge field was never written
 * is the starting 4,000: {@code new Item(23643)} stores 0, and {@link Native950ItemState} only persists a count
 * alongside other attributes, so 0 on this id is the starting stock. The empty ring is the uncharged id 23644,
 * which has no teleport option. The 10% TzHaar damage bonus and the TzHaar-Mej-Jeh / Ak recharge are not menu
 * options and are not handled here.
 */
public final class Native950TokKulZo {
    public static final int CHARGED = 23643, START = 4000;
    private static final String QUEST = "The Brink of Extinction";
    private static final String[] ROWS = {"Main Plaza", "Fight Pit", "Fight Cave", "Fight Kiln", "Fight Cauldron"};
    /** MapID 12 pins. Each one is free floor in the 950 cache (probed 16 Oct 2026). */
    private static final int[][] TILES = {{4672, 5154}, {4601, 5062}, {4611, 5129}, {4744, 5171}, {4787, 5127}};
    private static final Object BUSY = new Object();
    private static Object verified;

    private Native950TokKulZo() { }

    /** Backpack Teleport and Check-charge. Wear and Destroy are handled elsewhere. */
    static boolean handles(int id, String option) {
        return id == CHARGED && ("Teleport".equals(option) || "Check-charge".equals(option));
    }

    static void item(Player p, int slot, boolean worn, int id, String option) {
        if (!handles(id, option) || p == null || worn || slot < 0 || slot >= 28) return;
        verify();
        Item item = p.getInventory().getItem(slot);
        if (item == null || item.getId() != id || item.getAmount() != 1) return;
        if ("Check-charge".equals(option)) { report(p, item); return; }
        String why = refusal(p);
        if (why != null) { p.sendMessage(why); return; }
        Claim c = new Claim(p, slot, false, id);
        if (!c.current()) return;
        p.stopAll();
        if (!c.current()) return;
        List<Native950OptionSelector.Row> rows = new ArrayList<Native950OptionSelector.Row>();
        for (int n = 0; n < ROWS.length; n++) {
            final int d = n;
            String blocked = rowRefusal(p, d);
            rows.add(blocked == null ? Native950OptionSelector.Row.of(ROWS[n], () -> teleport(c, d))
                    : Native950OptionSelector.Row.disabled(ROWS[n], blocked));
        }
        if (!Native950OptionSelector.open(p, Native950OptionSelector.WHERE, rows, c::current))
            p.sendMessage("You cannot do that right now.");
    }

    /**
     * Worn menu. Options 2-6 are the cache params 528, 529, 530, 531 and 1211. Check-charges is param 6712,
     * which {@code getEquipmentOptions} does not list: that array's last slot is a hardcoded Examine, so native
     * option 7 would otherwise be read as Examine. Real examine is option 10 and is left alone.
     */
    static boolean worn(Player p, int slot, int id, int option) {
        if (id != CHARGED || p == null) return false;
        verify();
        String label = wornLabel(option);
        if (label == null) return false;
        Item item = slot == Equipment.SLOT_RING ? p.getEquipment().getItem(slot) : null;
        if (item == null || item.getId() != id || item.getAmount() != 1) return true;
        if ("Check-charges".equals(label)) { report(p, item); return true; }
        int dest = destination(label);
        if (dest < 0) return false;
        String why = refusal(p);
        if (why != null) { p.sendMessage(why); return true; }
        String blocked = rowRefusal(p, dest);
        if (blocked != null) { p.sendMessage(blocked); return true; }
        teleport(new Claim(p, slot, true, id), dest);
        return true;
    }

    private static String wornLabel(int option) {
        if (option >= 2 && option <= 6) return ROWS[option - 2];
        return option == 7 ? "Check-charges" : null;
    }

    private static int destination(String label) {
        for (int n = 0; n < ROWS.length; n++) if (ROWS[n].equals(label)) return n;
        return -1;
    }

    /** 0 on the charged id is the starting stock. A written count is shown as stored. */
    static int charges(Item item) {
        int n = item == null ? 0 : item.getCharges();
        return n > 0 ? n : START;
    }

    private static void report(Player p, Item item) {
        int n = charges(item);
        p.sendMessage("Your TokKul-Zo has " + String.format(Locale.UK, "%,d", n) + (n == 1 ? " charge" : " charges") + " remaining.");
    }

    private static String refusal(Player p) {
        if (!ready(p)) return "You cannot use that right now.";
        if (Native950Thieving.underCombat(p)) return "You cannot teleport while you are in combat.";
        if (p.getTeleBlockDelay() > Utils.currentTimeMillis()) return "A teleblock prevents you from teleporting.";
        if (Native950AgilitySerenity.onPost(p)) return "You cannot teleport while on a serenity post.";
        return Native950BossHooks.teleportRefusal(p, null);
    }

    /** Fight Cauldron needs The Brink of Extinction once that quest exists. An unimplemented quest stays open. */
    private static String rowRefusal(Player p, int destination) {
        if (destination == 4 && !Native950SlayerRequirements.questDone(p, QUEST))
            return "You need to complete The Brink of Extinction before you can teleport to the Fight Cauldron.";
        if (!Native950Leagues.enabled() || !p.isNative950()) return null;
        int[] pin = TILES[destination];
        int region = Native950LeagueGates.regionAt(pin[0], pin[1], 0);
        if (region == 0 || Native950Leagues.regionOpen(p, region)) return null;
        return "You cannot enter " + Native950Leagues.regionName(region) + " yet. Unlock it on the Regions tab.";
    }

    private static boolean teleport(Claim c, int destination) {
        if (destination < 0 || destination >= TILES.length || !c.current() || refusal(c.p) != null
                || c.p.getTemporaryAttributtes().containsKey(BUSY)) return false;
        String blocked = rowRefusal(c.p, destination);
        if (blocked != null) { c.p.sendMessage(blocked); return false; }
        Player p = c.p;
        Object token = new Object();
        p.getTemporaryAttributtes().put(BUSY, token);
        try {
            int[] pin = TILES[destination];
            WorldTile to = Native950ArchaeologyTravel.landing(new WorldTile(pin[0], pin[1], 0));
            if (!World.isFloorFree(to.getPlane(), to.getX(), to.getY(), 1)) {
                p.sendMessage("The teleport cannot reach " + ROWS[destination] + " right now.");
                return false;
            }
            if (!p.getControlerManager().processItemTeleport(new WorldTile(to)) || !c.current() || refusal(p) != null) return false;
            p.stopAll();
            if (!c.current() || refusal(p) != null || !World.isFloorFree(to.getPlane(), to.getX(), to.getY(), 1)) return false;
            p.setNextWorldTile(new WorldTile(to));
            p.getControlerManager().magicTeleported(com.rs.game.player.content.Magic.ITEM_TELEPORT);
            return true;
        } finally {
            p.getTemporaryAttributtes().remove(BUSY, token);
        }
    }

    private static boolean ready(Player p) {
        return p != null && p.isNative950() && p.isActive() && !p.hasFinished() && !p.isDead() && !p.isLocked() && !p.closeInterfaceLocked && !p.isStunned()
                && !p.isNative950ForceMovementActive() && p.getNextForceMovement() == null && p.getNextWorldTile() == null && !p.hasTeleported()
                && p.getRealChannel() != null && p.getRealChannel().isActive() && !Boolean.TRUE.equals(p.getTemporaryAttributtes().get("teleporting"))
                && !Native950QuestScene.active(p);
    }

    private static synchronized void verify() {
        if (verified != null && verified == com.rs.cache.Cache.STORE) return;
        ItemDefinitions d = Native950CacheItems.definition(CHARGED);
        if (d == null || d.equipSlot != Equipment.SLOT_RING || d.inventoryOptions == null
                || !"Teleport".equals(d.inventoryOptions[2]) || !"Check-charge".equals(d.inventoryOptions[3])
                || !"Main Plaza".equals(d.getStringOpcode(528)) || !"Fight Pit".equals(d.getStringOpcode(529))
                || !"Fight Cave".equals(d.getStringOpcode(530)) || !"Fight Kiln".equals(d.getStringOpcode(531))
                || !"Fight Cauldron".equals(d.getStringOpcode(1211)) || !"Check-charges".equals(d.getStringOpcode(6712)))
            throw new IllegalStateException("TokKul-Zo options drifted");
        verified = com.rs.cache.Cache.STORE;
    }

    /** The exact ring the player clicked. A later row click does nothing if it has moved. */
    private static final class Claim {
        final Player p; final int slot, id; final boolean worn; final Item item; final Channel channel;
        final Object controller, instance; final WorldTile from; final Native950Containers containers;
        Claim(Player p, int slot, boolean worn, int id) {
            this.p = p; this.slot = slot; this.worn = worn; this.id = id;
            item = worn ? p.getEquipment().getItem(slot) : p.getInventory().getItem(slot);
            channel = p.getRealChannel(); controller = p.getControlerManager().getControler(); instance = Native950Instances.of(p);
            from = new WorldTile(p); containers = Native950Skilling.containers(p);
        }
        boolean current() {
            return ready(p) && from.matches(p) && channel == p.getRealChannel() && controller == p.getControlerManager().getControler()
                    && instance == Native950Instances.of(p) && containers != null && containers == Native950Skilling.containers(p) && containers.ownsInventory(p)
                    && item != null && item == (worn ? p.getEquipment().getItem(slot) : p.getInventory().getItem(slot)) && item.getId() == id
                    && item.getAmount() == 1 && Native950QuestExchange.ordinary(item);
        }
    }
}
