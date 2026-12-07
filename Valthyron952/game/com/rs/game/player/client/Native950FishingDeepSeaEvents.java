package com.rs.game.player.client;

import com.rs.game.ForceTalk;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * SKILLS15 fishing: the Deep Sea Fishing hub's random events (wiki "Deep Sea Fishing#Random events", Transcript:Misty).
 *
 * <ul>
 *   <li>Schedule: "At either the end of an event, or when the server boots, a timer will be set to fire at a time randomly
 *       chosen between 45 minutes and 135 minutes" (Mod Sukotto); "The 45 minute minimum timer does not apply after a server
 *       restart".</li>
 *   <li>Chances (Mod Sukotto): sea monster 10/42, jellyfish 10/42, whale 10/42, whirlpool 5/42, travelling merchant 5/42
 *       (disabled: "The travelling merchant has now been fully disabled" - its share is re-rolled here), treasure turtle
 *       1/42, Arkaneo 1/42. Durations: 2 minutes, 2, 2, 5, 5, 50-55 seconds.</li>
 *   <li>Rewards: sea monster -> additional catch, jellyfish -> XP boost, whale -> catch rate, each "30 minutes if the player
 *       was on the same world when the event started" else 10; whirlpool over 10,000,000 coins -> a random boost 30/10
 *       minutes; Arkaneo -> all three, 15 minutes (5 if hopped), "it works from everywhere"; treasure turtle -> a clue
 *       reward for players present when it spawned.</li>
 *   <li>Misty announces each event with her transcript lines (overhead chat).</li>
 * </ul>
 * APPROX (wiki: "The requirements for these events scale with the amount of players"; no numbers): goals 15 + 10 per extra
 * player (sea monster feeds, whale aids), 10 + 5 (small jellyfish). LIMIT: the night skybox and the D&amp;D map icon, the
 * rotten-fish-crate variant of the sea monster (barrels 110841/110842 are not placed by the map), whirlpool titles
 * (Well of Goodwill titles are not native) and the elite/hard clue tables (only the easy table is native).
 */
final class Native950FishingDeepSeaEvents {
    private Native950FishingDeepSeaEvents() { }

    static final int SEA_MONSTER = 25227, TREASURE_TURTLE = 25228, WHALE = 25229, WHIRLPOOL = 25230, ARKANEO = 25233, SMALL_JELLY = 25234;
    static final int MIN_GAP = 4500, MAX_GAP = 13500; // 45 and 135 minutes
    /** APPROX (map pin "centre" 130,128 = 2114,7104 is open water): the creatures surface against the west deck so players can reach them. */
    static final WorldTile CREATURE_TILE = new WorldTile(2105, 7100, 0), ARKANEO_TILE = new WorldTile(2112, 7101, 0);

    enum Kind {
        SEA_MONSTER("sea monster", 10, 200), JELLYFISH("jellyfish invasion", 10, 200), WHALE("whale", 10, 200),
        WHIRLPOOL("whirlpool", 5, 500), TREASURE_TURTLE("treasure turtle", 1, 500), ARKANEO("Arkaneo", 1, 88);
        final String name; final int weight, ticks;
        Kind(String name, int weight, int ticks) { this.name = name; this.weight = weight; this.ticks = ticks; }
    }

    static long tick;
    static long lastEnded = 0, nextAt = -1, startedAt = -1, endsAt = -1;
    static Kind active;
    static int progress, goal;
    static long donated;
    static final Set<String> onWorldAtStart = new HashSet<>(), claimed = new HashSet<>();
    static final List<NPC> eventNpcs = new ArrayList<>();
    static NPC creature;

    // ------------------------------------------------------------------ schedule

    static void worldTick() {
        tick++;
        if (nextAt < 0) nextAt = tick + Native950FishingDeepSea.between(0, MAX_GAP); // boot: no 45-minute minimum
        if (active == null && tick >= nextAt && hubLoaded()) start(choose(Native950FishingDeepSea.roll()));
        if (active != null) {
            if (tick % 25 == 0) mistyChat(active, false);
            if (tick >= endsAt) end(active == Kind.WHIRLPOOL && donated > 10_000_000L || active == Kind.ARKANEO);
        }
    }

