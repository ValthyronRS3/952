package com.rs.game.player.client;

import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * SKILLS11P2 magic - SHARED CAPABILITY: retail spell targeting from the Magic HUD.
 *
 * <p>Retail casts a targeted spell by selecting it in the Magic ability book (interfaces 1461 and 1884-1887, grid
 * component 1, one dynamic row per enum 6740 slot) and then clicking the target. The client does that selection itself
 * (component op index 10 at 950 0x1401a5ebc/0x1401a5f35 calls the selection setter 0x14019f3e0, which stores the row's
 * hash, slot and item plus {@code (events >>> 11) & 0x7f} as the target mask at 0x14019f4e8); the server's only part
 * is the row's IF_SETEVENTS target bits, and the click then arrives as one of the selected-component target frames:
 * <ul>
 *   <li>NPC - opcode 19 ({@link Native950Actions.ItemOnNpcAction}), event bit 12;</li>
 *   <li>object - opcode 90 ({@link Native950Actions.ItemOnObjectAction}), event bit 13;</li>
 *   <li>backpack item - opcode 69 ({@link Native950Actions.ItemOnItemAction}), event bit 16;</li>
 *   <li>ground item - opcode 112 ({@link Native950Actions.ItemOnGroundItemAction}), event bit 11;</li>
 *   <li>player - opcode 102 ({@link Native950Actions.ItemOnPlayerAction}), event bit 14 (bit 15 = the caster themself):
 *       the by-name caller 0x14020117e..0x14020122b tests exactly 0x08/0x10 of the stored mask for those two.</li>
 * </ul>
 * Which rows carry which bit is not authored anywhere in the cache (the Powers rows are dynamic children with no
 * events, see Native950ActionBarEvents), so it follows the spell's own target (the struct's description "the targeted
 * item / creature / player / farming patch" and its 2875/2876 flags). This class is the ONE dispatcher: the marked hooks
 * in Native950Interactions hand every frame whose source is a Magic HUD row here before the backpack-origin checks, and
 * everything else (the rune-on-target stand-ins) keeps working unchanged.
 */
public final class Native950SpellTargets {
    private Native950SpellTargets() { }

    /** IF_SETEVENTS target bits (bits 11..16 of the seven-bit use-on window, 950 0x14019f4e8). */
    public static final int GROUND = 1 << 11, NPC_TARGET = 1 << 12, OBJECT = 1 << 13, PLAYER = 1 << 14, SELF = 1 << 15, ITEM = 1 << 16;
    /** The Magic HUD faces (Native950PowersUi.SURFACES rows 5, 33-36) and their spell grid. */
    public static final int[] FACES = {1461, 1884, 1885, 1887, 1886};
    public static final int GRID = 1;
    /** Casting reach for a spell on a creature, object, floor item or player. Magic weapons have attack range 8 in the cache. */
    // APPROX (wiki silent): the non-combat spells' reach is taken as the Magic attack range (8), as Native950MagicTargetSpells does.
    public static final int RANGE = 8;

    public static final int TELEKINETIC_GRAB = 14757, TELEPORT_BLOCK = 14795;
    public static final int TELE_OTHER_LUMBRIDGE = 14788, TELE_OTHER_FALADOR = 14794, TELE_OTHER_CAMELOT = 14799;
    public static final int[] CHARGE_ORBS = {14771, 14775, 14780, 14783};
    /** Farming-patch spells (object target): Cure Plant, Fertile Soil. */
    public static final int[] PATCH_SPELLS = {Native950LunarSpells.CURE_PLANT, Native950LunarSpells.FERTILE_SOIL};
    /** Player-target spells (Lunar "Other" spells, Stat Spy, the three Tele-others, Teleport Block). */
    public static final int[] PLAYER_SPELLS = {Native950LunarSpells.HEAL_OTHER, Native950LunarSpells.CURE_OTHER, Native950LunarSpells.VENGEANCE_OTHER,
            Native950LunarSpells.STAT_SPY, TELE_OTHER_LUMBRIDGE, TELE_OTHER_FALADOR, TELE_OTHER_CAMELOT, TELEPORT_BLOCK};

