package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Tears of Guthix (RS3 wiki "Tears of Guthix", "Juna", "Tears of Guthix cavern", fetched 27 Sep 2026).
 *
 * <ul>
 *   <li>Weekly (Wednesday reset). Juna ("Tell story") lets a player in once a week, and again only after gaining
 *       100,000 total experience or one quest point since the last visit (never-played players are always let in).</li>
 *   <li>Time in the cave = the player's quest points in ticks (+50 with the Quest Cape equipped).</li>
 *   <li>Nine wall segments (3 per wall of the 950 cavern at 3257-3261,9514-9520 plane 2); three streams are blue, three
 *       green, three dry. A stream stays at least 12 ticks (7.2 s), then moves with a 25% chance each tick. Collecting
 *       at a blue stream gains one tear per tick, a green stream destroys one.</li>
 *   <li>Reward: tears x 6 x min(lowest level, 30) XP (cap 50 with an ornate bowl) in the lowest skill (lowest level,
 *       ties by experience), with the wiki's per-skill message.</li>
 * </ul>
 * APPROXIMATIONS: the Tears of Guthix quest is not ported, so its requirement is waived (Native950Dnd.questDone); the
 * cavern is a shared area rather than a per-player instance; tears are counted in chat instead of the bowl interface.
 */
public final class Native950DndTearsOfGuthix implements Native950BossModule {
    static final String KEY = "dnd:tears-of-guthix", DND = "tears";
    static final int JUNA_OBJECT = 31303, WALL = 78456, BLUE = 78457, GREEN = 78463, DRY = 78469, STONE_BOWL = 4704, ORNATE_BOWL = 25433;
    static final int[] QUEST_CAPES = {9813, 10662};
    static final WorldTile JUNA = new WorldTile(3250, 9515, 2), OUTSIDE = new WorldTile(3253, 9513, 2), INSIDE = new WorldTile(3259, 9517, 2);
    static final int[][] SEGMENTS = {{3257, 9514, 1}, {3258, 9514, 1}, {3259, 9514, 1}, {3257, 9520, 3}, {3258, 9520, 3}, {3259, 9520, 3}, {3261, 9516, 0}, {3261, 9517, 0}, {3261, 9518, 0}};
    static final int MIN_STAY = 12;
    static final String[] MESSAGES = new String[Skills.SKILL_COUNT];
    static {
        MESSAGES[Skills.ATTACK] = "You feel a brief surge of aggression."; MESSAGES[Skills.STRENGTH] = "Your muscles bulge."; MESSAGES[Skills.DEFENCE] = "You feel very defensive.";
        MESSAGES[Skills.RANGE] = "Your aim improves."; MESSAGES[Skills.PRAYER] = "You feel closer to the gods."; MESSAGES[Skills.MAGIC] = "You feel magical power coursing through your body.";
        MESSAGES[Skills.HITPOINTS] = "You feel very healthy."; MESSAGES[Skills.AGILITY] = "You feel very nimble."; MESSAGES[Skills.HERBLORE] = "You gain a deep understanding of all kinds of strange plants.";
        MESSAGES[Skills.THIEVING] = "You feel your respect for others' property slipping away."; MESSAGES[Skills.CRAFTING] = "Your fingers feel nimble and suited to delicate work.";
        MESSAGES[Skills.FLETCHING] = "You gain a deep understanding of wooden sticks."; MESSAGES[Skills.MINING] = "You gain a deep understanding of the stones of the earth.";
        MESSAGES[Skills.SMITHING] = "You gain a deep understanding of all types of metal."; MESSAGES[Skills.FISHING] = "You gain a deep understanding of the creatures of the sea.";
        MESSAGES[Skills.COOKING] = "You gain knowledge about various cuisines."; MESSAGES[Skills.FIREMAKING] = "You have a brief urge to set light to something.";
        MESSAGES[Skills.WOODCUTTING] = "You gain a deep understanding of the trees of the forest."; MESSAGES[Skills.RUNECRAFTING] = "You gain a deep understanding of runes.";
        MESSAGES[Skills.SLAYER] = "You gain a deep understanding of many strange creatures."; MESSAGES[Skills.FARMING] = "You gain a deep understanding of the cycles of nature.";
        MESSAGES[Skills.CONSTRUCTION] = "You feel homesick."; MESSAGES[Skills.HUNTER] = "You briefly experience the joy of the hunt."; MESSAGES[Skills.SUMMONING] = "You feel at one with nature.";
        MESSAGES[Skills.DUNGEONEERING] = "You feel the mysteries of Daemonheim unravel."; MESSAGES[Skills.DIVINATION] = "You briefly feel the power of the anima mundi pass over you.";
        MESSAGES[Skills.INVENTION] = "You suddenly find your mind is full of ideas."; MESSAGES[Skills.ARCHAEOLOGY] = "You gain a deeper understanding of the past.";
        MESSAGES[Skills.NECROMANCY] = "You absorb some nearby necrotic energy.";
    }

