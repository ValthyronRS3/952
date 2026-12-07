package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * One simulated player of the living-world population: a display name, an account (archetype, levels,
 * combat style, ironman or not), a look and a personality. The pool is generated from a fixed seed, so
 * the same "regulars" come back after every restart and a friends-list entry keeps meaning the same
 * player. Nothing here touches the world; {@link #apply} configures a fresh native bot actor.
 */
final class Native950LivePersona {
    enum Archetype { NEWCOMER, ADVENTURER, VETERAN, MAXED, COMPLETIONIST, SKILLER }
    enum Style { MELEE, RANGED, MAGIC, NECRO }

    static final int SKILL_COUNT = 29;
    static final long POOL_SEED = 950_2026_1003L;
    static final int POOL_SIZE = 2000;

    final int index;
    final String key, username, display;
    final long seed;
    final Archetype archetype;
    final Style style;
    final boolean male, ironman;
    final int homeCity;
    final int[] levels = new int[SKILL_COUNT];
    final double[] progress = new double[SKILL_COUNT];
    /** 0..1 personality dials. */
    final double chatty, social, emotive, afk, focus, fashion, wealth;
    final boolean runner;
    final Native950LiveChat.Style typing;
    final int hair, beard, hairColour, skin, topColour, legsColour, feetColour;

    private Native950LivePersona(int index, long seed, String display, int homeCity, Random r, Map<String, int[]> hairCatalog) {
        this.index = index; this.seed = seed; this.display = display; this.homeCity = homeCity;
        key = String.format(Locale.ROOT, "p%04d", index);
        username = Native950Bots.NAME_PREFIX + key;
        archetype = archetype(homeCity, r);
        int s = r.nextInt(100);
        style = s < 34 ? Style.MELEE : s < 54 ? Style.RANGED : s < 74 ? Style.MAGIC : Style.NECRO;
        male = r.nextInt(100) < 64;
        ironman = display.startsWith("Iron") || display.startsWith("HC ") || display.startsWith("GIM ") || r.nextInt(100) < 6;
        chatty = Math.pow(r.nextDouble(), 1.6);
        social = r.nextDouble();
        emotive = Math.pow(r.nextDouble(), 2.2);
        afk = Math.pow(r.nextDouble(), 1.4);
        focus = 0.25 + r.nextDouble() * 0.75;
        fashion = r.nextDouble();
        wealth = archetype == Archetype.NEWCOMER ? r.nextDouble() * 0.2 : archetype == Archetype.ADVENTURER ? 0.1 + r.nextDouble() * 0.4
                : archetype == Archetype.SKILLER ? 0.2 + r.nextDouble() * 0.5 : 0.4 + r.nextDouble() * 0.6;
        runner = r.nextInt(100) < 80;
        typing = new Native950LiveChat.Style(r);
        int[] hairs = hairCatalog.get(male ? "hair0" : "hair1"), beards = hairCatalog.get("beard0"), colours = hairCatalog.get("colours");
        hair = hairs[r.nextInt(hairs.length)];
        beard = male && r.nextInt(100) < 55 ? beards[r.nextInt(beards.length)] : male ? 14 : -1;
        hairColour = colours[r.nextInt(colours.length)];
        int[] skins = {9, 8, 7, 0, 1, 2, 3, 4, 5, 6, 10, 11};
        int skinRoll = r.nextInt(100);
        skin = skinRoll < 70 ? skins[r.nextInt(6)] : skins[r.nextInt(skins.length)];
        topColour = r.nextInt(30); legsColour = r.nextInt(30); feetColour = r.nextInt(6);
        levels(r);
        // A Prifddinas regular has finished Plague's End.
        if (homeCity == Native950LiveCity.PRIFDDINAS) for (int skill : PLAGUES_END) if (levels[skill] < 75) levels[skill] = 75 + r.nextInt(24);
    }

    /** Home-city archetype mix: Lumbridge is full of new characters, Varrock/Edgeville skew veteran. */
    private static Archetype archetype(int city, Random r) {
        int[][] mix = {
                {44, 26, 12, 9, 3, 6},   // Lumbridge
                {7, 22, 28, 26, 11, 6},  // Varrock + Grand Exchange
                {12, 30, 25, 19, 6, 8},  // Falador
                {7, 24, 30, 25, 8, 6},   // Edgeville
                {24, 34, 18, 12, 4, 8},  // Draynor Village
                {14, 34, 22, 15, 6, 9},  // Al Kharid
                {6, 26, 30, 25, 8, 5},   // Yanille
                {7, 33, 31, 19, 5, 5},   // East Ardougne (thieving)
                {7, 27, 26, 22, 6, 12},  // Seers' Village (flax, yews)
                {6, 30, 30, 20, 6, 8},   // Catherby (fishing, cooking)
                {0, 0, 40, 42, 18, 0},   // Prifddinas (Plague's End accounts only)
                {9, 30, 28, 22, 6, 5},   // Taverley (summoning, herblore)
                {24, 30, 22, 15, 4, 5},  // Burthorpe
                {4, 30, 34, 24, 6, 2},   // Canifis (slayer)
                {26, 34, 18, 11, 3, 8},  // Port Sarim + Rimmington
                {2, 16, 30, 32, 12, 8}}; // Fort Forinthry (skilling hub)
        int roll = r.nextInt(100), at = 0;
        int[] row = mix[Math.max(0, Math.min(mix.length - 1, city))];
        for (int i = 0; i < row.length; i++) { at += row[i]; if (roll < at) return Archetype.values()[i]; }
        return Archetype.ADVENTURER;
    }

    private static final int NECROMANCY = 28;
    private static final int[] COMBAT_SKILLS = {Skills.ATTACK, Skills.STRENGTH, Skills.DEFENCE, Skills.HITPOINTS,
            Skills.RANGE, Skills.MAGIC, Skills.PRAYER, Skills.SUMMONING, NECROMANCY};
    /** The skills whose real cap is 120. */
    private static final int[] MASTER_SKILLS = {Skills.DUNGEONEERING, Skills.SLAYER, Skills.FARMING, Skills.HERBLORE,
            Skills.INVENTION, Skills.ARCHAEOLOGY, NECROMANCY};
    private static final int[] GATHER_SKILLS = {Skills.MINING, Skills.SMITHING, Skills.WOODCUTTING, Skills.FISHING,
            Skills.COOKING, Skills.CRAFTING, Skills.FLETCHING, Skills.FIREMAKING, Skills.THIEVING, Skills.AGILITY,
            Skills.RUNECRAFTING, Skills.HUNTER, Skills.DIVINATION, Skills.CONSTRUCTION, Skills.HERBLORE, Skills.FARMING};

    private static boolean combatSkill(int skill) { for (int c : COMBAT_SKILLS) if (c == skill) return true; return false; }
    private static int between(Random r, int lo, int hi) { return lo >= hi ? lo : lo + r.nextInt(hi - lo + 1); }

    private void levels(Random r) {
        int main = style == Style.MELEE ? Skills.ATTACK : style == Style.RANGED ? Skills.RANGE : style == Style.MAGIC ? Skills.MAGIC : NECROMANCY;
        int combatTop;
        switch (archetype) {
            case NEWCOMER: combatTop = between(r, 1, 30); break;
            case ADVENTURER: combatTop = between(r, 35, 80); break;
            case VETERAN: combatTop = between(r, 78, 99); break;
            case SKILLER: combatTop = 1; break;
            default: combatTop = 99;
        }
        for (int skill = 0; skill < SKILL_COUNT; skill++) {
            int level;
            boolean combat = combatSkill(skill);
            switch (archetype) {
                case NEWCOMER: level = r.nextInt(100) < 55 ? 1 : between(r, 1, 20); break;
                case ADVENTURER: level = r.nextInt(100) < 12 ? between(r, 1, 15) : between(r, 20, 72); break;
                case VETERAN: level = r.nextInt(100) < 6 ? between(r, 30, 60) : between(r, 60, 98); break;
                case SKILLER: level = combat ? 1 : r.nextInt(100) < 10 ? between(r, 10, 40) : between(r, 45, 98); break;
                default: level = 99;
            }
            if (combat && archetype != Archetype.SKILLER && archetype != Archetype.MAXED && archetype != Archetype.COMPLETIONIST)
                level = Math.max(1, Math.min(99, combatTop - r.nextInt(Math.max(1, combatTop / 3 + 1))));
            levels[skill] = Math.max(1, Math.min(99, level));
            progress[skill] = r.nextDouble();
        }
        if (archetype != Archetype.MAXED && archetype != Archetype.COMPLETIONIST && archetype != Archetype.SKILLER) {
            // Each style trains its own weapon skills; a ranger does not have a high strength by accident.
            levels[main] = Math.min(99, combatTop);
            if (style == Style.MELEE) levels[Skills.STRENGTH] = Math.max(1, combatTop - r.nextInt(4));
            levels[Skills.DEFENCE] = Math.max(1, Math.min(99, combatTop - r.nextInt(10)));
            levels[Skills.HITPOINTS] = Math.max(10, Math.min(99, combatTop - r.nextInt(6)));
            for (int other : new int[]{Skills.ATTACK, Skills.STRENGTH, Skills.RANGE, Skills.MAGIC, NECROMANCY})
                if (other != main && !(style == Style.MELEE && other == Skills.STRENGTH))
                    levels[other] = Math.max(1, Math.min(levels[other], combatTop - 5 - r.nextInt(Math.max(1, combatTop))));
        }
        if (archetype == Archetype.SKILLER) {
            levels[Skills.HITPOINTS] = 10; levels[Skills.PRAYER] = between(r, 1, 30);
            for (int i = 0, n = 1 + r.nextInt(4); i < n; i++) levels[GATHER_SKILLS[r.nextInt(GATHER_SKILLS.length)]] = 99;
        }
        levels[Skills.HITPOINTS] = Math.max(10, levels[Skills.HITPOINTS]);
        if (archetype == Archetype.MAXED || archetype == Archetype.COMPLETIONIST) {
            int masters = archetype == Archetype.MAXED ? r.nextInt(4) : 3 + r.nextInt(5);
            for (int i = 0; i < masters; i++) levels[MASTER_SKILLS[r.nextInt(MASTER_SKILLS.length)]] = between(r, 100, 120);
            for (int skill = 0; skill < SKILL_COUNT; skill++) if (levels[skill] >= 99) progress[skill] = r.nextDouble() * 0.6;
        }
        // Invention unlocks at 80 crafting/divination/smithing; below that it stays at 1.
        if (levels[Skills.CRAFTING] < 80 || levels[Skills.DIVINATION] < 80 || levels[Skills.SMITHING] < 80) levels[Skills.INVENTION] = 1;
    }

    int level(int skill) { return levels[skill]; }
    boolean maxed() { for (int skill = 0; skill < SKILL_COUNT; skill++) if (levels[skill] < 99) return false; return true; }
    int nineties() { int n = 0; for (int level : levels) if (level >= 99) n++; return n; }

    /** Native stats, look and equipment. Runs inside the bot initializer before the first appearance. */
    void apply(Player p, int[] wornIds) {
        if (male) p.getAppearence().male(); else p.getAppearence().female();
        p.getAppearence().setHairStyle(hair);
        if (male) p.getAppearence().setBeardStyle(beard);
        p.getAppearence().setHairColor(hairColour);
        p.getAppearence().setSkinColor(skin);
        p.getAppearence().setTopColor(topColour);
        p.getAppearence().setLegsColor(legsColour);
        p.getAppearence().setBootsColor(feetColour);
        for (int skill = 0; skill < SKILL_COUNT; skill++) {
            int level = Math.max(1, Math.min(120, levels[skill]));
            double xp = Skills.getXPForLevel(skill, level);
            if (level < 99) {
                double next = Skills.getXPForLevel(skill, level + 1);
                xp += (next - xp) * Math.min(0.97, progress[skill]);
            } else xp += Math.min(200_000_000 - xp, progress[skill] * 2_000_000);
            p.getSkills().setXpWithoutRefresh(skill, Math.min(200_000_000, xp));
            p.getSkills().setLevelWithoutRefresh(skill, level);
        }
        p.setHitpoints(p.getMaxHitpoints());
        p.setDisplayName(display);
        p.setRun(runner);
        for (int slot = 0; slot < wornIds.length; slot++) if (wornIds[slot] > 0)
            p.getEquipment().getItems().set(slot, new com.rs.game.item.Item(wornIds[slot], slot == Native950LiveGear.AMMO ? Native950LiveGear.AMMO_STACK : 1));
    }

    @Override public String toString() { return display + " (" + archetype.name().toLowerCase(Locale.ROOT) + ", " + style.name().toLowerCase(Locale.ROOT) + ")"; }

    // ------------------------------------------------------------------ deterministic pool + name registry

    private static List<Native950LivePersona> pool;
    private static final Map<String, String> DISPLAY_BY_USERNAME = new HashMap<>();
    private static final Map<String, String> USERNAME_BY_DISPLAY = new HashMap<>();

    /** City share of the pool, matching the default population targets (Native950LiveCity order). */
    static final int[] HOME_WEIGHTS = {34, 62, 38, 34, 26, 26, 14, 32, 22, 20, 34, 14, 18, 12, 32, 30};

    /** Plague's End (Prifddinas access): 75 in each of these. */
    private static final int[] PLAGUES_END = {Skills.AGILITY, Skills.CONSTRUCTION, Skills.CRAFTING, Skills.DUNGEONEERING,
            Skills.HERBLORE, Skills.MINING, Skills.PRAYER, Skills.RANGE, Skills.SUMMONING, Skills.WOODCUTTING};
    boolean mayVisit(int city) {
        if (city != Native950LiveCity.PRIFDDINAS) return true;
        for (int skill : PLAGUES_END) if (levels[skill] < 75) return false;
        return true;
    }

    static synchronized List<Native950LivePersona> pool() {
        if (pool != null) return pool;
        Map<String, int[]> hairs = hairCatalog();
        Random r = new Random(POOL_SEED);
        Set<String> taken = new HashSet<>(reservedAccountNames());
        List<Native950LivePersona> list = new ArrayList<>(POOL_SIZE);
        int weightSum = 0; for (int w : HOME_WEIGHTS) weightSum += w;
        for (int i = 0; i < POOL_SIZE; i++) {
            long seed = r.nextLong();
            Random own = new Random(seed);
            String name;
            int attempts = 0;
            do { name = Names.generate(own); attempts++; }
            while ((canonical(name) == null || taken.contains(canonical(name)) || collidesWithAccount(canonical(name))
                    || canonical(name).contains("bot")) && attempts < 200);
            if (attempts >= 200) name = "Adventurer " + i % 1000;
            taken.add(canonical(name));
            int roll = own.nextInt(weightSum), city = 0;
            for (int c = 0, at = 0; c < HOME_WEIGHTS.length; c++) { at += HOME_WEIGHTS[c]; if (roll < at) { city = c; break; } }
            Native950LivePersona persona = new Native950LivePersona(i, seed, name, city, own, hairs);
            list.add(persona);
            DISPLAY_BY_USERNAME.put(persona.username, persona.display);
            USERNAME_BY_DISPLAY.put(canonical(persona.display), persona.username);
        }
        pool = Collections.unmodifiableList(list);
        return pool;
    }

    /** The persona display name for a reserved bot username, or null for anything else. */
    static String displayFor(String username) {
        if (username == null || !Native950Bots.reservedName(username)) return null;
        pool();
        synchronized (Native950LivePersona.class) { return DISPLAY_BY_USERNAME.get(username.trim().toLowerCase(Locale.ROOT)); }
    }
    /** The reserved bot username behind a persona display name, or null. */
    static String usernameFor(String display) {
        String canonical = canonical(display);
        if (canonical == null) return null;
        pool();
        synchronized (Native950LivePersona.class) { return USERNAME_BY_DISPLAY.get(canonical); }
    }
    static String canonical(String name) {
        try { return Native950Save.canonicalUsername(name); } catch (RuntimeException invalid) { return null; }
    }

    /** Local account names must never be worn by a simulated player. Save files are SHA-256(canonical name). */
    private static Set<String> reservedAccountNames() {
        Set<String> names = new HashSet<>();
        String path = System.getenv("OPENNXT_PLAYER_SAVE_PATH");
        if (path == null || path.trim().isEmpty()) return names;
        try {
            Path dir = Paths.get(path);
            if (!Files.isDirectory(dir)) return names;
            Set<String> files = new HashSet<>();
            try (java.util.stream.Stream<Path> listing = Files.list(dir)) { listing.forEach(f -> files.add(f.getFileName().toString().toLowerCase(Locale.ROOT))); }
            ACCOUNT_FILES = files;
        } catch (Exception unreadable) { /* No local save directory to protect. */ }
        return names;
    }
    private static Set<String> ACCOUNT_FILES = Collections.emptySet();
    static boolean collidesWithAccount(String canonical) {
        if (ACCOUNT_FILES.isEmpty() || canonical == null) return false;
        try {
            StringBuilder hex = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256").digest(canonical.getBytes(StandardCharsets.US_ASCII)))
                hex.append(Character.forDigit((b >>> 4) & 15, 16)).append(Character.forDigit(b & 15, 16));
            return ACCOUNT_FILES.contains(hex + ".950");
        } catch (Exception impossible) { return false; }
    }

    /** Verified 950 hair/beard kits and hair palette (the Hairdresser's own proved catalogue). */
    private static Map<String, int[]> hairCatalog() {
        List<Integer> hair0 = new ArrayList<>(), hair1 = new ArrayList<>(), beard0 = new ArrayList<>(), colours = new ArrayList<>();
        try (InputStream in = Native950LivePersona.class.getResourceAsStream("/native950/hairdresser-950.tsv")) {
            if (in != null) try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.startsWith("#") || line.isEmpty()) continue;
                    String[] f = line.split("\t");
                    if (f[0].equals("style")) {
                        int gender = Integer.parseInt(f[1]), category = Integer.parseInt(f[2]), kit = Integer.parseInt(f[4]);
                        if (category == 3 && gender == 0) beard0.add(kit);
                        else if (category <= 2) (gender == 0 ? hair0 : hair1).add(kit);
                    } else if (f[0].equals("colour")) colours.add(Integer.parseInt(f[2]));
                }
            }
        } catch (Exception unreadable) { /* fall back to the engine defaults below */ }
        if (hair0.isEmpty()) hair0.add(3);
        if (hair1.isEmpty()) hair1.add(48);
        if (beard0.isEmpty()) beard0.add(14);
        if (colours.isEmpty()) colours.add(3);
        hair0.remove(Integer.valueOf(0)); hair1.remove(Integer.valueOf(45)); // keep a few bald players, not half of them
        Map<String, int[]> map = new HashMap<>();
        map.put("hair0", toArray(hair0)); map.put("hair1", toArray(hair1)); map.put("beard0", toArray(beard0)); map.put("colours", toArray(colours));
        return map;
    }
    private static int[] toArray(List<Integer> values) { int[] out = new int[values.size()]; for (int i = 0; i < out.length; i++) out[i] = values.get(i); return out; }

    // ------------------------------------------------------------------ RuneScape-style display names

    static final class Names {
        private Names() { }
        static final String[] FIRST = {"Jake", "Emma", "Liam", "Sophie", "Noah", "Mia", "Ethan", "Chloe", "Lucas", "Ava",
                "Mason", "Ella", "Logan", "Zoe", "Ryan", "Lily", "Tyler", "Grace", "Dylan", "Ruby", "Kyle", "Amber",
                "Jordan", "Megan", "Connor", "Holly", "Josh", "Katie", "Sam", "Beth", "Max", "Erin", "Ben", "Jess", "Tom",
                "Amy", "Dan", "Kim", "Chris", "Nina", "Alex", "Rosa", "Matt", "Lena", "Nick", "Tara", "Owen", "Ivy", "Luke",
                "Faye", "Sean", "Gwen", "Joel", "Iris", "Mark", "Jade", "Cole", "Nora", "Finn", "Elle", "Rory", "Maya",
                "Jack", "Anna", "Dave", "Lucy", "Pete", "Kate", "Gary", "Sara", "Hank", "Vera", "Rick", "Dora"};
        static final String[] ADJ = {"Dark", "Iron", "Shadow", "Frost", "Storm", "Blood", "Night", "Silver", "Golden",
                "Crimson", "Lunar", "Solar", "Mystic", "Rune", "Wild", "Lost", "Lazy", "Happy", "Sleepy", "Grumpy", "Salty",
                "Spicy", "Crispy", "Fluffy", "Tiny", "Big", "Mega", "Hyper", "Silent", "Swift", "Brave", "Lucky", "Noble",
                "Fierce", "Mad", "Holy", "Grim", "Ancient", "Cosmic", "Feral", "Elder", "Zen", "Chill", "Sneaky", "Sad",
                "Angry", "Hungry", "Clumsy", "Jolly", "Soggy", "Rusty", "Dusty", "Pure", "Toxic", "Royal"};
        static final String[] NOUN = {"Blade", "Wolf", "Fang", "Heart", "Soul", "Hunter", "Slayer", "Mage", "Archer",
                "Knight", "Rogue", "Bear", "Fox", "Hawk", "Viper", "Lion", "Tiger", "Panda", "Potato", "Noodle", "Pickle",
                "Muffin", "Waffle", "Taco", "Nugget", "Biscuit", "Pancake", "Cookie", "Cabbage", "Turnip", "Goblin", "Gnome",
                "Dwarf", "Troll", "Imp", "Chicken", "Duck", "Penguin", "Wizard", "Pirate", "Ninja", "Viking", "Farmer",
                "Miner", "Smith", "Chef", "Fisher", "Raven", "Ghost", "Ember", "Spud", "Bagel", "Toast", "Kebab", "Pie",
                "Owl", "Frog", "Moose", "Otter", "Sloth", "Badger", "Walrus", "Yeti", "Golem", "Druid", "Monk", "Bard"};
        static final String[] TITLE = {"Captain", "Lord", "Lady", "Sir", "Dame", "King", "Queen", "Mr", "Mrs", "Dr",
                "Uncle", "Auntie", "Baron", "Count", "Chief", "Saint", "Prof", "Big", "Lil", "Old"};
        static final String[] SYL1 = {"Zy", "Ka", "Vex", "Ny", "Zeph", "Au", "Ky", "Dra", "Ae", "Lu", "Xa", "Ri", "Sa",
                "Mor", "Tal", "Ver", "El", "Fen", "Cor", "Ish", "Jae", "Rho", "Tey", "Ul", "Va", "Wyn", "Qu", "Os", "Bel", "Cae"};
        static final String[] SYL2 = {"rox", "elith", "xx", "ara", "yr", "relius", "ra", "ven", "lyn", "mir", "dor",
                "nix", "ros", "is", "an", "eth", "ion", "oth", "us", "ix", "en", "ia", "or", "ael", "yx", "ith", "ane"};
        static final String[] GAMER = {"Pker", "Skiller", "Maxed", "Pvmer", "Afker", "Grinder", "Clueless", "Merchant",
                "Sk1ller", "Pk3r", "Noob", "Pro", "Main", "Alt", "Gamer", "Legend"};
        static final String[] WORD = {"Seraphic", "Tenacity", "Euphoria", "Solace", "Requiem", "Nebula", "Zenith",
                "Paradox", "Serenity", "Valkyrie", "Phantasm", "Obsidian", "Ethereal", "Mirage", "Elysium", "Arcadia",
                "Nirvana", "Odyssey", "Rhapsody", "Equinox", "Galaxy", "Horizon", "Infinity", "Labyrinth", "Momentum",
                "Nostalgia", "Oblivion", "Pinnacle", "Quasar", "Reverie", "Spectre", "Tempest", "Utopia", "Vortex"};

        static String generate(Random r) {
            int pattern = r.nextInt(100);
            String name;
            if (pattern < 18) name = FIRST[r.nextInt(FIRST.length)] + number(r);
            else if (pattern < 34) name = ADJ[r.nextInt(ADJ.length)] + (r.nextBoolean() ? " " : "") + NOUN[r.nextInt(NOUN.length)];
            else if (pattern < 43) name = TITLE[r.nextInt(TITLE.length)] + " " + (r.nextBoolean() ? NOUN[r.nextInt(NOUN.length)] : FIRST[r.nextInt(FIRST.length)]);
            else if (pattern < 55) name = SYL1[r.nextInt(SYL1.length)] + SYL2[r.nextInt(SYL2.length)] + (r.nextInt(4) == 0 ? number(r) : "");
            else if (pattern < 62) name = WORD[r.nextInt(WORD.length)] + (r.nextInt(3) == 0 ? number(r) : "");
            else if (pattern < 70) name = (r.nextBoolean() ? "Iron " : r.nextInt(3) == 0 ? "HC " : r.nextBoolean() ? "Iron" : "GIM ")
                    + (r.nextBoolean() ? FIRST[r.nextInt(FIRST.length)] : NOUN[r.nextInt(NOUN.length)]);
            else if (pattern < 76) name = (r.nextBoolean() ? FIRST[r.nextInt(FIRST.length)] : ADJ[r.nextInt(ADJ.length)]) + " " + GAMER[r.nextInt(GAMER.length)];
            else if (pattern < 82) name = lower(NOUN[r.nextInt(NOUN.length)] + NOUN[r.nextInt(NOUN.length)]) + (r.nextInt(3) == 0 ? number(r) : "");
            else if (pattern < 87) name = FIRST[r.nextInt(FIRST.length)] + " " + (char) ('A' + r.nextInt(26));
            else if (pattern < 91) name = "x " + NOUN[r.nextInt(NOUN.length)] + " x";
            else if (pattern < 95) name = leet(ADJ[r.nextInt(ADJ.length)] + NOUN[r.nextInt(NOUN.length)], r);
            else name = FIRST[r.nextInt(FIRST.length)] + "the" + NOUN[r.nextInt(NOUN.length)];
            name = name.replaceAll("[^A-Za-z0-9 -]", "").replaceAll(" +", " ").trim();
            if (name.length() > 12) name = name.substring(0, 12).trim();
            if (name.endsWith("-")) name = name.substring(0, name.length() - 1);
            return name;
        }
        private static String lower(String s) { return s.length() < 2 ? s : s.charAt(0) + s.substring(1).toLowerCase(Locale.ROOT); }
        private static String number(Random r) {
            int kind = r.nextInt(10);
            if (kind < 3) return Integer.toString(1985 + r.nextInt(25));
            if (kind < 5) return String.format(Locale.ROOT, "%02d", r.nextInt(100));
            if (kind < 7) return Integer.toString(1 + r.nextInt(999));
            if (kind < 8) return " " + (1 + r.nextInt(99));
            return "";
        }
        private static String leet(String s, Random r) {
            StringBuilder out = new StringBuilder();
            for (char c : s.toCharArray()) {
                char l = Character.toLowerCase(c);
                if (r.nextInt(3) == 0 && "aeiost".indexOf(l) >= 0) out.append("4310574".charAt("aeiost".indexOf(l)));
                else out.append(c);
            }
            return out.toString();
        }
    }
}
