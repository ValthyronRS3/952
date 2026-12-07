package com.rs.game.player.client;

import com.rs.game.player.Player;

/** Chat rights byte. Row 2 of the client crown table is the Jagex moderator image. */
final class Native950ChatCrown {
    static final int JMOD = 2;

    static int rights(Player player) {
        String name = player == null ? null : player.getUsername();
        return name != null && name.equalsIgnoreCase("harry") ? JMOD : 0;
    }

    private Native950ChatCrown() { }
}
