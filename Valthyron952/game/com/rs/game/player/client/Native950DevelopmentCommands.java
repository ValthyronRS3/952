package com.rs.game.player.client;

import com.rs.game.ForceMovement;
import com.rs.game.Graphics;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.tasks.WorldTask;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.Locale;

/** Opt-in tools for this local port, without changing account rights or legacy commands. */
public final class Native950DevelopmentCommands {
    public static final String PROPERTY = "valthyron952.devTools";
    private static final int[] EFFECTS = {94, 184, 436, 1576};
    private Native950DevelopmentCommands() { }

    public static boolean isCommand(String text) {
        if (text == null || !(text.startsWith("::") || text.startsWith(";;"))) return false;
        String command = text.substring(2).trim().toLowerCase(Locale.ROOT).split("\\s+",2)[0];
        return command.equals("bots") || command.equals("nxt") || command.equals("item") || command.equals("npc")
                || command.equals("npcanim") || command.equals("obj") || command.equals("tele") || command.equals("area")
                || command.equals("areascan") || command.equals("areastop")
                || command.equals("open") || command.equals("unhide") || command.equals("events") || command.equals("guideclose") || command.equals("cs") || command.equals("varbit") || command.equals("varc") || command.equals("god")
                || command.equals("updateprices") || command.equals("resetrelics") || command.equals("herby")
                || command.equals("update") || command.equals("coords") || command.equals("nextstep");
    }
    public static boolean allowed(boolean enabled, ClientProfile profile, SocketAddress remote) {
        if (!enabled || profile != ClientProfile.NATIVE_950 || !(remote instanceof InetSocketAddress)) return false;
        InetSocketAddress address = (InetSocketAddress) remote;
        return address.getAddress() != null && address.getAddress().isLoopbackAddress();
    }

    /** The source's developer account. It keeps these tools from any address, with or without the property. */
    public static final String DEVELOPER = "harry";

    public static boolean developer(Player player) {
        if (player == null || player.isBot() || player.getClientProfile() != ClientProfile.NATIVE_950) return false;
        String name = player.getUsername();
        return name != null && name.trim().equalsIgnoreCase(DEVELOPER);
    }

    public static boolean allowed(Player player, Channel channel) {
        return developer(player) || allowed(Boolean.getBoolean(PROPERTY), player.getClientProfile(), channel.remoteAddress());
    }

    interface SpawnActions {
        String npc(Player player, int id);
        String object(Player player, int id, int type, int rotation);
    }
    private static final SpawnActions WORLD_SPAWNS = new SpawnActions() {
        public String npc(Player player, int id) { return Native950DiagnosticSpawns.spawnNpc(player,id); }
        public String object(Player player, int id, int type, int rotation) {
            return type < 0 ? Native950DiagnosticSpawns.spawnObject(player,id)
                    : Native950DiagnosticSpawns.spawnObject(player,id,type,rotation);
        }
    };

