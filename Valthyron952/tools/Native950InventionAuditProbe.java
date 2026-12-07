package com.rs.game.player.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cache.loaders.InventionDefinitions;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.util.*;

/** Fourth-pass audit probe: dumps every Invention (category 27) product, blueprint row, material row and
 *  compares the identity-matched disassembly table with the wiki formulae. Read-only. */
public class Native950InventionAuditProbe {
    static String matName(int idx){try{return InventionDefinitions.getMaterialName(idx);}catch(Exception e){return "?";}}
    static String bpName(int row){try{InventionDefinitions d=InventionDefinitions.getData(row);for(int c=0;c<16;c++){Object v=d.getDataInIndex(c);if(v instanceof String)return (String)v;}}catch(Exception e){}return "?";}
    static Object col(InventionDefinitions d,int i){try{return d.getDataInIndex(i);}catch(Exception e){return "!";}}
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        String mode=a.length>1?a[1]:"all";
        if(mode.equals("all")||mode.equals("products")){
            System.out.println("=== PRODUCTS with any requirement type 27 at 2640..2644 or XP skill 27 at 2696/2698/2700");
            int max=com.rs.utils.Utils.getItemDefinitionsSize();
            for(int id=0;id<max;id++){
                ItemDefinitions d;try{d=ItemDefinitions.getItemDefinitions(id);}catch(Exception e){continue;}
                if(d==null||!d.loaded||d.name==null||d.name.equals("null"))continue;
                boolean inv=false;for(int i=0;i<5;i++)if(d.getCSOpcode(2640+i,0)==27)inv=true;for(int i=0;i<3;i++)if(d.getCSOpcode(2696+i*2,0)==27)inv=true;
                if(!inv)continue;
                StringBuilder s=new StringBuilder();s.append("P ").append(id).append(" | ").append(d.name).append(" | req=");
                for(int i=0;i<5;i++){int t=d.getCSOpcode(2640+i,0);if(t==0)continue;int amt=d.getCSOpcode(2645+i,0);s.append(t).append(':').append(amt);if(t==63){int bi=InventionDefinitions.getBluePrintIndex(amt);s.append("(bp#").append(bi).append(' ').append(bpName(amt)).append(')');}s.append(' ');}
                s.append("| qty=").append(d.getCSOpcode(2653,1)).append(" | xp=");
                for(int i=0;i<3;i++){int t=d.getCSOpcode(2696+i*2,0);if(t==0)continue;s.append(t).append(':').append(d.getCSOpcode(2697+i*2,0)/10.0).append(' ');}
                s.append("| in=");
                for(int i=0;i<10;i++){int item=d.getCSOpcode(2655+i,0);if(item==0)continue;int amt=d.getCSOpcode(2665+i,0);if(item==36365){int mid=d.getCSOpcode(5456+i,-1);int mi=InventionDefinitions.getMaterialIndex(mid);s.append(amt).append("x[mat").append(mi).append(' ').append(matName(mi)).append("] ");}else s.append(amt).append('x').append(item).append('(').append(ItemDefinitions.getItemDefinitions(item).name).append(") ");}
                int struct=d.getCSOpcode(2675,0);if(struct!=0){s.append("| alt struct ").append(struct).append('=');RS3GeneralRequirementMap m=RS3GeneralRequirementMap.getMap(struct);for(int i=0;i<10;i++){int item=m.getIntValue(2655+i),amt=m.getIntValue(2665+i);if(item>0)s.append(amt).append('x').append(item).append('(').append(ItemDefinitions.getItemDefinitions(item).name).append(") ");}}
                for(int p:new int[]{2650,2651,2652})if(d.getCSOpcode(p,0)!=0)s.append("| tool").append(p).append('=').append(d.getCSOpcode(p,0));
                if(d.getCSOpcode(5551,0)!=0)s.append("| 5551=").append(d.getCSOpcode(5551,0));
                if(d.getCSOpcode(750,0)!=0)s.append("| tier750=").append(d.getCSOpcode(750,0));
                s.append("| stack=").append(d.isStackable()).append(" wear=").append(d.isWearItem()).append(" cat=").append(d.itemCategory);
                System.out.println(s);
            }
        }
        if(mode.equals("all")||mode.equals("blueprints")){
            System.out.println("=== BLUEPRINTS enum 10743");
            ClientScriptMap bp=ClientScriptMap.getMap(10743);
            for(int i=0;i<bp.getSize();i++){int dataId=bp.getIntValue(i);InventionDefinitions d=InventionDefinitions.getData(dataId);StringBuilder s=new StringBuilder();s.append("B ").append(i).append(" row=").append(dataId).append(" | ");
                for(int c=0;c<16;c++){Object v=col(d,c);if(v!=null)s.append('c').append(c).append('=').append(v).append(' ');}System.out.println(s);}
            System.out.println("=== ENUM 11269 (augmented products)");
            ClientScriptMap au=ClientScriptMap.getMap(11269);StringBuilder s=new StringBuilder();for(Object v:au.getValues().values()){int id=(Integer)v;s.append(id).append('(').append(ItemDefinitions.getItemDefinitions(id).name).append(") ");}System.out.println(s);
            System.out.println("=== ENUM 10744 size="+ClientScriptMap.getMap(10744).getSize());
        }
        if(mode.equals("all")||mode.equals("materials")){
            System.out.println("=== MATERIALS enum 10742");
            ClientScriptMap mat=ClientScriptMap.getMap(10742);
            for(int i=0;i<mat.getSize();i++){int dataId=mat.getIntValue(i);InventionDefinitions d=InventionDefinitions.getData(dataId);StringBuilder s=new StringBuilder();s.append("M ").append(i).append(" row=").append(dataId).append(" | ");
                for(int c=0;c<16;c++){Object v=col(d,c);if(v!=null)s.append('c').append(c).append('=').append(v).append(' ');}System.out.println(s);}
        }
        if(mode.equals("all")||mode.equals("table")){
            System.out.println("=== DISASSEMBLY TABLE vs wiki formulae");
            JsonArray rows=new JsonParser().parse(new InputStreamReader(Native950InventionAuditProbe.class.getResourceAsStream("/native950/invention-disassembly-950.json"),StandardCharsets.UTF_8)).getAsJsonArray();
            int total=0,junkOk=0,xpOk=0,xpGoodOk=0,xpNeither=0,xpZero=0,ammo=0;Map<String,Integer> catCount=new TreeMap<>();List<String> mism=new ArrayList<>();
            int[] samples={1511,1513,1517,1519,1127,1079,841,839,1163,1201,4587,892,9144,1631,1359,1275,1187,1725,1704,2357,229,565,4151,3140,1515,1521,1305,1249,1113,1093,1147,1185,3105,1215,1712,1615,10033,995,1615,9142,7937,11732,4153,29985,1153,1157};
            Set<Integer> sampleSet=new HashSet<>();for(int s:samples)sampleSet.add(s);
            for(JsonElement e:rows){JsonObject o=e.getAsJsonObject();int id=o.get("itemId").getAsInt();JsonObject d=o.getAsJsonObject("data");double junk=d.get("junkChance").getAsDouble(),xp=d.get("xp").getAsDouble();int count=d.get("materialCount").getAsInt(),req=d.get("requiredQuantity").getAsInt();total++;
                double lvl=(100-junk)/1.1;long L=Math.round(lvl);boolean junkLinear=Math.abs(100-1.1*L-junk)<0.051;if(junkLinear)junkOk++;
                double fx1=Math.max(Math.floor(0.03*L*1*100)/100.0,0.1),fx10=Math.max(Math.floor(0.03*L*10*100)/100.0,0.1);
                boolean okNormal=Math.abs(fx1-xp)<0.011,okGood=Math.abs(fx10-xp)<0.011;if(okNormal)xpOk++;else if(okGood)xpGoodOk++;else xpNeither++;if(xp==0)xpZero++;
                StringBuilder comps=new StringBuilder();for(JsonElement c:d.getAsJsonArray("components")){JsonObject co=c.getAsJsonObject();comps.append(co.get("name").getAsString()).append('@').append(co.get("chance").getAsDouble()).append('x').append(co.get("amount").getAsInt()).append(',');}
                catCount.merge(comps.toString(),1,Integer::sum);
                if(sampleSet.contains(id))System.out.println("S "+id+" "+o.get("name").getAsString()+" | req="+req+" count="+count+" junk="+junk+" xp="+xp+" | impliedL="+String.format("%.2f",lvl)+" | "+comps);
                if(!okNormal&&!okGood&&mism.size()<40)mism.add(id+" "+o.get("name").getAsString()+" junk="+junk+" xp="+xp+" L~"+String.format("%.2f",lvl));
            }
            System.out.println("rows="+total+" junkLinearMatch="+junkOk+" xpMatchesNormal="+xpOk+" xpMatchesGood="+xpGoodOk+" xpNeither="+xpNeither+" xpZero="+xpZero+" distinctComponentLists="+catCount.size());
            for(String m:mism)System.out.println("X "+m);
            System.out.println("=== component-list categories (count, list)");
            List<Map.Entry<String,Integer>> cats=new ArrayList<>(catCount.entrySet());cats.sort((x,y)->y.getValue()-x.getValue());
            for(Map.Entry<String,Integer> c:cats)System.out.println("C "+c.getValue()+" "+c.getKey());
        }
        if(mode.equals("all")||mode.equals("items")){
            System.out.println("=== ITEM PARAMS of interest");
            int[] ids={36725,36730,38872,36719,36720,36721,36722,36723,36724,36726,36728,36961,41079,36388,39659,36389,36390,41073,36367,36953,39649,39653,58896,58902,31612,36090,36376,36380,36384,37399,36391,37401,36794,37409,37407,37400,37408,37410,41089,41090,41091,41092,58899,58905,36795,36392,41078,41076,41086,41082,41088,41083,41087,39822,41074,41081,41093,50457,44577,50177,50179,50181,43045,36836,36837,1373,1359,1275,1305,4151,11732,29985,6739,15259,25181,36365,36386,36387,36004,35999,35998,36000,36001,36002};
            for(int id:ids){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);StringBuilder s=new StringBuilder();s.append("I ").append(id).append(" | ").append(d.name).append(" | stack=").append(d.isStackable()).append(" wear=").append(d.isWearItem()).append(" cat=").append(d.itemCategory).append(" | ops=").append(Arrays.toString(d.inventoryOptions)).append(" | ");
                if(d.clientScriptData!=null){List<Integer> keys=new ArrayList<>();for(Object k:d.clientScriptData.keySet())keys.add((Integer)k);Collections.sort(keys);for(int k:keys)s.append(k).append('=').append(d.clientScriptData.get(k)).append(' ');}
                System.out.println(s);}
            System.out.println("=== OBJECTS");
            for(int id:new int[]{100873,100874,100875,100876,105544,125056,125057,133383,133384}){ObjectDefinitions o=ObjectDefinitions.getObjectDefinitions(id);System.out.println("O "+id+" "+o.name+" ops="+Arrays.toString(o.options)+" transforms="+(o.transforms==null?"-":Arrays.toString(o.transforms)));}
        }
        if(mode.equals("all")||mode.equals("dbrows")){
            System.out.println("=== DB rows index2 group41 scan (first 700) naming rows with a string col1");
            for(int r=0;r<700;r++){byte[] b=Cache.STORE.getIndexes()[2].getFile(41,r);if(b==null)continue;InventionDefinitions d=InventionDefinitions.getData(r);Object n=col(d,1);if(!(n instanceof String))continue;StringBuilder s=new StringBuilder();s.append("R ").append(r).append(" | ");for(int c=0;c<16;c++){Object v=col(d,c);if(v!=null)s.append('c').append(c).append('=').append(v).append(' ');}System.out.println(s);}
        }
    }
}
