package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Hit;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Demon Slayer (catalogue key 2, quest definition 51): RS3 wiki "Demon Slayer", "Demon Slayer/Quick guide" and
 * "Transcript:Demon Slayer" (the 2014 rework: Gideon Bede, the Silverlight trials, Denath and Delrith), read 23 Sep 2026.
 *
 * <p><b>Stages</b> are varbit 17841's own values (cache var row {1, 9}). The multi-NPC 19501 (Gideon in the church) is drawn
 * at 0-5 and 8-9 and hidden at 6-7, the multiloc 91692 (Gideon's scroll) is drawn at 6-7: so 6 = Silverlight claimed
 * (Gideon has left for the Zamorakian crypt and left his scroll), 7 = the scroll read, 8 = Delrith slain (Gideon is back),
 * 9 = complete. The cache pins nothing between 1 and 6; the trials use 2 (spirits met, trial flags), 3 (all three trials
 * passed) and 4 (barrier broken, Silverlight on the altar). 5 is never written.
 *
 * <p>Both crypts are private instances ({@link Native950QDemonSlayerSilverlight}, {@link Native950QDemonSlayerTemple})
 * copied from their cache map squares (10333, 10589; pinned). Gideon Bede 19502 already stands in the church (Varrock
 * city table); nothing is authored in the open world.
 */
final class Native950QDemonSlayer extends Native950QuestBase {
    static final int KEY = 2, DEFINITION = 51;
    static final int STARTED = 1, SPIRITS = 2, TRIALS_PASSED = 3, BARRIER_BROKEN = 4, SILVERLIGHT_CLAIMED = 6, SCROLL_READ = 7, DELRITH_SLAIN = 8, COMPLETE = 9;
    /** Stage 2 flags: the three trials and the Trial of the Body's kill count (0..10). */
    static final int MIND = 1, FAITH = 2, BODY = 4, TRIALS = 7, BODY_KILLS = 0x78, BODY_SHIFT = 3, SKELETONS = 10;
    /** Stage 7 flags: Denath's cultists killed (0..9) and the summoning seen. */
    static final int CULTIST_KILLS = 0xF, DENATH_SEEN = 0x10, CULTISTS = 9;

    // ---- NPCs (dumps/npcs.txt names; pinned) ----
    static final int GIDEON_MULTI = 19501, GIDEON = 19502, GIDEON_CRYPT = 19503, GIDEON_ARENA = 19504;
    static final int SPIRIT_BODY = 16717, SPIRIT_MIND = 16718, SPIRIT_FAITH = 16719, BONE_PILE = 16720, SKELETON = 16721;
    static final int DENATH = 16722, DELRITH = 16724;
    static final int[] CULTIST = {19506, 19507, 19508}, CULTIST_CHANTING = {19510, 19511, 19512};
    // ---- items ----
    static final int SILVERLIGHT = 2402, DARKLIGHT = 6746, LAMP = 27156, AVERNIC_BOOK = 31764, AVERNIC_WAND = 31765;
    /** Silverlight (dyed) 6745: the player's Silverlight once dyed during Shadow of the Storm (catalogue key 97). */
    static final int SILVERLIGHT_DYED = 6745, SHADOW_OF_THE_STORM = 97;
    // ---- objects ----
    static final int CHURCH_TRAPDOOR = 82059, CRYPT_LADDER = 82060, TEMPLE_TRAPDOOR = 82061, TEMPLE_LADDER = 82062;
    static final int[] BARRIER = {82063, 82064, 82065};
    static final int ESCAPE_BARRIER = 82066, TOME = 82067, ALTAR_SEALED = 82188, ALTAR_OPEN = 82189, ALTAR_EMPTY = 82190;
    static final int RITUAL_MARKINGS = 91691, SCROLL_MULTI = 91692, SCROLL = 91693, QUEST_VARBIT = 17841;
    // ---- surface tiles (cache map, pinned squares 12854 / 12852) ----
    static final WorldTile GIDEON_TILE = new WorldTile(3250, 3483, 0), CHURCH_TRAPDOOR_TILE = new WorldTile(3250, 3476, 0),
            TEMPLE_TRAPDOOR_TILE = new WorldTile(3254, 3386, 0), BEFORE_GIDEON = new WorldTile(3250, 3482, 0);

    static final String NAME = "Demon Slayer";
    /** Wiki reward: three Combat XP lamps (100 XP each), the Avernic wand and book; Silverlight itself was taken from the altar. */
    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.of(new Item(LAMP, 1), new Item(LAMP, 1), new Item(LAMP, 1),
            new Item(AVERNIC_WAND, 1), new Item(AVERNIC_BOOK, 1));
    static final int REWARD_SLOTS = 5;

    Native950QDemonSlayer() { super(KEY, DEFINITION, NAME); }

    // ================================================================================================ state
    @Override protected boolean legal(int stage, int flags) {
        switch (stage) {
            case 0: case STARTED: case TRIALS_PASSED: case BARRIER_BROKEN: case SILVERLIGHT_CLAIMED: case DELRITH_SLAIN: case COMPLETE: return flags == 0;
            case SPIRITS: return legalTrials(flags);
            case SCROLL_READ: return legalCultists(flags);
            default: return false;
        }
    }
    static boolean legalTrials(int flags) {
        if ((flags & ~(TRIALS | BODY_KILLS)) != 0 || (flags & TRIALS) == TRIALS) return false;
        int kills = (flags & BODY_KILLS) >>> BODY_SHIFT;
        return kills <= SKELETONS && ((flags & BODY) != 0) == (kills == SKELETONS);
    }
    static boolean legalCultists(int flags) {
        if ((flags & ~(CULTIST_KILLS | DENATH_SEEN)) != 0) return false;
        int kills = flags & CULTIST_KILLS;
        return kills <= CULTISTS && ((flags & DENATH_SEEN) == 0 || kills == CULTISTS);
    }
    static int bodyKills(int flags) { return (flags & BODY_KILLS) >>> BODY_SHIFT; }
    static int cultistKills(int flags) { return flags & CULTIST_KILLS; }
    /** The next row after a trial is passed: stage 3 when it was the last one. */
    static int[] afterTrial(int flags, int trial) {
        int next = flags | trial;
        return (next & TRIALS) == TRIALS ? new int[]{TRIALS_PASSED, 0} : new int[]{SPIRITS, next};
    }
    /** The row after one more skeleton of the Trial of the Body falls (the tenth passes the trial). */
    static int[] afterSkeleton(int flags) {
        int kills = Math.min(SKELETONS, bodyKills(flags) + 1);
        int next = (flags & ~BODY_KILLS) | (kills << BODY_SHIFT);
        return kills == SKELETONS ? afterTrial(next, BODY) : new int[]{SPIRITS, next};
    }

    @Override protected List<String> journal(Player p, int stage, int flags) {
        switch (stage) {
            case 0: return Arrays.asList(definition().text(7814), "Requirements: none.");
            case STARTED: return Arrays.asList("Gideon Bede is hunting Denath, who stole a tome of demonology.",
                    "He asked me to retrieve Silverlight from the crypt beneath the church.", "I should climb down the trapdoor and speak to the spirits.");
            case SPIRITS: return Arrays.asList("The spirits guarding Silverlight want me to pass three trials.",
                    trial("Trial of the Mind (east)", (flags & MIND) != 0), trial("Trial of Faith (north)", (flags & FAITH) != 0),
                    trial("Trial of the Body (west)", (flags & BODY) != 0) + ((flags & BODY) == 0 && bodyKills(flags) > 0 ? " - " + bodyKills(flags) + "/10 skeletons" : ""));
            case TRIALS_PASSED: return Arrays.asList("I have passed all three trials.", "I should speak to the spirits in Silverlight's chamber.");
            case BARRIER_BROKEN: return Arrays.asList("The spirits have broken the barrier.", "I should take Silverlight from the altar.");
            case SILVERLIGHT_CLAIMED: return Arrays.asList("I have claimed Silverlight.", "I should return to the church; Gideon may have left word.");
            case SCROLL_READ: return Arrays.asList("Gideon found Denath beneath the Temple of Zamorak in south-east Varrock.",
                    "I should climb down the trapdoor outside the temple.", cultistKills(flags) >= CULTISTS ? "The cultists are dead. Denath must be close."
                            : "Cultists defeated: " + cultistKills(flags) + "/9.");
            case DELRITH_SLAIN: return Arrays.asList("Delrith is defeated and Gideon brought me back to the church.", "I should speak to Gideon Bede.");
            default: return Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>", "I slew Delrith with the help of Gideon Bede.",
                    Native950QuestRewards.owed(p, this) ? "Gideon Bede is holding my reward." : "Gideon Bede rewarded me.");
        }
    }
    private static String trial(String name, boolean passed) { return (passed ? "<str>" : "") + name + (passed ? "</str>" : ""); }
    @Override protected String owedLine(Player p) { return "Make room for five items, then collect your reward from Gideon Bede."; }
    /**
     * The cache's reward text (param 7823, "The holy sword, Silverlight"), then the item rewards retail draws as icons from
     * params 6852-6854 (the lamp, the wand, the book), which the 859 scroll can only show as text (wiki "Rewards").
     */
    static final String ITEM_LINES = "3 Combat XP lamps (100 XP each)<br>Avernic wand and book";
    @Override public String rewards(Player p) {
        return super.rewards(null) + "<br>" + ITEM_LINES + (p != null && Native950QuestRewards.owed(p, this) ? "<br>" + owedLine(p) : "");
    }

    // ================================================================================================ cache
    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (!varbit() || variable() != QUEST_VARBIT || started() != STARTED || completed() != COMPLETE || q.points != 3
                || !q.skills.isEmpty() || !q.prerequisites.isEmpty() || q.pointRequirement != 0
                || !"The holy sword, Silverlight".equals(q.text(7823)) || q.number(6852, -1) != LAMP || q.number(6853, -1) != AVERNIC_WAND || q.number(6854, -1) != AVERNIC_BOOK)
            throw new IllegalStateException("Demon Slayer catalogue row changed");
        npc(GIDEON, "Gideon Bede", "Talk to"); npc(GIDEON_CRYPT, "Gideon Bede", "Talk to"); npc(GIDEON_ARENA, "Gideon Bede", null);
        npc(SPIRIT_BODY, "Spirit of the Body", "Talk to"); npc(SPIRIT_MIND, "Spirit of the Mind", "Talk to"); npc(SPIRIT_FAITH, "Spirit of Faith", "Talk to");
        npc(BONE_PILE, "Bone pile", null); npc(DENATH, "Denath", null);
        npcOption(SKELETON, "Skeleton", 2, "Attack"); npcOption(DELRITH, "Delrith", 2, "Attack");
        for (int id : CULTIST) npcOption(id, "Cultist", 2, "Attack");
        for (int id : CULTIST_CHANTING) npc(id, "Cultist", null);
        NPCDefinitions multi = NPCDefinitions.getNPCDefinitions(GIDEON_MULTI);
        if (multi.varbitId != QUEST_VARBIT || !Arrays.equals(multi.transformTo, new int[]{GIDEON, GIDEON, GIDEON, GIDEON, GIDEON, GIDEON, -1, -1, GIDEON, GIDEON, -1}))
            throw new IllegalStateException("Gideon's multi-NPC 19501 changed: " + Arrays.toString(multi.transformTo));
        ObjectDefinitions scroll = ObjectDefinitions.getObjectDefinitions(SCROLL_MULTI);
        if (scroll.configFileId != QUEST_VARBIT || !Arrays.equals(scroll.transforms, new int[]{-1, -1, -1, -1, -1, -1, SCROLL, SCROLL, -1}))
            throw new IllegalStateException("Gideon's scroll multiloc 91692 changed: " + Arrays.toString(scroll.transforms));
        object(SCROLL, "Scroll", "Read"); object(CHURCH_TRAPDOOR, "Trapdoor", "Climb down"); object(TEMPLE_TRAPDOOR, "Trapdoor", "Climb down");
        object(CRYPT_LADDER, "Ladder", "Climb up"); object(TEMPLE_LADDER, "Ladder", "Climb up"); object(ALTAR_OPEN, "Altar", "Take Silverlight from");
        object(ALTAR_SEALED, "Altar", null); object(ALTAR_EMPTY, "Altar", null); object(ESCAPE_BARRIER, "Magical barrier", "Escape through");
        for (int id : BARRIER) object(id, "Magical barrier", null);
        object(TOME, "Tome of Demonology", null); object(RITUAL_MARKINGS, "Ritual Markings", null);
        item(SILVERLIGHT, "Silverlight", "Wield"); item(DARKLIGHT, "Darklight", "Wield"); item(SILVERLIGHT_DYED, "Silverlight (dyed)", "Wield");
        Native950QuestCatalog.Quest sots = Native950QuestCatalog.get(SHADOW_OF_THE_STORM);
        if (sots == null || !"Shadow of the Storm".equals(sots.name)) throw new IllegalStateException("catalogue key 97 is no longer Shadow of the Storm"); item(AVERNIC_WAND, "Avernic wand", "Wield"); item(AVERNIC_BOOK, "Avernic book", "Wield");
        item(LAMP, "Combat XP lamp", "Rub");
        if (!Native950QuestLamps.isRewardLamp(LAMP) || Native950QuestLamps.xp(LAMP) != 100 || Native950QuestLamps.minimumLevel(LAMP) != 1
                || !Native950QuestLamps.choices(LAMP).equals(Arrays.asList(Skills.ATTACK, Skills.STRENGTH, Skills.DEFENCE, Skills.HITPOINTS, Skills.RANGE, Skills.MAGIC, Skills.NECROMANCY)))
            throw new IllegalStateException("Combat XP lamp 27156 no longer gives 100 XP in Attack/Strength/Defence/Constitution/Ranged/Magic/Necromancy");
        Native950QDemonSlayerSilverlight.verifyProfiles();
        Native950QDemonSlayerTemple.verifyProfiles();
    }
    private static void npc(int id, String name, String option1) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (!name.equals(d.name) || option1 != null && (d.menuOptions == null || !option1.equals(d.menuOptions[0])))
            throw new IllegalStateException("NPC " + id + " is no longer '" + name + "' with '" + option1 + "': " + d.name + " " + Arrays.toString(d.menuOptions));
    }
    private static void npcOption(int id, String name, int option, String label) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (!name.equals(d.name) || d.menuOptions == null || !label.equals(d.menuOptions[option - 1]))
            throw new IllegalStateException("NPC " + id + " is no longer '" + name + "' with option " + option + " '" + label + "'");
    }
    private static void object(int id, String name, String option1) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        if (!name.equals(d.name) || option1 != null && (d.options == null || !option1.equals(d.options[0])))
            throw new IllegalStateException("Object " + id + " is no longer '" + name + "' with '" + option1 + "'");
    }
    private static void item(int id, String name, String option) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        if (!name.equals(d.getName()) || d.inventoryOptions == null || !Arrays.asList(d.inventoryOptions).contains(option))
            throw new IllegalStateException("Item " + id + " is no longer '" + name + "' with '" + option + "'");
    }

    // ================================================================================================ ids
    @Override public int[] npcIds() {
        return new int[]{GIDEON, GIDEON_CRYPT, SPIRIT_BODY, SPIRIT_MIND, SPIRIT_FAITH, SKELETON, DELRITH, CULTIST[0], CULTIST[1], CULTIST[2]};
    }
    @Override public int[] objectIds() {
        return new int[]{CHURCH_TRAPDOOR, CRYPT_LADDER, TEMPLE_TRAPDOOR, TEMPLE_LADDER, ALTAR_OPEN, ESCAPE_BARRIER, SCROLL_MULTI};
    }
    @Override public int[] itemIds() { return new int[]{LAMP}; }
    @Override public WorldTile devTile() { return new WorldTile(3250, 3481, 0); }

    // ================================================================================================ NPCs
    boolean churchGideon(NPC n) { return n != null && n.getId() == GIDEON && n.getPlane() == 0 && n.withinDistance(GIDEON_TILE, 4); }
    /** 19501's table: Gideon is drawn at 0-5 and 8-9, hidden at 6-7 (he waits beneath the Temple of Zamorak). */
    static boolean gideonInChurch(int publishedStage) { return publishedStage < SILVERLIGHT_CLAIMED || publishedStage > SCROLL_READ; }

    @Override public boolean visible(Player viewer, NPC n) {
        if (churchGideon(n) && viewer != null) return gideonInChurch(publishedStage(viewer));
        return super.visible(viewer, n);
    }

    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (option != 1 || n == null || p == null) return false;
        if (churchGideon(n)) return valid(p) && gideonInChurch(stage(p));
        if (n.getId() == GIDEON_CRYPT) return Native950QDemonSlayerTemple.owns(p, n);
        if (n.getId() == SPIRIT_BODY || n.getId() == SPIRIT_MIND || n.getId() == SPIRIT_FAITH) return Native950QDemonSlayerSilverlight.owns(p, n);
        return false;
    }

    @Override public void interactNpc(Player p, NPC n, int option) {
        if (option != 1) return;
        if (churchGideon(n)) {
            Native950FaceLock.lock(p, n);
            p.getDialogueManager().startDialogue(new Native950QuestScript(() -> gideon(p, n), () -> Native950QuestReach.nearNpc(p, n) && valid(p)));
        } else if (n.getId() == GIDEON_CRYPT) Native950QDemonSlayerTemple.talk(this, p, n);
        else Native950QDemonSlayerSilverlight.talk(this, p, n);
    }

    private List<Step> gideon(Player p, NPC n) {
        switch (stage(p)) {
            case 0:
                return steps(say(GIDEON, "In the name of Saradomin, I beseech you - assist me! I have come to this place seeking a dangerous fugitive."),
                        say(GIDEON, "He has stolen a formidable demonic tome; one that could spell the end of this entire city.<br>Help me to stop him - please!"),
                        accept(p, KEY, NAME, join(steps(
                                say(GIDEON, "You'll help?<br>Praise Saradomin! I knew you looked righteous!<br>We don't have much time, so listen carefully."),
                                say(GIDEON, "I am pursuing Denath, a dangerous and unstable wizard. Denath infiltrated Edgeville monastery and stole a tome of demonology from my order."),
                                say(GIDEON, "The book was once used to summon Delrith, an ancient demon, from the Infernal Dimensions. Delrith has the power to demolish cities, and is impervious to all forms of attack, save one - the holy sword Silverlight."),
                                say(GIDEON, "Silverlight rests in the crypt beneath this very church, watched over by the spirits of its former owners."),
                                say(GIDEON, "I've tracked Denath to this city, but I lost his trail. While I hunt him down, I need you to retrieve the sword; should Delrith return to this world, Silverlight shall be our only salvation!"),
                                say(GIDEON, "Climb down the trapdoor to the south to enter the crypt beneath this church, and retrieve Silverlight.")), gideonOptions(p)),
                                steps(say(GIDEON, "Alas, then all is lost, and Varrock shall burn..."))));
            case STARTED: case SPIRITS: case TRIALS_PASSED: case BARRIER_BROKEN:
                return join(steps(say(GIDEON, "Climb down the trapdoor to the south to enter the crypt beneath this church, and retrieve Silverlight.")), gideonOptions(p));
            case DELRITH_SLAIN:
                return steps(say(GIDEON, "Well done, hero.<br>Your actions saved not only myself, but all of Varrock, from being turned to smouldering ash by Delrith!"),
                        act(() -> {
                            if (!at(p, DELRITH_SLAIN)) return steps(END);
                            if (p.getInventory().getFreeSlots() < REWARD_SLOTS)
                                return steps(say(GIDEON, "Return when you have space for five items, and I will reward you for your help!"), END);
                            return steps(say(GIDEON, "Here - you've certainly earned this!"),
                                    act(() -> {
                                        Native950QuestRewards.complete(p, this, DELRITH_SLAIN, 0, REWARD, () -> Native950QuestReach.nearNpc(p, n));
                                        Native950QuestGuide.clear(p);
                                        return steps(END);
                                    }));
                        }));
            default:
                List<Step> out = new ArrayList<>();
                if (Native950QuestRewards.owed(p, this)) {
                    if (p.getInventory().getFreeSlots() < REWARD_SLOTS) return steps(say(GIDEON, "Return when you have space for five items, and I will reward you for your help!"));
                    out.add(say(GIDEON, "Here - you've certainly earned this!"));
                    out.add(act(() -> { Native950QuestRewards.claim(p, this, REWARD, () -> Native950QuestReach.nearNpc(p, n)); return null; }));
                }
                out.addAll(lostSilverlight(p, GIDEON, () -> Native950QuestReach.nearNpc(p, n) && at(p, COMPLETE)));
                out.add(lostDarklight(p, () -> Native950QuestReach.nearNpc(p, n) && at(p, COMPLETE)));
                out.add(lostAvernic(p, () -> Native950QuestReach.nearNpc(p, n) && at(p, COMPLETE)));
                out.add(say(GIDEON, "I'm relieved that barrier I conjured actually worked. I never imagined I might have to protect us from a real demon!"));
                out.add(say(GIDEON, "Farewell, my friend. Saradomin watch over you."));
                return out;
        }
    }

    /** The "Select an Option" menu of the church conversation; every answer returns to it ("previous"). */
    private List<Step> gideonOptions(Player p) {
        return steps(menu("Select an Option", labels("Who are you?", "Tell me about Denath.", "Tell me about Delrith.", "Tell me about Silverlight.", "Goodbye."),
                steps(say(GIDEON, "I am Gideon Bede, an occult scholar and caretaker of Edgeville Monastery's modest library.<br>Abbot Langley entrusted the tome of demonology to me. It is my fault that Denath now has it."),
                        say(GIDEON, "Though I could not hope to best Denath in battle, it is my duty to try and stop him."), act(() -> gideonOptions(p))),
                steps(say(GIDEON, "Denath is a mad man who claims to worship Zamorak. Denath revels in destruction, and is blinded by his lust for power."),
                        say(GIDEON, "He would call forth a demon that could just as easily kill him and everyone in Varrock as do his bidding. Denath is insane, and to be approached very cautiously."),
                        act(() -> gideonOptions(p))),
                steps(say(GIDEON, "Delrith is an ancient and powerful demon. This is not the first time he has entered our world.<br>150 years ago, a legendary hero battled Delrith, and banished him back to Infernus."),
                        act(() -> gideonOptions(p))),
                steps(say(GIDEON, "Silverlight is the only weapon that can harm Delrith, and is interred within the crypt beneath this very church.<br>We must secure Silverlight in case the worst should come to pass!"),
                        me("Why have you not already retrieved Silverlight?"),
                        say(GIDEON, "I tried, but the holy sword is guarded by the spirits of the dead - three brave souls that wielded Silverlight in life."),
                        say(GIDEON, "I faced the spirits' trials, but was judged unworthy.<br>I am but an academic. I cannot stop Denath without your help, hero."),
                        act(() -> gideonOptions(p))),
                steps(END)));
    }

    /**
     * The transcript's "If Silverlight has been lost" branch (church after the quest, Denath's crypt): Gideon hands a
     * lost Silverlight back when it is owned nowhere (backpack, worn, bank), or asks for a free space. The dyed Silverlight
     * of Shadow of the Storm (6745) is the player's Silverlight too (round 2); Darklight is not ("Silverlight can be easily
     * re-obtained from Gideon Bede, even after completing Shadow of the Storm", wiki "Silverlight").
     */
    List<Step> lostSilverlight(Player p, int speaker, java.util.function.BooleanSupplier guard) {
        if (ownsSilverlight(p)) return new ArrayList<>();
        return steps(me("I lost Silverlight..."), act(() -> {
            if (ownsSilverlight(p)) return null;
            if (p.getInventory().getFreeSlots() < 1)
                return steps(say(speaker, "I know. It was returned to me. Make some room in your backpack and you can have it back."));
            boolean given = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(SILVERLIGHT, 1)}, () -> word(p),
                    () -> guard.getAsBoolean() && !ownsSilverlight(p), () -> { });
            return given ? steps(say(speaker, "I know. It was returned to me.<br>This time, take better care of it.")) : null;
        }));
    }
    static boolean ownsSilverlight(Player p) { return Native950QuestExchange.owns(p, SILVERLIGHT) || Native950QuestExchange.owns(p, SILVERLIGHT_DYED); }

    /**
     * Wiki "Gideon Bede": "He also replaces Silverlight and Darklight (after Shadow of the Storm), although Silverlight must
     * be replaced first"; wiki "Shadow of the Storm": "If a player loses Darklight, it can be retrieved by talking to Gideon
     * Bede at Varrock's north church. You must have him replace Silverlight for you first." Evaluated after the Silverlight
     * branch of the same conversation; no transcript lines exist, so a verified item box narrates it (round 2).
     */
    Step lostDarklight(Player p, java.util.function.BooleanSupplier guard) {
        return act(() -> {
            if (!darklightLost(p)) return null;
            if (p.getInventory().getFreeSlots() < 1) { p.sendMessage("You don't have enough inventory space."); return null; }
            boolean given = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(DARKLIGHT, 1)}, () -> word(p),
                    () -> guard.getAsBoolean() && darklightLost(p), () -> { });
            return given ? steps(Native950QuestScript.item(DARKLIGHT, "Gideon Bede replaces your Darklight.")) : null;
        });
    }
    static boolean darklightLost(Player p) {
        return Native950QuestRegistry.status(p, SHADOW_OF_THE_STORM) == 2 && ownsSilverlight(p) && !Native950QuestExchange.owns(p, DARKLIGHT);
    }

    /**
     * Wiki "Gideon Bede": "He will replace the Avernic wand and book for free after the quest ... although Silverlight must
     * be replaced first" (and both items' destroy text sends the player to him). The transcript has no lines for it, so
     * the hand-over is narrated in a verified item box. Evaluated after the Silverlight branch of the same conversation;
     * never while the quest reward itself is still owed (the claim hands them over).
     */
    Step lostAvernic(Player p, java.util.function.BooleanSupplier guard) {
        return act(() -> {
            if (Native950QuestRewards.owed(p, this) || !ownsSilverlight(p)) return null;
            List<Item> missing = missingAvernic(p);
            if (missing.isEmpty()) return null;
            if (p.getInventory().getFreeSlots() < missing.size()) { p.sendMessage("You don't have enough inventory space."); return null; }
            int wanted = missing.size();
            boolean given = Native950QuestExchange.exchange(p, new Item[0], missing.toArray(new Item[0]), () -> word(p),
                    () -> guard.getAsBoolean() && !Native950QuestRewards.owed(p, this) && missingAvernic(p).size() == wanted, () -> { });
            if (!given) return null;
            return steps(Native950QuestScript.item(missing.get(0).getId(), wanted == 2 ? "Gideon Bede replaces your Avernic wand and book."
                    : "Gideon Bede replaces your " + (missing.get(0).getId() == AVERNIC_WAND ? "Avernic wand." : "Avernic book.")));
        });
    }
    static List<Item> missingAvernic(Player p) {
        List<Item> out = new ArrayList<>();
        if (!Native950QuestExchange.owns(p, AVERNIC_WAND)) out.add(new Item(AVERNIC_WAND, 1));
        if (!Native950QuestExchange.owns(p, AVERNIC_BOOK)) out.add(new Item(AVERNIC_BOOK, 1));
        return out;
    }

    // ================================================================================================ combat (Delrith, skeletons, cultists)
    static boolean wieldsHolySword(Player p) {
        int weapon = p.getEquipment().getWeaponId();
        return weapon == SILVERLIGHT || weapon == DARKLIGHT;
    }
    /**
     * One hook answers the player's Attack, the quest's own {@code provoke} and aggression (friction 9). Delrith is
     * "aggressive = Yes" (wiki infobox) whatever the player wields, so his own provoke - flagged by the temple while it
     * runs - passes; only the player's attack is refused without Silverlight/Darklight (and then deals 0, {@link #damage}).
     */
    @Override public String attackRefusal(Player p, NPC n) {
        if (n == null || p == null) return null;
        if (n.getId() == DELRITH && Native950QDemonSlayerTemple.inAnyTemple(n)) {
            if (!Native950QDemonSlayerTemple.owns(p, n)) return "That creature cannot attack you right now.";
            if (Native950QDemonSlayerTemple.provoking(p, n)) return null;
            return wieldsHolySword(p) ? null : "I'd better wield Silverlight first.";
        }
        if (n.getId() == SKELETON && Native950QDemonSlayerSilverlight.inAnyCrypt(n) && !Native950QDemonSlayerSilverlight.owns(p, n)) return "That creature cannot attack you right now.";
        for (int id : CULTIST) if (n.getId() == id && Native950QDemonSlayerTemple.inAnyTemple(n) && !Native950QDemonSlayerTemple.owns(p, n)) return "That creature cannot attack you right now.";
        return null;
    }
    @Override public int damage(Player p, NPC n, int requested, Hit.HitLook look) {
        if (n == null || n.getId() != DELRITH || !Native950QDemonSlayerTemple.owns(p, n)) return requested;
        // "Only Silverlight or Darklight will work" and "Delrith (level 15, attacked with melee only)" (wiki): a melee hit
        // with the holy sword wielded. Magic, ranged, reflected (immune_to_deflect = Yes), Wrath/Retribution blasts and
        // ranged/magic familiars deal 0. The hook cannot tell a melee familiar's hit from the owner's (friction).
        if (!wieldsHolySword(p) || look != Hit.HitLook.MELEE_DAMAGE) return 0;
        Native950QDemonSlayerTemple.beforeDelrithHit(p, n, requested);
        return requested;
    }
    @Override public void onNpcDeath(Player killer, NPC n) {
        if (killer == null || n == null) return;
        if (n.getId() == SKELETON && Native950QuestKills.creditOnce(this, killer, n, SKELETON)) Native950QDemonSlayerSilverlight.skeletonDied(this, killer, n);
        else if (n.getId() == DELRITH && Native950QuestKills.creditOnce(this, killer, n, DELRITH)) Native950QDemonSlayerTemple.delrithDied(this, killer, n);
        else if (Native950QuestKills.creditOnce(this, killer, n, CULTIST)) Native950QDemonSlayerTemple.cultistDied(this, killer, n);
    }

    // ================================================================================================ objects
    private static boolean on(WorldObject o, WorldTile t) { return o.getX() == t.getX() && o.getY() == t.getY() && o.getPlane() == t.getPlane(); }

    @Override public boolean matches(WorldObject o, int clickedId, Player p) {
        return o != null && o.getId() == SCROLL_MULTI && clickedId == SCROLL && on(o, GIDEON_TILE) && p != null && scrollDrawn(publishedStage(p));
    }
    static boolean scrollDrawn(int publishedStage) { return publishedStage == SILVERLIGHT_CLAIMED || publishedStage == SCROLL_READ; }

    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (p == null || o == null || option != 1) return false;
        switch (o.getId()) {
            case CHURCH_TRAPDOOR: return on(o, CHURCH_TRAPDOOR_TILE);
            case TEMPLE_TRAPDOOR: return on(o, TEMPLE_TRAPDOOR_TILE);
            case SCROLL_MULTI: return on(o, GIDEON_TILE) && scrollDrawn(publishedStage(p));
            case CRYPT_LADDER: case ALTAR_OPEN: return true;
            case TEMPLE_LADDER: case ESCAPE_BARRIER: return true;
            default: return false;
        }
    }

    @Override public void useObject(Player p, WorldObject o, int option) {
        if (option != 1 || !Native950QuestReach.beside(p, o)) return;
        switch (o.getId()) {
            case CHURCH_TRAPDOOR: churchTrapdoor(p); return;
            case TEMPLE_TRAPDOOR: templeTrapdoor(p); return;
            case SCROLL_MULTI: readScroll(p, o); return;
            case CRYPT_LADDER: Native950QDemonSlayerSilverlight.climbUp(this, p); return;
            case ALTAR_OPEN: Native950QDemonSlayerSilverlight.takeSilverlight(this, p, o); return;
            case TEMPLE_LADDER: Native950QDemonSlayerTemple.climbUp(this, p); return;
            case ESCAPE_BARRIER: Native950QDemonSlayerTemple.escape(this, p, o); return;
            default:
        }
    }

    private void speak(Player p, List<Step> lines) { p.getDialogueManager().startDialogue(new Native950QuestScript(() -> lines, () -> true)); }

    private void churchTrapdoor(Player p) {
        if (!valid(p)) return;
        int s = stage(p);
        if (s == 0) { speak(p, steps(me("I shouldn't go about breaking into church basements uninvited."))); return; }
        // transcript "Post-quest dialogue > Climbing down the trapdoor": the church trapdoor is "Where Silverlight was claimed"
        if (s >= SILVERLIGHT_CLAIMED) { speak(p, steps(me("I already claimed Silverlight. No reason to go back down there."))); return; }
        Native950QDemonSlayerSilverlight.enter(this, p);
    }

    private void templeTrapdoor(Player p) {
        if (!valid(p)) return;
        int s = stage(p);
        if (s < SCROLL_READ) { speak(p, steps(me("I shouldn't go about breaking into church basements uninvited."))); return; }
        if (s >= DELRITH_SLAIN) { speak(p, steps(me("I've slain Delrith. I don't need to go back down here."))); return; }
        Native950QDemonSlayerTemple.enter(this, p);
    }

    /** Gideon's scroll (Transcript:Scroll (Demon Slayer)); reading it sends the player to the Temple of Zamorak. */
    private void readScroll(Player p, WorldObject o) {
        if (!valid(p) || !scrollDrawn(stage(p))) return;
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(
                box("Hero,<br><br>I have located Denath. He seeks to summon Delrith right here in Varrock!"),
                box("Denath is beneath the Temple of Zamorak, in the south east part of Varrock. Look for a trap door, much like the one in this church. I will meet you there."),
                box("Make haste,<br><br>Gideon Bede"),
                perform(() -> { if (at(p, SILVERLIGHT_CLAIMED)) { set(p, SCROLL_READ, 0); refreshGuide(p); } })), () -> Native950QuestReach.beside(p, o)));
    }

    // ================================================================================================ lifecycle
    @Override public void afterMovement(Player p, int fromX, int fromY, int fromPlane) {
        Native950QDemonSlayerSilverlight.moved(this, p, fromX, fromY);
        Native950QDemonSlayerTemple.moved(this, p);
        if (stage(p) > 0 && stage(p) < COMPLETE) refreshGuide(p);
    }
    @Override public void onLogout(Player p) { Native950QDemonSlayerSilverlight.forget(p); Native950QDemonSlayerTemple.forget(p); Native950QuestGuide.clear(p); }
    @Override public void onPlayerDeath(Player p) { Native950QDemonSlayerSilverlight.forget(p); Native950QDemonSlayerTemple.forget(p); }
    @Override public void onLogin(Player p) {
        if (!valid(p)) return;
        int s = stage(p);
        if (s > 0 && s < COMPLETE) refreshGuide(p);
    }
    @Override public boolean start(Player p) {
        if (!super.start(p)) return false;
        refreshGuide(p);
        return true;
    }

    /** Quest-helper arrow (and area corners) for the current Demon Slayer objective. */
    void refreshGuide(Player p) {
        if (p == null || !valid(p)) return;
        int s = stage(p);
        if (s <= 0 || s >= COMPLETE) { Native950QuestGuide.clear(p); return; }
        Native950QuestGuide.aimResolved(p, KEY, this::guideTarget);
    }

    Native950QuestGuide.Target guideTarget(Player p) {
        int s = stage(p), f = questFlags(p);
        Native950QDemonSlayerSilverlight crypt = Native950QDemonSlayerSilverlight.of(p);
        Native950QDemonSlayerTemple temple = Native950QDemonSlayerTemple.of(p);
        switch (s) {
            case STARTED:
                if (crypt != null)
                    return Native950QuestGuide.Target.npc(crypt.tile(Native950QDemonSlayerSilverlight.SPIRIT_START[0]),
                            "Speak to the spirits guarding Silverlight.", SPIRIT_BODY, SPIRIT_MIND, SPIRIT_FAITH)
                            .area(crypt.tile(2590, 5964), 5, 5);
                return Native950QuestGuide.Target.object(CHURCH_TRAPDOOR_TILE, CHURCH_TRAPDOOR,
                        "Climb down the trapdoor in the church to enter the crypt.")
                        .area(new WorldTile(3248, 3474, 0), 5, 5);
            case SPIRITS:
                if (crypt == null)
                    return Native950QuestGuide.Target.object(CHURCH_TRAPDOOR_TILE, CHURCH_TRAPDOOR,
                            "Return to the crypt under the church.").area(new WorldTile(3248, 3474, 0), 5, 5);
                if ((f & BODY) == 0)
                    return Native950QuestGuide.Target.npc(crypt.tile(Native950QDemonSlayerSilverlight.SPIRIT_TRIAL[0]),
                            "Trial of the Body: defeat the skeletons in the west chamber.", SPIRIT_BODY, SKELETON)
                            .area(crypt.tile(2566, 5977), 15, 14);
                if ((f & MIND) == 0)
                    return Native950QuestGuide.Target.npc(crypt.tile(Native950QDemonSlayerSilverlight.SPIRIT_TRIAL[1]),
                            "Trial of the Mind: speak to the Spirit of the Mind in the east chamber.", SPIRIT_MIND)
                            .area(crypt.tile(2604, 5978), 10, 10);
                return Native950QuestGuide.Target.npc(crypt.tile(Native950QDemonSlayerSilverlight.SPIRIT_TRIAL[2]),
                        "Trial of Faith: walk the invisible path north.", SPIRIT_FAITH)
                        .area(crypt.tile(2589, 5994), 6, 10);
            case TRIALS_PASSED:
                if (crypt == null)
                    return Native950QuestGuide.Target.object(CHURCH_TRAPDOOR_TILE, CHURCH_TRAPDOOR,
                            "Return to the crypt and speak to the spirits.").area(new WorldTile(3248, 3474, 0), 5, 5);
                return Native950QuestGuide.Target.npc(crypt.tile(Native950QDemonSlayerSilverlight.SPIRIT_ALTAR[0]),
                        "Speak to the spirits by Silverlight's altar.", SPIRIT_BODY, SPIRIT_MIND, SPIRIT_FAITH)
                        .area(crypt.tile(2588, 5979), 9, 6);
            case BARRIER_BROKEN:
                if (crypt == null)
                    return Native950QuestGuide.Target.object(CHURCH_TRAPDOOR_TILE, CHURCH_TRAPDOOR,
                            "Return to the crypt and take Silverlight.").area(new WorldTile(3248, 3474, 0), 5, 5);
                return Native950QuestGuide.Target.object(crypt.tile(Native950QDemonSlayerSilverlight.ALTAR.getX(),
                                Native950QDemonSlayerSilverlight.ALTAR.getY()), ALTAR_OPEN,
                        "Take Silverlight from the altar.")
                        .area(crypt.tile(2588, 5979), 9, 6);
            case SILVERLIGHT_CLAIMED:
                return Native950QuestGuide.Target.object(GIDEON_TILE, SCROLL,
                        "Read Gideon's scroll in the church.")
                        .area(new WorldTile(3248, 3480, 0), 5, 5);
            case SCROLL_READ:
                if (temple != null) {
                    if ((f & DENATH_SEEN) != 0 || cultistKills(f) >= CULTISTS)
                        return Native950QuestGuide.Target.npc(temple.tile(Native950QDemonSlayerTemple.DELRITH_AT),
                                "Defeat Delrith with Silverlight wielded.", DELRITH)
                                .area(temple.tile(new int[]{2638, 5995}), 8, 12);
                    if (cultistKills(f) > 0)
                        return Native950QuestGuide.Target.npc(temple.tile(Native950QDemonSlayerTemple.GIDEON_AT[Math.min(3, cultistKills(f) / 3)]),
                                "Clear Denath's cultists with Gideon.", CULTIST[0], CULTIST[1], CULTIST[2], GIDEON_CRYPT)
                                .area(temple.tile(new int[]{2640, 5960}), 40, 50);
                    return Native950QuestGuide.Target.npc(temple.tile(Native950QDemonSlayerTemple.GIDEON_AT[0]),
                            "Fight through the crypt with Gideon Bede.", GIDEON_CRYPT, CULTIST[0], CULTIST[1], CULTIST[2])
                            .area(temple.tile(new int[]{2660, 5960}), 20, 20);
                }
                return Native950QuestGuide.Target.object(TEMPLE_TRAPDOOR_TILE, TEMPLE_TRAPDOOR,
                        "Climb down the trapdoor outside the Temple of Zamorak.")
                        .area(new WorldTile(3252, 3384, 0), 5, 5);
            case DELRITH_SLAIN:
                return Native950QuestGuide.Target.npc(GIDEON_TILE,
                        "Speak to Gideon Bede in the church for your reward.", GIDEON)
                        .area(new WorldTile(3248, 3480, 0), 5, 5);
            default:
                return null;
        }
    }

    /**
     * Wiki "Demon Slayer", update history (Patch Notes 14 August 2017): "Dying in either crypt is now considered a safe
     * death." Declared through the death policy's own extension point, the {@code "safedeath"} temporary attribute
     * ({@code Native950DeathPolicy.safeDeathReason}, read at the lethal hit before the quest death hook runs), set only while
     * the player stands in their own crypt copy and removed on every exit path (leaving, release, logout, death). Only
     * an attribute this quest set is ever removed.
     *
     * <p>Round 2: the declaration is RECOMPUTED from the live encounters (never passed in by a caller): the player stands
     * in the copy of an encounter that is still theirs. A death forgets the encounter ({@link #onPlayerDeath}) while the
     * dead player still stands in the orphaned copy for the respawn delay; that copy's ticks and its release therefore
     * clear the attribute instead of declaring it again (it used to outlive the respawn, making every later death safe).
     */
    static final String SAFE_DEATH = "safedeath";
    private static final java.util.Set<Player> SAFE = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<Player, Boolean>());
    static void safeDeath(Player p) {
        if (p == null) return;
        boolean inCrypt = Native950QDemonSlayerSilverlight.of(p) != null || Native950QDemonSlayerTemple.of(p) != null;
        if (inCrypt) { SAFE.add(p); p.getTemporaryAttributtes().put(SAFE_DEATH, Boolean.TRUE); }
        else if (SAFE.remove(p)) p.getTemporaryAttributtes().remove(SAFE_DEATH);
    }
}
