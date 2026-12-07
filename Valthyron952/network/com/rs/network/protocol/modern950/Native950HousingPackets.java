package com.rs.network.protocol.modern950;
import java.io.ByteArrayOutputStream;
import static com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
/** Native POH client preview. Derived from the paired WIN64 readers, not legacy housing packets. */
public final class Native950HousingPackets {
    private Native950HousingPackets() { }
    public static Native950Packets.Packet clear(){return Native950Packets.packet(ServerPacket.HOUSING_PREVIEW_CLEAR,new byte[0]);}
    /** Reader140110030: LE32 callback, flag-128, LE32 minimum, negated rotation, BE32 maximum. */
    public static Native950Packets.Packet setup(boolean enabled,int minX,int minY,int minZ,int maxX,int maxY,int maxZ,int rotation){
        if(rotation<0||rotation>3)throw new IllegalArgumentException("Rotation0..3");
        int min=coord(minX,minY,minZ),max=coord(maxX,maxY,maxZ);
        ByteArrayOutputStream out=new ByteArrayOutputStream();le(out,20787);out.write((enabled?1:0)-128);le(out,min);out.write(-rotation);be(out,max);
        return Native950Packets.packet(ServerPacket.HOUSING_PREVIEW_SETUP,out.toByteArray());
    }
    /** Reader140110290: relative offsets biased127, object intV1, 128-(shape*4+rotation). */
    public static Native950Packets.Packet object(int id,int shape,int rotation,int offsetX,int offsetY){
        if(id<0||shape<0||shape>31||rotation<0||rotation>3||offsetX< -127||offsetX>128||offsetY< -127||offsetY>128)
            throw new IllegalArgumentException("Invalid housing preview object");
        ByteArrayOutputStream out=new ByteArrayOutputStream();out.write(offsetX+127);out.write(offsetY+127+128);
        out.write(id>>>8);out.write(id);out.write(id>>>24);out.write(id>>>16);out.write(128-(shape*4+rotation));
        return Native950Packets.packet(ServerPacket.HOUSING_PREVIEW_LOC,out.toByteArray());
    }
    static int coord(int x,int y,int z){if(x<0||x>16383||y<0||y>16383||z<0||z>3)throw new IllegalArgumentException("Invalid coordinate");return (z<<28)|(x<<14)|y;}
    private static void le(ByteArrayOutputStream o,int n){o.write(n);o.write(n>>>8);o.write(n>>>16);o.write(n>>>24);}
    private static void be(ByteArrayOutputStream o,int n){o.write(n>>>24);o.write(n>>>16);o.write(n>>>8);o.write(n);}
}
