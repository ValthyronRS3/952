package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;

import java.util.Arrays;
import java.util.function.BooleanSupplier;

/**
 * Give-or-pend quest completion (FRAMEWORK 13, P4, P11, P12). The completed stage is ALWAYS committed on the
 * completing action; the reward items and XP go into the backpack in the same atomic exchange when they fit
 * (and XP is not locked), which sets {@link #DELIVERED}. Otherwise the stage is committed without it: the
 * rewards are owed, {@link Native950QuestBase#rewards} says so, and the quest giver hands them over later with
 * {@link #claim} - exactly once, because {@code DELIVERED} is part of the exchange's commit. A reward with no
 * items (XP only, or {@link Reward#none()}) goes through the same exchange, which then moves no item but runs the
 * same guards and re-checks before the commit.
 *
 * <p><b>Save format.</b> {@code DELIVERED} is bit 30 (FRAMEWORK 19.6), so a delivered completion's flag word is
 * above 255 and the character's next save is skill-progress layout 7 (see {@code Native950QuestProgress.needsWideRows}):
 * after a player's first delivered completion of a module quest, layout 7 is that character's normal format, and a
 * pre-foundation build refuses to load it (the rollback is one-way; nothing is lost).
 */
final class Native950QuestRewards {
    /** Framework bit 30 of the flags at the completed stage: rewards handed over. */
    static final int DELIVERED = 1 << 30;
    private Native950QuestRewards() { }

    /** Items and fixed XP a quest hands over on completion (lamps are items). */
    static final class Reward {
        final Item[] items; final int[] skills; final double[] xp;
        private Reward(Item[] items, int[] skills, double[] xp) { this.items = items; this.skills = skills; this.xp = xp; }
        static Reward of(Item... items) { return new Reward(items == null ? new Item[0] : items.clone(), new int[0], new double[0]); }
        static Reward none() { return of(); }
        /** Adds fixed XP in one skill (granted through {@code addNative950RewardXp}; kept owed while XP is locked). */
        Reward xp(int skill, double amount) {
            int[] s = Arrays.copyOf(skills, skills.length + 1); double[] x = Arrays.copyOf(xp, xp.length + 1);
            s[skills.length] = skill; x[xp.length] = amount;
            return new Reward(items, s, x);
        }
        Item[] copyItems() { Item[] out = new Item[items.length]; for (int i = 0; i < items.length; i++) out[i] = new Item(items[i].getId(), items[i].getAmount()); return out; }
        boolean hasXp() { return xp.length > 0; }
    }

    static boolean delivered(Player p, Native950QuestBase q) { return (q.flags(p) & DELIVERED) != 0; }
    /** Completed, legal, and the rewards not yet handed over. */
    static boolean owed(Player p, Native950QuestBase q) {
        return p != null && q.valid(p) && q.stage(p) >= q.completed() && !delivered(p, q);
    }

    /**
     * Completes the quest from exactly {@code fromStage}: commits {@code completed()} with {@code flags}, delivering
     * {@code reward} in the same exchange when it fits, then closes the dialogue and runs
     * {@link Native950QuestRegistry#complete} once.
     *
     * @return true when the rewards were delivered now; false when they are owed or nothing happened (check status)
     */
    static boolean complete(Player p, Native950QuestBase q, int fromStage, int flags, Reward reward, BooleanSupplier guard) {
        if (p == null || !q.at(p, fromStage) || !guard.getAsBoolean() || !q.legalRow(q.completed(), flags | DELIVERED) || !q.legalRow(q.completed(), flags)) return false;
        Reward r = reward == null ? Reward.none() : reward;
        boolean deliverable = !r.hasXp() || !p.isXpLocked();
        boolean delivered = deliverable && Native950QuestExchange.exchange(p, new Item[0], r.copyItems(), () -> q.word(p),
                () -> guard.getAsBoolean() && q.at(p, fromStage) && (!r.hasXp() || !p.isXpLocked()),
                () -> { q.set(p, q.completed(), flags | DELIVERED); grantXp(p, r); });
        if (!delivered) {
            if (!q.at(p, fromStage) || !guard.getAsBoolean()) return false;
            q.set(p, q.completed(), flags);
            p.sendMessage(r.hasXp() && p.isXpLocked() ? "Your experience is locked, so your quest reward waits until it is unlocked."
                    : r.items.length == 0 ? "Your quest reward will wait until you can collect it."
                    : "You do not have enough room for your reward; it will wait until you make room.");
        }
        p.getDialogueManager().finishDialogue();
        Native950QuestRegistry.complete(p, q.key());
        return delivered;
    }

    /** Hands owed rewards over (at the quest giver); true when delivered now, false (with a message) when not. */
    static boolean claim(Player p, Native950QuestBase q, Reward reward, BooleanSupplier guard) {
        if (!owed(p, q) || !guard.getAsBoolean()) return false;
        Reward r = reward == null ? Reward.none() : reward;
        if (r.hasXp() && p.isXpLocked()) { p.sendMessage("Your experience is locked, so your quest reward waits until it is unlocked."); return false; }
        int stage = q.stage(p), flags = q.flags(p);
        boolean done = Native950QuestExchange.exchange(p, new Item[0], r.copyItems(), () -> q.word(p),
                () -> guard.getAsBoolean() && owed(p, q) && q.stage(p) == stage && q.flags(p) == flags && (!r.hasXp() || !p.isXpLocked()),
                () -> { q.set(p, stage, flags | DELIVERED); grantXp(p, r); });
        if (!done) p.sendMessage(r.items.length == 0 ? "You cannot collect your reward right now."
                : "You need " + r.items.length + " free backpack space" + (r.items.length == 1 ? "" : "s") + " to collect your reward.");
        return done;
    }

    private static void grantXp(Player p, Reward r) { for (int i = 0; i < r.skills.length; i++) p.getSkills().addNative950RewardXp(r.skills[i], r.xp[i]); }
}
