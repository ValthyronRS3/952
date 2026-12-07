package com.rs.game.player.client;

/**
 * Native port of the 910 BotScript lifecycle. Each spawn/replacement needs a fresh instance.
 * Callbacks run on the world thread; do not block, sleep, perform I/O or start background work
 * against a Player. Use delay() for tick-based pacing. A callback failure despawns only its bot.
 */
public abstract class Native950BotScript {
    private Native950BotApi api;
    private boolean stopped;
    private int delay;

    final void bind(Native950BotApi context) {
        if (api != null) throw new IllegalStateException("A bot script instance can be bound only once");
        api = context;
    }
    final void start() { onStart(); }
    final void pulse() {
        if (stopped) return;
        if (delay > 0) { delay--; return; }
        if (canActWhileBusy() || !api().isBusy()) onTick();
    }
    final void stop(Native950Bots.StopReason reason) {
        if (stopped) return;
        stopped = true;
        onStop(reason);
    }
    protected final Native950BotApi api() {
        if (api == null) throw new IllegalStateException("Script has not been bound");
        api.checkThread();
        return api;
    }
    /** Skip this many subsequent input ticks; busy ticks do not extend a requested delay. */
    protected final void delay(int ticks) { api().checkThread(); delay = Math.max(0, ticks); }
    protected boolean canActWhileBusy() { return false; }
    protected void onStart() { }
    protected abstract void onTick();
    protected void onStop(Native950Bots.StopReason reason) { }
    /** Once per alive -> dead transition, even when delayed, busy or paused. */
    protected void onDeath() { }
    /** Runs every active tick after authoritative movement, including while busy. */
    protected void afterMovement() { }
    /** A visible player's option, before session-only trade handling. Return true if consumed. */
    protected boolean onPlayerOption(com.rs.game.player.Player player, int option) { return false; }
    /** A private message delivered to this actor by the native social service. */
    protected void onPrivateMessage(String from, String text) { }
    public String name() { String name = getClass().getSimpleName(); return name.isEmpty() ? "custom" : name; }

    public static Native950BotScript idle() {
        return new Native950BotScript() {
            @Override protected void onTick() { }
            @Override public String name() { return "idle"; }
        };
    }
}
