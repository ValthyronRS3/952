package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;

import java.nio.charset.Charset;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * QUESTS100 foundation verification fixes, every one through real encrypted client inputs and real ticks, with one
 * test-only {@link Native950QuestBase} module ({@code Seam}, key 100 "A Soul's Bane", pinned):
 * <ol>
 *   <li>a familiar's hit obeys the quest damage hook (an immune quest NPC takes nothing from a spirit wolf);</li>
 *   <li>the legacy lethal path (applyHit -> Player.sendDeath) reaches onPlayerDeath once and ends a scene;</li>
 *   <li>an active easy-clue step at Doric is never shadowed: the chooser's "Talk about something else." completes it;</li>
 *   <li>Kili's Necromancy conversation stays reachable next to a module that claims his Talk-to;</li>
 *   <li>a bartender served across the Blue Moon Inn counter: a nearNpc-guarded conversation stays open, and a walked
 *       item-on-NPC reaches the module across the counter;</li>
 *   <li>XP-only and empty rewards are delivered (DELIVERED set, XP paid), kept owed while XP is locked, and claimed;</li>
 *   <li>a reward lamp outside 41350-41396 that the module lists (Imp Catcher's 39841) is routed for Rub; an unlisted one is not;</li>
 *   <li>a scene refuses interface buttons (the home-teleport button) and player options, but not the module's own interface;</li>
 *   <li>a scene drops every walk-then-interact clicked before it began - an NPC Talk-to (the scene begun between ticks
 *       and from the module's own afterMovement), a walked item-on-NPC, an object option, a ground Take and a bank
 *       booth's Bank - so the player stops where they stand and no owner runs mid-scene; after the scene the same
 *       clicks work; begin() stops a running skilling action (woodcutting);</li>
 *   <li>a scene retires the player's combat: an attack approach in progress stops where the scene began, and a creature
 *       that attacks the player during the scene is not answered by auto-retaliate.</li>
 * </ol>
 */
public final class Native950QuestSeamAcceptance {
    private static int checks, inputs;
    private static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }
    private static final Charset CP1252 = Charset.forName("windows-1252");

    static final int KEY = 100, DEFINITION = 36;
    static final int DORIC = 284, DORIC_ALT = 15946, KILI = 30308, BARTENDER = 733, GOBLIN = 12353, AUBURY = 5913;
    static final int IMP_LAMP = 39841, GRAND_TREE_LAMP = 42924, BEER = 1917, WOLF_POUCH = 12047, DORIC_CLUE = 2698, TEST_IFACE = 64010;
    static final int LADDER = 78071, BOOTH = 782, TREE = 54778, HATCHET = 1351;
    static final String PINS = "/native950/quest-seam-acceptance-950.properties";
    static final String SCENE_REFUSAL = "You cannot do that during this scene";
    static final Native950QuestRewards.Reward XP_ONLY = Native950QuestRewards.Reward.none().xp(Skills.MAGIC, 875);

    /** The test module: a small quest on A Soul's Bane's catalogue row (stages 0, 1, 5, 13). */
    static final class Seam extends Native950QuestBase {
        boolean claimDoric, claimKili, claimBar, claimAubury, immuneGoblin, sceneOnMove;
        int doricTalks, kiliTalks, barTalks, auburyTalks, uses, deaths, goblinHits, buttons;
        WorldTile usedFrom, sceneAt;
        Native950QuestRewards.Reward reward = XP_ONLY;
        Seam() { super(KEY, DEFINITION, "A Soul's Bane"); }

        @Override protected boolean legal(int stage, int flags) { return stage == 0 ? flags == 0 : (stage == 1 || stage == 5 || stage == 13) && flags >= 0 && flags <= 0xffff; }
        @Override protected List<String> journal(Player p, int stage, int flags) {
            return Collections.singletonList(stage >= 13 ? (Native950QuestRewards.owed(p, this) ? "The bartender is holding your reward." : "Rewards received.") : "In progress.");
        }
        @Override protected String owedLine(Player p) { return "Collect your reward from the bartender."; }
        @Override public synchronized void verifyCacheBindings() {
            Native950QuestPinFile.verify(PINS);
            name(DORIC, "Doric"); name(DORIC_ALT, "Doric"); name(KILI, "Kili"); name(BARTENDER, "Bartender"); name(GOBLIN, "Goblin"); name(AUBURY, "Aubury");
            item(IMP_LAMP, "Magic XP lamp"); item(GRAND_TREE_LAMP, "Agility XP lamp"); item(BEER, "Beer"); item(WOLF_POUCH, "Spirit wolf pouch"); item(DORIC_CLUE, "Clue scroll (easy)");
            object(LADDER, "Ladder"); object(BOOTH, "Bank booth"); object(TREE, "Tree"); item(HATCHET, "Bronze hatchet");
        }
        private static void object(int id, String expected) { if (!expected.equals(ObjectDefinitions.getObjectDefinitions(id).name)) throw new IllegalStateException("object " + id + " is not " + expected); }
        private static void name(int id, String expected) { if (!expected.equals(NPCDefinitions.getNPCDefinitions(id).name)) throw new IllegalStateException("NPC " + id + " is not " + expected); }
        private static void item(int id, String expected) { if (!expected.equals(ItemDefinitions.getItemDefinitions(id).getName())) throw new IllegalStateException("item " + id + " is not " + expected); }

        @Override public int[] npcIds() { return new int[]{DORIC, DORIC_ALT, KILI, BARTENDER, GOBLIN, AUBURY}; }
        @Override public int[] itemIds() { return new int[]{IMP_LAMP, BEER}; }

        @Override public boolean handlesNpc(Player p, NPC n, int option) {
            if (option != 1 || n == null) return false;
            int id = n.getId();
            return claimDoric && (id == DORIC || id == DORIC_ALT) || claimKili && id == KILI || claimBar && id == BARTENDER || claimAubury && id == AUBURY;
        }
        @Override public void interactNpc(Player p, NPC n, int option) {
            int id = n.getId();
            if (id == DORIC || id == DORIC_ALT) { doricTalks++; start(p, n, steps(say(DORIC, "This is the quest's conversation with Doric."))); return; }
            if (id == KILI) { kiliTalks++; start(p, n, steps(say(KILI, "This is the quest's conversation with Kili."))); return; }
            if (id == AUBURY) { auburyTalks++; start(p, n, steps(say(AUBURY, "This is the quest's whole conversation with Aubury."))); return; }
            barTalks++;
            start(p, n, bar(p, n));
        }
        private void start(Player p, NPC n, List<Step> steps) {
            p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps, () -> Native950QuestReach.nearNpc(p, n)));
        }
        private List<Step> bar(Player p, NPC n) {
            if (at(p, 5)) return steps(say(BARTENDER, "Here is what you are owed."),
                    act(() -> { Native950QuestRewards.complete(p, this, 5, 0, reward, () -> Native950QuestReach.nearNpc(p, n)); return steps(END); }));
            if (Native950QuestRewards.owed(p, this)) return steps(act(() -> Native950QuestRewards.claim(p, this, reward, () -> Native950QuestReach.nearNpc(p, n))
                    ? steps(say(BARTENDER, "There you go.")) : steps(say(BARTENDER, "Not yet, then."))));
            return steps(say(BARTENDER, "Heard you've been busy."), say(BARTENDER, "Second line across the counter."));
        }
        @Override public boolean acceptsItemOnNpc(Player p, NPC n, int itemId) { return itemId == BEER && (claimBar && n.getId() == BARTENDER || claimDoric && (n.getId() == DORIC || n.getId() == DORIC_ALT)); }
        /** An area trigger: the first tile change after {@code sceneOnMove} begins a narrated scene there. */
        @Override public void afterMovement(Player p, int fromX, int fromY, int fromPlane) {
            if (!sceneOnMove) return;
            sceneOnMove = false; sceneAt = new WorldTile(p); Native950QuestScene.begin(p, 30);
        }
        @Override public void useItemOnNpc(Player p, NPC n, int slot, int itemId) { uses++; usedFrom = new WorldTile(p); }
        @Override public int damage(Player p, NPC n, int requested, Hit.HitLook look) {
            if (n.getId() == GOBLIN && requested > 0 && familiarSource()) goblinHits++;
            return immuneGoblin && n.getId() == GOBLIN ? 0 : requested;
        }
        /** Test instrumentation only: this damage request came through Native950MeleeCombat.familiarStrike. */
        private static boolean familiarSource() {
            for (StackTraceElement e : new Throwable().getStackTrace()) if ("familiarStrike".equals(e.getMethodName())) return true;
            return false;
        }
        @Override public void onPlayerDeath(Player p) { deaths++; }
        @Override public boolean handleButton(Player p, Native950Actions.InterfaceAction a) { if (a.interfaceId() != TEST_IFACE) return false; buttons++; return true; }
    }

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        // The standing city NPCs the live launcher enables (the Blue Moon Inn bartender is a Varrock overlay row).
        System.setProperty(Native950Cities.OVERLAY_PROPERTY, "true"); System.setProperty(Native950Varrock.OVERLAY_PROPERTY, "true");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init(); com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(() -> { run(); return null; }).get(900, TimeUnit.SECONDS);
        System.out.println("PASS quest seam fixes: " + checks + " checks, " + inputs + " encrypted inputs (a familiar's hits obey the quest damage hook;"
                + " the applyHit lethal path reaches onPlayerDeath once and ends the scene; an active Doric clue step and Kili's Necromancy talk stay reachable"
                + " from the shared chooser; a bartender across the counter keeps a nearNpc-guarded conversation and takes a walked item-on-NPC;"
                + " XP-only and empty rewards are delivered, kept owed while XP-locked and claimed once; a listed out-of-range reward lamp is rubbed, an"
                + " unlisted one is not; a scene refuses the home-teleport button and player options but not the quest's own interface; a scene begun between"
                + " ticks or from the module's afterMovement drops a walked Talk-to and item-on-NPC, and one begun the tick of the click drops an object option,"
                + " a ground Take and a booth's Bank: the player stops where they stand, no owner runs mid-scene, and the same clicks work after it; begin() stops"
                + " a running woodcutting action;"
                + " a scene retires an attack approach in progress, and a creature attacking the player during it is not answered by auto-retaliate)");
        System.exit(0);
    }

    private static void run() throws Exception {
        Seam seam = new Seam();
        seam.verifyCacheBindings();
        check(true, "the seam module's ids are verified by name and pinned");
        Native950QuestRegistry.registerTestModule(seam);
        try {
            familiar(seam);
            combatScene();
            questInputs(seam);
        } finally {
            Native950QuestRegistry.unregisterTestModule(seam);
        }
    }

    // ================================================================= 1: familiar

    private static void familiar(Seam seam) {
        try (FamiliarFixture f = new FamiliarFixture()) {
            NPC familiar = f.summon(WOLF_POUCH); NPC goblin = f.target(GOBLIN);
            f.place(familiar, goblin); f.publish();
            seam.immuneGoblin = true;
            f.attack(goblin); inputs++;
            int hp = goblin.getHitpoints();
            for (int i = 0; i < 200 && seam.goblinHits < 2; i++) f.step();
            check(seam.goblinHits >= 2 && goblin.getHitpoints() == hp && !goblin.isDead(),
                    "a quest makes the goblin immune: the spirit wolf's hits reach Native950QuestHooks.damage (" + seam.goblinHits + " hits) and land as 0");
            seam.immuneGoblin = false;
            for (int i = 0; i < 120 && goblin.getHitpoints() == hp && !goblin.isDead(); i++) f.step();
            check(goblin.getHitpoints() < hp || goblin.isDead(), "the same familiar hits land once the quest allows damage (hp " + hp + " -> " + goblin.getHitpoints() + ")");
            Native950Familiars.clear(f.p);
        }
    }

    // ================================================================= 2-8: one quest fixture

    private static void questInputs(Seam seam) throws Exception {
        Native950QuestTestFixture f = new Native950QuestTestFixture("qseam", new WorldTile(3222, 3230, 0));
        List<NPC> placed = new ArrayList<>();
        try {
            Player p = f.player;

            // ---- 2: the legacy lethal path ends the scene and reaches onPlayerDeath once ------------------------------------
            Native950QuestScene.begin(p, 100);
            p.applyHit(new Hit(p, p.getHitpoints(), Hit.HitLook.REGULAR_DAMAGE));
            for (int i = 0; i < 12 && seam.deaths == 0; i++) f.run(1);
            check(seam.deaths == 1 && !Native950QuestScene.active(p), "applyHit -> Player.sendDeath -> Native950Death.commit runs onPlayerDeath and ends the narrated scene");
            for (int i = 0; i < 10; i++) { f.run(1); p.unlock(); }
            check(seam.deaths == 1, "onPlayerDeath runs once per death");
            p.setHitpoints(p.getMaxHitpoints());

            // ---- 8: a scene refuses interface buttons and player options, but not the quest's own interface -----------------
            f.move(3222, 3230, 0);
            Native950QuestScene.begin(p, 30);
            int refusals = count(f, SCENE_REFUSAL);
            f.button(1465, 34, 1, -1, -1); inputs++; f.run(3);
            check(count(f, SCENE_REFUSAL) == refusals + 1 && !f.opened(1477, 736, 1092) && p.matches(new WorldTile(3222, 3230, 0)),
                    "during a scene the home-teleport button (1465:34) is refused: no lodestone network, the player stays put");
            playerOption(f, 2); inputs++;
            check(count(f, SCENE_REFUSAL) == refusals + 2, "during a scene a player option is refused");
            f.button(TEST_IFACE, 7, 1, -1, -1); inputs++;
            check(seam.buttons == 1 && count(f, SCENE_REFUSAL) == refusals + 2, "the quest's own interface still answers during its scene");
            Native950QuestScene.end(p);
            f.button(1465, 34, 1, -1, -1); inputs++; f.run(1);
            check(count(f, SCENE_REFUSAL) == refusals + 2, "after the scene the same button is not refused by the scene gate");
            f.closeModal(); inputs++;

            // ---- 7: reward lamps outside the standard range ----------------------------------------------------------------
            f.clearInventory(); f.give(IMP_LAMP, 1); f.give(GRAND_TREE_LAMP, 1); f.run(2);
            double magic = f.xp(Skills.MAGIC), agility = f.xp(Skills.AGILITY);
            f.itemOption(f.slot(IMP_LAMP), 1); inputs++; f.run(1);
            check(f.amount(IMP_LAMP) == 0 && f.xp(Skills.MAGIC) == magic + 875 && f.said("The lamp grants you 875 Magic XP."),
                    "Rub on Imp Catcher's Magic XP lamp (39841, listed in the module's itemIds) grants its cache XP (param 58 = 8750) in its fixed skill (4242 = Magic)");
            f.itemOption(f.slot(GRAND_TREE_LAMP), 1); inputs++; f.run(1);
            check(f.amount(GRAND_TREE_LAMP) == 1 && f.xp(Skills.AGILITY) == agility, "a reward lamp no registered module lists (42924) is not routed by the quest lamps");
            f.clearInventory();

            // ---- 3: an active easy-clue step at Doric is not shadowed by a module --------------------------------------------
            Native950Clues.Step step = Native950Clues.STEPS[1];
            check(step.target == DORIC, "easy clue step 1 is Doric's");
            World.getRegion(step.tile().getRegionId(), true);
            Native950Clues.populateRegion(step.tile().getRegionId());
            NPC doric = null;
            for (NPC n : World.getNPCs()) if (n != null && !n.hasFinished() && n.getId() == DORIC && n.withinDistance(step.tile(), 8)) doric = n;
            check(doric != null, "Doric stands at his clue anchor");
            placed.add(doric);
            f.move(2959, 3437, 0);
            f.give(Native950Clues.SEALED, 1); f.run(1);
            check(Native950Clues.start(p, f.slot(Native950Clues.SEALED), bound -> bound == Native950Clues.STEPS.length ? 1 : 0), "an easy trail starts at the Doric step");
            Native950Clues.State before = Native950Clues.read(p);
            check(before.index == 1 && before.done == 0 && f.amount(DORIC_CLUE) == 1, "the Doric clue is held");
            seam.claimDoric = true;
            f.talk(doric); inputs++;
            List<String> labels = Arrays.asList(menu(f));
            check(f.dialogue() == 1188 && labels.equals(Arrays.asList("A Soul's Bane", Native950QuestHooks.ORDINARY_TOPIC)) && seam.doricTalks == 0,
                    "a module claiming Doric while his clue step is active: the chooser offers the quest and the router's own owner, got " + labels);
            f.choose(2); inputs++; f.run(2);
            Native950Clues.State after = Native950Clues.read(p);
            check(after.done == 1 && f.amount(DORIC_CLUE) == 0 && seam.doricTalks == 0, "\"Talk about something else.\" completes the clue step (done " + before.done + " -> " + after.done + ")");
            f.input.walking();
            f.talk(doric); inputs++;
            check(seam.doricTalks == 1 && f.dialogue() == 1184, "with no clue step at Doric, the module's conversation runs directly");
            f.input.walking();
            seam.claimDoric = false;

            // ---- 4: Kili's Necromancy conversation next to a module ---------------------------------------------------------
            int um = Native950Necromancy.spawnPopulation();
            NPC kili = null;
            for (NPC n : World.getNPCs()) if (n != null && !n.hasFinished() && n.getId() == KILI) kili = n;
            check(um > 0 && kili != null && Native950Necromancy.handlesNpc(kili, 1), "Kili is placed and Necromancy owns his Talk to");
            try {
                seam.claimKili = true;
                f.talk(kili); inputs++;
                labels = Arrays.asList(menu(f));
                check(f.dialogue() == 1188 && labels.equals(Arrays.asList("A Soul's Bane", Native950QuestHooks.ORDINARY_TOPIC)), "Kili: one chooser, the quest then the ordinary entry, got " + labels);
                f.choose(2); inputs++; f.run(2);
                check(f.said("Kili: bring me your Death Skull gear") && seam.kiliTalks == 0, "the ordinary entry re-dispatches to Necromancy's own Kili conversation");
                f.talk(kili); inputs++; f.choose(1); inputs++;
                check(seam.kiliTalks == 1 && f.dialogue() == 1184, "the quest's entry runs the module's conversation");
                f.input.walking();
            } finally {
                seam.claimKili = false;
                Native950Necromancy.clearPopulation();
            }

            // ---- 9: a scene drops every walk-then-interact clicked before it began ------------------------------------------
            scenePendingApproaches(f, seam, doric);

            // ---- 5: across the Blue Moon Inn counter ------------------------------------------------------------------------
            WorldTile bar = new WorldTile(3226, 3399, 0), across = new WorldTile(3221, 3399, 0);
            World.getRegion(bar.getRegionId(), true);
            Native950CityPopulations.populateRegion(bar.getRegionId());
            NPC bartender = null;
            for (NPC n : World.getNPCs()) if (n != null && !n.hasFinished() && n.getId() == BARTENDER && n.withinDistance(bar, 3)) bartender = n;
            check(bartender != null, "the Blue Moon Inn bartender stands behind his counter");
            placed.add(bartender);
            seam.claimBar = true;
            f.move(across.getX(), across.getY(), 0);
            talkAcross(f, bartender);
            check(seam.barTalks == 1 && f.dialogue() == 1184 && Native950QuestReach.nearNpc(p, bartender) && !Native950QuestReach.touchingNpc(p, bartender),
                    "the router serves the bartender across the counter and the nearNpc-guarded conversation opens there (" + p.getX() + "," + p.getY() + ")");
            f.cont(); inputs++; f.run(1);
            check(f.dialogue() == 1184 && p.getDialogueManager().hasDialogue(), "the guard holds across the counter: the second page is shown");
            f.cont(); inputs++; f.run(1);
            f.move(across.getX(), across.getY(), 0); f.give(BEER, 1); f.run(3);
            int usesBefore = seam.uses; // part 9 used the beer on Doric
            f.useItemOnNpc(BEER, bartender); inputs++;
            for (int i = 0; i < 12 && seam.uses == usesBefore; i++) f.run(1);
            check(seam.uses == usesBefore + 1 && !f.said("You cannot reach that NPC") && Native950NpcReach.acrossCounter(seam.usedFrom.getPlane(), seam.usedFrom.getX(), seam.usedFrom.getY(), 1, bartender.getX(), bartender.getY(), bartender.getSize()),
                    "a walked item-on-NPC reaches the module across the counter (" + seam.usedFrom + ")");
            f.clearInventory();
            // a transcript owner (DialogueClaims' deny-listed Talk-to) is the ordinary conversation, not a shadowed owner:
            // a module with no topic still owns the whole conversation
            NPC aubury = null;
            for (NPC n : World.getNPCs()) if (n != null && !n.hasFinished() && n.getId() == AUBURY && n.withinDistance(bar, 40)) aubury = n;
            check(aubury != null && Native950DialogueClaims.handles(aubury, 1), "Aubury stands in his shop and DialogueClaims owns his Talk to");
            placed.add(aubury);
            seam.claimAubury = true;
            f.talk(aubury); inputs++;
            check(seam.auburyTalks == 1 && f.dialogue() == 1184, "a module with no topic at a transcript-owned NPC runs directly (no chooser)");
            f.input.walking(); seam.claimAubury = false;
            f.approachAcross(bartender);
            check(Native950NpcReach.canInteract(p, bartender) && !Native950QuestReach.touchingNpc(p, bartender), "the fixture's approachAcross stands across the counter, where the router serves the bartender");
            f.npcClick(bartender, 1); inputs++; f.run(1);
            check(f.dialogue() == 1188 || f.dialogue() == 1184, "a Talk-to from across the counter opens the conversation without a walk");
            f.input.walking();

            // ---- 6: XP-only and empty rewards --------------------------------------------------------------------------------
            Native950QuestProgress.set(p, KEY, 5, 0);
            double magicBefore = f.xp(Skills.MAGIC);
            f.move(across.getX(), across.getY(), 0); f.frames.clear();
            talkAcross(f, bartender); through(f);
            check(seam.stage(p) == 13 && Native950QuestRewards.delivered(p, seam) && f.xp(Skills.MAGIC) == magicBefore + 875 && !f.said("enough room"),
                    "an XP-only reward is delivered in the completing exchange (flags " + seam.flags(p) + ", Magic +" + (f.xp(Skills.MAGIC) - magicBefore) + ")");
            check(Native950QuestCompletion.isOpen(p), "the completion pipeline ran"); f.button(859, 44, 1, -1, -1); inputs++;

            Native950QuestProgress.set(p, KEY, 5, 0); p.setXpLocked(true); magicBefore = f.xp(Skills.MAGIC);
            f.move(across.getX(), across.getY(), 0); f.frames.clear();
            talkAcross(f, bartender); through(f);
            check(seam.stage(p) == 13 && Native950QuestRewards.owed(p, seam) && f.xp(Skills.MAGIC) == magicBefore && f.said("Your experience is locked"),
                    "XP locked: the completed stage is committed and the XP reward owed");
            f.button(859, 44, 1, -1, -1); inputs++;
            p.setXpLocked(false);
            f.move(across.getX(), across.getY(), 0);
            talkAcross(f, bartender); through(f);
            check(Native950QuestRewards.delivered(p, seam) && f.xp(Skills.MAGIC) == magicBefore + 875 && !f.said("free backpack space") && !f.said("cannot collect your reward"),
                    "unlocked: the claim pays the owed XP-only reward and sets DELIVERED");
            f.input.walking();
            talkAcross(f, bartender); through(f); f.input.walking();
            check(f.xp(Skills.MAGIC) == magicBefore + 875, "a second talk pays nothing");

            Native950QuestProgress.set(p, KEY, 5, 0); seam.reward = Native950QuestRewards.Reward.none();
            f.move(across.getX(), across.getY(), 0); f.frames.clear();
            talkAcross(f, bartender);
            Native950QuestScene.begin(p, 30); // the completing conversation runs inside a narrated scene
            int sceneRefusals = count(f, SCENE_REFUSAL);
            through(f);
            check(seam.stage(p) == 13 && Native950QuestRewards.delivered(p, seam) && !Native950QuestRewards.owed(p, seam), "an empty reward (Reward.none()) completes delivered, never owed");
            check(Native950QuestCompletion.isOpen(p), "the completion scroll opens inside the scene");
            f.button(859, 44, 1, -1, -1); inputs++;
            check(!Native950QuestCompletion.isOpen(p) && count(f, SCENE_REFUSAL) == sceneRefusals, "the scene lets the completion scroll's Continue through");
            Native950QuestScene.end(p);
            Native950QuestProgress.clear(p, KEY);
        } finally {
            f.close();
            for (NPC n : placed) { Native950World.getInstance().removeAuthoredNpc(n); if (World.containsNPC(n)) World.removeNative950Npc(n); }
        }
    }

    // ================================================================= 9: a scene and the router's pending approaches

    /**
     * Every walk-then-interact the router holds (NPC, item-on-NPC, object, ground item, bank booth) is dropped by a scene
     * that begins before it is dispatched: the player stops where they stand and no owner runs mid-scene. The walked
     * cases begin the scene one tick into the walk (between ticks, and from the module's own afterMovement on the first
     * step); the in-reach cases begin it right after the click, before the router's next tick (a timed quest step). Each
     * case ends with the same click working after the scene, so the refusal is the scene's and not the fixture's.
     */
    private static void scenePendingApproaches(Native950QuestTestFixture f, Seam seam, NPC doric) {
        Player p = f.player;
        WorldTile start = new WorldTile(2953, 3439, 0);
        check(doric.getX() == 2959 && doric.getY() == 3439 && World.isFloorFree(0, start.getX(), start.getY(), 1), "Doric stands at 2959,3439 and 2953,3439 (six tiles west) is free floor");
        seam.claimDoric = true;
        try {
            // a) a walked Talk-to, the scene begun between ticks (the recheck probe's case)
            f.move(start.getX(), start.getY(), 0); f.frames.clear();
            int talks = seam.doricTalks;
            f.npcClick(doric, 1); inputs++; f.run(1);
            WorldTile at = new WorldTile(p);
            check(!at.matches(start) && seam.doricTalks == talks, "the router is walking the player to Doric (" + at.getX() + "," + at.getY() + ")");
            Native950QuestScene.begin(p, 30);
            f.run(10);
            check(p.matches(at) && seam.doricTalks == talks && !p.getDialogueManager().hasDialogue() && Native950QuestScene.active(p),
                    "a scene begun one tick into a walked Talk-to: the player stays at " + at.getX() + "," + at.getY() + " (now " + p.getX() + "," + p.getY() + ") and the module's conversation never runs (talks " + (seam.doricTalks - talks) + ")");
            Native950QuestScene.end(p); f.run(3);
            check(p.matches(at) && seam.doricTalks == talks, "the dropped approach does not resume when the scene ends");
            f.npcClick(doric, 1); inputs++;
            for (int i = 0; i < 10 && seam.doricTalks == talks; i++) f.run(1);
            check(seam.doricTalks == talks + 1, "after the scene the same Talk-to walks and runs the module's conversation");
            f.input.walking();

            // b) the scene begun by the module's own afterMovement on the walk's first step (an area trigger)
            f.move(start.getX(), start.getY(), 0); f.frames.clear();
            talks = seam.doricTalks; seam.sceneAt = null; seam.sceneOnMove = true;
            f.npcClick(doric, 1); inputs++; f.run(10);
            check(seam.sceneAt != null && !seam.sceneAt.matches(start) && p.matches(seam.sceneAt) && seam.doricTalks == talks && Native950QuestScene.active(p),
                    "a scene the module's afterMovement begins on the first step (" + seam.sceneAt + ") holds the player there (now " + p.getX() + "," + p.getY() + ") and the Talk-to never runs");
            seam.sceneOnMove = false; Native950QuestScene.end(p);

            // c) a walked item-on-NPC, the scene begun between ticks
            f.clearInventory(); f.give(BEER, 1); f.move(start.getX(), start.getY(), 0); f.run(3); f.frames.clear();
            int uses = seam.uses;
            f.useItemOnNpc(BEER, doric); inputs++;
            for (int i = 0; i < 3 && p.matches(start); i++) f.run(1); // the walked item-on-NPC routes on the router's next tick
            at = new WorldTile(p);
            check(!at.matches(start) && seam.uses == uses, "the router is walking the player to use the beer on Doric " + f.messages());
            Native950QuestScene.begin(p, 30); f.run(10);
            check(p.matches(at) && seam.uses == uses && f.amount(BEER) == 1, "a scene begun during a walked item-on-NPC: the player stays put and useItemOnNpc never runs");
            Native950QuestScene.end(p);
            f.useItemOnNpc(BEER, doric); inputs++;
            for (int i = 0; i < 10 && seam.uses == uses; i++) f.run(1);
            check(seam.uses == uses + 1, "after the scene the same item-on-NPC reaches the module");
            f.input.walking(); f.clearInventory();
        } finally {
            seam.claimDoric = false; seam.sceneOnMove = false; Native950QuestScene.end(p);
        }

        // d) an object option clicked in reach, the scene begun before the router's next tick: the ladder is not climbed
        WorldObject ladder = objectAt(LADDER, 2961, 3440);
        check(ladder != null && "Climb up".equals(ladder.getDefinitions().options[0]), "ladder 78071 (Climb up) stands at 2961,3440");
        f.approach(ladder); f.frames.clear();
        WorldTile at = new WorldTile(p);
        f.objectClick(ladder, 1, LADDER); inputs++;
        Native950QuestScene.begin(p, 30);
        f.run(5);
        check(p.getPlane() == 0 && p.matches(at) && !f.said("cannot reach"), "Climb up clicked in reach the tick a scene begins: the ladder owner never runs (plane " + p.getPlane() + ")");
        Native950QuestScene.end(p); f.run(2);
        check(p.getPlane() == 0, "the dropped object option does not resume when the scene ends");
        f.objectClick(ladder, 1, LADDER); inputs++; f.run(5);
        check(p.getPlane() == 1, "after the scene the same Climb up climbs the ladder (plane " + p.getPlane() + ")");

        // g) a skilling action already running when the scene begins: begin() stops it where the player stands
        f.clearInventory(); f.give(HATCHET, 1); f.level(Skills.WOODCUTTING, 1);
        WorldObject tree = objectAt(TREE, 2965, 3447);
        check(tree != null && "Chop down".equals(tree.getDefinitions().options[0]), "tree 54778 (Chop down) stands at 2965,3447");
        f.approach(tree); f.run(2); f.frames.clear();
        f.objectClick(tree, 1, TREE); inputs++;
        for (int i = 0; i < 5 && !p.getActionManager().hasSkillWorking(); i++) f.run(1);
        check(p.getActionManager().hasSkillWorking(), "an encrypted Chop down starts woodcutting (" + f.messages() + ")");
        at = new WorldTile(p);
        double woodcutting = f.xp(Skills.WOODCUTTING);
        Native950QuestScene.begin(p, 30);
        check(!p.getActionManager().hasSkillWorking(), "begin() stops the woodcutting action");
        f.run(10);
        check(!p.getActionManager().hasSkillWorking() && f.xp(Skills.WOODCUTTING) == woodcutting && p.matches(at), "no woodcutting XP and no movement during the scene");
        Native950QuestScene.end(p); f.clearInventory();

        // e) a ground Take clicked on the player's own tile, the scene begun before the router's next tick
        f.move(2953, 3439, 0); f.clearInventory();
        WorldTile tile = new WorldTile(p);
        FloorItem beer = Native950QuestGroundItems.spawnPrivate(p, BEER, 1, tile);
        check(beer != null, "a private beer lies on the player's tile");
        take(f, beer); inputs++;
        Native950QuestScene.begin(p, 30);
        f.run(3);
        check(f.amount(BEER) == 0 && Native950QuestGroundItems.lying(p, BEER, tile) != null, "a Take clicked the tick a scene begins is dropped: the beer stays on the ground");
        Native950QuestScene.end(p); f.run(2);
        check(f.amount(BEER) == 0, "the dropped Take does not resume when the scene ends");
        take(f, beer); inputs++; f.run(2);
        check(f.amount(BEER) == 1 && Native950QuestGroundItems.lying(p, BEER, tile) == null, "after the scene the same Take picks the beer up");
        f.clearInventory();

        // f) a bank booth's Bank clicked at its front, the scene begun before the router's next tick
        World.getRegion(new WorldTile(3181, 3444, 0).getRegionId(), true);
        WorldObject booth = objectAt(BOOTH, 3181, 3444);
        check(booth != null && Native950Bankers.objectService(booth, 2) == Native950Bankers.Service.BANK, "bank booth 782 stands at 3181,3444 and its option 2 is Bank");
        p.getBank().bankTabs = new Item[][]{new Item[0]}; p.getBank().setCurrentTab(0);
        f.move(3182, 3444, 0); f.frames.clear();
        f.objectClick(booth, 2, BOOTH); inputs++;
        Native950QuestScene.begin(p, 30);
        f.run(3);
        check(!f.input.snapshot().bankOpen && !f.said("Bank opened") && !f.said("cannot reach"), "Bank clicked at the booth the tick a scene begins: no bank opens mid-scene");
        Native950QuestScene.end(p); f.run(2);
        check(!f.input.snapshot().bankOpen, "the dropped booth approach does not resume when the scene ends");
        f.objectClick(booth, 2, BOOTH); inputs++; f.run(3);
        check(f.input.snapshot().bankOpen, "after the scene the same Bank opens the bank");
        f.closeModal(); inputs++; f.run(1);
        check(!f.input.snapshot().bankOpen, "the bank closes");
    }
    private static WorldObject objectAt(int id, int x, int y) {
        for (int type = 0; type <= 22; type++) {
            WorldObject object = World.getObjectWithType(new WorldTile(x, y, 0), type);
            if (object != null && object.getId() == id) return object;
        }
        return null;
    }
    /** Ground-item Take (opcode 22), as the fixture's pickup sends it, without running ticks. */
    private static void take(Native950QuestTestFixture f, FloorItem floor) {
        Native950GroundItemsView ground = new Native950GroundItemsView(Thread.currentThread(), packet -> f.channel.write(packet));
        f.input.attachGroundItems(ground); ground.refresh(f.player); f.drain();
        ByteBuf b = Unpooled.buffer(9); b.writeByte((22 + f.clientCipher.getAsInt()) & 255); b.writeByte(128);
        b.writeShort(floor.getTile().getX()); b.writeShort(floor.getTile().getY()); b.writeMedium(floor.getId()); f.send(b);
    }

    // ================================================================= 10: a scene retires the player's combat

    private static void combatScene() {
        try (FamiliarFixture f = new FamiliarFixture()) {
            NPC goblin = f.target(GOBLIN);
            int size = Math.max(1, goblin.getSize());
            WorldTile start = null;
            for (int d = 4; d <= 7 && start == null; d++) {
                int x = goblin.getX() + size - 1 + d;
                boolean clear = true;
                for (int s = 1; s <= d; s++) clear &= World.isFloorFree(0, goblin.getX() + size - 1 + s, goblin.getY(), 1);
                if (clear) start = new WorldTile(x, goblin.getY(), 0);
            }
            check(start != null, "a straight clear line east of the goblin");
            f.p.setLocation(start); World.updateEntityRegion(f.p); f.p.resetMasks(); f.publish();
            f.attack(goblin); inputs++;
            f.step();
            WorldTile at = new WorldTile(f.p);
            check(!at.matches(start) && f.combat.engagedTarget(f.p) == goblin, "an encrypted Attack from " + (at.getX() - goblin.getX()) + " tiles: the player walks to the goblin");
            Native950QuestScene.begin(f.p, 30);
            for (int i = 0; i < 10; i++) f.step();
            check(f.p.matches(at) && f.combat.engagedTarget(f.p) == null && Native950QuestScene.active(f.p),
                    "a scene retires the attack in progress: the player stays at " + at.getX() + "," + at.getY() + " (now " + f.p.getX() + "," + f.p.getY() + ")");
            // a creature that attacks the player during the scene is not answered by auto-retaliate
            check(f.p.getCombatDefinitions().isAutoRetaliate() && f.combat.provoke(f.p, goblin) == null, "auto-retaliate is on and the goblin is provoked during the scene");
            int swings = 0;
            for (int i = 0; i < 20 && swings < 2; i++) { f.step(); if (goblin.getNextAnimation() != null) swings++; }
            check(swings >= 2 && f.combat.engagedTarget(f.p) == null && f.p.matches(at),
                    "the goblin swings at the player during the scene (" + swings + " swings) and the player neither auto-retaliates nor moves");
            Native950QuestScene.end(f.p);
            for (int i = 0; i < 20 && f.combat.engagedTarget(f.p) == null; i++) f.step();
            check(f.combat.engagedTarget(f.p) == goblin, "after the scene the next swing is answered by auto-retaliate");
        }
    }

    /** Encrypted Talk-to from where the player stands; the router walks; the chooser (shared with Vampyre Slayer) picks the quest. */
    private static void talkAcross(Native950QuestTestFixture f, NPC bartender) {
        f.input.walking(); f.sync();
        f.npcClick(bartender, 1); inputs++;
        for (int i = 0; i < 10 && f.dialogue() != 1188 && f.dialogue() != 1184; i++) f.run(1);
        if (f.dialogue() == 1188) {
            List<String> labels = Arrays.asList(menu(f));
            int row = labels.indexOf("A Soul's Bane") + 1;
            check(row > 0, "the bartender's chooser lists the quest: " + labels);
            f.choose(row); inputs++;
        }
    }
    private static void through(Native950QuestTestFixture f) {
        for (int pages = 0; pages < 10 && f.player.getDialogueManager().hasDialogue() && (f.dialogue() == 1184 || f.dialogue() == 1191 || f.dialogue() == 1186); pages++) { f.cont(); inputs++; }
        f.run(1);
    }
    private static int count(Native950QuestTestFixture f, String text) { int n = 0; for (String m : f.messages()) if (m.contains(text)) n++; return n; }
    /** Player option 1 (client opcode 20): index little-endian, modifier + 128. */
    private static void playerOption(Native950QuestTestFixture f, int index) {
        ByteBuf b = Unpooled.buffer(4); b.writeByte((20 + f.clientCipher.getAsInt()) & 255); b.writeByte(index & 255); b.writeByte(index >>> 8); b.writeByte(128); f.send(b);
    }
    /** The latest option menu's labels (RUNCLIENTSCRIPT 5589 {count, title, labels...}). */
    private static String[] menu(Native950QuestTestFixture f) {
        String[] out = new String[0];
        for (Native950QuestTestFixture.Frame fr : f.frames) {
            byte[] b = fr.body;
            if (fr.kind == ServerPacket.RUNCLIENTSCRIPT && b.length >= 5 && Native950QuestTestFixture.be(b, b.length - 4) == 5589) {
                Object[] args = scriptArgs(b); int count = (Integer) args[0]; out = new String[count];
                for (int i = 0; i < count; i++) out[i] = (String) args[2 + i];
            }
        }
        return out;
    }
    private static Object[] scriptArgs(byte[] b) {
        int n = 0; while (b[n] != 0) n++; Object[] args = new Object[n]; int at = n + 1;
        for (int i = n - 1; i >= 0; i--) {
            if (b[i] == 's') { int e = at; while (b[e] != 0) e++; args[i] = new String(b, at, e - at, CP1252); at = e + 1; }
            else if (b[i] == 'l') at += 8; else { args[i] = Native950QuestTestFixture.be(b, at); at += 4; }
        }
        return args;
    }

    // ================================================================= the familiar fixture (after Native950FamiliarCombatAcceptance)

    private static final class FamiliarFixture implements AutoCloseable {
        final int[] in = {9, 5, 1, 7}, out = {59, 55, 51, 57};
        final Native950Isaac client = new Native950Isaac(in), server = new Native950Isaac(out);
        final Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(in), new Native950Isaac(out), Thread.currentThread());
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final Player p; final Native950Interactions input; final Native950NpcView view = new Native950NpcView(null, null);
        final Native950MeleeCombat combat; NPC target; int roll;
        FamiliarFixture() {
            p = Player.createNative950("qseamfam", new WorldTile(3259, 3235, 0), channel);
            p.setActive(true); p.setRunning(false); Native950World.installVarpSink(p);
            World.addNative950Player(p, 1); World.updateEntityRegion(p); p.loadMapRegions(); p.setClientHasLoadedMapRegion();
            for (int skill : new int[]{Skills.SUMMONING, Skills.HITPOINTS}) { p.getSkills().setXpWithoutRefresh(skill, Skills.getXPForLevel(skill, 99)); p.getSkills().setLevelWithoutRefresh(skill, 99); }
            p.setHitpoints(p.getMaxHitpoints()); p.addFoodDelay(1000000);
            Native950ItemCatalog items = new Native950ItemCatalog(Collections.emptyList()).withLegacyDrops();
            Native950Content.BankUi bank = new Native950Content.BankUi(517, 201, 15, 317, 39, new int[11], new int[11], Collections.emptyList(), Collections.emptyList());
            input = new Native950Interactions(p, channel, new Native950Content(items, bank), null, view); input.bootstrap();
            // The player's own swings roll 0 damage, so every positive hit on the target is the familiar's; the familiar's
            // (hit, damage) roll pairs are (0, 1): always accurate, full cache damage.
            combat = new Native950MeleeCombat(Thread.currentThread(), new Native950MeleeCombat.Rolls() {
                public boolean accurate(long a, long b) { return true; } public int damage(int max) { return 0; }
                public double unit() { return (roll++ & 1) == 0 ? 0 : 1; }
            }); combat.attach(p); drain(); clearMasks();
        }
        NPC summon(int pouch) {
            p.resetWalkSteps(); p.resetMasks(); p.getSkills().restoreSummoning(); p.getInventory().items.set(0, new Item(pouch));
            input.afterMovement(); drain(); input.beginTick();
            int hash = (1473 << 16) | 5; ByteBuf b = Unpooled.buffer(); b.writeByte((18 + client.getAsInt()) & 255).writeMedium(pouch);
            b.writeByte(hash >>> 16).writeByte(hash >>> 24).writeByte(hash).writeByte(hash >>> 8).writeShort(0); send(b); inputs++;
            NPC familiar = Native950Familiars.current(p); check(familiar != null, "the encrypted Summon calls the spirit wolf"); publish(); return familiar;
        }
        NPC target(int id) {
            Native950NpcCombatProfile profile = Native950NpcCombatCatalog.fromRunningCache(id); check(profile != null, "combat profile of " + id);
            WorldTile home = null;
            for (int radius = 0; radius <= 12 && home == null; radius++) for (int dx = -radius; dx <= radius && home == null; dx++) for (int dy = -radius; dy <= radius; dy++) {
                int x = 3258 + dx, y = 3235 + dy;
                if (Native950MeleeReach.clearFootprint(new WorldTile(x, y, 0), profile.size) && Native950MeleeReach.clearFootprint(new WorldTile(x + profile.size, y, 0), 1)) { home = new WorldTile(x, y, 0); break; }
            }
            check(home != null, "a clear tile for the goblin"); p.setLocation(new WorldTile(home.getX() + profile.size, home.getY(), 0)); World.updateEntityRegion(p); p.resetMasks();
            target = NPC.createNative950(id, home, profile.size); World.addNative950Npc(target); World.updateEntityRegion(target); combat.register(target);
            publish(); return target;
        }
        void place(NPC familiar, NPC opponent) {
            for (int dx = -7; dx <= 7; dx++) for (int dy = -7; dy <= 7; dy++) {
                int x = opponent.getX() + dx, y = opponent.getY() + dy; if (!World.isFloorFree(0, x, y, familiar.getSize())) continue;
                if (x <= p.getX() && x + familiar.getSize() > p.getX() && y <= p.getY() && y + familiar.getSize() > p.getY()) continue;
                familiar.setLocation(new WorldTile(x, y, 0)); World.updateEntityRegion(familiar); familiar.resetMasks(); familiar.resetWalkSteps();
                if (Math.max(Math.abs(dx), Math.abs(dy)) >= 4 && Native950FamiliarCombat.reach(familiar, opponent, 1)) return;
            }
            throw new AssertionError("No clear familiar position");
        }
        void attack(NPC npc) { input.beginTick(); ByteBuf b = Unpooled.buffer(); b.writeByte((92 + client.getAsInt()) & 255).writeByte(0).writeByte(npc.getIndex() >>> 8).writeByte(npc.getIndex() + 128); send(b); }
        void send(ByteBuf b) { channel.writeInbound(b); channel.runPendingTasks(); check(transport.drainActions(a -> input.handle(a)) == 1, "one encrypted action reaches the router"); drain(); }
        void step() {
            p.setHitpoints(p.getMaxHitpoints());
            clearMasks(); input.beginTick(); combat.beforeMovement(); p.processMovement(); Native950Familiars.tick(p);
            if (target != null) target.processNative950Movement(); NPC familiar = Native950Familiars.current(p); if (familiar != null) familiar.processNative950Movement();
            combat.afterMovement(); input.afterMovement(); publish();
        }
        void publish() { view.synchronize(p, channel, 15, false); drain(); }
        void clearMasks() { p.resetMasks(); if (target != null) target.resetMasks(); NPC familiar = Native950Familiars.current(p); if (familiar != null) familiar.resetMasks(); }
        void drain() {
            channel.flush(); channel.runPendingTasks(); Object message;
            while ((message = channel.readOutbound()) != null) try {
                ByteBuf b = (ByteBuf) message;
                while (b.isReadable()) {
                    int opcode = (b.readUnsignedByte() - server.getAsInt()) & 255; if (opcode >= 128) opcode = ((opcode - 128) << 8) | ((b.readUnsignedByte() - server.getAsInt()) & 255);
                    ServerPacket type = null; for (ServerPacket t : ServerPacket.values()) if (t.opcode() == opcode) { type = t; break; }
                    if (type == null) throw new AssertionError("Unrecognized 950 opcode " + opcode);
                    int n = type.size(); if (n == -1) n = b.readUnsignedByte(); else if (n == -2) n = b.readUnsignedShort(); b.skipBytes(n);
                }
            } finally { ReferenceCountUtil.release(message); }
        }
        public void close() {
            p.getControlerManager().forceStop(); combat.stop(p);
            if (target != null) { World.removeNative950Npc(target); target = null; }
            Native950Familiars.clear(p); combat.clear(); input.close(); view.close(); World.removeNative950Player(p); channel.finishAndReleaseAll();
        }
    }
}
