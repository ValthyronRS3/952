package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntUnaryOperator;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * big8 PASS 2 (arc): Birds of the Arc (RS3 wiki <i>The Arc/Birds</i>, the rotation data of <i>Module:Rotations/js</i>
 * {@code arcbirds}, <i>Odd Billy</i>, <i>Transcript:Odd Billy</i>, <i>Iago</i>).
 *
 * <p>Sixteen birds (cache 23540-23555, [Inspect]) are noted in the Arc journal when inspected (tag 65
 * {@code birdsSpotted} bits 0-15; bit 16 Odd Billy met, bit 17 Iago given). They come three ways:
 * <ul>
 *   <li><b>Island birds</b> "spawn on specific days, every 30.5 minutes. They stay active for 10 minutes, and are
 *       synchronised across all worlds": from the module's week start 2025-08-25 00:00 UTC, the bird's weekday brings 48
 *       spawns 30 min 30.212 s apart, each up 9 min 57 s - Monday the Crested Sillago Snatcher (Whale's Maw), Tuesday the
 *       Shrine Ibis (Aminishi) and the Dusky Wigglebill, Wednesday the Gongdung Peligorn (Goshima), Thursday the Cyclosis
 *       Cockatiel, Friday the Titchy Tinamou (The Islands That Once Were Turtles), Saturday the Tuai Leit Toucan, Sunday
 *       the Waiko Warbler; at the wiki's map pins (the population table's rows, which the standing population leaves to
 *       this class). APPROXIMATION: the Wigglebill's pin is in Aminishi's spirit realm "at dusk", which is not native;
 *       it stands at that pin in the ordinary realm on Tuesdays.</li>
 *   <li><b>Skill birds</b> appear beside the player for 10 minutes: foraging mushroom clusters or berry bushes 1/800
 *       (Pumpkin Limpkin), siphoning springs 1/600 (Cyansoul Kakapo), hunting tortles 1/200 (Tortleshell Plover),
 *       cooking arc gumbo 1/40 or shark soup 1/10 (Azure Parrot), mining sea salt or alaea salt 1/200 (Awah Guan), cutting
 *       bamboo or golden bamboo 1/200 (Great Pecker).</li>
 *   <li><b>Uncharted birds</b>: "about a 10% chance" an uncharted isle is a bird's, and "If an island can spawn one of the
 *       birds, it will always spawn that bird on the relevant days": the Fluffy Jublet and the Cocoa Macaw on Mondays,
 *       Wednesdays, Fridays, Saturdays and Sundays, the Titchy Tinamou on Tuesdays and Thursdays (the rotation table).
 *       The island and its bird follow from the voyage's seed (a claimed island keeps its bird).</li>
 * </ul>
 * Odd Billy (23409, northern Cyclosis) asks for the notes and, when all sixteen are in the journal, gives Iago (item
 * 38853) - the transcript's lines. ASSUMPTION: the transcript covers 0, 4-6, 8-13 and 16 birds; 1-7 use the "a few"
 * lines and 8-15 the "lots" lines.
 */
final class Native950ArcBirds {
    static final int FIRST = 23540, LAST = 23555, ODD_BILLY = 23409, IAGO = 38853, BAMBOO = 37770;
    static final int ALL_BIRDS = 0xFFFF, MET_BILLY = 1 << 16, IAGO_GIVEN = 1 << 17;
    static final long WEEK_START = 1_756_080_000_000L, DAY = 86_400_000L, WEEK = 7 * DAY, EVERY = 1_830_212L, ACTIVE = 597_000L;
    static final int SPAWNS = 48, LINGER_TICKS = 1000;

    enum Bird {
        COCKATIEL(23540, 3), LIMPKIN(23541, -1), KAKAPO(23542, -1), PLOVER(23543, -1), WIGGLEBILL(23544, 1), TINAMOU(23545, 4),
        PARROT(23546, -1), GUAN(23547, -1), PECKER(23548, -1), TOUCAN(23549, 5), WARBLER(23550, 6), JUBLET(23551, -1),
        MACAW(23552, -1), PELIGORN(23553, 2), SNATCHER(23554, 0), IBIS(23555, 1);

