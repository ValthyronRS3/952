package com.rs.game.player.client;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.regex.Pattern;

/**
 * What the living-world population says. Pure text: no world access, no sending. The brain decides
 * when a line is due; this class owns the lines, the per-persona typing style and the rule-based
 * answers to a nearby human's public chat or private messages.
 *
 * <p>Most players in a real city are silent most of the time, so every pool here is meant to be
 * drawn rarely. Lines are lower-case and short, like quick keyboard chat, and the stylizer adds
 * each persona's own habits (case, abbreviations, punctuation, the occasional typo).
 */
final class Native950LiveChat {
    private Native950LiveChat() { }

    enum Topic {
        GREET, GREET_REPLY, BYE, THANKS, GZ, LAUGH, LEVEL_LOW, LEVEL_SELF, LEVEL_BIG, BANK_IDLE, GE_TRADE, GE_IDLE,
        WOODCUT, MINE, FISH, SMITH, COOK, CRAFT, FIREMAKE, THIEVE, COMBAT, NEWBIE, RANDOM, AGREE, FLAX, PORTABLES,
        STAR, EVIL_TREE, RAID, DEMON, EVENT_REPLY, EVENT_DONE,
        ANSWER_IDK, BOT_DENY, TRADE_REPLY, PM_REPLY, PM_BUSY, FOLLOWED, DEATH, DANCE, ARRIVE, SHOP, AFK_BACK
    }

    static final String[] SKILL_NAMES = {"attack", "defence", "strength", "constitution", "ranged", "prayer", "magic",
            "cooking", "woodcutting", "fletching", "fishing", "firemaking", "crafting", "smithing", "mining", "herblore",
            "agility", "thieving", "slayer", "farming", "runecrafting", "hunter", "construction", "summoning",
            "dungeoneering", "divination", "invention", "archaeology", "necromancy"};
    static final String[] SKILL_SHORT = {"att", "def", "str", "hp", "range", "pray", "mage", "cook", "wc", "fletch",
            "fish", "fm", "crafting", "smithing", "mining", "herb", "agil", "thieving", "slayer", "farming", "rc",
            "hunter", "con", "summ", "dung", "div", "invention", "arch", "necro"};

    private static String[] p(String... lines) { return lines; }

