package com.rs.game.player.client;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Packets;

/** Re-enters the exact original Cres countdown callback with its remaining duration.
 * CS10693's Cres branch: timer706:3, overlay1545:39, text1545:46, callback10694(iiiii).
 * CS10697/10698: 3000 client cycles represent60seconds, so one server tick is30cycles.
 */
final class Native950DivinationCacheTimers {
 static final int TIMER=(706<<16)|3,OVERLAY=(1545<<16)|39,TEXT=(1545<<16)|46;
 private Native950DivinationCacheTimers(){}
 static void resume(Player p,int ticks){
  if(p==null||p.getRealChannel()==null||ticks<=0||ticks>20||p.getInterfaceManager().getInterfaceParentId(1545)!=((1477<<16)|639))return;
  Native950QuestPinFile.verify("/native950/divination-cache-timers-950.properties");
  int frames=ticks*30,display=(frames+49)/50,seconds=frames/50+1,phase=50-frames%50;
  // Setting this original overlay visible also makes onVarTransmit10693 retain this restored timer.
  p.getRealChannel().write(Native950Packets.hideInterface(1545,39,false));
  p.getRealChannel().write(Native950Packets.interfaceText(1545,46,Integer.toString(display)));
  p.getRealChannel().write(Native950Packets.runClientScript(10694,TIMER,OVERLAY,TEXT,seconds,phase));
 }
}
