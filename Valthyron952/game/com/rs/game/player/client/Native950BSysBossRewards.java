package com.rs.game.player.client;
import com.rs.game.player.Player;
/** Routes only verified boss pet token options. Reward custody itself remains in the atomic feature envelope. */
final class Native950BSysBossRewards implements Native950BossModule {
    public String key(){return "sys:boss-rewards";}
    public int[] itemIds(){return Native950BossPets.items();}
    public void verifyCacheBindings(){Native950BossPets.verify();}
    public boolean handlesItem(Player p,int id,String option){return Native950BossPets.handles(id,option);}
    public void useInventory(Player p,int slot,int id,String option){if(handlesItem(p,id,option))Native950BossPets.unlock(p,slot,id);}
}