package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.filestore.store.Store;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.Animation;
import com.rs.game.Graphics;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.firemaking.Firemaking;
import com.rs.game.player.actions.firemaking.defs.Log;
import com.rs.game.tasks.WorldTask;
import com.rs.game.tasks.WorldTasksManager;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/** Native boundary for the original Firemaking/Bonfire actions and their shared Log definitions. */
public final class Native950Firemaking {
    private static final Properties PINS = pins();
    private static final String PENDING="native950.firemaking.pending";
    /** SKILLS15: wiki Fire / Barbarian Firemaking - "You can't light a fire here." (was "You cannot light a fire here; find a different area."). */
    public static final String CANNOT_LIGHT="You can't light a fire here.";
    private static Store verifiedStore;
    private static final Map<String,Boolean> verified = new HashMap<String,Boolean>();
    private static final Access LIVE = new Access() {
        public boolean supported(Log log) { return supports(log); }
        public boolean clear(WorldTile tile) {
            return World.canMoveNPC(tile.getPlane(),tile.getX(),tile.getY(),1)
                    && World.getObjectWithSlot(tile, Region.OBJECT_SLOT_FLOOR) == null;
        }
        public FloorItem drop(Player player, Log log, WorldTile tile) {
            FloorItem pile=World.addGroundItem(new Item(log.getLogId(),1),tile,player,true,60,0,false);
            if (pile != null) pile.setPublicTransferAllowed(com.rs.game.player.content.ItemConstants.isTradeable(pile));
            return pile;
        }
        public boolean present(FloorItem pile) {
            for (FloorItem item : World.getRegion(pile.getTile().getRegionId()).getGroundItemsSafe())
                if (item == pile) return true;
            return false;
        }
        public boolean remove(FloorItem pile) { return World.removeGroundItem(pile); }
        public void fire(Log log, WorldTile tile) {
            World.spawnTempGroundObject(new WorldObject(log.getFireId(),10,0,tile.getX(),tile.getY(),tile.getPlane()),592,log.getLife(),true);
        }
        public boolean bankAshes(Player player) { // SKILLS15: Tarromin incense banks the fire's ashes when it is lit
            com.rs.game.player.Bank bank=player.getBank();
            if (bank==null||(bank.getItem(592)==null&&!bank.hasBankSpace())) return false;
            bank.addItem(new Item(592,1),false);
            return true;
        }
        public void fireWithoutAshes(Log log, WorldTile tile) {
            final WorldObject fire=new WorldObject(log.getFireId(),10,0,tile.getX(),tile.getY(),tile.getPlane());
            World.spawnObject(fire);
            WorldTasksManager.schedule(new WorldTask() {
                @Override public void run() { // Same stale-fire guard as World.spawnTempGroundObject, but no ashes are left behind.
                    if (World.getObjectWithSlot(fire,Region.OBJECT_SLOTS[fire.getType()])==fire) World.removeObject(fire,true);
                }
            },com.rs.utils.Utils.msToTicks(log.getLife()));
        }
        public void later(Runnable task) { WorldTasksManager.schedule(new WorldTask() {
            @Override public void run() { task.run(); }
        },1); }
        public void consume(Player player, Log log) { Native950Skilling.consumeItem(player,log.getLogId(),1); }
        public void stepAside(Player player) {
            if (!player.addWalkSteps(player.getX()-1,player.getY(),1))
                if (!player.addWalkSteps(player.getX()+1,player.getY(),1))
                    if (!player.addWalkSteps(player.getX(),player.getY()+1,1))
                        player.addWalkSteps(player.getX(),player.getY()-1,1);
        }
        public boolean fireExists(WorldObject object) { return isBonfireObject(object) && World.getObjectWithType(object,object.getType()) == object; }
        public void damage(Player player, Log log, FloorItem pile) {
            if (log != Log.DRIFTWOOD || pile == null || !present(pile) || !asset("item",37902) || !remove(pile)) return;
            FloorItem damaged=World.addGroundItem(new Item(37902,1),pile.getTile(),player,true,60,0,false);
            if (damaged != null) damaged.setPublicTransferAllowed(com.rs.game.player.content.ItemConstants.isTradeable(damaged));
            player.getPackets().sendGameMessage("You damaged the driftwood when you stopped trying to set fire to it.");
        }
    };
    private Native950Firemaking() { }
    /** Percentile rolls (0..n-1) for the brazier's saved log and the reborn phoenix; an acceptance seam. */
    static java.util.function.IntUnaryOperator rolls=com.rs.utils.Utils::random;

