package com.rs.game.player.client;

import com.google.gson.Gson;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.content.shops.ShopViewer;
import com.rs.utils.data.parsers.misc.pojos.ShopPojo;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import static com.rs.game.player.client.Native950QPiratesTreasure.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Pirate's Treasure conversations, line for line from Transcript:Pirate's Treasure (quest lines, progress reminders,
 * completion, post-quest), Transcript:Redbeard Frank (his standard "Arr!" and trade lines), Transcript:Luthas,
 * Transcript:Wydin and Transcript:Zembo, read 23 Sep 2026. Frank's "About the Task System..." option (the Falador
 * achievement rewards) is omitted: nothing in the 950 port owns those rewards. Every page re-checks reach
 * ({@link Native950QuestReach#nearNpc}) and every action its exact stage.
 */
final class Native950QPiratesTreasureTalk {
    private Native950QPiratesTreasureTalk() { }

    static final String SELECT = "Select an Option";
    static final String CUSTOMS_OFFICE = "The Customs Office has been clampin' down on the export of spirits. You seem like a resourceful young lad, I'm sure ye'll be able to find a way to slip the stuff past them.";
    static final String ANNOYING = "That customs officer is annoying isn't she?", DELIVERED_TO = "So where are these bananas going to be delivered to?";

    private static void start(Player p, NPC n, Supplier<List<Step>> script) {
        Native950FaceLock.lock(p, n);
        p.getDialogueManager().startDialogue(new Native950QuestScript(script, () -> Native950QuestReach.nearNpc(p, n)));
    }

    // ================================================================================================ Redbeard Frank
    static void frank(Native950QPiratesTreasure q, Player p, NPC n) { q.verifyCacheBindings(); start(p, n, () -> frankScript(q, p, n)); }

    private static List<Step> frankScript(Native950QPiratesTreasure q, Player p, NPC n) {
        if (!q.valid(p)) return steps(say(FRANK, "Arr, Matey!"), standard(q, p, n));
        switch (q.stage(p)) {
            case 0:
                return steps(say(FRANK, "Arr, Matey!"), menu(SELECT, labels("I'm in search of treasure.", "Arr!", "Do you have anything for trade?"),
                        offer(q, p), arr(q, p, n), trade()));
            case STARTED:
                if (Native950QuestExchange.findOrdinary(p, RUM) >= 0) return rum(q, p, n);
                if (p.getInventory().getNumberOf(RUM_BANANA) > 0 || p.getInventory().getNumberOf(RUM_SLICED) > 0) {
                    boolean whole = p.getInventory().getNumberOf(RUM_BANANA) > 0;
                    return steps(say(FRANK, "Arr, Matey!"), say(FRANK, "Have ye brought some rum from yer ol' mate Frank?"), me("Yes, I've got some."),
                            perform(() -> { p.sendMessage("Frank happily takes the rum."); p.sendMessage("Frank hands you back the rum."); }),
                            say(FRANK, whole ? "Arr - this here rum's got a banana stuck in it!" : "Arr - I don't likes banana in me rum!"),
                            say(FRANK, "Was there anything else?"), standard(q, p, n));
                }
                return steps(say(FRANK, "Arr, Matey! Have ye brought some rum for yer ol' mate Frank?"), me("No, not yet."),
                        say(FRANK, "Not surprising, 'tis no easy task to get it off Karamja."), me("What do you mean?"), say(FRANK, CUSTOMS_OFFICE),
                        me("Well, I'll give it another shot."), say(FRANK, "Was there anything else?"), standard(q, p, n));
            case KEY_GIVEN:
                if (Native950QuestExchange.owns(p, CHEST_KEY)) return steps(say(FRANK, "Arr, Matey!"), standard(q, p, n));
                return steps(say(FRANK, "Arr, Matey!"), me("I seem to have lost my chest key..."),
                        say(FRANK, "Arr, silly you. Fortunately I took the precaution to have another one made."),
                        item(CHEST_KEY, "Frank hands you a chest key."), act(() -> spareKey(q, p, n) ? null : steps(END)), standard(q, p, n));
            default:
                return steps(say(FRANK, "Arr, Matey!"), standard(q, p, n));
        }
    }
    /** "I'm in search of treasure." and the start offer. */
    private static List<Step> offer(Native950QPiratesTreasure q, Player p) {
        return steps(me("I'm in search of treasure."),
                say(FRANK, "Arr, treasure you be after eh? Well I might be able to tell you where to find some... For a price..."),
                me("What sort of price?"),
                say(FRANK, "Well for example if you can get me a bottle of rum... Not just any rum mind..."),
                say(FRANK, "I'd like some rum made on Karamja Island. There's no rum like Karamja Rum!"),
                act(() -> Native950QuestRegistry.status(p, RUM_DEAL) == 2
                        ? steps(me("Would some Braindeath 'Rum' do?"), say(FRANK, "Gadzooks, that swill! Not a chance! It's Karamja Rum or no deal.")) : null),
                accept(p, KEY, "Pirate's Treasure",
                        steps(me("Ok, I will bring you some rum."), say(FRANK, "Yer a saint, although it'll take a miracle to get it off Karamja."), me("What do you mean?"),
                                say(FRANK, "The Customs office has been clampin' down on the export of spirits. You seem like a resourceful young lad, I'm sure ye'll be able to find a way to slip the stuff past them."),
                                me("Well I'll give it a shot."), say(FRANK, "Arr, that's the spirit!")),
                        steps(me("Not right now."), say(FRANK, "Fair enough. I'll still be here and thirsty whenever you feel like helpin' out."))));
    }
    /** Transcript "Returning to Redbeard Frank: Giving him Karamjan rum". */
    private static List<Step> rum(Native950QPiratesTreasure q, Player p, NPC n) {
        return steps(say(FRANK, "Arr, Matey!"), say(FRANK, "Have ye brought some rum from yer ol' mate Frank?"), me("Yes, I've got some."),
                say(FRANK, "Now a deal's a deal, I'll tell ye about the treasure. I used to serve under a pirate captain called One-Eyed Hector."),
                say(FRANK, "Hector were very successful and became very rich. But about a year ago we were boarded by the Customs and Excise Agents."),
                say(FRANK, "Hector were killed along with many of the crew, I were one of the few to escape and I escaped with this."),
                act(() -> handOver(q, p, n) ? null : steps(END)),
                item(CHEST_KEY, "Frank happily takes the rum... and hands you a key."),
                say(FRANK, "This be Hector's key. I believe it opens his chest on his old room in the Blue Moon Inn in Varrock."),
                say(FRANK, "With any luck his treasure will be in there."),
                menu(SELECT, labels("Ok thanks, I'll go and get it.", "So why didn't you ever get it?"),
                        steps(me("Ok thanks, I'll go and get it.")),
                        steps(me("So why didn't you ever get it?"), say(FRANK, "I'm not allowed in the Blue Moon Inn. Apparently I'm a drunken trouble maker."))));
    }
    /** The rum for the key, atomically; the stage is computed before the exchange. */
    private static boolean handOver(Native950QPiratesTreasure q, Player p, NPC n) {
        if (!q.at(p, STARTED)) return false;
        final int flags = q.questFlags(p);
        if (!q.legalRow(KEY_GIVEN, flags)) return false;
        return Native950QuestExchange.exchange(p, new Item[]{new Item(RUM, 1)}, new Item[]{new Item(CHEST_KEY, 1)}, () -> q.word(p),
                () -> Native950QuestReach.nearNpc(p, n) && q.at(p, STARTED) && q.questFlags(p) == flags, () -> q.set(p, KEY_GIVEN, flags));
    }
    /** "Without the chest key": another key, or at the player's feet when the backpack is full. */
    private static boolean spareKey(Native950QPiratesTreasure q, Player p, NPC n) {
        if (!q.at(p, KEY_GIVEN) || Native950QuestExchange.owns(p, CHEST_KEY)) return false;
        if (Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(CHEST_KEY, 1)}, () -> q.word(p),
                () -> Native950QuestReach.nearNpc(p, n) && q.at(p, KEY_GIVEN) && !Native950QuestExchange.owns(p, CHEST_KEY), () -> { })) return true;
        if (p.getInventory().getFreeSlots() > 0 || !Native950QuestReach.nearNpc(p, n)) return false;
        WorldTile feet = new WorldTile(p);
        if (Native950QuestGroundItems.lying(p, CHEST_KEY, feet) == null && Native950QuestGroundItems.spawnPrivate(p, CHEST_KEY, 1, feet) == null) return false;
        p.sendMessage("The chest key falls to the floor.");
        return true;
    }
    /**
     * Frank's standard options; "Arr!" goes back to his greeting ({@code Tact|initial}). Transcript:Redbeard Frank adds
     * "Speak about Pieces of Hate" once Pieces of Hate (catalogue key 232) is complete (live transcript table row
     * {@code quest=232=2}).
     */
    private static Step standard(Native950QPiratesTreasure q, Player p, NPC n) {
        return act(() -> steps(Native950QuestRegistry.status(p, PIECES_OF_HATE) == 2
                ? menu(SELECT, labels("Arr!", "Do you have anything for trade?", "Speak about Pieces of Hate"), arr(q, p, n), trade(), piecesOfHate())
                : menu(SELECT, labels("Arr!", "Do you have anything for trade?"), arr(q, p, n), trade())));
    }
    /** Transcript:Redbeard Frank, "Speak about Pieces of Hate" (the options are not spoken aloud there). */
    private static List<Step> piecesOfHate() {
        List<Step> grudge = steps(say(FRANK, "Arrr but there be no point in holding a grudge o'er this."), say(FRANK, "Was it at least a glorious battle?"),
                me("It was very strange, there was 'rum' involved and kittens all over the place."), say(FRANK, "Kittens?"), me("Yeah I'm not sure I get it either."),
                say(FRANK, "Strange tales indeed."), say(FRANK, "Go on, be off with ya. I've got pirating to be doing."), me("See you around cap'n."));
        return steps(say(FRANK, "Arrr ye really left me out of all that?"), say(FRANK, "Did ye not be thinking I would have liked to take me knife to Rabid Jack's throat?"),
                menu("Choose an option:", labels("Sorry, I forgot.", "We already had enough people.", "It wasn't my fault!", "Blame Raven"),
                        join(steps(say(FRANK, "Aye I be forgotten about a lot these days.")), grudge),
                        join(steps(say(FRANK, "Bah, first rule of be'in a pirate, always bring more than ye need.")), grudge),
                        join(steps(say(FRANK, "Aye, but ye didn't say anything about it did ye?"), me("I mean I literally had no choice."), say(FRANK, "Bah!")), grudge),
                        join(steps(say(FRANK, "What do ye think I am? An idiot? If I blame him he'll put me on his list!"), me("Oh gods!"), say(FRANK, "I'm too ginger to die!")), grudge)));
    }
    private static List<Step> arr(Native950QPiratesTreasure q, Player p, NPC n) { return steps(me("Arr!"), say(FRANK, "Arr!"), act(() -> frankScript(q, p, n))); }
    private static List<Step> trade() {
        return steps(me("Do you have anything for trade?"), say(FRANK, "Nothin' at the moment, but then again the Customs Agents are on the warpath right now."));
    }
    /** Post-quest: "Using Hector's treasure on Frank". */
    static void share(Native950QPiratesTreasure q, Player p, NPC n) {
        start(p, n, () -> steps(me("I have the treasure, would you like a share?"), say(FRANK, "No lad, you got it fair and square."),
                say(FRANK, "You enjoy it. It's what Hector would have wanted.")));
    }

    // ================================================================================================ Luthas
    static void luthas(Native950QPiratesTreasure q, Player p, NPC n) { q.verifyCacheBindings(); start(p, n, () -> luthasScript(q, p, n)); }

    private static List<Step> luthasScript(Native950QPiratesTreasure q, Player p, NPC n) {
        if (!q.begun(p)) return steps(END);
        int flags = q.questFlags(p);
        if ((flags & EMPLOYED) == 0)
            return steps(say(LUTHAS, "Hello I'm Luthas, I run the banana plantation here."),
                    menu(SELECT, labels("Could you offer me employment on your plantation?", ANNOYING),
                            steps(me("Could you offer me employment on your plantation?"), act(() -> employ(q, p) ? null : steps(END)),
                                    say(LUTHAS, "Yes, I can sort something out. There's a crate ready to be loaded onto the ship."),
                                    say(LUTHAS, "You wouldn't believe the demand for bananas from Wydin's shop over in Port Sarim. I think this is the third crate I've shipped him this month.."),
                                    say(LUTHAS, "If you could fill it up with bananas, I'll pay you 30 gold.")),
                            annoying()));
        if (bananas(flags) >= CRATE_CAPACITY)
            return steps(me("I've filled a crate with bananas."), say(LUTHAS, "Well done, here's your payment."), act(() -> pay(q, p, n) ? null : steps(END)),
                    menu(SELECT, labels("Will you pay me for another crate full?", "Thank you, I'll be on my way.", DELIVERED_TO, ANNOYING),
                            steps(me("Will you pay me for another crate full?"), say(LUTHAS, "Yes certainly."),
                                    say(LUTHAS, "If you go outside you should see the old crate has been loaded on to the ship, and there is another empty crate in its place.")),
                            steps(me("Thank you, I'll be on my way.")), deliveredTo(), annoying()));
        return steps(say(LUTHAS, "Have you completed your task yet?"),
                menu(SELECT, labels("What did I have to do again?", "No, the crate isn't full yet...", DELIVERED_TO, ANNOYING),
                        steps(me("What did I have to do again?"), say(LUTHAS, "There's a crate ready to be loaded onto the ship. If you could fill it up with bananas, I'll pay you 30 gold.")),
                        steps(me("No, the crate isn't full yet..."), say(LUTHAS, "Well come back when it is.")), deliveredTo(), annoying()));
    }
    private static List<Step> annoying() {
        return steps(me(ANNOYING), say(LUTHAS, "Well I know her pretty well. She doesn't cause me any trouble any more."),
                say(LUTHAS, "She doesn't even search my export crates any more. She knows they only contain bananas."),
                me("Really? How interesting. Whereabouts do you send those to?"),
                say(LUTHAS, "There is a little shop over in Port Sarim that buys them up by the crate. I believe it is run by a man called Wydin."));
    }
    private static List<Step> deliveredTo() { return steps(me(DELIVERED_TO), say(LUTHAS, "I sell them to Wydin who runs a grocery store in Port Sarim.")); }
    private static boolean employ(Native950QPiratesTreasure q, Player p) {
        if (!q.begun(p) || q.flag(p, EMPLOYED)) return false;
        int stage = q.stage(p), next = q.questFlags(p) | EMPLOYED;
        if (!q.legalRow(stage, next)) return false;
        q.set(p, stage, next);
        return true;
    }
    /**
     * 30 coins for a full crate, into the money pouch ({@link Native950QPiratesTreasure.Coins}); the crate is shipped (a stashed
     * rum goes with it to Wydin's store - the rum can only have been stashed at stage 1) and a new one stands in its place.
     */
    private static boolean pay(Native950QPiratesTreasure q, Player p, NPC n) {
        if (!q.begun(p)) return false;
        final int stage = q.stage(p), flags = q.questFlags(p);
        if (bananas(flags) < CRATE_CAPACITY || (flags & EMPLOYED) == 0) return false;
        final int next = (flags & ~CRATE_BITS) | ((flags & RUM_STASHED) != 0 ? RUM_SHIPPED : 0);
        if (!q.legalRow(stage, next)) return false;
        final Native950QPiratesTreasure.Coins c = Native950QPiratesTreasure.coins(p, 30);
        boolean paid = Native950QuestExchange.exchange(p, new Item[0], c.with(), () -> q.word(p),
                () -> Native950QuestReach.nearNpc(p, n) && q.at(p, stage) && q.questFlags(p) == flags && c.current(), () -> { c.credit(); q.set(p, stage, next); });
        if (!paid) p.sendMessage(NO_ROOM);
        return paid;
    }

    // ================================================================================================ Zembo
    static void zembo(Native950QPiratesTreasure q, Player p, NPC n) {
        q.verifyCacheBindings();
        start(p, n, () -> steps(say(n.getId(), "Hey, are you wanting to try some of my fine wines and spirits? All brewed locally on Karamja."),
                menu("Choose an option:", labels("Yes, please.", "No, thank you."),
                        steps(act(() -> { openStore(p, n); return steps(END); })),
                        steps(me("No, thank you.")))));
    }
    private static ShopViewer store, ironStore;
    /**
     * Karamja Wines, Spirits, and Beers (wiki: Zembo's pub; stock beer 10, Karamjan rum 10, jug of wine 10; the rum is
     * never bought back). The 950 roster ({@code shops-950.json}) routes no store for Zembo - the live world places
     * id 22710, whose only option is Talk to - so this quest opens the store his transcript's "Yes, please." opens,
     * on the ordinary native shop screen (prices from the client's own price rules, {@link Native950ShopPrices}).
     */
    static synchronized ShopViewer store(boolean ironman) {
        if (store == null) {
            ShopPojo pojo = new Gson().fromJson("{\"shopId\":0,\"name\":\"Karamja Wines, Spirits, and Beers\",\"npcIds\":[" + ZEMBO + "," + ZEMBO_RETAIL + "],"
                    + "\"items\":[{\"id\":" + BEER + ",\"amount\":10},{\"id\":" + RUM + ",\"amount\":10,\"noBuyback\":true},{\"id\":" + JUG_OF_WINE + ",\"amount\":10}]}", ShopPojo.class);
            store = new ShopViewer(pojo);
            ironStore = new ShopViewer((ShopPojo) pojo.clone());
        }
        return ironman ? ironStore : store;
    }
    private static void openStore(Player p, NPC n) {
        if (!Native950QuestReach.nearNpc(p, n)) return;
        Native950Shops.verifyCacheBindings();
        p.stopAll(true, true);
        if (p.getDialogueManager().getDialogue() != null || !Native950QuestReach.nearNpc(p, n)) return;
        boolean iron = p.isIronMan() || p.isHCIronMan() || p.isNoviceIronMan() || p.isExpertIronMan() || p.isIntermediateIronMan();
        ShopViewer s = store(iron);
        s.addPlayer(p);
        if (Native950ShopUi.viewing(p) == s) { Native950ShopTransactions.bindMerchant(p, n); Native950FaceLock.lock(p, n); }
    }

    // ================================================================================================ Wydin
    static void wydin(Native950QPiratesTreasure q, Player p, NPC n) { q.verifyCacheBindings(); start(p, n, () -> wydinScript(q, p, n)); }

    private static List<Step> wydinScript(Native950QPiratesTreasure q, Player p, NPC n) {
        if (!q.begun(p)) return steps(END);
        if (q.flag(p, HIRED))
            return steps(say(WYDIN, "Is it nice and tidy round the back now?"),
                    menu(SELECT, labels("Yes, can I work out front now?", "Yes, are you going to pay me yet?", "No, it's a complete mess.", "Can I buy something please?"),
                            steps(me("Yes, can I work out front now?"), say(WYDIN, "No, I'm the one who works here.")),
                            steps(me("Yes, are you going to pay me yet?"), say(WYDIN, "Umm... No, not yet.")),
                            steps(me("No, it's a complete mess."), say(WYDIN, "Ah well, it'll give you something to do, won't it.")),
                            steps(me("Can I buy something please?"), say(WYDIN, "Yes, of course."), shop(p, n))));
        return steps(say(WYDIN, "Welcome to my food store! Would you like to buy anything?"),
                menu(SELECT, labels("Yes please.", "No, thank you.", "What can you recommend?", "Can I get a job here?"),
                        steps(me("Yes please."), shop(p, n)),
                        steps(me("No, thank you.")),
                        steps(me("What can you recommend?"), say(WYDIN, "We have this really exotic fruit all the way from Karamja. It's called a banana."),
                                menu("Select an option", labels("Hmm, I think I'll try one.", "I don't like the sound of that."),
                                        steps(me("Hmm, I think I'll try one."), say(WYDIN, "Great, you might as well take a look at the rest of my wares as well."), shop(p, n)),
                                        steps(me("I don't like the sound of that."), say(WYDIN, "Well, it's your choice, but I do recommend them.")))),
                        job(q, p, "Can I get a job here?")));
    }
    /** Wydin's Food Store, through the transcript owner's shop action (the roster's store 2187). */
    private static Step shop(Player p, NPC n) { return act(() -> { Native950TranscriptActions.shop(p, n); return steps(END); }); }
    /** "Can I get a job here?" - hired only with a white apron on you. */
    private static List<Step> job(Native950QPiratesTreasure q, Player p, String asked) {
        return steps(me(asked), say(WYDIN, "Well, you're keen, I'll give you that. Okay, I'll give you a go. Have you got your own white apron?"),
                act(() -> carriesApron(p)
                        ? steps(me("Yes, I have one right here."), act(() -> hire(q, p) ? null : steps(END)),
                                say(WYDIN, "Wow - you are well prepared! You're hired. Go through to the back and tidy up for me, please."))
                        : steps(me("No, I haven't."), say(WYDIN, "Well, you can't work here unless you have a white apron. Health and safety regulations, you understand."),
                                me("Where can I get one of those?"), say(WYDIN, "Well, I get all of mine over at the clothing shop in Varrock. They sell them cheap there."),
                                say(WYDIN, "Oh, and I'm sure that I've seen a spare one over in Gerrant's fish store somewhere. It's the little place just north of here."))));
    }
    private static boolean hire(Native950QPiratesTreasure q, Player p) {
        if (!q.begun(p) || !carriesApron(p)) return false;
        if (q.flag(p, HIRED)) return true;
        int stage = q.stage(p), next = q.questFlags(p) | HIRED;
        if (!q.legalRow(stage, next)) return false;
        q.set(p, stage, next);
        return true;
    }
    /** The back-room door from the shop side, for anyone Wydin will not let through yet. */
    static void doorRefusal(Native950QPiratesTreasure q, Player p, WorldObject door) {
        NPC w = null;
        for (NPC n : World.getNPCs()) if (Native950QPiratesTreasure.wydin(n) && !n.hasFinished() && !n.isDead()) { w = n; break; }
        boolean hired = q.flag(p, HIRED);
        String refusal = hired ? "Can you put your white apron on before going in there, please?" : "Hey, you can't go in there. Only employees of the grocery store can go in.";
        if (w == null) { p.sendMessage(refusal); return; }
        final NPC wydin = w;
        BooleanSupplier guard = () -> Native950QuestReach.ready(p) && p.matches(DOOR_OUTSIDE) && World.containsNPC(wydin) && !wydin.hasFinished();
        Supplier<List<Step>> script = () -> {
            if (hired) return steps(say(WYDIN, refusal));
            if (!q.begun(p)) return steps(say(WYDIN, refusal), me("Sorry, I didn't realise."));
            return steps(say(WYDIN, refusal), menu(SELECT, labels("Well, can I get a job here?", "Sorry, I didn't realise."),
                    job(q, p, "Well, can I get a job here?"), steps(me("Sorry, I didn't realise."))));
        };
        p.getDialogueManager().startDialogue(new Native950QuestScript(script, guard));
    }
    /** Transcript "Searching the banana crate" (Wydin's back room). */
    static void wydinCrate(Native950QPiratesTreasure q, Player p, WorldObject crate) {
        p.sendMessage("There are a lot of bananas in the crate.");
        if (q.flag(p, RUM_SHIPPED)) {
            final int stage = q.stage(p), flags = q.questFlags(p), next = flags & ~RUM_SHIPPED;
            BooleanSupplier same = () -> Native950QuestReach.beside(p, crate) && q.at(p, stage) && q.questFlags(p) == flags;
            if (q.legalRow(stage, next)) {
                if (Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(RUM, 1)}, () -> q.word(p), same, () -> q.set(p, stage, next)))
                    p.sendMessage("You find your bottle of rum in amongst the bananas.");
                else if (p.getInventory().getFreeSlots() == 0) {
                    WorldTile feet = new WorldTile(p);
                    if (Native950QuestExchange.exchange(p, new Item[0], new Item[0], () -> q.word(p), same,
                            () -> { q.set(p, stage, next); Native950QuestGroundItems.spawnPrivate(p, RUM, 1, feet); })) {
                        p.sendMessage("You find your bottle of rum in amongst the bananas.");
                        p.sendMessage("The karamjan rum falls to the floor.");
                    }
                }
            }
        }
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(menu("Do you want to take a banana?", labels("Yes.", "No."),
                steps(act(() -> {
                    if (!Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(BANANA, 1)}, () -> 0L, () -> Native950QuestReach.beside(p, crate), () -> { }))
                        p.sendMessage(NO_ROOM);
                    return null;
                })), steps())), () -> Native950QuestReach.beside(p, crate)));
    }

    // ================================================================================================ the pirate message
    /** Transcript:Pirate message; reading it at stage 2 advances the quest (wiki "Chest key (Pirate's Treasure)" trivia). */
    static void read(Native950QPiratesTreasure q, Player p) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(
                act(() -> { if (q.at(p, KEY_GIVEN)) q.set(p, MESSAGE_READ, q.questFlags(p)); return null; }),
                box(MESSAGE_TEXT)), () -> Native950QuestReach.ready(p)));
    }
}
