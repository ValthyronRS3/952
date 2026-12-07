package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.actions.Action;
import com.rs.network.protocol.modern950.Native950Packets;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * War's Retreat hub (RS wiki War's Retreat / War's Wares / Boss portal / Campfire / Marks of War).
 *
 * <p>Entry from War's Insignia 114745 (Touch) at Draynor, exit portal 114746, amenities, War and Clan
 * representative NPCs, Marks of War awards, and unlock thresholds from total Beasts KC.
 */
public final class Native950WarsRetreat {
    public static final int INSIGNIA = 114745, EXIT = 114746, CAMPFIRE = 114751, ALTAR = 114748;
    public static final int BANK = 114750, ADRENALINE = 114749, GRIMOIRE = 132111;
    public static final int REAPER_PORTAL = 114761, FATEFUL = 114764, DUMMY_PLATFORM = 114760, DUMMY_DISPENSER = 79034;
    /** Campfire multiloc children (Warm hands); vb 45684 selects the tier shown. */
    static final int[] CAMPFIRE_FORMS = {114751, 114752, 114753, 114754, 114755, 114756, 114757, 114758, 131888};
    public static final int WAR_NPC = 26773, CLAN_NPC = 31635, TRAINING_DUMMY = 30810;
    public static final int CAMPFIRE_VARBIT = 45684, WEST_PORTAL_VARBIT = 45677, EAST_PORTAL_VARBIT = 45678;
    public static final int MARKS_CURRENCY = 2426, MARKS_HOUR_CAP = 1000;
    public static final long MARKS_HOUR_MS = 60L * 60L * 1000L;

    public static final int UNLOCK_TELEPORT = 10, UNLOCK_EAST_PORTAL = 100, UNLOCK_ALTAR = 200;
    public static final int UNLOCK_ALTAR_CD = 500, UNLOCK_GRIMOIRE = 750, UNLOCK_ADRENALINE = 1000;
    public static final int UNLOCK_ADRENALINE_POTION = 2000;

    static final WorldTile INSIDE = new WorldTile(3294, 10128, 0);
    static final WorldTile INSIDE_ALT = new WorldTile(3295, 10129, 0);
    static final WorldTile DRAYNOR = new WorldTile(3105, 3308, 0);
    static final WorldTile CLAN_TILE = new WorldTile(3293, 10130, 0);
    static final WorldTile DUMMY_TILE = new WorldTile(3294, 10140, 0);

    /** Warm-hands minutes by campfire tier 0..7. */
    static final int[] WARM_MINUTES = {6, 12, 18, 36, 54, 60, 66, 72};

    private static final String SENT = "native950.wars.retreat.varbits";
    private static final String MARKS_TABLE = "/native950/wars-marks-950.tsv";
    private static final Object CLAN_LOCK = new Object();
    private static volatile boolean clanSpawned;
    private static volatile Map<String, int[]> marksByKey;
    private static volatile NPC dummyNpc;

    private Native950WarsRetreat() {}

    public static boolean inRetreat(Player p) {
        if (p == null) return false;
        int x = p.getX(), y = p.getY();
        return p.getPlane() == 0 && x >= 3275 && x <= 3315 && y >= 10115 && y <= 10160;
    }

    public static int totalBossKills(Player p) {
        if (p == null) return 0;
        Native950BossRecords.State s = Native950BossRecords.read(p);
        long total = 0;
        for (Integer v : s.kills.values()) {
            if (v != null) total += v.intValue();
        }
        return (int) Math.min(Integer.MAX_VALUE, total);
    }

    public static boolean unlocked(Player p, int threshold) {
        return totalBossKills(p) >= threshold;
    }

    public static String accessRefusal(Player p) {
        if (p == null) return "You cannot enter War's Retreat.";
        int combat = p.getSkills().getCombatLevelWithSummoning();
        int total = p.getSkills().getTotalLevel();
        if (combat >= 60 || total >= 1000) return null;
        return "You need a combat level of 60 or a total level of 1000 to enter War's Retreat.";
    }

