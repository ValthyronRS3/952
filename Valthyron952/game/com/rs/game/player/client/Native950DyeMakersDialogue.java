package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;

/** Source-backed Aggie/Wyson speech, with trades owned by Native950DyeMakers. See the services audit. */
public final class Native950DyeMakersDialogue extends Dialogue {
    private final NPC npc;
    private final boolean direct;
    private Channel owner;
    private Object controller;
    private WorldTile anchor;
    private String[] lines;
    private int line, expectedFace;
    private Runnable continued;
    private Runnable[] choices;
    private boolean bulkInput;
    private WorldTile inputOrigin;
    private Native950Containers.Snapshot inputInventory;

    public Native950DyeMakersDialogue(NPC npc, boolean direct) { this.npc = npc; this.direct = direct; }

    private boolean alive() {
        return player.getDialogueManager().getDialogue() == this && owner == player.getRealChannel()
                && controller == player.getControlerManager().getControler()
                && anchor != null && anchor.matches(npc) && Native950DyeMakers.near(player, npc);
    }
    private void closeOwned() { if (player.getDialogueManager().getDialogue() == this) end(); }

    @Override public void start() {
        owner = player.getRealChannel(); controller = player.getControlerManager().getControler(); anchor = new WorldTile(npc);
        if (!alive()) { closeOwned(); return; }
        if (Native950DyeMakers.aggie(npc)) {
            if (direct) dyeColours(); else say(this::aggieRoot, "N:What can I help you with?");
        } else if (direct) bulkPrompt();
        else say(this::wysonRoot, "N:I'm the head gardener around here.",
                "N:If you're looking for woad leaves, or if you need help with anything, I'm your man.");
    }

    @Override public void run(int face, int component) {
        if (!alive()) { closeOwned(); return; }
        if (bulkInput) return;
        if (choices != null) {
            int choice = Native950Dialogues.optionRow(component);
            if (face != 1188 || choice < 0 || choice >= choices.length) return;
            Runnable selected = choices[choice]; choices = null; selected.run();
        } else if (lines != null && face == expectedFace && component == (face == 1186 ? 8 : 15)) advance();
    }
    private void say(Runnable after, String... pages) {
        if (!alive()) { closeOwned(); return; }
        choices = null; lines = pages; line = 0; continued = after; advance();
    }
    private void sayEnd(String... pages) { say(this::closeOwned, pages); }
    private void advance() {
        if (line == lines.length) {
            Runnable next = continued; lines = null; continued = null; next.run(); return;
        }
        String page = lines[line++], text = page.substring(2);
        if (page.startsWith("P:")) { expectedFace = 1191; sendPlayerDialogue(NORMAL, text); }
        else if (page.startsWith("M:")) { expectedFace = 1186; sendDialogue(text); }
        else { expectedFace = 1184; sendNPCDialogue(npc.getId(), NORMAL, text); }
    }
    private void menu(String title, String[] labels, Runnable... actions) {
        if (!alive()) { closeOwned(); return; }
        lines = null; continued = null; choices = actions; sendOptionsDialogue(title, labels);
    }