    interface Access {
        boolean supported(Log log);
        boolean clear(WorldTile tile);
        FloorItem drop(Player player,Log log,WorldTile tile);
        boolean present(FloorItem pile);
        boolean remove(FloorItem pile);
        void fire(Log log,WorldTile tile);
        void later(Runnable task);
        void consume(Player player,Log log);
        void stepAside(Player player);
        boolean fireExists(WorldObject object);
        /** Driftwood is damaged by a cancelled attempt (wiki: Driftwood); every other log is untouched. */
        default void damage(Player player,Log log,FloorItem pile) { }
        /** SKILLS15 Tarromin incense: one ashes into the bank (false when the bank cannot take it). */
        default boolean bankAshes(Player player) { return false; }
        /** SKILLS15 Tarromin incense: the same fire, leaving no ashes when it burns out. */
        default void fireWithoutAshes(Log log,WorldTile tile) { fire(log,tile); }
    }

    /** Protean actions have a separate resource/XP rule; ordinary authored logs use this path. */
    public static boolean isSupportedLog(int itemId) { return supports(Log.forId(itemId)); }

    public static boolean supports(Log log) {
        if (Native950ProteanLogs.protean(log)) { // 26 Sep wiki pass: level-band experience (Native950ProteanLogs), no TSV row.
            try {
                return Native950ProteanLogs.available(log) && itemEntry(log.getLogId()) != null && asset("sequence",16700)
                        && asset("sequence",16703) && itemEntry(590) != null && itemEntry(592) != null;
            } catch (RuntimeException unavailable) { return false; }
        }
        if (log == null || log == Log.EVIL_BARK || log.getExperience() <= 0
                || Native950FiremakingCatalog.row(log) == null) return false;
        try {
            Native950ItemCatalog.Entry item = itemEntry(log.getLogId());
            return item != null && asset("object",log.getFireId())
                    && asset("sequence",16700) && asset("sequence",16703)
                    && itemEntry(590) != null && itemEntry(592) != null;
        } catch (RuntimeException unavailable) { return false; }
    }

    /** Current-cache inventory metadata, without requiring unrelated loot identity/menu policy. */
    /** Memoized per cache store: every lighting attempt rechecks the log, and the uncached read decompresses a whole item group. */
    private static final java.util.Map<Integer,Native950ItemCatalog.Entry> ENTRIES=new java.util.HashMap<>();
    private static Object entriesStore;
    public static Native950ItemCatalog.Entry itemEntry(int id) {
        synchronized (ENTRIES) {
            if (entriesStore != Cache.STORE) { ENTRIES.clear(); entriesStore = Cache.STORE; }
            if (ENTRIES.containsKey(id)) return ENTRIES.get(id);
            Native950ItemCatalog.Entry entry = decodeEntry(id);
            ENTRIES.put(id, entry);
            return entry;
        }
    }
    private static Native950ItemCatalog.Entry decodeEntry(int id) {
        if (id == 3239 || !asset("item",id)) return null; // Old Evil bark is now ordinary Bark.
        try {
            byte[] raw=Cache.STORE.getIndexes()[19].getFile(id>>>8,id&255);
            ItemDefinitions item=ItemDefinitions.decodeStrict947(id,raw,null);
            if (item.certTemplateId != -1 || item.lendTemplateId != -1 || item.bindTemplateId != -1
                    || item.shardTemplateId != -1 || item.name == null || item.name.trim().isEmpty()) return null;
            String[] supportedOptions=new String[5];
            if (Log.forId(id) != null && item.inventoryOptions != null)
                for (int index=0;index<Math.min(5,item.inventoryOptions.length);index++)
                    if ("Light".equalsIgnoreCase(item.inventoryOptions[index])) supportedOptions[index]=item.inventoryOptions[index];
            return new Native950ItemCatalog.Entry(id,item.name,item.isStackable(),supportedOptions);
        } catch (RuntimeException unavailable) { return null; }
    }