    /** Called on the owning native world thread; guide state never crosses sessions. */
    public static void handle(Player player, Channel channel, String text) {
        handle(player, channel, text, WORLD_SPAWNS, null);
    }
    public static void handle(Player player, Channel channel, String text, Native950SkillGuide skillGuide) {
        handle(player, channel, text, WORLD_SPAWNS, skillGuide);
    }
    /** Tests replace only the world mutation boundary. */
    static void handle(Player player, Channel channel, String text, SpawnActions spawns) {
        handle(player, channel, text, spawns, null);
    }
    private static void handle(Player player, Channel channel, String text, SpawnActions spawns,
                               Native950SkillGuide skillGuide) {
        if (!isCommand(text)) throw new IllegalArgumentException("Not a development command");
        if (!allowed(player, channel)) {
            reply(channel, "Local development commands are disabled for this connection."); return;
        }
        String[] parts = text.substring(2).trim().toLowerCase(Locale.ROOT).split("\\s+");
        // r6 vitals (D2): every sub-command is logged BEFORE dispatch. Most of them return before the
        // summary line at the end of this method, so ";;nxt level" never reached the server log and the
        // live capture of 22 September could not say whether Constitution had been rewritten.
        System.out.println("[Valthyron952] Development command dispatch: " + String.join(" ", parts)
                + " player=" + player.getIndex() + " at " + player.getX() + "," + player.getY() + "," + player.getPlane());
        if (!player.isActive() || player.hasFinished() || player.isDead() || player.isLocked()) {
            reply(channel, "Wait until your character can act."); return;
        }
        if (parts[0].equals("npcanim")) { reply(channel,Native950NpcAnimationPreview.preview(player,
                java.util.Arrays.copyOfRange(parts,1,parts.length))); return; }
        if (parts[0].equals("bots")) { reply(channel, Native950BotCommands.handle(player,
                java.util.Arrays.copyOfRange(parts, 1, parts.length))); return; }
        if (parts[0].equals("item")) { item(player, channel, parts); return; }
        if (parts[0].equals("npc") || parts[0].equals("obj")) { spawn(player,channel,parts,spawns); return; }
        if (parts[0].equals("tele")) { teleport(player, channel, parts); return; }
        if (parts[0].equals("area")) { area(player, channel, parts); return; }
        if (parts[0].equals("areascan")) { areaScan(player, channel, parts); return; }
        if (parts[0].equals("areastop")) { areaStop(player, channel); return; }
        if (parts[0].equals("open")) { openSub(player, channel, parts); return; }
        if (parts[0].equals("unhide")) { unhide(player, channel, parts); return; }
        if (parts[0].equals("events")) { events(player, channel, parts); return; }
        if (parts[0].equals("guideclose")) { guideClose(channel, skillGuide); return; }
        if (parts[0].equals("cs")) { clientScript(player, channel, parts); return; }
        if (parts[0].equals("varbit") || parts[0].equals("varc")) { variable(player, channel, parts); return; }
        if (parts[0].equals("god")) { reply(channel, Native950GodMode.command(player, java.util.Arrays.copyOfRange(parts,1,parts.length))); return; }
        if (parts[0].equals("updateprices")) { updatePrices(player, channel); return; }
        if (parts[0].equals("resetrelics")) { reply(channel, Native950Leagues.resetRelics(player)); return; }
        if (parts[0].equals("herby")) { herby(player, channel); return; }
        if (parts[0].equals("update")) { update(player, channel, parts); return; }
        if (parts[0].equals("coords")) { coords(player, channel); return; }
        if (parts[0].equals("nextstep")) { nextStep(player, channel); return; }
        String command = parts.length == 1 ? "help" : parts[1];
        if (command.equals("bots")) { reply(channel, Native950BotCommands.handle(player,
                java.util.Arrays.copyOfRange(parts, 2, parts.length))); return; }
        if (command.equals("objedit")) { reply(channel,Native950ObjectEditor.command(player,
                java.util.Arrays.copyOfRange(parts,2,parts.length))); return; }
        if (command.equals("sky")) { reply(channel,Native950Environment.command(player,
                java.util.Arrays.copyOfRange(parts,2,parts.length))); return; }
        if(command.equals("house")){reply(channel,Native950Housing.command(player,java.util.Arrays.copyOfRange(parts,2,parts.length)));return;}
        if(command.equals("combatqa")){reply(channel,Native950CombatQa.command(player,String.join(" ",java.util.Arrays.copyOfRange(parts,2,parts.length))));return;}
        if(command.equals("combatprefs")){reply(channel,Native950CombatPreferences.command(player,String.join(" ",java.util.Arrays.copyOfRange(parts,2,parts.length))));return;}
        if(command.equals("npcinspect")){reply(channel,Native950CombatInspector.command(player,String.join(" ",java.util.Arrays.copyOfRange(parts,2,parts.length))));return;}
        if(command.equals("abilities")){reply(channel,Native950AbilityUnlocks.command(player,java.util.Arrays.copyOfRange(parts,2,parts.length)));return;}
        if (command.equals("level")) { skillLevel(player,channel,parts); return; }
        if (command.equals("leagues")) { reply(channel, Native950Leagues.command(player, parts)); return; }
        if (command.equals("wildtier")) { wildernessTier(player,channel,parts); return; }
        // Retail keeps these in Settings - Combat XP; that interface is not bound on this client.
        if (command.equals("combatxp")) { reply(channel,Native950CombatSettings.select(player,
                java.util.Arrays.copyOfRange(parts,2,parts.length))); return; }
        if (command.equals("retaliate")) {
            if (parts.length!=3 || (!parts[2].equals("on") && !parts[2].equals("off"))) {
                reply(channel,"Usage: ;;nxt retaliate on|off. "+Native950CombatSettings.describe(player)); return;
            }
            // r5/retaliate: publish varp 462 too, or the HUD button keeps drawing the old state.
            Native950AutoRetaliate.set(player,parts[2].equals("on"));
            reply(channel,Native950CombatSettings.describe(player)); return;
        }
        if (command.equals("cooksassistant")) { cooksAssistant(player,channel,parts); return; }
        if (command.equals("quest")) { reply(channel,Native950QuestDevCommand.run(player,java.util.Arrays.copyOfRange(parts,2,parts.length))); return; } // QUESTS100: every registered quest
        if (command.equals("boss")) { reply(channel,Native950BossHooks.devCommand(player,java.util.Arrays.copyOfRange(parts,2,parts.length))); return; } // BOSSES C0 H38: ;;nxt boss [key status|tp|kc|reset]
        if (command.equals("woodcutting")) { woodcutting(player,channel,parts); return; }
        if (command.equals("runecrafting")) { runecrafting(player,channel,parts); return; }
        if (command.equals("fishing")) { fishing(player,channel,parts); return; }
        if (command.equals("slayer") && parts.length == 3) { slayerMaster(player,channel,parts[2]); return; }
        if (command.equals("slayertask")) { reply(channel, Native950Slayer.developmentTask(player, parts)); return; } // npccombat (round 6)
        if (command.equals("divination")) { divinationColony(player,channel,parts); return; }
        // The 950 ability book is not bound; these open the Magic choosers on the production menu.
        // ";;nxt obelisk" is Summoning's Taverley obelisk (merge round 1), so Magic's charging
        // obelisks are ";;nxt magicobelisk <element>".
        if (command.equals("spells") || command.equals("teleports") || command.equals("mage") || command.equals("magicobelisk")) {
            reply(channel,Native950MagicUtility.devCommand(player,command,parts.length>2?parts[2]:null)); return;
        }
        if (command.equals("spellbook")) { reply(channel,Native950MagicBooks.devSet(player,parts.length>2?parts[2]:"")); return; } // SKILLS11 magic: ;;nxt spellbook standard|ancient|lunar
        if (command.equals("bar")) { reply(channel,Native950ActionBar.command(player,java.util.Arrays.copyOfRange(parts,2,parts.length))); return; }
        if (command.equals("mining") && parts.length > 2) { reply(channel, Native950MiningSkills15.dev(player, parts)); return; } // SKILLS15 mining: ;;nxt mining lfm|meteorite|crystal|havensilver|fungus|porcelain|fx|hitsplat
        if (parts.length > 2) { reply(channel, "Use ;;nxt for the available commands."); return; }
        switch (command) {
            case "barbarian": move(player, channel, new WorldTile(2552,3561,0)); break;
            case "wilderness": move(player, channel, new WorldTile(2998,3915,0)); break;
            case "slayer": move(player, channel, new WorldTile(3218,3258,0)); break;
            // Mining sites verified in reports/mining-audit-evidence/mining-rock-map-950.tsv.
            case "mining": move(player, channel, new WorldTile(3285,3365,0)); break;
            case "ironmine": move(player, channel, new WorldTile(3182,3370,0)); break;
            case "alkharid": move(player, channel, new WorldTile(3300,3312,0)); break;
            case "quarry": move(player, channel, new WorldTile(3170,2910,0)); break;
            case "shilo": move(player, channel, new WorldTile(2823,2999,0)); break;
            case "limestone": move(player, channel, new WorldTile(2325,3268,0)); break;
            case "lrc": move(player, channel, new WorldTile(3650,5110,0)); break;
            case "essence": move(player, channel, new WorldTile(2910,4830,0)); break;
            case "prif": move(player, channel, new WorldTile(2220,3300,1)); break;
            case "banite": move(player, channel, new WorldTile(2725,3877,0)); break;
            case "necrite": move(player, channel, new WorldTile(3028,3795,0)); break;
            case "orichalcite": move(player, channel, new WorldTile(3015,3594,0)); break;
            case "animica": move(player, channel, new WorldTile(2278,3160,0)); break;
            case "darkanimica": move(player, channel, new WorldTile(5615,2172,0)); break;
            case "primal": move(player, channel, new WorldTile(3440,3641,0)); break;
            case "lunar": move(player, channel, new WorldTile(2358,10324,2)); break;
            case "guilddungeon": move(player, channel, new WorldTile(2790,4590,0)); break;
            case "platinum": move(player, channel, new WorldTile(2335,3642,0)); break;
            case "daemonheim": move(player, channel, Native950Dungeoneering.ringDestination()); break;
            case "agility": move(player, channel, new WorldTile(2474,3437,0)); break;
            // Prayer landmarks: every tile below is an unclipped tile beside the object it names.
            case "prayer": move(player, channel, new WorldTile(3253,3485,0)); break;
            case "lumbridgechurch": move(player, channel, new WorldTile(3245,3205,0)); break;
            case "chaosaltar": move(player, channel, new WorldTile(3239,3607,0)); break;
            case "ecto": move(player, channel, new WorldTile(3657,3520,0)); break;
            case "ectogrinder": move(player, channel, new WorldTile(3658,3524,1)); break;
            case "slime": move(player, channel, new WorldTile(3683,9888,0)); break;
            case "cremation":
                boolean unlocked = !Native950PrayerState.cremationUnlocked(player);
                Native950PrayerState.setCremationUnlocked(player, unlocked);
                reply(channel, unlocked ? "You have unlocked the ability to burn bones on bonfires!"
                        : "The cremation ability is locked again."); break;
            case "burthorpe": move(player, channel, new WorldTile(2922,3578,0)); break;
            case "gnomeadvanced": move(player, channel, new WorldTile(2472,3420,2)); break;
            case "hefin": move(player, channel, new WorldTile(2176,3402,1)); break;
            case "anachronia": move(player, channel, new WorldTile(5428,2386,0)); break;
            // Modern-area NPC pass: the four populated areas' own landmarks, so the placement can
            // be walked to. Tiles are the authored rows' own neighbourhoods
            // (resources/native950/modern-area-npcs-950.tsv).
            case "basecamp": move(player, channel, new WorldTile(5461,2339,0));
                reply(channel, "Anachronia base camp: Giles, Laniakea, Alpheus, Eliza, the four shop assistants and the guards."); break;
            case "menaphos": move(player, channel, new WorldTile(3216,2717,0));
                reply(channel, "Menaphos, at the lodestone. The Merchant district around 3221,2780 is the densest crowd."); break;
            case "menaphosthrone": move(player, channel, new WorldTile(2127,6944,0));
                reply(channel, "Golden Palace throne room (region 8556): Acenath, Bes, Eshe, Selma, Sergeant Wadjmos and the royal guards."); break;
            case "umbank": move(player, channel, new WorldTile(1107,1739,1));
                reply(channel, "Zom-Bank: Zanker between the two zombie bankers. Their Bank option is not routed on this port."); break;
            case "hets": move(player, channel, new WorldTile(3338,3242,0)); break;
            case "apeatoll": move(player, channel, new WorldTile(2755,2742,0)); break; // SKILLS11 agility
            case "werewolf": move(player, channel, new WorldTile(3544,3462,0)); break; // SKILLS11 agility
            case "pyramid": move(player, channel, new WorldTile(3354,2830,0)); break; // SKILLS11 agility
            case "brimhaven": move(player, channel, new WorldTile(2809,3193,0)); break; // SKILLS11 agility
            case "dorgeshkaan": move(player, channel, new WorldTile(2742,5239,2)); break; // SKILLS11P2 agility: Turgall's room
            case "serenity": move(player, channel, new WorldTile(2196,3405,1)); break; // SKILLS11P2 agility: Hefin serenity posts
            // Ardougne market: the baker's/silk/silver/fur/spice/gem stalls, the guards and knights,
            // and the Simple/Secure/Reinforced chests are all within a short walk.
            case "thieving": move(player, channel, new WorldTile(2662,3310,0)); break;
            case "stalls": move(player, channel, new WorldTile(3181,3438,0)); break;
            // Rogues' Den lobby: free tile beside the wall safes (3042,4959 is blocked floor).
            case "roguesden": move(player, channel, new WorldTile(3045,4956,0)); break;
            case "banker": move(player, channel, new WorldTile(3217, 3258, 0)); break;
            // Taverley obelisk beside Pikkupstix, and the Edgeville/Grand Exchange bridge small obelisk.
            case "summoning": case "obelisk": move(player, channel, new WorldTile(2932, 3447, 0)); break;
            case "smallobelisk": move(player, channel, new WorldTile(3128, 3515, 0)); break;
            // Archaeology Campus: the950 map's own workbench (3355,3393), donation bin (3350,3401),
            // screening station (3378,3383) and the two starter excavation hotspots.
            case "archaeology": move(player, channel, new WorldTile(3356, 3394, 0)); break;
            case "digsite": move(player, channel, new WorldTile(3363, 3392, 0)); break;
            case "invention": move(player, channel, new WorldTile(2970, 3406, 0)); break;
            case "necromancy": move(player, channel, Native950Necromancy.RITUAL_SITE);
                reply(channel, "City of Um ritual site. The pedestal draws glyphs, places lights and takes a focus; the platform starts the ritual."); break;
            case "um": move(player, channel, Native950Necromancy.UM_SMITHY);
                reply(channel, "City of Um smithy. Kili's soul forge upgrades Death Skull gear; the furnace smelts unensouled bars."); break;
            // Retail casts conjures from the ability book, which is not bound on this client; the
            // Well of Souls "Manage" option is the in-world surface and this is its test route.
            case "conjure": reply(channel, Native950Conjures.conjureBest(player)); break;
            case "dismiss": Native950Conjures.dismissAll(player);
                reply(channel, "Dismissed every conjured spirit."); break;
            case "cook": move(player, channel, cookDestination()); break;
            // Lumbridge anvil 113258 (3229,3254), forge 113259 (3229,3257) and furnace 113261 (3226,3256).
            case "smithing": move(player, channel, new WorldTile(3228, 3255, 0));
                reply(channel, "Lumbridge forge yard: anvil, forge and furnace. Smith at the anvil, Heat at the forge."); break;
            // Artisans' Workshop burial anvils 113268 and burial forges 113267 around (3055,3339).
            case "artisans": move(player, channel, new WorldTile(3055, 3340, 0));
                reply(channel, "Artisans' Workshop burial anvils and forges. Burial items consume a maximally upgraded item."); break;
            case "herblore": {
                WorldTile source = Native950HerbloreWater.devTile();
                if (source == null || !World.canMoveNPC(source, player.getSize())) { reply(channel, "No water source is available in this cache."); break; }
                player.resetWalkSteps(); player.setRouteEvent(null); player.setNextForceMovement(null);
                player.setNextWorldTile(source);
                reply(channel, "Moving beside a water source. Use an empty Vial (;;item 229) on it to fill vials of water, clean herbs with their Clean option, and use two potions of one kind on each other to decant.");
                break;
            }
            case "churn": move(player, channel, new WorldTile(3226,3293,0)); break;
            case "alkharidrange": move(player, channel, new WorldTile(3267,3185,0)); break;
            case "crafting":
                move(player, channel, craftingDestination());
                reply(channel, "Crafting Guild: spinning wheel, potter's wheel, pottery oven, loom, furnace, sand pit and the tanner are all within a short walk.");
                break;
            case "construction": constructionSite(player, channel); break;
            case "combat":
                Native950MeleeCombat combat=player.getNative950Combat();
                WorldTile training=combat==null?null:combat.trainingTile();
                if(training==null){reply(channel,"No available melee creature is loaded nearby.");break;}
                player.resetWalkSteps();player.setNextForceMovement(null);player.setNextWorldTile(training);
                reply(channel,"Moving beside a melee creature. Right-click it and choose Attack. Walking away stops your attacks; the creature may pursue you.");
                break;
            case "ranged":
                // The wiki's free-to-play Ranged guide trains on the Lumbridge cows and chickens
                // with a shortbow, a crossbow pair and thrown weapons (Free-to-play Ranged training).
                if (!Native950RangedTraining.supply(player)) {
                    reply(channel,"Free "+Native950RangedTraining.KIT.length+" backpack slots for the Ranged starter kit."); break;
                }
                move(player,channel,Native950RangedTraining.FIELD);
                reply(channel,"Ranged kit supplied (shortbow and bronze arrows, chargebow, bronze crossbow pair and bolts, bronze darts). Equip a weapon and its ammunition, then attack the cows and chickens around you.");
                break;
            case "skilling":
                int missing = (player.getInventory().containsItem(1351,1) ? 0 : 1)
                        + (player.getInventory().containsItem(590,1) ? 0 : 1)
                        + (player.getInventory().containsItem(1265,1) ? 0 : 1);
                if (player.getInventory().getFreeSlots() < missing) {
                    reply(channel,"Free " + missing + " backpack slots for a bronze hatchet, pickaxe and tinderbox."); break;
                }
                if (!player.getInventory().containsItem(1351,1) && !Native950Skilling.giveItem(player,1351,1)
                        || !player.getInventory().containsItem(590,1) && !Native950Skilling.giveItem(player,590,1)
                        || !player.getInventory().containsItem(1265,1) && !Native950Skilling.giveItem(player,1265,1)) {
                    reply(channel,"The skilling tools are unavailable in this cache."); break;
                }
                move(player,channel,new WorldTile(3217,3258,0));
                reply(channel,"Skilling tools supplied (bronze hatchet, pickaxe, tinderbox). Chop nearby trees or mine nearby rocks. Tools work from your backpack.");
                break;
            case "fletching": {
                // Fourth pass: a Fletching bench-test kit. Fletching has no station, so no teleport.
                int[][] kit={{946,1},{1755,1},{1511,10},{40285,5},{29556,5},{314,500},{53,500},{9438,5},{63367,2},{13278,500}};
                int needed=0;for(int[] row:kit)if(!player.getInventory().containsItem(row[0],1))needed++;
                if(player.getInventory().getFreeSlots()<needed){reply(channel,"Free "+needed+" backpack slots for the Fletching test kit.");break;}
                boolean supplied=true;
                for(int[] row:kit)if(!player.getInventory().containsItem(row[0],row[1])&&!Native950Skilling.giveItem(player,row[0],row[1]))supplied=false;
                if(!supplied){reply(channel,"Part of the Fletching kit is unavailable in this cache.");break;}
                Native950FletchingGates.grantBroadAmmunition(player);
                reply(channel,"Fletching kit supplied. Use the knife on logs or feathers on shafts.");
                reply(channel,"Backpack options Fletch, String, Tip and Feather open the same menu. Broad ammunition unlocked locally.");
                break;
            }
            case "firemaking": { // Open bank-side ground for lighting a line of fires and stoking a bonfire.
                int slots=1;
                for (Native950FiremakingCatalog.Row row : Native950FiremakingCatalog.rows())
                    if (!player.getInventory().containsItem(row.itemId,1)) slots++;
                if (player.getInventory().getFreeSlots() < slots) {
                    reply(channel,"Free "+slots+" backpack slots for a tinderbox and one of every burnable log."); break;
                }
                if (!player.getInventory().containsItem(590,1) && !Native950Skilling.giveItem(player,590,1)) {
                    reply(channel,"The tinderbox is unavailable in this cache."); break;
                }
                int supplied=0;
                for (Native950FiremakingCatalog.Row row : Native950FiremakingCatalog.rows())
                    if (player.getInventory().containsItem(row.itemId,1) || Native950Skilling.giveItem(player,row.itemId,1)) supplied++;
                move(player,channel,new WorldTile(3217,3258,0));
                reply(channel,"Tinderbox and "+supplied+" log types supplied. Light one, then use the fire to add more logs; five of a kind grants the bonfire life-point boost.");
                break;
            }
            case "hunter":
                if (player.getInventory().getFreeSlots() < 2) {
                    reply(channel,"Free two backpack slots for a bird snare and a box trap."); break;
                }
                if (!Native950Skilling.giveItem(player,10006,1) || !Native950Skilling.giveItem(player,10008,1)) {
                    reply(channel,"The Hunter traps are unavailable in this cache."); break;
                }
                move(player,channel,new WorldTile(2318,3561,0));
                reply(channel,"Piscatoris Hunter area. Lay the bird snare or box trap from your backpack, or click a Boulder and choose Set-trap (a knife and any log build a deadfall).");
                break;
            case "falconry":
                if (player.getInventory().getFreeSlots() < 1) {
                    reply(channel,"Free one backpack slot for a falconer's glove."); break;
                }
                if (!Native950Skilling.giveItem(player,Native950Falconry.GLOVE,1)) {
                    reply(channel,"The falconer's glove is unavailable in this cache."); break;
                }
                move(player,channel,new WorldTile(2375,3607,0));
                reply(channel,"Piscatoris falconry area. Wear the falconer's glove with both hands free, then Catch a spotted, dark or dashing kebbit.");
                break;
            case "effects":
                for (int id : EFFECTS) if (!Native950PlayerEffects.isVerifiedGraphic(id)) {
                    reply(channel, "The selected cache does not verify effect " + id + "."); return;
                }
                for (int slot=0; slot<4; slot++) player.setNextGraphics(null);
                for (int id : EFFECTS) player.setNextGraphics(new Graphics(id));
                reply(channel, "Queued four player effects: 94, 184, 436, 1576."); break;
            case "clear":
                Native950PlayerEffects.queueClear(player);
                reply(channel, "Cleared all four graphics slots."); break;
            case "bar":
                player.addHitBars(); // show current HP; does not damage or heal the character
                reply(channel, "Queued your current health bar."); break;
            case "farming": farming(player, channel, new WorldTile(3052,3313,0),
                    "Falador farm: allotments 8550/8551, flower patch 7847 at 3054,3307, herb patch 8150 at 3058,3311."); break;
            case "trees": farming(player, channel, new WorldTile(2884,3462,0), "Taverley tree patch 8388."); break;
            case "fruit": farming(player, channel, new WorldTile(2475,3445,0), "Gnome Stronghold fruit tree patch 7962."); break;
            case "force": force(player, channel); break;
            case "status":
                reply(channel, "Tile " + player.getX() + ", " + player.getY() + ", " + player.getPlane()
                        + "; player masks " + Native950EntityMasks.playerBlocks()
                        + "; NPC masks " + Native950EntityMasks.npcBlocks()
                        + "; refused masks " + Native950EntityMasks.refusals() + "."
                        + (player.getNative950Combat()==null?"":" Combat: "+player.getNative950Combat().status())); break;
            default:
                reply(channel, "Open the in-game Admin / Developer workbench with ;;admin (search, categories, favourites and confirmations).");
                reply(channel, "Local tests: ;;nxt banker | cook | cooksassistant [reset|items|status] | churn | alkharidrange | crafting | construction | divination <colony> | archaeology | digsite | invention | combat | ranged | necromancy | um | conjure | dismiss | spells | teleports | mage | magicobelisk <element> | combatxp <skills> | retaliate on|off | skilling | smithing | artisans | fletching | firemaking | hunter | falconry | summoning | smallobelisk | herblore | woodcutting <spot> | agility | burthorpe | gnomeadvanced | barbarian | hefin | anachronia | basecamp | menaphos | menaphosthrone | umbank | hets | wilderness | thieving | stalls | roguesden | slayer | farming | trees | fruit | daemonheim | effects | clear | bar | force | status. Prayer: ;;nxt prayer | lumbridgechurch | chaosaltar | ecto | ectogrinder | slime | cremation | wildtier <0-4>. Mining sites: ;;nxt mining | ironmine | alkharid | quarry | shilo | limestone | lrc | essence | prif | banite | necrite | orichalcite | animica | darkanimica | primal | platinum | lunar | guilddungeon. Items: ;;item <id> [quantity]. Fishing sites: ;;nxt fishing. Spawns: ;;npc <id> | ;;obj <id> [type] [rotation]. NPC preview: ;;npcanim <sequence> [name filter]. Levels: ;;nxt level <skill ID> <level>");
        }
        System.out.println("[Valthyron952] Local development command: " + command + " at "
                + player.getX() + "," + player.getY() + "," + player.getPlane());
    }

