package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.security.MessageDigest;

/** Sydekix's random, not-yet-owned Farmer's outfit piece or hat add-on. */
final class Native950FarmingGardenOutfit {
    static final int[] ITEMS={31347,31346,31345,31344,31343,34922};
    private static Object verified;
    private Native950FarmingGardenOutfit() { }
    static boolean carries(Player p,int id){
        if(p.getInventory()!=null&&p.getInventory().containsItem(id,1))return true;
        if(p.getBank()!=null&&p.getBank().containsItem(id,1))return true;
        if(p.getEquipment()!=null)for(Item item:p.getEquipment().getItems().getItems())if(item!=null&&item.getId()==id)return true;
        return false;
    }
    static int owned(Player p,int earned){
        int mask=earned;for(int i=0;i<5;i++)if(Native950SkillingOutfitHistory.wasOwned(p,ITEMS[i]))mask|=1<<i;
        if(carries(p,34922)||carries(p,34926))mask|=32;return mask;
    }
    static int pick(Player p,int earned){
        int available=(~owned(p,earned))&63;if(available==0)return -1;int offset=Native950FarmingGarden.rolls.applyAsInt(Integer.bitCount(available));
        for(int i=0;i<6;i++)if((available&(1<<i))!=0&&offset--==0)return i;throw new IllegalStateException("Invalid outfit roll");
    }
    static synchronized void verify(){
        if(verified==Cache.STORE&&verified!=null)return;
        String[] hashes={"1ef347d096932aff688898ea1a0e20e808fde48f322085c78d3fcec4cefac7f8","92cc5f62dc88268709778bdfb2554af54c963e4f746794aef27d37019decb967","44c38cb1951436416a79f56479d7bc7117cd04de8f74d6148275ec897a5e462c","273128f1a5d9a57055fb63ae799cae1be18aa27d65793c7ded81bdbf523c4701","2359067528dbd493d31298694ea268190ee2d5c1e009bc9f1ac33e0e9de9dd00","b17288c9dcc843c0008af3d78ba5ea4b0b68595d78c67e67c2c77e343ad5c2dd"};
        try{for(int i=0;i<ITEMS.length;i++){int id=ITEMS[i];byte[] raw=Cache.STORE.getIndexes()[19].getFile(id>>>8,id&255);StringBuilder hash=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));
            if(!hashes[i].equals(hash.toString())||i<5&&!Native950FarmingBoosts.named(id)||i==5&&!"Farmer's hat add-on".equals(ItemDefinitions.getItemDefinitions(id).name))throw new IllegalStateException("Changed Farmer outfit "+id);}}
        catch(Exception e){throw new IllegalStateException("Changed Garden outfit cache",e);}verified=Cache.STORE;
    }
}