    /** One player's run in the cave. */
    static final class Run { int ticksLeft, tears; }
    private static final Object RUN = new Object();

    /** 0 = dry, 1 = blue, 2 = green per segment; and each stream's age. */
    final int[] state = new int[9];
    final int[] age = new int[9];
    final WorldObject[] shown = new WorldObject[9];
    WorldObject juna;
    boolean streamsUp;
    Native950BossRandom random;

    Native950DndTearsOfGuthix() { }
    private Native950BossRandom random() { return random != null ? random : Native950BossRandom.live(); }
    static Native950DndTearsOfGuthix live() { return Native950BSysDistractions.activity(Native950DndTearsOfGuthix.class); }

    public String key() { return KEY; }

    public void verifyCacheBindings() {
        Native950Dnd.requireObject(JUNA_OBJECT, "Juna"); Native950Dnd.requireObject(WALL, "Weeping wall");
        Native950Dnd.requireObject(BLUE, "Blue tears"); Native950Dnd.requireObject(GREEN, "Green tears"); Native950Dnd.requireObject(DRY, "Absence of tears");
        Native950Dnd.requireItem(STONE_BOWL, "Stone bowl"); Native950Dnd.requireItem(ORNATE_BOWL, "Ornate bowl");
    }

    public int[] objectIds() { return new int[]{JUNA_OBJECT, WALL}; }
    public int[] itemIds() { return new int[]{STONE_BOWL}; }

    // ------------------------------------------------------------------ world

    public int populateRegion(int region) {
        if (region != JUNA.getRegionId() || juna != null) return 0;
        placeJuna();
        return 0;
    }

    void placeJuna() {
        if (juna != null) return;
        World.getRegion(JUNA.getRegionId(), true);
        juna = new WorldObject(JUNA_OBJECT, 10, 0, JUNA.getX(), JUNA.getY(), JUNA.getPlane());
        World.spawnObject(juna);
    }

    public void worldTick() {
        if (juna == null) placeJuna();
        boolean anyone = false;
        for (Player p : World.getPlayers()) if (p != null && p.getTemporaryAttributtes().get(RUN) != null) { anyone = true; break; }
        if (!anyone) return;
        if (!streamsUp) startStreams();
        Native950BossRandom r = random();
        for (int i = 0; i < 9; i++) {
            if (state[i] == 0) continue;
            if (++age[i] >= MIN_STAY && r.chance(0.25D)) {
                int to = dryAfter(i);
                if (to >= 0) { state[to] = state[i]; age[to] = 0; state[i] = 0; age[i] = 0; show(i); show(to); }
            }
        }
    }

    /** The next dry segment after {@code i} in the walls' order (streams move in a fixed order). */
    private int dryAfter(int i) {
        int start = random().between(1, 8);
        for (int k = 0; k < 9; k++) { int j = (i + start + k) % 9; if (state[j] == 0) return j; }
        return -1;
    }

