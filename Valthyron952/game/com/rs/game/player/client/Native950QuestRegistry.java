package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.QuestManager;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The table quest dispatch goes through, instead of naming implementation classes.
 *
 * <p>Before this, every place that needed a quest's state named the class: the journal's
 * {@code state} switched on {@code q.key == Native950CooksAssistant.QUEST_KEY} and then on three
 * hard-coded legacy keys, and the Cook's dialogue reached straight into
 * {@code Native950CooksAssistant.stage(player)}. That works for one quest and stops working at two,
 * because every new quest adds another branch to every such site.
 *
 * <p>A quest registers a {@link Native950Quest} here and every caller asks the registry. Quests the
 * port has not implemented fall back to the 910 {@link QuestManager} where a same-named canonical
 * quest exists, which is exactly what the journal did by hand, and otherwise report not-started.
 */
public final class Native950QuestRegistry {

    /** What the rest of the server needs from a quest implementation. */
    public interface Native950Quest {
        /** The quest's key in the 950 catalogue (enum 2252), not a 910 ordinal. */
        int key();

        /** 0 not started, 1 started, 2 complete. */
        int status(Player player);

        /**
         * Begins the quest. The caller has already confirmed the player accepted; the implementation
         * still owns its own preconditions (already started, already complete).
         *
         * @return false when the quest declined to start
         */
        boolean start(Player player);

        /** Detailed progress belongs to the implementation, not the interface adapter. */
        default java.util.List<String> journal(Player player) {
            return java.util.Collections.singletonList(status(player)==2?"Quest complete.":status(player)==1?"Quest in progress.":"Quest not started.");
        }
        /**
         * The completion screen's reward lines below the quest-point line, as {@code <br>}-separated markup.
         * The default is the quest definition's own reward text (params 7818 and 7823), the text the quest
         * overview draws, so the two screens agree; a quest whose rewards depend on saved state (a pending
         * reward) overrides it.
         */
        default String rewards(Player player) {
            Native950QuestCatalog.Quest definition=Native950QuestCatalog.get(key());
            if(definition==null)return "";
            StringBuilder out=new StringBuilder();
            for(int param:new int[]{7818,7823}){String text=definition.text(param);if(text.isEmpty())continue;if(out.length()>0)out.append("<br>");out.append(text);}
            return out.toString();
        }
        /** Single-variable quests publish their actual stage, preserving intermediate varbit values. */
        default void publish(Player player) {
            Native950QuestCatalog.Quest definition=Native950QuestRequirements.definition(key());
            if(definition==null)return;
            if(definition.varps.size()+definition.varbits.size()!=1)
                throw new IllegalStateException("Multi-variable quest needs an explicit publisher: "+key());
            int stage=Native950QuestProgress.stage(player,key());
            for(int[] row:definition.varps)player.getVarsManager().setVar(row[0],stage);
            for(int[] row:definition.varbits)player.getVarsManager().setVarBit(row[0],stage);
        }
    }

    /**
     * Legacy 910 quests the journal reports coarse started/completed state for. These are NOT
     * implemented by this port - the mapping only lets an unimplemented quest show honest state
     * instead of always reading "not started".
     */
    private static final Map<Integer, QuestManager.Quests> LEGACY;

    private static final Map<Integer, Native950Quest> IMPLEMENTED = new LinkedHashMap<Integer, Native950Quest>();
    /** QUESTS100: every registered module, the table rows that failed to load, and the table rows not landed yet. */
    private static final java.util.List<Native950QuestModule> MODULES = new java.util.ArrayList<Native950QuestModule>();
    private static final Map<Integer, String> MODULE_FAILURES = new LinkedHashMap<Integer, String>();
    private static final java.util.Set<Integer> TABLE_ABSENT = new java.util.LinkedHashSet<Integer>();

