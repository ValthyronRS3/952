package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.utils.Utils;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;

/**
 * Worn skillcapes of accomplishment: the "Boost" equipment option and three passive perks
 * (Defence, Mining, Fishing). The catalogue is {@code resources/native950/skillingfix-capes-950.tsv}:
 * every cape-slot item whose param 277 names a skill and whose worn menu carries "Boost", generated from
 * the 950 cache and pinned in {@code skillingfix-950.properties}.
 *
 * <h2>Where the client puts "Boost"</h2>
 * Client script 8471 builds the worn-equipment actors under 1462:31 and sets their ops with
 * {@code cc_setop(i+1, label)} for i = 1..7, taking the label from script 3290, whose switch maps
 * i = 1..5 to item params 528, 529, 530, 531 and 1211. "Boost" is param 530 on 26 skills' capes (worn
 * op 4), param 1211 on the Magic capes (op 6) and param 528 on Divination cape 29188 (op 2); the Defence
 * capes carry "Check cooldown" at param 529 (op 3). Both scripts and all six params are pinned. The
 * round-5 bootstrap arms 1462:31 with events 1026 (ops 1 and 10 only), so no worn op beyond Remove could
 * ever reach the server; {@link #wornEvents} re-arms the cape slot with the extra op bits while a
 * catalogued cape is worn, and only then.
 *
 * <h2>Boost</h2>
 * RS3 wiki "Capes of Accomplishment": "Wearing the cape and selecting the "Boost" option in the equipment
 * menu temporarily boosts the player's effective level in the cape's skill by one ... The Constitution,
 * Prayer, and Summoning capes have a one-minute cool-down period between uses of this effect. The boost
 * effects from the capes can last from 2 seconds to 60 seconds, as with other temporary skill boosts. For
 * every cape the boost cannot be reactivated until the skill has dropped back to 99." "Temporary skill
 * boost": capes "boost the corresponding skill level to 100/99". The boost is an ordinary temporary boost:
 * base level + 1, decayed by the world restore-skills task one level per minute like every potion boost
 * (so it lasts up to 60 seconds). Summoning and Invention capes are not catalogued: the restore task never
 * decays those two stats here, so a +1 would be permanent.
 */
public final class Native950SkillcapeBoost {
    private Native950SkillcapeBoost() { }

    /** 1462:31 events published by the equipment bootstrap (ui-bindings-950.json "equipment.bootstrap"). */
    static final int BASE_WORN_EVENTS = 1026;
    static final int WORN_INTERFACE = 1462, WORN_COMPONENT = 31, CHECK_COOLDOWN_OP = 3;
    private static final String EVENTS_KEY = "n950.skillcapeWornEvents", COOLDOWN_KEY = "n950.skillcapeBoostReady";
    private static final long COOLDOWN_MILLIS = 60_000L;

    static final class Cape {
        final int item, skill, boostOp; final String name;
        Cape(String[] f) {
            item = Integer.parseInt(f[0]); skill = Integer.parseInt(f[1]); boostOp = Integer.parseInt(f[2]); name = f[3];
        }
    }
    private static final Map<Integer, Cape> CAPES = load();

    /** Perk entropy (bound -> 0..bound-1); package-level so acceptance programs can pin the 5% rolls. */
    static IntUnaryOperator perkRolls = bound -> ThreadLocalRandom.current().nextInt(bound);
    public static int perkRoll(int bound) { return perkRolls.applyAsInt(bound); }

    private static Map<Integer, Cape> load() {
        Map<Integer, Cape> rows = new LinkedHashMap<>();
        try (InputStream raw = Native950SkillcapeBoost.class.getResourceAsStream("/native950/skillingfix-capes-950.tsv")) {
            if (raw == null) throw new IOException("Missing skillcape catalogue");
            try (BufferedReader in = new BufferedReader(new InputStreamReader(raw, StandardCharsets.UTF_8))) {
                String line;
                while ((line = in.readLine()) != null) {
                    if (line.isEmpty() || line.startsWith("#")) continue;
                    String[] f = line.split("\t");
                    if (f.length != 4) throw new IOException("Invalid skillcape row: " + line);
                    Cape cape = new Cape(f);
                    if (cape.skill < 0 || cape.skill >= Skills.SKILL_COUNT || cape.skill == Skills.SUMMONING
                            || cape.skill == Skills.INVENTION || cape.boostOp < 2 || cape.boostOp > 6 || rows.put(cape.item, cape) != null)
                        throw new IOException("Invalid skillcape row: " + line);
                }
            }
        } catch (IOException failure) { throw new IllegalStateException(failure); }
        if (rows.size() != 217) throw new IllegalStateException("Incomplete skillcape catalogue: " + rows.size());
        return Collections.unmodifiableMap(rows);
    }

