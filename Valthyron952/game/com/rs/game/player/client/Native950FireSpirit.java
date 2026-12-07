package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.actions.firemaking.defs.Log;
import com.rs.game.tasks.WorldTask;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.utils.Utils;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntUnaryOperator;

/**
 * Fire spirits (wiki: <i>Fire spirit</i>, <i>Fire spirit (item)</i>, <i>Bonfire#Fire spirit</i>, <i>Crystal
 * tinderbox</i>, <i>Firelighter buff</i>, <i>Template:Skill cape perks</i>).
 *
 * <p>"Every log holds a 1/100 chance" of a spirit while adding logs to a bonfire or portable brazier; a wielded
 * crystal tinderbox gives quintuple the chance and loses 3.57 % charge per spirit. The spirit lasts one minute, and
 * its "Collect reward" option pays a reward and raises the base experience of the next one to five sets of logs by
 * 50 %; a second spirit extends that boost instead of replacing it. Under the firelighter buff (or a spirit
 * attraction potion) the spirit is collected as soon as it appears.
 *
 * <p>Rewards (26 Sep 2026 wiki pass - the full published table): one roll on the main table (nine stone spirits,
 * five firelighters, eight runes, eight uncut gems, coins 50-2200, noted ashes 1-6); the four charms and the sealed
 * clue scroll are "rolled separately to the main reward". Quantities are multiplied by 1.2 with a Brooch of the
 * Gods, 1.3 under the firelighter buff and 1.5 with both. Clue chances are the published per-log fractions (willow
 * to mahogany 1/257 easy; eucalyptus 1/258 easy or medium; yew 3/262, 2/262, 1/262 easy/medium/hard; magic
 * 3/263, 2/263, 1/263, 1/263 up to elite; elder 2/260, 1/260, 1/260 medium to elite), with every denominator
 * reduced by 75 while a Firemaking cape is worn. Rewards go "to the player's bank, to the player's inventory if
 * the bank is full, or dropped on the floor if both are full".
 *
 * <p>Stated local approximations: (1) the table publishes rarity words, not numbers, so the main roll weighs
 * Common 20, Uncommon 8, Rare 2, Very rare 1 (coins, "Varies", count as Common) and the charms are given with
 * 50 % (Common) or 20 % (Uncommon) chance each; (2) the page lists clue rates only for willow, teak, arctic pine,
 * maple, acadia, mahogany, eucalyptus, yew, magic and elder logs, so every other log (including driftwood,
 * eternal magic, corrupted/cursed magic, blisterwood and protean) rolls no clue; (3) forge phoenixes (Orthen furnace core) are not native.
 */
public final class Native950FireSpirit {
    /** Wiki Bonfire#Fire spirit: one log in a hundred. A crystal tinderbox quintuples it. */
    public static final int SPAWN_CHANCE=100;
    /**
     * Superheated replaces that spirit with a blessed one. The wiki says they spawn more often and does not
     * publish the rate, so this is five times as often: one log in twenty, and the same chance when a smithing item is finished.
     */
    public static final int BLESSED_CHANCE=20;
    public static final int CRYSTAL_TINDERBOX_FACTOR=5;
    public static final int NPC_ID=15451;
    /** One minute at 600 ms per tick. */
    public static final int LIFETIME_TICKS=100;
    public static final double EXPERIENCE_BONUS=0.5;
    public static final int MAX_BOOSTED_LOGS=5;
    /** Firemaking cape perk: "sealed clue scrolls from fire spirits will have their denominators reduced by 75". */
    public static final int CAPE_DENOMINATOR_REDUCTION=75;
    public static final int COMMON=20,UNCOMMON=8,RARE=2,VERY_RARE=1;
    private static final String BOOST="native950.firemaking.spiritBoost";
    private static final Map<NPC,Player> OWNERS=new LinkedHashMap<NPC,Player>();
    private static final Map<NPC,Log> HOSTS=new LinkedHashMap<NPC,Log>();
    private static final Map<NPC,Boolean> BLESSED=new LinkedHashMap<NPC,Boolean>();
    /** Blessed fire spirit loot: one of these stone spirits, 5-15. */
    private static final int[] BLESSED_SPIRITS={
            44799,44800,44801,44804,44802,44803,44805,44807,44808,44806,
            44809,44810,44811,44812,44813,44814,44815,57174,59209};