    /**
     * Local stand-in for the Wilderness achievement tier: no achievement system is ported, and the
     * Wilderness Chaos Temple altar adds 50% offering experience per completed tier (wiki "Prayer").
     */
    private static void wildernessTier(Player player,Channel channel,String[] parts) {
        if(parts.length!=3){reply(channel,"Usage: ;;nxt wildtier <0-4>. Sets your local Wilderness achievement tier.");return;}
        final int tier;
        try{tier=Integer.parseInt(parts[2]);}catch(NumberFormatException invalid){reply(channel,"Use a whole number from 0 to 4.");return;}
        if(tier<0||tier>Native950PrayerState.MAX_WILDERNESS_TIER){reply(channel,"Use a whole number from 0 to 4.");return;}
        Native950PrayerState.setWildernessTier(player,tier);
        reply(channel,"Wilderness achievement tier "+tier+": the Chaos Temple altar now gives "+(150+50*tier)+"% offering experience.");
    }

    /**
     * Fourth pass: ";;nxt woodcutting <spot>" moves next to a real 950 placement of each tree the
     * skill supports. Every coordinate below is a placement sampled from the shipped map squares
     * (reports/woodcutting-probe/map-main-surface-950.txt), not an invented tile.
     */
    private static final String[][] WOODCUTTING_SPOTS = {
        {"tree","2336","3041","Lumbridge/Feldip trees (loc 38760)"},
        {"deadtree","2412","3199","Feldip dead trees (loc 69144)"},
        {"achey","2360","3044","Feldip achey trees (loc 69554)"},
        {"oak","2362","3428","Gnome Stronghold oaks (loc 38731)"},
        {"willow","2396","3407","Gnome Stronghold willows (loc 38616)"},
        {"teak","2335","3048","Castle Wars teaks (loc 9036)"},
        {"maple","2646","3517","Seers' Village maples (loc 51843)"},
        {"hollow","3579","3486","Haunted Woods hollow trees (loc 2289)"},
        {"acadia","3304","3246","Al Kharid acadia trees (loc 109003)"},
        {"pine","2361","3802","Neitiznot arctic pines (loc 70057)"},
        {"eucalyptus","2427","2819","Oo'glog eucalyptus trees (loc 70068)"},
        {"mahogany","2822","3084","Hardwood Grove mahoganies (loc 70076)"},
        {"ivy","3217","3498","Varrock palace choking ivy (loc 86561)"},
        {"yew","2215","3136","Lletya yews (loc 38755)"},
        {"magic","2284","3137","Lletya magic trees (loc 63176)"},
        {"elder","3095","3213","Draynor elder tree (parent loc 87528)"},
        {"eternal","2329","3588","Piscatoris eternal magic trees (loc 131907)"},
    };

