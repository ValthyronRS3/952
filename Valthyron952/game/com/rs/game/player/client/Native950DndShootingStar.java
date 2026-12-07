package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Shooting Star (RS3 wiki "Shooting Star", "Crashed star", "Star sprite", "Stardust", "Shooting Star Reward Shop",
 * fetched 27 Sep 2026; Dailyscape Overhaul rules of 16 March 2026).
 *
 * <ul>
 *   <li>A crashed star falls every 2 hours (12,000 ticks) at one of the wiki's landing sites; an unfinished star
 *       vanishes when the next one falls. After a world restart the first star lands 30 seconds (50 ticks) later.</li>
 *   <li>Sizes 1-10; Mining level 10 x the current size; examine/prospect gives the size and the layer progress.</li>
 *   <li>Each layer lasts 150 + 50 x (10 - size) ticks of mining, at the same rate however many players mine it; each
 *       4-tick swing gives the size's base XP (table "Individual layer values") and one stardust.</li>
 *   <li>The first player to mine a star gets 75 x their current Mining level as XP; a star found within 10 minutes of
 *       landing cannot be mined for 2 minutes.</li>
 *   <li>Loot per swing: starbloom flower seed 1/200 at size 7+; sealed clue scrolls by size (Crashed star "Loot").</li>
 *   <li>The star sprite (10 minutes) rewards each player who helped release it, once: 70 cosmic, 30 astral, 40 gold stone
 *       spirits, 35,000 coins and the 15-minute Shooting Star buff (25% chance of an extra ore; paused while logged
 *       out, at most 255 minutes). Its Teleport goes to Wizard Rosalina once she has been visited.</li>
 *   <li>Wizard Rosalina's reward shop sells the wiki stock for stardust (APPROXIMATION: chatbox menu, not the shop UI).</li>
 * </ul>
 * APPROXIMATIONS: the size of a new star is uniform over 1-10 (the wiki publishes no distribution); telescopes, the
 * progress bars above the star, Honed/Furnace perks and the metallic meteorite fragment are
 * not modelled.
 */
public final class Native950DndShootingStar implements Native950BossModule {
    static final String KEY = "dnd:shooting-star";
    /** Crashed star object id by size (index = size); wiki infobox id1..id10. */
    static final int[] STAR = {-1, 112907, 112906, 112905, 112904, 112903, 112902, 112901, 112900, 112899, 131939};
    /** Base XP per swing by size (wiki "Individual layer values"). */
    static final double[] SWING_XP = {0, 6, 24, 54, 96, 150, 216, 294, 384, 519.7, 739.5};
    static final int SPRITE = 31504, ROSALINA = 31507, STARDUST = 13727;
    static final int COSMIC = 564, ASTRAL = 9075, GOLD_SPIRIT = 44803, COINS = 995, STARBLOOM = 58976;
    static final int CLUE_EASY = 42006, CLUE_MEDIUM = 42007, CLUE_HARD = 42008, CLUE_ELITE = 42009, CLUE_MASTER = 42010;
    static final int TELEPORT_TOKEN = 58284, BUNDLE_OF_GEMS = 58285, PORTABLE_TELESCOPE = 58283, STAR_SPRITE_PET = 58281;
    /** 2 hours between falls; 30 seconds after world boot before the first fall. */
    static final int CADENCE = 12000, START_DELAY = 50, SPRITE_TICKS = 1000, EARLY_WINDOW = 1000, EARLY_COOLDOWN = 200, SWING = 4;
    static final long BUFF_MS = 15 * 60_000L, BUFF_CAP_MS = 255 * 60_000L;
    static final WorldTile ROSALINA_TELEPORT = new WorldTile(3102, 3143, 2);