    public static boolean isFireObject(WorldObject object) {
        if (object == null || object.getType() != 10 || !asset("object",object.getId())) return false;
        ObjectDefinitions definition=object.getDefinitions();
        return definition.transforms == null && "Fire".equalsIgnoreCase(definition.name)
                && definition.options != null && definition.options.length > 4
                && "Use".equalsIgnoreCase(definition.options[4]);
    }

    /** A player-lit fire or a pinned permanent bonfire: both accept logs. */
    public static boolean isBonfireObject(WorldObject object) {
        return isFireObject(object) || Native950FiremakingCatalog.isPermanentBonfire(object)
                || Native950PortableBrazier.isBrazier(object); // 26 Sep wiki pass: portable brazier "Add logs".
    }

    public static Attempt begin(Player player, Log log) { return begin(player,log,LIVE); }
    static Attempt begin(Player player, Log log, Access access) {
        cancelPending(player);
        Object request=player==null?null:player.getTemporaryAttributtes().remove(Native950FiremakingBowFires.REQUEST); // SKILLS15: Barbarian bow fire
        int bow=request instanceof Integer?(Integer)request:0;
        if (!requirements(player,log,access,true,bow)) return null;
        if (!Firemaking.locationAllowsFire(player) || !access.clear(player)) {
            player.getPackets().sendGameMessage(CANNOT_LIGHT);return null;
        }
        WorldTile tile=new WorldTile(player);
        int amount=player.getInventory().getAmountOf(log.getLogId());
        access.consume(player,log);
        if (player.getInventory().getAmountOf(log.getLogId()) != amount-1) return null;
        FloorItem pile=access.drop(player,log,tile);
        if (pile == null) throw new IllegalStateException("Firemaking log was not placed in the world");
        return ignite(player,log,tile,pile,access,bow);
    }

    /**
     * The cache's ground "Light" option (option 4 on every log: {@code [null,null,take,Light,null]}):
     * the logs are already on the floor, so nothing is taken from the backpack and nothing is dropped.
     * The player must be standing on the pile, exactly as after dropping one.
     */
    public static Attempt beginOnGround(Player player,FloorItem pile) { return beginOnGround(player,pile,LIVE); }
    static Attempt beginOnGround(Player player,FloorItem pile,Access access) {
        cancelPending(player);
        Log log=pile == null ? null : Log.forId(pile.getId());
        if (!requirements(player,log,access,false,0)) return null;
        WorldTile tile=pile.getTile();
        if (!player.matches(tile) || !access.present(pile)) return null;
        if (!Firemaking.locationAllowsFire(player) || !access.clear(tile)) {
            player.getPackets().sendGameMessage(CANNOT_LIGHT);return null;
        }
        return ignite(player,log,tile,pile,access,0);
    }

    private static Attempt ignite(Player player,Log log,WorldTile tile,FloorItem pile,Access access,int bow) {
        Long previous=(Long)player.getTemporaryAttributtes().remove("Fire");
        boolean quick=previous != null && previous > com.rs.utils.Utils.currentTimeMillis();
        Native950FiremakingPitchCan.Token pitch=Native950FiremakingPitchCan.active(player);
        player.setNextAnimation(new Animation(quick || pitch!=null ? -1 : bow>0 ? Native950FiremakingBowFires.SEQUENCE : Native950FiremakingSkills15.lightingSequence(player))); // SKILLS15: 30200 with a wielded pyro-matic; 6713 with a bow
        player.getPackets().sendGameMessage("You attempt to light the logs.",true);
        Attempt attempt=new Attempt(player,log,tile,pile,quick,access,pitch,bow);
        player.getTemporaryAttributtes().put(PENDING,attempt);
        return attempt;
    }

    /** Explicit user input or session close also retires a completed action's deferred ignition. */
    public static void cancelPending(Player player) {
        if (player == null) return;
        Object pending=player.getTemporaryAttributtes().remove(PENDING);
        if (pending instanceof Attempt) ((Attempt)pending).finished=true;
    }

