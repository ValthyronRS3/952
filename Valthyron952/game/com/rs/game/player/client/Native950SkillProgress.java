package com.rs.game.player.client;
import com.rs.game.player.Player;
import java.io.*;
import java.util.*;

/** Version1..6 skill state, stored atomically alongside XP/containers.
 * Version6 changes only ore-box pair amounts from unsigned-short to int. The encoder
 * retains the exact version5 layout while all counts fit in65535; larger spirit stacks
 * select version6. Every following block retains its previous layout and meaning.
 */
public final class Native950SkillProgress {
    // Retain the historical 128 KiB allowance for skill blocks in addition to the feature envelope.
    public static final int MAX_BYTES=131072+Native950FeatureState.MAX_BYTES;
    /**
     * Runecrafting fourth-pass block magic and layout. 109 bytes: int magic 'RC95', byte layout 1,
     * byte field count 24, 24 ints of pouch state (storedItemId, storedCount, usesLeft, preferredEssence
     * per pouch family), short charger essence, short altar charges, byte binding-necklace charges,
     * short wicked-hood attunement. The magic is a positional sanity check on the consolidated
     * version-5 section. See reports/runecrafting.md "Persistence".
     */
    /** Upper bound on any single length-prefixed version-5 block; a larger prefix means the tail is unreadable. */
    private static final int MAX_BLOCK_INTS=4096;
    /** Bytes the Necromancy version-5 block spends on its glyph/light slot rows (one byte each). */
    public static final int NECROMANCY_SLOT_BYTES=Native950Rituals.emptySnapshot().length-5;
    public static final int RUNECRAFTING_MAGIC=0x52433935, RUNECRAFTING_LAYOUT=1;
    public static final int RUNECRAFTING_BLOCK_BYTES=4+1+1+(Native950RunecraftingPouches.Pouch.values().length*Native950RunecraftingPouches.FIELDS*4)+2+2+1+2;
    public static final Native950SkillProgress EMPTY=new Native950SkillProgress(new int[128],new int[64],Collections.<Native950Farming.Plot>emptyList(),0,0,false);
    private final int[] invention,archaeology,excavation,familiar,toolbelt;
    /** Fourth-pass Fishing: barbarian rod learned, barehanded learned, barehanded active, GWS toggle. */
    public final int fishingFlags;
    private final boolean[] boons;
    public final int inventionResearch;
    /** Fourth-pass Invention: the junk refiner's progress; the blueprint bits live in {@link V5}. */
    public final int refinerProgress;
    private final List<Native950Farming.Plot> plots;
    public final int dungeonTokens,dungeonCompletions;
    public final boolean interruptedDungeon;
    // ---- version 5, fourth skill pass. One field per contributing skill; see the encode() comment. ----
    /** Fletching unlock bits (bit0 broad ammunition). */
    public final int fletchingUnlocks;
    /** Melee combat experience selection and auto-retaliate, one byte. */
    public final int combatSettings;
    /** Prayer: grinder/cremation flags, unclaimed ecto-tokens, powder expiry, Wilderness tier. */
    private final int[] prayer;
    /** Runecrafting pouch state, soul altar state, binding-necklace charges, wicked-hood attunement. */
    private final int[] runecraftingPouches,runecraftingSoul;
    public final int bindingNecklaceCharges,wickedHoodUnlocks;
    /** Dungeoneering floors/buffs/resource dungeons (10 ints, see reports/dungeoneering.md). */
    private final int[] dungeon;
    /** Mining: (itemId, amount) pairs of the shared ore box contents. */
    private final int[] oreBox;
    /** Summoning: familiar special-move points then the beast-of-burden contents. */
    private final int[] familiarStorage;
    /** Woodcutting: flat wood box contents, see Native950WoodcuttingItems.snapshot. */
    private final int[] woodBoxes;
    /** Merge round 2: every version-5 block appended AFTER V4 Woodcutting. See {@link V5}. */
    private final V5 v5;
    public Native950SkillProgress(int[] invention,int[] archaeology,List<Native950Farming.Plot> plots,int tokens,int completions,boolean interrupted){
        this(invention,archaeology,plots,tokens,completions,interrupted,new int[2]);
    }
    public Native950SkillProgress(int[] invention,int[] archaeology,List<Native950Farming.Plot> plots,int tokens,int completions,boolean interrupted,int[] excavation){
        this(invention,archaeology,plots,tokens,completions,interrupted,excavation,0,new boolean[Native950Divination.BOON_SLOTS],new int[2]);
    }
    public Native950SkillProgress(int[] invention,int[] archaeology,List<Native950Farming.Plot> plots,int tokens,int completions,boolean interrupted,int[] excavation,int research,boolean[] boons,int[] familiar){
        this(invention,archaeology,plots,tokens,completions,interrupted,excavation,research,boons,familiar,new int[0]);
    }
    /** Versions 1-4 state only: every version-5 field takes its documented default. */
    public Native950SkillProgress(int[] invention,int[] archaeology,List<Native950Farming.Plot> plots,int tokens,int completions,boolean interrupted,int[] excavation,int research,boolean[] boons,int[] familiar,int[] toolbelt){
        this(invention,archaeology,plots,tokens,completions,interrupted,excavation,research,boons,familiar,toolbelt,
            0,Native950CombatSettings.DEFAULT,new int[0],
            Native950RunecraftingPouches.defaults(),new int[2],Native950RunecraftingCombination.NECKLACE_CHARGES,Native950RunecraftingHood.DEFAULT_UNLOCKS,
            new int[0],new int[0],new int[]{0},new int[0],V5.create());
    }
    /** Versions 1-4 state plus the merge-round-2 version-5 holder; round-1 version-5 fields default. */
    public Native950SkillProgress(int[] invention,int[] archaeology,List<Native950Farming.Plot> plots,int tokens,int completions,boolean interrupted,int[] excavation,int research,boolean[] boons,int[] familiar,int[] toolbelt,V5 v5){
        this(invention,archaeology,plots,tokens,completions,interrupted,excavation,research,boons,familiar,toolbelt,
            0,Native950CombatSettings.DEFAULT,new int[0],
            Native950RunecraftingPouches.defaults(),new int[2],Native950RunecraftingCombination.NECKLACE_CHARGES,Native950RunecraftingHood.DEFAULT_UNLOCKS,
            new int[0],new int[0],new int[]{0},new int[0],v5);
    }
    /** Round-1 field order only; every merge-round-2 version-5 field takes its documented default. */
    public Native950SkillProgress(int[] invention,int[] archaeology,List<Native950Farming.Plot> plots,int tokens,int completions,boolean interrupted,int[] excavation,int research,boolean[] boons,int[] familiar,int[] toolbelt,
                                  int fletchingUnlocks,int combatSettings,int[] prayer,
                                  int[] runecraftingPouches,int[] runecraftingSoul,int necklaceCharges,int hoodUnlocks,
                                  int[] dungeon,int[] oreBox,int[] familiarStorage,int[] woodBoxes){
        this(invention,archaeology,plots,tokens,completions,interrupted,excavation,research,boons,familiar,toolbelt,
            fletchingUnlocks,combatSettings,prayer,runecraftingPouches,runecraftingSoul,necklaceCharges,hoodUnlocks,
            dungeon,oreBox,familiarStorage,woodBoxes,V5.create());
    }
    /**
     * Full constructor. The trailing parameters are the consolidated version-5 fields and appear in
     * exactly the order encode() writes them: fixed-width blocks first (Fletching, melee, Prayer,
     * Runecrafting), then the length-prefixed blocks (Dungeoneering, Mining, Summoning, Woodcutting).
     * Merge round 2 appended its own blocks AFTER V4 Woodcutting; they are carried by the named {@link V5}
     * holder rather than by a thirty-parameter positional tail, and encode()/decode() walk them in the
     * order documented on that class.
     */
    public Native950SkillProgress(int[] invention,int[] archaeology,List<Native950Farming.Plot> plots,int tokens,int completions,boolean interrupted,int[] excavation,int research,boolean[] boons,int[] familiar,int[] toolbelt,
                                  int fletchingUnlocks,int combatSettings,int[] prayer,
                                  int[] runecraftingPouches,int[] runecraftingSoul,int necklaceCharges,int hoodUnlocks,
                                  int[] dungeon,int[] oreBox,int[] familiarStorage,int[] woodBoxes,V5 v5){
        this.fletchingUnlocks=fletchingUnlocks&Native950FletchingGates.UNLOCK_MASK;
        this.combatSettings=Native950CombatSettings.validate(combatSettings);
        this.prayer=Native950PrayerState.validateSnapshot(prayer);
        this.runecraftingPouches=Native950RunecraftingPouches.validateSnapshot(runecraftingPouches);
        this.runecraftingSoul=Native950RunecraftingSoul.validateSnapshot(runecraftingSoul);
        this.bindingNecklaceCharges=Native950RunecraftingCombination.validateCharges(necklaceCharges);
        this.wickedHoodUnlocks=Native950RunecraftingHood.validate(hoodUnlocks);
        this.dungeon=Native950DungeoneeringProgress.validateSnapshot(dungeon);
        this.oreBox=Native950OreBox.validateSnapshot(oreBox);
        this.familiarStorage=Native950FamiliarStorage.validateSnapshot(familiarStorage);
        this.woodBoxes=Native950WoodcuttingItems.validateSnapshot(woodBoxes);
        this.v5=(v5==null?V5.create():v5).copy();
        this.fishingFlags=this.v5.fishingFlags;
        this.refinerProgress=this.v5.refinerProgress;
        this.toolbelt=Native950Toolbelt.validateSnapshot(toolbelt);
        this.inventionResearch=Native950InventionResearch.validate(research);
        this.boons=Native950Divination.validateBoons(boons);
        // Divination's Elder boon is slot 12 of the boon array, which the version-1 boon short cannot
        // carry (it is masked to the legacy 12 bits). The version-5 byte transports it and is re-derived
        // from the array here, so encode() can never disagree with boons().
        if(this.boons.length>Native950Divination.ELDER_BOON_SLOT&&this.v5.divinationElderBoon==1)
            this.boons[Native950Divination.ELDER_BOON_SLOT]=true;
        this.v5.divinationElderBoon(this.boons.length>Native950Divination.ELDER_BOON_SLOT
                &&this.boons[Native950Divination.ELDER_BOON_SLOT]?1:0);
        this.familiar=Native950Familiars.validateSnapshot(familiar);
        this.invention=validated(invention,128);this.archaeology=validated(archaeology,64);
        this.excavation=Native950Archaeology.validateExcavationProgress(excavation);
        if(plots==null||plots.size()>256||tokens<0||completions<0)throw new IllegalArgumentException("Invalid skill progress.");
        Set<String> keys=new HashSet<>();List<Native950Farming.Plot> copied=new ArrayList<>();
        for(Native950Farming.Plot plot:plots){
            if(!Native950Farming.valid(plot)||!keys.add(Integer.toString(plot.objectId)))throw new IllegalArgumentException("Invalid or duplicate Farming patch.");
            copied.add(plot);
        }
        // Farming's version-5 block is parallel to this list. A block that does not match the patch
        // count is dropped whole (the patches then resume growth from plantedAt, exactly as a
        // version 1-4 save does); a matching one is folded in here and re-derived below, so encode()
        // always writes what the patches actually hold.
        if(this.v5.farmingFlags.length==copied.size())
            for(int i=0;i<copied.size();i++){
                Native950Farming.Plot plot=copied.get(i);
                copied.set(i,new Native950Farming.Plot(plot.objectId,plot.x,plot.y,plot.plane,plot.seedId,
                        plot.plantedAt,plot.cleared,plot.compost,plot.harvestRemaining,
                        this.v5.farmingFlags[i],this.v5.farmingCycleAt[i]));
            }
        int[] plotFlags=new int[copied.size()];long[] plotCycle=new long[copied.size()];
        for(int i=0;i<copied.size();i++){plotFlags[i]=copied.get(i).flags;plotCycle[i]=copied.get(i).cycleAt;}
        this.v5.farmingPlots(plotFlags,plotCycle);
        this.plots=Collections.unmodifiableList(copied);dungeonTokens=tokens;dungeonCompletions=completions;interruptedDungeon=interrupted;
    }
    private static int[] validated(int[] values,int size){
        if(values==null||values.length!=size)throw new IllegalArgumentException("Invalid material storage.");
        int[] result=values.clone();for(int v:result)if(v<0)throw new IllegalArgumentException("Negative material count.");return result;
    }
    public int[] invention(){return invention.clone();}public int[] archaeology(){return archaeology.clone();}public int[] excavation(){return excavation.clone();}
    public List<Native950Farming.Plot> plots(){return plots;}
    public boolean[] boons(){return boons.clone();}public int[] familiar(){return familiar.clone();}public int[] toolbelt(){return toolbelt.clone();}
    public int[] prayer(){return prayer.clone();}
    public int[] runecraftingPouches(){return runecraftingPouches.clone();}public int[] runecraftingSoul(){return runecraftingSoul.clone();}
    public int[] dungeon(){return dungeon.clone();}
    public int[] oreBox(){return oreBox.clone();}
    public int[] familiarStorage(){return familiarStorage.clone();}
    public int[] woodBoxes(){return woodBoxes.clone();}
    public static Native950SkillProgress capture(Player p){return new Native950SkillProgress(Native950Invention.materials(p),
        Native950Archaeology.materials(p),Native950Farming.snapshot(p),Native950Dungeoneering.tokens(p),
        Native950Dungeoneering.completed(p),Native950Dungeoneering.interrupted(p),Native950Archaeology.excavationProgress(p),Native950InventionResearch.tier(p),Native950Divination.boons(p),Native950Familiars.snapshot(p),Native950Toolbelt.snapshot(p),
        Native950FletchingGates.unlocks(p),Native950CombatSettings.snapshot(p),Native950PrayerState.snapshot(p),
        Native950RunecraftingPouches.snapshot(p),Native950RunecraftingSoul.snapshot(p),Native950RunecraftingCombination.charges(p),Native950RunecraftingHood.unlocks(p),
        Native950Dungeoneering.progressSnapshot(p),Native950OreBox.snapshot(p),Native950FamiliarStorage.snapshot(p),Native950WoodcuttingItems.snapshot(p),
        V5.capture(p));}
    public void restore(Player p){
        Native950InventionResearch.restore(p,inventionResearch);Native950Divination.restoreBoons(p,boons());Native950Familiars.restore(p,familiar());Native950FamiliarStorage.restore(p,familiarStorage());Native950Toolbelt.restore(p,toolbelt());
        Native950FletchingGates.restore(p,fletchingUnlocks);Native950CombatSettings.restore(p,combatSettings);Native950PrayerState.restore(p,prayer());
        Native950RunecraftingPouches.restore(p,runecraftingPouches());Native950RunecraftingSoul.restore(p,runecraftingSoul());
        Native950RunecraftingCombination.restoreCharges(p,bindingNecklaceCharges);Native950RunecraftingHood.restore(p,wickedHoodUnlocks);
        Native950OreBox.restore(p,oreBox());Native950WoodcuttingItems.restore(p,woodBoxes());
        Native950Invention.restoreMaterials(p,invention());Native950Archaeology.restoreMaterials(p,archaeology());
        Native950Archaeology.restoreExcavationProgress(p,excavation());
        Native950Farming.restore(p,plots);Native950Dungeoneering.restoreProgress(p,dungeonTokens,dungeonCompletions,interruptedDungeon,dungeon());
        v5.restore(p);
    }
    /**
     * Version 5, MERGE ROUND 2. Every block below is appended AFTER V4 Woodcutting, because inserting a
     * new fixed-width field into the round-1 section would move every length-prefixed block and invalidate
     * the forward-computed offsets asserted in Native950SkillProgressTest, Native950MiningDataTest and
     * Native950PrayerTablesTest.
     *
     * The fields are NAMED rather than positional so the full constructor does not grow a thirty-parameter
     * tail; encode() and decode() walk them in exactly the declared order, which is alphabetical by owning
     * skill. The same field-granular failure policy applies: a bad field takes its documented default and
     * EVERY other field survives; only a structurally unreadable tail abandons the rest (decode returns
     * false and the caller drains).
     */
    public static final class V5 {
        // ---- Agility: s32 block length (<=64), then length/2 u16 per-course lap counters (9 slots) ----
        int[] agilityLaps=new int[Native950AgilityProgress.SLOTS];
        // ---- Archaeology: u16 hotspot pair count (<=512, even), n x s32; u8 artefact-history count (<=5),
        //      n x s32; u16 uncovered count (<=256), n x s32 ----
        int[] archHotspots=new int[0],archArtefacts=new int[0],archUncovered=new int[0];
        // ---- Construction: u16 learned furniture-plan count (<= MAX_PLANS), then count x s32 plan item id,
        //      strictly ascending and duplicate-free ----
        int[] constructionPlans=new int[0];
        // ---- Divination: u8 Elder boon flag (boon slot 12, appended after the legacy 12-bit short) ----
        int divinationElderBoon;
        // ---- Farming: s32 plot count (must equal the version-1 patch list), then per plot
        //      { s32 flags (bits 0-5 diseased/dead/watered/protected/checked/chopped, 6-12 picks,
        //        13-20 stage, 21 harvest lives, 22 ultra-growth used, 23-25 Plant Power tier, 26 vine frame (SKILLS15 farming),
        //        27-31 reserved zero), s64 cycleAt epoch millis } ----
        int[] farmingFlags=new int[0];long[] farmingCycleAt=new long[0];
        // ---- Firemaking: s64 bonfire boost expiry epoch millis, u16 percentage tenths, u16 granted minutes ----
        long[] bonfireBoost=new long[3];
        // ---- Fishing: u8 flags (bit0 barbarian rod learned, bit1 bare-handed learned,
        //      bit2 bare-handed active, bit3 great white toggle) ----
        int fishingFlags;
        // ---- Invention: u16 blueprint byte count (always SAVED_BYTES = 20), that many bytes of
        //      discovered-blueprint bits, then u8 junk-refiner progress (0..20) ----
        byte[] blueprints=Native950InventionDiscovery.validateSnapshot(null);
        int refinerProgress;
        // ---- Magic: s32 selected standard-book autocast spell struct, or Native950MagicProgress.NONE ----
        int autocastSpell=Native950MagicProgress.NONE;
        // ---- Necromancy: s32 souls, s32 crafted tiers, u8 starter-kit flag, s32 focus item,
        //      s32 focus amount, then one signed byte per glyph/light slot and durability ----
        int[] necromancy=Native950Rituals.emptySnapshot();
        // ---- Slayer: u8 blocked count + n x u16 category ids; u8 preferred count + n x u16;
        //      u16 initial task amount; u8 extend flag ----
        int[] slayerBlocked=new int[0],slayerPreferred=new int[0];
        int slayerInitialAmount;boolean slayerExtended;
        // ---- Money pouch: s32 coins held in the pouch (0..Integer.MAX_VALUE). APPENDED LAST, after
        //      Slayer, by feature/money-pouch. Player.money had no 950 save path at all before this,
        //      so "Add to pouch" would have destroyed the coins at logout. See reports/money-pouch.md.
        //      COINS64: held as a long (0..Native950Coins.MAX). The s32 slot keeps its place and carries
        //      min(total, 2^31-1); a total above that ALSO writes feature tag Native950MoneyPouch.SAVE_TAG
        //      (u8 version 1, s64 total). Old saves have no tag and load unchanged; see Native950MoneyPouch.
        long moneyPouch;
        // ---- Quests (Cook's Assistant and any later quest): u8 row count (<= MAX_QUESTS = 64), then
        //      rows x { u16 public quest key, s32 cache-defined stage, u8 server-side flags }, strictly
        //      ascending by key. Quest state is not skill progress, but it shares this section because
        //      Native950SaveStore has no per-section fallback and a brand-new section that failed to
        //      decode would fail the whole character. See Native950QuestProgress. ----
        int[] quests=new int[0];
        // ---- Music: u16 unlocked-track count (<= Native950MusicPlayer.MAX_TRACKS), then that many
        //      s32 cache track ids, strictly ascending. APPENDED after Quests by the music-player
        //      pass; a save written before it ends after the quest rows, which decode treats as
        //      "no unlocked tracks" rather than a broken profile. ----
        int[] musicTracks=new int[0];
        Native950FeatureState features=Native950FeatureState.EMPTY;

