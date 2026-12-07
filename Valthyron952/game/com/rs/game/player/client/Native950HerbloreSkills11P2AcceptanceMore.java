package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

import java.util.function.BiConsumer;

/**
 * SKILLS11P2 herblore acceptance, second half: decanting extras (Decanting table: barbarian mixes, powerbursts, calquat kegs,
 * ogre flasks, the GE-price fee, Bob Barter's Grand Exchange spawn), juju extras (perfect juju fishing baron shark, perfect
 * juju mining stamina predicate, juju cooking potion -> strange potato -> juju gumbo) and the Herblore D&D (see
 * {@link #dnd}).
 */
final class Native950HerbloreSkills11P2AcceptanceMore {
    private Native950HerbloreSkills11P2AcceptanceMore() { }
    private static BiConsumer<Boolean, String> check;
    private static void check(boolean ok, String why) { check.accept(ok, why); }

    static String summary() { return ", decanting extras (mixes, powerbursts, kegs, ogre flasks, GE fee, Bob Barter GE spawn), juju extras (perfect fishing baron shark, perfect mining stamina, juju cooking/gumbo)" + Native950HerbloreSkills11P2Dnd.summary(); }

    static void run(Native950ProductionUiAcceptance.Fixture f, BiConsumer<Boolean, String> c) {
        check = c;
        decanting(f);
        juju(f);
    }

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