    static {
        Map<Integer, QuestManager.Quests> legacy = new LinkedHashMap<Integer, QuestManager.Quests>();
        legacy.put(126, QuestManager.Quests.KINGS_RANSOM);
        legacy.put(136, QuestManager.Quests.PERIL_OF_ICE_MONTAINS);
        legacy.put(162, QuestManager.Quests.NOMADS_REQUIEM);
        LEGACY = Collections.unmodifiableMap(legacy);

        // QUESTS100 foundation: the pre-foundation quests register as modules too. The seven stream quests and
        // the housing tutorial are thin adapters over their unchanged statics (their router lines still dispatch
        // them); Ernest the Chicken and Gertrude's Cat are full modules dispatched by Native950QuestHooks.
        registerModule(Native950QuestLegacyModules.cooksAssistant());
        registerModule(Native950QuestLegacyModules.druidicRitual());
        registerModule(Native950QuestLegacyModules.sheepShearer());
        registerModule(Native950QuestLegacyModules.witchsPotion());
        registerModule(Native950QuestLegacyModules.restlessGhost());
        registerModule(Native950QuestLegacyModules.goblinDiplomacy());
        registerModule(Native950QuestLegacyModules.vampyreSlayer());
        registerModule(Native950ErnestTheChicken.registryEntry());
        registerModule(Native950GertrudesCat.registryEntry());
        registerModule(Native950QuestLegacyModules.housingTutorial());
        // The QUESTS100 pre-assigned table: a missing class is "not landed yet"; a broken one is reported, never fatal here.
        for (Object[] row : Native950QuestModuleTable.ROWS) loadModule((Integer) row[0], (String) row[1]);
    }

    /**
     * Loads one table row reflectively. A class that does not exist yet leaves the quest "not available yet";
     * a class that fails to link, construct or register is recorded in {@link #moduleFailures()} (preflight
     * {@link #verifyModules()} and the acceptances report it) and never escapes this class's initialiser,
     * because a failed {@code <clinit>} would make every quest unusable.
     */
    static void loadModule(int key, String simpleName) {
        Class<?> type;
        try { type = Class.forName("com.rs.game.player.client." + simpleName); }
        catch (ClassNotFoundException notLandedYet) { TABLE_ABSENT.add(key); return; }
        catch (LinkageError broken) { failed(key, simpleName, broken); return; }
        try {
            if (!Native950QuestModule.class.isAssignableFrom(type)) throw new IllegalStateException(simpleName + " is not a Native950QuestModule");
            java.lang.reflect.Constructor<?> constructor = type.getDeclaredConstructor();
            constructor.setAccessible(true);
            Native950QuestModule module = (Native950QuestModule) constructor.newInstance();
            if (module.key() != key) throw new IllegalStateException("key " + module.key() + " != table key " + key);
            registerModule(module);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError | AssertionError | StackOverflowError broken) {
            failed(key, simpleName, broken instanceof java.lang.reflect.InvocationTargetException && broken.getCause() != null ? broken.getCause() : broken);
        }
    }
    private static void failed(int key, String simpleName, Throwable broken) {
        MODULE_FAILURES.put(key, simpleName + ": " + broken);
        System.err.println("[Valthyron952] quest module " + simpleName + " (key " + key + ") failed to load: " + broken);
    }

    /** Registers a module as both the quest implementation and a hook owner. */
    static synchronized void registerModule(Native950QuestModule module) {
        register(module);
        MODULES.add(module);
        Native950QuestHooks.invalidate();
    }

    /** Acceptance/JUnit seam: registers a test-only module (any key not already registered). */
    static synchronized void registerTestModule(Native950QuestModule module) { registerModule(module); }

    /** Acceptance/JUnit seam: removes a module registered by {@link #registerTestModule}. */
    static synchronized void unregisterTestModule(Native950QuestModule module) {
        if (module == null || IMPLEMENTED.get(module.key()) != module) return;
        IMPLEMENTED.remove(module.key());
        MODULES.remove(module);
        Native950QuestHooks.invalidate();
    }

    /** Every registered module, in registration order (pre-foundation quests first, then the table order). */
    static synchronized java.util.List<Native950QuestModule> modules() { return Collections.unmodifiableList(new java.util.ArrayList<Native950QuestModule>(MODULES)); }

