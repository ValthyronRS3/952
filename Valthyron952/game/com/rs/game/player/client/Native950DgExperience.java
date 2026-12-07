package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.function.BooleanSupplier;

/** Authored Daemonheim XP card32440: fixed1:1 reward, never a training-XP event. */
public final class Native950DgExperience {
    static final int STRUCT=32440,MAX=1000000;
    private Native950DgExperience(){}
    static String refusal(Player p,long count){
        if(count==0)return "What's the point in that?";
        if(count<1||count>MAX)return "Exchange between 1 and 1,000,000 tokens at a time.";
        if(p==null||!p.isNative950()||p.isXpLocked())return "Restore experience gains before exchanging tokens.";
        double xp=p.getSkills().getXp(Skills.DUNGEONEERING);
        if(!Double.isFinite(xp)||xp<0||xp>Skills.MAXIMUM_EXP-count)return "That exchange would exceed the Dungeoneering experience limit.";
        if(Native950Dungeoneering.tokens(p)<count)return "You do not have enough Dungeoneering tokens.";
        return null;
    }
    static int status(Player p){if(p.isXpLocked()||p.getSkills().getXp(Skills.DUNGEONEERING)>Skills.MAXIMUM_EXP-1)return 2;return Native950Dungeoneering.tokens(p)<1?3:0;}
    static boolean buy(Player p,int count,BooleanSupplier current){
        if(refusal(p,count)!=null||current==null||!current.getAsBoolean()||refusal(p,count)!=null)return false;
        // All policy callbacks precede this boundary. Fixed reward XP has no training callback,
        // bonus-pool consumption, multiplier or pet roll; headroom was checked for the whole amount.
        if(!Native950Dungeoneering.changeTokens(p,-count))return false;
        double gained=p.getSkills().addNative950RewardXp(Skills.DUNGEONEERING,count);
        if(gained!=count)throw new IllegalStateException("Validated token reward was not delivered exactly");
        p.sendMessage("You exchange "+count+" tokens for "+count+" Dungeoneering experience.");return true;
    }
    static String exchange(Player p,int count){String why=refusal(p,count);if(why!=null)return why;return buy(p,count,()->true)?"Tokens left: "+Native950Dungeoneering.tokens(p)+".":"The exchange could not be completed.";}
    static void prompt(Player p,Native950DgRewardsUi.View v){
        if(v.experienceInput||!Native950DgRewardsUi.unchanged(p,v))return;
        Native950QuantityInput.verify();Native950DgRewardsUi.clear(p,v);
        v.experienceInput=true;v.experienceExpires=v.ticks+100;
        v.owner.write(Native950Packets.openSub(1477,750,1418,true));v.owner.write(Native950Packets.openSub(1418,2,1469,true));
        v.owner.write(Native950Packets.hideInterface(1477,748,false));
        v.owner.write(Native950Packets.runClientScript(17396,"How many tokens would you like to exchange for Dungeoneering experience?"));
    }
    public static boolean count(Player p,long count){
        Native950DgRewardsUi.View v=Native950DgRewardsUi.view(p);if(v==null||!v.experienceInput)return false;
        cancel(p);if(v.ticks>=v.experienceExpires||!Native950DgRewardsUi.unchanged(p,v))return true;
        if(!p.getControlerManager().processButtonClick(1594,66,0,-1,PacketRepository.ACTION_BUTTON1_PACKET)||!Native950DgRewardsUi.unchanged(p,v))return true;
        String why=refusal(p,count);if(why!=null){p.sendMessage(why);return true;}
        v.pending=Native950DgRewardsUi.row(STRUCT);v.quantity=(int)count;
        Native950DgRewardsUi.send(p,Native950Packets.runClientScript(11092,3440,STRUCT,(int)count,(int)count,0));
        Native950DgRewardsUi.send(p,Native950Packets.hideInterface(1594,34,false));return true;
    }
    public static boolean cancel(Player p){Native950DgRewardsUi.View v=Native950DgRewardsUi.view(p);if(v==null||!v.experienceInput)return false;v.experienceInput=false;
        if(v.owner.isActive())for(Native950Packets.Packet packet:new Native950QuantityInput().cancelPackets())v.owner.write(packet);return true;}
}