    public static boolean acceptsObject(Player p, WorldObject o, int option) {
        if (o == null || option < 1 || option > 5) return false;
        int id = o.getId();
        if (id == INSIGNIA && option == 1) return true;
        if (id == EXIT) return true;
        if (isCampfire(id)) {
            String label = objectLabel(o, option);
            return label != null && label.toLowerCase().contains("warm");
        }
        if (id == ADRENALINE) {
            String label = objectLabel(o, option);
            return "Channel".equalsIgnoreCase(label) || option == 1;
        }
        if (id == GRIMOIRE) return true;
        if (Native950WarsPortals.accepts(p, o, option)) return true;
        if (id == DUMMY_PLATFORM || id == DUMMY_DISPENSER) return option == 1;
        if (id == REAPER_PORTAL || id == FATEFUL) return option == 1;
        return false;
    }

    static boolean isCampfire(int id) {
        for (int form : CAMPFIRE_FORMS) if (form == id) return true;
        return false;
    }

    public static void useObject(Player p, WorldObject o, int option) {
        if (p == null || o == null) return;
        int id = o.getId();
        if (id == INSIGNIA) { enter(p); return; }
        if (id == EXIT) { exit(p, o, option); return; }
        if (isCampfire(id)) { warmHands(p); return; }
        if (id == ADRENALINE) { channelAdrenaline(p); return; }
        if (id == GRIMOIRE) { grimoire(p, option); return; }
        if (Native950WarsPortals.isPortal(id) || Native950WarsPortals.accepts(p, o, option)) {
            Native950WarsPortals.use(p, o, option);
            return;
        }
        if (id == DUMMY_PLATFORM || id == DUMMY_DISPENSER) { spawnDummy(p); return; }
        if (id == REAPER_PORTAL) {
            // Soul Reaper assignments / reaper points are not minted in this world (Death dialogue).
            p.sendMessage("You need a Soul Reaper assignment before using this portal.");
            return;
        }
        if (id == FATEFUL) {
            Native950WarsPortals.enterFateful(p);
        }
    }

    public static boolean acceptsNpc(Player p, NPC npc, int option) {
        if (npc == null || option < 1 || option > 5) return false;
        int id = npc.getId();
        if (id != WAR_NPC && id != CLAN_NPC) return false;
        String label = npc.getNative950MenuOption(option);
        if (label == null) return false;
        // Talk-to stays on the harvested transcript path; we only own Shop / Check cooldown / mastery / Decant / gems.
        if (id == WAR_NPC) {
            return "Shop".equalsIgnoreCase(label) || "Check cooldown".equalsIgnoreCase(label)
                    || "Combat mastery overview".equalsIgnoreCase(label);
        }
        return "Decant".equalsIgnoreCase(label) || "Challenge gems".equalsIgnoreCase(label);
    }

    public static void useNpc(Player p, NPC npc, int option) {
        if (!acceptsNpc(p, npc, option) || p == null) return;
        if (!Native950QuestReach.nearNpc(p, npc)) return;
        String label = npc.getNative950MenuOption(option);
        if (npc.getId() == WAR_NPC) {
            if ("Shop".equalsIgnoreCase(label)) { Native950WarsWares.shop(p, npc); return; }
            if ("Check cooldown".equalsIgnoreCase(label)) { checkCooldown(p); return; }
            if ("Combat mastery overview".equalsIgnoreCase(label)) {
                p.sendMessage("Combat mastery overview is not available in this build yet.");
            }
            return;
        }
        if ("Decant".equalsIgnoreCase(label)) {
            Native950ProductionMenu menu = p.getInterfaceManager().getNative950ProductionMenu();
            Native950HerbloreDecanting.decantingOptions(p, npc, menu);
            return;
        }
        if ("Challenge gems".equalsIgnoreCase(label)) {
            p.sendMessage("Challenge gems are not sold in this build yet.");
        }
    }