    static Collection<Cape> capes() { return CAPES.values(); }
    static Cape cape(int item) { return CAPES.get(item); }

    /** Called by the skillingfix pin check: every catalogued item must still carry its cache identity. */
    static void verifyIdentities() {
        for (Cape cape : CAPES.values()) {
            ItemDefinitions d = Native950CacheItems.definition(cape.item);
            String[] worn = d == null ? null : d.getEquipmentOptions();
            Map<Integer, Integer> requirements = d == null ? null : Native950EquipmentTypes.requirements(d);
            if (d == null || !cape.name.equals(d.getName()) || d.equipSlot != Equipment.SLOT_CAPE || d.isStackable()
                    || d.getCSOpcode(277, -1) != cape.skill || !"Boost".equals(worn[cape.boostOp - 1])
                    || requirements == null || requirements.size() != 1 || !requirements.containsKey(cape.skill)
                    || (cape.skill == Skills.DEFENCE && !"Check cooldown".equals(worn[CHECK_COOLDOWN_OP - 1])))
                throw new IllegalStateException("Skillcape identity changed: " + cape.item);
        }
    }

    // ------------------------------------------------------------------ passive perks

    /** The worn, plain, earned catalogued cape, or null. Temporary boosts never substitute for mastery. */
    static Cape wornCape(Player p) {
        if (p == null || !p.isNative950() || p.getEquipment() == null || p.getSkills() == null) return null;
        Item item = p.getEquipment().getItem(Equipment.SLOT_CAPE);
        Cape cape = item == null ? null : CAPES.get(item.getId());
        if (cape == null || item.getAmount() != 1 || !Native950ItemState.supported(item) || !Native950ItemState.capture(item).isEmpty()) return null;
        // Passive perks run inside combat, mining and fishing ticks: an unproven cache identity disables the
        // perk (the startup preflight reports the failure) instead of throwing through the world thread.
        try { Native950SkillingfixPins.verifyCacheBindings(); } catch (IllegalStateException unverified) { return null; }
        return earned(p, cape) ? cape : null;
    }
    private static boolean earned(Player p, Cape cape) {
        return Native950EquipmentActions.missingRequirementsFromXp(
                Native950EquipmentTypes.requirements(Native950CacheItems.definition(cape.item)), p.getSkills()::getXp) == null;
    }
    private static boolean worn(Player p, int skill) { Cape cape = wornCape(p); return cape != null && cape.skill == skill; }
    /** Defence cape: "provides the effects of a sign of life/portent of life once an hour" (Native950LifeSigns). */
    public static boolean defence(Player p) { return worn(p, Skills.DEFENCE); }
    /** Mining cape: +5% double core ore, bonus XP equal to the rock's level (Mining.grantNativeYield). */
    public static boolean mining(Player p) { return worn(p, Skills.MINING); }
    /** Fishing cape: 5% chance of an additional catch without XP (Native950Fishing.catchFish). */
    public static boolean fishing(Player p) { return worn(p, Skills.FISHING); }

    /** Cache inventory option carrying "Check cooldown" on a catalogued Defence cape, or -1. */
    static int defenceCheckOption(int itemId) {
        Cape cape = CAPES.get(itemId);
        if (cape == null || cape.skill != Skills.DEFENCE) return -1;
        ItemDefinitions d = Native950CacheItems.definition(itemId);
        if (d == null || d.inventoryOptions == null) return -1;
        for (int i = 0; i < d.inventoryOptions.length; i++) if ("Check cooldown".equals(d.inventoryOptions[i])) return i + 1;
        return -1;
    }

    // ------------------------------------------------------------------ worn menu

