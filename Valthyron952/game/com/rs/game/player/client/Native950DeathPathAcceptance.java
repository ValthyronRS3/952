package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.game.tasks.WorldTasksManager;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/**
 * Stream deathpath (#7 round 4): the death path a PLAYER actually walks, proven for damage sources
 * that are NOT {@code Native950MeleeCombat}.
 *
 * <h2>Why this program exists</h2>
 * {@code Native950DeathLedgerAcceptance}, {@code Native950DeathAcceptance} and
 * {@code Native950DeathsOfficeAcceptance} all passed while the live game placed no gravestone and
 * never opened Death's office. They passed because each one reaches past the thing that was broken:
 *
 * <ul>
 * <li>The ledger acceptance <b>drives Death's warning dialogue by hand before its first death</b>,
 *     so {@code warned} is already true when it kills the character. A real player could not do
 *     that: {@link Native950DeathLedger#acknowledge} has exactly one caller, Death's own
 *     conversation, and the only way to that conversation is Death's office, which opened only for
 *     a character who had already lost items - which the unheard warning prevented. The gate had no
 *     door, so every death was the first death and nothing was ever escrowed. The live save of the
 *     character who reported this proves it: eleven days old, and feature tag 2 was never written.</li>
 * <li>The office acceptance calls {@code Native950DeathsOffice.onRespawn} directly, so it never
 *     asked whether any lethal path reaches it. {@code Native950MeleeCombat} - every creature in
 *     the live world - did not: its {@code damage} helper writes {@code setHitpoints} directly, so
 *     {@code Entity.removeHitpoints} and {@code Player.sendDeath} never run, and the file did not
 *     mention Death's office at all. It teleported to Lumbridge and stopped.</li>
 * </ul>
 *
 * <p>So this program kills the character the way the engine kills them - {@code applyHit} into
 * {@code Entity.processReceivedHits}, and real weapon poison - and then also through native melee,
 * and asserts that all of them land on the one policy point {@link Native950Death} and produce the
 * same visible result. Every input that can be encrypted is encrypted and goes through the router.
 */
public final class Native950DeathPathAcceptance {
    private static int checks;
    /** Where the character stood up after the last {@link #kill}, before the office could move them. */
    private static WorldTile recoveredAt;
    /** Ordinary rune stacks verified on this cache by the death stream's own acceptance. */
    private static final int[] LOADOUT = {1127, 1079, 1163, 1185, 1201, 1303};
    /** A free Lumbridge tile, away from the respawn hub, so "grave here, character there" is testable. */
    private static final WorldTile FALL = new WorldTile(3222, 3218, 0);
    private static final int GOBLIN = 12353;

    private Native950DeathPathAcceptance() { }