    static void checkCooldown(Player p) {
        Native950WarsRetreatState s = Native950WarsRetreatState.of(p);
        long now = System.currentTimeMillis();
        if (s.marksHourStartMs <= 0 || now - s.marksHourStartMs >= MARKS_HOUR_MS) {
            p.sendMessage("You can earn up to " + MARKS_HOUR_CAP + " Marks of War this hour.");
            return;
        }
        long left = MARKS_HOUR_MS - (now - s.marksHourStartMs);
        int minutes = (int) (left / 60000L);
        p.sendMessage("You have earned " + s.marksHourEarned + " of " + MARKS_HOUR_CAP
                + " Marks of War this hour. About " + Math.max(1, minutes) + " minute(s) remain.");
    }

    public static boolean enter(Player p) {
        String why = accessRefusal(p);
        if (why != null) { p.sendMessage(why); return false; }
        WorldTile dest = arrivalTile();
        if (dest == null) { p.sendMessage("War's Retreat is obstructed."); return false; }
        if (!move(p, dest)) return false;
        ensureClanRep();
        publish(p);
        p.sendMessage("You enter War's Retreat.");
        return true;
    }

    public static boolean arriveFromDeathsOffice(Player p) {
        if (p == null) return false;
        String why = accessRefusal(p);
        if (why != null) {
            p.sendMessage(why);
            return move(p, DRAYNOR);
        }
        WorldTile dest = arrivalTile();
        if (dest == null) return move(p, DRAYNOR);
        if (!move(p, dest)) return false;
        ensureClanRep();
        publish(p);
        p.sendMessage("You arrive at War's Retreat.");
        return true;
    }

    static WorldTile arrivalTile() {
        World.getRegion(INSIDE.getRegionId(), true);
        if (World.isFloorFree(INSIDE.getPlane(), INSIDE.getX(), INSIDE.getY(), 1)) return INSIDE;
        World.getRegion(INSIDE_ALT.getRegionId(), true);
        if (World.isFloorFree(INSIDE_ALT.getPlane(), INSIDE_ALT.getX(), INSIDE_ALT.getY(), 1)) return INSIDE_ALT;
        return null;
    }

    static void exit(Player p, WorldObject o, int option) {
        String label = objectLabel(o, option);
        if (label != null && label.toLowerCase().contains("death")) {
            // Exit to Death's office: leave retreat then open the office if possible.
            if (!move(p, DRAYNOR)) return;
            p.sendMessage("You leave War's Retreat.");
            try {
                if (Native950DeathsOffice.officeOf(p) == null) Native950DeathsOffice.send(p);
            } catch (RuntimeException unavailable) {
                p.sendMessage("Death's office could not be opened.");
            }
            return;
        }
        // Exit / Exit to Draynor
        if (!move(p, DRAYNOR)) return;
        p.sendMessage("You leave War's Retreat.");
    }

    public static boolean leave(Player p) { return move(p, DRAYNOR); }

    static boolean move(Player p, WorldTile to) {
        World.getRegion(to.getRegionId(), true);
        if (!World.isFloorFree(to.getPlane(), to.getX(), to.getY(), 1)) return false;
        p.useStairs(-1, to, 0, 1);
        return true;
    }

    static void warmHands(Player p) {
        if (!inRetreat(p)) return;
        Native950WarsRetreatState s = Native950WarsRetreatState.of(p);
        int tier = Math.max(0, Math.min(WARM_MINUTES.length - 1, s.campfireTier));
        int minutes = WARM_MINUTES[tier];
        Native950Bonfire.applyBoost(p, minutes);
        p.sendMessage("You warm your hands by the campfire.");
    }

    static void channelAdrenaline(Player p) {
        if (!unlocked(p, UNLOCK_ADRENALINE)) {
            p.sendMessage("You need 1000 boss kills to use the adrenaline crystals.");
            return;
        }
        if (!inRetreat(p)) return;
        p.getActionManager().setAction(new ChannelAdrenaline());
    }

    static final class ChannelAdrenaline extends Action {
        int pulses;

        @Override
        public boolean start(Player p) {
            if (!unlocked(p, UNLOCK_ADRENALINE) || !inRetreat(p)) return false;
            p.setNextAnimation(new Animation(1651));
            setActionDelay(p, 0);
            return true;
        }

        @Override
        public boolean process(Player p) {
            return inRetreat(p) && unlocked(p, UNLOCK_ADRENALINE) && Native950Abilities.adrenaline(p) < 1000;
        }

