package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.npc.familiar.Familiar;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.content.Pots;
import com.rs.utils.Colors;
import com.rs.utils.Utils;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * The timed potion effects the first potions pass could not admit because no native system carried
 * them. Each one is built on a host system that already exists in this tree; the families whose host
 * system genuinely does not exist stay refused (see {@code reports/r2-potions2-2026-09-21.md}).
 *
 * <ul>
 * <li><b>Stamina</b> ("Stamina potion"): "temporarily raise the player's Agility level by 6,
 * diminishing by 1 level every minute, and provide a 6-minute effect that restores run energy to
 * 100% every three seconds". The Agility boost is an ordinary boost that the world restore task
 * already decays; the run-energy half is this class's five-tick refill window.</li>
 * <li><b>A timed non-combat boost</b> for the extreme skilling potions. "Extreme cooking potion":
 * "boosts Cooking by 1-17 levels for 6 minutes. It is similar to Overload in that the boost is
 * reapplied every 15 seconds ... After the 6 minutes have passed, the boost will reset to the base
 * level." The same machinery fixes extreme hunter, divination, invention and runecrafting, which
 * previously decayed a level a minute because no timed non-combat boost existed.</li>
 * <li><b>Summoning renewal</b> ("Summoning renewal"): "replenishes summoning points and special move
 * points over a six-minute period after consuming a dose. At level 99, they restore 545 summoning
 * points and 60 special move points in total." See {@link #summoningRenewalTotal(int)} for the only
 * interpolation rule this class uses and why.</li>
 * <li><b>Harvest</b> ("Harvest potion", "Sweet potato"): "Once it is active, sweet potatoes will be
 * harvested instead of regular potatoes" - the seven allotment produce items become their mega
 * versions for six minutes.</li>
 * <li><b>Charming</b> ("Charming potion"): "increases the base number of charms dropped by a monster
 * by 1 for 6 minutes".</li>
 * <li><b>Spirit attraction</b> ("Spirit attraction potion"): "automatically collects various spirits
 * that are typically spawned while skilling for 15 minutes"; of that list only the fire spirit has a
 * native spawner in this tree ({@link Native950FireSpirit}).</li>
 * </ul>
 *
 * <p>Every timer here is persisted in feature tag 19's extras list ({@link Native950PotionTimers}),
 * so all of them survive relogin, and all of them are carried across {@code Entity.reset(true)} by
 * {@link Native950PotionEffects#snapshotAcrossReset(Player)} so they survive death like the other
 * persistent potion effects ("Potions", 13 November 2023).
 */
public final class Native950PotionBuffs {

    /** "restores run energy to 100% every three seconds": three seconds is five 600 ms ticks. */
    public static final int STAMINA_ENERGY_PERIOD_TICKS = 5;
    /** "Stamina potion": "temporarily raise the player's Agility level by 6". */
    public static final int STAMINA_AGILITY_BOOST = 6;
    /** "Spirit attraction potion": "for 15 minutes when consumed". */
    public static final long SPIRIT_ATTRACTION_MILLIS = 15 * Native950PotionEffects.MINUTE;
    /** "Special moves": "The maximum spell points are always 60"; a renewal restores a full bar. */
    public static final int SUMMONING_RENEWAL_SPECIAL = 60;

    /** Extras kinds persisted in feature tag 19. Never renumber: these are on-disk codes. */
    public static final int KIND_STAMINA = 1, KIND_SUMMONING_RENEWAL = 2, KIND_TIMED_BOOST = 3,
            KIND_CHARMING = 4, KIND_HARVEST = 5, KIND_SPIRIT_ATTRACTION = 6, KIND_JUJU = 7;
    public static final int MAX_KIND = KIND_JUJU;

    static final String STAMINA_TICKS = "n950.staminaTicks", SUMMONING_RENEWAL_TICKS = "n950.summoningRenewalTicks",
            SUMMONING_RENEWAL_TOTAL = "n950.summoningRenewalTotal", TIMED_BOOST = "n950.timedBoost",
            CHARMING = "n950.charmingExpiry", HARVEST = "n950.harvestExpiry", SPIRIT = "n950.spiritAttractionExpiry";

    public static final String STAMINA_EXPIRED = "Your stamina potion has worn off.";
    public static final String SUMMONING_RENEWAL_EXPIRED = "Your summoning renewal effect has run out.";
    public static final String CHARMING_EXPIRED = "Your charming potion has worn off.";
    public static final String HARVEST_EXPIRED = "Your harvest potion has worn off.";
    public static final String SPIRIT_ATTRACTION_EXPIRED = "Your spirit attraction potion has worn off.";
    /**
     * "Spirit attraction potion" quotes this line verbatim: {@code Your spirit attraction potion
     * allows you to catch the spirit as it spawns.} in colour {@code #9D0000}.
     */
    public static final String SPIRIT_ATTRACTION_CAUGHT =
            "<col=9D0000>Your spirit attraction potion allows you to catch the spirit as it spawns.";

    /**
     * "Harvest potion": the seven allotment produce items and the mega produce each becomes, from the
     * page's own Produce analysis table. Ids are SHA-256 pinned in {@link #PIN_RESOURCE}.
     */
    private static final int[][] MEGA_PRODUCE = {
        {1942, 48929},   // Raw potato   -> Sweet potato
        {1957, 48939},   // Onion        -> Red onion
        {1965, 48931},   // Cabbage      -> Cannonball cabbage
        {1982, 48927},   // Tomato       -> Heirloom tomato
        {5986, 48933},   // Sweetcorn    -> Rainbow sweetcorn
        {5504, 48937},   // Strawberry   -> White strawberry
        {5982, 48935}};  // Watermelon   -> Golden watermelon

    static final String PIN_RESOURCE = "/native950/potions2-950.properties";
    private static Properties pins;
    private static Object verifiedStore;

    /**
     * Stable on-disk codes for the juju effects, so a juju timer can be saved without depending on
     * {@code Pots.Effects} ordinals. Append only; never reorder and never reuse a code.
     */
    private static final String[] JUJU_CODES = {
        "HUNTER_JUJU", "SCENTLESS_JUJU", "FARMING_JUJU", "COOKING_JUJU", "FISHING_JUJU", "MINING_JUJU",
        "WOODCUTTING_JUJU", "SARADOMINS_BLESSING_JUJU", "GUTHIXS_GIFT_JUJU", "ZAMORAKS_FAVOUR_JUJU",
        "PERFECT_WOODCUTTING_JUJU", "PERFECT_FARMING_JUJU", "PERFECT_MINING_JUJU", "PERFECT_SMITHING_JUJU",
        "PERFECT_AGILITY_JUJU", "PERFECT_PRAYER_JUJU", "PERFECT_HERBLORE_JUJU", "PERFECT_DUNGEONEERING_JUJU",
        "PERFECT_FISHING_JUJU",
        // "Perfect plus potion" is tracked on the same manager so that it expires, persists and
        // blocks the perfect juju potions with one piece of state.
        "PERFECT_PLUS"};

    private Native950PotionBuffs() { }

    // ------------------------------------------------------------------ pure formulas

    /**
     * Summoning points a dose of summoning renewal restores over its six minutes, on this engine's
     * Summoning scale (maximum points = the Summoning level; RS3's are ten times larger).
     *
     * <p><b>The wiki states one value only</b>: "At level 99, they restore 545 summoning points and
     * 60 special move points in total" ("Summoning renewal"; "Special moves" repeats both). No page,
     * module or calculator states a per-level formula. The interpolation rule used here, written down
     * so it can be checked or replaced:
     *
     * <ol>
     * <li>Summoning points and prayer points are the same shape of resource - both are the skill
     * level times ten ("Summoning points": the 20 August 2018 update "separated summoning points from
     * the Summoning skill level (with a multiplication by 10), much like ... prayer points from the
     * Prayer skill").</li>
     * <li>Prayer renewal, the same six-minute over-time restore, has a per-level total the wiki does
     * state: {@code floor(4.3 x level + 120)} ({@code Module:Prayer restore comparison}), which is
     * {@code floor(4.3 x 99 + 120) = 545} at level 99 - the summoning renewal's stated figure exactly.</li>
     * <li>So the summoning renewal is implemented on the prayer renewal's curve, divided by ten for
     * this engine's Summoning scale: {@code floor(0.43 x level + 12)}, which is 54 at level 99 and
     * reproduces the wiki's only stated value. Every level other than 99 is this interpolation, not a
     * wiki number, and is reported as such.</li>
     * </ol>
     */
    public static int summoningRenewalTotal(int summoningLevel) {
        if (summoningLevel < 1) return 0;
        return Native950PotionEffects.points(summoningLevel, 0.43, 12);
    }

    /** The mega produce an allotment produce id becomes under a harvest potion, or the id itself. */
    public static int megaProduce(int produce) {
        for (int[] row : MEGA_PRODUCE) if (row[0] == produce) return row[1];
        return produce;
    }

    /** The seven produce ids the harvest potion substitutes, base then mega. */
    public static int[][] megaProduce() {
        int[][] copy = new int[MEGA_PRODUCE.length][];
        for (int i = 0; i < MEGA_PRODUCE.length; i++) copy[i] = MEGA_PRODUCE[i].clone();
        return copy;
    }

    /** The on-disk code of a juju effect, or -1 when it is not one. */
    public static int jujuCode(Pots.Effects effect) {
        if (effect == null) return -1;
        for (int code = 0; code < JUJU_CODES.length; code++) if (JUJU_CODES[code].equals(effect.name())) return code;
        return -1;
    }

    /** The juju effect a saved code names, or null when the code is out of range. */
    public static Pots.Effects jujuEffect(int code) {
        if (code < 0 || code >= JUJU_CODES.length) return null;
        try { return Pots.Effects.valueOf(JUJU_CODES[code]); } catch (IllegalArgumentException renamed) { return null; }
    }

    public static int jujuCodeCount() { return JUJU_CODES.length; }

    // ------------------------------------------------------------------ cache pins

    private static synchronized Properties pins() {
        if (pins == null) {
            Properties loaded = new Properties();
            try (InputStream in = Native950PotionBuffs.class.getResourceAsStream(PIN_RESOURCE)) {
                if (in == null) throw new IllegalStateException("Missing 950 harvest pins " + PIN_RESOURCE);
                loaded.load(in);
            } catch (java.io.IOException e) { throw new IllegalStateException(e); }
            pins = loaded;
        }
        return pins;
    }

    public static synchronized int pinCount() {
        int count = 0;
        for (String key : pins().stringPropertyNames()) if (key.startsWith("item.")) count++;
        return count;
    }

    /**
     * Every produce id the harvest substitution reads or writes must still hash to its pin, and every
     * juju code must still name a live {@code Pots.Effects} constant. Called by the cache preflight;
     * a changed cache fails the boot rather than handing out the wrong item.
     */
    public static synchronized void verifyCacheBindings() {
        for (int code = 0; code < JUJU_CODES.length; code++)
            if (jujuEffect(code) == null) throw new IllegalStateException("Juju effect code " + code + " no longer exists: " + JUJU_CODES[code]);
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return;
        if (verifiedStore == Cache.STORE) return;
        int count = 0;
        for (String key : pins().stringPropertyNames()) {
            if (!key.startsWith("item.")) throw new IllegalStateException("Unexpected harvest pin " + key);
            int id = Integer.parseInt(key.substring(5));
            byte[] raw = Cache.STORE.getIndexes()[19].getFile(id >>> 8, id & 255);
            ItemDefinitions d = raw == null ? null : ItemDefinitions.decodeStrict947(id, raw, null);
            if (d == null || !key.substring(5).equals(Integer.toString(id))
                    || !pins().getProperty(key).equals(Native950Potions.hex(Native950Potions.sha256(raw))))
                throw new IllegalStateException("Changed 950 harvest produce definition " + id);
            count++;
        }
        for (int[] row : MEGA_PRODUCE)
            for (int id : row)
                if (pins().getProperty("item." + id) == null) throw new IllegalStateException("Unpinned harvest produce " + id);
        if (count != MEGA_PRODUCE.length * 2) throw new IllegalStateException("Incomplete 950 harvest pins: " + count);
        verifiedStore = Cache.STORE;
    }

    // ------------------------------------------------------------------ starting effects

    /** Stamina: the run-energy half. The Agility boost is applied by the Pots affected-skill loop. */
    public static void startStamina(Player player) {
        setTicks(player, STAMINA_TICKS, Native950PotionEffects.durationTicks(player, Native950PotionEffects.EFFECT_TICKS) + 1);
        refillEnergy(player);
    }

    /** Re-arms a running stamina window with {@code remaining} ticks left (relogin, tests). */
    public static void resumeStamina(Player player, int remaining) {
        setTicks(player, STAMINA_TICKS, Math.max(1, Math.min(Native950PotionEffects.MAX_TIMER_TICKS, remaining)));
    }

    public static int staminaTicks(Player player) { return ticks(player, STAMINA_TICKS); }

    /** Summoning renewal: summoning points and familiar special move points over six minutes. */
    public static void startSummoningRenewal(Player player) {
        resumeSummoningRenewal(player, summoningRenewalTotal(player.getSkills().getLevelForXp(Skills.SUMMONING)),
                Native950PotionEffects.EFFECT_TICKS + 1);
    }

    public static void resumeSummoningRenewal(Player player, int total, int remaining) {
        player.getTemporaryAttributtes().put(SUMMONING_RENEWAL_TOTAL, Integer.valueOf(total));
        setTicks(player, SUMMONING_RENEWAL_TICKS, Math.max(1, Math.min(Native950PotionEffects.MAX_TIMER_TICKS, remaining)));
    }

    public static int summoningRenewalTicks(Player player) { return ticks(player, SUMMONING_RENEWAL_TICKS); }

    public static int summoningRenewalTotal(Player player) {
        Object total = player.getTemporaryAttributtes().get(SUMMONING_RENEWAL_TOTAL);
        return total instanceof Integer ? (Integer) total : 0;
    }

    /**
     * Starts (or refreshes) the six-minute non-combat boost on one skill and applies it at once. The
     * boost value is re-derived from the skill's total experience on every reapplication, exactly as
     * the overload re-derives its percentage from the base level.
     */
    public static void startTimedBoost(Player player, int skill) {
        resumeTimedBoost(player, skill, Native950PotionEffects.durationTicks(player, Native950PotionEffects.EFFECT_TICKS) + 1);
        applyTimedBoost(player, skill);
    }

    public static void resumeTimedBoost(Player player, int skill, int remaining) {
        if (skill < 0 || skill >= Skills.SKILL_COUNT) return;
        int[] boosts = timedBoosts(player);
        boosts[skill] = Math.max(1, Math.min(Native950PotionEffects.MAX_TIMER_TICKS, remaining));
        player.getTemporaryAttributtes().put(TIMED_BOOST, boosts);
    }

    public static int timedBoostTicks(Player player, int skill) {
        if (skill < 0 || skill >= Skills.SKILL_COUNT) return 0;
        return timedBoosts(player)[skill];
    }

    /** The wiki's 150,000-XP ladder applied to the skill's current level. */
    public static void applyTimedBoost(Player player, int skill) {
        int current = player.getSkills().getLevel(skill), base = player.getSkills().getLevelForXp(skill);
        int boost = Native950PotionEffects.extremeSkillingBoost(player.getSkills().getXp(skill));
        player.getSkills().set(skill, Native950PotionEffects.boost(current, base, 0, boost));
    }

    /** Expiry: "the boost will reset to the base level" ("Extreme cooking potion"). */
    public static void endTimedBoost(Player player, int skill) {
        int[] boosts = timedBoosts(player);
        if (skill >= 0 && skill < boosts.length) boosts[skill] = 0;
        player.getTemporaryAttributtes().put(TIMED_BOOST, boosts);
        if (player.isDead()) return;
        int current = player.getSkills().getLevel(skill), base = player.getSkills().getLevelForXp(skill);
        if (current > base) player.getSkills().set(skill, base);
    }

    public static void startCharming(Player player) { setExpiry(player, CHARMING, 6 * Native950PotionEffects.MINUTE); }
    public static void startHarvest(Player player) { setExpiry(player, HARVEST, 6 * Native950PotionEffects.MINUTE); }
    public static void startSpiritAttraction(Player player) { setExpiry(player, SPIRIT, SPIRIT_ATTRACTION_MILLIS); }

    public static boolean charmingActive(Player player) { return active(player, CHARMING); }
    public static boolean harvestActive(Player player) { return active(player, HARVEST); }
    public static boolean spiritAttractionActive(Player player) { return active(player, SPIRIT); }

    public static long charmingExpiry(Player player) { return expiry(player, CHARMING); }
    public static long harvestExpiry(Player player) { return expiry(player, HARVEST); }
    public static long spiritAttractionExpiry(Player player) { return expiry(player, SPIRIT); }

    // ------------------------------------------------------------------ host-system hooks

    /**
     * {@link Native950Farming} hook: the produce one allotment pick hands over. "Sweet potato":
     * "Once it is active, sweet potatoes will be harvested instead of regular potatoes."
     */
    public static int harvestProduce(Player player, int produce) {
        if (player == null || !harvestActive(player)) return produce;
        int mega = megaProduce(produce);
        return mega != produce && pins().getProperty("item." + mega) != null ? mega : produce;
    }

    /**
     * {@link Native950SummoningCharms} hook: "increases the base number of charms dropped by a
     * monster by 1". The charm table rolls one charm of a colour per kill, so a successful roll pays
     * two while the potion is active; the chance of a drop is untouched.
     */
    public static int extraCharms(Player player) {
        return player != null && charmingActive(player) ? 1 : 0;
    }

    // ------------------------------------------------------------------ the tick

    /**
     * One engine tick of every buff above. Called once from {@code Player.processEntity} before the
     * overload block, so an overload expiring in the same tick (which returns from that method)
     * cannot starve these timers.
     */
    public static void tick(Player player) {
        // Not gated on isNative950: only the native Drink route admits these potions, but a legacy
        // 910 item handler can still reach Pots.pot, and a timer that never ticks would never expire.
        if (player == null) return;
        tickStamina(player);
        tickSummoningRenewal(player);
        tickTimedBoosts(player);
        tickExpiry(player, CHARMING, CHARMING_EXPIRED);
        tickExpiry(player, HARVEST, HARVEST_EXPIRED);
        tickExpiry(player, SPIRIT, SPIRIT_ATTRACTION_EXPIRED);
    }

    private static void tickStamina(Player player) {
        int remaining = ticks(player, STAMINA_TICKS);
        if (remaining <= 0) return;
        if (remaining == 1) {
            setTicks(player, STAMINA_TICKS, 0);
            player.sendMessage(Colors.RED + STAMINA_EXPIRED);
            return;
        }
        // The same cadence idiom the overload uses: the dose starts at duration + 1, so (remaining - 1)
        // counts whole ticks elapsed and the refill lands on the tick after each three-second step.
        if ((remaining - 1) % STAMINA_ENERGY_PERIOD_TICKS == 0) refillEnergy(player);
        setTicks(player, STAMINA_TICKS, remaining - 1);
    }

    private static void refillEnergy(Player player) {
        if (player.getRunEnergy() < 100) player.setRunEnergy(100);
    }

    private static void tickSummoningRenewal(Player player) {
        int remaining = ticks(player, SUMMONING_RENEWAL_TICKS);
        if (remaining <= 0) return;
        if (remaining == 1) {
            endSummoningRenewal(player);
            player.sendMessage(Colors.RED + SUMMONING_RENEWAL_EXPIRED);
            return;
        }
        int total = summoningRenewalTotal(player);
        int points = Native950PotionEffects.renewalDueExtended(total, remaining);
        if (points > 0) {
            int current = player.getSkills().getLevel(Skills.SUMMONING), base = player.getSkills().getLevelForXp(Skills.SUMMONING);
            if (current < base) player.getSkills().set(Skills.SUMMONING, Math.min(base, current + points));
        }
        int special = Native950PotionEffects.renewalDueExtended(SUMMONING_RENEWAL_SPECIAL, remaining);
        if (special > 0) {
            Familiar familiar = player.getFamiliar();
            if (familiar != null) familiar.restoreSpecialAttack(special);
            Native950Familiars.restoreSpecialPoints(player, special); // SKILLS11P2 summoning: the renewal's special points reach the native familiar
        }
        setTicks(player, SUMMONING_RENEWAL_TICKS, remaining - 1);
    }

    public static void endSummoningRenewal(Player player) {
        player.getTemporaryAttributtes().remove(SUMMONING_RENEWAL_TOTAL);
        setTicks(player, SUMMONING_RENEWAL_TICKS, 0);
    }

    private static void tickTimedBoosts(Player player) {
        int[] boosts = timedBoosts(player);
        boolean any = false;
        for (int skill = 0; skill < boosts.length; skill++) {
            int remaining = boosts[skill];
            if (remaining <= 0) continue;
            if (remaining == 1) {
                endTimedBoost(player, skill);
                player.sendMessage(Colors.RED + "Your " + Skills.SKILL_NAME[skill].toLowerCase() + " boost has worn off.");
                continue;
            }
            if ((remaining - 1) % Native950PotionEffects.OVERLOAD_REAPPLY_TICKS == 0) applyTimedBoost(player, skill);
            boosts[skill] = remaining - 1;
            any = true;
        }
        if (any) player.getTemporaryAttributtes().put(TIMED_BOOST, boosts);
    }

    private static void tickExpiry(Player player, String key, String message) {
        long value = expiry(player, key);
        if (value == 0 || value > Utils.currentTimeMillis()) return;
        player.getTemporaryAttributtes().remove(key);
        player.sendMessage(Colors.RED + message);
    }

    // ------------------------------------------------------------------ persistence

    /** Every running buff as feature tag 19 extras (absolute expiries; 0 fields are omitted). */
    public static List<Native950PotionTimers.Extra> capture(Player player) {
        List<Native950PotionTimers.Extra> extras = new ArrayList<Native950PotionTimers.Extra>();
        long now = Utils.currentTimeMillis();
        int stamina = ticks(player, STAMINA_TICKS);
        if (stamina > 0) extras.add(new Native950PotionTimers.Extra(KIND_STAMINA, 0, now + tickMillis(stamina), 0));
        int renewal = ticks(player, SUMMONING_RENEWAL_TICKS);
        if (renewal > 0) extras.add(new Native950PotionTimers.Extra(KIND_SUMMONING_RENEWAL, 0, now + tickMillis(renewal),
                Math.max(0, Math.min(Native950PotionTimers.MAX_RENEWAL_TOTAL, summoningRenewalTotal(player)))));
        int[] boosts = timedBoosts(player);
        for (int skill = 0; skill < boosts.length; skill++)
            if (boosts[skill] > 0) extras.add(new Native950PotionTimers.Extra(KIND_TIMED_BOOST, skill, now + tickMillis(boosts[skill]), 0));
        addExpiry(extras, KIND_CHARMING, expiry(player, CHARMING), now);
        addExpiry(extras, KIND_HARVEST, expiry(player, HARVEST), now);
        addExpiry(extras, KIND_SPIRIT_ATTRACTION, expiry(player, SPIRIT), now);
        for (Map.Entry<String,Long> juju : jujuExpiries(player).entrySet()) {
            Pots.Effects effect;
            try { effect = Pots.Effects.valueOf(juju.getKey()); } catch (IllegalArgumentException unknown) { continue; }
            if (effect == Pots.Effects.WOODCUTTING_JUJU) continue; // Wiki: ordinary juju Woodcutting is lost on logout.
            int code = jujuCode(effect);
            if (code >= 0) addExpiry(extras, KIND_JUJU, code, juju.getValue().longValue(), now);
        }
        return extras;
    }

    private static void addExpiry(List<Native950PotionTimers.Extra> extras, int kind, long expiry, long now) {
        addExpiry(extras, kind, 0, expiry, now);
    }

    private static void addExpiry(List<Native950PotionTimers.Extra> extras, int kind, int detail, long expiry, long now) {
        if (expiry > now && expiry <= Native950PotionTimers.MAX_TIMESTAMP && extras.size() < Native950PotionTimers.MAX_EXTRAS)
            extras.add(new Native950PotionTimers.Extra(kind, detail, expiry, 0));
    }

    private static long tickMillis(int ticks) {
        return (long) ticks * com.rs.cores.Native950TickScheduler.TICK_MILLIS;
    }

    /** Re-arms every buff whose expiry is still in the future ("the effect timer depletes while logged out"). */
    public static void restore(Player player, List<Native950PotionTimers.Extra> extras) {
        if (extras == null) return;
        long now = Utils.currentTimeMillis();
        for (Native950PotionTimers.Extra extra : extras) {
            if (extra.expiry <= now) continue;
            long left = extra.expiry - now;
            switch (extra.kind) {
                case KIND_STAMINA:
                    resumeStamina(player, Native950PotionTimers.ticks(left));
                    break;
                case KIND_SUMMONING_RENEWAL:
                    if (extra.amount > 0) resumeSummoningRenewal(player, extra.amount, Native950PotionTimers.ticks(left));
                    break;
                case KIND_TIMED_BOOST:
                    resumeTimedBoost(player, extra.detail, Native950PotionTimers.ticks(left));
                    break;
                case KIND_CHARMING: putExpiry(player, CHARMING, extra.expiry); break;
                case KIND_HARVEST: putExpiry(player, HARVEST, extra.expiry); break;
                case KIND_SPIRIT_ATTRACTION: putExpiry(player, SPIRIT, extra.expiry); break;
                case KIND_JUJU: restoreJuju(player, extra.detail, extra.expiry); break;
                default: break;
            }
        }
    }

    /** The keys {@code Entity.reset(true)} would otherwise drop; death keeps persistent potion effects. */
    static Object[] snapshot(Player player) {
        return new Object[] {player.getTemporaryAttributtes().get(STAMINA_TICKS),
                player.getTemporaryAttributtes().get(SUMMONING_RENEWAL_TICKS),
                player.getTemporaryAttributtes().get(SUMMONING_RENEWAL_TOTAL),
                player.getTemporaryAttributtes().get(TIMED_BOOST),
                player.getTemporaryAttributtes().get(CHARMING),
                player.getTemporaryAttributtes().get(HARVEST),
                player.getTemporaryAttributtes().get(SPIRIT)};
    }

    static void restoreSnapshot(Player player, Object[] kept) {
        if (kept == null || kept.length < 7) return;
        put(player, STAMINA_TICKS, kept[0]);
        put(player, SUMMONING_RENEWAL_TICKS, kept[1]);
        put(player, SUMMONING_RENEWAL_TOTAL, kept[2]);
        put(player, TIMED_BOOST, kept[3]);
        put(player, CHARMING, kept[4]);
        put(player, HARVEST, kept[5]);
        put(player, SPIRIT, kept[6]);
    }

    private static void put(Player player, String key, Object value) {
        if (value != null) player.getTemporaryAttributtes().put(key, value);
    }

    // ------------------------------------------------------------------ juju bridge

    /** The player's live juju expiries by effect name, or an empty map when there is no manager. */
    static Map<String,Long> jujuExpiries(Player player) {
        if (player.jujuPotions == null) return Collections.emptyMap();
        Map<String,Long> live = new LinkedHashMap<String,Long>();
        for (Map.Entry<String,Long> row : player.jujuPotions.nativeExpiries().entrySet())
            if (row.getValue() != null) live.put(row.getKey(), row.getValue());
        return live;
    }

    private static void restoreJuju(Player player, int code, long expiry) {
        Pots.Effects effect = jujuEffect(code);
        if (effect == null || effect == Pots.Effects.WOODCUTTING_JUJU || player.jujuPotions == null) return;
        player.jujuPotions.nativeRestore(effect, expiry);
    }

    // ------------------------------------------------------------------ small state helpers

    private static int ticks(Player player, String key) {
        Object value = player == null ? null : player.getTemporaryAttributtes().get(key);
        return value instanceof Integer ? Math.max(0, (Integer) value) : 0;
    }

    private static void setTicks(Player player, String key, int value) {
        if (value <= 0) player.getTemporaryAttributtes().remove(key);
        else player.getTemporaryAttributtes().put(key, Integer.valueOf(value));
    }

    private static int[] timedBoosts(Player player) {
        Object value = player.getTemporaryAttributtes().get(TIMED_BOOST);
        if (value instanceof int[] && ((int[]) value).length == Skills.SKILL_COUNT) return (int[]) value;
        return new int[Skills.SKILL_COUNT];
    }

    private static long expiry(Player player, String key) {
        Object value = player == null ? null : player.getTemporaryAttributtes().get(key);
        if (!(value instanceof Long)) return 0;
        long expiry = (Long) value;
        return expiry > 0 && expiry <= Native950PotionTimers.MAX_TIMESTAMP ? expiry : 0;
    }

    private static boolean active(Player player, String key) {
        return expiry(player, key) > Utils.currentTimeMillis();
    }

    private static void setExpiry(Player player, String key, long millis) {
        putExpiry(player, key, Utils.currentTimeMillis() + Native950PotionEffects.duration(player, millis));
    }

    private static void putExpiry(Player player, String key, long expiry) {
        if (expiry <= Utils.currentTimeMillis() || expiry > Native950PotionTimers.MAX_TIMESTAMP) return;
        if (expiry > expiry(player, key)) player.getTemporaryAttributtes().put(key, Long.valueOf(expiry));
    }

    /** Diagnostics: every buff this class owns, for the acceptance programs and the report. */
    public static List<String> describe(Player player) {
        List<String> lines = new ArrayList<String>();
        if (staminaTicks(player) > 0) lines.add("stamina " + staminaTicks(player) + "t");
        if (summoningRenewalTicks(player) > 0) lines.add("summoningRenewal " + summoningRenewalTicks(player) + "t/" + summoningRenewalTotal(player));
        int[] boosts = timedBoosts(player);
        for (int skill = 0; skill < boosts.length; skill++)
            if (boosts[skill] > 0) lines.add("timedBoost " + Skills.SKILL_NAME[skill] + " " + boosts[skill] + "t");
        if (charmingActive(player)) lines.add("charming");
        if (harvestActive(player)) lines.add("harvest");
        if (spiritAttractionActive(player)) lines.add("spiritAttraction");
        return Collections.unmodifiableList(new ArrayList<String>(Arrays.asList(lines.toArray(new String[0]))));
    }
}
