package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import java.nio.ByteBuffer;

/**
 * SKILLS15 runecrafting: the wicked hood's own interface, teleports and the Wicked debuff (RS3 wiki "Wicked hood",
 * "Transcript:Wicked hood", "Wicked hood teleport token", "Savvy runecrafting").
 *
 * <ul>
 *   <li>Backpack [Activate, Wear, Runecrafting guild teleport, -, Destroy]; worn [-, Activate, Remove, Runecrafting guild
 *       teleport, -, Teleport latest] (cache item 22332). "The hood also provides the ability to teleport to the Runecrafting
 *       Guild" - unlimited; lands at the guild portal on the top floor of the Wizards' Tower (wiki teleport map 3109,3156,3;
 *       the verified roof arrival 3102,3152,3 of the portal is used).</li>
 *   <li>Activate opens interface 1153 "Wicked Hood": rune buttons ([&lt;Rune&gt; Rune, -, Teleport]), the Teleport button and the
 *       charge count (1153:125). Which runes are unlocked is client state: varbits 15013-15026 (varp 2976 bits 16-29, Air,
 *       Mind, Water, Earth, Fire, Body, Cosmic, Chaos, Astral, Nature, Law, Death, Blood, Soul - the order scripts 5384/5385/
 *       5386 read them); the selected Teleport mode is varbit 15029 and script 5386(1) highlights the unlocked runes.
 *       CACHE-PROVEN (comp.py 1153, cs2scan 5384/5385/5386).</li>
 *   <li>Teleport charges: "consumes wicked hood teleport tokens, the hood will receive three teleport charges ... maximum of 250
 *       ... Each teleport with the hood uses up one charge." The free daily teleports were removed by the Dailyscape Overhaul
 *       (16 Mar 2026), as were the daily runes and essence - they are not built. "Players will be warned if attempting to
 *       teleport to an altar which they do not have the Runecrafting level to use." Destinations: the wiki teleport map.</li>
 *   <li>"Teleporting to runecrafting altars using the wicked hood prevents the extra experience from being earned for one
 *       minute, tracked by a Wicked debuff" (Savvy runecrafting): debuff struct 52318 "Wicked - Blocks any XP boosts from the
 *       savvy runecrafting levelling benefit." (side debuff, timed), 100 ticks. Hood altar teleports also clear the Abyss
 *       entry ("Stopped the Abyss buff ... if the player teleports to the chaos altar using the wicked hood").</li>
 *   <li>Feeding item boxes: "...DELICIOUS..." / "The [rune type] [talisman/tiara] disappears into the hood." and
 *       "...REDUNDANT..." / "... falls back out of the hood." (Transcript:Wicked hood).</li>
 * </ul>
 * Charges + latest teleport: feature tag {@value #TAG}. APPROX: "Consume X" is not offered (no count prompt is routed for this
 * item); "Consume 1" and "Consume all" are.
 */
final class Native950RunecraftingSkills15Hood {
    private Native950RunecraftingSkills15Hood() { }

    static final int HOOD = 22332, TOKEN = 34199, FACE = 1153, TAG = 381, VERSION = 1, MAX_CHARGES = 250, PER_TOKEN = 3;
    static final int WICKED_DEBUFF = 52318, WICKED_TICKS = 100, MODE_VARBIT = 15029, CHARGES_TEXT = 125;
    static final int[] TELEPORT_BUTTONS = {60, 118, 119};
    /** Interface order: {rune button component, unlock varbit, wiki teleport x, y, plane, gateway ordinal (-1 astral), level}. */
    static final int[][] RUNES = {
        {24, 15013, 3128, 3407, 0, 0, 1}, {25, 15014, 2980, 3511, 0, 1, 1}, {27, 15015, 3183, 3156, 0, 2, 5},
        {29, 15016, 3302, 3477, 0, 3, 9}, {31, 15017, 3310, 3252, 0, 4, 14}, {33, 15018, 3050, 3442, 0, 5, 20},
        {79, 15019, 2405, 4381, 0, 6, 27}, {81, 15020, 2269, 4844, 0, 7, 35}, {82, 15021, 2156, 3866, 0, -1, 40},
        {84, 15022, 2865, 3022, 0, 8, 44}, {86, 15023, 2858, 3378, 0, 9, 54}, {88, 15024, 1863, 4637, 0, 10, 65},
        {90, 15025, 3560, 9779, 0, 11, 77}, {92, 15026, 2016, 6878, 0, 12, 90}};
    static final String[] NAMES = {"Air", "Mind", "Water", "Earth", "Fire", "Body", "Cosmic", "Chaos", "Astral", "Nature", "Law", "Death", "Blood", "Soul"};

