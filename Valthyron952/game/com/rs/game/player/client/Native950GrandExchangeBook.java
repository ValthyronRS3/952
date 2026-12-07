package com.rs.game.player.client;

import java.io.*;
import java.security.MessageDigest;
import java.util.*;

/** Detached exchange ledger: escrow, outstanding collections, history and four-hour limits.
 * Only a successful durable commit may install a mutated copy as the authoritative book. */
final class Native950GrandExchangeBook {
    static final int SLOTS=8,HISTORY=40,MAX_ACCOUNTS=10000,MAX_BYTES=16*1024*1024;
    static final long MONEY_MAX=2147483649147483647L,WINDOW=14400000L,INACTIVE=7L*24*60*60*1000;
    private static final byte[] MAGIC={'N','9','5','0','G','E','1','\n'};
    interface Rules { int limit(int item); long guide(int item); long tax(int item,long price,int quantity); default int limitKey(int item){return item;} }
    static final class Order {
        long id,time,price,gross,tax,coins,items,funded,supplied; int slot,item,quantity,filled; boolean buy,active=true,cancelled; String owner;
        Order copy(){Order o=new Order();o.id=id;o.time=time;o.price=price;o.gross=gross;o.tax=tax;o.coins=coins;o.items=items;o.funded=funded;o.supplied=supplied;o.slot=slot;o.item=item;o.quantity=quantity;o.filled=filled;o.buy=buy;o.active=active;o.cancelled=cancelled;o.owner=owner;return o;}
        int left(){return quantity-filled;}
        long reserve(){return active&&buy?money(price,left()):0;}
        boolean empty(){return !active&&coins==0&&items==0;}
    }
    static final class History {
        long id,time,gross,tax;int item,quantity;boolean buy,cancelled;
        History(Order o,long now){id=o.id;time=now;gross=o.gross;tax=o.tax;item=o.item;quantity=o.filled;buy=o.buy;cancelled=o.cancelled;}
        History(){}
    }
    static final class Limit { long since;int quantity;Limit(long since,int quantity){this.since=since;this.quantity=quantity;} }
    static final class Account {
        long lastSeen=-1;final List<Integer> favourites=new ArrayList<>();final Order[] offers=new Order[SLOTS];final List<History> history=new ArrayList<>();final Map<Integer,Limit> limits=new LinkedHashMap<>();
    }
    long nextId=1,revision=1,syntheticBought,syntheticSold,taxRemoved;
    final Map<String,Account> accounts=new LinkedHashMap<>();
    final Map<Integer,List<Long>> recent=new LinkedHashMap<>();
    long recentPrice(int item){List<Long> rows=recent.get(item);if(rows==null||rows.isEmpty())return -1;java.math.BigInteger sum=java.math.BigInteger.ZERO;for(long price:rows)sum=sum.add(java.math.BigInteger.valueOf(price));return sum.divide(java.math.BigInteger.valueOf(rows.size())).longValueExact();}
    private void traded(int item,long price){List<Long> rows=recent.get(item);if(rows==null){if(recent.size()>=10000)throw new IllegalArgumentException("Exchange price history capacity reached.");rows=new ArrayList<>();recent.put(item,rows);}rows.add(price);while(rows.size()>10)rows.remove(0);}
    Account account(String name){canonical(name);Account a=accounts.get(name);if(a==null){if(accounts.size()>=MAX_ACCOUNTS)throw new IllegalArgumentException("The exchange account capacity has been reached.");a=new Account();accounts.put(name,a);}return a;}
    boolean seen(String name,long now){if(now<0)throw new IllegalArgumentException("Invalid exchange activity time.");Account a=account(name);boolean expired=paused(name,now);if(a.lastSeen==now)return false;if(expired){List<Order> pending=new ArrayList<>();for(Order o:a.offers)if(o!=null&&o.active)pending.add(o);pending.sort(Comparator.comparingLong(o->o.id));for(Order o:pending){if(nextId==Long.MAX_VALUE)throw new IllegalArgumentException("Exchange order IDs are exhausted.");o.id=nextId++;o.time=now;}}a.lastSeen=now;changed();return true;}
    boolean paused(String name,long now){Account a=accounts.get(name);return a!=null&&a.lastSeen>=0&&now>=a.lastSeen&&now-a.lastSeen>INACTIVE;}
    Order offer(String name,int slot){slot(slot);Account a=accounts.get(name);return a==null?null:a.offers[slot];}
    Native950GrandExchangeBook copy(){try{return decode(encode());}catch(IOException impossible){throw new IllegalStateException(impossible);}}
    Order submit(String owner,int slot,int item,boolean buy,int quantity,long price,long now,Rules rules,boolean autofill){
        slot(slot);if(item<0||quantity<1||price<1||now<0||rules.limit(item)<1)throw new IllegalArgumentException("That offer is not available.");money(price,quantity);
        seen(owner,now);Account a=account(owner);if(a.offers[slot]!=null)throw new IllegalArgumentException("That exchange slot is still occupied.");
        if(nextId==Long.MAX_VALUE)throw new IllegalArgumentException("Exchange order IDs are exhausted.");
        Order o=new Order();o.id=nextId++;o.owner=owner;o.slot=slot;o.item=item;o.buy=buy;o.quantity=quantity;o.price=price;o.time=now;o.funded=buy?money(price,quantity):0;o.supplied=buy?0:quantity;a.offers[slot]=o;
        match(o,now,rules);if(autofill)synthetic(o,now,rules);changed();return o;
    }
    /** The native amendment quantity is the total including fills. Claims and past execution prices survive. */
    void update(String owner,int slot,long id,int total,long price,long now,Rules rules,boolean autofill){
        Order o=require(owner,slot,id);if(!o.active)throw new IllegalArgumentException("Only active offers can be updated.");
        if(total<o.filled||total<1||price<1)throw new IllegalArgumentException("The new quantity cannot be lower than the quantity already traded.");money(price,total);
        if(total==o.quantity&&price==o.price)return;
        if(o.buy){long delta=money(price,total-o.filled)-o.reserve();if(delta>0)o.funded=add(o.funded,delta);else o.coins=add(o.coins,-delta);}
        else{long delta=(long)total-o.quantity;if(delta>0){o.supplied=Math.addExact(o.supplied,delta);if(o.supplied>Integer.MAX_VALUE)throw new IllegalArgumentException("Collect the outstanding items before expanding this offer.");}else o.items=add(o.items,-delta);}
        if(nextId==Long.MAX_VALUE)throw new IllegalArgumentException("Exchange order IDs are exhausted.");o.id=nextId++;o.quantity=total;o.price=price;o.time=now;
        finish(o,now);if(o.active){match(o,now,rules);if(autofill)synthetic(o,now,rules);}changed();
    }
    private void match(Order incoming,long now,Rules rules){
        if(paused(incoming.owner,now))return;List<Order> candidates=new ArrayList<>();for(Account a:accounts.values())for(Order o:a.offers)
            if(o!=null&&o.active&&!paused(o.owner,now)&&o.buy!=incoming.buy&&o.item==incoming.item
                    &&(incoming.buy?o.price<=incoming.price:o.price>=incoming.price))candidates.add(o);
        candidates.sort((a,b)->{int cmp=Long.compare(a.price,b.price);if(!incoming.buy)cmp=-cmp;return cmp!=0?cmp:Long.compare(a.id,b.id);});
        for(Order resting:candidates){if(!incoming.active)break;Order buyer=incoming.buy?incoming:resting,seller=incoming.buy?resting:incoming;
            int q=Math.min(Math.min(buyer.left(),seller.left()),buyer.owner.equals(seller.owner)?Integer.MAX_VALUE:allowance(buyer.owner,buyer.item,now,rules));if(q<=0)continue;
            long price=buyer.id<seller.id?buyer.price:seller.price;fill(buyer,seller,q,price,now,rules);
        }
    }
    private void fill(Order buyer,Order seller,int quantity,long price,long now,Rules rules){
        long gross=money(price,quantity),tax=rules.tax(seller.item,price,quantity);if(tax<0||tax>gross)throw new IllegalArgumentException("Invalid exchange tax.");
        buyer.coins=add(buyer.coins,money(buyer.price-price,quantity));buyer.items=add(buyer.items,quantity);buyer.gross=add(buyer.gross,gross);buyer.filled+=quantity;
        seller.coins=add(seller.coins,gross-tax);seller.gross=add(seller.gross,gross);seller.tax=add(seller.tax,tax);seller.filled+=quantity;taxRemoved=counter(taxRemoved,tax);
        traded(buyer.item,price);if(!buyer.owner.equals(seller.owner))purchased(buyer.owner,rules.limitKey(buyer.item),quantity,now);finish(buyer,now);finish(seller,now);
    }
    private void synthetic(Order o,long now,Rules rules){
        if(!o.active||paused(o.owner,now))return;long guide=rules.guide(o.item);if(guide<1||(o.buy?o.price<guide:o.price>guide))return;
        int q=o.buy?Math.min(o.left(),allowance(o.owner,o.item,now,rules)):o.left();if(q<=0)return;
        long gross=money(guide,q);if(o.buy){o.coins=add(o.coins,money(o.price-guide,q));o.items=add(o.items,q);o.gross=add(o.gross,gross);purchased(o.owner,rules.limitKey(o.item),q,now);syntheticSold=counter(syntheticSold,gross);}
        else{long tax=rules.tax(o.item,guide,q);if(tax<0||tax>gross)throw new IllegalArgumentException("Invalid exchange tax.");o.coins=add(o.coins,gross-tax);o.gross=add(o.gross,gross);o.tax=add(o.tax,tax);taxRemoved=counter(taxRemoved,tax);syntheticBought=counter(syntheticBought,gross);}
        o.filled+=q;traded(o.item,guide);finish(o,now);
    }
    boolean process(long now,Rules rules,boolean autofill){
        long before=filled();List<Order> open=new ArrayList<>();for(Account a:accounts.values())for(Order o:a.offers)if(o!=null&&o.active)open.add(o);open.sort(Comparator.comparingLong(o->o.id));
        for(Order o:open)if(o.active)match(o,now,rules);if(autofill)for(Order o:open)synthetic(o,now,rules);
        boolean changed=before!=filled();if(changed)changed();return changed;
    }
    private long filled(){long n=0;for(Account a:accounts.values())for(Order o:a.offers)if(o!=null)n+=o.filled;return n;}
    private void finish(Order o,long now){if(o.active&&o.filled==o.quantity){o.active=false;history(o,now);}}
    void cancel(String owner,int slot,long id,long now){Order o=require(owner,slot,id);if(!o.active)return;
        if(o.buy)o.coins=add(o.coins,money(o.price,o.left()));else o.items=add(o.items,o.left());o.active=false;o.cancelled=true;history(o,now);changed();}
    void collected(String owner,int slot,long id,long items,long coins){Order o=require(owner,slot,id);if(items<0||coins<0||items>o.items||coins>o.coins||(items==0&&coins==0))throw new IllegalArgumentException("Nothing could be collected.");o.items-=items;o.coins-=coins;if(o.buy)o.funded-=coins;else o.supplied-=items;if(o.empty())account(owner).offers[slot]=null;changed();}
    private Order require(String name,int slot,long id){Order o=offer(name,slot);if(o==null||o.id!=id)throw new IllegalArgumentException("That exchange offer has changed.");return o;}
    private void history(Order o,long now){if(o.filled==0)return;List<History> h=account(o.owner).history;h.add(0,new History(o,now));while(h.size()>HISTORY)h.remove(h.size()-1);}
    int allowance(String name,int item,long now,Rules rules){int max=rules.limit(item);if(max<1)return 0;Account a=accounts.get(name);Limit l=a==null?null:a.limits.get(rules.limitKey(item));if(l==null||now-l.since>=WINDOW&&now>=l.since)return max;return Math.max(0,max-l.quantity);}
    private void purchased(String name,int item,int quantity,long now){Account a=account(name);a.limits.entrySet().removeIf(e->now>=e.getValue().since&&now-e.getValue().since>=WINDOW);Limit l=a.limits.get(item);if(l==null){if(a.limits.size()>=4096)throw new IllegalArgumentException("Too many active exchange purchase limits.");a.limits.put(item,new Limit(now,quantity));}else l.quantity=Math.addExact(l.quantity,quantity);}
    void changed(){revision=counter(revision,1);}
    static long money(long price,long quantity){if(price<0||quantity<0)throw new IllegalArgumentException("Negative exchange value.");long n;try{n=Math.multiplyExact(price,quantity);}catch(ArithmeticException overflow){throw new IllegalArgumentException("That offer exceeds the exchange money limit.");}if(n>MONEY_MAX)throw new IllegalArgumentException("That offer exceeds the exchange money limit.");return n;}
    static long add(long a,long b){long n;try{n=Math.addExact(a,b);}catch(ArithmeticException bad){throw new IllegalArgumentException("Exchange balance overflow.");}if(a<0||b<0||n>MONEY_MAX)throw new IllegalArgumentException("Exchange balance overflow.");return n;}
    private static long counter(long a,long b){try{return Math.addExact(a,b);}catch(ArithmeticException limit){throw new IllegalArgumentException("The exchange audit counter limit has been reached.");}}
    private static void slot(int n){if(n<0||n>=SLOTS)throw new IllegalArgumentException("Invalid exchange slot.");}
    private static void canonical(String name){if(name==null||!name.equals(Native950Save.canonicalUsername(name)))throw new IllegalArgumentException("Invalid exchange account.");}
    byte[] encode()throws IOException{
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(bytes);out.write(MAGIC);out.writeInt(1);out.writeLong(nextId);out.writeLong(revision);out.writeLong(syntheticBought);out.writeLong(syntheticSold);out.writeLong(taxRemoved);out.writeInt(accounts.size());
        for(Map.Entry<String,Account> entry:accounts.entrySet()){out.writeUTF(entry.getKey());Account a=entry.getValue();out.writeLong(a.lastSeen);out.writeByte(a.favourites.size());for(int id:a.favourites)out.writeInt(id);for(Order o:a.offers){out.writeBoolean(o!=null);if(o==null)continue;out.writeLong(o.id);out.writeLong(o.time);out.writeInt(o.item);out.writeBoolean(o.buy);out.writeInt(o.quantity);out.writeInt(o.filled);out.writeLong(o.price);out.writeLong(o.gross);out.writeLong(o.tax);out.writeLong(o.coins);out.writeLong(o.items);out.writeLong(o.funded);out.writeLong(o.supplied);out.writeBoolean(o.active);out.writeBoolean(o.cancelled);}out.writeByte(a.history.size());for(History h:a.history){out.writeLong(h.id);out.writeLong(h.time);out.writeInt(h.item);out.writeInt(h.quantity);out.writeLong(h.gross);out.writeLong(h.tax);out.writeBoolean(h.buy);out.writeBoolean(h.cancelled);}out.writeInt(a.limits.size());for(Map.Entry<Integer,Limit> l:a.limits.entrySet()){out.writeInt(l.getKey());out.writeLong(l.getValue().since);out.writeInt(l.getValue().quantity);}}
        out.writeInt(recent.size());for(Map.Entry<Integer,List<Long>> row:recent.entrySet()){out.writeInt(row.getKey());out.writeByte(row.getValue().size());for(long price:row.getValue())out.writeLong(price);}
        out.flush();byte[] body=bytes.toByteArray();bytes.write(digest(body));if(bytes.size()>MAX_BYTES)throw new IOException("Exchange ledger capacity exceeded");return bytes.toByteArray();
    }
    static Native950GrandExchangeBook decode(byte[] bytes)throws IOException{
        if(bytes==null)return new Native950GrandExchangeBook();try{if(bytes.length<92||bytes.length>MAX_BYTES)throw new IOException("Exchange ledger size");byte[] body=Arrays.copyOf(bytes,bytes.length-32);if(!MessageDigest.isEqual(digest(body),Arrays.copyOfRange(bytes,body.length,bytes.length)))throw new IOException("Exchange ledger checksum mismatch");DataInputStream in=new DataInputStream(new ByteArrayInputStream(body));byte[] magic=new byte[8];in.readFully(magic);if(!Arrays.equals(magic,MAGIC)||in.readInt()!=1)throw new IOException("Exchange ledger format");Native950GrandExchangeBook b=new Native950GrandExchangeBook();b.nextId=in.readLong();b.revision=in.readLong();b.syntheticBought=in.readLong();b.syntheticSold=in.readLong();b.taxRemoved=in.readLong();if(b.nextId<1||b.revision<1||b.syntheticBought<0||b.syntheticSold<0||b.taxRemoved<0)throw new IOException("Exchange ledger counters");int count=in.readInt();if(count<0||count>MAX_ACCOUNTS)throw new IOException("Exchange account count");Set<Long> ids=new HashSet<>();
            for(int n=0;n<count;n++){String name=in.readUTF();canonical(name);if(b.accounts.containsKey(name))throw new IOException("Duplicate exchange account");Account a=b.account(name);a.lastSeen=in.readLong();if(a.lastSeen< -1)throw new IOException("Exchange activity timestamp");int favs=in.readUnsignedByte();if(favs>18)throw new IOException("Exchange favourite count");for(int f=0;f<favs;f++){int id=in.readInt();if(id<0||a.favourites.contains(id))throw new IOException("Invalid exchange favourite");a.favourites.add(id);}for(int slot=0;slot<SLOTS;slot++)if(in.readBoolean()){Order o=new Order();o.owner=name;o.slot=slot;o.id=in.readLong();o.time=in.readLong();o.item=in.readInt();o.buy=in.readBoolean();o.quantity=in.readInt();o.filled=in.readInt();o.price=in.readLong();o.gross=in.readLong();o.tax=in.readLong();o.coins=in.readLong();o.items=in.readLong();o.funded=in.readLong();o.supplied=in.readLong();o.active=in.readBoolean();o.cancelled=in.readBoolean();validate(o,b.nextId);if(a.lastSeen<0)throw new IOException("Offer without owner activity");if(!ids.add(o.id))throw new IOException("Duplicate exchange order");a.offers[slot]=o;}
                int hcount=in.readUnsignedByte();if(hcount>HISTORY)throw new IOException("Exchange history count");for(int j=0;j<hcount;j++){History h=new History();h.id=in.readLong();h.time=in.readLong();h.item=in.readInt();h.quantity=in.readInt();h.gross=in.readLong();h.tax=in.readLong();h.buy=in.readBoolean();h.cancelled=in.readBoolean();if(h.id<1||h.id>=b.nextId||h.time<0||h.item<0||h.quantity<1||h.gross<0||h.gross>MONEY_MAX||h.tax<0||h.tax>h.gross||h.buy&&h.tax!=0)throw new IOException("Invalid exchange history");a.history.add(h);}int limits=in.readInt();if(limits<0||limits>4096)throw new IOException("Exchange limit count");for(int j=0;j<limits;j++){int item=in.readInt();long since=in.readLong();int q=in.readInt();if(item<0||since<0||q<1||a.limits.put(item,new Limit(since,q))!=null)throw new IOException("Invalid exchange limit");}}
            int prices=in.readInt();if(prices<0||prices>10000)throw new IOException("Exchange price history count");for(int n=0;n<prices;n++){int item=in.readInt(),size=in.readUnsignedByte();if(item<0||size<1||size>10||b.recent.containsKey(item))throw new IOException("Invalid exchange price history");List<Long> rows=new ArrayList<>();for(int j=0;j<size;j++){long price=in.readLong();if(price<1||price>MONEY_MAX)throw new IOException("Invalid exchange trade price");rows.add(price);}b.recent.put(item,rows);}
            if(in.available()!=0)throw new IOException("Trailing exchange ledger bytes");return b;
        }catch(IllegalArgumentException|ArithmeticException bad){throw new IOException("Invalid exchange ledger state",bad);}
    }
    private static void validate(Order o,long next)throws IOException{
        if(o.id<1||o.id>=next||o.time<0||o.item<0||o.quantity<1||o.filled<0||o.filled>o.quantity||o.price<1||o.gross<0||o.gross>MONEY_MAX||o.tax<0||o.tax>o.gross||o.coins<0||o.coins>MONEY_MAX||o.items<0||o.items>Integer.MAX_VALUE||o.funded<0||o.funded>MONEY_MAX||o.supplied<0||o.supplied>Integer.MAX_VALUE||o.active&&(o.cancelled||o.filled==o.quantity)||!o.active&&!o.cancelled&&o.filled!=o.quantity||o.buy&&o.tax!=0)throw new IOException("Invalid exchange order");
        money(o.price,o.quantity);if(o.buy&&(o.supplied!=0||o.items>o.filled||add(o.gross,add(o.coins,o.reserve()))>o.funded))throw new IOException("Invalid exchange buy escrow");if(!o.buy&&(o.funded!=0||(long)o.filled+o.items+(o.active?o.left():0)>o.supplied||o.coins>o.gross-o.tax))throw new IOException("Invalid exchange sale escrow");
    }
    private static byte[] digest(byte[] bytes){try{return MessageDigest.getInstance("SHA-256").digest(bytes);}catch(Exception impossible){throw new AssertionError(impossible);}}
}