        /** The NPC and the island rotation's weekday (0 Monday .. 6 Sunday), or -1. */
        final int npc, day;
        Bird(int npc, int day) { this.npc = npc; this.day = day; }
        int bit() { return 1 << (npc - FIRST); }
        static Bird of(int npc) { return npc >= FIRST && npc <= LAST ? BY_NPC[npc - FIRST] : null; }
        private static final Bird[] BY_NPC = new Bird[16];
        static { for (Bird b : values()) BY_NPC[b.npc - FIRST] = b; }
    }

    /** What calls a skill bird, and the wiki's 1-in-N per success. */
    enum Trigger {
        FORAGE(Bird.LIMPKIN, 800), SIPHON(Bird.KAKAPO, 600), TORTLE(Bird.PLOVER, 200), GUMBO(Bird.PARROT, 40), SOUP(Bird.PARROT, 10),
        SALT(Bird.GUAN, 200), BAMBOO(Bird.PECKER, 200);
        final Bird bird; final int odds;
        Trigger(Bird bird, int odds) { this.bird = bird; this.odds = odds; }
    }

    static volatile IntUnaryOperator random = bound -> java.util.concurrent.ThreadLocalRandom.current().nextInt(bound);

    private static final Map<Native950ArcPopulation.Row, NPC> ISLAND = new IdentityHashMap<>();
    private static final Map<NPC, Long> SKILL = new IdentityHashMap<>();
    private static final Map<Player, Integer> BAMBOO_HELD = new java.util.WeakHashMap<>();
    private static long ticks;

    private Native950ArcBirds() { }

    static boolean isBird(int npc) { return npc >= FIRST && npc <= LAST; }

    /** Island birds come and go on the rotation: the standing population leaves their rows to this class. */
    static boolean timed(int npc) { Bird b = Bird.of(npc); return b != null && b.day >= 0; }

    /** 0 Monday .. 6 Sunday of a UTC instant (1970-01-01 was a Thursday). */
    static int weekday(long millis) { return (int) Math.floorMod(Math.floorDiv(millis, DAY) + 3, 7); }

    /** Whether an island bird's spawn is up at {@code millis}. */
    static boolean active(Bird b, long millis) {
        if (b.day < 0) return false;
        long offset = Math.floorMod(millis - WEEK_START - b.day * DAY, WEEK);
        return offset < SPAWNS * EVERY && offset % EVERY < ACTIVE;
    }

    /** The bird an uncharted isle can hold ({@link Bird#JUBLET}, {@link Bird#MACAW} or {@link Bird#TINAMOU}), or null. */
    static Bird unchartedBird(long seed) {
        java.util.Random r = new java.util.Random(seed * 0x2545F4914F6CDD1DL + 0xB12DL);
        if (r.nextInt(10) != 0) return null;
        Bird[] kinds = {Bird.JUBLET, Bird.MACAW, Bird.TINAMOU};
        return kinds[r.nextInt(3)];
    }

    /** Whether an uncharted bird spawns on this weekday (the rotation table's "Uncharted Islands" column). */
    static boolean unchartedDay(Bird b, int weekday) {
        boolean tueThu = weekday == 1 || weekday == 3;
        return b == Bird.TINAMOU ? tueThu : !tueThu;
    }

    // ------------------------------------------------------------------ spawning

    static synchronized void worldTick() {
        ticks++;
        long now = Native950ArcState.clock.getAsLong();
        for (Native950ArcPopulation.Row r : Native950ArcPopulation.rows()) {
            Bird b = Bird.of(r.npcId);
            if (b == null || b.day < 0) continue;
            NPC live = ISLAND.get(r);
            boolean up = active(b, now);
            if (up && (live == null || live.hasFinished())) { NPC n = spawn(b.npc, new WorldTile(r.x, r.y, r.plane)); if (n != null) ISLAND.put(r, n); }
            else if (!up && live != null) { remove(live); ISLAND.remove(r); }
        }
        for (Map.Entry<NPC, Long> e : new java.util.ArrayList<>(SKILL.entrySet()))
            if (e.getValue() <= ticks || e.getKey().hasFinished()) { remove(e.getKey()); SKILL.remove(e.getKey()); }
    }

    static synchronized void worldCleared() { ISLAND.clear(); SKILL.clear(); ticks = 0; }

