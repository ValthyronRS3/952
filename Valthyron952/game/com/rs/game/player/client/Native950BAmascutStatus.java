package com.rs.game.player.client;

import com.rs.game.player.Player;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

/**
 * BOSSAUTH zamorak: Amascut's player statuses on the retail buff/debuff bars and the normal-mode Divine Protection rules.
 *
 * <p>Entries are the Infobox Buff ids (cache structs, BUFF rows in presentation.tsv); a stack number is the player varp the
 * client's stack switch CS2 11077 reads for that struct (VARP rows): Divine Protection 50063 -> varp 11774, Corruption 51841
 * -> 12264, Apmeken's Burden 51848 -> 12268, Shadow Tear 51850 -> 12277. Interceptor 51847 is an empty struct in the 950
 * cache and Lone Soul 51858 has no sort keys (8114/8115), so neither can be a bar entry (LIMIT; Lone Soul keeps its
 * transcript line). Target statuses (Cowardice, Carapace, Modesty, Healing in Strength, God of Destruction, Inner Darkness,
 * Shadow Link) belong to the combat-target panel, which has no derived route (LIMIT, coordinator decision 5).
 *
 * <p>Divine Protection (wiki rev 36795588, Transcript:Divine Protection rev 36795597): "1 stack is given during the fight
 * against Amascut, the Devourer in normal mode" with "The gods will protect you from death once." (#00FF00); dying with it
 * "The player is healed to full health, loses the Divine Protection buff, gains the Recently Resurrected buff, and gains the
 * Resurrection Sickness debuff." with "The gods protect you from death and your divine protection fades." (#00FF00, also a
 * pop-up); Recently Resurrected (rev 36795594) "Immunity to damage" for 5 ticks; Resurrection Sickness (rev 36795585)
 * "Reduces the player's damage output by 75%" for 20 ticks, ending with "The resurrection sickness passes.".
 */
final class Native950BAmascutStatus {
    static final int DIVINE_PROTECTION = 50063, RECENTLY_RESURRECTED = 50064, RESURRECTION_SICKNESS = 50065;
    static final int CORRUPTION = 51841, ENLIGHTENED = 51846, APMEKENS_BURDEN = 51848, SHADOW_TEAR = 51850, LIGHT_WITHIN = 51856;
    /** Blessing of Apmeken / Crondis / Het / Scabaras, in {@link Native950BAmascutPrisons#GOD} order. */
    static final int[] BLESSING = {51842, 51843, 51844, 51845};
    static final int VARP_DIVINE = 11774, VARP_CORRUPTION = 12264, VARP_BURDEN = 12268, VARP_TEAR = 12277;

    static final String PROTECTED_ONCE = "The gods will protect you from death once.";
    static final String PROTECTED = "The gods protect you from death and your divine protection fades.";
    static final String SICKNESS_PASSES = "The resurrection sickness passes.";
    /** Transcript:Lone Soul rev 36811757 (#50C332), "As soon as a fight starts at 2000% and higher enrage". */
    static final String LONE_SOUL = "Amascut is judging your soul. You can't directly benefit from Heal Other, Heal Group, or Intercept.";

    final Native950BAmascutEncounter e;
    /** Usernames told "The gods will protect you from death once." (once per instance). */
    final Set<String> told = new HashSet<String>();
    /** Revived players: {immune until, sick until} (server ticks; Long.MIN_VALUE once that entry came off the bar). */
    final Map<Player, long[]> revived = new IdentityHashMap<Player, long[]>();

    Native950BAmascutStatus(Native950BAmascutEncounter e) { this.e = e; }

    static void show(Player p, int struct, int ticks) { Native950BossPresentation.buff(p, struct, ticks); }
    static void hide(Player p, int struct) { if (p != null) Native950BossPresentation.clearBuff(p, struct); }
    static void stacks(Player p, int varp, int n) { if (p != null) Native950BossPresentation.var(p, varp, Math.max(0, n), false); }

    // ------------------------------------------------------------------ Divine Protection
    /** Normal mode, every tick: each member in the arena who still holds the stack shows it (the line once per instance). */
    void arrive(Player p) {
        if (p == null || !e.divineProtection(p)) return;
        if (told.add(p.getUsername())) p.sendMessage("<col=00ff00>" + PROTECTED_ONCE + "</col>");
        if (!Native950BossHud.shownBuffs(p).contains(DIVINE_PROTECTION)) { stacks(p, VARP_DIVINE, 1); show(p, DIVINE_PROTECTION, 0); }
    }

