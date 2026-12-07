package com.rs.game.player.client;

/**
 * The QUESTS100 pass's pre-assigned module table: {catalogue key (enum 2252), class simple name} for every quest the pass
 * implements. Written once by the coordinator before the parallel wave; quest agents never edit it. A row whose class has
 * not landed yet is skipped by {@link Native950QuestRegistry} (the quest stays "not available yet").
 */
final class Native950QuestModuleTable {
    private Native950QuestModuleTable() { }

    static final Object[][] ROWS = {
        {2, "Native950QDemonSlayer"}, // Demon Slayer
        {3, "Native950QWhatsMineIsYours"}, // What's Mine is Yours
        {4, "Native950QDragonSlayer"}, // Dragon Slayer
        {7, "Native950QImpCatcher"}, // Imp Catcher
        {8, "Native950QTheKnightsSword"}, // The Knight's Sword
        {9, "Native950QPiratesTreasure"}, // Pirate's Treasure
        {15, "Native950QShieldOfArrav"}, // Shield of Arrav
        {17, "Native950QGunnarsGround"}, // Gunnar's Ground
        {18, "Native950QAnimalMagnetism"}, // Animal Magnetism
        {20, "Native950QBigChompyBirdHunting"}, // Big Chompy Bird Hunting
        {21, "Native950QBiohazard"}, // Biohazard
        {22, "Native950QCabinFever"}, // Cabin Fever
        {23, "Native950QClockTower"}, // Clock Tower
        {25, "Native950QZogreFleshEaters"}, // Zogre Flesh Eaters
        {26, "Native950QCreatureOfFenkenstrain"}, // Creature of Fenkenstrain
        {29, "Native950QDeathPlateau"}, // Death Plateau
        {30, "Native950QDesertTreasure"}, // Desert Treasure
        {31, "Native950QDeviousMinds"}, // Devious Minds
        {32, "Native950QTheDigSite"}, // The Dig Site
        {34, "Native950QDwarfCannon"}, // Dwarf Cannon
        {35, "Native950QEadgarsRuse"}, // Eadgar's Ruse
        {37, "Native950QElementalWorkshopI"}, // Elemental Workshop I
        {39, "Native950QEnakhrasLament"}, // Enakhra's Lament
        {42, "Native950QAFairyTaleIGrowingPains"}, // A Fairy Tale I - Growing Pains
        {43, "Native950QAFairyTaleIICureAQueen"}, // A Fairy Tale II - Cure a Queen
        {44, "Native950QFamilyCrest"}, // Family Crest
        {45, "Native950QTheFeud"}, // The Feud
        {46, "Native950QFightArena"}, // Fight Arena
        {47, "Native950QFishingContest"}, // Fishing Contest
        {50, "Native950QWaterfallQuest"}, // Waterfall Quest
        {53, "Native950QGhostsAhoy"}, // Ghosts Ahoy
        {55, "Native950QTheGolem"}, // The Golem
        {56, "Native950QTheGrandTree"}, // The Grand Tree
        {57, "Native950QTheHandInTheSand"}, // The Hand in the Sand
        {59, "Native950QHazeelCult"}, // Hazeel Cult
        {60, "Native950QHeroesQuest"}, // Heroes' Quest
        {61, "Native950QHolyGrail"}, // Holy Grail
        {62, "Native950QHorrorFromTheDeep"}, // Horror from the Deep
        {65, "Native950QInSearchOfTheMyreque"}, // In Search of the Myreque
        {66, "Native950QJunglePotion"}, // Jungle Potion
        {68, "Native950QLostCity"}, // Lost City
        {69, "Native950QTheLostTribe"}, // The Lost Tribe
        {71, "Native950QMakingHistory"}, // Making History
        {72, "Native950QMerlinsCrystal"}, // Merlin's Crystal
        {74, "Native950QMonksFriend"}, // Monk's Friend
        {75, "Native950QMountainDaughter"}, // Mountain Daughter
        {78, "Native950QMurderMystery"}, // Murder Mystery
        {80, "Native950QNatureSpirit"}, // Nature Spirit
        {81, "Native950QObservatoryQuest"}, // Observatory Quest
        {83, "Native950QPlagueCity"}, // Plague City
        {84, "Native950QPriestInPeril"}, // Priest in Peril
        {85, "Native950QRagAndBoneMan"}, // Rag and Bone Man
        {88, "Native950QRecruitmentDrive"}, // Recruitment Drive
        {92, "Native950QRumDeal"}, // Rum Deal
        {93, "Native950QScorpionCatcher"}, // Scorpion Catcher
        {94, "Native950QSeaSlug"}, // Sea Slug
        {97, "Native950QShadowOfTheStorm"}, // Shadow of the Storm
        {98, "Native950QSheepHerder"}, // Sheep Herder
        {99, "Native950QShiloVillage"}, // Shilo Village
        {100, "Native950QASoulsBane"}, // A Soul's Bane
        {101, "Native950QSpiritsOfTheElid"}, // Spirits of the Elid
        {103, "Native950QTaiBwoWannaiTrio"}, // Tai Bwo Wannai Trio
        {106, "Native950QTempleOfIkov"}, // Temple of Ikov
        {108, "Native950QTheTouristTrap"}, // The Tourist Trap
        {109, "Native950QWitchsHouse"}, // Witch's House
        {110, "Native950QTreeGnomeVillage"}, // Tree Gnome Village
        {111, "Native950QTribalTotem"}, // Tribal Totem
        {112, "Native950QTrollRomance"}, // Troll Romance
        {113, "Native950QTrollStronghold"}, // Troll Stronghold
        {115, "Native950QWanted"}, // Wanted!
        {116, "Native950QWatchtower"}, // Watchtower
        {121, "Native950QWhatLiesBelow"}, // What Lies Below
        {131, "Native950QWolfWhistle"}, // Wolf Whistle
        {136, "Native950QPerilsOfIceMountain"}, // Perils of Ice Mountain
        {141, "Native950QMeetingHistory"}, // Meeting History
        {142, "Native950QAllFiredUp"}, // All Fired Up
        {146, "Native950QInPyreNeed"}, // In Pyre Need
        {148, "Native950QMythsOfTheWhiteLands"}, // Myths of the White Lands
        {150, "Native950QTheTaleOfTheMuspah"}, // The Tale of the Muspah
        {153, "Native950QSweptAway"}, // Swept Away
        {154, "Native950QFurNSeek"}, // Fur 'n Seek
        {159, "Native950QDeathOfChivalry"}, // The Death of Chivalry
        {167, "Native950QBuyersAndCellars"}, // Buyers and Cellars
        {170, "Native950QTheBloodPact"}, // The Blood Pact
        {175, "Native950QStolenHearts"}, // Stolen Hearts
        {177, "Native950QDiamondInTheRough"}, // Diamond in the Rough
        {187, "Native950QOnePiercingNote"}, // One Piercing Note
        {188, "Native950QLetThemEatPie"}, // Let Them Eat Pie
        {192, "Native950QSongFromTheDepths"}, // Song from the Depths
        {194, "Native950QRuneMysteries"}, // Rune Mysteries
        {195, "Native950QRuneMemories"}, // Rune Memories
        {200, "Native950QMissingPresumedDeath"}, // Missing, Presumed Death
        {202, "Native950QAShadowOverAshdale"}, // A Shadow over Ashdale
        {205, "Native950QBrokenHome"}, // Broken Home
        {218, "Native950QBeneathCursedTides"}, // Beneath Cursed Tides
        {222, "Native950QGowerQuest"}, // Gower Quest
        {224, "Native950QImpressingTheLocals"}, // Impressing the Locals
        {227, "Native950QTheJackOfSpades"}, // The Jack of Spades
        {233, "Native950QYouAreIt"}, // You Are It
        {234, "Native950QTheNeedleSkips"}, // The Needle Skips
        {235, "Native950QVioletIsBlue"}, // Violet is Blue
        {246, "Native950QChefsAssistant"}, // Chef's Assistant
        {265, "Native950QDoricsTaskI"}, // Doric's Task I (miniquest)
        {266, "Native950QDoricsTaskII"}, // Doric's Task II (miniquest)
        {267, "Native950QDoricsTaskIII"}, // Doric's Task III (miniquest)
        {268, "Native950QDoricsTaskIV"}, // Doric's Task IV (miniquest)
        {276, "Native950QPurpleCat"}, // Purple Cat (miniquest)
        {277, "Native950QBenedictsWorldTour"}, // Benedict's World Tour (miniquest)
        {278, "Native950QEnterTheAbyss"}, // Enter the Abyss (miniquest)
        {279, "Native950QBarCrawl"}, // Bar Crawl (miniquest)
        {298, "Native950QHelpingLaniakea"}, // Helping Laniakea (miniquest)
        {304, "Native950QRaksha"}, // Raksha, the Shadow Colossus
        {305, "Native950QVioletIsBlueToo"}, // Violet is Blue Too
        {301, "Native950QOnceUponASlime"}, // Once Upon a Slime
        {309, "Native950QHeartstealer"}, // Heartstealer
        {332, "Native950QNecromancy"}, // Necromancy!
        {333, "Native950QRuneMythos"}, // Rune Mythos
        {339, "Native950QKiliRow"}, // Kili Row
        {347, "Native950QItsSnowBother"}, // It's Snow Bother
        {348, "Native950QHousingOfParliament"}, // Housing of Parliament
        {349, "Native950QGreatEggSpectations"}, // Great Egg-spectations
        {352, "Native950QSoulSearching"}, // Soul Searching
        {364, "Native950QVisionsOfHavenhythe"}, // Visions of Havenhythe
        {366, "Native950QHermitPermits"}, // Hermit Permits
        {368, "Native950QCorporateEggSpionage"}, // Corporate Egg-spionage
    };
}