    private static boolean in(int[] set, int value) { for (int v : set) if (v == value) return true; return false; }

    /** The IF_SETEVENTS target bits of one spell row (0 = untargeted: a click casts or selects it through option 1). */
    public static int targetMask(Native950Magic.Spell spell) {
        if (spell == null) return 0;
        int s = spell.struct;
        if (s == TELEKINETIC_GRAB) return GROUND;
        if (in(PLAYER_SPELLS, s)) return PLAYER;
        if (in(CHARGE_ORBS, s) || in(PATCH_SPELLS, s)) return OBJECT;
        if (spell.targeted() || s == Native950LunarSpells.MONSTER_EXAMINE) return NPC_TARGET;
        if (itemSpell(spell)) return ITEM;
        return 0;
    }

    /** Spells cast on one backpack item (struct param 2876, "Converts the targeted item ..."). */
    static boolean itemSpell(Native950Magic.Spell spell) {
        int s = spell.struct;
        if (s == Native950MagicUtility.LOW_ALCHEMY || s == Native950MagicUtility.HIGH_ALCHEMY || s == Native950MagicUtility.SUPERHEAT) return true;
        for (int i = 1; i < Native950MagicUtility.ENCHANT_STRUCTS.length; i++) if (Native950MagicUtility.ENCHANT_STRUCTS[i] == s) return true;
        return s == Native950LunarSpells.PLANK_MAKE || s == Native950LunarSpells.MAKE_LEATHER || s == Native950LunarSpells.REPAIR_POUCH;
    }

    /** The main Powers menu's Magic page (Native950OffensiveAbilities PAGE_FACE[3]); same enum 6740 rows on grid 1. */
    public static final int POWERS_PAGE = 1459;

    /** True when a frame's selected source is a Magic HUD spell row, Powers Magic page, or action-bar Use slot. */
    public static boolean isSpellSource(int hash) {
        int face = hash >>> 16, comp = hash & 65535;
        if (face == Native950ActionBar.FACE) return Native950ActionBar.slotOfUse(comp) >= 0;
        return comp == GRID && (in(FACES, face) || face == POWERS_PAGE);
    }
    static boolean mounted(Player p, int face) {
        if (face == Native950ActionBar.FACE) return Native950ActionBar.mounted(p);
        return face == POWERS_PAGE ? Native950OffensiveAbilities.powersOpen(p, Native950AbilityBook.MAGIC) : Native950PowersUi.mounted(p, face);
    }
    /**
     * Enum-6740 structure for a Magic HUD / Powers / action-bar selection, or -1 when the source is not a live Magic row.
     * Invention Analyse/Disassemble share this enum but are not {@link Native950Magic.Spell} rows.
     */
    static int structureFromSource(Player p, int hash, int packetSlot) {
        if (p == null || !isSpellSource(hash)) return -1;
        int face = hash >>> 16;
        if (!mounted(p, face)) return -1;
        if (face == Native950ActionBar.FACE) {
            int barSlot = Native950ActionBar.slotOfUse(hash & 65535);
            if (barSlot < 0 || Native950ActionBar.type(p, barSlot) != Native950AbilityBook.MAGIC) return -1;
            return RS3ClientScriptMap.getMap(6740).getIntValue(Native950ActionBar.id(p, barSlot));
        }
        if (packetSlot < 0) return -1;
        return RS3ClientScriptMap.getMap(6740).getIntValue(packetSlot);
    }
    /** IF_SETEVENTS target bits for an action-bar Magic enum binding (spells + Invention Analyse/Disassemble). */
    static int actionBarTargetEvents(int type, int id) {
        if (type != Native950AbilityBook.MAGIC) return 0;
        int structure = RS3ClientScriptMap.getMap(6740).getIntValue(id);
        if (Native950Invention.isAbility(structure)) return ITEM;
        Native950Magic.Spell spell = Native950Magic.spell(structure);
        if (spell == null) spell = Native950MagicBooks.spell(structure);
        return spell == null ? 0 : targetMask(spell);
    }

