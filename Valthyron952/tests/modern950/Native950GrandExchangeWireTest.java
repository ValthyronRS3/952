package modern950;
import com.rs.network.protocol.modern950.Native950GrandExchangeWire;
import org.junit.Test;
import java.nio.ByteBuffer;
import static org.junit.Assert.*;
public class Native950GrandExchangeWireTest {
 @Test public void nativeVersion3HasFullItemAndLongPrice(){byte[] b=Native950GrandExchangeWire.payload(7,10,0x123456,5000000000L,20,3,15000000000L);ByteBuffer in=ByteBuffer.wrap(b);assertEquals(36,b.length);assertEquals(0,in.get());assertEquals(7,in.get());assertEquals(7,in.get());assertEquals(3,in.get());assertEquals(10,in.get());assertEquals(0x123456,(in.get()&255)<<16|(in.get()&255)<<8|(in.get()&255));assertEquals(5000000000L,in.getLong());assertEquals(20,in.getInt());assertEquals(3,in.getInt());assertEquals(15000000000L,in.getLong());assertEquals(0,in.getInt());assertFalse(in.hasRemaining());}
 @Test public void emptySlotStillConsumesFixed36Bytes(){byte[] b=Native950GrandExchangeWire.payload(3,0,-1,0,0,0,0);assertEquals(36,b.length);assertEquals(3,b[1]);for(int i=0;i<b.length;i++)if(i!=1)assertEquals(0,b[i]);}
 @Test(expected=IllegalArgumentException.class)public void rejectsQuantityOverfill(){Native950GrandExchangeWire.payload(0,5,1511,50,1,2,100);}
 @Test(expected=IllegalArgumentException.class)public void rejectsUnknownState(){Native950GrandExchangeWire.payload(0,7,1511,50,1,0,0);}
 @Test(expected=IllegalArgumentException.class)public void refusesSilentIntTruncation(){Native950GrandExchangeWire.payload(0,2,1511,Long.MAX_VALUE,1,0,0);}
 @Test public void collectionMergesLongMoneyWithoutDisplacingItemQuantity(){for(long coins:new long[]{0,1,255,999999999,1000000000L,2000000000L,5000000000L,Native950GrandExchangeWire.MAX_COINS}){checkCollection(1511,27,coins);checkCollection(-1,0,coins);}}
 private static void checkCollection(int item,int quantity,long coins){byte[] bytes=Native950GrandExchangeWire.collection(523,item,quantity,coins).payload();ByteBuffer in=ByteBuffer.wrap(bytes);assertEquals(523,in.getShort()&65535);assertEquals(0,in.get());assertEquals(3,in.getShort());long money=0;int[] ids=new int[3],amounts=new int[3];for(int i=0;i<3;i++){ids[i]=((in.get()&255)<<16|(in.get()&255)<<8|in.get()&255)-1;int n=in.get()&255;amounts[i]=n==255?in.getInt():n;if(ids[i]==995)money+=amounts[i];else if(ids[i]==54830)money+=(long)amounts[i]*1000000000L;else if(ids[i]!=-1)assertEquals(item,ids[i]);}assertEquals(coins,money);assertFalse(in.hasRemaining());if(quantity>0){assertEquals(item,ids[0]);assertEquals(quantity,amounts[0]);if(coins>0)assertEquals(995,ids[1]);}else if(coins>0)assertEquals(995,ids[0]);}
}
