package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.*;

/** Gameplay consumers of the cache's Item Drops and Chat & Social settings. */
public final class Native950DropSocialSettings {
    public static final int MULTIPLE=41545,SINGLE=44944,AREA=41546,VALUE_FILTER=41548,VALUE=41549;
    public static final int INVITATIONS=41710,ASSISTANCE=41709,TELE_OTHER=41706,LUNAR=41707,SEREN=41708,BOOSTS=41711,MISC=41712;
    private static final int[] VALUES={0,1000,5000,10000,25000,50000,75000,100000}; // enum374
    private static final int[] BEAM_STYLES={41698,41699,41700,41701,41702,41703,41704,6805,49585,19434,41547,52278,382,52564,52565};
    private static Object materialStore;
    private static final Map<Integer,Set<Integer>> MATERIALS=new HashMap<>();
    private Native950DropSocialSettings(){}
    public static Integer defaultValue(int struct){
        if(struct==MULTIPLE||struct==AREA||struct==41698)return 1;
        if(struct==41696)return 10000;
        if(struct==41749)return 100000;
        if(struct==41750)return 30000;
        return null;
    }
    /** Old saves' single Accept Aid flag remains authoritative until the individual category is edited. */
    public static Integer current(Player p,int struct){
        if(struct==TELE_OTHER||struct==LUNAR||struct==SEREN||struct==BOOSTS||struct==MISC)
            return p!=null&&p.isAcceptingAid()?0:2;
        return null;
    }
    public static boolean enabled(Player p,int struct){
        int inverted=(struct>=41756&&struct<=41765)||struct==4947?1:0;
        return Native950GameSettings.get(p,struct)!=inverted;
    }
    public static boolean validate(Player p,int struct,int value){
        if(struct==AREA||struct>=41548&&struct<=41559||struct==SINGLE){
            if(!enabled(p,MULTIPLE)){p.sendMessage("Enable multiple-item looting before changing its other settings.");return false;}
        }
        int owned=beamOwnership(struct);
        if(value!=0&&owned>0&&p.getVarsManager().getBitValue(owned)==0){p.sendMessage("You have not unlocked that loot-beam style.");return false;}
        return true;
    }
    /** CS2408 ownership differs from CS2407 selection: selecting a style never grants it. */
    private static int beamOwnership(int struct){switch(struct){
        case 41699:return 26407;case 41700:return 33484;case 41701:return 34902;case 41702:return 22915;
        case 41703:return 28241;case 41704:return 34846;case 6805:return 43543;case 49585:return 55193;
        case 19434:return 56870;case 41547:return 59859;case 52278:return 59860;case 382:return 44614;
        case 52564:return 60331;case 52565:return 60332;default:return -1;}}
    public static void changed(Player p,int struct,int oldValue,int newValue){
        if(struct==MULTIPLE||struct==SINGLE||struct==AREA)Native950AreaLoot.settingsChanged(p);
        if(struct==41696&&p.getLootBeamManager()!=null)p.getLootBeamManager().setLootBeamMinimumValue(newValue);
    }
    /** Cache DB31 row1318 slot15378 / struct41697: one saved transaction, ownership untouched. */
    public static boolean turnOffBeams(Player p){return Native950GameSettings.setAll(p,BEAM_STYLES,0);}
    /** Recipient-owned friends/clan permission; an incoming player's friend list grants no authority. */
    public static boolean accepts(Player recipient,Player sender,int kind){
        if(recipient==null||sender==null)return false;
        if(recipient==sender)return true;
        int mode=Native950GameSettings.get(recipient,kind);
        return mode==0||mode==1&&Native950Social.friendOrClan(recipient,sender);
    }
    /** Only randomly awarded sealed scrolls are suppressed; opening or guaranteed rewards are unaffected. */
    public static boolean receivesClue(Player p,int item){
        return item<42006||item>42010||enabled(p,41756+item-42006);
    }
    public static boolean customLoot(Player p,FloorItem floor){
        if(p==null||floor==null)return false;
        ItemDefinitions d=Native950CacheItems.definition(floor.getId());if(d==null)return false;
        if(d.certTemplateId>=0&&d.certId>=0)d=Native950CacheItems.definition(d.certId);
        if(d==null)return false;
        if(enabled(p,VALUE_FILTER)){
            int index=Native950GameSettings.get(p,VALUE);
            if(index>=0&&index<VALUES.length&&Native950AreaLoot.value(floor)>=VALUES[index])return true;
        }
        if(enabled(p,41550)&&d.equipSlot>=0&&d.equipSlot!=Equipment.SLOT_ARROWS)return true;
        if(enabled(p,41551)&&d.equipSlot==Equipment.SLOT_ARROWS)return true;
        if(enabled(p,41552)&&(option(d,"Eat")||option(d,"Drink")))return true;
        if(enabled(p,41554)&&d.itemCategory==149)return true; // actual rune category, cache probe
        if(enabled(p,41555)&&parameter(d,238)>0)return true; // offered/buried remains' XP
        if(enabled(p,41557)&&(parameter(d,770)==Skills.FARMING||parameter(d,2195)==33))return true;
        if(enabled(p,41558)&&(parameter(d,2195)==13||material(d.id,Skills.HERBLORE)))return true;
        if(enabled(p,41559)&&material(d.id,Skills.CRAFTING))return true;
        if(enabled(p,41553)&&material(d.id,Skills.CONSTRUCTION))return true;
        return enabled(p,41556)&&(parameter(d,2195)==25||material(d.id,Skills.SMITHING));
    }
    private static int parameter(ItemDefinitions d,int key){Object v=d.clientScriptData==null?null:d.clientScriptData.get(key);return v instanceof Integer?(Integer)v:0;}
    private static boolean option(ItemDefinitions d,String text){if(d.inventoryOptions!=null)for(String value:d.inventoryOptions)if(text.equalsIgnoreCase(value))return true;return false;}
    private static synchronized boolean material(int item,int skill){
        if(materialStore!=com.rs.cache.Cache.STORE){MATERIALS.clear();
            List<Native950Production.Recipe> recipes=new ArrayList<>(Native950Production.recipes());recipes.addAll(Native950Crafting.recipes());
            for(Native950Production.Recipe recipe:recipes){Set<Integer> inputs=MATERIALS.computeIfAbsent(recipe.skill,k->new HashSet<>());for(Item input:recipe.consumed())if(input.getId()!=995)inputs.add(input.getId());}
            materialStore=com.rs.cache.Cache.STORE;
        }
        Set<Integer> inputs=MATERIALS.get(skill);return inputs!=null&&inputs.contains(item);
    }
    /** A setting destroys only an empty by-product, never an ingredient or remaining dose/portion. */
    public static boolean discard(Player p,int setting,int item){
        if(setting<0||!enabled(p,setting))return false;
        switch(setting){
            case 41560:return item==1923||item==1925||item==1931||item==1980;
            case 41562:return item==1923;
            case 41564:return item==2313;
            case 41566:return item==1919||item==2026;
            case 41563:case 41561:case 41565:return item==229;
            case 41567:return item==5350;
            case 41568:case 39206:return item==1925;
            default:return false;
        }
    }
    public static long itemValue(Item item){if(item==null)return 0;int id=item.getId();ItemDefinitions d=Native950CacheItems.definition(id);if(d!=null&&d.certTemplateId>=0&&d.certId>=0)id=d.certId;return (long)(id==995?1:Math.max(0,Native950GrandExchangeCatalog.guidePrice(id)))*item.getAmount();}
    public static Item[] productionOutputs(Player p,int skill,Item[] inputs,Item[] outputs){
        int setting=skill==Skills.COOKING?41560:skill==Skills.HERBLORE?41561:-1;
        boolean sand=false;for(Item item:inputs)if(item.getId()==1783)sand=true;
        List<Item> kept=new ArrayList<>();for(Item item:outputs)
            if(!discard(p,setting,item.getId())&&!(sand&&discard(p,39206,item.getId())))kept.add(item);
        return kept.toArray(new Item[0]);
    }
}
