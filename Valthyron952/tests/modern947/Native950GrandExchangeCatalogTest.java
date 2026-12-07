package com.rs.game.player.client;
import com.rs.cache.loaders.ItemDefinitions;
import java.io.ByteArrayOutputStream;
import org.junit.Test;
import static org.junit.Assert.*;
public final class Native950GrandExchangeCatalogTest {
 @Test public void roundingIsPerItemAndExactlyFiftyPaysOneCoin() { assertEquals(0,Native950GrandExchangeCatalog.tax(49,100)); assertEquals(7,Native950GrandExchangeCatalog.tax(50,7)); assertEquals(297,Native950GrandExchangeCatalog.tax(4992,3)); }
 @Test public void rs3TaxHasNoOldSchoolFiveMillionCap() { assertEquals(200000000L,Native950GrandExchangeCatalog.tax(10000000000L,1)); }
 @Test public void highValueOffersKeepLongPrecision() { assertEquals(428000000000L,Native950GrandExchangeCatalog.total(214000000000L,2)); assertEquals(2147483649147483647L,Native950GrandExchangeCatalog.total(Native950GrandExchangeCatalog.MAX_MONEY,1)); }
 @Test public void negativeAndOverflowingEscrowCannotBeAccepted() { for(long price:new long[]{-1,Long.MAX_VALUE}) rejected(() -> Native950GrandExchangeCatalog.total(price,2)); rejected(() -> Native950GrandExchangeCatalog.total(Native950GrandExchangeCatalog.MAX_MONEY,5)); rejected(() -> Native950GrandExchangeCatalog.total(1,-1)); }
 @Test public void limitsUseRetailSlotsAndFourHourDuration() { assertEquals(8,Native950GrandExchangeCatalog.slots(true)); assertEquals(3,Native950GrandExchangeCatalog.slots(false)); assertEquals(14400000L,Native950GrandExchangeCatalog.BUY_LIMIT_WINDOW_MILLIS); }
 @Test public void currentNativeSearchUsesPositiveMarketFlagAndRejectsHiddenTemplates() { assertFalse(Native950GrandExchangeCatalog.nativeBase(item())); assertTrue(Native950GrandExchangeCatalog.nativeBase(item(65))); assertFalse(Native950GrandExchangeCatalog.nativeBase(item(65,96,1))); assertFalse(Native950GrandExchangeCatalog.nativeBase(item(65,98,3,31))); assertFalse(Native950GrandExchangeCatalog.nativeBase(item(65,122,3,31))); assertFalse(Native950GrandExchangeCatalog.nativeBase(item(65,140,3,31))); }
 @Test public void directTradeDisposalActionIsNotAGrandExchangeFilter() { assertTrue(Native950GrandExchangeCatalog.nativeBase(item(65,39,'R','e','l','e','a','s','e',0))); }
 private static ItemDefinitions item(int... bytes) { ByteArrayOutputStream b=new ByteArrayOutputStream();b.write(2);for(char c:"Witness".toCharArray())b.write(c);b.write(0);for(int v:bytes)b.write(v);b.write(0);return ItemDefinitions.decodeStrict947(123,b.toByteArray(),null); }
 private static void rejected(Runnable operation){try{operation.run();fail("unsafe money accepted");}catch(IllegalArgumentException|ArithmeticException expected){}}
}
