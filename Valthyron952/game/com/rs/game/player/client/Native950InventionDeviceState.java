package com.rs.game.player.client;

import com.rs.game.player.Player;
import java.io.*;
import java.util.ArrayList;
import java.util.List;

/**
 * BIG8P2 invention: per-player device state, feature tag 79 (the last of the invention range 75-79): the spring
 * cleaner (charges, springs used towards upgrades, mode configuration), native bonus experience pools, the gizmo bag's
 * contents and the mechanised siphon's storage/configuration. Version byte, then length-prefixed sections so later
 * sections can be added without breaking saves; absent or unreadable data is a fresh state.
 */
public final class Native950InventionDeviceState {
    public static final int TAG = 79, VERSION = 1;
    static final int SPRING = 1, BONUS = 2, GIZMO_BAG = 3, SIPHON = 4, SPRING_GRID = 5;

    // spring cleaner
    int springs, springsUsed, salvageMode; final int[] modes = new int[4]; boolean muted;
    // Optional native1615 per-group settings; absent means migrate the original category choices on first edit.
    int[] springGroups; int springNoted = 511;
    // bonus XP (tenths) per skill
    final long[] bonusTenths = new long[30];
    // gizmo bag: encoded item states of the stored gizmos (Native950ItemState bytes + id)
    final List<int[]> bagIds = new ArrayList<>(); final List<byte[]> bagStates = new ArrayList<>();
    // mechanised siphon: stored siphons, crystal siphons, level (4..20), enabled type mask (1 weapon, 2 armour, 4 tool, 8 shield)
    int siphons, crystalSiphons, siphonLevel = 12, siphonMask = 15;
    private final java.util.Map<Integer,byte[]> opaque=new java.util.TreeMap<>();

    private static final String KEY = "native950.invention.deviceState";

    private Native950InventionDeviceState() {}

    static Native950InventionDeviceState of(Player p) {
        Object v = p.getTemporaryAttributtes().get(KEY);
        if (v instanceof Native950InventionDeviceState) return (Native950InventionDeviceState) v;
        Native950InventionDeviceState s = decode(Native950FeatureState.stored(p).get(TAG));
        p.getTemporaryAttributtes().put(KEY, s);
        return s;
    }

    static void save(Player p) { Native950FeatureState.put(p, TAG, of(p).encode()); }

