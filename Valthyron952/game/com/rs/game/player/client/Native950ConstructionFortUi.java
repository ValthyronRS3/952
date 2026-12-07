package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Fort blueprints are actual cache Make-X products, never carried output items. */
public final class Native950ConstructionFortUi {
    private Native950ConstructionFortUi() { }
    static boolean station(Player p, WorldObject table) {
        return Native950ProteanBoosts.live(p) && table != null && table.getId() == Native950ConstructionFort.BLUEPRINTS
                && World.getObjectWithType(table, table.getType()) == table && Native950Mining.inReach(p, table);
    }
    static final class Anchor {
        final Player player; final WorldObject table; final WorldTile origin; final Object controller;
        final io.netty.channel.Channel channel; final Native950ConstructionFort.State state; final byte[] saved;
        Anchor(Player p, WorldObject table) {
            player=p;this.table=table;origin=new WorldTile(p);controller=p.getControlerManager().getControler();channel=p.getRealChannel();
            state=Native950ConstructionFort.state(p);saved=state.encode();
        }
        boolean current() {
            return station(player,table) && origin.matches(player) && channel==player.getRealChannel()
                    && controller==player.getControlerManager().getControler() && Native950ConstructionFort.state(player)==state
                    && Arrays.equals(saved,state.encode());
        }
    }
    static void openNearby(Player p) {
        for(int dx=-4;dx<=4;dx++)for(int dy=-4;dy<=4;dy++) {
            WorldTile tile=new WorldTile(p.getX()+dx,p.getY()+dy,p.getPlane());
            WorldObject table=World.getObjectWithType(tile,10);
            if(station(p,table)){open(p,table);return;}
        }
        p.sendMessage("Check the blueprints table at Fort Forinthry.");
    }
    public static boolean open(Player p, WorldObject table) {
        if(!station(p,table))return false;
        Anchor anchor=new Anchor(p,table);
        if(anchor.state.active()!=0) {
            Native950ConstructionFort.Plan active=Native950ConstructionFort.plan(anchor.state.active());
            Native950PofDialogue.open(p,
                Native950PofDialogue.textPage("You have the "+active.name+" blueprint in progress.","Would you like to scrap your progress and choose a different blueprint?"),
                Native950PofDialogue.choose("Scrap this blueprint?","Yes, scrap my progress.",(Runnable)()->{
                    if(anchor.current()&&Native950ConstructionFort.scrap(p))open(p,table);
                },"No, I'll finish building it.",(Runnable)()->{}));
            return true;
        }
        Native950ProductionMenu menu=p.getInterfaceManager().getNative950ProductionMenu();
        if(menu==null)return false;
        List<Native950ProductionMenu.Choice> choices=new ArrayList<>();
        for(Native950ConstructionFort.Plan plan:Native950ConstructionFort.listed(p)) {
            if(Native950ProductionUiCatalog.forProduct(plan.item).isEmpty())throw new IllegalStateException("Unmapped Fort blueprint "+plan.item);
            choices.add(Native950ProductionMenu.Choice.nativeProduct(plan.name,plan.item,
                ()->refusal(p,anchor,plan)==null?1:0,()->refusal(p,anchor,plan),
                count->{if(count==1&&anchor.current())Native950ConstructionFort.start(p,plan,anchor::current);}));
        }
        menu.openChoices("Fort Forinthry blueprints",choices);
        if(!menu.isNativeOpen())throw new IllegalStateException("Fort blueprints require paired Make-X");
        return true;
    }
    private static String refusal(Player p, Anchor anchor, Native950ConstructionFort.Plan plan) {
        if(!anchor.current())return "Your blueprint selection has changed. Check the blueprints table again.";
        return Native950ConstructionFort.refusal(p,plan);
    }
}