    private static void woodcutting(Player player,Channel channel,String[] parts) {
        if (parts.length != 3) {
            StringBuilder names = new StringBuilder("Usage: ;;nxt woodcutting <spot>. Spots:");
            for (String[] spot : WOODCUTTING_SPOTS) names.append(' ').append(spot[0]);
            reply(channel,names.append('.').toString()); return;
        }
        for (String[] spot : WOODCUTTING_SPOTS) {
            if (!spot[0].equalsIgnoreCase(parts[2])) continue;
            int x = Integer.parseInt(spot[1]), y = Integer.parseInt(spot[2]);
            for (int[] offset : new int[][]{{0,-2},{0,2},{-2,0},{2,0},{0,-3},{3,0},{0,0}}) {
                WorldTile tile = new WorldTile(x + offset[0], y + offset[1], 0);
                if (!World.canMoveNPC(tile, player.getSize())) continue;
                player.resetWalkSteps(); player.setRouteEvent(null); player.setNextForceMovement(null);
                player.setNextWorldTile(tile);
                reply(channel,"Moving beside the " + spot[3] + ". A hatchet works from your backpack or tool belt.");
                return;
            }
            reply(channel,"The " + spot[3] + " destination is blocked in this cache."); return;
        }
        reply(channel,"Unknown Woodcutting spot. Use ;;nxt woodcutting for the list.");
    }

    /**
     * Local test routes for the fourth-pass Fishing sites. Every destination is a wiki location-table tile of a
     * real fishing site (see resources/native950/fishing-spawns-950.tsv); the quest and guild-door gates that
     * normally guard several of them are not ported, so the Fishing Guild teleport re-applies the wiki's level
     * 68 requirement itself and the rest are open. {@code kit} supplies the baits, {@code gws} and
     * {@code barehand} stand in for the retail settings-menu toggles, which are not a bound interface.
     */
    private static void fishing(Player player,Channel channel,String[] parts) {
        String site=parts.length<3?"help":parts[2];
        WorldTile tile=null;
        if(site.equals("draynor"))tile=new WorldTile(3087,3229,0);
        else if(site.equals("crayfish"))tile=new WorldTile(3258,3204,0);
        else if(site.equals("lumbridge"))tile=new WorldTile(3240,3244,0);
        else if(site.equals("barbvillage"))tile=new WorldTile(3106,3428,0);
        else if(site.equals("catherby"))tile=new WorldTile(2846,3431,0);
        else if(site.equals("musa"))tile=new WorldTile(2924,3178,0);
        else if(site.equals("rellekka"))tile=new WorldTile(2640,3697,0);
        else if(site.equals("lrc"))tile=new WorldTile(3650,5120,0);
        else if(site.equals("otto"))tile=new WorldTile(2504,3497,0);
        else if(site.equals("piscatoris"))tile=new WorldTile(2340,3701,0);
        else if(site.equals("menaphos"))tile=new WorldTile(3213,2626,0);
        else if(site.equals("karambwan"))tile=new WorldTile(2912,3121,0);
        else if(site.equals("holylake"))tile=new WorldTile(2792,3017,0);
        else if(site.equals("swampcaves"))tile=new WorldTile(3156,9544,0);
        else if(site.equals("mortmyre"))tile=new WorldTile(3485,3440,0);
        else if(site.equals("lavaeels"))tile=new WorldTile(2890,9764,0);
        else if(site.equals("ashdale"))tile=new WorldTile(2439,2699,0);
        else if(site.equals("prif"))tile=new WorldTile(2280,3405,2);
        else if(site.equals("guild")) {
            if(player.getSkills().getLevelForXp(com.rs.game.player.Skills.FISHING)<68) {
                reply(channel,"The Fishing Guild needs Fishing 68. The guild door itself is not ported; raise the level with ;;nxt level 10 68.");return;
            }
            tile=new WorldTile(2604,3423,0);
        }
        if(tile!=null) {
            move(player,channel,tile);
            reply(channel,"Moved to the "+site+" fishing site. Right-click a spot and pick its fishing option.");
            return;
        }
        if(site.equals("kit")) {
            int[][] kit={{313,200},{314,200},{10087,50},{15263,50},{11334,50},{3150,20},{3157,1},{1585,1}};
            int missing=0;for(int[] entry:kit)if(!player.getInventory().containsItem(entry[0],1))missing++;
            if(player.getInventory().getFreeSlots()<missing) {
                reply(channel,"Free "+missing+" backpack slots for the fishing bait kit.");return;
            }
            for(int[] entry:kit)if(!player.getInventory().containsItem(entry[0],1)
                    &&!Native950Skilling.giveItem(player,entry[0],entry[1]))
                reply(channel,"Item "+entry[0]+" is unavailable in this cache.");
            reply(channel,"Bait kit supplied: fishing bait, feathers, stripy feathers, living minerals, fish offcuts, karambwanji, an empty karambwan vessel and an oily fishing rod.");
            return;
        }
        if(site.equals("gws")||site.equals("barehand")) {
            int bit=site.equals("gws")?Native950FishingTables.FLAG_GWS:Native950FishingTables.FLAG_BAREHAND_ACTIVE;
            if(bit==Native950FishingTables.FLAG_BAREHAND_ACTIVE
                    &&!Native950FishingTables.has(player,Native950FishingTables.FLAG_BAREHAND_LEARNED)) {
                reply(channel,"Otto Godblessed has not taught you bare-handed fishing yet. Try ;;nxt fishing otto.");return;
            }
            boolean on=!Native950FishingTables.has(player,bit);
            Native950FishingTables.setFlag(player,bit,on);
            reply(channel,(site.equals("gws")?"Great white shark catching is now ":"Bare-handed fishing is now ")+(on?"on.":"off."));
            return;
        }
        if(site.equals("status")) {
            reply(channel,"Fishing tables: "+Native950FishingTables.summary()+"; admitted spot rows "
                    +Native950Fishing.admitted()+"; flags "+Native950FishingTables.flags(player)+".");
            return;
        }
        reply(channel,"Fishing sites: ;;nxt fishing draynor | crayfish | lumbridge | barbvillage | catherby | musa | guild | rellekka | lrc | otto | piscatoris | menaphos | karambwan | holylake | swampcaves | mortmyre | lavaeels | ashdale | prif. Also kit | gws | barehand | status.");
    }