    /** Table rows whose class exists but did not load: key -> reason. */
    static Map<Integer, String> moduleFailures() { return Collections.unmodifiableMap(MODULE_FAILURES); }

    /** Table keys whose class has not landed yet. */
    static java.util.Set<Integer> absentModules() { return Collections.unmodifiableSet(TABLE_ABSENT); }

    /**
     * Preflight for every module: nothing failed to load, every key is a catalogue quest, every module's
     * {@code verifyCacheBindings} passes, no module lists an id that an ordinary claim would need but its
     * interface cannot answer, and hook throws seen so far are reported. Throws once with the full list.
     */
    public static void verifyModules() {
        java.util.List<String> problems = new java.util.ArrayList<String>();
        for (Map.Entry<Integer, String> failure : MODULE_FAILURES.entrySet()) problems.add("load " + failure.getKey() + ": " + failure.getValue());
        try { Native950QuestLamps.verifyCacheBindings(); } catch (RuntimeException broken) { problems.add("quest lamps: " + broken); }
        for (Native950QuestModule module : modules()) {
            String name = module.getClass().getName();
            try {
                if (Native950QuestCatalog.get(module.key()) == null) problems.add(name + ": key " + module.key() + " is not a catalogue quest");
                module.verifyCacheBindings();
            } catch (RuntimeException | LinkageError | AssertionError | StackOverflowError broken) {
                problems.add(name + " (key " + module.key() + "): " + broken);
            }
        }
        problems.addAll(Native950QuestHooks.audit());
        if (!problems.isEmpty()) throw new IllegalStateException("Quest modules failed verification: " + problems);
    }

    private Native950QuestRegistry() { }

    static synchronized void register(Native950Quest quest) {
        if (quest == null) throw new IllegalArgumentException("null quest");
        if (IMPLEMENTED.containsKey(quest.key()))
            throw new IllegalStateException("Duplicate quest registration for key " + quest.key());
        IMPLEMENTED.put(quest.key(),quest);
    }

    /** Every ordinary start route shares the cache requirement gate. */
    public static boolean start(Player player,int key) {
        Native950Quest quest=IMPLEMENTED.get(key);
        if(player==null||quest==null||status(player,key)!=0)return false;
        String refusal=Native950QuestRequirements.refusalFor(player,key);
        if(refusal!=null){player.sendMessage(refusal);return false;}
        try{return quest.start(player);}catch(RuntimeException|LinkageError|AssertionError|StackOverflowError broken){isolated(quest,"start",broken);return false;} // QUESTS100: a broken module never breaks the caller
    }
    public static int questPoints(Player player) {
        if(player==null||com.rs.cache.Cache.STORE==null)return 0;
        int points=0;
        for(Native950QuestCatalog.Quest q:Native950QuestCatalog.all())
            if(status(player,q.key)==2)points+=q.points; // QUESTS100: status() also answers unimplemented keys from saved rows (rowStatus)
        return points;
    }
    public static void publish(Player player) {
        if(player==null||player.getVarsManager()==null)return;
        for(Native950Quest quest:implementations())publishOne(player,quest); // QUESTS100: isolated per quest (this is the login publish)
        if(com.rs.cache.Cache.STORE!=null)player.getVarsManager().setVar(1297,questPoints(player));
    }

