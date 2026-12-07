package com.rs.game.player.client;

import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

/** Current red/crystal sandstone mining, including the four real cache morph-parent locs. */
public final class Native950MiningSandstone {
    private static final Native950MiningData.Rock SOPHANEM=variant("red_sandstone",600);
    private static final Native950MiningData.Rock MEILYR=variant("crystal_sandstone",700);
    static java.util.function.IntSupplier rolls = () -> java.util.concurrent.ThreadLocalRandom.current().nextInt(100);
    private Native950MiningSandstone(){ }
    private static Native950MiningData.Rock variant(String key,int durability){
        Native950MiningData.Rock base=Native950MiningData.rockByKey(key);
        return new Native950MiningData.Rock(new String[]{key,base.cacheNames[0],"81",Integer.toString(durability),"180","0.50",
                "N",Integer.toString(base.outputItem),"1","-","-","-","-","-","-","-","-","-","-","N","N"});
    }
    static boolean known(int id){return id==113011||id==113012||id==113013||id==113014||id==67969||id==67973||id==112696;}
    static int child(int id){
        switch(id){case 113011:return 67969;case 113012:return 67973;case 113013:case 113014:return 112696;default:return id;}
    }
    /** Retain the real scene parent when the client clicks its verified visible sandstone child. */
    static boolean matches(WorldObject object,int clicked){
        if(object==null||object.getId()<113011||object.getId()>113014||clicked!=child(object.getId())||row(object)==null)return false;
        int[] forms=object.getDefinitions().transforms;
        if(forms!=null)for(int id:forms)if(id==clicked)return true;
        return false;
    }
    static Native950MiningData.Rock row(WorldObject object){
        if(object==null||!known(object.getId())||!Native950Scenery.isHarvestableShape(object)
                ||!Native950MiningData.verifiedObject(object.getId())||!Native950MiningData.verifiedObject(child(object.getId())))return null;
        ObjectDefinitions parent=object.getDefinitions(),visible=ObjectDefinitions.getObjectDefinitions(child(object.getId()));
        if(parent.sizeX!=4||parent.sizeY!=3||visible.sizeX!=4||visible.sizeY!=3)return null;
        switch(object.getId()){
            case 113012:case 67973:return SOPHANEM;
            case 113014:return MEILYR;
            case 113013:case 112696:return Native950MiningData.rockByKey("crystal_sandstone");
            default:return Native950MiningData.rockByKey("red_sandstone");
        }
    }
    static String[] options(WorldObject object){return ObjectDefinitions.getObjectDefinitions(child(object.getId())).options;}
    public static boolean canMine(Player p,WorldObject object){
        if(object==null||!known(object.getId()))return true;
        if(object.getId()==113012||object.getId()==67973){
            // The existing diary system cannot yet represent elite Desert completion; do not silently waive it.
            if(!Native950AgilitySkills11P2.eliteDesertAchievements(p)){
                p.sendMessage("You need to complete the elite Desert achievements to mine this sandstone.");return false;
            }
        }
        boolean crystal=object.getId()==113013||object.getId()==113014||object.getId()==112696;
        if(crystal&&Native950QuestRegistry.implemented(204)&&Native950QuestRegistry.status(p,204)!=2){
            p.sendMessage("You need to complete Plague's End to mine crystal-flecked sandstone.");return false;
        }
        if(object.getId()==113014&&p.getSkills().getLevel(Skills.DUNGEONEERING)<115){
            p.sendMessage("You need a Dungeoneering level of 115 to use the Edimmu resource dungeon mine.");return false;
        }
        return true;
    }
    public static boolean sandstone(int ore){return ore==23194||ore==32847;}
    /** Each charged successful bonus is one insignia activation; a failed roll spends nothing. */
    public static boolean bonus(Player p,int ore){return sandstone(ore)&&bonus(p,ore,rolls.getAsInt());}
    public static boolean bonus(Player p,int ore,int sample){
        return sandstone(ore)&&sample>=0&&sample<100&&sample<Native950CollectorsInsignia.sandstonePercent(p);
    }
}
