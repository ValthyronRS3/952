package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;

import static com.rs.game.player.client.Native950QStolenHearts.*;

/**
 * Al Kharid rooftop course from Dommik's crafting store to the palace roof.
 * Each scenery interaction advances {@link Native950QStolenHearts#parkStep} when in order.
 */
final class Native950QStolenHeartsParkour {
    private final Native950QStolenHearts q;

    /** Ordered course object ids matching the quick guide. */
    static final int[] COURSE = {
            DOMMIK_LADDER, // 0 climb store
            PLANK,         // 1 walk across
            AWNING_SLIDE,  // 2 slide
            WASHING,       // 3 washing line
            LADDER_A,      // 4 climb
            PLANKS,        // 5 cross planks
            LADDER_B,      // 6 climb
            SCAFFOLD_A,    // 7 jump scaffold
            RUG,           // 8 climb down rug
            FRAME,         // 9 swing frame
            SCAFFOLD_B,    // 10 jump
            AWNING_BOUNCE, // 11 bounce
            BRICK_A,       // 12 climb brickwork
            FLAGPOLE,      // 13 leave it to Ozan
            BRICK_B        // 14 climb to roof / cutscene
    };

    static final WorldTile[] LANDS = {
            new WorldTile(3321, 3194, 1), // after Dommik ladder
            new WorldTile(3318, 3187, 2),
            new WorldTile(3315, 3178, 1),
            new WorldTile(3306, 3185, 1),
            new WorldTile(3301, 3188, 2),
            new WorldTile(3290, 3189, 2),
            new WorldTile(3285, 3189, 3),
            new WorldTile(3283, 3187, 2),
            new WorldTile(3277, 3187, 1),
            new WorldTile(3274, 3186, 1),
            new WorldTile(3271, 3187, 1),
            new WorldTile(3269, 3175, 1),
            new WorldTile(3282, 3164, 1),
            new WorldTile(3285, 3160, 2),
            new WorldTile(3292, 3152, 2)
    };

    Native950QStolenHeartsParkour(Native950QStolenHearts q) { this.q = q; }

    boolean handles(int id) {
        for (int c : COURSE) if (c == id) return true;
        return false;
    }

    void use(Player p, int id) {
        if (!q.valid(p) || q.stage(p) < ROOFTOPS || q.stage(p) >= VAULT) return;
        int step = parkStep(q.questFlags(p));
        int expected = step < COURSE.length ? COURSE[step] : -1;
        if (id != expected) {
            // allow re-clicking the current or previous piece; block skipping ahead
            int idx = index(id);
            if (idx < 0 || idx > step) {
                p.sendMessage("You need to wait for Ozan - finish the previous rooftop obstacle first.");
                return;
            }
            if (idx < LANDS.length) p.setNextWorldTile(LANDS[idx]);
            return;
        }
        q.combat.ensureFollower(p);
        if (step < LANDS.length) p.setNextWorldTile(LANDS[step]);
        String msg = message(step);
        if (msg != null) p.sendMessage(msg);
        int next = step + 1;
        q.setFlags(p, withPark(q.questFlags(p), next));
        if (next >= COURSE.length) {
            if (q.at(p, ROOFTOPS)) {
                q.advance(p, ROOFTOPS, PALACE_ROOF);
                p.sendMessage("Osman and the Emir argue below about Menaphos and the prince...");
                p.sendMessage("Ozan whispers: the Kharid-ib is in the vault. Break in through the skylight.");
            }
        }
    }

    private static int index(int id) {
        for (int i = 0; i < COURSE.length; i++) if (COURSE[i] == id) return i;
        return -1;
    }

    private static String message(int step) {
        switch (step) {
            case 0: return "You climb onto Dommik's roof.";
            case 1: return "You walk across the plank.";
            case 2: return "You slide down the awning.";
            case 3: return "You tip-toe across the washing line.";
            case 7: return "You leap from the scaffold.";
            case 9: return "You swing across the wooden frame.";
            case 11: return "You bounce off the awning toward the bank.";
            case 13: return "Ozan fires a grapple at the palace. You shimmy across.";
            case 14: return "You climb onto the palace roof.";
            default: return null;
        }
    }
}
