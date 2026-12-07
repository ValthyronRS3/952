package com.rs.game.player.client;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import java.util.TreeMap;

/** Earned eternal-weapon creation stages and accepted Ourania diary transactions. */
final class Native950AchievementRunecrafting {
    /** The actual paired-cache Ourania altar, not another copy of the scenery elsewhere. */
    static boolean atOurania(Player p){
        if(p==null||p.getPlane()!=0||Math.abs(p.getX()-3315)>8||Math.abs(p.getY()-4810)>8)return false;
        WorldObject altar=World.getObjectWithId(new WorldTile(3315,4810,0),Native950RunecraftingOurania.ALTAR);
        return altar!=null&&Native950Mining.current(altar)&&Native950Mining.inReach(p,altar);
    }
    static boolean manualOurania(Player p,Native950RunecraftingPouches.Pouch pouch,int essence,int quantity){
        return quantity>0&&(pouch==Native950RunecraftingPouches.Pouch.GIANT||pouch==Native950RunecraftingPouches.Pouch.EXPANSIVE)
            &&(essence==7936||essence==55667)&&atOurania(p);
    }
    /** Actual native titan custody excludes other abyssal familiars and legendary-pet substitutes. */
    static NPC ouraniaTitan(Player p){
        Native950Familiars.Profile profile=Native950Familiars.active(p);NPC npc=Native950Familiars.activeNpc(p);
        if(profile==null||profile.pouchId!=12796||!Native950Familiars.controls(p,npc)||!atOurania(p))return null;
        for(Item item:Native950FamiliarStorage.contents(p))if(item!=null&&item.getId()==7936&&item.getAmount()>0&&Native950Familiars.ordinary(item))return npc;
        return null;
    }
    /** Journal capacity is reserved before the accepted essence transaction; retain its massive-pouch owner update. */
    static boolean reserve(Player p,Native950RunecraftingPouchTxn tx,int task){
        Native950AchievementDefinitions.Condition c=Native950AchievementDefinitions.get(task).completion.get(0);int bit=task==504?15879:task==506?15881:-1;
        if(bit<0||c.kind!=Native950AchievementDefinitions.Kind.VARBIT||c.target!=1||c.ids.length!=1||c.ids[0]!=bit)throw new IllegalStateException("Changed Ourania achievement binding");
        TreeMap<Integer,Integer> journal=Native950AchievementEvents.decode(tx.nextFeatures.get(Native950AchievementEvents.TAG));int key=task<<16;
        if(journal.getOrDefault(key,0)>0)return true;journal.put(key,1);
        try{tx.nextFeatures=Native950FeatureState.capture(p).with(Native950RunecraftingPouchTxn.TAG,tx.nextFeatures.get(Native950RunecraftingPouchTxn.TAG))
            .with(Native950AchievementEvents.TAG,Native950AchievementEvents.encode(journal));return true;}
        catch(IllegalArgumentException full){p.sendMessage("Your achievement progress could not be saved. Please try again later.");return false;}
    }
    static void fletched(Player p,Item[] inputs,int product){
        if(inputs==null)return;boolean consumed=false;for(Item item:inputs)if(item!=null&&item.getAmount()>0)consumed=true;
        if(!consumed)return;
        for(Native950RunecraftingEternal.Weapon w:Native950RunecraftingEternal.Weapon.values())if(product==w.tiers[0])mark(p,w.ordinal()*3);
    }
    static void imbued(Player p,Native950RunecraftingEternal.Weapon w,int tier){
        if(tier==1)mark(p,w.ordinal()*3+1);if(tier==6)mark(p,w.ordinal()*3+2);
    }
    private static void mark(Player p,int step){
        Native950AchievementDefinitions.Condition c=Native950AchievementDefinitions.get(4031).completion.get(step);
        if(c.kind!=Native950AchievementDefinitions.Kind.VARBIT||c.ids.length!=1||c.ids[0]!=57699+step||c.target!=1)throw new IllegalStateException("Changed eternal weapon achievement binding");
        Native950AchievementEvents.mark(p,4031,step);
    }
    private Native950AchievementRunecrafting(){}
}
