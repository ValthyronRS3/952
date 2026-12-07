package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.util.*;

/** Enrage choices are source-bound UI requests; choosing a difficulty never supplies a kill receipt. */
final class Native950BArchGlacorHardMode {
    final Native950BArchGlacor module;
    final Map<Player,Prompt> prompts=new IdentityHashMap<>();
    Native950BArchGlacorHardMode(Native950BArchGlacor m){module=m;}
    final class Prompt {
        final Channel channel;final Object controller;final WorldTile at;final long tick;final boolean practice;
        Prompt(Player p,boolean practice){channel=p.getRealChannel();controller=p.getControlerManager().getControler();at=new WorldTile(p);tick=Native950BossClock.now();this.practice=practice;}
        boolean current(Player p){return module.entryCurrent(p,channel,controller)&&at.matches(p)&&Native950BossClock.now()-tick<=200;}
    }
    // BOSSAUTH fronts: the chat menu that led here is gone - the instance window's hard-mode Start (struct 41050) calls prompt().
    void prompt(Player p,boolean practice){
        Prompt source=new Prompt(p,practice);if(!source.current(p)||!Native950BArchGlacor.unlocked(p))return;prompts.put(p,source);
        p.getRealChannel().write(Native950Packets.openSub(1477,750,1418,true));p.getRealChannel().write(Native950Packets.openSub(1418,2,1469,true));
        p.getInterfaceManager().registerNativeOpen(1418,1477,750);p.getInterfaceManager().registerNativeOpen(1469,1418,2);
        p.getRealChannel().write(Native950Packets.hideInterface(1477,748,false));p.getRealChannel().write(Native950Packets.runClientScript(110,"Enter Arch-Glacor enrage (0 to 4000):"));
    }
    boolean text(Player p,Native950Actions.StringDialogueAction a){
        Prompt source=prompts.remove(p);if(source==null)return false;
        boolean current=a!=null&&!a.isNameDialogue()&&source.current(p)&&p.getInterfaceManager().getInterfaceParentId(1469)==((1418<<16)|2);
        close(p);if(!current)return true;
        try{int enrage=Integer.parseInt(a.text().trim());if(enrage<0||enrage>4000)throw new NumberFormatException();
            if(!Native950BArchGlacorHardRewards.select(p,enrage)){p.sendMessage("Claim your current rewards before choosing a new starting enrage.");return true;}
            Native950BArchGlacorLobby.rememberCustom(p,enrage); // the portal's "Use last custom enrage"
            module.startHard(p,enrage,source.practice);
        }catch(NumberFormatException bad){p.sendMessage("Choose an enrage from 0 to 4000.");}return true;
    }
    void clear(Player p){if(prompts.remove(p)!=null)close(p);}
    void close(Player p){if(p.getRealChannel()!=null&&p.getInterfaceManager().getInterfaceParentId(1469)==((1418<<16)|2)){
        p.getRealChannel().write(Native950Packets.runClientScript(1548,9));p.getRealChannel().write(Native950Packets.closeSub(1418,2));p.getRealChannel().write(Native950Packets.closeSub(1477,750));p.getRealChannel().write(Native950Packets.hideInterface(1477,748,true));p.getRealChannel().write(Native950Packets.runClientScript(1364));
        p.getInterfaceManager().unregisterNativeOpen(1469);p.getInterfaceManager().unregisterNativeOpen(1418);
    }}
}
