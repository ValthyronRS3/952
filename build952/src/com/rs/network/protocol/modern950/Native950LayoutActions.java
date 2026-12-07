package com.rs.network.protocol.modern950;

import java.io.*;
import java.nio.ByteBuffer;
import java.util.*;

/** 950 sender140154780: final byte, then typed BEu16 VARC/BEi32 integer records.
 * Only exact current-cache server-permanent integer definitions are admitted. */
public final class Native950LayoutActions {
    public static final int OPCODE=14;
    private static final Set<Integer> INTEGERS=new HashSet<>();
    static {
        try(BufferedReader in=new BufferedReader(new InputStreamReader(Native950LayoutActions.class
                .getResourceAsStream("/native950/interface-layout-input-950.txt"),"UTF-8"))) {
            for(String line;(line=in.readLine())!=null;)if(!line.startsWith("#")&&!line.isEmpty())
                if(!INTEGERS.add(Integer.parseInt(line)))throw new IOException("Duplicate VARC definition");
            if(INTEGERS.size()!=1082)throw new IOException("Incomplete layout input schema");
        }catch(IOException|RuntimeException e){throw new ExceptionInInitializerError(e);}
    }
    private Native950LayoutActions() { }
    public static Upload decode(byte[] payload) {
        if(payload==null||payload.length<1||payload.length>1507||(payload.length-1)%6!=0
                ||(payload[0]!=0&&payload[0]!=1))return null;
        ByteBuffer in=ByteBuffer.wrap(payload);boolean complete=in.get()==1;
        Map<Integer,Integer> values=new LinkedHashMap<>();
        while(in.hasRemaining()) {
            int id=in.getShort()&65535;
            // 952: the client also uploads VARCs the 950 schema does not list; those are skipped, not fatal.
            if(!INTEGERS.contains(id)){if(com.rs.network.protocol.modern950.Root952.active()){in.getInt();continue;}return null;}
            // Repeated records may legitimately carry a newer value within a client flush.
            values.put(id,in.getInt());
        }
        return new Upload(complete,values,(payload.length-1)/6);
    }
    public static final class Upload implements Native950Actions.Action {
        public final boolean complete;public final Map<Integer,Integer> values;public final int records;
        private Upload(boolean complete,Map<Integer,Integer> values,int records) {
            this.complete=complete;this.values=Collections.unmodifiableMap(values);this.records=records;
        }
    }
}
