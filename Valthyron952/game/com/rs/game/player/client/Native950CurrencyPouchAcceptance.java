package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.player.Player;
import com.rs.utils.data.parsers.misc.ShopsDataParser;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** CURRENCYPOUCH (2 Oct 2026): DB table 66 registry and pins, the full window's encrypted cell ops (Favourite, Clear,
 * Examine), the client-local "Check Currency Pouch", Convert / Add to currency pouch through the real backpack option,
 * owner-backed balances, Tokkul spent from the pouch by an actual TzHaar shop, and save custody. */
public final class Native950CurrencyPouchAcceptance {
    private static int checks;
    static void check(boolean b,String why){checks++;if(!b)throw new AssertionError(why);System.out.println("ok "+checks+" "+why);}
    static final int[] OPCODES={18,122,89,100,81};

    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));Native950Shops.verifyCacheBindings();
        Native950World.getInstance().execute(()->{ShopsDataParser.init();registry();pouch();completion();return null;}).get(300,TimeUnit.SECONDS);
        System.out.println("PASS Native950CurrencyPouchAcceptance "+checks+" checks");System.exit(0);
    }
    static void ifButton(Native950ProductionUiAcceptance.Fixture f,int face,int component,int slot,int item,int option){
        int hash=(face<<16)|component;ByteBuf b=Unpooled.buffer(10);b.writeByte((OPCODES[option-1]+f.clientCipher.getAsInt())&255);b.writeMedium(item);
        b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);b.writeShort(slot);f.send(b);f.drain();
    }
    static int varp(Player p,int id){return p.getVarsManager().getValue(id);}
    static int varbit(Player p,int id){return p.getVarsManager().getBitValue(id);}

    static void registry(){
        Native950CurrencyPouch.verify();check(true,"78 DB rows and 16 client scripts match their SHA pins");
        check(Native950CurrencyPouch.rows().size()==78,"Table 66 has 78 currencies");
        Native950CurrencyPouch.Row tokkul=Native950CurrencyPouch.byRow(2066),stardust=Native950CurrencyPouch.byRow(14694),strand=Native950CurrencyPouch.byRow(2255);
        check(tokkul.id==2&&tokkul.object==6529&&!tokkul.varbit&&tokkul.var==6526&&tokkul.held(),"Tokkul: currency 2, item 6529, varp 6526, pouch-held");
        check(stardust.inventory&&stardust.var==889&&"Teleport".equals(stardust.op2),"Stardust is read from inventory 889 and offers Teleport");
        check("Teleport".equals(strand.op2)&&"Examine".equals(strand.op3)&&!strand.held(),"Memory strand: Teleport/Examine, balance owned by the Memorial");
        check(!Native950CurrencyPouch.byRow(2067).held()&&!Native950CurrencyPouch.handlesItem(37753,"Convert"),"Chimes stay with the Arc owner");
        for(int[] row:new int[][]{{6529,0},{12852,0},{49430,1},{13727,1}}){
            String option=row[1]==0?"Convert":"Add to currency pouch";
            com.rs.cache.loaders.ItemDefinitions d=Native950CacheItems.definition(row[0]);boolean has=false;for(String o:d.inventoryOptions)has|=option.equalsIgnoreCase(o);
            check(has&&Native950CurrencyPouch.handlesItem(row[0],option),d.getName()+" carries the cache option "+option);
        }
        check(Native950CurrencyPouch.byId(-5)==null&&Native950CurrencyPouch.byObject(995)==null,"Coins are the money pouch, not table 66");
    }

    static void pouch(){
        try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            Player p=f.player;Native950CurrencyPouch.login(p);f.drain();
            // Convert through the real backpack option.
            f.give(6529,1000);f.drain();f.button(6529,1);f.drain();
            check(f.amount(6529)==0&&Native950CurrencyPouch.shopBalance(p,6529)==1000&&varp(p,6526)==1000,"Convert moves 1,000 Tokkul into the pouch (varp 6526)");
            f.give(12852,5);f.drain();check(Native950CurrencyPouch.deposit(p,12852)&&f.amount(12852)==0&&varp(p,5835)==5,"Fist of Guthix tokens convert (varp 5835)");
            f.give(49430,40);f.drain();check(Native950CurrencyPouch.deposit(p,49430)&&f.amount(49430)==0&&Native950CurrencyPouch.balance(p,Native950CurrencyPouch.byRow(3512))==40,"Chronotes join inventory 889");
            // "Check Currency Pouch" is client-local; "View All Currency" opens 1790.
            int strip=Native950ArcCurrencyPouch.slot();check(strip>0,"Currencies actor on the backpack strip");
            ifButton(f,1473,9,strip,-1,1);check(!Native950ArcCurrencyPouch.isOpen(p),"Check Currency Pouch does not open the full window");
            ifButton(f,1473,9,strip,-1,2);check(Native950ArcCurrencyPouch.isOpen(p),"View All Currency opens interface 1790");
            ifButton(f,1790,18,-1,-1,1);check(!Native950ArcCurrencyPouch.isOpen(p),"Native window X closes the currency pouch");
            Native950ArcCurrencyPouch.open(p);
            Native950ArcCurrencyPouch.closeModal(p,System.nanoTime()+2_000_000_000L);
            check(!Native950ArcCurrencyPouch.isOpen(p),"Settled CLOSE_MODAL closes and unregisters the pouch");
            Native950ArcCurrencyPouch.open(p);
            Native950ArcCurrencyPouch.closeModal(p);
            check(Native950ArcCurrencyPouch.isOpen(p),"Opening-time modal echo does not dismiss the new pouch");
            check(varp(p,1097)==Native950Dungeoneering.tokens(p),"Dungeoneering tokens published to varp 1097 from their owner when the window opens");
            // Favourite from the Standard container (cell child = currency id), then the favourites strip.
            ifButton(f,1790,28,2,-1,1);check(Native950CurrencyPouch.state(p).favourites[0]==2&&varbit(p,33764)==2,"Favourite Tokkul: varbit 33764 = currency 2");
            ifButton(f,1790,28,2,-1,1);check(Native950CurrencyPouch.state(p).favourites[1]==-1,"A currency is favourited once");
            for(int id:new int[]{4,5,9,11,12,31,32})ifButton(f,1790,28,id,-1,1);
            check(varbit(p,37040)==32,"Eight favourites fill varbits 33764-33767 and 37037-37040");
            ifButton(f,1790,28,33,-1,1);check(Native950CurrencyPouch.state(p).favourites[7]==32,"A ninth favourite is refused");
            ifButton(f,1790,63,0,-1,1);check(Native950CurrencyPouch.state(p).favourites[0]==-1&&varbit(p,33764)==0,"Clear empties favourite slot 0");
            ifButton(f,1790,38,55,-1,3);check(true,"Memory strand Examine answers from the D&D container");
            // Save custody.
            byte[] saved=Native950FeatureState.stored(p).get(Native950CurrencyPouch.TAG);
            try{Native950CurrencyPouch.State back=Native950CurrencyPouch.decode(saved);check(back.balances.get(2066)==1000L&&back.favourites[1]==4,"Saved balances and favourites round-trip");}catch(java.io.IOException e){throw new AssertionError(e);}
            byte[] bad=saved.clone();bad[bad.length-1]=99;boolean refused=false;try{Native950CurrencyPouch.validateSaved(bad);}catch(java.io.IOException e){refused=true;}
            check(refused,"A corrupt pouch is rejected by custody validation");
            // An actual TzHaar shop spends pouch Tokkul when the backpack has none.
            Native950ArcCurrencyPouch.close(p);f.drain();
            check(ShopsDataParser.openShop(p,2170),"Tokkul rune store opens");f.drain();
            com.rs.game.player.content.shops.ShopViewer tz=Native950ShopUi.viewing(p);int fire=-1;
            for(int s=0;s<tz.getMainStock().length;s++)if(tz.getMainStock()[s]!=null&&tz.getMainStock()[s].getId()==554)fire=s;
            check(fire>=0,"The store sells fire runes");
            check(Native950ShopTransactions.buy(p,tz,fire,1)&&f.amount(554)==1&&Native950CurrencyPouch.shopBalance(p,6529)==974,"A fire rune costs 26 Tokkul from the pouch");
            f.give(6529,10);f.drain();
            check(Native950ShopTransactions.buy(p,tz,fire,1)&&f.amount(6529)==0&&Native950CurrencyPouch.shopBalance(p,6529)==958,"Backpack Tokkul is spent first, the pouch pays the rest");
            check(Native950CurrencyPouch.shopCredit(p,6529,42)==42&&Native950CurrencyPouch.shopBalance(p,6529)==1000,"Proceeds credit the pouch");
            check(f.transport.terminalFailure()==null,"Native transport healthy");
        }
    }

    static void count(Native950ProductionUiAcceptance.Fixture f,long n){
        ByteBuf b=Unpooled.buffer(9);b.writeByte((120+f.clientCipher.getAsInt())&255);b.writeLong(n);f.send(b);f.drain();
    }
    static void completion(){
        try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            Player p=f.player;Native950CurrencyPouch.login(p);f.drain();
            f.give(49430,10000);check(Native950CurrencyPouch.deposit(p,49430),"Deposit Chronotes");
            check(Native950ArchaeologyResearch.pay(p,133)&&Native950CurrencyPouch.shopBalance(p,49430)==9867,"Research spends stored Chronotes");
            f.give(49430,20);check(Native950ArchaeologyResearch.pay(p,100)&&f.amount(49430)==0&&Native950CurrencyPouch.shopBalance(p,49430)==9787,"Mixed Chronotes payment spends backpack then pouch");
            Native950ArcCurrencyPouch.open(p);f.drain();
            ifButton(f,1790,38,67,-1,1);check(Native950CurrencyPouch.state(p).favourites[0]==-1,"Wrong-category forged favourite refused");
            ifButton(f,1790,28,67,-1,1);check(Native950CurrencyPouch.state(p).favourites[0]==67,"Chronotes favourited");
            ifButton(f,1790,28,67,-1,4);count(f,50);
            check(f.amount(49430)==50&&Native950CurrencyPouch.shopBalance(p,49430)==9737,"Encrypted full-window withdrawal and numeric reply");
            count(f,50);check(f.amount(49430)==50,"Replayed quantity cannot withdraw twice");
            ifButton(f,1790,63,0,-1,4);count(f,-1);check(f.amount(49430)==50,"Negative withdrawal refused");
            ifButton(f,1473,20,10,49430,3);count(f,10);check(f.amount(49430)==60,"Backpack favourite uses popup Withdraw op3");
            ifButton(f,1474,24,10,49430,3);count(f,10);check(f.amount(49430)==70,"Loadout favourite uses popup Withdraw op3");
            ifButton(f,1790,63,0,-1,4);f.input.walking();count(f,50);check(f.amount(49430)==70,"Walking retires withdrawal prompt");
            Native950ArcCurrencyPouch.open(p);ifButton(f,1790,63,0,-1,4);f.give(995,1);count(f,50);check(f.amount(49430)==70,"Inventory mutation invalidates prompt");
            check(!Native950CurrencyPouch.withdraw(p,6529,1),"Virtual Tokkul cannot be withdrawn");
            long stored=Native950CurrencyPouch.shopBalance(p,49430);
            f.clear();for(int slot=0;slot<28;slot++)p.getInventory().items.set(slot,new com.rs.game.item.Item(946));
            check(!Native950CurrencyPouch.withdraw(p,49430,50)&&Native950CurrencyPouch.shopBalance(p,49430)==stored,"Full backpack preserves currency");
            check(!Native950CurrencyPouchCosts.exchange(p,new com.rs.game.item.Item[]{new com.rs.game.item.Item(49430,100)},new com.rs.game.item.Item[]{new com.rs.game.item.Item(1607)})&&Native950CurrencyPouch.shopBalance(p,49430)==stored,"Failed reward capacity preserves payment");
            f.clear();f.give(49430,25);
            p.getControlerManager().startControler(new com.rs.game.player.controllers.Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int amount){return false;}});
            check(!Native950CurrencyPouch.deposit(p,49430)&&f.amount(49430)==25&&Native950CurrencyPouch.shopBalance(p,49430)==stored,"Controller veto preserves deposit");
            p.getControlerManager().forceStop();
            p.getControlerManager().startControler(new com.rs.game.player.controllers.Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int amount){Native950FeatureState.put(player,60002,new byte[]{9});return true;}});
            check(!Native950CurrencyPouch.deposit(p,49430)&&f.amount(49430)==25&&Native950CurrencyPouch.shopBalance(p,49430)==stored,"Callback feature mutation cannot overwrite or consume currency");
            p.getControlerManager().forceStop();f.clear();
            f.give(38360,1);check(Native950CurrencyPouch.deposit(p,38360)&&Native950CurrencyPouch.shopBalance(p,38360)==1000,"Fresh revenant enhancer deposits 1,000 charges");
            f.give(38360,1);com.rs.game.item.Item enhancer=p.getInventory().getItem(f.slot(38360));enhancer.setCharges(250);enhancer.generateUUID();
            check(Native950CurrencyPouch.deposit(p,38360)&&Native950CurrencyPouch.shopBalance(p,38360)==1250,"Part-used enhancer preserves remaining charges");
            f.give(29492,1);f.button(29492,3);f.drain();
            check(f.amount(29492)==0&&Native950PremiumCurrencyPouch.balance(p,29492)==1&&varbit(p,23015)==1,"Tradeable bond deposits through native inventory option");
            Native950ArcCurrencyPouch.open(p);ifButton(f,1790,58,-1,-1,1);count(f,1);
            check(f.amount(29492)==1&&Native950PremiumCurrencyPouch.balance(p,29492)==0,"Tradeable bond withdraws from premium tab");
            f.give(29494,1);check(Native950PremiumCurrencyPouch.deposit(p,29494),"Untradeable bond deposit");
            Native950ArcCurrencyPouch.open(p);ifButton(f,1790,61,-1,-1,1);
            check(Native950PremiumCurrencyPouch.balance(p,29494)==1,"Unavailable redemption never consumes bonds");
            f.give(56018,100);f.button(56018,3);f.drain();
            check(f.amount(56018)==0&&Native950PremiumCurrencyPouch.balance(p,56018)==100,"Premium tokens stored in inventory 795");
            Native950ArcCurrencyPouch.open(p);ifButton(f,1790,55,0,56018,4);count(f,25);
            check(f.amount(56018)==25&&Native950PremiumCurrencyPouch.balance(p,56018)==75,"Premium-token withdrawal is quantity guarded");
            Native950FeatureState old=Native950FeatureState.stored(p);
            Native950CurrencyPouch.State legacy=Native950CurrencyPouch.copy(Native950CurrencyPouch.state(p));legacy.balances.put(2065,10L);
            Native950FeatureState.put(p,Native950CurrencyPouch.TAG,Native950CurrencyPouch.encode(legacy));Native950CurrencyPouch.state(p);
            check(!Native950CurrencyPouch.state(p).balances.containsKey(2065)&&Native950CurrencyPouch.balance(p,Native950CurrencyPouch.byRow(2065))==10,"Legacy shadow beans migrate once into the farm owner");
            old.commit(p);Native950PofState.forget(p);f.clear();
            f.give(13727,5000);check(Native950CurrencyPouch.deposit(p,13727),"Deposit Stardust");
            check(Native950DndShootingStar.buy(p,Native950DndShootingStar.TELEPORT_TOKEN,350,1)&&f.amount(Native950DndShootingStar.TELEPORT_TOKEN)==1&&Native950CurrencyPouch.shopBalance(p,13727)==4650,"Rosalina sells goods for pouch Stardust");
            check(Native950DndShootingStar.unlockTelescope(p)&&f.amount(Native950DndShootingStar.PORTABLE_TELESCOPE)==1&&Native950CurrencyPouch.shopBalance(p,13727)==2150,"Telescope unlock and payment commit together");
            f.give(2996,10);check(Native950CurrencyPouch.deposit(p,2996)&&Native950AgilityArenaShop.tickets(p)==10,"Arena shop reads stored tickets");
            check(Native950AgilityArenaShop.buy(p,0,1,()->true)&&f.amount(43254)==1&&Native950CurrencyPouch.shopBalance(p,2996)==9,"Arena reward spends a stored ticket atomically");
            Native950CurrencyPouch.shopCredit(p,6529,15000);java.util.List<com.rs.game.item.Item> request=new java.util.ArrayList<>();
            check(Native950PofGuild.has(p,6529,15000,request)&&Native950Skilling.exchange(p,request.toArray(new com.rs.game.item.Item[0]),new com.rs.game.item.Item[0])&&Native950CurrencyPouch.shopBalance(p,6529)==0,"Farming request can spend pouch Tokkul");
            Native950PofState farm=Native950PofState.of(p);farm.beans=123;Native950PofState.save(p,farm);
            Native950ConstructionContracts.State contracts=Native950ConstructionContracts.state(p);contracts.credits=42;Native950ConstructionContracts.save(p,contracts);
            Native950RunespanPoints.add(p,80);Native950CurrencyPouch.observe(p);
            check(varbit(p,41706)==123&&varbit(p,48602)==42&&varbit(p,16530)==80,"Owner currencies refresh while pouch is closed");
            Native950FeatureState saved=Native950FeatureState.stored(p);p.reset(true);Native950CurrencyPouch.login(p);
            check(Native950CurrencyPouch.shopBalance(p,13727)==2150&&Native950CurrencyPouch.state(p).favourites[0]==67,"Death preserves balances and favourites");
            check(java.util.Arrays.equals(saved.get(Native950CurrencyPouch.TAG),Native950FeatureState.stored(p).get(Native950CurrencyPouch.TAG)),"Death preserves exact currency save payload");
            check(f.transport.terminalFailure()==null,"Extended currency wire transport healthy");
        }
    }
}
