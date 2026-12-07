package com.rs.game.player.client;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.io.*;
import java.util.*;
import java.util.function.IntUnaryOperator;
/** Published elite casket rewards. Each reward spot enters the 56-slot rare table at 2/27,
 * which is 1/756 for every direct slot. The seven remaining slots are the published subtables.
 * That chain is the exact shadow, ice, Third Age and blood dye rate. A casket has 4 to 6 spots.
 * If none of them was rare, the last spot is the any-level table. A sealed master clue is a separate 1/5. */
final class Native950EliteRewards {
    static final int DIRECT=49, RARE_SLOTS=56, ENTER=2, ENTER_OF=27, COMMON=24, SHARED=1800, MASTER=42010, EFFIGY=18778, STAR=29923;
    static final int SHADOW=33296, ICE=41887, BARROWS=33294, TOKEN=41818, THIRD_DYE=33298, BLOOD=36274;
    static final int SACK=33518, CAPE=33520, CANE=41889;
    static final int[] MASKS={19290, 19293, 19296, 19299, 19302, 19305};
    static final int[] TRISKELION={28547, 28548, 28549};
    static final int[] DRUIDIC={19308, 19311, 19314, 19317, 19320};
    static final int[] BOWS={19143, 19146, 19149};
    static final class Row {
        final char table; final int id, min, max, weight;
        Row(String[] p) { table=p[0].charAt(0); id=Integer.parseInt(p[1]); min=Integer.parseInt(p[2]); max=Integer.parseInt(p[3]); weight=Integer.parseInt(p[4]); }
    }
    static final List<Row> ROWS=new ArrayList<>();
    static final List<Row> DIRECTS=new ArrayList<>();
    static final Map<Integer,Integer> CAPS=new HashMap<>();
    static {
        try (BufferedReader r=new BufferedReader(new InputStreamReader(Native950EliteRewards.class.getResourceAsStream("/native950/clue-elite-rewards-950.tsv"), "UTF-8"))) {
            String l;
            while ((l=r.readLine())!=null) {
                if (l.startsWith("#") || l.trim().isEmpty()) continue;
                Row row=new Row(l.split("\t"));
                if (row.id<1 || row.min<1 || row.max<row.min || row.max>100000 || row.weight<1) throw new IOException("Invalid elite reward");
                ROWS.add(row);
                if (row.table=='U') DIRECTS.add(row);
                CAPS.put(row.id, Math.max(CAPS.getOrDefault(row.id, 0), row.max));
            }
            CAPS.put(MASTER, 1);
        } catch (Exception e) { throw new ExceptionInInitializerError(e); }
    }
    static void verifyRows() {
        int u=0, c=0, s=0, z=0, k=0, m=0;
        for (Row r : ROWS) {
            if (!Native950EliteAssets.PINS.containsKey("item."+r.id)) throw new IllegalStateException("Unpinned elite reward "+r.id);
            if (r.table=='U') { u++; if (r.weight!=1 || r.min!=1 || r.max!=1) throw new IllegalStateException("Elite direct slot changed"); }
            else if (r.table=='C') c+=r.weight;
            else if (r.table=='S') s+=r.weight;
            else if (r.table=='Z') z++;
            else if (r.table=='K') k++;
            else if (r.table=='M') m++;
            else throw new IllegalStateException("Unknown elite table");
        }
        if (u!=DIRECT || DIRECTS.size()!=DIRECT || c!=COMMON || s!=SHARED || z!=28 || k!=1 || m!=1)
            throw new IllegalStateException("Elite reward weights changed");
        for (int id : MASKS) pinned(id);
        for (int id : TRISKELION) pinned(id);
        for (int id : DRUIDIC) pinned(id);
        for (int id : BOWS) pinned(id);
        for (int id : new int[]{EFFIGY, STAR, SHADOW, ICE, BARROWS, TOKEN, THIRD_DYE, SACK, CAPE, BLOOD, CANE, 995, MASTER, 10476, 19467}) pinned(id);
    }
    private static void pinned(int id) { if (!CAPS.containsKey(id)) throw new IllegalStateException("Missing elite reward "+id); }
    static Row choose(char table, int roll) {
        int total=table=='C'?COMMON:SHARED;
        if (roll<0 || roll>=total) throw new IllegalArgumentException("Elite roll bound");
        for (Row r : ROWS) if (r.table==table) { if (roll<r.weight) return r; roll-=r.weight; }
        throw new IllegalStateException("Elite reward table hole");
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
        if (random.applyAsInt(5)==0) result.add(new Item(MASTER));
        return result.toArray(new Item[0]);
    }
    private static void addRare(List<Item> result, Player p, IntUnaryOperator random) {
        int slot=random.applyAsInt(RARE_SLOTS);
        if (slot<DIRECT) { result.add(new Item(DIRECTS.get(slot).id)); return; }
        switch (slot-DIRECT) {
            case 0: result.add(new Item(MASKS[random.applyAsInt(MASKS.length)])); break;
            case 1: result.add(random.applyAsInt(5)==0
                    ? (Native950EliteClues.countOwned(p, EFFIGY)>=5 ? new Item(995, 2500) : new Item(EFFIGY))
                    : new Item(995, 20000)); break;
            case 2: result.add(random.applyAsInt(20)==0 ? new Item(STAR) : new Item(995, 20000)); break;
            case 3: dyes(result, random); break;
            case 4: thirdAge(result, p, random); break;
            case 5: blood(result, random); break;
            case 6: mega(result, random); break;
            default: throw new IllegalStateException("Elite rare slot");
        }
    }
    private static void dyes(List<Item> result, IntUnaryOperator random) {
        if (random.applyAsInt(22)==0) result.add(new Item(SHADOW));
        else if (random.applyAsInt(16)==0) result.add(new Item(ICE));
        else if (random.applyAsInt(12)==0) result.add(new Item(BARROWS));
        else result.add(new Item(TOKEN));
    }
    private static void thirdAge(List<Item> result, Player p, IntUnaryOperator random) {
        if (random.applyAsInt(70)==0) result.add(new Item(THIRD_DYE));
        else if (random.applyAsInt(40)==0) result.add(new Item(SACK));
        else if (random.applyAsInt(20)==0) result.add(new Item(CAPE));
        else {
            int give=TRISKELION[0];
            for (int id : TRISKELION) if (Native950EliteClues.countOwned(p, id)==0) { give=id; break; }
            result.add(new Item(give));
        }
    }
    private static void blood(List<Item> result, IntUnaryOperator random) {
        if (random.applyAsInt(70)==0) result.add(new Item(BLOOD));
        else if (random.applyAsInt(2)==0) result.add(new Item(CANE));
        else result.add(new Item(995, 100000));
    }
    private static void mega(List<Item> result, IntUnaryOperator random) {
        if (random.applyAsInt(51)==0) result.add(new Item(DRUIDIC[random.applyAsInt(DRUIDIC.length)]));
        else result.add(new Item(BOWS[random.applyAsInt(BOWS.length)]));
    }
    static boolean valid(Item i) { Integer cap=i==null?null:CAPS.get(i.getId()); return cap!=null && i.getAmount()>0 && i.getAmount()<=cap; }
    static boolean unique(int id) { for (Row row : ROWS) if ((row.table=='U' || row.table=='Z') && row.id==id) return true; return false; }
}