    private static final String[][] POOLS = new String[Topic.values().length][];
    static {
        POOLS[Topic.GREET.ordinal()] = p("hi", "hey", "hello", "yo", "sup", "hey all", "hi guys", "o/", "heya", "hiya",
                "hey everyone", "evening all", "morning", "yo yo", "hello there", "\\o");
        POOLS[Topic.GREET_REPLY.ordinal()] = p("hey", "hi", "yo", "heya", "o/", "hey there", "sup", "hello", "hiya", "hey :)",
                "yo whats up", "hi hi");
        POOLS[Topic.BYE.ordinal()] = p("gtg", "cya", "bye all", "gn all", "brb", "logging off", "later guys", "peace",
                "gotta go eat", "bed time", "cya guys", "night all", "gtg cya", "bye!");
        POOLS[Topic.THANKS.ordinal()] = p("ty", "thanks", "thx", "ty!", "tyty", "cheers", "thank u", "ty :)", "ty guys");
        POOLS[Topic.GZ.ordinal()] = p("gz", "grats", "gratz", "gz!", "nice gz", "gz man", "congrats", "gzz", "gz :)",
                "ooo gz", "gz gz", "grats!", "nice one");
        POOLS[Topic.LAUGH.ordinal()] = p("lol", "lmao", "haha", "rofl", "xD", "lool", ":P", "hahaha", "lul", "lol true");
        POOLS[Topic.LEVEL_LOW.ordinal()] = p("ding", "lvl up", "{skill} lvl up", "{level} {skill}", "ding {level}", "yay");
        POOLS[Topic.LEVEL_SELF.ordinal()] = p("finally {level} {skill}!", "{level} {skill} :D", "yesss {level}", "woo {level}",
                "{level} {skill} finally", "ding", "ding {level}", "lets goo {level} {skill}", "{level}!!", "{skill} lvl up :)",
                "level {level} {skill} woo");
        POOLS[Topic.LEVEL_BIG.ordinal()] = p("99 {skill}!!!", "FINALLY 99 {skill}", "omg 99 {skill}", "99 {skill} lets gooo",
                "99 {skill} :D :D", "thats 99 {skill} done");
        POOLS[Topic.BANK_IDLE.ordinal()] = p("brb", "afk", "anyone else lagging?", "this bank is packed lol",
                "anyone know a good money maker?", "bank full again lol", "so bored", "what should i train next",
                "need to sort my bank", "forgot my food again", "where did i put my ring", "anyone selling bonds?",
                "rip my cash stack", "back", "hmm", "need more bank space", "why is my bank such a mess",
                "lf someone to skill with", "any clans recruiting?", "lf clan", "how long till dxp", "w2 is so busy rn",
                "what world is the star on?", "evil tree spawned anywhere?", "anyone doing dnds?", "1 sec", "k back",
                "time for a break", "just one more trip", "ugh", "anyone got a spare spade");
        POOLS[Topic.GE_TRADE.ordinal()] = p("selling {item} {price} ea", "buying {item} {price}", "wts {item}", "wtb {item}",
                "pc {item}?", "anyone selling {item}?", "need {item} asap", "b> {item}", "s> {item}", "selling {item} cheap",
                "buying all {item}", "trade me if u have {item}", "{item} offer wont go through ugh", "wtb {item} {price}",
                "selling {item}, pm me", "anyone got {item} to sell?");
        POOLS[Topic.GE_IDLE.ordinal()] = p("ge so laggy", "prices crashing lol", "flipping is dead", "dxp soon?",
                "how much is a bond rn", "new update tomorrow?", "anyone doing dnd?", "this offer is taking forever",
                "ge tax is killing me", "item prices are crazy", "rip my offers", "w2 is mental", "merch life",
                "anyone want to split a bond?", "my offers never fill", "cheapest place for runes?", "pvm prices so high");
        POOLS[Topic.WOODCUT.ordinal()] = p("these trees go so fast", "chop chop", "wc is so slow", "come on log",
                "bird nest!", "afk wc is the best", "just a few more logs", "my arms hurt lol", "timber!",
                "someone stole my tree", "nice spot this", "need a better hatchet", "{skill} xp so slow");
        POOLS[Topic.MINE.ordinal()] = p("rocks keep getting taken", "mining so slow", "need a better pick", "gem!",
                "afk mining ftw", "why are there no rocks", "stone spirit pls", "ore ore ore", "this rock is mine",
                "ugh depleted", "anyone know a better mine");
        POOLS[Topic.FISH.ordinal()] = p("fish fish fish", "spot moved again", "need more bait", "afk fishing ftw",
                "caught one!", "fish arent biting", "so relaxing", "fishing spot keeps moving");
        POOLS[Topic.SMITH.ordinal()] = p("bars bars bars", "smithing is so expensive", "+5 takes forever",
                "just need a few more bars", "clang clang", "smithing xp is nice", "heat it up again lol",
                "who decided smithing needs so many bars");
        POOLS[Topic.COOK.ordinal()] = p("burnt another one", "cooking xp is so good", "lunch time", "smells good lol",
                "no more burning pls", "cooking cape soon", "this range is cursed");
        POOLS[Topic.CRAFT.ordinal()] = p("crafting is relaxing", "cut gems all day", "glass blowing ftw",
                "almost done with this batch", "crafting xp is so slow", "need more materials");
        POOLS[Topic.FIREMAKE.ordinal()] = p("fire!", "burn baby burn", "fm is so fast", "out of logs already",
                "fire line lol", "anyone got a tinderbox");
        POOLS[Topic.THIEVE.ordinal()] = p("stunned again ugh", "caught again lol", "these guards hit hard",
                "thieving is so annoying", "free coins", "coin pouches full", "not again", "my wallet is full lol");
        POOLS[Topic.COMBAT.ordinal()] = p("need food", "afk combat", "come at me", "rip my hp", "this drop sucks",
                "easy xp", "abilities so op", "need a better weapon", "finally a good drop", "ouch", "they hit hard lol",
                "keep spawning pls", "anyone else killing these?");
        POOLS[Topic.NEWBIE.ordinal()] = p("how do i get out of lumbridge", "where is the bank?", "how do i train",
                "what should i do first", "how do i make money", "where are the cows", "just started", "first day playing",
                "how do i teleport", "how do i get to varrock", "where do i get a hatchet", "how do i get a pickaxe",
                "what does the lodestone do", "is this game hard", "how do i cook", "any tips for a new player?");
        POOLS[Topic.RANDOM.ordinal()] = p("this game is so addicting", "brb food", "i should be sleeping", "afk",
                "whats the best money maker", "anyone wanna do bosses later?", "any clans recruiting?", "lf clan",
                "how long till dxp", "new quest is good", "necro is so op", "zamorak is easy now", "w84 anyone?",
                "shooting star soon?", "warbands soon", "just got a pet!", "rng hates me", "drop rates are so bad",
                "i miss old rs", "remember 2007 lol", "whats everyone training", "comp cape soon",
                "im broke", "ironman btw", "anyone doing rasial?", "arch glacor anyone?", "slayer task done finally",
                "need a new hobby lol", "afk for a bit", "lagging so bad", "whats the time", "back from dinner",
                "who else is grinding for max", "this music is a bop", "i love this city", "doing my dailies",
                "vis wax time", "anyone done the new update?", "invention is so confusing", "arch is my fav skill");
        POOLS[Topic.AGREE.ordinal()] = p("ikr", "fr", "true", "same", "lol same", "facts", "yep", "agreed", "yeah",
                "for real", "this", "yea");
        POOLS[Topic.ANSWER_IDK.ordinal()] = p("idk", "no idea", "dunno", "not sure", "check the wiki", "google it",
                "idk sorry", "no clue tbh", "wiki it lol", "ask someone else lol");
        POOLS[Topic.BOT_DENY.ordinal()] = p("lol im not a bot", "beep boop", "no u", "?", "bot? me? lol", "im just afk",
                "real person here", "imagine thinking im a bot", "nah", "rude lol", "everyone is a bot except me",
                "if i was a bot id be maxed");
        POOLS[Topic.TRADE_REPLY.ordinal()] = p("?", "what u want", "no ty", "not selling", "im busy sorry", "what",
                "trade for what?", "no thanks", "?? what", "huh", "not trading rn", "what do u need");
        POOLS[Topic.PM_REPLY.ordinal()] = p("hi?", "who is this", "hey", "sup", "do i know u?", "?", "hello",
                "hi how r u", "yo whats up", "hey whats up", "hi :)");
        POOLS[Topic.PM_BUSY.ordinal()] = p("busy rn sorry", "cant talk, training", "brb", "in the middle of something",
                "talk later?", "kinda busy");
        POOLS[Topic.FOLLOWED.ordinal()] = p("why are u following me", "stop following me lol", "can i help u",
                "lol stalker", "u lost?", "?", "u need something?");
        POOLS[Topic.DEATH.ordinal()] = p("rip", "nooo", "how did i die", "lag", "ugh", "rip me", "well that happened");
        POOLS[Topic.DANCE.ordinal()] = p("dance party!", "woo", "\\o/", ":D", "party time", "lets dance", "yay");
        POOLS[Topic.ARRIVE.ordinal()] = p("back", "im back", "hi again", "re", "back :)");
        POOLS[Topic.SHOP.ordinal()] = p("so expensive", "shop is out of stock again", "why is everything so pricey",
                "finally got it", "hmm what to buy");
        POOLS[Topic.AFK_BACK.ordinal()] = p("back", "k back", "sorry was afk", "back, what did i miss", "re");
        POOLS[Topic.FLAX.ordinal()] = p("flax flax flax", "picking flax for bowstrings", "this field never ends", "need 1k more flax",
                "flax is so relaxing lol", "anyone spinning?", "someone took my flax", "bowstrings are money");
        POOLS[Topic.PORTABLES.ordinal()] = p("ty for the range", "whos got a portable range?", "range up!", "crafter up", "fletcher up",
                "thanks for the portables", "range is about to run out", "anyone got a well?", "town hall bonus xp ftw",
                "fort is so busy today", "love the fort xp boost", "portables at fort ftw", "deploying a range");
        // World events (Shooting Star, Evil Tree, Goblin Raids, Demon Flash Mobs): the crowd's own small talk.
        POOLS[Topic.STAR.ordinal()] = p("dust dust dust", "how long till sprite", "ty for calling", "need more dust for the shop", "hot star lol",
                "afk star time", "anyone know the next star?", "star sprite pet when", "this layer is taking forever", "first star today",
                "gonna get a telescope", "ty caller", "busy star", "love stars", "ez dust");
        POOLS[Topic.EVIL_TREE.ordinal()] = p("chop the roots!", "roots back up", "who has kindling", "light it up", "nurture it", "this tree is huge",
                "almost dead", "gogo chop", "kindling for days", "ty leprechaun", "tree is burning lol");
        POOLS[Topic.RAID.ordinal()] = p("kill the raiders", "goblins again lol", "hollowtoof up", "got one!", "where are they all", "ez raid",
                "goblins stole my seeds", "for the farmers!", "wheres yodri");
        POOLS[Topic.DEMON.ordinal()] = p("kill imps first", "prayer up", "demon is protected, kill the minions", "this thing hits hard", "nice dps",
                "anyone got a healer?", "eat eat eat", "blacks down", "boss is open!", "so many people here");
        POOLS[Topic.EVENT_REPLY.ordinal()] = p("omw", "ty", "ty for call", "gogogo", "on my way", "nice", "coming", "what size?", "where?", "brb going",
                "ty!", "oo nice", "lets go", "on it");
        POOLS[Topic.EVENT_DONE.ordinal()] = p("gg", "gg all", "ty all", "gg ez", "ty for the call", "cya", "gg wp", "nice one", "ggs");
    }