    public static void main(String[] args) throws Exception {
        require(args.length == 1, "Usage: Native950DeathPathAcceptance <950-flat-cache-directory>");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950Gravestones.verifyCacheBindings();
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
        com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World world = Native950World.getInstance();
        world.execute(() -> {
            require(World.getPlayers().isEmpty() && World.getNPCs().isEmpty(), "Fresh isolated JVM required");
            Native950Bindings table = Native950Bindings.tryLoad();
            require(table != null, "Actual 950 UI bindings failed to load");
            Native950DeathsOffice.verifyCacheBindings();
            try (Native950InstanceAcceptance.Fixture f = new Native950InstanceAcceptance.Fixture(table)) {
                Native950DeathLedger.binding(f.player, true);
                // Outside the 72-hour free-death window, so the warning is the only gate left.
                f.player.setCreationDate(com.rs.utils.Utils.currentTimeMillis() - 100L * 60 * 60 * 1000);
                try {
                    firstDeathOpensTheTutorial(f);
                    acknowledgeThroughDeath(f);
                    poisonDeathEscrowsAndBuriesAndOpensTheOffice(f);
                    graveTimerIsHeldInsideTheOffice(f);
                    leaveAndTheTimerResumes(f);
                    nativeMeleeDeathReachesTheSamePolicyPoint(f);
                } finally {
                    Native950Instances.releaseAll();
                }
                f.assertHealthy();
            }
            return null;
        }).get(300, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Scheduler recorded a failure");
        System.out.println("PASS: " + checks + " death-path checks; a first death by a non-melee damage source"
                + " keeps every item AND delivers Death's tutorial in his office, the encrypted acknowledgement"
                + " there clears the gate for good, the next poison death escrows, raises a gravestone on the"
                + " tile the character fell on and opens Death's office from the respawn hub, the grave's own"
                + " timer is held while its owner is in the office and resumes when they leave, and a real"
                + " native-melee creature kill lands on the same policy point with the same result.");
        System.out.println("LIMIT: no client rendering. What the client must draw is stated in"
                + " reports/r4-deathpath-2026-09-21.md; this program asserts the server state and the frames"
                + " behind it, not pixels. The respawn hub is always Lumbridge because this build has no"
                + " hub-unlock model. The retail Death's Hourglass interface is still unbound on this"
                + " revision; since r5/officeexit the office's own War's Retreat portal and Closure's Study"
                + " door are wired as exits alongside Death's \"Leave.\" - proven in"
                + " Native950DeathsOfficeAcceptance, not here.");
    }

    // ---------------------------------------------------------------- 1. the first death

    /**
     * ROUND 4 REGRESSION - fails before the fix. A first death keeps every item (correct, and
     * user-approved) but must also hand the character to Death, or the gate never opens.
     */
    private static void firstDeathOpensTheTutorial(Native950InstanceAcceptance.Fixture f) {
        Player player = f.player;
        require(!Native950DeathLedger.warned(player), "The fixture character has already met Death");
        stand(f, FALL);
        for (int id : LOADOUT) player.getInventory().addItem(new Item(id, 1));
        int carried = player.getInventory().items.getUsedSlots();
        require(carried >= LOADOUT.length, "The loadout did not reach the backpack");

        kill(f, "poison");
        require(player.getInventory().items.getUsedSlots() == carried,
                "The first death took items: " + player.getInventory().items.getUsedSlots() + " of " + carried);
        require(Native950DeathLedger.rows(player).isEmpty(), "The first death escrowed a row");
        require(!Native950Gravestones.active(player), "The first death raised a gravestone");
        check("a first death keeps the whole loadout and raises no grave - the approved safe-death rule,"
                + " unchanged");

        require(same(recoveredAt, Native950Death.RESPAWN),
                "A no-wealth death did not recover at the Lumbridge hub; the character stood up at "
                        + recoveredAt.getX() + "," + recoveredAt.getY());
        check("wiki \"the player will spawn at the last hub they have visited... Lumbridge\": the character"
                + " recovered at " + recoveredAt.getX() + "," + recoveredAt.getY());

        Native950Instances.Instance office = Native950DeathsOffice.officeOf(player);
        require(office != null, "The first death did not deliver Death's tutorial: no office was built");
        require(office.returnTile().getX() == Native950Death.RESPAWN.getX()
                        && office.returnTile().getY() == Native950Death.RESPAWN.getY(),
                "The office's way out is " + office.returnTile().getX() + "," + office.returnTile().getY()
                        + ", not the respawn hub - it was built before the respawn teleport landed");
        for (int i = 0; i < 10 && player.getRegionId() != office.regionId(); i++) f.tick(office);
        require(player.getRegionId() == office.regionId(), "The character did not arrive in the office");
        check("wiki \"Death's realm is accessed when new players die for the first time\": a poison death"
                + " with nothing lost still sent the character to Death, and the way out is the respawn hub");
    }

    // ---------------------------------------------------------------- 2. the gate actually opens

    /** The encrypted conversation the live game could never reach. */
    private static void acknowledgeThroughDeath(Native950InstanceAcceptance.Fixture f) {
        Player player = f.player;
        Native950Instances.Instance office = Native950DeathsOffice.officeOf(player);
        NPC death = Native950DeathsOffice.death(player);
        require(death != null, "Death is not in the tutorial office");
        long failures = f.session.snapshot().interactions.handlerFailures;
        f.npc(death, 1);
        boolean open = false;
        for (int i = 0; i < 25 && !open; i++) { f.tick(office); open = player.getNative950Dialogues().interfaceId() == 1186; }
        require(f.session.snapshot().interactions.handlerFailures == failures, "The encrypted click on Death failed in the router");
        require(open, "Death did not open the first-death explanation; the character is at "
                + player.getX() + "," + player.getY());
        f.response(1186, 8);
        require(player.getNative950Dialogues().interfaceId() == 1188, "The explanation did not offer the acknowledgement");
        require(!Native950DeathLedger.warned(player), "Opening the explanation silently acknowledged it");
        f.response(1188, 8);
        require(Native950DeathLedger.warned(player), "The encrypted acknowledgement did not persist");
        require(!Native950DeathPolicy.owesFirstDeathWarning(player), "The character is still owed the tutorial");
        check("the encrypted \"Yes, I understand.\" in Death's office cleared the first-death gate - the one"
                + " transition the live build could never make");

        f.response(1188, 8 + 5 * 4);
        for (int i = 0; i < 30 && !office.released(); i++) f.tick(office);
        require(office.released() && Native950Instances.of(player) == null, "Death's \"Leave.\" did not leave the office");
        require(at(player, Native950Death.RESPAWN), "Leaving the office did not return the character to the respawn hub");
        check("Death's own \"Leave.\" returned the character to the respawn hub, not to the tile they fell on");
    }

    // ---------------------------------------------------------------- 3. the death the user expected

    private static void poisonDeathEscrowsAndBuriesAndOpensTheOffice(Native950InstanceAcceptance.Fixture f) {
        Player player = f.player;
        stand(f, FALL);
        final int carried = player.getInventory().items.getUsedSlots();
        require(carried > 3, "Not enough carried stacks to lose any");
        int hudBefore = Native950GraveTimerHud.shown(player);
        require(hudBefore == 0, "A grave timer was already on screen");

        int equipped = 0;
        for (Item worn : player.getEquipment().getItems().getItems()) if (worn != null) equipped++;
        kill(f, "poison");

        int escrowed = Native950DeathLedger.rows(player).size();
        require(escrowed > 0, "The second poison death escrowed nothing; the gate did not open");
        int keptBackpack = player.getInventory().items.getUsedSlots();
        int keptEquipment = 0;
        for (Item worn : player.getEquipment().getItems().getItems()) if (worn != null) keptEquipment++;
        require(carried + equipped - escrowed == keptBackpack + keptEquipment,
                "Escrow and the loadout do not balance: carried " + (carried + equipped) + ", escrowed "
                        + escrowed + ", left with " + (keptBackpack + keptEquipment));
        // The wiki keep count is three escrow-eligible stacks; anything the policy never takes
        // (coins, always-kept starter supplies) stays on top of those and is not a keep slot.
        require(keptBackpack + keptEquipment >= 3, "Fewer than the three free stacks were kept");
        check("past the warning, a death by a damage source that never touches Native950MeleeCombat escrows"
                + " through the same ledger: " + escrowed + " stacks held, " + (keptBackpack + keptEquipment)
                + " left with the character, nothing created and nothing destroyed");

        NPC marker = Native950Gravestones.marker(player);
        require(Native950Gravestones.active(player) && marker != null, "No gravestone was placed");
        require(marker.getX() == FALL.getX() && marker.getY() == FALL.getY() && marker.getPlane() == FALL.getPlane(),
                "The gravestone is at " + marker.getX() + "," + marker.getY() + ", not on the tile the character fell on");
        require(World.containsNPC(marker) && Native950World.getInstance().isAuthoredNpc(marker),
                "The grave marker is not in the world through the authored-population channel");
        require(marker.getId() == Native950Gravestones.MARKER, "The grave marker is not the intact grave-marker form");
        require(Native950GraveTimerHud.shown(player) == Native950Gravestones.ticksLeft(player)
                        && Native950GraveTimerHud.shown(player) > 0,
                "Varbit " + Native950GraveTimerHud.TIMER_VARBIT + " does not carry the grave's remaining ticks");
        check("a grave marker (" + marker.getId() + ") stands at " + marker.getX() + "," + marker.getY()
                + " on the authored channel, with varbit " + Native950GraveTimerHud.TIMER_VARBIT + " = "
                + Native950GraveTimerHud.shown(player) + " ticks driving the client's own countdown");

        require(same(recoveredAt, Native950Death.RESPAWN),
                "The character did not recover at the hub; they stood up at "
                        + recoveredAt.getX() + "," + recoveredAt.getY());
        Native950Instances.Instance office = Native950DeathsOffice.officeOf(player);
        require(office != null, "A death with wealth risked did not open Death's office");
        require(office.returnTile().getX() == Native950Death.RESPAWN.getX()
                        && office.returnTile().getY() == Native950Death.RESPAWN.getY(),
                "The office's way out is not the respawn hub");
        for (int i = 0; i < 10 && player.getRegionId() != office.regionId(); i++) f.tick(office);
        require(player.getRegionId() == office.regionId(), "The character did not arrive in the office");
        check("wiki \"placed at Death's office if there was wealth risked upon death\": the same death"
                + " opened the office, from the hub, with the grave still standing behind them");
    }

    // ---------------------------------------------------------------- 4. the grave waits for them

    /**
     * Wiki "Death (mechanic)": "The player's gravestone timer will silently count down while in
     * Death's office for up to five minutes... If the player leaves Death's office before the
     * message, the visible timer will begin at the initial duration of the gravestone." Without
     * this, round 4's own fix would have destroyed the feature it restored: a 1:45 Memorial plaque
     * would collapse while its owner was still reading Death's first-death explanation.
     */
    private static void graveTimerIsHeldInsideTheOffice(Native950InstanceAcceptance.Fixture f) {
        Player player = f.player;
        require(Native950DeathsOffice.officeOf(player) != null, "The character is not in the office");
        int before = Native950Gravestones.ticksLeft(player);
        int spentBefore = Native950Gravestones.officeTicksSpent(player);
        for (int i = 0; i < 40; i++) Native950Gravestones.worldTick();
        require(Native950Gravestones.ticksLeft(player) == before,
                "The grave burned " + (before - Native950Gravestones.ticksLeft(player)) + " ticks while its owner was in the office");
        require(Native950Gravestones.officeTicksSpent(player) == spentBefore + 40,
                "The five-minute office allowance did not run");
        require(Native950GraveTimerHud.shown(player) == before, "The HUD moved while the grave was held");
        check("40 ticks inside Death's office spent the office allowance, not the grave: the grave still"
                + " shows " + before + " ticks, exactly what its owner will see when they walk out");
    }

    private static void leaveAndTheTimerResumes(Native950InstanceAcceptance.Fixture f) {
        Player player = f.player;
        Native950Instances.Instance office = Native950DeathsOffice.officeOf(player);
        require(Native950DeathsOffice.leaveIfInside(player), "There was no way out of the office");
        for (int i = 0; i < 30 && !office.released(); i++) f.tick(office);
        require(office.released() && Native950Instances.of(player) == null, "The office was not left");
        int before = Native950Gravestones.ticksLeft(player);
        for (int i = 0; i < 5; i++) Native950Gravestones.worldTick();
        require(Native950Gravestones.ticksLeft(player) == before - 5,
                "The grave timer did not resume outside the office");
        check("outside the office the grave's own timer resumes, one tick per tick");
        // The grave is this stream's, not the next check's: clear it so the melee death starts fresh.
        Native950Gravestones.onLogout(player);
        require(!Native950Gravestones.active(player), "The grave was not cleared between checks");
    }

    // ---------------------------------------------------------------- 5. the path the user was on

    /**
     * The creature kill. This is the ONLY way the reporting player has ever died, and before round 4
     * it could not reach Death's office at all: {@code Native950MeleeCombat.damage} writes
     * {@code setHitpoints} directly, so {@code Player.sendDeath} - the only caller of
     * {@code Native950DeathsOffice.onRespawn} - never ran.
     */
    private static void nativeMeleeDeathReachesTheSamePolicyPoint(Native950InstanceAcceptance.Fixture f) {
        Player player = f.player;
        NPC goblin = null;
        Native950MeleeCombat combat = null;
        try {
            stand(f, FALL);
            for (int id : LOADOUT) if (!player.getInventory().containsItem(id, 1)) player.getInventory().addItem(new Item(id, 1));
            require(player.getInventory().items.getUsedSlots() > 3, "Not enough carried stacks for a melee death");
            goblin = NPC.createNative950(GOBLIN, new WorldTile(FALL.getX() + 1, FALL.getY(), 0), 1);
            World.addNative950Npc(goblin);
            World.updateEntityRegion(goblin);
            combat = new Native950MeleeCombat(Thread.currentThread(), new Native950MeleeCombat.Rolls() {
                public boolean accurate(long attack, long defence) { return true; }
                // r6 combatmath: creatures' hits are rolled in LIFE POINTS now (Native950CombatUnits), so the
                // smallest landed hit - one engine unit - is 10 LP, not 1.
                public int damage(int maximum) { return maximum > 0 ? Math.min(maximum, Native950CombatUnits.LIFE_POINTS_PER_ENGINE_HP) : 0; }
                public double unit() { return 0; }
            });
            combat.register(goblin);
            combat.attach(player);
            require(combat.supports(goblin), "The authored goblin is unavailable for combat");

            player.setHitpoints(1);
            require(combat.attack(player, goblin) == null, "Cannot begin real native combat");
            for (int tick = 0; tick < 30 && !player.isDead(); tick++) {
                combat.beforeMovement(); combat.afterMovement(); f.tick(null);
                if (!player.isDead()) player.setHitpoints(1);
            }
            require(player.isDead(), "The goblin did not kill the character");
            require(!Native950DeathLedger.rows(player).isEmpty(), "The melee death escrowed nothing");
            require(Native950Gravestones.active(player), "The melee death raised no gravestone");
            NPC marker = Native950Gravestones.marker(player);
            require(marker != null && marker.getX() == FALL.getX() && marker.getY() == FALL.getY(),
                    "The melee grave is not on the tile the character fell on");
            require(Native950Death.officePending(player),
                    "The melee death did not record that it owed Death's office");
            check("a real native-melee creature kill escrowed through the same ledger and raised a grave at "
                    + marker.getX() + "," + marker.getY() + ", and recorded the office it owes");

            WorldTile stoodUpAt = null;
            for (int i = 0; i < 24 && Native950DeathsOffice.officeOf(player) == null; i++) {
                combat.beforeMovement(); combat.afterMovement(); f.tick(null);
                if (stoodUpAt == null && !player.isDead() && !player.isLocked()) stoodUpAt = new WorldTile(player);
            }
            require(same(stoodUpAt, Native950Death.RESPAWN),
                    "The melee death did not recover at the hub; the character stood up at "
                            + (stoodUpAt == null ? "nowhere - they never recovered"
                                    : stoodUpAt.getX() + "," + stoodUpAt.getY()));
            Native950Instances.Instance office = Native950DeathsOffice.officeOf(player);
            require(office != null, "THE REPORTED DEFECT: a native-melee death returned to Lumbridge and never"
                    + " opened Death's office");
            require(office.returnTile().getX() == Native950Death.RESPAWN.getX()
                            && office.returnTile().getY() == Native950Death.RESPAWN.getY(),
                    "The melee path built the office before its respawn teleport landed: the way out is "
                            + office.returnTile().getX() + "," + office.returnTile().getY());
            check("the native-melee path now reaches the same policy point: hub respawn, then Death's office"
                    + " one tick later, with its way out set to the hub");
        } finally {
            if (combat != null) { combat.detach(f.player); combat.clear(); }
            if (goblin != null) { World.removeNative950Npc(goblin); }
            Native950Gravestones.onLogout(f.player);
        }
    }

    // ---------------------------------------------------------------- helpers

    /**
     * Kills the character the way the engine does it everywhere except native melee: a real hit into
     * {@code Entity.processReceivedHits}, which calls {@code removeHitpoints}, which calls
     * {@code Player.sendDeath} at zero life points. Weapon poison (game/com/rs/game/Poison.java)
     * delivers its damage through exactly this {@code applyHit}.
     */
    private static void kill(Native950InstanceAcceptance.Fixture f, String source) {
        Player player = f.player;
        require(!player.isDead(), "The character was already dead");
        if ("poison".equals(source)) {
            player.getPoison().makePoisoned(player.getHitpoints() + 10);
            player.getPoison().processPoison();
        } else {
            player.applyHit(new Hit(player, player.getHitpoints(), Hit.HitLook.REGULAR_DAMAGE));
        }
        player.processReceivedHits();
        require(player.isDead(), "The " + source + " hit did not reach zero life points");
        // Player.sendDeath's own WorldTask: loop 0 commits the policy, loop 3 respawns, loop 4 opens
        // the office. f.tick runs WorldTasksManager and then applies movement.
        for (int i = 0; i < 12 && player.isDead(); i++) f.tick(null);
        require(!player.isDead() && !player.isLocked(), "The character never recovered from the " + source + " death");
        // Where they stood up, captured before the office (one tick later) can move them again.
        recoveredAt = new WorldTile(player);
        for (int i = 0; i < 3; i++) f.tick(Native950DeathsOffice.officeOf(player));
    }

    /** Puts the character on a real tile outside any instance, with its region loaded. */
    private static void stand(Native950InstanceAcceptance.Fixture f, WorldTile tile) {
        Player player = f.player;
        player.setNextWorldTile(null);
        player.setLocation(new WorldTile(tile));
        World.updateEntityRegion(player);
        player.loadMapRegions();
        player.setClientHasLoadedMapRegion();
        player.resetMasks();
        WorldTasksManager.processTasks();
        f.tick(null);
        require(at(player, tile), "The character could not be placed at " + tile.getX() + "," + tile.getY());
    }

    private static boolean same(WorldTile a, WorldTile b) {
        return a != null && b != null && a.getX() == b.getX() && a.getY() == b.getY() && a.getPlane() == b.getPlane();
    }

    private static boolean at(Player player, WorldTile tile) {
        return player.getX() == tile.getX() && player.getY() == tile.getY() && player.getPlane() == tile.getPlane();
    }

    private static void check(String what) { checks++; System.out.println("PASS: " + what); }

    private static void require(boolean condition, String failure) {
        if (!condition) throw new IllegalStateException("FAIL: " + failure);
    }
}
