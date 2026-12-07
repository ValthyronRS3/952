package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static com.rs.game.player.client.Native950QBenedictsWorldTourSites.*;

/**
 * Benedict's World Tour (miniquest), catalogue key 277, definition 436, varbit 31143 (varp 6236 bits 0-3).
 * RS3 wiki "Benedict's World Tour (miniquest)", Quick guide and Transcript, read 1 Nov 2026.
 *
 * <p>Stages: 2 started, 10 complete. The sixteen Take scenery sites are tracked in server flags bits 0-15 and
 * published as visibility varbits 31144-31159 (value 1 = drawn). Milestone Small/Large XP lamps are handed over
 * when the 4th, 8th, 9th, 12th and 16th sites are found; the miniquest completes on the 16th.
 */
final class Native950QBenedictsWorldTour extends Native950QuestBase {
    static final int KEY = 277, DEFINITION = 436, QUEST_VARBIT = 31143, BASE_VARP = 6236;
    static final int STARTED = 2, COMPLETE = 10;
    static final int BENEDICT = 22549, SCRAPBOOK = 37246;
    static final int SMALL_LAMP = 23713, LARGE_LAMP = 23715;
    static final WorldTile BENEDICT_TILE = new WorldTile(3206, 3387, 0);

    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.of();

    final Native950QBenedictsWorldTourTalk talk = new Native950QBenedictsWorldTourTalk(this);

    Native950QBenedictsWorldTour() { super(KEY, DEFINITION, "Benedict's World Tour (miniquest)"); }

    static Native950QBenedictsWorldTour module() {
        Object m = Native950QuestRegistry.implementation(KEY);
        return m instanceof Native950QBenedictsWorldTour ? (Native950QBenedictsWorldTour) m : null;
    }

    @Override protected boolean legal(int stage, int flags) {
        int sites = flags & ALL;
        if ((flags & ~ALL & ~Native950QuestRewards.DELIVERED) != 0) return false;
        if (stage == 0) return flags == 0;
        if (stage == STARTED) return sites != ALL;
        return stage == COMPLETE && sites == ALL;
    }

    @Override public int[] completedState() { return new int[]{COMPLETE, ALL | Native950QuestRewards.DELIVERED}; }

    @Override public WorldTile devTile() { return new WorldTile(BENEDICT_TILE); }

    @Override protected List<String> journal(Player p, int stage, int flags) {
        if (stage <= 0) return Collections.singletonList(Native950QuestCatalog.get(KEY).text(7814));
        if (stage >= COMPLETE) return Collections.singletonList("<col=ffcc66>QUEST COMPLETE!</col>");
        List<String> lines = new ArrayList<String>();
        lines.add("Benedict asked me to find his master's lost possessions. I have his scrapbook.");
        lines.add("Found " + count(flags) + " of " + COUNT + ".");
        lines.add("Free-to-play locations:");
        for (int i = 0; i < F2P; i++) lines.add(strike(collected(flags, i), NAMES[i] + " - " + PLACES[i]));
        lines.add("Members locations:");
        for (int i = F2P; i < COUNT; i++) lines.add(strike(collected(flags, i), NAMES[i] + " - " + PLACES[i]));
        return lines;
    }