    static final String[] ITEMS = {"yew logs", "magic logs", "feathers", "rune bars", "coal", "nature runes",
            "blood runes", "sharks", "rocktails", "super restores", "prayer pots", "overloads", "bonds",
            "dragon bones", "frost dragon bones", "big bones", "uncut diamonds", "flax", "bowstrings", "vis wax",
            "necrite ore", "elder logs", "summer pies", "sailfish", "grimy torstol", "seers ring", "dragon arrows",
            "pure essence", "soul runes", "ectoplasm", "zamorak brews", "saradomin brews", "salmon", "tuna",
            "green dragonhide", "willow logs", "iron ore", "mithril bars", "gold bars", "cannonballs"};
    static final String[] PRICES = {"100", "150", "200", "250", "300", "400", "500", "1k", "1.2k", "2k", "5k", "10k",
            "50k", "100k", "1m", "2.5m", "ge", "ge+5%", "ge-5%", "mid"};
    static final String[] MONEY_TIPS = {"pvm is the best money", "try divination, energy sells well", "do your dailies",
            "vis wax every day", "slayer bosses", "farm runs are nice money", "flip stuff at the ge", "do rasial",
            "arch glacor is good gp", "make summer pies", "crystal geodes lol", "tan hides in al kharid",
            "fletch bows and sell them", "kill green dragons", "idk i just skill tbh"};
    static final String[] CONTENT = {"necromancy", "the zamorak fight", "rasial", "the new quest", "arch glacor",
            "araxxor", "the elite dungeons", "croesus", "kerapac", "telos", "vorago", "solak", "archaeology",
            "invention", "the wilderness events", "city of um", "fort forinthry", "the new skilling stuff"};
    static final String[] COMPLAINTS = {"rng is so bad today", "this game is so grindy", "my internet is dying",
            "why is everything so expensive", "so many people here today", "lag is real", "i need sleep",
            "work tomorrow ugh", "my bank is a mess", "drop rates are a joke"};

