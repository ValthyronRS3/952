package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Packets;

/** Earned discovery permissions read by cache scripts14703 and12376. These are distinct
 * from the discovered blueprint bits: buying permission does not solve the puzzle. */
final class Native950InventionUnlocks {
    private Native950InventionUnlocks(){}
    static boolean unlocked(Player p,int id){
        if(Native950InventionDiscovery.discoveredId(p,id))return true;
        switch(id){
            case 79:return Native950BSysHeartOfGielinor.reputation(p,3)>=1000;
            case 80:return Native950BSysHeartOfGielinor.reputation(p,2)>=1000;
            case 81:return Native950BSysHeartOfGielinor.reputation(p,0)>=1000;
            case 82:return Native950BSysHeartOfGielinor.reputation(p,1)>=1000;
            case 95:return Native950ArcRewards.ownsCrystalToolSiphonBlueprint(p);
            case 152:return Native950ArchaeologyState.progress(p).autoScreener>0;
            case 137:case 138:case 142:case 143:case 144:
                return Native950DgRewardsShop.blueprintPurchased(p,id);
            case 139:return Native950FarmingBlueprint.owned(p);
            default:return true;
        }
    }
    static String refusal(Player p,int id){
        if(unlocked(p,id))return null;
        if(id>=79&&id<=82)return "Earn 1,000 reputation with the corresponding Heart faction to unlock this blueprint.";
        if(id==95)return "Buy the crystal tool siphon blueprint from Boni's Waiko Reward Shop first.";
        if(id==152)return "Buy the auto-screener blueprint from the Archaeology Guild Shop first.";
        if(id==139)return "Buy the master farmer outfit blueprint from the Farmers' Market first.";
        return "Buy this blueprint from the Daemonheim Rewards shop first.";
    }
    static void publish(Player p){
        int[][] fields={{79,30919},{80,30893},{81,30881},{82,30907},{95,33876},
            {137,41043},{138,41064},{139,41687},{142,34064},{143,34062},{144,34063},{152,47350}};
        for(int[] field:fields)Native950InventionScreens.send(p,Native950Packets.varbitSmall(field[1],unlocked(p,field[0])?1:0));
    }
}