    private static boolean requirements(Player player,Log log,Access access,boolean needLog,int bow) {
        if (player == null || !player.isNative950() || player.isDead() || player.hasFinished()
                || !player.isActive() || player.isLocked() || player.getNextWorldTile() != null || !access.supported(log)) return false;
        if (bow>0) return Native950FiremakingBowFires.requirements(player,log,bow) && (!needLog || player.getInventory().containsItem(log.getLogId(),1)); // SKILLS15
        if (!player.getInventory().containsItem(590,1) && !Native950Toolbelt.has(player,590)
                && !Native950InventionSkillDevices.tinderbox(player) // BIG8P2 invention: a wielded pyro-matic is a tinderbox
                && Native950FiremakingCatalog.assistingFamiliar(player) == 0) { // A Pyrelord/Forge regent is a tinderbox.
            player.getPackets().sendGameMessage("You need a tinderbox to light logs."); return false;
        }
        if (player.getSkills().getLevel(Skills.FIREMAKING) < log.getLevel()) {
            player.getPackets().sendGameMessage("You need level "+log.getLevel()+" Firemaking to burn these logs.");return false;
        }
        return !needLog || player.getInventory().containsItem(log.getLogId(),1);
    }

    /** Tracks the exact original owned pile: picking it up or replacing it cannot create free XP or a fire. */
    public static final class Attempt {
        private final Player player;
        private final Log log;
        private final WorldTile tile;
        private final FloorItem pile;
        private final Access access;
        private final boolean quick;
        private final Native950FiremakingPitchCan.Token pitch;
        private final int bow; // SKILLS15: the lighting bow, 0 for a tinderbox
        private boolean queued,finished;
        private Attempt(Player player,Log log,WorldTile tile,FloorItem pile,boolean quick,Access access,Native950FiremakingPitchCan.Token pitch,int bow) {
            this.bow=bow;
            this.player=player;this.log=log;this.tile=tile;this.pile=pile;this.quick=quick;this.access=access;this.pitch=pitch;
        }
        public boolean instant() { return pitch!=null && pitch.current(); }
        public int delay() { return instant()?0:quick?1:2; }
        public boolean process() {
            return !queued && !finished && requirements(player,log,access,false,bow)
                    && player.matches(tile) && access.clear(tile) && access.present(pile);
        }
        public void finish() {
            if (!process()) return;
            queued=true;
            access.stepAside(player);
            Runnable ignition=() -> {
                if (finished) return;
                finished=true;
                if (player.getTemporaryAttributtes().get(PENDING) != this) return;
                player.getTemporaryAttributtes().remove(PENDING);
                if (!player.isActive() || player.hasFinished() || player.isDead() || player.isLocked()
                        || player.getRealChannel() == null || !player.getRealChannel().isActive()
                        || player.getPlane() != tile.getPlane() || !player.withinDistance(tile,1)) return;
                if (!access.present(pile) || !access.clear(tile) || !access.remove(pile)) return;
                if (pitch!=null) pitch.spend(1);
                // SKILLS15 Tarromin incense (Template:Incense sticks effects): "automatically bank ashes gained from burning
                // logs ... This occurs as soon as the fire is lit and ashes are not left behind when the fire burns out".
                if (Native950FiremakingIncense.tarrominBankAshes(player) && access.bankAshes(player)) access.fireWithoutAshes(log,tile);
                else access.fire(log,tile);
                award(player,lightingExperience(player,log),log);
                // Bernie on ground fires too (wiki Game tick/Ticks per action: "Lighting a fire: 4 per item",
                // "Lighting a fire via a Pyrelord: 5 per item"); only bonfires used to roll.
                if (!Native950ProteanLogs.protean(log)) Native950SkillingPets.timed(player,Skills.FIREMAKING,Native950FiremakingCatalog.assistingFamiliar(player)!=0?5:4);
                Native950Tutorial.lit(player,log.getLogId());
                Native950AchievementEvents.burned(player,log.getLogId());
                Native950AchievementForestry.burned(player,log.getLogId(),tile);
                player.setNextFaceWorldTile(tile);
                player.getTemporaryAttributtes().put("Fire",com.rs.utils.Utils.currentTimeMillis()+1800);
                player.getPackets().sendGameMessage("The fire catches and the logs begin to burn.",true);
            };
            if(instant()) ignition.run(); else access.later(ignition);
        }
        public void stop() {
            if (!queued) {
                finished=true; // Cancellation leaves the original owned log available to Take.
                if (player.getTemporaryAttributtes().get(PENDING) == this) player.getTemporaryAttributtes().remove(PENDING);
                access.damage(player,log,pile);
            }
            player.setNextAnimation(new Animation(-1));
        }
    }