    private void aggieRoot() {
        boolean completed = Native950VampyreSlayer.status(player) == 2;
        menu("Choose an option:", new String[] {"Hey, you're a witch aren't you?", "So what is actually in that cauldron?",
                completed ? "Talk about Vampyre Slayer." : "What's new in Draynor Village?", "More..."},
                () -> sayEnd("P:Hey, you're a witch aren't you?", "N:My, you're observant!", "P:Cool, do you turn people into frogs?",
                        "N:Oh, not for years. But if you meet a talking chicken, you have probably met the professor in the manor north of here. A few years ago it was a flying fish. That machine is a menace."),
                () -> sayEnd("P:So what is actually in that cauldron?", "N:You don't really expect me to give away trade secrets, do you?"),
                () -> { if (completed) sayEnd("N:I must congratulate you on killing Count Draynor! You've done a great thing for our village.", "P:I'm happy to help.");
                        else sayEnd("P:What's new in Draynor Village?", "N:The blood sucker has returned to Draynor Manor. I hate his kind.",
                                "P:The blood sucker?", "N:Yes, Count Draynor, the vampyre. He's preying on the innocent people of this village. I do my best to protect them with what magic I have, but he is powerful.", "P:Wow, that's sad."); },
                this::aggieMore);
    }
    private void aggieMore() {
        menu("Select an Option", new String[] {"What could you make for me?", "Can you make dyes for me please?"},
                () -> say(this::dyeColours, "P:What could you make for me?", "N:I mostly just make what I find pretty. I sometimes make dye for the women's clothes to brighten the place up. I can make red, yellow and blue dyes. If you'd like some, just bring me the appropriate ingredients."),
                () -> say(this::dyeColours, "P:Can you make dyes for me please?", "N:What sort of dye would you like? Red, yellow or blue?"));
    }
    private void dyeColours() {
        menu("Select an Option", new String[] {"What do you need to make red dye?", "What do you need to make yellow dye?",
                "What do you need to make blue dye?", "No thanks, I am happy the colour I am."},
                () -> dyeIngredients(Native950DyeMakers.RED_DYE), () -> dyeIngredients(Native950DyeMakers.YELLOW_DYE),
                () -> dyeIngredients(Native950DyeMakers.BLUE_DYE),
                () -> sayEnd("P:No thanks, I am happy the colour I am.", "N:You are easily pleased with yourself then. When you need dyes, come to me."));
    }
    private void dyeIngredients(int dye) {
        String requirement = dye == Native950DyeMakers.RED_DYE ? "3 lots of redberries and 5 coins to you."
                : dye == Native950DyeMakers.YELLOW_DYE ? "Yellow is a strange colour to get, comes from onion skins. I need 2 onions and 5 coins to make yellow dye."
                : "2 Woad leaves and 5 coins to you.";
        say(() -> dyeOffer(dye), "P:What do you need to make " + Native950DyeMakers.dyeName(dye) + "?", "N:" + requirement);
    }
    private void dyeOffer(int dye) {
        String ingredient = ingredientName(dye), name = Native950DyeMakers.dyeName(dye);
        menu("Select an Option", new String[] {"Could you make me some " + name + ", please?", "I don't think I have all the ingredients yet.",
                "I can do without dye at that price.", "Where can I get " + ingredient + "?", "What other colours can you make?"},
                () -> makeDye(dye),
                () -> sayEnd("P:I don't think I have all the ingredients yet.", "N:You know what you need to get, now come back when you have them. Goodbye for now."),
                () -> sayEnd("P:I can do without dye at that price.", "N:That's your choice, but I would think you have killed for less. I can see it in your eyes."),
                () -> ingredientHint(dye), this::otherColours);
    }
    private static String ingredientName(int dye) {
        return dye == Native950DyeMakers.RED_DYE ? "redberries" : dye == Native950DyeMakers.YELLOW_DYE ? "onions" : "woad leaves";
    }
    private void ingredientHint(int dye) {
        String hint = dye == Native950DyeMakers.RED_DYE ? "I pick mine from the woods south of Varrock. The food shop in Port Sarim sometimes has some as well."
                : dye == Native950DyeMakers.YELLOW_DYE ? "There are some onions growing on a farm to the East of here, next to the sheep field."
                : "Woad leaves are fairly hard to find. My other customers tell me the chief gardener in Falador grows them.";
        say(() -> menu("Select an Option", new String[] {"What other colours can you make?", "Thanks."}, this::otherColours,
                () -> sayEnd("P:Thanks.", "N:You're welcome!")), "P:Where can I get " + ingredientName(dye) + "?", "N:" + hint);
    }
    private void otherColours() {
        say(this::dyeColours, "P:What other colours can you make?", "N:Red, yellow or blue. Which one would you like?");
    }
    private void makeDye(int dye) {
        int[] needed = Native950DyeMakers.ingredient(dye);
        if (!player.getInventory().containsItem(needed[0], needed[1])) {
            sayEnd("M:You don't have enough " + (dye == Native950DyeMakers.RED_DYE ? "berries" : ingredientName(dye)) + " to make the " + Native950DyeMakers.dyeName(dye) + "."); return;
        }
        if (!player.getInventory().containsItem(Native950DyeMakers.COINS, Native950DyeMakers.DYE_PRICE)) {
            sayEnd("M:You don't have enough coins to pay for the dye."); return;
        }
        if (!Native950DyeMakers.makeDye(player, npc, dye)) {
            if (alive()) sayEnd("M:The dye could not be made. Check your ingredients, payment and backpack space.");
            else closeOwned();
            return;
        }
        String colour = Native950DyeMakers.dyeName(dye).replace(" dye", "");
        sayEnd("P:Could you make me some " + colour + " dye, please?", "M:You hand the "
                + (dye == Native950DyeMakers.RED_DYE ? "berries" : ingredientName(dye))
                + " and payment to Aggie. Aggie produces a " + colour + " bottle and hands it to you.");
    }
    private void wysonRoot() {
        // Mole trades/advice have separate gameplay requirements; only the woad service is owned here.
        menu("What would you like to talk about?", new String[] {"Ask about woad leaves.", "Leave."},
                () -> say(this::haggle, "P:Yes please, I need woad leaves.", "N:How much are you willing to pay?"),
                () -> sayEnd("P:Sorry, but I'm not interested.", "N:Fair enough."));
    }
    private void haggle() {
        menu("What would you like to say?", new String[] {"How about 5 coins?", "How about 10 coins?", "How about 15 coins?", "How about 20 coins?", "Tell me your price."},
                () -> lowOffer(5), () -> lowOffer(10), () -> buyWoad(1), () -> buyWoad(2),
                () -> say(this::bulkPrompt, "P:Tell me your price.", "N:Hmph. The art of haggling really is lost these days. Fine. 25 coins a piece."));
    }
    private void lowOffer(int coins) {
        sayEnd("P:How about " + coins + " coins?", "N:No no, that's far too little. Woad leaves are hard to get. I used to have plenty but someone kept stealing them off me.");
    }
    private void buyWoad(int leaves) {
        int price = leaves == 1 ? Native950DyeMakers.WOAD_SINGLE_PRICE : Native950DyeMakers.WOAD_PAIR_PRICE;
        if (!Native950DyeMakers.buyWoad(player, npc, leaves)) {
            if (alive()) sayEnd("M:You need " + price + " coins in your backpack, and room for the leaves.");
            else closeOwned();
            return;
        }
        if (leaves == 1) sayEnd("P:How about 15 coins?", "N:Mmmm... Okay, that sounds fair.", "P:Thanks.", "M:You buy a woad leaf from Wyson.", "N:I'll be around if you have any more gardening needs.");
        else sayEnd("P:How about 20 coins?", "N:Ok that's more than fair.", "N:Here, have two. You're a generous person.", "P:Thanks.", "M:Wyson gives you a pair of woad leaves.");
    }
    private void bulkPrompt() {
        if (!alive()) { closeOwned(); return; }
        Native950QuantityInput.verify();
        Native950Containers containers = Native950Skilling.containers(player);
        if (containers == null || !containers.ownsInventory(player)) { closeOwned(); return; }
        inputOrigin = new WorldTile(player); inputInventory = containers.inventorySnapshot().detachedCopy();
        lines = null; choices = null; continued = null; bulkInput = true;
        player.getNative950Dialogues().close();
        owner.write(Native950Packets.openSub(1477, 750, 1418, true));
        owner.write(Native950Packets.openSub(1418, 2, 1469, true));
        owner.write(Native950Packets.hideInterface(1477, 748, false));
        owner.write(Native950Packets.runClientScript(17396, "How many would you like? (25 coins each)"));
    }
    public static boolean inputActive(Player player) {
        Dialogue dialogue = player.getDialogueManager().getDialogue();
        return dialogue instanceof Native950DyeMakersDialogue && ((Native950DyeMakersDialogue) dialogue).bulkInput;
    }
    public static boolean count(Player player, long count) {
        if (!inputActive(player)) return false;
        Native950DyeMakersDialogue dialogue = (Native950DyeMakersDialogue) player.getDialogueManager().getDialogue();
        Native950Containers containers = Native950Skilling.containers(player);
        boolean valid = dialogue.alive() && dialogue.inputOrigin.matches(player) && containers != null
                && containers.ownsInventory(player) && dialogue.inputInventory.same(containers.inventorySnapshot());
        dialogue.closeInput();
        if (!valid || count < 1 || count > Integer.MAX_VALUE / Native950DyeMakers.WOAD_BULK_PRICE) { dialogue.closeOwned(); return true; }
        if (Native950DyeMakers.buyWoadBulk(player, dialogue.npc, (int) count)) {
            player.sendMessage("Wyson sells you: " + count + " x Woad leaf"); dialogue.sayEnd("P:Thanks.");
        } else if (dialogue.alive()) dialogue.sayEnd("M:You need " + (count * Native950DyeMakers.WOAD_BULK_PRICE) + " coins in your backpack, and room for the leaves.");
        else dialogue.closeOwned();
        return true;
    }
    public static boolean cancelInput(Player player) {
        if (!inputActive(player)) return false;
        ((Native950DyeMakersDialogue) player.getDialogueManager().getDialogue()).closeOwned(); return true;
    }
    private void closeInput() {
        if (!bulkInput) return;
        bulkInput = false; inputOrigin = null; inputInventory = null;
        if (owner != null && owner.isActive()) for (Native950Packets.Packet packet : new Native950QuantityInput().cancelPackets()) owner.write(packet);
    }
    @Override public void finish() { closeInput(); lines = null; continued = null; choices = null; }
}
