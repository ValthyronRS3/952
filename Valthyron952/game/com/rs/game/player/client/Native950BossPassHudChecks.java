package com.rs.game.player.client;

/** Decodes the real session's latest boss-bar values for the 2026-09-29 regression pass. */
final class Native950BossPassHudChecks {
    private Native950BossPassHudChecks() { }
    static void shown(Native950BossSeamAcceptance.Client c,int struct,int maximum,int mode) {
        c.drain();
        require(Integer.valueOf(struct).equals(Native950BHeartVisualsAcceptance.varp(c.frames,10946)),"boss struct "+struct);
        require(Integer.valueOf(maximum).equals(Native950BHeartVisualsAcceptance.varbit(c.frames,53294)),"boss maximum "+maximum);
        require(Integer.valueOf(mode).equals(Native950BHeartVisualsAcceptance.varp(c.frames,10950)),"boss mode "+mode);
        require(Native950BHeartVisualsAcceptance.opened(c.frames,(1477<<16)|571,1181),"retail boss bar mounted");
    }
    static void phase(Native950BossSeamAcceptance.Client c,int phase) {
        c.drain();require(Integer.valueOf(phase).equals(Native950BHeartVisualsAcceptance.varp(c.frames,10949)),"boss phase "+phase);
    }
    static void closed(Native950BossSeamAcceptance.Client c) {
        c.drain();require(Integer.valueOf(-1).equals(Native950BHeartVisualsAcceptance.varp(c.frames,10946)),"boss bar closed");
    }
    private static void require(boolean ok,String why){if(!ok)throw new AssertionError("Boss pass HUD: "+why);}
}