    /**
     * Arms spell rows on one Magic surface: the HUD faces (Native950PowersUi.initialize hook) and the Powers menu Magic
     * page 1459 (Native950PowersUi.opened hook). Autocastable combat spells get
     * {@link Native950ActionBarEvents#SPELL_COMBAT_EVENTS} (options 1-2 + drag); other spells get
     * {@link Native950ActionBarEvents#POWERS_ROW_EVENTS} plus their target bits. Callers have just given every row
     * option 1 (mask 2), so only rows whose mask differs are re-sent; ability rows and the two House Teleport rows keep
     * their own drag masks. Equal neighbouring masks go out as one range.
     */
    public static void arm(Player p, int face, int grid) {
        if (p == null || p.getRealChannel() == null || grid != GRID || !(in(FACES, face) || face == POWERS_PAGE)) return;
        int[] surface = Native950PowersUi.surface(face);
        int book = face == POWERS_PAGE ? Native950AbilityBook.MAGIC : surface == null ? -1 : surface[3];
        int base = 2;
        Map<Long, Object> rows = RS3ClientScriptMap.getMap(6740).getValues();
        int[] want = new int[Native950PowersRows.LAST_ROW + 1];
        java.util.Arrays.fill(want, base);
        for (Map.Entry<Long, Object> e : rows.entrySet()) {
            if (!(e.getValue() instanceof Integer)) continue;
            int slot = (int) (long) e.getKey();
            if (slot < 0 || slot > Native950PowersRows.LAST_ROW) continue;
            if (book >= 0 && Native950AbilityBook.byRow(book, slot) != null) continue;
            if (Native950HouseSpellBindings.structure(Native950HouseSpellBindings.TYPE, slot) >= 0) continue;
            int structure = (Integer) e.getValue();
            if (Native950Invention.isAbility(structure)) {
                want[slot] = Native950ActionBarEvents.POWERS_ROW_EVENTS | ITEM;
                continue;
            }
            Native950Magic.Spell spell = Native950Magic.spell(structure);
            if (spell == null) spell = Native950MagicBooks.spell(structure);
            if (spell == null) continue;
            int events = Native950Magic.autocastable(spell)
                    ? Native950ActionBarEvents.SPELL_COMBAT_EVENTS
                    : Native950ActionBarEvents.POWERS_ROW_EVENTS;
            want[slot] = events | targetMask(spell);
        }
        for (int slot = 0; slot < want.length; ) {
            int end = slot;
            while (end + 1 < want.length && want[end + 1] == want[slot]) end++;
            if (want[slot] != base) p.getRealChannel().write(Native950Packets.interfaceEvents(face, grid, slot, end, want[slot]));
            slot = end + 1;
        }
        Native950ArchaeologyFixate.arm(p, face, grid);
    }

    /**
     * SKILLS11P2 magic hook (Native950OffensiveAbilities.handle): option 1/2 on a Powers menu Magic page row that is not
     * an ability casts or selects the spell exactly as the HUD book does (Native950PowersUi's spell branch).
     */
    public static void powersPageClick(Player p, int face, int grid, int slot, int option) {
        if (face != POWERS_PAGE || grid != GRID || !mounted(p, face) || slot < 0 || (option != 1 && option != 2)) return;
        int structure = RS3ClientScriptMap.getMap(6740).getIntValue(slot);
        if (Native950ArchaeologyFixate.click(p, face, grid, slot, structure, option)) return;
        if (Native950MagicBooks.click(p, face, grid, slot, structure, option)) return;
        if (Native950Invention.isAbility(structure)) {
            if (option == 1) p.sendMessage("Select " + Native950Invention.abilityName(structure) + ", then click an item in your backpack.");
            return;
        }
        Native950Magic.Spell spell = Native950Magic.spell(structure);
        if (spell == null) spell = Native950MagicBooks.spell(structure);
        if (spell == null) return;
        if (p.getSkills().getLevel(Skills.MAGIC) < spell.level) { p.sendMessage("You need Magic level " + spell.level + " to cast " + spell.name + "."); return; }
        if (p.isDead() || p.isLocked() || p.closeInterfaceLocked || p.getNextWorldTile() != null) return;
        int packet = option == 2 ? com.rs.network.packet.PacketRepository.ACTION_BUTTON2_PACKET
                : com.rs.network.packet.PacketRepository.ACTION_BUTTON1_PACKET;
        if (!p.getControlerManager().processButtonClick(face, grid, slot, -1, packet)) return;
        activate(p, spell, option);
    }