    public static boolean checkBonfire(Player player,Log log,WorldObject object) {
        return checkBonfire(player,log,object,LIVE);
    }
    static boolean checkBonfire(Player player,Log log,WorldObject object,Access access) {
        if (player == null || !player.isNative950() || player.isDead() || player.hasFinished() || !player.isActive()
                || player.isLocked() || player.getNextWorldTile() != null || log == null || !access.supported(log) || object == null || !access.fireExists(object)
                || player.getPlane() != object.getPlane() || !Native950FiremakingCatalog.withinReach(player,object)
                || !player.getInventory().containsItem(log.getLogId(),1)) return false;
        if (player.getSkills().getLevel(Skills.FIREMAKING) < log.getLevel()) {
            player.getPackets().sendGameMessage("You need level "+log.getLevel()+" Firemaking to burn these logs.");return false;
        }
        return true;
    }
    public static int burnBonfireLog(Player player,Log log,WorldObject object) {
        return burnBonfireLog(player,log,object,LIVE);
    }
    static int burnBonfireLog(Player player,Log log,WorldObject object,Access access) {
        if (!checkBonfire(player,log,object,access)) return -1;
        Native950FiremakingPitchCan.Token pitch=Native950FiremakingPitchCan.active(player);
        // Portable brazier: "a chance of 10% that the log will be saved while still granting full experience".
        boolean brazierSaved=Native950PortableBrazier.isBrazier(object)
                && Native950PortableBrazier.savesLog(player,rolls.applyAsInt(100));
        // SKILLS15: the Prifddinas bonfires' "small chance to save logs", XP still given (3 Feb 2025 patch).
        boolean saved=brazierSaved||Native950FiremakingSkills15.prifddinasSavesLog(object,rolls.applyAsInt(100));
        int amount=player.getInventory().getAmountOf(log.getLogId());
        if (!saved) {
            access.consume(player,log);
            if (player.getInventory().getAmountOf(log.getLogId()) != amount-1) return -1;
        } else if (brazierSaved) player.getPackets().sendGameMessage("The portable brazier saves you a log.",true);
        int logs=1;
        // Reborn phoenix: "7% chance to burn 2 logs at once when using bonfires" (and portable braziers).
        if (Native950FiremakingBoosts.doubleLog(player,rolls.applyAsInt(100))
                && player.getInventory().containsItem(log.getLogId(),1)) {
            int before=player.getInventory().getAmountOf(log.getLogId());
            access.consume(player,log);
            if (player.getInventory().getAmountOf(log.getLogId()) == before-1) {
                logs=2;
                player.getPackets().sendGameMessage("Your reborn phoenix burns a second log at once.",true);
            }
        }
        int pyromaniac=Native950InventionSkillDevices.pyromaniac(player,log.getLogId()); // BIG8P2 invention: Pyromaniac burns every log of this type
        logs+=pyromaniac;
        if(pyromaniac>0&&logs>=15)Native950AchievementEvents.mark(player,2744,0);
        boolean pitched=pitch!=null && pitch.spend(pyromaniac>0?1:logs);
        double brawling=Native950ProductionGloves.multiplier(player,Skills.FIREMAKING);
        for (int burnt=0;burnt<logs;burnt++) {
            // Bonfire experience is its own table (wiki Bonfire#Experience), not the lighting value.
            if(pyromaniac>0) award(player,Native950Bonfire.experience(player,log,object),log,brawling,false);
            else award(player,Native950Bonfire.experience(player,log,object),log);
            Native950Bonfire.addedLog(player,log,object);
            Native950AchievementEvents.burned(player,log.getLogId());
            Native950AchievementForestry.burned(player,log.getLogId(),object);
        }
        // Pyromaniac bonus logs receive the multiplier without consuming additional charges.
        if(pyromaniac>0&&brawling>1)Native950ProductionGloves.consume(player,Skills.FIREMAKING,1);
        if (!Native950ProteanLogs.protean(log)) Native950SkillingPets.timed(player,Skills.FIREMAKING,Native950Bonfire.interval(log));
        player.setNextAnimation(new Animation(16703));
        if (Native950PlayerEffects.isVerifiedGraphic(log.getBonfireGFX()))
            player.setNextGraphics(new Graphics(log.getBonfireGFX()));
        player.setNextFaceWorldTile(object);
        player.getPackets().sendGameMessage("You add a log to the fire.",true);
        Native950BuffBar.fireSpiritStacks(player,true);
        // 11 ticks normal/achey, 7 oak/willow, 6 from teak up; cadence() turns the wiki T into T-1.
        return Native950Skilling.cadence(Math.max(1,Native950Bonfire.interval(player,log)-(pitched?1:0)));
    }
    /** SKILLS15: the stop also lets an "Add to bonfire" run continue with the next log type (Native950Bonfire.continueAfter). */
    public static void stopBonfire(Player player,Log log,WorldObject object) {
        stopBonfire(player);
        Native950Bonfire.continueAfter(player,log,object);
    }
    public static void stopBonfire(Player player) {
        Native950BuffBar.fireSpiritStacks(player,false);
        player.setNextAnimation(new Animation(asset("sequence",16702) ? 16702 : -1));
        player.clickedObject=null;
    }
    /**
     * Base experience for lighting one log on the ground, before the percentage bonuses. A Pyrelord or
     * Forge regent adds 10 (wiki: Pyrelord - "increases the base experience", so the ring and gloves
     * multiply it; the Firemaking#Experience boosts table instead adds it afterwards) and a wielded
     * Dwarven army axe adds 3 to normal and oak logs only (wiki: Dwarven army axe). Neither applies to
     * a bonfire.
     */
    public static double lightingExperience(Player player,Log log) {
        // Protean logs pay by level band (wiki Protean logs, "Line Firemaking" column).
        double base=Native950ProteanLogs.protean(log) ? Native950ProteanLogs.lineExperience(player,log) : log.getExperience();
        if (Native950FiremakingCatalog.assistingFamiliar(player) != 0) base+=10;
        // 26 Sep wiki pass: "wielded or carried in the inventory" (Dwarven army axe), not only wielded.
        base+=Native950FiremakingBoosts.dwarvenArmyAxe(player,log);
        return base;
    }
    private static void award(Player player,double baseExperience,Log log) {
        award(player,baseExperience,log,Native950ProductionGloves.multiplier(player,Skills.FIREMAKING),true);
    }
    private static void award(Player player,double baseExperience,Log log,double brawling,boolean spend) {
        baseExperience=Native950InventionSkillDevices.firemaking(player,baseExperience,Native950ProteanLogs.protean(log));
        player.getSkills().addXp(Skills.FIREMAKING,Firemaking.increasedExperience(player,baseExperience,brawling));
        player.addLogsBurned();
        if(spend&&brawling>1)Native950ProductionGloves.consume(player,Skills.FIREMAKING,1);
    }