    static String pick(String[] pool, Random random) { return pool[random.nextInt(pool.length)]; }
    static String line(Topic topic, Random random) { return pick(POOLS[topic.ordinal()], random); }

    /** Fills {skill}, {level}, {item}, {price} placeholders. */
    static String fill(String text, Random random, int skill, int level) {
        String out = text;
        if (out.contains("{skill}")) out = out.replace("{skill}", random.nextInt(3) == 0 ? SKILL_NAMES[skill] : SKILL_SHORT[skill]);
        if (out.contains("{level}")) out = out.replace("{level}", Integer.toString(level));
        if (out.contains("{item}")) out = out.replace("{item}", pick(ITEMS, random));
        if (out.contains("{price}")) out = out.replace("{price}", pick(PRICES, random));
        return out;
    }

    // ------------------------------------------------------------------ typing style

    /** Per-persona keyboard habits. Built once from the persona seed so a player always "types" the same way. */
    static final class Style {
        final int caseMode;          // 0 lower, 1 sentence, 2 Leading caps on every word (rare)
        final double abbreviate, typo, exclaim;
        final boolean trailingDots, useEffects;
        final int colour, effect;
        Style(Random r) {
            int c = r.nextInt(100);
            caseMode = c < 70 ? 0 : 1;
            abbreviate = r.nextDouble() * 0.9;
            typo = 0.02 + r.nextDouble() * 0.07;
            exclaim = r.nextDouble() * 0.25;
            trailingDots = r.nextInt(12) == 0;
            useEffects = r.nextInt(14) == 0;
            colour = useEffects ? r.nextInt(12) : 0;
            effect = useEffects ? r.nextInt(6) : 0;
        }
    }