        @Override
        public int processWithDelay(Player p) {
            int next = Math.min(1000, Native950Abilities.adrenaline(p) + 250);
            Native950Abilities.setAdrenaline(p, next);
            pulses++;
            if (next >= 1000) {
                if (unlocked(p, UNLOCK_ADRENALINE_POTION)) {
                    // Potion refresh unlock: no separate adrenaline-potion CD owner yet; note only.
                    p.sendMessage("Your adrenaline is fully restored.");
                } else {
                    p.sendMessage("Your adrenaline is fully restored.");
                }
                return -1;
            }
            return 2;
        }

        @Override
        public void stop(Player p) {
            p.setNextAnimation(new Animation(-1));
        }
    }

    static void grimoire(Player p, int option) {
        if (!unlocked(p, UNLOCK_GRIMOIRE)) {
            p.sendMessage("You need 750 boss kills to use War's Grimoire.");
            return;
        }
        // Option labels: Spellbook and Prayer Swap / Swap prayers / Swap spellbook
        if (option == 2) {
            Native950HousingServices.zarosSwitch(p);
            return;
        }
        if (option == 3) {
            int own = Native950MagicBooks.book(p);
            if (own == Native950MagicBooks.LUNAR) {
                Native950MagicBooks.zarosAltar(p, () -> Native950HousingServices.zarosSwitch(p));
            } else {
                Native950MagicBooks.zarosSwitch(p, own == Native950MagicBooks.ANCIENT
                        ? Native950MagicBooks.STANDARD : Native950MagicBooks.ANCIENT);
            }
            return;
        }
        Native950MagicBooks.zarosAltar(p, () -> Native950HousingServices.zarosSwitch(p));
    }

    static void spawnDummy(Player p) {
        if (!inRetreat(p)) return;
        synchronized (CLAN_LOCK) {
            if (dummyNpc != null && !dummyNpc.hasFinished() && World.containsNPC(dummyNpc)) {
                p.sendMessage("A training dummy is already set up.");
                return;
            }
            World.getRegion(DUMMY_TILE.getRegionId(), true);
            if (!World.isFloorFree(DUMMY_TILE.getPlane(), DUMMY_TILE.getX(), DUMMY_TILE.getY(), 1)) {
                p.sendMessage("There is no room for a training dummy.");
                return;
            }
            if (!Native950World.getInstance().hasAuthoredNpcCapacity()) {
                p.sendMessage("The training dummy could not be placed.");
                return;
            }
            NPC n = NPC.createNative950Diagnostic(TRAINING_DUMMY, DUMMY_TILE);
            Native950World.getInstance().addAuthoredNpc(n, null, 0);
            dummyNpc = n;
            p.sendMessage("You set up a training dummy.");
        }
    }

    static void ensureClanRep() {
        synchronized (CLAN_LOCK) {
            if (clanSpawned) return;
            for (NPC n : World.getNPCs()) {
                if (n != null && !n.hasFinished() && n.getId() == CLAN_NPC && n.withinDistance(CLAN_TILE, 4)) {
                    clanSpawned = true;
                    return;
                }
            }
            if (!Native950World.getInstance().hasAuthoredNpcCapacity()) return;
            World.getRegion(CLAN_TILE.getRegionId(), true);
            if (!World.isFloorFree(CLAN_TILE.getPlane(), CLAN_TILE.getX(), CLAN_TILE.getY(), 1)) return;
            NPC n = NPC.createNative950Diagnostic(CLAN_NPC, CLAN_TILE);
            Native950World.getInstance().addAuthoredNpc(n, null, 0);
            clanSpawned = true;
        }
    }

