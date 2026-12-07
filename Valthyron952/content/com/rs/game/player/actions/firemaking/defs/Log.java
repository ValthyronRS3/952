package com.rs.game.player.actions.firemaking.defs;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;

import java.util.HashMap;
import java.util.Map;

/**
 * Log.java | 11:11:55 AM
 *
 * @author Chryonic
 * @date Apr 15, 2017
 *
 * Fourth skill pass (950): levels, light XP, fire objects, burn times (ticks = seconds / 0.6) and
 * life-point boost minutes follow the RuneScape Wiki (Firemaking, Fire, Bonfire, item pages) and are
 * cross-checked against resources/native950/firemaking-logs-950.tsv by Native950FiremakingCatalog.
 */
public enum Log {
    NORMAL(1511, 1, 200, 70755, 40, 3098, 6),
    PROTEAN(34528, 1, 600, 96599, 0, 3102, 66),
    ACHEY(2862, 1, 200, 70756, 40, 3098, 6),
    OAK(1521, 15, 233, 70757, 60, 3099, 12),
    WILLOW(1519, 30, 283, 70758, 90, 3101, 18),
    TEAK(6333, 35, 317, 70759, 105, 3099, 24),
    ARCTIC_PINE(10810, 42, 333, 70760, 125, 3099, 30),
    MAPLE(1517, 45, 350, 70761, 135, 3100, 36),
    ACADIA(40285, 47, 383, 114143, 140, 3099, 38),
    MAHOGANY(6332, 50, 400, 70762, 157.5, 3099, 42),
    EUCALYPTUS(12581, 58, 450, 70763, 193.5, 3099, 48),
    YEW(1515, 60, 500, 70764, 202.5, 3111, 54),
    MAGIC(1513, 75, 550, 70765, 303.8, 3135, 60),
    CORRUPTED_MAGIC(40338, 75, 550, 70765, 319.0, 3135, 30),
    BLISTERWOOD(21600, 76, 550, 70766, 303.5, 3135, 60),
    CURSED_MAGIC(13567, 75, 550, 70771, 303.8, 3137, 60),
    ELDER(29556, 90, 600, 87548, 434.3, 3136, 66),
    DRIFTWOOD(37759, 92, 200, 70755, 454, 3098, 66),
    DRIFTWOOD_DAMAGED(37902, 92, 200, 70755, 454, 3098, 66),
    ETERNAL_MAGIC(58250, 100, 650, 131890, 552, 3135, 72),
    RED(7404, 1, 200, 70769, 50, 3098, 6),
    GREEN(7405, 1, 200, 70768, 50, 3098, 6),
    BLUE(7406, 1, 200, 70767, 50, 3098, 6),
    PURPLE(10329, 1, 200, 70770, 50, 3098, 6),
    WHITE(10328, 1, 200, 70771, 50, 3098, 6),
    CURSED_WILLOW(13756, 47, 283, 70771, 90, 3101, 18),
    EVIL_BARK(3239, 95, 1300, 70769, 580.5, 3136, 120),
    UNSTABLE_PROTEAN(56649, 1, 600, 128811, 0, 3102, 66);


    public static final ImmutableMap<Integer, Log> ID_TO_LOG;
    public static final ImmutableList<Log> VALUES = ImmutableList.copyOf(values());
    private final int logId;
    private final int level;
    private final int life;
    private final int fireId;
    private final double xp;
    private final int gfxId;
    private final int boostTime;

    static {
        Map<Integer, Log> idToLog = new HashMap<>();
        for (Log log : values()) {
            idToLog.put(log.logId, log);
        }
        ID_TO_LOG = ImmutableMap.copyOf(idToLog);
    }

    Log(int logId, int level, int life, int fireId, double xp, int bonfireGraphicId, int boostTime) {
        this.logId = logId;
        this.level = level;
        this.life = life;
        this.fireId = fireId;
        this.xp = xp;
        this.gfxId = bonfireGraphicId;
        this.boostTime = boostTime;
    }

    public static Log forId(int logsId) {
        return ID_TO_LOG.get(logsId);
    }

    public double getExperience() {
        return xp;
    }

    public int getFireId() {
        return fireId;
    }

    public int getLevel() {
        return level;
    }

    /** Burn time in milliseconds (life ticks x 600). */
    public int getLife() {
        return (life * 600);
    }

    public int getLogId() {
        return logId;
    }

    public int getBonfireGFX() {
        return gfxId;
    }

    /** Life-point boost duration in minutes after five logs of this type on a bonfire. */
    public int getBoostTime() {
        return boostTime;
    }
    }