    byte[] encode() {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream(); DataOutputStream out = new DataOutputStream(bytes);
            out.writeByte(VERSION);
            section(out, SPRING, o -> { o.writeInt(springs); o.writeInt(springsUsed); o.writeByte(salvageMode); for (int m : modes) o.writeByte(m); o.writeBoolean(muted); });
            section(out, BONUS, o -> { int n = 0; for (long t : bonusTenths) if (t > 0) n++; o.writeByte(n); for (int i = 0; i < bonusTenths.length; i++) if (bonusTenths[i] > 0) { o.writeByte(i); o.writeLong(bonusTenths[i]); } });
            section(out, GIZMO_BAG, o -> { o.writeByte(bagIds.size()); for (int i = 0; i < bagIds.size(); i++) { o.writeInt(bagIds.get(i)[0]); o.writeShort(bagStates.get(i).length); o.write(bagStates.get(i)); } });
            section(out, SIPHON, o -> { o.writeShort(siphons); o.writeShort(crystalSiphons); o.writeByte(siphonLevel); o.writeByte(siphonMask); });
            if(springGroups!=null)section(out,SPRING_GRID,o->{o.writeByte(1);for(int mode:springGroups)o.writeByte(mode);o.writeShort(springNoted);});
            for(java.util.Map.Entry<Integer,byte[]> extra:opaque.entrySet()){out.writeByte(extra.getKey());out.writeShort(extra.getValue().length);out.write(extra.getValue());}
            out.close();
            return bytes.toByteArray();
        } catch (IOException impossible) { throw new AssertionError(impossible); }
    }

    interface Writer { void write(DataOutputStream out) throws IOException; }

    private static void section(DataOutputStream out, int id, Writer w) throws IOException {
        ByteArrayOutputStream body = new ByteArrayOutputStream(); DataOutputStream o = new DataOutputStream(body);
        w.write(o); o.close();
        out.writeByte(id); out.writeShort(body.size()); out.write(body.toByteArray());
    }

    static Native950InventionDeviceState decode(byte[] raw) {
        Native950InventionDeviceState s = new Native950InventionDeviceState();
        if (raw == null) return s;
        try {
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(raw));
            if (in.readUnsignedByte() != VERSION) return new Native950InventionDeviceState();
            while (in.available() > 0) {
                int id = in.readUnsignedByte(), length = in.readUnsignedShort();
                byte[] body = new byte[length]; in.readFully(body);
                DataInputStream b = new DataInputStream(new ByteArrayInputStream(body));
                switch (id) {
                    case SPRING:
                        s.springs = b.readInt(); s.springsUsed = b.readInt(); s.salvageMode = b.readUnsignedByte();
                        for (int i = 0; i < 4; i++) s.modes[i] = b.readUnsignedByte(); s.muted = b.readBoolean(); break;
                    case BONUS: { int n = b.readUnsignedByte(); for (int i = 0; i < n; i++) { int skill = b.readUnsignedByte(); long t = b.readLong(); if (skill < s.bonusTenths.length && t > 0) s.bonusTenths[skill] = t; } break; }
                    case GIZMO_BAG: { int n = b.readUnsignedByte(); for (int i = 0; i < n; i++) { int item = b.readInt(); byte[] st = new byte[b.readUnsignedShort()]; b.readFully(st); s.bagIds.add(new int[]{item}); s.bagStates.add(st); } break; }
                    case SIPHON: s.siphons = b.readUnsignedShort(); s.crystalSiphons = b.readUnsignedShort(); s.siphonLevel = b.readUnsignedByte(); s.siphonMask = b.readUnsignedByte(); break;
                    case SPRING_GRID: if(b.readUnsignedByte()!=1)throw new IOException("Unknown spring grid");s.springGroups=new int[60];for(int n=0;n<60;n++)s.springGroups[n]=b.readUnsignedByte();s.springNoted=b.readUnsignedShort();break;
                    default: s.opaque.put(id,body);break; // unknown bounded sections survive later device writes
                }
            }
            if (s.springs < 0 || s.springsUsed < 0) return new Native950InventionDeviceState();
            return s;
        } catch (IOException | RuntimeException corrupt) { return new Native950InventionDeviceState(); }
    }

    /** Bags and siphon reservoirs are saved item custody, so damaged bytes must never reset them. */
    static boolean validSaved(byte[] raw){
        if(raw==null)return true;
        try{
            DataInputStream in=new DataInputStream(new ByteArrayInputStream(raw));
            if(in.readUnsignedByte()!=VERSION)return false;
            java.util.Set<Integer> sections=new java.util.HashSet<>();java.util.Set<java.util.UUID> instances=new java.util.HashSet<>();
            while(in.available()>0){
                int id=in.readUnsignedByte(),length=in.readUnsignedShort();if(id==0||!sections.add(id)||length>in.available())return false;
                byte[] body=new byte[length];in.readFully(body);DataInputStream b=new DataInputStream(new ByteArrayInputStream(body));
                switch(id){
                    case SPRING:
                        if(b.readInt()<0||b.readInt()<0)return false;b.readUnsignedByte();for(int n=0;n<4;n++)b.readUnsignedByte();
                        if(b.readUnsignedByte()>1)return false;break;
                    case BONUS:{int count=b.readUnsignedByte();boolean[] seen=new boolean[30];if(count>30)return false;
                        for(int n=0;n<count;n++){int skill=b.readUnsignedByte();long xp=b.readLong();if(skill>=30||seen[skill]||xp<=0)return false;seen[skill]=true;}break;}
                    case GIZMO_BAG:{int count=b.readUnsignedByte();if(count>20)return false;
                        for(int n=0;n<count;n++){
                            int item=b.readInt(),size=b.readUnsignedShort();boolean known=false;for(int gizmo:Native950InventionGizmos.GIZMOS)if(item==gizmo)known=true;
                            if(!known||size==0||size>Native950ItemState.MAX_BYTES||size>b.available())return false;
                            byte[] bytes=new byte[size];b.readFully(bytes);Native950ItemState state=Native950ItemState.decode(bytes);
                            com.rs.game.item.Item material=state.materialize(item,1);
                            com.rs.game.player.actions.invention.InventionData data=material.getInventionData();
                            if(state.isEmpty()||!instances.add(state.instanceId())||data==null||data.getOriginalItemId()!=0||data.getGizmosCount()!=1||data.getGizmos()[0]==null)return false;
                        }break;}
                    case SIPHON:
                        if(b.readUnsignedShort()>50||b.readUnsignedShort()>50)return false;int level=b.readUnsignedByte();
                        if(level<4||level>20||b.readUnsignedByte()>15)return false;break;
                    case SPRING_GRID:
                        if(b.readUnsignedByte()!=1)return false;for(int n=0;n<60;n++)if(b.readUnsignedByte()>2)return false;
                        if(b.readUnsignedShort()>511)return false;break;
                    default: continue;
                }
                if(b.available()!=0)return false;
            }
            return sections.contains(SPRING)&&sections.contains(BONUS)&&sections.contains(GIZMO_BAG)&&sections.contains(SIPHON);
        }catch(IOException|RuntimeException invalid){return false;}
    }

    public static void forget(Player p) { p.getTemporaryAttributtes().remove(KEY); }
}