    /** The island birds up now (for the journal page and tests). */
    static synchronized List<NPC> islandBirds() { return new java.util.ArrayList<>(ISLAND.values()); }
    static synchronized List<NPC> skillBirds() { return new java.util.ArrayList<>(SKILL.keySet()); }

    private static NPC spawn(int npc, WorldTile pin) {
        try {
            World.getRegion(pin.getRegionId(), true);
            WorldTile t = World.isFloorFree(pin.getPlane(), pin.getX(), pin.getY(), 1) ? pin : Native950ArcPortals.beside(pin);
            NPC n = NPC.createNative950Diagnostic(npc, t);
            Native950World.getInstance().addAuthoredNpc(n, null, 0);
            return n;
        } catch (RuntimeException refused) { return null; }
    }

    private static void remove(NPC n) {
        if (Native950ArcUncharted.forgetKami(n)) return; // an uncharted isle's bird leaves with its instance
        Native950World.getInstance().removeAuthoredNpc(n);
        World.removeNative950Npc(n);
    }

    /** A skilling success: the trigger's bird may land beside the player for 10 minutes. */
    static synchronized void skill(Player p, Trigger t) {
        if (p == null || random.applyAsInt(t.odds) != 0) return;
        for (NPC n : SKILL.keySet()) if (n.getId() == t.bird.npc && !n.hasFinished() && n.withinDistance(p, 16)) return;
        Native950ArcUncharted.Visit v = Native950ArcUncharted.visit(p);
        NPC n;
        if (v != null) {
            int[] at = Native950ArcJournal.besideLocal(p, v.instance);
            if (at == null) return;
            n = v.instance.spawnLocal(t.bird.npc, at[0], at[1], p.getPlane());
        } else {
            if (!Native950ArcTravel.inArc(p)) return;
            n = spawn(t.bird.npc, Native950ArcPortals.beside(new WorldTile(p)));
        }
        if (n == null) return;
        SKILL.put(n, ticks + LINGER_TICKS);
        p.sendMessage("A " + n.getName() + " lands nearby.");
    }

    /** Woodcutting's bamboo (a native action): each bamboo gained in the Arc while an action runs is a chop. */
    static void playerTick(Player p) {
        int held = p.getInventory().getAmountOf(BAMBOO);
        Integer before = BAMBOO_HELD.put(p, held);
        if (before == null || held <= before || p.getActionManager().getAction() == null) return;
        if (!Native950ArcTravel.inArc(p) && Native950ArcUncharted.visit(p) == null) return;
        for (int i = before; i < held; i++) skill(p, Trigger.BAMBOO);
    }

    /** An uncharted isle's bird, placed when the island is landed on (if the seed's island has one and it is its day). */
    static NPC landed(Native950ArcUncharted.Plan plan, Native950Instances.Instance instance) {
        if (plan.castaway >= 0 || plan.free == null) return null;
        Bird b = unchartedBird(plan.seed);
        if (b == null || !unchartedDay(b, weekday(Native950ArcState.clock.getAsLong()))) return null;
        int[] t = Native950ArcUncharted.takeTile(plan.free, plan.used, 1);
        return t == null ? null : instance.spawnLocal(b.npc, t[0], t[1], 0);
    }

    // ------------------------------------------------------------------ spotting and Odd Billy

    static int spotted(Native950ArcState s) { return Integer.bitCount(s.birdsSpotted & ALL_BIRDS); }

    /** "Inspect": the bird goes in the journal. */
    static void inspect(Player p, NPC n) {
        Bird b = Bird.of(n.getId());
        if (b == null) return;
        Native950ArcState s = Native950ArcState.get(p);
        boolean fresh = (s.birdsSpotted & b.bit()) == 0;
        if (fresh) { s.birdsSpotted |= b.bit(); s.save(p); }
        p.sendMessage(fresh ? "You spot a " + n.getName() + " and note it in your Arc journal (" + spotted(s) + " of 16 birds)."
                : "You have already noted the " + n.getName() + " in your Arc journal.");
        if (fresh && spotted(s) == 16) p.sendMessage("You have noted every bird of the Arc. Odd Billy on Cyclosis will want to see this.");
    }

