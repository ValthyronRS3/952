package com.rs.game.player.client;

import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.player.Player;
import java.io.BufferedReader;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Publishes shared ore-box counts used by the client's existing hover grid (CS13776/18309).
 * This is display-only: it never changes storage, capacity, actions or item custody. */
public final class Native950OreBoxTooltip {
    private Native950OreBoxTooltip() { }
    static final class Row {
        final int item,variable;final boolean bit;
        Row(int item,int variable,boolean bit){this.item=item;this.variable=variable;this.bit=bit;}
    }
    static final List<Row> ROWS=new ArrayList<>();
    static synchronized void verify(){if(!ROWS.isEmpty())return;
        Native950QuestPinFile.verify("/native950/ore-box-tooltip-950.properties");
        List<Row> rows=new ArrayList<>();Set<Integer> seen=new HashSet<>();
        try(BufferedReader in=new BufferedReader(Native950ArchaeologyAssets.reader("ore-box-tooltip-950.tsv"))){
            for(String line;(line=in.readLine())!=null;){if(line.isEmpty()||line.startsWith("#"))continue;String[] f=line.split("\t",-1);
                if(f.length!=3||!("bit".equals(f[1])||"varp".equals(f[1])))throw new IllegalArgumentException("Tooltip row");
                Row r=new Row(Integer.parseInt(f[0]),Integer.parseInt(f[2]),"bit".equals(f[1]));
                Native950MiningData.OreBoxItem item=Native950MiningData.boxItem(r.item);
                if(item==null||item.spirit==r.bit||!seen.add(r.item))throw new IllegalArgumentException("Tooltip item");
                if(r.bit){VarBitDefinitions d=VarBitDefinitions.getClientVarpBitDefinitions(r.variable);
                    if(d.varDomain!=0||d.baseVar<0||d.startBit<0||d.endBit-d.startBit<7)throw new IllegalArgumentException("Tooltip count bits");}
                rows.add(r);
            }
        }catch(Exception e){throw new IllegalStateException("Ore box tooltip bindings",e);}
        if(rows.size()!=47||rows.size()!=Native950MiningData.boxItems().size())throw new IllegalStateException("Ore box tooltip coverage");
        ROWS.addAll(rows);
    }
    private static final Object KEY=new Object();
    private static final class Sent {final Object channel;final int[] counts;Sent(Object c,int n){channel=c;counts=new int[n];java.util.Arrays.fill(counts,-1);}}
    /** Called once per native tick so Fill, bank transfers, Mining, autoheater and restored saves share one path. */
    public static void tick(Player p){if(p==null||!p.isNative950()||p.getRealChannel()==null||!p.getRealChannel().isActive()||com.rs.cache.Cache.STORE==null||!com.rs.cache.Cache.isFlatReadOnly())return;verify();
        Object old=p.getTemporaryAttributtes().get(KEY);Sent sent=old instanceof Sent&&((Sent)old).channel==p.getRealChannel()?(Sent)old:null;
        if(sent==null){sent=new Sent(p.getRealChannel(),ROWS.size());p.getTemporaryAttributtes().put(KEY,sent);}
        for(int i=0;i<ROWS.size();i++){Row r=ROWS.get(i);int n=Native950OreBox.stored(p,r.item);
            // Invalid runtime values are not displayed as giant unsigned counts; this never rewrites the saved stock.
            if(n<0||n>Native950OreBox.maximumSavedAmount(r.item))n=0;
            if(sent.counts[i]==n)continue;
            if(r.bit)Native950ArchaeologyUi.varbit(p,r.variable,n);else Native950ArchaeologyUi.varp(p,r.variable,n);
            sent.counts[i]=n;
        }
    }
}
