package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.Hit;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;

/**
 * Blackjacking (wiki "Blackjacks", plus each target's own Knock-out {@code {{Thieving info}}} block).
 * A player wielding a blackjack knocks the target out, which pays a small amount of experience and
 * makes the next one or two pickpockets on that target automatic; a failed knock-out costs 100 life
 * points.
 *
 * <p>Only the {@code Knock-Out} half is implemented. The {@code Lure} option, which walks the target
 * somewhere with no other NPC of the same kind in sight, needs NPC pathing that the native layer does
 * not own, so it is not bound; knocking out works wherever the target already stands. The knock-out
 * chance is the generic {@link Native950ThievingChance#statRandomBasisPoints skilling success
 * function}, which is what these pages publish, not the pickpocket curve.</p>
 */
public final class Native950ThievingBlackjack {

    private static final Map<Integer, Knockout> BY_NPC = new TreeMap<>();
    private static final Map<String, Knockout> BY_KEY = new LinkedHashMap<>();
    private static final List<Knockout> ROWS = new ArrayList<>();
    /** Every wieldable blackjack in the 950 cache (tools/ThievingBlackjackProbe950.java). */
    private static final int[] BLACKJACKS = {4599, 4600, 6408, 6410, 6412, 6414, 6416, 6418, 6420, 18644};
    /** The generic thieving reach animation; the cache has no separate coshing sequence bound. */
    private static final int COSH_ANIMATION = 881;
    /** Wiki: "1.2 seconds per action". */
    private static final int ACTION_TICKS = 2;
    private static final String CREDITS = "native950.thieving.knockout";

    static {
        for (String[] r : Native950ThievingAssets.rows("thieving-blackjack-950.tsv")) {
            Knockout k = new Knockout(r);
            BY_KEY.put(k.key, k);
            ROWS.add(k);
            for (int id : k.npcIds) BY_NPC.put(id, k);
        }
    }

    /**
     * r6 skillingfix: wiki life points to engine hit points. This engine counts one hit point per TEN life
     * points (Player max = Constitution x 10); the wiki damage figures here are life points. A remainder
     * rounds up with probability remainder/10 through the action's own rolls, so the expected damage is the
     * wiki figure. Private on purpose (round-6 rule: no shared unit helper yet).
     */
    private static int engineHitpointsFromWikiLifePoints(int lifePoints, IntUnaryOperator rolls) {
        if (lifePoints <= 0) return 0;
        int whole = lifePoints / 10, remainder = lifePoints % 10;
        return remainder > 0 && rolls.applyAsInt(10) < remainder ? whole + 1 : whole;
    }

    private Native950ThievingBlackjack() {
    }

    public static final class Knockout {
        public final String key;
        public final int level, low, high, failDamage, looting;
        public final double knockoutXp, pickpocketXp;
        public final int[] npcIds;
        Knockout(String[] r) {
            key = r[0]; level = Integer.parseInt(r[1]); knockoutXp = Double.parseDouble(r[2]);
            low = Integer.parseInt(r[3]); high = Integer.parseInt(r[4]);
            failDamage = Integer.parseInt(r[5]); looting = Integer.parseInt(r[6]);
            pickpocketXp = Double.parseDouble(r[7]);
            String[] parts = r[8].split(",");
            npcIds = new int[parts.length];
            for (int i = 0; i < parts.length; i++) npcIds[i] = Integer.parseInt(parts[i].trim());
        }
        public int chance(int thievingLevel) { return chance(thievingLevel, 0.0); }
        /** With the wiki's global Thieving boosts (Ring of Vitur, Magpie) applied as one multiplier. */
        public int chance(int thievingLevel, double boostPercent) {
            return Native950ThievingChance.statRandomBasisPoints(thievingLevel, low, high, boostPercent);
        }
    }

    public static java.util.Collection<Knockout> knockouts() { return Collections.unmodifiableList(ROWS); }
    public static Knockout byKey(String key) { return BY_KEY.get(key); }

    /** The wiki row bound to this NPC, provided the 950 identity matches and the option is Knock-Out. */
    public static Knockout knockout(NPC npc, int option) {
        if (npc == null || option < 1 || option > 5
                || !"Knock-Out".equalsIgnoreCase(npc.getNative950MenuOption(option))
                || !Native950ThievingAssets.npc(npc.getId())) return null;
        return BY_NPC.get(npc.getId());
    }

    public static boolean accepts(NPC npc, int option) { return knockout(npc, option) != null; }

    /** The row bound to this NPC id regardless of which option was clicked. */
    public static Knockout knockoutFor(NPC npc) { return npc == null ? null : BY_NPC.get(npc.getId()); }