    static boolean hubLoaded() { return Native950FishingDeepSeaPeople.find(Native950FishingDeepSea.MISTY) != null; }

    /** Weighted pick over the six enabled events (the merchant's 5/42 is excluded). */
    static Kind choose(double roll) {
        int total = 0; for (Kind k : Kind.values()) total += k.weight;
        double at = roll * total;
        for (Kind k : Kind.values()) { at -= k.weight; if (at < 0) return k; }
        return Kind.SEA_MONSTER;
    }

    static int hubPlayers() { int n = 0; for (Player p : World.getPlayers()) if (p != null && p.isNative950() && !p.hasFinished() && Native950FishingDeepSea.inHub(p)) n++; return n; }

    static synchronized void start(Kind kind) {
        if (active != null) return;
        active = kind; startedAt = tick; endsAt = tick + kind.ticks; progress = 0; donated = 0;
        int players = Math.max(1, hubPlayers());
        goal = kind == Kind.JELLYFISH ? 10 + 5 * (players - 1) : 15 + 10 * (players - 1);
        onWorldAtStart.clear(); claimed.clear();
        for (Player p : World.getPlayers()) if (p != null && p.isNative950() && !p.hasFinished()) onWorldAtStart.add(p.getUsername());
        switch (kind) {
            case SEA_MONSTER: creature = spawn(SEA_MONSTER, CREATURE_TILE); break;
            case WHALE: creature = spawn(WHALE, CREATURE_TILE); break;
            case WHIRLPOOL: creature = spawn(WHIRLPOOL, CREATURE_TILE); break;
            case TREASURE_TURTLE: creature = spawn(TREASURE_TURTLE, CREATURE_TILE); break;
            case ARKANEO: creature = spawn(ARKANEO, ARKANEO_TILE); break;
            case JELLYFISH: for (WorldTile t : deckTiles(goal)) spawn(SMALL_JELLY, t); break;
            default:
        }
        mistyChat(kind, true);
    }

    static NPC spawn(int id, WorldTile tile) {
        try {
            NPC npc = NPC.createNative950Diagnostic(id, new WorldTile(tile));
            Native950World.getInstance().addAuthoredNpc(npc, null, 0);
            eventNpcs.add(npc);
            return npc;
        } catch (RuntimeException refused) {
            System.out.println("[Valthyron952] Deep Sea Fishing event NPC " + id + " refused: " + refused.getMessage());
            return null;
        }
    }

    /** Free deck tiles around the centre, nearest first, for the small jellyfish ("Players must kick the small jellyfish off of the docks"). */
    static List<WorldTile> deckTiles(int count) {
        List<WorldTile> out = new ArrayList<>();
        for (int r = 2; r <= 14 && out.size() < count; r++)
            for (int dx = -r; dx <= r && out.size() < count; dx++) for (int dy = -r; dy <= r && out.size() < count; dy++) {
                if (Math.max(Math.abs(dx), Math.abs(dy)) != r || (dx + dy) % 3 != 0) continue;
                int x = 2114 + dx, y = 7104 + dy;
                if (World.isFloorFree(0, x, y, 1)) out.add(new WorldTile(x, y, 0));
            }
        return out;
    }

    /** Ends the event; {@code success} pays its reward. */
    static synchronized void end(boolean success) {
        Kind kind = active;
        if (kind == null) return;
        if (success) reward(kind);
        for (NPC n : eventNpcs) { try { Native950World.getInstance().removeAuthoredNpc(n); } catch (RuntimeException ignored) { } World.removeNative950Npc(n); }
        eventNpcs.clear(); creature = null;
        active = null; lastEnded = tick; startedAt = -1;
        nextAt = tick + Native950FishingDeepSea.between(MIN_GAP, MAX_GAP);
    }

