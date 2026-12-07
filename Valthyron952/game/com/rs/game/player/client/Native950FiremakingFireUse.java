package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.player.Player;
import io.netty.channel.Channel;

/**
 * SKILLS15 firemaking: the fire's "Use" option when the player carries both raw food and logs. Retail asks with the
 * cache's "Choose a tool" interface 1179 (wiki <i>Bonfire</i>: "Right-click on an already lit fire, select "Use", and then
 * choose "Add to bonfire""; <i>Fire</i>: "By selecting "Use" option on the fire and selecting "Add to bonfire""), not with
 * a chat menu; this replaces the "Use fire" chat options ("Cook food" / "Add logs") the router used to open.
 *
 * <p>The two tool cards are the cache's own dummy tool items carrying the tool-category param 2993 (16 Cooking, 17
 * Firemaking) that interface 1179 draws by name and model (CS6385 reads the card varcs and their object names):
 * <b>25637 "Cook"</b> (the raw-beef model 2760; Patch Notes 11 May 2020 - "the option to cook food was showing logs as the
 * icon. This has been updated to a piece of meat instead", which rules out the logs-model twin 42454) and <b>24291 "Add to
 * bonfire"</b> (the logs model 7760; its twin 31442 carries a different model and is left unbound). Both are INFERRED
 * bindings by evidence, pinned by name/param here. Card clicks arrive as 1179 pause buttons 12 and 17
 * ({@link Native950ProductionInterface#openTools}); Close is 1179:100.
 */
public final class Native950FiremakingFireUse {
    public static final int COOK_CARD = 25637, BONFIRE_CARD = 24291;
    private static final Object KEY = new Object();

    private Native950FiremakingFireUse() { }

    private static final class Open {
        final WorldObject fire; final Runnable cook, addLogs; final Channel owner; final Native950ProductionInterface view;
        Open(Player p, WorldObject fire, Runnable cook, Runnable addLogs) {
            this.fire = fire; this.cook = cook; this.addLogs = addLogs; owner = p.getRealChannel(); view = new Native950ProductionInterface(p);
        }
    }

    /** True while both cards still name the cache's Cook / Add to bonfire tool items. */
    public static boolean available() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly() || !Native950FiremakingSkills15.pinned()) return false;
        try {
            ItemDefinitions cook = ItemDefinitions.getItemDefinitions(COOK_CARD), bonfire = ItemDefinitions.getItemDefinitions(BONFIRE_CARD);
            return cook != null && "Cook".equals(cook.getName()) && cook.getCSOpcode(2993, 0) == 16
                    && bonfire != null && "Add to bonfire".equals(bonfire.getName()) && bonfire.getCSOpcode(2993, 0) == 17;
        } catch (RuntimeException unavailable) { return false; }
    }

    /** Opens the chooser; false when the cache cards are unavailable (the caller keeps its old behaviour). */
    public static boolean open(Player p, WorldObject fire, Runnable cook, Runnable addLogs) {
        if (p == null || !p.isNative950() || fire == null || !available()) return false;
        Native950ProductionInterface.verify();
        close(p);
        Open open = new Open(p, fire, cook, addLogs);
        open.view.openTools(new int[]{COOK_CARD, BONFIRE_CARD});
        p.getTemporaryAttributtes().put(KEY, open);
        return true;
    }
    public static boolean isOpen(Player p) { return p != null && p.getTemporaryAttributtes().get(KEY) instanceof Open; }

    /** 1179 card clicks (pause buttons): 12 = Cook, 17 = Add to bonfire. */
    public static boolean dialogue(Player p, com.rs.network.protocol.modern950.Native950Actions.DialogueClickAction action) {
        Object o = p == null ? null : p.getTemporaryAttributtes().get(KEY);
        if (!(o instanceof Open) || action.interfaceId() != 1179) return false;
        Open open = (Open) o;
        close(p);
        if (open.owner != p.getRealChannel() || action.slot() != -1 || p.isLocked() || p.isDead()) return true;
        if (action.componentId() == 12) open.cook.run();
        else if (action.componentId() == 17) open.addLogs.run();
        return true;
    }
    /** 1179:100 Close (op 1). */
    public static boolean handle(Player p, com.rs.network.protocol.modern950.Native950Actions.InterfaceAction action) {
        if (!isOpen(p) || action.interfaceId() != 1179) return false;
        if (action.componentId() == 100 && action.option() == 1) close(p);
        return true;
    }
    public static void close(Player p) {
        Object o = p == null ? null : p.getTemporaryAttributtes().remove(KEY);
        if (o instanceof Open && ((Open) o).owner == p.getRealChannel()) ((Open) o).view.closeTools();
    }
}