    private static synchronized boolean asset(String kind,int id) {
        if (!PINS.containsKey(kind+"."+id)) return Native950FiremakingCatalog.pinned(kind,id); // Fourth-pass additive pins.
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return false;
        if (verifiedStore != Cache.STORE) { verifiedStore=Cache.STORE;verified.clear(); }
        String key=kind+"."+id;
        if (!verified.containsKey(key)) {
            boolean valid=false;
            try {
                int index="object".equals(kind)?16:"item".equals(kind)?19:20,shift=index==20?7:8;
                byte[] raw=Cache.STORE.getIndexes()[index].getFile(id>>>shift,id&((1<<shift)-1));
                valid=matchesPin(key,raw);
            } catch (RuntimeException unavailable) { valid=false; }
            verified.put(key,valid);
        }
        return verified.get(key);
    }
    static boolean matchesPin(String key,byte[] raw) {
        String expected=PINS.getProperty(key);
        if (expected == null || raw == null) return false;
        try {
            StringBuilder hash=new StringBuilder();
            for (byte b:MessageDigest.getInstance("SHA-256").digest(raw)) hash.append(String.format("%02x",b&255));
            return expected.equals(hash.toString());
        } catch (java.security.NoSuchAlgorithmException impossible) { throw new AssertionError(impossible); }
    }
    private static Properties pins() {
        Properties pins=new Properties();
        try (InputStream input=Native950Firemaking.class.getResourceAsStream("/native950/firemaking-assets-950.properties")) {
            if (input == null) throw new IllegalStateException("Missing firemaking asset bindings");
            pins.load(input);return pins;
        } catch (java.io.IOException error) { throw new ExceptionInInitializerError(error); }
    }
}