    /** One wiki landing site: the {{map}} square and the region name the telescope gives. */
    static final class Site {
        final String region; final WorldTile pin;
        Site(String region, int x, int y) { this.region = region; pin = new WorldTile(x, y, 0); }
    }
    static final List<Site> SITES = Collections.unmodifiableList(sites());
    private static List<Site> sites() {
        List<Site> s = new ArrayList<>();
        String[][] table = {
            {"in Amberfell", "4400,3398"},
            // pass 2: the wiki pins Anachronia and the Lost Grove on the world-map display grid; the game tiles are
            // display + (1536, -1920) (Anachronia lodestone 3894,4258 = 5430,2338) and display + (-576, 2496) (Lost Grove
            // standstone 1950,3040 = 1374,5536). Wiki pins: Anachronia 3979,4245 / 3804,4141 / 4073,4091; Lost Grove
            // 1886,3129 / 2008,3106.
            {"in Anachronia", "5515,2325", "5340,2221", "5609,2171"},
            {"in Asgarnia", "2945,3272", "3037,3347", "2917,3497", "2975,3241", "2904,3350", "2922,3406"},
            {"in Ashdale", "2513,2681", "2462,2715"},
            {"on Crandor or Karamja", "2823,3239", "2737,3223", "2743,3144", "2846,3038", "2828,3000"},
            {"in the Daemonheim peninsula", "3387,3716", "3492,3662"},
            {"in the Feldip Hills", "2479,2924"},
            {"in Fremennik lands or on Lunar Isle", "2728,3684", "2684,3700", "2140,3939", "2394,3815", "2376,3833", "2529,3888"},
            {"in Kandarin", "2706,3334", "2609,3234", "2590,3480", "2603,3087", "2629,3141", "2807,3442"},
            {"in the Kharidian Desert", "3457,3138", "3317,2868", "3435,2890", "3172,2911", "3283,3181", "3298,3297", "3343,3269"},
            {"in the Lost Grove", "1310,5625", "1432,5602"},
            {"in Menaphos", "3162,2798", "3199,2744"},
            {"in Misthalin", "3231,3156", "3291,3354", "3176,3363", "3259,3409"},
            {"in Morytania or on Mos Le'Harmless", "3501,3220", "3507,3486", "3687,2970"},
            {"in Piscatoris, the Gnome Stronghold or Tirannwn", "2448,3438", "2325,3157", "2342,3636", "2241,3643", "2242,3039"},
            {"in Wendlewick", "4370,3155", "4225,3475"},
            {"in the Wilderness", "3109,3570", "3017,3590", "3033,3797", "3061,3894", "3050,3941", "3092,3963"},
        };
        for (String[] row : table) for (int i = 1; i < row.length; i++) {
            String[] xy = row[i].split(",");
            s.add(new Site(row[0], Integer.parseInt(xy[0]), Integer.parseInt(xy[1])));
        }
        return s;
    }

    /** A crashed star in the world. */
    static final class Star {
        final Site site; final WorldTile tile; final int initialSize; final long landedTick;
        int size; int progress; long activeUntil = -1, mineableAt; String tagger;
        WorldObject object;
        final Map<String, Integer> dust = new HashMap<>();
        NPC sprite; long spriteUntil = -1;
        final Set<String> claimed = new HashSet<>();
        Star(Site site, WorldTile tile, int size, long landedTick) { this.site = site; this.tile = tile; this.initialSize = size; this.size = size; this.landedTick = landedTick; }
        int layerTicks() { return layerTicks(size); }
        static int layerTicks(int size) { return 150 + 50 * (10 - size); }
        boolean released() { return size <= 0; }
    }

    private long tick;
    long nextFall = -1;
    Star star;
    Site nextSite; int nextSize;
    /** Test seam: a fixed random source. */
    Native950BossRandom random = null;

    Native950DndShootingStar() { }

    private Native950BossRandom random() { return random != null ? random : Native950BossRandom.live(); }

    static Native950DndShootingStar live() { return Native950BSysDistractions.activity(Native950DndShootingStar.class); }

    public String key() { return KEY; }

    public void verifyCacheBindings() {
        Native950AchievementShootingStar.verify();
        for (int s = 1; s <= 10; s++) Native950Dnd.requireObject(STAR[s], "Crashed star");
        Native950Dnd.requireNpc(SPRITE, "Star sprite");
        Native950Dnd.requireNpc(ROSALINA, "Wizard Rosalina");
        Native950Dnd.requireItem(STARDUST, "Stardust");
        Native950Dnd.requireItem(COSMIC, "Cosmic rune"); Native950Dnd.requireItem(ASTRAL, "Astral rune");
        Native950Dnd.requireItem(GOLD_SPIRIT, "Gold stone spirit"); Native950Dnd.requireItem(STARBLOOM, "Starbloom flower seed");
        Native950Dnd.requireItem(CLUE_EASY, "Sealed clue scroll (easy)"); Native950Dnd.requireItem(CLUE_MASTER, "Sealed clue scroll (master)");
        Native950Dnd.requireItem(TELEPORT_TOKEN, "Shooting Star teleport token"); Native950Dnd.requireItem(BUNDLE_OF_GEMS, "Bundle of gems");
        Native950Dnd.requireItem(PORTABLE_TELESCOPE, "Portable telescope"); Native950Dnd.requireItem(STAR_SPRITE_PET, "Star sprite");
    }

    public int[] npcIds() { return new int[]{SPRITE, ROSALINA}; }
    public int[] objectIds() { int[] ids = new int[10]; for (int s = 1; s <= 10; s++) ids[s - 1] = STAR[s]; return ids; }
    public int[] itemIds() { return new int[]{STARDUST, TELEPORT_TOKEN, PORTABLE_TELESCOPE}; }

