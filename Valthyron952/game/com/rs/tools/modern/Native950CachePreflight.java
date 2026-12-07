package com.rs.tools.modern;

import com.rs.cache.Cache;
import com.rs.game.player.client.Native950Settings;
import com.rs.game.player.client.Native950Dialogues;
import com.rs.game.player.client.Native950QuantityInput;
import com.rs.game.player.client.Native950WorldMap;
import com.rs.game.player.client.ui.Native950Bindings;
import java.nio.file.Paths;

/** Checks lazy UI and combat cache dependencies before a player can encounter them in a live session. */
public final class Native950CachePreflight {
    private Native950CachePreflight() { }
    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Usage: Native950CachePreflight <950-flat-cache>");
        if ("false".equalsIgnoreCase(System.getProperty("valthyron.native.verifyCache")))
            throw new IllegalStateException("Preflight requires cache verification enabled");
        Cache.initFlatReadOnly(Paths.get(args[0]).toAbsolutePath().normalize());
        if (Native950Bindings.tryLoad() == null) throw new IllegalStateException("950 UI bindings unavailable");
        com.rs.game.player.client.Native950IdValidity.get();
        Native950Settings.verify();
        com.rs.game.player.client.Native950GameSettings.verify();
        com.rs.game.player.client.Native950InterfaceLayouts.verifyCacheBindings();
        com.rs.game.player.client.Native950ExitUi.verify();
        com.rs.game.player.client.Native950SkillGuide.verify();
        com.rs.game.player.client.Native950Navigation.verify();
        com.rs.game.player.client.Native950Quests.verifyCacheBindings();
        com.rs.game.player.client.Native950CooksAssistant.verifyCacheBindings();
        com.rs.game.player.client.Native950TutorialIsland.verify();
        com.rs.game.player.client.Native950Transcripts.verifyCacheBindings();
        com.rs.game.player.client.Native950QuestCompletion.verify();
        com.rs.game.player.client.Native950Emotes.verify();
        com.rs.game.player.client.Native950Makeover.verify();
        com.rs.game.player.client.Native950Clothing.verify();
        com.rs.game.player.client.Native950Hairdresser.verify();
        com.rs.game.player.client.Native950SkillcapePerks.verifyCacheBindings();
        com.rs.game.player.client.Native950LifeSigns.verify();
        com.rs.game.player.client.Native950SkillingfixPins.verifyCacheBindings();
        com.rs.game.player.client.Native950Gravestones.verifyCacheBindings();
        com.rs.game.player.client.Native950DeathsOffice.verifyCacheBindings();
        com.rs.game.player.client.Native950Vitals.verifyCacheBindings(); // r6 vitals
        com.rs.game.player.client.Native950DeathRules.verifyCacheBindings(); // r6 deathrules
        com.rs.game.player.client.Native950Bankers.verifyCacheBindings(); // r7 reach
        com.rs.game.player.client.Native950Shops.verifyCacheBindings();
        com.rs.game.player.client.Native950ArchaeologyStorageUi.verify();
        com.rs.game.player.client.Native950MaterialTransfer.verify();
        com.rs.game.player.client.Native950SocialUi.verify();
        com.rs.game.player.client.Native950HudPanels.verify();
        com.rs.game.player.client.Native950PowersUi.verify();
        com.rs.game.player.client.Native950NotesUi.verify();
        com.rs.game.player.client.Native950AdminWindow.verify();
        com.rs.game.player.client.Native950RuneMetrics.verify();
        com.rs.game.player.client.Native950CalendarUi.verify();
        com.rs.game.player.client.Native950CommunityPages.verify();
        com.rs.game.player.client.Native950Grouping.verify();
        com.rs.game.player.client.Native950MusicUi.verify();
        com.rs.game.player.client.Native950Leprechaun.verifyCacheBindings();
        com.rs.game.player.client.Native950IngredientGuides.verifyCacheBindings();
        com.rs.game.player.client.Native950FarmingExtras.verifyCacheBindings();
        com.rs.game.player.client.Native950HoodedCapes.verifyCacheBindings();
        com.rs.game.player.client.Native950Dyes.verify();
        com.rs.game.player.client.Native950RunePouches.verifyCacheBindings();
        com.rs.game.player.client.Native950Nexus.verify();
        com.rs.game.player.client.Native950GraceOfTheElves.verify();
        com.rs.game.player.client.Native950CrystalTrees.verify();
        com.rs.game.player.client.Native950DivineBlessing.verify();
        com.rs.game.player.client.Native950AncientEffigies.verify();
        com.rs.game.player.client.Native950Triskelion.verify();
        com.rs.game.player.client.Native950ItemSets.verify();
        com.rs.game.player.client.Native950GrandExchangeCatalog.verify();
        com.rs.game.player.client.Native950GrandExchangeUi.verify();
        com.rs.game.player.client.Native950GrandExchangeFavourites.verify();
        com.rs.game.player.client.Native950WarriorsGuild.verifyCacheBindings();
        com.rs.game.player.client.Native950XpLamps.verify();
        com.rs.game.player.client.Native950Abilities.verify();
        com.rs.game.player.client.Native950QuestIngredients.verifyCacheBindings();
        com.rs.game.player.client.Native950WorldSpawns.verifyCacheBindings();
        com.rs.game.player.client.Native950ObjectTransitions.verifyCacheBindings();
        com.rs.game.player.client.Native950ObjectDestinations.verifyCacheBindings();
        com.rs.game.player.client.Native950ObjectExamines.verifyCacheBindings();
        com.rs.game.player.client.Native950WaterFilling.verifyCacheBindings();
        com.rs.game.player.client.Native950BankChests.verifyCacheBindings();
        com.rs.game.player.client.Native950Beasts.verifyCacheBindings();
        com.rs.game.player.client.Native950Minigames.verifyCacheBindings();
        Native950Dialogues.verify();
        com.rs.game.player.client.Native950DestroyPrompt.verify();
        com.rs.game.player.client.Native950MoneyPouch.verifyCacheBindings();
        com.rs.game.player.client.Native950MoneyPouchUi.verifyCacheBindings();
        com.rs.game.player.client.Native950Coins.verifyCacheBindings(); // COINS64: the two-stack pouch / offer scripts
        Native950QuantityInput.verify();
        Native950WorldMap.verify();
        com.rs.game.player.client.Native950SystemsUi.verifyCacheBindings(); // r6 systemsui: 623, 1465:11, 1109/1440, D10 vars
        com.rs.game.player.client.Native950Toolbelt.verifyCacheBindings();
        com.rs.game.player.client.Native950ProductionMenu.verifyCacheBindings();
        com.rs.game.player.client.Native950ForgeUi.verifyCacheBindings();
        com.rs.game.player.client.Native950Lodestones.verify();
        if (!com.rs.game.player.client.Native950LodestoneTeleport.verifyAssets())
            throw new IllegalStateException("950 lodestone teleport effects unavailable");
        com.rs.game.player.client.Native950Hitbars.verifyCache();
        if (!com.rs.game.player.client.Native950Hits.verifyCache()
                || !com.rs.game.player.client.Native950CombatAnimations.verifyCache()
                || !com.rs.game.player.client.Native950MeleeEquipment.verifyCache())
            throw new IllegalStateException("950 ordinary melee display bindings unavailable");
        com.rs.game.player.client.Native950MeleeWeapons.verifyCacheBindings();
        com.rs.game.player.client.Native950Magic.verifyCacheBindings();
        com.rs.game.player.client.Native950Potions.verifyCacheBindings();
        com.rs.game.player.client.Native950PotionBuffs.verifyCacheBindings();
        com.rs.game.player.client.Native950MeleeTrainingNpcs.verifyCacheBindings();
        com.rs.game.player.client.Native950RangedWeapons.verifyCacheBindings();
        com.rs.game.player.client.Native950Runecrafting.verifyCacheBindings();
        com.rs.game.player.client.Native950Divination.verifyCacheBindings();
        if (!com.rs.game.player.client.Native950Thieving.verifyCacheBindings()
                || !com.rs.game.player.client.Native950Hunter.verifyCacheBindings())
            throw new IllegalStateException("950 Thieving/Hunter assets unavailable");
        com.rs.game.player.client.Native950Herblore.verifyCacheBindings();
        com.rs.game.player.client.Native950Crafting.verifyCacheBindings();
        com.rs.game.player.client.Native950Summoning.verifyCacheBindings();
        com.rs.game.player.client.Native950Agility.verifyCacheBindings();
        com.rs.game.player.client.Native950Smithing.verifyCacheBindings();
        com.rs.game.player.client.Native950CookingAssets.verifyCacheBindings();
        com.rs.game.player.client.Native950Necromancy.verifyCacheBindings();
        com.rs.game.player.client.Native950ModernAreas.verifyCacheBindings();
        com.rs.game.player.client.Native950CityPopulations.verifyCacheBindings();
        com.rs.game.player.client.Native950Conjures.verifyCacheBindings();
        com.rs.game.player.client.Native950Slayer.verifyCacheBindings();
        com.rs.game.player.client.Native950NativeCombatRows.verifyCacheBindings(); // npccombat (round 6)
        com.rs.game.player.client.Native950SpawnSuppressions.verifyCacheBindings(); // npccombat (round 6)
        com.rs.game.player.client.Native950FishingTables.verifyCacheBindings();
        com.rs.game.player.client.Native950Farming.verifyCacheBindings();
        com.rs.game.player.client.Native950Construction.verifyCacheBindings();
        com.rs.game.player.client.Native950Invention.verifyCacheBindings();
        com.rs.game.player.client.Native950ChargePack.verify();
        com.rs.game.player.client.Native950MetalBank.verify();
        com.rs.game.player.client.Native950Trade.verify();
        com.rs.game.player.client.Native950Transports.verifyCacheBindings();
        com.rs.game.player.client.Native950FairyRings.verifyCacheBindings();
        com.rs.game.player.client.Native950Tutorial.verifyCacheBindings();
        com.rs.game.player.client.Native950Clues.verifyCacheBindings();
        com.rs.game.player.client.Native950DropTables.verifyCacheBindings();
        com.rs.game.player.client.Native950SheepShearer.verifyCacheBindings();
        com.rs.game.player.client.Native950WitchsPotion.verifyCacheBindings();
        com.rs.game.player.client.Native950BankPresetUi.verify();
        com.rs.game.player.client.Native950DruidicRitual.verifyCacheBindings();
        com.rs.game.player.client.Native950RestlessGhost.verifyCacheBindings();
        com.rs.game.player.client.Native950GoblinDiplomacy.verifyCacheBindings();
        com.rs.game.player.client.Native950VampyreSlayer.verifyCacheBindings();
        com.rs.game.player.client.Native950ErnestTheChicken.verifyCacheBindings(); // r6 quests (also pins Quest Complete 3)
        com.rs.game.player.client.Native950GertrudesCat.verifyCacheBindings(); // r6 quests
        com.rs.game.player.client.Native950QuestRegistry.verifyModules(); // QUESTS100: every quest module loaded and verified, the standard quest lamps pinned
        com.rs.game.player.client.Native950BossRegistry.verifyModules(); // BOSSES C0 H37: every landed boss module and its data verified (the one boss call that may throw)
        com.rs.game.player.client.Native950DyeMakers.verifyCacheBindings();
        com.rs.game.player.client.Native950Archaeology.verifyCacheBindings();
        com.rs.game.player.client.Native950Dungeoneering.verifyCacheBindings();
        com.rs.game.player.client.Native950Prayer.verifyCacheBindings();
        com.rs.game.player.client.Native950FletchingAssets.verifyCacheBindings();
        com.rs.game.player.client.Native950Mining.verifyCacheBindings();
        com.rs.game.player.client.Native950FiremakingCatalog.verifyCacheBindings();
        com.rs.game.player.client.Native950LevelUp.verifyCacheBindings();
        com.rs.game.player.client.Native950RangedWeapons.verifyCacheBindings();
        System.out.println("PASS 950 cache preflight: 950 identity table, UI table, toolbelt, native Make-X and Smithing/Smelting, settings (including pending controls), dialogue, quantity input, world map, lodestone network and teleport effects, ordinary HP bars, melee hitmarks, animations, starter equipment, melee weapon/armour tables, training creatures, ranged weapon/ammunition tables, Runecrafting, Divination, Thieving, Hunter, Crafting, Summoning Smithing, Slayer masters, three Agility courses, and the fourth-pass Prayer, Fletching, Mining, Herblore, Cooking, Firemaking, Ranged and Necromancy bindings, and the level-up fireworks and jingles, the destroy prompt, the money pouch and its backpack counter, and Cook's Assistant, and the modern-area NPC population, and the eleven wiki city/town NPC overlay tables");
    }
}