    // ------------------------------------------------------------------ item boxes

    static void boxes(Player p, String first, String second) {
        if (p == null) return;
        p.getDialogueManager().startDialogue(new Dialogue() {
            int stage;
            public void start() { Native950QuestPresentation.itemDialogue(player, HOOD, first); }
            public void run(int face, int component) {
                if (face != 1189 || component != 20) return;
                if (stage++ == 0) Native950QuestPresentation.itemDialogue(player, HOOD, second); else end();
            }
            public void finish() { }
        });
    }

    // ------------------------------------------------------------------ Wicked debuff

    private static final Object WICKED = new Object();
    static boolean wicked(Player p) {
        Object until = p == null ? null : p.getTemporaryAttributtes().get(WICKED);
        return until instanceof Long && com.rs.utils.Utils.currentTimeMillis() < (Long) until;
    }
    static void applyWicked(Player p) {
        p.getTemporaryAttributtes().put(WICKED, com.rs.utils.Utils.currentTimeMillis() + WICKED_TICKS * 600L);
        Native950BuffBar.show(p, WICKED_DEBUFF, WICKED_TICKS);
    }

    // ------------------------------------------------------------------ state

    static int[] read(Player p) {
        byte[] raw = p == null ? null : Native950FeatureState.stored(p).get(TAG);
        if (raw == null || raw.length != 4 || raw[0] != VERSION) return new int[]{0, -1};
        int charges = ((raw[1] & 255) << 8) | (raw[2] & 255), latest = raw[3];
        if (charges > MAX_CHARGES || latest < -1 || latest >= RUNES.length) return new int[]{0, -1};
        return new int[]{charges, latest};
    }
    static void write(Player p, int charges, int latest) {
        Native950FeatureState.put(p, TAG, ByteBuffer.allocate(4).put((byte) VERSION).putShort((short) charges).put((byte) latest).array());
    }

    static boolean unlocked(Player p, int index) {
        int gateway = RUNES[index][5];
        if (gateway >= 0) return Native950RunecraftingHood.unlocked(p, Native950RunecraftingTravel.Gateway.values()[gateway]);
        // Astral: "requires Lunar Diplomacy and an omni-talisman to be activated" - every gateway bit (an omni-talisman) here.
        return (Native950RunecraftingHood.unlocks(p) & Native950RunecraftingHood.ALL_UNLOCKS) == Native950RunecraftingHood.ALL_UNLOCKS;
    }

    static boolean ownsHood(Player p) { return Native950RunecraftingSkills15.owns(p, new int[]{HOOD}); }

    // ------------------------------------------------------------------ items

    static boolean handlesItem(int itemId, String option) {
        if (itemId == HOOD) return "Activate".equalsIgnoreCase(option) || "Runecrafting guild teleport".equalsIgnoreCase(option) || "Teleport latest".equalsIgnoreCase(option);
        return itemId == TOKEN && ("Consume 1".equalsIgnoreCase(option) || "Consume all".equalsIgnoreCase(option));
    }

    static boolean item(Player p, int slot, int itemId, String option) {
        if (itemId == TOKEN) return consume(p, slot, "Consume all".equalsIgnoreCase(option));
        if ("Activate".equalsIgnoreCase(option)) return open(p);
        if ("Runecrafting guild teleport".equalsIgnoreCase(option))
            return Native950RunecraftingSkills15Travel.teleport(p, new WorldTile(3102, 3152, 3));
        if ("Teleport latest".equalsIgnoreCase(option)) {
            int latest = read(p)[1];
            if (latest < 0) {
                String text = "You have no previous rune altar teleports recorded.";
                p.sendMessage("<col=eb2f2f>" + text + "</col>"); Native950GatheringPopups.centre(p, text, true); return true;
            }
            return teleport(p, latest);
        }
        return false;
    }

    static boolean consume(Player p, int slot, boolean all) {
        Item tokens = p.getInventory().getItem(slot);
        if (tokens == null || tokens.getId() != TOKEN) return false;
        if (!ownsHood(p)) { p.sendMessage("<col=eb2f2f>You do not own a wicked hood. Visit Tam McGrubor in northern Burthorpe to get one.</col>"); return true; }
        int[] s = read(p);
        int room = (MAX_CHARGES - s[0]) / PER_TOKEN;
        int use = Math.min(all ? tokens.getAmount() : 1, room);
        // APPROX (wiki: "the hood cannot consume more tokens until stored charges are used"; no transcript line).
        if (use <= 0) { p.sendMessage("Your wicked hood cannot hold any more teleports."); return true; }
        if (!Native950Skilling.exchangeSlot(p, slot, TOKEN, use, new Item[0])) return true;
        write(p, s[0] + use * PER_TOKEN, s[1]);
        p.sendMessage("Your wicked hood now has " + (s[0] + use * PER_TOKEN) + " teleport charges.");
        return true;
    }

