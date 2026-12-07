package com.rs.game.player.client;

import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.io.InputStream;
import java.util.*;

/** Pig pouches belong to the unlocked pig machine, not the ordinary obelisk menu. */
final class Native950PigSummoning {
    private static final int PARENT=84977, MACHINE_BIT=18580;
    private static final Properties PINS=new Properties();
    static {
        try(InputStream in=Native950PigSummoning.class.getResourceAsStream("/native950/achievement-pig-summoning-950.properties")){
            if(in==null)throw new IllegalStateException("Missing pig Summoning bindings");PINS.load(in);
        }catch(java.io.IOException e){throw new IllegalStateException(e);}
        Native950CraftingAssets.register(PINS);
    }
    private Native950PigSummoning(){}
    static List<Native950Production.Recipe> recipes(){
        List<Native950Production.Recipe> result=new ArrayList<>();
        for(int id:new int[]{28697,28699,28698}){
            Native950Production.Recipe r=Native950CraftingAssets.product("Craft pouch",id,Skills.SUMMONING,725,2,new Item[0]);
            if(r==null)throw new IllegalStateException("Changed pig pouch recipe: "+id);result.add(r);
        }
        return result;
    }
    static ObjectDefinitions definition(Player p,WorldObject o){
        if(p==null||o==null||!Native950CraftingAssets.pin("object",o.getId(),16,8))return null;
        int id=o.getId();
        if(id==PARENT){
            int state=p.getVarsManager().getBitValue(MACHINE_BIT);
            int[] forms=o.getDefinitions().transforms;
            if(forms==null||state<0||state>=forms.length)return null;id=forms[state];
        }
        if(id<84989||id>84997||!Native950CraftingAssets.pin("object",id,16,8))return null;
        return ObjectDefinitions.getObjectDefinitions(id);
    }
    static boolean matches(WorldObject o,int clicked,Player p){ObjectDefinitions d=definition(p,o);return d!=null&&(clicked==o.getId()||clicked==d.id);}
    static boolean accepts(Player p,WorldObject o,int option){ObjectDefinitions d=definition(p,o);return d!=null&&option==1&&"Craft pouch".equalsIgnoreCase(d.options[0]);}
    static boolean inReach(Player p,WorldObject o){ObjectDefinitions d=definition(p,o);return d!=null&&Native950Woodcutting.current(o)&&Native950Mining.inReach(p,new WorldObject(d.id,o.getType(),o.getRotation(),o.getX(),o.getY(),o.getPlane()));}
    static List<Native950ProductionMenu.Choice> choices(Player p,WorldObject o){
        if(!inReach(p,o))return Collections.emptyList();
        final int form=definition(p,o).id;
        final Native950Production.Recipe recipe=recipes().get((form-84989)%3);
        return Collections.singletonList(new Native950ProductionMenu.Choice(recipe.productName(),recipe,quantity->{
            if(quantity<1||quantity>10000||!inReach(p,o)||definition(p,o).id!=form)return;
            p.setNextFaceWorldTile(o);
            p.getActionManager().setAction(new Native950ProductionAction(recipe,quantity){
                @Override protected boolean environment(Player player){return inReach(player,o)&&definition(player,o).id==form;}
            });
        }));
    }
    static Native950ItemCatalog.Entry itemEntry(int id){
        if(id<28663||id>28665&&id<28697||id>28699)return null;
        return Native950CraftingAssets.entry(id,new String[5]);
    }
}
