package com.rs.game.player.client;

/**
 * BOSSES foundation (C0, complete): the pre-assigned module table (FOUNDATION 2.1, 3.6). Written ONCE by C0;
 * append-only; ids are never reused; nobody else edits it. A row whose class has not landed yet is "absent" in
 * {@link Native950BossRegistry} (a boss agent only adds its own module class, never this table).
 *
 * <p>Row layout: {@code {id, key, class simple name, saveBudgetBytes}}. {@code id} is the numeric module id used by the
 * tag-40 save layout (FOUNDATION 1.5; never the row index); system rows 1..13, the 34 roster "port" entries 101..134
 * in {@code understand/roster.json} order; follow-on bosses (DECISIONS #1) append new ids. {@code saveBudgetBytes} is
 * the module's tag-40 byte budget (default 128 per boss, at most {@link #MAX_BUDGET}); the sum of every budget stays
 * at most {@link #FIELD_BOUND} (asserted by {@code Native950BossContractsTest}). C0 found no dossier that needs a
 * larger budget than its row (har-aken's run state - wave, fast spawn, four style totals, crystal, run start - fits in
 * 128 bytes).
 */
final class Native950BossModuleTable {
    private Native950BossModuleTable() { }

    /** Default tag-40 budget of a boss row (bytes). */
    static final int DEFAULT_BUDGET = 128;
    /** Largest budget a row may declare (bytes). */
    static final int MAX_BUDGET = 2048;
    /** Tag-40 field bound; the sum of every row's budget must not exceed it. */
    static final int FIELD_BOUND = 16384;
    /** The module id of every test module ({@code registerTestModule}); never saved. */
    static final int TEST_MODULE_ID = 0xFFFF;

