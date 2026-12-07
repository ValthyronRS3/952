package com.rs.game.player.client;

import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.ForceTalk;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.rs.game.player.client.Native950QDemonSlayer.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Demon Slayer: the Silverlight Crypt beneath the Varrock Saradominist church (RS3 wiki "Silverlight Crypt", map square
 * 10333, pinned), entered through trapdoor 82059 as a private instance, one per player. The three spirits, the Trial of the
 * Mind (dialogue), the Trial of Faith (the invisible path across the northern chasm, checked tile by tile after every move)
 * and the Trial of the Body (ten skeletons rising 2 / 3 / 5 from their bone piles), then the altar.
 *
 * <p>Tiles are SOURCE tiles of square 10333 (the instance copies it unrotated); {@link #tile} maps them into the instance.
 * The chasm and its path come from the cache map (collision probe {@code tools/quests100/DemonSlayerMapProbe.java reach}):
 * the walkable 6x6 pit 2589-2594 x 5996-6001 behind the doorway 2592,5995, the single gap 2590,6002 in the far edge, and
 * the far ledge from 6003; the wiki's path (3 N, 2 E, 3 N, 2 W, 1 S, 2 W, 4 N from the step 2592,5994) fits it exactly.
 * The spirits' and bone piles' tiles are not published anywhere (no map pins) and were chosen on free floor in each chamber.
 */
final class Native950QDemonSlayerSilverlight implements Native950QuestInstances.Callbacks {
    static final WorldTile ENTRY = new WorldTile(2592, 5960, 0), LADDER = new WorldTile(2592, 5959, 0), ALTAR = new WorldTile(2590, 5981, 0);
    static final Native950Instances.Template TEMPLATE = new Native950Instances.Template("demon-slayer-silverlight-crypt", ENTRY,
            new Native950Instances.Copy(320, 744, 8, 8, 0, 0, 0, 0, 0));
    /** Where the spirits first wait (south room), guard their trials, and wait by the altar. Body, Mind, Faith. */
    static final int[][] SPIRIT_START = {{2591, 5966}, {2593, 5966}, {2592, 5967}}, SPIRIT_TRIAL = {{2574, 5983}, {2610, 5983}, {2593, 5993}},
            SPIRIT_ALTAR = {{2588, 5983}, {2596, 5983}, {2592, 5987}};
    static final int[] SPIRITS_BY_TRIAL = {SPIRIT_BODY, SPIRIT_MIND, SPIRIT_FAITH}, TRIAL_BITS = {BODY, MIND, FAITH};
    /** The ten bone piles of the western chamber in rising order: waves of 2, 3 and 5 (wiki "Skeleton (Demon Slayer)"). */
    static final int[][] BONES = {{2572, 5987}, {2570, 5979}, {2566, 5984}, {2578, 5988}, {2578, 5978}, {2566, 5982}, {2576, 5989}, {2574, 5977}, {2580, 5986}, {2580, 5980}};
    static final int[] WAVE_END = {2, 5, 10};
    /** The Trial of Faith: PATH[0] is the step behind the spirit; PATH[17] the far ledge. */
    static final int[][] PATH = {{2592, 5994}, {2592, 5995}, {2592, 5996}, {2592, 5997}, {2593, 5997}, {2594, 5997}, {2594, 5998}, {2594, 5999},
            {2594, 6000}, {2593, 6000}, {2592, 6000}, {2592, 5999}, {2591, 5999}, {2590, 5999}, {2590, 6000}, {2590, 6001}, {2590, 6002}, {2590, 6003}};
    static final int[] FALL_TO = {2592, 5993};
    static final String CALM = "An aura of calm enshrouds you, and you feel compelled to walk.", THIN_AIR = "You feel your feet pass through thin air...",
            CALM_FADES = "The unnatural calm fades. You can run again.", SPIRIT_OF_THE_FAITH = "Spirit of the Faith: ";

    private static final Map<Player, Native950QDemonSlayerSilverlight> LIVE = new IdentityHashMap<>();

    final Native950QDemonSlayer q; final Player p; Native950Instances.Instance instance;
    final NPC[] spirits = new NPC[3];
    final NPC[] piles = new NPC[10], skeletons = new NPC[10];
    /** Spirits that teleported during a conversation: that conversation may finish without them. */
    final Set<NPC> teleported = Collections.newSetFromMap(new IdentityHashMap<>());
    boolean faithTrial, calm, wasRunning, wavePending, bodyPassedPending;
    int pathIndex = -1;
    final List<NPC> corpses = new ArrayList<>();
    final Map<NPC, Long> deadSince = new IdentityHashMap<>();

    private Native950QDemonSlayerSilverlight(Native950QDemonSlayer q, Player p) { this.q = q; this.p = p; }

    // ================================================================================================ tiles
    WorldTile tile(int x, int y) { return instance.tileOf(new WorldTile(x, y, 0)); }
    WorldTile tile(int[] xy) { return tile(xy[0], xy[1]); }
    static int[] source(Native950Instances.Instance i, WorldTile t) {
        Native950Instances.Copy c = i.template().copies().get(0);
        return new int[]{t.getX() - ((i.regionId() >> 8) << 6) + (c.sourceChunkX << 3), t.getY() - ((i.regionId() & 255) << 6) + (c.sourceChunkY << 3)};
    }
    boolean inside() { return instance != null && !instance.released() && instance.containsTile(p) && Native950Instances.of(p) == instance; }
    static Native950QDemonSlayerSilverlight of(Player p) { Native950QDemonSlayerSilverlight c = LIVE.get(p); return c != null && c.inside() ? c : null; }
    static boolean owns(Player p, NPC n) { Native950QDemonSlayerSilverlight c = of(p); return c != null && c.instance.npcs().contains(n); }
    static boolean inAnyCrypt(NPC n) { for (Native950QDemonSlayerSilverlight c : LIVE.values()) if (c.instance != null && c.instance.npcs().contains(n)) return true; return false; }
    static void forget(Player p) {
        Native950QDemonSlayerSilverlight c = LIVE.remove(p);
        if (c != null && c.calm) p.setRunHidden(c.wasRunning);
        Native950QDemonSlayer.safeDeath(p);
    }

    // ================================================================================================ entering and leaving
    static void enter(Native950QDemonSlayer q, Player p) {
        if (!q.valid(p) || q.stage(p) < STARTED || q.stage(p) >= SILVERLIGHT_CLAIMED) return;
        Native950Instances.sweep(p); // the session does this every tick; an owner who already left releases their old square
        if (Native950Instances.of(p) != null) { p.sendMessage("You can't do that right now."); return; }
        forget(p);
        Native950QDemonSlayerSilverlight c = new Native950QDemonSlayerSilverlight(q, p);
        c.instance = Native950QuestInstances.enter(p, TEMPLATE, c);
        LIVE.put(p, c);
        Native950QDemonSlayer.safeDeath(p);                                  // "Dying in either crypt is now considered a safe death."
        c.populate();
        q.refreshGuide(p);
    }

    static void climbUp(Native950QDemonSlayer q, Player p) {
        Native950QDemonSlayerSilverlight c = LIVE.get(p);
        if (c != null && c.inside()) { Native950QuestInstances.leave(p); return; }
        // the uninstanced copy of the square (a developer teleport): back to the church trapdoor
        if (p.getNextWorldTile() == null) p.setNextWorldTile(new WorldTile(3250, 3477, 0));
    }

    private NPC spawn(int id, int[] xy) { return Native950QuestInstances.spawn(instance, id, new WorldTile(xy[0], xy[1], 0), null); }

    /** Everything the saved row says is here: the spirits where they wait, the unraised bone piles, the altar's form. */
    void populate() {
        int stage = q.stage(p), flags = q.questFlags(p);
        for (int t = 0; t < 3; t++) {
            if (stage == STARTED) spirits[t] = spawn(SPIRITS_BY_TRIAL[t], SPIRIT_START[t]);
            else if (stage == SPIRITS) spirits[t] = spawn(SPIRITS_BY_TRIAL[t], (flags & TRIAL_BITS[t]) != 0 ? SPIRIT_ALTAR[t] : SPIRIT_TRIAL[t]);
            else if (stage == TRIALS_PASSED) spirits[t] = spawn(SPIRITS_BY_TRIAL[t], SPIRIT_ALTAR[t]);
        }
        if (stage <= SPIRITS && (flags & BODY) == 0) for (int i = bodyKills(flags); i < SKELETONS; i++) piles[i] = spawn(BONE_PILE, BONES[i]);
        if (stage >= BARRIER_BROKEN) altar(stage >= SILVERLIGHT_CLAIMED ? ALTAR_EMPTY : ALTAR_OPEN);
    }

    /** The altar's form in this private copy: the spirits' barrier, the barrier broken, or Silverlight taken. */
    void altar(int form) { World.spawnObject(new WorldObject(form, 10, 0, tile(ALTAR.getX(), ALTAR.getY()))); }

    void teleport(int trial, int[] to) {
        NPC old = spirits[trial];
        if (old != null) { teleported.add(old); instance.remove(old); }
        spirits[trial] = to == null ? null : spawn(SPIRITS_BY_TRIAL[trial], to);
    }

    /** Released: forget this encounter if it is still the live one; either way the declaration is recomputed (round 2). */
    @Override public void released(Native950Instances.Instance i) { if (LIVE.get(p) == this) forget(p); else Native950QDemonSlayer.safeDeath(p); }

    // ================================================================================================ the spirits
    static int trialOf(int npcId) { for (int t = 0; t < 3; t++) if (SPIRITS_BY_TRIAL[t] == npcId) return t; return -1; }

    static void talk(Native950QDemonSlayer q, Player p, NPC n) {
        Native950QDemonSlayerSilverlight c = of(p);
        if (c == null || !c.instance.npcs().contains(n)) return;
        Native950FaceLock.lock(p, n);
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> c.spiritScript(n),
                () -> c.inside() && q.valid(p) && (Native950QuestReach.nearNpc(p, n) || c.teleported.contains(n))));
    }

    private List<Step> spiritScript(NPC n) {
        int stage = q.stage(p), flags = q.questFlags(p), t = trialOf(n.getId());
        if (stage == STARTED) return welcome();
        if (stage == TRIALS_PASSED) return allPassed();
        if (stage != SPIRITS || t < 0) return steps(END);
        if ((flags & TRIAL_BITS[t]) != 0) return steps(say(n.getId(), "You have completed my trial.<br>Visit the other spirits, and complete theirs."));
        switch (t) {
            case 0: return body(n);
            case 1: return mind(n);
            default: return faith(n);
        }
    }

    private List<Step> welcome() {
        return steps(say(SPIRIT_BODY, "Welcome."), say(SPIRIT_FAITH, "Welcome."), say(SPIRIT_MIND, "Welcome."), welcomeMenu());
    }
    private Step welcomeMenu() {
        return menu("Select an Option", labels("I come seeking Silverlight.", "Who are you?", "Aah! That's creepy!", "Goodbye."),
                steps(say(SPIRIT_BODY, "If you wish to wield Silverlight, you must pass the three trials."),
                        say(SPIRIT_FAITH, "The Trial of the Body, in the west.<br />The Trial of Faith, in the north.<br />The Trial of the Mind, in the east."),
                        say(SPIRIT_MIND, "Seek us there when you are ready."),
                        perform(() -> {
                            if (!q.at(p, STARTED)) return;
                            q.set(p, SPIRITS, 0);
                            for (int t = 0; t < 3; t++) teleport(t, SPIRIT_TRIAL[t]); // "The spirits teleport away to their respective chambers."
                            q.refreshGuide(p);
                        }), END),
                steps(say(SPIRIT_BODY, "We are the guardians of this place."), say(SPIRIT_FAITH, "We are the spirits of three who wielded Silverlight."),
                        say(SPIRIT_MIND, "We protect the holy sword."), act(() -> steps(welcomeMenu()))),
                steps(say(SPIRIT_BODY, "What..."), say(SPIRIT_FAITH, "...is..."), say(SPIRIT_MIND, "...creepy?"), me("THAT!"),
                        say(SPIRIT_BODY, "Ha..."), say(SPIRIT_FAITH, "...ha..."), say(SPIRIT_MIND, "...ha!"), act(() -> steps(welcomeMenu()))),
                steps(END));
    }

    private List<Step> allPassed() {
        return steps(say(SPIRIT_BODY, "You passed the Trial of the Body; you have proven you have the strength to wield Silverlight."),
                say(SPIRIT_MIND, "You passed the Trial of the Mind; you have proven your mind unclouded and clear."),
                say(SPIRIT_FAITH, "You passed the Trial of Faith; the gods smile upon you and will guide the blade in your hands.<br>You are worthy to wield Silverlight. Farewell, hero."),
                act(() -> {
                    if (!q.at(p, TRIALS_PASSED)) return steps(END);
                    q.set(p, BARRIER_BROKEN, 0);
                    altar(ALTAR_OPEN);                               // "The spirits break the barrier surrounding Silverlight ..."
                    q.refreshGuide(p);
                    return null;
                }),
                me("There it is...Silverlight.<br>Finally!"),
                // "... and teleport away" - after the last page: the router keeps a conversation only while its NPC is there
                perform(() -> { for (int t = 0; t < 3; t++) teleport(t, null); }));
    }

    /** Passes one trial: the row (stage 3 after the third). The spirit then teleports to Silverlight's chamber. */
    private boolean pass(int t) {
        int bit = TRIAL_BITS[t];
        if (!q.at(p, SPIRITS) || (q.questFlags(p) & bit) != 0) return false;
        int[] next = afterTrial(q.questFlags(p), bit);
        q.set(p, next[0], next[1]);
        q.refreshGuide(p);
        return true;
    }
    private static List<Step> completed(int spirit) { return steps(say(spirit, "You have completed the trial.<br>I will wait for you in Silverlight's chamber.")); }

    // ---- the Trial of the Mind --------------------------------------------------------------------------------
    private List<Step> mind(NPC n) {
        int m = SPIRIT_MIND;
        return steps(say(m, "The Trial of the Mind will prove that you are focused on your task, and understand what lies ahead of you.<br>You cannot be trusted with Silverlight if your mind is clouded."),
                menu("Begin the Trial of the Mind?", labels("Yes", "No"),
                        steps(say(m, "Why are you in this place?"),
                                menu("Why are you in this place?", labels("I seek Silverlight.", "Graverobbing.", "I like hanging out in crypts."),
                                        steps(say(m, "And what is Silverlight?"),
                                                menu("What is Silverlight?", labels("A musical troupe.", "A magical candle.", "A sword that slays demons."),
                                                        steps(say(m, "I cannot prove that there is not such a group.<br>However, your answer falls short."), END),
                                                        steps(say(m, "Incorrect."), END),
                                                        steps(say(m, "Why do you require a sword that slays demons?"),
                                                                menu("Why do you require a sword that slays demons?", labels("Why *don't* you need a sword that slays demons?",
                                                                        "A powerful demon threatens Varrock.", "It will look nice in my weapon rack."),
                                                                        steps(say(m, "Wanting for the sake of wanting is shameful and ignoble. Incorrect."), END),
                                                                        steps(say(m, "Who is this demon?"),
                                                                                menu("Who is the demon that threatens Varrock?", labels("Delrith.", "Zamorak.", "Gideon Bede."),
                                                                                        steps(say(m, "And who sends you to claim Silverlight and fight Delrith?"),
                                                                                                menu("Who sent you to claim Silverlight?", labels("Zamorak.", "Denath.", "Gideon Bede."),
                                                                                                        steps(say(m, "That is incorrect."), END),
                                                                                                        steps(say(m, "Incorrect. Denath attempts to summon Delrith."), END),
                                                                                                        steps(say(m, "Your mind is focused. <br>The Trial of Mind is complete."),
                                                                                                                // the spirit speaks its last line, then teleports (the router ends a conversation whose NPC is gone)
                                                                                                                act(() -> pass(1) ? join(completed(m), steps(perform(() -> teleport(1, SPIRIT_ALTAR[1])))) : steps(END))))),
                                                                                        steps(say(m, "That is not correct."), END),
                                                                                        steps(say(m, "Incorrect."), END))),
                                                                        steps(say(m, "Silverlight yields not to the vain."), END))))),
                                        steps(say(m, "Stealing the earthly possessions of the dead is not a purpose worthy of wielding Silverlight."), END),
                                        steps(say(m, "As...nice as that is for you, it is not the answer I seek."), END))),
                        steps(END)));
    }

    // ---- the Trial of Faith -----------------------------------------------------------------------------------
    private List<Step> faith(NPC n) {
        int f = SPIRIT_FAITH;
        if (faithTrial) return steps(say(f, pathIndex <= 0 ? "Step out into the chasm from the step behind me." : "Have faith. Continue on your path."));
        return steps(say(f, "The Trial of Faith demonstrates that you believe in the power of the gods to guide you.<br>Without faith, Silverlight will be powerless in your hands."),
                menu("Begin the Trial of Faith?", labels("Yes", "No"),
                        steps(say(f, "The Trial of Faith is simple.<br>You must cross this chasm."),
                                me("How can I do that?<br>There's no way across, and it's a long way down!"),
                                say(f, "I will tell you the path you must walk.<br>Do not believe your eyes; each step you take will be a step of faith."),
                                perform(() -> { if (q.at(p, SPIRITS) && (q.questFlags(p) & FAITH) == 0) faithTrial = true; })),
                        steps(END)));
    }

    static boolean chasm(int x, int y) { return x >= 2589 && x <= 2594 && y >= 5995 && y <= 6002; }
    static String direction(int[] from, int[] to) {
        if (to[1] > from[1]) return "Step north."; if (to[1] < from[1]) return "Step south.";
        return to[0] > from[0] ? "Step east." : "Step west.";
    }
    /** The index the move from PATH[index] to (x, y) reaches, or -1 when it leaves the path (a run covers two steps). */
    static int advance(int index, int x, int y, int fromX, int fromY) {
        if (index < 0 || index + 1 >= PATH.length) return -1;
        if (PATH[index + 1][0] == x && PATH[index + 1][1] == y) return index + 1;
        if (index + 2 < PATH.length && PATH[index + 2][0] == x && PATH[index + 2][1] == y && Math.max(Math.abs(x - fromX), Math.abs(y - fromY)) == 2) return index + 2;
        return -1;
    }

    static void moved(Native950QDemonSlayer q, Player p, int fromX, int fromY) {
        Native950QDemonSlayerSilverlight c = of(p);
        if (c != null) c.moved(fromX, fromY);
    }

    private void moved(int fromWorldX, int fromWorldY) {
        int[] s = source(instance, p), from = source(instance, new WorldTile(fromWorldX, fromWorldY, 0));
        boolean passed = q.valid(p) && (q.stage(p) > SPIRITS || q.stage(p) == SPIRITS && (q.questFlags(p) & FAITH) != 0);
        if (passed) { if (calm) fade(false); return; }       // "You will not fall on your way back. Walk where you please"
        boolean onStep = s[0] == PATH[0][0] && s[1] == PATH[0][1];
        if (onStep) {
            if (!faithTrial) return;
            if (!calm) { calm = true; wasRunning = p.getRun(); p.setRunHidden(false); p.sendMessage(CALM); }   // as Native950Agility forces a walk
            pathIndex = 0;
            p.sendMessage(SPIRIT_OF_THE_FAITH + "Step into the chasm.");
            return;
        }
        if (chasm(s[0], s[1]) || s[0] == PATH[PATH.length - 1][0] && s[1] == PATH[PATH.length - 1][1] && pathIndex >= 0) {
            int next = faithTrial && calm ? advance(pathIndex, s[0], s[1], from[0], from[1]) : -1;
            if (next < 0) { fall(); return; }
            if (pathIndex == 0) p.sendMessage(THIN_AIR);
            pathIndex = next;
            if (pathIndex == PATH.length - 1) { crossed(); return; }
            if (pathIndex < PATH.length - 2) p.sendMessage(SPIRIT_OF_THE_FAITH + direction(PATH[pathIndex], PATH[pathIndex + 1]));
            return;
        }
        if (calm) fade(true);
    }

    private void fade(boolean say) {
        calm = false; pathIndex = -1;
        if (wasRunning) p.setRunHidden(true);
        if (say) p.sendMessage(CALM_FADES);
    }

    /** Off the path: the player falls and wakes on the southern side of the chasm (the fade is narrated by the move). */
    private void fall() {
        p.setNextForceTalk(new ForceTalk("Aaaaaaaaaaah!"));
        p.resetWalkSteps();
        if (p.getNextWorldTile() == null) p.setNextWorldTile(tile(FALL_TO));
        if (calm) fade(true); else pathIndex = -1;
    }

    private void crossed() {
        fade(false);
        faithTrial = false;
        if (!pass(2)) return;
        teleport(2, SPIRIT_ALTAR[2]);                                                  // "Spirit of Faith teleports away to Silverlight's chamber."
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(say(SPIRIT_FAITH,
                "You have completed the trial. I will wait for you in Silverlight's chamber.<br>You will not fall on your way back. Walk where you please, for your faith is strong.")),
                this::inside));
    }

    // ---- the Trial of the Body --------------------------------------------------------------------------------
    private boolean skeletonsStanding() { for (NPC s : skeletons) if (s != null && !s.isDead() && !s.hasFinished()) return true; return false; }

    private List<Step> body(NPC n) {
        int b = SPIRIT_BODY;
        if (skeletonsStanding()) return steps(say(b, "There are still some bones for you to clean up!"));
        return steps(say(b, "The Trial of the Body will show you have the strength to properly wield Silverlight.<br>A powerful weapon can easily be wrested from weak arms."),
                menu("Begin the Trial of the Body?", labels("Yes", "No."),
                        steps(say(b, "The Trial of the Body is to clean up these bones."), me("That's it?"), say(b, "Don't underestimate the trial..."),
                                act(() -> q.at(p, SPIRITS) && (q.questFlags(p) & BODY) == 0 && raiseWave() ? null : steps(END)), // "Skeletons emerge from the piles of bones."
                                say(b, "...manual labour can be hard work.")),
                        steps(END)));
    }

    /** Raises the skeletons of the wave the kill count is in (a partly fought wave rises again after a relog). */
    boolean raiseWave() {
        if (skeletonsStanding()) return true;
        int kills = bodyKills(q.questFlags(p)), end = SKELETONS;
        for (int w : WAVE_END) if (kills < w) { end = w; break; }
        if (kills >= SKELETONS) return false;
        Native950MeleeCombat combat = Native950World.getInstance().nativeCombat();
        for (int i = kills; i < end; i++) {
            if (piles[i] != null) { instance.remove(piles[i]); piles[i] = null; }
            skeletons[i] = Native950QuestInstances.spawn(instance, SKELETON, new WorldTile(BONES[i][0], BONES[i][1], 0), skeletonProfile());
            if (skeletons[i] == null) continue;
            // wiki "Demon Slayer": "They are immobile and attack with ranged" (a pillar hides the player from them): native
            // combat walks an out-of-reach retaliating NPC toward its target unless it cannot follow under combat
            skeletons[i].setCantFollowUnderCombat(true);
            combat.provoke(p, skeletons[i]);
        }
        return true;
    }

    /**
     * The risen skeletons are aggressive (wiki infobox): the engine fights one creature per player, so each standing
     * skeleton that is not yet fighting takes its turn as soon as the player is free (as the cultists do).
     */
    private void provokeSkeletons() {
        Native950MeleeCombat combat = Native950World.getInstance().nativeCombat();
        for (NPC s : skeletons) if (s != null && !s.isDead() && !s.hasFinished() && !s.isNative950CombatEngaged()) combat.provoke(p, s);
    }

    static void skeletonDied(Native950QDemonSlayer q, Player killer, NPC n) {
        Native950QDemonSlayerSilverlight c = of(killer);
        if (c == null || !c.instance.npcs().contains(n) || !q.at(killer, SPIRITS) || (q.questFlags(killer) & BODY) != 0) return;
        int[] next = afterSkeleton(q.questFlags(killer));
        q.set(killer, next[0], next[1]);
        q.refreshGuide(killer);
        c.corpses.add(n);
        int kills = next[0] == SPIRITS ? bodyKills(next[1]) : SKELETONS;
        if (kills == SKELETONS) c.bodyPassedPending = true;       // the spirit speaks and teleports on the next tick (no dialogue in the combat tick)
        else for (int w : WAVE_END) if (kills == w) c.wavePending = true;
    }

    @Override public void tick(Native950Instances.Instance i) {
        Native950QDemonSlayer.safeDeath(p);
        // a forgotten encounter (the owner died in it and waits for the respawn here) does nothing more (round 2)
        if (LIVE.get(p) != this || !inside()) return;
        long now = Native950QuestNpcs.tick();
        for (NPC dead : new ArrayList<>(corpses)) {
            Long since = deadSince.get(dead);
            if (since == null) deadSince.put(dead, now);
            else if (now - since >= 6) { corpses.remove(dead); deadSince.remove(dead); instance.remove(dead); }
        }
        if (wavePending) { wavePending = false; raiseWave(); }                  // "defeating them causes 3 more to rise"
        provokeSkeletons();
        if (bodyPassedPending) {
            bodyPassedPending = false;
            teleport(0, SPIRIT_ALTAR[0]);                                          // "Spirit of the Body teleports away to Silverlight's chamber."
            p.getDialogueManager().startDialogue(new Native950QuestScript(() -> completed(SPIRIT_BODY), this::inside));
        }
    }

    // ---- the altar --------------------------------------------------------------------------------------------
    static void takeSilverlight(Native950QDemonSlayer q, Player p, WorldObject altar) {
        Native950QDemonSlayerSilverlight c = of(p);
        if (c == null || !q.at(p, BARRIER_BROKEN)) return;
        if (p.getInventory().getFreeSlots() < 1) {
            p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(item(SILVERLIGHT, "You don't have room in your backpack to take Silverlight.")), () -> true));
            return;
        }
        boolean taken = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(SILVERLIGHT, 1)}, () -> q.word(p),
                () -> Native950QuestReach.beside(p, altar) && q.at(p, BARRIER_BROKEN) && c.inside(),
                () -> { q.set(p, SILVERLIGHT_CLAIMED, 0); q.refreshGuide(p); });
        if (!taken) return;
        c.altar(ALTAR_EMPTY);                                                          // "The player climbs the altar and retrieves Silverlight."
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(item(SILVERLIGHT, "You have claimed Silverlight!")), () -> true));
    }

    // ================================================================================================ combat profile
    /**
     * The skeletons' profile from their own cache combat params: 643 ranged max-hit store (48 = 4.8 life points, wiki
     * max_ranged 4.8), 4 accuracy, 2865 armour, 14 attack speed, 26 combat class, 2848 weakness; 50 life points, levels 1,
     * aggressive (wiki infobox); never respawns; no guessed animations.
     */
    static Native950NpcCombatProfile skeletonProfile() { return profile(SKELETON, 50, 643, 4, Native950CombatStyles.RANGED, 7); }

    /**
     * A quest monster's profile in the catalogue's own shape for a cache max-hit store (Native950NpcCombatCatalog: exact
     * row, the typed store as {@code maxHitParam}, its life points {@code store / 10} as {@code maxHitLifePoints}, engine
     * maximum at least 1): the native roll then deals the store's life points exactly, so a 4.8- or 8-LP monster hits for
     * 0-4 or 0-8 LP instead of rounding to nothing through {@code store / 100} ({@code Native950QuestKills.bossProfile}'s
     * recipe, friction 8). Damage type = the reach style; aggressive per the wiki infoboxes.
     */
    static Native950NpcCombatProfile profile(int npcId, int lifePoints, int maxHitParam, int accuracyParam, int style, int range) {
        NPCDefinitions n = NPCDefinitions.getNPCDefinitions(npcId);
        int store = param(n, maxHitParam);
        return new Native950NpcCombatProfile(npcId, n.size, n.combatLevel, Math.max(1, lifePoints / 10), 1, 1, Math.max(1, store / 100), param(n, 14), 1, 100000, -1, -1, -1,
                (int) Math.round(param(n, accuracyParam) / com.rs.game.player.combat.rs2.Rs2ValthyronCacheBonuses.NPC_ACCURACY_RATING_DIVISOR),
                (int) Math.round(param(n, 2865) / com.rs.game.player.combat.rs2.Rs2ValthyronCacheBonuses.NPC_ARMOUR_RATING_DIVISOR),
                n.name, true, true, true, 0, param(n, 2865), param(n, accuracyParam), param(n, 26), param(n, 2848), null,
                style, range, true, true, style, maxHitParam, store / 10);
    }
    static int param(NPCDefinitions n, int key) {
        Object v = n.clientScriptData == null ? null : n.clientScriptData.get(key);
        if (!(v instanceof Integer)) throw new IllegalStateException("NPC " + n.getId() + " lacks combat parameter " + key);
        return (Integer) v;
    }
    static void verifyProfiles() {
        NPCDefinitions s = NPCDefinitions.getNPCDefinitions(SKELETON);
        if (s.combatLevel != 1 || param(s, 643) != 48 || param(s, 4) != 110 || param(s, 2865) != 110 || param(s, 14) != 4 || param(s, 26) != 2)
            throw new IllegalStateException("Skeleton 16721 combat params changed");
        Native950NpcCombatProfile p = skeletonProfile();
        if (Native950CombatUnits.npcMaxHitLifePoints(p) != 4 || !p.aggressive || p.damageType != Native950CombatStyles.RANGED)
            throw new IllegalStateException("Skeleton 16721 no longer hits for 0-4 life points: " + Native950CombatUnits.npcMaxHitLifePoints(p));
    }
}
