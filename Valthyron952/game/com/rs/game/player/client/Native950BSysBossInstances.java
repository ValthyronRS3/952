package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;

/** The system owner of boss instance prompts and timer UI (FOUNDATION 2.1, 2.10). */
final class Native950BSysBossInstances implements Native950BossModule {
    static final String KEY = "sys:boss-instances";

    public String key() { return KEY; }

    @Override public boolean text(Player p, Native950Actions.StringDialogueAction action) {
        return Native950BossInstanceUi.text(p, action);
    }

    @Override public boolean handleButton(Player p, Native950Actions.InterfaceAction action) {
        return Native950BossInstanceUi.handleButton(p, action);
    }

    @Override public void onLogout(Player p) { Native950BossInstanceUi.onLogout(p); }

    @Override public void worldTick() { Native950BossInstanceUi.tick(); }
}
