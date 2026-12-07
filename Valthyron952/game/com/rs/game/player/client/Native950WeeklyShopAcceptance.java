package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.player.content.shops.ShopViewer;
import com.rs.utils.data.parsers.misc.ShopsDataParser;
import java.nio.file.Paths;
import java.nio.ByteBuffer;
import java.util.Properties;
import java.io.InputStream;
import java.util.concurrent.TimeUnit;

/** Real-cache stock identities, native purchases, live resets and persisted offline accumulation. */
public final class Native950WeeklyShopAcceptance {
    private static int checks;
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
    public static void main(String[] args)throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        try {Native950Shops.verifyCacheBindings();Native950World.getInstance().execute(()->{ShopsDataParser.init();run();return null;}).get(240,TimeUnit.SECONDS);}
        catch(Throwable failure){failure.printStackTrace();System.exit(1);return;}
        System.out.println("PASS Native950WeeklyShopAcceptance: "+checks+" weekly stock, midnight, offline and Meilyr checks");System.exit(0);
    }
    private static void run()throws Exception {
        Properties rules=new Properties();try(InputStream in=Native950WeeklyShopStock.class.getResourceAsStream(Native950WeeklyShopStock.MANIFEST)){rules.load(in);}
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()) {
            for(String key:rules.stringPropertyNames()) {
                String[] ids=key.split("\\."), amounts=rules.getProperty(key).split(",");
                int id=Integer.parseInt(ids[0]),item=Integer.parseInt(ids[1]),cap=Integer.parseInt(amounts[0]),grant=Integer.parseInt(amounts[1]);
                for(int shopId:new int[]{id,id+1000}) {
                    ShopViewer shop=ShopsDataParser.viewerFor(shopId);check(shop!=null,"store and iron clone "+shopId);
                    Native950ShopStock.Shelf shelf=Native950ShopStock.shelf(f.player,shop);int slot=-1;
                    for(int i=0;i<shelf.main.length;i++)if(shelf.main[i].getId()==item)slot=i;
                    check(slot>=0,"verified stock row "+key);shelf.main[slot].setAmount(0);
                    Native950ShopStock.catchUp(shelf,100,0);check(shelf.main[slot].getAmount()==0,"no minute refill "+key);
                    Native950ShopStock.catchUp(shelf,1,1);check(shelf.main[slot].getAmount()==grant,"one day addition "+key);
                    Native950ShopStock.catchUp(shelf,0,2);check(shelf.main[slot].getAmount()==3*grant,"three day partial stock "+key);
                    Native950ShopStock.catchUp(shelf,0,7);check(shelf.main[slot].getAmount()==cap,"weekly cap "+key);
                }
            }
            Native950ShopStock.reset();ShopViewer shop=ShopsDataParser.viewerFor(2016);Native950ShopStock.Shelf shelf=Native950ShopStock.shelf(f.player,shop);
            int slot=0;while(shelf.main[slot].getId()!=556)slot++;
            shelf.main[slot].setAmount(0);final long[] clock={100*Native950ShopRestock.DAY_MILLIS-1};Native950ShopRestock.clock(()->clock[0]);
            try{Native950ShopStock.cycle();check(shelf.main[slot].getAmount()==0,"startup no refill");clock[0]++;Native950ShopStock.cycle();check(shelf.main[slot].getAmount()==1000,"live midnight adds 1000 of 7000");Native950ShopStock.cycle();check(shelf.main[slot].getAmount()==1000,"same day no duplicate refill");}finally{Native950ShopRestock.clock(null);}
            for(int days:new int[]{0,1,3,6,7,20}) {
                byte[] saved=Native950ShopSafetyAcceptance.shelfBlock(2016,slot,0);
                ByteBuffer.wrap(saved,1,8).putLong(com.rs.utils.Utils.currentTimeMillis()-days*Native950ShopRestock.DAY_MILLIS);
                Native950ShopShelves.restore(f.player,saved);check(Native950ShopStock.shelf(f.player,shop).main[slot].getAmount()==Math.min(days,7)*1000,"saved shelf catches up "+days+" days");
            }
            Native950ShopSafetyAcceptance.clear(f);f.give(995,1000000);ShopViewer meilyr=Native950ShopSafetyAcceptance.open(f,2198);
            check(Native950Shops.shopId(20285)==2198&&Native950Shops.shopId(20286)==2198,"both Meilyr merchants route to current store");
            for(int item:new int[]{48960,48961,15363}) {
                int index=Native950ShopSafetyAcceptance.slot(f,meilyr,item),expected=item==15363?140:100;
                check(meilyr.nativeBaseAmount(index)==expected,"Meilyr wiki stock "+item);
                long before=Native950ShopSafetyAcceptance.money(f);Native950ShopSafetyAcceptance.button(f,1265,20,2,index,item);
                check(f.amount(item)==1&&before-Native950ShopSafetyAcceptance.money(f)==Native950ShopPrices.buy(item),"native vial purchase and client price "+item);
            }
        }
    }
}