    /** {item, min, max, weight} - the main table, in the wiki's order. Ashes are paid noted (593) outside the bank. */
    static final int[][] MAIN={
            {44799,1,2,UNCOMMON},{44800,1,2,UNCOMMON},{44801,1,2,COMMON},{44804,4,4,COMMON},{44802,1,1,UNCOMMON},
            {44803,3,5,UNCOMMON},{44805,2,4,UNCOMMON},{44807,1,1,RARE},{44808,1,1,VERY_RARE},
            {7331,1,1,UNCOMMON},{7329,1,1,UNCOMMON},{10327,1,1,UNCOMMON},{10326,1,1,UNCOMMON},{7330,1,1,UNCOMMON},
            {556,5,220,COMMON},{554,2,120,COMMON},{562,4,20,COMMON},{559,20,80,COMMON},{564,2,14,UNCOMMON},
            {563,6,10,UNCOMMON},{560,2,8,RARE},{558,10,40,RARE},
            {1625,1,1,COMMON},{1627,1,1,COMMON},{1629,1,1,COMMON},{1623,1,1,UNCOMMON},{1621,1,1,UNCOMMON},
            {1619,1,1,UNCOMMON},{1617,1,1,RARE},{1631,1,1,RARE},
            {995,50,2200,COMMON},{592,1,6,COMMON}};
    /** {item, min, max, percent} - gold, green, crimson and blue charms, each rolled on its own. */
    static final int[][] CHARMS={{12158,1,3,50},{12159,1,7,50},{12160,1,4,50},{12163,1,2,20}};
    static final int EASY=42006,MEDIUM=42007,HARD=42008,ELITE=42009;

    static IntUnaryOperator spawnRolls=Utils::random;

    private Native950FireSpirit() { }

    /** True while this cache and the identity pins let a spirit exist at all. */
    public static boolean available() {
        return Native950FiremakingCatalog.pinned("npc",NPC_ID);
    }

    /** One roll per log added to a bonfire. Returns the spawned spirit, or null. */
    public static NPC roll(Player player,WorldObject fire) { return roll(player,fire,null); }
    public static NPC roll(Player player,WorldObject fire,Log host) {
        if (player==null||fire==null||!player.isNative950()||!available()) return null;
        boolean blessed=Native950LeagueRelics.superheated(player);
        boolean crystal=Native950FiremakingBoosts.crystalTinderbox(player);
        int chance=(blessed?BLESSED_CHANCE:SPAWN_CHANCE)/(crystal?CRYSTAL_TINDERBOX_FACTOR:1);
        if (spawnRolls.applyAsInt(Math.max(1,chance))!=0) return null;
        NPC spirit=spawn(player,fire,host,blessed);
        if (spirit==null) return null;
        if (crystal&&Native950FiremakingBoosts.crystalCharge(player)>=0) {
            player.sendFilteredMessage("<col=00ffff>Crystal firemaking: A fire spirit emerges from the bonfire, attracted by your crystal tinderbox.");
            Native950FiremakingBoosts.degradeCrystalTinderbox(player);
        }
        return spirit;
    }

    /** One roll when a smithing item is finished. The message still names a bonfire, as the leagues spirit does. */
    public static NPC rollSmithing(Player player) {
        if (player==null||!player.isNative950()||!available()||!Native950LeagueRelics.superheated(player)) return null;
        if (spawnRolls.applyAsInt(BLESSED_CHANCE)!=0) return null;
        WorldObject beside=new WorldObject(0,10,0,player.getX(),player.getY(),player.getPlane());
        return spawn(player,beside,null,true);
    }