    static int sizeOf(int objectId) { for (int s = 1; s <= 10; s++) if (STAR[s] == objectId) return s; return -1; }

    // ------------------------------------------------------------------ world

    long tick() { return tick; }

    public void worldTick() {
        tick++;
        // First schedule after world boot: land in 30 seconds, then every 2 hours.
        if (nextFall < 0) { nextFall = tick + START_DELAY; forecast(); }
        if (tick >= nextFall) { fall(); nextFall = tick + (star == null ? 100 : CADENCE); forecast(); }
        Star s = star;
        if (s == null) return;
        if (!s.released()) {
            if (tick < s.activeUntil) {
                s.progress++;
                if (s.progress >= s.layerTicks()) layer(s);
            }
        } else if (s.spriteUntil >= 0 && tick >= s.spriteUntil) {
            removeSprite(s);
            star = null;
        }
    }

    /** A new star falls now (the previous one, if any, vanishes). Returns it, or null when no site could hold it. */
    void forecast(){List<Site> candidates=new ArrayList<>(SITES);nextSite=null;
        while(!candidates.isEmpty()){Site candidate=candidates.remove(random().between(0,candidates.size()-1));if(placement(candidate.pin)!=null){nextSite=candidate;break;}}
        nextSize=random().between(1,10);
    }

    Star fall() {
        clear();
        if(nextSite!=null){Site site=nextSite;int size=nextSize;nextSite=null;Star planned=land(site,size);if(planned!=null)return planned;}
        List<Site> shuffled = new ArrayList<>(SITES);
        Native950BossRandom r = random();
        for (int attempts = 0; attempts < 8 && !shuffled.isEmpty(); attempts++) {
            Site site = shuffled.remove(r.between(0, shuffled.size() - 1));
            Star s = land(site, r.between(1, 10));
            if (s != null) return s;
        }
        return null;
    }

    /** Lands a star of {@code size} at {@code site} (test seam and scheduler). Clears any previous star first. */
    Star land(Site site, int size) {
        clear();
        WorldTile tile = placement(site.pin);
        if (tile == null) return null;
        Star s = new Star(site, tile, size, tick);
        s.object = new WorldObject(STAR[size], 10, 0, tile.getX(), tile.getY(), tile.getPlane());
        World.spawnObject(s.object);
        star = s;
        Native950AchievementShootingStar.landed(s);
        announce(s);
        return s;
    }

    /** World chat news line and Discord webhook when a crashed star appears. */
    private void announce(Star s) {
        if (s == null || s.site == null || s.tile == null) return;
        String where = s.site.region;
        int x = s.tile.getX(), y = s.tile.getY();
        // News-style world announcement: size, region phrase from the wiki sites table, and tile.
        World.sendWorldMessage("<img=6><col=FFD700>News (" + Native950Discord.worldLabel()
                + "): A size " + s.size + " shooting star has crashed "
                + where + " at (" + x + ", " + y + ").</col>", false);
        Native950Discord.shootingStar(s.size, where, x, y);
    }

    /** The pin square, or the nearest square within 4 whose 2x2 footprint is free floor on the 950 map. */
    static WorldTile placement(WorldTile pin) {
        try { World.getRegion(pin.getRegionId(), true); } catch (RuntimeException unavailable) { return null; }
        for (int r = 0; r <= 4; r++)
            for (int dx = -r; dx <= r; dx++) for (int dy = -r; dy <= r; dy++) {
                if (Math.max(Math.abs(dx), Math.abs(dy)) != r) continue;
                int x = pin.getX() + dx, y = pin.getY() + dy;
                if (World.isFloorFree(pin.getPlane(), x, y, 2) && World.getObjectWithType(new WorldTile(x, y, pin.getPlane()), 10) == null) return new WorldTile(x, y, pin.getPlane());
            }
        return null;
    }

    private void layer(Star s) {
        s.progress = 0;
        s.size--;
        if (s.object != null) World.removeObject(s.object);
        s.object = null;
        if (s.size > 0) {
            s.object = new WorldObject(STAR[s.size], 10, 0, s.tile.getX(), s.tile.getY(), s.tile.getPlane());
            World.spawnObject(s.object);
            return;
        }
        // Star sprite released (size 1 mined to the core).
        s.sprite = Native950Dnd.spawnNpc(SPRITE, s.tile, 0);
        s.spriteUntil = tick + SPRITE_TICKS;
        for (Player p : Native950Dnd.playersNear(s.tile, 16))
            if (p.getActionManager().getAction() instanceof Mine) p.getActionManager().forceStop();
    }

    private void removeSprite(Star s) {
        Native950Dnd.despawnNpc(s.sprite);
        s.sprite = null;
    }

    /** Removes the current star (and its sprite). */
    void clear() {
        Star s = star;
        if (s == null) return;
        if (s.object != null) World.removeObject(s.object);
        s.object = null;
        removeSprite(s);
        star = null;
    }