    /**
     * The lethal policy point ({@code Native950MeleeCombat.playerDied}, after sign of life - Strategies: the stack "is consumed
     * upon running out of life points unless a sign of life or other effect saves them"). A full instant kill is not revived
     * (wiki Hitsplat: "Full instant kill. Death cannot be prevented."); the module's safe-death fallback still applies to it.
     */
    boolean revive(Player p, boolean fullInstantKill) {
        if (fullInstantKill || p == null || !e.divineProtection(p) || !e.member(p)) return false;
        e.resurrected.add(p.getUsername());
        p.setHitpoints(p.getMaxHitpoints());
        p.addHitBars();
        Native950Abilities.resurrect(p);
        p.refreshHitPoints();
        long now = e.now();
        int immune = e.c("resurrectedTicks"), sick = e.c("sicknessTicks");
        revived.put(p, new long[]{now + immune, now + sick});
        hide(p, DIVINE_PROTECTION); stacks(p, VARP_DIVINE, 0);
        show(p, RECENTLY_RESURRECTED, immune);
        show(p, RESURRECTION_SICKNESS, sick);
        String line = "<col=00ff00>" + PROTECTED + "</col>";
        p.sendMessage(line);
        Native950GatheringPopups.centre(p, line, false);
        return true;
    }

    /** Recently Resurrected: "Immunity to damage". */
    boolean immune(Player p) { long[] r = p == null ? null : revived.get(p); return r != null && r[0] != Long.MIN_VALUE && e.now() < r[0]; }
    /** Resurrection Sickness: the player's damage output factor (0.25 while sick). */
    double output(Player p) {
        long[] r = p == null ? null : revived.get(p);
        return r != null && r[1] != Long.MIN_VALUE && e.now() < r[1] ? 1D - e.c("sicknessPercent") / 100D : 1D;
    }

    /** Recently Resurrected immunity of any Amascut attack's target (the attack builders consult it at landing). */
    static boolean spared(Player p) {
        Native950BAmascutEncounter e = p == null ? null : Native950BAmascut.of(p);
        return e != null && e.status.immune(p);
    }

    void tick() {
        Native950BossStatus.tick();   // expired status effects (Corruption, Light Within) leave the bar on time
        if (e.enrage == 0 && !e.complete) for (Player p : e.players()) arrive(p);
        for (Player p : e.players()) effects(p);
        effects.keySet().retainAll(e.players());
        long now = e.now();
        for (Iterator<Map.Entry<Player, long[]>> it = revived.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Player, long[]> en = it.next();
            Player p = en.getKey(); long[] r = en.getValue();
            if (r[0] != Long.MIN_VALUE && now >= r[0]) { hide(p, RECENTLY_RESURRECTED); r[0] = Long.MIN_VALUE; }
            if (r[1] != Long.MIN_VALUE && now >= r[1]) { hide(p, RESURRECTION_SICKNESS); r[1] = Long.MIN_VALUE; p.sendMessage(SICKNESS_PASSES); }
            if (r[0] == Long.MIN_VALUE && r[1] == Long.MIN_VALUE) it.remove();
        }
    }

    void forget(Player p) { revived.remove(p); effects.remove(p); }

    // ------------------------------------------------------------------ other entries
    /** A timed entry (re)started: the countdown restarts even when the same duration is already on the bar. */
    static void restart(Player p, int struct, int ticks) { hide(p, struct); show(p, struct, ticks); }

    /** What each member's bar shows of the encounter's status effects: {Corruption stacks, Light Within 0/1}. */
    final Map<Player, int[]> effects = new IdentityHashMap<Player, int[]>();

    /**
     * Corruption (rev 36884229, stacks on varp 12264) and Light Within (rev 36936572, the 30 s countdown restarted where it is
     * applied) follow the encounter's status effects; leaving the battle takes them off with the other boss entries.
     */
    void effects(Player p) {
        int[] was = effects.get(p);
        if (was == null) effects.put(p, was = new int[2]);
        int corruption = Native950BossStatus.stacks(p, "amascut-corruption");
        if (corruption != was[0]) {
            stacks(p, VARP_CORRUPTION, corruption);
            if (corruption > 0 && was[0] <= 0) show(p, CORRUPTION, 0); else if (corruption <= 0) hide(p, CORRUPTION);
            was[0] = corruption;
        }
        int light = Native950BossStatus.stacks(p, "amascut-light-within") > 0 ? 1 : 0;
        if (light == 0 && Native950BossHud.shownBuffs(p).contains(LIGHT_WITHIN)) hide(p, LIGHT_WITHIN);
        was[1] = light;
    }

    /** Apmeken's Burden (rev 37060404): a timed debuff with stacks; "This will reset the stack counter" on a transfer. */
    static void burden(Player p, int stacks, int ticksLeft) {
        if (p == null) return;
        stacks(p, VARP_BURDEN, stacks);
        show(p, APMEKENS_BURDEN, Math.max(1, ticksLeft));
    }
    static void burdenOff(Player p) { if (p != null) { hide(p, APMEKENS_BURDEN); stacks(p, VARP_BURDEN, 0); } }

    /** Shadow Tear (rev 36936575): stacks on varp 12277; the entry has no countdown. */
    static void tear(Player p, int stacks) {
        if (p == null) return;
        if (stacks <= 0) { hide(p, SHADOW_TEAR); stacks(p, VARP_TEAR, 0); return; }
        stacks(p, VARP_TEAR, stacks);
        show(p, SHADOW_TEAR, 0);
    }
}