    static void reward(Kind kind) {
        for (Player p : World.getPlayers()) {
            if (p == null || !p.isNative950() || p.hasFinished()) continue;
            boolean early = onWorldAtStart.contains(p.getUsername());
            switch (kind) {
                case ARKANEO: // "the player is granted all three ... for 15 minutes ... or five minutes if the player hopped worlds"; from everywhere
                    for (int b : Native950FishingSkills15.BOOSTS) Native950FishingSkills15.grant(p, b, early ? 1500 : 500, false);
                    break;
                case SEA_MONSTER: if (Native950FishingDeepSea.inHub(p)) Native950FishingSkills15.grant(p, Native950FishingSkills15.BOOST_EXTRA_CATCH, early ? 3000 : 1000, false); break;
                case JELLYFISH: if (Native950FishingDeepSea.inHub(p)) Native950FishingSkills15.grant(p, Native950FishingSkills15.BOOST_XP, early ? 3000 : 1000, false); break;
                case WHALE: if (Native950FishingDeepSea.inHub(p)) Native950FishingSkills15.grant(p, Native950FishingSkills15.BOOST_CATCH_RATE, early ? 3000 : 1000, false); break;
                case WHIRLPOOL: // "a random deep sea fishing boost lasting 10 minutes is given to players when the event ends, or for 30 minutes if the player was on the world when the event started"
                    if (Native950FishingDeepSea.inHub(p)) Native950FishingSkills15.grant(p, Native950FishingSkills15.BOOSTS[(int) Math.min(2, Native950FishingDeepSea.roll() * 3)], early ? 3000 : 1000, false);
                    break;
                default:
            }
        }
    }

    static void advance(int amount) {
        if (active == null) return;
        progress += amount;
        if (progress >= goal && (active == Kind.SEA_MONSTER || active == Kind.WHALE || active == Kind.JELLYFISH)) end(true);
    }

    // ------------------------------------------------------------------ Misty

    static final String[][] MISTY = {
            /* SEA_MONSTER */ {"Oh no, it's hungry! Start throwing any raw food you've got at it", "Come on, throw him some fish!", "Give him some fish!", "He looks pretty hungry!", "That's one nasty looking sea monster!", "This one has some really sharp teeth!", "The poor thing needs some food!", "Throw him some fish!"},
            /* JELLYFISH */ {"Jellyfish invasion inbound, get ready!", "Come on, let's kick those jellyfish back into the water!", "Get them off the deck!", "Give 'em a big kick!", "That's one giant jellyfish!", "They're messing up the deck, get rid of 'em!"},
            /* WHALE */ {"Captain, there be whales here!", "Don't fall in. You wouldn't want to get swallowed by that one!", "His mouth is full of fish, cast your lines!", "That's one giant whale!"},
            /* WHIRLPOOL */ {"That's one big whirlpool!", "Don't fall in. You don't want to get sucked in by that!", "I nearly fell in before, that was scary...", "If you throw coins in and the whirlpool glows, that's when you know we're in for a treat!", "Sometimes we're rewarded for being generous, when throwing coins into the water."},
            /* TREASURE_TURTLE */ {"These treasure turtles are awfully rare I'll have you know.", "Check him out, don't miss your chance!", "I bet that chest is full of treasure.", "Lovely, lovely treasure...", "That's one pretty turtle!"},
            /* ARKANEO */ {"It's Arkaneo!", "I've heard stories of an angler named Tavia who managed to take a chunk out of him once.", "I've never seen something move so fast in my life!", "Look at how fast he is!", "No one has ever been able to catch this one."}};

    static void mistyChat(Kind kind, boolean first) {
        NPC misty = Native950FishingDeepSeaPeople.find(Native950FishingDeepSea.MISTY);
        if (misty == null) return;
        String[] lines = MISTY[kind.ordinal()];
        misty.setNextForceTalk(new ForceTalk(first ? lines[0] : lines[1 + (int) Math.min(lines.length - 2, Native950FishingDeepSea.roll() * (lines.length - 1))]));
    }

    /** Transcript:Misty, "Encounter Info". */
    static String mistyLine() {
        if (active != null) return "Take a look! This " + active.name + " has been here for " + duration(tick - startedAt) + ".";
        return "No, I've been watching closely, and nothing has happened for " + duration(tick - lastEnded) + ".";
    }

