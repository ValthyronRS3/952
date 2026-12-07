package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.BooleanSupplier;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Bar Crawl (miniquest), catalogue key 279, definition 403: RS3 wiki "Bar Crawl (miniquest)", its Quick guide and
 * "Transcript:Bar Crawl (miniquest)", "Barbarian guard", "Barcrawl card" and "Barbarian Outpost Agility Course", read
 * 3 Oct 2026.
 *
 * <p>A barbarian guard at the outer entrance of the Barbarian Outpost hands out the barcrawl card; each of the ten
 * bartenders ({@link Native950QBarCrawlBars}) sells their speciality brew and signs it; the guard takes the fully signed
 * card and lets the player in. The reward is access to the outpost and its agility course: the outpost gate
 * (2115/2116, the only walkable way in, see the report) is claimed here, so only a player who completed the miniquest
 * passes inward, and everyone may always walk out.
 *
 * <p>State: the cache varbit 43792 (varp 2748 bits 0-1) is the stage, 1 started and 2 completed; nothing in the cache
 * reacts to an intermediate value. The ten signatures are flags bits 0-9 (server-only: the varp's sibling varbits
 * 13705-13717 have no cache consumer and no documented bar order, so they are not published).
 */
final class Native950QBarCrawl extends Native950QuestBase {
    static final int KEY = 279, DEFINITION = 403, VARBIT = 43792, STARTED = 1, COMPLETE = 2;
    /** All ten bars signed. */
    static final int ALL = (1 << Native950QBarCrawlBars.COUNT) - 1;
    static final int GUARD = 384, CARD = 455, COINS = 995, GATE_SOUTH = 2116, GATE_NORTH = 2115;
    static final WorldTile GUARD_SOUTH = new WorldTile(2544, 3567, 0), GUARD_NORTH = new WorldTile(2544, 3571, 0);
    /** The gate leaves are wall objects on the east edge of x 2545: outside is x 2545, the outpost x 2546. */
    static final int GATE_X = 2545, GATE_SOUTH_Y = 3569, GATE_NORTH_Y = 3570;
    static final String TALK = "Talk to";

    Native950QBarCrawl() { super(KEY, DEFINITION, "Bar Crawl (miniquest)"); }

    // ================================================================================================ state
    @Override protected boolean legal(int stage, int flags) {
        if ((flags & ~ALL) != 0) return false;
        if (stage == 0) return flags == 0;
        if (stage == STARTED) return true;
        return stage == COMPLETE && flags == ALL;
    }
    @Override public int[] completedState() { return new int[]{COMPLETE, ALL | Native950QuestRewards.DELIVERED}; }
    @Override public WorldTile devTile() { return new WorldTile(2543, 3569, 0); }

    static boolean signed(int flags, int bar) { return (flags & (1 << bar)) != 0; }
    boolean signed(Player p, int bar) { return signed(questFlags(p), bar); }
    /** Every bar signed on the current, valid, started row. */
    boolean allSigned(Player p) { return at(p, STARTED) && questFlags(p) == ALL; }
    static boolean carriesCard(Player p) { return Native950QuestExchange.ordinaryHeld(p, CARD, 1); }
    static boolean ownsCard(Player p) { return Native950QuestExchange.owns(p, CARD); }

    /** Completion state for later quests (Scorpion Catcher, Horror from the Deep): the registry's ordinary status. */
    static boolean completed(Player p) { return p != null && Native950QuestRegistry.status(p, KEY) == 2; }