    /** Moves to a real farming patch cluster and supplies the tools and a few seeds to test it. */
    private static void farming(Player player, Channel channel, WorldTile destination, String what) {
        int[] supplies = {5341,5343,5325,952,5329,5340,6036,6032,5350,5318,5291,5096,5305,5312,5283,5101,5280,5282,5281,5290};
        int given = 0;
        for (int id : supplies) {
            if (player.getInventory().containsItem(id,1)) continue;
            if (player.getInventory().getFreeSlots() <= 0) break;
            if (Native950Skilling.giveItem(player,id,1)) given++;
        }
        move(player, channel, destination);
        reply(channel, what + " Supplied " + given + " farming items (rake, seed dibber, trowel, spade, secateurs,"
                + " watering can, plant cure, compost, plant pot and one seed of each family). Rake first, then use a"
                + " seed on the patch; a tree seed needs the pot filled with soil first; ;;nxt trees and ;;nxt fruit"
                + " reach the tree patches.");
    }

    /** ;;nxt divination [tier]: moves beside one wisp colony's energy rift. */
    private static void divinationColony(Player player,Channel channel,String[] parts) {
        if (parts.length > 3) { reply(channel, "Usage: ;;nxt divination [tier]."); return; }
        StringBuilder names = new StringBuilder();
        for (Native950Divination.Colony colony : Native950Divination.colonies())
            names.append(names.length() == 0 ? "" : " | ").append(colony.key()).append('(').append(colony.tier.getLevel()).append(')');
        if (parts.length == 2) { reply(channel, "Wisp colonies: ;;nxt divination <tier>. " + names + "."); return; }
        Native950Divination.Colony colony = Native950Divination.colony(parts[2].toLowerCase(Locale.ROOT));
        if (colony == null) { reply(channel, "Unknown wisp colony. " + names + "."); return; }
        move(player, channel, colony.standing());
        reply(channel, "Moved to the " + colony.key() + " wisp colony (Divination level " + colony.tier.getLevel()
                + "). The energy rift is beside you; harvest a wisp to turn it into a spring.");
    }

    /** Explicit local diagnostic only: no level is changed when a character merely logs in. */
    private static void skillLevel(Player player,Channel channel,String[] parts) {
        if(parts.length!=4){reply(channel,"Usage: ;;nxt level <skill ID> <level>. This changes your saved skill level and XP.");return;}
        final int skill,level;
        try{skill=Integer.parseInt(parts[2]);level=Integer.parseInt(parts[3]);}
        catch(NumberFormatException invalid){reply(channel,"Use whole numbers for skill ID and level.");return;}
        // Explicit developer requests can exercise every cache skill requirement, including combat gear.
        if(skill<0||skill>=com.rs.game.player.Skills.SKILL_COUNT||level<1
                ||level>com.rs.game.player.Skills.getLevelCap(skill)){
            reply(channel,"Use a skill ID from 0 to 28 and a level within that skill's normal level cap.");return;
        }
        // r6 vitals: RS3 Constitution starts at level 10 (wiki "Life points": "starting at 1,000 life points
        // with level 10"); a lower level made the engine maximum 100 LP and every respawn arrive at it.
        if(skill==com.rs.game.player.Skills.HITPOINTS&&level<10){reply(channel,"Constitution cannot be set below level 10.");return;}
        if(player.getNextWorldTile()!=null||player.isNative950ForceMovementActive()||player.getNextForceMovement()!=null){reply(channel,"Wait for movement to finish first.");return;}
        player.getActionManager().forceStop();player.resetWalkSteps();player.setRouteEvent(null);
        player.getSkills().setXpWithoutRefresh(skill,com.rs.game.player.Skills.getXPForLevel(skill,level));
        player.getSkills().set(skill,level);
        Native950LeaguesGlobal.levelled(player, skill);
        reply(channel,com.rs.game.player.Skills.SKILL_NAME[skill]+" is now level "+level+". This is a saved development change.");
    }

    private static void spawn(Player player, Channel channel, String[] parts, SpawnActions spawns) {
        boolean npc=parts[0].equals("npc");
        if (parts.length<2 || parts.length>(npc?2:4)) {
            reply(channel,npc?"Usage: ;;npc <id>":"Usage: ;;obj <id> [type] [rotation]. Rotation defaults to 0.");return;
        }
        final int id,type,rotation;
        try {
            id=Integer.parseInt(parts[1]);
            type=parts.length>2?Integer.parseInt(parts[2]):-1;
            rotation=parts.length>3?Integer.parseInt(parts[3]):0;
        } catch(NumberFormatException invalid) {
            reply(channel,"Use whole numbers for the ID, object type and rotation.");return;
        }
        if (id<0 || (parts.length>2 && (type<0 || type>22)) || rotation<0 || rotation>3) {
            reply(channel,"ID must be non-negative; object type must be 0-22 and rotation 0-3.");return;
        }
        if (player.isNative950ForceMovementActive() || player.getNextForceMovement()!=null
                || player.getNextWorldTile()!=null || player.hasTeleported()) {
            reply(channel,"Wait until your movement finishes before spawning.");return;
        }
        // Spawn exactly where the player is now, not where a retained route would next move them.
        Native950Firemaking.cancelPending(player);
        player.getActionManager().forceStop();player.setRouteEvent(null);player.resetWalkSteps();
        reply(channel,npc?spawns.npc(player,id):spawns.object(player,id,type,rotation));
    }

    private static void item(Player player, Channel channel, String[] parts) {
        if (parts.length < 2 || parts.length > 3) {
            reply(channel, "Usage: ;;item <id> [quantity]. Quantity defaults to 1."); return;
        }
        final int id, quantity;
        try {
            id = Integer.parseInt(parts[1]);
            quantity = parts.length == 3 ? Integer.parseInt(parts[2]) : 1;
        } catch (NumberFormatException invalid) {
            reply(channel, "Use whole numbers for the item ID and quantity."); return;
        }
        if (id < 0 || id > Native950ItemCatalog.MAX_ITEM_ID || quantity < 1) {
            reply(channel, "Item ID must be 0-16777214 and quantity must be positive."); return;
        }
        Native950ItemCatalog.Entry item = Native950Skilling.itemType(player,id);
        if (item == null) { reply(channel, "That item is unavailable in this 950 inventory."); return; }
        if (!Native950Skilling.hasSpace(player,id,quantity)) {
            reply(channel, "Not enough backpack space or stack capacity for that quantity."); return;
        }
        if (!Native950Skilling.giveItem(player,id,quantity)) {
            reply(channel, "You cannot receive that item right now."); return;
        }
        reply(channel, "Added " + quantity + " x " + item.name + " (" + id + ") to your backpack.");
        System.out.println("[Valthyron952] Local item command: player=" + player.getIndex()
                + " id=" + id + " quantity=" + quantity);
    }

