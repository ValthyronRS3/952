package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950PofState.Animal;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.ObjectStrategy;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;

import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.concurrent.TimeUnit;

/**
 * PASS 2 acceptance for the player-owned farm's retail surfaces, driven by encrypted client input and real ticks on the
 * real Manor Farm map, with every server frame captured and decoded (payloads, not only packet kinds): the Animal Info
 * screen (interface 90, script 359), obj vars on the farm inventories and the backpack, the Add/Remove cards, and the
 * pass-2 farm features. Prints PASS and exits 0; the first failed check throws.
 */
public final class Native950PofRetailAcceptance {
    static int checks;
    static void require(boolean ok, String message) { checks++; if (!ok) throw new IllegalStateException(message); }

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> { check(); return null; }).get(300, TimeUnit.SECONDS);
        System.out.println("PASS Native950PofRetailAcceptance: " + checks + " checks");
        System.exit(0);
    }

    static void check() throws Exception {
        objVars();
        saveMigration();
        rotation();
        guildRules();
        try (Rig r = new Rig()) { tutorialEnd(r); animalInfo(r); farmhands(r); guild(r); perks(r); rootBarn(r); misc(r); drops(r); bankChest(r); trees(r); }
    }

    // ------------------------------------------------------------------ obj vars (cache + wire)

    static Animal animal(int breed, boolean female, int stage) {
        Animal a = new Animal(); a.breed = breed; a.female = female; a.stage = stage; a.claimed = stage; a.health = 100; a.happiness = 100; return a;
    }

    static void objVars() {
        Native950PofObjVars.verify();
        // Trait slot values from the cache enums: Jovial is value 15 of enum 14342; rabbits' own Owsla/Chief/Fearless are 28/29/30.
        Native950PofData.Breed rabbit = Native950PofData.breed(Native950PofData.BREED_COMMON_RABBIT);
        require(Native950PofObjVars.traitValue(rabbit, 0, Native950PofData.traitId("Jovial")) == 15, "Jovial = slot-1 value 15");
        require(Native950PofObjVars.traitValue(rabbit, 1, Native950PofData.traitId("Charmed")) == 26, "Charmed = slot-2 value 26");
        require(Native950PofObjVars.traitValue(rabbit, 2, Native950PofData.traitId("Golden Gift")) == 26, "Golden Gift = slot-3 value 26");
        require(Native950PofObjVars.traitValue(rabbit, 0, Native950PofData.traitId("Chief")) == 29, "rabbits' Chief = species value 29");
        require(Native950PofObjVars.traitStruct(rabbit, 0, Native950PofData.traitId("Chief")) == 41268, "Chief struct 41268");
        // Age thresholds from species dbrow 1251 (rabbits: child 12, adolescent 33, elder 60 minutes).
        int[] t = Native950PofObjVars.thresholds(rabbit);
        require(t[1] == 12 && t[2] == 33 && t[3] == 60, "rabbit age thresholds " + java.util.Arrays.toString(t));
        Animal a = animal(Native950PofData.BREED_COMMON_RABBIT, true, Native950PofData.ADULT);
        a.name = 5; a.traits[0] = Native950PofData.traitId("Jovial"); a.health = 77; a.happiness = 55; a.favourite = true; a.claimed = Native950PofData.ADOLESCENT;
        a.age = 4 * 60_000L;
        int[] w = Native950PofObjVars.words(a);
        require(Native950PofObjVars.bits(w, 1, 3, 7) == 5 && Native950PofObjVars.bits(w, 1, 8, 8) == 1, "name 5, female");
        require(Native950PofObjVars.bits(w, 1, 9, 28) == 37, "age = adult threshold 33 + 4 minutes grown: " + Native950PofObjVars.bits(w, 1, 9, 28));
        require(Native950PofObjVars.bits(w, 1, 29, 31) == 1, "one stage of produce waiting");
        require(Native950PofObjVars.bits(w, 2, 0, 4) == 15 && Native950PofObjVars.bits(w, 2, 5, 11) == 77 && Native950PofObjVars.bits(w, 2, 12, 18) == 55, "trait/health/happiness");
        require(Native950PofObjVars.bits(w, 2, 31, 31) == 1 && Native950PofObjVars.bits(w, 2, 30, 30) == 0, "favourite, not shiny");
        require("Cottontail".equals(Native950PofObjVars.name(a)), "female name 5 of enum 14321 is Cottontail: " + Native950PofObjVars.name(a));
        // The wire: container u16, flags 2, count u16, per slot u24 id+1, amount, var count, (u16 id, i32 value)*.
        Native950Packets.Packet pk = Native950PofObjVars.inventory(851, new int[]{43595, -1}, new int[]{1, 0}, new int[][]{w, null});
        byte[] b = pk.payload();
        require(pk.type() == ServerPacket.UPDATE_INV_FULL && u16(b, 0) == 851 && b[2] == 2 && u16(b, 3) == 2, "inventory header with the obj-var flag");
        require(u24(b, 5) == 43596 && (b[8] & 255) == 1 && (b[9] & 255) == 3, "slot 0: item+1, amount 1, three vars");
        require(u16(b, 10) == 1 && i32(b, 12) == w[0] && u16(b, 16) == 2 && i32(b, 18) == w[1] && u16(b, 22) == 3 && i32(b, 24) == w[2], "vars 1..3");
        require(u24(b, 28) == 0 && b[31] == 0 && b[32] == 0 && b.length == 33, "empty slot: id 0, amount 0, no vars");
    }

    /** The tutorial's last steps: adult tutorial rabbits brought to Granny, then put in the breeding pen. */
    static void tutorialEnd(Rig r) {
        Native950PofState s = Native950PofState.of(r.player);
        s.tutorial = Native950PofTutorial.GROW;
        for (int i = 0; i < 28; i++) r.player.getInventory().items.set(i, null);
        Animal doe = animal(Native950PofData.BREED_TUTORIAL_RABBIT, true, Native950PofData.CHILD), buck = animal(Native950PofData.BREED_TUTORIAL_RABBIT, false, Native950PofData.CHILD);
        r.player.getInventory().items.set(0, Native950PofItems.item(doe)); r.player.getInventory().items.set(1, Native950PofItems.item(buck));
        NPC granny = NPC.createNative950(Native950PofData.GRANNY, new WorldTile(2646, 3357, 0), 1);
        Native950Pof.interactNpc(r.player, granny, 1); r.player.getDialogueManager().finishDialogue();
        require(s.tutorial == Native950PofTutorial.GROW, "children are not ready to breed");
        doe.stage = buck.stage = Native950PofData.ADULT;
        r.player.getInventory().items.set(0, Native950PofItems.item(doe)); r.player.getInventory().items.set(1, Native950PofItems.item(buck));
        Native950Pof.interactNpc(r.player, granny, 1); r.player.getDialogueManager().finishDialogue();
        require(s.tutorial == Native950PofTutorial.BREED, "two adult tutorial rabbits brought to Granny");
        s.pens[Native950PofData.BREEDING_PEN].animals.add(doe); s.pens[Native950PofData.BREEDING_PEN].animals.add(buck);
        for (int i = 0; i < 2; i++) r.player.getInventory().items.set(i, null);
        Native950Pof.interactNpc(r.player, granny, 1); r.player.getDialogueManager().finishDialogue();
        require(s.tutorial == Native950PofTutorial.DONE, "rabbits in the breeding pen finish the tutorial");
        s.pens[Native950PofData.BREEDING_PEN].animals.clear(); Native950PofState.save(r.player, s);
    }

    // ------------------------------------------------------------------ Animal Info (interface 90)

    static void animalInfo(Rig r) {
        Native950Pof.random = new Random(11);
        Native950Pof.clockOffset = 0;
        r.level(Skills.FARMING, 99); r.level(Skills.CONSTRUCTION, 99);
        WorldObject gate = object(112299, 2646, 3342);
        r.approach(gate);
        Native950PofState s = Native950PofState.of(r.player);
        s.tutorial = Native950PofTutorial.DONE; s.builtMask |= 1; s.deeds[1] = 1;
        Animal doe = animal(Native950PofData.BREED_COMMON_RABBIT, true, Native950PofData.ADULT);
        doe.name = 3; doe.traits[0] = Native950PofData.traitId("Jovial"); doe.claimed = Native950PofData.ADOLESCENT; doe.happiness = 90; doe.health = 80;
        doe.nextFeed = Native950Pof.now() + 3_600_000L;
        s.pens[0].animals.add(doe);
        Native950PofState.save(r.player, s);

        // Paddock "Check animals" (encrypted object option 1) opens interface 90 in the central slot and runs 359.
        r.clearOut();
        r.object(gate, 1); r.run(4);
        require(r.opened(Native950PofUi.IFACE), "interface 90 opened into 1477:736");
        require(r.varp(8067, 851), "varp 8067 = the south pen's inventory 851");
        byte[] inv = r.inventory(851);
        require(inv != null && inv[2] == 2 && u24(inv, 5) == 43596, "pen inventory 851 with obj vars and the rabbit");
        Object[] a = r.script(359);
        require(a != null && (Integer) a[1] == 851 && (Integer) a[2] == 0 && (Integer) a[14] == 0, "359: pen 851, slot 0, Check tab");
        require((Integer) a[5] == 90 && (Integer) a[6] == 80 && (Integer) a[7] == 1 && (Integer) a[4] == 0, "359: happiness 90, health 80, gather enabled, no cure");
        require((Integer) a[8] == 41207 && (Integer) a[9] == -1 && r.varp(8069, 41207), "359/varp 8069: Jovial struct 41207 in slot 1");
        require((Integer) a[11] > 0 && (Integer) a[12] > 0, "display NPC and its zoom");
        require("March".equals(a[18]) && ((String) a[19]).startsWith("Breed: Common brown rabbit") && "Growth stage: Adult".equals(a[20]), "359 strings: " + a[18] + " / " + a[19] + " / " + a[20]);
        require("Paddock size: Small".equals(a[26]), "paddock size text");

        // Gather Produce (90:79) gives the adult stage's XP and disables the button.
        double xp = r.xp(Skills.FARMING);
        r.clearOut();
        r.button(90, 79, -1, -1, 1); r.run(1);
        require(r.xp(Skills.FARMING) > xp && s.pens[0].animals.get(0).claimed == Native950PofData.ADULT, "Gather Produce through 90:79");
        a = r.script(359);
        require(a != null && (Integer) a[7] == 0, "359 redrawn with Gather disabled");

        // Add/Remove tab (90:65): 359 with tab 1; a backpack card op 1 (select) + panel Add (90:60) pens a second rabbit.
        Animal buck = animal(Native950PofData.BREED_COMMON_RABBIT, false, Native950PofData.CHILD);
        buck.name = 7;
        r.player.getInventory().items.set(4, Native950PofItems.item(buck)); r.player.getInventory().refresh(4); r.run(1);
        byte[] pack = r.inventory(93);
        require(pack != null && pack[2] == 2, "the backpack is re-sent with obj vars when it holds a checked animal");
        r.clearOut();
        r.button(90, 65, -1, -1, 1); r.run(1);
        a = r.script(359);
        require(a != null && (Integer) a[14] == 1, "Add/Remove tab drawn");
        r.button(90, 17, 4, -1, 1); r.button(90, 60, -1, -1, 1); r.run(1);
        require(s.pens[0].animals.size() == 2 && r.player.getInventory().getItem(4) == null, "card select + Add puts the buck in the pen");
        // Removing a card with produce waiting is refused (script 1009's rule); the paddock card's op 2 removes otherwise.
        s.pens[0].animals.get(1).claimed = Native950PofData.EGG;
        r.button(90, 10, 1, -1, 2); r.run(1);
        require(s.pens[0].animals.size() == 2, "op 2 Remove refused while produce is waiting");
        s.pens[0].animals.get(1).claimed = s.pens[0].animals.get(1).stage;
        r.button(90, 10, 1, -1, 2); r.run(1);
        require(s.pens[0].animals.size() == 1 && Native950PofItems.animal(r.player.getInventory().getItem(0)) != null, "op 2 Remove takes the animal to the backpack");

        // Close (the client's close request) unmounts the screen.
        r.closeModal(); r.run(1);
        require(!Native950PofUi.isOpen(r.player), "close request closes interface 90");

        // Backpack "Get info" opens the screen in info mode (no tabs) on inventory 93.
        int slot = -1; for (int i = 0; i < 28; i++) if (Native950PofItems.animal(r.player.getInventory().getItem(i)) != null) slot = i;
        r.clearOut();
        r.item(slot, Native950PofItems.animal(r.player.getInventory().getItem(slot)).breedDef().checked, 1); r.run(1);
        a = r.script(359);
        require(a != null && (Integer) a[0] == 1 && (Integer) a[1] == 93 && (Integer) a[2] == slot, "Get info: 359 with i0 1, inventory 93, the slot");
        r.closeModal(); r.run(1);
    }

    // ------------------------------------------------------------------ farmhands tab, save migration

    static void farmhands(Rig r) {
        WorldObject gate = object(112299, 2646, 3342);
        r.approach(gate);
        Native950PofState s = Native950PofState.of(r.player);
        s.farmhands = 1 << 0 | 1 << 6 | 1 << Native950PofFarmhands.CALLIA; Native950PofState.save(r.player, s);
        r.clearOut();
        r.object(gate, 2); r.run(4);
        Object[] a = r.script(359);
        require(a != null && (Integer) a[14] == 2 && (Integer) a[1] == 851, "Check farmhands opens the Farmhands tab of pen 851");
        require(r.player.getVarsManager().getBitValue(43310) == 1 && r.player.getVarsManager().getBitValue(43316) == 1
                && r.player.getVarsManager().getBitValue(43318) == 1 && r.player.getVarsManager().getBitValue(43311) == 0, "hired flags 43310+key-1 for Thing, Karen, Callia");
        r.button(90, 163, 0, -1, 2); r.run(1);
        require(s.hands[0][0] == 1 && r.player.getVarsManager().getBitValue(43252) == 1, "pool card op 2 (Assign) puts Thing in slot 1 of pen 851 (varbit 43252)");
        r.button(90, 163, Native950PofFarmhands.CALLIA, -1, 2); r.run(1);
        require(Native950PofFarmhands.where(s, Native950PofFarmhands.CALLIA) == null, "Callia can't work in a small pen");
        r.button(90, 163, 6, -1, 1); r.button(90, 175, -1, -1, 1); r.run(1);
        require(s.hands[0][1] == 7 && r.player.getVarsManager().getBitValue(43253) == 7, "select Karen + Add assigns her to slot 2");
        r.button(90, 177, 0, -1, 2); r.run(1);
        require(s.hands[0][0] == 0 && s.hands[0][1] == 7, "this-pen card op 2 (Unassign) removes Thing");
        require(Native950PofFarmhands.sitter(s, 0) == 6, "Karen now babysits the pen");
        r.closeModal(); r.run(1);
    }

    /** A version-1 farm (pass 1) keeps its babysitter and gets its hired Callia a breeding-pen slot. */
    static void saveMigration() {
        Native950PofState s = new Native950PofState();
        s.farmhands = 1 | 1 << Native950PofFarmhands.CALLIA; s.hands[2][0] = 0; s.hands[0][0] = 1;
        int extension=14;for(Native950PofState.Pen pen:s.pens)extension+=pen.cowMuck.length;
        byte[] current=s.encode(),v3=java.util.Arrays.copyOf(current,current.length-extension);v3[0]=3;
        byte[] v2 = java.util.Arrays.copyOf(v3, v3.length - 5); v2[0] = 2;
        byte[] v1 = java.util.Arrays.copyOf(v2, v2.length - 2 * Native950PofData.PENS); v1[0] = 1;
        try {
            Native950PofState back = Native950PofState.decode(v1);
            require(back.hands[0][0] == 1 && Native950PofFarmhands.calliaWorking(back), "v1 save: babysitter kept, Callia assigned to the breeding pen");
            Native950PofState again = Native950PofState.decode(back.encode());
            require(again.hands[Native950PofData.BREEDING_PEN][0] == Native950PofFarmhands.CALLIA + 1 && Native950PofState.decode(v2).hands[0][0] == 1, "v2 round trip");
        } catch (java.io.IOException e) { throw new IllegalStateException(e); }
    }

    // ------------------------------------------------------------------ Farming Guild: requests rotation, reputation, HUD, hand-ins

    /** Every row of the wiki's rendered Farming requests/Future table (366 requests from RuneDate 8974) matches the port. */
    static void rotation() throws Exception {
        java.util.List<String> rows = java.nio.file.Files.readAllLines(java.nio.file.Paths.get("notes/pof/farming-requests-future-wiki.tsv"), StandardCharsets.UTF_8);
        int n = 0;
        for (String row : rows) {
            if (row.startsWith("#") || row.trim().isEmpty()) continue;
            String[] c = row.split("\t");
            int date = Integer.parseInt(c[0]), d = c[1].equals("Easy") ? 0 : c[1].equals("Medium") ? 1 : 2;
            Native950PofRequests.Request q = Native950PofRequests.request(d, date);
            require(q.date == date, "issued date " + date);
            require(q.npc.equals(c[2]), date + " " + c[1] + " requester " + q.npc + " vs wiki " + c[2]);
            require((q.item1Name + " x " + q.item1Amount).equals(c[4]), date + " item 1 " + q.item1Name + " vs " + c[4]);
            require(d == 0 ? c[5].equals("N/A") : (q.item2Name + " x " + q.item2Amount).equals(c[5]), date + " item 2 " + q.item2Name + " vs " + c[5]);
            require(Native950PofData.species(q.species).name.equalsIgnoreCase(c[6]), date + " animal " + q.species + " vs " + c[6]);
            if (d > 0) require(q.animalText().equals(c[7]), date + " breeds " + q.animalText() + " vs " + c[7]);
            require(c[3].replaceAll("\\s+", " ").equals(q.rewardName() + " x " + q.rewardAmount), date + " reward " + c[3] + " vs " + q.rewardName() + " x " + q.rewardAmount);
            n++;
        }
        require(n == 366, "366 wiki rows compared: " + n);
        require(Native950PofRequests.runeDate(java.time.ZonedDateTime.of(2026, 9, 28, 12, 0, 0, 0, java.time.ZoneOffset.UTC).toInstant().toEpochMilli()) == 8979, "28 Sep 2026 = RuneDate 8979");
        require(Native950PofRequests.issued(1, 8979) == 8979 && Native950PofRequests.issued(2, 8979) == 8974, "medium/hard issue dates");
    }

    static void guildRules() {
        Native950PofGuild.verify();
        require(Native950PofGuild.rankOf(0) == 0 && Native950PofGuild.rankOf(39_999) == 0 && Native950PofGuild.rankOf(40_000) == 1
                && Native950PofGuild.rankOf(25_000_000) == 7, "rank thresholds (tenths of reputation, enum 15779)");
        require(Native950PofGuild.quotaMultiplier(Native950PofGuild.EXPERT, 1) == 2 && Native950PofGuild.quotaMultiplier(Native950PofGuild.EXPERT, 2) == 1
                && Native950PofGuild.quotaMultiplier(Native950PofGuild.MASTER, 2) == 2 && Native950PofGuild.quotaMultiplier(Native950PofGuild.SENIOR, 3) == 2, "buyer quotas double by rank");
        require(Native950PofGuild.salePercent(Native950PofGuild.COMPETENT, true) == 10 && Native950PofGuild.salePercent(Native950PofGuild.COMPETENT, false) == 0
                && Native950PofGuild.salePercent(Native950PofGuild.GRANDMASTER, true) == 20, "sale bonuses");
        Native950PofGuild.State st = new Native950PofGuild.State(); st.tenths = 123_456; st.done[2] = 8974; st.completed[1] = 3; st.primerUntil = 99;
        try {
            Native950PofGuild.State back = Native950PofGuild.State.decode(st.encode());
            require(back.tenths == 123_456 && back.done[2] == 8974 && back.completed[1] == 3 && back.primerUntil == 99, "guild state round trip");
        } catch (java.io.IOException e) { throw new IllegalStateException(e); }
        require(!Native950PofGuild.validSaved(new byte[]{9}), "a corrupt guild field is refused");
    }

    static void guild(Rig r) {
        WorldObject gate = object(112299, 2646, 3342);
        r.approach(gate);
        Native950PofState s = Native950PofState.of(r.player);
        Native950PofGuild.forget(r.player);
        Native950PofGuild.State g = Native950PofGuild.of(r.player);
        g.tenths = 0; java.util.Arrays.fill(g.done, 0); Native950PofGuild.save(r.player, g);
        // The HUD (598 in 1477:639) at Manor Farm once the tutorial is done, with varp 9019.
        r.clearOut();
        Native950Pof.refresh(r.player); r.run(1);
        require(r.player.getInterfaceManager().getInterfaceParentId(Native950PofGuild.HUD) == (1477 << 16 | 639), "reputation HUD 598 mounted in 1477:639");
        require(r.varp(Native950PofGuild.VARP_REPUTATION, 0), "varp 9019 = 0 reputation");
        // Gathering from a POF animal: 0.1 reputation per 2 XP.
        Animal doe = animal(Native950PofData.BREED_COMMON_RABBIT, true, Native950PofData.ADULT); doe.claimed = Native950PofData.ADOLESCENT; doe.nextFeed = Native950Pof.now() + 3_600_000L;
        s.pens[0].animals.clear(); s.pens[0].animals.add(doe); Native950PofState.save(r.player, s);
        double xp = r.xp(Skills.FARMING);
        Native950Pof.gather(r.player, s, 0, doe);
        double gained = r.xp(Skills.FARMING) - xp;
        require(Math.abs(g.tenths - Math.round(gained / 2)) <= 1 && g.tenths > 0, "gather reputation: " + g.tenths + " tenths for " + gained + " XP");
        // Farming patch XP through the reputation rules (family/kind/crop).
        int before = g.tenths;
        Native950PofGuild.farming(r.player, Native950FarmingPatches.ALLOTMENT, 0, 8, null, 0);
        require(g.tenths - before == 8, "planting an allotment: 0.1 per XP");
        before = g.tenths;
        Native950PofGuild.farming(r.player, Native950FarmingPatches.ELDER, 0, 100, null, 0);
        require(g.tenths - before == 50, "planting an elder tree: 0.1 per 2 XP");
        before = g.tenths;
        Native950PofGuild.farming(r.player, Native950FarmingPatches.ALLOTMENT, 2, 50, null, 0);
        Native950PofGuild.farming(r.player, Native950FarmingPatches.MONEY, 0, 50, null, 0);
        require(g.tenths == before, "raking/compost and special patches give none");
        // Practiced Farmer doubles limpwurt roots (one pick of 3 roots = 120 XP, the plot already emptied).
        for (int i = 0; i < 28; i++) r.player.getInventory().items.set(i, null);
        Native950Farming.Crop limp = Native950Farming.crop(5100);
        Native950PofGuild.farming(r.player, Native950FarmingPatches.FLOWER, 1, limp.harvestXp, null, 0);
        require(r.player.getInventory().getNumberOf(225) + r.player.getInventory().getNumberOf(226) == 0, "no extra roots below Practiced Farmer");
        g.tenths = 100_000; Native950PofGuild.save(r.player, g);
        Native950PofGuild.farming(r.player, Native950FarmingPatches.FLOWER, 1, limp.harvestXp, null, 0);
        require(r.player.getInventory().getNumberOf(225) + r.player.getInventory().getNumberOf(226) == 3, "Practiced Farmer: 3 extra limpwurt roots");
        Native950PofGuild.farming(r.player, Native950FarmingPatches.FLOWER, 1, Native950Farming.crop(5096).harvestXp, null, 0);
        require(r.player.getInventory().getNumberOf(225) + r.player.getInventory().getNumberOf(226) == 3, "marigolds are not doubled");
        for (int i = 0; i < 28; i++) r.player.getInventory().items.set(i, null);
        g.tenths = 0; Native950PofGuild.save(r.player, g); before = 0;
        // The requests screen (598:20 -> 632): texts and script 3597 with the requester chatheads.
        long now = Native950Pof.now();
        int today = Native950PofRequests.runeDate(now);
        Native950PofRequests.Request easy = Native950PofRequests.request(0, today);
        r.clearOut();
        r.button(Native950PofGuild.HUD, 20, -1, -1, 1); r.run(1);
        require(r.player.getInterfaceManager().getInterfaceParentId(Native950PofGuild.REQUESTS) == (1477 << 16 | 736), "632 opened in the central slot");
        Object[] a = r.script(Native950PofGuild.SCRIPT_REQUESTS);
        require(a != null && (Integer) a[0] == easy.head, "3597 draws today's easy requester head " + easy.head);
        require(r.text(Native950PofGuild.REQUESTS, 14, easy.npc), "632:14 names the easy requester " + easy.npc);
        r.closeModal(); r.run(1);
        require(r.player.getInterfaceManager().getInterfaceParentId(Native950PofGuild.REQUESTS) != (1477 << 16 | 736), "632 closes on the close request");
        // Hand in today's easy request: its seeds, a checked animal of the species; rep +2,750, date varbit, reward.
        for (int i = 0; i < 28; i++) r.player.getInventory().items.set(i, null);
        r.player.getInventory().items.set(0, new Item(easy.item1, easy.item1Amount));
        Native950PofData.Breed pick = null;
        for (Native950PofData.Breed b : Native950PofData.BREEDS) if (b.def().id == easy.species && b.index != Native950PofData.BREED_TUTORIAL_RABBIT) { pick = b; break; }
        Animal handed = animal(pick.index, true, Native950PofData.ADULT);
        r.player.getInventory().items.set(1, Native950PofItems.item(handed)); r.player.getInventory().refresh(); r.run(1);
        before = g.tenths;
        NPC easyNpc = NPC.createNative950(Native950PofGuild.REQUESTERS[0], new WorldTile(2644, 3348, 0), 1);
        Native950Pof.interactNpc(r.player, easyNpc, 3); r.run(1);
        require(g.tenths - before == 27_500 && g.done[0] == today && r.player.getVarsManager().getBitValue(45417) == today, "easy hand-in: +2,750 reputation, varbit 45417 = today");
        require(r.player.getInventory().getNumberOf(easy.item1) == 0 && Native950PofItems.animal(r.player.getInventory().getItem(1)) == null, "the seeds and the animal were taken");
        int note = com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(easy.rewardItem).getCertId();
        require(r.player.getInventory().getNumberOf(easy.rewardItem) + (note > 0 ? r.player.getInventory().getNumberOf(note) : 0) >= easy.rewardAmount, "the requester's reward " + easy.rewardItem);
        Native950Pof.interactNpc(r.player, easyNpc, 3); r.run(1);
        require(g.completed[0] == 1, "a second hand-in the same day is refused");
        // Hard requests need Practiced Farmer (10,000 reputation).
        NPC hardNpc = NPC.createNative950(Native950PofGuild.REQUESTERS[2], new WorldTile(2649, 3350, 0), 1);
        g.tenths = 20_000; Native950PofGuild.save(r.player, g);
        Native950Pof.interactNpc(r.player, hardNpc, 3); r.run(1);
        require(g.completed[2] == 0, "no hard hand-in below Practiced Farmer");
        // Rank rewards reach the farm: Expert doubles the small buyer's quota.
        g.tenths = 750_000; Native950PofGuild.save(r.player, g);
        s.buyerSpecies[0] = 0; Native950PofState.save(r.player, s);
        Native950Pof.farm(r.player);
        require(s.guildRank == Native950PofGuild.EXPERT && s.buyerLeft[0] == 24, "Expert Farmer: the small buyer buys 24: " + s.buyerLeft[0]);
        // Boons ("Open"): a small boon is 1,000 reputation.
        before = g.tenths;
        r.player.getInventory().items.set(5, new Item(48713, 1)); r.player.getInventory().refresh(); r.run(1);
        int boonsBeforeOpen = r.player.getInventory().getNumberOf(48713); // SKILLS15 coordinator-triage: the day's request reward may itself be a small boon (the wiki rotation: Farmer Fromund / Tool leprechaun hand out 48713), so only the opened one is counted - the old "== 0" pin passed on 4 Oct and failed on 5 Oct with identical classes
        Native950Pof.item(r.player, 5, 48713, "Open"); r.run(1); // the rig's item catalogue is empty: the backpack route is pass 1's (beans), the handler is called here
        require(g.tenths - before == 10_000 && r.player.getInventory().getNumberOf(48713) == boonsBeforeOpen - 1, "the small boon gives 1,000 reputation and is consumed: +" + (g.tenths - before) + " tenths, " + r.player.getInventory().getNumberOf(48713) + " boon(s) left of " + boonsBeforeOpen);
        // Leaving Manor Farm takes the HUD away.
        r.stand(2700, 3400, 0); Native950Pof.refresh(r.player); r.run(1);
        require(r.player.getInterfaceManager().getInterfaceParentId(Native950PofGuild.HUD) != (1477 << 16 | 639), "the HUD closes away from the farm");
        g.tenths = 0; Native950PofGuild.save(r.player, g);
    }

    /** Totem perks: tiers from totem pens and the breeding log; the farm-owned effects (Rep-tile, Nigel's Gift, Uncapped Potential). */
    static void perks(Rig r) {
        Native950PofState s = Native950PofState.of(r.player);
        for (Native950PofState.Pen pen : s.pens) { pen.animals.clear(); pen.totem = false; }
        s.builtMask |= 1 | 1 << 1 | 1 << 4 | 1 << 5;
        java.util.Arrays.fill(s.bredLog, 0L);
        require(Native950PofPerks.tier(s, Native950PofPerks.Perk.LIKE_RABBITS) == 0, "no perk without an elder in a totem pen");
        Animal elder = animal(Native950PofData.BREED_COMMON_RABBIT, true, Native950PofData.ELDER);
        s.pens[0].animals.add(elder); s.pens[0].totem = true;
        require(Native950PofPerks.tier(s, Native950PofPerks.Perk.LIKE_RABBITS) == 1, "one totem pen: tier 1");
        s.pens[1].animals.add(animal(Native950PofData.BREED_COMMON_RABBIT, false, Native950PofData.ELDER)); s.pens[1].totem = true;
        require(Native950PofPerks.tier(s, Native950PofPerks.Perk.LIKE_RABBITS) == 2, "two totem pens: tier 2");
        // A completed breeding log gives tier 1 with no animal at all (yaks: Fremennik and spirit).
        require(Native950PofPerks.tier(s, Native950PofPerks.Perk.NIGELS_GIFT) == 0, "no yak perk yet");
        s.markBred(45); s.markBred(46);
        require(Native950PofPerks.tier(s, Native950PofPerks.Perk.NIGELS_GIFT) == 0, "Ordinary yaks alone do not complete the native log");s.markShiny(Native950PofData.YAK);
        require(Native950PofPerks.tier(s, Native950PofPerks.Perk.NIGELS_GIFT) == 1, "a complete yak breeding log gives Nigel's Gift tier 1");
        // Gendered perks: an elder hen gives Headless Chicken, not As the Rooster Crows.
        s.pens[0].animals.clear(); s.pens[0].animals.add(animal(4, true, Native950PofData.ELDER));
        require(Native950PofPerks.tier(s, Native950PofPerks.Perk.HEADLESS_CHICKEN) == 1 && Native950PofPerks.tier(s, Native950PofPerks.Perk.ROOSTER_CROWS) == 0, "hen perk only");
        Native950PofState.save(r.player, s);
        // Nigel's Gift: a check-health award rolls the clue scroll (random pinned to hit).
        java.util.Random hit = new java.util.Random() { @Override public int nextInt(int n) { return 0; } };
        Native950PofPerks.random = hit;
        for (int i = 0; i < 28; i++) r.player.getInventory().items.set(i, null);
        Native950Farming.Crop tree = null;
        for (Native950Farming.Crop c : Native950Farming.crops()) if (c.type == Native950FarmingPatches.TREE && c.checkXp > 0) { tree = c; break; }
        Native950PofGuild.farming(r.player, Native950FarmingPatches.TREE, 1, tree.checkXp, tree, 0);
        require(r.player.getInventory().getNumberOf(42006) == 1, "Nigel's Gift gave a sealed clue scroll on a health check");
        // Uncapped Potential via a complete zygomite log: an extra mushroom on a mushroom pick.
        for (int b = 36; b <= 39; b++) s.markBred(b);s.markShiny(Native950PofData.ZYGOMITE);
        Native950Farming.Crop shroom = null;
        for (Native950Farming.Crop c : Native950Farming.crops()) if (c.type == Native950FarmingPatches.MUSHROOM) { shroom = c; break; }
        Native950PofGuild.farming(r.player, Native950FarmingPatches.MUSHROOM, 1, shroom.harvestXp, shroom, 0);
        require(r.player.getInventory().getNumberOf(shroom.produce) == 1, "Uncapped Potential gave an extra " + shroom.produce);
        Native950PofPerks.random = new java.util.Random();
        // Have Ewe (an elder ewe in a totem pen): one extra wool per shear; Living Mountain via a complete scimitops log.
        s.builtMask |= 1 << 2; s.pens[2].totem = true; s.pens[2].animals.add(animal(17, true, Native950PofData.ELDER));
        for (int i = 0; i < 28; i++) r.player.getInventory().items.set(i, null);
        Native950PofPerks.haveEwe(r.player);
        require(r.player.getInventory().getNumberOf(1737) == 1, "Have Ewe tier 1: one extra wool");
        require(Native950PofPerks.livingMountain(r.player) == 0, "no Living Mountain yet");
        for (Native950PofData.Breed b : Native950PofData.BREEDS) if (b.def().id == Native950PofData.SCIMITOPS) s.markBred(b.index);s.markShiny(Native950PofData.SCIMITOPS);
        require(Native950PofPerks.livingMountain(r.player) == 1, "a complete scimitops log: Living Mountain +1% geodes");
        s.pens[2].animals.clear(); s.pens[2].totem = false;
        // Rep-tile: an elder pavosaurus rex in a totem pen (Anachronia large pen) raises reputation gains by 5%.
        Native950PofGuild.State g = Native950PofGuild.of(r.player);
        g.tenths = 0; Native950PofGuild.save(r.player, g);
        s.builtMask |= 1 << 9; s.pens[9].totem = true;
        Native950PofData.Breed rex = null;
        for (Native950PofData.Breed b : Native950PofData.BREEDS) if (b.def().id == Native950PofData.PAVOSAURUS) { rex = b; break; }
        s.pens[9].animals.add(animal(rex.index, true, Native950PofData.ELDER));
        Native950PofGuild.addReputation(r.player, 1000);
        require(g.tenths == 10_500, "Rep-tile tier 1: 1,000 reputation becomes 1,050: " + g.tenths);
        g.tenths = 0; Native950PofGuild.save(r.player, g);
        for (Native950PofState.Pen pen : s.pens) { pen.animals.clear(); pen.totem = false; }
        java.util.Arrays.fill(s.bredLog, 0L); Native950PofState.save(r.player, s);
    }

    /** The Anachronia storm barn: deeds from the ranch market, built from camp materials, then the shared barn. */
    static void rootBarn(Rig r) {
        WorldObject barn = object(Native950Pof.ROOT_BARN_LOC, 5195, 2373);
        r.approach(barn);
        Native950PofState s = Native950PofState.of(r.player);
        s.unlocks &= ~(Native950PofState.U_ROOT_BARN | Native950PofState.U_ROOT_BARN_BUILT); s.unlocks |= Native950PofState.U_BARN;
        s.beans = 10_000; java.util.Arrays.fill(s.camp, 0); Native950PofState.save(r.player, s);
        String msg = null;
        for (Native950PofMarket.Entry e : Native950PofRanch.upgrades()) if (e.label.equals("Anachronia storm barn deeds")) msg = Native950PofMarket.buy(r.player, s, e);
        require(msg != null && msg.startsWith("You buy") && s.has(Native950PofState.U_ROOT_BARN) && s.beans == 2_500, "Anachronia storm barn deeds for 7,500 beans: " + msg);
        double con = r.xp(Skills.CONSTRUCTION);
        r.object(barn, 2); r.run(4);
        require(!s.has(Native950PofState.U_ROOT_BARN_BUILT), "no camp materials, no barn");
        s.camp[0] = 15_000; s.camp[2] = 15_000; s.camp[3] = 16_000; Native950PofState.save(r.player, s);
        r.object(barn, 2); r.run(4);
        require(s.has(Native950PofState.U_ROOT_BARN_BUILT) && s.camp[0] == 0 && s.camp[3] == 1_000 && Math.abs(r.xp(Skills.CONSTRUCTION) - con - 5600) < 1e-6,
                "built from 15,000 wood, leaves and hides for 5,600 Construction XP");
        Native950Pof.refresh(r.player);
        require(r.player.getVarsManager().getBitValue(Native950Pof.ROOT_BARN_VARBIT) == 2, "varbit 47446 shows the built barn");
        s.unlocks |= Native950Pof.U_BARN_BUILT; Native950PofState.save(r.player, s);
        // Store opens the storm barn screen (interface 41): inventory 859 with obj vars and the grid script 9234.
        for (int i = 0; i < 28; i++) r.player.getInventory().items.set(i, null);
        r.player.getInventory().items.set(3, Native950PofItems.item(animal(Native950PofData.BREED_COMMON_RABBIT, true, Native950PofData.ADULT)));
        r.player.getInventory().items.set(4, Native950PofItems.item(animal(Native950PofData.BREED_COMMON_RABBIT, false, Native950PofData.CHILD))); r.player.getInventory().refresh(); r.run(1);
        s.barn.clear(); Native950PofState.save(r.player, s);
        r.clearOut();
        r.object(barn, 1); r.run(2);
        require(Native950PofUi.barnOpen(r.player), "Store opens the storm barn screen (interface 41 in 1477:736)");
        Object[] grid = r.script(Native950PofUi.SCRIPT_GRID);
        require(grid != null && (Integer) grid[1] == (41 << 16 | 10) && (Integer) grid[3] == 859 && "Check".equals(grid[8]), "grid script 9234 on 41:10 for inventory 859");
        require(r.inventory(859) != null, "the barn inventory 859 was sent");
        r.button(41, 2, -1, -1, 1); r.run(1);
        require(s.barn.size() == 2 && r.player.getInventory().getFreeSlots() == 28, "Store all moves both checked animals into the barn");
        byte[] inv = r.inventory(859);
        require(inv != null && u16(inv, 3) == 2 && inv[2] == 2, "the barn inventory is re-sent with its two animals and obj vars");
        // Checking a barn animal opens Animal Info on inventory 859; its Remove takes it to the backpack.
        r.clearOut();
        r.button(41, 10, 1, -1, 1); r.run(1);
        Object[] info = r.script(359);
        require(info != null && (Integer) info[1] == 859 && (Integer) info[2] == 1 && (Integer) info[0] == 1, "barn animal 1 in Animal Info (inventory 859, no tabs)");
        r.button(90, 76, -1, -1, 1); r.run(1);
        require(s.barn.size() == 1 && r.player.getInventory().getFreeSlots() == 27, "Remove takes the barn animal to the backpack");
        r.closeModal(); r.run(1);
        r.object(barn, 1); r.run(2);
        r.button(41, 1, -1, -1, 1); r.run(1);
        require(s.barn.isEmpty() && r.player.getInventory().getFreeSlots() == 26, "Take all empties the barn into the backpack");
        r.closeModal(); r.run(1);
        require(!Native950PofUi.barnOpen(r.player), "the barn screen closes");
        for (int i = 0; i < 28; i++) r.player.getInventory().items.set(i, null);
    }

    /** Ever So Clever, the Farmers' Market misc rewards and the Anachronia Dinosaur Farm teleport. */
    static void misc(Rig r) {
        WorldObject gate = object(112299, 2646, 3342);
        r.approach(gate);
        Native950PofState s = Native950PofState.of(r.player);
        s.unlocks &= ~Native950PofState.U_EVER_SO_CLEVER; s.beans = 30_000; Native950PofState.save(r.player, s);
        for (int i = 0; i < 28; i++) r.player.getInventory().items.set(i, null);
        require(Native950PofData.NAMES == 32 && "Trevor".equals(Native950PofObjVars.name(trevor(false))), "male zygomite name 30 is Trevor (name enum 14328)");
        String msg = null;
        for (Native950PofMarket.Entry e : Native950PofMarket.misc()) if (e.label.startsWith("Trevor")) msg = Native950PofMarket.buy(r.player, s, e);
        require(msg != null && !msg.startsWith("You buy"), "Trevor needs Ever So Clever: " + msg);
        Animal wrong = trevor(false); wrong.traits[0] = wrong.traits[1] = wrong.traits[2] = 0;
        r.player.getInventory().items.set(0, Native950PofItems.item(wrong));
        r.player.getInventory().items.set(1, Native950PofItems.item(trevor(true))); r.player.getInventory().refresh(); r.run(1);
        NPC granny = NPC.createNative950(Native950PofData.GRANNY, new WorldTile(2646, 3357, 0), 1);
        Native950Pof.interactNpc(r.player, granny, 1); r.run(1);
        require(s.has(Native950PofState.U_EVER_SO_CLEVER) && r.player.getInventory().getItem(1) == null && r.player.getInventory().getItem(0) != null,
                "Granny takes the magical zygomite called Trevor with Loyal (and not the one without)");
        r.player.getDialogueManager().finishDialogue();
        for (Native950PofMarket.Entry e : Native950PofMarket.misc()) if (e.label.startsWith("Trevor")) msg = Native950PofMarket.buy(r.player, s, e);
        require(msg.startsWith("You buy") && r.player.getInventory().getNumberOf(44041) == 1, "Trevor the magical zygomite bought: " + msg);
        for (Native950PofMarket.Entry e : Native950PofMarket.misc()) if (e.label.equals("Seedicide")) msg = Native950PofMarket.buy(r.player, s, e);
        require(msg.startsWith("You buy") && r.player.getInventory().getNumberOf(Native950DropCleaners.SEEDICIDE) == 1, "seedicide bought: " + msg);
        for (Native950PofMarket.Entry e : Native950PofMarket.misc()) if (e.label.equals("Seedicide")) msg = Native950PofMarket.buy(r.player, s, e);
        require(!msg.startsWith("You buy"), "only one seedicide");
        for (Native950PofMarket.Entry e : Native950PofMarket.misc()) if (e.label.startsWith("Anachronia Dinosaur Farm teleport")) msg = Native950PofMarket.buy(r.player, s, e);
        require(r.player.getInventory().getNumberOf(Native950PofMarket.DINO_FARM_TELEPORT) == 1, "dinosaur farm teleport bought: " + msg);
        int slot = r.player.getInventory().items.lookupSlot(Native950PofMarket.DINO_FARM_TELEPORT);
        Native950Pof.item(r.player, slot, Native950PofMarket.DINO_FARM_TELEPORT, "Read"); r.run(3);
        require(Native950Pof.atRanch(r.player) && r.player.getInventory().getNumberOf(Native950PofMarket.DINO_FARM_TELEPORT) == 0, "the teleport lands at the ranch: " + r.player);
        for (int i = 0; i < 28; i++) r.player.getInventory().items.set(i, null);
    }
    static Animal trevor(boolean loyal) {
        Animal a = animal(36, false, Native950PofData.ADULT);
        a.shiny = true; a.name = Native950PofData.TREVOR_NAME;
        if (loyal) a.traits[1] = Native950PofData.traitId("Loyal");
        return a;
    }

    /** Apprentice Farmer's unchecked-animal chance and the Araxxi Araxyte spider egg eligibility. */
    static void drops(Rig r) {
        final int[] bound = {0};
        Native950PofDrops.random = new java.util.Random() { @Override public int nextInt(int n) { bound[0] = n; return 1; } };
        NPC rabbit = NPC.createNative950(firstNpcNamed("Rabbit"), new WorldTile(2700, 3400, 0), 1);
        Native950PofGuild.State g = Native950PofGuild.of(r.player);
        g.tenths = 0; Native950PofGuild.save(r.player, g);
        Native950PofDrops.roll(rabbit, r.player);
        int base = bound[0];
        g.tenths = 40_000; Native950PofGuild.save(r.player, g);
        Native950PofDrops.roll(rabbit, r.player);
        require(base == Native950PofDrops.combatDenominator("Rabbit") && bound[0] == Math.round(base / 1.1), "Apprentice Farmer: rabbit drop 1/" + base + " -> 1/" + bound[0]);
        g.tenths = 0; Native950PofGuild.save(r.player, g);
        Native950PofDrops.random = new java.util.Random();
        Native950PofState s = Native950PofState.of(r.player);
        for (Native950PofState.Pen pen : s.pens) { pen.animals.clear(); pen.totem = false; }
        require(!Native950PofDrops.araxyteEgg(r.player), "no Araxyte egg without the spider perk");
        s.builtMask |= 1 << 2; s.pens[2].totem = true; s.pens[2].animals.add(animal(29, true, Native950PofData.ELDER));
        require(Native950PofDrops.araxyteEgg(r.player), "an elder spider in a totem pen makes Araxxi drop Araxyte spider eggs");
        s.pens[2].animals.clear(); s.pens[2].totem = false; Native950PofState.save(r.player, s);
    }
    static int firstNpcNamed(String name) {
        for (int id = 0; id < 40000; id++) try { if (name.equals(NPCDefinitions.getNPCDefinitions(id).name) && Native950PofDrops.combatDenominator(name) > 0) return id; } catch (RuntimeException skip) { }
        throw new IllegalStateException("No NPC named " + name);
    }

    // ------------------------------------------------------------------ bank chest / deposit box, mystical trees

    static void bankChest(Rig r) {
        WorldObject chest = object(Native950PofData.BANK_CHEST_LOC, 2652, 3351);
        r.approach(chest);
        Native950PofState s = Native950PofState.of(r.player);
        s.unlocks &= ~Native950PofState.U_BANK_CHEST; Native950PofState.save(r.player, s);
        for (int i = 0; i < 28; i++) r.player.getInventory().items.set(i, null);
        r.player.getInventory().items.set(0, new Item(1965, 1)); r.player.getInventory().items.set(1, new Item(1511, 1)); r.player.getInventory().refresh(); r.run(1);
        r.object(chest, 2); r.run(4);
        require(r.player.getInventory().getFreeSlots() == 28 && r.player.getBank().getItem(1965) != null && r.player.getBank().getItem(1511) != null,
                "the deposit box's Deposit-All banks the backpack");
        require(!r.bankOpen(), "the deposit box does not open the bank");
        s.unlocks |= Native950PofState.U_BANK_CHEST; Native950PofState.save(r.player, s);
        Native950Pof.refresh(r.player);
        require(r.player.getVarsManager().getBitValue(Native950PofData.BANK_CHEST_VARBIT) == 1, "varbit 41690 shows the bank chest (112369)");
        r.object(chest, 2); r.run(4);
        require(r.bankOpen(), "the bought chest's Use opens the bank");
        r.closeBank(); r.run(2);
    }

    static void trees(Rig r) {
        WorldObject manor = object(Native950PofTravel.MANOR_TREE, 2653, 3364, 1);
        r.approach(manor);
        r.object(manor, 1); r.run(3);
        require(r.player.getX() >= 5230 && r.player.getX() <= 5256 && r.player.getY() >= 2320 && r.player.getY() <= 2345 && r.player.getPlane() == 0,
                "the Manor Farm mystical tree lands beside the ranch's tree: " + r.player);
        WorldObject ranch = object(Native950PofTravel.RANCH_TREE, 5243, 2332, 0);
        r.stand(5237, 2330, 0); // the shore beside the ranch tree: the click walks to the approach tile first
        r.object(ranch, 2); r.run(8);
        require(Math.abs(r.player.getX() - 5295) <= 8 && Math.abs(r.player.getY() - 2303) <= 8, "Teleport to Bill lands at the mainland tree: " + r.player);
        WorldObject mainland = object(Native950PofTravel.MAINLAND_TREE, 5295, 2303, 0);
        r.object(mainland, 2); r.run(8);
        require(Math.abs(r.player.getX() - 5243) <= 8 && Math.abs(r.player.getY() - 2332) <= 8, "Teleport to Ben returns to the ranch: " + r.player);
        r.stand(5237, 2330, 0);
        r.object(ranch, 1); r.run(8);
        require(Math.abs(r.player.getX() - 2653) <= 8 && Math.abs(r.player.getY() - 3364) <= 8 && r.player.getPlane() == 1, "the ranch tree's Teleport returns to the manor: " + r.player);
    }

    // ------------------------------------------------------------------ helpers

    static int u16(byte[] b, int at) { return (b[at] & 255) << 8 | (b[at + 1] & 255); }
    static int u24(byte[] b, int at) { return (b[at] & 255) << 16 | (b[at + 1] & 255) << 8 | (b[at + 2] & 255); }
    static int i32(byte[] b, int at) { return (b[at] & 255) << 24 | (b[at + 1] & 255) << 16 | (b[at + 2] & 255) << 8 | (b[at + 3] & 255); }

    static WorldObject object(int id, int x, int y) { return object(id, x, y, 0); }
    static WorldObject object(int id, int x, int y, int plane) {
        WorldTile tile = new WorldTile(x, y, plane); World.getRegion(tile.getRegionId(), true);
        WorldObject o = World.getObjectWithSlot(tile, 2);
        require(o != null && o.getId() == id, "Manor Farm map loc " + id + " at " + tile + " (found " + (o == null ? "none" : o.getId()) + ")");
        return o;
    }

    /** One captured server frame. */
    static final class Frame { final ServerPacket kind; final byte[] body; Frame(ServerPacket k, byte[] b) { kind = k; body = b; } }

    /** Encrypted native client + transport around a real Native950Interactions, capturing every frame's payload. */
    static final class Rig implements AutoCloseable {
        final int[] incoming = {9, 5, 0, 2}, outgoing = {59, 55, 50, 52};
        final Native950Isaac clientCipher = new Native950Isaac(incoming), cipher = new Native950Isaac(outgoing);
        final Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(incoming), new Native950Isaac(outgoing), Thread.currentThread());
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final List<Frame> out = new ArrayList<>();
        final Player player; final Native950Interactions input;
        Rig() {
            player = Player.createNative950("pof-retail", new WorldTile(2646, 3350, 0), channel);
            player.setActive(true); player.setRunning(true); Native950World.installVarpSink(player);
            World.addNative950Player(player, 1); World.updateEntityRegion(player); player.loadMapRegions(); player.setClientHasLoadedMapRegion();
            Native950ItemCatalog catalog = new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
            Native950Content.BankUi bank = new Native950Content.BankUi(517, 201, 15, 317, 39, new int[11], new int[11], Collections.emptyList(), Collections.emptyList());
            input = new Native950Interactions(player, channel, new Native950Content(catalog, bank), null, null);
            for (int slot = 0; slot < 28; slot++) player.getInventory().items.set(slot, null);
            input.bootstrap(); drain(); out.clear();
        }
        void level(int skill, int level) { player.getSkills().setXpWithoutRefresh(skill, Skills.getXPForLevel(skill, level)); player.getSkills().setLevelWithoutRefresh(skill, level); }
        double xp(int skill) { return player.getSkills().getXp(skill); }
        void run(int count) { for (int i = 0; i < count; i++) { input.beginTick(); player.processEntity(); player.processEntityUpdate(); input.afterMovement(); channel.write(Native950Packets.tickEnd()); drain(); player.resetMasks(); } }
        void clearOut() { drain(); out.clear(); }
        void approach(WorldObject o) {
            input.walking(); player.resetWalkSteps(); player.unlock(); player.setNextWorldTile(null);
            for (int pass = 0; pass < 2; pass++)
            for (int r = 1; r <= 8; r++) for (int dx = -r; dx <= r; dx++) for (int dy = -r; dy <= r; dy++) {
                int x = o.getX() + dx, y = o.getY() + dy;
                if (!World.isFloorFree(o.getPlane(), x, y)) continue;
                int steps = RouteFinder.findRoute(0, x, y, o.getPlane(), 1, new ObjectStrategy(o), false);
                if (steps < 0 || RouteFinder.lastIsAlternative() || pass == 0 && steps != 0) continue;
                player.setLocation(new WorldTile(x, y, o.getPlane())); World.updateEntityRegion(player); player.loadMapRegions(); player.setClientHasLoadedMapRegion(); player.resetMasks(); run(2); return;
            }
            throw new IllegalStateException("No approach to " + o.getId());
        }
        void stand(int x, int y, int plane) {
            input.walking(); player.resetWalkSteps(); player.unlock(); player.setNextWorldTile(null);
            player.setLocation(new WorldTile(x, y, plane)); World.updateEntityRegion(player); player.loadMapRegions(); player.setClientHasLoadedMapRegion(); player.resetMasks(); run(2);
        }
        void object(WorldObject o, int option) {
            int[] opcodes = {34, 48, 24, 41, 73};
            ByteBuf b = Unpooled.buffer(10); b.writeByte((opcodes[option - 1] + clientCipher.getAsInt()) & 255);
            b.writeByte(o.getY() + 128); b.writeByte(o.getY() >>> 8); b.writeInt(o.getId()); b.writeByte(o.getX() >>> 8); b.writeByte(o.getX() + 128); b.writeByte(0); send(b);
        }
        void npc(NPC n, int option) {
            int[] opcodes = {60, 92, 27, 107, 13, 36};
            ByteBuf b = Unpooled.buffer(4); b.writeByte((opcodes[option - 1] + clientCipher.getAsInt()) & 255);
            b.writeByte(0); b.writeByte(n.getIndex() >>> 8); b.writeByte(n.getIndex() + 128); send(b);
        }
        /** IF_BUTTON op {@code option} on iface:component, slot (sub id) and item. */
        void button(int face, int component, int slot, int item, int option) {
            int[] opcodes = {18, 122, 89, 100, 81};
            int hash = face << 16 | component;
            ByteBuf b = Unpooled.buffer(10); b.writeByte((opcodes[option - 1] + clientCipher.getAsInt()) & 255); b.writeMedium(item);
            b.writeByte(hash >>> 16); b.writeByte(hash >>> 24); b.writeByte(hash); b.writeByte(hash >>> 8); b.writeShort(slot); send(b);
        }
        /** Backpack item option (1473:5). */
        void item(int slot, int id, int option) { button(1473, 5, slot, id, option); }
        void closeModal() { Native950PofUi.View v = Native950PofUi.view(player); if (v != null) v.openedAt -= 2_000_000_000L;
            if (player.getTemporaryAttributtes().get(Native950PofUi.BARN_KEY) != null) player.getTemporaryAttributtes().put(Native950PofUi.BARN_KEY, System.nanoTime() - 2_000_000_000L);
            if (player.getTemporaryAttributtes().get(Native950PofGuild.SCREEN_TIME) != null) player.getTemporaryAttributtes().put(Native950PofGuild.SCREEN_TIME, System.nanoTime() - 2_000_000_000L);
            ByteBuf b = Unpooled.buffer(1); b.writeByte((5 + clientCipher.getAsInt()) & 255); send(b); }
        void send(ByteBuf bytes) { channel.writeInbound(bytes); channel.runPendingTasks(); require(transport.drainActions(input::handle) == 1, "Encrypted click failed to reach the router"); }
        void drain() {
            channel.flush(); channel.runPendingTasks(); Object message;
            while ((message = channel.readOutbound()) != null) try {
                ByteBuf bytes = (ByteBuf) message;
                while (bytes.isReadable()) {
                    int opcode = (bytes.readUnsignedByte() - cipher.getAsInt()) & 255;
                    if (opcode >= 128) opcode = ((opcode - 128) << 8) | ((bytes.readUnsignedByte() - cipher.getAsInt()) & 255);
                    ServerPacket kind = null; for (ServerPacket row : ServerPacket.values()) if (row.opcode() == opcode) { kind = row; break; }
                    require(kind != null, "Unrecognized 950 opcode " + opcode);
                    int length = kind.size();
                    if (length == -1) length = bytes.readUnsignedByte(); else if (length == -2) length = bytes.readUnsignedShort();
                    byte[] body = new byte[length]; bytes.readBytes(body);
                    out.add(new Frame(kind, body));
                }
            } finally { ReferenceCountUtil.release(message); }
            channel.checkException();
        }
        /** True when an IF_OPENSUB for {@code iface} was sent (payload's LE low+128 interface field is decoded loosely). */
        boolean opened(int iface) { return player.getInterfaceManager().getInterfaceParentId(iface) == (1477 << 16 | 736); }
        /** True when a varp frame for (id, value) - exactly as the packet builder writes it - was sent since the last clear. */
        boolean varp(int id, int value) {
            Native950Packets.Packet want = Native950Packets.varp(id, value);
            for (Frame f : out) if (f.kind == want.type() && java.util.Arrays.equals(f.body, want.payload())) return true;
            return false;
        }
        /** True when IF_SETTEXT(face:component, text) was sent since the last clear. */
        boolean text(int face, int component, String text) {
            Native950Packets.Packet want = Native950Packets.interfaceText(face, component, text);
            for (Frame f : out) if (f.kind == want.type() && java.util.Arrays.equals(f.body, want.payload())) return true;
            return false;
        }
        /** The last UPDATE_INV_FULL payload for a container. */
        byte[] inventory(int container) {
            for (int i = out.size() - 1; i >= 0; i--) { Frame f = out.get(i); if (f.kind == ServerPacket.UPDATE_INV_FULL && u16(f.body, 0) == container) return f.body; }
            return null;
        }
        /** The last RUNCLIENTSCRIPT of {@code script}, decoded into its arguments in declaration order. */
        Object[] script(int script) {
            for (int i = out.size() - 1; i >= 0; i--) {
                Frame f = out.get(i);
                if (f.kind != ServerPacket.RUNCLIENTSCRIPT) continue;
                byte[] b = f.body;
                int end = 0; while (b[end] != 0) end++;
                String desc = new String(b, 0, end, StandardCharsets.ISO_8859_1);
                if (i32(b, b.length - 4) != script) continue;
                Object[] args = new Object[desc.length()];
                int at = end + 1;
                for (int k = desc.length() - 1; k >= 0; k--) {
                    if (desc.charAt(k) == 's') { int z = at; while (b[z] != 0) z++; args[k] = new String(b, at, z - at, StandardCharsets.ISO_8859_1); at = z + 1; }
                    else { args[k] = i32(b, at); at += 4; }
                }
                return args;
            }
            return null;
        }
        boolean bankOpen() {
            try { java.lang.reflect.Field f = Native950Interactions.class.getDeclaredField("bankOpen"); f.setAccessible(true); return f.getBoolean(input); }
            catch (ReflectiveOperationException ex) { throw new AssertionError(ex); }
        }
        void closeBank() { player.closeInterfaces(); closeModal(); }
        public void close() { input.close(); World.removeNative950Player(player); channel.finishAndReleaseAll(); }
    }
}
