package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.Locale;

/**
 * SKILLS15 Smithing: the Blast Furnace Foreman's conversation, transcribed from the RS3 wiki "Transcript:Blast Furnace Foreman"
 * (fetched 4 Oct 2026) - replacing the earlier two-line chat choice menu. It shows the Blast Furnace Plan (interface 29) with
 * the transcript's blinking crosses, takes the 2,500-coin fee (1,250 with a ring of charos (a), wiki Blast Furnace), sells the
 * blast fusion hammer for 1,000,000 coins after While Guthix Sleeps (wiki Blast Furnace Foreman "Stock", gate coded as one
 * predicate: open while the quest is not native) and buys it back for 1,000,000 ("Using a blast fusion hammer on him").
 * Lines are the transcript's; the fee lines with the charos discount and the level-60 claims of a player without it are
 * APPROX (the transcript does not cover them).
 */
final class Native950SmithingSkills15Foreman {
    private Native950SmithingSkills15Foreman() { }
    static final int FOREMAN = 2553, HAMMER = 14478, PRICE = 1_000_000;
    private static final Object ASKED = new Object();

    static boolean talk(Player p, NPC npc) {
        if (p == null || npc == null || npc.getId() != FOREMAN) return false;
        p.getDialogueManager().startDialogue(new Native950SmithingSkills15Talk(npc, FOREMAN, script(p, npc)));
        return true;
    }
    static int fee(Player p) {
        Item ring = p.getEquipment() == null ? null : p.getEquipment().getItem(Equipment.SLOT_RING);
        return ring != null && ring.getId() == Native950BlastFurnace.CHAROS_A ? Native950BlastFurnace.FEE / 2 : Native950BlastFurnace.FEE;
    }
    static String coins(int n) { return String.format(Locale.ROOT, "%,d", n); }
    static boolean asked(Player p) { return p.getTemporaryAttributtes().containsKey(ASKED); }

