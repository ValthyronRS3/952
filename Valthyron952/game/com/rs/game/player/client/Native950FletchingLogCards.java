package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.actions.firemaking.Firemaking;
import com.rs.game.player.actions.firemaking.defs.Log;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * SKILLS15 fletching: the extra "Choose a tool" cards of a log's backpack Craft option (REQUEST from firemaking).
 * <p>Wiki Fire#Lighting: "Another way is to select "Craft" option on the logs in the backpack and select "Tinderbox" in
 * the dialogue box." Wiki Bonfire#Adding logs: "Left-click on the log to open the "Choose a Tool" interface while standing
 * near a fire and then select "Add to bonfire"." File:Bonfire logs craft menu.png shows the retail chooser with the cards
 * Tinderbox, Knife, Add to bonfire in that order, so the chooser opens on the click itself and the Make-X follows the Knife.
 * <p>Cards (interface 1179 draws a card from an item id: its name, model and the tool-category param 2993 for the skill
 * icon): <b>590 Tinderbox</b> - CACHE-PROVEN: name "Tinderbox", param 2993 = 17 (Firemaking), the same param the knife
 * card 946 carries as 19 (Fletching); <b>24291 "Add to bonfire"</b> - INFERRED: the cache's dummy Firemaking tool item
 * (param 2993 = 17); its twin 31442 carries the same param, and 24291 is the card the fire's own "Use" chooser binds on
 * b/firemaking, so both routes show one card. Tinderbox runs the backpack "Light" route; Add to bonfire starts
 * {@link Native950Bonfire#start} for the clicked log on the fire the player can reach (the fire's reach rule).
 */
public final class Native950FletchingLogCards {
    public static final int TINDERBOX=590, BONFIRE_CARD=24291;
    /** Tiles searched around the player for a lit fire ("while standing near a fire"); reach itself is the fire's rule. */
    private static final int SEARCH=2;
    private Native950FletchingLogCards(){}

    /** True while both cards still name the cache's tool items with the Firemaking tool category. */
    public static boolean available(){
        if(Cache.STORE==null||!Cache.isFlatReadOnly())return false;
        try{
            ItemDefinitions tinderbox=ItemDefinitions.getItemDefinitions(TINDERBOX),bonfire=ItemDefinitions.getItemDefinitions(BONFIRE_CARD);
            return tinderbox!=null&&"Tinderbox".equals(tinderbox.getName())&&tinderbox.getCSOpcode(2993,0)==17
                    &&bonfire!=null&&"Add to bonfire".equals(bonfire.getName())&&bonfire.getCSOpcode(2993,0)==17;
        }catch(RuntimeException unavailable){return false;}
    }
    /** A tinderbox in the backpack or on the tool belt, or a wielded crystal tinderbox (the backpack Light preconditions). */
    static boolean hasTinderbox(Player p){
        return p.getInventory().containsItem(TINDERBOX,1)||Native950Toolbelt.has(p,TINDERBOX)||Native950FiremakingTinderbox.active(p)!=null;
    }
    /** The nearest lit fire or bonfire the player can reach from where they stand, or null. */
    public static WorldObject reachableFire(Player p){
        WorldObject best=null;int bestDistance=Integer.MAX_VALUE;
        for(int dx=-SEARCH;dx<=SEARCH;dx++)for(int dy=-SEARCH;dy<=SEARCH;dy++){
            WorldObject o=World.getObjectWithSlot(new WorldTile(p.getX()+dx,p.getY()+dy,p.getPlane()),Region.OBJECT_SLOT_FLOOR);
            if(o==null||!Native950Firemaking.isBonfireObject(o)||!Native950FiremakingCatalog.withinReach(p,o))continue;
            int d=Math.max(Math.abs(dx),Math.abs(dy));if(d<bestDistance){bestDistance=d;best=o;}
        }
        return best;
    }
    /** The cards for one backpack log: Tinderbox (first) and, near a fire, Add to bonfire (after the production pages). */
    public static List<Native950ProductionMenu.Card> cards(Player p,int itemId,Runnable after){
        if(p==null||!p.isNative950()||!available()||!Native950Firemaking.isSupportedLog(itemId))return Collections.emptyList();
        List<Native950ProductionMenu.Card> cards=new ArrayList<>();
        if(hasTinderbox(p))cards.add(new Native950ProductionMenu.Card(TINDERBOX,"Tinderbox",()->{Firemaking.isFiremaking(p,itemId);if(after!=null)after.run();},true));
        WorldObject fire=reachableFire(p);
        if(fire!=null)cards.add(new Native950ProductionMenu.Card(BONFIRE_CARD,"Add to bonfire",()->{Native950Bonfire.start(p,Log.forId(itemId),fire);if(after!=null)after.run();},false));
        return cards;
    }
}
