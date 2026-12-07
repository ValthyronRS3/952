package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Meg's weekly questions in the player-owned port (BIG8 pass 2; RS3 wiki "Meg" (Player-owned port section),
 * "Calculator:Meg", "Treasure chest (player-owned port)", the Meg XP lamp pages, fetched 28 Sep 2026). A Distraction
 * and Diversion that belongs to the ports feature; it is counted on the shared D&D tracker as "meg" (weekly), so a
 * weekly D&D reset token resets it.
 *
 * <ul>
 *   <li>Once a week (Wednesday 00:00 UTC) Meg ("Help", or Talk to) asks three questions from the wiki's 66-question
 *       table ({@code resources/native950/ports/meg-questions.tsv}): the first with four answers, the other two with
 *       three. Leaving before the third answer starts her over; after it she teleports away on her adventure and is not
 *       in the port until the next weekly reset. Anyone may advise her (no port level requirement).</li>
 *   <li>After the reset she is back ("You receive word that Meg has returned from her latest adventure." at login):
 *       talking to her gives her report (the wiki's four responses) and a treasure chest of tier 1..4 by how well she
 *       did; all-excellent advice guarantees at least tier 2 (a medium lamp).</li>
 *   <li>Chest (26384..26387, Open): a Meg lamp of that tier in a random one of the twelve ports skills, plus coins in
 *       tiers 3 and 4 (level x max(250, random 500) / level x max(500, random 1000) in the lamp's skill). Meg lamps
 *       ("Rub") give the skill's lamp base XP x2 / x3 / x4 / x8 (small, medium, large, huge - the wiki's LampXP
 *       multipliers; "a small lamp gives XP like medium lamps usually do"), unaffected by XP boosts.</li>
 * </ul>
 * APPROXIMATIONS (unpublished): which answers a level offers (excellent from level 80, good 60, neutral 40, bad 20,
 * terrible always), and how the advice turns into a result (score 0..12 plus a random -1..+2, tiers at 5/8/11).
 */
public final class Native950PortMeg {
    private Native950PortMeg() { }

    public static final int MEG = 16594;
    static final WorldTile TILE = new WorldTile(4050, 7265, 0);
    public static final int[] CHESTS = {26384, 26385, 26386, 26387};
    static final String[] RATINGS = {"Terrible", "Bad", "Neutral", "Good", "Excellent"};
    static final int[] RATING_LEVEL = {1, 20, 40, 60, 80};
    /** Meg lamps by ports skill (tier 1..4 = small, medium, large, huge). */
    static final int[] LAMP_SKILLS = {Skills.AGILITY, Skills.CONSTRUCTION, Skills.COOKING, Skills.DIVINATION, Skills.DUNGEONEERING, Skills.FISHING,
            Skills.HERBLORE, Skills.HUNTER, Skills.PRAYER, Skills.RUNECRAFTING, Skills.SLAYER, Skills.THIEVING};
    static final int[][] LAMPS = {
        {33921, 33924, 33927, 33930}, {30583, 30585, 30587, 30589}, {30582, 30584, 30586, 30588}, {33922, 33925, 33928, 33931},
        {33923, 33926, 33929, 33932}, {26364, 26370, 26376, 26382}, {29414, 29415, 29416, 29417}, {26363, 26369, 26375, 26381},
        {26365, 26371, 26377, 26383}, {26360, 26366, 26372, 26378}, {26361, 26367, 26373, 26379}, {26362, 26368, 26374, 26380}};
    static final int[] LAMP_MULTIPLIER = {2, 3, 4, 8};
    static final String[] REPORTS = {
        "Oh, good Guthix, it was horrible! I barely escaped with my life. I-I must have gotten your advice mixed up, I'm so sorry. I'll do better next time, I really will.",
        "That did not go as well as I expected. I'm sorry, but I wasn't able to get the loot that I intended to. Here's what I did find though.",
        "Oh, it was amazing! I followed your advice and - while I did encounter a few problems - I prevailed. I brought you back a share of my treasure, just as I promised.",
        "Oh, wow! I can't believe how amazing that was. Nothing went wrong. I even found some amazing treasure. Here, you deserve a big share, I couldn't have done it without you!"};

    static final class Question { final int skill; final String text; final List<Object[]> answers = new ArrayList<>(); Question(int skill, String text) { this.skill = skill; this.text = text; } }
    private static volatile List<Question> questions;
    static List<Question> questions() {
        List<Question> q = questions;
        if (q == null) synchronized (Native950PortMeg.class) {
            if ((q = questions) == null) {
                List<Question> out = new ArrayList<>();
                try (InputStream in = Native950PortMeg.class.getResourceAsStream("/native950/ports/meg-questions.tsv")) {
                    if (in == null) throw new IllegalStateException("Missing /native950/ports/meg-questions.tsv");
                    BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)); String line; Question cur = null;
                    while ((line = r.readLine()) != null) {
                        if (line.isEmpty() || line.startsWith("#")) continue;
                        String[] f = line.split("\t", 3);
                        if (f[0].equals("Q")) { cur = new Question(skill(f[1]), f[2]); out.add(cur); }
                        else if (f[0].equals("A") && cur != null) cur.answers.add(new Object[]{rating(f[1]), f[2]});
                    }
                } catch (java.io.IOException e) { throw new IllegalStateException(e); }
                if (out.size() != 66) throw new IllegalStateException("Meg question table changed: " + out.size());
                questions = q = Collections.unmodifiableList(out);
            }
        }
        return q;
    }
    static int skill(String name) { for (int s = 0; s < Skills.SKILL_NAME.length; s++) if (Skills.SKILL_NAME[s].equalsIgnoreCase(name)) return s; throw new IllegalStateException("Meg skill " + name); }
    static int rating(String name) { for (int i = 0; i < RATINGS.length; i++) if (RATINGS[i].equalsIgnoreCase(name)) return i; throw new IllegalStateException("Meg rating " + name); }

    // ------------------------------------------------------------------ week

    static long week() { return Native950Dnd.periodIndex(Native950Dnd.Period.WEEKLY, Native950Dnd.now()); }
    /** Meg is away on the adventure she was advised on this week (until the Wednesday reset or a D&D token). */
    public static boolean away(Native950PortState s, Player p) {
        return s.megPending && s.megWeek == week() && Native950Dnd.used(p, "meg", Native950Dnd.Period.WEEKLY) > 0;
    }
    public static boolean returned(Native950PortState s, Player p) { return s.megPending && !away(s, p); }

    // ------------------------------------------------------------------ world

    private static boolean populated;
    static synchronized void populate(int region) {
        if (region != Native950PortArea.REGION || populated) return;
        populated = true;
        Native950PortArea.spawnStaff(MEG, TILE); // authored 950-cache NPC
    }
    /** Per viewer: Meg is not in the port while she is away adventuring for this player. */
    static boolean visible(Player viewer, NPC n) {
        if (n.getId() != MEG || n.getRegionId() != Native950PortArea.REGION) return true;
        Native950PortState s = Native950Port.cached(viewer);
        return s == null || !s.megAway;
    }
    /** Refreshes the cached "away" flag the visibility hot path reads (once a tick while in the port). */
    static void tick(Player p) { Native950PortState s = Native950Port.cached(p); if (s != null) s.megAway = away(s, p); }
    /** Login notice (wiki): "You receive word that Meg has returned from her latest adventure." */
    static void login(Player p) {
        if (!Native950Port.started(p)) return;
        Native950PortState s = Native950Port.port(p);
        if (returned(s, p)) p.sendMessage("You receive word that Meg has returned from her latest adventure.");
    }

    // ------------------------------------------------------------------ talking

    static boolean handles(NPC n, int option) {
        if (n == null || n.getId() != MEG) return false;
        String op = n.getNative950MenuOption(option);
        return op != null && (op.equalsIgnoreCase("Talk to") || op.equalsIgnoreCase("Help"));
    }
    static void talk(Player p, NPC n, int option) {
        Native950PortState s = Native950Port.port(p);
        if (away(s, p)) return;
        if (returned(s, p)) { report(p, s); return; }
        if (Native950Dnd.used(p, "meg", Native950Dnd.Period.WEEKLY) > 0) {
            p.getDialogueManager().startDialogue(new Native950PortArea.Native950PortDialogue(p).say(MEG, "I'm resting up this week. Come back after Wednesday and I'll have a new adventure planned!"));
            return;
        }
        String op = n.getNative950MenuOption(option);
        if ("Help".equalsIgnoreCase(op)) { ask(p, new Session(pick()), 0); return; }
        p.getDialogueManager().startDialogue(new Native950PortArea.Native950PortDialogue(p)
                .say(MEG, "Hi! You're my biggest inspiration, you know. I've got an adventure planned - could you give me some advice?")
                .menu("Meg", java.util.Arrays.asList("Sure, what do you need to know?", "Not right now.", "Shut up Meg."),
                        java.util.Arrays.<Runnable>asList(() -> ask(p, new Session(pick()), 0), () -> { }, () -> { })));
    }
    /** Three different questions for this week. */
    static List<Question> pick() {
        List<Question> all = new ArrayList<>(questions());
        Collections.shuffle(all, Native950Port.random);
        return new ArrayList<>(all.subList(0, 3));
    }
    static final class Session { final List<Question> asked; int score; Session(List<Question> asked) { this.asked = asked; } }

    /** The answers a player may give to {@code q} (four for the first question, three after): the best rating their level
     *  in the question's skill reaches, then lower ones, shuffled. */
    static List<Object[]> offered(Player p, Question q, int count) {
        int level = p.getSkills().getLevelForXp(q.skill), best = 0;
        for (int r = RATINGS.length - 1; r >= 0; r--) if (level >= RATING_LEVEL[r]) { best = r; break; }
        // The best answer the level reaches (or the best the question has below it) ...
        Object[] first = null;
        for (int r = best; r >= 0 && first == null; r--) {
            List<Object[]> at = new ArrayList<>();
            for (Object[] a : q.answers) if ((Integer) a[0] == r) at.add(a);
            if (!at.isEmpty()) first = at.get(Native950Port.random.nextInt(at.size()));
        }
        List<Object[]> out = new ArrayList<>(); out.add(first);
        // ... then worse answers, one per rating first.
        List<Object[]> worse = new ArrayList<>();
        for (Object[] a : q.answers) if (a != first && (Integer) a[0] < (Integer) first[0]) worse.add(a);
        Collections.shuffle(worse, Native950Port.random);
        for (Object[] a : worse) { if (out.size() >= count) break; boolean seen = false; for (Object[] o : out) if (o[0].equals(a[0])) seen = true; if (!seen) out.add(a); }
        for (Object[] a : worse) { if (out.size() >= count) break; if (!out.contains(a)) out.add(a); }
        Collections.shuffle(out, Native950Port.random);
        return out;
    }
    static void ask(Player p, Session session, int index) {
        Question q = session.asked.get(index);
        List<Object[]> answers = offered(p, q, index == 0 ? 4 : 3);
        List<String> labels = new ArrayList<>(); List<Runnable> actions = new ArrayList<>();
        for (Object[] a : answers) {
            labels.add((String) a[1]);
            actions.add(() -> answered(p, session, index, (Integer) a[0]));
        }
        p.getDialogueManager().startDialogue(new Native950PortArea.Native950PortDialogue(p)
                .say(MEG, Native950PortVisitors.lines(q.text)).menu("Advise Meg", labels, actions));
    }
    static void answered(Player p, Session session, int index, int rating) {
        session.score += rating;
        if (index + 1 < session.asked.size()) { ask(p, session, index + 1); return; }
        Native950PortState s = Native950Port.port(p);
        s.megPending = true; s.megWeek = week(); s.megScore = session.score; s.megAdvised++;
        Native950Port.save(p);
        Native950Dnd.use(p, "meg", Native950Dnd.Period.WEEKLY);
        p.getDialogueManager().startDialogue(new Native950PortArea.Native950PortDialogue(p)
                .say(MEG, "Thanks! I'll remember everything you said. See you when I get back!"));
        p.sendMessage("Meg teleports away on her adventure.");
    }
    /** She is back: the report, then the chest (tier by the advice). */
    static void report(Player p, Native950PortState s) {
        int tier = tier(s.megScore);
        if (!p.getInventory().hasFreeSlots()) {
            p.getDialogueManager().startDialogue(new Native950PortArea.Native950PortDialogue(p).say(MEG, "I'm back! I've got something for you, but you'll need a free space in your backpack."));
            return;
        }
        s.megPending = false; Native950Port.save(p);
        p.getInventory().addItem(new Item(CHESTS[tier - 1], 1));
        p.getDialogueManager().startDialogue(new Native950PortArea.Native950PortDialogue(p).say(MEG, Native950PortVisitors.lines(REPORTS[tier - 1])));
        p.sendMessage("Meg hands you a treasure chest.");
    }
    /** Tier 1..4 from the advice score 0..12 (see class doc). */
    static int tier(int score) {
        int value = score + Native950Port.random.nextInt(4) - 1;
        int tier = value >= 11 ? 4 : value >= 8 ? 3 : value >= 5 ? 2 : 1;
        if (score >= 12) tier = Math.max(2, tier);
        return tier;
    }

    // ------------------------------------------------------------------ chest and lamps

    public static int chestTier(int item) { for (int i = 0; i < CHESTS.length; i++) if (CHESTS[i] == item) return i + 1; return 0; }
    public static String openChest(Player p, int slot) {
        Item chest = p.getInventory().getItem(slot);
        int tier = chest == null ? 0 : chestTier(chest.getId());
        if (tier == 0) return "Nothing interesting happens.";
        int k = Native950Port.random.nextInt(LAMP_SKILLS.length), skill = LAMP_SKILLS[k];
        int level = p.getSkills().getLevelForXp(skill);
        long coins = tier == 3 ? (long) level * Math.max(250, Native950Port.random.nextInt(501)) : tier == 4 ? (long) level * Math.max(500, Native950Port.random.nextInt(1001)) : 0;
        if (coins > 0 && !p.getInventory().containsItem(995, 1) && p.getInventory().getFreeSlots() < 1) return "You need a free backpack slot for the coins.";
        p.getInventory().deleteItem(slot, chest);
        p.getInventory().addItem(new Item(LAMPS[k][tier - 1], 1));
        if (coins > 0) p.getInventory().addItem(new Item(995, (int) Math.min(Integer.MAX_VALUE, coins)));
        return "You open the chest and find " + ItemName.of(LAMPS[k][tier - 1]) + (coins > 0 ? " and " + String.format("%,d", coins) + " coins" : "") + ".";
    }
    /** Meg lamp ids -> {skill, tier}. */
    static int[] lamp(int item) { for (int k = 0; k < LAMPS.length; k++) for (int t = 0; t < 4; t++) if (LAMPS[k][t] == item) return new int[]{LAMP_SKILLS[k], t + 1}; return null; }
    public static boolean isLamp(int item) { return lamp(item) != null; }
    /** Rub: the lamp's fixed skill, base lamp XP x the Meg multiplier, as reward XP (no boosts). */
    public static String rub(Player p, int slot) {
        Item it = p.getInventory().getItem(slot);
        int[] l = it == null ? null : lamp(it.getId());
        if (l == null) return "Nothing interesting happens.";
        double xp = Math.floor(Native950XpLamps.reward(l[0], p.getSkills().getLevelForXp(l[0]), 0) * LAMP_MULTIPLIER[l[1] - 1] * 10.0 + 1e-6) / 10.0;
        p.getInventory().deleteItem(slot, it);
        double awarded = p.getSkills().addNative950RewardXp(l[0], xp);
        return String.format(java.util.Locale.ROOT, "You receive %.1f %s XP from the lamp.", awarded, Skills.SKILL_NAME[l[0]]);
    }
    static final class ItemName { static String of(int id) { String n = com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(id).getName(); return (n.matches("^[AEIOUaeiou].*") ? "an " : "a ") + n; } }
}
