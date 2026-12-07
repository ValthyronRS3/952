package com.rs.game.player.client;
import com.rs.game.player.dialogue.Dialogue;
public final class Native950RotsDialogue extends Dialogue {
 private final Native950BRiseOfTheSix module;private final int mode;private final long opened=Native950BossClock.now();private boolean used;
 Native950RotsDialogue(Native950BRiseOfTheSix m,int mode){module=m;this.mode=mode;}
 public void start(){if(mode==0)sendOptionsDialogue("One Barrows totem is required per encounter.","Enter normal mode.","Enter practice mode.","Not now.");else sendOptionsDialogue("Disrupting the portal awakens all six Barrows brothers.","Start the fight.","Not yet.");}
 public void run(int iface,int component){if(used||player.isDead()||player.hasFinished()||Native950BossClock.now()-opened>300){end();return;}int option=component==OPTION_1?0:component==OPTION_2?1:component==OPTION_3?2:-1;if(option<0)return;used=true;end();if(mode==0){if(option<2&&player.withinDistance(Native950BRiseOfTheSix.OUTSIDE,8))module.create(player,option==1);}else{Native950RotsRun r=module.of(player);if(option==0&&r!=null)r.start(player);}}
 public void finish(){}
}