    private static String strike(boolean done, String text) {
        return done ? "<str>" + text + "</str>" : text;
    }

    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (!varbit() || variable() != QUEST_VARBIT || started() != STARTED || completed() != COMPLETE)
            throw new IllegalStateException("Benedict's World Tour state var changed");
        if (q.members || q.points != 0 || !q.skills.isEmpty() || !q.prerequisites.isEmpty())
            throw new IllegalStateException("Benedict's World Tour requirements changed");
        if (!"Talk to Benedict Encumberyak in the building just north-west of the Varrock lodestone, near Charlie the Tramp.".equals(q.text(7814)))
            throw new IllegalStateException("Benedict start text changed");
        if (!"Free players can find the first 9 of 16 locations, and earn 2 small XP lamps and 1 large XP lamp".equals(q.text(7823)))
            throw new IllegalStateException("Benedict reward text changed: " + q.text(7823));
        VarBitDefinitions bit = VarBitDefinitions.getClientVarpBitDefinitions(QUEST_VARBIT);
        if (bit.baseVar != BASE_VARP || bit.startBit != 0 || bit.endBit != 3)
            throw new IllegalStateException("Varbit 31143 layout changed");
        NPCDefinitions npc = NPCDefinitions.getNPCDefinitions(BENEDICT);
        if (!"Benedict".equals(npc.getName())) throw new IllegalStateException("Benedict NPC name: " + npc.getName());
        if (!"Scrapbook".equals(ItemDefinitions.getItemDefinitions(SCRAPBOOK).getName()))
            throw new IllegalStateException("Scrapbook changed");
        if (!"Small XP lamp".equals(ItemDefinitions.getItemDefinitions(SMALL_LAMP).getName()))
            throw new IllegalStateException("Small XP lamp changed");
        if (!"Large XP lamp".equals(ItemDefinitions.getItemDefinitions(LARGE_LAMP).getName()))
            throw new IllegalStateException("Large XP lamp changed");
        for (int i = 0; i < COUNT; i++) {
            ObjectDefinitions take = ObjectDefinitions.getObjectDefinitions(TAKE[i]);
            if (!NAMES[i].equals(take.name)) throw new IllegalStateException("Site " + i + " take name: " + take.name);
            boolean found = false;
            if (take.options != null) for (String o : take.options) if ("Take".equals(o)) found = true;
            if (!found) throw new IllegalStateException("Site " + i + " missing Take");
            VarBitDefinitions show = VarBitDefinitions.getClientVarpBitDefinitions(SHOW_VARBIT[i]);
            if (show.baseVar != 9627) throw new IllegalStateException("Site " + i + " show varbit base changed");
        }
    }

    @Override public int[] npcIds() { return new int[]{BENEDICT}; }
    @Override public int[] itemIds() { return new int[]{SCRAPBOOK, SMALL_LAMP, LARGE_LAMP}; }
    @Override public int[] objectIds() {
        int[] out = new int[COUNT * 2];
        for (int i = 0; i < COUNT; i++) { out[i] = BASE[i]; out[COUNT + i] = TAKE[i]; }
        return out;
    }

    @Override public int populateRegion(int region) { return ensure(region); }

    static boolean benedict(NPC n) {
        return n != null && n.getId() == BENEDICT && n.getPlane() == 0 && n.withinDistance(BENEDICT_TILE, 8);
    }

    static boolean talkTo(NPC n, int option) {
        return n != null && "Talk to".equals(n.getNative950MenuOption(option));
    }

    static boolean backpack(Player p, int id) {
        if (p == null) return false;
        for (Item i : p.getInventory().getItems().getItems())
            if (i != null && i.getId() == id && i.getAmount() > 0) return true;
        return false;
    }

    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        return valid(p) && talkTo(n, option) && benedict(n);
    }

    @Override public String topic(Player p, NPC n) {
        if (!benedict(n)) return null;
        if (stage(p) >= COMPLETE) return "Ask about Benedict's World Tour.";
        if (stage(p) == STARTED) return "Ask about Benedict's World Tour.";
        return "Ask about Benedict's World Tour.";
    }

    @Override public void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option) || !Native950QuestReach.nearNpc(p, n)) return;
        verifyCacheBindings();
        Native950FaceLock.lock(p, n);
        talk.benedict(p, n);
    }

    @Override public boolean handlesItem(Player p, int id, String option) {
        if (!valid(p) || id != SCRAPBOOK) return false;
        return "Read".equalsIgnoreCase(option) || "Destroy".equalsIgnoreCase(option);
    }

    @Override public void useInventory(Player p, int slot, int id, String option) {
        if (!handlesItem(p, id, option) || !Native950QuestReach.ready(p)) return;
        verifyCacheBindings();
        if ("Destroy".equalsIgnoreCase(option)) {
            talk.destroyScrapbook(p, slot);
            return;
        }
        talk.readScrapbook(p);
    }

    @Override public boolean matches(WorldObject o, int clickedId, Player p) {
        int site = indexOfBase(o == null ? -1 : o.getId());
        if (site < 0 || p == null || !valid(p) || stage(p) != STARTED) return false;
        if (collected(questFlags(p), site)) return false;
        return clickedId == TAKE[site] && atSite(o, site);
    }

    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (!valid(p) || o == null || option != 1 || stage(p) != STARTED) return false;
        int site = indexOf(o);
        return site >= 0 && atSite(o, site) && !collected(questFlags(p), site);
    }

    @Override public void useObject(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option) || !Native950QuestReach.beside(p, o)) return;
        verifyCacheBindings();
        int site = indexOf(o);
        if (site < 0) return;
        talk.found(p, site);
    }

    /** Collect site {@code site}: set its flag, hide the multiloc, grant any milestone lamp, complete at 16. */
    boolean collect(Player p, int site) {
        if (!at(p, STARTED) || site < 0 || site >= COUNT || collected(questFlags(p), site)) return false;
        int next = questFlags(p) | (1 << site);
        int found = count(next);
        List<Item> lamps = new ArrayList<Item>();
        if (found == 4 || found == 8 || found == 12) lamps.add(new Item(SMALL_LAMP, 1));
        if (found == 9 || found == 16) lamps.add(new Item(LARGE_LAMP, 1));
        final boolean finish = found == COUNT;
        final int rowFlags = finish ? (next | Native950QuestRewards.DELIVERED) : next;
        final int rowStage = finish ? COMPLETE : STARTED;
        if (!legalRow(rowStage, rowFlags)) return false;
        Item[] give = lamps.toArray(new Item[0]);
        boolean ok = Native950QuestExchange.exchange(p, new Item[0], give, () -> word(p),
                () -> at(p, STARTED) && !collected(questFlags(p), site)
                        && (give.length == 0 || p.getInventory().getFreeSlots() >= give.length),
                () -> {
                    set(p, rowStage, rowFlags);
                    publishShows(p);
                });
        if (!ok) {
            if (give.length > 0 && p.getInventory().getFreeSlots() < give.length)
                p.sendMessage("You need free backpack space for Benedict's reward lamp.");
            return false;
        }
        if (finish) Native950QuestGuide.clear(p);
        else refreshGuide(p);
        return true;
    }

    /** Completion screen after the last-find dialogue. */
    void announceComplete(Player p) {
        if (p == null || stage(p) < COMPLETE) return;
        p.getDialogueManager().finishDialogue();
        Native950QuestRegistry.complete(p, KEY);
    }

    boolean giveScrapbook(Player p) {
        if (Native950QuestExchange.owns(p, SCRAPBOOK)) {
            if (!backpack(p, SCRAPBOOK)) p.sendMessage("Your scrapbook is in your bank.");
            return false;
        }
        boolean ok = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(SCRAPBOOK, 1)}, () -> word(p),
                () -> at(p, STARTED) && !Native950QuestExchange.owns(p, SCRAPBOOK), () -> { });
        if (!ok) p.sendMessage("You need a free backpack space for the scrapbook.");
        return ok;
    }

    @Override protected void extraVars(Player p) { publishShows(p); }

    void publishShows(Player p) {
        if (p == null || !valid(p)) return;
        int flags = questFlags(p);
        boolean active = stage(p) == STARTED;
        for (int i = 0; i < COUNT; i++) {
            int value = active && !collected(flags, i) ? 1 : 0;
            writeBit(p, SHOW_VARBIT[i], value);
        }
    }

    @Override public void onLogin(Player p) {
        if (!valid(p)) return;
        publishShows(p);
        if (stage(p) == STARTED) refreshGuide(p);
    }

    void refreshGuide(Player p) {
        if (p == null || !valid(p)) return;
        if (stage(p) != STARTED) { Native950QuestGuide.clear(p); return; }
        Native950QuestGuide.aimResolved(p, KEY, this::guideTarget);
    }

    Native950QuestGuide.Target guideTarget(Player p) {
        int flags = questFlags(p);
        for (int i = 0; i < COUNT; i++) {
            if (collected(flags, i)) continue;
            return Native950QuestGuide.Target.object(TILE[i], TAKE[i],
                    "Find the " + NAMES[i].toLowerCase() + " - " + PLACES[i] + ".")
                    .area(TILE[i], 4, 4);
        }
        return Native950QuestGuide.Target.npc(BENEDICT_TILE, "Talk to Benedict.", BENEDICT)
                .area(new WorldTile(3204, 3385, 0), 6, 6);
    }
}