    private static final String[][] ABBREVIATIONS = {
            {"you", "u"}, {"your", "ur"}, {"you're", "ur"}, {"are", "r"}, {"thanks", "ty"}, {"please", "pls"},
            {"okay", "ok"}, {"because", "cuz"}, {"though", "tho"}, {"really", "rly"}, {"probably", "prob"},
            {"people", "ppl"}, {"something", "smth"}, {"tonight", "tonite"}, {"what", "wat"}, {"don't", "dont"},
            {"i'm", "im"}, {"can't", "cant"}, {"that's", "thats"}, {"it's", "its"}};

    /** One finished chat message in this persona's habits. Returns the text and, separately, an optional correction. */
    static String[] stylize(String raw, Style style, Random random) {
        String text = raw.trim();
        if (text.isEmpty()) return new String[]{text, null};
        if (random.nextDouble() < style.abbreviate) {
            StringBuilder out = new StringBuilder();
            for (String word : text.split(" ")) {
                String replaced = word;
                for (String[] a : ABBREVIATIONS) if (word.equalsIgnoreCase(a[0]) && random.nextInt(3) != 0) { replaced = a[1]; break; }
                out.append(out.length() == 0 ? "" : " ").append(replaced);
            }
            text = out.toString();
        }
        String correction = null;
        if (text.length() > 6 && random.nextDouble() < style.typo) {
            String[] words = text.split(" ");
            int longest = -1;
            for (int i = 0; i < words.length; i++) if (words[i].length() >= 4 && words[i].matches("[A-Za-z]+") && (longest < 0 || random.nextBoolean())) longest = i;
            if (longest >= 0) {
                String w = words[longest];
                int at = 1 + random.nextInt(w.length() - 2);
                String typo = w.substring(0, at) + w.charAt(at + 1) + w.charAt(at) + w.substring(at + 2);
                if (!typo.equalsIgnoreCase(w)) {
                    words[longest] = typo;
                    if (random.nextInt(3) != 0) correction = "*" + w.toLowerCase(Locale.ROOT);
                    text = String.join(" ", words);
                }
            }
        }
        switch (style.caseMode) {
            case 0: text = text.toLowerCase(Locale.ROOT); break;
            case 1: text = Character.toUpperCase(text.charAt(0)) + text.substring(1); break;
            default: {
                StringBuilder out = new StringBuilder();
                for (String word : text.split(" ")) out.append(out.length() == 0 ? "" : " ")
                        .append(word.isEmpty() ? word : Character.toUpperCase(word.charAt(0)) + word.substring(1));
                text = out.toString();
            }
        }
        if (style.trailingDots && !text.endsWith("?") && random.nextInt(3) == 0) text += "...";
        else if (random.nextDouble() < style.exclaim && Character.isLetter(text.charAt(text.length() - 1))) text += "!";
        if (text.length() > 80) text = text.substring(0, 80);
        return new String[]{text, correction};
    }

