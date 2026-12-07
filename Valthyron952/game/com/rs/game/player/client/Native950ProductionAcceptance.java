package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Actual paired-cache, encrypted input, ordinary ActionManager and native XP/save acceptance. */
public final class Native950ProductionAcceptance {
    private static int frames,ticks;
    public static void main(String[] args)throws Exception {
        require(args.length==1,"Usage: Native950ProductionAcceptance <950-flat-cache>");
        require(NativeCacheVerification.isEnforced(),"Cache verification must remain enabled");
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{
            for(Native950Production.Recipe recipe:Native950Production.recipes())
                require(Native950Production.verified(recipe),"Unverified actual950 recipe: "+recipe.label);
            try(Fixture f=new Fixture()){check(f);}
            return null;
        }).get(120,TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed()==0,"World scheduler failed");
        System.out.println("PASS: "+Native950Production.recipes().size()+" pinned recipes, "+ticks+" original engine ticks, "+frames+" decoded encrypted950 frames; no account file, listener or authentication");
        System.out.println("LIMIT: menu pixels and animation rendering still require the real client.");
    }
    private static void check(Fixture f) {
        f.give(946,1);f.give(1511,3);
        double fletching=f.xp(Skills.FLETCHING);
        f.use(946,1511);f.response(1188,12); // malformed non-row must not consume the published choices
        require(!f.player.getActionManager().hasSkillWorking(),"Malformed response started production");
        f.select(52);f.choose(3); // Shafts, Make-all; only three logs exist, so three batches.
        f.run(30);
        //950 record52: one log gives15 shafts at level1 (wiki: Shaft).
        require(f.amount(1511)==0&&f.amount(52)==45&&f.amount(946)==1,"Make-all must stop after three logs and retain knife");
        require(f.xp(Skills.FLETCHING)>fletching&&f.hasStat(Skills.FLETCHING),"Fletching UPDATE_STAT/XP missing");
        require(!f.player.getActionManager().hasSkillWorking(),"Exhausted production action stayed active");
        double stopped=f.xp(Skills.FLETCHING);f.choose(3);f.run(6);
        require(f.amount(52)==45&&f.xp(Skills.FLETCHING)==stopped,"Retired quantity response repeated production");
        System.out.println("PASS: encrypted69 use -> native1188 product/quantity -> original action loop -> bounded material use, retained tool, UPDATE_STAT; malformed/stale dialogue refused");

        f.give(1511,1);f.use(1511,946);f.select(52);f.choose(2);f.input.walking();f.run(8);
        require(f.amount(1511)==1&&f.amount(52)==45&&f.xp(Skills.FLETCHING)==stopped,"Walking before first action tick awarded items/XP");
        f.use(946,1511);f.input.walking();f.select(52);f.choose(0);f.run(8);
        require(f.amount(1511)==1&&f.amount(52)==45,"Closed product menu accepted delayed dialogue");
        f.level(Skills.FLETCHING,10);
        f.button(1511,1);knife(f);f.select(9440);f.choose(0);f.run(10); // SKILLS15 fletching: a log's Craft opens the retail Choose a tool first (wiki Fire/Bonfire)
        require(f.amount(9440)==1&&f.amount(1511)==0,"Craft option did not make wooden stock");
        System.out.println("PASS: reversed item use, walking cancels action/menu, native Craft option, grid product selection and Make1");

        f.give(314,15);f.use(52,314);f.select(53);f.choose(0);f.run(10);
        require(f.amount(52)==30&&f.amount(314)==0&&f.amount(53)==15,"Headless-arrow batch quantities wrong");
        f.give(39,15);f.use(39,53);f.select(882);f.choose(0);f.run(10);
        require(f.amount(53)==0&&f.amount(39)==0&&f.amount(882)==15,"Bronze-arrow batch quantities wrong");
        System.out.println("PASS: two stack inputs atomically produce original15-item arrow batches");

        f.give(1755,1);f.give(1623,1);double crafting=f.xp(Skills.CRAFTING);
        f.use(1755,1623);f.choose(0);f.choose(0);f.run(8);
        require(f.amount(1623)==1&&f.amount(1607)==0&&f.xp(Skills.CRAFTING)==crafting,"Level1 crafted a level20 sapphire");
        f.level(Skills.CRAFTING,20);crafting=f.xp(Skills.CRAFTING);
        f.use(1623,1755);f.choose(0);f.choose(0);f.run(10);
        require(f.amount(1623)==0&&f.amount(1607)==1&&f.amount(1755)==1&&f.xp(Skills.CRAFTING)>crafting&&f.hasStat(Skills.CRAFTING),"Gem conversion/tool/XP failed");
        System.out.println("PASS: cache-backed gem recipe preserves original level gate, chisel and Crafting XP");

        f.level(Skills.HERBLORE,3);f.give(199,1);double herb=f.xp(Skills.HERBLORE);
        f.button(199,1);f.run(8);
        require(f.amount(199)==0&&f.amount(249)==1&&f.xp(Skills.HERBLORE)>herb,"Clean option did not use original herb action/XP");
        f.give(227,1);f.use(249,227);f.choose(0);f.choose(0);f.run(8);
        require(f.amount(249)==0&&f.amount(227)==0&&f.amount(91)==1,"Unfinished guam potion conversion failed");
        f.give(221,1);herb=f.xp(Skills.HERBLORE);f.use(221,91);f.choose(0);f.choose(0);f.run(8);
        require(f.amount(91)==0&&f.amount(221)==0&&f.amount(121)==1&&f.xp(Skills.HERBLORE)>herb&&f.hasStat(Skills.HERBLORE),"Attack potion conversion/XP failed");
        f.give(233,1);f.give(1973,1);herb=f.xp(Skills.HERBLORE);double cooking=f.xp(Skills.COOKING);
        f.use(233,1973);f.choose(0);f.choose(0);f.run(8);
        //950 files chocolate grinding as a Cooking record (param2640=16, 2696=16, 2697=10), so no Herblore XP.
        require(f.amount(1973)==0&&f.amount(1975)==1&&f.amount(233)==1&&f.xp(Skills.HERBLORE)==herb&&f.xp(Skills.COOKING)>cooking,"Chocolate grind quantities/tool/Cooking XP failed");
        System.out.println("PASS: Clean -> unfinished potion -> attack potion, original XP and zero-XP ingredient grinding");

        Native950Save save=Native950PlayerBinder.capture(f.player,f.input.saveSnapshot(),System.currentTimeMillis());
        for(int skill:new int[]{Skills.FLETCHING,Skills.CRAFTING,Skills.HERBLORE})
            require(save.skills().xp(skill)==f.xp(skill),"Skill XP absent from character snapshot: "+skill);
        require(f.count(ServerPacket.UPDATE_INV_PARTIAL)>0||f.count(ServerPacket.UPDATE_INV_FULL)>0,"No native inventory synchronization");
        System.out.println("PASS: resulting skills reach existing character save snapshot and native inventory synchronization");
    }
    private static final class Fixture implements AutoCloseable {
        final int[] incoming={9,5,0,2},outgoing={59,55,50,52};
        final Native950Isaac clientCipher=new Native950Isaac(incoming),cipher=new Native950Isaac(outgoing);
        final Native950GameTransport transport=new Native950GameTransport(new Native950Isaac(incoming),new Native950Isaac(outgoing),Thread.currentThread());
        final EmbeddedChannel channel=new EmbeddedChannel(transport);
        final List<ServerPacket> output=new ArrayList<>();
        final Player player;final Native950Interactions input;
        Fixture(){
            player=Player.createNative950("produce-test",new WorldTile(3217,3258,0),channel);
            player.setActive(true);player.setRunning(true);Native950World.installVarpSink(player);
            Native950ItemCatalog catalog=new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
            Native950Content.BankUi bank=new Native950Content.BankUi(517,201,15,317,39,new int[11],new int[11],Collections.emptyList(),Collections.emptyList());
            input=new Native950Interactions(player,channel,new Native950Content(catalog,bank),null,null);
            for(int slot=0;slot<28;slot++)player.getInventory().items.set(slot,null);
            input.bootstrap();drain();output.clear();
        }
        void give(int id,int amount){require(Native950Skilling.giveItem(player,id,amount),"Fixture cannot give actual950 item "+id);}
        void level(int skill,int level){player.getSkills().setXpWithoutRefresh(skill,Skills.getXPForLevel(skill,level));player.getSkills().setLevelWithoutRefresh(skill,level);}
        double xp(int skill){return player.getSkills().getXp(skill);}
        int amount(int id){return player.getInventory().items.getNumberOf(id);}
        int slot(int id){int slot=player.getInventory().items.lookupSlot(id);require(slot>=0,"Missing inventory endpoint "+id);return slot;}
        void run(int count){for(int i=0;i<count;i++){ticks++;input.beginTick();player.processEntity();player.processEntityUpdate();input.afterMovement();channel.write(Native950Packets.tickEnd());drain();player.resetMasks();}}
        boolean nativeQuantityStep;
        Native950ProductionMenu menu(){try{java.lang.reflect.Field field=Native950Interactions.class.getDeclaredField("productionMenu");field.setAccessible(true);return (Native950ProductionMenu)field.get(input);}catch(ReflectiveOperationException ex){throw new AssertionError(ex);}}
        @SuppressWarnings("unchecked") List<Native950ProductionMenu.Choice> menuChoices(){try{java.lang.reflect.Field f=Native950ProductionMenu.class.getDeclaredField("choices");f.setAccessible(true);return (List<Native950ProductionMenu.Choice>)f.get(menu());}catch(ReflectiveOperationException ex){throw new AssertionError(ex);}}
        /** Selects a product in the native Make-X grid; the retired1188 page needs no selection. */
        void select(int output){
            Native950ProductionMenu m=menu();
            if(!m.isNativeOpen()){
                // Merge round 2: a log's Craft menu is now the union of Fletching, Firemaking and
                // Crafting rows, so it no longer maps onto one native category and the retired 1188
                // dialogue answers instead. Select the product there too rather than assuming the
                // caller's next choose() lands on the right row.
                nativeQuantityStep=false;
                List<Native950ProductionMenu.Choice> list=menuChoices();
                int row=-1;
                for(int i=0;i<list.size();i++){Native950Production.Recipe r=list.get(i).recipe();
                    if(r!=null&&r.produced()[0].getId()==output){row=i;break;}}
                if(row<0)return;
                for(int page=0;page<row/3;page++)choose(3);
                choose(row%3);
                // Native950ProductionMenu re-opens the NATIVE grid for the quantity step whenever the
                // selected row maps to a cache category, so the caller's next choose() is a quantity
                // there, not another product.
                nativeQuantityStep=menu().isNativeOpen();
                return;
            }
            Native950ProductionUiCatalog.Category c=Native950ProductionUiCatalog.byId(m.currentCategoryId());require(c!=null,"No native category");
            if(pickDisplay(c,output))return;
            // Merge round 2: the merged recipe set spans several cache categories, so the grid can
            // open on a category that does not hold this output. Walk the real dropdown to the others,
            // exactly as Native950ProductionSecondPassAcceptance does.
            int rootId=menuRoot();
            if(rootId>=0){
                com.rs.cache.loaders.rs3.RS3ClientScriptMap roots=com.rs.cache.loaders.rs3.RS3ClientScriptMap.getMap(rootId);
                for(int slot=0;slot<roots.getSize();slot++){
                    nativeButton(1371,28,-1,-1);nativeButton(1477,897,slot,-1);
                    Native950ProductionUiCatalog.Category other=
                            Native950ProductionUiCatalog.byId(menu().currentCategoryId());
                    if(other!=null&&pickDisplay(other,output))return;
                }
            }
            throw new AssertionError("Category lacks output "+output);
        }
        private boolean pickDisplay(Native950ProductionUiCatalog.Category c,int output){
            // Merge round 2: match on the MENU'S OWN product map first. The catalogue's display ids
            // resolve to the cache row's output, which is not always the recipe's output once several
            // branches share one category (Native950ProductionSecondPassAcceptance does the same).
            int display=-1;
            for(Map.Entry<Integer,Native950ProductionMenu.Choice> e:menuProducts().entrySet()){
                Native950Production.Recipe r=e.getValue().recipe();
                if(r!=null&&r.produced()[0].getId()==output){display=e.getKey();break;}
            }
            if(display<0)for(int id:c.displayIds)if(Native950ProductionUiCatalog.outputId(id)==output){display=id;break;}
            if(display<0)return false;
            int ordinal=-1;for(int i=0;i<c.displayIds.length;i++)if(c.displayIds[i]==display){ordinal=i;break;}
            if(ordinal<0)return false;
            nativeButton(1371,22,1+4*ordinal,display);
            require(menu().selectedDisplayId()==display,"Selection rejected output "+output);
            nativeQuantityStep=true;return true;
        }
        @SuppressWarnings("unchecked") Map<Integer,Native950ProductionMenu.Choice> menuProducts(){try{java.lang.reflect.Field f=Native950ProductionMenu.class.getDeclaredField("products");f.setAccessible(true);return (Map<Integer,Native950ProductionMenu.Choice>)f.get(menu());}catch(ReflectiveOperationException ex){throw new AssertionError(ex);}}
        int menuRoot(){try{java.lang.reflect.Field f=Native950ProductionMenu.class.getDeclaredField("root");f.setAccessible(true);return f.getInt(menu());}catch(ReflectiveOperationException ex){throw new AssertionError(ex);}}
        /** Row semantics of the retired1188 page, driven through whichever surface is actually open. */
        void choose(int row){
            Native950ProductionMenu m=menu();
            if(!m.isNativeOpen()){nativeQuantityStep=false;response(1188,8+5*row);return;}
            if(!nativeQuantityStep){require(row==0,"Native Make-X needs an explicit select() for row "+row);select(Native950ProductionUiCatalog.outputId(m.selectedDisplayId()));return;}
            int amount=row==3?m.maximumQuantity():row==0?1:row==1?5:row==2?10:0;
            require(amount>0,"Unsupported native quantity choice");amount=Math.min(amount,m.maximumQuantity());
            nativeButton(1371,20,amount-1,-1);response(1370,30);nativeQuantityStep=false;
        }
        void nativeButton(int face,int component,int actor,int item){int hash=(face<<16)|component;ByteBuf b=Unpooled.buffer(10);b.writeByte((18+clientCipher.getAsInt())&255);b.writeMedium(item);b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);b.writeShort(actor);send(b);}
        void response(int face,int component){ByteBuf b=Unpooled.buffer(7);b.writeByte((101+clientCipher.getAsInt())&255);b.writeInt((face<<16)|component);b.writeByte(255);b.writeByte(127);send(b);}
        void button(int id,int option){int hash=(1473<<16)|5,slot=slot(id);int[] opcodes={18,122,89,100,81};
            ByteBuf b=Unpooled.buffer(10);b.writeByte((opcodes[option-1]+clientCipher.getAsInt())&255);b.writeMedium(id);
            b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);b.writeShort(slot);send(b);}
        void use(int source,int target){int src=slot(source),dst=slot(target),hash=(1473<<16)|5;
            ByteBuf b=Unpooled.buffer(19);b.writeByte((69+clientCipher.getAsInt())&255);
            b.writeByte(src>>>8);b.writeByte(src+128);b.writeByte(source>>>16);b.writeByte(source);b.writeByte(source>>>8);
            b.writeByte(hash>>>8);b.writeByte(hash);b.writeByte(hash>>>24);b.writeByte(hash>>>16);b.writeShort(dst);
            b.writeByte(hash>>>8);b.writeByte(hash);b.writeByte(hash>>>24);b.writeByte(hash>>>16);b.writeMediumLE(target);send(b);}
        void send(ByteBuf bytes){channel.writeInbound(bytes);channel.runPendingTasks();require(transport.drainActions(input::handle)==1,"Encrypted production click failed to reach router");}
        boolean hasStat(int skill){return statSkills.contains(skill);}
        final Set<Integer> statSkills=new HashSet<>();
        int count(ServerPacket kind){int count=0;for(ServerPacket row:output)if(row==kind)count++;return count;}
        void drain(){channel.flush();channel.runPendingTasks();Object message;
            while((message=channel.readOutbound())!=null)try{
                require(message instanceof ByteBuf,"Transport emitted nonbytes");ByteBuf bytes=(ByteBuf)message;
                while(bytes.isReadable()){
                    int opcode=(bytes.readUnsignedByte()-cipher.getAsInt())&255;
                    if(opcode>=128)opcode=((opcode-128)<<8)|((bytes.readUnsignedByte()-cipher.getAsInt())&255);
                    ServerPacket kind=null;for(ServerPacket row:ServerPacket.values())if(row.opcode()==opcode){kind=row;break;}
                    require(kind!=null,"Unrecognized950 opcode "+opcode);int length=kind.size();
                    if(length==-1)length=bytes.readUnsignedByte();else if(length==-2)length=bytes.readUnsignedShort();
                    require(length>=0&&length<=bytes.readableBytes(),"Bad950 frame length "+kind);
                    if(kind==ServerPacket.UPDATE_STAT&&length>0)statSkills.add((-bytes.getUnsignedByte(bytes.readerIndex()))&255);
                    bytes.skipBytes(length);output.add(kind);frames++;
                }
            }finally{ReferenceCountUtil.release(message);}
            channel.checkException();require(channel.isActive()&&transport.terminalFailure()==null,"Production transport failed: "+transport.terminalFailure());
        }
        public void close(){input.close();channel.finishAndReleaseAll();}
    }
    private static void require(boolean value,String message){if(!value)throw new AssertionError(message);}
    /** SKILLS15 fletching: pick the Knife card of the chooser a log's Craft now opens before the Make-X. */
    private static void knife(Fixture f){int[] icons=f.menu().toolIcons();for(int i=0;i<icons.length;i++)if(icons[i]==946){f.response(1179,12+5*i);return;}require(f.menu().isNativeOpen(),"No Knife card on the log's chooser");}
}
