package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Getting to and around the player-owned port (RS3 wiki "Player-owned port" section Getting there, "Port portal",
 * "Port portal (Prifddinas)", "Captain's Log", NPC pages; map pins from the wiki Bucket API, fetched 27 Sep 2026).
 *
 * <ul>
 *   <li>Port portals (option Enter): object 3219 in Port Sarim (3032,3241) and the Menaphos Port district
 *       (3191,2619), object 93249 in the Tower of Voices, Prifddinas (2221,3370, plane 1). Entering has no
 *       requirement (wiki); the exit portal (object 81847, "Exit") returns the player to the portal they used.</li>
 *   <li>The port is map region 63,113 of the 950 cache (the static port square that carries the exit portal);
 *       the wiki's pins use its copy at region 69,117, 384 tiles east and 256 north, so pins are translated by
 *       (-384,-256). Arrival: the Captain's Log teleport pin 4447,7524 -> 4063,7268.</li>
 *   <li>Port staff placed from their pins: the Partner 16554, the Navigator 16557, the Barmaid 16550, the Black
 *       Marketeer 16552, the Trader 18891, Seasinger Umi 16518 (the Navigator one tile north of his pin, which
 *       is blocked on this map square). Their cache options are answered: Navigator
 *       Manage (Port Management) / Reclaim log, Barmaid Gossip (Thursday tip) / Buy-beer, Black Marketeer View
 *       goods / Buy all, Trader Trade.</li>
 *   <li>Captain's Log (item 26358): Read (the log screen), Teleport (to the port), Map (the regions charted).</li>
 *   <li>Workshop stations: the anvil at its pin (4465,7534 -> 4081,7278); APPROXIMATION: the workbench, scrimshaw
 *       crafter and cooking station have no published pins and stand beside it. They work with a refitted
 *       workshop or better (checked on use).</li>
 * </ul>
 * NOT BUILT: the tutorial cutscenes (a new port starts in the tutorial's end state), per-player building models
 * (the port is a shared map square here, not a per-player instance), the random-event distractions, Meg, the
 * visiting adventurers as NPCs (they are listed on the HUD), the ports table in Fort Forinthry.
 */
public final class Native950PortArea {
    private Native950PortArea() { }

    public static final int REGION = (63 << 8) | 113;
    public static final WorldTile ARRIVAL = new WorldTile(4063, 7268, 0);
    public static final int PORTAL = 3219, PRIF_PORTAL = 93249, EXIT_PORTAL = 81847;
    static final WorldTile[] PORTALS = {new WorldTile(3032, 3241, 0), new WorldTile(3191, 2619, 0), new WorldTile(2221, 3370, 1)};
    static final WorldTile[] EXITS = {new WorldTile(3033, 3241, 0), new WorldTile(3192, 2619, 0), new WorldTile(2221, 3369, 1)};
    static final String[] PLACES = {"Port Sarim", "Menaphos", "Prifddinas"};
    /** Captain's Log teleport from inside the port (wiki "Captain's Log" teleport map: Port Sarim 3034,3246, Menaphos
     *  3190,2621; Prifddinas unpublished - the portal's exit tile). */
    static final WorldTile[] LOG_EXITS = {new WorldTile(3034, 3246, 0), new WorldTile(3190, 2621, 0), new WorldTile(2221, 3369, 1)};
    public static final int PARTNER = 16554, NAVIGATOR = 16557, BARMAID = 16550, MARKETEER = 16552, TRADER = 18891, UMI = 16518;
    static final int[][] STAFF = {{PARTNER, 4068, 7273}, {NAVIGATOR, 4076, 7293}, {BARMAID, 4052, 7286}, {MARKETEER, 4038, 7286}, {TRADER, 4084, 7262}, {UMI, 4072, 7269}};
    /** Workshop stations: anvil at its pin, the others beside it (see class doc). */
    /** The workshop Bank Box (object 81756, [-, Use, Collect, Load Last Preset from]); APPROXIMATION: beside the stations. */
    static final int BANK_BOX = 81756;
    static final int[][] STATIONS = {{81724, 4081, 7278, 0}, {81751, 4081, 7280, 0}, {81728, 4083, 7282, 0}, {81736, 4083, 7280, 0}, {BANK_BOX, 4079, 7280, 0}};
    static final int BEER = 1917, COINS = 995;

    public static boolean inPort(Player p) { return p != null && p.getRegionId() == REGION; }

    /** Places the port staff and workshop stations once when the port square loads. */
    static boolean populated;
    public static synchronized void populateRegion(int region) {
        if (region != REGION || populated) return;
        populated = true;
        for (int[] s : STAFF) {
            WorldTile t = new WorldTile(s[1], s[2], 0);
            boolean present = false;
            for (NPC n : World.getNPCs()) if (n != null && n.getId() == s[0] && n.matches(t)) present = true;
            if (present) continue;
            spawnStaff(s[0], t);
        }
        for (int[] o : STATIONS) World.spawnObject(new WorldObject(o[0], 10, o[3], o[1], o[2], 0));
        Native950PortVisitors.populate(region); // pass 2: bar adventurers (per-viewer) and the map table
        Native950PortMeg.populate(region); // pass 2: Meg (per-viewer: away while adventuring)
        Native950PortScenes.populateStorehouse(); // pass 2: Helping Hand's thirteen containers upstairs in the lodgings
    }

    /** Pass 2: port NPCs are placed as authored 950-cache NPCs. Pass 1 used the plain native factory, whose ids the NPC
     *  viewport only publishes when the 910 -> 947 validity table calls them "same" - John Strum and most of the port's
     *  people are new to 947, so a real client never received them. The cache definition also gives the 950 menu
     *  ("Restart tutorial", "Reclaim log", "Gossip"). */
    static NPC spawnStaff(int id, WorldTile t) {
        NPC npc = NPC.createNative950Diagnostic(id, t);
        Native950World.getInstance().addAuthoredNpc(npc, null, 0);
        return npc;
    }

    /** Examine texts of the port's people (RS3 wiki infoboxes, the player-owned port versions, fetched 28 Sep 2026).
     *  The Convict's and Meg's port versions have no examine on the wiki and are left to the default. */
    static final java.util.Map<Integer, String> EXAMINE = new java.util.HashMap<>();
    static {
        String[][] rows = {
            {"16554", "Mr John Strum, veteran portmaster."}, {"16557", "Duncan knows everything there is to know about maps."},
            {"16550", "Surula the sea orphan. She works behind the bar."}, {"16552", "Felix can get you anything. For a price, of course."},
            {"18891", "He's always looking for new acquisitions."}, {"16518", "A novice seasinger siren from the Eastern Lands."},
            {"16514", "For hate's sake he spits out his breath at whales."}, {"16502", "All ready for a jolly spiffing adventure with lashings of pathogens!"},
            {"16499", "She's just thrilled to meet you, darling."}, {"16498", "A precise and deadly assassin."},
            {"16501", "The Cudgel himself, in the flesh."}, {"18885", "The best hunter in the world!"},
            {"18886", "Likes to make pies with swarms of things."}, {"18884", "Studies and designs amazing structures."},
            {"20589", "A self-described Ramokee worldbearer."}, {"20590", "The fading memory of a long-dead race."},
            {"20591", "A mischievous, mystical and misunderstood man."}, {"16548", "A deadly member of the Death Lotus society."},
            {"18881", "An irritated worker from the warehouse."}, {"16523", "A thirsty customer awaiting a drink."}};
        for (String[] r : rows) EXAMINE.put(Integer.parseInt(r[0]), r[1]);
        for (int id = 16524; id <= 16546; id++) EXAMINE.put(id, "A satisfied customer.");
    }
    static final int[] STAFF_IDS = {PARTNER, NAVIGATOR, BARMAID, MARKETEER, TRADER, UMI};
    static String examine(NPC n) { return n == null || n.getRegionId() != REGION ? null : EXAMINE.get(n.getId()); }

    // ------------------------------------------------------------------ objects

    public static boolean acceptsObject(Player p, WorldObject o, int option) {
        if (o == null || option != 1) return false;
        int id = o.getId();
        if (id == PORTAL || id == PRIF_PORTAL) return entryIndex(o) >= 0;
        if (id == EXIT_PORTAL) return inPort(p);
        return Native950PortWorkshop.stationOf(id) != 0 && inPort(p);
    }
    static int entryIndex(WorldObject o) {
        for (int i = 0; i < PORTALS.length; i++) if (o.matches(PORTALS[i])) return i;
        return -1;
    }
    public static void useObject(Player p, WorldObject o, int option) {
        int id = o.getId();
        if (id == PORTAL || id == PRIF_PORTAL) { enter(p, entryIndex(o)); return; }
        if (id == EXIT_PORTAL) { leave(p); return; }
        int station = Native950PortWorkshop.stationOf(id);
        if (station != 0) workshop(p, station);
    }

    /** Enters the port through portal {@code entry} (0 Port Sarim, 1 Menaphos, 2 Prifddinas). */
    public static boolean enter(Player p, int entry) {
        if (!teleport(p, ARRIVAL)) return false;
        boolean first = !Native950Port.started(p);
        Native950PortState s = Native950Port.port(p);
        s.entry = Math.max(0, entry);
        Native950Port.save(p);
        Native950PortNotices.entered(p); // pass 2: the five port tracks unlock on entering (wiki "Music unlocked")
        // Pass 2: the tutorial greets new ports and ends with the Captain's Log (wiki "Captain's Log").
        if (Native950PortTutorial.done(s)) {
            p.sendMessage("Welcome back to your port.");
            if (!Native950Port.meetsRequirement(p)) p.sendMessage("To send ships on voyages you need level 90 in one of: Agility, Construction, Cooking, Divination, Dungeoneering, Fishing, Herblore, Hunter, Prayer, Runecrafting, Slayer or Thieving.");
        } else Native950PortTutorial.entered(p, s);
        return true;
    }
    public static boolean leave(Player p) {
        Native950PortState s = Native950Port.port(p);
        int entry = s.entry >= 0 && s.entry < EXITS.length ? s.entry : 0;
        Native950PortUi.close(p); Native950PortUi.closeHud(p);
        return teleport(p, EXITS[entry]);
    }
    static boolean teleport(Player p, WorldTile to) {
        WorldTile dest = new WorldTile(to);
        World.getRegion(dest.getRegionId(), true);
        if (!p.getControlerManager().processObjectTeleport(dest)) return false;
        p.stopAll();
        if (p.getNative950Combat() != null) p.getNative950Combat().stop(p);
        p.useStairs(-1, dest, 1, 2);
        return true;
    }

    // ------------------------------------------------------------------ workshop

    /** A workshop station: the retail Make-X on the station's menu (BIG8 pass 2; pass 1 used a chatbox list). */
    static void workshop(Player p, int station) {
        Native950PortState s = Native950Port.port(p);
        if (s.buildings[Native950PortState.B_WORKSHOP] < 1) { p.sendMessage("You need to build a refitted workshop before you can use this."); return; }
        if (!Native950PortMakeX.open(p, station, -1)) p.sendMessage("This station has nothing to make.");
    }
    /** The workshop's Bank Box works once the workshop is refitted (wiki "Refitted workshop: Bank chest access"). */
    public static boolean bankBoxUsable(Player p, int objectId) {
        return Native950PortWorkshop.isBankBox(objectId) && inPort(p) && Native950Port.port(p).buildings[Native950PortState.B_WORKSHOP] >= 1;
    }

    // ------------------------------------------------------------------ NPCs

    public static boolean handlesNpc(NPC npc, int option) {
        if (npc == null || !npc.isNative950()) return false;
        int id = npc.getId();
        if (id != PARTNER && id != NAVIGATOR && id != BARMAID && id != MARKETEER && id != TRADER && id != UMI) return false;
        String op = npc.getNative950MenuOption(option);
        return op != null && !op.isEmpty() && !op.equalsIgnoreCase("Examine");
    }
    public static void interactNpc(Player p, NPC npc, int option) {
        if (!handlesNpc(npc, option) || !inPort(p)) return;
        String op = npc.getNative950MenuOption(option);
        if (op == null) op = "Talk to";
        int id = npc.getId();
        if (Native950PortTutorial.talk(p, npc, option)) return; // pass 2: the port tutorial
        if (op.equalsIgnoreCase("Talk to") && Native950PortEvents.start(p, id)) return; // a random event waiting with this NPC
        Native950PortDialogue d = new Native950PortDialogue(p);
        switch (id) {
            case NAVIGATOR:
                if (op.equalsIgnoreCase("Manage")) { Native950PortUi.open(p, Native950PortUi.MANAGEMENT); return; }
                if (op.equalsIgnoreCase("Reclaim log")) { reclaimLog(p, id); return; }
                d.say(id, "Aye, Captain. Distance travelled so far: " + String.format("%,d", Native950Port.port(p).distance) + ".",
                        "Your ships have charted as far as " + Native950PortData.REGION_NAMES[Native950Port.unlockedRegion(Native950Port.port(p))] + ".")
                 .menu("Duncan the Navigator", Arrays.asList("Port management.", "I need a new Captain's Log.", "Goodbye."),
                        Arrays.<Runnable>asList(() -> Native950PortUi.open(p, Native950PortUi.MANAGEMENT), () -> reclaimLog(p, id), () -> { }));
                break;
            case BARMAID:
                if (op.equalsIgnoreCase("Gossip")) { d.say(id, Native950PortTraders.gossip(p)); break; }
                if (op.equalsIgnoreCase("Buy-beer")) { buyBeer(p, id, d); break; }
                d.say(id, "Welcome to the bar. On Thursdays I hear the best gossip from the sailors - ask me for it.")
                 .menu("Surula", Arrays.asList("Any gossip?", "A beer, please.", "Goodbye."),
                        Arrays.<Runnable>asList(() -> p.sendMessage(Native950PortTraders.gossip(p)), () -> buyBeer(p, id, null), () -> { }));
                break;
            case MARKETEER:
                // Pass 2: the retail Black Market screen (941) for "View goods"; "Buy all" stays a one-click purchase.
                if (op.equalsIgnoreCase("Buy all")) { p.sendMessage(Native950PortTraders.blackBuy(p, Integer.MAX_VALUE)); Native950PortUi.refresh(p); return; }
                if (op.equalsIgnoreCase("View goods")) { Native950PortUi.open(p, Native950PortShops.BLACK_MARKET); return; }
                d.say(id, Native950PortTraders.blackOffer(p), "I can also repair a ship in dry dock instantly - for 20,000 coins an hour.")
                 .menu("The Black Marketeer", Arrays.asList("Let's see your goods.", "Repair my ships.", "Goodbye."),
                        Arrays.<Runnable>asList(() -> Native950PortUi.open(p, Native950PortShops.BLACK_MARKET), () -> repairAll(p), () -> { }));
                break;
            case TRADER:
                // Pass 2: the retail Trader screen (1028).
                if (op.equalsIgnoreCase("Trade")) { Native950PortUi.open(p, Native950PortShops.TRADER); return; }
                d.say(id, Native950PortTraders.traderOffer(p))
                 .menu("The Trader", Arrays.asList("Let's trade.", "Goodbye."),
                        Arrays.<Runnable>asList(() -> Native950PortUi.open(p, Native950PortShops.TRADER), () -> { }));
                break;
            case PARTNER: // "Restart tutorial" is answered by Native950PortTutorial.talk above (pass 2)
                d.say(id, "Welcome, partner! Send ships out from the Voyages list, crew them in the Shipyard and hire sailors in the Crew Roster.",
                        "Every voyage takes your ships further into the Wushanko Isles, whether it succeeds or not.")
                 .menu("John Strum", Arrays.asList("Show me the voyages.", "Take me to the shipyard.", "Show me the crew roster.", "I'd like to upgrade the port.", "Goodbye."),
                        Arrays.<Runnable>asList(() -> Native950PortUi.open(p, Native950PortUi.VOYAGES), () -> Native950PortUi.open(p, Native950PortUi.SHIPYARD),
                                () -> Native950PortUi.open(p, Native950PortUi.CREW), () -> Native950PortUi.open(p, Native950PortUi.BUILDINGS), () -> { }));
                break;
            default:
                d.say(id, "I'm training to become a seasinger. The sea is calm today.");
        }
        p.getDialogueManager().startDialogue(d);
    }
    static void blackBuy(Player p, int n) { p.sendMessage(Native950PortTraders.blackBuy(p, n)); Native950PortUi.refresh(p); }
    static void traderBuy(Player p, int n) { p.sendMessage(Native950PortTraders.traderBuy(p, n)); Native950PortUi.refresh(p); }
    static void repairAll(Player p) {
        boolean any = false;
        for (int i = 0; i < Native950PortState.SHIPS; i++) if (Native950Port.port(p).ships[i].drydock != 0) { any = true; p.sendMessage(Native950PortTraders.finishRepairs(p, i)); }
        if (!any) p.sendMessage("None of your ships are in dry dock.");
        Native950PortUi.refresh(p);
    }
    static void buyBeer(Player p, int npcId, Native950PortDialogue d) {
        if (p.getInventory().getAmountOf(COINS) < 2) { p.sendMessage("A beer costs 2 coins."); return; }
        if (!p.getInventory().hasFreeSlots()) { p.sendMessage("You don't have room for a beer."); return; }
        p.getInventory().deleteItem(COINS, 2); p.getInventory().addItem(new Item(BEER, 1));
        p.sendMessage("You buy a pint of beer.");
    }
    static void reclaimLog(Player p, int npcId) {
        if (p.getInventory().containsItem(Native950PortLog.LOG_ITEM, 1) || p.getBank().getItem(Native950PortLog.LOG_ITEM) != null) { p.sendMessage("You already have a Captain's Log."); return; }
        if (!p.getInventory().hasFreeSlots()) { p.sendMessage("You need a free backpack slot."); return; }
        p.getInventory().addItem(new Item(Native950PortLog.LOG_ITEM, 1));
        p.sendMessage("Duncan hands you a Captain's Log.");
    }

    // ------------------------------------------------------------------ Captain's Log item

    public static boolean handlesItem(int itemId, String option) {
        if (option != null && option.equalsIgnoreCase("Upgrade") && Native950PortWorkshop.kitIndex(itemId) >= 0) return true;
        if (option != null && option.equalsIgnoreCase("Open") && itemId == Native950PortVisitors.GIFT_OF_GU) return true;
        if (option != null && option.equalsIgnoreCase("Open") && Native950PortMeg.chestTier(itemId) > 0) return true;
        if (option != null && option.equalsIgnoreCase("Rub") && Native950PortMeg.isLamp(itemId)) return true;
        if (option != null && option.equalsIgnoreCase("Convert") && itemId == Native950PortEvents.ENHANCER) return true;
        return itemId == Native950PortLog.LOG_ITEM && option != null && (option.equalsIgnoreCase("Read") || option.equalsIgnoreCase("Teleport") || option.equalsIgnoreCase("Map"));
    }
    /** Elite weapon upgrades start from the kit's "Upgrade" option (wiki "Tetsu sword upgrade kit"): Make-X category 13988. */
    static final int[] KIT_PRODUCTS = {43075, 43081, 43068};
    public static void item(Player p, int slot, int itemId, String option) {
        if (itemId == Native950PortVisitors.GIFT_OF_GU && option.equalsIgnoreCase("Open")) { p.sendMessage(Native950PortVisitors.openGift(p, slot)); return; }
        if (Native950PortMeg.chestTier(itemId) > 0 && option.equalsIgnoreCase("Open")) { p.sendMessage(Native950PortMeg.openChest(p, slot)); return; }
        if (Native950PortMeg.isLamp(itemId) && option.equalsIgnoreCase("Rub")) { p.sendMessage(Native950PortMeg.rub(p, slot)); return; }
        if (itemId == Native950PortEvents.ENHANCER && option.equalsIgnoreCase("Convert")) { p.sendMessage(Native950PortEvents.convertEnhancer(p, slot)); return; }
        int kit = Native950PortWorkshop.kitIndex(itemId);
        if (kit >= 0 && option.equalsIgnoreCase("Upgrade")) { if (!Native950PortMakeX.open(p, Native950PortWorkshop.KIT, KIT_PRODUCTS[kit])) p.sendMessage("Nothing interesting happens."); return; }
        if (option.equalsIgnoreCase("Read")) { Native950PortLog.openLog(p); return; }
        if (option.equalsIgnoreCase("Map")) {
            // Pass 2: the Archipelago Map screen (wiki "Captain's Log#Map"), drawn by the client from the distance travelled.
            if (!Native950Port.started(p)) { p.sendMessage("You have not started a port yet. Visit the port portal in Port Sarim."); return; }
            Native950PortUi.open(p, Native950PortUi.MAP);
            return;
        }
        logTeleport(p);
    }
    /** The Captain's Log teleport (also the Ports Table's Teleport): into the port, or from inside it back to the portal. */
    static void logTeleport(Player p) {
        if (p.getTeleBlockDelay() > com.rs.utils.Utils.currentTimeMillis()) { p.sendMessage("You cannot teleport while teleport blocked."); return; }
        // Wiki: "When using the teleport from inside the port, players will appear in front of the port portal they last
        // used, defaulting to the one in Port Sarim."
        if (inPort(p)) {
            Native950PortState s = Native950Port.port(p);
            int entry = s.entry >= 0 && s.entry < LOG_EXITS.length ? s.entry : 0;
            Native950PortUi.close(p); Native950PortUi.closeHud(p);
            if (teleport(p, LOG_EXITS[entry])) p.sendMessage("The Captain's Log takes you back to the port portal.");
            return;
        }
        if (teleport(p, ARRIVAL)) p.sendMessage("The Captain's Log takes you to your port.");
    }

    // ------------------------------------------------------------------ tick

    /** Once per tick: the HUD follows the port square; ship bells ring anywhere once the port exists. */
    public static void tick(Player p) {
        if (p == null || !p.isNative950()) return;
        Native950PortMakeX.tick(p); // pass 2: walking away ends the workshop Make-X
        if (inPort(p)) Native950PortMeg.tick(p); // pass 2: Meg's per-viewer "away" flag
        Native950PortScenes.tick(p); // pass 2: the played random events' clock / leaving the port
        Native950PortNotices.tick(p); // pass 2: the bar music track, port updates about ships at sea
        if (inPort(p)) Native950PortUi.tick(p);
        else {
            Native950PortUi.View v = Native950PortUi.existing(p);
            if (v != null && (v.hud || v.modal != 0)) Native950PortUi.tick(p);
            if (Native950Port.started(p) && (p.getTemporaryAttributtes().get(BELL) == null || Native950Port.now() - (Long) p.getTemporaryAttributtes().get(BELL) > 30_000L)) {
                p.getTemporaryAttributtes().put(BELL, Native950Port.now());
                Native950Port.arrivals(p);
            }
        }
    }
    private static final Object BELL = new Object();

    /** A simple chatbox conversation: NPC lines, then an optional menu of actions (pages of five). */
    public static final class Native950PortDialogue extends Dialogue {
        private final List<Object[]> steps = new ArrayList<>();
        private int step = -1;
        Native950PortDialogue(Player p) { this.player = p; }
        Native950PortDialogue say(int npcId, String... lines) { steps.add(new Object[]{"npc", npcId, lines}); return this; }
        Native950PortDialogue menu(String title, List<String> labels, List<Runnable> actions) { steps.add(new Object[]{"menu", title, labels, actions, 0}); return this; }
        @Override public void start() { next(); }
        void next() {
            step++;
            if (step >= steps.size()) { end(); return; }
            Object[] s = steps.get(step);
            if ("npc".equals(s[0])) sendNPCDialogue((Integer) s[1], Dialogue.CALM_TALKING, (String[]) s[2]);
            else showMenu(s);
        }
        @SuppressWarnings("unchecked") void showMenu(Object[] s) {
            List<String> labels = (List<String>) s[2]; int page = (Integer) s[4];
            int first = page * 4, remaining = labels.size() - first;
            List<String> shown = new ArrayList<>();
            if (remaining > 5) { for (int i = 0; i < 4; i++) shown.add(labels.get(first + i)); shown.add("More..."); }
            else for (int i = 0; i < remaining; i++) shown.add(labels.get(first + i));
            sendOptionsDialogue((String) s[1], shown.toArray(new String[0]));
        }
        @SuppressWarnings("unchecked") @Override public void run(int interfaceId, int componentId) {
            if (step < 0 || step >= steps.size()) { end(); return; }
            Object[] s = steps.get(step);
            if ("npc".equals(s[0])) { next(); return; }
            int index = componentId == OPTION_1 ? 0 : componentId == OPTION_2 ? 1 : componentId == OPTION_3 ? 2 : componentId == OPTION_4 ? 3 : componentId == OPTION_5 ? 4 : -1;
            List<String> labels = (List<String>) s[2]; List<Runnable> actions = (List<Runnable>) s[3]; int page = (Integer) s[4];
            int first = page * 4, remaining = labels.size() - first;
            if (index < 0) { end(); return; }
            if (remaining > 5 && index == 4) { s[4] = page + 1; showMenu(s); return; }
            int pick = first + index;
            end();
            if (pick < actions.size()) actions.get(pick).run();
        }
        @Override public void finish() { }
    }
}
