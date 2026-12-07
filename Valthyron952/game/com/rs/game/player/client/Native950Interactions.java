package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.game.player.content.Commands;
import com.rs.game.player.content.YellManager;
import com.rs.game.player.content.MoneyPouch;
import com.rs.game.player.content.jujupotions.harmonypillar.HarmonyPillarManager;
import com.rs.game.player.content.jujupotions.vineherbpatch.VineHerbPatchManager;
import com.rs.game.activites.gim.bank.GIMBankManager;
import com.rs.game.activites.quest.QuestHandler;
import com.rs.game.player.ChargesManagerNew;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.ObjectStrategy;
import com.rs.game.route.strategy.EntityStrategy;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;

import java.util.Map;
import java.util.TreeMap;

/**
 * Thin adapter between the native 947 session and the 910 engine.
 *
 * <p>Since P5 every container mutation of the M2b slice is performed by the 910
 * code ({@code ObjectHandler} -> {@code Bank.openBank}, {@code ButtonHandler} ->
 * {@code Bank.depositItem/withdrawItem/depositAllInventory}, {@code ButtonHandler}
 * -> {@code InventoryOptionsHandler} -> {@code sendWear}, {@code Equipment.handleEquipment}
 * -> {@code sendRemove}, {@code Inventory.switchItem}) reached through
 * {@link Native950ActionRouter}. This class keeps what is native by nature:
 * <ul>
 * <li>the approach: object and NPC clicks are routed with the shared pathfinder
 *     and dispatched into the 910 handler only once the player is in reach, so
 *     the 910 {@code RouteEvent} completes on the same tick;</li>
 * <li>the verified 947 open/close recipes and the container refreshes (full
 *     93/94/95 containers, varp 8971, the equipment layout script) that are sent
 *     AFTER the 910 code changed state, because the 910 emitters only reach the
 *     wire for ids the binding table declares;</li>
 * <li>the actor-prediction pre-filters (post-prediction item claims, same-tick
 *     changed-slot barrier, reversed drag pair), applied before the 910 handler
 *     sees a click; nothing inside the handlers is relaxed;</li>
 * <li>the banker's Talk/Collect answers, whose 910 forms are dialogues (M7).</li>
 * </ul>
 * <p>M4 generalised the NPC click. A clicked index is resolved through the list
 * this viewer's client was actually SENT ({@code Native950NpcView.canInteract},
 * which reads the published index list rather than the world roster, so a client
 * cannot name an NPC it was never shown), then through {@code World.getNPCs()},
 * and then dispatched into {@code NPCHandler.dispatch} by
 * {@link Native950ActionRouter#npcOption}. A click on an index this viewer does
 * not hold, or on one whose NPC has left the world, is a counted rejection. The
 * banker keeps its own branch unchanged and remains the regression anchor for the
 * whole interaction path.
 * {@link Native950Containers} remains the read model and the save/restore path
 * only; it validates the containers it shares with the 910 code every tick.
 */
public final class Native950Interactions {
    static final int BACKPACK_INTERFACE = 1473, BACKPACK_ITEMS = 5;
    static final int INVENTORY_CONTAINER = 93, BANK_CONTAINER = 95;
    private static final int COINS = 995;
    private static volatile Native950Bindings bindings;
    private static volatile boolean bindingsLoaded;

    private final Player player;
    private final Channel channel;
    private final Native950Content content;
    private final Native950Containers containers;
    private final Native950NpcView npcView;
    private final CombatActions combatActions;
    private Native950GroundItemsView groundItems;
    private com.rs.game.item.floor.FloorItem pendingGroundItem;
    private boolean pendingGroundHunter;
    private boolean pendingGroundLight; // Firemaking: the pending ground click was "Light", not "Take".
    private int groundTicks;
    void attachGroundItems(Native950GroundItemsView view){groundItems=view;}

    /** Input tests replace this boundary; production uses only the player's world-owned service. */
    interface CombatActions {
        String attack(Player player, NPC npc);
        void stop(Player player);
        default void cancelAttack(Player player){stop(player);}
    }
    private static final CombatActions WORLD_COMBAT = new CombatActions() {
        @Override public String attack(Player player, NPC npc) {
            Native950MeleeCombat combat = player.getNative950Combat();
            return combat == null ? "Melee combat is not available in this world" : combat.attack(player, npc);
        }
        @Override public void cancelAttack(Player player) {
            Native950MeleeCombat combat=player.getNative950Combat();
            if(combat!=null)combat.cancelAttack(player);
        }
        @Override public void stop(Player player) {
            Native950MeleeCombat combat = player.getNative950Combat();
            if (combat != null) combat.stop(player);
        }
    };
    private final Native950ActionRouter router;
    private final Native950StatsUi statsUi;
    private final Native950WorldMap worldMap;
    private final Native950Settings settings;
    private final Native950Lodestones lodestones;
    private final Native950SkillGuide skillGuide;
    private final Native950LeaguesUi leaguesUi;
    private final Native950ExitUi exitUi;
    private final Native950Dialogues dialogues;
    private final Native950AdminUi adminUi;
    private final Native950SocialUi socialUi;
    private final Native950NotesUi notesUi;
    Native950SocialUi socialUi(){return socialUi;}
    private boolean notesAvailable(){return player.isActive()&&!bankOpen&&!quantityInput.active()&&!dialogues.isOpen()&&!Native950DyeMakersDialogue.inputActive(player)&&(trade==null||!trade.isOpen())&&!forgeUi.isOpen()&&!itemSets.inputActive()&&!grandExchange.inputActive()&&!exchangeFavourites.inputActive()&&!socialUi.active();}
    private final Native950ProductionMenu productionMenu;
    private final Native950ToolbeltUi toolbeltUi;
    private Native950AreaLoot areaLoot; // QUICKWINS: loot window (interface 1622 / inv 773)
    private final Native950ForgeUi forgeUi;
    private final Native950MetalBank metalBank;
    private final Native950BankPresetUi bankPresets;
    private final Native950BankExtras bankExtras; // bankui: BIG8 bank UI review controls
    private final Native950DestroyPrompt destroyPrompt;
    private final Native950QuantityInput quantityInput;
    private final Native950Quests quests;
    private final Native950Beasts beasts;
    private final Native950PrayerBook prayerBook;
    private final Native950QuickPrayers quickPrayers;
    private boolean quantityPromptVisible;
    private long bankEpoch;
    private com.rs.game.player.Bank quantityBank;
    /** The coin stack an open "Add X to pouch" prompt belongs to; null whenever no prompt is pending. */
    private Native950MoneyPouch.Plan pouchPlan;
    /** Where the player stood when that prompt opened; walking away cancels it. */
    private int pouchPromptTile;
    /** The pouch total the last money-pouch counter update carried; -1 until the first publish. */
    private long displayedMoneyPouch = -1; // COINS64: the pouch is a long
    private NPC dialogueNpc;
    private WorldObject pendingBank, activeBank;
    private Native950AchievementDraynorBank.Claim bankAchievement;
    private WorldObject pendingSkillObject;
    private Native950Actions.ItemOnObjectAction pendingItemOnObject;
    private WorldTile pendingSkillEntry;
    private NPC pendingSkillNpc;
    /** QUESTS100: a quest module's item-on-NPC, walked to like an item-on-object and completed on arrival. */
    private Native950Actions.ItemOnNpcAction pendingItemOnNpc;
    private Native950FishingRelease.Claim pendingFishingRelease;
    private Native950SeiryuFeather.Claim pendingSeiryuFeather;
    private Native950Leprechaun.UseClaim pendingLeprechaunUse;
    /** QUESTS100: the tile the quest afterMovement hook last observed (-1 until the first observation). */
    private int questTileX = -1, questTileY = -1, questTilePlane = -1;
    /** QUESTS100: the NPC whose next dispatch skips the quest modules once (the shared chooser's "Talk about something else."). */
    private NPC questBypassNpc;
    private int npcSkillOption, npcSkillApproachTicks;
    private int pendingSkillOption, skillApproachTicks;
    private int pendingObjectOption;
    private boolean bankOpen;
    private boolean equipmentUiReady;
    private int pendingNpcOption;
    private boolean activeNpcBank;
    private NPC activeBankNpc; // r7 reach: the placed banker an open bank belongs to (null = the development banker)
    private long transactions, rejectedActions, coinPouchRedirects, deferredEquipmentChanges;
    /** Decoded actions no branch of {@link #handle} claims, by action class name. Never silent. */
    private final Native950ShopUi shopUi;
    private Native950Trade trade;
    private Native950PlayerOptions playerOptions;
    private final Native950ItemSets itemSets;
    private final Native950GrandExchangeUi grandExchange;
    private final Native950GrandExchangeFavourites exchangeFavourites;
    private final Map<String, Long> unhandledActions = new TreeMap<String, Long>();
    private long unhandledActionTotal;
    /** Typed commands: attempted, refused by the 910 gates, and thrown out of. */
    private long commandsRun, commandsRefused, commandFailures;
    private int pendingTicks;
    private Native950Containers.Snapshot displayedInventory, displayedBank, observedEquipment;
    private final java.util.Set<Integer> changedInventorySlots = new java.util.HashSet<>();
    private final java.util.Set<Integer> changedBankSlots = new java.util.HashSet<>();

    Native950Interactions(Player player, Channel channel, Native950Content content) {
        this(player, channel, content, null);
    }

    Native950Interactions(Player player, Channel channel, Native950Content content, Native950Save saved) {
        this(player, channel, content, saved, null);
    }

    Native950Interactions(Player player, Channel channel, Native950Content content, Native950Save saved,
                          Native950NpcView npcView) {
        this(player, channel, content, saved, npcView, Native950Dialogues::verify, Native950QuantityInput::verify);
    }

    /** Verification is injectable for isolated tests; production verifies the selected cache. */
    Native950Interactions(Player player, Channel channel, Native950Content content, Native950Save saved,
                          Native950NpcView npcView, Runnable dialogueVerifier, Runnable quantityVerifier) {
        this(player, channel, content, saved, npcView, dialogueVerifier, quantityVerifier, Native950Settings::verify);
    }

    Native950Interactions(Player player, Channel channel, Native950Content content, Native950Save saved,
                          Native950NpcView npcView, Runnable dialogueVerifier, Runnable quantityVerifier,
                          Runnable settingsVerifier) {
        this(player, channel, content, saved, npcView, dialogueVerifier, quantityVerifier,
                settingsVerifier, WORLD_COMBAT);
    }

    Native950Interactions(Player player, Channel channel, Native950Content content, Native950Save saved,
                          Native950NpcView npcView, Runnable dialogueVerifier, Runnable quantityVerifier,
                          Runnable settingsVerifier, CombatActions combatActions) {
        this.player = player; this.channel = channel; this.content = content;
        this.npcView = npcView;
        this.combatActions = java.util.Objects.requireNonNull(combatActions, "combatActions");
        // The 910 handlers dereference the managers LoginManager.init builds; P4's
        // hydration is idempotent and packet-free, so it is safe to request here.
        player.hydrateForNative950();
        ensureLegacyFields(player);
        Native950Bindings table = loadBindings();
        this.router = new Native950ActionRouter(player, content, table);
        // M3 owns the skills tab, the action bar and the minimap orbs; every id it
        // uses comes from the same validated table the router installs.
        this.statsUi = new Native950StatsUi(player, table);
        this.worldMap = new Native950WorldMap(player, channel);
        this.settings = new Native950Settings(player, channel, settingsVerifier);
        this.lodestones = new Native950Lodestones(player, channel);
        skillGuide = new Native950SkillGuide(player, channel);
        leaguesUi = new Native950LeaguesUi(player, channel, () -> {
            if (!prepareManagementMenu()) return false;
            skillGuide.navigation().close();
            return true;
        });
        this.exitUi = new Native950ExitUi(player, channel);
        this.quests = new Native950Quests(player, channel, this::openQuestOverview);
        this.quests.setOfferControls(this::openQuestOffer, () -> skillGuide.navigation().close()); // DIALOGUE-UI: the quest accept screen
        // Locals for the page listener: anonymous classes reading private fields need synthetic
        // access$NNN methods; a half-updated jar (new $2 against an older outer) crashes quest offers.
        final Native950Quests quests = this.quests;
        this.beasts = new Native950Beasts(player, channel, skillGuide.navigation()::openAchievements);
        final Native950Beasts beasts = this.beasts;
        final Native950Minigames minigames = new Native950Minigames(player, channel);
        final Native950PrayerBook prayerBook = new Native950PrayerBook(player, channel);
        this.prayerBook = prayerBook;
        this.quickPrayers = new Native950QuickPrayers(player, channel);
        this.shopUi = new Native950ShopUi(player, channel, this::observeInventory);
        this.itemSets = new Native950ItemSets(player,channel,skillGuide.navigation(),this::observeInventory);
        final Native950ItemSets itemSets = this.itemSets;
        this.grandExchange = new Native950GrandExchangeUi(player,channel,skillGuide.navigation(),this::observeInventory);
        final Native950GrandExchangeUi grandExchange = this.grandExchange;
        this.exchangeFavourites = new Native950GrandExchangeFavourites(player,channel,skillGuide.navigation());
        final Native950GrandExchangeFavourites exchangeFavourites = this.exchangeFavourites;
        this.notesUi = new Native950NotesUi(player, channel, this::notesAvailable);
        final Native950NotesUi notesUi = this.notesUi;
        final Native950Navigation navigation = skillGuide.navigation();
        // socialUi is constructed below; closed() uses Native950Interactions.this.socialUi after that.
        this.quantityInput = new Native950QuantityInput(quantityVerifier);
        this.dialogues = new Native950Dialogues(player, channel, this::cancelQuantity, dialogueVerifier);
        this.adminUi = new Native950AdminUi(player, channel, dialogues);
        player.setNative950Dialogues(dialogues);
        this.productionMenu = new Native950ProductionMenu(player, dialogues);
        this.toolbeltUi = new Native950ToolbeltUi(player, channel);
        player.getInterfaceManager().setNative950ToolbeltUi(toolbeltUi);
        this.forgeUi = new Native950ForgeUi(player, channel);
        metalBank = new Native950MetalBank(player, channel);
        bankPresets = new Native950BankPresetUi(player,channel,this::bankAvailable,this::cancelQuantity,
                ()->{observeEquipment("Loaded");refreshBank();});
        player.getInterfaceManager().setNative950ForgeUi(forgeUi);
        this.destroyPrompt = new Native950DestroyPrompt(player, channel, this::commitDestroy);
        this.containers = new Native950Containers(player, content.items);
        bankExtras = new Native950BankExtras(player,channel,containers,this::bankAvailable,this::cancelQuantity,this::refreshBank,this::observeMoneyPouch,this::observeEquipment,this::reject,changedBankSlots,changedInventorySlots); // bankui
        Native950BankHooks.attach(player,this::closeBank,()->{final WorldObject s=activeBank;final boolean n=activeNpcBank;final NPC b=activeBankNpc;final Native950AchievementDraynorBank.Claim receipt=bankAchievement;return ()->{if(!(n?bankerAvailable(b):bankObjectAvailable(s)))return;bankAchievement=receipt!=null&&receipt.current()?receipt:null;activeBank=s;activeNpcBank=n;activeBankNpc=b;player.getBank().openBank();syncBankState();};},this::observeInventory,this::observeEquipment); // BIG8P2 bankui: deposit box, Bank PIN, destination prompts
        this.areaLoot = new Native950AreaLoot(player, channel, containers);
        if (saved == null) { if (!Native950TutorialIsland.active(player)) containers.seedStarterItems(); }
        else containers.restore(saved);
        Native950Skilling.attach(player, containers);
        observedEquipment = containers.equipmentSnapshot();
        this.socialUi=new Native950SocialUi(player,channel,()->player.isActive()&&!bankOpen&&!quantityInput.active()&&!dialogues.isOpen()&&!Native950DyeMakersDialogue.inputActive(player)
                &&(trade==null||!trade.isOpen())&&!forgeUi.isOpen()&&!Native950ChargePack.inputActive(player)&&!itemSets.inputActive()&&!grandExchange.inputActive()&&!exchangeFavourites.inputActive());
        final Native950SocialUi socialUi = this.socialUi;
        skillGuide.navigation().setPageListener(new Native950Navigation.PageListener() {
            public void opened(int menu,int page) { Native950TutorialIsland.panelOpened(player,menu,page); Native950Grouping.opened(player,menu,page); Native950CalendarUi.opened(player,menu,page);Native950CommunityPages.opened(player,menu,page); quests.opened(menu,page); beasts.opened(menu,page); minigames.opened(menu,page); prayerBook.opened(menu,page); Native950Abilities.opened(player,menu,page); Native950PowersUi.opened(player,menu,page); Native950RuneMetrics.opened(player,menu,page); Native950CustomizationsUi.opened(player,navigation,menu,page); Native950Hairdresser.opened(player,navigation,menu,page); grandExchange.opened(menu,page); exchangeFavourites.opened(menu,page); if(menu==5&&page==3)itemSets.context(grandExchange.contextNpc()); itemSets.opened(menu,page); if(menu==4&&page==3)notesUi.opened(34); }
            public void closed(int menu,int page) { Native950Grouping.closed(player,menu,page); Native950RuneMetrics.closed(player,menu,page); quests.closed(menu,page); beasts.closed(menu,page); minigames.closed(menu,page); prayerBook.closed(menu,page); Native950Abilities.closed(player,menu,page); exchangeFavourites.closed(menu,page); grandExchange.closed(menu,page); itemSets.closed(menu,page); Native950CustomizationsUi.closed(player,menu,page); Native950Hairdresser.closed(player,menu,page); if(menu==4&&page==3){socialUi.close();notesUi.closed(34);}  }
            public void restored(int face){Native950Grouping.restored(player,face);if(face==34||face==1417)notesUi.opened(face);beasts.restored(face);quests.restored(face);}
            public void refreshed(int menu,int page){grandExchange.opened(menu,page);exchangeFavourites.opened(menu,page);Native950Grouping.opened(player,menu,page);Native950CalendarUi.opened(player,menu,page);Native950CommunityPages.opened(player,menu,page);beasts.opened(menu,page);Native950RuneMetrics.opened(player,menu,page);}
            public boolean handle(Native950Actions.InterfaceAction action) {
                return quests.handle(action) || beasts.handle(action) || minigames.handle(action) || prayerBook.handle(action) || itemSets.handle(action);
            }
        });
    }

    /**
     * Loads the verified binding table once per JVM. A legacy cache yields null
     * (identity ids stay in force); a changed 947 cache is fatal by design; a
     * classpath without the resource (a build tree not yet refreshed by Gradle)
     * is logged and the router falls back to the verified content constants.
     */
    static Native950Bindings loadBindings() {
        if (bindingsLoaded) return bindings;
        synchronized (Native950Interactions.class) {
            if (bindingsLoaded) return bindings;
            try {
                bindings = Native950Bindings.tryLoad();
            } catch (IllegalStateException failure) {
                if (failure.getMessage() == null || !failure.getMessage().contains("not on the classpath")) throw failure;
                System.out.println("[Valthyron952] " + failure.getMessage() + "; routing with the handed-over content bindings only");
                bindings = null;
            }
            bindingsLoaded = true;
            return bindings;
        }
    }

    /** The table the adapter routes with, or null. */
    static Native950Bindings bindings() { return bindings; }

    /**
     * Public Player fields the M2b 910 paths dereference that P4's hydration does
     * not (yet) build: {@code gimBank} (ButtonHandler 517 branches, Bank history,
     * ItemConstants.isBankAble), {@code pouch} (Bank.withdrawItem coins),
     * {@code quests} (ItemConstants.isBankAble), the two juju patch managers
     * (ObjectHandler option-2 runnable), the charges manager (sendWear) and
     * {@code treasureTrails} (unconditional {@code useObject} call in
     * {@code ObjectHandler.handleOption2}, the branch that opens the bank chest).
     * All are packet-free to construct. Reported in notes/P5-router.md so P4 can
     * absorb them into hydrateForNative950.
     */
    static void ensureLegacyFields(Player player) {
        if (player.treasureTrails == null) player.treasureTrails = new com.rs.game.player.TreasureTrails();
        player.treasureTrails.setPlayer(player);
        // ButtonHandler.handleButtons dereferences this one unconditionally, before
        // it reaches any interface branch (ButtonHandler.java "getDungeoneeringBinds").
        if (player.getDungeoneeringBinds() == null) player.setDungeoneeringBinds();
        player.getDungeoneeringBinds().setPlayer(player);
        // InventoryOptionsHandler.handleItemOption2 (Wear/Wield) dereferences the
        // gem bag twice before it reaches ButtonHandler.sendWear.
        if (player.getGemBag() == null) player.setGemBag();
        player.getGemBag().setPlayer(player);
        if (player.gimBank == null) player.gimBank = new GIMBankManager(player);
        if (player.pouch == null) player.pouch = new MoneyPouch();
        player.pouch.setPlayer(player);
        if (player.quests == null) player.quests = new QuestHandler();
        player.quests.init(player);
        if (player.harmonyPillars == null) player.harmonyPillars = new HarmonyPillarManager();
        player.harmonyPillars.setPlayer(player);
        if (player.vineHerbPatches == null) player.vineHerbPatches = new VineHerbPatchManager();
        player.vineHerbPatches.setPlayer(player);
        if (player.getChargesManagerNew() == null) player.setChargesManagerNew(new ChargesManagerNew());
        player.getChargesManagerNew().setPlayer(player);
    }

    Native950Save saveSnapshot() {
        // Outside an instance this IS the player's position; inside one it is the tile they will
        // be put back on, because an instance square stops existing when the instance is released
        // and the login path refuses a saved position whose map square has no cache group
        // (Native950Instances.savedPositionOf).
        WorldTile at = Native950Instances.savedPositionOf(player);
        return containers.saveSnapshot(player.getUsername(), at.getX(), at.getY(), at.getPlane());
    }

    private final Native950InventionUi inventionUi = new Native950InventionUi();

    /** The live session supplies its exact published viewport; isolated fixtures need not start a world thread. */
    void attachTrade(Native950Frames encoder) {
        if (trade != null) throw new IllegalStateException("Trade already attached");
        trade = new Native950Trade(player, channel, encoder, this::walking, this::sendInventory);
        playerOptions = new Native950PlayerOptions(player, channel, encoder, this::walkingFromInput);
    }

    void bootstrap() {
        // The frontend flushed the initial scene before the session became ready;
        // the 910 object gate (ObjectHandler.dispatch) requires this flag and the
        // native map loader never clears it again.
        player.setClientHasLoadedMapRegion();
        sendInventory();
        if (content.equipment != null) {
            sendEquipment();
            for (Native950Packets.Packet packet : content.equipment.bootstrap)
                if(Native950PersistentHudLayouts.allowEquipmentBootstrap(player,packet))channel.write(packet);
            equipmentUiReady = true;
            for (Native950Packets.Packet packet : Native950SkillcapeBoost.wornEvents(player, true)) channel.write(packet); // r6 skillingfix: cape Boost op
            for (Native950Packets.Packet packet : Native950EnhancedExcalibur.wornEvents(player, true)) channel.write(packet);
        }
        // The Equipment Stats page reads fifteen varps nothing on the native path published, so it
        // showed zeros from login until some legacy route happened to recompute bonuses (r4/uidrops).
        Native950EquipmentStats.publish(player);
        // M3: attach the skills tab and the action bar and show the minimap wrapper.
        // The skills panel has no onLoad hook (SKILLS_TAB.md section 2), so its
        // cells only appear once UPDATE_STAT arrives; the caller
        // (Native950Session.ready) sends that burst immediately after this method
        // returns, which is why the panels are attached here and not later.
        moneyPouchBootstrap();
        Native950WealthEvaluator.arm(player);
        Native950CurrencyPouch.login(player); // CURRENCYPOUCH
        statsUi.bootstrap();
        // The prayer window is mounted here, with the other HUD panels, and not in the constructor
        // where it used to run: the constructor executes before the game transport is in the
        // pipeline and before the frontend's IF_OPENTOP, so a mount written there would precede the
        // root it mounts into.
        prayerBook.bootstrap();
        quickPrayers.bootstrap();
        Native950Emotes.bootstrap(player);
        Native950HudPanels.bootstrap(player);
        quests.bootstrapHud();
        Native950ClassicHud.bootstrap(player);
        beasts.bootstrapTracker();
        Native950Grouping.bootstrap(player,channel,()->skillGuide.navigation().openGrouping());
        notesUi.opened(34);
        lodestones.bootstrap();
        skillGuide.bootstrap();
        exitUi.bootstrap();
        exchangeFavourites.bootstrap();
        Native950SystemsUi.bootstrap(player);
        toolbeltUi.bootstrap();
        compass();
        inventionUi.sync(player,channel);
        Native950Agility.publishCourseVariables(player);
        Native950Canoes.refresh(player);
        if (trade != null) trade.bootstrap();
        Native950Achievements.refresh(player);
    }

    /**
     * Mount the compass into the minimap's top-left orb layer.
     *
     * <p>Interface 1919 is the compass: a 36x36 root over a static 33x33 ring and a 33x33 sprite
     * whose contentType is 1339. Only nine of the cache's 104,285 components carry a contentType
     * at all, and the neighbours identify the family - 1337 is the 3D scene (1482:0) and 1338 the
     * minimap viewport (1465:0) - so 1339 is the needle the client rotates from the camera.
     *
     * <p>Nothing in the cache says where it mounts: it is not one of the root's 101 panel slots,
     * no enum maps it, and the scripts that name 1919 are unusable as evidence because 1919 is
     * also an item id (a jug, in the glassblowing product list). The mount was found by trying
     * the minimap's hidden layers that are large enough for a 36x36 child. 1465:21 renders it
     * over the lodestone button in the bottom left; 1465:12, the 41x41 layer, puts it in the
     * top-left quadrant where it belongs, and it tracks the camera from there.
     */
    private void compass() {
        // The compass is a permanent HUD child, just like the minimap itself. Type 0
        // (false) is modal: the client's generic close-modal pass can remove it when
        // walking or closing Settings/map, although the server never closes this slot.
        channel.write(Native950Packets.openSub(Native950ActionRouter.MINIMAP_INTERFACE, COMPASS_MOUNT, COMPASS_INTERFACE, true));
    }

    /** The compass widget, and the minimap layer it mounts into. */
    private static final int COMPASS_INTERFACE = 1919, COMPASS_MOUNT = 12;

    Native950Containers.Snapshot equipmentSnapshot() { return containers.equipmentSnapshot(); }

    Native950ActionRouter router() { return router; }

    void beginTick() {
        if(playerOptions!=null)playerOptions.refreshExamine();
        adminUi.tick();
        if (trade != null) trade.tick();
        inventionUi.sync(player,channel);
        changedInventorySlots.clear(); changedBankSlots.clear();
        if (!router.playerMayAct() || player.isLocked()) {
            cancelConversations();
            settings.close(); lodestones.close(); skillGuide.close(); toolbeltUi.close(); forgeUi.close(); metalBank.close(); exitUi.close();
        }
        // A wear scheduled by InventoryOptionsHandler.handleItemOption2 ran in this
        // tick's WorldTasksManager pass (before the session drained input).
        observeEquipment("Equipped");
        observeInventory();
        // The pouch total also moves through paths this class does not own (drops, quest rewards,
        // the 910 bank). An int compare per tick keeps the counter honest for all of them.
        observeMoneyPouch();
        Native950WealthEvaluator.tick(player);
        Native950CurrencyPouch.observe(player); // CURRENCYPOUCH
        Native950SlayerTarn.tick(player);
    }

    /**
     * Dispatches one decoded action, and <b>counts the ones nothing handles</b>.
     *
     * <p>{@code Native950Actions.decode} produces more action types than this method has
     * branches for. Before 2026-09-07 the surplus fell off the end of the if-chain with no
     * counter, no log and no reject: a decoded, queued, drained action simply evaporated. That
     * is the one thing this port is not allowed to do - the whole design is that an input the
     * server cannot honour is a <i>counted</i> drop with a reason, never a silent one, so that a
     * login-and-walk session is a measurement rather than an impression.
     *
     * <p>Nothing is sent to the player here. An unhandled action is not the player's mistake and
     * a red chat line for it is noise; the counter is for us. {@code unhandledActions} is keyed
     * by the action's simple class name so the report names what was dropped, not merely how
     * many.
     *
     * <p>The {@code playerMayAct} gate keeps its own counter. It is deliberately NOT folded in
     * with the unhandled ones: "you may not act right now" and "we never built this" are
     * different facts, and conflating them attributes the drop to the wrong cause.
     */
    void handle(Native950Actions.Action action) {
        if (action instanceof Native950Actions.CloseModalAction || action instanceof Native950Actions.PauseButtonAction
                || action instanceof Native950Actions.InterfaceAction) Native950CurrencyPouchInput.cancel(player);
        if(Native950TutorialIsland.phase(player)==0) {
            if(action instanceof Native950Actions.InterfaceAction)Native950TutorialAppearance.handle(player,(Native950Actions.InterfaceAction)action);
            return;
        }
        // CLOSE_MODAL reports a change the client already made. It must reconcile
        // server state even if the player died or became inactive before this tick.
        if (Native950InterfaceLayouts.handleEditor(player,action)) return;
        if (action instanceof Native950Actions.CloseModalAction) { closeModal(); return; }
        // QBD time stop holds every gameplay input, while connection and chat reports still flow.
        if (Native950BossStatus.timeStopped(player) && (action instanceof Native950Actions.ObjectAction
                || action instanceof Native950Actions.NpcAction || action instanceof Native950Actions.GroundItemAction
                || action instanceof Native950Actions.InterfaceAction || action instanceof Native950Actions.PlayerAction
                || action instanceof Native950Actions.ItemOnItemAction || action instanceof Native950Actions.ItemOnObjectAction
                || action instanceof Native950Actions.ItemOnNpcAction || action instanceof Native950Actions.DragAction
                || action instanceof Native950Actions.DialogueClickAction || action instanceof Native950Actions.CountDialogueAction
                || action instanceof Native950Actions.StringDialogueAction)) { reject("Time has stopped; you cannot act."); return; }
        if (!router.playerMayAct()) { notesUi.close(); cancelConversations(); settings.close(); lodestones.close(); skillGuide.close(); toolbeltUi.close(); forgeUi.close(); metalBank.close(); exitUi.close(); rejectedActions++; return; }
        if (adminUi.handle(action)) return;
        if(Native950HunterYaktwee.blocks(player,action))return;
        // Loadout is a second view of the same inventory. Normalize only while that
        // verified page is mounted; stale off-screen actors retain their rejected hashes.
        if (skillGuide.navigation().isPage(0,3))
            action = Native950Actions.aliasInventorySurface(action,(1474 << 16) | 8,
                    (BACKPACK_INTERFACE << 16) | BACKPACK_ITEMS);
        if ((action instanceof Native950Actions.ObjectAction || action instanceof Native950Actions.NpcAction
                || action instanceof Native950Actions.GroundItemAction || action instanceof Native950Actions.ItemOnItemAction
                || action instanceof Native950Actions.ItemOnObjectAction || action instanceof Native950Actions.ItemOnNpcAction)
                && (player.isLocked() || player.isNative950ForceMovementActive() || Native950QuestScene.active(player))) { // QUESTS100: a narrated quest scene holds the player
            reject("You cannot move to that interaction right now"); return;
        }
        if ((action instanceof Native950Actions.InterfaceAction || action instanceof Native950Actions.PlayerAction) && Native950QuestScene.active(player)) { // QUESTS100: a scene also holds interface-driven teleports, abilities and player options
            if (!(action instanceof Native950Actions.InterfaceAction && (Native950QuestCompletion.handle(player,(Native950Actions.InterfaceAction) action)
                    || Native950QuestHooks.handleButton(player,(Native950Actions.InterfaceAction) action)
                    || Native950BossHooks.handleButton(player,(Native950Actions.InterfaceAction) action)))) reject("You cannot do that during this scene"); // BOSSES C0 H42: boss cutscenes reuse the quest scene
            return;
        }
        if(action instanceof Native950Actions.StringDialogueAction&&Native950AbilityPresets.text(player,(Native950Actions.StringDialogueAction)action))return;
        if(action instanceof com.rs.network.protocol.modern950.Native950ComponentValueActions.Selection){
            player.getInterfaceManager().handleNative950SettingValue((com.rs.network.protocol.modern950.Native950ComponentValueActions.Selection)action);return;
        }
        if(action instanceof Native950Actions.StringDialogueAction&&Native950HousingCommunityUi.text(player,(Native950Actions.StringDialogueAction)action))return;
        if (action instanceof Native950Actions.StringDialogueAction && Native950Grouping.handle(player,(Native950Actions.StringDialogueAction)action)) return;
        if (action instanceof Native950Actions.StringDialogueAction && notesUi.handle((Native950Actions.StringDialogueAction)action)) return;
        if (action instanceof Native950Actions.StringDialogueAction && Native950BossHooks.text(player,(Native950Actions.StringDialogueAction)action)) return; // BOSSES C0 H1: boss prompts (join by name)
        if (action instanceof Native950Actions.PauseButtonAction && (Native950DyeMakersDialogue.cancelInput(player)||Native950AbilityPresets.cancelInput(player)||Native950Grouping.cancelInput(player)||notesUi.cancelInput())) return;
        if (action instanceof Native950Actions.GrandExchangeItemAction) { if(exchangeFavourites.selection((Native950Actions.GrandExchangeItemAction)action)) return; grandExchange.selectItem(((Native950Actions.GrandExchangeItemAction)action).itemId()); return; }
        if (action instanceof Native950Actions.CountDialogueAction && Native950BossInstanceWindow.count(player,((Native950Actions.CountDialogueAction)action).count())) return; // DIALOGUE-UI: the boss instance window's numbers and join PIN
        if (action instanceof Native950Actions.CountDialogueAction && Native950RunecraftingSkills15Rewards.count(player,((Native950Actions.CountDialogueAction)action).count())) { observeInventory(); return; } // SKILLS15 runecrafting: Runecrafting Guild Rewards Buy X
        if (action instanceof Native950Actions.CountDialogueAction && Native950CurrencyPouchInput.count(player,((Native950Actions.CountDialogueAction)action).count())) { observeInventory(); return; }
        if (action instanceof Native950Actions.CountDialogueAction && Native950BankHooks.count(player,(Native950Actions.CountDialogueAction)action)) return; // BIG8P2 bankui: deposit box / destination quantity prompts
        if (action instanceof Native950Actions.CountDialogueAction) {
            if(Native950DgExperience.count(player,((Native950Actions.CountDialogueAction)action).count()))return;
            if(Native950HunterYaktwee.count(player,((Native950Actions.CountDialogueAction)action).count())){observeInventory();return;}
            if(Native950LeprechaunUi.count(player,((Native950Actions.CountDialogueAction)action).count())){observeInventory();return;}
            if(Native950DivinationChronicles.count(player,((Native950Actions.CountDialogueAction)action).count())){observeInventory();return;}
            if(Native950ConstructionPortableSawmillUi.count(player,((Native950Actions.CountDialogueAction)action).count())){observeInventory();return;}
            if(Native950ProteanConversion.count(player,((Native950Actions.CountDialogueAction)action).count())){observeInventory();return;}
            if(Native950ProteanBoosts.count(player,((Native950Actions.CountDialogueAction)action).count())){observeInventory();return;}
            if(Native950HerbloreSkills15.count(player,((Native950Actions.CountDialogueAction)action).count())){observeInventory();return;} // SKILLS15 herblore: botanist's workbench Take vials amount
            if(Native950FletchingOfferings.count(player,((Native950Actions.CountDialogueAction)action).count())){observeInventory();return;} // SKILLS15 fletching: moonstone dust amount
            if(Native950InventionMachineUi.count(player,((Native950Actions.CountDialogueAction)action).count()))return;
            if(Native950InventionSpringUi.count(player,((Native950Actions.CountDialogueAction)action).count()))return;
            if(Native950InventionSiphonUi.count(player,((Native950Actions.CountDialogueAction)action).count()))return;
            if(settings.handle((Native950Actions.CountDialogueAction)action))return;
            if(Native950DyeMakersDialogue.count(player,((Native950Actions.CountDialogueAction)action).count())){observeInventory();return;}
            if(Native950KingdomUi.quantity(player,(Native950Actions.CountDialogueAction)action))return; // NPCSPAWNS3 kingdom: coffer deposit/withdraw amount
            if(Native950HousingUi.count(player,((Native950Actions.CountDialogueAction)action).count()))return;
            if (grandExchange.quantity((Native950Actions.CountDialogueAction)action)) return;
            if (trade != null && trade.quantity((Native950Actions.CountDialogueAction) action)) return;
            if(!Native950MaterialTransfer.quantity(player,(Native950Actions.CountDialogueAction) action)
                    && !Native950ChargePack.quantity(player,(Native950Actions.CountDialogueAction) action)
                    && !forgeUi.quantity((Native950Actions.CountDialogueAction) action)
                    && !itemSets.quantity((Native950Actions.CountDialogueAction) action))quantity((Native950Actions.CountDialogueAction) action); return;
        }
        if (action instanceof Native950Actions.PlayerAction) {
            Native950Actions.PlayerAction option = (Native950Actions.PlayerAction) action;
            if (playerOptions != null && playerOptions.handle(option)) return;
            Player target = option.index() > 0 && option.index() <= Native950World.MAX_PLAYER_INDEX
                    ? World.getPlayers().get(option.index()) : null;
            if (target != null && target.isBot() && target.isNative950()
                    && Native950World.getInstance().bots().playerOption(player, option.index(), option.option())) return;
        }
        if (trade != null && action instanceof Native950Actions.PlayerAction
                && trade.request((Native950Actions.PlayerAction) action)) return;
        if (trade != null && action instanceof Native950Actions.InterfaceAction
                && trade.handle((Native950Actions.InterfaceAction) action)) return;
        // Examine is observational: preserve the current walk, skill, dialogue and bank/trade UI.
        if (action instanceof Native950Actions.ObjectAction && ((Native950Actions.ObjectAction) action).option() == 6) {
            object((Native950Actions.ObjectAction) action); return;
        }
        // Trade renders a reduced backpack preview. Retire it before another action reads normal slots.
        if (trade != null && trade.isOpen() && (action instanceof Native950Actions.InterfaceAction
                || action instanceof Native950Actions.ObjectAction || action instanceof Native950Actions.NpcAction
                || action instanceof Native950Actions.GroundItemAction || action instanceof Native950Actions.DragAction
                || action instanceof Native950Actions.ItemOnItemAction || action instanceof Native950Actions.ItemOnObjectAction
                || action instanceof Native950Actions.ItemOnNpcAction)) trade.close();
        if (action instanceof Native950Actions.DialogueClickAction) {
            if (leaguesUi.relicCard((Native950Actions.DialogueClickAction) action)) return;
            dialogue((Native950Actions.DialogueClickAction) action); return;
        }
        if (action instanceof Native950Actions.PauseButtonAction && ((trade != null && trade.cancelInput())||Native950MaterialTransfer.cancelInput(player)||Native950ChargePack.cancel(player)||forgeUi.cancelQuantity()||itemSets.cancel()||grandExchange.cancel()||exchangeFavourites.cancel())) return;
        if (action instanceof Native950Actions.PauseButtonAction && Native950DgExperience.cancel(player)) return;
        if (action instanceof Native950Actions.PauseButtonAction && Native950HunterYaktwee.cancel(player)) return;
        if (action instanceof Native950Actions.PauseButtonAction && Native950LeprechaunUi.cancel(player)) return;
        if (action instanceof Native950Actions.PauseButtonAction && Native950InventionMachineUi.cancel(player)) return;
        if (action instanceof Native950Actions.PauseButtonAction && Native950InventionSpringUi.cancel(player)) return;
        if (action instanceof Native950Actions.PauseButtonAction && Native950InventionSiphonUi.cancel(player)) return;
        if (action instanceof Native950Actions.PauseButtonAction && Native950BankHooks.cancelInput(player)) return; // BIG8P2 bankui: Escape on a pass-2 quantity prompt
        if (action instanceof Native950Actions.PauseButtonAction && socialUi.active()) { socialUi.close(); return; }
        if (action instanceof Native950Actions.PauseButtonAction && quantityInput.active()) {
            // Numeric mode 17 Escape sends950 opcode11; unlike CLOSE_MODAL it leaves the bank open.
            cancelQuantity(); return;
        }
        if (!(action instanceof Native950Actions.GroundItemAction)) pendingGroundItem=null;
        if (action instanceof Native950Actions.GroundItemAction) groundItem((Native950Actions.GroundItemAction)action);
        else if (action instanceof Native950Actions.ObjectAction) object((Native950Actions.ObjectAction) action);
        else if (action instanceof Native950Actions.InterfaceAction) button((Native950Actions.InterfaceAction) action);
        else if (action instanceof Native950Actions.ItemOnItemAction) itemOnItem((Native950Actions.ItemOnItemAction) action);
        else if (action instanceof Native950Actions.ItemOnObjectAction) itemOnObject((Native950Actions.ItemOnObjectAction) action);
        else if (action instanceof Native950Actions.ItemOnNpcAction) itemOnNpc((Native950Actions.ItemOnNpcAction) action);
        else if (action instanceof Native950Actions.ItemOnGroundItemAction) { Native950SpellTargets.groundItem(player,containers,(Native950Actions.ItemOnGroundItemAction) action); observeInventory(); } // SKILLS11P2 magic: HUD spell -> ground item (opcode 112)
        else if (action instanceof Native950Actions.ItemOnPlayerAction) { if(!Native950DgMedic.handle(player,(Native950Actions.ItemOnPlayerAction)action,this::walking))Native950SpellTargets.player(player,(Native950Actions.ItemOnPlayerAction) action); observeInventory(); } // SKILLS11P2 magic: HUD spell -> player (opcode 102)
        else if (action instanceof Native950Actions.DragAction) drag((Native950Actions.DragAction) action);
        else if (action instanceof Native950Actions.NpcAction) npc((Native950Actions.NpcAction) action);
        else if (action instanceof Native950Actions.PublicChatAction) typed((Native950Actions.PublicChatAction) action);
        else if (action instanceof Native950Actions.MapBuildReportAction)
            mapBuildReport((Native950Actions.MapBuildReportAction) action);
        else if (action instanceof Native950Actions.WorldListFetchAction)
            worldListFetch((Native950Actions.WorldListFetchAction) action);
        else unhandled(action);
    }

    /**
     * {@code ::yell} never reached {@link YellManager}: the native line only calls
     * {@code Commands.processCommand}, and that switch has no yell case. The command registry
     * that the old client used is not filled on this server.
     */
    private boolean yell(String text) {
        String raw = text.substring(2).trim();
        int space = raw.indexOf(' ');
        String word = space < 0 ? raw : raw.substring(0, space);
        if (!word.equalsIgnoreCase("yell") && !word.equalsIgnoreCase("y")) return false;
        String message = space < 0 ? "" : raw.substring(space + 1).trim();
        if (message.isEmpty()) {
            channel.write(Native950Packets.gameMessage(0, "Use ::yell and then the message."));
            return true;
        }
        YellManager.sendYell(player, message);
        return true;
    }

    /**
     * The in-client escape hatch: a line the player types that begins with {@code ::} or
     * {@code ;;} runs a 910 command. Ordinary chat is not handled here and stays counted.
     *
     * <p><b>Why this exists.</b> Until now nothing a player typed could reach the server, so a
     * mistake in the interface could only be undone by stopping the server, rebuilding and
     * restarting - which disconnects everyone and takes two toolchains. That made every UI change
     * expensive to try and dangerous to ship. One typed command turns a failed experiment into a
     * relog. UI-PLAN.md calls this the blocker that gates all the rest of the interface work.
     *
     * <p><b>Why it does not go through the chat handler.</b> The 910 chat path's dispatcher
     * methods are strict-tier stubs on this port: {@code sendPublicMessage} and its siblings
     * throw, and a throw that escapes a tick closes the session. Routing commands through chat
     * would therefore have built an escape hatch that kicks you out. This calls
     * {@code Commands.processCommand} directly, which strips the prefix itself and applies its
     * own per-command rights gates.
     *
     * <p><b>Nothing a command does may close the session.</b> Many 910 commands touch subsystems
     * this port has not hydrated, so throwing is expected rather than exceptional. The failure is
     * caught, counted and reported to the player as a message. An escape hatch that can itself
     * disconnect you is not an escape hatch.
     */
    private void typed(Native950Actions.PublicChatAction action) {
        String text = action.text() == null ? "" : action.text().trim();
        if (!text.startsWith("::") && !text.startsWith(";;")) {
            // Real public chat. M5 owns it; until then it is a counted drop like any other.
            unhandled(action);
            return;
        }
        commandsRun++;
        cancelSkill();
        combatActions.cancelAttack(player);
        cancelConversations();
        settings.close(); lodestones.close(); skillGuide.close(); toolbeltUi.close(); forgeUi.close(); metalBank.close(); exitUi.close();
        try {
            if (Native950BotCommands.isLegacyCommand(text)) {
                commandsRefused++;
                channel.write(Native950Packets.gameMessage(0, "Legacy bot commands are disabled in 950. Use ;;bots help."));
            } else if (Native950AdminUi.isCommand(text)) {
                closeModal();
                adminUi.open();
            } else if (Native950DevelopmentCommands.isCommand(text)) {
                closeModal();
                Native950DevelopmentCommands.handle(player, channel, text, skillGuide);
            } else if (yell(text)) {
                // ::yell is a registered player command. The native chat path never consulted that registry.
            } else if (!Commands.processCommand(player, text, false, false)) commandsRefused++;
        } catch (Throwable failure) {
            commandFailures++;
            System.out.println("[Valthyron952] command failed: " + text + " -> " + failure);
            channel.write(Native950Packets.gameMessage(0,
                    "That command failed: " + failure.getClass().getSimpleName() + "."));
        }
    }

    /**
     * The client sends this after it finishes building a scene, carrying how long the build took.
     * It is the only signal the client gives about scene construction, and the port had been
     * discarding it, which is why an arrival that renders as empty sky could not be told apart
     * from one that never built at all. One line per rebuild, so it stays on permanently.
     */
    private void mapBuildReport(Native950Actions.MapBuildReportAction action) {
        mapBuilds++;
        System.out.println("[Valthyron952] Client finished a scene build in " + action.elapsed()
                + " client timer units; player " + player.getIndex() + " is at "
                + player.getX() + "," + player.getY() + "," + player.getPlane()
                + " map square " + (player.getX() >> 6) + "," + (player.getY() >> 6)
                + " (build " + mapBuilds + " this session)");
    }

    /** Scene builds the client has reported completing this session. */
    private long mapBuilds;

    /**
     * Answers the world switcher embedded in the quick-options exit screen.
     *
     * <p>This request was previously left unanswered ({@code sendWorldList} was a no-op), and the
     * exit screen - which sends it as part of opening - closed itself moments after opening,
     * which the server's own {@code closeModal()} then read as the player's own X and finished by
     * tearing the (still fresh) screen down. See {@code Native950ExitUi}, {@link #closeModal()}
     * and {@code Native950Packets.worldList}.
     */
    private void worldListFetch(Native950Actions.WorldListFetchAction action) {
        player.getPackets().sendWorldList(action.checksum(), new int[] { World.getPlayersOnline() });
    }

    /** Counts one decoded action that no branch above claims, and names it once in the log. */
    private void unhandled(Native950Actions.Action action) {
        String kind = action == null ? "null" : action.getClass().getSimpleName();
        Long seen = unhandledActions.get(kind);
        unhandledActions.put(kind, Long.valueOf(seen == null ? 1L : seen.longValue() + 1L));
        unhandledActionTotal++;
        if (seen == null)
            System.out.println("[Valthyron952] decoded input has no handler: " + kind
                    + " (counted; the player is told nothing)");
    }

    /** Unhandled decoded actions by type, most frequent first, for a session report. */
    public String unhandledActionReport() {
        if (unhandledActions.isEmpty()) return "none";
        StringBuilder text = new StringBuilder();
        for (Map.Entry<String, Long> entry : unhandledActions.entrySet()) {
            if (text.length() > 0) text.append(", ");
            text.append(entry.getKey()).append('=').append(entry.getValue());
        }
        return text.toString();
    }

    void walkingFromInput(){ Native950MeleeCombat combat=player.getNative950Combat(); if(combat!=null)combat.walkAway(player);walking(true); }
    void walking(){walking(false);}
    private void walking(boolean input) { Native950DgMedic.cancel(player); shopUi.close(); Native950PofAdvertisementUi.close(player); Native950HunterYaktwee.close(player); Native950ConstructionRepairUi.close(player); Native950PofMarketUi.close(player); Native950LeprechaunUi.close(player); Native950FarmingGardenUi.close(player); Native950HousingCommunityUi.walking(player); Native950HousingUi.walking(player); Native950ChargePack.cancel(player); Native950QuestCompletion.close(player); Native950Makeover.close(player); Native950Clothing.close(player); Native950Hairdresser.close(player); Native950XpLamps.close(player); cancelSkill(); pendingGroundItem=null; if(!input)combatActions.cancelAttack(player); cancelConversations(); pendingBank = null; pendingNpcOption = 0; closeBank(); worldMap.close(); settings.close(); lodestones.close(); skillGuide.close(); toolbeltUi.close(); forgeUi.close(); metalBank.close(); exitUi.close(); }

    /** Retire all pending responses before the session leaves the world. */
    void close() { Native950LeaguesGlobal.goblinLogout(player); Native950PriceChecker.closeForced(player); Native950WealthEvaluator.close(player); Native950RingDuelling.clear(player); Native950ArchaeologyCompassUi.close(player); grandExchange.close();  Native950FaceLock.release(player); if (trade != null) trade.retire(); quickPrayers.close(); Native950ChargePack.close(player); Native950QuestCompletion.close(player); Native950Makeover.close(player); Native950Clothing.close(player); Native950Hairdresser.close(player); Native950XpLamps.close(player); Native950FireSpirit.forget(player); Native950Familiars.onLogout(player); Native950RestlessGhost.onLogout(player); Native950QuestNpcs.onLogout(player); Native950Necromancy.onLogout(player); cancelSkill(); Native950Skilling.detach(player,containers); pendingGroundItem=null; combatActions.stop(player); cancelConversations(); settings.close(); lodestones.close(); skillGuide.close(); toolbeltUi.close(); forgeUi.close(); metalBank.close(); exitUi.close(); }

    private void cancelQuantity() {
        quantityInput.cancel();
        quantityBank = null;
        pouchPlan = null;
        if (!quantityPromptVisible) return;
        quantityPromptVisible = false;
        for (Native950Packets.Packet packet : quantityInput.cancelPackets()) channel.write(packet);
        player.getInterfaceManager().unregisterNativeOpen(1469);
        player.getInterfaceManager().unregisterNativeOpen(1418);
        if (bankOpen) syncBankPreferences(); // Revert Change-X's local selection when cancelled.
    }

    /** Confirmed Destroy. Never routed through the Drop transaction: nothing reaches the ground. */
    private void commitDestroy(Native950InventoryDestroy.Plan plan, boolean all) {
        Native950InventoryDestroy.Result result = Native950InventoryDestroy.destroy(player, containers, plan, all);
        if (result.destroyed == 0) { reject(result.reason); sendInventory(); return; }
        transactions++; observeInventory();
        channel.write(Native950Packets.gameMessage(0, "You destroy the " + plan.name.toLowerCase(java.util.Locale.ROOT) + "."));
        System.out.println("[Valthyron952] Inventory Destroy item=" + plan.itemId + " amount=" + result.destroyed + " all=" + all);
    }

    private void cancelDialogue() {
        Native950CurrencyPouchInput.cancel(player);
        Native950DgExperience.cancel(player);
        Native950DgJournalsUi.close(player);
        Native950FarmingBinUi.close(player);
        Native950DivinationConversionUi.close(player);
        Native950FarmingPlantPowerUi.close(player);
        Native950InventionScreens.closeAll(player);
        Native950DivinationChronicles.cancel(player);
        Native950ConstructionPortableSawmillUi.cancel(player);
        Native950ProteanConversion.cancel(player);
        Native950FiremakingFireUse.close(player); // SKILLS15 firemaking: fire "Use" tool chooser
        Native950ProteanBoosts.cancel(player);
        Native950MaterialTransfer.close(player);
        Native950ArchaeologyStorageUi.close(player);
        Native950ArchaeologyGuildShop.close(player);
        Native950ArchaeologyUi.close(player); // BIG8P2 archaeology: retail windows close with the session
        destroyPrompt.close();
        productionMenu.close(); forgeUi.close(); metalBank.close();
        dialogueNpc = null;
        try {
            player.getDialogueManager().finishDialogue();
        } catch (RuntimeException failure) {
            router.dialogueCloseFailed(failure);
        } finally {
            dialogues.close();
        }
    }

    private void cancelConversations() { adminUi.close(); Native950AbilityPresets.cancelInput(player); exchangeFavourites.close(); grandExchange.close(); itemSets.cancel(); Native950Grouping.cancelInput(player); notesUi.close(); socialUi.close(); if (trade != null) trade.close(); cancelQuantity(); cancelDialogue(); }

    private boolean dialogueNpcAvailable() {
        return dialogueNpc == null || (npcView != null
                && World.getNPCs().get(dialogueNpc.getIndex()) == dialogueNpc
                && npcView.canInteract(player, dialogueNpc.getIndex())
                && !dialogueNpc.isDead() && !dialogueNpc.hasFinished() && !dialogueNpc.isCantInteract()
                && (RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, player.getX(), player.getY(),
                    player.getPlane(), player.getSize(), Native950NpcReach.strategy(dialogueNpc), false) == 0 // r7 reach: across a counter too
                    || Native950QuestHooks.reachesNpc(player, dialogueNpc, 0))); // QUESTS10 waterfall-quest: a quest NPC's approach range keeps its conversation
    }

    private void dialogue(Native950Actions.DialogueClickAction action) {
        if(Native950DgJournalsUi.dialogue(player,action))return;
        String heard = Native950DialogueInputLog.heard(action); // r7 dialogfix: every dialogue input is logged with its outcome
        if (Native950BankHooks.dialogue(player,action)) { Native950DialogueInputLog.log(heard, "-> Bank PIN"); return; } // BIG8P2 bankui: Bank PIN pause buttons (13, 14)
        if (Native950ArchaeologyFixateUi.dialogue(player,action)) return;
        if (Native950ArchaeologyTeleportUi.dialogue(player,action)) return;
        if (Native950OptionSelector.dialogue(player,action)) return; // DIALOGUE-UI: the retail 720 "Select an option" window
        if (Native950FiremakingFireUse.dialogue(player,action)) return; // SKILLS15 firemaking: fire "Use" tool chooser 1179 cards
        if (Native950InventionConfirmUi.dialogue(player,action)) return;
        if (Native950InventionGizmoRemoveUi.dialogue(player,action)) return;
        if (Native950InventionDiscoveryUi.dialogue(player,action)) return;
        if (Native950HousingConfirmUi.dialogue(player,action)) return;
        if (Native950FarmingPlantPowerUi.handle(player,action)) return;
        if (Native950DivinationOutfitTeleports.handle(player,action)) return;
        if (Native950XpLamps.handle(player,action)) { Native950DialogueInputLog.log(heard, "-> XP lamp"); observeInventory(); return; }
        if (destroyPrompt.handle(action)) { Native950DialogueInputLog.log(heard, "-> destroy prompt"); return; }
        if (productionMenu.handle(action)) { Native950DialogueInputLog.log(heard, "-> production menu"); return; }
        if (Native950PortMakeX.handleDialogue(player, action)) { Native950DialogueInputLog.log(heard, "-> port Make-X"); return; } // BIG8P2 ports: the workshop Make-X button (1370:30)
        if (player.isLocked() || player.closeInterfaceLocked || !dialogueNpcAvailable()) {
            Native950DialogueInputLog.log(heard, "refused: " + Native950DialogueInputLog.unavailable(player) + "; the conversation is closed");
            cancelDialogue(); rejectedActions++; return;
        }
        String refused = !player.getDialogueManager().hasDialogue() ? "no conversation is open on the server"
                : dialogues.refusal(action.interfaceId(), action.componentId(), action.slot());
        if (refused != null || !dialogues.consumeResponse(action.interfaceId(), action.componentId(), action.slot())) {
            Native950DialogueInputLog.log(heard, "refused: " + refused); rejectedActions++; return;
        }
        Native950DialogueInputLog.log(heard, "-> " + dialogues.describe(action.interfaceId(), action.componentId()) + Native950DialogueInputLog.context(player));
        NPC source = dialogueNpc;
        Native950ActionRouter.Outcome outcome = router.dialogue(dialogues.routedInterfaceId(), dialogues.routedComponentId());
        if (!outcome.accepted) { cancelDialogue(); reject(outcome.reason); return; }
        if (router.bankInterfaceOpen()) {
            // Banker.run owns the actual bank opening; retain the same proximity gate as Bank-click.
            activeNpcBank = source != null && npcView != null && (source == npcView.banker() || Native950Bankers.isBanker(source)); // r7 reach
            activeBankNpc = activeNpcBank && source != npcView.banker() ? source : null;
            if (activeNpcBank) activeBank = null;
        }
        if (!dialogues.isOpen() && !Native950DyeMakersDialogue.inputActive(player)) dialogueNpc = null;
        syncBankState();
    }

    private boolean bankAvailable() {
        return bankOpen && router.bankInterfaceOpen() && !player.isLocked() && !player.closeInterfaceLocked
                && (activeNpcBank ? bankerAvailable(activeBankNpc) : bankObjectAvailable(activeBank)); // r7 reach: placed bankers and booths
    }

    private void beginBankQuantity(Native950Actions.InterfaceAction action, boolean deposit) {
        Native950Containers.Snapshot source = deposit ? containers.inventorySnapshot() : containers.bankSnapshot();
        // Both op6 chains pass zero to prediction, preserving the original actor.
        if ((deposit ? changedInventorySlots : changedBankSlots).contains(action.slot())
                || !Native950ActionRouter.exactClaim(action.itemId(), action.slot(), source)
                || content.items.get(action.itemId()) == null) {
            rejectedActions++; refreshBank(); return;
        }
        if (quantityInput.active()) { rejectedActions++; return; }
        cancelDialogue();
        boolean begun = deposit ? quantityInput.beginDeposit(bankEpoch, action.slot(), action.itemId(), source)
                : quantityInput.beginWithdraw(bankEpoch, action.slot(), action.itemId(), source);
        if (!begun) { rejectedActions++; return; }
        showQuantityPrompt();
    }

    private void showQuantityPrompt() {
        socialUi.close();
        quantityBank = player.getBank();
        quantityPromptVisible = true;
        for (Native950Packets.Packet packet : quantityInput.promptPackets()) channel.write(packet);
        player.getInterfaceManager().registerNativeOpen(1418, 1477, 750);
        player.getInterfaceManager().registerNativeOpen(1469, 1418, 2);
    }

    private void quantity(Native950Actions.CountDialogueAction action) {
        if (!quantityInput.active()) { rejectedActions++; return; }
        if (quantityInput.kind() == Native950QuantityInput.Kind.POUCH) { pouchQuantity(action); return; }
        if (quantityInput.kind() == Native950QuantityInput.Kind.POUCH_WITHDRAW) { pouchWithdrawQuantity(action); return; }
        if (!bankAvailable() || quantityBank != player.getBank()) {
            cancelQuantity(); rejectedActions++; return;
        }
        boolean deposit = quantityInput.kind() == Native950QuantityInput.Kind.DEPOSIT;
        Native950Containers.Snapshot source = deposit ? containers.inventorySnapshot() : containers.bankSnapshot();
        Native950QuantityInput.Accepted accepted = quantityInput.consume(action.count(), bankEpoch, source,
                (slot, amount) -> deposit ? amount : Native950Banking.withdrawableAmount(player, containers, slot, source.ids[slot], amount));
        cancelQuantity();
        if (accepted == null) { rejectedActions++; syncBankPreferences(); refreshBank(); return; }
        com.rs.game.player.Bank bank = player.getBank();
        bank.restoreNativePreferences(bank.getWithdrawNotes(), (int) action.count(),
                accepted.kind == Native950QuantityInput.Kind.DEFAULT ? 11 : bank.getNativeDefaultInteractionAmount());
        syncBankPreferences();
        if (accepted.kind == Native950QuantityInput.Kind.DEFAULT) return;
        Native950Containers.Snapshot before = containers.inventorySnapshot();
        int outputId = deposit ? accepted.itemId : Native950Banking.withdrawnItemId(player, player.getBank().bankTabs[0][accepted.slot]);
        Native950ActionRouter.Outcome outcome = deposit
                ? router.depositQuantity(accepted.slot, accepted.itemId, accepted.amount)
                : router.withdrawQuantity(accepted.slot, accepted.itemId, accepted.amount);
        if (!outcome.accepted) { reject(outcome.reason); refreshBank(); return; }
        long moved = deposit ? total(before, accepted.itemId) - total(containers.inventorySnapshot(), accepted.itemId)
                : total(containers.inventorySnapshot(), outputId) - total(before, outputId);
        if (moved > 0) {
            transactions++;
            channel.write(Native950Packets.gameMessage(0, (deposit ? "Deposited " : "Withdrew ") + moved + " x "
                    + content.items.get(accepted.itemId).name + "."));
        }
        refreshBank();
    }

    /**
     * Backpack money-pouch options on coins (cache option 1 "Add to pouch", option 2 "Add X to
     * pouch"). Option 1 commits the clicked stack immediately; option 2 opens the same verified
     * numeric input the bank's Withdraw-X uses and commits on the reply.
     */
    private boolean pouchOption(Native950Actions.InterfaceAction action, String itemOption) {
        if (!Native950MoneyPouch.handles(itemOption)) return false;
        Native950MoneyPouch.Offer offer =
                Native950MoneyPouch.offer(player, containers, action.slot(), action.itemId(), itemOption);
        if (offer.plan == null) { reject(offer.reason); sendInventory(); return true; }
        // Deliberately NOT walking(): moving coins into the pouch is an instant backpack operation
        // like Eat or Add-to-toolbelt, not a new action, so it must not cancel the player's route
        // or close the panel whose money-pouch field is about to be refreshed.
        if (Native950MoneyPouch.isAddOption(itemOption)) {
            commitPouch(offer.plan, offer.plan.held);
            return true;
        }
        if (!pouchAvailable() || quantityInput.active()) { rejectedActions++; return true; }
        cancelDialogue(); // one modal input at a time, exactly as beginBankQuantity does
        // The prompt must claim the very slot it was opened for; consume() re-checks the whole
        // backpack snapshot, and commitPouch re-checks the captured stack identity on top of that.
        if (!quantityInput.beginPouch(bankEpoch, action.slot(), action.itemId(), containers.inventorySnapshot())) {
            rejectedActions++; return true;
        }
        pouchPlan = offer.plan;
        pouchPromptTile = player.getTileHash();
        showQuantityPrompt();
        return true;
    }

    /** The "Add X to pouch" reply, over the same COUNT_DIALOGUE transport as bank Withdraw-X. */
    private void pouchQuantity(Native950Actions.CountDialogueAction action) {
        Native950MoneyPouch.Plan plan = pouchPlan;
        if (plan == null || !pouchQuantityAvailable()) { cancelQuantity(); rejectedActions++; sendInventory(); return; }
        Native950Containers.Snapshot inventory = containers.inventorySnapshot();
        Native950QuantityInput.Accepted accepted = quantityInput.consume(action.count(), bankEpoch, inventory,
                (slot, amount) -> Math.min(amount, Native950MoneyPouch.roomFor(player, plan.itemId)));
        cancelQuantity();
        if (accepted == null || accepted.slot != plan.slot || accepted.itemId != plan.itemId) {
            rejectedActions++; sendInventory(); return;
        }
        commitPouch(plan, accepted.amount);
    }

    /** One committed pouch transfer: publish the backpack, the pouch readout and the message. */
    private void commitPouch(Native950MoneyPouch.Plan plan, long requested) {
        long before = Native950MoneyPouch.total(player);
        Native950MoneyPouch.Result result = Native950MoneyPouch.add(player, containers, plan, requested);
        if (result.moved == 0) { reject(result.reason); sendInventory(); return; }
        transactions++;
        observeInventory(); // the coin stack shrank or emptied; this republishes the backpack
        publishMoneyPouch(); // the counter under the backpack, and the Hero Summary field
        channel.write(Native950Packets.gameMessage(0, Native950MoneyPouch.addedMessage(result.moved)));
        if (result.left > 0)
            channel.write(Native950Packets.gameMessage(0, Native950MoneyPouch.cappedMessage(result.left)));
        System.out.println("[Valthyron952] Money pouch add item=" + plan.itemId + " amount=" + result.moved
                + " slot=" + plan.slot + " total=" + before + "->" + Native950MoneyPouch.total(player));
    }

    /** The pouch prompt's own liveness gate: the backpack surface, the anchor stack and the tile. */
    private boolean pouchQuantityAvailable() {
        return pouchPlan != null && pouchAvailable() && !player.hasWalkSteps()
                && player.getTileHash() == pouchPromptTile
                && player.getInventory().items.get(pouchPlan.slot) == pouchPlan.source;
    }

    // ---- the always-visible pouch counter and the pouch icon's own menu ------------------------

    /**
     * Arm the pouch icon and publish the counter once, at login.
     *
     * <p>The icon is {@link Native950MoneyPouchUi}'s actor on the backpack strip 1473:9; the cache
     * authors no option mask there, so without this IF_SETEVENTS the client renders it and never
     * submits a click. The counter is container 623, which the strip redraws from.
     */
    private void moneyPouchBootstrap() {
        // The same guard Native950InventionUi.sync uses for the other actor on this component.
        if (com.rs.cache.Cache.STORE == null || !com.rs.cache.Cache.isFlatReadOnly()) return;
        if (!Native950MoneyPouchUi.verifyCacheBindings()) return;
        for (Native950Packets.Packet packet : Native950MoneyPouchUi.armPackets()) channel.write(packet);
        publishMoneyPouch();
    }

    /** Publish the counter whenever the total has moved, from any source. */
    private void observeMoneyPouch() {
        if (displayedMoneyPouch != Native950MoneyPouch.total(player)) publishMoneyPouch();
    }

    /**
     * Send the money-pouch container. Every readout the cache binds to container 623 redraws from
     * it: the backpack strip 1473:9, the Loadout strip 1474:12, the Hero Summary field 1446:22, the
     * bank's 517:18 and 1920:10. The Hero Summary's own IF_SETTEXT is kept as well - this adds a
     * second, cache-native path to it rather than replacing the one that already works.
     */
    private void publishMoneyPouch() {
        long previous = displayedMoneyPouch;
        displayedMoneyPouch = Native950MoneyPouch.total(player);
        channel.write(Native950MoneyPouchUi.counterPacket(displayedMoneyPouch));
        // COINS64: the wiki's coloured gain/loss figure on the pouch icon - client script 20907 draws
        // "+amount" in the amount's own stack colour or "-amount" in red. Not at login (nothing changed yet).
        if (previous >= 0 && previous != displayedMoneyPouch)
            channel.write(Native950MoneyPouchUi.figurePacket(displayedMoneyPouch - previous));
        quests.refreshMoneyPouch();
    }

    /**
     * The pouch icon's menu: Price Checker (op 1), Examine Money Pouch (op 2) and Withdraw Money
     * Pouch (op 3), exactly the three the cache's DB row 1015 authors and the wiki lists.
     */
    private boolean moneyPouchIcon(Native950Actions.InterfaceAction action) {
        if (!Native950MoneyPouchUi.isPouchIcon(action)) return false;
        switch (action.option()) {
            case Native950MoneyPouchUi.OP_EXAMINE:
                channel.write(Native950Packets.gameMessage(0,
                        Native950MoneyPouchUi.examineMessage(Native950MoneyPouch.total(player))));
                return true;
            case Native950MoneyPouchUi.OP_WITHDRAW:
                beginPouchWithdraw();
                return true;
            case Native950MoneyPouchUi.OP_PRICE_CHECKER:
                Native950PriceChecker.open(player);
                return true;
            default:
                rejectedActions++;
                return true;
        }
    }

    /**
     * "Withdraw money pouch" opens the quantity prompt. The wiki documents exactly one withdraw
     * option and no Withdraw-All: "opens a dialogue box that allows the player to enter the amount
     * of money they wish to withdraw", and "there is no 'Withdraw All' option ... it is however
     * possible to try to withdraw a larger number than what is in the pouch, and this way all coins
     * are withdrawn" - which is what the cap in
     * {@link Native950MoneyPouch#withdraw} does.
     */
    private void beginPouchWithdraw() {
        if (!pouchAvailable() || quantityInput.active()) { rejectedActions++; return; }
        long total = Native950MoneyPouch.total(player);
        if (total < 1) { reject("Your money pouch is empty."); return; }
        if (Native950MoneyPouch.backpackRoom(player, containers) <= 0) {
            reject("Your backpack is too full to take any coins out of your money pouch."); return;
        }
        cancelDialogue(); // one modal input at a time, exactly as beginBankQuantity does
        if (!quantityInput.beginPouchWithdraw(bankEpoch, total, containers.inventorySnapshot())) {
            rejectedActions++; return;
        }
        pouchPromptTile = player.getTileHash();
        showQuantityPrompt();
    }

    /** The "Withdraw money pouch" reply, over the same COUNT_DIALOGUE transport as the bank's. */
    private void pouchWithdrawQuantity(Native950Actions.CountDialogueAction action) {
        if (!pouchWithdrawAvailable()) { cancelQuantity(); rejectedActions++; sendInventory(); return; }
        Native950QuantityInput.Accepted accepted = quantityInput.consume(action.count(), bankEpoch,
                containers.inventorySnapshot(),
                (slot, amount) -> Math.min(amount, Native950MoneyPouch.backpackRoom(player, containers)));
        cancelQuantity();
        if (accepted == null || accepted.itemId != Native950MoneyPouch.COINS) {
            rejectedActions++; sendInventory(); return;
        }
        // `requested` is what the player asked for, capped only by the pouch: the withdraw
        // transaction applies the backpack's own limit and reports the remainder itself, so the
        // capped `amount` would hide every partial move.
        commitPouchWithdraw(accepted.requested);
    }

    /** One committed withdrawal: publish the backpack, the counter and the message. */
    private void commitPouchWithdraw(long requested) {
        long before = Native950MoneyPouch.total(player);
        Native950MoneyPouch.Result result = Native950MoneyPouch.withdraw(player, containers, requested);
        if (result.moved == 0) { reject(result.reason); sendInventory(); return; }
        transactions++;
        observeInventory(); // the coins arrived in the backpack; this republishes it
        publishMoneyPouch();
        channel.write(Native950Packets.gameMessage(0, Native950MoneyPouch.withdrawnMessage(result.moved)));
        if (result.moved < requested && result.left > 0)
            channel.write(Native950Packets.gameMessage(0, Native950MoneyPouch.partialWithdrawMessage(result.left)));
        System.out.println("[Valthyron952] Money pouch withdraw amount=" + result.moved
                + " total=" + before + "->" + Native950MoneyPouch.total(player));
    }

    /** The withdraw prompt's liveness gate. It owns no backpack slot, so the tile and the surface. */
    private boolean pouchWithdrawAvailable() {
        return quantityInput.kind() == Native950QuantityInput.Kind.POUCH_WITHDRAW && pouchAvailable()
                && !player.hasWalkSteps() && player.getTileHash() == pouchPromptTile
                && Native950MoneyPouch.total(player) > 0;
    }

    /**
     * The client's modal close has no component payload. The bank is the only
     * native modal currently supported, so retire its recipe and its 910
     * bookkeeping together. In particular, a retained 910 bank entry would make
     * syncBankState() reopen the bank on this same tick.
     */
    private void groundItem(Native950Actions.GroundItemAction action) {
        pendingGroundItem=null;
        // Option 4 is the cache's ground "Light" on a log ([null,null,take,Light,null]); 3 stays Take.
        pendingGroundLight=action.option()==4 && Native950Firemaking.isSupportedLog(action.itemId());
        pendingGroundHunter=(Native950HunterTraps.isGroundLay(action.itemId(),action.option())||Native950DgHunter.ground(action.itemId(),action.option()));
        if((action.option()!=3 && !pendingGroundLight && !pendingGroundHunter) || groundItems==null || !groundItems.canTake(player,action.itemId(),action.x(),action.y())) {
            reject("That ground item is not available");return;
        }
        WorldTile tile=new WorldTile(action.x(),action.y(),player.getPlane());
        com.rs.game.item.floor.FloorItem item=null;
        for(com.rs.game.item.floor.FloorItem candidate:World.getRegion(tile.getRegionId()).getGroundItemsSafe()) {
            if(candidate.isNative950() && candidate.getId()==action.itemId() && candidate.getTile().matches(tile)
                    && Native950GroundItemsView.visibleTo(player,candidate)){item=candidate;break;}
        }
        if(item==null || !Native950GroundItemsView.visibleTo(player,item) || content.items.get(item.getId())==null) {
            reject("That ground item is no longer available");return;
        }
        walking();player.setRouteEvent(null);player.getActionManager().forceStop();
        // A world spawn on a table, crate or drawers cannot be stood on: route to the nearest reachable tile
        // and accept it one step away, or from any tile touching the scenery it stands on, with no wall
        // between (Native950GroundPickup.reaches). Ordinary floor keeps the exact-tile rule.
        boolean adjacent=Native950GroundPickup.adjacentOnly(tile);
        int count=RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER,player.getX(),player.getY(),player.getPlane(),player.getSize(),
                new com.rs.game.route.strategy.FixedTileStrategy(tile.getX(),tile.getY()),adjacent);
        if(count<0 || (RouteFinder.lastIsAlternative() && !adjacent)){reject("You cannot reach that item");return;}
        int[] xs=RouteFinder.getLastPathBufferX(),ys=RouteFinder.getLastPathBufferY();
        if(RouteFinder.lastIsAlternative() && !Native950GroundPickup.reaches(count>0?xs[0]:player.getX(),count>0?ys[0]:player.getY(),player.getPlane(),tile)){reject("You cannot reach that item");return;}
        for(int step=count-1;step>=0;step--) {
            int remaining=128-player.getWalkSteps().size();
            if(remaining<=0 || !player.addWalkSteps(xs[step],ys[step],remaining,true))break;
        }
        pendingGroundItem=item;groundTicks=0;
    }

    /**
     * QUESTS100: runs the quest modules' afterMovement once per tick when this player's tile changed since the
     * last observation (a walk step, a run, a teleport or a stair move), with the tile observed before it.
     */
    private void questMovement() {
        int x=player.getX(),y=player.getY(),plane=player.getPlane();
        if(questTilePlane<0){questTileX=x;questTileY=y;questTilePlane=plane;return;}
        if(x==questTileX&&y==questTileY&&plane==questTilePlane)return;
        int fromX=questTileX,fromY=questTileY,fromPlane=questTilePlane;
        questTileX=x;questTileY=y;questTilePlane=plane;
        Native950QuestHooks.afterMovement(player,fromX,fromY,fromPlane);
        Native950BossHooks.afterMovement(player,fromX,fromY,fromPlane); // BOSSES C0 H2: boss area enter/leave
    }

    private void processGroundPickup() {
        if(pendingGroundItem==null)return;
        if(!router.playerMayAct() || player.isLocked() || Native950QuestScene.active(player) || player.getNextWorldTile()!=null || ++groundTicks>100) { // QUESTS100: a scene drops a Take clicked before it began
            pendingGroundItem=null;return;
        }
        if(player.hasWalkSteps())return;
        com.rs.game.item.floor.FloorItem item=pendingGroundItem;pendingGroundItem=null;
        if(pendingGroundLight) {
            pendingGroundLight=false;
            com.rs.game.player.actions.firemaking.defs.Log log=com.rs.game.player.actions.firemaking.defs.Log.forId(item.getId());
            if(log==null||!player.getActionManager().setAction(new com.rs.game.player.actions.firemaking.Firemaking(log,item)))
                reject("You cannot light those logs here");
            return;
        }
        if(pendingGroundHunter) {
            pendingGroundHunter=false;
            if(!(Native950DgHunter.tier(item.getId())>=0?Native950DgHunter.layGround(player,item):Native950HunterTraps.layGround(player,item)))reject("You cannot lay that trap here");
            observeInventory();return;
        }
        if(areaLoot.offer(item))return; // QUICKWINS: two or more takeable items in the 15x15 grid open the loot window
        Native950Containers.Result result=Native950GroundPickup.take(player,containers,item);
        if(result.moved==0){reject(result.reason);return;}
        transactions++;sendInventory();
        System.out.println("[Valthyron952] Ground Take player="+player.getIndex()+" item="+item.getId()+" amount="+result.moved);
    }

    private void closeModal() {
        if (Native950PriceChecker.closeModal(player)) { if (Native950PriceChecker.consumeInventoryRefresh(player)) sendInventory(); return; }
        if (Native950WealthEvaluator.closeModal(player)) return;
        if (Native950LeaguesUi.closeModal(player)) return;
        if (Native950ArcCurrencyPouch.closeModal(player)) return;
        if (adminUi.closeModal()) return;
        areaLoot.close();
        if(Native950AbilityPresets.closeModal(player))return;
        if(Native950HousingCommunityUi.closeModal(player))return;
        if(Native950HousingUi.closeModal(player))return;
        if (grandExchange.closeModal()) return;
        if (trade != null && trade.closeModal()) return;
        if (Native950Grouping.closeModal(player)) return;
        if (notesUi.closeModal()) return;
        if (Native950Beasts.closeOverlay(player)) return;
        if (Native950PortUi.closeModal(player)) return; // BIG8 ports
        if (Native950BankHooks.closeModal(player)) return; // BIG8P2 bankui: deposit box, Bank PIN screens
        if (Native950DivinationConversionUi.closeModal(player)) return;
        if (Native950FarmingPlantPowerUi.closeModal(player)) return;
        if (Native950DivinationOutfitTeleports.closeModal(player)) return;
        if (Native950DivinationMemorialUi.closeModal(player)) return;
        if (Native950AgilitySerenity.closeModal(player)) return;
        if(Native950PofAdvertisementUi.closeModal(player))return;
        if(Native950PofMarketUi.closeModal(player))return;
        if (Native950SmithingWorkshopUi.closeModal(player)) return;
        if (Native950AgilityArenaShop.closeModal(player)) return;
        if (Native950ConstructionRepairUi.closeModal(player)) return;
        if (Native950ConstructionRewardShop.closeModal(player)) return;
        if (Native950DgRewardsUi.closeModal(player)) return;
        if(Native950ArchaeologyGuildShop.closeModal(player))return;
        if (Native950SafecrackingShop.closeModal(player)) return;
        if (Native950HunterYaktwee.closeModal(player)) return;
        if (Native950LeprechaunUi.closeModal(player)) return;
        if (Native950FarmingGardenUi.closeModal(player)) return;
        if (Native950HunterMarkShop.closeModal(player)) return;
        if (Native950DgJournalsUi.closeModal(player)) return;
        if (Native950InventionScreens.closeModal(player)) return; // BIG8P2 invention
        if (Native950DgPartyUi.closeModal(player)) return; // BIG8P2 dungeoneering: the party screens (947/938/949/1049)
        if (Native950HerbicideUi.closeModal(player)) return;
        if (Native950HerbloreBagUi.closeModal(player)) return;
        if (Native950PofUi.closeModal(player)) return; // BIG8P2 pof: Animal Info (interface 90)
        if (Native950KingdomUi.closeModal(player)) return; // NPCSPAWNS3 kingdom: interface 391
        if (socialUi.closeModal()) return;
        if (quickPrayers.closeEditor()) return;
        Native950ChargePack.cancel(player);
        if (Native950MaterialTransfer.closeModal(player)) return;
        if (Native950ArchaeologyStorageUi.closeModal(player)) return;
        if (Native950ArchaeologyUi.closeModal(player)) return; // BIG8P2 archaeology: CLOSE_MODAL for the retail windows
        Native950QuestCompletion.closeModal(player);
        Native950Makeover.closeModal(player);
        Native950Clothing.closeModal(player);
        if (Native950Hairdresser.closeModal(player)) return;
        Native950XpLamps.closeModal(player);
        Native950SystemsUi.closeModal(player);
        pendingGroundItem=null;
        cancelConversations();
        settings.close(); lodestones.close(); skillGuide.close(); toolbeltUi.close(); forgeUi.close(); metalBank.close();
        worldMap.close();
        // The shop's and the exit menu's X both arrive here. Native950ShopUi and Native950ExitUi
        // tell the player's X apart from the CloseModalAction the client sends while an open is
        // still settling (the reason the shop's first unconditional hook, d5a7500, tore new shops
        // down, and why the exit menu opened and closed at once until it got the same grace) by
        // how long the screen has been up.
        shopUi.closeModal();
        exitUi.closeModal();
        boolean approachingBank = pendingBank != null || pendingNpcOption != 0
                || (!bankOpen && activeBank != null);
        pendingBank = null;
        pendingObjectOption = 0;
        pendingNpcOption = 0;
        pendingTicks = 0;
        if (approachingBank) {
            player.resetWalkSteps();
            player.setRouteEvent(null);
        }
        closeBank();
        // Player.closeInterfaces() may be guarded by closeInterfaceLocked. That
        // guard cannot undo a close already performed by the native client.
        if (player.getInterfaceManager() != null)
            player.getInterfaceManager().unregisterNativeOpen(Native950ActionRouter.BANK_INTERFACE);
        displayedBank = null;
    }

    void afterMovement() {
        Native950Nexus.tick(player);
        Native950GraceOfTheElves.tick(player);
        Native950CrystalTrees.tick();
        Native950SkillPortals.tick(player);
        Native950WarsRetreat.tick(player);
        Native950LuckPotions.tick(player);
        Native950Achievements.tick(player);
        Native950FaceLock.tick(player); // a feature's face-entity lock ends when the player moves away
        Native950FletchingFenmoor.tick(player); // SKILLS15 fletching: Fenmoor totem forms from the saved progress, once per session
        skillGuide.tick();
        Native950SystemsUi.tick(player);
        Native950ClassicHud.tick(player);
        exchangeFavourites.tick();grandExchange.tick();itemSets.tick();forgeUi.tick();metalBank.tick();Native950ArchaeologyStorageUi.tick(player);Native950MaterialTransfer.tick(player);
        Native950HerbicideUi.tick(player);
        Native950OreBoxTooltip.tick(player);
        Native950WoodcuttingBoxTooltip.tick(player);
        Native950CraftingGemTooltip.tick(player);
        Native950HerbloreBagUi.tick(player);
        Native950ArchaeologyCompassUi.tick(player);
        Native950ArchaeologyUi.tick(player); // BIG8P2 archaeology: window state + once-per-session vars
        if(Native950SkillingPets.deliverPending(player)&&bankOpen)sendBank();
        Native950Runespan.tick(player); // Runespan: runes carried out of the Runespan by any route become points
        Native950EmptyThroneRoom.tick(player);
        Native950DivinationHall.tick(player); // SKILLS11 divination: recollection butterfly blessing
        Native950PortArea.tick(player); // BIG8 ports: port HUD, ship arrivals
        Native950AgilitySkills11.tick(player); // SKILLS11 agility: Agility Pyramid stone/pyramid block floor triggers
        Native950BankHooks.tick(player); // BIG8P2 bankui: deposit box / PIN screen reach, PIN heartbeat
        Native950HousingConfirmUi.tick(player);
        Native950FarmingBinUi.tick(player);
        Native950HarmonyPillars.tick(player);
        Native950Prifddinas.tick(player);
        Native950DivinationConversionUi.tick(player);
        Native950FarmingPlantPowerUi.tick(player);
        Native950DivinationOutfitTeleports.tick(player);
        Native950PofAdvertisementUi.tick(player);
        Native950PofMarketUi.tick(player);
        Native950SmithingWorkshopUi.tick(player);
        Native950SmithingWorkshopEffects.tick(player);
        Native950AgilityArenaShop.tick(player);
        Native950ConstructionRepairUi.tick(player);
        Native950ConstructionRewardShop.tick(player);
        Native950DgRewardsUi.tick(player);
        Native950ArchaeologyGuildShop.tick(player);
        Native950SafecrackingShop.tick(player);
        Native950HunterYaktwee.tick(player);
        Native950LeprechaunUi.tick(player);
        Native950FarmingGardenUi.tick(player);
        Native950HunterMarkShop.tick(player);
        Native950HunterBigGameBuffs.tick(player);
        Native950DgJournalsUi.tick(player);
        Native950TriskelionUi.tick(player);
        Native950InventionScreens.tick(player); // BIG8P2 invention: retail Invention screens
        observeInventory();
        questMovement(); // QUESTS100: the quest afterMovement hook
        processSkillApproach();
        processNpcSkillApproach();
        processGroundPickup();
        if (!router.playerMayAct() || player.isLocked()) cancelConversations();
        // The pouch prompt is a backpack surface, not a bank one: it must not be cancelled for
        // having no bank open, and it must be cancelled when the player walks away from it.
        if (quantityInput.active() && (quantityInput.kind() == Native950QuantityInput.Kind.POUCH
                ? !pouchQuantityAvailable()
                : quantityInput.kind() == Native950QuantityInput.Kind.POUCH_WITHDRAW
                ? !pouchWithdrawAvailable() : !bankAvailable())) cancelQuantity();
        observeMoneyPouch();
        Native950CurrencyPouch.observe(player); // CURRENCYPOUCH
        Native950CraftingPerks.pulse(player);
        Native950DivinationChronicles.tick(player);
        Native950ConstructionPortableSawmillUi.tick(player);
        Native950ProteanConversion.tick(player);
        Native950ProteanBoosts.tick(player);
        Native950WoodcuttingScrimshaw.tick(player);
        Native950DivinationSkills15.tick(player); // SKILLS15 divination: Divination scrimshaw activation time
        Native950Safecracking.tick(player);
        destroyPrompt.tick(); // Walking away from the confirmation destroys nothing.
        if ((dialogues.isOpen() || Native950DyeMakersDialogue.inputActive(player)) && !dialogueNpcAvailable()) cancelDialogue();
        // A 910 RouteEvent the dispatch could not finish inline (player not yet in
        // reach by the object strategy) completes here on a later tick.
        if (player.getRouteEvent() != null && !player.hasWalkSteps()) {
            // Round 6: a legacy body that throws refuses this one action instead of closing the session.
            Native950ActionRouter.Outcome deferred = router.processDeferredRouteEvent();
            if (!deferred.accepted) reject(deferred.reason);
        }
        syncBankState();
        if ((pendingNpcOption != 0 || pendingBank != null) && Native950QuestScene.active(player)) { pendingNpcOption = 0; pendingBank = null; player.resetWalkSteps(); return; } // QUESTS100: a scene drops a banker/booth/chest approach clicked before it began
        if (pendingNpcOption != 0) {
            if (++pendingTicks > 100) {
                pendingNpcOption = 0; player.resetWalkSteps(); reject("Banker approach timed out"); return;
            }
            if (!player.getWalkSteps().isEmpty()) return;
            int option = pendingNpcOption;
            pendingNpcOption = 0;
            if (!validNpc() || !canReachNpc()) { reject("Cannot reach that banker"); return; }
            NPC npc = npcView.banker();
            if (option == content.banker.talkOption) {
                Native950ActionRouter.Outcome outcome = router.npcTalk(npc);
                if (!outcome.accepted) { cancelDialogue(); reject(outcome.reason); return; }
                dialogueNpc = npc;
            } else if (option == content.banker.collectOption) {
                Native950ActionRouter.Outcome outcome = router.npcCollect(npc);
                if (!outcome.accepted) { reject(outcome.reason); return; }
                grandExchange.openCollection(() -> validNpc() && canReachNpc());
            } else {
                activeNpcBank = true; activeBank = null;
                Native950ActionRouter.Outcome outcome = router.npcBank(npc);
                if (!outcome.accepted) { activeNpcBank = false; reject(outcome.reason); return; }
                bankOpened("banker " + npc.getIndex());
            }
            return;
        }
        if (pendingBank == null) return;
        if (++pendingTicks > 100) { pendingBank = null; player.resetWalkSteps(); reject("Bank approach timed out"); return; }
        if (!player.getWalkSteps().isEmpty()) return;
        WorldObject target = pendingBank;
        int option = pendingObjectOption;
        pendingBank = null;
        if (option != 2 && validBank(target) && Native950PofBankUi.service(player, target, option) != null) { boothService(target, option); return; } // BIG8P2 arc: a bank chest's Collect / Load Last Preset from
        if (!validBank(target) && Native950PofBankUi.service(player, target, option) != null) { boothService(target, option); return; } // r7 reach
        // Fort / ordinary chests whose Use/Open maps through Bankers share the booth open path (native bankOpened).
        if (Native950PofBankUi.service(player, target, option) != null && (validBooth(target) || Native950ConstructionFortAmenities.isBankChest(player, target))) {
            boothService(target, option); return;
        }
        if (!validBank(target) || !canReachNow(target)) { reject("Cannot reach that bank chest"); return; }
        activeBank = target; activeNpcBank = false;
        if (Native950Pof.isBankChest(player, target)) { player.getBank().openBank(); syncBankState(); return; } // BIG8P2 pof: the multi-loc has no legacy name to open by
        if (Native950ConstructionFortAmenities.isBankChest(player, target)) {
            try { player.getBank().openBank(); }
            catch (RuntimeException failure) { activeBank = null; reject("The bank could not open: " + failure.getClass().getSimpleName()); return; }
            if (router.bankInterfaceOpen()) bankOpened("fort chest " + target.getId() + " at " + target.getX() + "," + target.getY());
            else { activeBank = null; reject("The 910 bank did not open (see the facade drop log)"); }
            return;
        } // SKILLS11P2 construction: fort bank chests
        Native950ActionRouter.Outcome outcome = router.object(target, option, false);
        if (!outcome.accepted) { activeBank = null; reject(outcome.reason); return; }
        if (router.bankInterfaceOpen()) bankOpened("chest " + target.getX() + "," + target.getY());
        else if (player.getRouteEvent() == null) { activeBank = null; reject("The 910 bank did not open (see the facade drop log)"); }
        // else: the 910 RouteEvent is still walking; syncBankState() reports the open later.
    }

    /**
     * Mirrors the 910 InterfaceManager's bank state into the native UI: an open
     * performed by a deferred RouteEvent sends the verified open recipe, a close
     * performed by 910 code (stopAll from another action) sends the close recipe.
     */
    private void syncBankState() {
        boolean open910 = router.bankInterfaceOpen();
        if (!bankOpen && open910) bankOpened(activeNpcBank ? "banker (deferred)" : "chest (deferred)");
        else if (bankOpen && !open910) closeBank();
    }

    private void bankOpened(String source) {
        if (Native950BankHooks.pinGate(player)) return; // BIG8P2 bankui: the Bank PIN is entered before the bank opens
        cancelSkill();
        cancelConversations();
        bankEpoch++;
        worldMap.close();
        settings.close(); lodestones.close(); skillGuide.close(); toolbeltUi.close(); forgeUi.close(); metalBank.close(); exitUi.close();
        bankOpen = true;
        Native950TutorialIsland.bankOpened(player);
        compactBank();
        Native950BankTabs.forgetSent(player); // QUICKWINS: bank tabs resend every size/view varbit on open
        sendInventory(); sendBank();
        for (Native950Packets.Packet packet : content.bank.open) channel.write(packet);
        for (Native950Packets.Packet packet : Native950BankTabs.openEvents()) channel.write(packet);
        // The opening recipe and onLoad initialise the client to All items. Restore
        // the saved tab after mounting; otherwise client and server disagree on reopen.
        Native950BankTabs.forgetSent(player);
        Native950BankTabs.normalize(player);
        for (Native950Packets.Packet packet : Native950BankTabs.varbits(player)) channel.write(packet);
        syncBankPreferences();
        bankPresets.open();
        bankExtras.open(); // bankui: ops 8/9, worn view, destinations, auto tab switching
        if(bankAchievement!=null)bankAchievement.opened(activeNpcBank?activeBankNpc:null,activeNpcBank?null:activeBank,bankAvailable());
        System.out.println("[Valthyron952] Bank opened from " + source + " for player " + player.getIndex()
                + " through Bank.openBank()");
    }

    private void cancelSkill() {
        Native950Firemaking.cancelPending(player);
        pendingSkillObject = null; pendingSkillNpc = null; pendingItemOnObject = null; pendingItemOnNpc = null; questBypassNpc = null; if(pendingSeiryuFeather!=null)pendingSeiryuFeather.retire();pendingSeiryuFeather=null;if(pendingFishingRelease!=null)pendingFishingRelease.retire();pendingFishingRelease=null;if(pendingLeprechaunUse!=null)pendingLeprechaunUse.retire();pendingLeprechaunUse = null;
        player.getActionManager().forceStop();
    }

    private boolean skillOption(WorldObject object, int option) {
        if (object == null || option < 1 || option > 5) return false;
        if(Native950Triskelion.handles(object,option))return true;
        if(Native950CrystalTrees.handles(object,option))return true;
        if(Native950SkillPortals.handles(player,object,option))return true;
        if(Native950Prifddinas.handlesObject(object,option))return true;
        if(Native950HarmonyPillars.handles(object,option))return true;
        if(Native950TutorialIsland.handlesObject(player,object,option)||Native950TutorialIslandLessons.handlesObject(player,object,option))return true;
        if(Native950Housing.accepts(player,object,option))return true;
        if(Native950DeathsOffice.acceptsExit(player,object,option))return true; // r5/officeexit: the office's own doorways.
        if(Native950DeathsOffice.acceptsCollectionLog(player,object,option))return true; // tier1: the office's Boss collection log.
        if(Native950Clues.acceptsObject(player,object,option))return true;
        if(Native950Canoes.accepts(player,object,option))return true;
        if(Native950BlastFurnace.accepts(player,object,option))return true; // SKILLS11 smithing: Blast Furnace
        if(Native950RestlessGhost.accepts(player,object,option))return true;
        if(Native950DruidicRitual.accepts(player,object,option))return true;
        if(Native950SlayerMogres.accepts(player,object,option))return true; // SKILLS11P2 slayer: ominous fishing spots
        if(Native950WitchsPotion.accepts(player,object,option))return true;
        if(Native950GoblinDiplomacy.accepts(player,object,option))return true;
        if(Native950VampyreSlayer.accepts(player,object,option))return true;
        if(Native950QuestHooks.acceptsObject(player,object,option))return true; // QUESTS100: quest modules (dispatched first in processSkillApproach)
        if(Native950ChristmasVillage.acceptsObject(player,object,option))return true; // Christmas Village portal / postbox / bank chest
        if(Native950BossHooks.acceptsObject(player,object,option))return true; // BOSSES C0 H3: boss modules, after the quest modules, before every generic owner
        if(Native950AchievementLodestones.accepts(player,object,option))return true;
        if(Native950MagicBooks.acceptsObject(player,object,option))return true; // SKILLS11 magic: Jaldraocht and Astral altars switch spellbooks
        if(Native950FairyRings.accepts(player,object,option))return true;
        if(Native950KingBlackDragon.acceptsObject(player,object,option))return true; // BOSSES KBD: the three lair artefacts
        if(Native950WildernessLevers.acceptsObject(player,object,option))return true; // Edgeville lever -> Mage Arena bank ledge
        if(Native950WildernessWebs.acceptsObject(player,object,option))return true; // Wilderness spider webs (Slash)
        if(Native950WorldNav.accepts(player,object,option))return true; // r6/worldnav: stiles, tunnel, Wilderness wall, spirit trees, pickables
        if(Native950PortArea.acceptsObject(player,object,option))return true; // BIG8 ports: port portals, exit portal, workshop stations
        if(Native950InventionGuild.acceptsObject(player,object,option))return true; // BIG8P2 invention: guild door/exit, noticeboard, machines, parts bin
        if(Native950WarsRetreat.acceptsObject(player,object,option))return true; // War's Retreat hub
        if(Native950QuestIngredients.accepts(player,object,option))return true;
        if(Native950FarmingExtras.handles(object,option))return true;
        if(Native950Pof.acceptsObject(player,object,option))return true; // BIG8 pof: player-owned farm pens, troughs, muck, totems
        if(Native950BankHooks.acceptsObject(object,option))return true; // BIG8P2 bankui: deposit boxes (Deposit / Deposit-All)
        if(Native950WarriorsGuild.handlesObject(object,option))return true;
        if(Native950CraftingGuild.handlesObject(object,option))return true; // Crafting wiki pass: guild doors, Crafting 40
        if(Native950CooksGuild.handlesObject(object,option))return true; // Cooks' Guild door: Cooking 32 and a chef's hat
        if(Native950Signposts.accepts(object,option))return true; // r7 reach: signpost direction arms
        if(Native950LeaguesGlobal.bench(object,option))return true; // leagues: Sit on Falador park benches (Tiffy Time)
        if(Native950WaterFilling.accepts(object,option))return true;
        if(Native950FiremakingBeacons.accepts(player,object,option))return true; // SKILLS15 firemaking: All Fired Up beacons (Add-logs / Light)
        if(Native950Farming.isPatch(object))return Native950Farming.accepts(player,object,option);
        String[] options = Native950SmithingWorkshopEffects.definition(object).options;
        if (options == null || option > options.length) return false;
        String name = options[option - 1];
        return Native950Woodcutting.accepts(player,object,option)
                || ("Use".equalsIgnoreCase(name) && Native950Firemaking.isFireObject(object))
                || Native950FiremakingCatalog.addsLogs(object,option)
                || Native950Mining.accepts(object,option)
                || (Native950Cooking.isCookOption(name) && Native950Cooking.isCookingObject(object))
                || Native950Churning.accepts(object,option)
                || ("Smelt".equalsIgnoreCase(name) && Native950Smelting.isFurnace(object))
                || Native950Tailoring.accepts(object,option) // Crafting wiki pass: pattern/drafting tables, dummy, display, repairs
                || Native950PortableCrafter.accepts(object,option) // Crafting wiki pass: portable crafter
                || Native950HerbloreBoosts.handlesObject(object,option) // SKILLS11 herblore: portable well
                || Native950MetalBankObjects.accepts(object,option)
                || Native950PortableFletcher.accepts(object,option)
                || Native950FletchingProjects.handles(object,option)
                || Native950FletchingFenmoor.handles(object,option) // SKILLS15 fletching: Fenmoor totem hotspots + deposit pile
                || Native950Crafting.accepts(object,option) || Native950Smithing.accepts(object,option)
                || Native950PigSummoning.accepts(player,object,option) || Native950Summoning.accepts(object,option)
                || Native950Runecrafting.handles(object,option)
                || Native950EmptyThroneRoom.accepts(object,option)
                || Native950DivinationLocations.accepts(object,option)
                || (Native950Divination.isRift(object) && option>=1 && option<=5)
                || Native950DivinationHall.handlesObject(object,option) // SKILLS11 divination: Hall of Memories pools, jar depot, unstable rift, plinths
                || Native950Thieving.isStall(object,option)
                || Native950ThievingChests.accepts(player,object,option) || Native950ThievingDoors.accepts(object,option)
                || Native950ThievingSafes.accepts(object,option) || Native950Safecracking.accepts(object,option)
                || Native950Agility.handles(object,option)
                || Native950Construction.handles(object,option) || Native950Sawmill.handles(object,option) || Native950Invention.accepts(object,option)
                || Native950Archaeology.accepts(object,option) || Native950Prayer.accepts(player,object,option)
                || Native950PrayerCleansing.handles(object,option) // SKILLS11 prayer: cleansing crystals
                || Native950Ectofuntus.handles(object,option) || Native950Dungeoneering.handlesObject(object,option)
                || Native950HunterTraps.handles(object,option)
                || Native950Necromancy.accepts(object,option)
                // Ordinary doors, gates, staircases and ladders. Claimed last so that any skill
                // owning the same object and option above keeps priority (thieving doors, agility
                // obstacles and the dungeoneering doors all reach their own handlers first).
                || Native950BrimhavenDungeon.accepts(object,option)
                || Native950BrimhavenVines.accepts(object,option)
                || Native950ObjectNavigation.accepts(object,option);
    }

    private void processSkillApproach() {
        WorldObject object = pendingSkillObject;
        if (object == null) return;
        if (!router.playerMayAct() || player.isLocked() || Native950QuestScene.active(player) || player.getNextWorldTile() != null // QUESTS100: a scene drops an object approach (and item-on-object) clicked before it began
                || player.getPlane() != object.getPlane() || ++skillApproachTicks > 100
                || findObject(object.getId(), object.getX(), object.getY()) != object) {
            pendingSkillObject = null; pendingItemOnObject = null; player.resetWalkSteps(); return;
        }
        // The final movement has left the server queue but has not yet reached the
        // client. Mining and other stationary sequences can block its interpolation.
        // Keep the approach pending until that movement has been published, matching
        // the original 910 RouteEvent (which ran before, rather than after, movement).
        if (player.hasWalkSteps() || player.getNextWalkDirection() != -1 || player.hasTeleported()) return;
        pendingSkillObject = null;
        Native950Actions.ItemOnObjectAction itemUse = pendingItemOnObject;
        pendingItemOnObject = null;
        if (itemUse != null) {
            if (!(pendingSkillEntry!=null?pendingSkillEntry.matches(player):Native950Triskelion.handles(object,1)?Native950Triskelion.beside(player,object):canReachNow(object))) reject("You cannot reach that object"); // QUESTS10 waterfall-quest: a quest's item-use stand tile (approachItem)
            else completeItemOnObject(object,itemUse);
            return;
        }
        if (!skillOption(object, pendingSkillOption) || (pendingSkillEntry!=null ? !pendingSkillEntry.matches(player) : !canReachNow(object))) {
            reject("You cannot reach that resource"); return;
        }
        Native950AchievementEarthAltar.Claim earthKey=Native950AchievementEarthAltar.earth(object)?Native950AchievementEarthAltar.key(player,object,-1,-1):null;
        boolean permitted;
        switch (pendingSkillOption) {
            case 1: permitted=player.getControlerManager().processObjectClick1(object); break;
            case 2: permitted=player.getControlerManager().processObjectClick2(object); break;
            case 3: permitted=player.getControlerManager().processObjectClick3(object); break;
            case 4: permitted=player.getControlerManager().processObjectClick4(object); break;
            case 5: permitted=player.getControlerManager().processObjectClick5(object); break;
            default: permitted=false;
        }
        if (!permitted) return;
        if(Native950AchievementEarthAltar.earth(object)&&(earthKey==null||!earthKey.current()||!earthKey.from.matches(player)))return;
        if(Native950Triskelion.handles(object,pendingSkillOption)){Native950Triskelion.object(player,object);return;}
        if(Native950CrystalTrees.handles(object,pendingSkillOption)){Native950CrystalTrees.look(player,object);return;}
        if(Native950FiremakingBeacons.accepts(player,object,pendingSkillOption)){Native950FiremakingBeacons.option(player,object,pendingSkillOption);observeInventory();return;} // SKILLS15 firemaking: All Fired Up beacons
        if(Native950SkillPortals.handles(player,object,pendingSkillOption)){Native950SkillPortals.object(player,object,pendingSkillOption);return;}
        if(Native950Prifddinas.handlesObject(object,pendingSkillOption)){Native950Prifddinas.object(player,object);return;}
        if(Native950HarmonyPillars.handles(object,pendingSkillOption)){Native950HarmonyPillars.interact(player,object,pendingSkillOption);return;}
        if(Native950TutorialIsland.handlesObject(player,object,pendingSkillOption)){Native950TutorialIsland.object(player,object,pendingSkillOption);return;}
        if(Native950TutorialIslandLessons.handlesObject(player,object,pendingSkillOption)){Native950TutorialIslandLessons.object(player,object,pendingSkillOption);return;}
        if(Native950Housing.accepts(player,object,pendingSkillOption)){Native950Housing.object(player,object,pendingSkillOption);return;}
        if(Native950DeathsOffice.acceptsExit(player,object,pendingSkillOption)){ // r5/officeexit
            String refusal=Native950DeathsOffice.useExit(player,object);
            if(refusal!=null)reject(refusal);
        }
        else if(Native950DeathsOffice.acceptsCollectionLog(player,object,pendingSkillOption)){ // tier1: open the boss browser from the office log
            skillGuide.navigation().openBossCollection();
        }
        // QUESTS100: quest modules dispatch ahead of every generic owner (Necromancy, Clues, Canoes, FairyRings, WorldNav, ObjectNavigation),
        // so the owner whose claim and approach tile were chosen is the one that runs (ROUTERS P1-11). A pre-foundation quest's object stays with its own line below.
        else if(Native950QuestHooks.acceptsObject(player,object,pendingSkillOption))Native950QuestHooks.useObject(player,object,pendingSkillOption);
        else if(Native950ChristmasVillage.acceptsObject(player,object,pendingSkillOption))Native950ChristmasVillage.useObject(player,object,pendingSkillOption);
        else if(Native950BossHooks.acceptsObject(player,object,pendingSkillOption))Native950BossHooks.useObject(player,object,pendingSkillOption); // BOSSES C0 H4
        else if(Native950AchievementLodestones.accepts(player,object,pendingSkillOption))Native950AchievementLodestones.use(player,object,pendingSkillOption);
        else if(Native950DivinationHall.handlesObject(object,pendingSkillOption))Native950DivinationHall.object(player,object,pendingSkillOption); // SKILLS11 divination
        else if(Native950MagicBooks.acceptsObject(player,object,pendingSkillOption))Native950MagicBooks.useObject(player,object,pendingSkillOption); // SKILLS11 magic: spellbook altars
        else if(Native950Necromancy.accepts(object,pendingSkillOption))Native950Necromancy.object(player,object,pendingSkillOption,productionMenu);
        else if(Native950Clues.acceptsObject(player,object,pendingSkillOption))Native950Clues.useObject(player,object,pendingSkillOption);
        else if(Native950Canoes.accepts(player,object,pendingSkillOption))Native950Canoes.use(player,object,pendingSkillOption);
        else if(Native950PortableFletcher.accepts(object,pendingSkillOption))Native950PortableFletcher.interact(player,object,pendingSkillOption);
        else if(Native950FletchingProjects.handles(object,pendingSkillOption))Native950FletchingProjects.interact(player,object,pendingSkillOption);
        else if(Native950FletchingFenmoor.handles(object,pendingSkillOption))Native950FletchingFenmoor.interact(player,object,pendingSkillOption); // SKILLS15 fletching: Fenmoor Totems
        else if(Native950BlastFurnace.accepts(player,object,pendingSkillOption))Native950BlastFurnace.use(player,object,pendingSkillOption); // SKILLS11 smithing: Blast Furnace
        else if(Native950FairyRings.accepts(player,object,pendingSkillOption))Native950FairyRings.use(player,object,pendingSkillOption);
        else if(Native950KingBlackDragon.acceptsObject(player,object,pendingSkillOption)){String refusal=Native950KingBlackDragon.useObject(player,object,pendingSkillOption);if(refusal!=null)reject(refusal);} // BOSSES KBD
        else if(Native950WildernessLevers.acceptsObject(player,object,pendingSkillOption)){String refusal=Native950WildernessLevers.useObject(player,object,pendingSkillOption);if(refusal!=null)reject(refusal);}
        else if(Native950WildernessWebs.acceptsObject(player,object,pendingSkillOption)){String refusal=Native950WildernessWebs.useObject(player,object,pendingSkillOption);if(refusal!=null)reject(refusal);}
        else if(Native950WorldNav.accepts(player,object,pendingSkillOption)){String refusal=Native950WorldNav.use(player,object,pendingSkillOption);if(refusal!=null)reject(refusal);} // r6/worldnav
        else if(Native950PortArea.acceptsObject(player,object,pendingSkillOption))Native950PortArea.useObject(player,object,pendingSkillOption); // BIG8 ports
        else if(Native950InventionGuild.acceptsObject(player,object,pendingSkillOption))Native950InventionGuild.useObject(player,object,pendingSkillOption); // BIG8P2 invention
        else if(Native950WarsRetreat.acceptsObject(player,object,pendingSkillOption))Native950WarsRetreat.useObject(player,object,pendingSkillOption); // War's Retreat hub
        else if(Native950RestlessGhost.accepts(player,object,pendingSkillOption))Native950RestlessGhost.useObject(player,object,pendingSkillOption);
        else if(Native950DruidicRitual.accepts(player,object,pendingSkillOption))Native950DruidicRitual.useObject(player,object,pendingSkillOption);
        else if(Native950SlayerMogres.accepts(player,object,pendingSkillOption)){Native950SlayerMogres.useObject(player,object,pendingSkillOption);observeInventory();} // SKILLS11P2 slayer
        else if(Native950WitchsPotion.accepts(player,object,pendingSkillOption))Native950WitchsPotion.useObject(player,object,pendingSkillOption);
        else if(Native950GoblinDiplomacy.accepts(player,object,pendingSkillOption))Native950GoblinDiplomacy.useObject(player,object,pendingSkillOption);
        else if(Native950VampyreSlayer.accepts(player,object,pendingSkillOption))Native950VampyreSlayer.useObject(player,object,pendingSkillOption);
        else if(Native950WarriorsGuild.handlesObject(object,pendingSkillOption))Native950WarriorsGuild.useObject(player,object,pendingSkillOption);
        else if(Native950CraftingGuild.handlesObject(object,pendingSkillOption))Native950CraftingGuild.useObject(player,object,pendingSkillOption);
        else if(Native950CooksGuild.handlesObject(object,pendingSkillOption))Native950CooksGuild.useObject(player,object,pendingSkillOption);
        else if(Native950Signposts.accepts(object,pendingSkillOption))Native950Signposts.read(player,object,pendingSkillOption); // r7 reach
        else if(Native950WaterFilling.accepts(object,pendingSkillOption))productionMenu.openChoices("Fill with water",Native950WaterFilling.choices(player,object,-1));
        else if(Native950FarmingExtras.handles(object,pendingSkillOption))Native950FarmingExtras.use(player,object,pendingSkillOption);
        else if(Native950Pof.acceptsObject(player,object,pendingSkillOption)){Native950Pof.useObject(player,object,pendingSkillOption);observeInventory();} // BIG8 pof
        else if(Native950BankHooks.acceptsObject(object,pendingSkillOption)){Native950BankHooks.useObject(player,object,pendingSkillOption);observeInventory();} // BIG8P2 bankui: deposit boxes
        else if(Native950Farming.isPatch(object))Native950Farming.handle(player,object,pendingSkillOption);
        else if(Native950Construction.handles(object,pendingSkillOption))Native950HousingUi.openConstruction(player,object);
        else if(Native950Sawmill.handles(object,pendingSkillOption))productionMenu.openChoices("Process materials",Native950Sawmill.choices(player,object));
        else if(Native950PrayerCleansing.handles(object,pendingSkillOption))Native950PrayerCleansing.start(player,object); // SKILLS11 prayer
        else if(Native950PrayerChapel.handles(player,object,pendingSkillOption))Native950PrayerChapel.use(player,object,pendingSkillOption); // SKILLS11P2 prayer: fort chapel offer bones/ashes, swap, burners
        else if(Native950LeaguesGlobal.bench(object,pendingSkillOption))Native950LeaguesGlobal.sitBench(player,object);
        else if(Native950Prayer.accepts(player,object,pendingSkillOption)){
            if(Native950Prayer.isRechargeOption(player,object,pendingSkillOption))Native950Prayer.recharge(player,object);
            else productionMenu.openChoices("Offer at altar",Native950Prayer.choices(player,object));
        }
        else if(Native950Ectofuntus.handles(object,pendingSkillOption)){
            if(Native950Ectofuntus.isEctofuntus(object))productionMenu.openChoices("Worship the Ectofuntus",Native950Ectofuntus.worshipChoices(player,object));
            else if(Native950Ectofuntus.isHopper(object)||(Native950Ectofuntus.isGrinder(object)&&pendingSkillOption==1))productionMenu.openChoices("Grind bones",Native950Ectofuntus.grindChoices(player,object));
            else Native950Ectofuntus.handle(player,object,pendingSkillOption);
        }
        else if(Native950Invention.accepts(object,pendingSkillOption)){
            if("Discover".equals(object.getDefinitions().options[pendingSkillOption-1]))Native950InventionDiscoveryUi.open(player,object);
            else Native950InventionManufactureUi.open(player,object);
        }
        else if(Native950Archaeology.accepts(object,pendingSkillOption)){
            String archaeologyOption=Native950ArchaeologyRelics.isMonolith(object)
                    ?Native950ArchaeologyRelics.optionLabel(object,pendingSkillOption)
                    :object.getDefinitions().options[pendingSkillOption-1];
            if(Native950ArchaeologyHooks.object(player,object,archaeologyOption,productionMenu)){} // BIG8 archaeology: monolith, research notes
            else if("Survey".equals(archaeologyOption))Native950Archaeology.survey(player,object);
            else if(Native950Archaeology.isExcavation(object)||Native950Archaeology.isCache(object))Native950Archaeology.start(player,object);
            else if(Native950Archaeology.isDonationBin(object))Native950Archaeology.donate(player,object,"Donate all".equals(archaeologyOption));
            else if(Native950Archaeology.isStorage(object)&&("Store".equals(archaeologyOption)||"Inspect".equals(archaeologyOption)||(archaeologyOption==null&&object.getId()==115422)))Native950MaterialTransfer.open(player,object);
            else if("Store".equals(archaeologyOption)||"Deposit all".equals(archaeologyOption))Native950Archaeology.storeMaterials(player,object);
            else productionMenu.openChoices("Archaeology workbench",Native950Archaeology.choices(player,object));
        }
        else if(Native950HunterTraps.handles(object,pendingSkillOption))Native950HunterTraps.interact(player,object,pendingSkillOption);
        else if(Native950Dungeoneering.handlesObject(object,pendingSkillOption))Native950Dungeoneering.object(player,object,pendingSkillOption);
        else if (Native950AgilityCodices.handlesObject(object,pendingSkillOption)) Native950AgilityCodices.interact(player,object,pendingSkillOption,productionMenu);
        else if (Native950Agility.handles(object,pendingSkillOption)) Native950Agility.start(player,object,pendingSkillEntry);
        else if (Native950Woodcutting.accepts(player, object, pendingSkillOption)) Native950Woodcutting.objectOption(player, object, pendingSkillOption);
        else if (Native950Mining.isRock(object)) Native950Mining.objectOption(player, object, pendingSkillOption);
        else if (Native950MetalBankObjects.accepts(object,pendingSkillOption)) {
            Native950MetalBankObjects.use(player,object,pendingSkillOption); observeInventory();
        }
        else if (Native950Smelting.isFurnace(object)) {
            java.util.List<Native950ProductionMenu.Choice> choices = new java.util.ArrayList<>();
            for (Native950Production.Recipe recipe : Native950Smelting.recipes(player,object))
                choices.add(new Native950ProductionMenu.Choice(Native950Production.name(recipe.produced()[0].getId())
                        + " (level " + recipe.level + ")", recipe, (int quantity) -> Native950Smelting.start(player,object,recipe,quantity)));
            choices.addAll(Native950Crafting.choices(player,object));
            choices.add(Native950Prifddinas.corruptedChoice(player,object));
            choices.addAll(Native950Necromancy.barChoices(player,object));
            forgeUi.open(choices,true,object);
        } else if (Native950Smithing.accepts(object,pendingSkillOption)) {
            // Forge "Heat" reheats the live project; "Smith" resumes an unfinished one; anything else opens the interface.
            if (Native950Smithing.isHeatOption(object,pendingSkillOption)) Native950Smithing.reheat(player,object);
            else if (!Native950Smithing.isSmithOption(object,pendingSkillOption) || !Native950Smithing.resumeProject(player,object))
                forgeUi.open(Native950Smithing.choices(player,object),false,object);
        } else if (Native950Tailoring.accepts(object,pendingSkillOption)) {
            Native950Tailoring.use(player,object,pendingSkillOption,productionMenu);
        } else if (Native950HerbloreBoosts.handlesObject(object,pendingSkillOption)) { // SKILLS11 herblore: portable well
            Native950HerbloreBoosts.object(player,object,pendingSkillOption,productionMenu); observeInventory();
        } else if (Native950PortableCrafter.accepts(object,pendingSkillOption)) {
            java.util.List<Native950ProductionMenu.Choice> portable=Native950PortableCrafter.choices(player,object,pendingSkillOption);
            if(!portable.isEmpty())productionMenu.openChoices("Portable crafter",portable);
        } else if (Native950Crafting.accepts(object,pendingSkillOption)) {
            productionMenu.openChoices("Choose what to craft",Native950Crafting.choices(player,object));
        } else if (Native950PigSummoning.accepts(player,object,pendingSkillOption)) {
            productionMenu.openChoices("Craft pig pouch",Native950PigSummoning.choices(player,object));
        } else if (Native950Summoning.accepts(object,pendingSkillOption)) {
            if(Native950Summoning.isRenewOption(object,pendingSkillOption))Native950Summoning.renewPoints(player,object);
            else productionMenu.openChoices("Choose a charm",Native950Summoning.choices(player,object,productionMenu));
        } else if (Native950Runecrafting.handles(object,pendingSkillOption)) {
            if(Native950AchievementEarthAltar.earth(object))Native950RunecraftingTravel.enterCaptured(player,object,earthKey);else Native950Runecrafting.start(player,object,pendingSkillOption); observeInventory();
        } else if (Native950EmptyThroneRoom.accepts(object,pendingSkillOption)) {
            Native950EmptyThroneRoom.use(player,object);observeInventory();
        } else if (Native950DivinationLocations.accepts(object,pendingSkillOption)) {
            Native950DivinationLocations.start(player,object);
        } else if (Native950Divination.isRift(object)) {
            if(pendingSkillOption==2) Native950DivinationConversionUi.open(player,object);
            else if(pendingSkillOption==3) Native950DivinationSkills15.empowerOption(player,object); // SKILLS15 divination: Transcript:Energy rift Empower confirmation
            else if(pendingSkillOption==4) Native950Divination.checkPower(player,object);
            else if(pendingSkillOption==5) Native950Divination.progress(player,object);
            else if(!Native950DivinationProteans.request(player,object)) Native950Divination.startConvert(player,object,pendingSkillOption);
        } else if (Native950Thieving.isStall(object,pendingSkillOption)) {
            Native950Thieving.startStall(player,object,pendingSkillOption);
        } else if (Native950Churning.isChurn(object)) {
            productionMenu.openChoices("Churn dairy",Native950Churning.choices(player,object));
        } else if (Native950FiremakingCatalog.addsLogs(object,pendingSkillOption)) {
            Native950Bonfire.addLogs(player,object,productionMenu); // Permanent bonfire "Add logs to".
        } else if (Native950ThievingChests.accepts(player,object,pendingSkillOption)) {
            Native950ThievingChests.start(player,object);
        } else if (Native950ThievingDoors.accepts(object,pendingSkillOption)) {
            Native950ThievingDoors.start(player,object,pendingSkillOption);
        } else if (Native950Safecracking.accepts(object,pendingSkillOption)) {
            Native950Safecracking.start(player,object,pendingSkillOption);
        } else if (Native950ThievingSafes.accepts(object,pendingSkillOption)) {
            Native950ThievingSafes.start(player,object,pendingSkillOption);
        } else if (Native950Cooking.isCookingObject(object)) {
            if (Native950Firemaking.isFireObject(object) && !Native950Cooking.available(player,object).isEmpty()) {
                if (!Native950FiremakingFireUse.open(player,object,() -> openCooking(object),() -> { if(Native950Woodcutting.current(object)&&canReachNow(object)) Native950Bonfire.addLogs(player,object,productionMenu); })) productionMenu.openChoices("Use fire",java.util.Arrays.asList( // SKILLS15 firemaking: retail 1179 chooser (Cook / Add to bonfire); this chat menu only if the cache cards are absent
                        new Native950ProductionMenu.Choice("Cook food", () -> openCooking(object)),
                        new Native950ProductionMenu.Choice("Add to bonfire", () -> { // SKILLS15 firemaking: wiki Fire wording
                            if(Native950Woodcutting.current(object)&&canReachNow(object))
                                Native950Bonfire.addLogs(player,object,productionMenu);
                        })));
            } else if (Native950Firemaking.isFireObject(object)) Native950Bonfire.addLogs(player,object,productionMenu);
            else openCooking(object);
        } else if(Native950QuestIngredients.accepts(player,object,pendingSkillOption)) {
            Native950QuestIngredients.use(player,object,pendingSkillOption);
        } else if (Native950BrimhavenDungeon.accepts(object,pendingSkillOption)) {
            String refusal = Native950BrimhavenDungeon.enter(player, object);
            if (refusal != null) reject(refusal);
        } else if (Native950BrimhavenVines.accepts(object,pendingSkillOption)) {
            String refusal = Native950BrimhavenVines.chop(player, object);
            if (refusal != null) reject(refusal);
        } else if (Native950ObjectNavigation.accepts(object,pendingSkillOption)) {
            String refusal = Native950ObjectNavigation.use(player,object,pendingSkillOption);
            if (refusal != null) reject(refusal);
        } else Native950Bonfire.addLogs(player,object,productionMenu);
    }

    private void openCooking(WorldObject object) {
        if(Native950ProductionProteans.requestProtein(player,object,-1))return;
        // Cook's Assistant grants "Permission to use the Cook-o-matic 25"; it is the only gated station.
        if(!Native950CooksAssistant.mayUseStation(player,object)){reject(Native950CooksAssistant.STATION_REFUSAL);return;}
        productionMenu.openChoices("Choose food to cook",Native950Cooking.choices(player,object));
    }

    private boolean npcSkill(NPC npc,int option) {
        if(Native950Prifddinas.handlesNpc(npc,option))return true;
        return Native950AncientEffigies.handlesNpc(player,npc,option)||Native950TutorialIsland.handlesNpc(npc,option)||Native950TutorialIslandLessons.handlesNpc(player,npc,option)||Native950InventionTutorial.handlesNpc(npc,option)||Native950Runespan.handlesNpc(npc,option) // Runespan: creatures, floating essence, wizards and the two point shops
                || Native950Pof.handlesNpc(npc,option) // BIG8 pof: farm NPCs, pen animals, buyers
                || Native950FletchingFenmoor.handlesNpc(npc,option) // SKILLS15 fletching: Mossteeth
                || Native950KingdomUi.handlesNpc(npc,option) // NPCSPAWNS3 kingdom: Advisor Ghrim's Talk to / Collect / Manage (3120)
                || Native950AnachroniaCamp.handlesNpc(npc,option) // Giles: base camp tutorial, then Manage base camp
                || Native950ChristmasVillage.handlesNpc(npc,option) // Christmas Village hub NPCs (Native950ChristmasEvents)
                || Native950WarsRetreat.acceptsNpc(player,npc,option) // War's Retreat: War + Clan representative
                || Native950HousingCommunityUi.handlesNpc(npc,option) || Native950HousingTutorial.handlesNpc(npc,option) || Native950GrandExchangeUi.handles(npc,option) || Native950Clues.handlesNpc(player,npc,option) || Native950MediumClues.handlesNpc(player,npc,option) || Native950HardClues.handlesNpc(player,npc,option) || Native950MasterClues.handlesNpc(player,npc,option) || Native950PlankSeller.handles(npc,option) || Native950HerbloreSkills11.handlesNpc(npc,option) /* SKILLS11 herblore: decanting */ || Native950Fishing.isFishingSpot(npc,option) || Native950Fishing.handlesOtto(npc,option) || Native950Thieving.isPickpocket(npc,option)
                || Native950ThievingBlackjack.accepts(npc,option) || Native950Divination.isChronicleNpc(npc,option)
                || Native950Familiars.handlesNpc(npc,option) || Native950SummoningShop.handles(npc,option) || Native950Divination.isHarvestable(npc,option) || Native950Hunter.isCatchable(npc,option) || Native950Slayer.handles(npc,option) || Native950Dungeoneering.handlesNpc(npc,option)
                || Native950Ectofuntus.isGhostDisciple(npc,option) || Native950RunecraftingGuild.handlesNpc(npc,option) || Native950RunecraftingPouches.isRepairer(npc,option) || Native950RunecraftingAbyssMage.handles(npc,option) || Native950Gliders.handles(npc,option) || Native950PortArea.handlesNpc(npc,option) // BIG8 ports: port staff
                || Native950CraftingFourthPass.isTanner(npc,option) || Native950CraftingWikiPass.isJalarast(npc,option) || Native950FireSpirit.handles(npc,option)
                || Native950Necromancy.handlesNpc(npc,option) || Native950AgilityCourses.handlesLightCreature(npc,option)
                || Native950DivinationHall.handlesNpc(npc,option) // SKILLS11 divination: Hall of Memories memories, fragments, Archivist
                || Native950AgilitySkills11.handlesNpc(npc,option) // SKILLS11 agility: Agility Trainer, gnome trainer, Gunnjorn, Simon Templeton
                || Native950FiremakingShop.handles(npc,option) // Firemaking cape and Ignatius's Hot Deals
                || Native950RoguesDen.handles(npc,option) // Rogues' Den: Martin Thwait's Lost and Found
                || Native950SmithingWorkshop.handlesNpc(npc,option) // SKILLS11P2 smithing: Egil's Artisans' Workshop rewards
                || Native950PrayerHefinShop.handles(npc,option) // SKILLS11P2 prayer: Hefin monks' cleansing crystals
                || Native950ArchaeologyHooks.handlesNpc(npc,option) // BIG8 archaeology: collectors, Reiniger, Ezreal
                || Native950CooksAssistant.handlesNpc(npc,option) || Native950DeathLedger.handles(npc,option) || Native950Gravestones.handles(npc,option) || Native950GravestoneShop.handles(npc,option)
                || Native950EmptyThroneRoom.npc(npc,option)
                || Native950DivinationChronicleOffering.handles(npc,option) || Native950SafecrackingGuild.handles(npc,option) || Native950SafecrackingShop.handles(npc,option) || Native950HunterMarkShop.handles(npc,option) || Native950Shops.handles(npc,option) || Native950Makeover.handles(npc,option) || Native950Clothing.handles(npc,option) || Native950Hairdresser.handles(npc,option) || Native950Leprechaun.handles(npc,option) || Native950FarmingSpiritTrees.handles(npc,option) || Native950FarmingGardeners.handles(npc,option) || Native950FarmingGarden.handles(npc,option)
                || Native950SheepShearer.handlesNpc(npc,option) || Native950WitchsPotion.handlesNpc(npc,option) || Native950RestlessGhost.handlesNpc(npc,option) || Native950DruidicRitual.handlesNpc(npc,option) || Native950GoblinDiplomacy.handlesNpc(npc,option) || Native950VampyreSlayer.handlesNpc(npc,option) || Native950DyeMakers.handlesNpc(npc,option) || Native950Tutorial.handles(npc,option) || Native950Transports.handles(npc,option) || Native950IngredientGuides.handles(npc,option) || Native950ItemSets.handles(npc,option) || Native950WarriorsGuild.handles(npc,option)
                || (questBypassNpc!=npc&&Native950QuestHooks.handlesNpc(player,npc,option)) // QUESTS100: every quest module (player-aware claim; shared NPCs get one chooser).
                || (questBypassNpc!=npc&&Native950BossHooks.handlesNpc(player,npc,option)) // BOSSES C0 H5: boss modules (non-Attack options)
                || (questBypassNpc!=npc&&Native950DialogueClaims.handles(npc,option)) // r6 dialogue: GE clerks/Tutor and deny-listed legacy Talk-to branches. QUESTS100: a transcript owner is the chooser's ordinary entry, never a shadowed owner.
                || placedBanker(npc,option) || Native950NpcAnswers.handles(npc,option) // r7 reach: every banker's ops; answers for owner-less ops
                || Native950AchievementFaladorEasy.handlesNpc(npc,option)
                || Native950BrimhavenDungeon.handles(npc,option)
                || (questBypassNpc!=npc&&Native950Transcripts.handles(npc,option)); // TOP50 #6: last, and only for unported-id NPCs the router would otherwise refuse (QUESTS100: as above).
    }

    /**
     * QUESTS100: the router's own owner of this NPC option that the quest branch would shadow (a clue step, the
     * Necromancy NPCs...), as a one-time re-dispatch past the quest modules through this same approach (reach,
     * controller gate, owner); null when no other owner claims it now. The transcript owners (DialogueClaims'
     * Talk-to and the unported-id transcripts) are not counted: the chooser's ordinary entry already plays the
     * NPC's transcript, and a module with no topic still owns such an NPC's whole conversation.
     */
    private Runnable questShadowed(NPC npc,int option) {
        NPC was=questBypassNpc;questBypassNpc=npc;boolean owned;
        try{owned=npcSkill(npc,option);}finally{questBypassNpc=was;}
        if(!owned)return null;
        return()->{questBypassNpc=npc;pendingItemOnNpc=null;pendingSkillNpc=npc;npcSkillOption=option;npcSkillApproachTicks=0;};
    }

    /** r7 reach: a banker's option other than the development banker's (which keeps its own M2b path). */
    private boolean placedBanker(NPC npc,int option) {
        return (npcView==null||npcView.banker()!=npc)&&Native950Bankers.handles(npc,option);
    }

    /**
     * r7 reach: where the player may stand for this NPC option. Services (talk, trade, bank, the Grand
     * Exchange desk...) are used across a booth or counter as in RuneScape; a skill target (fishing
     * spot, pickpocket, hunter catch, divination) still needs the 910 contact rule.
     */
    private com.rs.game.route.RouteStrategy npcRoute(NPC npc,int option) {
        boolean skillTarget=Native950Fishing.isFishingSpot(npc,option)||Native950Thieving.isPickpocket(npc,option)
                ||Native950ThievingBlackjack.accepts(npc,option)||Native950Hunter.isCatchable(npc,option)
                ||Native950Divination.isHarvestable(npc,option)||Native950Divination.isChronicleNpc(npc,option)
                ||Native950DivinationHall.contactTarget(npc,option); // SKILLS11 divination
        if(Native950DivinationSkills15.dowserReach(player,npc,option))return new com.rs.game.route.strategy.FixedTileStrategy(player.getX(),player.getY()); // SKILLS15 divination: memory dowser harvests from 7 squares
        if(!skillTarget&&Native950QuestHooks.reachesNpc(player,npc,option))return new com.rs.game.route.strategy.FixedTileStrategy(player.getX(),player.getY()); // QUESTS10 waterfall-quest: a quest NPC used from its approach range (Hudon across the river)
        return skillTarget?new EntityStrategy(npc):Native950NpcReach.strategy(npc);
    }

    /** Follow an ordinary moving target, but never start an animation on the last movement frame. */
    private void processNpcSkillApproach() {
        NPC npc = pendingSkillNpc;
        if(npc==null)return;
        if(!router.playerMayAct() || player.isLocked() || Native950QuestScene.active(player) || player.getNextWorldTile()!=null || ++npcSkillApproachTicks>100 // QUESTS100: a scene drops an NPC approach (and item-on-NPC) clicked before it began
                || npcView==null || !npcView.canInteract(player,npc.getIndex())
                || World.getNPCs().get(npc.getIndex())!=npc || npc.hasFinished() || npc.isDead() || npc.isCantInteract()
                || (pendingItemOnNpc==null?!npcSkill(npc,npcSkillOption):!(pendingSeiryuFeather!=null&&pendingSeiryuFeather.npc==npc&&pendingSeiryuFeather.current()||pendingFishingRelease!=null&&pendingFishingRelease.npc==npc&&pendingFishingRelease.current()||pendingLeprechaunUse!=null&&pendingLeprechaunUse.npc==npc&&pendingLeprechaunUse.current()||Native950NedRope.acceptsWool(npc,pendingItemOnNpc.sourceItemId())||Native950QuestHooks.acceptsItemOnNpc(player,npc,pendingItemOnNpc.sourceItemId())||Native950BossHooks.acceptsItemOnNpc(player,npc,pendingItemOnNpc.sourceItemId())||Native950SlayerFinishingBlows.acceptsItem(player,npc,pendingItemOnNpc.sourceItemId())))) { // SKILLS11P2 slayer: finishing items // QUESTS100: a walked item-on-NPC keeps its own claim (BOSSES C0 H6: or a boss module's)
            pendingSkillNpc=null;pendingItemOnNpc=null;questBypassNpc=null;if(pendingSeiryuFeather!=null)pendingSeiryuFeather.retire();pendingSeiryuFeather=null;if(pendingFishingRelease!=null)pendingFishingRelease.retire();pendingFishingRelease=null;if(pendingLeprechaunUse!=null)pendingLeprechaunUse.retire();pendingLeprechaunUse=null;player.resetWalkSteps();return;
        }
        if(player.hasWalkSteps() || player.getNextWalkDirection()!=-1 || player.hasTeleported())return;
        int count=RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER,player.getX(),player.getY(),player.getPlane(),
                player.getSize(),pendingFishingRelease!=null?new EntityStrategy(npc):pendingItemOnNpc!=null?Native950NpcReach.strategy(npc):npcRoute(npc,npcSkillOption),false); // r7 reach; QUESTS100: item-on-NPC across a counter like every service option
        if(count<0 || RouteFinder.lastIsAlternative()) {
            pendingSkillNpc=null;pendingItemOnNpc=null;questBypassNpc=null;if(pendingSeiryuFeather!=null)pendingSeiryuFeather.retire();pendingSeiryuFeather=null;if(pendingFishingRelease!=null)pendingFishingRelease.retire();pendingFishingRelease=null;if(pendingLeprechaunUse!=null)pendingLeprechaunUse.retire();pendingLeprechaunUse=null;reject("You cannot reach that NPC");return;
        }
        if(count>0) {
            int[] xs=RouteFinder.getLastPathBufferX(),ys=RouteFinder.getLastPathBufferY();
            for(int step=count-1;step>=0;step--){
                int remaining=128-player.getWalkSteps().size();
                if(remaining<=0||!player.addWalkSteps(xs[step],ys[step],remaining,true))break;
            }
            return;
        }
        pendingSkillNpc=null;
        boolean questBypass=questBypassNpc==npc;questBypassNpc=null; // QUESTS100: consumed by this one dispatch
        if(pendingItemOnNpc!=null){Native950Actions.ItemOnNpcAction use=pendingItemOnNpc;pendingItemOnNpc=null;completeItemOnNpc(npc,use);return;} // QUESTS100
        if(Native950AncientEffigies.handlesNpc(player,npc,npcSkillOption)){if(permittedNpcOption(npc,npcSkillOption)){dialogueNpc=npc;Native950AncientEffigies.talk(player,npc);}return;}
        if(Native950Runespan.handlesNpc(npc,npcSkillOption)){dialogueNpc=npc;Native950Runespan.interactNpc(player,npc,npcSkillOption);if(!dialogues.isOpen())dialogueNpc=null;observeInventory();return;} // Runespan
        if(Native950KingdomUi.handlesNpc(npc,npcSkillOption)){dialogueNpc=npc;Native950KingdomUi.interactNpc(player,npc,npcSkillOption);if(!dialogues.isOpen())dialogueNpc=null;observeInventory();return;} // NPCSPAWNS3 kingdom: Managing Miscellania
        if(Native950AnachroniaCamp.handlesNpc(npc,npcSkillOption)){dialogueNpc=npc;Native950AnachroniaCamp.interact(player,npc,npcSkillOption);if(!dialogues.isOpen())dialogueNpc=null;return;} // Giles base camp tutorial
        if(Native950ChristmasVillage.handlesNpc(npc,npcSkillOption)){dialogueNpc=npc;Native950ChristmasVillage.interactNpc(player,npc,npcSkillOption);if(!dialogues.isOpen())dialogueNpc=null;return;} // Christmas Village hub
        if(Native950WarsRetreat.acceptsNpc(player,npc,npcSkillOption)){dialogueNpc=npc;Native950WarsRetreat.useNpc(player,npc,npcSkillOption);if(!dialogues.isOpen())dialogueNpc=null;observeInventory();return;} // War's Retreat
        if(Native950FletchingFenmoor.handlesNpc(npc,npcSkillOption)){dialogueNpc=npc;Native950FletchingFenmoor.interactNpc(player,npc,npcSkillOption);observeInventory();return;} // SKILLS15 fletching: Mossteeth
        if(Native950Pof.handlesNpc(npc,npcSkillOption)){dialogueNpc=npc;Native950Pof.interactNpc(player,npc,npcSkillOption);if(!dialogues.isOpen() || (npc.getId()==Native950PofData.PREZLEEK_MULTI && Native950PofState.of(player).tutorial==Native950PofTutorial.SOLD_JACK))dialogueNpc=null;observeInventory();return;} // BIG8 pof
        if(Native950TutorialIsland.handlesNpc(npc,npcSkillOption)){if(permittedNpcOption(npc,npcSkillOption)){dialogueNpc=npc;Native950TutorialIsland.interact(player,npc);}return;}
        if(Native950TutorialIslandLessons.handlesNpc(player,npc,npcSkillOption)){if(permittedNpcOption(npc,npcSkillOption))Native950TutorialIslandLessons.npc(player,npc,npcSkillOption);return;}
        if(Native950InventionTutorial.handlesNpc(npc,npcSkillOption)){if(permittedNpcOption(npc,npcSkillOption)){dialogueNpc=npc;Native950InventionTutorial.interact(player,npc,npcSkillOption);if(!dialogues.isOpen())dialogueNpc=null;observeInventory();}return;}
        if(Native950HousingCommunityUi.handlesNpc(npc,npcSkillOption)){if(permittedNpcOption(npc,npcSkillOption))Native950HousingCommunityUi.interact(player,npc,npcSkillOption);return;}
        if(Native950HousingTutorial.handlesNpc(npc,npcSkillOption)){if(permittedNpcOption(npc,npcSkillOption)){dialogueNpc=npc;Native950HousingTutorial.interact(player,npc,npcSkillOption);if(!dialogues.isOpen())dialogueNpc=null;}return;}
        if(Native950GrandExchangeUi.handles(npc,npcSkillOption)){
            if(permittedNpcOption(npc,npcSkillOption))grandExchange.open(npc,Native950GrandExchangeUi.pageFor(npc,npcSkillOption));
            return;
        }
        if(placedBanker(npc,npcSkillOption)&&!Native950BossHooks.handlesNpc(player,npc,npcSkillOption)){bankerService(npc,npcSkillOption);return;} // r7 reach
        if(Native950AgilitySkills11.handlesNpc(npc,npcSkillOption)){Native950AgilitySkills11.interactNpc(player,npc,npcSkillOption,productionMenu);return;} // SKILLS11 agility
        if(Native950FiremakingShop.handles(npc,npcSkillOption)){if("Talk to".equalsIgnoreCase(npc.getNative950MenuOption(npcSkillOption)))dialogueNpc=npc;Native950FiremakingShop.interact(player,npc,npcSkillOption);if(!dialogues.isOpen())dialogueNpc=null;return;}
        if(Native950RoguesDen.handles(npc,npcSkillOption)){Native950RoguesDen.interact(player,npc,npcSkillOption);return;}
        if(Native950SmithingWorkshop.handlesNpc(npc,npcSkillOption)){Native950SmithingWorkshop.interactNpc(player,npc,npcSkillOption,productionMenu);return;} // SKILLS11P2 smithing: Egil's rewards
        if(Native950EmptyThroneRoom.npc(npc,npcSkillOption)){if(permittedNpcOption(npc,npcSkillOption))Native950EmptyThroneRoom.talk(player,npc,npcSkillOption);return;}
        if(Native950SafecrackingGuild.handles(npc,npcSkillOption)){dialogueNpc=npc;Native950SafecrackingGuild.interact(player,npc,npcSkillOption);if(!dialogues.isOpen())dialogueNpc=null;return;}
        if(Native950NpcAnswers.handles(npc,npcSkillOption)&&!Native950BossHooks.handlesNpc(player,npc,npcSkillOption)){dialogueNpc=npc;Native950NpcAnswers.interact(player,npc,npcSkillOption);if(!dialogues.isOpen())dialogueNpc=null;return;} // r7 reach
        if(Native950PrayerHefinShop.handles(npc,npcSkillOption)){Native950PrayerHefinShop.interact(player,npc,npcSkillOption);return;} // SKILLS11P2 prayer: Hefin monks' cleansing crystals
        if(Native950Prifddinas.handlesNpc(npc,npcSkillOption)){if(permittedNpcOption(npc,npcSkillOption))Native950Prifddinas.npc(player,npc,npcSkillOption,productionMenu);return;}
        if(Native950MediumClues.handlesNpc(player,npc,npcSkillOption)) {
            dialogueNpc=npc;Native950MediumClues.interactNpc(player,npc,npcSkillOption);if(!dialogues.isOpen())dialogueNpc=null;return;
        }
        if(Native950HardClues.handlesNpc(player,npc,npcSkillOption)) {
            dialogueNpc=npc;Native950HardClues.interactNpc(player,npc,npcSkillOption);if(!dialogues.isOpen())dialogueNpc=null;return;
        }
        if(Native950MasterClues.handlesNpc(player,npc,npcSkillOption)) {
            dialogueNpc=npc;Native950MasterClues.interactNpc(player,npc,npcSkillOption);if(!dialogues.isOpen())dialogueNpc=null;return;
        }
        if(Native950Shops.handles(npc,npcSkillOption)){Native950Shops.interact(player,npc,npcSkillOption);return;}
        if(!questBypass&&Native950QuestHooks.handlesNpc(player,npc,npcSkillOption)){if(permittedNpcOption(npc,npcSkillOption)){dialogueNpc=npc;Native950QuestHooks.interactNpc(player,npc,npcSkillOption,questShadowed(npc,npcSkillOption));if(!dialogues.isOpen())dialogueNpc=null;}return;} // QUESTS100: quest modules, behind the controller gate (options 1-5); the owner they shadow stays reachable from the chooser
        if(!questBypass&&Native950BossHooks.handlesNpc(player,npc,npcSkillOption)){if(permittedNpcOption(npc,npcSkillOption)){dialogueNpc=npc;Native950BossHooks.interactNpc(player,npc,npcSkillOption);if(!dialogues.isOpen())dialogueNpc=null;}return;} // BOSSES C0 H7: boss modules, behind the controller gate (bypassed with the quest modules, as H5's claim)
        if(Native950ArchaeologyHooks.handlesNpc(npc,npcSkillOption)){if(permittedNpcOption(npc,npcSkillOption)){dialogueNpc=npc;Native950ArchaeologyHooks.interactNpc(player,npc,npcSkillOption,productionMenu);if(!dialogues.isOpen())dialogueNpc=null;}return;} // BIG8 archaeology
        if(Native950DialogueClaims.handles(npc,npcSkillOption)){ // r6 dialogue: applies its own per-slot controller gate (Favourites is slot 5).
            dialogueNpc=npc;Native950DialogueClaims.interact(player,npc,npcSkillOption);if(!dialogues.isOpen())dialogueNpc=null;return;
        }
        // Fishing and Pickpocket moved to native slot3; their original controller gate remains Click2.
        if(Native950GoblinDiplomacy.handlesNpc(npc,npcSkillOption)){
            dialogueNpc=npc;Native950GoblinDiplomacy.interactNpc(player,npc,npcSkillOption);if(!dialogues.isOpen())dialogueNpc=null;return;
        }
        if(Native950VampyreSlayer.handlesNpc(npc,npcSkillOption)){
            dialogueNpc=npc;Native950VampyreSlayer.interactNpc(player,npc,npcSkillOption);if(!dialogues.isOpen())dialogueNpc=null;return;
        }
        if(Native950DyeMakers.handlesNpc(npc,npcSkillOption)){
            dialogueNpc=npc;Native950DyeMakers.interactNpc(player,npc,npcSkillOption);if(!dialogues.isOpen()&&!Native950DyeMakersDialogue.inputActive(player))dialogueNpc=null;return;
        }
        if(Native950RestlessGhost.handlesNpc(npc,npcSkillOption)){
            dialogueNpc=npc;Native950RestlessGhost.interactNpc(player,npc,npcSkillOption);if(!dialogues.isOpen())dialogueNpc=null;return;
        }
        if(Native950Clothing.handles(npc,npcSkillOption)) {
            if(!Native950AchievementClothing.approached(player,npc))return;
            final int clothingOption=npcSkillOption;Native950Clothing.interact(player,npc,clothingOption,this::walking,()->permittedNpcOption(npc,clothingOption));return;
        }
        int gate=(Native950Fishing.isFishingSpot(npc,npcSkillOption)||Native950Thieving.isPickpocket(npc,npcSkillOption))&&npcSkillOption==3?2:npcSkillOption;
        boolean permitted;
        switch(gate){
            case 1:permitted=player.getControlerManager().processNPCClick1(npc);break;
            case 2:permitted=player.getControlerManager().processNPCClick2(npc);break;
            case 3:permitted=player.getControlerManager().processNPCClick3(npc);break;
            case 4:permitted=player.getControlerManager().processNPCClick4(npc);break;
            case 5:permitted=player.getControlerManager().processNPCClick5(npc);break; // QUESTS100: option 5 reached nothing below this gate
            default:permitted=false;
        }
        if(!permitted)return;
        // Divination explains its own capacity, level and reach refusals. Appending a
        // generic rejection hides that actionable explanation on the last chat line.
        if(Native950Clues.handlesNpc(player,npc,npcSkillOption)) {
            dialogueNpc=npc;Native950Clues.interactNpc(player,npc,npcSkillOption);if(!dialogues.isOpen())dialogueNpc=null;return;
        }
        if (Native950Necromancy.handlesNpc(npc,npcSkillOption)) {
            Native950Necromancy.interactNpc(player,npc,npcSkillOption,productionMenu);return;
        }
        if (Native950DivinationHall.handlesNpc(npc,npcSkillOption)) { // SKILLS11 divination
            dialogueNpc=npc;Native950DivinationHall.interactNpc(player,npc,npcSkillOption);if(!dialogues.isOpen())dialogueNpc=null;observeInventory();return;
        }
        if (Native950HerbloreSkills11.handlesNpc(npc,npcSkillOption)) { Native950HerbloreSkills11.interactNpc(player,npc,npcSkillOption,productionMenu); observeInventory(); return; } // SKILLS11 herblore: NPC decanting
        if (Native950PlankSeller.handles(npc,npcSkillOption)) {
            productionMenu.openChoices(Native950PlankSeller.title(npc),Native950PlankSeller.choices(player,npc));return;
        }
        if(Native950WitchsPotion.handlesNpc(npc,npcSkillOption)) {
            dialogueNpc=npc;Native950WitchsPotion.interactNpc(player,npc,npcSkillOption);if(!dialogues.isOpen())dialogueNpc=null;return;
        }
        if(Native950SheepShearer.handlesNpc(npc,npcSkillOption)) {
            dialogueNpc=npc;Native950SheepShearer.interactNpc(player,npc,npcSkillOption);if(!dialogues.isOpen())dialogueNpc=null;return;
        }
        if(Native950DruidicRitual.handlesNpc(npc,npcSkillOption)) {
            dialogueNpc=npc;Native950DruidicRitual.interactNpc(player,npc,npcSkillOption);if(!dialogues.isOpen())dialogueNpc=null;return;
        }
        if(Native950Tutorial.handles(npc,npcSkillOption)) {
            dialogueNpc=npc;Native950Tutorial.interact(player,npc,npcSkillOption);if(!dialogues.isOpen())dialogueNpc=null;return;
        }
        if(Native950Transports.handles(npc,npcSkillOption)) {
            dialogueNpc=npc;Native950Transports.interact(player,npc,npcSkillOption);if(!dialogues.isOpen())dialogueNpc=null;return;
        }
        if(Native950WarriorsGuild.handles(npc,npcSkillOption)) {
            dialogueNpc=npc;Native950WarriorsGuild.interact(player,npc,npcSkillOption);return;
        }
        if(Native950ItemSets.handles(npc,npcSkillOption)) {
            grandExchange.open(npc,3);return;
        }
        if(Native950IngredientGuides.handles(npc,npcSkillOption)) {
            dialogueNpc=npc;Native950IngredientGuides.interact(player,npc,npcSkillOption);return;
        }
        if(Native950DivinationChronicleOffering.handles(npc,npcSkillOption)){dialogueNpc=npc;Native950DivinationChronicleOffering.interact(player,npc,npcSkillOption);observeInventory();return;}
        if(Native950SafecrackingShop.handles(npc,npcSkillOption)){dialogueNpc=npc;Native950SafecrackingShop.interact(player,npc,npcSkillOption);return;}
        if(Native950HunterMarkShop.handles(npc,npcSkillOption)){dialogueNpc=npc;Native950HunterMarkShop.interact(player,npc,npcSkillOption);return;}
        if(Native950FarmingGarden.handles(npc,npcSkillOption)) {
            dialogueNpc=npc;Native950FarmingGarden.interact(player,npc,npcSkillOption);return;
        }
        if(Native950FarmingSpiritTrees.handles(npc,npcSkillOption)){dialogueNpc=npc;Native950FarmingSpiritTrees.interact(player,npc,npcSkillOption);return;}
        if(Native950FarmingGardeners.handles(npc,npcSkillOption)) { // Farming wiki pass: gardeners' Pay
            dialogueNpc=npc;Native950FarmingGardeners.interact(player,npc,npcSkillOption);return;
        }
        if(Native950Leprechaun.handles(npc,npcSkillOption)) {
            dialogueNpc=npc;Native950Leprechaun.interact(player,npc,npcSkillOption);return;
        }
        if(Native950Hairdresser.handles(npc,npcSkillOption)) {
            Native950Hairdresser.interact(player,npc,npcSkillOption,skillGuide.navigation(),this::walking);return;
        }
        if(Native950Makeover.handles(npc,npcSkillOption)) {
            Native950Makeover.interact(player,npc,npcSkillOption,this::walking);return;
        }
        if (Native950DeathLedger.handles(npc,npcSkillOption)) {
            dialogueNpc=npc; player.getDialogueManager().startDialogue(Native950DeathDialogue.forOption(npc,npcSkillOption)); return; // r6 vitals: office Death option 4 "Reclaim items"
        }
        if (Native950Gravestones.handles(npc,npcSkillOption)) { // Death: the owner's/others' gravestone marker.
            dialogueNpc=npc;Native950Gravestones.interact(player,npc,npcSkillOption);if(!dialogues.isOpen())dialogueNpc=null;return;
        }
        if (Native950GravestoneShop.handles(npc,npcSkillOption)) { // Death: Father Aereck's "View Gravestones".
            dialogueNpc=npc;Native950GravestoneShop.interact(player,npc,npcSkillOption);if(!dialogues.isOpen())dialogueNpc=null;return;
        }
        if (Native950CooksAssistant.handlesNpc(npc,npcSkillOption)) { // Quest: Cook's Assistant.
            dialogueNpc=npc;Native950CooksAssistant.interact(player,npc,npcSkillOption);
            if(!dialogues.isOpen())dialogueNpc=null;
            return;
        }
        if (Native950AgilityCourses.handlesLightCreature(npc,npcSkillOption)) { // Agility: Hefin obstacle 6.
            if(!Native950AgilityCourses.mergeLightCreature(player,npc,npcSkillOption))reject("You cannot merge with the light creature right now");
            return;
        }
        if (Native950FireSpirit.handles(npc,npcSkillOption)) { // Firemaking: bonfire fire spirit.
            Native950FireSpirit.collect(player,npc,npcSkillOption);return;
        }
        if (Native950Familiars.handlesNpc(npc,npcSkillOption)) {
            dialogueNpc=npc;Native950Familiars.interact(player,npc,npcSkillOption);return;
        }
        if (Native950SummoningShop.handles(npc,npcSkillOption)) {
            productionMenu.openChoices("Summoning supplies",Native950SummoningShop.choices(player,npc,npcSkillOption));return;
        }
        if (Native950Divination.isHarvestable(npc,npcSkillOption)) {
            Native950Divination.startHarvest(player,npc,npcSkillOption);
            return;
        }
        if (Native950PortArea.handlesNpc(npc,npcSkillOption)) { Native950FaceLock.lock(player,npc);Native950PortArea.interactNpc(player,npc,npcSkillOption);return; } // BIG8 ports: port staff
        if (Native950Gliders.handles(npc,npcSkillOption)) { // QUICKWINS: gnome glider network
            Native950FaceLock.lock(player,npc);Native950Gliders.interact(player,npc,npcSkillOption);return;
        }
        if (Native950RunecraftingAbyssMage.handles(npc,npcSkillOption)) {
            Native950RunecraftingAbyssMage.teleport(player,npc); return;
        }
        if (Native950RunecraftingGuild.handlesNpc(npc,npcSkillOption)) {
            Native950RunecraftingGuild.interact(player,npc,npcSkillOption); observeInventory(); return;
        }
        if (Native950RunecraftingPouches.isRepairer(npc,npcSkillOption)) {
            Native950RunecraftingPouches.repair(player); observeInventory(); return;
        }
        if (Native950Divination.isChronicleNpc(npc,npcSkillOption)) {
            Native950Divination.captureChronicle(player,npc,npcSkillOption);
            return;
        }
        if(Native950Dungeoneering.handlesNpc(npc,npcSkillOption)) {
            dialogueNpc=npc;Native950Dungeoneering.interactNpc(player,npc,npcSkillOption);return;
        }
        if(Native950Ectofuntus.isGhostDisciple(npc,npcSkillOption)) {
            Native950FaceLock.lock(player,npc);Native950Ectofuntus.collectTokens(player);return;
        }
        if(Native950Slayer.handles(npc,npcSkillOption)) {
            dialogueNpc=npc;
            Native950Slayer.interact(player,npc,npcSkillOption);
            if(!dialogues.isOpen())dialogueNpc=null;
            return;
        }
        if(Native950Hunter.isCatchable(npc,npcSkillOption)) {
            Native950Hunter.start(player,npc,npcSkillOption);
            return;
        }
        if(Native950ThievingBlackjack.accepts(npc,npcSkillOption)) {
            if(!Native950ThievingBlackjack.start(player,npc,npcSkillOption))reject("You cannot knock that target out right now");
            return;
        }
        if(Native950CraftingWikiPass.isJalarast(npc,npcSkillOption)) { // Crafting wiki pass: splitbark armour
            productionMenu.openChoices("Splitbark armour",Native950CraftingWikiPass.jalarastChoices(player,npc));return;
        }
        if(Native950CraftingFourthPass.isTanner(npc,npcSkillOption)) {
            productionMenu.openChoices("Tan hides",Native950CraftingFourthPass.tannerChoices(player,npc));
            return;
        }
        if(Native950Fishing.handlesOtto(npc,npcSkillOption)) {
            dialogueNpc=npc;
            Native950Fishing.interactOtto(player,npc,npcSkillOption);
            if(!dialogues.isOpen())dialogueNpc=null;
            return;
        }
        if(Native950AchievementFaladorEasy.handlesNpc(npc,npcSkillOption)) {
            dialogueNpc=npc;Native950AchievementFaladorEasy.interactNpc(player,npc,npcSkillOption);if(!dialogues.isOpen())dialogueNpc=null;return;
        }
        if(Native950BrimhavenDungeon.handles(npc,npcSkillOption)) {
            dialogueNpc=npc;Native950BrimhavenDungeon.talk(player,npc);if(!dialogues.isOpen())dialogueNpc=null;return;
        }
        if(Native950Transcripts.handles(npc,npcSkillOption)) { // TOP50 #6: unported-id NPC whose only route is its wiki transcript.
            dialogueNpc=npc;Native950Transcripts.interact(player,npc,npcSkillOption);if(!dialogues.isOpen())dialogueNpc=null;return;
        }
        boolean started=Native950Fishing.isFishingSpot(npc,npcSkillOption)?Native950Fishing.start(player,npc,npcSkillOption)
                :Native950Thieving.isPickpocket(npc,npcSkillOption)?Native950Thieving.startPickpocket(player,npc,npcSkillOption)
                :Native950Hunter.start(player,npc,npcSkillOption);
        if(!started)reject("You cannot start that skill action right now");
    }

    private void object(Native950Actions.ObjectAction action) {
        System.out.println(Native950InteractionLog.object(action.objectId(), action.option(), action.x(), action.y())); // r7 reach: names the option
        if (!player.clientHasLoadedMapRegion() || Math.abs(action.x() - player.getX()) > 48
                || Math.abs(action.y() - player.getY()) > 48) {
            reject("Out-of-range object action"); return;
        }
        WorldObject object = findObject(action.objectId(), action.x(), action.y());
        // Fort bank chests: the 950 client often clicks the amenity base (Workshop 125239 option 2,
        // "no label") rather than the drawn child 125115. Promote that to the bank-chest view.
        if (object == null)
            object = Native950ConstructionFortAmenities.resolveBankClick(player, action.objectId(), action.x(), action.y(), player.getPlane());
        if (object != null && !(object instanceof Native950ConstructionFortAmenities.View)
                && Native950ConstructionFortAmenities.isAmenity(object.getId())) {
            WorldObject bankView = null;
            if (Native950ConstructionFortAmenities.isFortBankChild(action.objectId())) {
                bankView = Native950ConstructionFortAmenities.view(player, object, action.objectId());
                if (bankView == null) bankView = Native950ConstructionFortAmenities.viewBankChest(player, object, action.objectId());
            }
            if (bankView == null && (Native950ConstructionFortAmenities.isBankChestAmenity(action.objectId())
                    || Native950ConstructionFortAmenities.isBankChestAmenity(object.getId())))
                bankView = Native950ConstructionFortAmenities.bankChestView(player, object);
            if (bankView != null) object = bankView;
        }
        if (action.option() == 6) {
            if (object == null) { reject("That object is no longer there"); return; }
            if (!player.getControlerManager().processObjectExamine(object)) return;
            String examine = Native950DivinationLocations.examine(player, object);
            if (examine == null) examine = Native950QuestHooks.examineObject(player, object);
            if (examine == null) examine = Native950BossHooks.examineObject(player, object); // BOSSES C0 H8: boss object examine, after quest ownership
            if (examine == null) examine = Native950ObjectExamines.text(object, action.objectId());
            channel.write(Native950Packets.gameMessage(0, examine));
            return;
        }
        if(Native950CrystalTrees.handles(object,action.option())){if(player.getControlerManager().processObjectClick5(object))Native950CrystalTrees.look(player,object);return;}
        if(Native950Safecracking.click(player,object,action.option()))return;
        // Replenish a running mining action before generic object routing cancels it.
        if(router.playerMayAct()&&!Native950QuestScene.active(player)&&Native950Mining.reclick(player,object,action.option()))return;
        Native950AchievementDraynorBank.Claim bankEntry=Native950AchievementDraynorBank.capture(player,object,action.option());
        walking(); player.setRouteEvent(null); player.resetWalkSteps();
        bankAchievement=bankEntry!=null&&bankEntry.session()?bankEntry:null;
        if(Native950Housing.building(player)&&object!=null
                &&(Native950HousingScene.placement(player,object)!=null||Native950HousingScene.doorAt(player,object)!=null)){
            boolean permitted;
            switch(action.option()){
                case 1: permitted=player.getControlerManager().processObjectClick1(object);break;
                case 2: permitted=player.getControlerManager().processObjectClick2(object);break;
                case 3: permitted=player.getControlerManager().processObjectClick3(object);break;
                case 4: permitted=player.getControlerManager().processObjectClick4(object);break;
                case 5: permitted=player.getControlerManager().processObjectClick5(object);break;
                default: permitted=false;
            }
            if(!permitted)return;
            if(Native950Housing.buildClick(player,object,action.option()))return;
        }
        // Fort bank chests are authored as [null, Use, Collect, Load Last Preset from, null] - Use is
        // native option 2. Some clicks still arrive as option 1 (first interactive slot); remap so
        // Bankers.objectService and the bank approach see Use. Also remap when the click id is a fort
        // bank child even if findObject briefly returned the bare amenity multiloc.
        int objectOption = action.option();
        // Workshop 125239 / Ranger 125720 / Town Hall / Chapel / Kitchen: client clicks the amenity
        // base with option 2 (no label). That is Use on the drawn Bank chest child.
        boolean fortBankClick = Native950ConstructionFortAmenities.isFortBankChild(action.objectId())
                || Native950ConstructionFortAmenities.isBankChestAmenity(action.objectId())
                || (object != null && (Native950ConstructionFortAmenities.isBankChest(player, object)
                || Native950ConstructionFortAmenities.isFortBankChild(object.getId())
                || Native950ConstructionFortAmenities.isBankChestAmenity(object.getId())));
        if (object == null && fortBankClick)
            object = Native950ConstructionFortAmenities.resolveBankClick(player, action.objectId(), action.x(), action.y(), player.getPlane());
        if (object != null && objectOption == 1) {
            String[] ops = object.getDefinitions() == null ? null : object.getDefinitions().options;
            if (ops != null && ops.length > 1 && (ops[0] == null || ops[0].isEmpty()) && "Use".equals(ops[1])
                    && (fortBankClick || Native950BankChests.isOrdinaryChest(object)))
                objectOption = 2;
        }
        // Fort bank amenities must not fall through skillOption (null labels / navigation claims).
        boolean skill = !fortBankClick && skillOption(object, objectOption);
        boolean booth = !skill && Native950PofBankUi.service(player, object, objectOption) != null && validBooth(object); // r7 reach: every bank booth op
        boolean fortChest = !skill && object != null && (Native950ConstructionFortAmenities.isBankChest(player, object)
                || Native950ConstructionFortAmenities.isFortBankChild(object.getId())
                || fortBankClick); // SKILLS11P2: fort workshop/hall/chapel/kitchen/ranger
        boolean bankService = !skill && object != null && Native950PofBankUi.service(player, object, objectOption) != null;
        if (object == null || (!skill && !booth && !fortChest && !bankService && (objectOption != 2 || !validBank(object)))) {
            reject("That object action is not available yet"); return;
        }
        pendingSkillEntry=Native950QuestHooks.approach(player,object,action.option()); // QUESTS100: the dispatching quest module's stand tile first (puzzle-door sides, wall decorations)
        if(pendingSkillEntry==null)pendingSkillEntry=Native950BossHooks.approach(player,object,action.option()); // BOSSES C0 H9: the dispatching boss module's stand tile
        if(pendingSkillEntry==null)pendingSkillEntry=Native950Triskelion.approach(object,action.option());
        if(pendingSkillEntry==null)pendingSkillEntry=Native950FairyRings.approach(object,action.option());
        if(pendingSkillEntry==null)pendingSkillEntry=Native950DruidicRitual.approach(object,action.option());
        if(pendingSkillEntry==null)pendingSkillEntry=Native950Agility.handles(object,action.option())?Native950Agility.approach(player,object):Native950ObjectTransitions.approach(object,action.option());
        if(pendingSkillEntry==null)pendingSkillEntry=Native950ObjectDestinations.approach(player,object,action.option()); // clipped trapdoors name the tile to stand on; a crossing names the bank the player is already on
        if(pendingSkillEntry==null)pendingSkillEntry=Native950WorldNav.approach(player,object,action.option()); // r6/worldnav: a stile/wall/tunnel is used from the side the player is on
        if(pendingSkillEntry==null)pendingSkillEntry=Native950PofTravel.approach(player,object,action.option()); // BIG8P2 pof: mystical trees whose side tiles the clip map blocks
        int count = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, player.getX(), player.getY(),
                player.getPlane(), player.getSize(), pendingSkillEntry==null?new ObjectStrategy(object)
                        :new com.rs.game.route.strategy.FixedTileStrategy(pendingSkillEntry.getX(),pendingSkillEntry.getY()), false);
        if (count < 0 || RouteFinder.lastIsAlternative()) { reject("You cannot reach that object"); return; }
        int[] pathX = RouteFinder.getLastPathBufferX(), pathY = RouteFinder.getLastPathBufferY();
        for (int step = count - 1; step >= 0; step--) {
            int remaining = 128 - player.getWalkSteps().size();
            if (remaining <= 0 || !player.addWalkSteps(pathX[step], pathY[step], remaining, true)) break;
        }
        if (skill) {
            pendingSkillObject = object; pendingSkillOption = objectOption; skillApproachTicks = 0;
        } else {
            pendingBank = object; pendingObjectOption = objectOption; pendingTicks = 0;
        }
    }

    private void npc(Native950Actions.NpcAction action) {
        System.out.println(Native950InteractionLog.npc(action.index(), action.option())); // r7 reach: id, cache name, option label
        // Resolution is fail closed and starts from the list this viewer's client was actually
        // SENT (Native950NpcView.canInteract reads the published index list, never the world
        // roster), so a client cannot name an NPC it was never shown. Only then is the index
        // resolved through World.getNPCs(), and the visibility, range and plane gates the
        // published list carries stay exactly as they were.
        if (npcView == null || !npcView.canInteract(player, action.index())) {
            reject("That NPC is not visible or in range"); return;
        }
        NPC clicked = World.getNPCs().get(action.index());
        if (clicked == null) { reject("That NPC is no longer in the world"); return; }
        if (clicked.isCantInteract() || !player.getMapRegionsIds().contains(clicked.getRegionId())) {
            reject("That NPC is not available"); return;
        }
        // Attack is a cache menu operation, not a fixed legacy packet/option number.
        // The verified development banker has its dedicated non-combat menu below.
        boolean banker = npcView.banker() != null && action.index() == npcView.banker().getIndex();
        String option;
        try { option = banker ? null : clicked.getNative950MenuOption(action.option()); }
        catch (RuntimeException failure) {
            reject("That NPC's menu is unavailable: " + failure.getClass().getSimpleName()); return;
        }
        if(router.playerMayAct()&&!Native950QuestScene.active(player)&&"Shatter".equals(option)&&Native950BArchGlacor.remoteCore(player,clicked,action.option()))return; // owned glacyte core: any distance, no combat interruption
        if(Native950DivineBlessing.handles(clicked,action.option())){Native950DivineBlessing.collect(player,clicked,action.option());return;}
        if(Native950SerenSpirit.handles(clicked,action.option())){Native950SerenSpirit.collect(player,clicked,action.option());return;}
        if ("Attack".equalsIgnoreCase(option)) {
            if (Native950BossHooks.escapeClick(player, clicked)) return;
            if (Native950QuestHooks.consumeAttack(player, clicked)) return; // quest lure (magical vortex has no combat profile)
            if (!player.clientHasLoadedMapRegion()) { reject("The map is not ready for combat"); return; }
            try {
                if (!player.getControlerManager().processPlayerOption1(clicked) || !clicked.canBeAttacked(player)) {
                    reject("You cannot attack that NPC right now"); return;
                }
                if(Native950MeleeAbilityExpansion.consumeNpc(player,clicked))return;
                prepareNpcInteraction();
                String refusal = combatActions.attack(player, clicked);
                if (refusal != null) reject(refusal);
            } catch (RuntimeException failure) {
                reject("That attack could not start: " + failure.getClass().getSimpleName());
            }
            return;
        }
        if(action.option()==Native950ActionRouter.NATIVE_NPC_EXAMINE_OPTION){String questExamine=Native950QuestHooks.examineNpc(player,clicked); // QUESTS100: quest examine text
            if(questExamine!=null){if(!clicked.isDead()&&!clicked.hasFinished()&&player.getControlerManager().processNPCExamine(clicked))channel.write(Native950Packets.gameMessage(0,questExamine));else reject("That NPC is not available to examine");return;}}
        if(action.option()==Native950ActionRouter.NATIVE_NPC_EXAMINE_OPTION){String bossExamine=Native950BossHooks.examineNpc(player,clicked); // BOSSES C0 H10: boss examine text, after the quest text, same gate
            if(bossExamine!=null){if(!clicked.isDead()&&!clicked.hasFinished()&&player.getControlerManager().processNPCExamine(clicked))channel.write(Native950Packets.gameMessage(0,bossExamine));else reject("That NPC is not available to examine");return;}}
        if(Native950CustomizationsUi.interactPet(player,clicked,action.option()))return;
        if(Native950Clothing.handles(clicked,action.option()))Native950AchievementClothing.capture(player,clicked);
        Native950AchievementDraynorBank.Claim bankEntry=Native950AchievementDraynorBank.capture(player,clicked,action.option());
        combatActions.cancelAttack(player);
        prepareNpcInteraction();
        bankAchievement=bankEntry!=null&&bankEntry.session()?bankEntry:null;
        if (npcSkill(clicked, action.option())) {
            int count=RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER,player.getX(),player.getY(),player.getPlane(),
                    player.getSize(),npcRoute(clicked,action.option()),false); // r7 reach: across a booth/counter
            if(count<0||RouteFinder.lastIsAlternative()){reject("You cannot reach that NPC");return;}
            int[] pathX=RouteFinder.getLastPathBufferX(),pathY=RouteFinder.getLastPathBufferY();
            for(int step=count-1;step>=0;step--){
                int remaining=128-player.getWalkSteps().size();
                if(remaining<=0||!player.addWalkSteps(pathX[step],pathY[step],remaining,true))break;
            }
            pendingSkillNpc=clicked;npcSkillOption=action.option();npcSkillApproachTicks=0;questBypassNpc=null;return;
        }
        // A diagnostic ID is verified against950 itself, not the old NPCHandler ID table.
        // Examine is cache-only; do not run910 content for a repurposed/new definition.
        if (clicked.isNative950DiagnosticDefinition()) {
            if (action.option() == Native950ActionRouter.NATIVE_NPC_EXAMINE_OPTION) {
                if (clicked.isDead() || clicked.hasFinished()
                        || !player.getControlerManager().processNPCExamine(clicked)) {
                    reject("That NPC is not available to examine"); return;
                }
                channel.write(Native950Packets.gameMessage(0, clicked.getName() + " (NPC " + clicked.getId() + ")."));
                return;
            }
            if (!Native950IdValidity.get().isSafe(Native950IdValidity.Kind.NPC, clicked.getId())) {
                reject(Native950NpcAnswers.unported(clicked, action.option())); return; // r7 reach: names the NPC and option
            }
        }
        // The banker keeps its own path: its Talk and Collect answers are native content (the
        // 910 forms are dialogues, which are M7), and its Bank option performs what the 910
        // banker dialogue's Bank option does. It is the regression anchor for this whole path,
        // so nothing below the branch changes for it.
        if (npcView.banker() == null || action.index() != npcView.banker().getIndex()) {
            dialogueNpc = clicked;
            // M4: every other published NPC goes into the 910 decoded overload
            // NPCHandler.dispatch through the P5 router, which repeats the handler's own
            // gates as a counted pre-filter and processes the RouteEvent the handler
            // installs. The client's run modifier is deliberately NOT forwarded: the native
            // walk path already refuses to let a modifier flag change movement speed, and an
            // NPC click must not be the way around that.
            Native950ActionRouter.Outcome outcome = router.npcOption(clicked, action.option(), false);
            if (!outcome.accepted) reject(outcome.reason);
            return;
        }
        if (action.option() == Native950ActionRouter.NATIVE_NPC_EXAMINE_OPTION) {
            Native950ActionRouter.Outcome outcome = router.npcExamine(npcView.banker(), content.banker.name);
            if (!outcome.accepted) reject(outcome.reason);
            return;
        }
        if (action.option() != content.banker.bankOption && action.option() != content.banker.talkOption
                && action.option() != content.banker.collectOption) {
            reject("That NPC action is not available yet"); return;
        }
        int count = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, player.getX(), player.getY(),
                player.getPlane(), player.getSize(), new EntityStrategy(npcView.banker()), false);
        if (count < 0 || RouteFinder.lastIsAlternative()) { reject("No route to banker"); return; }
        int[] pathX = RouteFinder.getLastPathBufferX(), pathY = RouteFinder.getLastPathBufferY();
        for (int step = count - 1; step >= 0; step--) {
            int remaining = 128 - player.getWalkSteps().size();
            if (remaining <= 0 || !player.addWalkSteps(pathX[step], pathY[step], remaining, true)) break;
        }
        pendingNpcOption = action.option(); pendingTicks = 0;
    }

    private void prepareNpcInteraction() {
        cancelSkill();
        cancelConversations();
        worldMap.close();
        settings.close(); lodestones.close(); skillGuide.close(); toolbeltUi.close(); forgeUi.close(); metalBank.close(); exitUi.close();
        closeBank(); pendingBank = null; pendingNpcOption = 0;
        player.setRouteEvent(null);
        player.resetWalkSteps();
    }

    private boolean validNpc() { return npcView != null && npcView.canInteract(player, npcView.banker().getIndex()); }
    private boolean canReachNpc() {
        return RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, player.getX(), player.getY(), player.getPlane(),
                player.getSize(), new EntityStrategy(npcView.banker()), false) == 0;
    }

    /** A HUD quest opens the same management owner as a ribbon request. */
    private void openQuestOverview() {
        if (prepareManagementMenu()) skillGuide.navigation().openQuests();
    }

    /**
     * DIALOGUE-UI: Adventures > Quests for a quest offer ({@link Native950QuestOffer}). The same preparation as a
     * management menu except the conversation: the offering dialogue stays current so the overview's buttons can answer it.
     */
    private void openQuestOffer() {
        if (player.isLocked() || player.closeInterfaceLocked || player.isDead()
                || player.isNative950ForceMovementActive() || player.getNextWorldTile() != null) return;
        skillGuide.verifyBeforeOpen();
        cancelSkill(); combatActions.cancelAttack(player);
        closeBank(); pendingBank = null; pendingNpcOption = 0;
        pendingObjectOption = 0; pendingTicks = 0;
        player.resetWalkSteps(); player.setRouteEvent(null);
        cancelQuantity(); worldMap.close(); settings.close(); lodestones.close();
        toolbeltUi.close(); forgeUi.close(); metalBank.close(); exitUi.close();
        skillGuide.navigation().openQuests();
    }
    private boolean prepareManagementMenu() {
        if (player.isLocked() || player.closeInterfaceLocked || player.isDead()
                || player.isNative950ForceMovementActive() || player.getNextWorldTile() != null) {
            reject("You cannot open a management menu right now"); return false;
        }
        skillGuide.verifyBeforeOpen();
        cancelSkill(); combatActions.cancelAttack(player);
        closeBank(); pendingBank = null; pendingNpcOption = 0;
        pendingObjectOption = 0; pendingTicks = 0;
        player.resetWalkSteps(); player.setRouteEvent(null);
        cancelConversations(); worldMap.close(); settings.close(); lodestones.close();
        toolbeltUi.close(); forgeUi.close(); metalBank.close(); exitUi.close();
        return true;
    }

    private void button(Native950Actions.InterfaceAction action) {
        if(Native950AchievementPopup.handle(player,action))return;
        if(Native950PlayerExamine.handle(player,action))return;
        if(Native950UndeadArmy.handle(player,action))return;
        if(Native950DgJournalsUi.handle(player,action))return;
        if(Native950ProductionProgress.handle(player,action))return; // SKILLS15 coordinator: Make-X progress window 1251 (Cancel/Done/Close stop the run)
        System.out.println("[Valthyron952] Interface action " + action.interfaceId() + ":" + action.componentId()
                + " option=" + action.option() + " slot=" + action.slot() + " item=" + action.itemId());
        if (Native950ChatToolbar.click(player, action)) return;
        if (Native950PriceChecker.handle(player, action)) { if (Native950PriceChecker.consumeInventoryRefresh(player)) sendInventory(); return; }
        if(Native950PofBreedingLogUi.handle(player,action))return;
        if(Native950PofAdvertisementUi.handle(player,action))return;
        if(Native950HousingCommunityUi.process(player,action.interfaceId(),action.componentId(),action.slot(),action.itemId(),action.option()))return;
        if(Native950HousingUi.process(player,action.interfaceId(),action.componentId(),action.slot(),action.itemId(),action.option()))return;
        if(quests.handle(action)||Native950ClassicHud.handle(player,action)||Native950Grouping.handle(player,action)||beasts.handleTracker(action)||Native950CustomizationsUi.handle(player,action) || Native950RuneMetrics.handle(player,action)||notesUi.handle(action)||Native950HudPanels.handle(player,action)||Native950PowersUi.handle(player,action))return;
        if(exchangeFavourites.handle(action)||grandExchange.handle(action))return;
        if(socialUi.handle(action))return;
        if(Native950MaterialTransfer.handle(player,action))return;
        if(Native950ArchaeologyStorageUi.handle(player,action))return;
        if(Native950ArchaeologyCompassUi.handle(player,action))return;
        if(Native950ArchaeologyUi.handle(player,action))return; // BIG8P2 archaeology: retail Archaeology windows (relics, collections, research, map)
        if(Native950QuestCompletion.handle(player,action))return;
        if(Native950QuestHooks.handleButton(player,action))return; // QUESTS100: quest-owned interfaces (each module checks its interface is open)
        if (Native950WealthEvaluator.button(player, action)) return;
        if (action.interfaceId() == 1790 || action.interfaceId() == 1473 && action.componentId() == 20
                || action.interfaceId() == 1474 && action.componentId() == 24) {
            cancelConversations(); Native950BankHooks.cancelInput(player);
            if(Native950CurrencyPouch.button(player,action))return;
        }
        if(Native950BossInstanceUi.collectionLogButton(player,action)){int log=Native950BossInstanceUi.collectionLog(player);skillGuide.navigation().openBossCollection();if(log>=0)beasts.openBossLog(log);return;} // BOSSAUTH gwd1: 861:6 'Collection log' opens the instance boss's collection log
        if(Native950BossHooks.handleButton(player,action))return; // BOSSES C0 H11: boss-owned interfaces (each module checks its interface is open)
        if(Native950PortUi.handle(player,action))return; // BIG8 ports: port HUD and screens
        if(Native950BankHooks.button(player,action)){observeInventory();return;} // BIG8P2 bankui: deposit box 11, Bank PIN 13/759/14
        if(Native950DivinationConversionUi.handle(player,action))return;
        if(Native950FarmingPlantPowerUi.handle(player,action))return;
        if(Native950DivinationOutfitTeleports.handle(player,action))return;
        if(Native950DivinationMemorialUi.handle(player,action))return;
        if(Native950AgilitySerenity.handle(player,action))return;
        if(Native950PofMarketUi.handle(player,action))return;
        if(Native950SmithingWorkshopUi.handle(player,action))return;
        if(Native950AgilityArenaShop.handle(player,action))return;
        if(Native950ConstructionRepairUi.handle(player,action))return;
        if(Native950ConstructionRewardShop.handle(player,action))return;
        if(Native950DgRewardsUi.handle(player,action))return;
        if(Native950ArchaeologyGuildShop.handle(player,action))return;
        if(Native950SafecrackingShop.handle(player,action))return;
        if(Native950HunterYaktwee.handle(player,action))return;
        if(Native950LeprechaunUi.handle(player,action))return;
        if(Native950FarmingGardenUi.handle(player,action))return;
        if(Native950HunterMarkShop.handle(player,action))return;
        if(Native950TriskelionUi.handle(player,action))return;
        if(Native950InventionScreens.handle(player,action))return; // BIG8P2 invention: retail Invention screens
        if(Native950HerbicideUi.handle(player,action))return;
        if(Native950HerbloreBagUi.handle(player,action)){observeInventory();return;}
        if(Native950PofUi.handle(player,action))return; // BIG8P2 pof: Animal Info (interface 90)
        if(Native950KingdomUi.handle(player,action))return; // NPCSPAWNS3 kingdom: Kingdom of Miscellania (interface 391)
        if (Native950Makeover.handle(player,action)) return;
        if (Native950Clothing.handle(player,action)) return;
        if (Native950Hairdresser.handle(player,action)) return;
        if (Native950XpLamps.handle(player,action)) { observeInventory(); return; }
        if (Native950MusicUi.handle(player,action)) return;
        if(Native950GraveTimerHud.handle(player,action))return;
        // r5/retaliate: the cache authors the option mask on 1430:59 itself, so this click already
        // arrived (live-session-2026-09-22.log line 959) and fell through to the trace below.
        if(Native950AutoRetaliate.handle(player,action))return;
        if(Native950Abilities.handle(player,action))return;
        if(Native950Emotes.handle(player,action,this::walking))return;

        // The confirm-destroy box answers its own buttons and is cancelled by anything else.
        if (destroyPrompt.handle(action)) return;
        // A quick-options action is accepted only while its owned window is open.
        if (action.interfaceId() == Native950ExitUi.INTERFACE && !exitUi.isOpen()) {
            rejectedActions++; return;
        }
        if (Native950ExitUi.isOpenRequest(action) && !exitUi.isOpen()) {
            if (player.isLocked() || player.closeInterfaceLocked || player.isDead()
                    || player.isNative950ForceMovementActive() || player.getNextWorldTile() != null) {
                reject("You cannot open the exit menu right now"); return;
            }
            exitUi.verifyBeforeOpen();
            walking(); player.setRouteEvent(null); player.resetWalkSteps();
        }
        // Escape belongs to Quick Options while it is open, before the Settings shortcut.
        if (exitUi.handle(action)) return;
        if (Native950ToolbeltUi.isOpenRequest(action)) {
            if (!pouchAvailable()) { reject("You cannot open the toolbelt right now"); return; }
            toolbeltUi.verifyBeforeOpen();
            walking(); player.setRouteEvent(null); player.resetWalkSteps();
        }
        if (toolbeltUi.handle(action)) return;
        if (areaLoot.handle(action)) { transactions++; sendInventory(); return; }
        if (Native950FiremakingFireUse.handle(player,action)) return; // SKILLS15 firemaking: 1179 Close
        if (productionMenu.handle(action)) return;
        if (metalBank.handle(action)) return;
        if (forgeUi.handle(action)) return;
        if (Native950Lodestones.isOpenRequest(action)) {
            if (player.isLocked() || player.closeInterfaceLocked || player.isNative950ForceMovementActive()
                    || player.getNextWorldTile() != null) {
                reject("You cannot open the lodestone network right now"); return;
            }
            lodestones.verifyBeforeOpen();
            cancelSkill();
            combatActions.cancelAttack(player);
            closeBank(); pendingBank = null; pendingNpcOption = 0;
            pendingObjectOption = 0; pendingTicks = 0;
            player.resetWalkSteps(); player.setRouteEvent(null);
            cancelConversations();
            worldMap.close(); settings.close(); skillGuide.close(); toolbeltUi.close(); forgeUi.close(); metalBank.close(); exitUi.close();
        }
        if (lodestones.handle(action)) return;
        if (Native950SkillGuide.isOpenRequest(action)) {
            if (!prepareManagementMenu()) return;
        }
        if (skillGuide.handle(action)) return;
        if (Native950Settings.isOpenRequest(action)) {
            if (player.isLocked() || player.closeInterfaceLocked) {
                reject("You cannot open settings right now");
                return;
            }
            // Verify before replacing another owned UI, so cache drift cannot
            // cancel a valid bank, map or quantity request as a side effect.
            settings.verifyBeforeOpen();
            cancelSkill();
            combatActions.cancelAttack(player);
            closeBank(); pendingBank = null; pendingNpcOption = 0;
            pendingObjectOption = 0; pendingTicks = 0;
            player.resetWalkSteps();
            player.setRouteEvent(null);
            cancelConversations();
            worldMap.close();
            lodestones.close(); skillGuide.close(); toolbeltUi.close(); forgeUi.close(); metalBank.close(); exitUi.close();
        }
        if (settings.handle(action)) return;
        if (Native950WorldMap.isOpenRequest(action)) {
            cancelSkill();
            if (player.isLocked() || player.closeInterfaceLocked) {
                reject("You cannot open the world map right now");
                return;
            }
            combatActions.cancelAttack(player);
            closeBank(); pendingBank = null; pendingNpcOption = 0;
            cancelConversations();
            settings.close(); lodestones.close(); skillGuide.close(); toolbeltUi.close(); forgeUi.close(); metalBank.close(); exitUi.close();
        }
        if (worldMap.handle(action)) return;
        if (Native950SystemsUi.handle(player, action, this::walking)) return; // r6 systemsui: 1465:11 ops 2-5, 623, 1109/1440
        // The money pouch icon shares 1473:9 with the Invention icon; they differ only by actor slot.
        if (moneyPouchIcon(action)) return;
        if (Native950InventionUi.target(action.componentHash(),action.slot(),action.itemId()) && action.option()==1) {
            if(!pouchAvailable()){reject("You cannot open the Invention pouch right now");return;}
            walking(); player.resetWalkSteps(); player.setRouteEvent(null);
            Native950InventionInfoUi.openMaterials(player); return;
        }
        if (bankPresets.handle(action)) return;
        if (bankControl(action)) return;
        // Shops own 1265/1266 while one is open. Claimed before the binding lookup because the
        // shop screen has no entry in the router's binding table - that is exactly why every buy
        // and sell click used to be counted as a rejection and dropped.
        if (shopUi.handle(action)) return;
        // The prayer window (1458) is not a Powers page, so the navigation page listener that
        // routes 1457 never saw its clicks: a live session logged 1458:40 clicks and nothing else.
        if (action.interfaceId() == Native950PrayerBook.BOOK_FACE && prayerBook.handle(action)) return;
        // The action-bar prayer button (1430:18) and the quick-prayer preset editor (1890).
        if (quickPrayers.handle(action)) return;
        if (leaguesUi.handle(action)) return;
        Native950ActionRouter.Binding binding = router.binding(action.componentHash());
        // An inert or client-owned panel is not a player error. The resolver
        // records the exact pair, and the session keeps its rejection count.
        if (binding == null) { rejectedActions++; System.out.println("[Valthyron952] Unrouted interface action " + action.interfaceId() + ":" + action.componentId() + " option=" + action.option() + " slot=" + action.slot() + " item=" + action.itemId() + " (no adapter claimed it)"); return; }
        switch (binding.target) {
            case BACKPACK_ITEMS: backpack(action, binding); return;
            case EQUIPMENT_ITEMS: equipment(action, binding); return;
            case RUN_ORB:
                Native950ActionRouter.Outcome outcome = router.runOrb(binding, action.option(), action.slot(), action.itemId());
                if (!outcome.accepted) reject(outcome.reason);
                return;
            default: bank(action, binding);
        }
    }

    private void syncBankPreferences() {
        com.rs.game.player.Bank bank = player.getBank();
        channel.write(Native950Packets.varbitSmall(Native950BankUi.PLACEHOLDER_VARBIT, bank.isLeavePlaceHolders()?1:0));
        int raw = bank.getNativeDefaultInteractionAmount();
        int mode = raw == 1 ? 2 : raw == 5 ? 3 : raw == 10 ? 4 : raw == Integer.MAX_VALUE ? 7 : 5;
        for (Native950Packets.Packet packet : Native950BankUi.sync(mode, bank.getLastX(), bank.getWithdrawNotes()))
            channel.write(packet);
    }

    /** Native local control scripts predict state; commit the same choice on the world thread. */
    private boolean bankControl(Native950Actions.InterfaceAction action) {
        if (bankOpen && bankExtras.control(action)) return true; // bankui: pouch, auto tab, destinations, worn view, local panels
        if (Native950BankTabs.handlesButton(action)) { // QUICKWINS: All items tab and the custom tab bar
            if (!bankAvailable()) { closeBank(); reject("Bank action requires an open bank in reach"); return true; }
            cancelQuantity();
            String message = Native950BankTabs.button(player, action);
            if (message != null) player.sendMessage(message);
            // Viewing/customising a tab only changes its varbits. Replacing all
            // item actors here interrupts local search, scrolling and drag targets.
            sendBank(false); return true;
        }
        if (action.interfaceId() != 517 || action.componentId() == 39 || action.componentId() == 317
                || !Native950BankUi.isControl(action.componentId())) return false;
        if (!bankAvailable()) { closeBank(); reject("Bank action requires an open bank in reach"); return true; }
        int component = action.componentId();
        if (component == Native950BankUi.PLACEHOLDER) {
            if (action.option() != 1 && action.option() != 2) { reject("Unsupported placeholder option"); return true; }
            cancelQuantity();
            if (action.option() == 1) bankPlaceholderToggle();
            else { containers.removeBankPlaceholders(); refreshBank(); }
            syncBankPreferences();
            return true;
        }
        if(component==Native950BankUi.METAL_BANK){
            if(action.option()!=1||action.slot()!=-1||action.itemId()!=-1)return true;
            final WorldObject source=activeBank;final boolean fromNpc=activeNpcBank;final NPC fromBanker=activeBankNpc; // r7 reach
            closeBank();metalBank.open(()->{if(!(fromNpc?bankerAvailable(fromBanker):bankObjectAvailable(source)))return;
                activeBank=source;activeNpcBank=fromNpc;activeBankNpc=fromBanker;player.getBank().openBank();syncBankState();});return true;
        }
        if (Native950BankUi.isUnsupportedControl(component)) {
            cancelQuantity();
            for (Native950Packets.Packet packet : Native950BankUi.resetUnsupportedModes()) channel.write(packet);
            syncBankPreferences();
            reject("That bank feature has not been ported yet");
            return true;
        }
        if (action.option() != 1) { reject("That bank control option is not available yet"); return true; }
        if (component == 114 && quantityInput.active()) { rejectedActions++; return true; }
        cancelQuantity();
        com.rs.game.player.Bank bank = player.getBank();
        int mode = bank.getNativeDefaultInteractionAmount();
        switch (component) {
            case 93: mode = 1; break;
            case 96: mode = 5; break;
            case 99: mode = 10; break;
            case 103: mode = Integer.MAX_VALUE; break;
            case 106: mode = 11; break;
            case 114:
                cancelDialogue();
                if (quantityInput.beginDefault(bankEpoch, containers.bankSnapshot())) showQuantityPrompt();
                else rejectedActions++;
                return true;
            case 127:
                bank.restoreNativePreferences(!bank.getWithdrawNotes(), bank.getLastX(), mode);
                syncBankPreferences(); return true;
            case Native950BankUi.DEPOSIT_FAMILIAR: {
                int moved = Native950FamiliarStorage.depositToBank(player);
                if (moved == 0) reject("Your familiar has nothing the bank will take");
                else player.sendMessage("Your familiar deposits " + moved + " item" + (moved == 1 ? "" : "s") + ".");
                return true;
            }
            case 237: case 238: case 239:
                // CS9325 filters/moves original bank child indices locally. A server
                // refresh here would disturb keyboard focus and typed search text.
                return true;
            case 42:
                bank.depositAllEquipment(true);
                observeEquipment("Deposited");
                refreshBank(); return true;
            case 56: case 152: case 165:
                for (Native950Packets.Packet packet : Native950BankUi.resetUnsupportedModes()) channel.write(packet);
                syncBankPreferences(); return true;
            default:
                for (Native950Packets.Packet packet : Native950BankUi.resetUnsupportedModes()) channel.write(packet);
                syncBankPreferences();
                reject("That bank feature has not been ported yet");
                return true;
        }
        bank.restoreNativePreferences(bank.getWithdrawNotes(), bank.getLastX(), mode);
        syncBankPreferences();
        return true;
    }

    private void bankPlaceholderToggle() {
        player.getBank().toggleLeavePlaceHolders();
    }

    private void bank(Native950Actions.InterfaceAction action, Native950ActionRouter.Binding binding) {
        // The native Close hook can emit CLOSE_MODAL before its operation packet.
        // Treat both reports as the same idempotent cleanup, even after the bank closed.
        if (binding.target == Native950ActionRouter.Target.BANK_CLOSE) {
            if (action.option() == 1) closeBank(); else reject("Unsupported bank operation");
            return;
        }
        if (!bankAvailable()) {
            closeBank(); reject("Bank action requires an open bank in reach"); return;
        }
        if (bankExtras.itemX(action, binding.target == Native950ActionRouter.Target.BANK_INVENTORY)) return; // BIG8P2 bankui: Withdraw-X to worn equipment / beast of burden
        if ((binding.target == Native950ActionRouter.Target.BANK_ITEMS
                || binding.target == Native950ActionRouter.Target.BANK_INVENTORY) && content.bank.withdrawXOption != 0
                && action.option() == content.bank.withdrawXOption) {
            beginBankQuantity(action, binding.target == Native950ActionRouter.Target.BANK_INVENTORY); return;
        }
        // Another bank action retires any pending amount before it changes the containers.
        cancelQuantity();
        if (action.option() == Native950ActionRouter.NATIVE_EXAMINE_OPTION
                && binding.target != Native950ActionRouter.Target.BANK_DEPOSIT_ALL) {
            Native950Containers.Snapshot state = binding.target == Native950ActionRouter.Target.BANK_INVENTORY
                    ? containers.inventorySnapshot() : containers.bankSnapshot();
            if (!Native950ActionRouter.exactClaim(action.itemId(), action.slot(), state)) { reject("The item in that slot has changed"); return; }
            Native950ActionRouter.Outcome outcome = router.button(binding, router.bankPacketId(binding, action.option()), action.slot(), action.itemId());
            if (!outcome.accepted) reject(outcome.reason);
            return;
        }
        if (binding.target == Native950ActionRouter.Target.BANK_DEPOSIT_ALL) {
            int packetId = router.bankPacketId(binding, action.option());
            if (packetId < 0) { reject("Unsupported bank operation"); return; }
            Native950Containers.Snapshot before = containers.inventorySnapshot();
            Native950ActionRouter.Outcome outcome = router.button(binding, packetId, action.slot(), action.itemId());
            if (!outcome.accepted) { reject(outcome.reason); refreshBank(); return; }
            if (changedSlots(before, containers.inventorySnapshot()) > 0) transactions++;
            refreshBank(); return;
        }
        if (bankExtras.item(action, binding.target == Native950ActionRouter.Target.BANK_INVENTORY)) return; // bankui: ops 8/9, withdraw to worn
        int amount = router.bankAmount(binding, action.option());
        int packetId = router.bankPacketId(binding, action.option());
        if (amount <= 0 || packetId < 0) { reject("Unsupported bank operation"); refreshBank(); return; }
        int itemId;
        Native950Containers.Snapshot inventoryBefore = containers.inventorySnapshot();
        Native950Containers.Snapshot bankBefore = containers.bankSnapshot();
        if (binding.target == Native950ActionRouter.Target.BANK_INVENTORY) {
            itemId = Native950ActionRouter.transferItem(action.itemId(), action.slot(), inventoryBefore, amount, -1,
                    changedInventorySlots, content.items);
            if (!Native950ActionRouter.exactClaim(itemId, action.slot(), inventoryBefore)) {
                logBankClaimMismatch(action, inventoryBefore, amount, -1, changedInventorySlots);
                reject("The item in that slot has changed"); refreshBank(); return;
            }
        } else {
            int slot = action.slot();
            int currentId = slot >= 0 && slot < bankBefore.ids.length ? bankBefore.ids[slot] : -1;
            int movable = currentId < 0 ? 0 : Native950Banking.withdrawableAmount(player, containers, slot, currentId, amount);
            itemId = Native950ActionRouter.withdrawalItem(action.itemId(), slot, bankBefore, movable,
                    changedBankSlots, content.items, player.getBank().isLeavePlaceHolders());
            if (itemId < 0) {
                logBankClaimMismatch(action, bankBefore, amount, movable, changedBankSlots);
                reject("The item in that slot has changed"); refreshBank(); return;
            }
        }
        boolean deposit = binding.target == Native950ActionRouter.Target.BANK_INVENTORY;
        int outputId = deposit ? itemId : Native950Banking.withdrawnItemId(player, player.getBank().bankTabs[0][action.slot()]);
        long pouchBefore = player.getMoneyPouchValue();
        Native950ActionRouter.Outcome outcome = router.button(binding, packetId, action.slot(), itemId);
        if (!outcome.accepted) { reject(outcome.reason); refreshBank(); return; }
        redirectPouchCoins(pouchBefore);
        long moved = deposit ? total(inventoryBefore, itemId) - total(containers.inventorySnapshot(), itemId)
                : total(containers.inventorySnapshot(), outputId) - total(inventoryBefore, outputId);
        if (moved > 0) {
            transactions++;
            System.out.println("[Valthyron952] Bank item transfer id=" + itemId + " amount=" + moved
                    + " component=" + binding.name + " option=" + action.option() + " packet=" + packetId);
        } else reject("The destination has no room for this item");
        refreshBank(); // correct stale client state even when an action was refused
    }

    /**
     * {@code Bank.withdrawItem} routes coins into the 910 money pouch. The verified
     * 947 open recipe promises coins to the backpack (varbit 45158 = 1), so the
     * coins the 910 bank just pouched are moved into the real inventory through the
     * 910 {@code Inventory.addItem}. Counted; see notes/P5-router.md for the Bank
     * change that would make this unnecessary.
     */
    private void redirectPouchCoins(long pouchBefore) {
        long gained = player.getMoneyPouchValue() - pouchBefore;
        // COINS64: one bank withdrawal is one int stack, so a larger "gain" is not this path's to move.
        if (gained <= 0 || gained > Integer.MAX_VALUE) return;
        player.getMoneyPouch().setTotal(pouchBefore);
        if (player.getInventory().addItem(new Item(COINS, (int) gained))) coinPouchRedirects++;
        else player.getMoneyPouch().setTotal(pouchBefore + gained);
        observeMoneyPouch(); // either branch may have moved the total the counter shows
    }

    private void itemOnItem(Native950Actions.ItemOnItemAction action) {
        if (!bankOpen && Native950SpellTargets.item(player, action, (BACKPACK_INTERFACE << 16) | BACKPACK_ITEMS)) { observeInventory(); return; } // SKILLS11P2 magic: HUD spell -> backpack item
        if (bankOpen || action.sourceHash() != ((BACKPACK_INTERFACE << 16) | BACKPACK_ITEMS)
                || action.targetHash() != ((BACKPACK_INTERFACE << 16) | BACKPACK_ITEMS)
                || action.sourceSlot() == action.targetSlot()) {
            reject("Use both items from your backpack"); return;
        }
        Native950Containers.Snapshot state = containers.inventorySnapshot();
        if (!Native950ActionRouter.exactClaim(action.sourceItemId(), action.sourceSlot(), state)
                || !Native950ActionRouter.exactClaim(action.targetItemId(), action.targetSlot(), state)
                || changedInventorySlots.contains(action.sourceSlot()) || changedInventorySlots.contains(action.targetSlot())) {
            reject("One of those items has changed"); sendInventory(); return;
        }
        Item sourceInstance=player.getInventory().getItem(action.sourceSlot()),targetInstance=player.getInventory().getItem(action.targetSlot());
        Object itemController=player.getControlerManager().getControler();
        if (!player.getControlerManager().canUseItemOnItem(sourceInstance,targetInstance)) {
            reject("You cannot combine those items here"); return;
        }
        if(!router.playerMayAct()||player.isLocked()||player.closeInterfaceLocked||player.getNextWorldTile()!=null
                ||player.isNative950ForceMovementActive()||Native950Skilling.containers(player)!=containers
                ||itemController!=player.getControlerManager().getControler()
                ||sourceInstance!=player.getInventory().getItem(action.sourceSlot())||targetInstance!=player.getInventory().getItem(action.targetSlot())
                ||!state.same(containers.inventorySnapshot())) {
            reject("One of those items has changed");sendInventory();return;
        }
        if(Native950TutorialIslandLessons.pair(player,action.sourceSlot(),action.targetSlot())){observeInventory();return;}
        if(Native950LeagueRelics.handlesTransmuterUse(action.sourceItemId(),action.targetItemId())){
            int resource=action.sourceItemId()==Native950LeagueRelics.TRANSMUTER?action.targetItemId():action.sourceItemId();
            Native950LeagueRelics.previewTransmute(player,resource);observeInventory();return;
        }
        if(Native950FamiliarSpecials.handlesItemPair(action.sourceItemId(),action.targetItemId())){player.sendMessage(Native950FamiliarSpecials.useOnItem(player,action.sourceSlot(),action.sourceItemId(),action.targetSlot(),action.targetItemId()));observeInventory();return;} // SKILLS11 summoning: Winter Storage / Swallow Whole / Ophidian Incubation scroll on an item
        if(Native950MoleShield.pair(action.sourceItemId(),action.targetItemId())){if(Native950MoleShield.combine(player,action.sourceSlot(),action.targetSlot(),()->{walking();player.setRouteEvent(null);player.resetWalkSteps();}))transactions++;observeInventory();return;}
        if (Native950HerbloreAmulet.pair(action.sourceItemId(),action.targetItemId())) { walking();player.setRouteEvent(null);player.resetWalkSteps();if(Native950HerbloreAmulet.combine(player,action.sourceSlot(),action.targetSlot()))transactions++;observeInventory();return; }
        if (Native950HerbloreSkills15.pair(action.sourceItemId(),action.targetItemId())) { walking();player.setRouteEvent(null);player.resetWalkSteps();if(Native950HerbloreSkills15.combine(player,action.sourceSlot(),action.sourceItemId(),action.targetSlot(),action.targetItemId()))transactions++;observeInventory();return; } // SKILLS15 herblore: anchovy oil (sieve), imp repellent, troll potion mix directly
        if (Native950WoodcuttingScrimshaw.pair(action.sourceItemId(),action.targetItemId())) { walking();player.setRouteEvent(null);player.resetWalkSteps();if(Native950WoodcuttingScrimshaw.combine(player,action.sourceSlot(),action.targetSlot()))transactions++;observeInventory();return; }
        if(Native950CookingJuju.pair(action.sourceItemId(),action.targetItemId())){Native950CookingJuju.open(player,action.sourceSlot(),action.targetSlot(),()->{walking();player.setRouteEvent(null);player.resetWalkSteps();});observeInventory();return;}
        if(Native950CookingSkills15.pair(action.sourceItemId(),action.targetItemId())){walking();player.setRouteEvent(null);player.resetWalkSteps();Native950CookingSkills15.use(player,action.sourceSlot(),action.targetSlot());observeInventory();return;} // SKILLS15 cooking: gnome one-step combinations, raw bacon stacking
        if(Native950DgCrafting.pair(action.sourceItemId(),action.targetItemId())){Native950DgCrafting.use(player,action.sourceSlot(),action.targetSlot(),()->{walking();player.setRouteEvent(null);player.resetWalkSteps();});observeInventory();return;}
        if(Native950DgHerblore.pair(action.sourceItemId(),action.targetItemId())){Native950DgHerblore.use(player,action.sourceSlot(),action.targetSlot(),()->{walking();player.setRouteEvent(null);player.resetWalkSteps();});observeInventory();return;}
        if(Native950DgFletching.pair(action.sourceItemId(),action.targetItemId())){Native950DgFletching.use(player,action.sourceSlot(),action.targetSlot(),()->{walking();player.setRouteEvent(null);player.resetWalkSteps();});observeInventory();return;}
        if(Native950CraftingBowMaterials.pair(action.sourceItemId(),action.targetItemId())){Native950CraftingBowMaterials.use(player,action.sourceSlot(),action.targetSlot(),()->{walking();player.setRouteEvent(null);player.resetWalkSteps();});observeInventory();return;}
        if(Native950CraftingBowWax.pair(action.sourceItemId(),action.targetItemId())){Native950CraftingBowWax.use(player,action.sourceSlot(),action.targetSlot(),()->{walking();player.setRouteEvent(null);player.resetWalkSteps();});observeInventory();return;}
        if (Native950MasterworkBowProjects.pair(action.sourceItemId(),action.targetItemId())) { Native950MasterworkBowProjects.use(player,action.sourceSlot(),action.targetSlot(),()->{walking();player.setRouteEvent(null);player.resetWalkSteps();});observeInventory();return; }
        if (Native950ProductionGloves.pair(action.sourceItemId(),action.targetItemId())) { walking();player.setRouteEvent(null);player.resetWalkSteps();if(Native950ProductionGloves.combine(player,action.sourceSlot(),action.targetSlot()))transactions++;observeInventory();return; }
        if (Native950ProductionHeadwear.pair(action.sourceItemId(), action.targetItemId())) { walking(); if (Native950ProductionHeadwear.combine(player, action.sourceSlot(), action.sourceItemId(), action.targetSlot(), action.targetItemId())) transactions++; observeInventory(); return; }
        if(Native950OreBoxStorage.pair(action.sourceItemId(),action.targetItemId())){int boxSlot=Native950OreBoxStorage.box(action.sourceItemId())?action.sourceSlot():action.targetSlot();Native950OreBoxStorage.use(player,boxSlot,boxSlot==action.sourceSlot()?action.targetSlot():action.sourceSlot());observeInventory();return;}
        if (Native950WoodcuttingBox.pair(action.sourceItemId(),action.targetItemId())) { walking(); player.setRouteEvent(null); player.resetWalkSteps(); int boxSlot=Native950WoodcuttingBox.box(action.sourceItemId())?action.sourceSlot():action.targetSlot(); Native950WoodcuttingBox.use(player,boxSlot,boxSlot==action.sourceSlot()?action.targetSlot():action.sourceSlot()); observeInventory(); return; }
        if (Native950CraftingGemBags.pair(action.sourceItemId(), action.targetItemId())) { Native950Mining.interruptForBag(player); Native950CraftingGemBags.use(player, action.sourceSlot(), action.sourceItemId(), action.targetSlot(), action.targetItemId()); observeInventory(); return; }
        if(Native950FarmingSupplies.handlesPair(action.sourceItemId(),action.targetItemId())){walking();player.setRouteEvent(null);player.resetWalkSteps();if(Native950FarmingSupplies.combine(player,action.sourceSlot(),action.sourceItemId(),action.targetSlot(),action.targetItemId()))transactions++;observeInventory();return;}
        if(Native950ThievingGloves.handlesPair(action.sourceItemId(),action.targetItemId())){walking();player.setRouteEvent(null);player.resetWalkSteps();if(Native950ThievingGloves.repair(player,action.sourceSlot(),action.targetSlot()))transactions++;observeInventory();return;}
        if(Native950HunterImpBox.handlesUse(action.sourceItemId(),action.targetItemId())){Native950HunterImpBox.use(player,action.sourceSlot(),action.sourceItemId(),action.targetSlot(),action.targetItemId());observeInventory();return;} // SKILLS11P2 hunter: item on imp-in-a-box -> bank
        if(Native950ArchaeologyHooks.handlesUse(action.sourceItemId(),action.targetItemId())){Native950ArchaeologyHooks.use(player,action.sourceItemId(),action.targetItemId());observeInventory();return;} // BIG8P2 archaeology: cup of soil tea, relic combinations
        if(Native950HousingTea.handlesUse(action.sourceItemId(),action.targetItemId())){Native950HousingTea.use(player,action.sourceSlot(),action.sourceItemId(),action.targetSlot(),action.targetItemId());observeInventory();return;} // POH: house tea (wiki Cup of tea (player-owned house))
        if(Native950Pof.handlesUse(action.sourceItemId(),action.targetItemId())){Native950Pof.use(player,action.sourceSlot(),action.sourceItemId(),action.targetSlot(),action.targetItemId());observeInventory();return;} // BIG8 pof: animal name/trait re-rollers
        if(Native950PrayerAttuned.handlesPair(action.sourceItemId(),action.targetItemId())){walking();player.setRouteEvent(null);player.resetWalkSteps();if(Native950PrayerAttuned.useEssence(player,action.sourceItemId(),action.targetItemId())>0)transactions++;observeInventory();return;} // SKILLS11P2 prayer: ghostly essence on the ectoplasmator
        if(Native950SlayerHelmet.handlesLens(action.sourceItemId(),action.targetItemId())){walking();player.setRouteEvent(null);player.resetWalkSteps();if(Native950SlayerHelmet.attachLens(player,action.sourceItemId()==Native950SlayerHelmet.ENSOULED_LENS?action.sourceSlot():action.targetSlot()))transactions++;observeInventory();return;} // NECROFEATURES: ensouled lens -> slayer helmets
        if(Native950OccultistNecklaces.pair(action.sourceItemId(),action.targetItemId())){walking();player.setRouteEvent(null);player.resetWalkSteps();if(Native950OccultistNecklaces.combine(player,action.sourceItemId(),action.targetItemId()))transactions++;observeInventory();return;} // NECROFEATURES: occultist's hex/blood necklace
        if(Native950SlayerHelmetCrafting.handlesPair(action.sourceItemId(),action.targetItemId())){walking();player.setRouteEvent(null);player.resetWalkSteps();if(Native950SlayerHelmetCrafting.combine(player,action.sourceItemId(),action.targetItemId()))transactions++;observeInventory();return;} // SKILLS11 slayer: Slayer helmet assembly
        if(Native950BroochOfTheGods.handlesUse(action.sourceItemId(),action.targetItemId())){Native950BroochOfTheGods.use(player,action.sourceSlot(),action.targetSlot());observeInventory();return;}
        if(Native950GraceOfTheElves.handlesUse(action.sourceItemId(),action.targetItemId())){Native950GraceOfTheElves.use(player,action.sourceSlot(),action.targetSlot());observeInventory();return;}
        if(Native950Nexus.handlesUse(action.sourceItemId(),action.targetItemId())){Native950Nexus.use(player,action.sourceSlot(),action.sourceItemId(),action.targetSlot(),action.targetItemId());observeInventory();return;}
        if(Native950RunePouches.handlesUse(action.sourceItemId(),action.targetItemId())){Native950RunePouches.use(player,action.sourceSlot(),action.sourceItemId(),action.targetSlot(),action.targetItemId());observeInventory();return;}
        if(Native950PernixQuiver.handlesUse(action.sourceItemId(),action.targetItemId())){
            Native950PernixQuiver.use(player,action.sourceSlot(),action.sourceItemId(),action.targetSlot(),action.targetItemId());observeInventory();return;
        }
        if(Native950InventionItems.handlesUse(action.sourceItemId(),action.targetItemId())) {
            walking();player.setRouteEvent(null);player.resetWalkSteps();
            Native950InventionItems.use(player,action.sourceSlot(),action.sourceItemId(),action.targetSlot(),action.targetItemId());observeInventory();return;
        }
        if(Native950FletchingRecipes.grapple(action.sourceItemId(),action.targetItemId())) {
            walking();player.setRouteEvent(null);player.resetWalkSteps();
            if(Native950FletchingRecipes.tie(player,action.sourceItemId(),action.targetItemId()))transactions++;
            observeInventory();return;
        }
        if(Native950HoodedCapes.handlesPair(action.sourceItemId(),action.targetItemId())) {
            walking();player.setRouteEvent(null);player.resetWalkSteps();
            if(Native950HoodedCapes.attach(player,action.sourceSlot(),action.sourceItemId(),action.targetSlot(),action.targetItemId()))transactions++;
            observeInventory();return;
        }
        if(Native950RunecraftingBow.handlesPair(action.sourceItemId(),action.targetItemId())) {
            Native950RunecraftingBow.use(player,action.sourceSlot(),action.sourceItemId(),action.targetSlot(),action.targetItemId(),()->{walking();player.setRouteEvent(null);player.resetWalkSteps();});observeInventory();return;
        }
        if(Native950RunecraftingMasterwork.handlesPair(action.sourceItemId(),action.targetItemId())) { // Runecrafting: masterwork staff chain
            walking();player.setRouteEvent(null);player.resetWalkSteps();
            if(Native950RunecraftingMasterwork.combine(player,action.sourceItemId(),action.targetItemId()))transactions++;
            observeInventory();return;
        }
        if(Native950RunePouchCrafting.pair(action.sourceItemId(),action.targetItemId())) {
            walking();player.setRouteEvent(null);player.resetWalkSteps();
            if(Native950RunePouchCrafting.dye(player,action.sourceSlot(),action.sourceItemId(),action.targetSlot(),action.targetItemId()))transactions++;
            observeInventory();return;
        }
        if(Native950Dyes.handlesPair(action.sourceItemId(),action.targetItemId())) {
            walking();player.setRouteEvent(null);player.resetWalkSteps();
            if(Native950Dyes.use(player,action.sourceSlot(),action.sourceItemId(),action.targetSlot(),action.targetItemId()))transactions++;
            observeInventory();return;
        }
        if(Native950QuestHooks.handlesPair(player,action.sourceItemId(),action.targetItemId())){walking();player.setRouteEvent(null);player.resetWalkSteps();if(Native950QuestHooks.combine(player,action.sourceSlot(),action.sourceItemId(),action.targetSlot(),action.targetItemId()))transactions++;observeInventory();return;} // r6 quests
        if(Native950BossHooks.handlesPair(player,action.sourceItemId(),action.targetItemId())){walking();player.setRouteEvent(null);player.resetWalkSteps();if(Native950BossHooks.combine(player,action.sourceSlot(),action.sourceItemId(),action.targetSlot(),action.targetItemId()))transactions++;observeInventory();return;} // BOSSES C0 H12
        if (Native950RunecraftingExpansive.handlesPair(action.sourceItemId(),action.targetItemId())) {
            walking(); player.setRouteEvent(null); player.resetWalkSteps();
            if(Native950RunecraftingExpansive.combine(player,action.sourceItemId(),action.targetItemId()))transactions++;
            observeInventory(); return;
        }
        if (Native950RunecraftingHood.isFeed(action.sourceItemId(),action.targetItemId())) {
            if(!Native950RunecraftingHood.feed(player,action.sourceSlot(),action.sourceItemId(),action.targetSlot(),action.targetItemId(),()->{walking(); player.setRouteEvent(null); player.resetWalkSteps();}))
                reject("The wicked hood cannot absorb that item");
            observeInventory(); return;
        }
        if (Native950Fishing.loadsVessel(action.sourceItemId(), action.targetItemId())) {
            walking(); player.setRouteEvent(null); player.resetWalkSteps();
            Native950Fishing.loadVessel(player); observeInventory(); return;
        }
        if (Native950FiremakingBowFires.handles(action.sourceItemId(), action.targetItemId())) { walking(); player.setRouteEvent(null); player.resetWalkSteps(); Native950FiremakingBowFires.use(player, action.sourceItemId(), action.targetItemId()); observeInventory(); return; } // SKILLS15 firemaking: Barbarian bow fires
        int log = action.sourceItemId() == 590 ? action.targetItemId()
                : action.targetItemId() == 590 ? action.sourceItemId() : -1;
        int firelighter = Native950FiremakingCatalog.firelighterProduct(action.sourceItemId(), action.targetItemId());
        if(Native950CraftingFungal.pair(action.sourceItemId(),action.targetItemId())) {Native950CraftingFungal.use(player,action.sourceSlot(),action.targetSlot(),()->{walking();player.setRouteEvent(null);player.resetWalkSteps();});observeInventory();return;}
        java.util.List<Native950Production.Recipe> recipes = Native950Production.pair(action.sourceItemId(), action.targetItemId());
        java.util.List<Native950Production.Recipe> crafting = Native950Crafting.pair(action.sourceItemId(), action.targetItemId());
        java.util.List<Native950ProductionMenu.Choice> magic = Native950MagicUtility.pair(player,
                action.sourceItemId(), action.sourceSlot(), action.targetItemId(), action.targetSlot());
        if (!Native950Firemaking.isSupportedLog(log) && firelighter == 0 && recipes.isEmpty() && crafting.isEmpty() && magic.isEmpty()) {
            // Manual decanting is dose arithmetic, not a recipe: it runs only where nothing else claims the pair.
            Native950HerbloreDoses.Result decant = Native950HerbloreDoses.useSelected(player, action.sourceSlot(), action.sourceItemId(), action.targetSlot(), action.targetItemId(), ()->{walking();player.setRouteEvent(null);player.resetWalkSteps();});
            if (decant.handled) {
                if (!decant.accepted) { reject(decant.message); return; }
                if (decant.message != null) channel.write(Native950Packets.gameMessage(0, decant.message));
                transactions++; observeInventory(); return;
            }
            reject("That item combination is not available yet"); return;
        }
        walking(); player.setRouteEvent(null); player.resetWalkSteps();
        if (!crafting.isEmpty() && Native950CraftingSkills15.direct(player,Native950Crafting.inventoryChoices(player,crafting))) { observeInventory(); return; } // SKILLS15 crafting: no Make-X list -> craft once
        if (!crafting.isEmpty()) productionMenu.openChoices("Choose what to craft",Native950Crafting.inventoryChoices(player,crafting));
        else if (!recipes.isEmpty()) productionMenu.open("Choose what to make", recipes);
        else if (firelighter != 0) Native950FiremakingCatalog.applyFirelighter(player,action.sourceItemId(),action.targetItemId());
        else if (!magic.isEmpty()) productionMenu.openChoices("Cast a spell",magic);
        else com.rs.game.player.actions.firemaking.Firemaking.isFiremaking(player,
                new Item(action.sourceItemId(),1), new Item(action.targetItemId(),1));
        observeInventory();
    }

    private boolean selectedBackpackItem(int hash,int slot,int itemId) {
        if(bankOpen||hash!=((BACKPACK_INTERFACE<<16)|BACKPACK_ITEMS)) {
            reject("Select the item from your backpack"); return false;
        }
        if(!Native950ActionRouter.exactClaim(itemId,slot,containers.inventorySnapshot())||changedInventorySlots.contains(slot)) {
            reject("The selected item has changed");sendInventory();return false;
        }
        return true;
    }

    private int itemOnObjectMode(WorldObject object,int itemId) {
        if(Native950AchievementFaladorEasy.acceptsCheese(object,itemId))return Native950AchievementFaladorEasy.CHEESE_MODE;
        if(Native950AchievementShrubbery.accepts(player,object,itemId))return 9354;
        if(itemId==Native950Triskelion.KEY&&Native950Triskelion.handles(object,1))return 9312;
        if(Native950HarmonyPillars.acceptsItem(object,itemId))return 9311;
        if(Native950Prifddinas.acceptsItem(object,itemId))return 9310;
        if(Native950TutorialIslandLessons.handlesUse(player,itemId,object))return 950;
        if(Native950DgSmithing.acceptsItem(object,itemId))return 4;
        if(Native950Housing.acceptsItem(player,object,itemId))return 24;
        if(Native950RestlessGhost.acceptsItem(object,itemId))return 21;
        if(Native950WitchsPotion.acceptsItem(object,itemId))return 20;
        if(Native950QuestHooks.acceptsItemOnObject(player,object,itemId))return Native950QuestHooks.ITEM_ON_OBJECT_MODE; // QUESTS100: quest modules (player-aware)
        if(Native950BossHooks.acceptsItemOnObject(player,object,itemId))return Native950BossHooks.ITEM_ON_OBJECT_MODE; // BOSSES C0 H13: mode 61 (1-24 and 60 are taken)
        if(Native950FamiliarScrollTargets.acceptsItemOnObject(player,object,itemId))return Native950FamiliarScrollTargets.ITEM_ON_OBJECT_MODE; // SKILLS11P2 summoning: Multichop / Regrowth / Generate Compost
        if(Native950DruidicRitual.acceptsItem(object,itemId))return 19;
        if(Native950SlayerMogres.acceptsItem(object,itemId))return Native950SlayerMogres.ITEM_ON_OBJECT_MODE; // SKILLS11P2 slayer: fishing explosive on an ominous fishing spot
        if(Native950QuestIngredients.acceptsItem(object,itemId))return 17;
        if(Native950FarmingExtras.acceptsItem(object,itemId))return 18;
        if(Native950Pof.acceptsItemOnObject(player,object,itemId))return 170; // BIG8 pof (mode 170)
        if(Native950Prayer.acceptsItem(object,itemId))return 9;
        if(itemId==Native950PrayerCleansing.CRYSTAL&&Native950PrayerCleansing.handles(object,1))return 160; // SKILLS11P2 prayer: cleansing crystal used on the Corrupted Seren Stone
        if(Native950Ectofuntus.acceptsItem(object,itemId))return 10;
        if(Native950Prayer.cremates(player,object,itemId))return 11;
        if(Native950Farming.acceptsItem(object,itemId))return 5;
        if(Native950WoodcuttingMasterwork.accepts(object,itemId))return Native950WoodcuttingMasterwork.USE_MODE;
        if(Native950DivinationChronicles.accepts(object,itemId))return 185;
        if(Native950WildernessWebs.acceptsItemOnObject(player,object,itemId))return Native950WildernessWebs.ITEM_ON_OBJECT_MODE;
        if(Native950DivinationProteans.accepts(object,itemId))return Native950DivinationProteans.USE_MODE;
        if(Native950Construction.acceptsItem(object,itemId))return 6;
        if(Native950ProductionProteans.acceptsWell(object,itemId))return Native950ProductionProteans.WELL_USE_MODE;
        if(Native950HerbloreWater.acceptsItem(object,itemId))return 12;
        if(Native950ProductionPortables.accepts(object,itemId))return Native950ProductionPortables.ITEM_ON_OBJECT_MODE;
        if(Native950PortableFletcher.isFletcher(object))return Native950PortableFletcher.USE_MODE;
        if(Native950FletchingProjects.isBench(object))return 180; // unfinished Fletching projects and workbench menus
        // Crafting wiki pass: clay on a water source, materials on a Crafting station (mode 70; 1-24, 60, 61 are taken).
        // Runecrafting masterwork staff: masterwork pieces on an anvil, weapon breakdown on the dragonkin anvil (mode 71).
        if(Native950DgConstruction.acceptsItem(player,object,itemId))return Native950DgConstruction.USE_MODE;
        if(Native950DgFarming.acceptsItem(player,object,itemId))return Native950DgFarming.USE_MODE;
        if(Native950DgHerblore.accepts(player,object,itemId))return Native950DgHerblore.USE_MODE;
        if(Native950DgCooking.accepts(player,object,itemId))return Native950DgCooking.USE_MODE;
        if(Native950SmithingBowEssence.accepts(object,itemId))return Native950SmithingBowEssence.USE_MODE;
        if(Native950RunecraftingMasterwork.acceptsAnvilItem(object,itemId))return 71;
        if(Native950DgCrafting.ingredient(object,itemId))return 70;
        if(Native950CraftingWikiPass.acceptsItemOnObject(player,object,itemId))return 70;
        // Mode 10 is the Ectofuntus (merge round 1); the sawmill takes the next free number.
        if(Native950Sawmill.acceptsItem(object,itemId))return 14;
        if(Native950BankExtras.depositTarget(object))return Native950BankExtras.USE_ON_BANK_MODE; // bankui: use an item on a booth/chest/deposit box
        if(Native950Invention.isStation(object))return 7;
        if(Native950Archaeology.isStation(object)||Native950Archaeology.isStorage(object))return 8;
        if(object==null)return 0;
        if(Native950Cooking.isCookingObject(object)&&Native950Cooking.supportsRaw(itemId))return 1;
        if(Native950Churning.acceptsItem(object,itemId))return 13;
        if(Native950Firemaking.isFireObject(object)&&Native950Firemaking.isSupportedLog(itemId))return 2;
        if(Native950Runecrafting.isAltarItem(object,itemId))return 3;
        if(Native950Smithing.isStation(object)&&Native950Smithing.isInput(itemId))return 4;
        if(Native950Smithing.isForge(object)&&itemId==Native950SmithingUnfinished.ID)return 4; // SKILLS11 smithing: unfinished item on a forge heats it
        // Merge round 2: these two arrived numbered 10 and 11, which are the Ectofuntus and the
        // Prayer cremation from merge round 1 - the dispatch below is an if/else chain, so magic
        // shadowed both and cremation stopped working. They take the next free numbers instead.
        if(Native950MagicUtility.acceptsItem(object,itemId))return 15;
        if(Native950MagicUtility.acceptsClay(object,itemId))return 16;
        return 0;
    }

    private void itemOnObject(Native950Actions.ItemOnObjectAction action) {
        if(Native950SpellTargets.object(player,action)){observeInventory();return;} // SKILLS11P2 magic: HUD spell -> object
        if(!selectedBackpackItem(action.sourceHash(),action.sourceSlot(),action.sourceItemId()))return;
        if(!player.clientHasLoadedMapRegion()||Math.abs(action.x()-player.getX())>48||Math.abs(action.y()-player.getY())>48) {
            reject("That object is outside your loaded area");return;
        }
        WorldObject target=findObject(action.objectId(),action.x(),action.y());
        if(target==null){reject("That object is no longer there");return;}
        if(itemOnObjectMode(target,action.sourceItemId())==0){
            reject("Using "+content.items.get(action.sourceItemId()).name+" on "+target.getDefinitions().name+" has not been ported yet");return;
        }
        if(Native950DgFloor.throwsAtPuzzle(player,target,action.sourceItemId())){Runnable claim=Native950DgFloor.capturePuzzleThrow(player,target,action.sourceSlot(),action.sourceItemId());if(claim==null)return;walking();player.setRouteEvent(null);player.resetWalkSteps();claim.run();observeInventory();return;} // BIG8P2 dungeoneering: vile fish are thrown onto the ferret's island, not carried there
        if(Native950DgConstruction.acceptsItem(player,target,action.sourceItemId())&&!Native950DgConstruction.capture(player,target,action.sourceSlot(),action.sourceItemId()))return;
        if(Native950DgFarming.acceptsItem(player,target,action.sourceItemId())&&!Native950DgFarming.capture(player,target,action.sourceSlot(),action.sourceItemId()))return;
        if(Native950DgHerblore.accepts(player,target,action.sourceItemId())&&!Native950DgHerblore.capture(player,target,action.sourceSlot(),action.sourceItemId()))return;
        if(Native950DgCooking.accepts(player,target,action.sourceItemId())&&!Native950DgCooking.capture(player,target,action.sourceSlot(),action.sourceItemId()))return;
        if(Native950SmithingBowEssence.accepts(target,action.sourceItemId())&&!Native950SmithingBowEssence.capture(player,target,action.sourceSlot()))return;
        if(Native950AchievementEarthAltar.earth(target)&&!Native950AchievementEarthAltar.capture(player,target,action.sourceSlot(),action.sourceItemId()))return;
        walking();player.setRouteEvent(null);player.resetWalkSteps();
        WorldTile questStand=itemOnObjectMode(target,action.sourceItemId())==Native950QuestHooks.ITEM_ON_OBJECT_MODE?Native950QuestHooks.approachItem(player,target,action.sourceItemId()):null; // QUESTS10 waterfall-quest: a quest's item-use stand tile
        int count=RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER,player.getX(),player.getY(),player.getPlane(),player.getSize(),questStand!=null?new com.rs.game.route.strategy.FixedTileStrategy(questStand.getX(),questStand.getY()):Native950Triskelion.handles(target,1)?new com.rs.game.route.strategy.FixedTileStrategy(2786,3585):new ObjectStrategy(target),false);
        if(count<0||RouteFinder.lastIsAlternative()){reject("You cannot reach that object");return;}
        int[] xs=RouteFinder.getLastPathBufferX(),ys=RouteFinder.getLastPathBufferY();
        for(int step=count-1;step>=0;step--){int remaining=128-player.getWalkSteps().size();if(remaining<=0||!player.addWalkSteps(xs[step],ys[step],remaining,true))break;}
        pendingSkillEntry=questStand;pendingSkillObject=target;pendingItemOnObject=action;skillApproachTicks=0;
    }

    private void completeItemOnObject(WorldObject object,Native950Actions.ItemOnObjectAction action) {
        if(!selectedBackpackItem(action.sourceHash(),action.sourceSlot(),action.sourceItemId()))return;
        Item selected=player.getInventory().getItem(action.sourceSlot());
        if(selected==null||!Native950ItemState.supported(selected)){reject("That item's saved state is not supported here");return;}
        int selectedId=selected.getId(),selectedAmount=selected.getAmount();
        Native950ItemState selectedState=Native950ItemState.capture(selected);
        Object controller=player.getControlerManager().getControler();WorldTile origin=new WorldTile(player);
        if(!player.getControlerManager().handleItemOnObject(object,selected)) {
            reject("You cannot use that item here");return;
        }
        // Controllers may replace a session, target or inventory entry. The decoded click
        // still belongs to its original objects, even if replacements carry the same ids.
        if(player.getRealChannel()!=channel||!channel.isActive()||!player.isActive()||player.hasFinished()||player.isDead()
                ||player.isLocked()||player.getNextWorldTile()!=null||!origin.matches(player)
                ||player.getControlerManager().getControler()!=controller||!containers.ownsInventory(player)
                ||findObject(object.getId(),object.getX(),object.getY())!=object
                ||player.getInventory().getItem(action.sourceSlot())!=selected||selected.getId()!=selectedId||selected.getAmount()!=selectedAmount
                ||!Native950ItemState.supported(selected)||!selectedState.equals(Native950ItemState.capture(selected))) {
            reject("The selected item or target has changed");return;
        }
        int mode=itemOnObjectMode(object,action.sourceItemId());
        if(mode==Native950AchievementFaladorEasy.CHEESE_MODE){Native950AchievementFaladorEasy.feed(player,object,action.sourceSlot(),action.sourceItemId());}
        else if(mode==9354){Native950AchievementShrubbery.use(player,object,action.sourceSlot(),action.sourceItemId());}
        else if(mode==9310){Native950Prifddinas.object(player,object);}
        else if(mode==9311){Native950HarmonyPillars.plant(player,object);}
        else if(mode==9312){if(!Native950Triskelion.rewards(player).items.isEmpty()||Native950Triskelion.unlock(player,object,action.sourceSlot()))Native950TriskelionUi.open(player,object);}
        else if(mode==950){Native950TutorialIslandLessons.use(player,action.sourceSlot(),object);}
        else if(mode==24){Native950Housing.useItem(player,object,action.sourceSlot(),action.sourceItemId());}
        else if(mode==Native950ProductionProteans.WELL_USE_MODE){Native950ProductionProteans.useWell(player,object,action.sourceItemId());}
        else if(mode==1){
            if(Native950ProductionProteans.requestProtein(player,object,action.sourceItemId()))return;
            if(Native950Cooking.useOnStation(player,object,action.sourceItemId())){observeInventory();return;} // SKILLS15 cooking: gnome range steps; Fire page "You can't cook that on a fire."
            productionMenu.openChoices("Cook food",Native950Cooking.choices(player,object,action.sourceItemId()));
        } else if(mode==2){
            com.rs.game.player.actions.firemaking.defs.Log log=com.rs.game.player.actions.firemaking.defs.Log.forId(action.sourceItemId());
            if(Native950Firemaking.checkBonfire(player,log,object))player.getActionManager().setAction(new com.rs.game.player.actions.firemaking.Bonfire(log,object,false));
        } else if(mode==3){
            if(Native950AchievementEarthAltar.earth(object))Native950RunecraftingTravel.enterCaptured(player,object,Native950AchievementEarthAltar.consume(player,object,action.sourceSlot(),action.sourceItemId()));
            else if(!Native950Runecrafting.itemOnAltar(player,object,action.sourceItemId()))Native950Runecrafting.start(player,object);
            observeInventory();
        }
        else if(mode==4){if(Native950DgSmithing.acceptsItem(object,action.sourceItemId()))Native950DgSmithing.open(player,object,action.sourceItemId());else if(!Native950Smithing.useItem(player,object,action.sourceItemId()))forgeUi.open(Native950Smithing.choices(player,object),false,object);} // SKILLS11 smithing: unfinished item works/heats
        else if(mode==5)Native950Farming.use(player,object,action.sourceItemId());
        else if(mode==Native950WoodcuttingMasterwork.USE_MODE)Native950WoodcuttingMasterwork.sap(player,object,action.sourceSlot(),()->Native950FletchingMasterwork.unlocked(player));
        else if(mode==185)Native950DivinationChronicles.use(player,object,action.sourceItemId());
        else if(mode==Native950DivinationProteans.USE_MODE)Native950DivinationProteans.open(player,object,action.sourceSlot(),action.sourceItemId());
        else if(mode==6){if(!Native950ConstructionProteans.open(player,object,action.sourceItemId()))Native950HousingUi.openConstruction(player,object);}
        else if(mode==7)Native950InventionManufactureUi.open(player,object);
        else if(mode==9)Native950Prayer.startAltar(player,object,action.sourceItemId(),10000);
        else if(mode==Native950PortableFletcher.USE_MODE)Native950PortableFletcher.use(player,object,action.sourceItemId());
        else if(mode==180)Native950FletchingProjects.useItem(player,object,action.sourceItemId());
        else if(mode==Native950ProductionPortables.ITEM_ON_OBJECT_MODE)Native950ProductionPortables.open(player,object,action.sourceSlot(),action.sourceItemId(),productionMenu);
        else if(mode==160)Native950PrayerCleansing.start(player,object); // SKILLS11P2 prayer: crystal on the Seren Stone
        else if(mode==10){
            if(Native950Ectofuntus.isEctofuntus(object))Native950Ectofuntus.startWorship(player,object,action.sourceItemId(),10000);
            else Native950Ectofuntus.startGrind(player,object,action.sourceItemId(),Native950Ectofuntus.grindQuantity(player));
        }
        else if(mode==11)Native950Prayer.startCremation(player,object,action.sourceItemId(),10000);
        else if(mode==8)productionMenu.openChoices("Archaeology workbench",Native950Archaeology.choices(player,object));
        else if(mode==12)productionMenu.openChoices("Fill with water",Native950HerbloreWater.choices(player,object,action.sourceItemId()));
        else if(mode==Native950DgConstruction.USE_MODE){Native950DgConstruction.use(player,object,action.sourceSlot(),action.sourceItemId());observeInventory();}
        else if(mode==Native950DgFarming.USE_MODE){Native950DgFarming.plant(player,object,action.sourceSlot(),action.sourceItemId());observeInventory();}
        else if(mode==Native950DgHerblore.USE_MODE){Native950DgHerblore.use(player,object,action.sourceSlot(),action.sourceItemId());observeInventory();}
        else if(mode==Native950DgCooking.USE_MODE){Native950DgCooking.use(player,object,action.sourceSlot(),action.sourceItemId());observeInventory();}
        else if(mode==Native950SmithingBowEssence.USE_MODE){Native950SmithingBowEssence.open(player,object,action.sourceSlot());observeInventory();}
        else if(mode==71){Native950RunecraftingMasterwork.useOnAnvil(player,object,action.sourceItemId());observeInventory();}
        else if(mode==Native950BankExtras.USE_ON_BANK_MODE){if(Native950OreBoxStorage.box(action.sourceItemId())&&Native950BankDepositBox.accepts(object,1)){Native950OreBoxStorage.emptyBank(player,action.sourceItemId(),false);Native950OreBoxStorage.emptyBank(player,action.sourceItemId(),true);}else if(Native950CraftingGemBags.bag(action.sourceItemId()) && Native950BankDepositBox.accepts(object,1)) Native950CraftingGemBags.emptyBank(player,action.sourceItemId()); else Native950BankExtras.depositUsed(player,action.sourceSlot(),action.sourceItemId());sendInventory();} // bankui
        else if(mode==70){if(Native950DgCrafting.ingredient(object,action.sourceItemId()))Native950DgCrafting.open(player,object,action.sourceItemId());else productionMenu.openChoices("Choose what to craft",Native950CraftingWikiPass.itemOnObjectChoices(player,object,action.sourceItemId()));}
        else if(mode==13)productionMenu.openChoices("Churn dairy",Native950Churning.choices(player,object,action.sourceItemId()));
        else if(mode==14)productionMenu.openChoices("Process materials",Native950Sawmill.choices(player,object));
        else if(mode==15)productionMenu.openChoices("Charge orb",Native950MagicUtility.obeliskChoices(player,object,action.sourceItemId()));
        else if(mode==16)productionMenu.openChoices("Make a tablet",Native950MagicUtility.lecternChoices(player,object));
        else if(mode==21)Native950RestlessGhost.useItem(player,object,action.sourceSlot(),action.sourceItemId());
        else if(mode==19)Native950DruidicRitual.useItem(player,object,action.sourceSlot(),action.sourceItemId());
        else if(mode==Native950SlayerMogres.ITEM_ON_OBJECT_MODE){Native950SlayerMogres.useItem(player,object,action.sourceSlot(),action.sourceItemId());observeInventory();} // SKILLS11P2 slayer
        else if(mode==20)Native950WitchsPotion.useItem(player,object,action.sourceSlot(),action.sourceItemId());
        else if(mode==17)Native950QuestIngredients.useItem(player,object,action.sourceSlot(),action.sourceItemId());
        else if(mode==18)Native950FarmingExtras.useItem(player,object,action.sourceSlot(),action.sourceItemId());
        else if(mode==170){Native950Pof.useItemOnObject(player,object,action.sourceSlot(),action.sourceItemId());observeInventory();} // BIG8 pof
        else if(mode==Native950WildernessWebs.ITEM_ON_OBJECT_MODE){String refusal=Native950WildernessWebs.useItemOnObject(player,object,action.sourceItemId());if(refusal!=null)reject(refusal);}
        else if(mode==Native950QuestHooks.ITEM_ON_OBJECT_MODE)Native950QuestHooks.useItemOnObject(player,object,action.sourceSlot(),action.sourceItemId()); // r6 quests
        else if(mode==Native950BossHooks.ITEM_ON_OBJECT_MODE)Native950BossHooks.useItemOnObject(player,object,action.sourceSlot(),action.sourceItemId()); // BOSSES C0 H14
        else if(mode==Native950FamiliarScrollTargets.ITEM_ON_OBJECT_MODE){Native950FamiliarScrollTargets.useOnObject(player,object,action.sourceSlot(),action.sourceItemId());observeInventory();} // SKILLS11P2 summoning
        else reject("That item can no longer be used on this object");
    }

    private void itemOnNpc(Native950Actions.ItemOnNpcAction action) {
        if(Native950SpellTargets.npc(player,action)){observeInventory();return;} // SKILLS11P2 magic: HUD spell -> NPC
        if(!selectedBackpackItem(action.sourceHash(),action.sourceSlot(),action.sourceItemId()))return;
        if(npcView==null||!npcView.canInteract(player,action.index())){reject("That NPC is not visible or in range");return;}
        NPC target=World.getNPCs().get(action.index());
        if(target==null||target.hasFinished()||target.isDead()||target.isCantInteract()){reject("That NPC is no longer available");return;}
        // Renewing and firing a scroll are the two item-on-familiar interactions the Follower panel would own.
        if(Native950Familiars.isFamiliar(target)){
            walking();player.setRouteEvent(null);player.resetWalkSteps();
            if(Native950FletchingSkills15.beaverKnife(player,target,action.sourceItemId(),productionMenu)){observeInventory();return;} // SKILLS15 fletching: logs on your beaver fletch like a knife
            Native950Familiars.itemOnFamiliar(player,target,action.sourceSlot(),action.sourceItemId());observeInventory();return;
        }
        if(Native950FamiliarScrollStore.scrollOnCreature(player,target,action.sourceSlot(),action.sourceItemId())){observeInventory();return;} // SKILLS11P2 summoning: combat scroll on your opponent
        if(Native950ArchaeologyRelicSources.acceptsItemOnNpc(target,action.sourceItemId())){walking();player.setRouteEvent(null);player.resetWalkSteps();Native950ArchaeologyRelicSources.itemOnNpc(player,target,action.sourceItemId());observeInventory();return;} // BIG8P2 archaeology: relic hand-ins
        if(Native950LeaguesVarrock.acceptsBone(target,action.sourceItemId())) {
            walking();player.setRouteEvent(null);player.resetWalkSteps();
            Native950LeaguesVarrock.bone(player,target,action.sourceItemId());observeInventory();return;
        }
        if(Native950NedRope.acceptsWool(target,action.sourceItemId())) {
            walking();player.setRouteEvent(null);player.resetWalkSteps();
            int count=RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER,player.getX(),player.getY(),player.getPlane(),player.getSize(),new EntityStrategy(target),false);
            if(count<0||RouteFinder.lastIsAlternative()){reject("You cannot reach that NPC");return;}
            if(count==0){if(!Native950NedRope.useWool(player,target))reject("You cannot reach that NPC");observeInventory();return;}
            int[] xs=RouteFinder.getLastPathBufferX(),ys=RouteFinder.getLastPathBufferY();
            for(int step=count-1;step>=0;step--){int remaining=128-player.getWalkSteps().size();if(remaining<=0||!player.addWalkSteps(xs[step],ys[step],remaining,true))break;}
            pendingSkillNpc=target;pendingItemOnNpc=action;npcSkillOption=0;npcSkillApproachTicks=0;questBypassNpc=null;return;
        }
        if(Native950GoblinDiplomacy.acceptsItem(target,action.sourceItemId())) {
            walking();player.setRouteEvent(null);player.resetWalkSteps();
            Native950GoblinDiplomacy.useItem(player,target,action.sourceSlot(),action.sourceItemId());observeInventory();return;
        }
        if(Native950SeiryuFeather.owner(player,target,action.sourceItemId())!=null) {
            Native950SeiryuFeather.Claim claim=Native950SeiryuFeather.claim(player,target,action.sourceSlot(),action.sourceItemId(),()->npcView!=null&&npcView.canInteract(player,target.getIndex()));
            walking();player.setRouteEvent(null);player.resetWalkSteps();
            if(claim==null||!claim.current()){if(claim!=null)claim.retire();return;}pendingSeiryuFeather=claim;
            int count=RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER,player.getX(),player.getY(),player.getPlane(),player.getSize(),Native950NpcReach.strategy(target),false);
            if(count<0||RouteFinder.lastIsAlternative()){claim.retire();pendingSeiryuFeather=null;reject("You cannot reach that NPC");return;}
            if(count==0){completeItemOnNpc(target,action);return;}
            int[] xs=RouteFinder.getLastPathBufferX(),ys=RouteFinder.getLastPathBufferY();
            for(int step=count-1;step>=0;step--){int remaining=128-player.getWalkSteps().size();if(remaining<=0||!player.addWalkSteps(xs[step],ys[step],remaining,true))break;}
            pendingSkillNpc=target;pendingItemOnNpc=action;npcSkillOption=0;npcSkillApproachTicks=0;questBypassNpc=null;return;
        }
        if(Native950FishingRelease.accepts(target,action.sourceItemId())) {
            Native950FishingRelease.Claim claim=Native950FishingRelease.claim(player,target,action.sourceSlot(),action.sourceItemId(),()->npcView!=null&&npcView.canInteract(player,target.getIndex()));
            walking();player.setRouteEvent(null);player.resetWalkSteps();
            if(claim==null||!claim.current()){if(claim!=null)claim.retire();return;}pendingFishingRelease=claim;
            int count=RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER,player.getX(),player.getY(),player.getPlane(),player.getSize(),new EntityStrategy(target),false);
            if(count<0||RouteFinder.lastIsAlternative()){claim.retire();pendingFishingRelease=null;reject("You cannot reach that NPC");return;}
            if(count==0){completeItemOnNpc(target,action);return;}
            int[] xs=RouteFinder.getLastPathBufferX(),ys=RouteFinder.getLastPathBufferY();
            for(int step=count-1;step>=0;step--){int remaining=128-player.getWalkSteps().size();if(remaining<=0||!player.addWalkSteps(xs[step],ys[step],remaining,true))break;}
            pendingSkillNpc=target;pendingItemOnNpc=action;npcSkillOption=0;npcSkillApproachTicks=0;questBypassNpc=null;return;
        }
        if(Native950HerbloreSkills15.acceptsItemOnNpc(target,action.sourceItemId())){ // SKILLS15 herblore: a grimy herb on Zahur walks like a quest item-on-NPC
            walking();player.setRouteEvent(null);player.resetWalkSteps();
            int count=RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER,player.getX(),player.getY(),player.getPlane(),player.getSize(),Native950NpcReach.strategy(target),false);
            if(count<0||RouteFinder.lastIsAlternative()){reject("You cannot reach that NPC");return;}
            if(count==0){completeItemOnNpc(target,action);return;}
            int[] xs=RouteFinder.getLastPathBufferX(),ys=RouteFinder.getLastPathBufferY();
            for(int step=count-1;step>=0;step--){int remaining=128-player.getWalkSteps().size();if(remaining<=0||!player.addWalkSteps(xs[step],ys[step],remaining,true))break;}
            pendingSkillNpc=target;pendingItemOnNpc=action;npcSkillOption=0;npcSkillApproachTicks=0;questBypassNpc=null;return;
        }
        if(Native950QuestHooks.acceptsItemOnNpc(player,target,action.sourceItemId())||Native950BossHooks.acceptsItemOnNpc(player,target,action.sourceItemId())||Native950SlayerFinishingBlows.acceptsItem(player,target,action.sourceItemId())){ // SKILLS11P2 slayer: finishing items walk like this too; QUESTS100: walked to like item-on-object; controller processItemOnNPC on arrival (BOSSES C0 H15: or a boss module's claim)
            walking();player.setRouteEvent(null);player.resetWalkSteps();
            int count=RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER,player.getX(),player.getY(),player.getPlane(),player.getSize(),Native950NpcReach.strategy(target),false); // across a counter too
            if(count<0||RouteFinder.lastIsAlternative()){reject("You cannot reach that NPC");return;}
            if(count==0){completeItemOnNpc(target,action);return;}
            int[] xs=RouteFinder.getLastPathBufferX(),ys=RouteFinder.getLastPathBufferY();
            for(int step=count-1;step>=0;step--){int remaining=128-player.getWalkSteps().size();if(remaining<=0||!player.addWalkSteps(xs[step],ys[step],remaining,true))break;}
            pendingSkillNpc=target;pendingItemOnNpc=action;npcSkillOption=0;npcSkillApproachTicks=0;questBypassNpc=null;return;
        }
        if(Native950ChristmasActions.acceptsItemOnNpc(target,action.sourceItemId())){walking();player.setRouteEvent(null);player.resetWalkSteps();Native950ChristmasActions.useItemOnNpc(player,target,action.sourceSlot(),action.sourceItemId());observeInventory();return;} // Christmas NSSS donate
        if(Native950Pof.acceptsItemOnNpc(target,action.sourceItemId())){walking();player.setRouteEvent(null);player.resetWalkSteps();Native950Pof.useItemOnNpc(player,target,action.sourceSlot(),action.sourceItemId());observeInventory();return;} // BIG8 pof
        if(Native950Bankers.isBanker(target)){walking();player.setRouteEvent(null);player.resetWalkSteps();if(!Native950BankHooks.itemOnBanker(player,target,action.sourceSlot(),action.sourceItemId()))reject("You cannot reach that banker");return;} // BIG8P2 bankui: use an item on a bank NPC deposits it (wiki "Bank")
        if(Native950WarriorsGuild.acceptsItem(target,action.sourceItemId())) {
            walking();player.setRouteEvent(null);player.resetWalkSteps();
            Native950WarriorsGuild.useItem(player,target,action.sourceSlot(),action.sourceItemId());return;
        }
        if(Native950Leprechaun.isLeprechaun(target)) {
            Native950Leprechaun.UseClaim claim=Native950Leprechaun.claim(player,target,action.sourceSlot(),action.sourceItemId(),()->npcView!=null&&npcView.canInteract(player,target.getIndex()));
            walking();player.setRouteEvent(null);player.resetWalkSteps();
            if(claim==null||!claim.current())return;pendingLeprechaunUse=claim;
            int count=RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER,player.getX(),player.getY(),player.getPlane(),player.getSize(),Native950NpcReach.strategy(target),false);
            if(count<0||RouteFinder.lastIsAlternative()){claim.retire();pendingLeprechaunUse=null;reject("You cannot reach that NPC");return;}
            if(count==0){completeItemOnNpc(target,action);return;}
            int[] xs=RouteFinder.getLastPathBufferX(),ys=RouteFinder.getLastPathBufferY();
            for(int step=count-1;step>=0;step--){int remaining=128-player.getWalkSteps().size();if(remaining<=0||!player.addWalkSteps(xs[step],ys[step],remaining,true))break;}
            pendingSkillNpc=target;pendingItemOnNpc=action;npcSkillOption=0;npcSkillApproachTicks=0;questBypassNpc=null;return;
        }
        java.util.List<Native950Production.Recipe> hides=Native950CraftingFourthPass.hideRecipes(target,action.sourceItemId());
        if(!hides.isEmpty()) {
            walking(); player.setRouteEvent(null); player.resetWalkSteps();
            java.util.List<Native950ProductionMenu.Choice> choices=new java.util.ArrayList<>();
            for(Native950ProductionMenu.Choice choice:Native950CraftingFourthPass.tannerChoices(player,target))
                if(hides.contains(choice.recipe()))choices.add(choice);
            productionMenu.openChoices("Tan hides",choices);return;
        }
        java.util.List<Native950ProductionMenu.Choice> spells=Native950MagicTargetSpells.choices(player,target,action.sourceItemId());
        if(!spells.isEmpty()){walking();player.setRouteEvent(null);player.resetWalkSteps();productionMenu.openChoices("Cast a spell",spells);return;}
        reject("Using "+content.items.get(action.sourceItemId()).name+" on "+target.getName()+" has not been ported yet");
    }


    /** QUESTS100: a quest module's item-on-NPC next to the NPC: exact item claim, controller processItemOnNPC, identity re-check. */
    private void completeItemOnNpc(NPC target,Native950Actions.ItemOnNpcAction action) {
        if(pendingSeiryuFeather!=null){Native950SeiryuFeather.Claim claim=pendingSeiryuFeather;
            try{if(claim.npc==target&&claim.slot==action.sourceSlot()&&action.sourceItemId()==314)claim.complete(()->pendingSeiryuFeather==claim);}
            finally{claim.retire();if(pendingSeiryuFeather==claim)pendingSeiryuFeather=null;}observeInventory();return;}
        if(pendingFishingRelease!=null){Native950FishingRelease.Claim claim=pendingFishingRelease;
            try{if(claim.npc==target&&claim.slot==action.sourceSlot()&&claim.id==action.sourceItemId())claim.complete(()->pendingFishingRelease==claim);}
            finally{claim.retire();if(pendingFishingRelease==claim)pendingFishingRelease=null;}observeInventory();return;}
        if(pendingLeprechaunUse!=null){Native950Leprechaun.UseClaim claim=pendingLeprechaunUse;
            try{if(claim.npc==target&&claim.slot==action.sourceSlot()&&claim.id==action.sourceItemId())claim.complete(()->pendingLeprechaunUse==claim);}
            finally{claim.retire();if(pendingLeprechaunUse==claim)pendingLeprechaunUse=null;}observeInventory();return;}
        if(!selectedBackpackItem(action.sourceHash(),action.sourceSlot(),action.sourceItemId()))return;
        Item selected=player.getInventory().getItem(action.sourceSlot());
        if(selected==null){reject("The selected item has changed");return;}
        if(Native950NedRope.acceptsWool(target,action.sourceItemId())){if(!Native950NedRope.useWool(player,target))reject("You cannot reach that NPC");observeInventory();return;}
        if(!Native950QuestHooks.acceptsItemOnNpc(player,target,action.sourceItemId())&&!Native950BossHooks.acceptsItemOnNpc(player,target,action.sourceItemId())&&Native950SlayerFinishingBlows.acceptsItem(player,target,action.sourceItemId())){Native950SlayerFinishingBlows.useItem(player,target,action.sourceSlot(),action.sourceItemId());observeInventory();return;} // SKILLS11P2 slayer: finishing blow
        Object controller=player.getControlerManager().getControler();
        if(!player.getControlerManager().processItemOnNPC(target,selected)){reject("You cannot use that item here");return;}
        if(player.getControlerManager().getControler()!=controller||player.getInventory().getItem(action.sourceSlot())!=selected||selected.getId()!=action.sourceItemId()
                ||npcView==null||!npcView.canInteract(player,target.getIndex())||World.getNPCs().get(target.getIndex())!=target||target.hasFinished()||target.isDead()){
            reject("The selected item or NPC has changed");return;
        }
        if(Native950BlastFurnace.ordan(player,target,action.sourceSlot(),action.sourceItemId())){observeInventory();return;} // SKILLS11P2 smithing: Ordan unnotes ores
        if(Native950HerbloreSkills15.acceptsItemOnNpc(target,action.sourceItemId())){Native950HerbloreSkills15.itemOnNpc(player,target,action.sourceSlot(),action.sourceItemId());observeInventory();return;} // SKILLS15 herblore: a grimy herb on Zahur
        if(!Native950QuestHooks.acceptsItemOnNpc(player,target,action.sourceItemId())&&Native950BossHooks.acceptsItemOnNpc(player,target,action.sourceItemId())){Native950BossHooks.useItemOnNpc(player,target,action.sourceSlot(),action.sourceItemId());observeInventory();return;} // BOSSES C0 H15: a boss module's use (the quest modules keep first claim)
        Native950QuestHooks.useItemOnNpc(player,target,action.sourceSlot(),action.sourceItemId());observeInventory();
    }

    private void backpack(Native950Actions.InterfaceAction action, Native950ActionRouter.Binding binding) {
        Native950Containers.Snapshot inventory = containers.inventorySnapshot();
        if (!Native950ActionRouter.exactClaim(action.itemId(), action.slot(), inventory)) {
            reject("The item in that slot has changed"); sendInventory(); return;
        }
        // Cache backpack onOp 1620 does not move the actor before the sender:
        // the original item ID was required above, unlike bank deposit prediction.
        Native950ItemCatalog.Entry item = content.items.get(action.itemId());
        int cacheOption = Native950Nexus.nexus(action.itemId()) ? Native950Nexus.cacheOption(action.option()) : Native950InventoryMenu.ordinaryCacheOption(action.option());
        int packetId = action.option() == Native950ActionRouter.NATIVE_EXAMINE_OPTION ? Native950ActionRouter.packetIdFor(action.option()) : (cacheOption > 0 ? Native950ActionRouter.packetIdFor(cacheOption) : -1);
        if (packetId < 0) { reject("That item action is not available yet"); return; }
        if (action.option() == Native950ActionRouter.NATIVE_EXAMINE_OPTION && Native950SmithingMasterwork.examine(player.getInventory().getItem(action.slot())) != null) { channel.write(Native950Packets.gameMessage(0, Native950SmithingMasterwork.examine(player.getInventory().getItem(action.slot())))); return; } // SKILLS11P2 smithing: fold/rivet counts
        if (action.option() == Native950ActionRouter.NATIVE_EXAMINE_OPTION && Native950FletchingUnfinished.marked(player.getInventory().getItem(action.slot()))) { channel.write(Native950Packets.gameMessage(0, Native950FletchingUnfinished.examine(player.getInventory().getItem(action.slot())))); return; }
        if (action.option() == Native950ActionRouter.NATIVE_EXAMINE_OPTION && Native950SmithingUnfinished.marked(player.getInventory().getItem(action.slot()))) { channel.write(Native950Packets.gameMessage(0, Native950SmithingUnfinished.examine(player, player.getInventory().getItem(action.slot())))); return; } // SKILLS11 smithing: unfinished item heat/progress/XP examine
        if (action.option() == Native950ActionRouter.NATIVE_EXAMINE_OPTION) {
            Native950ActionRouter.Outcome outcome = router.button(binding, packetId, action.slot(), action.itemId());
            if (!outcome.accepted) reject(outcome.reason);
            return;
        }
        if (item != null && Native950WoodcuttingItems.handlesBankItem(action.itemId(), item.option(cacheOption))) {
            Native950WoodcuttingItems.empty(player, action.itemId(), bankOpen, action.slot());
            observeInventory(); return;
        }
        if (bankOpen && item != null && action.itemId() == Native950CraftingPerks.MEASURE && "Empty".equalsIgnoreCase(item.option(cacheOption))) { Native950CraftingMeasure.emptyBank(player); sendBank(); observeInventory(); return; }
        if (bankOpen) { reject("That item action is not available here"); return; }
        if (Native950QuestScene.active(player)) { reject("You cannot do that during this scene"); return; } // QUESTS100: a narrated scene holds the player
        if (changedInventorySlots.contains(action.slot())) { reject("That item has changed"); sendInventory(); return; }
        int equipmentOption = Native950InventoryMenu.equipmentCacheOption(player, action.itemId(), action.option());
        if (equipmentOption > 0) {
            if(Native950BroochOfTheGods.requestEquip(player,action.slot(),action.itemId(),equipmentOption))return;
            if(Native950GraceOfTheElves.requestEquip(player,action.slot(),action.itemId(),equipmentOption))return;
            Native950EquipmentActions.Result outcome = Native950EquipmentActions.equip(player, containers, action.slot(), action.itemId(), equipmentOption);
            if (!outcome.accepted) { reject(outcome.reason); return; }
            Native950DeathProtection.respiteEquipped(player); // Death: a sign of respite extends a standing grave.
            // A gear swap changes the loadout, not the player's route or combat target.
            observeEquipment("Equipped"); return;
        }
        if(item!=null&&Native950RingDuelling.handles(action.itemId(),item.option(cacheOption))){Native950RingDuelling.item(player,action.slot(),false,action.itemId(),item.option(cacheOption));observeInventory();return;}
        if(item!=null&&Native950JewelleryTeleports.handles(action.itemId(),item.option(cacheOption))){Native950JewelleryTeleports.item(player,action.slot(),false,action.itemId(),item.option(cacheOption));observeInventory();return;} // DIALOGUE-UI: glory/games/skills/combat/wealth Rub on the 720 window
        if(item!=null&&Native950TokKulZo.handles(action.itemId(),item.option(cacheOption))){Native950TokKulZo.item(player,action.slot(),false,action.itemId(),item.option(cacheOption));observeInventory();return;} // TokKul-Zo: Teleport list, Check-charge
        if(item!=null&&Native950Triskelion.handles(action.itemId(),item.option(cacheOption))){Native950Triskelion.item(player,action.slot(),action.itemId(),item.option(cacheOption));observeInventory();return;}
        if(item!=null&&Native950RunecraftingSkills15Items.handles(action.itemId(),item.option(cacheOption))){walking();player.setRouteEvent(null);player.resetWalkSteps();Native950RunecraftingSkills15Items.item(player,action.slot(),action.itemId(),item.option(cacheOption));observeInventory();return;} // SKILLS15 runecrafting: tablets Break, talisman Locate, attuner Teleport, wicked hood + token options
        if(item!=null&&Native950AncientEffigies.handles(action.itemId(),item.option(cacheOption))){Native950AncientEffigies.item(player,action.slot(),action.itemId(),item.option(cacheOption));observeInventory();return;}
        if(item!=null&&Native950BroochOfTheGods.inventory(player,action.slot(),action.itemId(),item.option(cacheOption))){observeInventory();return;}
        if(item!=null&&Native950GraceOfTheElves.inventory(player,action.slot(),action.itemId(),item.option(cacheOption))){observeInventory();return;}
        if(Native950EnhancedExcalibur.inventory(player,action)){observeInventory();return;}
        if(Native950RunecraftingExpansive.handlesOption(action.itemId())&&item!=null){
            walking(); player.setRouteEvent(null); player.resetWalkSteps();
            if(!Native950RunecraftingExpansive.option(player,action.slot(),action.itemId(),item.option(cacheOption))){reject("That item action is not available yet");return;}
            transactions++; observeInventory(); return;
        }
        if(item!=null&&Native950DgCrafting.handles(action.itemId(),item.option(cacheOption))){Native950DgCrafting.item(player,action.slot(),()->{walking();player.setRouteEvent(null);player.resetWalkSteps();});observeInventory();return;}
        if(item!=null&&Native950DgHerblore.handles(action.itemId(),item.option(cacheOption))){Native950DgHerblore.item(player,action.slot(),item.option(cacheOption),()->{walking();player.setRouteEvent(null);player.resetWalkSteps();});observeInventory();return;}
        if(item!=null&&Native950DgFletching.handles(action.itemId(),item.option(cacheOption))){Native950DgFletching.item(player,action.slot(),()->{walking();player.setRouteEvent(null);player.resetWalkSteps();});observeInventory();return;}
        if(item!=null&&Native950FletchingProjects.handlesItem(action.itemId(),item.option(cacheOption))){walking();player.setRouteEvent(null);player.resetWalkSteps();Native950FletchingProjects.item(player,action.slot(),action.itemId(),item.option(cacheOption));observeInventory();return;}
        if(item!=null&&Native950SmithingMasterwork.handlesOption(action.itemId(),item.option(cacheOption))){walking();player.setRouteEvent(null);player.resetWalkSteps();if(Native950SmithingMasterwork.option(player,action.slot(),action.itemId(),item.option(cacheOption)))transactions++;observeInventory();return;} // SKILLS11P2 smithing: Apply Rivets, scroll of efficiency, autoheater mode, luminite injector
        if(item!=null&&Native950RunecraftingArmour.handles(action.itemId(),item.option(cacheOption))) {
            Native950RunecraftingArmour.open(player,action.slot(),()->{walking();player.setRouteEvent(null);player.resetWalkSteps();});observeInventory();return;
        }
        if(item!=null&&Native950RunecraftingBow.handlesItem(action.itemId(),cacheOption)) {
            Native950RunecraftingBow.open(player,action.slot(),action.itemId(),()->{walking();player.setRouteEvent(null);player.resetWalkSteps();});observeInventory();return;
        }
        if(item!=null&&Native950RunecraftingMasterwork.handlesOption(action.itemId(),item.option(cacheOption))){ // Runecrafting: masterwork staff chain
            walking(); player.setRouteEvent(null); player.resetWalkSteps();
            if(Native950RunecraftingMasterwork.option(player,action.itemId(),item.option(cacheOption)))transactions++;
            observeInventory(); return;
        }
        if(item!=null&&Native950Pof.handlesItem(action.itemId(),item.option(cacheOption))){walking();player.setRouteEvent(null);player.resetWalkSteps();Native950Pof.item(player,action.slot(),action.itemId(),item.option(cacheOption));observeInventory();return;} // BIG8 pof
        if(Native950RunecraftingPouches.handles(action.itemId())){
            walking(); player.setRouteEvent(null); player.resetWalkSteps();
            if(!Native950RunecraftingPouches.menu(player,action.slot(),action.itemId(),cacheOption)){reject("That pouch action has not been ported yet");return;}
            transactions++; observeInventory(); return;
        }
        if(item!=null&&Native950PortArea.handlesItem(action.itemId(),item.option(cacheOption))){walking();player.setRouteEvent(null);player.resetWalkSteps();Native950PortArea.item(player,action.slot(),action.itemId(),item.option(cacheOption));return;} // BIG8 ports: Captain's Log
        if(item!=null&&Native950AgilityCodices.handlesItem(action.itemId(),item.option(cacheOption))){walking();player.setRouteEvent(null);player.resetWalkSteps();Native950AgilityCodices.convert(player);observeInventory();return;}
        if(item!=null&&Native950AgilityToys.handlesItem(action.itemId(),item.option(cacheOption))){walking();player.setRouteEvent(null);player.resetWalkSteps();Native950AgilityToys.item(player,action.slot(),action.itemId(),item.option(cacheOption));observeInventory();return;} // SKILLS11P2 agility: toy mouse, clockwork suit, silverhawk feathers
        if (action.itemId() == Native950CraftingPerks.MEASURE) {
            Native950CraftingPerks.verify(); String measureOption = Native950CraftingMeasure.inventoryOption(action.option());
            if (measureOption != null) { Native950CraftingMeasure.item(player, action.slot(), false, measureOption, productionMenu); observeInventory(); return; }
        }
        if (item != null && Native950InventoryMenu.currencyCacheOption(action.itemId(), action.option()) == cacheOption
                && (Native950CurrencyPouch.handlesItem(action.itemId(), item.option(cacheOption))
                || Native950PremiumCurrencyPouch.handles(action.itemId(), item.option(cacheOption)))) {
            cancelConversations(); Native950BankHooks.cancelInput(player);
            if (Native950PremiumCurrencyPouch.handles(action.itemId(), item.option(cacheOption)))
                Native950PremiumCurrencyPouch.item(player, action.itemId(), item.option(cacheOption));
            else Native950CurrencyPouch.item(player, action.itemId(), item.option(cacheOption));
            observeInventory(); return;
        }
        // Translate the verified special-menu captions before admitting only Slayer travel options.
        String slayerTravelOption = item == null ? null : Native950InventoryMenu.slayerTeleportOption(action.itemId(), action.option());
        if (slayerTravelOption != null) {
            walking(); player.setRouteEvent(null); player.resetWalkSteps();
            Native950SlayerTeleports.item(player, action.itemId(), slayerTravelOption);
            observeInventory(); return;
        }
        if (item != null && Native950LeagueRelics.handlesItem(action.itemId(), item.option(cacheOption))) {
            walking(); player.setRouteEvent(null); player.resetWalkSteps();
            Native950LeagueRelics.item(player, action.slot(), action.itemId(), item.option(cacheOption));
            observeInventory(); return;
        }
        if (item != null && Native950FeatherPack.handles(action.itemId(), item.option(cacheOption))) {
            Native950FeatherPack.open(player, action.slot(), item.option(cacheOption));
            observeInventory(); return;
        }
        if((!Native950InventoryMenu.usesOrdinaryOperations(action.itemId()) && action.itemId() != Native950CraftingPerks.MEASURE && !Native950Nexus.nexus(action.itemId())) || item==null || item.option(cacheOption)==null){reject("That special item menu action has not been ported yet");return;}
        if ("Light".equalsIgnoreCase(item.option(cacheOption)) && Native950Firemaking.isSupportedLog(action.itemId())) {
            walking(); player.setRouteEvent(null); player.resetWalkSteps();
            com.rs.game.player.actions.firemaking.Firemaking.isFiremaking(player, action.itemId());
            observeInventory();
            return;
        }
        String itemOption = item.option(cacheOption);
        if(Native950LodestoneCharges.handles(action.itemId(),itemOption)){walking();player.setRouteEvent(null);player.resetWalkSteps();Native950LodestoneCharges.activate(player,channel,action.slot());observeInventory();return;}
        if(Native950TutorialIslandLessons.handlesItem(player,action.itemId(),itemOption)){walking();player.setRouteEvent(null);player.resetWalkSteps();Native950TutorialIslandLessons.item(player,action.slot(),itemOption);observeInventory();return;}
        if(Native950DgRing.handles(action.itemId(),itemOption)){Native950DgRing.open(player,action.slot(),()->{walking();player.setRouteEvent(null);player.resetWalkSteps();});return;}
        if(Native950HoardstalkerRingUi.handles(action.itemId(),itemOption)){walking();player.setRouteEvent(null);player.resetWalkSteps();Native950HoardstalkerRingUi.open(player,action.slot());return;}
        if (Native950FletchingDraconic.handles(action.itemId(),itemOption)) { Native950FletchingDraconic.open(player,action.slot(),()->{walking();player.setRouteEvent(null);player.resetWalkSteps();}); observeInventory(); return; }
        if (Native950CraftingLongProjects.handles(action.itemId(),itemOption)) { Native950CraftingLongProjects.open(player,action.slot(),()->{walking();player.setRouteEvent(null);player.resetWalkSteps();}); observeInventory(); return; }
        if(Native950CraftingBowProjects.handles(action.itemId(),itemOption)){Native950CraftingBowProjects.open(player,action.slot(),()->{walking();player.setRouteEvent(null);player.resetWalkSteps();});return;}
        if(Native950CraftingBowMaterials.handles(action.itemId(),itemOption)){Native950CraftingBowMaterials.item(player,action.slot(),itemOption,()->{walking();player.setRouteEvent(null);player.resetWalkSteps();});observeInventory();return;}
        if(Native950CraftingBowWax.handles(action.itemId(),itemOption)){Native950CraftingBowWax.empty(player,action.slot(),()->{walking();player.setRouteEvent(null);player.resetWalkSteps();});observeInventory();return;}
        if(Native950MasterworkBowProjects.handles(action.itemId(),itemOption)){Native950MasterworkBowProjects.open(player,action.slot(),()->{walking();player.setRouteEvent(null);player.resetWalkSteps();});return;}
        if(Native950SafecrackingGuild.handlesItem(action.itemId(),itemOption)){walking();Native950SafecrackingGuild.inspect(player,action.slot());observeInventory();return;}
        if(Native950CraftingScripture.handles(action.itemId(),itemOption)){walking();player.setRouteEvent(null);player.resetWalkSteps();Native950CraftingScripture.open(player,action.slot());observeInventory();return;}
        if(Native950WoodcuttingMasterwork.handles(action.itemId(),itemOption)){walking();player.setRouteEvent(null);player.resetWalkSteps();Native950WoodcuttingMasterwork.empty(player,action.slot());observeInventory();return;}
        if (Native950ProteanConversion.handles(action.itemId(),itemOption)) { walking();player.setRouteEvent(null);player.resetWalkSteps();Native950ProteanConversion.open(player,action.slot(),productionMenu);return; }
        if (Native950CraftingProtean.handles(action.itemId(),itemOption)) { walking();player.setRouteEvent(null);player.resetWalkSteps();Native950CraftingProtean.item(player,action.slot());return; }
        if (Native950ProductionProteans.handles(action.itemId(),itemOption)) { if("Mix".equalsIgnoreCase(itemOption)){walking();player.setRouteEvent(null);player.resetWalkSteps();}Native950ProductionProteans.item(player,action.slot(),itemOption);return; }
        if (Native950FletchingProtean.handles(action.itemId(), itemOption)) { walking();player.setRouteEvent(null);player.resetWalkSteps();Native950FletchingProtean.open(player,action.slot(),null);return; }
        if (Native950ProteanBoosts.handles(action.itemId(), itemOption)) { if(!"Check duration".equalsIgnoreCase(itemOption)){walking();player.setRouteEvent(null);player.resetWalkSteps();}Native950ProteanBoosts.item(player,action.slot(),itemOption);observeInventory();return; }
        if(Native950FarmingAmulet.handles(action.itemId(),itemOption)){walking();player.setRouteEvent(null);player.resetWalkSteps();Native950FarmingAmulet.item(player,action.slot(),false);observeInventory();return;}
        if(Native950FarmingNatureAmulet.handles(action.itemId(),itemOption)){walking();player.setRouteEvent(null);player.resetWalkSteps();Native950FarmingNatureAmulet.item(player,action.slot(),false,itemOption);observeInventory();return;}
        if (Native950ProductionHeadwear.handles(action.itemId(), itemOption)) { Native950ProductionHeadwear.item(player, action.slot(), action.itemId(), itemOption, false); observeInventory(); return; }
        if (Native950CraftingGemBags.handles(action.itemId(), itemOption)) { if(!"Inspect".equalsIgnoreCase(itemOption))Native950Mining.interruptForBag(player); Native950CraftingGemBags.item(player, action.slot(), itemOption, productionMenu); observeInventory(); return; }
        if (Native950CraftingPerks.handlesItem(action.itemId(), itemOption)) { walking(); player.setRouteEvent(null); player.resetWalkSteps(); Native950CraftingPerks.read(player, action.slot()); observeInventory(); return; }
        if (Native950FarmingSandSeed.handles(action.itemId(), itemOption)) { walking(); player.setRouteEvent(null); player.resetWalkSteps(); Native950FarmingSandSeed.plant(player, action.slot(), action.itemId()); observeInventory(); return; }
        if (Native950FarmingSkills15.handlesItem(action.itemId(), itemOption)) { walking(); player.setRouteEvent(null); player.resetWalkSteps(); Native950FarmingSkills15.item(player, action.slot(), action.itemId(), itemOption); observeInventory(); return; } // SKILLS15 farming: seedling Water / Salvage seed
        if (Native950ConstructionProficiency.handles(action.itemId(), itemOption)) { walking(); player.setRouteEvent(null); player.resetWalkSteps(); Native950ConstructionProficiency.read(player, action.slot()); observeInventory(); return; }
        if (Native950CraftingMeasure.handles(action.itemId(), itemOption)) { Native950CraftingMeasure.item(player, action.slot(), false, itemOption, productionMenu); observeInventory(); return; }
        if(Native950DropCleaners.handlesOption(action.itemId(),itemOption)){walking();player.setRouteEvent(null);player.resetWalkSteps();Native950DropCleaners.openSettings(player,action.itemId());return;}
        if (Native950FletchingKnife.handles(action.itemId(),itemOption)) { Native950FletchingKnife.check(player,player.getInventory().getItem(action.slot())); return; }
        if (Native950FletchingOfferings.handles(action.itemId(),itemOption)) { Native950FletchingOfferings.charge(player,false,action.slot()); return; } // SKILLS15 fletching: Fletcher's Offerings Charge
        if (Native950FletchingFenmoor.handlesItem(action.itemId(),itemOption)) { Native950FletchingFenmoor.open(player,action.slot()); observeInventory(); return; } // SKILLS15 fletching: totem reward bundles
        if (Native950SmithingHammer.handles(action.itemId(),itemOption)) { Native950SmithingHammer.check(player,player.getInventory().getItem(action.slot())); return; }
        if(Native950DragonfireShield.handles(action.itemId(),itemOption)){Native950DragonfireShield.item(player,action.slot(),false,itemOption);return;}
        if(Native950MoleShield.handles(action.itemId(),itemOption)){Native950MoleShield.item(player,action.slot(),false,itemOption,()->{walking();player.setRouteEvent(null);player.resetWalkSteps();});observeInventory();return;}
        if (Native950HerbloreAmulet.handles(action.itemId(),itemOption)) { Native950HerbloreAmulet.check(player,player.getInventory().getItem(action.slot()));return; }
        if (Native950WoodcuttingScrimshaw.handles(action.itemId(),itemOption)) { Native950WoodcuttingScrimshaw.option(player,action.slot(),false,itemOption);observeInventory();return; }
        if (Native950DivinationSkills15.handlesItem(action.itemId(),itemOption)) { Native950DivinationSkills15.item(player,action.slot(),false,itemOption);observeInventory();return; } // SKILLS15 divination: fading memory, Divination scrimshaws
        if (Native950ProductionGloves.handles(action.itemId(),itemOption)) { Native950ProductionGloves.check(player,player.getInventory().getItem(action.slot()));return; }
        if (Native950ThievingGloves.handles(action.itemId(),itemOption)) { if(action.itemId()==Native950ThievingGloves.GLOVES){walking();player.setRouteEvent(null);player.resetWalkSteps();} Native950ThievingGloves.check(player,player.getInventory().getItem(action.slot())); return; }
        if (Native950CraftingChisel.handles(action.itemId(),itemOption)) { Native950CraftingChisel.check(player,player.getInventory().getItem(action.slot())); return; }
        if (Native950FiremakingPitchCan.handles(action.itemId(),itemOption)) { Native950FiremakingPitchCan.item(player,action.slot(),itemOption); observeInventory(); return; }
        if (Native950FiremakingTinderbox.handles(action.itemId(),itemOption)) { Native950FiremakingTinderbox.check(player,player.getInventory().getItem(action.slot())); return; }
        if(Native950GatheringDwarvenTools.handles(action.itemId(),itemOption)){walking();player.setRouteEvent(null);player.resetWalkSteps();Native950GatheringDwarvenTools.item(player,action.slot(),itemOption);observeInventory();return;}
        if (Native950FishingGloves.handles(action.itemId(),itemOption)) { Native950FishingGloves.inspect(player,player.getInventory().getItem(action.slot())); return; }
        if (Native950FishingOutfit.handlesItem(action.itemId(),itemOption)) { Native950FishingOutfit.open(player,action.slot(),action.itemId(),false); return; }
        if (Native950CollectorsInsignia.handles(action.itemId(),itemOption)) { Native950CollectorsInsignia.item(player,action.slot(),action.itemId(),itemOption,false); observeInventory(); return; }
        if(Native950PrayerAttuned.handlesItem(action.itemId(),itemOption)){Native950PrayerAttuned.checkCharges(player,action.itemId());return;} // SKILLS11P2 prayer: attuned ectoplasmator Check charges
        if(Native950DivinationProteans.handles(action.itemId(),itemOption)){Native950DivinationProteans.information(player);return;}
        if(Native950DivinationHall.handlesItem(action.itemId(),itemOption)){walking();player.setRouteEvent(null);player.resetWalkSteps();Native950DivinationHall.item(player,action.slot(),action.itemId(),itemOption);observeInventory();return;} // SKILLS11 divination: jar/bot Check, strand Teleport
        if(Native950ArchaeologyHooks.handlesItem(action.itemId(),itemOption)){Native950ArchaeologyHooks.item(player,action.slot(),action.itemId(),itemOption);observeInventory();return;} // BIG8 archaeology: soil box, buffs, relics, tetracompass (does not interrupt excavating)
        if(Native950FiremakingBoosts.handlesItem(action.itemId(),itemOption)){walking();player.setRouteEvent(null);player.resetWalkSteps();Native950FiremakingBoosts.item(player,action.slot(),action.itemId(),itemOption);observeInventory();return;} // Firemaking: Strike, Deploy/Extend brazier, Check charges
        if(Native950HousingTeleport.handlesTablet(action.itemId(),itemOption)){walking();player.setRouteEvent(null);player.resetWalkSteps();Native950HousingTeleport.tablet(player,action.slot(),itemOption);observeInventory();return;} // POH: Teleport to house tablet (Break / Inside / Outside)
        if(Native950HousingTutorial.handlesItem(action.itemId(),itemOption)){walking();player.setRouteEvent(null);player.resetWalkSteps();Native950HousingTutorial.item(player,action.slot(),action.itemId());observeInventory();return;}
        if(Native950LifeSigns.checkInventory(player,action.slot(),action.itemId(),cacheOption))return;
        if(Native950Clues.handlesItem(player,action.itemId(),cacheOption)) {
            walking();player.setRouteEvent(null);player.resetWalkSteps();
            Native950Clues.item(player,action.slot(),action.itemId(),cacheOption);observeInventory();return;
        }
        if(action.itemId()==952 && cacheOption==1 && Native950EliteClues.diggingHere(player)) {
            walking();player.setRouteEvent(null);player.resetWalkSteps();
            Native950EliteClues.item(player,action.slot(),action.itemId(),cacheOption);observeInventory();return;
        }
        if(action.itemId()==952 && cacheOption==1 && Native950HardClues.diggingHere(player)) {
            walking();player.setRouteEvent(null);player.resetWalkSteps();
            Native950HardClues.item(player,action.slot(),action.itemId(),cacheOption);observeInventory();return;
        }
        if(Native950MediumClues.handlesItem(player,action.itemId(),cacheOption)) {
            walking();player.setRouteEvent(null);player.resetWalkSteps();
            Native950MediumClues.item(player,action.slot(),action.itemId(),cacheOption);observeInventory();return;
        }
        if(Native950HardClues.handlesItem(player,action.itemId(),cacheOption)) {
            walking();player.setRouteEvent(null);player.resetWalkSteps();
            Native950HardClues.item(player,action.slot(),action.itemId(),cacheOption);observeInventory();return;
        }
        if(Native950EliteClues.handlesItem(player,action.itemId(),cacheOption)) {
            walking();player.setRouteEvent(null);player.resetWalkSteps();
            Native950EliteClues.item(player,action.slot(),action.itemId(),cacheOption);observeInventory();return;
        }
        if(Native950MasterClues.handlesItem(player,action.itemId(),cacheOption)) {
            walking();player.setRouteEvent(null);player.resetWalkSteps();
            Native950MasterClues.item(player,action.slot(),action.itemId(),cacheOption);observeInventory();return;
        }
        if(Native950XpLamps.handles(action.itemId(),itemOption)) {
            walking(); player.setRouteEvent(null); player.resetWalkSteps();
            Native950XpLamps.open(player,action.slot(),action.itemId());return;
        }
        if(Native950HoodedCapes.handles(action.itemId(),itemOption)) {
            cancelSkill();
            if(Native950HoodedCapes.detach(player,action.slot(),action.itemId(),itemOption))transactions++;
            observeInventory();return;
        }
        if(Native950SkillingPets.handles(action.itemId(),itemOption)) {
            cancelSkill();Native950SkillingPets.inspect(player,action.slot(),action.itemId());observeInventory();return;
        }
        // Coins carry "Add to pouch" at cache option 1 and "Add X to pouch" at option 2.
        if (pouchOption(action, itemOption)) return;
        if(Native950ChargePack.handles(action.itemId(),itemOption)) {
            walking();player.setRouteEvent(null);player.resetWalkSteps();
            Native950ChargePack.item(player,action.slot(),action.itemId(),itemOption);observeInventory();return;
        }
        if (Native950Toolbelt.isAddOption(itemOption)) {
            Native950Toolbelt.add(player,action.slot(),action.itemId(),itemOption);
            observeInventory(); return;
        }
        if(Native950EmptyThroneRoom.handles(action.itemId(),itemOption)){walking();player.setRouteEvent(null);player.resetWalkSteps();Native950EmptyThroneRoom.transmute(player,action.slot());observeInventory();return;}
        if(Native950DivinationLocations.handles(action.itemId(),itemOption)){walking();player.setRouteEvent(null);player.resetWalkSteps();Native950DivinationLocations.item(player,action.slot(),itemOption);observeInventory();return;}
        if(Native950DivinationShards.handles(action.itemId(),itemOption)){walking();player.setRouteEvent(null);player.resetWalkSteps();productionMenu.openChoices("Weave "+Native950Production.name(action.itemId()),Native950DivinationShards.choices(player,action.slot()));return;} // SKILLS15 divination: memory shard products (Make-X category 12063)
        if(Native950Divination.isWeavable(action.itemId(),cacheOption)){
            walking();player.setRouteEvent(null);player.resetWalkSteps();
            productionMenu.openChoices("Weave "+Native950Production.name(action.itemId()),Native950Divination.weaveChoices(player,action.slot(),action.itemId(),cacheOption));return;
        }
        if(Native950Divination.isChronicleFragment(action.itemId(),itemOption)){
            walking();player.setRouteEvent(null);player.resetWalkSteps();
            if(!Native950DivinationSkills15.offerOption(player,action.slot(),action.itemId(),itemOption)) reject("You cannot offer that chronicle fragment right now"); // SKILLS15 divination: transcript confirmations
            observeInventory();return;
        }
        if(Native950OreBox.handles(action.itemId(),itemOption)){
            if(!"Fill".equalsIgnoreCase(itemOption)&&!"Inspect".equalsIgnoreCase(itemOption)){walking();player.setRouteEvent(null);player.resetWalkSteps();}
            if("View metal bank".equalsIgnoreCase(itemOption))metalBank.open(null);
            else Native950OreBox.item(player,action.slot(),action.itemId(),itemOption);observeInventory();return;
        }
        if(Native950CrystalGeodes.handles(action.itemId(),itemOption)){walking();player.setRouteEvent(null);player.resetWalkSteps();Native950CrystalGeodes.item(player,action.slot(),itemOption);observeInventory();return;}
        if(Native950Geodes.handles(action.itemId(),itemOption)){
            walking();player.setRouteEvent(null);player.resetWalkSteps();
            Native950Geodes.item(player,action.slot(),action.itemId(),itemOption);observeInventory();return;
        }
        if(Native950WoodcuttingItems.handlesItem(action.itemId(),itemOption)){
            walking();player.setRouteEvent(null);player.resetWalkSteps();
            Native950WoodcuttingItems.item(player,action.slot(),action.itemId(),itemOption);observeInventory();return;
        }
        if(Native950RestlessGhost.handlesItem(action.itemId(),itemOption)){
            walking();player.resetWalkSteps();Native950RestlessGhost.useInventory(player,action.slot(),action.itemId());observeInventory();return;
        }
        if(Native950GoblinDiplomacy.handlesItem(action.itemId(),itemOption)){
            walking();player.resetWalkSteps();Native950GoblinDiplomacy.useInventory(player,action.slot(),action.itemId());observeInventory();return;
        }
        if(Native950VampyreSlayer.handlesItem(action.itemId(),itemOption)){
            walking();player.resetWalkSteps();Native950VampyreSlayer.useInventory(player,action.slot(),action.itemId());observeInventory();return;
        }
        if(Native950DruidicRitual.handlesItem(action.itemId(),itemOption)){
            walking();player.resetWalkSteps();Native950DruidicRitual.openScales(player,action.slot(),action.itemId());observeInventory();return;
        }
        if(Native950GofannonAmulet.handles(action.itemId(),itemOption)){walking();player.setRouteEvent(null);player.resetWalkSteps();Native950GofannonAmulet.use(player,action.slot(),false,itemOption);observeInventory();return;} // Gofannon amulet: Gain xp / Check
        if(Native950QuestHooks.handlesItem(player,action.itemId(),itemOption)){walking();player.resetWalkSteps();Native950QuestHooks.useInventory(player,action.slot(),action.itemId(),itemOption);observeInventory();return;} // QUESTS100: quest modules, then the standard quest lamps
        if(Native950BossHooks.handlesItem(player,action.itemId(),itemOption)){walking();player.resetWalkSteps();Native950BossHooks.useInventory(player,action.slot(),action.itemId(),itemOption);observeInventory();return;} // BOSSES C0 H16
        if(Native950NexusCrafting.handles(action.itemId(),itemOption)){Native950NexusCrafting.action(player,action.slot(),action.itemId());observeInventory();return;}
        if(Native950Nexus.handles(action.itemId(),itemOption)){Native950Nexus.action(player,action.slot(),action.itemId(),false,itemOption);observeInventory();return;}
        if(Native950RunePouches.handlesItem(action.itemId(),itemOption)){Native950RunePouches.item(player,action.slot(),action.itemId(),itemOption);observeInventory();return;}
        if(Native950PernixQuiver.handlesItem(action.itemId(),itemOption)){Native950PernixQuiver.item(player,action.slot(),action.itemId(),itemOption);observeInventory();return;}
        if(Native950AbilityUnlocks.handlesItem(action.itemId(),itemOption)){
            Native950AbilityUnlocks.read(player,action.slot(),action.itemId());observeInventory();return;
        }
        if(Native950PrayerCodex.handlesItem(action.itemId(),itemOption)){
            walking();player.setRouteEvent(null);player.resetWalkSteps();
            Native950PrayerCodex.read(player,action.slot(),action.itemId());observeInventory();return;
        }
        if(Native950InventionItems.handlesItem(action.itemId(),itemOption)){
            Native950InventionItems.inspect(player,action.slot(),action.itemId());return;
        }
        if(Native950InventionRefiner.handlesItem(action.itemId(),itemOption)){
            walking();player.setRouteEvent(null);player.resetWalkSteps();
            Native950InventionRefiner.item(player,action.slot(),action.itemId(),itemOption);observeInventory();return;
        }
        if(Native950InventionGizmos.handlesItem(action.itemId(),itemOption)){
            walking();player.setRouteEvent(null);player.resetWalkSteps();
            Native950InventionGizmos.item(player,action.slot(),action.itemId(),itemOption);return;
        }
        if(Native950Familiars.handlesItem(action.itemId(),itemOption)){
            walking();player.setRouteEvent(null);player.resetWalkSteps();
            Native950Familiars.item(player,action.slot(),action.itemId(),itemOption);observeInventory();return;
        }

        if(Native950Dungeoneering.handlesItem(action.itemId(),itemOption)){
            walking();player.setRouteEvent(null);player.resetWalkSteps();
            Native950Dungeoneering.item(player,action.itemId(),itemOption);return;
        }
        if(Native950Slayer.handlesItem(action.itemId(),itemOption)){
            Native950Slayer.item(player,action.itemId(),itemOption);return;
        }
        if(Native950Construction.handlesItem(action.itemId(),itemOption)){
            walking();player.setRouteEvent(null);player.resetWalkSteps();
            if(Native950Construction.PLAN_OPTION.equalsIgnoreCase(itemOption)){Native950Construction.learn(player,action.slot(),action.itemId());observeInventory();}
            else Native950ConstructionProteans.item(player,action.itemId());
            return;
        }
        if (Native950DeathProtection.handlesItem(action.itemId(),itemOption)) { // Death: scattered prayer powders.
            walking(); player.setRouteEvent(null); player.resetWalkSteps();
            if(Native950DeathProtection.scatter(player,containers,action.slot(),action.itemId()))transactions++;
            observeInventory(); return;
        }
        if ("Eat".equalsIgnoreCase(itemOption) && Native950DeathProtection.handlesFood(action.itemId())) { // Death: the fury shark's protect-item effect.
            if(Native950DeathProtection.eatFuryShark(player,containers,action.slot(),action.itemId()))transactions++;
            observeInventory(); return;
        }
        if ("Eat".equalsIgnoreCase(itemOption) && Native950CookingFood.stackable(action.itemId())) { String refusal = Native950CookingFood.eatStackable(player,action.slot(),action.itemId()); if (refusal != null) { reject(refusal); return; } transactions++; observeInventory(); return; } // SKILLS15 cooking: stackable food (magnetic minnow, biscuits) eats one from the stack; Native950Food admits only un-stackable rows
        if ("Eat".equalsIgnoreCase(itemOption)) {
            Native950Food.Result result = Native950Food.eat(player,containers,action.slot(),action.itemId());
            if (!result.accepted) { reject(result.reason); return; }
            transactions++; observeInventory(); return;
        }
        if (Native950HerbloreSkills11.handlesItem(action.itemId(),itemOption)) { // SKILLS11 herblore: weapon poison Apply, barbarian mix Drink
            String refusal = Native950HerbloreSkills11.item(player,action.slot(),action.itemId(),itemOption);
            if (refusal != null) { reject(refusal); return; }
            transactions++; observeInventory(); return;
        }
        if ("Drink".equalsIgnoreCase(itemOption) && Native950Powerbursts.handles(action.itemId())) { // QUICKWINS: powerbursts
            String refusal = Native950Powerbursts.drink(player,action.slot(),action.itemId());
            if (refusal != null) { reject(refusal); return; }
            transactions++; observeInventory(); return;
        }
        if ("Drink".equalsIgnoreCase(itemOption)) {
            Native950Potions.Result result = Native950Potions.drink(player,containers,action.slot(),action.itemId());
            if (!result.accepted) { reject(result.reason); return; }
            transactions++; observeInventory(); return;
        }
        if ("Drop".equalsIgnoreCase(itemOption) && Native950DgSpells.handlesDrop(player,action.itemId())) { Native950DgSpells.drop(player,action.slot(),action.itemId()); observeInventory(); return; } // BIG8P2 dungeoneering: gatestones
        if ("Drop".equalsIgnoreCase(itemOption)) {
            if (Native950Housing.building(player)) { reject("You cannot drop items while in build mode"); return; } // POH: wiki Player-owned house instance rules
            Native950InventoryDrop.Result result = Native950InventoryDrop.drop(player,containers,action.slot(),action.itemId());
            if (result.moved == 0) { reject(result.reason); return; }
            walking(); player.setRouteEvent(null); player.resetWalkSteps();
            transactions++; observeInventory();
            System.out.println("[Valthyron952] Inventory Drop item="+action.itemId()+" amount="+result.moved+" tile="+player.getX()+","+player.getY());
            return;
        }
        // Destroy is the untradeable counterpart of Drop and must never share its path: it opens
        // the cache's own confirmation and only the answer removes anything.
        if (Native950InventoryDestroy.OPTION.equalsIgnoreCase(itemOption)) {
            Native950InventoryDestroy.Offer offer =
                    Native950InventoryDestroy.offer(player,containers,action.slot(),action.itemId(),itemOption);
            if (offer.plan == null) { reject(offer.reason); return; }
            destroyPrompt.verifyBeforeOpen();
            walking(); player.setRouteEvent(null); player.resetWalkSteps();
            cancelConversations();
            destroyPrompt.open(offer.plan);
            return;
        }
        if ("Bury".equalsIgnoreCase(itemOption) || "Scatter".equalsIgnoreCase(itemOption)) {
            walking(); player.setRouteEvent(null); player.resetWalkSteps();
            if (!Native950Prayer.offer(player,action.slot(),action.itemId(),cacheOption)) reject("You cannot offer that item right now");
            observeInventory();return;
        }
        if (Native950Necromancy.backpackCraft(player,action.itemId(),itemOption)) {
            walking(); player.setRouteEvent(null); player.resetWalkSteps();
            productionMenu.openChoices("Ghostly ink and ritual candles",Native950Necromancy.craftChoices(player));return;
        }
        if ("Empty".equalsIgnoreCase(itemOption) && Native950HerbloreDoses.chain(action.itemId()) != null) {
            if (!Native950HerbloreDoses.empty(player,action.slot(),action.itemId())) { reject("You cannot empty that right now"); return; }
            transactions++; observeInventory(); return;
        }
        if ("Clean".equalsIgnoreCase(itemOption)) {
            Native950Production.Recipe recipe = Native950Production.cleaning(action.itemId());
            if (recipe != null) {
                walking(); player.setRouteEvent(null); player.resetWalkSteps();
                player.getActionManager().setAction(new Native950ProductionAction(recipe,1));return;
            }
        }
        if ("Loot".equalsIgnoreCase(itemOption) && Native950Implings.isJar(action.itemId())) {
            walking(); player.setRouteEvent(null); player.resetWalkSteps();
            if(Native950Implings.loot(player,action.slot(),action.itemId(),cacheOption)) transactions++;
            observeInventory();return;
        }
        if ("Release".equalsIgnoreCase(itemOption) && Native950Hunter.itemEntry(action.itemId())!=null) {
            walking(); player.setRouteEvent(null); player.resetWalkSteps();
            if(!Native950Hunter.release(player,action.slot(),action.itemId(),cacheOption)) reject("You cannot release that creature right now");
            observeInventory();return;
        }
        if(Native950HunterProteans.handlesItem(action.itemId(),itemOption)){walking();player.setRouteEvent(null);player.resetWalkSteps();Native950HunterProteans.deploy(player,action.slot(),action.itemId(),"Auto-deploy".equalsIgnoreCase(itemOption));observeInventory();return;}
        if (("Lay".equalsIgnoreCase(itemOption) || "Activate".equalsIgnoreCase(itemOption) /* SKILLS11 hunter: magic box */) && Native950HunterTraps.isTrapItem(action.itemId())) {
            walking(); player.setRouteEvent(null); player.resetWalkSteps();
            if(!Native950HunterTraps.lay(player,action.slot(),action.itemId(),cacheOption)) reject("You cannot lay that trap right now");
            observeInventory();return;
        }
        if (Native950HunterImpBox.handlesItem(action.itemId(),itemOption)) { Native950HunterImpBox.item(player,action.slot(),action.itemId(),itemOption); return; } // SKILLS11P2 hunter: imp-in-a-box Bank / Talk to
        if (Native950HunterCape.handlesItem(action.itemId(),itemOption)) { Native950HunterCape.activate(player,action.itemId()); return; } // SKILLS11P2 hunter: Hunter cape Activate from the backpack
        if (Native950HunterMarkShop.handlesItem(action.itemId(),itemOption)) { walking(); player.setRouteEvent(null); player.resetWalkSteps(); Native950HunterMarkShop.item(player,action.slot(),action.itemId()); observeInventory(); return; }
        if (Native950HunterBigGame.handlesItem(action.itemId(),itemOption)) { // SKILLS11P2 hunter: Big Game Hunter jungle logs -> wooden spears
            walking(); player.setRouteEvent(null); player.resetWalkSteps();
            if(!Native950HunterBigGame.fletch(player,action.slot(),action.itemId(),itemOption)) reject("You cannot fletch that right now");
            observeInventory();return;
        }
        if (Native950CookingItems.isSliceOption(action.itemId(),itemOption)) {
            walking(); player.setRouteEvent(null); player.resetWalkSteps();
            if(!Native950CookingItems.slice(player,action.slot(),action.itemId(),itemOption)) reject("You cannot slice that right now");
            observeInventory();return;
        }
        if(Native950ConstructionProteans.deployOption(action.itemId(),itemOption)){
            walking();player.setRouteEvent(null);player.resetWalkSteps();Native950ConstructionProteans.deploy(player,action.slot());observeInventory();return;
        }
        if (Native950ProductionPortables.handles(action.itemId(),itemOption)) {
            walking(); player.setRouteEvent(null); player.resetWalkSteps();
            Native950ProductionPortables.open(player,action.slot(),action.itemId(),productionMenu);observeInventory();return;
        }
        if (Native950CookingBoosts.isUrnOption(action.itemId(),itemOption)||Native950CookingBoosts.isDeployOption(action.itemId(),itemOption)) { // Cooking wiki pass: urns, portable range
            walking(); player.setRouteEvent(null); player.resetWalkSteps();
            boolean done=Native950CookingBoosts.isUrnOption(action.itemId(),itemOption)?Native950CookingBoosts.urnOption(player,action.slot(),action.itemId(),itemOption):Native950CookingBoosts.deploy(player,action.slot(),action.itemId())!=null;
            if(!done) reject("You cannot do that right now");
            observeInventory();return;
        }
        if (Native950PortableFletcher.deployOption(action.itemId(),itemOption)) {
            walking(); player.setRouteEvent(null); player.resetWalkSteps();
            if(Native950PortableFletcher.deploy(player,action.slot())==null)reject("You cannot deploy that here");
            observeInventory();return;
        }
        if (Native950PortableCrafter.isDeployOption(action.itemId(),itemOption)) { // Crafting wiki pass: portable crafter
            walking(); player.setRouteEvent(null); player.resetWalkSteps();
            if(Native950PortableCrafter.deploy(player,action.slot(),action.itemId())==null) reject("You cannot deploy that here");
            observeInventory();return;
        }
        if (Native950Urns.isUrnOption(action.itemId(),itemOption)) { // Crafting wiki pass: every other skill's urns
            walking(); player.setRouteEvent(null); player.resetWalkSteps();
            if(!Native950Urns.urnOption(player,action.slot(),action.itemId(),itemOption)) reject("You cannot do that right now");
            observeInventory();return;
        }
        if (Native950FarmingBoosts.isUrnOption(action.itemId(),itemOption)) { // Farming wiki pass: farming urns
            walking(); player.setRouteEvent(null); player.resetWalkSteps();
            if(!Native950FarmingBoosts.urnOption(player,action.slot(),action.itemId(),itemOption)) reject("You cannot do that right now");
            observeInventory();return;
        }
        if (Native950FiremakingProduction.handles(action.itemId(),itemOption)) { // Incense sticks: Coat / Add herb.
            walking(); player.setRouteEvent(null); player.resetWalkSteps();
            productionMenu.openChoices("Choose what to make",Native950FiremakingProduction.choices(player,action.itemId(),itemOption));return;
        }
        // MERGE ROUND 2: one backpack option can belong to more than one skill. Logs carry Fletching's
        // bow/shaft/stock/box rows, Firemaking's incense cut AND - since skill/crafting - five "Sew:
        // ... wand" rows, all on "Craft". Opening the first non-empty list won by ordering and hid the
        // others, which is how the Fletching wooden stock disappeared from a log's Craft menu. The
        // menu now offers the UNION, in skill order, exactly like every other shared surface here.
        java.util.List<Native950Production.Recipe> crafting = Native950Crafting.inventoryRecipes(action.itemId(),itemOption);
        java.util.List<Native950Production.Recipe> itemRecipes = Native950FiremakingProduction.appendCraft(
                Native950Production.inventoryRecipes(action.itemId(),itemOption),action.itemId(),itemOption);
        java.util.List<Native950ProductionMenu.Choice> runePouches=Native950RunePouchCrafting.choices(player,action.itemId(),itemOption);
        if (!crafting.isEmpty() || !itemRecipes.isEmpty() || !runePouches.isEmpty()) {
            walking(); player.setRouteEvent(null); player.resetWalkSteps();
            java.util.List<Native950ProductionMenu.Choice> choices=
                    new java.util.ArrayList<>(Native950Crafting.inventoryChoices(player,crafting));
            for (Native950Production.Recipe recipe : Native950Herblore.preferred(player,itemRecipes))
                choices.add(new Native950ProductionMenu.Choice(recipe,
                        amount -> player.getActionManager().setAction(new Native950ProductionAction(recipe,amount))));
            choices.addAll(runePouches);
            if (Native950CraftingSkills15.direct(player,choices)) { observeInventory(); return; } // SKILLS15 crafting: no Make-X list -> craft once
            productionMenu.openChoices(crafting.isEmpty()?"Choose what to make":"Choose what to craft",choices,Native950FletchingLogCards.cards(player,action.itemId(),this::observeInventory));return; // SKILLS15 fletching: a log's Craft opens the retail "Choose a tool" with Tinderbox / Add to bonfire cards (wiki Fire, Bonfire)
        }
        reject("The " + itemOption + " action for " + item.name + " has not been ported yet");
    }

    private void equipment(Native950Actions.InterfaceAction action, Native950ActionRouter.Binding binding) {
        Native950Containers.Snapshot worn = containers.equipmentSnapshot();
        if (!Native950ActionRouter.exactClaim(action.itemId(), action.slot(), worn)) {
            reject("The equipment in that slot has changed"); sendEquipment(); return;
        }
        int packetId = Native950ActionRouter.packetIdFor(action.option());
        if (action.option() == Native950ActionRouter.NATIVE_EXAMINE_OPTION) {
            Native950ActionRouter.Outcome outcome = router.button(binding, packetId, action.slot(), action.itemId());
            if (!outcome.accepted) reject(outcome.reason);
            return;
        }
        if(!bankOpen&&Native950BroochOfTheGods.equipped(player,action.slot(),action.itemId(),action.option()))return;
        if(!bankOpen&&Native950GraceOfTheElves.equipped(player,action.slot(),action.itemId(),action.option()))return;
        String[] equippedOptions=Native950CacheItems.definition(action.itemId()).getEquipmentOptions();
        String excaliburOption=Native950EnhancedExcalibur.wornOption(player,action.itemId(),action.option());
        String equippedOption=Native950EnhancedExcalibur.removable(Native950CacheItems.definition(action.itemId()))?excaliburOption:action.option()>0&&action.option()<=equippedOptions.length?equippedOptions[action.option()-1]:null;
        if(!bankOpen&&Native950EnhancedExcalibur.worn(player,action,equippedOption))return;
        if(!bankOpen&&Native950InventionCheckUi.worn(player,action.slot(),action.itemId(),equippedOption))return;
        if(!bankOpen&&action.itemId()==43962&&"Read".equals(equippedOption)){walking();Native950PofBreedingLogUi.item(player,action.slot(),true);return;}
        if(!bankOpen&&Native950Nexus.handles(action.itemId(),equippedOption)){Native950Nexus.action(player,action.slot(),action.itemId(),true,equippedOption);observeInventory();sendEquipment();return;}
        if(!bankOpen&&Native950RunePouches.handlesItem(action.itemId(),equippedOption)){Native950RunePouches.equipment(player,equippedOption);observeInventory();sendEquipment();return;}
        if(!bankOpen&&Native950PernixQuiver.handlesEquipment(action.itemId(),equippedOption)){Native950PernixQuiver.equipment(player,equippedOption);observeInventory();sendEquipment();return;}
        if (!bankOpen && Native950HerbloreBoosts.handlesItem(action.itemId(), equippedOption)) { String refusal=Native950HerbloreBoosts.item(player, -1, action.itemId(), equippedOption); if(refusal!=null)reject(refusal); observeInventory(); return; } // SKILLS11 herblore: Herblore cape Activate (clean all herbs)
        if (!bankOpen && Native950FletchingKnife.handles(action.itemId(),equippedOption)) { Native950FletchingKnife.check(player,player.getEquipment().getItem(action.slot())); return; }
        if (!bankOpen && Native950FletchingOfferings.handles(action.itemId(),equippedOption)) { Native950FletchingOfferings.charge(player,true,action.slot()); return; } // SKILLS15 fletching: worn Fletcher's Offerings Charge
        if (!bankOpen && Native950SmithingHammer.handles(action.itemId(),equippedOption)) { Native950SmithingHammer.check(player,player.getEquipment().getItem(action.slot())); return; }
        if (!bankOpen && Native950SmithingForgingRing.handles(action.itemId(),equippedOption)) { Native950SmithingForgingRing.check(player);return; }
        if(!bankOpen&&Native950DragonfireShield.handles(action.itemId(),equippedOption)){Native950DragonfireShield.item(player,action.slot(),true,equippedOption);return;}
        if(!bankOpen&&Native950MoleShield.handles(action.itemId(),equippedOption)){Native950MoleShield.item(player,action.slot(),true,equippedOption,()->{});return;}
        if (!bankOpen && Native950HerbloreAmulet.handles(action.itemId(),equippedOption)) { Native950HerbloreAmulet.check(player,player.getEquipment().getItem(action.slot()));return; }
        if (!bankOpen && Native950GofannonAmulet.handles(action.itemId(),equippedOption)) { Native950GofannonAmulet.use(player,action.slot(),true,equippedOption);observeInventory();sendEquipment();return; } // Gofannon amulet: worn Check (Gain xp wants the backpack)
        if (!bankOpen && Native950WoodcuttingScrimshaw.handles(action.itemId(),equippedOption)) { Native950WoodcuttingScrimshaw.option(player,action.slot(),true,equippedOption);return; }
        if (!bankOpen && Native950DivinationSkills15.handlesItem(action.itemId(),equippedOption)) { Native950DivinationSkills15.item(player,action.slot(),true,equippedOption);return; } // SKILLS15 divination: fading memory, Divination scrimshaws
        if (!bankOpen && Native950ProductionGloves.handles(action.itemId(),equippedOption)) { Native950ProductionGloves.check(player,player.getEquipment().getItem(action.slot()));return; }
        if (!bankOpen && Native950ThievingGloves.handles(action.itemId(),equippedOption)) { Native950ThievingGloves.check(player,player.getEquipment().getItem(action.slot())); return; }
        if (!bankOpen && Native950CraftingMeasure.handles(action.itemId(), equippedOption)) { Native950CraftingMeasure.item(player, action.slot(), true, equippedOption, productionMenu); observeInventory(); return; }
        if(!bankOpen&&Native950FarmingAmulet.handles(action.itemId(),equippedOption)){walking();player.setRouteEvent(null);player.resetWalkSteps();Native950FarmingAmulet.item(player,action.slot(),true);return;}
        if(!bankOpen&&Native950FarmingNatureAmulet.handles(action.itemId(),equippedOption)){walking();player.setRouteEvent(null);player.resetWalkSteps();Native950FarmingNatureAmulet.item(player,action.slot(),true,equippedOption);return;}
        if (!bankOpen && Native950ProductionHeadwear.handles(action.itemId(), equippedOption)) { Native950ProductionHeadwear.item(player, action.slot(), action.itemId(), equippedOption, true); return; }
        if (!bankOpen && Native950CraftingChisel.handles(action.itemId(),equippedOption)) { Native950CraftingChisel.check(player,player.getEquipment().getItem(action.slot())); return; }
        if (!bankOpen && Native950FiremakingTinderbox.handles(action.itemId(),equippedOption)) { Native950FiremakingTinderbox.check(player,player.getEquipment().getItem(action.slot())); return; }
        if (!bankOpen && Native950FishingGloves.handles(action.itemId(),equippedOption)) { Native950FishingGloves.inspect(player,player.getEquipment().getItem(action.slot())); return; }
        if (!bankOpen && Native950FishingOutfit.handlesItem(action.itemId(),equippedOption)) { Native950FishingOutfit.open(player,action.slot(),action.itemId(),true); return; }
        if (!bankOpen && Native950WoodcuttingOutfit.handlesWorn(action.itemId(),equippedOption)) { Native950WoodcuttingOutfit.open(player,action.slot(),action.itemId()); return; }
        if (!bankOpen && Native950CollectorsInsignia.handles(action.itemId(),equippedOption)) { Native950CollectorsInsignia.item(player,action.slot(),action.itemId(),equippedOption,true); return; }
        if(!bankOpen && Native950DgRing.handles(action.itemId(),equippedOption)){Native950DgRing.open(player,100+action.slot(),()->{walking();player.setRouteEvent(null);player.resetWalkSteps();});return;}
        if(!bankOpen && Native950HoardstalkerRingUi.handles(action.itemId(),equippedOption)){walking();player.setRouteEvent(null);player.resetWalkSteps();Native950HoardstalkerRingUi.open(player,100+action.slot());return;}
        if (!bankOpen && Native950SpiritTreeRooterUi.worn(player,action.slot(),action.itemId(),equippedOption)) { observeInventory(); return; }
        if (!bankOpen && Native950FairyRingUi.worn(player,action.slot(),action.itemId(),equippedOption)) { observeInventory(); return; }
        if (!bankOpen && Native950PrayerAttuned.handlesItem(action.itemId(), equippedOption)) { Native950PrayerAttuned.checkCharges(player, action.itemId()); return; } // SKILLS11P2 prayer: attuned ectoplasmator Check charges (worn)
        if (!bankOpen && Native950HunterCape.handlesItem(action.itemId(), equippedOption)) { Native950HunterCape.activate(player, action.itemId()); return; } // SKILLS11P2 hunter: Hunter cape Activate (instant trap perk)
        if (!bankOpen && Native950MagicCape.handlesWorn(action.itemId(), equippedOption)) { Native950MagicCape.worn(player, action.itemId(), equippedOption); return; } // SKILLS11P2 magic: Magic cape spellbook switch at banks
        if (!bankOpen && Native950SkillcapeBoost.handlesWorn(player, action.slot(), action.itemId(), action.option())) { Native950SkillcapeBoost.worn(player, action.slot(), action.itemId(), action.option()); return; }
        if (!bankOpen && Native950NecromancyCape.handlesWorn(action.itemId(), equippedOption)) { Native950NecromancyCape.worn(player, action.itemId(), equippedOption); return; } // SKILLS11P2 necromancy: worn Necromancy cape "Alteration glyph", Underworld Grimoire teleports
        if (!bankOpen && Native950ArchaeologyHooks.handlesWorn(action.itemId(), equippedOption)) { Native950ArchaeologyHooks.worn(player, action.itemId(), equippedOption); return; } // BIG8P2 archaeology: master hat teleports, cape relic powers, journal teleport
        if (!bankOpen && Native950SlayerTeleports.handlesWorn(action.itemId(), equippedOption)) { Native950SlayerTeleports.worn(player, action.itemId(), equippedOption); sendEquipment(); return; } // SKILLS11 slayer: ring of slaying / Slayer cape teleports
        if (!bankOpen && Native950ConstructionMasterOutfit.handlesWorn(action.itemId(), equippedOption)) { Native950ConstructionMasterOutfit.worn(player, action.itemId(), equippedOption); observeInventory(); return; } // SKILLS11P2 construction: master constructor's hat
        if (Native950QuestScene.active(player)) { reject("You cannot do that during this scene"); return; } // QUESTS100: a narrated scene holds the player
        if (!bankOpen && Native950RingDuelling.handles(action.itemId(),equippedOption)) { Native950RingDuelling.item(player,action.slot(),true,action.itemId(),equippedOption);observeInventory();sendEquipment();return; }
        if (!bankOpen && Native950RunecraftingSkills15Items.handlesWorn(action.itemId(),equippedOption)) { Native950RunecraftingSkills15Items.worn(player,action.itemId(),equippedOption); observeInventory(); sendEquipment(); return; } // SKILLS15 runecrafting: worn attuner Teleport, wicked hood Activate / guild teleport / Teleport latest
        if (!bankOpen && Native950TokKulZo.worn(player, action.slot(), action.itemId(), action.option())) { observeInventory(); sendEquipment(); return; } // TokKul-Zo: worn plaza, pits and Check-charges (option 7 is param 6712, not Examine)
        if (!bankOpen && Native950JewelleryTeleports.handles(action.itemId(),equippedOption)) { Native950JewelleryTeleports.item(player,action.slot(),true,action.itemId(),equippedOption);observeInventory();sendEquipment();return; } // DIALOGUE-UI: worn jewellery destinations
        if (!bankOpen && Native950QuestHooks.handlesWorn(player, action.slot(), action.itemId(), equippedOption)) { Native950QuestHooks.useWorn(player, action.slot(), action.itemId(), equippedOption); observeInventory(); sendEquipment(); return; } // QUESTS100: quest worn options
        if (bankOpen || (Native950EnhancedExcalibur.removable(Native950CacheItems.definition(action.itemId()))?!"Remove".equals(excaliburOption):action.option()!=1)) { reject("That equipment action is not available here"); return; }
        Native950EquipmentActions.Result outcome = Native950EquipmentActions.remove(player, containers, action.slot(), action.itemId());
        if (!outcome.accepted) { reject(outcome.reason); sendInventory(); sendEquipment(); return; }
        observeEquipment("Removed");
    }

    /** Publish one committed equipment exchange, including stack quantity changes. */

    private boolean observeEquipment(String verb) {
        Native950Containers.Snapshot now = containers.equipmentSnapshot();
        if (observedEquipment.same(now)) return false;
        int changedId = -1;
        for (int slot = 0; slot < now.ids.length; slot++) {
            if (now.ids[slot] == observedEquipment.ids[slot] && now.amounts[slot] == observedEquipment.amounts[slot]) continue;
            if (changedId < 0) changedId = now.ids[slot] >= 0 ? now.ids[slot] : observedEquipment.ids[slot];
            if ("Equipped".equals(verb) && now.ids[slot] >= 0) { changedId = now.ids[slot]; break; }
        }
        observedEquipment = now;
        transactions++;
        deferredEquipmentChanges++;
        Native950ItemCatalog.Entry item = content.items.get(changedId);
        channel.write(Native950Packets.gameMessage(0, verb + " " + (item == null ? "item " + changedId : item.name) + "."));
        System.out.println("[Valthyron952] Equipment " + verb.toLowerCase() + " id=" + changedId + " through the cache-driven equipment transaction");
        sendInventory(); sendEquipment();
        // Equip, remove, bank deposit and loadout load all land here: the Equipment Stats readout
        // follows every committed native change instead of only a legacy recompute (r4/uidrops).
        Native950EquipmentStats.publish(player);
        return true;
    }

    private boolean pouchAvailable(){
        return !bankOpen&&!player.isLocked()&&!player.closeInterfaceLocked&&!player.isDead()
            && !player.isNative950ForceMovementActive()&&player.getNextForceMovement()==null&&player.getNextWorldTile()==null;
    }

    private void drag(Native950Actions.DragAction action) {
        if (bankOpen && action.sourceInterfaceId() == Native950BankTabs.INTERFACE
                && action.targetInterfaceId() == Native950BankTabs.INTERFACE && action.targetComponentId() == 0) {
            // The authored bank background accepts drops but carries no item/tab target.
            // A cancelled drop must retire pending input and repair local prediction.
            // Never guess which row the pointer intended from an item ID alone.
            if (!bankAvailable()) { closeBank(); return; }
            cancelQuantity();
            Native950BankTabs.invalidatePrediction(player);
            refreshBank();
            System.out.println("[Valthyron952] Bank background drop source=" + action.sourceComponentId()
                    + " slot=" + action.sourceSlot() + " item=" + action.sourceItemId());
            return;
        }
        if (bankOpen && Native950BankTabs.handlesDrag(action)) { // QUICKWINS: bank item onto a tab, Add tab or another item
            if (!bankAvailable()) { closeBank(); reject("Bank action requires an open bank in reach"); return; }
            cancelQuantity();
            System.out.println("[Valthyron952] Bank drag " + action.sourceComponentId() + ":" + action.sourceSlot()
                    + " item=" + action.sourceItemId() + " -> " + action.targetComponentId() + ":" + action.targetSlot()
                    + " item=" + action.targetItemId() + " tab=" + Native950BankTabs.viewing(player)
                    + " bankSource=" + bankItemId(action.sourceSlot()) + " bankTarget=" + bankItemId(action.targetSlot())
                    + " previous=" + bankItemId(action.sourceSlot() - 1) + " next=" + bankItemId(action.sourceSlot() + 1));
            boolean bankSource = action.sourceComponentId() == Native950BankTabs.ITEMS;
            boolean inventorySource = action.sourceComponentId() == Native950BankTabs.BACKPACK;
            if (bankSource && changedBankSlots.contains(action.sourceSlot())
                    || inventorySource && changedInventorySlots.contains(action.sourceSlot())
                    || action.targetComponentId() == Native950BankTabs.ITEMS && changedBankSlots.contains(action.targetSlot())
                    || action.targetComponentId() == Native950BankTabs.BACKPACK && changedInventorySlots.contains(action.targetSlot())) {
                reject("The item in that slot has changed");
                Native950BankTabs.invalidatePrediction(player);
                refreshBank();
                if (action.targetComponentId() == Native950BankTabs.PRESET_CARRIED
                        || action.targetComponentId() == Native950BankTabs.PRESET_WORN)
                    Native950BankPresetUi.restorePreview(player);
                return;
            }
            String message = Native950BankTabs.drag(player, action);
            if (message != null) reject(message);
            else transactions++;
            // Correct a rejected optimistic drag as well as publishing a real move.
            Native950BankTabs.invalidatePrediction(player);
            refreshBank();
            if (message != null && (action.targetComponentId() == Native950BankTabs.PRESET_CARRIED
                    || action.targetComponentId() == Native950BankTabs.PRESET_WORN))
                Native950BankPresetUi.restorePreview(player);
            if (bankSource && (action.targetComponentId() == 35 || action.targetComponentId() == 28
                    || action.targetComponentId() == 60)) bankExtras.refreshAfterDrag();
            return;
        }
        if(Native950ActionBar.drag(player,action))return;
        if(Native950PortUi.drag(player,action))return; // BIG8 ports: shipyard crew drags
        if(Native950LeprechaunUi.drag(player,action))return;
        if(Native950DgBindsUi.drag(player,action))return; // RS3 bound-item setup116
        if(Native950InventionScreens.drag(player,action))return; // BIG8P2 invention: gizmo board drags
        if(Native950InventionUi.target(action.targetComponentHash(),action.targetSlot(),action.targetItemId())){
            if(!pouchAvailable()){reject("You cannot disassemble items right now");return;}
            if(!selectedBackpackItem(action.sourceComponentHash(),action.sourceSlot(),action.sourceItemId()))return;
            // Pouch drops do not execute3902's same-grid client swap. Validate the original slot.
            walking();player.resetWalkSteps();player.setRouteEvent(null);
            Native950Invention.disassembleSelected(player,action.sourceSlot(),action.sourceItemId(),productionMenu);
            sendInventory();return;
        }
        Native950ActionRouter.Binding source = router.binding(action.sourceComponentHash());
        Native950ActionRouter.Binding target = router.binding(action.targetComponentHash());
        if (bankOpen || source == null || target == null
                || source.target != Native950ActionRouter.Target.BACKPACK_ITEMS
                || target.target != Native950ActionRouter.Target.BACKPACK_ITEMS) {
            reject("Unsupported item drag"); return;
        }
        // Cache script 1616 -> 3902 swaps the two actors before the native drag
        // sender reads them. Accept only that reversed pair; accepting both
        // orders would let a repeated packet undo the first authoritative swap.
        Native950Containers.Snapshot inventory = containers.inventorySnapshot();
        int from = action.sourceSlot(), to = action.targetSlot();
        if (!Native950ActionRouter.dragSlotsValid(inventory, from, to)) {
            reject("Invalid slot or quantity"); sendInventory(); return;
        }
        if (!Native950ActionRouter.reversedDragPair(inventory, from, to, action.sourceItemId(), action.targetItemId())) {
            reject("The item in that slot has changed"); sendInventory(); return;
        }
        player.getInventory().switchItem(from, to); // the 910 drag path (PacketRepository switchComponents)
        transactions++;
        System.out.println("[Valthyron952] Backpack slots swapped " + from + " -> " + to + " through Inventory.switchItem");
        sendInventory();
    }

    private int bankItemId(int slot) {
        Item[] rows = player.getBank().bankTabs[0];
        return slot >= 0 && slot < rows.length && rows[slot] != null ? rows[slot].getId() : -1;
    }

    private void logBankClaimMismatch(Native950Actions.InterfaceAction action,
                                      Native950Containers.Snapshot source, int requested, int movable,
                                      java.util.Set<Integer> changed) {
        int slot = action.slot();
        int current = slot >= 0 && slot < source.ids.length ? source.ids[slot] : -1;
        int quantity = current < 0 ? 0 : source.amounts[slot];
        int next = slot >= 0 && slot + 1 < source.ids.length ? source.ids[slot + 1] : -1;
        System.out.println("[Valthyron952] Bank claim mismatch component=" + action.componentId()
                + " option=" + action.option() + " slot=" + slot + " claimed=" + action.itemId()
                + " current=" + current + " quantity=" + quantity + " next=" + next
                + " requested=" + requested + " movable=" + movable + " changedThisTick=" + changed.contains(slot)
                + " notes=" + player.getBank().getWithdrawNotes() + " placeholders=" + player.getBank().isLeavePlaceHolders()
                + " bankEpoch=" + bankEpoch
                + " mount=" + player.getInterfaceManager().getInterfaceParentId(517));
    }

    private void refreshBank() { compactBank(); sendInventory(); sendBank(); }

    /**
     * The 910 bank leaves an empty slot behind a full withdrawal until the bank
     * closes ({@code Bank.shiftItems} on {@code removeBankInterface}). We compact
     * before publishing the authoritative full container and occupied span. This
     * server refresh is separate from the client onOp, which clears the selected
     * actor to48447 before the button sender reads its held reference.
     */
    private void compactBank() {
        player.getBank().shiftItems();
    }

    /** Original skill actions mutate shared containers during processEntity/WorldTasksManager. */
    private void observeInventory() {
        Native950AncientEffigies.observe(player);
        if (displayedInventory == null) return;
        Native950Containers.Snapshot now = containers.inventorySnapshot();
        if (!displayedInventory.same(now)) sendInventory();
    }

    private void sendInventory() {
        Native950AncientEffigies.observe(player);
        Native950Containers.Snapshot state = containers.inventorySnapshot();
        rememberChangedSlots(displayedInventory, state, changedInventorySlots);
        displayedInventory = state;
        channel.write(Native950Packets.inventoryFull(INVENTORY_CONTAINER, false, state.ids, state.amounts, state.itemVariables()));
        Native950PriceChecker.publish(player);
        Native950PofObjVars.afterBackpack(player, state.ids, state.amounts); // BIG8P2 pof: checked animals' obj vars (hover lines, Add/Remove cards)
    }
    private void sendBank() {
        sendBank(true);
    }

    private void sendBank(boolean forceItems) {
        Native950BankTabs.normalize(player); // QUICKWINS: client order (tabs 1..N, then main) + tab varbits before the items
        for (Native950Packets.Packet packet : Native950BankTabs.varbits(player)) channel.write(packet);
        Native950Containers.Snapshot state = containers.bankSnapshot();
        if (!forceItems && displayedBank != null && displayedBank.same(state)) return;
        rememberChangedSlots(displayedBank, state, changedBankSlots);
        displayedBank = state;
        int occupied = 0;
        for (int id : state.ids) if (id >= 0) occupied++;
        // The native All Items layout also needs its authoritative occupied span.
        // Reset the client's optimistic count along with the container contents.
        // No holes exist inside this compact occupied span. Retire the client's
        // pending optimistic-compaction marker before replacing its count/items.
        channel.write(Native950Packets.varp(8970, -1));
        channel.write(Native950Packets.varp(8971, occupied));
        channel.write(Native950Packets.inventoryFull(BANK_CONTAINER, false, state.ids, state.amounts, state.itemVariables()));
    }

    private void sendEquipment() {
        if (content.equipment == null) return;
        Native950Containers.Snapshot state = containers.equipmentSnapshot();
        channel.write(Native950Packets.inventoryFull(content.equipment.containerId, false, state.ids, state.amounts, state.itemVariables()));
        if (equipmentUiReady)
            for (Native950Packets.Packet packet : content.equipment.refresh) channel.write(packet);
        if (equipmentUiReady) for (Native950Packets.Packet packet : Native950SkillcapeBoost.wornEvents(player, false)) channel.write(packet);
        if (equipmentUiReady) for (Native950Packets.Packet packet : Native950EnhancedExcalibur.wornEvents(player, false)) channel.write(packet);
    }

    private void rememberChangedSlots(Native950Containers.Snapshot before, Native950Containers.Snapshot after,
                                      java.util.Set<Integer> changed) {
        if (before == null) return;
        for (int slot = 0; slot < after.ids.length; slot++)
            if (before.ids[slot] != after.ids[slot] || !before.sameState(after,slot)) changed.add(slot);
    }

    private static int changedSlots(Native950Containers.Snapshot before, Native950Containers.Snapshot after) {
        int count = 0;
        for (int slot = 0; slot < after.ids.length; slot++)
            if (!before.sameSlot(after,slot)) count++;
        return count;
    }

    private static long total(Native950Containers.Snapshot state, int id) {
        long total = 0;
        for (int slot = 0; slot < state.ids.length; slot++) if (state.ids[slot] == id) total += state.amounts[slot];
        return total;
    }

    /**
     * Closes the bank through the 910 path ({@code Player.closeInterfaces} ->
     * {@code InterfaceManager.removeBankInterface}, which also compacts the bank)
     * and then sends the verified 947 close recipe.
     */
    private void closeBank() {
        bankAchievement=null;
        bankPresets.close();
        cancelQuantity();
        bankEpoch++;
        boolean wasOpen = bankOpen;
        bankOpen = false; activeBank = null; activeNpcBank = false; activeBankNpc = null;
        if (router.bankInterfaceOpen()) {
            try {
                player.closeInterfaces();
            } catch (RuntimeException failure) {
                System.out.println("[Valthyron952] Player.closeInterfaces failed for native player " + player.getIndex() + ": " + failure);
                failure.printStackTrace(System.out);
                if (player.getInterfaceManager() != null) player.getInterfaceManager().unregisterNativeOpen(Native950ActionRouter.BANK_INTERFACE);
            }
        }
        if (wasOpen) {
            // 517:201 onLoad (CS13353) binds keyboard context 24, and a focused search (CS9833)
            // binds context 11 on top of it. IF_CLOSESUB does not release either, so WASD stays
            // swallowed. Release the search context first, then the bank context.
            channel.write(Native950Packets.runClientScript(8841, 11, 0));
            channel.write(Native950Packets.runClientScript(8841, 24, 0));
            for (Native950Packets.Packet packet : content.bank.close) channel.write(packet);
            System.out.println("[Valthyron952] Bank closed for player " + player.getIndex());
        }
    }

    private boolean validBank(WorldObject object) {
        if (Native950Pof.isBankChest(player, object)) return findObject(object.getId(), object.getX(), object.getY()) == object; // BIG8P2 pof: Manor Farm bank chest (multi-loc 112367)
        if (Native950ConstructionFortAmenities.isBankChest(player, object)) return findObject(object.getId(), object.getX(), object.getY()) == object; // SKILLS11P2 construction: fort bank chests (multilocs)
        if (object == null || object.getPlane() != player.getPlane() || !router.whitelistedObject(object.getId())) return false;
        if (Math.abs(object.getX() - player.getX()) > 48 || Math.abs(object.getY() - player.getY()) > 48) return false;
        if (!Native950BankChests.isOrdinaryChest(object)) return false;
        return findObject(object.getId(), object.getX(), object.getY()) == object;
    }

    // ------------------------------------------------------------------ r7 reach: bankers and bank booths

    /** A bank booth (any object whose 950 menu carries "Bank") that is really at its tile, on this plane, in view. */
    private boolean validBooth(WorldObject object) {
        if (Native950PofBankUi.bank(player, object)) return findObject(object.getId(), object.getX(), object.getY()) == object;
        if (Native950ConstructionFortAmenities.isBankChest(player, object))
            return findObject(object.getId(), object.getX(), object.getY()) == object; // SKILLS11P2: fort chest Use/Collect/Last Preset
        return object != null && object.getPlane() == player.getPlane() && Native950Bankers.isBankObject(object)
                && Math.abs(object.getX() - player.getX()) <= 48 && Math.abs(object.getY() - player.getY()) <= 48
                && findObject(object.getId(), object.getX(), object.getY()) == object;
    }

    /** The open bank's object source (the whitelisted chest or a booth) is still there and in reach. */
    private boolean bankObjectAvailable(WorldObject object) {
        return (validBank(object) || validBooth(object)) && canReachNow(object);
    }

    /** The open bank's banker (null = the development banker) is still shown to this client and in reach. */
    private boolean bankerAvailable(NPC banker) {
        if (banker == null) return validNpc() && canReachNpc();
        return npcView != null && World.getNPCs().get(banker.getIndex()) == banker && npcView.canInteract(player, banker.getIndex())
                && !banker.isDead() && !banker.hasFinished() && Native950NpcReach.canInteract(player, banker);
    }

    private boolean permittedNpcOption(NPC npc,int option) {
        switch(option){
            case 1:return player.getControlerManager().processNPCClick1(npc);
            case 2:return player.getControlerManager().processNPCClick2(npc);
            case 3:return player.getControlerManager().processNPCClick3(npc);
            case 4:return player.getControlerManager().processNPCClick4(npc);
            case 5:return player.getControlerManager().processNPCClick5(npc);
            default:return false;
        }
    }

    /** A placed banker's option, after the (counter-aware) approach: Bank, Talk to, Collect, Load Last Preset from. */
    private void bankerService(NPC npc, int option) {
        Native950Bankers.Service service = Native950Bankers.npcService(npc, option);
        if (service == null || !bankerAvailable(npc)) { reject("You cannot reach that banker"); return; }
        if(bankAchievement!=null)bankAchievement.arm();
        switch (service) {
            case BANK: {
                activeNpcBank = true; activeBank = null; activeBankNpc = npc;
                Native950ActionRouter.Outcome outcome = router.npcBank(npc);
                if (!outcome.accepted) { activeNpcBank = false; activeBankNpc = null; reject(outcome.reason); return; }
                bankOpened("banker " + npc.getIndex() + " (" + npc.getId() + ")");
                return;
            }
            case TALK: {
                Native950ActionRouter.Outcome outcome = router.npcTalk(npc);
                if (!outcome.accepted) { cancelDialogue(); reject(outcome.reason); return; }
                dialogueNpc = npc;
                return;
            }
            case COLLECT:
                if (!permittedNpcOption(npc,option)) return;
                npc.faceEntity(player); player.faceEntity(npc);
                grandExchange.openCollection(() -> bankerAvailable(npc));
                return;
            default:
                if (!permittedNpcOption(npc,option)) return;
                npc.faceEntity(player); player.faceEntity(npc);
                loadLastPreset(() -> bankerAvailable(npc));
        }
    }

    /** A bank booth's option, after the object approach: Bank, Collect, Load Last Preset from. */
    private void boothService(WorldObject booth, int option) {
        Native950Bankers.Service service = Native950PofBankUi.service(player, booth, option);
        if (service == null || !validBooth(booth) || !canReachNow(booth)) { reject("You cannot reach that bank booth"); return; }
        if(bankAchievement!=null)bankAchievement.arm();
        boolean permitted;
        switch (option) {
            case 1: permitted = player.getControlerManager().processObjectClick1(booth); break;
            case 2: permitted = player.getControlerManager().processObjectClick2(booth); break;
            case 3: permitted = player.getControlerManager().processObjectClick3(booth); break;
            case 4: permitted = player.getControlerManager().processObjectClick4(booth); break;
            case 5: permitted = player.getControlerManager().processObjectClick5(booth); break;
            default: permitted = false;
        }
        if (!permitted) return;
        player.faceObject(booth);
        if (service == Native950Bankers.Service.COLLECT) { grandExchange.openCollection(() -> validBooth(booth) && canReachNow(booth)); return; }
        if (service == Native950Bankers.Service.LAST_PRESET) { loadLastPreset(() -> validBooth(booth) && canReachNow(booth)); return; }
        activeBank = booth; activeNpcBank = false; activeBankNpc = null;
        try {
            player.getBank().openBank();
        } catch (RuntimeException failure) {
            activeBank = null; reject("The bank could not open: " + failure.getClass().getSimpleName()); return;
        }
        if (router.bankInterfaceOpen()) bankOpened("booth " + booth.getId() + " at " + booth.getX() + "," + booth.getY());
        else { activeBank = null; reject("The 910 bank did not open (see the facade drop log)"); }
    }

    /** RS3 Transcript:Bank booth, "Load Last Preset from": the last preset loaded, through the preset owner. */
    private void loadLastPreset(java.util.function.BooleanSupplier available) {
        if (Native950BankHooks.pinGateAction(player, () -> loadLastPreset(available))) return; // BIG8P2 bankui: Load Last Preset needs the Bank PIN
        int index = Native950Bankers.lastPreset(player);
        if (index < 0) { reject(Native950Bankers.NO_LAST_PRESET); return; }
        channel.write(Native950Packets.gameMessage(0, Native950Bankers.PRESET_WITHDRAWING));
        String refusal = Native950BankPresets.load(player, index, 0, available);
        if (refusal != null) { reject(refusal); return; }
        Native950Bankers.presetLoaded(player, index);
        observeEquipment("Loaded"); refreshBank();
        System.out.println("[Valthyron952] Bank preset " + (index + 1) + " loaded from a banker/booth for player " + player.getIndex());
    }

    private WorldObject findObject(int id, int x, int y) {
        int region = new WorldTile(x, y, player.getPlane()).getRegionId();
        if (!player.getMapRegionsIds().contains(region)) return null;
        // Resolve effective slots so a depleted tree cannot be clicked through its stump,
        // and player-made fires are reachable even though they are absent from the cache map.
        com.rs.game.Region map = World.getRegions().get(region);
        if (map == null || map.getObjects() == null) return null;
        for (int slot = 0; slot < 4; slot++) {
            WorldObject object = map.getObjectWithSlot(player.getPlane(), x & 63, y & 63, slot);
            WorldObject archaeologyStorage = Native950ArchaeologyTutorial.storageView(player, object, id); if (archaeologyStorage != null) return archaeologyStorage;
            WorldObject archaeologyMonolith = Native950ArchaeologyRelics.monolithView(player, object, id); if (archaeologyMonolith != null) return archaeologyMonolith; // BIG8: dig-site monolith multilocation children
            WorldObject fortAmenity = Native950ConstructionFortAmenities.view(player, object, id); if (fortAmenity != null) return fortAmenity; // SKILLS11P2 construction: fort amenity multiloc -> its drawn child
            WorldObject fortBank = Native950ConstructionFortAmenities.viewBankChest(player, object, id); if (fortBank != null) return fortBank; // fort bank chest Use when drawn() disagrees with the click
            if (object != null && (object.getId() == id || Native950Farming.matches(object,id,player)
                    || Native950SkillPortals.matches(object,id,player) || Native950WarsPortals.matches(object,id,player)
                    || Native950Prifddinas.matches(object,id,player)
                    || Native950HarmonyPillars.matches(object,id,player)
                    || Native950PofBankUi.matches(object,id,player)
                    || Native950AchievementLodestones.matches(object,id,player)
                    || Native950Canoes.matches(object,id,player)
                    || Native950MiningSandstone.matches(object,id)
                    || Native950SmithingWorkshopEffects.matches(object,id)
                    || Native950BlastFurnace.matches(object,id,player) // SKILLS11 smithing: bar dispenser multiloc
                    || Native950Prayer.matches(object,id,player)
                    || Native950RestlessGhost.matches(object,id,player)
                    || Native950DruidicRitual.matches(object,id,player)
                    || Native950SlayerMogres.matches(object,id) // SKILLS11P2 slayer: ominous fishing spot multiloc children
                    || Native950WitchsPotion.matches(object,id,player)
                    || Native950QuestHooks.matches(object,id,player) // QUESTS100: quest modules' multiloc forms
                    || Native950BossHooks.matches(object,id,player) // BOSSES C0 H17: boss modules' multiloc forms
                    || Native950QuestIngredients.matches(object,id,player)
                    || Native950Agility.matches(object,id)
                    || Native950FiremakingBeacons.matches(object,id,player) // SKILLS15 firemaking: the beacon multiloc forms (varbits 13531-13544)
                    || Native950ObjectDestinations.matches(object,id,player)
                    || Native950DivinationMemorial.matches(object,id) // SKILLS11P2 divination: fountain of energy and engram multiloc forms
                    || Native950HunterBigGame.matches(object,id,player) // current private Hunter multiloc form
                    || Native950FletchingFenmoor.matches(object,id,player) // SKILLS15 fletching: Fenmoor totem hotspot forms
                    || Native950RunecraftingSkills15Abyss.matches(object,id,player) // SKILLS15 runecrafting: Abyss outer-ring obstacle multiloc forms
                    || Native950PigSummoning.matches(object,id,player)
                    || Native950ThievingChests.matches(object,id,player) || Native950Safecracking.matches(object,id,player)
                    || Native950Pickables.matches(object,id,player))) return object;
        }
        return null;
    }

    private boolean canReachNow(WorldObject object) {
        if(Native950PigSummoning.definition(player,object)!=null)return Native950PigSummoning.inReach(player,object);
        return RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, player.getX(), player.getY(), player.getPlane(),
                player.getSize(), new ObjectStrategy(object), false) == 0;
    }
    private void reject(String reason) {
        rejectedActions++;
        System.out.println("[Valthyron952] Interaction rejected: " + reason);
        channel.write(Native950Packets.gameMessage(0, Native950SystemsUi.sentence(reason)));
    }

    State snapshot() { return new State(bankOpen, transactions, rejectedActions, containers.inventorySnapshot(),
            containers.bankSnapshot(), containers.equipmentSnapshot(), containers.equipmentKitClaimed(),
            router.dispatches(), router.rejections(), router.handlerFailures(), router.unmatchedPairs(),
            coinPouchRedirects, router.report(), unhandledActionTotal, unhandledActionReport(),
            commandsRun, commandsRefused, commandFailures); }
    public static final class State {
        public final boolean bankOpen;
        public final long transactions, rejectedActions;
        public final Native950Containers.Snapshot inventory, bank, equipment;
        public final boolean equipmentKitClaimed;
        /** Router counters: 910 dispatches, router rejections, handler exceptions, unmatched (interface, component) pairs. */
        public final long routerDispatches, routerRejections, handlerFailures, unmatchedPairs, coinPouchRedirects;
        public final String routerReport;
        /** Decoded actions that reached no handler: the total, and a by-type breakdown. */
        public final long unhandledActions;
        public final String unhandledActionReport;
        /** Typed 910 commands: attempted, refused by their own rights gates, and thrown out of. */
        public final long commandsRun, commandsRefused, commandFailures;
        State(boolean bankOpen, long transactions, long rejectedActions, Native950Containers.Snapshot inventory,
              Native950Containers.Snapshot bank, Native950Containers.Snapshot equipment, boolean equipmentKitClaimed,
              long routerDispatches, long routerRejections, long handlerFailures, long unmatchedPairs,
              long coinPouchRedirects, String routerReport, long unhandledActions, String unhandledActionReport,
              long commandsRun, long commandsRefused, long commandFailures) {
            this.bankOpen = bankOpen; this.transactions = transactions; this.rejectedActions = rejectedActions;
            this.inventory = inventory; this.bank = bank; this.equipment = equipment;
            this.equipmentKitClaimed = equipmentKitClaimed;
            this.routerDispatches = routerDispatches; this.routerRejections = routerRejections;
            this.handlerFailures = handlerFailures; this.unmatchedPairs = unmatchedPairs;
            this.coinPouchRedirects = coinPouchRedirects; this.routerReport = routerReport;
            this.unhandledActions = unhandledActions; this.unhandledActionReport = unhandledActionReport;
            this.commandsRun = commandsRun; this.commandsRefused = commandsRefused;
            this.commandFailures = commandFailures;
        }
    }
}
