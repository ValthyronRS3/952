package modern947;
import com.rs.network.protocol.modern950.Native950Packets;
import org.junit.Test;
import static org.junit.Assert.*;
/** Literal vectors from original950 readers0x1400fd060 and0x1400fcd60, not legacy item-variable widths. */
public final class Native950ItemVariableWireTest {
 @Test public void fullFlagIncludesCountsForEverySlotAndSignedIntegerValues(){
  byte[] actual=Native950Packets.inventoryFull(93,false,new int[]{-1,995,58111,59006},new int[]{0,255,1,1},
   new int[][]{null,null,{1,0x123403e9,2,17000},{1,0x00c80002,2,100,3,2}}).payload();
  assertArrayEquals(hex("005d02 0004 00000000 00 0003e4ff000000ff 00 00e30001 02 0001123403e9 000200004268 00e67f01 03 000100c80002 000200000064 000300000002"),actual);
 }
 @Test public void sparseEmptiesOmitCountAndOrdinaryRowsExplicitlyClearPriorVariables(){
  byte[] actual=Native950Packets.inventorySlots(1,true,new int[]{0,127,128,129},new int[]{-1,995,58111,59006},new int[]{0,254,1,1},
   new int[][]{null,null,{1,0x800003e9},new int[0]}).payload();
  assertArrayEquals(hex("000103 00000000 7f0003e4fe00 808000e30001010001800003e9 808100e67f0100"),actual);
 }
 @Test public void emptyMetadataPreservesEstablishedFormat(){
  assertArrayEquals(Native950Packets.inventoryFull(93,false,new int[]{995},new int[]{1}).payload(),
   Native950Packets.inventoryFull(93,false,new int[]{995},new int[]{1},new int[][]{null}).payload());
 }
 @Test public void malformedRowsCannotShiftNativeCursor(){
  reject(()->full(new int[][]{{1}}));reject(()->full(new int[][]{{1,2,1,3}}));reject(()->full(new int[][]{{65536,2}}));
  reject(()->full(new int[][]{{-1,2}}));reject(()->full(new int[0][]));reject(()->full(new int[][]{new int[512]}));
  reject(()->Native950Packets.inventoryFull(93,false,new int[]{-1},new int[]{0},new int[][]{{1,2}}));
  reject(()->Native950Packets.inventoryFull(95,false,new int[]{995},new int[]{0},new int[][]{{1,2}}));
 }
 private static void full(int[][]v){Native950Packets.inventoryFull(93,false,new int[]{58111},new int[]{1},v);}
 private static void reject(Runnable r){try{r.run();fail("Accepted invalid row");}catch(IllegalArgumentException expected){}}
 private static byte[] hex(String s){s=s.replace(" ","");byte[] b=new byte[s.length()/2];for(int i=0;i<b.length;i++)b[i]=(byte)Integer.parseInt(s.substring(i*2,i*2+2),16);return b;}
}