    /** APPROX wording of [time] (the transcript gives only the placeholder): "N minutes". */
    static String duration(long ticks) {
        long minutes = Math.max(0, ticks) * 600 / 60000;
        return minutes == 1 ? "1 minute" : minutes + " minutes";
    }

    // ------------------------------------------------------------------ the creatures' options (routed as fishing-spot targets)

    static boolean handles(NPC npc, int option) {
        if (npc == null || !eventNpcs.contains(npc) || npc.hasFinished()) return false;
        String label = npc.getNative950MenuOption(option);
        if (label == null) return false;
        switch (npc.getId()) {
            case SEA_MONSTER: return option == 1 && "Feed".equalsIgnoreCase(label);
            case WHALE: return option == 1 && "Aid".equalsIgnoreCase(label);
            case WHIRLPOOL: return option == 1 && "Cast".equalsIgnoreCase(label) || option == 4 && "Make-wish".equalsIgnoreCase(label);
            case TREASURE_TURTLE: return option == 1 && "Check".equalsIgnoreCase(label);
            case SMALL_JELLY: return option == 1 && "Clear".equalsIgnoreCase(label);
            default: return false;
        }
    }

    static boolean start(Player p, NPC npc, int option) {
        if (!handles(npc, option)) return false;
        switch (npc.getId()) {
            case SEA_MONSTER: return p.getActionManager().setAction(new Feed(npc));
            case WHALE: return p.getActionManager().setAction(new Aid(npc));
            case WHIRLPOOL: if (option == 4) { wish(p); return true; } return p.getActionManager().setAction(new Cast(npc));
            case TREASURE_TURTLE: check(p); return true;
            case SMALL_JELLY: clear(p, npc); return true;
            default: return false;
        }
    }

    static boolean raw(int id) { return id != Native950FishingDeepSea.MINNOWS && Native950FishingDeepSeaPeople.fish(id); }

    /** Sea monster, raw-fish variant: "feed the sea monster using the appropriate food" - any raw fish from the backpack. */
    static final class Feed extends EventAction {
        Feed(NPC npc) { super(npc, 2); }
        boolean act(Player p) {
            for (int slot = 0; slot < 28; slot++) {
                Item it = p.getInventory().getItem(slot);
                if (it == null || !raw(it.getId())) continue;
                if (!Native950Skilling.exchangeSlot(p, slot, it.getId(), 1, new Item[0])) return false;
                advance(1); return true;
            }
            p.sendMessage("You have no raw fish to feed the sea monster."); // APPROX line
            return false;
        }
    }

    /** Whale: "Rescue a fisherman swallowed by a whale by fishing out minnows from it" (rod; each success 1-3 minnows). */
    static final class Aid extends EventAction {
        Aid(NPC npc) { super(npc, 4); }
        boolean act(Player p) {
            if (Native950FishingDeepSea.rod(p) < 0) { p.sendMessage("You need the right fishing tool in your backpack, on your tool belt or equipped."); return false; }
            Item[] minnows = {new Item(Native950FishingDeepSea.MINNOWS, Native950FishingDeepSea.quantity(Native950FishingDeepSea.MINNOWS))};
            if (Native950Skilling.canGiveItems(p, minnows)) Native950Skilling.giveItems(p, minnows);
            advance(1); return true;
        }
    }

    /** Whirlpool: "The whirlpool is also harvestable for random fish" (the swarm's level-weighted table, APPROX). */
    static final class Cast extends EventAction {
        Cast(NPC npc) { super(npc, 4); }
        boolean act(Player p) {
            if (Native950FishingDeepSea.rod(p) < 0) { p.sendMessage("You need the right fishing tool in your backpack, on your tool belt or equipped."); return false; }
            int level = p.getSkills().getLevel(Skills.FISHING);
            Native950FishingTables.Catch c = Native950FishingDeepSea.swarmCatch(level, Native950FishingDeepSea.roll());
            if (c == null || Native950FishingDeepSea.roll() * 256 >= Native950Fishing.catchRoll(level, c.low, c.high)) return true;
            Item[] fish = {new Item(c.itemId, Native950FishingDeepSea.quantity(c.itemId))};
            if (!Native950Skilling.canGiveItems(p, fish) || !Native950Skilling.giveItems(p, fish)) return false;
            Native950ProductionGloves.award(p, Skills.FISHING, c.xp * (1 + Native950FishingBoosts.experiencePercent(p) / 100.0));
            p.addFishCaught(1);
            p.sendMessage(Native950FishingSkills15.catchMessage(c.itemId));
            return true;
        }
    }