    /** Places the spirit on a free tile beside the fire and retires it after one minute. */
    public static NPC spawn(Player player,final WorldObject fire) { return spawn(player,fire,null); }
    public static NPC spawn(Player player,final WorldObject fire,Log host) { return spawn(player,fire,host,false); }
    public static NPC spawn(Player player,final WorldObject fire,Log host,boolean blessed) {
        if (Native950DivinationBuffs.fairyFire(player)) return Native950DivinationBuffs.spawnSpirit(player,fire); // SKILLS11P2 divination: Fairy Fire
        WorldTile tile=freeTile(fire);
        if (tile==null) return null;
        final NPC spirit=NPC.createNative950Diagnostic(NPC_ID,tile);
        try {
            World.addNative950Npc(spirit);
            World.updateEntityRegion(spirit);
            Native950World.getInstance().nativeNpcs().add(spirit);
        } catch (RuntimeException failure) { despawn(spirit);throw failure; }
        OWNERS.put(spirit,player);
        if (host!=null) HOSTS.put(spirit,host);
        if (blessed) BLESSED.put(spirit,Boolean.TRUE);
        player.getPackets().sendGameMessage(blessed
                ? "<col=ff9040>A blessed fire spirit emerges from the bonfire."
                : "<col=ff9040>A fire spirit emerges from the fire.");
        if (Native950SpiritAttraction.collect(player,spirit)) return spirit;
        if (Native950FiremakingBoosts.firelighterActive(player)) { // Firelighter buff: "automatically collected".
            reward(player,spirit);
            return spirit;
        }
        WorldTasksManager.schedule(new WorldTask() {
            @Override public void run() {
                if (OWNERS.containsKey(spirit)) {
                    Player owner=OWNERS.get(spirit);
                    if (owner!=null&&owner.isActive()&&!owner.hasFinished())
                        owner.getPackets().sendGameMessage("The fire spirit vanishes before you reach it.");
                }
                despawn(spirit);
            }
        },LIFETIME_TICKS);
        return spirit;
    }
    private static WorldTile freeTile(WorldObject fire) {
        for (int[] offset:new int[][]{{1,0},{-1,0},{0,1},{0,-1},{1,1},{-1,-1},{1,-1},{-1,1}}) {
            int x=fire.getX()+offset[0],y=fire.getY()+offset[1];
            if (World.isFloorFree(fire.getPlane(),x,y,1)) return new WorldTile(x,y,fire.getPlane());
        }
        return null;
    }
    static void despawn(NPC spirit) {
        if (spirit==null) return;
        OWNERS.remove(spirit);
        HOSTS.remove(spirit);
        BLESSED.remove(spirit);
        Native950World.getInstance().nativeNpcs().remove(spirit);
        if (!spirit.hasFinished()) World.removeNative950Npc(spirit);
    }

    /** Spawned spirits belong to one player; ordinary unrelated NPCs remain visible. */
    public static boolean visible(Player viewer,NPC npc) {
        Player owner=OWNERS.get(npc);
        return owner==null || owner==viewer;
    }

    /** The cached "Collect reward" option on a live spirit. */
    public static boolean handles(NPC npc,int option) {
        return npc!=null&&npc.isNative950()&&npc.getId()==NPC_ID&&OWNERS.containsKey(npc)&&available()
                &&option>=1&&option<=5&&"Collect reward".equalsIgnoreCase(npc.getNative950MenuOption(option));
    }

    /** Pays the reward and starts (or extends) the 50 % base-experience boost. */
    public static boolean collect(Player player,NPC spirit,int option) {
        if (!handles(spirit,option)) return false;
        if (OWNERS.get(spirit)!=player) {
            if (player!=null) player.sendMessage("That fire spirit belongs to another adventurer.");
            return true;
        }
        if (player.getPlane()!=spirit.getPlane()||!player.withinDistance(spirit,3)) return true;
        reward(player,spirit);
        return true;
    }