    /**
     * Keep the staged Cook home at3209,3215. Paired950 tile3209,3216 is
     * Trapdoor36687 (mask0x40000);3208,3215 is clear with a clear cardinal edge.
     * Return a fresh tile so callers cannot mutate the landmark between uses.
     */
    static WorldTile cookDestination() { return new WorldTile(3208,3215,0); }

    /** Free Crafting Guild floor tile; every ordinary Crafting station stands around it. */
    static WorldTile craftingDestination() { return new WorldTile(2934,3283,0); }
    /**
     * The post-rework Rimmington Construction site, all verified present in the 950 map data by
     * tools/Native950ConstructionMapProbe.java: furniture workbench 139147 at 2941,3229, sawmill
     * 139148 at 2942,3219, furniture storage 139146 at 2939,3220 and house portal 139151 at 2937,3221.
     * The first walkable tile of the list is used; 2941,3228 stands directly south of the workbench.
     */
    private static void constructionSite(Player player, Channel channel) {
        for (int[] candidate : new int[][]{{2941,3228},{2942,3228},{2941,3227},{2942,3226},{2942,3221}}) {
            WorldTile tile = new WorldTile(candidate[0], candidate[1], 0);
            if (!World.canMoveNPC(tile, player.getSize())) continue;
            player.resetWalkSteps(); player.setRouteEvent(null); player.setNextForceMovement(null);
            player.setNextWorldTile(tile);
            reply(channel, "Moving to the Rimmington Construction site: furniture workbench to the north"
                    + " (Construct), sawmill to the south (Cut plank). Sawmill operators are at the Varrock"
                    + " lumber yard and in Prifddinas; ;;npc 18560 spawns a Plank maker, ;;npc 5828 Barlak.");
            return;
        }
        reply(channel, "The Rimmington Construction site is blocked in this cache.");
    }

    private static final String AREA_DEBUG="native950.areaDebug";
    private static final class AreaDebug {
        int override=-1,next=-1,last=-1,end=-1,ticks=2,wait;
    }
    private static AreaDebug areaDebug(Player player,boolean create) {
        AreaDebug state=(AreaDebug)player.getTemporaryAttributtes().get(AREA_DEBUG);
        if(state==null && create) { state=new AreaDebug();player.getTemporaryAttributtes().put(AREA_DEBUG,state); }
        return state;
    }
    /** Diagnostic overrides belong only to this character session, never another logged-in player. */
    public static int resolveAreaType(Player player,int configured) {
        AreaDebug state=areaDebug(player,false);
        return state==null || state.override<0 ? configured : state.override;
    }
    private static void area(Player player,Channel channel,String[] parts) {
        if(parts.length!=2){reply(channel,"Use ;;area <n> or ;;area off.");return;}
        if(parts[1].equals("off"))player.getTemporaryAttributtes().remove(AREA_DEBUG);
        else {
            int value;
            try{value=Integer.parseInt(parts[1]);}catch(NumberFormatException invalid){reply(channel,"Use ;;area <n> or ;;area off.");return;}
            if(value<0 || value>65535){reply(channel,"areaType must fit an unsigned short.");return;}
            AreaDebug state=areaDebug(player,true);state.override=value;state.next=-1;
        }
        player.loadMapRegions();
        int selected=resolveAreaType(player,Native950MapAreas.areaTypeFor(player.getX(),player.getY(),Native950MapAreas.defaultAreaType()));
        reply(channel,"Your scene area is now "+selected+"; ;;area off restores automatic cache selection.");
    }

    /**
     * {@code ;;open <parentInterface> <component> <interfaceId>} - mount any interface into any
     * component, so an unattached panel can be located by experiment.
     *
     * <p>The port attaches 9 of the root's 101 panel slots, so most of the interface tree has
     * never been opened and nothing in the cache says where a given panel belongs. The compass is
     * interface 1919 - its component 2 carries contentType 1339, the only one in all 104,285
     * components, next to 1337 for the 3D scene and 1338 for the minimap viewport - but no root
     * slot names it and no enum maps it, so its mount point has to be found by trying.
     */
    private static void openSub(Player player, Channel channel, String[] parts) {
        if (parts.length != 4) { reply(channel, "Use ;;open <parentInterface> <component> <interfaceId>."); return; }
        int parent, component, child;
        try {
            parent = Integer.parseInt(parts[1]); component = Integer.parseInt(parts[2]); child = Integer.parseInt(parts[3]);
        } catch (NumberFormatException notANumber) { reply(channel, "Use ;;open <parentInterface> <component> <interfaceId>."); return; }
        if (parent < 0 || parent > 65535 || component < 0 || component > 65535 || child < 0 || child > 65535) {
            reply(channel, "Interface and component ids must fit an unsigned short."); return;
        }
        channel.write(Native950Packets.openSub(parent, component, child, false));
        reply(channel, "Opened " + child + " into " + parent + ":" + component + ".");
        System.out.println("[Valthyron952] Local open command: " + child + " -> " + parent + ":" + component);
    }

    /** {@code ;;unhide <interface> <component> [0|1]} - many minimap controls ship hidden. */
    private static void unhide(Player player, Channel channel, String[] parts) {
        if (parts.length < 3 || parts.length > 4) { reply(channel, "Use ;;unhide <interface> <component> [0|1]."); return; }
        int iface, component, hidden;
        try {
            iface = Integer.parseInt(parts[1]); component = Integer.parseInt(parts[2]);
            hidden = parts.length == 4 ? Integer.parseInt(parts[3]) : 0;
        } catch (NumberFormatException notANumber) { reply(channel, "Use ;;unhide <interface> <component> [0|1]."); return; }
        if (iface < 0 || iface > 65535 || component < 0 || component > 65535) {
            reply(channel, "Interface and component ids must fit an unsigned short."); return;
        }
        channel.write(Native950Packets.hideInterface(iface, component, hidden != 0));
        reply(channel, (hidden != 0 ? "Hid " : "Showed ") + iface + ":" + component + ".");
        System.out.println("[Valthyron952] Local unhide command: " + iface + ":" + component + " hidden=" + (hidden != 0));
    }

    /**
     * {@code ;;events <interface> <component> <fromSlot> <toSlot> <mask>} - enable interface
     * events on a component, so a panel the port never wired can be made to send its clicks.
     *
     * <p>Mask bit {@code n+1} enables component option {@code n}; with the bit clear the client
     * shows no option and sends nothing at all. Slot -1 addresses the component itself; a range
     * addresses the dynamic children a script created inside it, which is what panels like the
     * skills grid are built from.
     */
    private static void events(Player player, Channel channel, String[] parts) {
        if (parts.length != 6) { reply(channel, "Use ;;events <interface> <component> <fromSlot> <toSlot> <mask>."); return; }
        int iface, component, from, to, mask;
        try {
            iface = Integer.parseInt(parts[1]); component = Integer.parseInt(parts[2]);
            from = Integer.parseInt(parts[3]); to = Integer.parseInt(parts[4]); mask = Integer.parseInt(parts[5]);
        } catch (NumberFormatException notANumber) { reply(channel, "Use ;;events <interface> <component> <fromSlot> <toSlot> <mask>."); return; }
        if (iface < 0 || iface > 65535 || component < 0 || component > 65535
                || from < -1 || to > 65534 || from > to) {
            reply(channel, "Ids must fit an unsigned short and the slot range must be ordered within -1..65534."); return;
        }
        channel.write(Native950Packets.interfaceEvents(iface, component, from, to, mask));
        reply(channel, "Events on " + iface + ":" + component + " slots " + from + ".." + to + " = " + mask + ".");
        System.out.println("[Valthyron952] Local events command: " + iface + ":" + component
                + " slots " + from + ".." + to + " mask " + mask);
    }

    private static void guideClose(Channel channel, Native950SkillGuide skillGuide) {
        if (skillGuide == null) { reply(channel, "No skill guide is attached to this session."); return; }
        skillGuide.close();
        reply(channel, "Skill guide closed.");
    }

    /**
     * {@code ;;cs <scriptId> [int ...]} - run a client script with integer arguments.
     *
     * <p>The port has no IF_SETPOSITION, so a panel cannot be inset from the server directly; CS2
     * can do it, and RUNCLIENTSCRIPT is a verified writer. This exists to find the script the
     * real client uses to lay a window out inside the Management Windows shell, the same way
     * script 5682 was found for the skill guide's content pane.
     */
    private static void clientScript(Player player, Channel channel, String[] parts) {
        if (parts.length < 2) { reply(channel, "Use ;;cs <scriptId> [int ...]."); return; }
        int id;
        Object[] args = new Object[parts.length - 2];
        try {
            id = Integer.parseInt(parts[1]);
            for (int i = 2; i < parts.length; i++) args[i - 2] = Integer.valueOf(Integer.parseInt(parts[i]));
        } catch (NumberFormatException notANumber) { reply(channel, "Use ;;cs <scriptId> [int ...]."); return; }
        if (id < 0 || id > 65535) { reply(channel, "Script ids fit an unsigned short."); return; }
        channel.write(Native950Packets.runClientScript(id, args));
        StringBuilder text = new StringBuilder().append("Ran client script ").append(id).append('(');
        for (int i = 0; i < args.length; i++) text.append(i == 0 ? "" : ",").append(args[i]);
        reply(channel, text.append(").").toString());
        System.out.println("[Valthyron952] Local cs command: " + text);
    }

