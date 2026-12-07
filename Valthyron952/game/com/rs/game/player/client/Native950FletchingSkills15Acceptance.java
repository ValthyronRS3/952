package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;

import java.io.ByteArrayOutputStream;
import java.nio.file.Paths;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * SKILLS15 Fletching acceptance: real encrypted backpack input, the native 1370/1371 Make-X window, real ticks and decoded
 * PLAYER_INFO / MESSAGE_GAME frames. Checks the wiki/cache corrections of this pass:
 * <ol>
 *   <li>sequences proven by the cache's held items (stock+limbs 4436/38026, dragon crossbow 18807, acadia shortbow 38050,
 *       eternal magic stock 36442, opal tips 22778, pearl tips 4470, primal arrows 36441, crystal knife 25184, fenshell knife
 *       38225, unstable protean 35807);</li>
 *   <li>Black brutal 6.4 XP (wiki), Fletcher's outfit 6%, Amulet of Offerings 3%, Fletcher's Offerings 10% + sacrifice +
 *       charge, Fenshell knife 7% save message, Fletching cape extra bundle of headless arrows;</li>
 *   <li>Transcript:Fletching lines, the 'Flight' and 'Charge' backpack options opening Make-X, Blisterwood/Havensilver rows,
 *       black stone arrows locked until bought from the Daemonheim Rewards shop (350,000 tokens), unlock persisted.</li>
 * </ol>
 * Only master APIs are referenced directly (the new helper is reached by reflection), so the same class runs against
 * master's classes and resources as the negative control, where these checks fail.
 */