    /**
     * HUD / Powers / shared activate for one spell row option. Standard book: option 1 Autocast, option 2 Cast.
     * Ancient Magicks: option 1 Cast, option 2 Autocast (wiki Autocast).
     */
    public static void activate(Player p, Native950Magic.Spell spell, int option) {
        if (p == null || spell == null || (option != 1 && option != 2)) return;
        if (Native950Magic.autocastable(spell)) {
            boolean ancient = Native950MagicBooks.active(p) == Native950MagicBooks.ANCIENT;
            boolean autocast = ancient ? option == 2 : option == 1;
            if (autocast) {
                if (Native950MagicSpecials.special(spell)) { Native950MagicSpecials.select(p, spell); return; }
                Native950Magic.setAutocast(p, spell.struct);
                p.sendMessage("Your Magic basic attacks will use " + spell.name + ".");
                // Lit icons + "nothing happens" usually means Autocast stuck without a Magic weapon.
                int weapon = p.getEquipment().getWeaponId();
                com.rs.cache.loaders.ItemDefinitions defs = weapon < 0 ? null : com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(weapon);
                if (weapon < 0 || Native950CombatStyles.classify(defs) != Native950CombatStyles.MAGIC)
                    p.sendMessage("Wield a Magic weapon, then attack to cast it.");
                return;
            }
            // Cast: select the spell, then swing at the engaged creature when there is one.
            Native950Magic.setAutocast(p, spell.struct);
            Native950MeleeCombat combat = p.getNative950Combat();
            NPC target = combat == null ? null : combat.engagedTarget(p);
            if (target != null) {
                String refusal = combat.attack(p, target);
                if (refusal != null) p.sendMessage(refusal);
                return;
            }
            p.sendMessage("Click a creature to cast " + spell.name + ".");
            return;
        }
        if (spell.teleport()) { Native950MagicTeleports.start(p, spell); return; }
        if (spell.targeted() && p.getNative950Combat() != null) {
            NPC target = p.getNative950Combat().engagedTarget(p);
            if (target != null) { Native950MagicTargetSpells.cast(p, target, spell); return; }
        }
        if (targetMask(spell) != 0) { p.sendMessage("Select " + spell.name + ", then click its target."); return; }
        p.sendMessage(spell.name + " is not available yet on this server.");
    }

    /** The spell a HUD / Powers / action-bar source names, or null (with the refusal sent) when it may not be cast now. */
    static Native950Magic.Spell source(Player p, int hash, int slot, int wanted) {
        if (!isSpellSource(hash)) return null;
        int face = hash >>> 16;
        if (!mounted(p, face)) return null;
        // Action-bar Use sprites send slot=-1 (or a bar index); resolve via the bar binding, not enum 6740[slot].
        int structure = structureFromSource(p, hash, slot);
        if (structure < 0) return null;
        Native950Magic.Spell spell = Native950Magic.spell(structure);
        if (spell == null) spell = Native950MagicBooks.spell(structure);
        if (spell == null) return null;
        if ((targetMask(spell) & wanted) == 0) { p.sendMessage("You cannot cast " + spell.name + " on that."); return null; }
        if (!Native950MagicBooks.canCast(p, spell)) { p.sendMessage(Native950MagicBooks.wrongBook(spell)); return null; }
        String unlock = Native950MagicBooks.unlockRefusal(p, spell.book);
        if (unlock != null) { p.sendMessage(unlock); return null; }
        if (p.getSkills().getLevel(Skills.MAGIC) < spell.level || p.getSkills().getLevelForXp(Skills.MAGIC) < spell.level) {
            p.sendMessage("You need a Magic level of " + spell.level + " to cast " + spell.name + "."); return null;
        }
        if (p.isDead() || p.isLocked() || p.closeInterfaceLocked || p.getNextWorldTile() != null) return null;
        return spell;
    }