    @Override protected List<String> journal(Player p, int stage, int flags) {
        if (stage == 0) return Arrays.asList("I can start this miniquest by talking to one of the barbarian guards",
                "at the outer entrance of the Barbarian Outpost Agility Course.");
        if (stage >= COMPLETE) return Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>",
                "I completed my bar crawl card and earned access to the",
                "Barbarian Outpost agility course.");
        List<String> out = new ArrayList<>();
        out.add("A barbarian guard gave me a barcrawl card. I must have every bar on it");
        out.add("sell me their speciality drink and sign the card.");
        for (int bar = 0; bar < Native950QBarCrawlBars.COUNT; bar++) {
            String line = Native950QBarCrawlBars.BAR_NAMES[bar] + ": " + Native950QBarCrawlBars.DRINKS[bar];
            out.add(signed(flags, bar) ? "<str>" + line + "</str>" : line);
        }
        if (flags == ALL) out.add("My card is fully signed. I should return it to the barbarian guards.");
        return out;
    }

    // ================================================================================================ ids
    @Override public int[] npcIds() {
        int[] bars = Native950QBarCrawlBars.npcIds();
        int[] out = Arrays.copyOf(bars, bars.length + 1);
        out[bars.length] = GUARD;
        return out;
    }
    @Override public int[] objectIds() { return new int[]{GATE_SOUTH, GATE_NORTH}; }
    @Override public int[] itemIds() { return new int[]{CARD}; }

    /** One of the two barbarian guards at the outer entrance (wiki map pins 2544,3567 and 2544,3571). */
    static boolean guard(NPC n) {
        return n != null && n.getId() == GUARD && !n.hasFinished() && n.getPlane() == 0
                && (n.withinDistance(GUARD_SOUTH, 4) || n.withinDistance(GUARD_NORTH, 4));
    }
    static boolean talkOption(NPC n, int option) {
        String label;
        try { label = n.getNative950MenuOption(option); } catch (RuntimeException unavailable) { return false; }
        return label != null && TALK.equalsIgnoreCase(label.replace('-', ' '));
    }

    // ================================================================================================ NPCs
    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (p == null || n == null || !talkOption(n, option)) return false;
        if (guard(n)) return true;                                           // the guard's whole conversation is this quest's
        if (!at(p, STARTED) || !carriesCard(p)) return false;                // bartenders: only while the card can be signed
        int bar = Native950QBarCrawlBars.bar(n);
        if (bar >= 0) return !signed(p, bar);
        return Native950QBarCrawlBars.grandTreeBarman(n) && !signed(p, Native950QBarCrawlBars.BLURBERRY);
    }

    @Override public String topic(Player p, NPC n) {
        if (guard(n)) return null;
        return Native950QBarCrawlBars.grandTreeBarman(n) ? "I'm trying to do Alfred Grimhand's barcrawl." : "I'm doing Alfred Grimhand's Barcrawl.";
    }

    @Override public void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option) || !Native950QuestReach.nearNpc(p, n)) return;
        verifyCacheBindings();
        if (guard(n)) { guardTalk(p, () -> guard(n) && Native950QuestReach.nearNpc(p, n)); return; }
        Native950QBarCrawlBars.talk(this, p, n);
    }

    // ================================================================================================ the guard
    /** The guard's conversation for the player's current state; {@code near} keeps it alive (the guard, or the gate). */
    void guardTalk(Player p, BooleanSupplier near) {
        int stage = stage(p);
        List<Step> steps;
        if (!valid(p)) steps = steps(say(GUARD, "Oi, whaddya want?"));
        else if (stage == 0) steps = beforeStart(p);
        else if (stage == STARTED) steps = progress(p);
        else steps = afterCompletion();
        Native950FaceLock.lock(p, nearestGuard(p));
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps, () -> near.getAsBoolean())); // every act re-checks its own exact stage
    }

    private static NPC nearestGuard(Player p) {
        NPC best = null;
        for (NPC n : com.rs.game.World.getNPCs()) if (guard(n) && n.withinDistance(p, 4) && (best == null || n.getDistance(p) < best.getDistance(p))) best = n;
        return best;
    }

    private List<Step> beforeStart(Player p) {
        List<Step> barbarian = steps(
                me("Looks can be deceiving, I am in fact a barbarian."),
                say(GUARD, "If you're a barbarian you need to be able to drink like one. We barbarians like a good drink. I have the perfect challenge for you: The Alfred Grimhand Barcrawl! First completed by Alfred Grimhand."),
                accept(p, KEY, "Bar Crawl (miniquest)", steps(act(() -> handCard(p, true))), steps(END)));
        return steps(
                say(GUARD, "Oi, whaddya want?"),
                menu("Select an option", labels("I want to come through this gate.", "I want some money."),
                        steps(me("I want to come through this gate."),
                                say(GUARD, "Barbarians only. Are you a barbarian? You don't look like one."),
                                menu("Select an option", labels("Hmm, yep you've got me there.", "Looks can be deceiving, I am in fact a barbarian."),
                                        steps(me("Hmm, yep you've got me there.")), barbarian)),
                        steps(me("I want some money."), say(GUARD, "Do I look like a bank to you?"))));
    }

    /**
     * The card hand-over: at the start (Accept) and when the card is lost (the whole crawl starts over). Nothing moves
     * unless the stage is still exact and no card is owned anywhere; the restart clears the signatures in the same step.
     */
    private List<Step> handCard(Player p, boolean first) {
        if (!at(p, STARTED) || ownsCard(p)) return null;
        boolean given = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(CARD)}, () -> word(p),
                () -> at(p, STARTED) && !ownsCard(p), () -> set(p, STARTED, 0));
        if (!given) {
            p.sendMessage("You need a free backpack space for the barcrawl card.");
            return steps(END);
        }
        if (first) return steps(box("The guard hands you a bar crawl card."),
                say(GUARD, "Take that card to each of the bars named on it. The bartenders will know what it means. We're kinda well known. They'll give you their strongest drink and sign your card. When you've done all that, we'll be happy to let you in."));
        return steps(box("The guard hands you a Barcrawl card"));
    }

    private List<Step> progress(Player p) {
        List<Step> out = steps(say(GUARD, "So, how's the Barcrawl coming along?"));
        if (allSigned(p) && carriesCard(p)) {
            out.addAll(steps(me("I tink I jusht 'bout done dem all... but I losht count..."),
                    box("You give the card to the barbarian."),
                    say(GUARD, "Yep that seems fine, you can come in now. I never learned to read, but you look like you've drunk plenty."),
                    perform(() -> finish(p))));
        } else if (ownsCard(p)) {
            out.addAll(steps(me("I haven't finished it yet."), say(GUARD, "Well come back when you have, you lightweight.")));
        } else {
            out.addAll(steps(me("I've lost my barcrawl card..."), say(GUARD, "What are you like? You're gonna have to start all over now."),
                    act(() -> handCard(p, false))));
        }
        return out;
    }

    /**
     * After completion the transcript has no further guard conversation; the guard keeps his greeting and both of its
     * answers. APPROXIMATED: "I want to come through this gate." is answered with the first sentence of his completion
     * line (the wiki gives no post-quest reply).
     */
    private static List<Step> afterCompletion() {
        return steps(say(GUARD, "Oi, whaddya want?"),
                menu("Select an option", labels("I want to come through this gate.", "I want some money."),
                        steps(me("I want to come through this gate."), say(GUARD, "Yep that seems fine, you can come in now.")),
                        steps(me("I want some money."), say(GUARD, "Do I look like a bank to you?"))));
    }

    /**
     * The guard takes the fully signed card and the miniquest completes in the same exchange (card removed, completed
     * row with DELIVERED: the reward is access only, so nothing can be owed); then the completion pipeline runs once.
     */
    boolean finish(Player p) {
        if (!allSigned(p) || !carriesCard(p) || !legalRow(COMPLETE, ALL | Native950QuestRewards.DELIVERED)) return false;
        boolean done = Native950QuestExchange.exchange(p, new Item[]{new Item(CARD)}, new Item[0], () -> word(p),
                () -> allSigned(p) && carriesCard(p), () -> set(p, COMPLETE, ALL | Native950QuestRewards.DELIVERED));
        if (!done) return false;
        p.getDialogueManager().finishDialogue();
        Native950QuestRegistry.complete(p, KEY);
        return true;
    }

    // ================================================================================================ the card
    @Override public boolean handlesItem(Player p, int id, String option) { return id == CARD && "Read".equalsIgnoreCase(option); }

    @Override public void useInventory(Player p, int slot, int id, String option) {
        if (id != CARD || !"Read".equalsIgnoreCase(option) || !Native950QuestReach.ready(p)) return;
        verifyCacheBindings();
        if (allSigned(p)) { p.sendMessage("You are too drunk to be able to read the barcrawl card."); return; }
        int flags = at(p, STARTED) ? questFlags(p) : 0;
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> Native950QBarCrawlBars.card(flags), () -> carriesCard(p)));
    }

    // ================================================================================================ the outpost gate
    static boolean gate(WorldObject o) {
        return o != null && o.getPlane() == 0 && o.getX() == GATE_X
                && (o.getId() == GATE_SOUTH && o.getY() == GATE_SOUTH_Y || o.getId() == GATE_NORTH && o.getY() == GATE_NORTH_Y);
    }
    static WorldTile outside(WorldObject o) { return new WorldTile(GATE_X, o.getY(), 0); }
    static WorldTile inside(WorldObject o) { return new WorldTile(GATE_X + 1, o.getY(), 0); }

    /** The gate is always this module's: the shared door swing would open the outpost to everyone for a minute. */
    @Override public boolean acceptsObject(Player p, WorldObject o, int option) { return p != null && gate(o) && option == 1; }

    @Override public WorldTile approach(Player p, WorldObject o, int option) {
        return gate(o) && option == 1 ? Native950QuestDoors.approach(p, outside(o), inside(o)) : null;
    }

    /**
     * Inward only after the miniquest (wiki "Barbarian guard": he keeps out anybody who has not completed it); outward
     * always. APPROXIMATED: a refused player is answered by the guards' own conversation (the wiki shows no gate line).
     */
    @Override public void useObject(Player p, WorldObject o, int option) {
        if (!gate(o) || option != 1) return;
        verifyCacheBindings();
        WorldTile out = outside(o);
        boolean inward = p.matches(out);
        if (!inward || completed(p)) { Native950QuestDoors.pass(p, o, out, inside(o), null, null); return; }
        guardTalk(p, () -> p.matches(out) && !completed(p));
    }

    // ================================================================================================ cache
    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (!varbit() || variable() != VARBIT || started() != STARTED || completed() != COMPLETE || q.points != 0
                || !q.miniquest() || !q.skills.isEmpty())
            throw new IllegalStateException("Bar Crawl cache definition changed");
        if (!"Access to the Barbarian Outpost agility course".equals(q.text(7823)))
            throw new IllegalStateException("Bar Crawl reward text changed: " + q.text(7823));
        npc(GUARD, "Barbarian guard");
        Native950QBarCrawlBars.verify();
        if (!"Barcrawl card".equals(ItemDefinitions.getItemDefinitions(CARD).getName())
                || !"Read".equals(ItemDefinitions.getItemDefinitions(CARD).inventoryOptions[0]))
            throw new IllegalStateException("Barcrawl card changed");
        if (!"Coins".equals(ItemDefinitions.getItemDefinitions(COINS).getName())) throw new IllegalStateException("Coins changed");
        for (int id : new int[]{GATE_SOUTH, GATE_NORTH}) {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
            if (!"Gate".equals(d.name) || d.options == null || !"Open".equals(d.options[0])) throw new IllegalStateException("Outpost gate " + id + " changed");
        }
    }
    static void npc(int id, String name) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (!name.equals(d.name) || d.menuOptions == null || !TALK.equals(d.menuOptions[0])) throw new IllegalStateException("Bar Crawl NPC " + id + " changed: " + d.name);
    }
}