    private static void reward(Player player,NPC spirit) {
        Log host=HOSTS.get(spirit);
        boolean blessed=BLESSED.containsKey(spirit);
        despawn(spirit);
        if (blessed) { blessedReward(player); return; }
        for (Item reward:rewards(player,host,Utils::random)) deliver(player,reward);
        int logs=1+Utils.random(MAX_BOOSTED_LOGS);
        Object existing=player.getTemporaryAttributtes().get(BOOST);
        int remaining=(existing instanceof Integer?(Integer)existing:0)+logs; // A new spirit extends the old boost.
        if (remaining>MAX_BOOSTED_LOGS*2) remaining=MAX_BOOSTED_LOGS*2;
        player.getTemporaryAttributtes().put(BOOST,Integer.valueOf(remaining));
        Native950BuffBar.refreshFireSpiritStacks(player);
        player.getPackets().sendGameMessage("<col=00ff00>The fire spirit raises the experience of your next "
                +remaining+" sets of logs by 50%.");
    }

    /** One stone spirit and Prayer experience equal to a quarter of a small prayer lamp, before the league multiplier. */
    private static void blessedReward(Player player) {
        int id=BLESSED_SPIRITS[Math.floorMod(Utils.random(BLESSED_SPIRITS.length),BLESSED_SPIRITS.length)];
        int amount=5+Math.floorMod(Utils.random(11),11);
        ItemDefinitions spirit=ItemDefinitions.getItemDefinitions(id);
        if (spirit!=null&&spirit.loaded&&spirit.getName()!=null&&!"null".equalsIgnoreCase(spirit.getName())) deliver(player,new Item(id,amount));
        int level=Math.max(1,player.getSkills().getLevelForXp(com.rs.game.player.Skills.PRAYER));
        double prayer=Native950XpLamps.reward(com.rs.game.player.Skills.PRAYER,level,0)*0.25;
        if (prayer>0) player.getSkills().addXp(com.rs.game.player.Skills.PRAYER,prayer);
        player.getPackets().sendGameMessage("<col=00ff00>The blessed fire spirit grants you Prayer experience.</col>");
    }

    /** Bank first, then the backpack, then the floor (Fire spirit, 22 January 2024 update). */
    static String deliver(Player player,Item reward) {
        String name=Native950Production.name(reward.getId());
        ItemDefinitions type=Native950CacheItems.definition(reward.getId());
        com.rs.game.player.Bank bank=player.getBank();
        if (bank!=null&&type!=null&&Native950Banking.bankable(type)&&(bank.getItem(reward.getId())!=null||bank.hasBankSpace())) {
            bank.addItem(new Item(reward.getId(),reward.getAmount()),false);
            player.getPackets().sendGameMessage("The fire spirit sends "+reward.getAmount()+" x "+name+" to your bank.");
            return "bank";
        }
        int carried=reward.getId()==592?593:reward.getId(); // "Ashes 1-6 (noted)".
        if (Native950Skilling.giveItem(player,carried,reward.getAmount())) {
            player.getPackets().sendGameMessage("The fire spirit gives you "+reward.getAmount()+" x "+name+".");
            return "backpack";
        }
        World.addGroundItem(new Item(carried,reward.getAmount()),new WorldTile(player),player,true,60,0,false);
        player.getPackets().sendGameMessage("The fire spirit drops "+reward.getAmount()+" x "+name+" at your feet.");
        return "floor";
    }