    // ------------------------------------------------------------------ NPC (opcode 19)

    /** Native950Interactions.itemOnNpc hook. True when the frame came from a Magic HUD row (handled or refused here). */
    public static boolean npc(Player p, Native950Actions.ItemOnNpcAction a) {
        if (!isSpellSource(a.sourceHash())) return false;
        Native950Magic.Spell spell = source(p, a.sourceHash(), a.sourceSlot(), NPC_TARGET);
        if (spell == null) return true;
        NPC npc = a.index() >= 0 && a.index() < 65535 ? World.getNPCs().get(a.index()) : null;
        if (npc == null || npc.hasFinished() || npc.isDead() || npc.isCantInteract()) { p.sendMessage("That creature is no longer there."); return true; }
        p.resetWalkSteps();
        if (spell.struct == Native950LunarSpells.MONSTER_EXAMINE) { Native950LunarTargets.monsterExamine(p, npc, spell); return true; }
        Native950MagicTargetSpells.cast(p, npc, spell);
        return true;
    }

    // ------------------------------------------------------------------ object (opcode 90)

    public static boolean object(Player p, Native950Actions.ItemOnObjectAction a) {
        if (Native950ArchaeologyFixate.target(p, a)) return true;
        if (!isSpellSource(a.sourceHash())) return false;
        Native950Magic.Spell spell = source(p, a.sourceHash(), a.sourceSlot(), OBJECT);
        if (spell == null) return true;
        WorldObject object = World.getObjectWithId(new WorldTile(a.x(), a.y(), p.getPlane()), a.objectId());
        // A farming patch is a multiloc: the client names its drawn child (Native950Interactions.findObject does the same).
        for (int slot = 0; object == null && slot < 4; slot++) {
            WorldObject o = World.getObjectWithSlot(new WorldTile(a.x(), a.y(), p.getPlane()), slot);
            if (o != null && o.getX() == a.x() && o.getY() == a.y() && Native950Farming.matches(o, a.objectId(), p)) object = o;
        }
        if (object == null) { p.sendMessage("That is no longer there."); return true; }
        if (in(CHARGE_ORBS, spell.struct)) {
            if (!Native950MagicUtility.inReach(p, object)) {
                p.sendMessage(Native950MagicUtility.acceptsItem(object, Native950MagicUtility.UNPOWERED_ORB)
                        ? "Stand next to the obelisk to charge orbs." : "You cannot cast " + spell.name + " on that.");
                return true;
            }
            for (Native950ProductionMenu.Choice c : Native950MagicUtility.obeliskChoices(p, object, Native950MagicUtility.UNPOWERED_ORB))
                if (c.label.startsWith(spell.name)) { p.resetWalkSteps(); c.start(1); return true; }
            p.sendMessage("You cannot cast " + spell.name + " on that: " + requirement(p, spell) + ".");
            return true;
        }
        if (in(PATCH_SPELLS, spell.struct)) { Native950LunarPatchSpells.cast(p, spell, object); return true; }
        p.sendMessage("You cannot cast " + spell.name + " on that.");
        return true;
    }

    // ------------------------------------------------------------------ backpack item (opcode 69)

