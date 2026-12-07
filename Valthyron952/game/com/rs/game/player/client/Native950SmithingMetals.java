package com.rs.game.player.client;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Per-metal Smithing milestones from resources/native950/smithing-metals-950.tsv and the wiki heat/progress
 * formulas that use them. Pure data plus arithmetic: no cache reads, no player state, so it is unit testable.
 * Sources are cited in the TSV header (Heat "Levelling benefit", Smithing "Smelting speed"/"Double bar chance"
 * and the "+1 base progress per swing" table).
 */
public final class Native950SmithingMetals {
    /** One core metal family keyed by its bar item id. */
    public static final class Metal {
        public final String name;
        public final int bar,level,fasterProgress,plus50Heat,plus100Heat,fullHeat,heat33,heat66,smelt4,smelt3,doubleBar;
        Metal(String name,int[] v){
            this.name=name;bar=v[0];level=v[1];fasterProgress=v[2];plus50Heat=v[3];plus100Heat=v[4];
            fullHeat=v[5];heat33=v[6];heat66=v[7];smelt4=v[8];smelt3=v[9];doubleBar=v[10];
        }
    }
    /** Base progress a strike grants before the heat multiplier. */
    public static final int BASE_PROGRESS=10;
    /** Heat removed by every strike, independent of the item (Heat: "Each swing depletes the remaining heat by 10"). */
    public static final int HEAT_PER_STRIKE=10;
    /** Ticks between strikes (Smithing: "the anvil is struck every 2 ticks"). */
    public static final int STRIKE_TICKS=2;
    private static final Map<Integer,Metal> BY_BAR;
    private static final List<Metal> ORDER;
    private Native950SmithingMetals(){}
    static {
        Map<Integer,Metal> byBar=new LinkedHashMap<>();List<Metal> order=new ArrayList<>();
        try(BufferedReader in=new BufferedReader(new InputStreamReader(
                Native950SmithingMetals.class.getResourceAsStream("/native950/smithing-metals-950.tsv"),StandardCharsets.UTF_8))){
            String line;
            while((line=in.readLine())!=null){
                line=line.trim();
                if(line.isEmpty()||line.charAt(0)=='#')continue;
                String[] parts=line.split("\t");
                if(parts.length!=12)throw new IllegalStateException("Malformed950 smithing metal row: "+line);
                int[] values=new int[11];
                for(int i=0;i<11;i++)values[i]=Integer.parseInt(parts[i+1].trim());
                Metal metal=new Metal(parts[0].trim(),values);
                if(metal.bar<1||metal.level<1||metal.level>120)throw new IllegalStateException("Invalid950 smithing metal "+metal.name);
                if(byBar.put(metal.bar,metal)!=null)throw new IllegalStateException("Duplicate950 smithing metal bar "+metal.bar);
                order.add(metal);
            }
        }catch(IOException|NullPointerException missing){throw new ExceptionInInitializerError("Missing950 smithing metal table");}
        if(byBar.size()!=11)throw new ExceptionInInitializerError("Wrong950 smithing metal count "+byBar.size());
        BY_BAR=Collections.unmodifiableMap(byBar);ORDER=Collections.unmodifiableList(order);
    }
    public static Metal forBar(int bar){return BY_BAR.get(bar);}
    public static List<Metal> all(){return ORDER;}
    /** Smithing "Different metals gain +1 base progress per swing at certain levels". */
    public static int baseProgress(int bar,int smithingLevel){
        Metal metal=forBar(bar);
        return metal!=null&&smithingLevel>=metal.fasterProgress?BASE_PROGRESS+1:BASE_PROGRESS;
    }
    /** Heat "Heat cap": the material bonus of 0, 50 or 100 added on top of 300 + 3xSmithing + 3xFiremaking. */
    public static int materialBonus(int bar,int smithingLevel){
        Metal metal=forBar(bar);
        if(metal==null)return 0;
        if(metal.plus100Heat>0&&smithingLevel>=metal.plus100Heat)return 100;
        return metal.plus50Heat>0&&smithingLevel>=metal.plus50Heat?50:0;
    }
    /** Heat "Heat cap": 300 + 3 x Smithing + 3 x Firemaking, before the material bonus. */
    public static int unbonusedHeatCap(int smithingLevel,int firemakingLevel){
        return 300+3*Math.max(1,smithingLevel)+3*Math.max(1,firemakingLevel);
    }
    public static int maximumHeat(int bar,int smithingLevel,int firemakingLevel){
        return unbonusedHeatCap(smithingLevel,firemakingLevel)+materialBonus(bar,smithingLevel);
    }
    /** Heat "Initial heat": projects begun at an anvil start cold until the metal's creation-at-full-heat level. */
    public static boolean startsAtFullHeat(int bar,int smithingLevel){
        Metal metal=forBar(bar);
        return metal!=null&&smithingLevel>=metal.fullHeat;
    }
    /**
     * Progress a single strike grants. Multipliers are x2 / x1.6 / x1.3 / x1 and the transitions are thirds of the
     * <em>un-bonused</em> cap, so a +50/+100 material bonus keeps the same absolute switch points
     * (Smithing: "split into thirds of the unbonused heat"; Heat "Progress").
     */
    public static int progressPerStrike(int bar,int smithingLevel,int heat,int unbonusedCap){
        return progressPerStrike(bar,smithingLevel,heat,unbonusedCap,false);
    }
    /**
     * With {@code superheat} the low band strikes as medium and the medium band strikes as high
     * (RS3 wiki "Superheat Form": "makes smithing a low or medium heat item act as a medium or
     * high heat item"; its own table gives medium 15 -> 20 per strike, "Equivalent of high heat
     * smithing"). The high band and a cold item are unchanged - "No change" in the same table.
     */
    public static int progressPerStrike(int bar,int smithingLevel,int heat,int unbonusedCap,boolean superheat){
        return progressPerStrike(bar,smithingLevel,heat,unbonusedCap,superheat,0);
    }
    /**
     * SKILLS11: {@code extraBase} is added to the base before the heat multiplier (Smithing "Experience and progress
     * values": "BaseProgress(10 + 5 + 5 + 1 + 1) * HeatValue(2.0)" - the Smithing cape's reheat perk is +5 base progress).
     */
    public static int progressPerStrike(int bar,int smithingLevel,int heat,int unbonusedCap,boolean superheat,int extraBase){
        int base=baseProgress(bar,smithingLevel)+Math.max(0,extraBase),cap=Math.max(1,unbonusedCap);
        if(heat<=0)return base;
        if(heat*3>=cap*2)return base*2;
        if(heat*3>=cap)return superheat?base*2:base*16/10;
        return superheat?base*16/10:base*13/10;
    }
    /**
     * Heat "Heating": 50 + floor(Smithing/2 + Firemaking/2) heat per tick. This is exactly one sixth of the
     * un-bonused cap (300 + 3S + 3F), which is why a refill takes six ticks, and it gives the wiki's quoted
     * 160 per tick at 110/110.
     */
    public static int basicHeatPerTick(int smithingLevel,int firemakingLevel){
        return 50+(Math.max(1,smithingLevel)+Math.max(1,firemakingLevel))/2;
    }
    /**
     * Heat gained per tick while reheating at a forge. Smithing states a refill takes 6 ticks and then 4 and 2
     * at the metal's milestones, so the rate is the item's own cap spread over that many ticks; with no material
     * bonus that is identical to {@link #basicHeatPerTick}.
     */
    public static int heatPerTick(int bar,int smithingLevel,int firemakingLevel){
        int ticks=reheatTicks(bar,smithingLevel),cap=maximumHeat(bar,smithingLevel,firemakingLevel);
        return (cap+ticks-1)/ticks;
    }
    /** Smithing "Refilling from 0-100% heat takes 6 ticks ... decreases to 4 ticks and then 2 ticks". */
    public static int reheatTicks(int bar,int smithingLevel){
        Metal metal=forBar(bar);
        if(metal==null)return 6;
        if(smithingLevel>=metal.heat66)return 2;
        return smithingLevel>=metal.heat33?4:6;
    }
    /** Smithing "Smelting speed": 5 ticks at the base level, then 4 and 3 at the metal's milestones. */
    public static int smeltingTicks(int bar,int smithingLevel){
        Metal metal=forBar(bar);
        if(metal==null)return 5;
        if(smithingLevel>=metal.smelt3)return 3;
        return smithingLevel>=metal.smelt4?4:5;
    }
    /** Smithing "Double bar chance": the level at which a 10% chance of an extra bar (sent to the metal bank) unlocks. */
    public static int doubleBarLevel(int bar){
        Metal metal=forBar(bar);
        return metal==null?0:metal.doubleBar;
    }
}
