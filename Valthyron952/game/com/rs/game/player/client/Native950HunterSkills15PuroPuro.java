package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.ForceMovement;
import com.rs.game.ForceTalk;
import com.rs.game.Graphics;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.game.tasks.WorldTask;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * SKILLS15 hunter: Puro-Puro and the Impetuous Impulses minigame (RS3 wiki "Puro-Puro", "Impetuous Impulses", "Crop circle",
 * "Magical wheat", "Imp defender", "Elnock Inquisitor", "Transcript:Elnock Inquisitor"). All locs are the 2721 map's own:
 * Zanaris "Centre of crop circle" 24991 [Enter] at 2427,4446; the maze's exit Portal 25014 [Exit, -, Quick-leave] at
 * 2591-2592,4319-4320; Magical wheat [Push-through] 25016/25019/25020/25021/25029 (1,132 placements).
 *
 * <p><b>Entry</b>: Hunter 17 ("To use these crop circles, a Hunter level of 17 is required"); a magic box or imp-in-a-box in
 * the backpack is refused with the Puro-Puro page's message. Teleport visuals: player sequence 6601 and spot animation 1118
 * (seq 6602) - INFERRED from the 910 PuroPuro controller / Magic.puroPuroTeleport (spot 1118 is in the 910/950 identity
 * table; 6601 has no frame sounds). APPROX (wiki silent): the move lands 3 ticks after the click, on the 910 controller's
 * tile 2591,4318 (free in the 2721 collision map); leaving lands on 2427,4444 beside the Zanaris circle.
 *
 * <p><b>Magical wheat</b> (wiki "Magical wheat" Mechanics, Mod Ash quote): "First roll for fast: 0% at level 1, 39% at level
 * 99. If that fails, roll for medium: 4% at level 1, 100% at level 99. If that fails, go slow." = the Success chance chart
 * (Strength: efficient low 0 high 100, normal low 10 high 256, cascade); 6 / 8 / 10 ticks, 4 / 2 / 0 Strength XP and the
 * three exact messages. Hunter 17 (Skill info). Sequence 6594 (INFERRED: 910 PuroPuro.pushThrough; its frame sounds
 * 34836/32242/35363/27152 are CACHE-PROVEN and play with it). LIMIT: the Farmer's affinity -3 ticks needs the rotating
 * Gielinor crop circles, which the 2721 map does not place; the wilting/growing "shifting sections" (25023 seq 6598 /
 * 25022 seq 6597) are not driven because the wiki's section map is an image, not data; the hidden minimap needs the
 * minimap-flag packet, which is a no-op on 950 (notes/QUEST-PRESENTATION-950.md).
 *
 * <p><b>Implings</b>: the maze holds the Puro-Puro identities (each creature page's second id: 6055-6064, spirit 7904,
 * kingly 7906, pirate 7846, divine 14933, zombie 7905) - catching rules and XP are {@link Native950HunterRareImplings}'s
 * (net + jar, Puro-Puro XP). "Implings in Puro-Puro have had their respawn locations randomised" (Puro-Puro update
 * 2 Sep 2009). APPROX (wiki silent): {@link #POOL} implings at once, kind weights falling with level ({@link #WEIGHTS}),
 * a caught one replaced by a fresh random one after {@link #RESPAWN_TICKS} ticks on a random free maze tile.
 *
 * <p><b>Imp defenders</b> (6074, the 32 wiki pins): an adjacent defender tries to free the lowest-level jarred impling;
 * evasion is the Imp defender chart (Thieving low 80 high 230; with imp repellent a 50% pre-roll, then low 177 high 252);
 * on success the jar's impling goes free ("Be free!"), the empty impling jar lands two steps away and the impling respawns
 * nearby unless it is eclectic or higher; then 2 minutes' immunity (1 minute after a repellent save). LIMIT: imps do not
 * "lock on" to stationary players (they keep their wander).
 *
 * <p><b>Elnock Inquisitor</b> (6070): Talk to (Transcript:Elnock Inquisitor, first-time and standard), Exchange (cache
 * interface 540 "Elnock's Exchange": rows 37-40, Confirm 53, Go To Shop 55, Close 49 - the recipes are the interface's own
 * tooltips), Quick-start (the transcript's "Do you have some spare equipment I can use?": a butterfly net and seven impling
 * jars, once), Trade / "Can I buy a few impling jars?" / Go To Shop (Elnock's Backup Supply, see {@link #openShop}).
 * LIMIT: Elnock's Equipment Store (592/527) is not built, so "Could you store some equipment for me?" is not offered.
 */
final class Native950HunterSkills15PuroPuro {
    static final int CROP_CIRCLE = 24991, PORTAL = 25014, ELNOCK = 6070, IMMENIZZ = 6071, DEFENDER = 6074, MAGIC_BOX = 10025;
    static final int[] IMP_BOXES = {10025, 10027, 10028};
    static final int[] WHEAT = {25016, 25019, 25020, 25021, 25029};
    static final int TELE_SEQ = 6601, TELE_SPOT = 1118, PUSH_SEQ = 6594, ENTRY_LEVEL = 17;
    static final WorldTile ARRIVAL = new WorldTile(2591, 4318, 0), ZANARIS = new WorldTile(2427, 4444, 0);
    static final int MIN_X = 2556, MAX_X = 2628, MIN_Y = 4284, MAX_Y = 4356;
    static final int MAZE_X0 = 2560, MAZE_X1 = 2623, MAZE_Y0 = 4288, MAZE_Y1 = 4351, CENTRE_X0 = 2583, CENTRE_X1 = 2600, CENTRE_Y0 = 4311, CENTRE_Y1 = 4328;
    static final int EXCHANGE = 540;
    static final int NET = 10010, JAR = 11260, REPELLENT = 11262, MAGIC_NET = 11259, JAR_GENERATOR = 11258;
    static final int BABY = 11238, YOUNG = 11240, GOURMET = 11242, EARTH = 11244, ESSENCE = 11246, ECLECTIC = 11248, NATURE = 11250;
    /** Interface 540 tooltips: "Exchange Baby x 3, Young x 2, Gourmet x 1 for Imp repellent x 1." etc. */
    static final int[][][] RECIPES = {
        {{BABY, 3}, {YOUNG, 2}, {GOURMET, 1}}, {{GOURMET, 3}, {EARTH, 2}, {ESSENCE, 1}}, {{ESSENCE, 3}, {ECLECTIC, 2}, {NATURE, 1}}, {}};
    static final int[][] PRODUCTS = {{REPELLENT, 1}, {MAGIC_NET, 1}, {JAR_GENERATOR, 1}, {JAR, 3}};
    /** Puro-Puro impling NPC id and its APPROX spawn weight (see class note). */
    static final int[][] WEIGHTS = {{6055, 12}, {6056, 10}, {6057, 9}, {6058, 8}, {6059, 7}, {6060, 6}, {7904, 4}, {6061, 5}, {6062, 4},
            {6063, 3}, {7846, 1}, {14933, 1}, {6064, 2}, {7905, 1}, {7906, 1}};
    static final int POOL = 30, RESPAWN_TICKS = 100;
    /** Imp defender pins (wiki "Imp defender" NPC map). */
    static final int[][] DEFENDER_PINS = {{2560, 4288}, {2560, 4351}, {2563, 4292}, {2564, 4348}, {2566, 4294}, {2566, 4345}, {2569, 4297},
            {2570, 4342}, {2572, 4300}, {2572, 4339}, {2575, 4303}, {2575, 4336}, {2578, 4306}, {2578, 4333}, {2581, 4309}, {2581, 4330},
            {2602, 4310}, {2602, 4330}, {2604, 4306}, {2605, 4333}, {2608, 4303}, {2608, 4336}, {2611, 4300}, {2611, 4339}, {2614, 4297},
            {2614, 4342}, {2616, 4294}, {2617, 4345}, {2619, 4291}, {2619, 4348}, {2623, 4288}, {2623, 4351}};
    static final int IMMUNE_TICKS = 200, REPELLENT_IMMUNE_TICKS = 100;
    static IntUnaryOperator rolls = bound -> ThreadLocalRandom.current().nextInt(bound);
    private static final Object VIEW = new Object(), IMMUNE = new Object();
    private static final List<NPC> MAZE = new ArrayList<>(), DEFENDERS = new ArrayList<>();
    private static final Map<NPC, Boolean> OWNED = new IdentityHashMap<>();
    private static boolean pooled;
    private Native950HunterSkills15PuroPuro() { }

    static List<int[]> rows() { return new ArrayList<>(); }
    static boolean inPuroPuro(WorldTile t) { return t.getPlane() == 0 && t.getX() >= MIN_X && t.getX() <= MAX_X && t.getY() >= MIN_Y && t.getY() <= MAX_Y; }
    static boolean inCentre(int x, int y) { return x >= CENTRE_X0 && x <= CENTRE_X1 && y >= CENTRE_Y0 && y <= CENTRE_Y1; }

    // ------------------------------------------------------------------ population

    static int populateRegion(int regionId) {
        int placed = 0;
        for (int[] pin : DEFENDER_PINS) {
            WorldTile t = new WorldTile(pin[0], pin[1], 0);
            if (t.getRegionId() != regionId || !Native950HunterAssets.verified("npc", DEFENDER) || Native950HunterSkills15.standing(DEFENDER, t)) continue;
            NPC n = Native950HunterSkills15.place(DEFENDER, t, 2);
            if (n != null) { DEFENDERS.add(n); placed++; }
        }
        if (regionId == ARRIVAL.getRegionId() && !pooled) { pooled = true; for (int i = 0; i < POOL; i++) if (spawnImpling(-1, null) != null) placed++; }
        return placed;
    }

    static int weightedKind() {
        int total = 0; for (int[] w : WEIGHTS) total += w[1];
        int r = rolls.applyAsInt(total);
        for (int[] w : WEIGHTS) { if (r < w[1]) return w[0]; r -= w[1]; }
        return WEIGHTS[0][0];
    }

    static WorldTile randomMazeTile() {
        for (int attempt = 0; attempt < 64; attempt++) {
            int x = MAZE_X0 + rolls.applyAsInt(MAZE_X1 - MAZE_X0 + 1), y = MAZE_Y0 + rolls.applyAsInt(MAZE_Y1 - MAZE_Y0 + 1);
            if (inCentre(x, y)) continue;
            World.getRegion(new WorldTile(x, y, 0).getRegionId(), true);
            if (World.isFloorFree(0, x, y, 1)) return new WorldTile(x, y, 0);
        }
        return null;
    }

    /** Places one maze impling (kind {@code npcId}, or a weighted random one when -1) at {@code at} or a random free maze tile. */
    static NPC spawnImpling(int npcId, WorldTile at) {
        int id = npcId < 0 ? weightedKind() : npcId;
        if (Native950HunterRareImplings.forNpc(id) == null || !Native950HunterSkills15.pinned(id)) return null;
        WorldTile t = at != null ? at : randomMazeTile();
        if (t == null) return null;
        NPC n = Native950HunterSkills15.place(id, t, 8);
        if (n != null) { MAZE.add(n); OWNED.put(n, Boolean.TRUE); }
        return n;
    }

    /** RareImplings catch hook: a maze impling leaves, and a fresh random one appears elsewhere later. */
    static boolean captured(NPC n) {
        if (n == null || OWNED.remove(n) == null) return false;
        MAZE.remove(n);
        Native950HunterSkills15.remove(n);
        WorldTasksManager.schedule(new WorldTask() { @Override public void run() { spawnImpling(-1, null); } }, RESPAWN_TICKS);
        return true;
    }
    static List<NPC> maze() { return new ArrayList<>(MAZE); }
    static List<NPC> defenders() { return new ArrayList<>(DEFENDERS); }
    static void forget() { for (NPC n : new ArrayList<>(MAZE)) Native950HunterSkills15.remove(n); for (NPC n : new ArrayList<>(DEFENDERS)) Native950HunterSkills15.remove(n); MAZE.clear(); DEFENDERS.clear(); OWNED.clear(); pooled = false; }

    // ------------------------------------------------------------------ objects

    static boolean wheat(int id) { for (int w : WHEAT) if (w == id) return true; return false; }
    static boolean handlesObject(WorldObject o, int option) {
        if (o == null) return false;
        int id = o.getId();
        if (id == CROP_CIRCLE) return option == 1 && Native950HunterAssets.verified("object", id);
        if (id == PORTAL) return (option == 1 || option == 3) && Native950HunterAssets.verified("object", id);
        return wheat(id) && option == 5 && Native950HunterAssets.verified("object", id);
    }

    static boolean object(Player p, WorldObject o, int option) {
        if (!handlesObject(o, option) || !Native950ThievingHunterAssets.ready(p)) return false;
        if (o.getId() == CROP_CIRCLE) return enter(p);
        if (o.getId() == PORTAL) return leave(p);
        return p.getActionManager().setAction(new Push(o, rolls));
    }

    static boolean enter(Player p) {
        if (p.getSkills().getLevel(Skills.HUNTER) < ENTRY_LEVEL) { p.sendMessage("You need a Hunter level of " + ENTRY_LEVEL + " to enter the crop circle."); return true; } // APPROX wording
        for (int box : IMP_BOXES) if (p.getInventory().containsItem(box, 1)) {
            // wiki "Puro-Puro": exact refusal
            p.sendMessage("Something prevents you from entering. You think the portal is offended by your imp boxes. They're not popular on imp and impling planes.");
            return true;
        }
        return teleport(p, ARRIVAL);
    }

    static boolean leave(Player p) { return teleport(p, ZANARIS); }

    static boolean teleport(Player p, WorldTile to) {
        p.stopAll(); p.resetWalkSteps(); p.lock(4);
        p.setNextAnimation(new Animation(TELE_SEQ));
        p.setNextGraphics(new Graphics(TELE_SPOT));
        final WorldTile dest = new WorldTile(to);
        WorldTasksManager.schedule(new WorldTask() {
            @Override public void run() { if (p.isActive() && !p.hasFinished()) { p.setNextWorldTile(dest); p.unlock(); } }
        }, 3);
        return true;
    }

    /** Wiki "Magical wheat" push result: 0 efficient (6 ticks, 4 XP), 1 normal (8, 2), 2 hard work (10, 0). */
    static int pushResult(int strength, IntUnaryOperator rolls) {
        if (rolls.applyAsInt(256) < Native950HunterChance.interpolate(0, 100, strength)) return 0;
        if (rolls.applyAsInt(256) < Native950HunterChance.interpolate(10, 256, strength)) return 1;
        return 2;
    }
    static final int[] PUSH_TICKS = {6, 8, 10};
    static final double[] PUSH_XP = {4, 2, 0};
    static final String[] PUSH_TEXT = {"You use your strength to push through the wheat in the most efficient fashion.",
            "You use your strength to push through the wheat.", "You push through the wheat. It's hard work, though."};

    /** The tile beyond the wheat, away from the player (910 PuroPuro.pushThrough geometry). */
    static WorldTile beyond(Player p, WorldObject o) {
        int dx = Integer.signum(o.getX() - p.getX()), dy = Integer.signum(o.getY() - p.getY());
        if (dx != 0 && dy != 0) { if (Math.abs(o.getX() - p.getX()) >= Math.abs(o.getY() - p.getY())) dy = 0; else dx = 0; }
        if (dx == 0 && dy == 0) return null;
        for (int step = 1; step <= 2; step++) {
            WorldTile t = new WorldTile(o.getX() + dx * (step - 1) + dx, o.getY() + dy * (step - 1) + dy, o.getPlane());
            if (World.isFloorFree(t.getPlane(), t.getX(), t.getY(), 1)) return t;
        }
        return null;
    }

    static final class Push extends Action {
        final WorldObject wheat; final IntUnaryOperator rolls; WorldTile dest; int result = -1, left; boolean done;
        Push(WorldObject wheat, IntUnaryOperator rolls) { this.wheat = wheat; this.rolls = rolls; }
        @Override public boolean start(Player p) {
            if (p.getSkills().getLevel(Skills.HUNTER) < ENTRY_LEVEL) { p.sendMessage("You need a Hunter level of " + ENTRY_LEVEL + " to push through the wheat."); return false; } // APPROX wording
            dest = beyond(p, wheat);
            if (dest == null || !p.withinDistance(wheat, 1)) return false;
            result = pushResult(p.getSkills().getLevel(Skills.STRENGTH), rolls);
            left = PUSH_TICKS[result];
            int dx = dest.getX() - p.getX(), dy = dest.getY() - p.getY();
            int direction = Math.abs(dx) > Math.abs(dy) ? dx > 0 ? ForceMovement.EAST : ForceMovement.WEST : dy > 0 ? ForceMovement.NORTH : ForceMovement.SOUTH;
            p.resetWalkSteps(); p.setRouteEvent(null); p.lock();
            p.setNextFaceWorldTile(wheat);
            p.setNextAnimation(new Animation(PUSH_SEQ));
            p.sendMessage(PUSH_TEXT[result]);
            p.setNextForceMovement(new ForceMovement(new WorldTile(dest), left, direction));
            setActionDelay(p, 1);
            return true;
        }
        @Override public boolean process(Player p) { return p.isActive() && !p.hasFinished() && !p.isDead(); }
        @Override public int processWithDelay(Player p) {
            if (--left > 0) { if (left % 4 == 0) p.setNextAnimation(new Animation(PUSH_SEQ)); return 0; }
            done = true;
            if (!dest.matches(p) && p.getNextWorldTile() == null) p.setNextWorldTile(new WorldTile(dest));
            if (PUSH_XP[result] > 0) p.getSkills().addXp(Skills.STRENGTH, PUSH_XP[result]);
            return -1;
        }
        @Override public void stop(Player p) { p.unlock(); if (!done) p.setNextAnimation(new Animation(-1)); setActionDelay(p, 1); }
    }

    // ------------------------------------------------------------------ NPCs

    static boolean handlesNpc(NPC n, int option) {
        if (n == null) return false;
        if (n.getId() == ELNOCK) return (option == 1 || option == 3 || option == 4 || option == 5) && Native950HunterAssets.verified("npc", ELNOCK);
        if (n.getId() == IMMENIZZ) return option == 3 && Native950HunterAssets.verified("npc", IMMENIZZ); // Quick-leave
        return false;
    }

    static boolean npc(Player p, NPC n, int option) {
        if (!handlesNpc(n, option) || !Native950ThievingHunterAssets.ready(p)) return false;
        if (n.getId() == IMMENIZZ) return leave(p);
        if (option == 4) return openExchange(p, n);
        if (option == 3) return openShop(p, n);
        if (option == 5) { p.getDialogueManager().startDialogue(new Native950QuestScript(() -> spare(p), () -> Native950QuestReach.nearNpc(p, n))); return true; }
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> talk(p, n), () -> Native950QuestReach.nearNpc(p, n)));
        return true;
    }

    static List<Step> talk(Player p, NPC n) {
        if (!Native950HunterSkills15.flag(p, Native950HunterSkills15.FLAG_ELNOCK_MET))
            return steps(me("What's a gnome doing here?"), say(ELNOCK, "I'm an investigator. I'm watching the implings."),
                me("Why would you want to do that?"), say(ELNOCK, "My client has asked me to find out where certain missing items have been going."),
                me("Who is this client?"), say(ELNOCK, "I'm not at liberty to discuss that. Investigator-client confidentiality don't you know."),
                perform(() -> Native950HunterSkills15.setFlag(p, Native950HunterSkills15.FLAG_ELNOCK_MET)),
                act(() -> ask(p, n, -1)));
        return steps(say(ELNOCK, "Ah, good day, it's you again. What can I do for you?"),
            menu("Select an option", labels("Can you remind me how to catch implings again?", "Can I trade some jarred implings, please?", "Can I buy a few impling jars?", "Do you have some spare equipment I can use?"),
                steps(say(ELNOCK, "Certainly."), act(() -> howTo(p, n))),
                steps(perform(() -> openExchange(p, n))),
                steps(perform(() -> openShop(p, n))),
                steps(act(() -> spare(p)))));
    }

    /** The first-time "What do you want to ask?" menu; {@code done} is the branch just heard (-1 none). */
    static List<Step> ask(Player p, NPC n, int done) {
        String[] all = {"Where is this place?", "So what are these implings?", "Can I catch these implings then?", "I've heard I may find dragon equipment in Puro-Puro."};
        List<String> labels = new ArrayList<>(); List<List<Step>> branches = new ArrayList<>();
        for (int i = 0; i < all.length; i++) { if (i == done) continue; labels.add(all[i]); branches.add(firstBranch(p, n, i)); }
        @SuppressWarnings("unchecked") List<Step>[] b = branches.toArray(new List[0]);
        return steps(menu("What do you want to ask?", labels.toArray(new String[0]), b));
    }

    static List<Step> firstBranch(Player p, NPC n, int i) {
        switch (i) {
            case 0: return steps(me("Where is this place?"),
                say(ELNOCK, "I've heard it called Puro-Puro. It seems to be the home plane of the implings. I don't think these creatures have a name for it. As you can see there isn't a lot else here other than wheat."),
                me("How did you get here?"), say(ELNOCK, "The same way you did, I suspect. Through a portal in a wheat field. I followed one back."),
                me("I haven't noticed them do that."), say(ELNOCK, "That's why I'm the investigator and you're the adventurer."), act(() -> ask(p, n, 0)));
            case 1: return steps(me("So, what are these implings?"),
                say(ELNOCK, "That's a very interesting question. My best guess is that they are relatives to imps, which is why there are imps here as well. Implings do appear to like collecting objects and, as my clients have noted, have no concept of ownership. However, I do not sense any malicious intent. It is my observation that they collect things that other creatures want, rather than they want them themselves. It seems to provide them with sustenance."),
                me("So they feed off our desire for things?"),
                say(ELNOCK, "Possibly. Either way, it seems that they almost exclusively collect things that people want, except their younglings who I infer haven't learnt the best things to collect yet."),
                me("So the more experienced implings have the more desirable items?"), say(ELNOCK, "That is my observation. Yes."), act(() -> ask(p, n, 1)));
            case 2: return steps(me("Can I catch these implings, then?"),
                say(ELNOCK, "Indeed you may. In fact I encourage it. You will, however, require some equipment."), act(() -> howTo(p, n)));
            default: return steps(say(ELNOCK, "Have you indeed? Well, that may well be true, though bear in mind that implings are quite small so they are unlikely to be lugging a sizeable shield around with them. However, since it seems that dragon items are"),
                say(ELNOCK, "very desirable to humans then it certainly is possible that the most expert implings may try to obtain such equipment."),
                me("So, it's true then? Cool!"),
                say(ELNOCK, "I should warn you, though, if the impling is strong enough to collect dragon equipment, then you will have to be very skilled at hunting implings in order to catch them."),
                act(() -> ask(p, n, 3)));
        }
    }

    static List<Step> howTo(Player p, NPC n) {
        return steps(say(ELNOCK, "In Puro-Puro, you will need a butterfly net to catch an impling and at least one special impling jar to store them in. You will also require some experience as a Hunter, since these creatures are elusive. The more immature implings require less experience, but some of the rarer implings are extraordinarily hard to find and catch. Some of these implings have escaped to Gielinor, but have been exhausted by the journey. Assuming you are experienced enough, you can catch them without needing any equipment. Once you have caught an impling in a jar, you can break the jar open to obtain the impling's object, or you can exchange certain combinations of jars with me. I will then return the jars to my clients. In exchange, I will provide equipment that helps you hunt implings and butterflies more effectively. But beware: imps in the maze do not like their kind being captured, and will attempt to steal any full jars you have on you, setting the implings free."),
            act(() -> more(p, n)));
    }

    static List<Step> more(Player p, NPC n) {
        return steps(menu("Select an option", labels("Tell me more about these jars.", "Tell me more about these thieving imps.", "So, what's this equipment you can provide, then?", "Do you have some spare equipment I can use?"),
            steps(say(ELNOCK, "You cannot use an ordinary butterfly jar as a container, as the implings escape from them with ease. I have, however, done some investigating and come up with a solution: if a butterfly jar is coated with a thin layer of a substance that is noxious to them, implings become incapable of escape."),
                me("What substance is that, then?"),
                say(ELNOCK, "I have tried a few experiments with the help of a friend back home, and it turns out that a combination of anchovy oil and flowers - marigolds, rosemary or nasturtiums - will work."),
                me("How do you make anchovy oil then?"), say(ELNOCK, "I'd grind up some cooked anchovies and pass them through a sieve."),
                me("Where do I make these jars?"), say(ELNOCK, "Well, I believe there is a chemist in Rimmington that has a small still that you could use."),
                me("Is there anywhere I can buy these jars?"),
                say(ELNOCK, "Well, I may be able to sell you a few, although I don't have an infinite supply. I can also offer several empty jars in exchange for any full ones you have."),
                act(() -> more(p, n))),
            steps(say(ELNOCK, "Imps and implings appear to be related, and the imps here are quite protective of their smaller relations. If you allow them to get too close then they will attempt to steal jarred implings from your pack, if you have them. They will then set them free, dropping your jar on the floor. So, if you're quick, you may be able to catch it again. I have some impling deterrent which I may trade if you prove that you can catch implings well."),
                act(() -> more(p, n))),
            steps(say(ELNOCK, "I have been given permission by my clients to give three pieces of equipment to able hunters. Firstly, I have some imp deterrent. If you bring me three baby implings, two young implings and one gourmet impling already jarred, I will give you a vial. Imps don't like the smell, so they will be less likely to steal jarred implings from you. Secondly, I have magical butterfly nets. If you bring me three gourmet implings, two earth implings and one essence impling I will give you a new net. It will help you catch both implings and butterflies. Lastly, I have magical jar generators. If you bring me three essence implings, two eclectic implings and one nature impling I will give you a jar generator. This object will create either butterfly or impling jars (up to a limited number of charges) without having to carry a pack full of them."),
                act(() -> more(p, n))),
            steps(act(() -> spare(p)))));
    }

    /** Transcript "Do you have some spare equipment I can use?" (also the Quick-start option): a butterfly net and seven impling jars, once. */
    static List<Step> spare(Player p) {
        if (Native950HunterSkills15.flag(p, Native950HunterSkills15.FLAG_SPARE_CLAIMED))
            return steps(say(ELNOCK, "I have already given you some equipment. If you are ready to start hunting implings, then enter the main part of the maze. Just push through the wheat that surrounds the centre of the maze and get catching!"));
        return steps(say(ELNOCK, "Yes! I have some spare equipment for you."),
            act(() -> {
                Item[] kit = {new Item(NET, 1), new Item(JAR, 7)};
                if (Native950HunterSkills15.flag(p, Native950HunterSkills15.FLAG_SPARE_CLAIMED)) return steps(END);
                if (!Native950Skilling.canGiveItems(p, kit) || !Native950Skilling.giveItems(p, kit)) return steps(box("You do not have enough room in your backpack."), END); // APPROX wording
                Native950HunterSkills15.setFlag(p, Native950HunterSkills15.FLAG_SPARE_CLAIMED);
                return steps(say(ELNOCK, "There you go. You have everything you need now. If you are ready to start hunting implings, then enter the main part of the maze. Just push through the wheat that surrounds the centre of the maze and get catching!"),
                    me("Thanks, I'll get going."));
            }));
    }

    // ------------------------------------------------------------------ Elnock's Backup Supply

    /**
     * Wiki "Elnock's Backup Supply": "Impling jar | stock=10 | sell=1" - the store opened by Trade, by "Can I buy a few impling
     * jars?" and by the exchange's Go To Shop. data/items/shops.json row 2370 (appended), opened on the ordinary native store
     * screen exactly as Native950Shops opens a data-keyed store (merchant bound, facing locked). APPROX (wiki silent on the
     * clock): the ten jars restock at the store system's normal rate rather than "a day".
     */
    static final int BACKUP_SUPPLY = 2370;
    static boolean openShop(Player p, NPC n) {
        if (!Native950ThievingHunterAssets.ready(p) || n == null || n.hasFinished()) return false;
        if (!com.rs.utils.data.parsers.misc.ShopsDataParser.openShop(p, BACKUP_SUPPLY)) return false;
        Native950ShopTransactions.bindMerchant(p, n); Native950FaceLock.lock(p, n);
        return true;
    }

    // ------------------------------------------------------------------ Elnock's Exchange (interface 540)

    static final class View { final NPC npc; int selected = -1; View(NPC npc) { this.npc = npc; } }
    static View view(Player p) { Object v = p == null ? null : p.getTemporaryAttributtes().get(VIEW); return v instanceof View ? (View) v : null; }
    static boolean exchangeOpen(Player p) { return view(p) != null && Native950InventionScreens.isOpen(p, EXCHANGE); }

    static boolean openExchange(Player p, NPC n) {
        if (!Native950ThievingHunterAssets.ready(p) || !Native950InventionScreens.centralFree(p) && !exchangeOpen(p)) return false;
        Native950InventionScreens.openCentral(p, EXCHANGE, 220, 290); // APPROX geometry: the row column is 250 tall plus the title bar
        p.getTemporaryAttributtes().put(VIEW, new View(n));
        for (int c : new int[]{37, 38, 39, 40, 53, 55, 49}) Native950InventionScreens.send(p, Native950Packets.interfaceEvents(EXCHANGE, c, -1, -1, 2));
        return true;
    }

    static void closeExchange(Player p) {
        if (p.getTemporaryAttributtes().remove(VIEW) == null) return;
        Native950InventionScreens.closeCentral(p, EXCHANGE);
    }

    static boolean handle(Player p, Native950Actions.InterfaceAction a) {
        if (a.interfaceId() != EXCHANGE) return false;
        View v = view(p);
        if (v == null || !exchangeOpen(p)) { closeExchange(p); return v != null; }
        int c = a.componentId();
        if (c >= 37 && c <= 40) { v.selected = c - 37; return true; }
        if (c == 49) { closeExchange(p); return true; }
        if (c == 55) { closeExchange(p); openShop(p, v.npc); return true; } // "Go To Shop": Elnock's Backup Supply
        if (c == 53) { if (v.selected >= 0) exchange(p, v.selected); return true; }
        return true;
    }

    /** Impling jars in Puro-Puro order of level (lowest first) - the "any impling" row trades the lowest one. */
    static final int[] JARS_BY_LEVEL = {BABY, YOUNG, GOURMET, EARTH, ESSENCE, ECLECTIC, 15513, NATURE, 11252, 11254, 13337, 31335, 11256, 15515, 15517, 32272};

    static boolean exchange(Player p, int row) {
        if (row < 0 || row >= RECIPES.length) return false;
        List<Item> in = new ArrayList<>();
        if (row == 3) { for (int jar : JARS_BY_LEVEL) if (p.getInventory().containsItem(jar, 1)) { in.add(new Item(jar, 1)); break; } }
        else for (int[] r : RECIPES[row]) in.add(new Item(r[0], r[1]));
        if (in.isEmpty()) { p.sendMessage("You don't have the required items."); return false; }
        for (Item i : in) if (p.getInventory().getAmountOf(i.getId()) < i.getAmount()) { p.sendMessage("You don't have the required items."); return false; } // 910 PuroPuro wording (APPROX)
        if (row == 2 && (p.getInventory().containsItem(JAR_GENERATOR, 1) || p.getBank().getItem(JAR_GENERATOR) != null)) {
            p.sendMessage("You can only own one jar generator at a time."); return false; // wiki Jar generator "Only one jar generator can be owned at a time" (APPROX wording)
        }
        Item[] out = {new Item(PRODUCTS[row][0], PRODUCTS[row][1])};
        Item[] cost = in.toArray(new Item[0]);
        if (!Native950Skilling.canExchange(p, cost, out) || !Native950Skilling.exchange(p, cost, out)) { p.sendMessage("You don't have enough room in your backpack."); return false; }
        p.sendMessage("You exchange the required items for: " + Native950CacheItems.definition(out[0].getId()).name.toLowerCase(java.util.Locale.ROOT) + "."); // 910 PuroPuro wording (APPROX)
        return true;
    }

    // ------------------------------------------------------------------ per-player tick: imp defenders, stale screens

    static void tick(Player p) {
        if (view(p) != null && !exchangeOpen(p)) p.getTemporaryAttributtes().remove(VIEW);
        if (p == null || !inPuroPuro(p) || DEFENDERS.isEmpty()) return;
        Object until = p.getTemporaryAttributtes().get(IMMUNE);
        long now = Native950QuestNpcs.tick();
        if (until instanceof Long && (Long) until > now) return;
        for (NPC d : DEFENDERS) {
            if (d.hasFinished() || d.getPlane() != p.getPlane() || Math.max(Math.abs(d.getX() - p.getX()), Math.abs(d.getY() - p.getY())) > 1) continue;
            int jar = lowestJar(p);
            if (jar < 0) return;
            defend(p, d, jar, rolls);
            return;
        }
    }

    /** The lowest-level jarred impling in the backpack (imp defenders "always prioritise the lowest levelled impling"). */
    static int lowestJar(Player p) { for (int jar : JARS_BY_LEVEL) if (p.getInventory().containsItem(jar, 1)) return jar; return -1; }

    /** One attempt (wiki "Imp defender evasion chance"). Returns true when the impling was freed. */
    static boolean defend(Player p, NPC defender, int jar, IntUnaryOperator rolls) {
        long now = Native950QuestNpcs.tick();
        int thieving = p.getSkills().getLevel(Skills.THIEVING);
        boolean repellent = p.getInventory().containsItem(REPELLENT, 1);
        if (repellent && rolls.applyAsInt(2) == 0) { p.getTemporaryAttributtes().put(IMMUNE, now + REPELLENT_IMMUNE_TICKS); return false; }
        int threshold = repellent ? Native950HunterChance.interpolate(177, 252, thieving) : Native950HunterChance.interpolate(80, 230, thieving);
        p.getTemporaryAttributtes().put(IMMUNE, now + IMMUNE_TICKS);
        if (rolls.applyAsInt(256) < threshold) return false;
        if (!Native950Skilling.exchange(p, new Item[]{new Item(jar, 1)}, new Item[0])) return false;
        defender.setNextForceTalk(new ForceTalk("Be free!"));
        WorldTile drop = besideFree(p, 2);
        World.addGroundItem(new Item(JAR, 1), drop, p, true, Native950Loot.PRIVATE_SECONDS, 2, Native950Loot.PUBLIC_SECONDS, false);
        Native950HunterRareImplings.Kind kind = Native950HunterRareImplings.forJar(jar);
        if (kind != null && kind.level < 50) for (int id : kind.puro) { spawnImpling(id, besideFree(p, 1)); break; } // "will not respawn if it is eclectic or higher"
        return true;
    }

    static WorldTile besideFree(Player p, int distance) {
        int[][] dirs = {{distance, 0}, {-distance, 0}, {0, distance}, {0, -distance}, {distance, distance}, {-distance, -distance}};
        for (int[] d : dirs) if (World.isFloorFree(p.getPlane(), p.getX() + d[0], p.getY() + d[1], 1)) return new WorldTile(p.getX() + d[0], p.getY() + d[1], p.getPlane());
        return new WorldTile(p);
    }

    static boolean closeModal(Player p) { if (view(p) == null) return false; closeExchange(p); return true; }
}