    // ------------------------------------------------------------------ conversations between personas

    /** A short exchange: speakers alternate A, B, A, ... Each entry is a pool of possible lines. */
    static final class Exchange {
        final String[][] turns;
        Exchange(String[]... turns) { this.turns = turns; }
    }

    static final List<Exchange> EXCHANGES;
    static {
        List<Exchange> list = new ArrayList<>();
        list.add(new Exchange(POOLS[Topic.GREET.ordinal()], POOLS[Topic.GREET_REPLY.ordinal()],
                p("how u doing?", "hows it going", "whatcha up to?", "wyd"),
                p("good, just training", "not bad, grinding {skill}", "bored lol", "same old", "just banking", "chilling", "skilling as usual")));
        list.add(new Exchange(p("whats ur {skill} lvl?", "what {skill} are u?", "hows ur {skill} going?"),
                p("{level}", "{level} lol", "like {level}", "{level}, slowly"), p("nice", "oh nice", "im only {level2}", "same-ish", "ez"),
                p("lol", "ty", "u'll get there", "gl")));
        list.add(new Exchange(p("any good money makers?", "how do u make money?", "best gp/h rn?"), MONEY_TIPS,
                p("thanks", "ty", "hmm ok", "worth a try")));
        list.add(new Exchange(p("u tried {content} yet?", "what do u think of {content}?", "done {content}?"),
                p("yeah its fun", "not yet", "too hard for me lol", "yeah its great", "meh", "loved it", "doing it later"),
                p("same", "nice", "fair", "lol")));
        list.add(new Exchange(p("wanna do {content} later?", "u free later?", "up for some pvm later?"),
                p("sure", "cant tonight", "maybe", "yeah why not", "nah too tired", "sure, pm me"), p("k", "cool", "np", "sounds good")));
        list.add(new Exchange(COMPLAINTS, POOLS[Topic.AGREE.ordinal()]));
        list.add(new Exchange(p("anyone else lagging?", "is it lagging for u?", "server lag?"),
                p("nope", "a bit", "yeah", "fine for me", "little bit"), p("weird", "must be me then", "ugh")));
        list.add(new Exchange(p("nice cape", "where did u get that", "like the outfit"),
                p("ty", "thanks :)", "took forever lol", "ty, grinded for it"), p("worth it", "nice", "gj")));
        list.add(new Exchange(p("how long u been playing?", "u play osrs too?", "since when u play?"),
                p("since 2006 lol", "like 10 years", "on and off since 07", "just came back", "few months", "too long lol"),
                p("same lol", "nice", "oh wow", "respect")));
        EXCHANGES = Collections.unmodifiableList(list);
    }

    static String fillConversation(String text, Random random, int skill, int level) {
        String out = text.replace("{content}", pick(CONTENT, random)).replace("{level2}", Integer.toString(Math.max(1, level - 1 - random.nextInt(25))));
        return fill(out, random, skill, level);
    }

    // ------------------------------------------------------------------ answering a nearby human

    enum Heard { GREETING, BYE, THANKS, GZ, BOT, QUESTION, TRADE, LAUGH, OTHER }