    private static void decanting(Native950ProductionUiAcceptance.Fixture f) {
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
            // (A) Barbarian mixes: 2x Attack mix (1) -> "Two doses" -> Attack mix (2) + the emptied vial.
            f.clear(); f.give(11431, 2); f.run(2);
            decantRow(f, bob, 0); dose(f, 2); endLine(f);
            check(f.amount(11429) == 1 && f.amount(11431) == 0 && f.amount(229) == 1, "Bob decants barbarian mixes (2x (1) -> (2) + vial)");
            // (B) Powerbursts: 2x Powerburst of feats (2) -> "Four doses" -> (4) + a powerburst vial back.
            f.clear(); f.give(49075, 2); f.run(2);
            decantRow(f, bob, 0); dose(f, 4); endLine(f);
            check(f.amount(49071) == 1 && f.amount(49075) == 0 && f.amount(48960) == 1, "Bob decants powerbursts (2x (2) -> (4) + powerburst vial)");
            // (C) Calquat kegs only by the 4-dose option; the emptied keg is handed back.
            f.clear(); f.give(5781, 2); f.run(2);
            decantRow(f, bob, 0); dose(f, 2); endLine(f);
            check(f.amount(5781) == 2, "Kegs are not decanted by the 2-dose option");
            decantRow(f, bob, 0); dose(f, 4); endLine(f);
            check(f.amount(5785) == 1 && f.amount(5781) == 0 && f.amount(5769) == 1, "Kegs: 2x Asgarnian ale (2) -> (4) + an empty calquat keg");
            // (D) Ogre flasks combine like potion flasks; the emptied ogre flask is taken.
            f.clear(); f.give(47608, 1); f.give(47610, 1); f.run(2);
            decantRow(f, bob, 1); endLine(f);
            check(f.amount(47604) == 1 && f.amount(47608) == 0 && f.amount(47610) == 0 && f.amount(38399) == 0, "Ogre flask (Bandos) (3) + (2) -> (5), emptied flask taken");
            // (E) Zahur 1dose-potions with a powerburst (4): 4x (1), three powerburst vials supplied at max(2, GE price) each.
            int fee = Native950HerbloreSkills11P2Decanting.fee(48960);
            check(fee == Math.max(2, Native950GrandExchangeCatalog.guidePrice(48960)) && Native950HerbloreSkills11P2Decanting.fee(229) == Math.max(2, Native950GrandExchangeCatalog.guidePrice(229)),
                    "Fee = 2 coins or the GE guide price, whichever is more");
            check("1dose-potions".equals(zahur.getNative950MenuOption(3)), "Zahur option 3 = 1dose-potions, got " + zahur.getNative950MenuOption(3));
            f.clear(); f.give(49071, 1); f.give(995, 100); f.run(2);
            npcOption(f, zahur, 3); f.run(1); endLine(f);
            check(f.amount(49077) == 4 && f.amount(49071) == 0 && f.amount(995) == 100 - 3 * fee, "Zahur decants a powerburst to four 1-dose bursts for 3 x " + fee + " coins, coins=" + f.amount(995));
            // (F) Bob Barter (herbs) stands at the Grand Exchange pin (Bucket coordinates: 3148, 3498, 0).
            boolean spawn = false;
            try {
                String json = new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("data/npcs/spawns.json")), "UTF-8");
                spawn = json.contains("{\"npcId\":6524,\"direction\":\"SOUTH\",\"location\":{\"x\":3148,\"y\":3498,\"z\":0},\"canMove\":false}");
            } catch (java.io.IOException e) { throw new AssertionError(e); }
            check(spawn && !Native950CityPopulations.suppresses((3148 >> 6) << 8 | (3498 >> 6), 6524), "Bob Barter (herbs) spawn at the Grand Exchange");
        } finally { World.removeNative950Npc(bob); World.removeNative950Npc(zahur); view.close(); }
    }

    private static void juju(Native950ProductionUiAcceptance.Fixture f) {
        Player p = f.player;
        java.util.function.DoubleSupplier live = Native950HerbloreJuju.rolls;
        try {
            // Perfect juju fishing alone also turns a raw shark into a raw baron shark (1/3) - pass 1 only did it for juju fishing.
            f.clear(); f.give(35741, 1); f.give(32775, 1); f.run(2);
            p.addPotDelay(-10_000); f.button(35741, 1); f.run(1);
            check(Native950HerbloreJuju.perfectFishing(p), "Perfect juju fishing active");
            f.give(383, 1); f.run(1);
            Native950HerbloreJuju.rolls = () -> 0.33;
            Native950HerbloreJuju.caught(p, 383);
            check(f.amount(19947) == 1 && f.amount(383) == 0, "Perfect juju fishing: 1/3 raw baron shark");
            check(!Native950HerbloreJuju.perfectMining(p), "Perfect juju mining not active yet");
            p.addPotDelay(-10_000); f.button(32775, 1); f.run(1);
            check(Native950HerbloreJuju.perfectMining(p), "Perfect juju mining active: a consumed stone spirit refills stamina");
        } finally { Native950HerbloreJuju.rolls = live; }
        // Portable well: "The chance of this effect is doubled while the player is wearing a Brooch of the Gods."
        check(!Native950HerbloreSkills11P2.broochOfTheGods(p), "No brooch worn");
        p.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_AMULET, new com.rs.game.item.Item(50462));
        check(Native950HerbloreSkills11P2.broochOfTheGods(p), "Brooch of the Gods doubles the portable well's extra-potion chance");
        p.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_AMULET, null);
        // Juju cooking potion on a baked potato: strange potato (Cooking 1, 1 XP), one dose used; + tuna and corn: juju gumbo (68, 50 XP).
        f.clear(); f.level(Skills.COOKING, 68); f.give(6701, 2); f.give(20007, 1); f.give(20010, 1); f.give(7068, 1); f.run(2);
        double before = p.getSkills().getXp(Skills.COOKING);
        f.use(6701, 20007); f.choose(0); f.choose(0); f.run(4);
        check(f.amount(19950) == 1 && f.amount(20008) == 1 && f.amount(20007) == 0 && Math.abs(p.getSkills().getXp(Skills.COOKING) - before - 1) < 1e-9, "Strange potato: one dose used, 1 Cooking XP");
        f.use(6701, 20010); f.choose(0); f.choose(0); f.run(4);
        check(f.amount(19950) == 2 && f.amount(20010) == 0 && f.amount(19996) == 1, "Last dose leaves the juju vial");
        before = p.getSkills().getXp(Skills.COOKING);
        f.use(19950, 7068); f.choose(0); f.choose(0); f.run(4);
        check(f.amount(19949) == 1 && Math.abs(p.getSkills().getXp(Skills.COOKING) - before - 50) < 1e-9, "Juju gumbo: 50 Cooking XP");
        f.level(Skills.COOKING, 67);
        Native950Production.Recipe gumbo = Native950Production.pair(19950, 7068).get(0);
        check(gumbo.level == 68 && gumbo.refusal(p) != null, "Juju gumbo needs 68 Cooking");
    }
}