    /**
     * {@code ;;varbit <id> <value>} / {@code ;;varc <id> <value>} - set a client variable.
     *
     * <p>The Management Windows shell (interface 1448 at 1477:716) decides which window it is
     * showing from varbit 18994 and varc 2911; Native950Settings sets both to 9 for Settings.
     * Enum 12737 maps that window id to its interface, and key 23 is 1218, the skill guide.
     */
    private static void variable(Player player, Channel channel, String[] parts) {
        if (parts.length != 3) { reply(channel, "Use ;;varbit <id> <value> or ;;varc <id> <value>."); return; }
        int id, value;
        try { id = Integer.parseInt(parts[1]); value = Integer.parseInt(parts[2]); }
        catch (NumberFormatException notANumber) { reply(channel, "Use ;;varbit <id> <value> or ;;varc <id> <value>."); return; }
        if (id < 0 || id > 65535) { reply(channel, "Ids fit an unsigned short."); return; }
        if (parts[0].equals("varbit")) channel.write(Native950Packets.varbitLarge(id, value));
        else channel.write(Native950Packets.varcLarge(id, value));
        reply(channel, parts[0] + " " + id + " = " + value + ".");
        System.out.println("[Valthyron952] Local " + parts[0] + " command: " + id + " = " + value);
    }

    /** Optional per-player investigation; normal area selection is derived from the cache. */
    static void advanceAreaSweep(Player player) {
        AreaDebug state=areaDebug(player,false);
        if(state==null || state.next<0 || --state.wait>0)return;
        state.wait=state.ticks;
        if(state.next>state.end){state.next=-1;return;}
        state.last=state.next++;state.override=state.last;player.loadMapRegions();
        System.out.println("[Valthyron952] area sweep player="+player.getIndex()+" area="+state.last
                +" at "+player.getX()+","+player.getY()+","+player.getPlane());
    }
    private static void areaScan(Player player,Channel channel,String[] parts) {
        if(parts.length<3 || parts.length>4){reply(channel,"Use ;;areascan <from> <to> [ticks].");return;}
        int from,to,ticks;
        try{from=Integer.parseInt(parts[1]);to=Integer.parseInt(parts[2]);ticks=parts.length==4?Integer.parseInt(parts[3]):2;}
        catch(NumberFormatException invalid){reply(channel,"Use ;;areascan <from> <to> [ticks].");return;}
        if(from<0 || to>65535 || from>to || ticks<1 || ticks>20){reply(channel,"Need 0 <= from <= to <= 65535 and 1..20 ticks.");return;}
        AreaDebug state=areaDebug(player,true);state.ticks=ticks;state.wait=1;state.end=to;state.next=from;state.last=-1;
        reply(channel,"Sweeping your scene area "+from+".."+to+"; ;;areastop stops and ;;area off restores automatic selection.");
    }
    private static void areaStop(Player player,Channel channel) {
        AreaDebug state=areaDebug(player,false);
        if(state==null){reply(channel,"No sweep has run in this session.");return;}
        state.next=-1;
        reply(channel,state.last<0?"Sweep stopped.":"Stopped at area "+state.last+"; ;;area off restores automatic selection.");
    }

    /**
     * {@code ;;tele <x> <y> [plane]} - land anywhere, so a scene that renders wrong can be
     * bisected without a lodestone. The rebuild the arrival triggers is the ordinary one, so what
     * the client does with it is exactly what it does for a lodestone landing on the same tile.
     */
    private static void teleport(Player player, Channel channel, String[] parts) {
        if (parts.length < 3 || parts.length > 4) { reply(channel, "Use ;;tele <x> <y> [plane]."); return; }
        int x, y, plane;
        try {
            x = Integer.parseInt(parts[1]); y = Integer.parseInt(parts[2]);
            plane = parts.length == 4 ? Integer.parseInt(parts[3]) : player.getPlane();
        } catch (NumberFormatException notANumber) { reply(channel, "Use ;;tele <x> <y> [plane]."); return; }
        if (x < 0 || x > 16383 || y < 0 || y > 16383 || plane < 0 || plane > 3) {
            reply(channel, "Coordinates must be inside the world."); return;
        }
        WorldTile tile = new WorldTile(x, y, plane);
        World.getRegion(tile.getRegionId(), true);
        if (!World.isRegionLoaded(tile.getRegionId())) { reply(channel, "That map square is not in this cache."); return; }
        player.resetWalkSteps(); player.setRouteEvent(null); player.setNextForceMovement(null);
        player.setNextWorldTile(tile);
        String clear = World.isFloorFree(plane, x, y) ? "" : " (the tile is solid in the cache)";
        reply(channel, "Moving to " + x + "," + y + "," + plane + clear + ".");
        System.out.println("[Valthyron952] Local teleport command: player=" + player.getIndex()
                + " -> " + x + "," + y + "," + plane + " region " + tile.getRegionId()
                + " map square " + (x >> 6) + "," + (y >> 6) + clear);
    }

    /** ;;nxt runecrafting &lt;altar&gt;: the verified approach tile outside each altar's entrance. */
    private static void runecrafting(Player player, Channel channel, String[] parts) {
        if (parts.length != 3) {
            reply(channel, "Usage: ;;nxt runecrafting <" + Native950RunecraftingTeleports.names() + ">.");
            return;
        }
        WorldTile tile = Native950RunecraftingTeleports.tile(parts[2]);
        if (tile == null) {
            reply(channel, "Unknown Runecrafting destination. Use one of: " + Native950RunecraftingTeleports.names() + ".");
            return;
        }
        if (player.getNextWorldTile() != null || player.isNative950ForceMovementActive() || player.getNextForceMovement() != null) {
            reply(channel, "Wait for movement to finish first."); return;
        }
        World.getRegion(tile.getRegionId(), true);
        if (!World.canMoveNPC(tile, player.getSize())) { reply(channel, "The destination is blocked in this cache."); return; }
        player.getActionManager().forceStop(); player.resetWalkSteps(); player.setRouteEvent(null);
        player.setNextForceMovement(null); player.setNextWorldTile(tile);
        reply(channel, "Moving to the " + parts[2].toLowerCase(Locale.ROOT) + " Runecrafting location.");
    }

    /** ;;nxt slayer &lt;master&gt; â€" the retail map pin from resources/native950/slayer-masters-950.tsv. */
    private static void slayerMaster(Player player, Channel channel, String name) {
        StringBuilder known = new StringBuilder();
        for (Native950SlayerAssets.Master master : Native950SlayerAssets.masters().values()) {
            if (master.spawnX > 0 && master.spawnY > 0) {
                if (known.length() > 0) known.append(", ");
                known.append(master.name.toLowerCase(Locale.ROOT));
            }
            if (!master.name.equalsIgnoreCase(name)) continue;
            if (master.spawnX <= 0 || master.spawnY <= 0) {
                // Kuradal's wiki pin is an Ancient Cavern map-square coordinate, not a world tile.
                reply(channel, "No world tile is recorded for " + master.name + "; use the spawn rows instead."); return;
            }
            WorldTile tile = new WorldTile(master.spawnX, master.spawnY, master.spawnPlane);
            if (!World.canMoveNPC(tile, player.getSize())) {
                reply(channel, "The destination is blocked in this cache."); return;
            }
            player.resetWalkSteps(); player.setRouteEvent(null); player.setNextForceMovement(null);
            player.setNextWorldTile(tile);
            reply(channel, "Moving to " + master.name + " at " + master.spawnX + "," + master.spawnY
                    + "," + master.spawnPlane + (master.enabled ? "" : " (this master is not assignable here)") + ".");
            return;
        }
        reply(channel, "Unknown Slayer master. Try: " + known + ".");
    }