    // ------------------------------------------------------------------ interface 1153

    private static final Object OPEN = new Object(), MODE = new Object();

    static boolean open(Player p) {
        if (p == null || !Native950InventionScreens.live(p) || !Native950InventionScreens.centralFree(p)) return false;
        Native950InventionScreens.openCentral(p, FACE, 512, 334);
        p.getTemporaryAttributtes().put(OPEN, Native950InventionScreens.central(p));
        render(p, 0);
        return true;
    }

    static boolean isOpen(Player p) {
        Object c = p == null ? null : p.getTemporaryAttributtes().get(OPEN);
        return c != null && c == Native950InventionScreens.central(p) && Native950InventionScreens.isOpen(p, FACE);
    }

    static void render(Player p, int mode) {
        for (int i = 0; i < RUNES.length; i++) Native950RunecraftingSkills15.varbit(p, RUNES[i][1], unlocked(p, i) ? 1 : 0);
        Native950RunecraftingSkills15.varbit(p, MODE_VARBIT, mode); p.getTemporaryAttributtes().put(MODE, mode);
        Native950InventionScreens.send(p, Native950Packets.interfaceText(FACE, CHARGES_TEXT, String.valueOf(read(p)[0])));
        for (int[] row : RUNES) Native950InventionScreens.send(p, Native950Packets.interfaceEvents(FACE, row[0], -1, -1, 10));
        for (int button : TELEPORT_BUTTONS) Native950InventionScreens.send(p, Native950Packets.interfaceEvents(FACE, button, -1, -1, 2));
        Native950InventionScreens.send(p, Native950Packets.runClientScript(5386, mode));
    }

    public static boolean handle(Player p, Native950Actions.InterfaceAction a) {
        if (p == null || a == null || a.interfaceId() != FACE || p.getTemporaryAttributtes().get(OPEN) == null) return false;
        if (!isOpen(p)) { close(p); return false; }
        for (int button : TELEPORT_BUTTONS) if (a.componentId() == button) { render(p, 1); return true; }
        for (int i = 0; i < RUNES.length; i++) {
            if (a.componentId() != RUNES[i][0]) continue;
            boolean mode = Integer.valueOf(1).equals(p.getTemporaryAttributtes().get(MODE));
            if (a.option() == 3 || a.option() == 1 && mode) { close(p); teleport(p, i); }
            return true;
        }
        return true;
    }

    static void close(Player p) {
        if (p == null) return;
        Object c = p.getTemporaryAttributtes().remove(OPEN);
        if (c != null && c == Native950InventionScreens.central(p)) Native950InventionScreens.closeCentral(p, FACE);
    }

    static void tick(Player p) {
        Object c = p == null ? null : p.getTemporaryAttributtes().get(OPEN);
        if (c != null && c != Native950InventionScreens.central(p)) p.getTemporaryAttributtes().remove(OPEN);
    }

    // ------------------------------------------------------------------ teleports

    static WorldTile destination(int index) {
        int[] row = RUNES[index];
        WorldTile wiki = new WorldTile(row[2], row[3], row[4]);
        World.getRegion(wiki.getRegionId(), true);
        if (World.isFloorFree(wiki.getPlane(), wiki.getX(), wiki.getY(), 1)) return wiki;
        return row[5] >= 0 ? Native950RunecraftingTravel.Gateway.values()[row[5]].outside() : new WorldTile(2156, 3863, 0);
    }

    static boolean teleport(Player p, int index) {
        if (index < 0 || index >= RUNES.length) return false;
        if (!unlocked(p, index)) { p.sendMessage("Your wicked hood is not attuned to the " + NAMES[index].toLowerCase() + " altar."); return true; }
        int[] s = read(p);
        // APPROX (Wicked hood "The interface ... shows players the remaining teleport charges"; no transcript line for zero).
        if (s[0] <= 0) { p.sendMessage("Your wicked hood has no teleport charges left."); return true; }
        if (p.getSkills().getLevel(Skills.RUNECRAFTING) < RUNES[index][6])
            p.sendMessage("You need a Runecrafting level of " + RUNES[index][6] + " to craft runes at the " + NAMES[index].toLowerCase() + " altar.");
        final int at = index;
        return Native950RunecraftingSkills15Travel.teleport(p, destination(index), () -> {
            int[] now = read(p); if (now[0] <= 0) return false;
            write(p, now[0] - 1, at);
            Native950RunecraftingProgress.enteredViaAbyss(p, false);
            applyWicked(p);
            return true;
        });
    }
}
