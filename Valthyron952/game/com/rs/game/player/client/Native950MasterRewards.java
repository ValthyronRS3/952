package com.rs.game.player.client;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.io.*;
import java.util.*;
import java.util.function.IntUnaryOperator;
/** Published master casket rewards. A casket has 6 rolls. Each roll enters the 42-slot rare table
 * at 100/1400. A casket with no rare raises the next casket, by 25, to a limit of 100/1325.
 * A rare in the casket returns the next one to 100/1400. Tier 4 luck is not applied. */
final class Native950MasterRewards {
    static final int DIRECT=32, RARE_SLOTS=42, ENTER=100, COMMON=22, BASE=1400, FLOOR=1325, STEP=25;
    static final int THREAD=41843, IMPETUS=41820, HAT=41995, STAFF=41885, TOKEN=41819, EFFIGY=18778;
    static final int SHADOW=33296, ICE=41887, BARROWS=33294, THIRD_DYE=33298, BLOOD=36274, SACK=33518, CAPE=33520;
    static final int[] ROUND={41910, 41912, 41914};
    static final int[] STYLISH={41916, 41918, 41920};
    static final int[] HALF={41922, 41924, 41926};
    static final int[] TRISKELION={28547, 28548, 28549};
    static final int[] MELEE={41861, 41863, 41865};
    static final int[] MAGE={41869, 41871, 41873};
    static final int[] RANGE={41877, 41879, 41881};
    static final int[] SECOND={41861, 41863, 41865, 41867, 41869, 41871, 41873, 41875, 41877, 41879, 41881, 41883};
    static final class Row {
        final char table; final int id, min, max, weight;
        Row(String[] p) { table=p[0].charAt(0); id=Integer.parseInt(p[1]); min=Integer.parseInt(p[2]); max=Integer.parseInt(p[3]); weight=Integer.parseInt(p[4]); }
    }
    static final List<Row> ROWS=new ArrayList<>();
    static final List<Row> DIRECTS=new ArrayList<>();
    static final Map<Integer,Integer> CAPS=new HashMap<>();
    static {
        try (BufferedReader r=new BufferedReader(new InputStreamReader(Native950MasterRewards.class.getResourceAsStream("/native950/clue-master-rewards-950.tsv"), "UTF-8"))) {
            String l;
            while ((l=r.readLine())!=null) {
                if (l.startsWith("#") || l.trim().isEmpty()) continue;
                Row row=new Row(l.split("\t"));
                if (row.id<1 || row.min<1 || row.max<row.min || row.max>500000 || row.weight<1) throw new IOException("Invalid master reward");
                ROWS.add(row);
                if (row.table=='U') DIRECTS.add(row);
                CAPS.put(row.id, Math.max(CAPS.getOrDefault(row.id, 0), row.max));
            }
        } catch (Exception e) { throw new ExceptionInInitializerError(e); }
    }
    static void verifyRows() {
        int u=0, c=0, z=0, k=0;
        for (Row r : ROWS) {
            if (!Native950MasterAssets.PINS.containsKey("item."+r.id)) throw new IllegalStateException("Unpinned master reward "+r.id);
            if (r.table=='U') { u++; if (r.weight!=1 || r.min!=1 || r.max!=1) throw new IllegalStateException("Master direct slot changed"); }
            else if (r.table=='C') c+=r.weight;
            else if (r.table=='Z') z++;
            else if (r.table=='K') k++;
            else throw new IllegalStateException("Unknown master table");
        }
        if (u!=DIRECT || DIRECTS.size()!=DIRECT || c!=COMMON || z!=37 || k!=1) throw new IllegalStateException("Master reward weights changed");
        for (int id : ROUND) pinned(id);
        for (int id : STYLISH) pinned(id);
        for (int id : HALF) pinned(id);
        for (int id : TRISKELION) pinned(id);
        for (int id : SECOND) pinned(id);
        for (int id : new int[]{THREAD, IMPETUS, HAT, STAFF, TOKEN, EFFIGY, SHADOW, ICE, BARROWS, THIRD_DYE, BLOOD, SACK, CAPE, 995}) pinned(id);
    }
    private static void pinned(int id) { if (!CAPS.containsKey(id)) throw new IllegalStateException("Missing master reward "+id); }
    static int denominator(int missed) { return Math.max(FLOOR, BASE-STEP*Math.max(0, Math.min(3, missed))); }
    static Row choose(int roll) {
        if (roll<0 || roll>=COMMON) throw new IllegalArgumentException("Master roll bound");
        for (Row r : ROWS) if (r.table=='C') { if (roll<r.weight) return r; roll-=r.weight; }
        throw new IllegalStateException("Master reward table hole");
    }
    static final class Roll { final Item[] items; final int missed; Roll(Item[] items, int missed) { this.items=items; this.missed=missed; } }
    static Roll roll(Player p, int missed, IntUnaryOperator random) {
        int denom=denominator(missed); boolean rare=false; List<Item> result=new ArrayList<>();
        for (int i=0; i<6; i++) {
            if (random.applyAsInt(denom)<ENTER) { rare=true; addRare(result, p, random); }
            else {
                Row row=choose(random.applyAsInt(COMMON));
                result.add(new Item(row.id, row.min));
            }
        }
        return new Roll(result.toArray(new Item[0]), rare ? 0 : Math.min(3, Math.max(0, missed)+1));
    }
    private static void addRare(List<Item> result, Player p, IntUnaryOperator random) {
        int slot=random.applyAsInt(RARE_SLOTS);
        if (slot<DIRECT) { result.add(new Item(DIRECTS.get(slot).id)); return; }
        switch (slot-DIRECT) {
            case 0: result.add(new Item(random.applyAsInt(2)==0 ? THREAD : IMPETUS)); break;
            case 1: result.add(new Item(ROUND[random.applyAsInt(ROUND.length)])); break;
            case 2: result.add(new Item(STYLISH[random.applyAsInt(STYLISH.length)])); break;
            case 3: result.add(new Item(HALF[random.applyAsInt(HALF.length)])); break;
            case 4: result.add(new Item(random.applyAsInt(180)==0 ? HAT : STAFF)); break;
            case 5: dyes(result, random); break;
            case 6: thirdAge(result, p, random); break;
            case 7: result.add(random.applyAsInt(90)==0 ? new Item(BLOOD) : new Item(995, 200000)); break;
            case 8: result.add(random.applyAsInt(5)==0 ? new Item(EFFIGY) : new Item(fragment(p))); break;
            case 9: secondAge(result, random); break;
            default: throw new IllegalStateException("Master rare slot");
        }
    }
    private static void dyes(List<Item> result, IntUnaryOperator random) {
        if (random.applyAsInt(28)==0) result.add(new Item(SHADOW));
        else if (random.applyAsInt(19)==0) result.add(new Item(ICE));
        else if (random.applyAsInt(14)==0) result.add(new Item(BARROWS));
        else result.add(new Item(TOKEN));
    }
    private static void thirdAge(List<Item> result, Player p, IntUnaryOperator random) {
        if (random.applyAsInt(85)==0) result.add(new Item(THIRD_DYE));
        else if (random.applyAsInt(60)==0) result.add(new Item(SACK));
        else if (random.applyAsInt(30)==0) result.add(new Item(CAPE));
        else result.add(new Item(fragment(p)));
    }
    private static int fragment(Player p) {
        for (int id : TRISKELION) if (Native950MasterClues.countOwned(p, id)==0) return id;
        return TRISKELION[0];
    }
    private static void secondAge(List<Item> result, IntUnaryOperator random) {
        int roll=random.applyAsInt(300);
        if (roll==0) result.add(new Item(MELEE[random.applyAsInt(MELEE.length)]));
        else if (roll==1) result.add(new Item(MAGE[random.applyAsInt(MAGE.length)]));
        else if (roll==2) result.add(new Item(RANGE[random.applyAsInt(RANGE.length)]));
        else if (roll==3) result.add(new Item(41867));
        else if (roll==4) result.add(new Item(41875));
        else if (roll==5) result.add(new Item(41883));
        else result.add(random.applyAsInt(300)<195 ? new Item(TOKEN) : new Item(995, 500000));
    }
    static boolean valid(Item i) { Integer cap=i==null?null:CAPS.get(i.getId()); return cap!=null && i.getAmount()>0 && i.getAmount()<=cap; }
    static boolean unique(int id) { for (Row row : ROWS) if ((row.table=='U' || row.table=='Z') && row.id==id) return true; return false; }
}
