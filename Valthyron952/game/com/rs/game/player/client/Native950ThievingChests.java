package com.rs.game.player.client;

import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.Animation;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.game.tasks.WorldTask;
import com.rs.game.tasks.WorldTasksManager;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;

/**
 * The 2025 multi-step thievable chests (wiki "Thieving" #Thievable chests).
 *
 * <p>Every map placement is a transform parent carrying its own varbit; the 8-entry transform array
 * resolves to a "Pick lock" state for the six lock-picking steps and a "Search" state for the two
 * end states. The varbit is a per-player value, so each player keeps their own chest progress and
 * their own respawn window, exactly as retail plays.</p>
 *
 * <p>{@link #AVAILABLE_STEP} / {@link #LOOTED_STEP} are the one pair of constants that could not be
 * confirmed headlessly: both transform to the same "Search" variant, so which of index 0 and index 7
 * the client renders as an untouched chest can only be seen in a running client. Swapping the two
 * constants is the complete change if it turns out to be the other way round.</p>
 */
public final class Native950ThievingChests {

    /** Transform index of an untouched chest. */
    public static final int AVAILABLE_STEP = 0;
    /** Transform index of a chest that has just been looted and is waiting to respawn. */
    public static final int LOOTED_STEP = 7;
    /** Wiki: six lock-picking steps, one roll every three ticks. */
    public static final int STEPS = 6;
    private static final int PICK_ANIMATION = 881;
    private static final String KEY = "native950.thieving.chests";

