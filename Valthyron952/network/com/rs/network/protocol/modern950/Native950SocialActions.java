package com.rs.network.protocol.modern950;

import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;

/** Native 950 social requests; exact sender evidence is in social-950-evidence.json. */
public final class Native950SocialActions {
    private static final int[] OPCODES = {1, 4, 50, 55, 74, 99, 105, 111, 116};
    public enum Kind { ADD_FRIEND, REMOVE_FRIEND, ADD_IGNORE, REMOVE_IGNORE, JOIN_FRIENDS_CHAT, KICK_FRIENDS_CHAT }

    public static final class Mutation implements Native950Actions.Action {
        private final Kind kind;
        private final String name;
        private final boolean temporary;
        private Mutation(Kind kind, String name, boolean temporary) {
            this.kind = kind; this.name = name; this.temporary = temporary;
        }
        public Kind kind() { return kind; }
        public String name() { return name; }
        public boolean temporary() { return temporary; }
    }

    public static final class Rank implements Native950Actions.Action {
        private final String name;private final int rank;Rank(String name,int rank){this.name=name;this.rank=rank;}public String name(){return name;}public int rank(){return rank;}
    }
    public static final class Filters implements Native950Actions.Action {
        private final int publicChat, privateChat, trade;
        private Filters(int publicChat, int privateChat, int trade) {
            this.publicChat = publicChat; this.privateChat = privateChat; this.trade = trade;
        }
        public int publicChat() { return publicChat; }
        public int privateChat() { return privateChat; }
        public int trade() { return trade; }
    }

    /** Native99 selects the destination for later87 text; it does not carry chat itself. */
    public static final class ChatChannel implements Native950Actions.Action {
        private final int channel,guest;
        private ChatChannel(int channel,int guest){this.channel=channel;this.guest=guest;}
        public int channel(){return channel;}
        public int guest(){return guest;}
        public boolean local(){return channel==0&&guest==0;}
    }

    public static int[] implementedOpcodes() { return OPCODES.clone(); }
    public static boolean isImplemented(int opcode) {
        for (int candidate : OPCODES) if (candidate == opcode) return true;
        return false;
    }

    public static Native950Actions.Action decode(int opcode, byte[] body) {
        if (body == null) return null;
        if(opcode==105){
            if(body.length<2||body[body.length-2]!=0)return null;
            byte[] name=new byte[body.length-1];System.arraycopy(body,0,name,0,name.length);
            Native950Actions.Action parsed=decode(4,name);if(!(parsed instanceof Mutation))return null;
            return new Rank(((Mutation)parsed).name(),body[body.length-1]&255);
        }
        if (opcode == 99) {
            // 0x14009ae87/ae9c writes channel,0; 0x14009b099/b0a9 writes2,guest.
            // Unknown selections are well-framed but must disable ordinary local broadcast.
            return body.length != 2 ? null : new ChatChannel(body[0]&255,body[1]&255);
        }
        if (opcode == 116) {
            // 0x14009a2fb/30b/31b: plain public/private/trade. Values validated by world policy.
            return body.length != 3 ? null : new Filters(body[0] & 255, body[1] & 255, body[2] & 255);
        }
        Kind kind;
        switch (opcode) {
            case 55: kind = Kind.KICK_FRIENDS_CHAT; break; // 0x14015234d..0x1401523b7
            case 74: kind = Kind.JOIN_FRIENDS_CHAT; break; // 0x140151f63..0x140151fd7
            case 4: kind = Kind.ADD_FRIEND; break; // 0x1401c66df..6729
            case 50: kind = Kind.REMOVE_FRIEND; break; // 0x1401c6bf0..6c3a
            case 111: kind = Kind.ADD_IGNORE; break; // 0x1401cc6af..cc70c
            case 1: kind = Kind.REMOVE_IGNORE; break; // 0x1401ccc52..ccc9d
            default: return null;
        }
        int end = body.length - (kind == Kind.ADD_IGNORE ? 2 : 1);
        if (end < 0 || body[end] != 0) return null;
        for (int i = 0; i < end; i++) if (body[i] == 0) return null;
        // Do not reject semantically invalid names here: malformed transport closes a session.
        // The world replies to empty/overlong/disallowed names without changing persistent state.
        if (kind == Kind.ADD_IGNORE && (body[end + 1] & 255) > 1) return null;
        try {
            String name = Charset.forName("windows-1252").newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(body, 0, end)).toString();
            return new Mutation(kind, name, kind == Kind.ADD_IGNORE && body[end + 1] == 1);
        } catch (java.nio.charset.CharacterCodingException malformed) { return null; }
    }

    private Native950SocialActions() { }
}