    /** Whirlpool "Make-wish": coins thrown in ("This money does not go to charity. It is simply removed from the game"). LIMIT: titles. */
    static void wish(Player p) {
        List<Native950OptionSelector.Row> rows = new ArrayList<>();
        for (long amount : new long[]{1, 10_000, 100_000, 1_000_000, 10_000_000})
            rows.add(Native950OptionSelector.Row.of(String.format("%,d coins", amount), () -> donate(p, (int) amount)));
        Native950OptionSelector.open(p, "How many coins would you like to throw in?", rows, Native950OptionSelector.stationary(p));
    }
    static boolean donate(Player p, int amount) {
        if (active != Kind.WHIRLPOOL || amount < 1 || !Native950Skilling.exchange(p, new Item[]{new Item(995, amount)}, new Item[0])) {
            p.sendMessage("You don't have enough coins."); return false; // APPROX line
        }
        donated += amount;
        return true;
    }

    /** Treasure turtle: "If a player is at the hub on the same world when the treasure turtle spawns, it will reward the player". */
    static boolean check(Player p) {
        if (active != Kind.TREASURE_TURTLE || claimed.contains(p.getUsername())) return false;
        claimed.add(p.getUsername());
        if (!onWorldAtStart.contains(p.getUsername())) return false; // "Players can world hop to interact with it for the achievement only."
        Item[] loot = Native950ClueRewards.roll(p, n -> (int) Math.min(n - 1, Math.floor(Native950FishingDeepSea.roll() * n)));
        if (!Native950Skilling.canGiveItems(p, loot) || !Native950Skilling.giveItems(p, loot)) { claimed.remove(p.getUsername()); p.sendMessage("You don't have enough space for the turtle's treasure."); return false; } // APPROX line
        return true;
    }

    /** Jellyfish invasion: kick a small jellyfish off the deck. */
    static boolean clear(Player p, NPC npc) {
        if (active != Kind.JELLYFISH || !eventNpcs.remove(npc)) return false;
        try { Native950World.getInstance().removeAuthoredNpc(npc); } catch (RuntimeException ignored) { }
        World.removeNative950Npc(npc);
        advance(1);
        if (active == Kind.JELLYFISH && !hasSmallJelly()) end(true);
        return true;
    }
    static boolean hasSmallJelly() { for (NPC n : eventNpcs) if (n.getId() == SMALL_JELLY) return true; return false; }

    abstract static class EventAction extends Action {
        final NPC npc; final int delay;
        EventAction(NPC npc, int delay) { this.npc = npc; this.delay = delay; }
        abstract boolean act(Player p);
        boolean valid(Player p) {
            int s = Math.max(1, npc.getSize());
            return active != null && eventNpcs.contains(npc) && !npc.hasFinished() && p.getPlane() == npc.getPlane()
                    && p.getX() >= npc.getX() - 1 && p.getX() <= npc.getX() + s && p.getY() >= npc.getY() - 1 && p.getY() <= npc.getY() + s;
        }
        public boolean start(Player p) { if (!valid(p)) return false; p.setNextFaceEntity(npc); setActionDelay(p, Native950Skilling.cadence(delay)); return true; }
        public boolean process(Player p) { return valid(p); }
        public int processWithDelay(Player p) { if (!valid(p) || !act(p)) return -1; return Native950Skilling.cadence(delay); }
        public void stop(Player p) { p.setNextFaceEntity(null); }
    }

    static void worldCleared() { eventNpcs.clear(); creature = null; active = null; startedAt = -1; }
}
