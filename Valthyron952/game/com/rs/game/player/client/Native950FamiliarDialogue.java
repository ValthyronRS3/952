package com.rs.game.player.client;
import com.rs.game.npc.NPC;
import com.rs.game.player.dialogue.Dialogue;
/** Existing verified dialogue widgets expose owner-only companion controls until the full panel is ported. */
public final class Native950FamiliarDialogue extends Dialogue {
    private final NPC expected;private int page;private boolean choosing;
    public Native950FamiliarDialogue(NPC npc){expected=npc;}
    @Override public void start(){if(!Native950Familiars.controls(player,expected)){end();return;}choosing=true;sendOptionsDialogue("Your familiar","Check time and points.","Call familiar.","Renew using another pouch.","Dismiss familiar.","Special move and scrolls.");}
    @Override public void run(int interfaceId,int componentId){
        if(interfaceId!=1188)return;
        if(!choosing||!Native950Familiars.controls(player,expected)){end();return;}
        if(componentId!=OPTION_1&&componentId!=OPTION_2&&componentId!=OPTION_3&&componentId!=OPTION_4&&componentId!=OPTION_5)return;
        if((page==1||page==2)&&componentId!=OPTION_1&&componentId!=OPTION_2)return;
        choosing=false;
        if(page==1){end();if(componentId==OPTION_1)Native950Familiars.dismiss(player,expected);return;}
        if(page==2){end();if(componentId==OPTION_1)player.sendMessage(Native950Familiars.renew(player,expected));return;}
        if(page==3){ // SKILLS11P2 summoning: the Follower details Cast / scroll / Autofire buttons ([[Follower details]])
            end();
            if(componentId==OPTION_1)player.sendMessage(Native950FamiliarScrollStore.cast(player,expected));
            else if(componentId==OPTION_2)player.sendMessage(Native950FamiliarScrollStore.takeAll(player));
            else if(componentId==OPTION_3)Native950FamiliarScrollStore.askAutofire(player);
            else if(componentId==OPTION_4)player.sendMessage(Native950FamiliarScrollStore.setAutofire(player,0));
            else if(componentId==OPTION_5&&Native950FamiliarInteractions.hasBoost(player))player.sendMessage(Native950FamiliarInteractions.requestBoost(player));
            return;
        }
        if(componentId==OPTION_1){end();player.sendMessage(Native950Familiars.status(player));}
        else if(componentId==OPTION_2){end();player.sendMessage(Native950Familiars.recall(player,expected));}
        else if(componentId==OPTION_3){page=2;choosing=true;sendOptionsDialogue("Consume another matching pouch to renew?","Yes, renew my familiar.","No, keep my pouch.");}
        else if(componentId==OPTION_4){page=1;choosing=true;sendOptionsDialogue("Dismiss your familiar? The pouch will not return.","Yes, dismiss it.","No, keep my familiar.");}
        else {page=3;choosing=true;sendOptionsDialogue("Stored scrolls: "+Native950FamiliarScrollStore.stored(player)+"/"+Native950FamiliarScrollStore.MAX_STORED,"Cast special move.","Take all stored scrolls.","Set autofire interval (seconds).","Turn autofire off.",Native950FamiliarInteractions.hasBoost(player)?"Request a boost.":"Close.");}
    }
    @Override public void finish(){choosing=false;}
}