    /**
     * The one completion pipeline every quest uses (round 6). The quest calls it once, on the transition
     * into its completed stage, after it has committed that stage (and whatever rewards fit); nothing here
     * grants anything. It
     * <ol>
     * <li>publishes the quest's own state and the quest-point total (varp 1297) on the wire - Cook's
     *     Assistant and Druidic Ritual used to leave both only in the server's VarsManager, so the client's
     *     counter stayed stale until the journal was reopened;</li>
     * <li>opens the completion screen with the cache quest name, the quest points and the quest's reward
     *     lines;</li>
     * <li>plays "Quest Complete 3" (index-40 archive 21096, pinned) for a novice quest;</li>
     * <li>prints the retail chat line, the quest achievement's
     *     {@code {{RSFontAchievement}}} text: "Congratulations! You have completed: '&lt;name&gt;' -
     *     &lt;description&gt;", where every quest achievement's description is "Complete this quest." and every
     *     miniquest's "Complete this miniquest." (wiki "&lt;quest&gt; (achievement)" infoboxes, e.g. ids 2, 6,
     *     53, 263, 273). The achievement itself (points, log) is not tracked (#17).</li>
     * </ol>
     *
     * @return false when the quest is unknown or not actually complete, in which case nothing is sent
     */
    public static boolean complete(Player player, int key) {
        Native950Quest quest=IMPLEMENTED.get(key);
        if(player==null||quest==null||quest.status(player)!=2)return false;
        Native950QuestCatalog.Quest definition=Native950QuestCatalog.get(key);
        if(definition==null)return false;
        publishOne(player,quest);
        sendState(player,definition);
        Native950Quests.progressChanged(player);
        if(player.isNative950()&&player.getRealChannel()!=null&&player.getRealChannel().isActive()){
            Native950QuestCompletion.show(player,definition.name,completionRewards(player,quest,definition));
            Native950QuestR6Pins.playCompletionJingle(player,definition);
        }
        player.sendMessage(completionMessage(definition));
        Native950LeaguesLumbridge.quest(player, key);
        Native950LeaguesDraynor.quest(player, key);
        Native950LeaguesVarrock.quest(player, key);
        Native950LeaguesAnachronia.quest(player, key);
        Native950LeaguesKaramja.quest(player, key);
        Native950LeaguesDesert.quest(player, key);
        return true;
    }

    /** The retail quest-achievement chat line (see {@link #complete}). */
    static String completionMessage(Native950QuestCatalog.Quest definition) {
        return "Congratulations! You have completed: '"+definition.name+"' - "+(definition.miniquest()?"Complete this miniquest.":"Complete this quest.");
    }

    /** Quest points first (from the cache definition), then the quest's own lines; a miniquest says it awards none. */
    static String completionRewards(Player player, Native950Quest quest, Native950QuestCatalog.Quest definition) {
        String lines;try{lines=quest.rewards(player);}catch(RuntimeException|LinkageError|AssertionError|StackOverflowError broken){isolated(quest,"rewards",broken);lines="";}if(lines==null)lines="";
        if(definition.points>0)return definition.points+" Quest Point"+(definition.points==1?"":"s")+(lines.isEmpty()?"":"<br>"+lines);
        return lines.isEmpty()?"No Quest Points":lines+"<br>No Quest Points";
    }

    /** Sends the quest's own varps (and varbits' base varps) and varp 1297 as the server now holds them. */
    static void sendState(Player player, Native950QuestCatalog.Quest definition) {
        if(player.getVarsManager()==null)return;
        int points=questPoints(player);
        player.getVarsManager().setVar(1297,points);
        if(!player.isNative950()||player.getRealChannel()==null||!player.getRealChannel().isActive())return;
        java.util.Set<Integer> varps=new java.util.LinkedHashSet<Integer>();
        for(int[] row:definition.varps)varps.add(row[0]);
        for(int[] row:definition.varbits)varps.add(com.rs.cache.loaders.VarBitDefinitions.getClientVarpBitDefinitions(row[0]).baseVar);
        for(int id:varps)player.getRealChannel().write(com.rs.network.protocol.modern950.Native950Packets.varp(id,player.getVarsManager().getValue(id)));
        player.getRealChannel().write(com.rs.network.protocol.modern950.Native950Packets.varp(1297,points));
    }

    /** The implementation for a catalogue key, or null when the port does not implement it. */
    public static Native950Quest implementation(int key) { return IMPLEMENTED.get(key); }

    public static boolean implemented(int key) { return IMPLEMENTED.containsKey(key); }

    public static Collection<Native950Quest> implementations() {
        return Collections.unmodifiableCollection(IMPLEMENTED.values());
    }