    void startStreams() {
        for (int i = 0; i < 9; i++) { state[i] = i % 3 == 0 ? 1 : i % 3 == 1 ? 2 : 0; age[i] = 0; show(i); }
        streamsUp = true;
    }

    private void show(int i) {
        int[] s = SEGMENTS[i];
        int id = state[i] == 1 ? BLUE : state[i] == 2 ? GREEN : DRY;
        shown[i] = new WorldObject(id, 10, s[2], s[0], s[1], 2);
        World.spawnObject(shown[i]);
    }

    public void worldCleared() { juna = null; streamsUp = false; }

    // ------------------------------------------------------------------ Juna

    public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (o == null) return false;
        if (o.getId() == JUNA_OBJECT) return option == 1 || option == 3;
        return o.getId() == WALL && segment(o) >= 0;
    }

    static int segment(WorldObject o) {
        for (int i = 0; i < 9; i++) if (SEGMENTS[i][0] == o.getX() && SEGMENTS[i][1] == o.getY() && o.getPlane() == 2) return i;
        return -1;
    }

    public void useObject(Player p, WorldObject o, int option) {
        if (o.getId() == WALL) { collect(p, o); return; }
        if (option == 3) { tellStory(p); return; }
        Native950Dnd.talk(p, steps(box("Juna: Tell me a story and I will let you into the cave of Guthix's tears."),
                menu("Select an option", labels("Tell a story.", "What are the tears of Guthix?", "Goodbye."),
                        steps(perform(() -> tellStory(p))),
                        steps(box("Juna: The tears of Guthix flow from the walls of this cave. Collect the blue tears and avoid the green; drinking them will teach you about your weakest skill.")),
                        steps())));
    }

    /** Why this player cannot enter now, or null. */
    String refusal(Player p) {
        if (!Native950Dnd.questDone(p, "Tears of Guthix")) return "You need to complete the Tears of Guthix quest first.";
        if (!Native950Dnd.available(p, DND, Native950Dnd.Period.WEEKLY, 1)) return "Juna: You have already told me a story this week. Come back after the weekly reset.";
        if (Native950Dnd.get(p, "tears.played") != 0) {
            double xp = Native950Dnd.totalXp(p);
            if (xp < Native950Dnd.get(p, "tears.xp") + 100_000 && Native950Dnd.questPoints(p) <= Native950Dnd.get(p, "tears.qp"))
                return "Juna: You have not had enough adventures since your last story. Gain 100,000 experience or a quest point and come back.";
        }
        if (Native950Dnd.questPoints(p) <= 0) return "Juna: You have no stories to tell me.";
        return null;
    }

    boolean tellStory(Player p) {
        String why = refusal(p);
        if (why != null) { p.sendMessage(why); return false; }
        if (!Native950Skilling.hasSpace(p, STONE_BOWL, 1)) { p.sendMessage("You need a free backpack space for the stone bowl."); return false; }
        Run run = new Run();
        run.ticksLeft = Native950Dnd.questPoints(p) + (wearingQuestCape(p) ? 50 : 0);
        p.getTemporaryAttributtes().put(RUN, run);
        Native950Skilling.giveItem(p, STONE_BOWL, 1);
        Native950Dnd.use(p, DND, Native950Dnd.Period.WEEKLY);
        Native950Dnd.put(p, "tears.played", 1);
        Native950Dnd.put(p, "tears.xp", (long) Native950Dnd.totalXp(p));
        Native950Dnd.put(p, "tears.qp", Native950Dnd.questPoints(p));
        p.getActionManager().forceStop(); p.resetWalkSteps();
        p.setNextWorldTile(new WorldTile(INSIDE));
        p.setRun(false);
        p.sendMessage("Juna lets you into the cave. You have " + run.ticksLeft + " ticks to collect the tears of Guthix.");
        return true;
    }

    static boolean wearingQuestCape(Player p) { int cape = p.getEquipment().getCapeId(); for (int id : QUEST_CAPES) if (cape == id) return true; return false; }

    static Run run(Player p) { Object r = p.getTemporaryAttributtes().get(RUN); return r instanceof Run ? (Run) r : null; }

    // ------------------------------------------------------------------ collecting

    void collect(Player p, WorldObject wall) {
        if (run(p) == null) { p.sendMessage("You need Juna's permission to collect the tears."); return; }
        p.getActionManager().setAction(new Collect(this, wall));
    }

    static final class Collect extends Action {
        final Native950DndTearsOfGuthix module; final WorldObject wall; final int segment;
        Collect(Native950DndTearsOfGuthix module, WorldObject wall) { this.module = module; this.wall = wall; this.segment = segment(wall); }
        @Override public boolean start(Player p) { if (run(p) == null || segment < 0) return false; p.setNextFaceWorldTile(wall); p.setNextAnimation(new Animation(2043)); return true; }
        @Override public boolean process(Player p) { return run(p) != null && !p.hasWalkSteps() && p.withinDistance(wall, 1); }
        @Override public int processWithDelay(Player p) {
            Run r = run(p);
            if (r == null) return -1;
            int s = module.state[segment];
            if (s == 1) r.tears++; else if (s == 2) r.tears = Math.max(0, r.tears - 1);
            p.setNextAnimation(new Animation(2043));
            return 0;
        }
        @Override public void stop(Player p) { p.setNextAnimation(new Animation(-1)); }
    }

    public void playerTick(Player p) {
        Run r = run(p);
        if (r == null) return;
        if (--r.ticksLeft > 0) return;
        finish(p, r);
    }

    /** Time is up: the tears are drunk for XP in the lowest skill and the player leaves the cave. */
    void finish(Player p, Run r) {
        p.getTemporaryAttributtes().remove(RUN);
        p.getActionManager().forceStop();
        boolean ornate = Native950Dnd.carried(p, ORNATE_BOWL) > 0;
        Native950Dnd.take(p, STONE_BOWL, Math.min(1, Native950Dnd.carried(p, STONE_BOWL)));
        int skill = lowestSkill(p);
        double xp = r.tears * xpPerTear(p.getSkills().getLevelForXp(skill), ornate);
        p.setNextWorldTile(new WorldTile(OUTSIDE));
        p.sendMessage("Your time in the cave is up. You collected " + r.tears + " tear" + (r.tears == 1 ? "" : "s") + ".");
        if (xp > 0) { Native950Dnd.xp(p, skill, xp); p.sendMessage(MESSAGES[skill]); }
        Native950Dnd.put(p, "tears.last", r.tears);
    }

    /** Wiki "Rewards": x = level x 6, the level capped at 30 (50 with an ornate bowl). */
    static double xpPerTear(int level, boolean ornate) { return 6.0 * Math.min(level, ornate ? 50 : 30); }

    /** The skill with the lowest level, ties broken by the lowest experience. */
    static int lowestSkill(Player p) {
        int best = 0; int bestLevel = Integer.MAX_VALUE; double bestXp = Double.MAX_VALUE;
        for (int s = 0; s < Skills.SKILL_COUNT; s++) {
            if(s==Skills.INVENTION&&!Native950InventionTutorial.mayGainXp(p))continue;
            int level = p.getSkills().getLevelForXp(s); double xp = p.getSkills().getXp(s);
            if (level < bestLevel || level == bestLevel && xp < bestXp) { best = s; bestLevel = level; bestXp = xp; }
        }
        return best;
    }

    public void onLogout(Player p) {
        Run r = run(p);
        if (r != null) { p.getTemporaryAttributtes().remove(RUN); p.setLocation(new WorldTile(OUTSIDE)); Native950Dnd.take(p, STONE_BOWL, Math.min(1, Native950Dnd.carried(p, STONE_BOWL))); }
    }

    public boolean handlesItem(Player p, int id, String option) { return false; }

    public String describe(Player p) { Run r = p == null ? null : run(p); return r == null ? "" : "Tears of Guthix: " + r.tears + " tears, " + r.ticksLeft + " ticks left"; }
}