    public static boolean item(Player p, Native950Actions.ItemOnItemAction a, int backpackHash) {
        if (!isSpellSource(a.sourceHash())) return false;
        int structure = structureFromSource(p, a.sourceHash(), a.sourceSlot());
        if (structure < 0) return true;
        if (a.targetHash() != backpackHash || a.targetSlot() < 0 || a.targetSlot() >= 28) {
            p.sendMessage("You can only use that on an item in your backpack."); return true;
        }
        if (Native950Invention.isAbility(structure)) {
            p.resetWalkSteps();
            Native950Invention.castOnItem(p, structure, a.targetSlot(), a.targetItemId(), null);
            return true;
        }
        Native950Magic.Spell spell = source(p, a.sourceHash(), a.sourceSlot(), ITEM);
        if (spell == null) return true;
        com.rs.game.item.Item target = p.getInventory().getItem(a.targetSlot());
        if (target == null || target.getId() != a.targetItemId()) { p.sendMessage("That item has changed."); return true; }
        if (spell.struct == Native950LunarSpells.REPAIR_POUCH) { Native950LunarExtras.repairPouch(p, spell, a.targetSlot()); return true; }
        if (spell.struct == Native950MagicUtility.SUPERHEAT && Native950SmithingUnfinished.marked(target)) { Native950MagicSuperheat.reheat(p, spell, a.targetSlot()); return true; }
        for (Native950ProductionMenu.Choice c : Native950MagicUtility.spellOnItem(p, spell, target.getId())) {
            p.resetWalkSteps();
            // Wiki Transmutation: auto-recast on a noted stack, capped at 10 per cast.
            int batches = 1;
            if (Native950LeagueRelics.transmutationSpells(p)
                    && (spell.struct == Native950MagicUtility.LOW_ALCHEMY || spell.struct == Native950MagicUtility.HIGH_ALCHEMY))
                batches = Math.min(Native950LeagueRelics.TRANSMUTE_BATCH, Math.max(1, target.getAmount()));
            c.start(batches);
            return true;
        }
        p.sendMessage("You cannot cast " + spell.name + " on that item" + requirementSuffix(p, spell) + ".");
        return true;
    }

    // ------------------------------------------------------------------ ground item (opcode 112)

    public static void groundItem(Player p, Native950Containers containers, Native950Actions.ItemOnGroundItemAction a) {
        Native950Magic.Spell spell = source(p, a.sourceHash(), a.sourceSlot(), GROUND);
        if (spell == null) return;
        FloorItem found = null;
        WorldTile tile = new WorldTile(a.x(), a.y(), p.getPlane());
        for (FloorItem candidate : World.getRegion(tile.getRegionId()).getGroundItemsSafe())
            if (candidate.isNative950() && candidate.getId() == a.groundItemId() && candidate.getTile().matches(tile)) { found = candidate; break; }
        Native950TelekineticGrab.cast(p, containers, spell, found);
    }

    // ------------------------------------------------------------------ player (opcode 102)

    public static void player(Player p, Native950Actions.ItemOnPlayerAction a) {
        Native950Magic.Spell spell = source(p, a.sourceHash(), a.sourceSlot(), PLAYER);
        if (spell == null) return;
        Player target = a.index() > 0 && a.index() < 2048 ? World.getPlayers().get(a.index()) : null;
        if (target == null || target == p || !target.isActive() || target.hasFinished() || target.getPlane() != p.getPlane()
                || Math.max(Math.abs(target.getX() - p.getX()), Math.abs(target.getY() - p.getY())) > RANGE) {
            p.sendMessage("You cannot reach that player."); return;
        }
        p.resetWalkSteps();
        Native950LunarOthers.cast(p, spell, target);
    }

    private static String requirement(Player p, Native950Magic.Spell spell) {
        return Native950Magic.cost(p, spell) == null ? "you do not have the runes (" + Native950Magic.billOf(spell) + ")" : "nothing to charge";
    }
    private static String requirementSuffix(Player p, Native950Magic.Spell spell) {
        return Native950Magic.cost(p, spell) == null ? " - you need " + Native950Magic.billOf(spell) : "";
    }

    /** Every spell row with a target, for the report and tests: struct -> mask. */
    public static List<int[]> table() {
        List<int[]> out = new ArrayList<int[]>();
        for (Native950Magic.Spell s : Native950Magic.spells()) { int m = targetMask(s); if (m != 0) out.add(new int[] {s.struct, m}); }
        for (Native950Magic.Spell s : Native950MagicBooks.spells()) { int m = targetMask(s); if (m != 0) out.add(new int[] {s.struct, m}); }
        return out;
    }
}
