package com.rs.network.protocol.modern950;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.HashSet;
import java.util.Set;
/** Paired950 telemetry grids. Native parser140110830 and CS2 readers140181910..140181d70. */
public final class Native950TelemetryPackets {
    private Native950TelemetryPackets(){}
    public static final class Grid {
        public final int id;private final int[] columns,rows;private final int[][] cells;
        public Grid(int id,int[] columns,int[] rows,int[][] cells){
            if(id<0||columns==null||rows==null||cells==null||columns.length>39||rows.length>8||cells.length!=columns.length)throw new IllegalArgumentException("Invalid telemetry grid");
            unique(columns);unique(rows);this.id=id;this.columns=columns.clone();this.rows=rows.clone();this.cells=new int[cells.length][];
            for(int i=0;i<cells.length;i++){if(cells[i]==null||cells[i].length!=rows.length)throw new IllegalArgumentException("Invalid telemetry cells");this.cells[i]=cells[i].clone();}
        }
    }
    /** Native140110ba0: positional cell deltas, three nested FF-terminated index loops.
     * Requires the exact same ordered layout previously sent by full().
     * Absent cells stay absent; clearing a previously present value needs full(). */
    public static Native950Packets.Packet values(Grid... grids){
        if(grids==null||grids.length>5)throw new IllegalArgumentException("Native maximum5 grids");
        try{ByteArrayOutputStream b=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(b);
            for(int group=0;group<grids.length;group++){Grid g=grids[group];if(g==null)throw new IllegalArgumentException("Missing grid");out.writeByte(group);
                for(int col=0;col<g.cells.length;col++){out.writeByte(col);for(int row=0;row<g.cells[col].length;row++){if(g.cells[col][row]==Integer.MIN_VALUE)continue;out.writeByte(row);out.writeInt(g.cells[col][row]);}out.writeByte(255);}out.writeByte(255);
            }out.writeByte(255);return Native950Packets.packet(Native950Protocol.ServerPacket.TELEMETRY_GRID_VALUES,b.toByteArray());
        }catch(IOException impossible){throw new AssertionError(impossible);}
    }
    private static void unique(int[] values){Set<Integer> set=new HashSet<>();for(int v:values)if(v<0||!set.add(v))throw new IllegalArgumentException("Invalid telemetry identity");}
    public static Native950Packets.Packet full(Grid... grids){
        if(grids==null||grids.length>5)throw new IllegalArgumentException("Native maximum5 grids");
        try{ByteArrayOutputStream buffer=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(buffer);out.writeByte(grids.length);Set<Integer> seen=new HashSet<>();
            for(Grid g:grids){if(g==null||!seen.add(g.id))throw new IllegalArgumentException("Duplicate telemetry grid");
                out.writeInt(g.id);out.writeByte(g.columns.length);for(int key:g.columns)out.writeInt(key);
                out.writeByte(g.rows.length);for(int key:g.rows)out.writeInt(key);
                // Column-major, with a signed per-column pin followed by presence+BE32 for each row.
                for(int[] values:g.cells){out.writeByte(-1);for(int value:values){out.writeByte(value==Integer.MIN_VALUE?0:1);if(value!=Integer.MIN_VALUE)out.writeInt(value);}}
            }
            return Native950Packets.packet(Native950Protocol.ServerPacket.TELEMETRY_GRID_FULL,buffer.toByteArray());
        }catch(IOException impossible){throw new AssertionError(impossible);}
    }
}