    // {id, key, class, saveBudgetBytes}
    static final Object[][] ROWS = {
        {1,  "sys:boss-instances",        "Native950BSysBossInstances",   256},   // instances: 1591/861 buttons, name prompt, expiry
        {2,  "sys:boss-rewards",          "Native950BSysBossRewards",     512},   // rewards: pet unlock items, pet bits, containers
        {3,  "sys:standing",              "Native950BSysStanding",          0},   // world-seam: standing-950.tsv rows with no module
        {4,  "sys:lair-state",            "Native950BSysLairState",       256},   // pilot pre-step
        {5,  "sys:wave-minigames",        "Native950BSysWaveMinigames",   128},   // pilot pre-step
        {6,  "sys:wilderness-areas",      "Native950BSysWildernessAreas",   0},   // wave-2 pre-step
        {7,  "sys:gwd1-dungeon",          "Native950BSysGwd1Dungeon",      64},   // wave-3 pre-step
        {8,  "sys:boss-hud",              "Native950BSysBossHud",           0},   // wave-4 pre-step
        {9,  "sys:heart-of-gielinor",     "Native950BSysHeartOfGielinor",  64},   // wave-5 pre-step
        {10, "sys:rotations-enrage",      "Native950BSysRotations",       128},   // wave-5 pre-step
        {11, "sys:world-event-scheduler", "Native950BSysWorldEvents",       0},   // wave-6 pre-step
        {12, "sys:elite-dungeons",        "Native950BSysEliteDungeons",   128},   // wave-8 pre-step
        {13, "sys:boss-portals",          "Native950BSysBossPortals",      64},   // after wave 8
        // the 34 port entries, roster.json order, ids 101.. (default budget 128 bytes each; C0 records any larger budget a dossier needs)
        {101,"general-graardor","Native950BGeneralGraardor",128}, {102,"commander-zilyana","Native950BCommanderZilyana",128},
        {103,"kree-arra","Native950BKreeArra",128}, {104,"kril-tsutsaroth","Native950BKrilTsutsaroth",128}, {105,"nex","Native950BNex",128},
        {106,"nex-angel-of-death","Native950BNexAngelOfDeath",128}, {107,"vindicta-gorvek","Native950BVindictaGorvek",128},
        {108,"helwyr","Native950BHelwyr",128}, {109,"twin-furies","Native950BTwinFuries",128}, {110,"gregorovic","Native950BGregorovic",128},
        {111,"telos","Native950BTelos",512}, {112,"vorago","Native950BVorago",256}, {113,"araxxor","Native950BAraxxor",256},
        {114,"the-magister","Native950BTheMagister",128}, {115,"legiones","Native950BLegiones",128}, {116,"solak","Native950BSolak",128},
        {117,"king-black-dragon","Native950BKingBlackDragon",64}, {118,"kalphite-queen","Native950BKalphiteQueen",64},
        {119,"exiled-kalphite-queen","Native950BExiledKalphiteQueen",64}, {120,"kalphite-king","Native950BKalphiteKing",128},
        {121,"corporeal-beast","Native950BCorporealBeast",64}, {122,"giant-mole","Native950BGiantMole",64},
        {123,"chaos-elemental","Native950BChaosElemental",64}, {124,"dagannoth-kings","Native950BDagannothKings",128},
        {125,"bork","Native950BBork",64}, {126,"queen-black-dragon","Native950BQueenBlackDragon",128},
        {127,"barrows-brothers","Native950BBarrowsBrothers",128}, {128,"rise-of-the-six","Native950BRiseOfTheSix",128},
        {129,"tztok-jad","Native950BTztokJad",128}, {130,"har-aken","Native950BHarAken",128}, {131,"demon-flash-mob","Native950BDemonFlashMob",64},
        {132,"temple-of-aminishi","Native950BTempleOfAminishi",128}, {133,"dragonkin-laboratory","Native950BDragonkinLaboratory",128},
        {134,"the-shadow-reef","Native950BTheShadowReef",128},
        {135,"dungeoneering-floor-bosses","Native950BDungeoneeringFloorBosses",128},
        {136,"dominion-tower","Native950BDominionTower",128},
        {137,"soul-wars-avatars","Native950BSoulWarsAvatars",128},
        {138,"nomad","Native950BNomad",128},
        {139,"barrelchest","Native950BBarrelchest",128},
        {140,"culinaromancer","Native950BCulinaromancer",128},
        {141,"dream-mentor-bosses","Native950BDreamMentorBosses",128},
        {142,"pest-queen","Native950BPestQueen",128},
        {145,"hermod","Native950BHermod",128}, // BOSSES10 hermod: Hermod, the Spirit of War (Rasial's Citadel)
        {150,"rasial","Native950BRasial",64},   // BOSSES10 rasial: Rasial, the First Necromancer (tag-40 unused; KC via beasts struct 48464)
        {147,"kezalam","Native950BKezalam",128}, // BOSSES10 kezalam: Kezalam, the Wanderer + Sanctum of Rebirth access
        {148,"nakatra","Native950BNakatra",128}, // BOSSES10 nakatra: Nakatra, Devourer Eternal (Sanctum of Rebirth)
        {144,"flesh-hatcher-mhekarnahz","Native950BFleshHatcherMhekarnahz",64}, // BOSSES10 mhekarnahz: module row
        {146,"kerapac","Native950BKerapac",128}, // BOSSES10 kerapac: Kerapac, the bound
        {149,"raksha","Native950BRaksha",128}, // BOSSES10 raksha: Raksha, the Shadow Colossus (Orthen Oubliette)
        {151,"zemouregal-vorkath","Native950BZemouregalVorkath",128}, // BOSSES10 vorkath: Zemouregal & Vorkath
        {152,"zamorak","Native950BZamorak",128}, // BOSSES10 zamorak: Zamorak, Lord of Chaos
        {143,"amascut","Native950BAmascut",64},   // BOSSES10 amascut: Amascut, the Devourer (slot 0 chosen mode/enrage; 64 bytes keeps the 8192 field bound for all ten bosses10 rows)
        {65, "sys:the-arc",               "Native950BSysTheArc",            0},   // big8 arc pass: The Arc (id = the arc agent's reserved number)
        {190,"sys:distractions","Native950BSysDistractions",0}, // BIG8 dnd: every Distraction and Diversion (state in feature tags 90-99, not tag 40)
        {153,"sys:player-owned-ports","Native950BSysPlayerOwnedPorts",0}, // BIG8P2 ports: pass-2 port hooks (state in feature tag 60, not tag 40)
        {165,"sys:fort-forinthry","Native950BSysFortForinthry",0}, // SKILLS11 construction: Fort Forinthry blueprints/hotspots (state in feature tag 135, not tag 40)
        {166,"sys:necromancy","Native950BSysNecromancy",0}, // SKILLS11P2 necromancy: cape spirits drawn per viewer (state in feature tag 141, not tag 40)
        {191,"arch-glacor","Native950BArchGlacor",1024}, // append-only: Glacor Front encounter and durable mode/counter state
        {200,"sys:mining","Native950BSysMining",0}, // SKILLS15 mining: Lava Flow Mine world (entrance/exit, gauges, boilers, Foreman Jaak, per-player Liquid Gold Nymph; state in feature tag 320, not tag 40)
        {202,"sys:deep-sea-fishing","Native950BSysDeepSeaFishing",0}, // SKILLS15 fishing: Deep Sea Fishing hub (state in feature tags 330/331, not tag 40)
        {205,"sys:woodcutting","Native950BSysWoodcutting",0}, // SKILLS15 woodcutting: per-player tree multilocs (Blisterwood varbit 11039; state in feature tags 345-349, not tag 40)
        {203,"sys:cooking","Native950BSysCooking",0}, // SKILLS15 cooking: breweries (vats/barrels/valves/apple barrels), brewers; state in feature tag 335, not tag 40
        {208,"sys:crafting","Native950BSysCrafting",0}, // SKILLS15 crafting: Master Crafter cape sale at 99 Crafting (no state)
        {214,"sys:thieving","Native950BSysThieving",0}, // SKILLS15 thieving: Pyramid Plunder, Thieves' Guild training, lock-outs (state in feature tags 390-394, not tag 40)
        {215,"ivar","Native950BIvar",128}, // Havenhythe: Ivar, King of Bones (Fateful portal / bone pile)
    };