    static Native950SmithingSkills15Talk.Script script(Player p, NPC npc) {
        Native950SmithingSkills15Talk.Script s = new Native950SmithingSkills15Talk.Script();
        boolean asked = asked(p);
        s.npc(Native950SmithingSkills15Talk.ANGRY, "You! Get to work!");
        s.options("Select an option", "What?", "what", asked ? "Ask about blast fusion hammers." : "What would dragon metal be useful for?", asked ? "hammer-menu" : "dragon", "Okay.", "okay");
        s.anchor("what").player("What?").npc("You are here to help work the blast furnace, aren't you?");
        s.anchor("first-menu").options("Select an option", "What's the blast furnace?", "what-bf", "How can I help work the blast furnace?", "help",
                "Can I use the furnace to smelt ore?", "use", "Maybe some other time.", "later");
        s.anchor("what-bf").player("What's the blast furnace?")
                .npc("The blast furnace is the pinnacle of dwarven metal-processing! Ore goes in the top and comes out as metal bars almost at once! And it's so efficient it only takes half as much coal to purify it as a regular furnace.")
                .npc("But we've got a bit of a labour shortage at the moment, which is why I have to rely on immigrant workers to keep the furnace going. So, are you here to start work?")
                .go("first-menu");
        s.anchor("help").player("How can I help work the blast furnace?")
                .npc("The blast furnace will only work if there is a group of people keeping it going. Let me explain...")
                .action(pl -> { Native950SmithingSkills15Ui.openPlan(pl); Native950SmithingSkills15Ui.blink(pl, Native950SmithingSkills15Ui.CROSS_STOVE); })
                .npc("Firstly, the stove needs to be kept filled with coal. If this runs out the furnace will not work.")
                .action(pl -> Native950SmithingSkills15Ui.blink(pl, Native950SmithingSkills15Ui.CROSS_PUMP))
                .npc("Secondly, someone needs to operate the pump that keeps the hot air circulating through the furnace.")
                .action(pl -> Native950SmithingSkills15Ui.blink(pl, Native950SmithingSkills15Ui.CROSS_GAUGE))
                .npc("Thirdly, someone needs to keep an eye on the temperature gauge. They should tell the pumper to start or stop so that the temperature stays in the right range.")
                .action(pl -> Native950SmithingSkills15Ui.blink(pl, Native950SmithingSkills15Ui.CROSS_COGS))
                .npc("Lastly, someone needs to be on the pedals to power the conveyor belt that puts ore into the furnace.")
                .action(pl -> Native950SmithingSkills15Ui.blink(pl, -1))
                .npc("Someone will also need to be on standby with a hammer in case the machine breaks!")
                .npc("While that's going, anyone else can put their ore on the conveyor belt to have it smelted.")
                .options("Select an option", "So what do I get out of it?", "get", "Okay I'll get to work.", "work", "Maybe some other time.", "later");
        s.anchor("get").player("So what do I get out of it?")
                .npc("Keeping the furnace going is valuable experience in itself! Keeping the stove alight will train your firemaking, working the pump will train your strength, pedalling the conveyor belt will train your agility and repairing the furnace will train crafting. Plus, everyone working the furnace will get a bit of experience at smithing whenever anyone smelts ore in it.")
                .options("Select an option", "So I don't actually get paid then?", "paid", "Okay I'll get to work.", "work", "Maybe some other time.", "later");
        s.anchor("paid").player("So I don't actually get paid then?")
                .npc("I offer you the privilege of working on the greatest example of dwarven engineering and you want to be PAID? If you co-operate with a group of people you can all get your smelting done pretty quickly. Or perhaps some humans who need to do some smelting will pay you, since you humans are all so obsessed with money.");
        s.anchor("paid-menu").options("Select an option", "Okay, I'll get to work.", "work", "Maybe some other time.", "later", "No wonder you have a labour shortage if you don't pay your workers!", "shortage");
        s.anchor("shortage").player("No wonder you have a labour shortage if you don't pay your workers!")
                .npc("What would be the point of making money if I gave it all away to menial workers? I mean... Money isn't important! What about the greater glory of dwarven engineering? What about the satisfaction of helping others? What about the XP?")
                .go("paid-menu");
        s.anchor("work").player("Okay, I'll get to work.").npc("Splendid!").end();
        s.anchor("later").player("Maybe some other time.").npc("Well if you're not here to work, go hang around somewhere else!").end();
        s.anchor("use").player("Can I use the furnace to smelt ore?")
                .npc("You can, although you'll need to find some people to work it for you as well. But the furnace is very delicate so I charge a fee for anyone who doesn't have level 60 smithing.")
                .options("Select an option", "I have level 60!", "have60", "I don't have level 60.", "no60");
        s.anchor("have60").player("I have level 60!").jump(pl -> Native950BlastFurnace.realLevel(pl, Skills.SMITHING) >= 60 ? "is60" : "fee");
        s.anchor("is60").npc("A human has level 60 smithing? How extraordinary! Feel free to use the furnace. Remember, you only need half as much coal as with a regular furnace.").end();
        s.anchor("no60").player("I don't have level 60.").jump(pl -> Native950BlastFurnace.realLevel(pl, Skills.SMITHING) >= 60 ? "is60" : "fee");
        s.anchor("fee").npc("Hmm, well, I'll let you use the furnace if you want, but you must pay a fee of " + coins(fee(p)) + " coins.")
                .options("Select an option", "Okay.", "pay", "Maybe some other time.", "later");
        s.anchor("pay").player("Okay, here you are.").jump(pl -> pay(pl) ? "paid-ok" : null);
        s.anchor("paid-ok").npc("Okay, you can use the furnace for ten minutes. Remember, you only need half as much coal as with a regular furnace.").end();
        s.anchor("dragon").action(pl -> pl.getTemporaryAttributtes().put(ASKED, Boolean.TRUE))
                .npc("Well, I guess if you could find a furnace hot enough and a hammer hot enough, you could probably make it into some effective personal armour.")
                .npc("I'm afraid I can't offer any advice on the furnace, but I may be able to help out with the hammer.")
                .player("Oh, really?")
                .npc("Yes, you'll need very high heat resistance to work with difficult materials. I've got a very special type of hammer, which I hold back for experienced smiths - I call it the blast fusion hammer. It's very hard-wearing and of the utmost quality.")
                .player("And, I suppose, very expensive?")
                .npc("Quality doesn't come cheap, my friend.");
        s.anchor("hammer-menu").options("Select an option", "How much is a hammer?", "price", "I want to trade in my hammer and get some money back.", "tradein",
                "How come you have such a hammer in the first place?", "secret", "What would dragon metal be useful for?", "dragon", "Okay, thanks.", "thanks");
        s.anchor("price").npc("It costs 1,000,000 coins.")
                .options("Select an option", "Buy blast fusion hammer: 1,000,000 (1M) coins.", "buy", "I'll leave it for now, thanks.", "leave");
        s.anchor("buy").jump(pl -> buy(pl, npc) ? "bought" : null);
        s.anchor("bought").message("You hand over 1,000,000 coins for the blast fusion hammer.").end();
        s.anchor("leave").action(pl -> pl.sendMessage("You decide against making a purchase.")).end();
        s.anchor("tradein").player("I want to trade in my hammer and get some money back.")
                .npc("No problem. Just hand me the hammer you want to return and I'll tell you how much I can give you back.")
                .player("I just, er, use the hammer on you and we'll agree a price, yes?")
                .npc("Exactly!").end();
        s.anchor("secret").player("How come you have such a hammer in the first place?")
                .npc("An interesting question, which, I'm sorry to say, I can't answer. Top secret dwarven technological and industrial secrets, you see.")
                .player("Oh, sounds exciting. Come on, you can tell me...")
                .npc("Oh, okay, but keep it to yourself.")
                .player("Will do.")
                .npc("Very well. Us dwarves have been working on a series of very important metallurgical experiments. We found some quite interesting rock formations, in a place that shall remain nameless, and our experiments developed and evolved until we came up with the blast fusion hammer. The hammer is capable of working even the strongest and most magical of metals!")
                .end();
        s.anchor("thanks").player("Okay, thanks.").end();
        s.anchor("okay").player("Okay.").end();
        return s;
    }

