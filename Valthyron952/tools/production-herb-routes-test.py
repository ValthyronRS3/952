from pathlib import Path
p=Path('tools/Native950HerbloreBagAcceptance.java');s=p.read_text(encoding='latin1')
s=s.replace('saved(f);shop(f);','saved(f);shop(f);ui(f);pickup(f);destroy(f);merchant(f);bankMenu();')
pos=s.rfind('\n}')
s=s[:pos]+'''
    private static void button(Native950ProductionUiAcceptance.Fixture f,int component,int slot,int id,int op){
        int[] codes={18,122,89,100,81,126,49,66,31,59};int hash=(185<<16)|component;
        io.netty.buffer.ByteBuf b=io.netty.buffer.Unpooled.buffer(10);b.writeByte((codes[op-1]+f.clientCipher.getAsInt())&255);b.writeMedium(id);
        b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);b.writeShort(slot);f.send(b);
    }
    private static void ui(Native950ProductionUiAcceptance.Fixture f){
        reset(f);f.give(200,7);f.run(2);f.button(48056,1);f.run(2);
        check(Native950Dnd.get(f.player,"herbbag.199")==7&&f.amount(200)==0,"Encrypted backpack Fill routes through original D&D module into exact bag");
        f.button(48056,3);f.run(1);
        check(Native950HerbloreBagUi.opened(f.player)&&f.player.getInterfaceManager().getInterfaceParentId(185)==((1477<<16)|736),"Encrypted Inspect mounts native Herb bag185 in central host");
        button(f,18,1,199,1);check(f.amount(199)==1&&Native950Dnd.get(f.player,"herbbag.199")==6,"Native dynamic child1 Withdraw returns one guam");
        button(f,18,0,199,1);button(f,18,1,203,1);
        check(f.amount(199)==1&&f.amount(203)==0&&Native950Dnd.get(f.player,"herbbag.199")==6,"Forged background and mismatched herb claims preserve custody");
        button(f,18,1,199,2);check(f.amount(199)==7&&Native950Dnd.get(f.player,"herbbag.199")==0,"Native child1 Withdraw-all returns remaining six");
        button(f,5,-1,-1,1);check(f.amount(199)==0&&Native950Dnd.get(f.player,"herbbag.199")==7,"Native Deposit all uses component5");
        button(f,4,-1,-1,1);check(f.amount(199)==7&&Native950Dnd.get(f.player,"herbbag.199")==0,"Native Withdraw all uses component4");
        button(f,5,-1,-1,1);int slot=f.slot(48056);f.player.getInventory().items.set(slot,new Item(48056));
        button(f,4,-1,-1,1);check(f.amount(199)==0&&Native950Dnd.get(f.player,"herbbag.199")==7&&!Native950HerbloreBagUi.opened(f.player),"Swapped selected bag closes stale native window without output");
        f.run(2);f.button(48056,3);button(f,8,-1,-1,1);
        check(!Native950HerbloreBagUi.opened(f.player),"Native close component8 removes owned window");
        f.run(2);f.button(48056,3);f.player.setLocation(new com.rs.game.WorldTile(f.player.getX()+1,f.player.getY(),f.player.getPlane()));f.run(1);
        check(!Native950HerbloreBagUi.opened(f.player),"Movement retires the exact bag inspection view");
    }
    private static void pickup(Native950ProductionUiAcceptance.Fixture f){
        reset(f);f.give(229,27);com.rs.game.item.floor.FloorItem item=com.rs.game.World.addGroundItem(new Item(199),new com.rs.game.WorldTile(f.player),f.player,true,60,2,60,false);
        check(Native950GroundPickup.take(f.player,Native950Skilling.containers(f.player),item).moved==1&&Native950Dnd.get(f.player,"herbbag.199")==1&&f.amount(199)==0,"Actual ground Take automatically stores unnoted herb with full backpack");
        check(Native950GroundPickup.take(f.player,Native950Skilling.containers(f.player),item).moved==0,"Stale ground Take cannot duplicate bag herb");
        item=com.rs.game.World.addGroundItem(new Item(200),new com.rs.game.WorldTile(f.player),f.player,true,60,2,60,false);
        check(Native950GroundPickup.take(f.player,Native950Skilling.containers(f.player),item).moved==0&&Native950Dnd.get(f.player,"herbbag.199")==1,"Noted ground herb does not bypass full backpack through bag");com.rs.game.World.removeGroundItem(item);
        Native950Dnd.put(f.player,"herbbag.199",50);item=com.rs.game.World.addGroundItem(new Item(199),new com.rs.game.WorldTile(f.player),f.player,true,60,2,60,false);
        check(Native950GroundPickup.take(f.player,Native950Skilling.containers(f.player),item).moved==0&&Native950Dnd.get(f.player,"herbbag.199")==50,"Full compartment plus full backpack preserves ground herb");com.rs.game.World.removeGroundItem(item);
    }
    private static void destroy(Native950ProductionUiAcceptance.Fixture f){
        reset(f);int slot=f.slot(48056);Native950InventoryDestroy.Offer offer=Native950InventoryDestroy.offer(f.player,Native950Skilling.containers(f.player),slot,48056,"Destroy");
        check(offer.plan!=null,"Empty Herb bag offers normal Destroy confirmation");Native950Dnd.put(f.player,"herbbag.199",1);
        check(Native950InventoryDestroy.offer(f.player,Native950Skilling.containers(f.player),slot,48056,"Destroy").plan==null,"Nonempty Herb bag cannot open Destroy");
        Native950InventoryDestroy.destroy(f.player,Native950Skilling.containers(f.player),offer.plan,false);
        check(f.amount(48056)==1&&Native950Dnd.get(f.player,"herbbag.199")==1,"Adding herbs after Destroy offer invalidates final destruction");
    }
    private static void bankMenu(){try(Native950BankAcceptance.Fixture f=new Native950BankAcceptance.Fixture()){
        f.seed(0,new Item(995,1));f.player.getInventory().items.set(0,new Item(48056));Native950Dnd.put(f.player,"herbbag.199",17);f.nextTick();f.nextTick();
        long failures=f.input.snapshot().handlerFailures;f.button(15,0,48056,8);f.nextTick();
        check(f.input.snapshot().handlerFailures==failures&&Native950Dnd.get(f.player,"herbbag.199")==0&&f.player.getBank().getNumberOf(199)==17&&f.player.getInventory().getItem(0).getId()==48056,"Actual bank backpack operation8 empties herbs and keeps bag");
    }}
    private static void merchant(Native950ProductionUiAcceptance.Fixture f)throws Exception{
        reset(f);f.clear();f.give(48053,500);
        com.rs.game.npc.NPC npc=com.rs.game.npc.NPC.createNative950Diagnostic(26448,new com.rs.game.WorldTile(f.player.getX()+1,f.player.getY(),f.player.getPlane()));
        Native950World.getInstance().addAuthoredNpc(npc,null,0);Native950NpcView view=new Native950NpcView(null,npc);
        java.lang.reflect.Field field=Native950Interactions.class.getDeclaredField("npcView");field.setAccessible(true);field.set(f.input,view);view.synchronize(f.player,f.channel,15,true);f.drain();
        try{
            clickElder(f,npc);f.response(1188,23);f.run(1);
            check(f.amount(48056)==1&&f.amount(48053)==300,"Encrypted elder Open shop then bag choice buys200-herb bag");
            clickElder(f,npc);f.response(1188,28);f.response(1188,8);f.run(1);
            check(Native950HerbloreBag.state(f.player).capacity()==100&&f.amount(48053)==100,"Encrypted shop More then upgrade debits200 without replacing bag");
            f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){return false;}});
            clickElder(f,npc);f.response(1188,8);f.run(1);
            check(f.amount(37716)==0&&f.amount(48053)==100,"Actual elder ordinary reward delivery veto preserves100 currency");
            f.player.getControlerManager().removeControlerWithoutCheck();clickElder(f,npc);f.response(1188,8);f.run(1);
            check(f.amount(37716)==1&&f.amount(48053)==0,"Actual elder ordinary lamp purchase succeeds after veto removed");
            Native950Dnd.put(f.player,"herbbag.199",14);f.clear();Native950DndHerbyWerby h=new Native950DndHerbyWerby();
            check(h.reclaimBag(f.player,npc)&&f.amount(48056)==1&&Native950Dnd.get(f.player,"herbbag.199")==14,"Actual nearby elder replacement keeps stored herb custody");
            check(!h.reclaimBag(f.player,npc)&&f.amount(48056)==1,"Repeated reclaim cannot duplicate bag");
        }finally{f.player.getControlerManager().removeControlerWithoutCheck();npc.finish();field.set(f.input,null);view.close();}
    }
    private static void clickElder(Native950ProductionUiAcceptance.Fixture f,com.rs.game.npc.NPC npc){
        io.netty.buffer.ByteBuf b=io.netty.buffer.Unpooled.buffer(4);b.writeByte((27+f.clientCipher.getAsInt())&255);b.writeByte(0);b.writeByte(npc.getIndex()>>>8);b.writeByte(npc.getIndex()+128);f.send(b);f.run(3);
        check(f.player.getDialogueManager().hasDialogue(),"Native elder option3 opens reward dialogue");
    }
'''+s[pos:]
p.write_bytes(s.replace('\n','\r\n').encode('latin1'))