    /** True for a system key ({@code sys:<name>}). */
    static boolean isSystemKey(String key) { return key != null && key.startsWith("sys:"); }

    /** The row of {@code key}, or null. */
    static Object[] row(String key) {
        if (key == null) return null;
        for (Object[] row : ROWS) if (key.equals(row[1])) return row;
        return null;
    }

    /**
     * The class simple name the naming convention gives a key (FOUNDATION 1.7): {@code Native950B<Camel>} for a roster
     * key, {@code Native950BSys<Camel>} for a system key ({@code sys:gwd1-dungeon} -> {@code Native950BSysGwd1Dungeon}).
     * Two historical system rows are shorter than their key (rotations-enrage -> {@code Native950BSysRotations},
     * world-event-scheduler -> {@code Native950BSysWorldEvents}); {@link #conventional} accepts a system class that
     * starts with {@code Native950BSys}.
     */
    static String camelClass(String key) {
        boolean system = isSystemKey(key);
        String body = system ? key.substring(4) : key;
        StringBuilder out = new StringBuilder(system ? "Native950BSys" : "Native950B");
        boolean upper = true;
        for (int i = 0; i < body.length(); i++) {
            char c = body.charAt(i);
            if (c == '-') { upper = true; continue; }
            out.append(upper ? Character.toUpperCase(c) : c);
            upper = false;
        }
        return out.toString();
    }

    /** True when a row's class name follows the naming convention of FOUNDATION 1.7. */
    static boolean conventional(String key, String simpleName) {
        if (key == null || simpleName == null) return false;
        if (isSystemKey(key)) return simpleName.startsWith("Native950BSys") && simpleName.length() > "Native950BSys".length();
        return simpleName.equals(camelClass(key)) && !simpleName.startsWith("Native950BSys") && !simpleName.startsWith("Native950Boss");
    }
}