    private static final Pattern GREETING = Pattern.compile("^(hi+|hey+|hello+|yo+|sup|hiya|heya|howdy|o/|\\\\o|hai|helo|good (morning|evening|afternoon))\\b.*");
    private static final Pattern BYE = Pattern.compile(".*\\b(bye|cya|gtg|gn|good night|later all|see ya)\\b.*");
    private static final Pattern THANKS = Pattern.compile(".*\\b(ty|thanks|thx|thank you|cheers)\\b.*");
    private static final Pattern GZ = Pattern.compile(".*\\b(gz|grats|gratz|congrats|congratulations)\\b.*");
    private static final Pattern BOT = Pattern.compile(".*\\b(bots?|botting|botter|npc|npcs|afk farm|macro|macroing)\\b.*");
    private static final Pattern TRADE = Pattern.compile(".*\\b(buying|selling|wts|wtb|trade me|anyone sell|anyone buy|pc)\\b.*");
    private static final Pattern LAUGH = Pattern.compile(".*\\b(lol|lmao|haha+|rofl|xd|lul)\\b.*");
    private static final Pattern QUESTION_START = Pattern.compile("^(how|where|what|who|why|when|is|are|can|does|do|did|any|anyone|should|which|r u|u |would|will)\\b.*");

    static Heard classify(String text) {
        String t = text.toLowerCase(Locale.ROOT).trim();
        if (BOT.matcher(t).matches()) return Heard.BOT;
        if (GZ.matcher(t).matches()) return Heard.GZ;
        if (GREETING.matcher(t).matches()) return Heard.GREETING;
        if (BYE.matcher(t).matches()) return Heard.BYE;
        if (TRADE.matcher(t).matches()) return Heard.TRADE;
        if (t.contains("?") || QUESTION_START.matcher(t).matches()) return Heard.QUESTION;
        if (THANKS.matcher(t).matches()) return Heard.THANKS;
        if (LAUGH.matcher(t).matches()) return Heard.LAUGH;
        return Heard.OTHER;
    }

    /** The place a question asks about, as a landmark tag a city understands, or null. */
    static String placeAsked(String text) {
        String t = " " + text.toLowerCase(Locale.ROOT).replaceAll("[^a-z' ]", " ") + " ";
        String[][] keys = {
                {" ge ", "ge"}, {"grand exchange", "ge"}, {"lodestone", "lodestone"}, {" lode", "lodestone"},
                {"bank", "bank"}, {"furnace", "furnace"}, {"smelt", "furnace"}, {"anvil", "anvil"}, {"smith", "anvil"},
                {"range", "range"}, {"cook", "range"}, {"fishing", "fish"}, {" fish", "fish"}, {"mine", "mine"},
                {"mining", "mine"}, {" ore", "mine"}, {"willow", "willow"}, {" yew", "yew"}, {" oak", "oak"},
                {"maple", "maple"}, {"tree", "tree"}, {"woodcut", "tree"}, {" wc ", "tree"}, {"general store", "shop"},
                {"shop", "shop"}, {"store", "shop"}, {"church", "church"}, {"altar", "church"}, {"pray", "church"},
                {"castle", "castle"}, {"palace", "castle"}, {"fountain", "fountain"}, {" cow", "cows"},
                {"chicken", "chickens"}, {"goblin", "goblins"}, {"tanner", "tanner"}, {" tan ", "tanner"},
                {"spinning", "spin"}, {" spin", "spin"}, {"pottery", "pottery"}, {" pub", "pub"}, {" inn", "pub"},
                {" bar ", "pub"}, {"stall", "stalls"}, {"market", "stalls"}, {"museum", "museum"}, {" park", "park"},
                {"party room", "party"}, {" jail", "jail"}, {"dungeon", "dungeon"}, {"wildy", "wilderness"},
                {"wilderness", "wilderness"}, {"varrock", "varrock"}, {"falador", "falador"}, {" fally", "falador"},
                {"lumbridge", "lumbridge"}, {"lumby", "lumbridge"}, {"edgeville", "edgeville"}, {" edge ", "edgeville"},
                {"draynor", "draynor"}, {"al kharid", "alkharid"}, {"alkharid", "alkharid"}, {"barbarian", "barbarians"},
                {"guard", "guards"}, {"spider", "spiders"}, {" rat", "rats"}, {"workshop", "anvil"}, {"artisan", "anvil"},
                {"thiev", "stalls"}, {"slayer", "slayer"}, {"wise old man", "wiseoldman"}, {" hair", "hairdresser"},
                {"yanille", "yanille"}, {"ardougne", "ardougne"}, {" ardy", "ardougne"}, {"seers", "seers"}, {"catherby", "catherby"},
                {"prifddinas", "prif"}, {" prif", "prif"}, {"taverley", "taverley"}, {" tav ", "taverley"}, {"burthorpe", "burthorpe"},
                {" burth", "burthorpe"}, {"canifis", "canifis"}, {"port sarim", "sarim"}, {" sarim", "sarim"}, {"rimmington", "rimmington"},
                {"forinthry", "fort"}, {" fort ", "fort"}, {" flax", "flax"}, {"obelisk", "obelisk"}, {"summoning", "summoning"},
                {"portable", "portables"}, {" guild", "guild"}, {"knight", "knights"}, {"house portal", "house"}, {" poh", "poh"},
                {"seren", "seren"}, {"crafting guild", "crafting"}, {"camelot", "camelot"}, {" zoo", "zoo"}, {" docks", "docks"},
                {"zombie", "zombies"}, {"raptor", "slayer"}};
        for (String[] k : keys) if (t.contains(k[0])) return k[1];
        return null;
    }