public final class Native950FletchingSkills15Acceptance {
    static int checks;
    static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); System.out.println("ok " + checks + " " + why); }

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> {
            Native950QuestTestFixture f = new Native950QuestTestFixture("fletch-s15", new WorldTile(3217, 3258, 0));
            try { run(f); } finally { f.close(); }
            return null;
        }).get(600, TimeUnit.SECONDS);
        System.out.println("PASS: SKILLS15 Fletching " + checks + " checks");
        System.exit(0);
    }

    // ------------------------------------------------------------------ helpers
    static Native950ProductionMenu menu(Native950QuestTestFixture f) throws Exception {
        java.lang.reflect.Field m = Native950Interactions.class.getDeclaredField("productionMenu"); m.setAccessible(true);
        return (Native950ProductionMenu) m.get(f.input);
    }
    static void reset(Native950QuestTestFixture f) throws Exception {
        menu(f).close(); f.player.getActionManager().forceStop(); f.player.unlock();
        f.clearInventory(); for (int s = 0; s < 19; s++) f.player.getEquipment().getItems().set(s, null);
        f.player.getSkills().setXpWithoutRefresh(Skills.FLETCHING, Skills.getXPForLevel(Skills.FLETCHING, 110));
        f.player.getSkills().setLevelWithoutRefresh(Skills.FLETCHING, 110);
        f.run(2); f.frames.clear(); SEEN.clear();
    }
    static void wear(Native950QuestTestFixture f, int slot, Item item) { f.player.getEquipment().getItems().set(slot, item); }
    /** Select {@code output} in the open native category, quantity {@code count}, then Make (pause 1370:30). */
    static void make(Native950QuestTestFixture f, int output, int count, String what) throws Exception {
        Native950ProductionMenu m = menu(f);
        check(m.isNativeOpen(), what + ": the native Make-X window is open");
        Native950ProductionUiCatalog.Category c = Native950ProductionUiCatalog.byId(m.currentCategoryId());
        int ordinal = -1;
        for (int i = 0; i < c.displayIds.length; i++) if (Native950ProductionUiCatalog.outputId(c.displayIds[i]) == output) { ordinal = i; break; }
        check(ordinal >= 0, what + ": category " + c.id + " offers product " + output);
        f.button(1371, 22, 1, 1 + 4 * ordinal, c.displayIds[ordinal]);
        f.button(1371, 20, 1, count - 1, -1);
        f.response(1370, 30);
    }
    static void smart(ByteArrayOutputStream out, int value) {
        if (value < 0x7FFF) { out.write(value >>> 8 & 255); out.write(value & 255); return; }
        int v = value | 0x80000000; out.write(v >>> 24 & 255); out.write(v >>> 16 & 255); out.write(v >>> 8 & 255); out.write(v & 255);
    }
    /** PLAYER_INFO sequence block: four inline sequence smarts (new Animation(id) fills every slot) then delay 0. */
    static byte[] seqBlock(int seq) { ByteArrayOutputStream o = new ByteArrayOutputStream(); for (int i = 0; i < 4; i++) smart(o, seq); o.write(0); return o.toByteArray(); }
    static boolean contains(byte[] hay, byte[] needle) {
        outer: for (int i = 0; i + needle.length <= hay.length; i++) { for (int j = 0; j < needle.length; j++) if (hay[i + j] != needle[j]) continue outer; return true; }
        return false;
    }
    /** Sequences the player was given, read each tick by a world task after input and before the fixture resets masks
     *  (the quest fixture sends no PLAYER_INFO; the same spy Native950QWolfWhistleAcceptance uses). The mask is what the
     *  950 PLAYER_INFO bit 0x8 encoder (Native950PlayerMasks.writeAnimation) serialises. */
    static final java.util.List<Integer> SEEN = new java.util.ArrayList<>();
    static com.rs.game.tasks.WorldTask spy;
    static void spy(Native950QuestTestFixture f) {
        if (spy != null) return;
        spy = new com.rs.game.tasks.WorldTask() { @Override public void run() {
            com.rs.game.Animation a = f.player.getNextAnimation(); if (a != null && a.getIds() != null && a.getIds().length > 0) SEEN.add(a.getIds()[0]); } };
        com.rs.game.tasks.WorldTasksManager.schedule(spy, 0, 0);
    }
    static boolean animated(Native950QuestTestFixture f, int seq) { return SEEN.contains(seq); }
    static Object helper(String method, Class<?>[] types, Object... args) {
        try { java.lang.reflect.Method m = Class.forName("com.rs.game.player.client.Native950FletchingSkills15").getDeclaredMethod(method, types); m.setAccessible(true); return m.invoke(null, args); }
        catch (ClassNotFoundException missing) { return null; }
        catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }
    static void pinFletchingRandom(double value) {
        try { java.lang.reflect.Field r = Class.forName("com.rs.game.player.client.Native950FletchingSkills15").getDeclaredField("random"); r.setAccessible(true);
            r.set(null, (java.util.function.DoubleSupplier) () -> value); }
        catch (ReflectiveOperationException absent) { }
    }
    /** 1-based backpack option index of {@code name} on the cache item. */
    static int option(int id, String name) {
        String[] ops = com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(id).inventoryOptions;
        for (int i = 0; ops != null && i < ops.length; i++) if (name.equalsIgnoreCase(ops[i])) return i + 1;
        throw new AssertionError("item " + id + " has no " + name + " option");
    }
    static double xp(Native950QuestTestFixture f) { return f.xp(Skills.FLETCHING); }
    static boolean near(double a, double b) { return Math.abs(a - b) < 1e-6; }

    // ------------------------------------------------------------------ stages
    static void run(Native950QuestTestFixture f) throws Exception {
        Native950FletchingPerks.random = () -> 0.99; pinFletchingRandom(0.99); spy(f);
        sequences(f);
        experience(f);
        transcript(f);
        charging(f);
        options(f);
        content(f);
    }

    /** One Make of {@code output} from {@code a}-on-{@code b}; the expected sequence must reach PLAYER_INFO. */
    static void sequence(Native950QuestTestFixture f, int a, int b, int output, int seq, String what, int... extra) throws Exception {
        reset(f);
        f.give(a, 1); f.give(b, b == 1777 || b == 9438 || a == 58094 ? 15 : 1);
        for (int i = 0; i + 1 < extra.length; i += 2) f.give(extra[i], extra[i + 1]);
        f.run(2); f.frames.clear(); SEEN.clear();
        f.useItemOnItem(a, b); make(f, output, 1, what); f.run(5);
        check(f.amount(output) >= 1, what + ": the product " + output + " was made");
        check(animated(f, seq), what + ": the player mask carries sequence " + seq + " (cache: the sequence's held items match), seen " + SEEN);
    }

    static void sequences(Native950QuestTestFixture f) throws Exception {
        sequence(f, 9440, 9420, 9454, 4436, "Wooden stock + bronze limbs");
        sequence(f, 63371, 63367, 63379, 38026, "Elder stock + elder rune limbs");
        sequence(f, 25478, 9438, 25917, 18807, "Dragon crossbow stringing");
        sequence(f, 63405, 1777, 63339, 38050, "Acadia shortbow stringing");
        sequence(f, 58250, 946, 58090, 36442, "Eternal magic stock carving");
        sequence(f, 1609, 1755, 45, 22778, "Opal bolt tips");
        sequence(f, 411, 1755, 46, 4470, "Pearl bolt tips");
        // Primal arrows: 15 eternal magic headless shafts + 15 primal arrowheads.
        reset(f); f.give(58094, 15); f.give(58106, 15); f.run(2); f.frames.clear();
        f.useItemOnItem(58094, 58106); make(f, 58036, 1, "Primal arrows"); f.run(5);
        check(f.amount(58036) == 15 && animated(f, 36441), "Primal arrows: 15 made and sequence 36441 (eternal magic headless shaft held)");
        // Crystal knife in the backpack: its own carving variant.
        reset(f); f.give(32635, 1); f.give(1511, 1); f.run(2); f.frames.clear();
        f.useItemOnItem(32635, 1511); make(f, 50, 1, "Crystal knife shortbow"); f.run(5);
        check(f.amount(50) == 1 && animated(f, 25184), "Crystal knife: sequence 25184 (crystal knife + logs held)");
        // Fenshell knife wielded; ordinary knife in the backpack starts the Make-X.
        reset(f); wear(f, Equipment.SLOT_WEAPON, new Item(63901)); f.give(946, 1); f.give(1511, 1); f.run(2); f.frames.clear();
        f.useItemOnItem(946, 1511); make(f, 50, 1, "Fenshell knife shortbow"); f.run(5);
        check(f.amount(50) == 1 && animated(f, 38225), "Fenshell knife wielded: sequence 38225 (fenshell knife + logs held)");
        // Fenshell knife alone (no other knife carried) is a knife for item-on-item.
        reset(f); f.give(63901, 1); f.give(1511, 1); f.run(2);
        f.useItemOnItem(63901, 1511);
        check(menu(f).isNativeOpen(), "Fenshell knife on logs opens the native Make-X window (wiki: a fletching knife)");
        check(Native950FletchingProtean.recipe(56649, false).animation == 35807 && Native950FletchingProtean.recipe(56649, true).animation == 35806,
                "Unstable protean logs play 35807/35806 (unstable protean logs held), stable logs keep 26269/26267");
    }

    static void experience(Native950QuestTestFixture f) throws Exception {
        // Black brutal: wiki "skill1exp = 6.4" per action of six.
        reset(f); f.give(2865, 6); f.give(4821, 6); f.run(2); double before = xp(f);
        f.useItemOnItem(2865, 4821); make(f, 4788, 1, "Black brutal"); f.run(5);
        check(f.amount(4788) == 6 && near(xp(f) - before, 6.4), "Black brutal: 6 arrows for 6.4 XP (was 38.4), got " + (xp(f) - before));
        // Fletcher's outfit: 1% per piece + 1% set = 6%. Shortbow (u) base 5 XP.
        reset(f); for (int[] row : new int[][]{{Equipment.SLOT_HAT, 36899}, {Equipment.SLOT_CHEST, 36898}, {Equipment.SLOT_LEGS, 36897}, {Equipment.SLOT_HANDS, 36896}, {Equipment.SLOT_FEET, 36895}})
            wear(f, row[0], new Item(row[1]));
        f.give(946, 1); f.give(1511, 1); f.run(2); before = xp(f);
        f.useItemOnItem(946, 1511); make(f, 50, 1, "Outfit shortbow"); f.run(5);
        check(near(xp(f) - before, 5.3), "Full Fletcher's outfit: 5 XP shortbow (u) awards 5.3 (6%), got " + (xp(f) - before));
        // + Amulet of Offerings (+3%, stacks with the outfit).
        wear(f, Equipment.SLOT_AMULET, new Item(57527)); f.give(1511, 1); f.run(2); before = xp(f);
        f.useItemOnItem(946, 1511); make(f, 50, 1, "Offerings shortbow"); f.run(5);
        check(near(xp(f) - before, 5.45), "Outfit + Amulet of Offerings: 5.45 XP (9%), got " + (xp(f) - before));
        // Amulet of Fletcher's Offerings with 2 charges: +10% base XP, the product is sacrificed, one charge used.
        reset(f); Item amulet = new Item(57532); amulet.setCharges(2); wear(f, Equipment.SLOT_AMULET, amulet);
        f.give(946, 1); f.give(1511, 1); f.run(2); before = xp(f);
        f.useItemOnItem(946, 1511); make(f, 50, 1, "Fletcher's Offerings shortbow"); f.run(5);
        Item worn = f.player.getEquipment().getItem(Equipment.SLOT_AMULET);
        check(f.said("Your Amulet of Fletcher's Offerings accepts your offering, increasing your XP in return."),
                "Transcript: the amulet accepts the offering message");
        check(near(xp(f) - before, 5.5) && f.amount(50) == 0 && f.amount(1511) == 0 && worn != null && worn.getId() == 57532 && worn.getCharges() == 1,
                "Fletcher's Offerings: 5.5 XP, shortbow (u) sacrificed, log used, 2 -> 1 charges (got xp " + (xp(f) - before) + ", bows " + f.amount(50) + ", charges " + (worn == null ? -1 : worn.getCharges()) + ")");
        // Fenshell knife wielded, save rolled (RNG pinned): the batch's resources come back with the wiki message.
        reset(f); pinFletchingRandom(0.0); wear(f, Equipment.SLOT_WEAPON, new Item(63901)); f.give(52, 15); f.give(314, 15); f.run(2); f.frames.clear();
        f.useItemOnItem(52, 314); make(f, 53, 1, "Fenshell save"); f.run(4);
        check(f.amount(53) == 15 && f.amount(52) == 15 && f.amount(314) == 15 && f.said("Your Fenshell Knife saves you some resources."),
                "Fenshell knife 7% save: 15 headless shafts made, 15 shafts + 15 feathers returned, wiki message shown (got " + f.amount(53) + "/" + f.amount(52) + "/" + f.amount(314) + " " + f.messages() + ")");
        pinFletchingRandom(0.99);
        // Fletching cape: an extra bundle of headless arrows (Fletching cape 17 July 2023 patch), XP for the extra bundle.
        reset(f); Native950FletchingPerks.random = () -> 0.0;
        f.player.getSkills().setXpWithoutRefresh(Skills.FLETCHING, Skills.getXPForLevel(Skills.FLETCHING, 99));
        wear(f, Equipment.SLOT_CAPE, new Item(9783)); f.give(52, 15); f.give(314, 15); f.run(2); f.frames.clear(); before = xp(f);
        f.useItemOnItem(52, 314); make(f, 53, 1, "Cape headless"); f.run(4);
        check(f.amount(53) == 30 && near(xp(f) - before, 30) && f.said("make an extra bundle of: Headless"),
                "Fletching cape: an extra bundle of 15 headless arrows and its 15 XP (got " + f.amount(53) + ", " + (xp(f) - before) + " XP)");
        Native950FletchingPerks.random = () -> 0.99;
    }

    static void transcript(Native950QuestTestFixture f) throws Exception {
        reset(f); f.give(946, 1); f.give(1511, 2); f.run(2); f.frames.clear();
        f.useItemOnItem(946, 1511); make(f, 50, 1, "Cut shortbow"); f.run(4);
        check(f.said("You carefully cut the wood into: Shortbow (unstrung)."), "Transcript: \"You carefully cut the wood into: [Item].\" " + f.messages());
        f.frames.clear(); f.useItemOnItem(946, 1511); make(f, 52, 1, "Cut shafts"); f.run(4);
        check(f.amount(52) == 15 && f.said("You carefully cut the wood into 15 arrow shafts."), "Transcript: \"You carefully cut the wood into [number] arrow shafts.\"");
        reset(f); Native950FletchingPerks.random = () -> 0.0; f.give(32635, 1); f.give(1511, 1); f.run(2); f.frames.clear();
        f.useItemOnItem(32635, 1511); make(f, 52, 1, "Crystal shafts"); f.run(4);
        check(f.amount(52) == 30 && f.said("Crystal fletching: you cut double arrow shafts with the knife, degrading it."),
                "Transcript:Crystal knife double shafts line (" + f.amount(52) + " shafts)");
        Native950FletchingPerks.random = () -> 0.99;
        reset(f); f.give(50, 1); f.give(1777, 1); f.run(2); f.frames.clear();
        f.useItemOnItem(50, 1777); make(f, 841, 1, "String shortbow"); f.run(4);
        check(f.amount(841) == 1 && f.said("You add a string to the bow."), "Transcript:Fletching: \"You add a string to the bow.\"");
        reset(f); f.give(9440, 1); f.give(9420, 1); f.run(2); f.frames.clear();
        f.useItemOnItem(9440, 9420); make(f, 9454, 1, "Join crossbow"); f.run(4);
        check(f.amount(9454) == 1 && f.said("You attach the stock to the limbs and create an unstrung crossbow."),
                "Transcript:Fletching: \"You attach the stock to the limbs and create an unstrung crossbow.\"");
    }

    static void pick(Native950QuestTestFixture f, int row) { if (Native950OptionSelector.isOpen(f.player)) f.select(row); else f.choose(row); }

    /** Transcript:Amulet of Fletcher's Offerings "Charge" flows. */
    static void charging(Native950QuestTestFixture f) throws Exception {
        reset(f); f.give(57532, 1); f.run(2);
        f.itemOption(f.slot(57532), option(57532, "Charge")); f.run(1);
        check(f.dialogue() == 1189, "No moonstone or dust: the transcript item box (1189) is shown, got " + f.dialogue());
        f.cont(); f.run(1);
        f.give(57546, 3); f.run(2); f.frames.clear();
        f.itemOption(f.slot(57532), option(57532, "Charge")); f.run(1);
        f.count(2); f.run(1);
        Item amulet = f.player.getInventory().getItem(f.slot(57532));
        check(amulet.getCharges() == 20 && f.amount(57546) == 1 && f.said("You charge your Amulet of Fletcher's Offerings to 20 charges."),
                "Moonstone dust: 2 dust -> 20 charges (10 per dust), one dust kept, transcript line (charges " + amulet.getCharges() + ")");
        f.give(56400, 1); f.run(2); f.frames.clear();
        f.itemOption(f.slot(57532), option(57532, "Charge")); f.run(1);
        pick(f, 1); f.run(1);            // "What do you want to recharge with?" -> Moonstone.
        f.cont(); f.run(1);              // the overcharge warning box
        pick(f, 1); f.run(1);            // "Charge your item?" -> Charge it.
        amulet = f.player.getInventory().getItem(f.slot(57532));
        check(amulet.getCharges() == 1000 && f.amount(56400) == 0 && f.said("You charge your Amulet of Fletcher's Offerings to 1,000 charges."),
                "Moonstone: fills to 1,000 charges after the warning and confirmation (charges " + amulet.getCharges() + ")");
        f.frames.clear(); f.itemOption(f.slot(57532), option(57532, "Charge")); f.run(1);
        f.count(1); f.run(1);
        check(f.amount(57546) == 1 && f.player.getInventory().getItem(f.slot(57532)).getCharges() == 1000, "Full amulet: dust is not consumed");
        if (f.dialogue() > 0) { f.cont(); f.run(1); }
    }

    static void options(Native950QuestTestFixture f) throws Exception {
        reset(f); f.give(53083, 15); f.give(53073, 15); f.run(2);
        f.itemOption(f.slot(53083), option(53083, "'Flight'"));
        check(menu(f).isNativeOpen() && menu(f).selectedDisplayId() == 53033, "Tempered fungal shaft 'Flight' opens the native window on Headless dinarrow");
        make(f, 53033, 1, "'Flight'"); f.run(4);
        check(f.amount(53033) == 15, "'Flight' makes 15 headless dinarrows");
        reset(f); f.give(53038, 15); f.give(51804, 1); f.run(2);
        f.itemOption(f.slot(53038), option(53038, "Charge"));
        check(menu(f).isNativeOpen() && menu(f).currentCategoryId() == 10648, "Dinarrow 'Charge' opens the native Elder God arrow category 10648");
    }

    static void content(Native950QuestTestFixture f) throws Exception {
        // Blisterwood (quests not native -> requirement open): knife on blisterwood logs, Blisterwood stake x10 for 100 XP.
        reset(f); f.give(946, 1); f.give(21600, 1); f.run(2); double before = xp(f);
        f.useItemOnItem(946, 21600); make(f, 21581, 1, "Blisterwood stake"); f.run(5);
        check(f.amount(21581) == 10 && near(xp(f) - before, 100), "Blisterwood stake: 10 stakes for 100 XP (wiki), got " + f.amount(21581) + " / " + (xp(f) - before));
        // Havensilver bolts: 10 for 2.5 XP (wiki).
        reset(f); f.give(60307, 10); f.give(314, 10); f.run(2); before = xp(f);
        f.useItemOnItem(60307, 314); make(f, 60312, 1, "Havensilver bolts"); f.run(4);
        check(f.amount(60312) == 10 && near(xp(f) - before, 2.5), "Havensilver bolts: 10 for 2.5 XP (wiki), got " + (xp(f) - before));
        // Black stone arrows: locked, then bought from the Daemonheim Rewards shop for 350,000 tokens, then made.
        reset(f); f.give(47496, 15); f.give(47554, 15); f.run(2); f.frames.clear();
        f.useItemOnItem(47496, 47554); make(f, 47501, 1, "Black stone arrows (locked)"); f.run(4);
        check(f.amount(47501) == 0 && f.amount(47496) == 15, "Black stone arrows refuse before the unlock and keep the materials");
        Native950DgRewardsShop.Reward reward = Native950DgRewardsShop.find("Black stone arrows");
        check(reward != null && reward.cost == 350000, "Daemonheim Rewards lists Black stone arrows at 350,000 tokens");
        Native950Dungeoneering.changeTokens(f.player, 400000);
        int tokens = Native950Dungeoneering.tokens(f.player);
        String bought = Native950DgRewardsShop.buy(f.player, reward);
        check(Native950Dungeoneering.tokens(f.player) == tokens - 350000 && f.amount(47501) == 0 && !Native950QuestExchange.owns(f.player, 47501),
                "The purchase spends 350,000 tokens and delivers the recipe, not an arrow (" + bought + ")");
        String again = Native950DgRewardsShop.buy(f.player, reward);
        check(Native950Dungeoneering.tokens(f.player) == tokens - 350000, "A second purchase is refused without spending (" + again + ")");
        before = xp(f); f.frames.clear();
        f.useItemOnItem(47496, 47554); make(f, 47501, 1, "Black stone arrows (unlocked)"); f.run(4);
        check(f.amount(47501) == 15 && near(xp(f) - before, 189), "Black stone arrows: 15 for 189 XP after the unlock, got " + (xp(f) - before));
        // The unlock survives the real feature-state codec.
        Native950FeatureState state = Native950FeatureState.capture(f.player);
        java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream(); state.encode(new java.io.DataOutputStream(bytes));
        Native950FeatureState restored = Native950FeatureState.decodeSaved(new java.io.DataInputStream(new java.io.ByteArrayInputStream(bytes.toByteArray())));
        byte[] tag = restored.get(365);
        check(tag != null && tag.length == 1 && (tag[0] & 1) == 1, "The black stone arrows unlock persists in feature tag 365");
        // Wiki Fletching: "To fletch with a beaver you use your log on your beaver."
        reset(f); f.level(Skills.SUMMONING, 99); f.player.getSkills().restoreSummoning(); f.give(12021, 1); f.give(1511, 1); f.run(2);
        f.itemOption(f.slot(12021), 1); f.run(2);
        com.rs.game.npc.NPC beaver = Native950Familiars.current(f.player);
        check(beaver != null && "Beaver".equals(beaver.getName()), "A beaver familiar is summoned through the real pouch option");
        f.sync(); f.useItemOnNpc(1511, beaver); f.run(1);
        check(menu(f).isNativeOpen() && menu(f).currentCategoryId() == 6947, "Logs used on your beaver open the knife-on-logs Make-X window (category 6947)");
        make(f, 50, 1, "Beaver shortbow"); f.run(5);
        check(f.amount(50) == 1 && f.amount(1511) == 0, "The beaver acts as the knife: a shortbow (u) is cut");
    }
}
