package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/**
 * SKILLS11 herblore acceptance (real 950 cache, encrypted client input, real ticks, pinned rolls):
 * barbarian mixes made and drunk (wiki XP + heal), weapon poison applied through the backpack "Apply" option and
 * proccing a poison DoT on a creature (wiki Poison tiers), and NPC decanting through Bob Barter's and Zahur's options.
 */
public final class Native950HerbloreSkills11Acceptance {
    private static int checks;
    private static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }
    /** Every roll accurate and every chance roll succeeds (hits() -> accurate); uniform samples pinned at 0.5. */
    private static final Native950MeleeCombat.Rolls ROLLS = new Native950MeleeCombat.Rolls() {
        public boolean accurate(long a, long d) { return true; }
        public int damage(int m) { return m; }
        public double unit() { return .5; }
    };

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init(); com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(() -> { run(); return null; }).get(300, TimeUnit.SECONDS);
        System.out.println("PASS: Herblore skills11 - " + checks + " checks: barbarian mixes (wiki level/XP/heal), weapon poison Apply + Poisonous tiers + 1/8 proc DoT, NPC decanting (Bob Barter vials/noted/flasks/conversions, Zahur), botanist outfit, scroll of cleansing, Herblore cape, portable well, juju mining/fishing effects.");
        System.exit(0);
    }

    private static double xp(Player p) { return p.getSkills().getXp(Skills.HERBLORE); }

    private static void run() {
        Native950Herblore.verifyCacheBindings();
        try (Native950ProductionUiAcceptance.Fixture f = new Native950ProductionUiAcceptance.Fixture()) {
            mixes(f);
            poison(f);
            decanting(f);
            boosts(f);
            juju(f);
        }
    }

    // ------------------------------------------------------------------ barbarian mixes

    private static void mixes(Native950ProductionUiAcceptance.Fixture f) {
        Player p = f.player;
        check(Native950Herblore.rejected().isEmpty(), "Cache refused Herblore rows: " + Native950Herblore.rejected());
        Native950Production.Recipe attack = Native950Herblore.recipe(11429, 4);
        check(attack != null && attack.xp == 8.0 && attack.level == 4, "Attack mix row: level 4, 8 XP (Template:Barbarian Potions table)");
        check(Native950Herblore.recipe(11521, 85) != null && Native950Herblore.recipe(11521, 85).xp == 58.0, "Zamorak mix: level 85, 58 XP");
        check(Native950Herblore.recipe(11433, 15).xp == 1.2, "Antipoison mix: 1.2 XP");
        // Level gate, then the real make through the encrypted item-on-item route.
        f.clear(); f.level(Skills.HERBLORE, 3); f.give(123, 1); f.give(11324, 1); f.run(2);
        check(attack.refusal(p) != null, "Level 3 cannot make an attack mix");
        f.clear(); f.level(Skills.HERBLORE, 4); f.give(123, 1); f.give(11324, 1); f.run(2);
        double before = xp(p);
        f.use(123, 11324); f.choose(0); f.choose(0); f.run(6);
        check(f.amount(11429) == 1 && f.amount(123) == 0 && f.amount(11324) == 0, "Attack potion (2) + roe -> Attack mix (2)");
        check(Math.abs(xp(p) - before - 8.0) < 1e-9, "Attack mix awards exactly 8 XP, got " + (xp(p) - before));
        // Caviar works for a roe mix; a caviar-only mix refuses roe.
        f.clear(); f.level(Skills.HERBLORE, 11); f.give(135, 1); f.give(11326, 1); f.run(2);
        before = xp(p); f.use(135, 11326); f.choose(0); f.choose(0); f.run(6);
        check(f.amount(11457) == 1 && Math.abs(xp(p) - before - 25.0) < 1e-9, "Defence mix (caviar) awards 25 XP");
        // Drinking: base potion effect + 300 LP (roe mix) / 600 LP (caviar mix), (2) -> (1) -> vial.
        f.clear(); f.level(Skills.ATTACK, 99); f.level(Skills.HITPOINTS, 99); f.level(Skills.DEFENCE, 99);
        f.give(11429, 1); f.give(11457, 1); f.run(2);
        p.setHitpoints(100); p.addPotDelay(-10_000);
        f.button(11429, 1); f.run(1);
        check(f.amount(11431) == 1 && f.amount(11429) == 0, "Attack mix (2) -> (1)");
        check(p.getHitpoints() == 130, "Attack mix heals 300 LP (30 engine HP), hp=" + p.getHitpoints());
        check(p.getSkills().getLevel(Skills.ATTACK) > 99, "Attack mix boosts Attack like an attack potion");
        p.addPotDelay(-10_000); f.button(11431, 1); f.run(1);
        check(f.amount(11431) == 0 && f.amount(229) == 1 && p.getHitpoints() == 160, "Last dose leaves an empty vial and heals 300 LP");
        p.addPotDelay(-10_000); f.button(11457, 1); f.run(1);
        check(f.amount(11459) == 1 && p.getHitpoints() == 220, "Defence mix heals 600 LP, hp=" + p.getHitpoints());
        check(p.getSkills().getLevel(Skills.DEFENCE) > 99, "Defence mix boosts Defence");
        // Empty option -> vial.
        emptyOption(f, 11459); f.run(1);
        check(f.amount(11459) == 0 && f.amount(229) == 2, "Emptying a mix leaves a vial");
        Native950HerbloreMixes.verifyCacheBindings();
        check(Native950HerbloreMixes.all().size() == 26, "26 barbarian mixes");
    }

    /** Backpack Empty = native option 7 (cache operation 4), encoded as Native950HerbloreAcceptance does. */
    private static void emptyOption(Native950ProductionUiAcceptance.Fixture f, int id) {
        int hash = (Native950InventoryMenu.INTERFACE << 16) | Native950InventoryMenu.ITEMS_COMPONENT, slot = f.slot(id);
        ByteBuf b = Unpooled.buffer(10);
        b.writeByte((49 + f.clientCipher.getAsInt()) & 255); b.writeMedium(id);
        b.writeByte(hash >>> 16); b.writeByte(hash >>> 24); b.writeByte(hash); b.writeByte(hash >>> 8); b.writeShort(slot);
        f.send(b);
    }

    // ------------------------------------------------------------------ weapon poison

    private static void poison(Native950ProductionUiAcceptance.Fixture f) {
        Player p = f.player;
        check(Native950WeaponPoison.tier(25485) == 1 && Native950WeaponPoison.tier(25493) == 2 && Native950WeaponPoison.tier(25501) == 3
                && Native950WeaponPoison.tier(49115) == 4 && Native950WeaponPoison.tier(48626) == 4, "Weapon poison tiers 1-4");
        f.clear(); f.give(25485, 1); f.give(25509, 1); f.give(49121, 1); f.run(2);
        f.button(25485, 1); f.run(1);
        check(f.amount(25487) == 1 && f.amount(25485) == 0, "Apply uses one dose: (4) -> (3)");
        check(Native950WeaponPoison.tierActive(p) == 1 && Native950WeaponPoison.ticksLeft(p) == 250, "Weapon poison: tier 1 for 2.5 minutes (250 ticks)");
        f.button(49121, 1); f.run(1);
        check(f.amount(49121) == 0 && f.amount(229) == 1, "Last dose of weapon poison+++ leaves a vial");
        check(Native950WeaponPoison.tierActive(p) == 4 && Native950WeaponPoison.ticksLeft(p) == 1200, "Weapon poison+++: tier 4 for 12 minutes");
        f.button(25509, 1); f.run(1);
        check(f.amount(25511) == 1, "Weapon poison flask (6) -> (5)");
        check(Native950WeaponPoison.tierActive(p) == 1 && Native950WeaponPoison.ticksLeft(p) == 250, "Flask applies tier 1");
        for (int t = 0; t < 250; t++) Native950WeaponPoison.tick(p);
        check(Native950WeaponPoison.tierActive(p) == 0, "Poisonous expires after its duration");
        // Wiki Poison table: min/avg/max for tier 1 13%/19.5%/26%, tier 4 22.75%/34.125%/45.5%.
        check(Math.abs(Native950WeaponPoison.lifePoints(1000, 1, 0, 0) - 130) < 1e-9 && Math.abs(Native950WeaponPoison.lifePoints(1000, 1, 0, 1) - 260) < 1e-9, "Tier 1 13-26%");
        check(Math.abs(Native950WeaponPoison.lifePoints(1000, 4, 0, 0) - 227.5) < 1e-9 && Math.abs(Native950WeaponPoison.lifePoints(1000, 4, 0, 1) - 455) < 1e-9, "Tier 4 22.75-45.5%");
        check(Math.abs(Native950WeaponPoison.lifePoints(1000, 1, 1, 0) - 127) < 1e-9 && Math.abs(Native950WeaponPoison.lifePoints(1000, 1, 1, 1) - 254) < 1e-9, "Unrefreshed hit: -1.5/-3 points");

        // Combat: a poison-susceptible creature, every chance roll succeeds.
        int id = -1;
        for (int candidate : new int[]{12353, 1, 2, 3}) if (Native950Conjures.poisonSusceptible(candidate)) { id = candidate; break; }
        check(id > 0, "No poison-susceptible diagnostic creature");
        f.clear(); f.level(Skills.ATTACK, 99); f.level(Skills.STRENGTH, 99); f.level(Skills.HITPOINTS, 99); f.level(Skills.DEFENCE, 99);
        f.give(25485, 1); f.run(2); f.button(25485, 1); f.run(1);
        Native950MeleeCombat combat = new Native950MeleeCombat(Thread.currentThread(), ROLLS);
        NPC npc = NPC.createNative950(id, new WorldTile(p.getX() + 1, p.getY(), p.getPlane()), 1);
        World.addNative950Npc(npc); World.updateEntityRegion(npc);
        try {
            p.getEquipment().getItems().set(3, new Item(1205));
            combat.attach(p); combat.register(npc); npc.setHitpoints(50000);
            check(combat.attack(p, npc) == null, "Encounter with creature " + id);
            for (int t = 0; t < 20 && Native950WeaponPoison.poisonOn(p, npc) == null; t++) step(f, combat, npc);
            int[] state = Native950WeaponPoison.poisonOn(p, npc);
            check(state != null && state[0] == 1 && state[1] == Native950WeaponPoison.HITS - 1, "A hit under Poisonous poisons the creature and deals the first poison hit at once");
            combat.stop(p);
            Native950AbilityLoadout l = combat.abilityLoadout(p, npc);
            check(l != null, "Ability loadout for the poison damage");
            int expected = Native950CombatUnits.engine(Native950WeaponPoison.lifePoints(l.base, 1, 1, .5), 1.0);
            int hp = npc.getHitpoints();
            for (int t = 0; t < Native950WeaponPoison.INTERVAL_TICKS - 1; t++) Native950WeaponPoison.tick(p);
            check(npc.getHitpoints() == hp, "No poison hit before 9.6 seconds");
            Native950WeaponPoison.tick(p);
            state = Native950WeaponPoison.poisonOn(p, npc);
            check(state != null && state[1] == Native950WeaponPoison.HITS - 2 && state[3] == 2, "Second poison hit after 16 ticks");
            check(hp - npc.getHitpoints() == expected, "Poison hit = ability damage x 20% x decayed factor: expected " + expected + " got " + (hp - npc.getHitpoints()));
        } finally { combat.detach(p); World.removeNative950Npc(npc); p.getEquipment().getItems().set(3, null); Native950WeaponPoison.reset(p); }
    }

    private static void step(Native950ProductionUiAcceptance.Fixture f, Native950MeleeCombat c, NPC n) {
        f.player.resetMasks(); n.resetMasks(); Native950Abilities.tick(f.player); c.beforeMovement(); c.afterMovement(); Native950WeaponPoison.tick(f.player); f.drain();
    }

    // ------------------------------------------------------------------ boosts

    private static double makeAttackMix(Native950ProductionUiAcceptance.Fixture f) {
        f.give(123, 1); f.give(11324, 1); f.run(2);
        double before = xp(f.player);
        f.use(123, 11324); f.choose(0); f.choose(0); f.run(6);
        check(f.amount(11429) >= 1, "Attack mix made");
        return xp(f.player) - before;
    }

    private static void boosts(Native950ProductionUiAcceptance.Fixture f) {
        Player p = f.player;
        Native950HerbloreBoosts.verifyCacheBindings();
        java.util.function.DoubleSupplier live = Native950HerbloreBoosts.rolls;
        try {
            Native950HerbloreBoosts.rolls = () -> 0.99; // no chance effect fires
            f.clear(); f.level(Skills.HERBLORE, 99);
            // Botanist's outfit: 1% per piece, 6% for all five.
            p.getEquipment().getItems().set(0, new Item(25190)); p.getEquipment().getItems().set(4, new Item(25191));
            double gained = makeAttackMix(f);
            check(Math.abs(gained - 8.0 * 1.02) < 1e-9, "Two botanist pieces: +2% (8.16), got " + gained);
            p.getEquipment().getItems().set(7, new Item(25192)); p.getEquipment().getItems().set(10, new Item(25193)); p.getEquipment().getItems().set(9, new Item(25194));
            f.clear(); gained = makeAttackMix(f);
            check(Math.abs(gained - 8.0 * 1.06) < 1e-9, "Full botanist's outfit: +6% (8.48), got " + gained);
            for (int s : new int[]{0, 4, 7, 9, 10}) p.getEquipment().getItems().set(s, null);
            // Scroll of cleansing: needs 49 Herblore + 49 Dungeoneering; unlock persists in FeatureState tag 150.
            f.clear(); f.level(Skills.DUNGEONEERING, 48); f.give(19890, 1); f.run(2);
            f.button(19890, 1); f.run(1);
            check(f.amount(19890) == 1 && !Native950HerbloreBoosts.wasteless(p), "Scroll needs 49 Dungeoneering");
            f.level(Skills.DUNGEONEERING, 49); f.button(19890, 1); f.run(1);
            check(f.amount(19890) == 0 && Native950HerbloreBoosts.wasteless(p), "Reading the scroll unlocks Wasteless Herblore");
            check(Native950HerbloreBoosts.validSaved(Native950FeatureState.stored(p).get(Native950HerbloreBoosts.TAG)) && !Native950HerbloreBoosts.validSaved(new byte[]{4}), "Tag 150 validation");
            Native950HerbloreBoosts.rolls = () -> 0.0; // every chance fires: the roe (second ingredient) is saved
            f.clear(); gained = makeAttackMix(f);
            check(f.amount(11324) == 1 && f.amount(123) == 0 && Math.abs(gained - 8.0) < 1e-9, "Wasteless Herblore saves the secondary (roe), not the potion; no extra XP");
            Native950FeatureState.put(p, Native950HerbloreBoosts.TAG, null);
            // Herblore cape Activate: clean every grimy herb at once, no XP.
            f.clear(); f.give(199, 3); f.give(201, 2); f.give(9774, 1); f.run(2);
            double x0 = xp(p); f.button(9774, 3); f.run(1);
            check(f.amount(249) == 3 && f.amount(251) == 2 && f.amount(199) == 0 && f.amount(201) == 0 && xp(p) == x0, "Herblore cape cleans all herbs for no experience");
            // Portable well: deploy, Take Vials, then Mix Potions: +10% XP and the 5% extra potion sent to the bank.
            f.clear(); f.give(31044, 1); f.run(2);
            f.button(31044, 1); f.run(3);
            com.rs.game.WorldObject well = null;
            for (int dx = -2; dx <= 2 && well == null; dx++) for (int dy = -2; dy <= 2 && well == null; dy++) {
                com.rs.game.WorldObject o = World.getObjectWithType(new WorldTile(p.getX() + dx, p.getY() + dy, p.getPlane()), 10);
                if (o != null && o.getId() == Native950HerbloreBoosts.PORTABLE_WELL) well = o;
            }
            check(well != null && f.amount(31044) == 0, "Portable well deployed");
            f.give(123, 1); f.give(11324, 1); f.run(1);
            f.object(well, 2); f.run(4);
            check(f.amount(227) == 26, "Take Vials fills the free slots with vials of water, got " + f.amount(227));
            while (f.amount(227) > 0) f.player.getInventory().items.set(f.slot(227), null);
            f.player.getInventory().refresh();
            int banked = p.getBank().getNumberOf(11429);
            double before = xp(p);
            f.object(well, 1); f.run(4); f.choose(0); f.choose(0); f.run(6);
            check(f.amount(11429) == 1, "Mix Potions at the well made the attack mix");
            check(Math.abs(xp(p) - before - 8.8) < 1e-9, "Portable well +10% XP (8.8), got " + (xp(p) - before));
            check(p.getBank().getNumberOf(11429) == banked + 1, "Portable well extra potion sent to the bank");
        } finally { Native950HerbloreBoosts.rolls = live; }
    }

    // ------------------------------------------------------------------ juju effects in gathering skills

    private static void juju(Native950ProductionUiAcceptance.Fixture f) {
        Player p = f.player;
        java.util.function.DoubleSupplier live = Native950HerbloreJuju.rolls;
        try {
            f.clear(); f.give(20003, 1); f.give(20019, 1); f.give(35741, 1); f.run(2);
            p.addPotDelay(-10_000); f.button(20003, 1); f.run(1);
            check(f.amount(20004) == 1, "Juju mining potion drunk through the native Drink route");
            Native950HerbloreJuju.rolls = () -> 0.09;
            Native950HerbloreJuju.mined(p, 44799);
            check(f.amount(44799) == 1, "Juju mining: 10% chance of the ore's stone spirit (copper)");
            Native950HerbloreJuju.rolls = () -> 0.10;
            Native950HerbloreJuju.mined(p, 44799);
            check(f.amount(44799) == 1, "Juju mining: no spirit at a 10% roll");
            p.addPotDelay(-10_000); f.button(20019, 1); f.run(1);
            f.give(383, 1); f.run(1);
            Native950HerbloreJuju.rolls = () -> 0.33;
            Native950HerbloreJuju.caught(p, 383);
            check(f.amount(19947) == 1 && f.amount(383) == 0, "Juju fishing: 1/3 raw baron shark instead of raw shark");
            check(!Native950HerbloreJuju.perfectFishing(p), "Perfect juju fishing not active yet");
            p.addPotDelay(-10_000); f.button(35741, 1); f.run(1);
            check(Native950HerbloreJuju.perfectFishing(p), "Perfect juju fishing active");
            boolean has = false; for (int m : Native950FishingBoosts.highMultipliers(p)) has |= m == 1100;
            check(has, "Perfect juju fishing: +10% catch chance multiplier");
        } finally { Native950HerbloreJuju.rolls = live; }
    }

    // ------------------------------------------------------------------ NPC decanting

    private static void npcOption(Native950ProductionUiAcceptance.Fixture f, NPC n, int option) {
        int[] codes = {60, 92, 27, 107, 13};
        ByteBuf b = Unpooled.buffer(4);
        b.writeByte((codes[option - 1] + f.clientCipher.getAsInt()) & 255); b.writeByte(0); b.writeByte(n.getIndex() >>> 8); b.writeByte(n.getIndex() + 128);
        f.send(b);
    }

    // SKILLS15 herblore: the Decanting Options are the retail 720 "Select an option" window (Transcript:Bob Barter (herbs)
    // "shown in an interface titled Decanting Options"), the dose question one 4-row chatbox menu, the reply the NPC's chathead.
    private static void decantRow(Native950ProductionUiAcceptance.Fixture f, NPC n, int row) {
        npcOption(f, n, 4); f.run(1); f.response(Native950OptionSelector.FACE, Native950OptionSelector.BUTTONS[row]); f.run(1);
    }
    private static void dose(Native950ProductionUiAcceptance.Fixture f, int dose) { f.response(1188, 8 + 5 * (dose - 1)); f.run(1); }
    private static void endLine(Native950ProductionUiAcceptance.Fixture f) {
        if (f.player.getNative950Dialogues().interfaceId() == 1184) { f.response(1184, 15); f.run(1); }
    }

    private static int note(int id) { return com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(id).certId; }

    private static void decanting(Native950ProductionUiAcceptance.Fixture f) {
        Native950HerbloreDecanting.verifyCacheBindings();
        Native950NpcView view = new Native950NpcView(null, null);
        try {
            java.lang.reflect.Field field = Native950Interactions.class.getDeclaredField("npcView"); field.setAccessible(true); field.set(f.input, view);
        } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
        NPC bob = NPC.createNative950Diagnostic(Native950HerbloreDecanting.BOB_BARTER, f.player.transform(1, 0, 0));
        NPC zahur = NPC.createNative950Diagnostic(Native950HerbloreDecanting.ZAHUR, f.player.transform(0, 1, 0));
        World.addNative950Npc(bob); World.updateEntityRegion(bob); World.addNative950Npc(zahur); World.updateEntityRegion(zahur);
        try {
            f.run(2); view.synchronize(f.player, f.channel, 15, true); f.drain();
            check(view.canInteract(f.player, bob.getIndex()), "Fixture cannot reach Bob Barter");
            check("Decant".equals(bob.getNative950MenuOption(4)) && "3dose-potions".equals(zahur.getNative950MenuOption(5)), "Cache menu options");
            double xp = xp(f.player);
            // (A) 3x Attack potion (4) + (3) + (1) = 16 doses in 5 vials -> 8x (2): 3 more vials at 2 coins each.
            f.clear(); f.give(2428, 3); f.give(121, 1); f.give(125, 1); f.give(995, 10); f.run(2);
            decantRow(f, bob, 0); dose(f, 2); endLine(f);
            check(f.amount(123) == 8 && f.amount(2428) == 0 && f.amount(121) == 0 && f.amount(125) == 0, "Bob decants to eight 2-dose attack potions");
            check(f.amount(995) == 4, "Three supplied vials cost 6 coins, coins=" + f.amount(995));
            // (B) noted: 10 noted Super attack (4) -> 40 noted (1); 30 vials supplied = 60 coins; too little money refuses.
            f.clear(); f.give(note(2436), 10); f.give(995, 20); f.run(2);
            decantRow(f, bob, 0); dose(f, 1); endLine(f);
            check(f.amount(note(2436)) == 10 && f.amount(995) == 20, "Not enough money: nothing changes");
            f.give(995, 80); f.run(1);
            decantRow(f, bob, 0); dose(f, 1); endLine(f);
            check(f.amount(note(149)) == 40 && f.amount(note(2436)) == 0 && f.amount(995) == 40, "Noted decant to 1 dose, 60 coins");
            // (C) up to 4 doses frees vials: 4x (2) -> 2x (4) + 2 empty vials, free.
            f.clear(); f.give(123, 4); f.run(2);
            decantRow(f, bob, 0); dose(f, 4); endLine(f);
            check(f.amount(2428) == 2 && f.amount(229) == 2 && f.amount(123) == 0, "Four doses returns the emptied vials");
            // (D) Zahur 3dose-potions: 2x (4) + 1 empty vial -> 2x (3) + 1x (2), using the carried vial, no fee.
            f.clear(); f.give(2428, 2); f.give(229, 1); f.run(2);
            npcOption(f, zahur, 5); f.run(1); endLine(f);
            check(f.amount(121) == 2 && f.amount(123) == 1 && f.amount(229) == 0 && f.amount(2428) == 0, "Zahur decants to 3 doses with the player's vial");
            // (E) flasks combined: Attack flask (3) + (2) -> (5); the emptied flask is taken.
            f.clear(); f.give(23201, 1); f.give(23203, 1); f.run(2);
            decantRow(f, bob, 1); endLine(f);
            check(f.amount(23197) == 1 && f.amount(23201) == 0 && f.amount(23203) == 0 && f.amount(23191) == 0, "Decant flasks -> one 5-dose flask");
            // (F) vials to flasks: 3x (4) + 2 empty flasks -> 2x flask (6), 3 vials back.
            f.clear(); f.give(2428, 3); f.give(23191, 2); f.run(2);
            decantRow(f, bob, 2); endLine(f);
            check(f.amount(23195) == 2 && f.amount(229) == 3 && f.amount(2428) == 0 && f.amount(23191) == 0, "Convert vials to flasks");
            // (G) flasks to vials: flask (6) -> noted (4) + noted (2); the flask pays for the vials.
            f.clear(); f.give(23195, 1); f.run(2);
            decantRow(f, bob, 3); endLine(f);
            check(f.amount(note(2428)) == 1 && f.amount(note(123)) == 1 && f.amount(23195) == 0, "Convert flasks to noted vials");
            check(xp(f.player) == xp, "Decanting awards no experience");
        } finally { World.removeNative950Npc(bob); World.removeNative950Npc(zahur); view.close(); }
    }
}