    private static final String[] COMPASS = {"east", "north-east", "north", "north-west", "west", "south-west", "south", "south-east"};

    static String compass(int dx, int dy) {
        double angle = Math.atan2(dy, dx);
        int octant = (int) Math.round(angle / (Math.PI / 4));
        return COMPASS[(octant + 8) % 8];
    }

    /** A believable direction answer from where the persona stands. */
    static String direction(String placeName, int dx, int dy, Random random) {
        int distance = Math.max(Math.abs(dx), Math.abs(dy));
        if (distance <= 4) return pick(new String[]{"its right here lol", "ur standing next to it", "right here", "look around lol"}, random);
        String dir = compass(dx, dy);
        String near = distance < 20 ? pick(new String[]{"just ", "a bit ", "little bit ", ""}, random) : distance > 60 ? pick(new String[]{"far ", "quite far ", "all the way "}, random) : "";
        String[] forms = {placeName + " is " + near + dir + " of here", "go " + near + dir, near + dir + ", follow the road",
                placeName + "? head " + dir, "its " + near + dir + " i think", dir + " from here", "just go " + dir + " lol"};
        return pick(forms, random);
    }

    static String generalAnswer(String text, Random random, int combat, int total) {
        String t = text.toLowerCase(Locale.ROOT);
        if (t.contains("money") || t.contains("gp") || t.contains("rich")) return pick(MONEY_TIPS, random);
        if (t.contains("level") || t.contains("lvl") || t.contains("combat")) return pick(new String[]{"im " + combat, "cb " + combat, total + " total", combat + " cb lol"}, random);
        if (t.contains("world") || t.contains(" w")) return pick(new String[]{"this one lol", "idk", "check the world list"}, random);
        if (t.contains("how long") || t.contains("play")) return pick(new String[]{"since 2006 lol", "few years", "too long", "on and off"}, random);
        if (t.contains("train") || t.contains("xp")) return pick(new String[]{"depends on ur level", "check the wiki guide", "do quests first", "slayer is good", "afk skills are nice"}, random);
        if (t.contains("quest")) return pick(new String[]{"wiki has guides", "do the easy ones first", "idk which", "cooks assistant lol"}, random);
        if (t.contains("how are") || t.contains("how r") || t.contains("hows it")) return pick(new String[]{"good u?", "not bad", "tired lol", "alright", "grinding"}, random);
        return line(Topic.ANSWER_IDK, random);
    }
}
