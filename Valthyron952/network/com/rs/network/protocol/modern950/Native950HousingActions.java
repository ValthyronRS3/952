package com.rs.network.protocol.modern950;

/** Current client placement sender1401c3bc0, descriptor140e94ae0 (opcode128,size5).
 * Coordinates are absolute, rotation is biased+128; no identity is supplied by the client.
 * The world must retain an admitted selection and validate plot ownership before committing. */
public final class Native950HousingActions {
    public static final int PLACE_OPCODE=128;
    private Native950HousingActions() { }
    public static final class Placement implements Native950Actions.Action {
        public final int x,y,plane,rotation;
        Placement(int x,int y,int plane,int rotation){this.x=x;this.y=y;this.plane=plane;this.rotation=rotation;}
    }
    public static Placement decode(byte[] body){
        if(body==null||body.length!=5)throw new IllegalArgumentException("Housing placement must be five bytes");
        int rotation=((body[0]&255)-128)&255;
        int packed=((body[2]&255)<<24)|((body[1]&255)<<16)|((body[4]&255)<<8)|(body[3]&255);
        if(rotation>3||(packed&0xc0000000)!=0)throw new IllegalArgumentException("Invalid housing placement");
        return new Placement((packed>>>14)&16383,packed&16383,(packed>>>28)&3,rotation);
    }
}
