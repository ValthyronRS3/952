package com.rs.game.player.client;
import org.junit.Test;
import static org.junit.Assert.*;
public final class Native950GrandExchangeFavouritesTest {
 @Test public void nativeActorTriplesKeepAllEighteenRowsDistinct(){for(int size=0;size<=18;size++){for(int row=0;row<size;row++){assertEquals(0,Native950GrandExchangeFavourites.actorOperation(row*3,size));assertEquals(1,Native950GrandExchangeFavourites.actorOperation(row*3+1,size));assertEquals(2,Native950GrandExchangeFavourites.actorOperation(row*3+2,size));}assertEquals(size<18?3:-1,Native950GrandExchangeFavourites.actorOperation(size*3,size));assertEquals(-1,Native950GrandExchangeFavourites.actorOperation(size*3+1,size));}}
 @Test public void invalidAndNonexistentNativeActorsCannotAddressAnotherItem(){for(int child:new int[]{-1,55,65535,Integer.MAX_VALUE})assertEquals(-1,Native950GrandExchangeFavourites.actorOperation(child,18));assertEquals(-1,Native950GrandExchangeFavourites.actorOperation(0,-1));assertEquals(-1,Native950GrandExchangeFavourites.actorOperation(0,19));}
}