    static void billy(Player p, NPC billy) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> {
            Native950ArcState s = Native950ArcState.get(p);
            int n = spotted(s);
            if ((s.birdsSpotted & MET_BILLY) == 0) {
                List<Step> steps = steps(say(ODD_BILLY, "Skreeeee! An adventurer! Perfect! You must assist me!"), me("What do you need?"),
                        say(ODD_BILLY, "I study all things with feathers. I've travelled the world to make a compendium of all bird life!"),
                        say(ODD_BILLY, "There's just one small problem..."), me("What's wrong?"),
                        say(ODD_BILLY, "Skreeeee! Pirates! Pirates are what's wrong! I often stow away on boats to get around, but one day I lost all my notes on the Arc region in an...unwanted visit."),
                        me("Sorry to hear that. How can I help?"),
                        say(ODD_BILLY, "Skreeeee! I only need you to observe any tropical birds you see and take some notes! Nothing too taxing!"));
                if (n == 0) steps.add(me("That seems easy enough! Sure. Count me in."));
                else { steps.add(me("Maybe you should take a look at this...")); steps.add(box("You show him your journal.")); steps.add(say(ODD_BILLY, "Skreeeee! BRILLIANT! That's a great start!")); steps.add(me("Count me in, though. I'll continue to look for more.")); }
                steps.add(say(ODD_BILLY, "Skreeeee! THIS IS THE BEST DAY EVER! Another adventurer on my list of lackeys!"));
                steps.add(say(ODD_BILLY, "I mean, thank you for your help! Skreeeee..."));
                steps.add(perform(() -> { Native950ArcState st = Native950ArcState.get(p); st.birdsSpotted |= MET_BILLY; st.save(p); }));
                return steps;
            }
            if (n >= 16 && (s.birdsSpotted & IAGO_GIVEN) == 0) return steps(
                    say(ODD_BILLY, "Skreeeee! Have you found any more birds yet?"), me("Yes, sixteen! Here, take a look!"), box("You show him your journal."),
                    say(ODD_BILLY, "Skreeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeee!"), me("..."), say(ODD_BILLY, "Skreeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeee!"), me("... Are you okay?"),
                    say(ODD_BILLY, "You've done it! These are all the birds I ever found in the Arc! Thank you, thank you, thank you! Skreeee!"), me("No problem!"),
                    say(ODD_BILLY, "Please take this beautiful specimen as a reward!"),
                    act(() -> {
                        if (!Native950Skilling.giveItem(p, IAGO, 1)) return steps(box("You need a free backpack space for Iago."));
                        Native950ArcState st = Native950ArcState.get(p); st.birdsSpotted |= IAGO_GIVEN; st.save(p);
                        p.sendMessage("<col=00ff00>You have unlocked Iago, a colourful tropical bird, as a pet.");
                        p.sendMessage("You have unlocked a new pet!");
                        return steps(me("Skreee!"));
                    }));
            if (n >= 16) return steps(say(ODD_BILLY, "Skreeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeee!"), me("..."), me("Hey again..."),
                    say(ODD_BILLY, "Thanks again, adventurer. I'm still compiling all of your lovely notes and drawings. Skreeeee!"));
            if (n == 0) return steps(say(ODD_BILLY, "Skreeeee! Have you found any birds yet?"), me("None so far! I'll keep looking, I promise."));
            if (n < 8) return steps(say(ODD_BILLY, "Skreeeee! Have you found any more birds yet?"), me("A few. I'll keep looking, I promise."),
                    say(ODD_BILLY, "Skreeeee! Good job! Some only appear in particular areas on certain days!"), me("Thanks for the advice!"));
            return steps(say(ODD_BILLY, "Skreeeee! Have you found any more birds yet?"), me("Yes, lots. Here, take a look!"), box("You show him your journal."),
                    say(ODD_BILLY, "Skreeeee! Excellent! That's almost all of the ones I've ever seen!"),
                    say(ODD_BILLY, "Some birds only appear in particular areas on certain days, some appear while gathering resources, and some are only found way out in the uncharted isles."),
                    me("Thanks for the advice!"));
        }, () -> p.withinDistance(billy, 4) && !billy.hasFinished()));
    }
}
