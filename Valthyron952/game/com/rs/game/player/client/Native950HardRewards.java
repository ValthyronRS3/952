package com.rs.game.player.client;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.io.*;
import java.util.*;
import java.util.function.IntUnaryOperator;
/** Published hard casket rewards. Each reward spot enters the 96-slot rare table at 12/193,
 * which is 1/1544 for every direct slot. The six remaining slots are the published subtables.
 * A casket has 4 to 6 spots. If none of them was rare, the last spot is the any-level table.
 * A sealed master clue is a separate 1/15. */
final class Native950HardRewards {
    static final int DIRECT=90, RARE_SLOTS=96, ENTER=12, ENTER_OF=193, COMMON=19, SHARED=1800, MASTER=42010, EFFIGY=18778;
    static final int[] ANIMAL={19272, 19275, 19278};
    static final int[] DRAGON={19281, 19284, 19287};
    static final int[] GILDED={3481, 3483, 3485, 3486, 3488};
    static final int[] THIRD={10330, 10332, 10334, 10336, 10338, 10340, 10342, 10344, 10346, 10348, 10350, 10352};
    static final class Row {
        final char table; final int id, min, max, weight;
        Row(String[] p) { table=p[0].charAt(0); id=Integer.parseInt(p[1]); min=Integer.parseInt(p[2]); max=Integer.parseInt(p[3]); weight=Integer.parseInt(p[4]); }
    }
    static final List<Row> ROWS=new ArrayList<>();
    static final List<Row> DIRECTS=new ArrayList<>();
    static final Map<Integer,Integer> CAPS=new HashMap<>();
    static {
        try (BufferedReader r=new BufferedReader(new InputStreamReader(Native950HardRewards.class.getResourceAsStream("/native950/clue-hard-rewards-950.tsv"), "UTF-8"))) {
            String l;
            while ((l=r.readLine())!=null) {
                if (l.startsWith("#") || l.trim().isEmpty()) continue;
                Row row=new Row(l.split("\t"));
                if (row.id<1 || row.min<1 || row.max<row.min || row.max>50000 || row.weight<1) throw new IOException("Invalid hard reward");
                ROWS.add(row);
                if (row.table=='U') DIRECTS.add(row);
                CAPS.put(row.id, Math.max(CAPS.getOrDefault(row.id, 0), row.max));
            }
            CAPS.put(MASTER, 1);
        } catch (Exception e) { throw new ExceptionInInitializerError(e); }
    }
    static void verifyRows() {
        int u=0, c=0, s=0, z=0, p=0, m=0;
        for (Row r : ROWS) {
            if (!Native950HardAssets.PINS.containsKey("item."+r.id)) throw new IllegalStateException("Unpinned hard reward "+r.id);
            if (r.table=='U') { u++; if (r.weight!=1 || r.min!=1 || r.max!=1) throw new IllegalStateException("Hard direct slot changed"); }
            else if (r.table=='C') c+=r.weight;
            else if (r.table=='S') s+=r.weight;
            else if (r.table=='Z') z++;
            else if (r.table=='P') p++;
            else if (r.table=='M') m++;
            else throw new IllegalStateException("Unknown hard table");
        }
        if (u!=DIRECT || DIRECTS.size()!=DIRECT || c!=COMMON || s!=SHARED || z!=29 || p!=6 || m!=1)
            throw new IllegalStateException("Hard reward weights changed");
        for (int id : ANIMAL) pinned(id);
        for (int id : DRAGON) pinned(id);
        for (int id : GILDED) pinned(id);
        for (int id : THIRD) pinned(id);
        for (int id : new int[]{33518, 33516, 33520, 33296, 33294, EFFIGY, 3017, 3025, 2453, 2437, 2441, 2443, 995, MASTER}) pinned(id);
    }
    private static void pinned(int id) { if (!CAPS.containsKey(id)) throw new IllegalStateException("Missing hard reward "+id); }
    static Row choose(char table, int roll) {
        int total=table=='C'?COMMON:SHARED;
        if (roll<0 || roll>=total) throw new IllegalArgumentException("Hard roll bound");
        for (Row r : ROWS) if (r.table==table) { if (roll<r.weight) return r; roll-=r.weight; }
        throw new IllegalStateException("Hard reward table hole");
    }
    static Item[] roll(Player p, IntUnaryOperator random) {
        int n=Native950LeagueRelics.clueRewardRolls(p,4+random.applyAsInt(3));
        boolean unique=false;
        List<Item> result=new ArrayList<>();
        for (int i=0; i<n; i++) {
            if (random.applyAsInt(ENTER_OF)<ENTER) { unique=true; addRare(result, p, random); }
            else {
                boolean shared=i==n-1 && !unique;
                Row row=choose(shared ? 'S' : 'C', random.applyAsInt(shared ? SHARED : COMMON));
                int amount=row.min+(row.max>row.min ? random.applyAsInt(row.max-row.min+1) : 0);
                result.add(new Item(row.id, amount));
            }
        }
        if (random.applyAsInt(15)==0) result.add(new Item(MASTER));
        return result.toArray(new Item[0]);
    }
    private static void addRare(List<Item> result, Player p, IntUnaryOperator random) {
        int slot=random.applyAsInt(RARE_SLOTS);
        if (slot<DIRECT) { result.add(new Item(DIRECTS.get(slot).id)); return; }
        switch (slot-DIRECT) {
            case 0: result.add(new Item(ANIMAL[random.applyAsInt(ANIMAL.length)])); break;
            case 1: result.add(new Item(DRAGON[random.applyAsInt(DRAGON.length)])); break;
            case 2:
                if (random.applyAsInt(30)==0) result.add(new Item(33518));
                else if (random.applyAsInt(120)==0) result.add(new Item(33516));
                else result.add(new Item(995, 25000));
                break;
            case 3: result.add(random.applyAsInt(15)==0 ? new Item(33520) : new Item(995, 10000)); break;
            case 4:
                if (random.applyAsInt(10)==0) result.add(new Item(33296));
                else if (random.applyAsInt(5)==0) result.add(new Item(33294));
                else result.add(new Item(995, 20000));
                break;
            default: mega(result, p, random); break;
        }
    }
    private static void mega(List<Item> result, Player p, IntUnaryOperator random) {
        int roll=random.applyAsInt(11);
        if (roll<GILDED.length) result.add(new Item(GILDED[roll]));
        else if (roll==5) result.add(new Item(3017, 15));
        else if (roll==6) result.add(new Item(3025, 15));
        else if (roll==7) result.add(new Item(2453, 15));
        else if (roll==8) { result.add(new Item(2437, 5)); result.add(new Item(2441, 5)); result.add(new Item(2443, 5)); }
        else if (roll==9) result.add(Native950HardClues.countOwned(p, EFFIGY)>=5 ? new Item(995, 2500) : new Item(EFFIGY));
        else result.add(new Item(THIRD[random.applyAsInt(THIRD.length)]));
    }
    static boolean valid(Item i) { Integer cap=i==null?null:CAPS.get(i.getId()); return cap!=null && i.getAmount()>0 && i.getAmount()<=cap; }
    static boolean unique(int id) { for (Row row : ROWS) if ((row.table=='U' || row.table=='Z') && row.id==id) return true; return false; }
}