        private V5(){}
        public static V5 create(){return new V5();}
        V5 copy(){
            V5 c=new V5();
            c.agilityLaps=agilityLaps.clone();
            c.archHotspots=archHotspots.clone();c.archArtefacts=archArtefacts.clone();c.archUncovered=archUncovered.clone();
            c.constructionPlans=constructionPlans.clone();
            c.divinationElderBoon=divinationElderBoon;
            c.farmingFlags=farmingFlags.clone();c.farmingCycleAt=farmingCycleAt.clone();
            c.bonfireBoost=bonfireBoost.clone();
            c.fishingFlags=fishingFlags;
            c.blueprints=blueprints.clone();c.refinerProgress=refinerProgress;
            c.autocastSpell=autocastSpell;
            c.necromancy=necromancy.clone();
            c.slayerBlocked=slayerBlocked.clone();c.slayerPreferred=slayerPreferred.clone();
            c.slayerInitialAmount=slayerInitialAmount;c.slayerExtended=slayerExtended;
            c.moneyPouch=moneyPouch;
            c.quests=quests.clone();
            c.musicTracks=musicTracks.clone();
            c.features=features;
            return c;
        }
        public V5 moneyPouch(long v){this.moneyPouch=Native950MoneyPouch.validateSaved(v);return this;}
        public V5 agilityLaps(int[] v){this.agilityLaps=Native950AgilityProgress.validate(v);return this;}
        public V5 archaeology(int[] hotspots,int[] artefacts,int[] uncovered){
            this.archHotspots=Native950Archaeology.validateHotspots(hotspots);
            this.archArtefacts=Native950Archaeology.validateArtefactHistory(artefacts);
            this.archUncovered=Native950Archaeology.validateUncovered(uncovered);return this;
        }
        public V5 constructionPlans(int[] v){this.constructionPlans=Native950ConstructionPlans.validateSnapshot(v);return this;}
        public V5 divinationElderBoon(int v){this.divinationElderBoon=v==1?1:0;return this;}
        /**
         * Farming's block is parallel to the version-1 patch list rather than a value of its own:
         * Native950SkillProgress folds these back into its Plot records, and re-reads them from the
         * final list before encode(), so the two can never disagree. A row whose flags or cycle time
         * are out of range is zeroed on its own; the rest of the patches keep their state.
         */
        public V5 farmingPlots(int[] flags,long[] cycleAt){
            if(flags==null||cycleAt==null||flags.length!=cycleAt.length){
                this.farmingFlags=new int[0];this.farmingCycleAt=new long[0];return this;
            }
            int[] f=flags.clone();long[] c=cycleAt.clone();
            for(int i=0;i<f.length;i++)
                if((f[i]&~Native950Farming.FLAG_LIMIT)!=0||c[i]<0||c[i]>=4102444800000L){f[i]=0;c[i]=0;} // SKILLS15 farming: FRAMEWORK FIX - 0x7FFFFF zeroed every Plant Power plot (tier in bits 23-25) and the vine frame bit 26
            this.farmingFlags=f;this.farmingCycleAt=c;return this;
        }
        public V5 bonfireBoost(long[] v){this.bonfireBoost=validBonfireBoost(v);return this;}
        public V5 fishingFlags(int v){this.fishingFlags=Native950FishingTables.validateFlags(v);return this;}
        public V5 invention(byte[] discovered,int refiner){
            this.blueprints=Native950InventionDiscovery.validateSnapshot(discovered);
            this.refinerProgress=Native950InventionRefiner.validate(refiner);return this;
        }
        public V5 autocastSpell(int v){this.autocastSpell=Native950MagicProgress.validate(v);return this;}
        public V5 necromancy(int[] v){this.necromancy=Native950Rituals.validateSnapshot(v);return this;}
        public V5 slayerLists(int[] blocked,int[] preferred,int initialAmount,boolean extended){
            this.slayerBlocked=Native950SlayerProgress.validateCategories(blocked);
            this.slayerPreferred=Native950SlayerProgress.validateCategories(preferred);
            this.slayerInitialAmount=Native950SlayerProgress.validateAmount(initialAmount);
            this.slayerExtended=extended;return this;
        }
        /** Native quest progress; an out-of-range or out-of-order row is dropped, never thrown on. */
        public V5 quests(int[] rows){this.quests=Native950QuestProgress.validateSnapshot(rows);return this;}
        /** Unlocked music track ids; out-of-range or duplicate entries are dropped, never thrown on. */
        public V5 musicTracks(int[] tracks){this.musicTracks=Native950MusicPlayer.validateSnapshot(tracks);return this;}
        public V5 features(Native950FeatureState state){this.features=Objects.requireNonNull(state);return this;}
        /**
         * A bonfire boost is a bounded, expiring convenience, so anything outside its published range - or a
         * clock change that puts the expiry more than the longest log plus an hour of slack into the future -
         * becomes "no boost" rather than refusing the whole character.
         */
        private static long[] validBonfireBoost(long[] boost){
            if(boost==null||boost.length!=3)return new long[3];
            long[] copy=boost.clone();
            boolean sane=copy[0]>0&&copy[1]>0&&copy[1]<=Native950Bonfire.MAX_BOOST_TENTHS
                    &&copy[2]>0&&copy[2]<=Native950Bonfire.MAX_BOOST_MINUTES
                    &&copy[0]<=System.currentTimeMillis()+(Native950Bonfire.MAX_BOOST_MINUTES+60)*60000L;
            return sane?copy:new long[3];
        }