    /** Wiki: the knock-out needs a blackjack wielded; any of the ten counts. */
    static boolean wieldingBlackjack(Player p) {
        if (p == null || p.getEquipment() == null) return false;
        int weapon = p.getEquipment().getWeaponId();
        for (int id : BLACKJACKS) if (weapon == id && Native950ThievingAssets.item(id)) return true;
        return false;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Integer> credits(Player p) {
        Object existing = p.getTemporaryAttributtes().get(CREDITS);
        if (existing instanceof Map) return (Map<String, Integer>) existing;
        Map<String, Integer> fresh = new LinkedHashMap<>();
        p.getTemporaryAttributtes().put(CREDITS, fresh);
        return fresh;
    }

    private static String key(NPC npc) { return npc.getIndex() + ":" + npc.getId(); }

    /** How many automatic pickpockets this player still has on this knocked-out target. */
    public static int remaining(Player p, NPC npc) {
        if (p == null || npc == null) return 0;
        Integer left = credits(p).get(key(npc));
        return left == null ? 0 : left;
    }

    /** Spend one automatic pickpocket; returns false when the target is not knocked out. */
    public static boolean spend(Player p, NPC npc) {
        int left = remaining(p, npc);
        if (left <= 0) return false;
        if (left == 1) credits(p).remove(key(npc)); else credits(p).put(key(npc), left - 1);
        return true;
    }

    public static boolean start(Player p, NPC npc, int option) {
        Knockout data = knockout(npc, option);
        if (p == null || !p.isNative950() || data == null) return false;
        if (p.getSkills().getLevel(Skills.THIEVING) < data.level) {
            p.sendMessage("You need Thieving level " + data.level + " to knock this target out.");
            return false;
        }
        if (!wieldingBlackjack(p)) {
            p.sendMessage("You need to be wielding a blackjack to do that.");
            return false;
        }
        return p.getActionManager().setAction(new KnockoutAction(npc, data));
    }

    /** One knock-out attempt; success grants the automatic pickpockets, failure costs 100 life points. */
    public static final class KnockoutAction extends Action {
        private final NPC npc;
        private final int id;
        private final Knockout data;
        private final IntUnaryOperator rolls;
        private WorldTile origin;
        private Object controller;
        private boolean resolved;

        public KnockoutAction(NPC npc, Knockout data) {
            this(npc, data, bound -> ThreadLocalRandom.current().nextInt(bound));
        }

        KnockoutAction(NPC npc, Knockout data, IntUnaryOperator rolls) {
            this.npc = npc; this.id = npc.getId(); this.data = data; this.rolls = rolls;
        }

        @Override public boolean start(Player p) {
            origin = new WorldTile(p);
            controller = p.getControlerManager().getControler();
            if (!process(p) || !Native950ThievingHunterAssets.verified("sequence", COSH_ANIMATION)) return false;
            Native950FaceLock.lock(p,npc);
            p.setNextAnimation(new Animation(COSH_ANIMATION));
            setActionDelay(p, ACTION_TICKS - 1);
            return true;
        }

        @Override public boolean process(Player p) {
            if (resolved || !Native950ThievingHunterAssets.ready(p, origin, controller)
                    || !Native950ThievingHunterAssets.npcCurrent(npc, id)
                    || !Native950ThievingHunterAssets.npcReach(p, npc)
                    || Native950Thieving.underCombat(p)) return false;
            if (p.getSkills().getLevel(Skills.THIEVING) < data.level) return false;
            return wieldingBlackjack(p);
        }

        @Override public int processWithDelay(Player p) {
            if (!process(p)) return -1;
            resolved = true;
            if (rolls.applyAsInt(10000) >= data.chance(p.getSkills().getLevel(Skills.THIEVING), Native950ThievingBoosts.globalBonus(p))) {
                // Wiki: a failed knock-out costs 100 life points and the target turns on the player;
                // native aggression is owned by the combat layer and is not triggered from here.
                // failDamage is the target page's damage1 in life points ("Menaphite Thug": 100 life points).
                int damage = Math.min(engineHitpointsFromWikiLifePoints(data.failDamage, rolls), Math.max(0, p.getHitpoints() - 1));
                if (damage > 0) {
                    p.setHitpoints(p.getHitpoints() - damage);
                    p.getNextHits().add(new Hit(npc, damage, Hit.HitLook.MELEE_DAMAGE, 0));
                    p.addHitBars();
                    p.refreshHitPoints();
                }
                p.sendMessage("You fail to knock them out, and they hit you back.");
                return -1;
            }
            if (data.knockoutXp > 0) Native950Thieving.addXp(p, data.knockoutXp);
            credits(p).put(key(npc), data.looting);
            p.sendMessage(data.looting > 1
                    ? "You knock them out. You can pickpocket them " + data.looting + " times."
                    : "You knock them out. You can pickpocket them once.");
            return -1;
        }

        @Override public void stop(Player p) {
            if (!resolved) p.setNextAnimation(new Animation(-1));
            setActionDelay(p, ACTION_TICKS);
        }
    }
}
