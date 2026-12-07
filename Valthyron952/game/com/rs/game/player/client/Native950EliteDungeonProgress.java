package com.rs.game.player.client;
import java.nio.ByteBuffer;
import java.util.BitSet;
/** Bounded, versioned checkpoint for the original trilogy; never serializes live instances or NPCs. */
final class Native950EliteDungeonProgress {
 static final int MOB_LIMIT=320,SIZE=56;
 final BitSet defeated=new BitSet(MOB_LIMIT);
 boolean story,group;int bosses,checkpoint,minibosses;long seed;
 Native950EliteDungeonProgress(boolean story,long seed){this.story=story;this.seed=seed;}
 static Native950EliteDungeonProgress decode(byte[] raw){
  if(raw==null)return null;if(raw.length!=SIZE||(raw[0]!=1&&raw[0]!=2))throw new IllegalArgumentException("Unreadable Elite Dungeon progress is preserved");
  ByteBuffer b=ByteBuffer.wrap(raw);b.get();int flags=b.get()&255,bosses=b.get()&255,checkpoint=b.get()&255,minis=b.getShort()&65535;
  if(flags>3||bosses>7||checkpoint>5||(raw[0]==1&&(minis&~8191)!=0))throw new IllegalArgumentException("Invalid Elite Dungeon progress");
  Native950EliteDungeonProgress p=new Native950EliteDungeonProgress((flags&1)!=0,b.getLong());p.group=(flags&2)!=0;p.bosses=bosses;p.checkpoint=checkpoint;p.minibosses=minis;
  int count=b.getShort()&65535;if(count>MOB_LIMIT)throw new IllegalArgumentException("Too many dungeon actors");byte[] bits=new byte[40];b.get(bits);p.defeated.or(BitSet.valueOf(bits));if(p.defeated.length()>count)throw new IllegalArgumentException("Invalid defeated actor");return p;
 }
 byte[] encode(){if(bosses<0||bosses>7||checkpoint<0||checkpoint>5||(minibosses&~65535)!=0||defeated.length()>MOB_LIMIT)throw new IllegalArgumentException("Invalid run state");ByteBuffer b=ByteBuffer.allocate(SIZE);b.put((byte)2).put((byte)((story?1:0)|(group?2:0))).put((byte)bosses).put((byte)checkpoint).putShort((short)minibosses).putLong(seed).putShort((short)MOB_LIMIT);byte[] bits=defeated.toByteArray();b.put(bits);return b.array();}
 boolean done(int index){return index>=0&&index<MOB_LIMIT&&defeated.get(index);}
 void mark(int index){if(index<0||index>=MOB_LIMIT)throw new IllegalArgumentException("Actor outside checkpoint bound");defeated.set(index);}
 boolean cleared(int[] indices){for(int i:indices)if(!done(i))return false;return true;}
}