    /** The fee from the money pouch first ("2,500 coins have been removed from your money pouch."), else backpack coins. */
    static boolean pay(Player p) {
        Native950BlastFurnace.State st = Native950BlastFurnace.state(p);
        if (Native950BlastFurnace.realLevel(p, Skills.SMITHING) >= 60 || System.currentTimeMillis() < st.accessUntil) return Native950BlastFurnace.payFee(p);
        int fee = fee(p); long pouch = p.getMoneyPouchValue();
        if (pouch >= fee) {
            p.setMoneyPouchValue(pouch - fee);
            st.accessUntil = System.currentTimeMillis() + Native950BlastFurnace.ACCESS_MS;
            p.sendMessage(coins(fee) + " coins have been removed from your money pouch.");
            return true;
        }
        return Native950BlastFurnace.payFee(p);
    }
    /** While Guthix Sleeps gates the hammer (one predicate: open while the quest is not native). */
    static String hammerRefusal(Player p) { return Native950SmithingSkills15.quest(p, "While Guthix Sleeps", "buy a blast fusion hammer"); }
    static boolean buy(Player p, NPC npc) {
        String gate = hammerRefusal(p);
        if (gate != null) { p.sendMessage(gate); return false; }
        String refusal = Native950TranscriptActions.buy(p, npc, PRICE, HAMMER, 1);
        if (refusal != null) { p.sendMessage(refusal); return false; }
        p.sendMessage("1,000,000 coins have been removed from your money pouch.");
        return true;
    }

    /** "Using a blast fusion hammer on him": 1,000,000 coins back. */
    static boolean itemOnForeman(Player p, int itemId) {
        if (itemId != HAMMER) return false;
        NPC foreman = null;
        for (NPC n : com.rs.game.World.getNPCs()) if (n != null && n.getId() == FOREMAN && p.withinDistance(n, 3)) { foreman = n; break; }
        Native950SmithingSkills15Talk.Script s = new Native950SmithingSkills15Talk.Script();
        s.npc("For that hammer I can offer you 1,000,000 coins for the trade-in. Do you accept?")
                .options("Select an option", "Yes, I'll take your offer.", "yes", "Sorry, I'll keep hold of the hammer for now.", "no");
        s.anchor("yes").player("Yes, I'll take your offer.").jump(pl -> tradeIn(pl) ? "traded" : null);
        s.anchor("traded").message("You hand over the hammer: Blast fusion hammer. And get 1,000,000 coins.").end();
        s.anchor("no").player("Sorry, I'll keep hold of the hammer for now.").end();
        p.getDialogueManager().startDialogue(new Native950SmithingSkills15Talk(foreman, FOREMAN, s));
        return true;
    }
    static boolean tradeIn(Player p) {
        long pouch = p.getMoneyPouchValue();
        if (pouch > Long.MAX_VALUE - PRICE || !p.getInventory().containsItem(HAMMER, 1)) return false;
        if (!Native950Skilling.exchange(p, new Item[]{new Item(HAMMER, 1)}, new Item[0])) return false;
        p.setMoneyPouchValue(pouch + PRICE);
        p.sendMessage("1,000,000 coins have been added to your money pouch.");
        return true;
    }
}
