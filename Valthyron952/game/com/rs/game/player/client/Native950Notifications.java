package com.rs.game.player.client;

import com.rs.game.player.Player;

/** Typed broadcast filtering. System announcements have no player-event preference. */
public final class Native950Notifications {
    public enum Event { DROP, TREASURE_TRAIL, LEVEL, XP, CAPE, FEAT, SPECIAL, ACHIEVEMENT_DIARY, HERO_ITEM, SYSTEM }
    private static final int[] GLOBAL={0,0,52273,52274,52275,52276,52277,0,52272};
    private static final int[] WORLD={44673,44674,44675,44676,44677,44678,44679,0,44673};
    private static final int[] FRIEND={44680,44681,44682,44683,44684,44686,44687,44685,44680};
    private Native950Notifications() { }
    public static boolean accepts(Player viewer,Player source,int scope,Event event) {
        if(viewer==null)return false;
        if(!viewer.isNative950()||viewer==source||event==Event.SYSTEM)return true;
        int[] group=scope==0?GLOBAL:scope==1?WORLD:scope==2?FRIEND:null;
        if(group==null)return true;
        int struct=group[event.ordinal()];return struct==0||Native950GameSettings.enabled(viewer,struct);
    }
    public static boolean demonRaids(Player player){return Native950GameSettings.enabled(player,41719);}
}
