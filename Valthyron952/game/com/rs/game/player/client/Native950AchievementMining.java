package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.Skills;

/** My Sick Four Tick Trick: an action-owned streak, never elapsed wall time or saved partial progress. */
public final class Native950AchievementMining {
    private Native950AchievementMining() { }

    /**
     * Wiki revision 36792122 prescribes replenishing after every strike and identifies full-stamina
     * green sparks. It does not publish a numeric "nearly maximum" boundary: require full stamina
     * before each successful swing rather than inventing a percentage. A normal swing's subsequent
     * drain is allowed until the next swing; non-draining rocks never qualify.
     */
    public static final class Streak {
        private int ticks, sinceSwing, notice;
        private boolean active, swung, complete;

        private boolean eligible(Player p, boolean draining) {
            return draining && p.isNative950() && p.isActive() && !p.hasFinished() && !p.isDead()
                    && !p.isLocked() && p.getSkills().getLevel(Skills.MINING) >= 15
                    && p.getDialogueManager().getDialogue() == null && !p.getInterfaceManager().containsScreenInter();
        }
        public void reset() { ticks=sinceSwing=notice=0; active=swung=false; }
        public void refill(Player p, boolean draining) {
            if(complete)return;
            if (!eligible(p,draining)) { reset(); return; }
            if (!active) {
                complete=Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(Native950AchievementEvents.TAG)).containsKey(2788<<16);
                if(complete)return;
                reset(); active=true;
            }
        }
        /** Called once by the original action processor, including ticks between actual swings. */
        public void tick(Player p, boolean draining) {
            if (complete) return;
            if (!eligible(p,draining)) { reset(); return; }
            if (!active) return;
            ticks++; sinceSwing++;
            // Initial start has the engine's four-delay countdown; ordinary swings are four ticks apart.
            if (sinceSwing > (swung ? 4 : 5)) { reset(); return; }
            // A swing due this tick must commit and validate stamina before any progress is published.
            if (swung && p.getActionManager().getActionDelay() > 0) publish(p);
        }
        /** Only after the scheduled swing and all its output/custody checks have succeeded. */
        public void swing(Player p, boolean draining, boolean fullStamina) {
            if (complete) return;
            if (!fullStamina || !eligible(p,draining)) { reset(); return; }
            if (!active) refill(p,draining);
            swung=true; sinceSwing=0; publish(p);
        }
        private void publish(Player p) {
            if (ticks >= 100) {
                Native950AchievementDefinitions.Condition c=Native950AchievementDefinitions.get(2788).completion.get(0);
                if(c.kind!=Native950AchievementDefinitions.Kind.VARBIT || c.ids.length!=1 || c.ids[0]!=43059 || c.target!=1)
                    throw new IllegalStateException("Changed four-tick achievement binding");
                Native950AchievementEvents.mark(p,2788,0);
                complete=Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(Native950AchievementEvents.TAG)).containsKey(2788<<16);
                return;
            }
            int progress=ticks/25;
            if(progress>notice) { notice=progress; p.sendMessage("You can do it! "+(60-progress*15)+" seconds to go!"); }
        }
    }
}