        static V5 capture(Player p){
            return create()
                .archaeology(Native950Archaeology.captureHotspots(p),Native950Archaeology.captureArtefactHistory(p),
                        Native950Archaeology.captureUncovered(p))
                .constructionPlans(Native950ConstructionPlans.snapshot(p))
                .agilityLaps(Native950AgilityProgress.snapshot(p))
                .bonfireBoost(Native950Bonfire.snapshot(p))
                .fishingFlags(Native950FishingTables.flags(p))
                .invention(Native950InventionDiscovery.snapshot(p),Native950InventionRefiner.progress(p))
                .autocastSpell(Native950MagicProgress.snapshot(p))
                .necromancy(Native950Rituals.snapshot(p))
                .slayerLists(Native950SlayerProgress.blocked(p),Native950SlayerProgress.preferred(p),
                        Native950SlayerProgress.initialAmount(p),Native950SlayerProgress.extended(p))
                .moneyPouch(Native950MoneyPouch.snapshot(p))
                .quests(Native950QuestProgress.snapshot(p))
                .musicTracks(Native950MusicPlayer.snapshot(p))
                .features(Native950FeatureState.capture(p));
        }
        void restore(Player p){
            if(archHotspots.length>0)Native950Archaeology.restoreHotspots(p,archHotspots.clone());
            Native950Archaeology.restoreArtefactHistory(p,archArtefacts.clone());
            Native950Archaeology.restoreUncovered(p,archUncovered.clone());
            Native950ConstructionPlans.restore(p,constructionPlans.clone());
            Native950AgilityProgress.restore(p,agilityLaps.clone());
            Native950Bonfire.restore(p,bonfireBoost.clone());
            Native950FishingTables.restoreFlags(p,fishingFlags);
            Native950InventionDiscovery.restore(p,blueprints.clone());
            Native950InventionRefiner.restore(p,refinerProgress);
            Native950MagicProgress.restore(p,autocastSpell);
            Native950Rituals.restore(p,necromancy.clone());
            Native950SlayerProgress.restore(p,slayerBlocked.clone(),slayerPreferred.clone(),slayerInitialAmount,slayerExtended);
            Native950MoneyPouch.restore(p,moneyPouch);
            Native950QuestProgress.restore(p,quests.clone());
            Native950MusicPlayer.restore(p,musicTracks.clone());
            features.restore(p);
            Native950QuestRegistry.publish(p);
        }
        void encode(DataOutputStream out)throws IOException {encode(out,false);}
        /** {@code wideQuests}: layout 7's quest block (u16 count, s32 flags); false writes the historical narrow bytes. */
        void encode(DataOutputStream out,boolean wideQuests)throws IOException {
            int agilitySlots=Native950AgilityProgress.encodedSlots(agilityLaps); // SKILLS11 agility: the historical 9 slots unless a new slot is used
            out.writeInt(agilitySlots*2);for(int i=0;i<agilitySlots;i++)out.writeShort(agilityLaps[i]);  // Agility
            out.writeShort(archHotspots.length);for(int v:archHotspots)out.writeInt(v);            // Archaeology
            out.writeByte(archArtefacts.length);for(int v:archArtefacts)out.writeInt(v);
            out.writeShort(archUncovered.length);for(int v:archUncovered)out.writeInt(v);
            out.writeShort(constructionPlans.length);                                             // Construction
            for(int id:constructionPlans)out.writeInt(id);
            out.writeByte(divinationElderBoon);                                                  // Divination
            out.writeInt(farmingFlags.length);                                                    // Farming
            for(int i=0;i<farmingFlags.length;i++){out.writeInt(farmingFlags[i]);out.writeLong(farmingCycleAt[i]);}
            out.writeLong(bonfireBoost[0]);                                                      // Firemaking
            out.writeShort((int)bonfireBoost[1]);out.writeShort((int)bonfireBoost[2]);
            out.writeByte(fishingFlags);                                                         // Fishing
            out.writeShort(blueprints.length);out.write(blueprints);                              // Invention
            out.writeByte(refinerProgress);
            out.writeInt(autocastSpell);                                                         // Magic
            out.writeInt(necromancy[0]);out.writeInt(necromancy[1]);out.writeByte(necromancy[2]);  // Necromancy
            out.writeInt(necromancy[3]);out.writeInt(necromancy[4]);
            for(int i=5;i<necromancy.length;i++)out.writeByte(necromancy[i]);
            out.writeByte(slayerBlocked.length);for(int id:slayerBlocked)out.writeShort(id);      // Slayer
            out.writeByte(slayerPreferred.length);for(int id:slayerPreferred)out.writeShort(id);
            out.writeShort(slayerInitialAmount);out.writeByte(slayerExtended?1:0);
            out.writeInt(Native950MoneyPouch.savedLow(moneyPouch));                              // Money pouch (s32 part)
            if(wideQuests){                                                                      // Quests, layout 7
                out.writeShort(quests.length/Native950QuestProgress.ROW);
                for(int i=0;i<quests.length;i+=Native950QuestProgress.ROW){out.writeShort(quests[i]);out.writeInt(quests[i+1]);out.writeInt(quests[i+2]);}
            }else{
            out.writeByte(quests.length/Native950QuestProgress.ROW);                              // Quests
            for(int i=0;i<quests.length;i+=Native950QuestProgress.ROW){
                out.writeShort(quests[i]);out.writeInt(quests[i+1]);out.writeByte(quests[i+2]);
            }
            }
            out.writeShort(musicTracks.length);                                                  // Music
            for(int track:musicTracks)out.writeInt(track);
            // COINS64: the pouch above 2^31-1 rides in its own feature tag; always recomputed from the long.
            features.with(Native950MoneyPouch.SAVE_TAG,Native950MoneyPouch.savedHigh(moneyPouch)).encode(out);
        }
        /** False only when the tail is structurally unreadable; an out-of-range field is defaulted in place. */
        boolean decode(DataInputStream in)throws IOException {return decode(in,false);}
        boolean decode(DataInputStream in,boolean wideQuests)throws IOException {
            int agilityLength=in.readInt();                                                      // Agility
            if(agilityLength<0||agilityLength>64)return false;
            int[] laps=new int[Native950AgilityProgress.SLOTS];
            for(int i=0;i<agilityLength/2;i++){int v=in.readUnsignedShort();if(i<laps.length)laps[i]=Math.min(v,Native950AgilityProgress.MAX_LAPS);}
            for(int skipped=(agilityLength/2)*2;skipped<agilityLength;skipped++)in.readUnsignedByte();
            agilityLaps=Native950AgilityProgress.validate(laps);
            int pairs=in.readUnsignedShort();                                                    // Archaeology
            if(pairs>MAX_BLOCK_INTS)return false;
            int[] rawHotspots=new int[pairs];for(int i=0;i<pairs;i++)rawHotspots[i]=in.readInt();
            int history=in.readUnsignedByte();
            int[] rawArtefacts=new int[history];for(int i=0;i<history;i++)rawArtefacts[i]=in.readInt();
            int uncovered=in.readUnsignedShort();
            if(uncovered>MAX_BLOCK_INTS)return false;
            int[] rawUncovered=new int[uncovered];for(int i=0;i<uncovered;i++)rawUncovered[i]=in.readInt();
            try{archaeology(rawHotspots,rawArtefacts,rawUncovered);}
            catch(IllegalArgumentException outOfRange){archHotspots=new int[0];archArtefacts=new int[0];archUncovered=new int[0];}
            int planCount=in.readUnsignedShort();                                                // Construction
            if(planCount>MAX_BLOCK_INTS)return false;
            int[] rawPlans=new int[planCount];for(int i=0;i<planCount;i++)rawPlans[i]=in.readInt();
            try{constructionPlans=Native950ConstructionPlans.validateSnapshot(rawPlans);}
            catch(IllegalArgumentException outOfRange){constructionPlans=new int[0];}
            divinationElderBoon(in.readUnsignedByte()==1?1:0);                                   // Divination
            int farmingCount=in.readInt();                                                       // Farming
            if(farmingCount<0||farmingCount>MAX_BLOCK_INTS)return false;
            int[] rawFlags=new int[farmingCount];long[] rawCycle=new long[farmingCount];
            for(int i=0;i<farmingCount;i++){rawFlags[i]=in.readInt();rawCycle[i]=in.readLong();}
            farmingPlots(rawFlags,rawCycle);
            long expiry=in.readLong();long tenths=in.readUnsignedShort(),minutes=in.readUnsignedShort();  // Firemaking
            bonfireBoost=validBonfireBoost(new long[]{expiry,tenths,minutes});
            fishingFlags=in.readUnsignedByte()&Native950FishingTables.FLAG_MASK;                 // Fishing
            int discoveredBytes=in.readUnsignedShort();                                          // Invention
            if(discoveredBytes!=blueprints.length)return false;
            byte[] rawBlueprints=new byte[discoveredBytes];in.readFully(rawBlueprints);
            int rawRefiner=in.readUnsignedByte();
            try{invention(rawBlueprints,rawRefiner);}
            catch(IllegalArgumentException outOfRange){
                blueprints=Native950InventionDiscovery.validateSnapshot(null);refinerProgress=0;
            }
            int savedAutocast=in.readInt();                                                      // Magic
            autocastSpell(savedAutocast);
            if(autocastSpell!=savedAutocast)System.out.println("[Valthyron952] Dropped an out-of-range saved autocast spell "
                    +savedAutocast+"; the selection falls back to none.");
            int[] rawNecromancy=Native950Rituals.emptySnapshot();                                // Necromancy
            rawNecromancy[0]=in.readInt();rawNecromancy[1]=in.readInt();rawNecromancy[2]=in.readUnsignedByte();
            rawNecromancy[3]=in.readInt();rawNecromancy[4]=in.readInt();
            for(int i=5;i<rawNecromancy.length;i++)rawNecromancy[i]=in.readByte();
            try{necromancy(rawNecromancy);}
            catch(IllegalArgumentException outOfRange){necromancy=Native950Rituals.emptySnapshot();}
            int blockedCount=in.readUnsignedByte();                                              // Slayer
            if(blockedCount>MAX_BLOCK_INTS)return false;
            int[] rawBlocked=new int[blockedCount];for(int i=0;i<blockedCount;i++)rawBlocked[i]=in.readUnsignedShort();
            int preferredCount=in.readUnsignedByte();
            if(preferredCount>MAX_BLOCK_INTS)return false;
            int[] rawPreferred=new int[preferredCount];for(int i=0;i<preferredCount;i++)rawPreferred[i]=in.readUnsignedShort();
            int rawInitial=in.readUnsignedShort();boolean rawExtended=in.readUnsignedByte()==1;
            try{slayerLists(rawBlocked,rawPreferred,rawInitial,rawExtended);}
            catch(IllegalArgumentException outOfRange){
                slayerBlocked=new int[0];slayerPreferred=new int[0];slayerInitialAmount=0;slayerExtended=false;
            }
            moneyPouch(in.readInt());                                                            // Money pouch
            int questCount=wideQuests?in.readUnsignedShort():in.readUnsignedByte();              // Quests
            // QUESTS100: an over-long block is read in full and CLAMPED by validateSnapshot, never refused,
            // so the music and feature tail after it are still read (a refusal here dropped every feature tag).
            if(questCount>MAX_BYTES/7)return false;
            int[] rawQuests=new int[questCount*Native950QuestProgress.ROW];
            for(int i=0;i<questCount;i++){
                rawQuests[i*Native950QuestProgress.ROW]=in.readUnsignedShort();
                rawQuests[i*Native950QuestProgress.ROW+1]=in.readInt();
                rawQuests[i*Native950QuestProgress.ROW+2]=wideQuests?in.readInt():in.readUnsignedByte();
            }
            quests(rawQuests);
            int musicCount=in.readUnsignedShort();                                               // Music
            if(musicCount>Native950MusicPlayer.MAX_TRACKS)return false;
            int[] rawMusic=new int[musicCount];for(int i=0;i<musicCount;i++)rawMusic[i]=in.readInt();
            try{musicTracks(rawMusic);}
            catch(IllegalArgumentException outOfRange){musicTracks=new int[0];}
            features=Native950FeatureState.decodeSaved(in);
            byte[] pouchHigh=features.get(Native950MoneyPouch.SAVE_TAG);                        // COINS64 pouch > int
            if(pouchHigh!=null){moneyPouch=Native950MoneyPouch.restoreSaved(moneyPouch,pouchHigh);features=features.with(Native950MoneyPouch.SAVE_TAG,null);}
            return true;
        }
    }
    /** Archaeology: excavated hotspot pairs, the recent artefact history and the uncovered list. */
    public int[] archHotspots(){return v5.archHotspots.clone();}
    public int[] archArtefacts(){return v5.archArtefacts.clone();}
    public int[] archUncovered(){return v5.archUncovered.clone();}
    /** Construction: the learned furniture-plan item ids. */
    public int[] constructionPlans(){return v5.constructionPlans.clone();}
    /** Agility: per-course lap counters, {@link Native950AgilityProgress#SLOTS} slots. */
    public int[] agilityLaps(){return v5.agilityLaps.clone();}
    /** Firemaking: bonfire life-point boost {expiry epoch millis, percentage tenths, granted minutes}. */
    public long[] bonfireBoost(){return v5.bonfireBoost.clone();}
    /** Necromancy: the ritual site (souls, crafted tiers, starter kit, focus and the slot rows). */
    public int[] necromancy(){return v5.necromancy.clone();}
    /** Magic: the selected standard-book autocast spell struct, or Native950MagicProgress.NONE. */
    public int autocastSpell(){return v5.autocastSpell;}
    /** Invention: the discovered-blueprint bits (the refiner progress is the field above). */
    public byte[] blueprints(){return v5.blueprints.clone();}
    /** Slayer: reward-shop blocked and preferred category lists, and the Extend bookkeeping. */
    public int[] slayerBlocked(){return v5.slayerBlocked.clone();}
    public int[] slayerPreferred(){return v5.slayerPreferred.clone();}
    public int slayerInitialAmount(){return v5.slayerInitialAmount;}
    public boolean slayerExtended(){return v5.slayerExtended;}
    /** Money pouch: coins held, 0..Native950Coins.MAX (see Native950MoneyPouch.LIMIT). */
    public long moneyPouch(){return v5.moneyPouch;}
    /** Detached snapshot copy for an atomic container/pouch transaction; no format change. */
    public Native950SkillProgress withMoneyPouch(long amount) {
        return new Native950SkillProgress(invention,archaeology,plots,dungeonTokens,dungeonCompletions,
            interruptedDungeon,excavation,inventionResearch,boons,familiar,toolbelt,
            fletchingUnlocks,combatSettings,prayer,runecraftingPouches,runecraftingSoul,
            bindingNecklaceCharges,wickedHoodUnlocks,dungeon,oreBox,familiarStorage,woodBoxes,
            v5.copy().moneyPouch(amount));
    }
    /** Quests: flat {key, stage, flags} rows, strictly ascending by key. See Native950QuestProgress. */
    public int[] quests(){return v5.quests.clone();}
    /** Music: ascending, duplicate-free unlocked track ids. See Native950MusicPlayer. */
    public int[] musicTracks(){return v5.musicTracks.clone();}
    public Native950FeatureState features(){return v5.features;}
    /** The consolidated round-2 version-5 fields; always non-null. */
    public V5 v5(){return v5.copy();}
    /*
     * ======================================================================================
     * CONSOLIDATED VERSION-5 LAYOUT (fourth skill pass, merge round 1)
     * ======================================================================================
     * Versions 1-4 are unchanged and still decode; every version-5 field below is appended
     * after the version-4 toolbelt section, in this exact order. decode() reads them in the
     * same order. Fixed-width blocks come first so that a length-prefixed or variable-length
     * block can never move a fixed field; the length-prefixed blocks follow, Woodcutting last.
     *
     * Version 1-4 header (unchanged, 793 bytes up to the research byte for an empty profile):
     *   int  version (now 5)
     *   int  invention[128], int archaeology[64]
     *   int  excavation[2]                      (version >= 2)
     *   int  dungeonTokens, int dungeonCompletions, byte interruptedDungeon, int plotCount
     *   plotCount x { int objectId, x, y, plane, seedId, long plantedAt, byte cleared, int compost, int harvestRemaining }
     *   byte inventionResearch, short boonBits, int familiar[0], int familiar[1]   (version >= 3)
     *   short toolbeltLength, toolbeltLength x int                                 (version >= 4)
     *
     * Version 5, fixed-width section (123 bytes):
     *   F1 Fletching      u8   unlock bits (bit0 broad ammunition)                         1 byte
     *   F2 melee          u8   combat settings (b0 Attack, b1 Strength, b2 Defence, b3 auto-retaliate)
     *                                                                                      1 byte
     *   F3 Prayer         u8   flags (bit0 grinder auto, bit1 cremation unlocked)
     *                     u16  unclaimed ecto-tokens (0..2555)
     *                     s64  powder-of-burials expiry, epoch millis (0 or <= now + 1h)
     *                     u8   Wilderness achievement tier (0..4)                          12 bytes
     *   F4 Runecrafting   s32  magic 'RC95', u8 layout 1, u8 field count 24,
     *                     24 x s32 pouch state, u16 charger essence, u16 altar charges,
     *                     u8 binding-necklace charges, u16 wicked-hood attunement          109 bytes
     *
     * Version 5, length-prefixed section (variable; Woodcutting last):
     *   V1 Dungeoneering  u16  length (0 or 10), length x s32                              2 + 4n
     *   V2 Mining         u16  ore-box pair count (<= 64), pairs x { s32 itemId, u16 amount 1..150 }
     *                                                                                      2 + 6n
     *   V3 Summoning      u8   familiar special-move points (0..60)
     *                     u8   carried count (0..32), carried x { u16 itemId, s32 amount }  2 + 6n
     *   V4 Woodcutting    u16  flat wood-box length, length x s32                          2 + 4n
     *
     * Merge round 2 appends its own blocks AFTER V4 Woodcutting (carried by {@link V5}, alphabetical
     * by owning skill), then feature/money-pouch appends M1, then the quest pass appends Q1:
     *   M1 Money pouch  s32  coins held in the pouch, min(total, 2^31-1)                  4 bytes
     *                   (COINS64: a total above 2^31-1 also writes feature tag 200 = u8 1, s64 total)
     *   Q1 Quests         u8   started-quest row count (<= Native950QuestProgress.MAX_QUESTS = 64),
     *                     rows x { u16 public quest key, s32 cache-defined stage, u8 server flags },
     *                     strictly ascending by key                                        1 + 7n
     *   Quest state is not skill progress, but it lives here because Native950SaveStore has no
     *   per-section fallback: a separate new section that failed to decode would fail the whole
     *   character. See Native950QuestProgress and reports/cooks-assistant.md.
     *   LAYOUT 7 (QUESTS100 foundation) changes only Q1, and only for a save that needs it (more than
     *   64 rows or a flag word above 255): u16 row count (<= MAX_QUESTS = 512), rows x { u16 key,
     *   s32 stage, s32 flags }, and the V2 ore amounts are s32 as in layout 6. Every other save is
     *   written as layout 5/6 exactly as before. Decode clamps an over-long block instead of refusing it.
     *
     * Each field keeps its own branch's bounds validation (see the validateSnapshot/validate
     * helpers called from the full constructor).
     *
     * FAILURE POLICY (uniform, deliberate): a bad version-5 field NEVER fails the whole profile.
     * Native950SaveStore.decode has no per-section fallback, so throwing out of this section would
     * make the character unloadable - inventory, bank, skills and appearance included. decode()
     * therefore validates EACH FIELD on its own and replaces only the offending field with its
     * documented default, keeping every other field. The Prayer block goes one step further: the
     * powder expiry is the only field bounded by the wall clock, so a backwards clock step clears
     * the timer alone and re-validates before anything else is dropped (Native950PrayerState.decodeSaved). Only a structurally
     * unreadable tail abandons the remaining fields, and then the section is drained.
     * Do not restore throwing behaviour here thinking it is stricter - it is strictly worse.
     * MERGE ROUND 2 appended eleven more blocks AFTER V4 Woodcutting - agility, archaeology,
     * construction, divination, farming, firemaking, fishing, invention, magic, necromancy and
     * slayer, in that (alphabetical) order. They are declared, encoded and decoded by the nested
     * V5 class below, which is the authority on their wire order; NOTHING was inserted into the
     * round-1 fixed-width section, so RESEARCH (793), TOOLBELT_LENGTH (804) and every F1..F4 /
     * V1..V4 offset still hold. An EMPTY profile encoded to 1,075 bytes after merge round 2.
     * feature/money-pouch then appended ONE more block after Slayer, at the very end of V5:
     * s32 money-pouch coins (0..Integer.MAX_VALUE, bounded by Native950MoneyPouch.validateSaved),
     * which takes an EMPTY profile to 1,079 bytes. Nothing before it moved.
     * quest/cooks-assistant then appended the LAST block, after the money pouch: the quest rows
     * (u8 count, then count x 7 bytes), which takes an EMPTY profile to 1,080 bytes. A save
     * written before this merge ends after the money-pouch int; decode() treats that truncated
     * tail as zero started quests rather than as a broken profile.
     * The full layout is also recorded in temp/skills4/SCHEMA-V5.md.
     * ======================================================================================
     */
    public byte[] encode() {
        try{ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(bytes);
            boolean wideOre=false;for(int i=1;i<oreBox.length;i+=2)if(oreBox[i]>65535)wideOre=true;
            // QUESTS100: layout 7 only when the quest rows need it (more than 64, or flags above 255); it implies layout 6's int ore amounts.
            boolean wideQuests=Native950QuestProgress.needsWideRows(v5.quests);if(wideQuests)wideOre=true;
            out.writeInt(wideQuests?7:wideOre?6:5);for(int v:invention)out.writeInt(v);for(int v:archaeology)out.writeInt(v);for(int v:excavation)out.writeInt(v);
            out.writeInt(dungeonTokens);out.writeInt(dungeonCompletions);out.writeBoolean(interruptedDungeon);out.writeInt(plots.size());
            for(Native950Farming.Plot p:plots){out.writeInt(p.objectId);out.writeInt(p.x);out.writeInt(p.y);out.writeInt(p.plane);
                out.writeInt(p.seedId);out.writeLong(p.plantedAt);out.writeBoolean(p.cleared);out.writeInt(p.compost);out.writeInt(p.harvestRemaining);}
            out.writeByte(inventionResearch);int boonBits=0;for(int i=0;i<Native950Divination.LEGACY_BOON_SLOTS;i++)if(boons[i])boonBits|=1<<i;out.writeShort(boonBits);
            out.writeInt(familiar[0]);out.writeInt(familiar[1]);
            out.writeShort(toolbelt.length);for(int id:toolbelt)out.writeInt(id);
            // ---- BEGIN version 5, fixed-width section ----
            out.writeByte(fletchingUnlocks&Native950FletchingGates.UNLOCK_MASK);                 // F1 Fletching
            out.writeByte(combatSettings);                                                       // F2 melee
            out.writeByte(prayer[0]);out.writeShort(prayer[1]);                                  // F3 Prayer
            out.writeLong(((long)prayer[2]<<32)|(prayer[3]&0xffffffffL));out.writeByte(prayer[4]);
            out.writeInt(RUNECRAFTING_MAGIC);out.writeByte(RUNECRAFTING_LAYOUT);                 // F4 Runecrafting
            out.writeByte(runecraftingPouches.length);for(int v:runecraftingPouches)out.writeInt(v);
            out.writeShort(runecraftingSoul[0]);out.writeShort(runecraftingSoul[1]);
            out.writeByte(bindingNecklaceCharges);out.writeShort(wickedHoodUnlocks);
            // ---- END fixed-width section; BEGIN version 5, length-prefixed section ----
            out.writeShort(dungeon.length);for(int v:dungeon)out.writeInt(v);                    // V1 Dungeoneering
            out.writeShort(oreBox.length/2);                                                     // V2 Mining
            for(int i=0;i<oreBox.length;i+=2){out.writeInt(oreBox[i]);if(wideOre)out.writeInt(oreBox[i+1]);else out.writeShort(oreBox[i+1]);}
            out.writeByte(familiarStorage[0]);out.writeByte((familiarStorage.length-1)/2);       // V3 Summoning
            for(int i=1;i<familiarStorage.length;i+=2){out.writeShort(familiarStorage[i]);out.writeInt(familiarStorage[i+1]);}
            out.writeShort(woodBoxes.length);for(int v:woodBoxes)out.writeInt(v);                // V4 Woodcutting
            // ---- END round-1 section; BEGIN version 5, merge-round-2 section (see V5) ----
            v5.encode(out,wideQuests);
            // ---- END version 5 ----
            out.flush();if(bytes.size()>MAX_BYTES)throw new IllegalArgumentException("Skill progress exceeds limit.");return bytes.toByteArray();
        }catch(IOException impossible){throw new AssertionError(impossible);}
    }
    public static Native950SkillProgress decode(DataInputStream in)throws IOException {
        int version=in.readInt();if(version<1||version>7)throw new IOException("Unsupported skill progress format.");
        int[] inv=new int[128],arch=new int[64];for(int i=0;i<inv.length;i++)inv[i]=in.readInt();for(int i=0;i<arch.length;i++)arch[i]=in.readInt();
        int[] excavation=new int[2];if(version>=2)for(int i=0;i<excavation.length;i++)excavation[i]=in.readInt();
        int tokens=in.readInt(),completed=in.readInt(),interrupted=in.readUnsignedByte(),count=in.readInt();
        if(interrupted>1||count<0||count>256)throw new IOException("Invalid saved skill state.");
        List<Native950Farming.Plot> plots=new ArrayList<>();
        for(int i=0;i<count;i++){
            int id=in.readInt(),x=in.readInt(),y=in.readInt(),plane=in.readInt(),seed=in.readInt();long planted=in.readLong();
            int cleared=in.readUnsignedByte(),compost=in.readInt(),remaining=in.readInt();if(cleared>1)throw new IOException("Invalid patch flag.");
            plots.add(new Native950Farming.Plot(id,x,y,plane,seed,planted,cleared==1,compost,remaining));
        }
        int research=0;boolean[] boons=new boolean[Native950Divination.BOON_SLOTS];int[] familiar=new int[2];
        if(version>=3){research=in.readUnsignedByte();int bits=in.readUnsignedShort();if((bits&~4095)!=0)throw new IOException("Invalid Divination boon flags.");for(int i=0;i<Native950Divination.LEGACY_BOON_SLOTS;i++)boons[i]=(bits&(1<<i))!=0;familiar[0]=in.readInt();familiar[1]=in.readInt();}
        int[] toolbelt=new int[0];
        if(version>=4){int size=in.readUnsignedShort();if(size>256)throw new IOException("Too many saved toolbelt items.");toolbelt=new int[size];for(int i=0;i<size;i++)toolbelt[i]=in.readInt();}
        // ---- version 5: read every field in exactly the order encode() writes it (see the layout above).
        // POLICY: legacy non-economic version-5 fields recover independently. The appended feature
        // envelope now contains housing/items/escrow; its typed custody failures must propagate.
        // A bad older non-economic version-5 field must never fail the whole profile. Native950SaveStore.decode has
        // no per-section fallback, so an IOException here would take inventory, bank, skills and appearance
        // with it. Every field is therefore validated on its own and, when it is out of range, replaced by
        // its documented default while EVERY OTHER field is kept. Only a structurally unreadable tail (bad
        // Runecrafting magic, an impossible length prefix, a truncated section) abandons the remaining
        // fields, and then the rest of the section is drained so the store's trailing-byte guard still
        // passes. Do not "tighten" this back into throwing: rejecting makes a character unloadable. ----
        int fletchingUnlocks=0,combat=Native950CombatSettings.DEFAULT;
        int[] prayer=new int[0];
        int[] pouches=Native950RunecraftingPouches.defaults(),soul=new int[2];
        int necklace=Native950RunecraftingCombination.NECKLACE_CHARGES,hood=Native950RunecraftingHood.DEFAULT_UNLOCKS;
        int[] dungeon=new int[0],oreBox=new int[0],familiarStorage=new int[]{0},woodBoxes=new int[0];
        V5 v5=V5.create();
        if(version>=5){
            boolean complete=false;
            version5: {
                try{
                    fletchingUnlocks=in.readUnsignedByte()&Native950FletchingGates.UNLOCK_MASK;          // F1 Fletching
                    combat=Native950CombatSettings.validate(in.readUnsignedByte());                      // F2 melee
                    int flags=in.readUnsignedByte(),ectoTokens=in.readUnsignedShort();                   // F3 Prayer
                    long expiry=in.readLong();int wild=in.readUnsignedByte();
                    prayer=Native950PrayerState.decodeSaved(new int[]{flags,ectoTokens,(int)(expiry>>>32),(int)expiry,wild});
                    if(in.readInt()!=RUNECRAFTING_MAGIC)break version5;                                  // F4 Runecrafting
                    if(in.readUnsignedByte()!=RUNECRAFTING_LAYOUT)break version5;
                    int fields=in.readUnsignedByte();
                    int[] rawPouches=new int[fields];for(int i=0;i<fields;i++)rawPouches[i]=in.readInt();
                    try{pouches=Native950RunecraftingPouches.validateSnapshot(rawPouches);}
                    catch(IllegalArgumentException outOfRange){pouches=Native950RunecraftingPouches.defaults();}
                    int[] rawSoul={in.readUnsignedShort(),in.readUnsignedShort()};
                    try{soul=Native950RunecraftingSoul.validateSnapshot(rawSoul);}
                    catch(IllegalArgumentException outOfRange){soul=new int[2];}
                    int rawNecklace=in.readUnsignedByte(),rawHood=in.readUnsignedShort();
                    try{necklace=Native950RunecraftingCombination.validateCharges(rawNecklace);}
                    catch(IllegalArgumentException outOfRange){necklace=Native950RunecraftingCombination.NECKLACE_CHARGES;}
                    try{hood=Native950RunecraftingHood.validate(rawHood);}
                    catch(IllegalArgumentException outOfRange){hood=Native950RunecraftingHood.DEFAULT_UNLOCKS;}
                    int dungeonLength=in.readUnsignedShort();                                            // V1 Dungeoneering
                    if(dungeonLength>MAX_BLOCK_INTS)break version5;
                    int[] rawDungeon=new int[dungeonLength];for(int i=0;i<dungeonLength;i++)rawDungeon[i]=in.readInt();
                    try{dungeon=Native950DungeoneeringProgress.validateSnapshot(rawDungeon);}
                    catch(IllegalArgumentException outOfRange){dungeon=new int[0];}
                    int pairs=in.readUnsignedShort();                                                    // V2 Mining
                    if(pairs>MAX_BLOCK_INTS)break version5;
                    int[] rawOreBox=new int[pairs*2];
                    for(int i=0;i<pairs;i++){rawOreBox[i*2]=in.readInt();rawOreBox[i*2+1]=version>=6?in.readInt():in.readUnsignedShort();}
                    try{oreBox=pairs>Native950OreBox.MAX_ROWS?new int[0]:Native950OreBox.validateSnapshot(rawOreBox);}
                    catch(IllegalArgumentException outOfRange){oreBox=new int[0];}
                    int special=in.readUnsignedByte(),carried=in.readUnsignedByte();                     // V3 Summoning
                    int[] rawStorage=new int[1+carried*2];rawStorage[0]=special;
                    for(int i=0;i<carried;i++){rawStorage[1+i*2]=in.readUnsignedShort();rawStorage[2+i*2]=in.readInt();}
                    try{familiarStorage=Native950FamiliarStorage.validateSnapshot(rawStorage);}
                    catch(IllegalArgumentException outOfRange){familiarStorage=new int[]{0};}
                    int woodLength=in.readUnsignedShort();                                               // V4 Woodcutting
                    if(woodLength>MAX_BLOCK_INTS)break version5;
                    int[] rawWood=new int[woodLength];for(int i=0;i<woodLength;i++)rawWood[i]=in.readInt();
                    try{woodBoxes=Native950WoodcuttingItems.validateSnapshot(rawWood);}
                    catch(IllegalArgumentException outOfRange){woodBoxes=new int[0];}
                    // ---- merge-round-2 section; V5.decode keeps the same field-granular policy ----
                    if(!v5.decode(in,version>=7))break version5;
                    complete=true;
                }catch(IOException truncated){
                    // Housing, escrow and other saved economic features are never a recoverable absent tail.
                    if(truncated instanceof Native950FeatureState.CustodyException)throw truncated;
                    // Keep every field already read; the remainder stays at its documented default.
                }
            }
            if(!complete)while(in.read()!=-1){/* drain an unreadable tail rather than fail the profile */}
            else{
                // A COMPLETE decode can still leave bytes behind: a feature removed after this
                // profile was saved (Native950MusicPlayer's track-unlock block, appended last and
                // then deleted outright, is the one measured case) writes nothing decode() reads
                // for any more, but the bytes it already wrote are still sitting in every save made
                // before the removal. Native950SaveStore.decode has no per-section fallback and
                // would otherwise refuse the WHOLE profile - inventory, bank, skills, appearance -
                // over data this section already has no use for. Drained and counted, exactly as
                // the documented failure policy above already does for a broken tail; this is the
                // same policy for a clean one.
                int drained=0;while(in.read()!=-1)drained++;
                if(drained>0)System.out.println("[Valthyron952] Skill progress section decoded in full with "
                        +drained+" trailing byte(s) left over from a removed feature; discarded, profile kept.");
            }
        }
        // ---- end version 5 ----
        return new Native950SkillProgress(inv,arch,plots,tokens,completed,interrupted==1,excavation,research,boons,familiar,toolbelt,
            fletchingUnlocks,combat,prayer,pouches,soul,necklace,hood,dungeon,oreBox,familiarStorage,woodBoxes,v5);
    }
    @Override public boolean equals(Object other){return other instanceof Native950SkillProgress&&Arrays.equals(encode(),((Native950SkillProgress)other).encode());}
    @Override public int hashCode(){return Arrays.hashCode(encode());}
}