    private Native950ThievingChests() {
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Integer> state(Player p) {
        Object existing = p.getTemporaryAttributtes().get(KEY);
        if (existing instanceof Map) return (Map<String, Integer>) existing;
        Map<String, Integer> fresh = new LinkedHashMap<>();
        p.getTemporaryAttributtes().put(KEY, fresh);
        return fresh;
    }

    private static String key(WorldObject o) {
        return o.getId() + ":" + o.getPlane() + ":" + o.getX() + ":" + o.getY();
    }

    /** Current 0..7 step of this chest for this player. */
    public static int step(Player p, WorldObject o) {
        Integer value = state(p).get(key(o));
        return value == null ? AVAILABLE_STEP : value;
    }

    /** A pinned transform parent that the chest table knows and whose cache shape still matches. */
    public static boolean isChest(WorldObject o) {
        if (o == null || o.getType() < 0 || o.getType() > 22) return false;
        Native950ThievingTables.Chest chest = Native950ThievingTables.chest(o.getId());
        if (chest == null || !Native950ThievingAssets.pin("object", o.getId())) return false;
        ObjectDefinitions d = o.getDefinitions();
        if (d == null || !d.loaded || d.transforms == null || d.transforms.length != 8
                || d.configFileId < 0 || !Native950ThievingAssets.pin("varbit", d.configFileId)) return false;
        for (int i = 0; i < d.transforms.length; i++) {
            int expected = i == AVAILABLE_STEP || i == LOOTED_STEP ? chest.searchObjectId : chest.pickLockObjectId;
            if (d.transforms[i] != expected) return false;
        }
        return Native950ThievingAssets.object(chest.pickLockObjectId)
                && Native950ThievingAssets.object(chest.searchObjectId);
    }

    /** The definition the client is actually rendering for this player. */
    public static ObjectDefinitions definition(Player p, WorldObject o) {
        if (!isChest(o)) return null;
        int[] transforms = o.getDefinitions().transforms;
        int value = step(p, o);
        if (value < 0 || value >= transforms.length) return null;
        return ObjectDefinitions.getObjectDefinitions(transforms[value]);
    }

    /** So {@code Native950Interactions.findObject} recognises a click on the transformed id. */
    public static boolean matches(WorldObject base, int clickedId, Player p) {
        ObjectDefinitions d = definition(p, base);
        return d != null && (base.getId() == clickedId || d.id == clickedId);
    }

    /**
     * Reach is measured against the definition the client is rendering: a transform parent carries
     * no name, options or interaction shape of its own, so routing to it directly always fails.
     */
    public static boolean inReach(Player p, WorldObject o) {
        ObjectDefinitions d = definition(p, o);
        return d != null && Native950Mining.inReach(p,
                new WorldObject(d.id, o.getType(), o.getRotation(), o.getX(), o.getY(), o.getPlane()));
    }

    public static boolean accepts(Player p, WorldObject o, int option) {
        ObjectDefinitions d = definition(p, o);
        if (d == null || option < 1 || option > 5 || d.options == null || option > d.options.length) return false;
        String name = d.options[option - 1];
        return "Pick lock".equalsIgnoreCase(name) || "Search".equalsIgnoreCase(name);
    }

    /** Router predicate: true for any option on a chest the table knows. */
    public static boolean handles(WorldObject o, int option) {
        return option >= 1 && option <= 5 && isChest(o);
    }

    /** Publishes this player's chest step to the client through the parent's own varbit. */
    static void refresh(Player p, WorldObject o) {
        ObjectDefinitions d = o.getDefinitions();
        if (d == null || d.configFileId < 0 || !Native950ThievingAssets.pin("varbit", d.configFileId)) return;
        VarBitDefinitions bit = VarBitDefinitions.getClientVarpBitDefinitions(d.configFileId);
        if (bit == null || !Native950ThievingAssets.pin("varp", bit.baseVar))
            throw new IllegalStateException("Unverified Thieving chest parent variable");
        p.getVarsManager().setVarBit(d.configFileId, step(p, o));
        // SKILLS15 thieving: the chest varps carry no 947 binding, so the legacy forceSendVar route was a counted drop and the
        // client never saw a step (proved on the wire by Native950ThievingSkills15Acceptance "chest"). VARBIT_LARGE (opcode 71,
        // CONFIRMED layout) carries the per-player step straight to the client.
        if (p.isNative950() && p.getRealChannel() != null && p.getRealChannel().isActive())
            p.getRealChannel().write(com.rs.network.protocol.modern950.Native950Packets.varbitLarge(d.configFileId, step(p, o)));
    }

    /**
     * SKILLS15 thieving: wiki "Thieving" #Thievable chests - "multiple lock picking steps, indicated by a progress bar".
     * The 950 cache's blue progress gauge (hitbar 49, {@link com.rs.game.hitbar.impl.MiningHitBar#PROGRESS}, the gauge the
     * Mining/Archaeology progress uses; INFERRED for chests) shows picked steps out of six; it is removed when the chest opens.
     */
    static void progress(Player p, int picked) {
        p.getNextHitBars().add(picked >= STEPS ? com.rs.game.hitbar.impl.MiningHitBar.removeProgress()
                : com.rs.game.hitbar.impl.MiningHitBar.progress(picked * 100 / STEPS));
    }

    private static void setStep(Player p, WorldObject o, int value) {
        state(p).put(key(o), value);
        refresh(p, o);
    }

    /** Wiki: a lockpick adds 3% and the master thief's lockpick 7% to the per-step chance. */
    static double lockpickBonus(Player p) {
        if (p.getInventory() != null
                && (p.getInventory().containsItem(Native950ThievingChance.MASTER_THIEFS_LOCKPICK, 1) || Native950Toolbelt.has(p,Native950ThievingChance.MASTER_THIEFS_LOCKPICK))
                && Native950ThievingAssets.item(Native950ThievingChance.MASTER_THIEFS_LOCKPICK))
            return Native950ThievingChance.MASTER_LOCKPICK_PERCENT;
        if (p.getInventory() != null && p.getInventory().containsItem(Native950ThievingChance.LOCKPICK, 1)
                && Native950ThievingAssets.item(Native950ThievingChance.LOCKPICK))
            return Native950ThievingChance.LOCKPICK_PERCENT;
        return 0.0;
    }

    public static boolean start(Player p, WorldObject o) {
        Native950ThievingTables.Chest chest = Native950ThievingTables.chest(o == null ? -1 : o.getId());
        return p != null && p.isNative950() && chest != null && isChest(o)
                && p.getActionManager().setAction(new ChestAction(o, chest));
    }

    /** Per-chest lock-picking run: six rolls, one every three ticks, owned by the original ActionManager. */
    public static final class ChestAction extends Action {
        private final WorldObject object;
        private final Native950ThievingTables.Chest chest;
        private final IntUnaryOperator rolls;
        private WorldTile origin;
        private Object controller;
        private boolean resolved;

        public ChestAction(WorldObject object, Native950ThievingTables.Chest chest) {
            this(object, chest, bound -> ThreadLocalRandom.current().nextInt(bound));
        }

        ChestAction(WorldObject object, Native950ThievingTables.Chest chest, IntUnaryOperator rolls) {
            this.object = object; this.chest = chest; this.rolls = rolls;
        }

        @Override public boolean start(Player p) {
            origin = new WorldTile(p);
            controller = p.getControlerManager().getControler();
            if (!process(p) || !Native950ThievingAssets.pin("sequence", PICK_ANIMATION)) return false;
            if (step(p, object) == LOOTED_STEP) { p.sendMessage("This chest has already been looted."); return false; }
            Native950AchievementThieving.chestAttempt(p,chest);
            p.setNextFaceWorldTile(object);
            p.setNextAnimation(new Animation(PICK_ANIMATION));
            setActionDelay(p, 2);
            return true;
        }

        @Override public boolean process(Player p) {
            if (resolved || !Native950ThievingHunterAssets.ready(p, origin, controller)
                    || Native950Thieving.underCombat(p) || !isChest(object)
                    || !Native950Woodcutting.current(object) || !inReach(p, object)) return false;
            if (p.getSkills().getLevel(Skills.THIEVING) < chest.level) {
                p.sendMessage("You need Thieving level " + chest.level + " to pick this chest's lock.");
                return false;
            }
            return true;
        }

        @Override public int processWithDelay(Player p) {
            if (!process(p)) return -1;
            int current = step(p, object);
            if (current == LOOTED_STEP) { resolved = true; return -1; }
            int chance = Native950ThievingChance.basisPoints(p.getSkills().getLevel(Skills.THIEVING),
                    chest.level, 0, 0.0, Integer.MAX_VALUE,
                    lockpickBonus(p) + Native950Thieving.equipmentBonus(p, false));
            if (Native950LeagueRelics.goldenTouch(p)) chance = 10000;
            if (rolls.applyAsInt(10000) >= chance) {
                // Wiki: a failed roll keeps the progress and still awards a quarter-step of experience.
                Native950Thieving.addXp(p, chest.failXp());
                p.sendMessage("You fail to pick the lock, but learn a little from the attempt.");
                p.setNextAnimation(new Animation(PICK_ANIMATION));
                return 2;
            }
            int next = current + 1;
            if (next < STEPS) {
                setStep(p, object, next);
                Native950Thieving.addXp(p, chest.stepXp());
                progress(p, next); // SKILLS15 thieving: the progress bar replaces the "(n/6)" chat line
                p.setNextAnimation(new Animation(PICK_ANIMATION));
                return 2;
            }
            Item[] reward = chest.loot() == null ? new Item[0] : Native950LeagueRelics.stolen(p, chest.loot().roll(rolls));
            if (reward.length > 0 && !Native950Skilling.canGiveItems(p, reward)) {
                p.sendMessage("Your backpack has no room for the chest's contents.");
                return -1;
            }
            if (reward.length > 0 && !Native950Skilling.giveItems(p, reward)) { resolved = true; return -1; }
            Native950LeagueRelics.thievingHerbBundle(p);
            if (Native950LeagueRelics.goldenTouch(p)) {
                p.addTimesStolen();
                Native950Thieving.addXp(p, chest.finalStepXp());
                p.sendMessage("You pick the last of the chest's locks.");
                setStep(p, object, 0);
                return 2;
            }
            resolved = true;
            p.addTimesStolen();
            Native950Thieving.addXp(p, chest.finalStepXp());
            p.sendMessage("You pick the last of the chest's locks and empty it.");
            progress(p, STEPS);
            setStep(p, object, LOOTED_STEP);
            final WorldObject target = object;
            WorldTasksManager.schedule(new WorldTask() {
                @Override public void run() {
                    if (p.hasFinished() || !p.isActive()) return;
                    state(p).remove(key(target));
                    refresh(p, target);
                }
            }, chest.respawnTicks());
            return -1;
        }

        @Override public void stop(Player p) {
            if (!resolved) p.setNextAnimation(new Animation(-1));
            p.setNextFaceEntity(null);
            setActionDelay(p, 3);
        }
    }
}