    /**
     * ";;nxt cooksassistant [reset|items|status]" - the quest test route.
     *
     * <p>With no argument it walks the character to the cook and reports the quest state. "reset"
     * puts the quest back to not-started so the whole conversation can be replayed, "items" hands
     * over one of each of the three ingredients the wiki names (bucket of milk 1927, egg 1944, pot
     * of flour 1933), and "status" only reports. Nothing here completes the quest or grants a
     * reward: the reward is only ever reachable through the cook's real dialogue.</p>
     */
    private static void cooksAssistant(Player player, Channel channel, String[] parts) {
        String action = parts.length > 2 ? parts[2].toLowerCase(java.util.Locale.ROOT) : "";
        if (parts.length > 3 || (!action.isEmpty() && !action.equals("reset")
                && !action.equals("items") && !action.equals("status"))) {
            reply(channel, "Usage: ;;nxt cooksassistant [reset|items|status]. " + Native950CooksAssistant.describe(player));
            return;
        }
        if (action.equals("reset")) {
            Native950CooksAssistant.reset(player);
            reply(channel, "Cook's Assistant reset to not started. " + Native950CooksAssistant.describe(player));
            return;
        }
        if (action.equals("items")) {
            int[] ingredients = {Native950CooksAssistant.MILK, Native950CooksAssistant.EGG, Native950CooksAssistant.FLOUR};
            int given = 0;
            for (int id : ingredients) if (Native950Skilling.giveItem(player, id, 1)) given++;
            reply(channel, given == ingredients.length
                    ? "Gave a bucket of milk, an egg and a pot of flour."
                    : "Only " + given + " of the three ingredients fit in your backpack.");
            return;
        }
        if (action.equals("status")) { reply(channel, Native950CooksAssistant.describe(player)); return; }
        WorldTile tile = cookDestination();
        if (!World.canMoveNPC(tile, player.getSize())) { reply(channel, "The Lumbridge kitchen is blocked in this cache."); return; }
        player.resetWalkSteps(); player.setRouteEvent(null); player.setNextForceMovement(null);
        player.setNextWorldTile(tile);
        reply(channel, "Lumbridge Castle kitchen. Talk to the Cook to start Cook's Assistant; the Cook-o-matic 25 "
                + "range is unlocked by finishing it. " + Native950CooksAssistant.describe(player));
    }

    /** {@code ;;herby}: Harry's shortcut to the surface roots above the zygomite cave. */
    private static void herby(Player player, Channel channel) {
        String name = player.getUsername();
        if (name == null || !name.equalsIgnoreCase("harry")) {
            reply(channel, ";;herby is Harry's shortcut to the zygomite roots."); return;
        }
        Native950LeagueGates.passTeleport(player);
        move(player, channel, Native950DndHerbyWerby.SURFACE_ARRIVAL);
    }

    /**
     * {@code ::nextstep} / {@code ;;nextstep}: Harry-only. Teleports to the current quest-helper
     * objective for the single quest in progress.
     */
    private static void nextStep(Player player, Channel channel) {
        if (!developer(player)) {
            reply(channel, "::nextstep is Harry's quest-helper teleport."); return;
        }
        reply(channel, Native950QuestNextStep.run(player));
    }

    /**
     * {@code ::coords} / {@code ;;coords}: Harry-only. Prints the standing tile (and region/chunk) for
     * placing objects, NPCs and teleports.
     */
    private static void coords(Player player, Channel channel) {
        if (!developer(player)) {
            reply(channel, "::coords is Harry's coordinate readout."); return;
        }
        int x = player.getX(), y = player.getY(), plane = player.getPlane();
        int region = player.getRegionId();
        int chunkX = x >> 3, chunkY = y >> 3;
        int localX = x & 63, localY = y & 63;
        reply(channel, "Coords: " + x + ", " + y + ", " + plane
                + "  (region " + region + ", chunk " + chunkX + "," + chunkY
                + ", local " + localX + "," + localY + ")");
    }

    /**
     * {@code ::update &lt;minutes&gt;}: Harry-only. Broadcasts "Server update in N minutes.", shows the
     * client reboot countdown (UPDATE_REBOOT_TIMER), and schedules {@link World#safeShutdown}.
     */
    private static void update(Player player, Channel channel, String[] parts) {
        if (!developer(player)) {
            reply(channel, "::update is Harry's server-update countdown."); return;
        }
        if (parts.length != 2) {
            reply(channel, "Usage: ::update <minutes> (e.g. ::update 15)."); return;
        }
        int minutes;
        try { minutes = Integer.parseInt(parts[1]); }
        catch (NumberFormatException bad) {
            reply(channel, "Usage: ::update <minutes> (e.g. ::update 15)."); return;
        }
        if (minutes < 1 || minutes > 600) {
            reply(channel, "Minutes must be between 1 and 600."); return;
        }
        if (World.exiting_start != 0) {
            reply(channel, "A server update is already running."); return;
        }
        String line = "Server update in " + minutes + " minute" + (minutes == 1 ? "" : "s") + ".";
        for (Player online : World.getPlayers()) {
            if (online == null || !online.isActive() || online.hasFinished()) continue;
            online.getPackets().sendGameMessage(line);
        }
        World.safeShutdown(false, minutes * 60);
        reply(channel, "Update started: " + line);
    }

    private static void move(Player player, Channel channel, WorldTile tile) {
        // Unloaded regions expose blocked masks. Load the destination footprint before testing it.
        int size=player.getSize();
        for(int rx=tile.getX()>>6;rx<=(tile.getX()+size-1)>>6;rx++)
            for(int ry=tile.getY()>>6;ry<=(tile.getY()+size-1)>>6;ry++)World.getRegion((rx<<8)|ry,true);
        if (!World.canMoveNPC(tile, size)) {
            Native950LeagueGates.clearTeleport(player);
            reply(channel, "The destination is blocked in this cache."); return;
        }
        player.resetWalkSteps(); player.setRouteEvent(null); player.setNextForceMovement(null);
        player.setNextWorldTile(tile);
        reply(channel, "Moving to your selected destination.");
    }
    private static void force(Player player, Channel channel) {
        // Two open cardinal tiles only, with real collision checks on both edges.
        int[][] choices = {{1,0,ForceMovement.EAST},{0,1,ForceMovement.NORTH},
                {-1,0,ForceMovement.WEST},{0,-1,ForceMovement.SOUTH}};
        for (int[] step : choices) {
            int x=player.getX(), y=player.getY(), plane=player.getPlane(), size=player.getSize();
            if (!World.checkWalkStep(plane,x,y,step[0],step[1],size)
                    || !World.checkWalkStep(plane,x+step[0],y+step[1],step[0],step[1],size)) continue;
            WorldTile target=new WorldTile(x+2*step[0],y+2*step[1],plane);
            player.resetWalkSteps(); player.setRouteEvent(null);
            player.setNextForceMovement(new ForceMovement(target, 2, step[2]));
            player.lock(3); // keep manual clicks from competing with this two-tick demonstration
            reply(channel, "Moving two clear tiles over 1.2 seconds."); return;
        }
        reply(channel, "Move to an open area before testing forced movement.");
    }
    private static void updatePrices(final Player player, Channel channel) {
        boolean started = Native950LiveExchangePrices.force(new java.util.function.Consumer<Native950LiveExchangePrices.Refresh>() {
            public void accept(final Native950LiveExchangePrices.Refresh result) {
                WorldTasksManager.schedule(new WorldTask() {
                    public void run() {
                        stop();
                        Channel current = player.getRealChannel();
                        if (!player.isActive() || player.hasFinished() || current == null || !current.isActive()) return;
                        String text;
                        String coverage = " Item ids " + result.scanFrom + "-" + result.scanTo + " of " + result.ceiling + " were checked this pass.";
                        if (result.failed < 0) text = "Grand Exchange price update failed: " + result.error + ".";
                        else if (result.failed > 0) text = "Grand Exchange prices updated with gaps: " + result.items
                                + " items, " + result.failed + " batches failed"
                                + (result.error == null ? "." : " (" + result.error + ").") + coverage;
                        else text = "Grand Exchange prices updated: " + result.items + " items." + coverage;
                        reply(current, text);
                        Native950GrandExchangeUi.changed(player);
                    }
                });
            }
        });
        reply(channel, started
                ? "Updating Grand Exchange prices from the live feed."
                : "A Grand Exchange price update is already running.");
    }

    private static void reply(Channel channel, String message) {
        for (String line : chatLines(message)) channel.write(Native950Packets.gameMessage(0, line));
    }

    /**
     * MESSAGE_GAME is a byte-sized frame: 255 bytes of payload, 7 of them the type, the integer and the flags and the
     * string terminator, so a reply longer than 248 windows-1252 characters threw inside the command (";;nxt quest" with
     * 22 registered quests, 24 Sep live test). Long replies are split into several chat lines, at "; " or a space
     * where possible.
     */
    static final int MAX_REPLY_CHARS = 240;
    static java.util.List<String> chatLines(String message) {
        java.util.List<String> lines = new java.util.ArrayList<String>();
        String rest = message == null ? "" : message;
        while (rest.length() > MAX_REPLY_CHARS) {
            int cut = rest.lastIndexOf("; ", MAX_REPLY_CHARS - 1);
            if (cut > 0) cut += 1; else cut = rest.lastIndexOf(' ', MAX_REPLY_CHARS);
            if (cut <= 0) cut = MAX_REPLY_CHARS;
            lines.add(rest.substring(0, cut).trim());
            rest = rest.substring(cut).trim();
        }
        lines.add(rest);
        return lines;
    }

}
