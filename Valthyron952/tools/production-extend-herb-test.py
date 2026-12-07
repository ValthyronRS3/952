from pathlib import Path
p=Path('tools/Native950HerbloreBagAcceptance.java');s=p.read_text(encoding='latin1')
s=s.replace('capacity(f);transactions(f);harvest(f);bank(f);saved(f);','capacity(f);transactions(f);harvest(f);bank(f);saved(f);shop(f);')
pos=s.rfind('\n}')
s=s[:pos]+'''
    private static void shop(Native950ProductionUiAcceptance.Fixture f){
        Native950DndHerbyWerby h=new Native950DndHerbyWerby();
        reset(f);f.clear();f.give(48053,400);
        check(!h.buy(f.player,Native950DndHerbyWerby.Offer.BAG_UPGRADE)&&f.amount(48053)==400,"Upgrade requires purchased bag and preserves currency");
        f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){return false;}});
        check(!h.buy(f.player,Native950DndHerbyWerby.Offer.BAG)&&f.amount(48053)==400&&f.amount(48056)==0&&!Native950DndHerbyWerby.owned(f.player,Native950DndHerbyWerby.Offer.BAG),"Shop delivery veto preserves200 herbs and ownership");
        f.player.getControlerManager().removeControlerWithoutCheck();
        int currency=f.slot(48053);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){f.player.getInventory().items.set(currency,new Item(48053,400));return true;}});
        check(!h.buy(f.player,Native950DndHerbyWerby.Offer.BAG)&&f.amount(48053)==400&&f.amount(48056)==0,"Replaced currency invalidates exact shop snapshot");
        f.player.getControlerManager().removeControlerWithoutCheck();
        check(h.buy(f.player,Native950DndHerbyWerby.Offer.BAG)&&f.amount(48053)==200&&f.amount(48056)==1,"Bag purchase atomically debits200 and grants bag");
        check(!h.buy(f.player,Native950DndHerbyWerby.Offer.BAG)&&f.amount(48053)==200&&f.amount(48056)==1,"Unique bag refuses repeat purchase");
        f.give(200,50);Native950HerbloreBag.fill(anchor(f));
        check(h.buy(f.player,Native950DndHerbyWerby.Offer.BAG_UPGRADE)&&f.amount(48053)==0&&Native950HerbloreBag.state(f.player).capacity()==100&&Native950Dnd.get(f.player,"herbbag.199")==50,"200-herb upgrade preserves exact existing custody");
        f.give(48053,200);check(!h.buy(f.player,Native950DndHerbyWerby.Offer.BAG_UPGRADE)&&f.amount(48053)==200,"Upgrade purchased only once");
        reset(f);f.clear();f.give(48053,100);f.give(229,27);
        check(h.buy(f.player,Native950DndHerbyWerby.Offer.HERBLORE_LAMP)&&f.amount(48053)==0&&f.amount(37716)==1,"Ordinary reward uses slot released by complete currency debit");
        reset(f);f.clear();f.give(48053,200);f.give(229,27);
        check(!h.buy(f.player,Native950DndHerbyWerby.Offer.HERBLORE_LAMP)&&f.amount(48053)==200&&f.amount(37716)==0,"Partial currency debit cannot lose herbs on full-backpack reward");
        f.clear();f.give(48053,100);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){Native950Dnd.put(f.player,"another.dnd.state",99);return true;}});
        check(!h.buy(f.player,Native950DndHerbyWerby.Offer.HERBLORE_LAMP)&&f.amount(48053)==100&&f.amount(37716)==0&&Native950Dnd.get(f.player,"another.dnd.state")==99,"Controller change to D&D save prevents stale shop overwrite");
        f.player.getControlerManager().removeControlerWithoutCheck();
    }
'''+s[pos:]
p.write_bytes(s.replace('\n','\r\n').encode('latin1'))
