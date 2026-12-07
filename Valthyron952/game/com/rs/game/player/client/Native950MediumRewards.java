package com.rs.game.player.client;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.io.*;
import java.util.*;
import java.util.function.IntUnaryOperator;
/** Published medium casket rewards. The unique branch is exactly 1/14. Strength amulet (t) is a
 * separate 1/290 roll, and a sealed master clue is a separate 1/30. Unpublished furniture-plan
 * and golden-compass rates are omitted. */
final class Native950MediumRewards {
    static final int UNIQUE=2130, COMMON=1738, SHARED=1920, AMULET=10364, MASTER=42010;
    static final class Row {
        final char table; final int id, min, max, weight;
        Row(String[] p) { table=p[0].charAt(0); id=Integer.parseInt(p[1]); min=Integer.parseInt(p[2]); max=Integer.parseInt(p[3]); weight=Integer.parseInt(p[4]); }
    }
    static final List<Row> ROWS=new ArrayList<>();
    static final Map<Integer,Integer> CAPS=new HashMap<>();
    static {
        try (BufferedReader r=new BufferedReader(new InputStreamReader(Native950MediumRewards.class.getResourceAsStream("/native950/clue-medium-rewards-950.tsv"), "UTF-8"))) {
            String l;
            while ((l=r.readLine())!=null) {
                if (l.startsWith("#") || l.trim().isEmpty()) continue;
                Row row=new Row(l.split("\t"));
                if (row.id<1 || row.min<1 || row.max<row.min || row.max>10000 || row.weight<1) throw new IOException("Invalid medium reward");
                ROWS.add(row);
                CAPS.put(row.id, Math.max(CAPS.getOrDefault(row.id, 0), row.max));
            }
            CAPS.put(MASTER, 1);
        } catch (Exception e) { throw new ExceptionInInitializerError(e); }
    }
    static void verifyRows() {
        int u=0, c=0, s=0, a=0;
        for (Row r : ROWS) {
            if (!Native950MediumAssets.PINS.containsKey("item."+r.id)) throw new IllegalStateException("Unpinned medium reward "+r.id);
            if (r.table=='U') u+=r.weight;
            else if (r.table=='C') c+=r.weight;
            else if (r.table=='S') s+=r.weight;
            else if (r.table=='A') a++;
            else throw new IllegalStateException("Unknown medium table");
        }
        if (u!=UNIQUE || c!=COMMON || s!=SHARED || a!=1) throw new IllegalStateException("Medium reward weights changed");
    }
    static Row choose(char table, int roll) {
        int total=table=='U'?UNIQUE:table=='C'?COMMON:SHARED;
        if (roll<0 || roll>=total) throw new IllegalArgumentException("Medium roll bound");
        for (Row r : ROWS) if (r.table==table) { if (roll<r.weight) return r; roll-=r.weight; }
        throw new IllegalStateException("Medium reward table hole");
    }
    static Item[] roll(Player p, IntUnaryOperator random) {
        int n=Native950LeagueRelics.clueRewardRolls(p,3+random.applyAsInt(3));
        boolean unique=false;
        List<Item> result=new ArrayList<>();
        long biscuits=Native950MediumClues.countOwned(p, 19467);
        for (int i=0; i<n; i++) {
            char table;
            if (random.applyAsInt(14)==0) { table='U'; unique=true; }
            else table=i==n-1 && !unique ? 'S' : 'C';
            Row row=choose(table, random.applyAsInt(table=='U'?UNIQUE:table=='C'?COMMON:SHARED));
            int amount=row.min+(row.max>row.min ? random.applyAsInt(row.max-row.min+1) : 0);
            if (row.id==19467) {
                int keep=(int) Math.min(amount, Math.max(0, 200-biscuits));
                if (keep>0) result.add(new Item(19467, keep));
                if (keep<amount) result.add(new Item(10476, amount-keep));
                biscuits+=keep;
            } else result.add(new Item(row.id, amount));
        }
        if (random.applyAsInt(290)==0) result.add(new Item(AMULET));
        if (random.applyAsInt(30)==0) result.add(new Item(MASTER));
        return result.toArray(new Item[0]);
    }
    static boolean valid(Item i) { Integer cap=i==null?null:CAPS.get(i.getId()); return cap!=null && i.getAmount()>0 && i.getAmount()<=cap; }
    static boolean unique(int id) { for (Row row : ROWS) if ((row.table=='U' || row.table=='A') && row.id==id) return true; return false; }
}
