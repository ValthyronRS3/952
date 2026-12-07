package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.BuffDebuffTimersManager.Timer;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.firemaking.defs.Log;
import com.rs.utils.Utils;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Bonfire mechanics for the native path: the per-log bonfire experience table, the per-log cadence,
 * the multi-player group bonus and the life-point boost.
 *
 * <p>Wiki sources: <i>Bonfire</i> (#Experience, #Firemaking boost, #Life point boosts,
 * #Burning time and speed), <i>Bonfire Boost Active</i>, and the individual log pages. Every number
 * comes from {@link Native950FiremakingCatalog} (resources/native950/firemaking-logs-950.tsv), which
 * is verified against the 950 cache at startup.
 */
public final class Native950Bonfire {
    /** Bonfire Boost Active caps the boost at 5.6 % of maximum life points and at 750 life points. */
    public static final int MAX_BOOST_TENTHS=56;
    public static final int MAX_BOOST_LIFE_POINTS=750;
    /** Longest published duration (eternal magic 72 min) times the Bonfire booster's 1.25; nothing may exceed it. */
    public static final int MAX_BOOST_MINUTES=90;
    /** A bonfire grants the boost only after five logs of the same type in a row (wiki: Bonfire#Life point boosts). */
    public static final int LOGS_PER_BOOST=5;
    /** Default cadence when a row is missing: the original action's six ticks. */
    public static final int DEFAULT_INTERVAL=6;
    private static final String RUN="native950.firemaking.bonfireRun";
    private static final String BOOST="native950.firemaking.bonfireBoost";
    private static final String PENDING_TIMER="native950.firemaking.bonfireBoostTimer";
    /** SKILLS15: the fire an "Add to bonfire" run keeps feeding with the next log type. */
    private static final String CONTINUE="native950.firemaking.bonfireContinue";

    private Native950Bonfire() { }

    /** One uninterrupted stretch of the same log type on the same fire. */
    private static final class Run {
        private final int logId,objectId,x,y,plane;
        private int count;
        private boolean applied;
        Run(Log log,WorldObject object) {
            logId=log.getLogId();objectId=object.getId();x=object.getX();y=object.getY();plane=object.getPlane();
        }
        boolean matches(Log log,WorldObject object) {
            return logId==log.getLogId()&&objectId==object.getId()&&x==object.getX()&&y==object.getY()&&plane==object.getPlane();
        }
    }

    /** The applied boost: the percentage is frozen when it is granted, as retail does. */
    private static final class Boost {
        private final int tenths,minutes;
        Boost(int tenths,int minutes) { this.tenths=tenths;this.minutes=minutes; }
    }

    /** Buff-bar struct of the life-point boost (wiki Bonfire Boost Active, id 31989). */
    public static final int BOOST_BUFF=31989;

    /** Ticks between two logs on a bonfire: 11 for normal/achey, 7 for oak/willow, 6 from teak up, 8 for protean logs. */
    public static int interval(Log log) {
        if (Native950ProteanLogs.protean(log)) return Native950ProteanLogs.BONFIRE_TICKS; // Protean logs: "eight ticks (4.8s) to ... burn".
        Native950FiremakingCatalog.Row row=Native950FiremakingCatalog.row(log);
        return row==null?DEFAULT_INTERVAL:row.bonfireTicks;
    }

    /** A powerup removes one tick from protean bonfires; ordinary logs keep their authored cadence. */
    public static int interval(Player player,Log log) {
        if (Native950LeagueRelics.superheated(player)) return 1; // 0.6 seconds per log.
        int ticks=interval(log);
        return Native950ProteanLogs.protean(log)?Native950ProteanBoosts.delay(player,ticks):ticks;
    }

    /**
     * Base bonfire experience for one log at the player's real Firemaking level.
     *
     * <p>The wiki states that "for every Firemaking level, the experience granted is boosted by a
     * small, constant percentage" but never publishes the constant (re-checked 26 Sep 2026: not in the parsed
     * Bonfire page, Module:Skill calc/Firemaking/data, Calculator:Firemaking or the recipe Bucket); it publishes
     * only the endpoints for maple (141 at 45 -> 175 at 99) and yew (220 at 60 -> 259.8 at 99). This interpolates
     * linearly between those endpoints and is flat for every other log: a stated local approximation, not a
     * retail formula. Acadia is flat 180 since the 26 Sep pass (Acadia logs page; the Bonfire table's 167.6
     * conflicts). Protean logs use their own level bands (Native950ProteanLogs).
     */
    public static double baseExperience(Player player,Log log) {
        if (Native950ProteanLogs.protean(log)) return Native950ProteanLogs.bonfireExperience(player,log);
        Native950FiremakingCatalog.Row row=Native950FiremakingCatalog.row(log);
        if (row==null) return log==null?0:log.getExperience();
        return baseExperience(row,player==null?1:player.getSkills().getLevelForXp(Skills.FIREMAKING));
    }
    static double baseExperience(Native950FiremakingCatalog.Row row,int level) {
        if (row.bonfireXp99<=0||row.level>=99) return row.bonfireXp;
        int capped=level<row.level?row.level:level>99?99:level;
        return row.bonfireXp+(row.bonfireXp99-row.bonfireXp)*(capped-row.level)/(double)(99-row.level);
    }

    /** Wiki Bonfire#Firemaking boost: 2 players +1 %, 3 +2 %, 4 +3 %, 5 or more +4 %. */
    public static double groupMultiplier(int contributors) {
        int extra=contributors-1;
        if (extra<0) extra=0;
        if (extra>4) extra=4;
        return 1+0.01*extra;
    }

    /**
     * Players currently adding logs to this exact fire, including {@code player}. Permanent bonfires
     * always award the five-player bonus (wiki: Pay-to-play Firemaking training#Special bonfires).
     */
    public static int contributors(Player player,WorldObject object) {
        if (object==null) return 1;
        if (Native950FiremakingCatalog.isPermanentBonfire(object)) return 5;
        if (Native950PortableBrazier.isBrazier(object)) return 5; // "counts as always having the maximum number of people".
        Set<Integer> counted=new HashSet<Integer>();
        if (player!=null) counted.add(player.getIndex());
        for (int regionId:surroundingRegions(object)) {
            List<Integer> indexes;
            try { indexes=World.getRegion(regionId).getPlayerIndexes(); } catch (RuntimeException unavailable) { continue; }
            if (indexes==null) continue;
            for (Integer index:indexes) {
                if (index==null) continue;
                Player other=World.getPlayers().get(index);
                if (other==null||other.hasFinished()||!other.isActive()) continue;
                com.rs.game.player.actions.Action action=other.getActionManager().getAction();
                if (!(action instanceof com.rs.game.player.actions.firemaking.Bonfire)) continue;
                WorldObject theirs=((com.rs.game.player.actions.firemaking.Bonfire)action).getObject();
                if (theirs!=null&&theirs.getId()==object.getId()&&theirs.getX()==object.getX()
                        &&theirs.getY()==object.getY()&&theirs.getPlane()==object.getPlane()) counted.add(other.getIndex());
            }
        }
        return counted.isEmpty()?1:counted.size();
    }
    private static Set<Integer> surroundingRegions(WorldObject object) {
        Set<Integer> regions=new HashSet<Integer>();
        for (int dx=-1;dx<=1;dx++)
            for (int dy=-1;dy<=1;dy++)
                regions.add(new WorldTile(object.getX()+dx,object.getY()+dy,object.getPlane()).getRegionId());
        return regions;
    }

    /**
     * Base experience for one log added to this fire, before the account rate and the equipment bonuses. The
     * Dwarven army axe's +3 is base experience (Dwarven army axe, Bonfire#Firemaking boost); a portable brazier
     * adds 10 % base experience on top of its permanent five-player bonus (Portable brazier: 14.4 % in total).
     */
    public static double experience(Player player,Log log,WorldObject object) {
        double base=baseExperience(player,log)+Native950FiremakingBoosts.dwarvenArmyAxe(player,log);
        if (Native950PortableBrazier.isBrazier(object)) base*=1+Native950PortableBrazier.EXPERIENCE_BONUS;
        return base*groupMultiplier(contributors(player,object))*Native950FireSpirit.consumeBoost(player);
    }

    /** Records one burnt log and grants the life-point boost on the fifth of a same-type run. */
    public static void addedLog(Player player,Log log,WorldObject object) {
        if (player==null||log==null||object==null) return;
        if (object.getId()==110269||object.getId()==110270) Native950LeaguesGlobal.towerBonfire(player);
        Object existing=player.getTemporaryAttributtes().get(RUN);
        Run run=existing instanceof Run?(Run)existing:null;
        if (run==null||!run.matches(log,object)) {
            run=new Run(log,object);
            player.getTemporaryAttributtes().put(RUN,run);
        }
        Native950DivinationBuffs.burned(player,baseExperience(player,log)); // Existing divine stacks apply to this log; a newly collected spirit starts with the next.
        Native950FireSpirit.roll(player,object,log); // Wiki: every log holds a 1/100 chance of a fire spirit.
        if (Native950PortableBrazier.isBrazier(object)) {
            // Portable brazier: the boost "activates upon adding one log", lasts 66 minutes whatever the log, and
            // "refreshes with every single log".
            applyBoost(player,Native950PortableBrazier.BOOST_MINUTES);
            return;
        }
        if (++run.count<LOGS_PER_BOOST||run.applied) return;
        run.applied=true; // A bonfire grants the boost once per run; only a portable brazier refreshes it.
        applyBoost(player,log);
    }

    /** Life-point boost size in tenths of a percent: ceil((level + 1) / 2) x 0.1 %, capped at 5.6 %. */
    public static int boostTenths(Player player) {
        int level=player==null?1:player.getSkills().getLevelForXp(Skills.FIREMAKING);
        int tenths=(int)Math.ceil((level+1)/2.0);
        return tenths<1?1:tenths>MAX_BOOST_TENTHS?MAX_BOOST_TENTHS:tenths;
    }

    static void applyBoost(Player player,Log log) {
        Native950FiremakingCatalog.Row row=Native950FiremakingCatalog.row(log);
        applyBoost(player,row==null?log.getBoostTime():row.boostMinutes);
    }
    static void applyBoost(Player player,int minutes) {
        if (minutes<1||minutes>MAX_BOOST_MINUTES) return;
        int ticks=minutes*100; // Player.lastBonfire counts engine ticks; 100 ticks = 60 s = one minute.
        if (player.getLastBonfire()>=ticks) return; // Never shorten a longer boost that is still running.
        boolean refresh=player.getLastBonfire()>0;
        int tenths=boostTenths(player);
        player.getTemporaryAttributtes().put(BOOST,new Boost(tenths,minutes));
        player.setLastBonfire(ticks);
        player.getBuffDebuffTimersManager().addTimer(Timer.BONFIRE_BOOST_ACTIVE,ticks*600L);
        Native950BuffBar.show(player,BOOST_BUFF,ticks); // 26 Sep wiki pass: the buff bar entry and its countdown.
        player.getEquipment().refreshConfigs(false);
        if (!refresh) player.getPackets().sendGameMessage("<col=00ff00>The bonfire's warmth increases your maximum life points by "
                +String.format("%.1f",tenths/10.0)+"%. This will last "+minutes+" minutes.");
    }

    /** Player.lastBonfire reached zero: the life-point boost is over, so its buff-bar entry goes too. */
    public static void expired(Player player) {
        if (player==null||!player.isNative950()) return;
        player.getTemporaryAttributtes().remove(BOOST);
        Native950BuffBar.clear(player,BOOST_BUFF);
    }

    /** The fraction of maximum life points the running boost adds, or the level's value when none was recorded. */
    public static double boostFraction(Player player) {
        Object stored=player==null?null:player.getTemporaryAttributtes().get(BOOST);
        int tenths=stored instanceof Boost?((Boost)stored).tenths:boostTenths(player);
        return (tenths>MAX_BOOST_TENTHS?MAX_BOOST_TENTHS:tenths)/1000.0;
    }

    /** {expiry in epoch milliseconds, percentage tenths, granted minutes}; all zero when no boost runs. */
    public static long[] snapshot(Player player) {
        Object stored=player==null?null:player.getTemporaryAttributtes().get(BOOST);
        if (!(stored instanceof Boost)||player.getLastBonfire()<=0) return new long[3];
        Boost boost=(Boost)stored;
        return new long[]{Utils.currentTimeMillis()+player.getLastBonfire()*600L,boost.tenths,boost.minutes};
    }

    /** Packet-free half of the login restore: the timer and the life-point refresh wait for {@link #pushRestoredBoost}. */
    public static void restore(Player player,long[] saved) {
        if (player==null||saved==null||saved.length<3||saved[0]<=0) return;
        long remaining=saved[0]-Utils.currentTimeMillis();
        int tenths=(int)saved[1],minutes=(int)saved[2];
        if (remaining<=0||tenths<1||tenths>MAX_BOOST_TENTHS||minutes<1||minutes>MAX_BOOST_MINUTES) return;
        long ticks=remaining/600L;
        if (ticks<1) return;
        if (ticks>minutes*100L) ticks=minutes*100L; // A clock change can never lengthen a saved boost.
        player.getTemporaryAttributtes().put(BOOST,new Boost(tenths,minutes));
        player.setLastBonfire((int)ticks);
        player.getTemporaryAttributtes().put(PENDING_TIMER,Boolean.TRUE);
    }

    /** Called once the transport can carry writes: replays the status buff and the life-point total. */
    public static void pushRestoredBoost(Player player) {
        if (player==null||player.getTemporaryAttributtes().remove(PENDING_TIMER)==null) return;
        int ticks=player.getLastBonfire();
        if (ticks<=0) return;
        player.getBuffDebuffTimersManager().addTimer(Timer.BONFIRE_BOOST_ACTIVE,ticks*600L);
        // Native950Session.ready() mounts (and empties) the buff bar after this call, so the entry is published on the
        // next world tick, once the bar exists.
        final Player owner=player;
        com.rs.game.tasks.WorldTasksManager.schedule(new com.rs.game.tasks.WorldTask() {
            @Override public void run() {
                if (owner.getLastBonfire()>0) Native950BuffBar.show(owner,BOOST_BUFF,owner.getLastBonfire());
            }
        });
        player.getEquipment().refreshConfigs(false);
    }

    /** Usable log types in the backpack for this fire, in the catalog's level order. */
    public static java.util.List<Log> usable(Player player,WorldObject object) {
        java.util.List<Log> logs=new java.util.ArrayList<Log>();
        if (player==null||object==null) return logs;
        for (Native950FiremakingCatalog.Row row:Native950FiremakingCatalog.rows()) {
            Log log=Log.forId(row.itemId);
            if (log==null||!player.getInventory().containsItem(row.itemId,1)) continue;
            if (!Native950Firemaking.supports(log)||player.getSkills().getLevel(Skills.FIREMAKING)<log.getLevel()) continue;
            logs.add(log);
        }
        for(Log protean:new Log[]{Log.PROTEAN,Log.UNSTABLE_PROTEAN})if(player.getInventory().containsItem(protean.getLogId(),1)&&Native950Firemaking.supports(protean))logs.add(protean);
        return logs;
    }

    /** Wiki Bonfire: "Add to bonfire" offers the log type, it does not silently take the first one. */
    public static java.util.List<Native950ProductionMenu.Choice> choices(final Player player,final WorldObject object) {
        java.util.List<Native950ProductionMenu.Choice> choices=new java.util.ArrayList<Native950ProductionMenu.Choice>();
        for (Log log:usable(player,object)) {
            final Log selected=log;
            Native950FiremakingCatalog.Row row=Native950FiremakingCatalog.row(log);
            String name=row==null?(log==Log.UNSTABLE_PROTEAN?"Unstable protean logs":Native950ProteanLogs.protean(log)?"Protean logs":"Logs"):row.name;
            choices.add(new Native950ProductionMenu.Choice(name+" ("+trim(baseExperience(player,selected))+" XP)",new Runnable() {
                public void run() { start(player,selected,object); }
            }));
        }
        return choices;
    }
    private static String trim(double value) {
        return value==Math.rint(value)?Integer.toString((int)value):String.format("%.1f",value);
    }

    /** Starts the original Bonfire action for one chosen log type. */
    public static boolean start(Player player,Log log,WorldObject object) {
        return Native950Firemaking.checkBonfire(player,log,object)
                && player.getActionManager().setAction(new com.rs.game.player.actions.firemaking.Bonfire(log,object,false));
    }

    /**
     * Router entry for a fire's "Use" / "Add to bonfire" and a permanent bonfire's "Add logs to". SKILLS15: wiki Fire - "By
     * selecting "Use" option on the fire and selecting "Add to bonfire", you will add all of the logs in your backpack to the
     * fire" - so several log types no longer open a chat menu (a substitute for no retail screen): the first usable log in
     * backpack order burns, and when that type runs out the next usable type continues on the same fire
     * ({@link #continueAfter}). // APPROX (wiki silent): the order between log types is backpack order.
     */
    public static boolean addLogs(Player player,WorldObject object,Native950ProductionMenu menu) {
        java.util.List<Log> logs=usable(player,object);
        if (logs.isEmpty()) {
            player.sendMessage("You do not have any usable logs to add to this fire.");
            return false;
        }
        player.getTemporaryAttributtes().put(CONTINUE,object);
        if (start(player,firstInBackpack(player,logs),object)) return true;
        player.getTemporaryAttributtes().remove(CONTINUE);
        return false;
    }
    /** The usable log type that comes first in backpack slot order. */
    static Log firstInBackpack(Player player,java.util.List<Log> usable) {
        for (com.rs.game.item.Item item:player.getInventory().getItems().getItems()) {
            Log log=item==null?null:Log.forId(item.getId());
            if (log!=null&&usable.contains(log)) return log;
        }
        return usable.get(0);
    }
    /**
     * Called when a bonfire action stops. Only a run started by {@link #addLogs} that stopped because its log type ran out
     * continues; any other stop (walking, a new action, a vanished fire) ends the run. The next type starts after the
     * remaining add-log delay, so the cadence stays one log per interval.
     */
    public static void continueAfter(final Player player,Log log,final WorldObject object) {
        if (player==null||object==null||log==null||player.getTemporaryAttributtes().get(CONTINUE)!=object) return;
        if (player.getInventory().containsItem(log.getLogId(),1)||player.hasWalkSteps()||player.isLocked()||player.isDead()) {
            player.getTemporaryAttributtes().remove(CONTINUE);return;
        }
        final int delay=player.getActionManager().getActionDelay();
        com.rs.game.tasks.WorldTasksManager.schedule(new com.rs.game.tasks.WorldTask() {
            @Override public void run() {
                if (player.getTemporaryAttributtes().get(CONTINUE)!=object||player.getActionManager().getAction()!=null
                        ||player.hasWalkSteps()||player.isLocked()||player.isDead()||!player.isActive()||player.hasFinished()) {
                    player.getTemporaryAttributtes().remove(CONTINUE);return;
                }
                java.util.List<Log> logs=usable(player,object);
                if (logs.isEmpty()||!start(player,firstInBackpack(player,logs),object)) { player.getTemporaryAttributtes().remove(CONTINUE);return; }
                player.getActionManager().setActionDelay(Math.max(0,delay-1));
            }
        });
    }

    /** Test and dev seam: forgets the current run and boost without touching the saved state. */
    public static void forget(Player player) {
        if (player==null) return;
        player.getTemporaryAttributtes().remove(RUN);
        player.getTemporaryAttributtes().remove(BOOST);
        player.getTemporaryAttributtes().remove(PENDING_TIMER);
    }
}