    /** True for the cape slot's catalogued Boost op, or a Defence cape's worn "Check cooldown" (op 3). */
    public static boolean handlesWorn(Player p, int slot, int itemId, int option) {
        if (slot != Equipment.SLOT_CAPE) return false;
        Cape cape = CAPES.get(itemId);
        return cape != null && (option == cape.boostOp || (cape.skill == Skills.DEFENCE && option == CHECK_COOLDOWN_OP));
    }

    /** One routed worn-cape op. The router has already proved the exact item in the cape slot. */
    public static void worn(Player p, int slot, int itemId, int option) {
        Cape cape = CAPES.get(itemId);
        if (!handlesWorn(p, slot, itemId, option) || p.isDead() || p.hasFinished()) return;
        try { Native950SkillingfixPins.verifyCacheBindings(); }
        catch (IllegalStateException unverified) { p.sendMessage("That cape option is unavailable on this cache."); return; }
        if (cape.skill == Skills.DEFENCE && option == CHECK_COOLDOWN_OP) { Native950LifeSigns.reportCooldown(p); return; }
        if (wornCape(p) != cape) { p.sendMessage("You need to have earned this cape's skill mastery to use its boost."); return; }
        boost(p, cape);
    }

    /** Base level + 1 while the skill is not already boosted; one-minute cooldown for Constitution/Prayer. */
    static boolean boost(Player p, Cape cape) {
        int skill = cape.skill, current = p.getSkills().getLevel(skill), base = p.getSkills().getLevelForXp(skill);
        if (current > base) { p.sendMessage("Your " + Skills.SKILL_NAME[skill] + " level is already boosted."); return false; }
        boolean cooled = skill == Skills.HITPOINTS || skill == Skills.PRAYER;
        if (cooled) {
            Object ready = p.getTemporaryAttributtes().get(COOLDOWN_KEY + skill);
            if (ready instanceof Long && (Long) ready > Utils.currentTimeMillis()) {
                p.sendMessage(skill == Skills.HITPOINTS
                        ? "Your Skillcape of Constitution can only provide a life point boost once per minute."
                        : "Your Skillcape of Prayer can only provide a boost once per minute.");
                return false;
            }
            p.getTemporaryAttributtes().put(COOLDOWN_KEY + skill, Utils.currentTimeMillis() + COOLDOWN_MILLIS);
        }
        p.getSkills().set(skill, base + 1);
        if (skill == Skills.HITPOINTS) p.refreshHitPoints(); // the maximum rises; life points are not healed
        if (skill == Skills.PRAYER) Native950PrayerEffects.capeBoost(p, base); // SKILLS11 prayer: 990 -> 1,000 points
        return true;
    }

    /**
     * IF_SETEVENTS for the cape actor (1462:31 slot 1): the bootstrap's Remove/Examine bits plus the worn
     * cape's Boost op and, on a Defence cape, "Check cooldown". Empty when nothing changed, unless forced
     * (the bootstrap's own 0..18 range resets the slot, so login re-arms it).
     */
    public static Native950Packets.Packet[] wornEvents(Player p, boolean force) {
        if (p == null || p.getEquipment() == null) return new Native950Packets.Packet[0];
        int settings = BASE_WORN_EVENTS;
        Item item = p.getEquipment().getItem(Equipment.SLOT_CAPE);
        Cape cape = item == null ? null : CAPES.get(item.getId());
        if (cape != null) {
            try {
                Native950SkillingfixPins.verifyCacheBindings();
                settings |= 1 << cape.boostOp;
                if (cape.skill == Skills.DEFENCE) settings |= 1 << CHECK_COOLDOWN_OP;
            } catch (IllegalStateException unverified) {
                settings = BASE_WORN_EVENTS; // never arm an op whose cache identity is unproven
            }
        }
        settings |= Native950MagicCape.wornOps(item); // SKILLS11P2 magic: Magic cape spellbook ops 3-5 (params 529-531)
        Object last = p.getTemporaryAttributtes().get(EVENTS_KEY);
        if (!force && last instanceof Integer && (Integer) last == settings) return new Native950Packets.Packet[0];
        p.getTemporaryAttributtes().put(EVENTS_KEY, settings);
        return new Native950Packets.Packet[] {
            Native950Packets.interfaceEvents(WORN_INTERFACE, WORN_COMPONENT, Equipment.SLOT_CAPE, Equipment.SLOT_CAPE, settings)
        };
    }
}
