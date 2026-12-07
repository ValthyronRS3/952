package com.rs.game.player.client;
import com.rs.game.npc.NPC;import com.rs.game.player.dialogue.Dialogue;
public final class Native950HeartReputationDialogue extends Dialogue{
 private final NPC representative;private final int faction;private final long opened=Native950BossClock.now();private boolean active;
 Native950HeartReputationDialogue(NPC n,int f){representative=n;faction=f;}
 public void start(){active=true;sendOptionsDialogue(Native950BSysHeartOfGielinor.GODS[faction]+" reputation","Check reputation.","Hand in enemy seals.","Cancel.");}
 public void run(int interfaceId,int componentId){if(!active)return;active=false;end();if(player.isDead()||player.hasFinished()||representative.hasFinished()||!player.withinDistance(representative,6)||Native950BossClock.now()-opened>200)return;if(componentId==OPTION_1)player.sendMessage(Native950BSysHeartOfGielinor.GODS[faction]+" reputation: "+Native950BSysHeartOfGielinor.reputation(player,faction)+"/2,000.");else if(componentId==OPTION_2)Native950BSysHeartOfGielinor.handIn(player,faction,-1);}
 public void finish(){active=false;}
}
