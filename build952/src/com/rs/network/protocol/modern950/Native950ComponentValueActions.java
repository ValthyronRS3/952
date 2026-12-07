package com.rs.network.protocol.modern950;

/** Native list/dropdown changes, sender1401a9e80 and event51 router1401a91c0.
 * The server notification gate is IF_SETEVENTS bit24, independent of ordinary IF_BUTTON ops.
 * Router supplies the component hash, dynamic slot, enum value, and selected/deselected flag. */
public final class Native950ComponentValueActions {
    public static final int OPCODE=124;
    private Native950ComponentValueActions(){}
    public static final class Selection implements Native950Actions.Action {
        public final int hash,slot,value; public final boolean selected;
        private Selection(int hash,int slot,int value,boolean selected){this.hash=hash;this.slot=slot;this.value=value;this.selected=selected;}
        public int interfaceId(){return hash>>>16;} public int componentId(){return hash&65535;}
    }
    /** value bytes8/0/24/16, slot BE16, hash LE32, byte(128-selected). */
    public static Selection decode(byte[] b){
        if(b==null||b.length!=11)throw new IllegalArgumentException("Component value selection must be eleven bytes");
        int flag=(128-(b[10]&255))&255;if(flag>1)throw new IllegalArgumentException("Invalid component selection flag");
        int value=(b[2]&255)<<24|(b[3]&255)<<16|(b[0]&255)<<8|b[1]&255;
        int slot=(b[4]&255)<<8|b[5]&255;int hash=(b[9]&255)<<24|(b[8]&255)<<16|(b[7]&255)<<8|b[6]&255;hash=Root952.to950(hash);
        return new Selection(hash,slot==65535?-1:slot,value,flag==1);
    }
}
