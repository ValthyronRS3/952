package com.rs.game.player.client;

import com.rs.game.player.dialogue.Dialogue;

/** The fallback when the 1591 instance window ({@link Native950BossInstanceWindow}) cannot be shown (DIALOGUE-UI). */
public final class Native950Gwd1InstanceDialogue extends Dialogue {
    private final Native950BGwdGeneral module;private final long opened;private boolean choosing,sizeChoice,hard,practice;
    private io.netty.channel.Channel channel;
    Native950Gwd1InstanceDialogue(Native950BGwdGeneral module){this.module=module;opened=Native950BossClock.now();}
    public void start(){choosing=true;channel=player.getRealChannel();sendOptionsDialogue(module.room.name+" private encounter", "Normal mode.","Hard mode.","Normal mode practice.","Hard mode practice.","Cancel.");}
    public void run(int interfaceId,int componentId){
        if(!choosing||interfaceId!=1188)return;
        if(Native950BossClock.now()-opened>200||!player.isActive()||player.hasFinished()||player.isDead()||player.isLocked()||player.getNextWorldTile()!=null
            ||channel==null||channel!=player.getRealChannel()||!channel.isActive()
            ||!player.withinDistance(module.room.doorTile,5)||Native950Instances.of(player)!=null){end();return;}
        if(!sizeChoice){
            if(componentId!=OPTION_1&&componentId!=OPTION_2&&componentId!=OPTION_3&&componentId!=OPTION_4){end();return;}
            hard=componentId==OPTION_2||componentId==OPTION_4;practice=componentId==OPTION_3||componentId==OPTION_4;sizeChoice=true;
            sendOptionsDialogue(module.room.name+" "+(hard?"hard":"normal")+(practice?" practice":"")+" encounter",
                "Solo encounter.","Group encounter (up to "+module.spec.maxPlayers()+").","Cancel.");return;
        }
        choosing=false;end();if(componentId!=OPTION_1&&componentId!=OPTION_2)return;
        Native950BossInstances.Settings settings=new Native950BossInstances.Settings();settings.hardMode=hard;settings.practice=practice;
        settings.maxPlayers=componentId==OPTION_1?1:module.spec.maxPlayers();
        Native950BossInstances.create(player,module.spec,settings);
    }
    public void finish(){choosing=false;}
}
