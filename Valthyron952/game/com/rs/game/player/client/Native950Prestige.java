package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

/**
 * Account prestige: when every skill is at least level 99, {@code ::prestige} resets all skills and awards prestige
 * points scaled by XP above the level-99 threshold (conservative curve). {@code ::prestigeshop} opens
 * {@link Native950PrestigeShop} (large option window with real prestige-point prices).
 *
 * <p>Layout (tag {@link #TAG}, version 1, 13 bytes): version, int points, int prestigeCount, int reserved.</p>
 */
public final class Native950Prestige {
    public static final int TAG = 455, VERSION = 1, BYTES = 13, CAP = 1_000_000;
    /** Flat award for completing a prestige, before XP bonuses. */
    static final int BASE_POINTS = 40;
    /** One bonus point per this much XP above level 99, per skill. */
    static final int XP_PER_POINT = 15_000_000;
    /** Cap on XP-based bonus points from a single skill. */
    static final int MAX_BONUS_PER_SKILL = 12;

    private Native950Prestige() { }

    static int[] read(Player p) {
        byte[] raw = p == null ? null : Native950FeatureState.stored(p).get(TAG);
        if (raw == null || raw.length != BYTES || raw[0] != VERSION) return new int[]{0, 0, 0};
        ByteBuffer b = ByteBuffer.wrap(raw); b.get();
        int points = b.getInt(), count = b.getInt(), reserved = b.getInt();
        if (points < 0 || points > CAP || count < 0) return new int[]{0, 0, 0};
        return new int[]{points, count, reserved};
    }

    static byte[] encode(int points, int count, int reserved) {
        if (points < 0 || points > CAP || count < 0) throw new IllegalArgumentException("prestige state out of range");
        return ByteBuffer.allocate(BYTES).put((byte) VERSION).putInt(points).putInt(count).putInt(reserved).array();
    }

    static void write(Player p, int points, int count, int reserved) {
        if (p == null) throw new IllegalArgumentException("prestige state out of range");
        Native950FeatureState.put(p, TAG, encode(points, count, reserved));
    }

    public static int points(Player p) { return read(p)[0]; }
    public static int prestigeCount(Player p) { return read(p)[1]; }

    /** Spends points if the player has them; otherwise leaves state unchanged. */
    public static boolean spend(Player p, int amount) {
        if (p == null || amount < 0) return false;
        int[] s = read(p);
        if (s[0] < amount) return false;
        write(p, s[0] - amount, s[1], s[2]);
        return true;
    }

    /**
     * Planned feature-state after spending {@code amount} prestige points (atomic shop purchases).
     * Null when the player cannot afford it.
     */
    static Native950FeatureState planSpend(Player p, int amount) {
        if (p == null || amount < 0) return null;
        int[] s = read(p);
        if (s[0] < amount) return null;
        return Native950FeatureState.stored(p).with(TAG, encode(s[0] - amount, s[1], s[2]));
    }

    /** True when every skill's XP level is at least 99. */
    public static boolean eligible(Player p) {
        if (p == null || p.getSkills() == null) return false;
        Skills skills = p.getSkills();
        for (int i = 0; i < Skills.SKILL_COUNT; i++)
            if (skills.getLevelForXp(i) < 99) return false;
        return true;
    }

    /** Skills still below 99, for the refusal message. */
    static List<String> missing(Player p) {
        List<String> out = new ArrayList<>();
        if (p == null || p.getSkills() == null) return out;
        Skills skills = p.getSkills();
        for (int i = 0; i < Skills.SKILL_COUNT; i++)
            if (skills.getLevelForXp(i) < 99) out.add(Skills.SKILL_NAME[i]);
        return out;
    }

    /**
     * Points that would be awarded for prestiginge now: {@link #BASE_POINTS} plus up to
     * {@link #MAX_BONUS_PER_SKILL} per skill from XP above level 99 ({@link #XP_PER_POINT} XP each).
     * Bare 99s ~ 40; all skills at 200m ~ 388.
     */
    public static int previewAward(Player p) {
        if (!eligible(p)) return 0;
        Skills skills = p.getSkills();
        int total = BASE_POINTS;
        for (int i = 0; i < Skills.SKILL_COUNT; i++) {
            int threshold = Skills.getXPForLevel(i, 99);
            double excess = Math.max(0, skills.getXp(i) - threshold);
            int bonus = (int) Math.min(MAX_BONUS_PER_SKILL, Math.floor(excess / XP_PER_POINT));
            total += bonus;
        }
        return total;
    }

    /** {@code ::prestige} - confirm dialogue when eligible. */
    public static void command(Player player) {
        if (player == null) return;
        if (!eligible(player)) {
            List<String> left = missing(player);
            player.sendMessage("You need all skills at level 99 to prestige.");
            if (!left.isEmpty()) {
                String sample = String.join(", ", left.subList(0, Math.min(6, left.size())));
                if (left.size() > 6) sample += " (+" + (left.size() - 6) + " more)";
                player.sendMessage("Still below 99: " + sample + ".");
            }
            player.sendMessage("You currently have " + points(player) + " prestige point"
                    + (points(player) == 1 ? "" : "s") + " (prestiges: " + prestigeCount(player) + ").");
            return;
        }
        int award = previewAward(player);
        Native950PofDialogue.open(player,
                Native950PofDialogue.textPage(
                        "Prestige resets every skill back to level 1 (Constitution to 10).",
                        "You will receive " + award + " prestige point" + (award == 1 ? "" : "s") + ".",
                        "Higher XP above 99 awards more points (capped per skill).",
                        "Spend them with ::prestigeshop. This cannot be undone."),
                Native950PofDialogue.choose("Prestige now for " + award + " points?",
                        "Yes, prestige my account.", (Runnable) () -> confirm(player, award),
                        "No, keep my levels.", (Runnable) () -> player.sendMessage("Prestige cancelled.")));
    }

    static void confirm(Player player, int expectedAward) {
        if (!eligible(player)) {
            player.sendMessage("You are no longer eligible to prestige.");
            return;
        }
        int award = previewAward(player);
        if (award != expectedAward) {
            player.sendMessage("Your prestige award changed. Run ::prestige again.");
            return;
        }
        Skills skills = player.getSkills();
        for (int i = 0; i < Skills.SKILL_COUNT; i++) skills.resetLevel(i);
        try {
            int maxHp = skills.getLevel(Skills.HITPOINTS) * 10;
            if (player.getHitpoints() > maxHp) player.setHitpoints(maxHp);
        } catch (RuntimeException ignored) { }
        int[] state = read(player);
        long next = (long) state[0] + award;
        int pts = (int) Math.min(CAP, next);
        int level = state[1] + 1;
        write(player, pts, level, state[2]);
        player.sendMessage("You prestige! Awarded " + award + " prestige points. Balance: " + pts + ".");
        player.sendMessage("Total prestiges: " + level + ". Open the shop with ::prestigeshop.");
        World.sendWorldMessage("<img=6><col=00BFFF>News: " + player.getDisplayName()
                + " has reached Prestige " + level + " and earned " + award + " prestige points!</col>", false);
        Native950Discord.prestige(player.getDisplayName(), level, award);
    }

    /** {@code ::prestigeshop} - large selector with real prestige-point prices. */
    public static void shop(Player player) {
        if (player == null) return;
        player.sendMessage("Prestige points: " + points(player)
                + ". Prestiges completed: " + prestigeCount(player) + ".");
        Native950PrestigeShop.open(player);
    }
}
