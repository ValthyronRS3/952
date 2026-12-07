package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Skills;

/**
 * The Knight's Sword, verification round 2 (finding 3): one raw click across the Asgarnian Ice Dungeon, walking and running.
 * Sends a raw Mine click on blurite rock 112897 from the entrance tile, and a raw Climb-up on ladder 32015 from beside the
 * rock, and reports the tick the player arrives, the tick the action happens (or none within 220 ticks), rejections and chat.
 * Run: q_probe the-knights-sword tools/quests100/knightsword/KsApproachProbe.java com.rs.game.player.client.KsApproachProbe
 */
public final class KsApproachProbe {
    public static void main(String[] args) {
        Native950QuestAcceptanceKit.main(args, "KS approach probe", 8, new WorldTile(3009, 9550, 0), k -> {
            WorldObject rock = k.object(112897, 3052, 9564, 0), ladder = k.object(32015, 3008, 9550, 0);
            k.level(Skills.MINING, 20).give(45467, 1);
            Native950Toolbelt.state(k.p()).remove(1265);
            for (boolean run : new boolean[]{false, true}) {
                k.at(3009, 9550, 0); k.p().setRun(run); k.p().setRunEnergy(100);
                long refused = k.rejections(); int chat = k.chat().size();
                k.f.objectClick(rock, 1, 112897);
                int arrive = -1, mined = -1;
                for (int t = 1; t <= 220; t++) {
                    k.tick(1);
                    if (arrive < 0 && k.p().withinDistance(rock, 1)) arrive = t;
                    if (k.p().getInventory().containsItem(668, 1)) { mined = t; break; }
                }
                System.out.println("PROBE run=" + run + " Mine from 3009,9550: arrived tick " + arrive + ", mined tick " + mined + " (-1 = never within 220), at " + k.p()
                        + ", rejections +" + (k.rejections() - refused) + ", chat " + k.chat().subList(chat, k.chat().size()));
                if (mined < 0) {
                    k.f.objectClick(rock, 1, 112897); int second = -1;
                    for (int t = 1; t <= 60; t++) { k.tick(1); if (k.p().getInventory().containsItem(668, 1)) { second = t; break; } }
                    System.out.println("PROBE run=" + run + " a second Mine click from " + k.p() + ": mined after " + second + " ticks");
                }
                k.take(668);
                k.at(3052, 9565, 0); k.p().setRun(run); k.p().setRunEnergy(100);
                refused = k.rejections(); chat = k.chat().size();
                k.f.objectClick(ladder, 1, 32015);
                int reached = -1, climbed = -1;
                for (int t = 1; t <= 220; t++) {
                    k.tick(1);
                    if (reached < 0 && k.p().withinDistance(ladder, 1)) reached = t;
                    if (k.p().getY() < 4000) { climbed = t; break; }
                }
                System.out.println("PROBE run=" + run + " Climb-up from 3052,9565: beside the ladder tick " + reached + ", climbed tick " + climbed + ", at " + k.p()
                        + ", rejections +" + (k.rejections() - refused) + ", chat " + k.chat().subList(chat, k.chat().size()));
            }
        });
    }
}