    /** One spirit's rewards; {@code random.applyAsInt(n)} returns 0..n-1, as Utils.random does. */
    static List<Item> rewards(Player player,Log host,IntUnaryOperator random) {
        List<Item> rewards=new ArrayList<Item>();
        double multiplier=Native950FiremakingBoosts.spiritRewardMultiplier(player);
        int total=0;
        for (int[] row:MAIN) total+=row[3];
        int pick=Math.floorMod(random.applyAsInt(total),total);
        for (int[] row:MAIN) {
            if (pick<row[3]) { add(rewards,row,random,multiplier);break; }
            pick-=row[3];
        }
        for (int[] charm:CHARMS) if (Math.floorMod(random.applyAsInt(100),100)<charm[3]) add(rewards,charm,random,multiplier);
        int clue=clue(player,host,random);
        if (clue!=0&&Native950FiremakingCatalog.pinned("item",clue)) rewards.add(new Item(clue,1));
        return rewards;
    }
    private static void add(List<Item> rewards,int[] row,IntUnaryOperator random,double multiplier) {
        if (!Native950FiremakingCatalog.pinned("item",row[0])) return;
        int amount=row[1]+(row[2]>row[1]?Math.floorMod(random.applyAsInt(row[2]-row[1]+1),row[2]-row[1]+1):0);
        amount=Math.max(1,(int)Math.floor(amount*multiplier));
        rewards.add(new Item(row[0],amount));
    }

    /** The published per-log sealed-clue fractions: {denominator, easy, medium, hard, elite} numerators. */
    static int[] clueRates(Log host) {
        if (host==null) return null;
        switch (host) {
            case WILLOW: case TEAK: case ARCTIC_PINE: case MAPLE: case ACADIA: case MAHOGANY: return new int[]{257,1,0,0,0};
            case EUCALYPTUS: return new int[]{258,1,1,0,0};
            case YEW: return new int[]{262,3,2,1,0};
            case MAGIC: return new int[]{263,3,2,1,1};
            case ELDER: return new int[]{260,0,2,1,1};
            default: return null;
        }
    }
    static int clue(Player player,Log host,IntUnaryOperator random) {
        int[] rates=clueRates(host);
        if (rates==null) return 0;
        int denominator=rates[0]-(Native950SkillcapePerks.firemaking(player)?CAPE_DENOMINATOR_REDUCTION:0);
        int roll=Math.floorMod(random.applyAsInt(denominator),denominator);
        int[] ids={EASY,MEDIUM,HARD,ELITE};
        for (int tier=0;tier<4;tier++) {
            if (roll<rates[tier+1]) return ids[tier];
            roll-=rates[tier+1];
        }
        return 0;
    }

    /** Multiplier for one bonfire log, consuming one charge of the spirit boost. */
    static double consumeBoost(Player player) {
        Object existing=player==null?null:player.getTemporaryAttributtes().get(BOOST);
        if (!(existing instanceof Integer)||(Integer)existing<=0) return 1;
        int remaining=(Integer)existing-1;
        if (remaining<=0) {
            player.getTemporaryAttributtes().remove(BOOST);
            player.getPackets().sendGameMessage("Your fire spirit's experience boost has run out.");
        } else player.getTemporaryAttributtes().put(BOOST,Integer.valueOf(remaining));
        Native950BuffBar.refreshFireSpiritStacks(player);
        return 1+EXPERIENCE_BONUS;
    }
    /** Boosted sets of logs still owed, without consuming one (tests and diagnostics). */
    public static int boostedLogs(Player player) {
        Object existing=player==null?null:player.getTemporaryAttributtes().get(BOOST);
        return existing instanceof Integer?(Integer)existing:0;
    }
    /** Bounded restore for the persistent, unused spirit XP charges. */
    static void restoreBoost(Player player,int logs) {
        if (player==null) return;
        if (logs<0||logs>MAX_BOOSTED_LOGS*2) logs=0;
        if (logs==0) player.getTemporaryAttributtes().remove(BOOST);
        else player.getTemporaryAttributtes().put(BOOST,Integer.valueOf(logs));
        Native950BuffBar.refreshFireSpiritStacks(player);
    }
    /** Test and logout seam: forgets the boost and retires every spirit this player owns. */
    public static void forget(Player player) {
        if (player==null) return;
        player.getTemporaryAttributtes().remove(BOOST);
        Native950FiremakingBoosts.forgetFirelighter(player);
        Native950BuffBar.fireSpiritStacks(player,false);
        for (NPC spirit:new ArrayList<NPC>(OWNERS.keySet())) if (OWNERS.get(spirit)==player) despawn(spirit);
    }
}