    public void worldCleared() { clear(); tick = 0; nextFall = -1; nextSite=null; }

    // ------------------------------------------------------------------ the crashed star

    public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (o == null || sizeOf(o.getId()) < 0) return false;
        String label = Native950Dnd.objectOption(o, option);
        return "Mine".equalsIgnoreCase(label) || "Prospect".equalsIgnoreCase(label);
    }

    public void useObject(Player p, WorldObject o, int option) {
        Star s = star;
        if (s == null || s.released() || s.object == null || !s.tile.matches(o)) { p.sendMessage("The star has gone."); return; }
        if ("Prospect".equalsIgnoreCase(Native950Dnd.objectOption(o, option))) { p.sendMessage(prospect(s)); return; }
        mine(p, s);
    }

    public String examineObject(Player p, WorldObject o) {
        int size = o == null ? -1 : sizeOf(o.getId());
        return size < 0 ? null : "This is a size " + size + " star.";
    }

    String prospect(Star s) {
        int percent = (int) Math.floor(100.0 * s.progress / s.layerTicks());
        return "This is a size " + s.size + " star. A Mining level of at least " + (s.size * 10) + " is required to mine this layer. It has been mined "
                + percent + "% of the way to the next layer.";
    }

    boolean mine(Player p, Star s) {
        if(!Native950AchievementShootingStar.ready(p)||s!=star||s.released()||s.object==null||!Native950Mining.inReach(p,s.object))return false;
        String refusal = refusal(p, s);
        if (refusal != null) { p.sendMessage(refusal); return false; }
        if (s.tagger == null && tick - s.landedTick < EARLY_WINDOW && s.mineableAt == 0) s.mineableAt = tick + EARLY_COOLDOWN;
        if(s.tagger==null){
            java.util.Map<String,Long> next=Native950Dnd.state(p);next.put("star.found",Math.min(Integer.MAX_VALUE,next.getOrDefault("star.found",0L)+1));
            Native950FeatureState prepared;try{prepared=Native950FeatureState.stored(p).with(Native950Dnd.TAG,Native950Dnd.encode(next));
                if(!Native950FarmingPlanterPurchase.saveFits(p,prepared,Native950Dnd.TAG))return false;
            }catch(IllegalArgumentException full){return false;}
            s.tagger=p.getUsername();prepared.commit(p);Native950Dnd.xp(p,Skills.MINING,75.0*p.getSkills().getLevel(Skills.MINING));
            Native950AchievementShootingStar.publish(p);p.sendMessage("<col=ffff00>Congratulations! You were the first person to find this star!");
        }
        if (tick < s.mineableAt) {
            long seconds = (s.mineableAt - tick) * 600 / 1000;
            p.sendMessage("The star is still too hot to mine. It will cool down in " + (seconds / 60) + " minute" + (seconds / 60 == 1 ? "" : "s") + " and " + (seconds % 60) + " seconds.");
            return false;
        }
        return p.getActionManager().setAction(new Mine(this, s));
    }

    String refusal(Player p, Star s) {
        if (p.getSkills().getLevel(Skills.MINING) < s.size * 10) return "You need a Mining level of at least " + (s.size * 10) + " to mine this layer of the star.";
        if (Native950Mining.bestPickaxe(p) == null) return "You need a pickaxe you have the Mining level to use.";
        if (!Native950Skilling.hasSpace(p, STARDUST, 1)) return "Inventory full. To make more room, sell, drop or bank something.";
        return null;
    }

    /** One swing: XP, one stardust, loot rolls; keeps the layer ticking. False stops the player. */
    boolean swing(Player p, Star s) {
        if (s != star || s.released() || refusal(p, s) != null) return false;
        String name = p.getUsername();
        s.activeUntil = tick + SWING + 1;
        double xp = SWING_XP[s.size];
        Native950Urns.fill(p, Skills.MINING, s.size * 10, xp);
        xp *= 1.0 + Native950MiningBoosts.experiencePercent(p) / 100.0;
        Native950Dnd.xp(p, Skills.MINING, xp);
        int dust = 1 + (hasBuff(p) && random().chance(0.25D) ? 1 : 0);
        if (!Native950Skilling.giveItem(p, STARDUST, dust)) {
            if(dust==1||!Native950Skilling.giveItem(p,STARDUST,1))return false;
            dust=1;
        }
        s.dust.merge(name, dust, Integer::sum);
        if(s.dust.get(name)>=200)Native950AchievementEvents.mark(p,2786,0);
        Native950Dnd.add(p, "star.dust", dust);
        loot(p, s.size);
        return true;
    }

    private void loot(Player p, int size) {
        Native950BossRandom r = random();
        if (size >= 7 && r.between(1, 200) == 1) Native950Dnd.give(p, STARBLOOM, 1);
        // Crashed star "Clue scrolls": per-size rows, denominators 225,000 / 22,500,000.
        int[][] rows;
        if (size <= 4) rows = new int[][]{{CLUE_EASY, 7000}, {CLUE_MEDIUM, 3000}};
        else if (size == 5) rows = new int[][]{{CLUE_EASY, 5000}, {CLUE_MEDIUM, 4000}, {CLUE_HARD, 1000}};
        else if (size == 6) rows = new int[][]{{CLUE_EASY, 4000}, {CLUE_MEDIUM, 3000}, {CLUE_HARD, 2000}, {CLUE_ELITE, 990}, {CLUE_MASTER, 10}};
        else if (size == 7) rows = new int[][]{{CLUE_EASY, 2000}, {CLUE_MEDIUM, 3000}, {CLUE_HARD, 3000}, {CLUE_ELITE, 1980}, {CLUE_MASTER, 20}};
        else rows = new int[][]{{CLUE_MEDIUM, 2000}, {CLUE_HARD, 5000}, {CLUE_ELITE, 2970}, {CLUE_MASTER, 30}};
        int roll = r.between(0, 22_500_000 - 1), acc = 0;
        for (int[] row : rows) { acc += row[1]; if (roll < acc) { if (Native950Dnd.carried(p, row[0]) == 0 && !p.getBank().containsItem(row[0], 1)) Native950Dnd.give(p, row[0], 1); break; } }
    }

    /** The mining action on the current star: one swing every 4 ticks with the best pickaxe's animation. */
    static final class Mine extends Action {
        final Native950DndShootingStar module; final Star star; int anim = -1, animDelay;
        Mine(Native950DndShootingStar module, Star star) { this.module = module; this.star = star; }
        private boolean check(Player p) {
            return module.star == star && !star.released() && star.object != null && !p.isDead() && !p.hasFinished() && !p.isLocked()
                    && Native950Mining.inReach(p, star.object) && module.refusal(p, star) == null;
        }
        @Override public boolean start(Player p) {
            if (!check(p)) { String why = module.refusal(p, star); if (why != null) p.sendMessage(why); return false; }
            anim = Native950Mining.animation(Native950Mining.bestPickaxe(p));
            p.setNextFaceWorldTile(star.tile);
            if (anim >= 0) { p.setNextAnimation(new Animation(anim)); animDelay = Native950Mining.animationDelay(anim); }
            p.sendMessage("You swing your pickaxe at the star.", true);
            setActionDelay(p, SWING - 1); // ActionManager: a delay of n runs the next swing on tick n + 1
            return true;
        }
        @Override public boolean process(Player p) {
            if (!check(p)) return false;
            if (anim >= 0 && --animDelay <= 0) { p.setNextAnimation(new Animation(anim)); animDelay = Native950Mining.animationDelay(anim); }
            return true;
        }
        @Override public int processWithDelay(Player p) {
            if (!check(p) || !module.swing(p, star)) return -1;
            return SWING - 1;
        }
        @Override public void stop(Player p) { p.setNextAnimation(new Animation(-1)); setActionDelay(p, 3); }
    }

    // ------------------------------------------------------------------ the Shooting Star buff

    private static final Object BUFF = new Object();

    static long buffRemaining(Player p) {
        Object until = p.getTemporaryAttributtes().get(BUFF);
        return until instanceof Long ? Math.max(0, (Long) until - com.rs.utils.Utils.currentTimeMillis()) : 0;
    }
    static boolean hasBuff(Player p) { return buffRemaining(p) > 0; }
    static void extendBuff(Player p, long ms) {
        long left = Math.min(BUFF_CAP_MS, buffRemaining(p) + ms);
        p.getTemporaryAttributtes().put(BUFF, com.rs.utils.Utils.currentTimeMillis() + left);
    }

    /**
     * Mining hook (Mining#grantNativeYield): the Shooting Star buff's 25% chance of one more of the base yield. It stacks
     * with the Varrock armour / golden mining suit double-ore roll (wiki: "up to three ores from a single rock").
     */
    public static int buffExtraOre(Player p, int base) {
        if (p == null || !p.isNative950() || !hasBuff(p) || base <= 0) return 0;
        return java.util.concurrent.ThreadLocalRandom.current().nextInt(100) < 25 ? base : 0;
    }

    public void onLogout(Player p) { Native950Dnd.put(p, "star.buffMs", buffRemaining(p)); }
    public void onLogin(Player p) {
        long left = Native950Dnd.get(p, "star.buffMs");
        if (left > 0) p.getTemporaryAttributtes().put(BUFF, com.rs.utils.Utils.currentTimeMillis() + Math.min(BUFF_CAP_MS, left));
    }

    // ------------------------------------------------------------------ star sprite and Wizard Rosalina

    public boolean handlesNpc(Player p, NPC n, int option) {
        if (n == null) return false;
        if (n.getId() == SPRITE) return Native950Dnd.isOption(n, option, "Talk to") || Native950Dnd.isOption(n, option, "Teleport");
        if (n.getId() == ROSALINA) return Native950Dnd.isOption(n, option, "Talk to") || Native950Dnd.isOption(n, option, "Open shop");
        return false;
    }

    public void interactNpc(Player p, NPC n, int option) {
        if (n.getId() == SPRITE) {
            if (Native950Dnd.isOption(n, option, "Teleport")) spriteTeleport(p, n); else spriteTalk(p, n);
            return;
        }
        Native950Dnd.put(p, "star.rosalina", 1);
        if (Native950Dnd.isOption(n, option, "Open shop")) Native950Dnd.talk(p, n, steps(shop(p)));
        else Native950Dnd.talk(p, n, steps(say(ROSALINA, "Hello, adventurer. I watch the skies for falling stars. Bring me the stardust you mine from them and I will trade you for it."),
                menu("Select an option", labels("Let's trade.", "How do I find the stars?", "Reclaim my telescope.", "Goodbye."),
                        steps(shop(p)),
                        steps(say(ROSALINA, "A star falls somewhere in Gielinor roughly every hour and a half. Mine it down to its core and the star sprite inside will reward you."),
                              say(ROSALINA, "You need a Mining level of ten times the star's size to mine a layer of it.")),
                        steps(perform(()->reclaimTelescope(p))),
                        steps(me("Goodbye.")))));
    }

    Star starOf(NPC sprite) { Star s = star; return s != null && s.sprite == sprite ? s : null; }

    void spriteTalk(Player p, NPC n) {
        Star s = starOf(n);
        String name = p.getUsername();
        if (s == null || !s.dust.containsKey(name)&&!name.equals(s.tagger)) {
            Native950Dnd.talk(p, n, steps(say(SPRITE, "I don't think I heard you mining this star."), me("Really? I... er... I've been here this whole time!"),
                    say(SPRITE, "My ears are very sensitive, and I'm quite sure I didn't hear you."), me("Worth a shot.")));
            return;
        }
        if (s.claimed.contains(name)) {
            Native950Dnd.talk(p, n, steps(say(SPRITE, "Hello, strange creature."), me("Hello!"), say(SPRITE, "Goodbye strange creature!")));
            return;
        }
        if(!claimReward(p,s,n))return;
        long minutes = buffRemaining(p) / 60_000L;
        Native950Dnd.talk(p, n, steps(say(SPRITE, "Thank you for helping me out of here."),
                say(SPRITE, "I have rewarded you by making it so you can mine extra ore for the next " + minutes + " minutes. Also, have 70 cosmic runes, 30 astral runes, 40 gold stone spirits, and 35,000 coins.")));
    }

    /** Star sprite reward (Star sprite "Rewards"; Shooting Star Dailyscape rules). */
    boolean claimReward(Player p,Star s,NPC n) {
        final String name=p.getUsername();
        java.util.function.BooleanSupplier valid=()->Native950AchievementShootingStar.ready(p)&&s==star&&s.released()&&s.sprite==n
            &&n!=null&&!n.hasFinished()&&World.containsNPC(n)&&p.getPlane()==n.getPlane()&&p.withinDistance(n,2)
            &&tick<s.spriteUntil&&!s.claimed.contains(name)&&(s.dust.containsKey(name)||name.equals(s.tagger));
        if(!valid.getAsBoolean())return false;
        java.util.Map<String,Long> state=Native950Dnd.state(p);state.put("star.sprites",Math.min(Integer.MAX_VALUE,state.getOrDefault("star.sprites",0L)+1));
        Native950FeatureState before=Native950FeatureState.stored(p),next;
        try{next=before.with(Native950Dnd.TAG,Native950Dnd.encode(state));if(!Native950FarmingPlanterPurchase.saveFits(p,next,Native950Dnd.TAG))return false;}
        catch(IllegalArgumentException full){return false;}
        boolean paid=Native950QuestExchange.exchange(p,new Item[0],new Item[]{new Item(COSMIC,70),new Item(ASTRAL,30),new Item(GOLD_SPIRIT,40),new Item(COINS,35000)},
            ()->0,()->valid.getAsBoolean()&&Native950FeatureState.stored(p)==before,
            ()->{next.commit(p);s.claimed.add(name);extendBuff(p,BUFF_MS);});
        if(paid)Native950AchievementShootingStar.publish(p);else p.sendMessage("Make room in your backpack for the star sprite's rewards.");
        return paid;
    }

    void spriteTeleport(Player p, NPC n) {
        if (Native950Dnd.get(p, "star.rosalina") == 0) {
            Native950Dnd.talk(p, n, steps(say(SPRITE, "What are you trying to do?"), me("I'm.... honestly not sure."),
                    box("You must visit Wizard Rosalina on the second floor of the Wizards' Tower to be able to teleport from a fallen star.")));
            return;
        }
        Native950Dnd.talk(p, n, steps(menu("Teleport to Wizard Rosalina?", labels("Yes.", "No."),
                steps(say(SPRITE, "Happy travels!"), perform(() -> Native950DndTeleport.start(p, ROSALINA_TELEPORT))),
                steps())));
    }

    /** Shooting Star Reward Shop (Template:Shooting Star Reward Shop stock). */
    static final Object[][] STOCK = {
        {"Shooting Star teleport token", TELEPORT_TOKEN, 350},
        {"Bundle of gems", BUNDLE_OF_GEMS, 400},
        {"Cosmic rune", COSMIC, 8},
        {"Astral rune", ASTRAL, 15},
        {"Gold stone spirit", GOLD_SPIRIT, 50},
    };

    Step shop(Player p) {
        return menu("Stardust: " + Native950CurrencyPouch.available(p, STARDUST), labels("Consumables", "Unlocks", "Nothing, thanks."),
                steps(act(() -> steps(consumables(p, 0)))),
                steps(act(() -> steps(unlocks(p)))),
                steps());
    }

    private Step consumables(Player p, int from) {
        List<String> labels = new ArrayList<>(); List<List<Step>> branches = new ArrayList<>();
        for (int i = from; i < STOCK.length && labels.size() < 4; i++) {
            final Object[] row = STOCK[i];
            labels.add(row[0] + " (" + row[2] + " each)");
            branches.add(steps(menu("Buy how many " + row[0] + "?", labels("1", "10", "100", "Back"),
                    steps(perform(() -> buy(p, (Integer) row[1], (Integer) row[2], 1))),
                    steps(perform(() -> buy(p, (Integer) row[1], (Integer) row[2], 10))),
                    steps(perform(() -> buy(p, (Integer) row[1], (Integer) row[2], 100))),
                    steps())));
        }
        final int next = from + labels.size();
        if (next < STOCK.length) { labels.add("More..."); branches.add(steps(act(() -> steps(consumables(p, next))))); }
        return Native950Dnd.menuOf("Stardust: " + Native950CurrencyPouch.available(p, STARDUST), labels, branches);
    }

    static boolean buy(Player p, int item, int price, int amount) {
        long cost = (long) price * amount;
        if (amount <= 0 || price <= 0 || cost > Integer.MAX_VALUE || Native950CurrencyPouch.available(p, STARDUST) < cost) { p.sendMessage("You need " + cost + " stardust for that."); return false; }
        if (!Native950CurrencyPouchCosts.exchange(p, new Item[]{new Item(STARDUST, (int)cost)}, new Item[]{new Item(item, amount)})) return false;
        p.sendMessage("You buy " + amount + " x " + Native950Dnd.itemName(item) + " for " + cost + " stardust.");
        return true;
    }

    private Step unlocks(Player p) {
        int tier = (int) Native950Dnd.get(p, "star.telescope");
        String scope = tier >= 3 ? "Portable telescope (all tiers owned)" : "Portable telescope " + (tier + 1) + " (" + (2500 * (tier + 1)) + ")";
        return menu("Unlocks", labels(scope, "Stargazer title (3000)", "Star sprite pet (10000)", "Back"),
                steps(perform(() -> unlockTelescope(p))),
                steps(perform(() -> unlockFlag(p, "star.title", 3000, "You unlock the Stargazer title."))),
                steps(perform(() -> unlockFlag(p, "star.pet", 10000, "You unlock the star sprite pet."))),
                steps());
    }

    static boolean reclaimTelescope(Player p){
        if(Native950Dnd.get(p,"star.telescope")<1||Native950QuestExchange.owns(p,PORTABLE_TELESCOPE))return false;
        return Native950QuestExchange.exchange(p,new Item[0],new Item[]{new Item(PORTABLE_TELESCOPE)},()->0,
            ()->Native950Dnd.get(p,"star.telescope")>0&&!Native950QuestExchange.owns(p,PORTABLE_TELESCOPE),()->{});
    }

    static boolean unlockTelescope(Player p) {
        int tier = (int) Native950Dnd.get(p, "star.telescope");
        if (tier >= 3) { p.sendMessage("You already own the best portable telescope."); return false; }
        int cost = 2500 * (tier + 1);
        java.util.Map<String, Long> next = Native950Dnd.state(p); next.put("star.telescope", (long)tier + 1);
        if (!Native950CurrencyPouchCosts.exchange(p, new Item[]{new Item(STARDUST, cost)},
                tier == 0 ? new Item[]{new Item(PORTABLE_TELESCOPE, 1)} : new Item[0],
                () -> Native950Dnd.get(p, "star.telescope") == tier, Native950Dnd.TAG, Native950Dnd.encode(next))) return false;
        Native950AchievementShootingStar.publish(p);
        p.sendMessage("You unlock portable telescope " + (tier + 1) + ".");
        return true;
    }

    static boolean unlockFlag(Player p, String key, int cost, String done) {
        if(!("star.title".equals(key)&&cost==3000||"star.pet".equals(key)&&cost==10000))return false;
        if (Native950Dnd.get(p, key) != 0) { p.sendMessage("You have already unlocked that."); return false; }
        java.util.Map<String, Long> next = Native950Dnd.state(p); next.put(key, 1L);
        if (!Native950CurrencyPouchCosts.exchange(p, new Item[]{new Item(STARDUST, cost)}, new Item[0],
                () -> Native950Dnd.get(p, key) == 0, Native950Dnd.TAG, Native950Dnd.encode(next))) return false;
        Native950AchievementShootingStar.publish(p);
        p.sendMessage(done);
        return true;
    }

    // ------------------------------------------------------------------ items

    public boolean handlesItem(Player p, int id, String option) {
        return (id == PORTABLE_TELESCOPE && "Observe".equalsIgnoreCase(option)) || (id == STARDUST && "Teleport".equalsIgnoreCase(option)) || (id == TELEPORT_TOKEN && option != null && !"Drop".equalsIgnoreCase(option) && !"Destroy".equalsIgnoreCase(option) && !"Examine".equalsIgnoreCase(option));
    }

    public void useInventory(Player p, int slot, int id, String option) {
        if(id==PORTABLE_TELESCOPE){
            int tier=(int)Native950Dnd.get(p,"star.telescope");if(tier<1)return;
            if(nextSite==null)forecast();if(nextSite==null){p.sendMessage("The sky is too cloudy to locate the next star.");return;}long minutes=Math.max(0,nextFall-tick)*600/60000;
            int window=tier>=3?2:tier==2?9:24;long low=minutes/window*window;
            String size=tier>=3?Integer.toString(nextSize):tier==2?nextSize<=2?"very small":nextSize<=4?"fairly small":nextSize<=6?"average":"very big":nextSize<=3?"small":nextSize<=6?"fairly big":"big";
            p.sendMessage("The next star will land "+nextSite.region+" in "+low+" to "+(low+window)+" minutes. Its size is "+size+".");return;
        }
        if (id == STARDUST) {
            teleportToRosalina(p);
            return;
        }
        Star s = star;
        if (s == null || s.released() || s.object == null) { p.sendMessage("There is no crashed star to teleport to right now."); return; }
        WorldTile to = besideStar(s);
        if (to == null) { p.sendMessage("There is no room beside the star."); return; }
        if (Native950DndTeleport.start(p, to)) Native950Dnd.take(p, TELEPORT_TOKEN, 1);
    }

    static boolean teleportToRosalina(Player p) {
        if (Native950Dnd.get(p, "star.rosalina") == 0) { p.sendMessage("You must visit Wizard Rosalina on the second floor of the Wizards' Tower before you can teleport to her."); return false; }
        return Native950DndTeleport.start(p, ROSALINA_TELEPORT);
    }

    static WorldTile besideStar(Star s) {
        int[][] around = {{-1, 0}, {-1, 1}, {2, 0}, {2, 1}, {0, -1}, {1, -1}, {0, 2}, {1, 2}};
        for (int[] d : around) { WorldTile t = s.tile.transform(d[0], d[1], 0); if (World.isFloorFree(t.getPlane(), t.getX(), t.getY())) return t; }
        return null;
    }

    public String describe(Player p) {
        Star s = star;
        if (s == null) return "Shooting Star: next star in " + Math.max(0, nextFall - tick) + " ticks";
        return "Shooting Star: size " + s.size + " " + s.site.region + " at " + s.tile.getX() + "," + s.tile.getY() + (s.released() ? " (sprite released)" : "");
    }

    /** Tracker line: where the current star is (region only, as the telescopes tell it) and when the next falls. */
    String trackerLine() {
        Star s = star;
        String next = Native950Dnd.duration(Math.max(0, nextFall - tick) * 600L);
        if (s == null) return "Shooting Star: the next star falls in about " + next + ".";
        return "Shooting Star: a size " + Math.max(s.size, 0) + " star has landed " + s.site.region.toLowerCase(Locale.ROOT)
                + (s.released() ? " (its sprite is free)" : "") + "; the next falls in about " + next + ".";
    }
}