    /** Publish campfire + portal attunement varbits once per distinct state. */
    public static void publish(Player p) {
        if (p == null || p.getRealChannel() == null || !p.getRealChannel().isActive()) return;
        Native950WarsRetreatState s = Native950WarsRetreatState.of(p);
        int value = (s.campfireTier & 0xff) | ((s.westIndex & 0xff) << 8) | ((s.eastIndex & 0xff) << 16);
        Object sent = p.getTemporaryAttributtes().get(SENT);
        if (sent instanceof Integer && (Integer) sent == value) return;
        p.getVarsManager().setVarBit(CAMPFIRE_VARBIT, s.campfireTier);
        p.getVarsManager().setVarBit(WEST_PORTAL_VARBIT, s.westIndex);
        p.getVarsManager().setVarBit(EAST_PORTAL_VARBIT, s.eastIndex);
        p.getRealChannel().write(Native950Packets.varbitSmall(CAMPFIRE_VARBIT, s.campfireTier));
        p.getRealChannel().write(Native950Packets.varbitSmall(WEST_PORTAL_VARBIT, s.westIndex));
        p.getRealChannel().write(Native950Packets.varbitSmall(EAST_PORTAL_VARBIT, s.eastIndex));
        p.getTemporaryAttributtes().put(SENT, value);
    }

    public static void tick(Player p) {
        if (p == null || !p.isNative950()) return;
        if (inRetreat(p)) {
            ensureClanRep();
            publish(p);
        }
    }

    public static void onLogin(Player p) {
        if (p == null || !p.isNative950()) return;
        publish(p);
        if (inRetreat(p)) ensureClanRep();
    }

    /** Called from {@link Native950BossKillCount#record} after the kill is committed. */
    public static void awardMarks(Player p, Native950BossKey key, boolean hard) {
        if (p == null || key == null || !p.isNative950()) return;
        int[] row = marks(key.key);
        if (row == null) return;
        int amount = hard && row[1] > 0 ? row[1] : row[0];
        if (amount <= 0) return;
        Native950WarsRetreatState s = Native950WarsRetreatState.of(p);
        long now = System.currentTimeMillis();
        if (s.marksHourStartMs <= 0 || now - s.marksHourStartMs >= MARKS_HOUR_MS) {
            s.marksHourStartMs = now;
            s.marksHourEarned = 0;
        }
        int room = MARKS_HOUR_CAP - s.marksHourEarned;
        if (room <= 0) return;
        int award = Math.min(room, amount);
        long credited = Native950CurrencyPouch.credit(p, MARKS_CURRENCY, award);
        if (credited <= 0) return;
        s.marksHourEarned += (int) credited;
        s.commit(p);
    }

    static int[] marks(String key) {
        Map<String, int[]> table = marksTable();
        return table.get(key);
    }

    static Map<String, int[]> marksTable() {
        Map<String, int[]> local = marksByKey;
        if (local != null) return local;
        synchronized (Native950WarsRetreat.class) {
            if (marksByKey != null) return marksByKey;
            Map<String, int[]> loaded = new HashMap<String, int[]>();
            try (InputStream in = Native950WarsRetreat.class.getResourceAsStream(MARKS_TABLE)) {
                if (in == null) throw new IllegalStateException("Missing " + MARKS_TABLE);
                BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                for (String line; (line = reader.readLine()) != null;) {
                    if (line.isEmpty() || line.startsWith("#")) continue;
                    String[] cells = line.split("\t", -1);
                    if (cells.length < 3) continue;
                    loaded.put(cells[0].trim(), new int[]{
                            Integer.parseInt(cells[1].trim()),
                            Integer.parseInt(cells[2].trim())
                    });
                }
            } catch (Exception failure) {
                throw new IllegalStateException("Failed to load Marks of War table", failure);
            }
            marksByKey = Collections.unmodifiableMap(loaded);
            return marksByKey;
        }
    }

    /** After Altar of War recharge: reset ability cooldowns without clearing adrenaline. */
    public static void altarCooldownReset(Player p) {
        if (p == null || !unlocked(p, UNLOCK_ALTAR_CD)) return;
        Native950DefensiveAbilities.reset(p, true);
        Native950UtilityAbilities.reset(p, true);
        Native950OffensiveAbilities.reset(p, true);
        Native950Abilities.refresh(p);
        p.sendMessage("Your ability cooldowns are reset.");
    }

    static String objectLabel(WorldObject o, int option) {
        if (o == null || o.getDefinitions() == null || o.getDefinitions().options == null) return null;
        String[] opts = o.getDefinitions().options;
        if (option < 1 || option > opts.length) return null;
        return opts[option - 1];
    }
}