    /** Catalogue keys this port implements, in registration order. */
    public static Collection<Integer> implementedKeys() {
        return Collections.unmodifiableCollection(IMPLEMENTED.keySet());
    }

    // QUESTS10 biohazard: the public end of the quest teleport signal (ControlerManager.magicTeleported).
    public static void afterTeleport(Player player, int type) { Native950QuestHooks.afterTeleport(player, type); }

    /**
     * 0/1/2 for any catalogue key: this port's own state where the quest is implemented, the 910
     * QuestManager's coarse state where only a legacy quest exists, and not-started otherwise.
     */
    public static int status(Player player, int key) {
        Native950Quest quest = IMPLEMENTED.get(key);
        if (quest != null) {
            try { return quest.status(player); }
            catch (RuntimeException | LinkageError | AssertionError | StackOverflowError broken) { isolated(quest, "status", broken); return 0; } // QUESTS100: fails closed
        }
        QuestManager.Quests legacy = LEGACY.get(key);
        // QUESTS100: a saved row answers before the 910 QuestManager (only native code writes rows: a module that failed
        // to load, or a prerequisite an acceptance marked complete before its class landed, e.g. Perils of Ice Mountain).
        if (legacy == null || Native950QuestProgress.stage(player, key) > 0) return rowStatus(player, key);
        if (player == null || player.getQuestManager() == null) return 0;
        if (player.getQuestManager().completedQuest(legacy)) return 2;
        return player.getQuestManager().getQuestStage(legacy) >= 0 ? 1 : 0;
    }

    /**
     * QUESTS100: the status of a key with no implementation, from a saved row alone: the cache's completed
     * value or above is 2, any other stage 1. Production has no rows for quests that are not implemented;
     * this lets an acceptance mark a prerequisite quest complete with {@link Native950QuestProgress#set}
     * before that quest's class exists, and keeps quest points stable if a module ever fails to load.
     */
    static int rowStatus(Player player, int key) {
        if (player == null) return 0;
        int stage = Native950QuestProgress.stage(player, key);
        if (stage <= 0) return 0;
        if (com.rs.cache.Cache.STORE == null) return 1;
        Native950QuestCatalog.Quest definition = Native950QuestCatalog.get(key);
        if (definition == null) return 1;
        int completed = Integer.MAX_VALUE;
        for (int[] row : definition.varps) completed = Math.min(completed, row[2]);
        for (int[] row : definition.varbits) completed = Math.min(completed, row[2]);
        return stage >= completed ? 2 : 1;
    }

    /** QUESTS100: one quest's publish, isolated: a broken module must never break login, completion or the quest list. */
    public static void publishOne(Player player, Native950Quest quest) {
        if (player == null || quest == null) return;
        try { quest.publish(player); } catch (RuntimeException | LinkageError | AssertionError | StackOverflowError broken) { isolated(quest, "publish", broken); }
    }

    /** QUESTS100: one quest's journal lines for the quest UI, isolated. */
    public static java.util.List<String> journal(Player player, int key) {
        Native950Quest quest = IMPLEMENTED.get(key);
        if (quest == null) return Collections.emptyList();
        try { java.util.List<String> lines = quest.journal(player); return lines == null ? Collections.<String>emptyList() : lines; }
        catch (RuntimeException | LinkageError | AssertionError | StackOverflowError broken) { isolated(quest, "journal", broken); return Collections.singletonList("This quest's journal is unavailable right now."); }
    }

    private static void isolated(Native950Quest quest, String hook, Throwable broken) {
        if (quest instanceof Native950QuestModule) Native950QuestHooks.failed((Native950QuestModule) quest, hook, broken);
        else System.err.println("[Valthyron952] quest " + quest.key() + " " + hook + " failed and was isolated: " + broken);
    }

    /** Keys the journal can report any state for at all: implemented plus legacy-backed. */
    public static boolean reportsState(int key) { return IMPLEMENTED.containsKey(key) || LEGACY.containsKey(key); }
}
