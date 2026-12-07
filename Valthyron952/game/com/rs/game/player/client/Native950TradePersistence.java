package com.rs.game.player.client;

import com.rs.game.player.Player;

/** Durable two-character commit. The world thread owns every binding and plan. */
final class Native950TradePersistence {
    private static final String KEY = "native950.trade.persistence";
    private Native950TradePersistence() { }

    /** Only the real session (or an isolated persistence fixture) supplies these hooks. */
    interface Endpoint {
        Player player();
        Native950SaveStore store();
        boolean ready();
        Native950Save capture();
        void freeze();
        void committed(Native950Save saved);
        void failed(Throwable failure);
    }
    private static final class Binding {
        final Endpoint endpoint;
        final Thread owner = Thread.currentThread();
        Binding(Endpoint endpoint) { this.endpoint = endpoint; }
    }
    static void bind(Player player, Endpoint endpoint) {
        if (player == null || endpoint == null || endpoint.player() != player)
            throw new IllegalArgumentException("Trade persistence owner mismatch");
        Object previous = player.getTemporaryAttributtes().get(KEY);
        if (previous != null) throw new IllegalStateException("Trade persistence already bound");
        player.getTemporaryAttributtes().put(KEY, new Binding(endpoint));
    }
    static void unbind(Player player, Endpoint endpoint) {
        Object value = player.getTemporaryAttributtes().get(KEY);
        if (value instanceof Binding && ((Binding)value).endpoint == endpoint)
            player.getTemporaryAttributtes().remove(KEY);
    }
    // Shared with GE escrow: the same session owns snapshots and checkpoint suppression.
    static Endpoint endpoint(Player player) {
        if (player == null) return null;
        Object value = player.getTemporaryAttributtes().get(KEY);
        if (!(value instanceof Binding)) return null;
        Binding binding = (Binding)value;
        return binding.owner == Thread.currentThread() ? binding.endpoint : null;
    }
    static boolean available(Player player) {
        Endpoint endpoint = endpoint(player);
        return endpoint != null && endpoint.player() == player && endpoint.store() != null && endpoint.ready();
    }

    /**
     * False before journalling leaves the inventories alone. An indeterminate disk failure
     * closes both sessions with checkpointing disabled: their next login recovers the intent.
     * No caller may roll back one participant or independently save an old inventory.
     */
    static boolean commit(Player first, Player second,
                          Native950Containers.EquipmentChange left,
                          Native950Containers.EquipmentChange right) {
        return commit(first, second, left, right, Native950MoneyPouch.total(first), Native950MoneyPouch.total(second), 0L);
    }

    /**
     * COINS64: the same bilateral commit, with each side's money pouch after the trade ({@code pouchFirst},
     * {@code pouchSecond}, 0..Native950Coins.MAX). Both future profiles carry the new pouches before either is written,
     * and the live pouches change only after both inventories were published, exactly like the containers.
     * {@code coinsIntoPouches} is how many backpack coins leave the inventories for the pouches (0 when none).
     */
    static boolean commit(Player first, Player second,
                          Native950Containers.EquipmentChange left,
                          Native950Containers.EquipmentChange right,
                          long pouchFirst, long pouchSecond, long coinsIntoPouches) {
        if (first == second || !available(first) || !available(second)
                || pouchFirst < 0 || pouchSecond < 0 || pouchFirst > Native950Coins.MAX || pouchSecond > Native950Coins.MAX
                || coinsIntoPouches < 0
                // Coin conservation across both pouches: they gain exactly the backpack coins routed into them.
                || Native950MoneyPouch.total(first) + Native950MoneyPouch.total(second) + coinsIntoPouches != pouchFirst + pouchSecond
                || !Native950Containers.canCommitTogether(left, right, coinsIntoPouches)) return false;
        Endpoint a = endpoint(first), b = endpoint(second);
        if (a == b || !a.store().sameDirectory(b.store())) return false;
        Native950Save futureA, futureB;
        try {
            futureA = left.previewSave(a.capture());
            futureB = right.previewSave(b.capture());
            if (futureA != null) futureA = futureA.withSkillProgress(futureA.skillProgress().withMoneyPouch(pouchFirst));
            if (futureB != null) futureB = futureB.withSkillProgress(futureB.skillProgress().withMoneyPouch(pouchSecond));
            if (futureA == null || futureB == null || futureA.username().equals(futureB.username())
                    || !Native950Containers.canCommitTogether(left, right, coinsIntoPouches)
                    || !available(first) || !available(second)
                    || endpoint(first) != a || endpoint(second) != b) return false;
        } catch (IllegalArgumentException | IllegalStateException invalid) {
            return false;
        }
        // Freeze both normal tick and logout checkpoints before the first durable intent.
        a.freeze();
        b.freeze();
        try {
            a.store().savePair(futureA, futureB);
            if (endpoint(first) != a || endpoint(second) != b
                    || !Native950Containers.commitTogether(left, right, coinsIntoPouches))
                throw new IllegalStateException("Trade saved; reconnect required to load the committed inventories");
            first.setMoneyPouchValue(pouchFirst);
            second.setMoneyPouchValue(pouchSecond);
            a.committed(futureA);
            b.committed(futureB);
            return true;
        } catch (java.io.IOException | RuntimeException failure) {
            a.freeze();
            b.freeze();
            try { a.failed(failure); } finally { b.failed(failure); }
            return false;
        }
    }
}
