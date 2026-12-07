package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.*;
import com.rs.game.player.*;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Real 1708 encrypted controls, both puzzle stages, current cache and canonical saved rewards. */
public final class Native950InventionDiscoveryUiAcceptance {
    static int checks;
    static void check(boolean b,String s){checks++;if(!b)throw new AssertionError(s);}
    static Native950InventionDiscoveryUi.View v(Native950InventionP2Fixture f){return Native950InventionDiscoveryUi.view(f.player);}
    static Native950InventionDiscoveryUi.Board b(Native950InventionP2Fixture f){return v(f).board;}
    static void click(Native950InventionP2Fixture f,int c){f.button(1708,c,-1,-1,1);f.run(1);}
    static void choose(Native950InventionP2Fixture f,int index){f.button(1708,33,index,-1,1);f.run(1);}
    static void drag(Native950InventionP2Fixture f,int from,int to){f.drag(1708,from,-1,-1,1708,to,-1,-1);f.run(1);}
    static void resultResponse(Native950InventionP2Fixture f,int component){io.netty.buffer.ByteBuf packet=io.netty.buffer.Unpooled.buffer(7);packet.writeByte((101+f.clientCipher.getAsInt())&255);packet.writeInt((847<<16)|component);packet.writeByte(255);packet.writeByte(127);f.send(packet);f.run(1);}
    static void resultContinue(Native950InventionP2Fixture f){
        check(Native950InventionDiscoveryUi.resultOpen(f.player,v(f))&&f.last(3959)!=null,"Actual nested847 success popup uses native initializer");
        check(f.player.getInterfaceManager().getInterfaceParentId(847)==((1708<<16)|71),"Success popup belongs to Discovery overlay");
        click(f,111);check(v(f).finished,"Prototype Continue cannot dismiss success popup");
        f.button(847,22,-1,-1,1);f.run(1);check(v(f).finished,"Success OK requires genuine pause response");
        resultResponse(f,23);check(v(f).finished,"Hidden checkbox response cannot dismiss success popup");
        resultResponse(f,22);check(!v(f).finished&&v(f).board==null&&f.player.getInterfaceManager().getInterfaceParentId(847)==-1,"Native popup OK returns to discovery catalogue");
    }
    static WorldObject station(Native950InventionP2Fixture f){
        WorldObject o=new WorldObject(100873,10,0,f.player.getX()+1,f.player.getY(),0);World.spawnObject(o);
        for(int dx=-1;dx<=o.getDefinitions().sizeX;dx++)for(int dy=-1;dy<=o.getDefinitions().sizeY;dy++){
            WorldTile tile=o.transform(dx,dy,0);if(!World.isFloorFree(0,tile.getX(),tile.getY(),1))continue;
            f.place(tile);if(Native950Invention.reach(f.player,o))return o;
        }
        throw new AssertionError("No reachable inventor's workbench at fixture: current="+Native950Mining.current(o)+",station="+Native950Invention.isStation(o)+",ready="+Native950Invention.disassemblyReady(f.player));
    }
    static void open(Native950InventionP2Fixture f,WorldObject o){
        int option=-1;for(int i=0;i<5;i++)if("Discover".equals(o.getDefinitions().options[i]))option=i+1;
        check(option>0,"Real workbench has Discover cache option");f.object(o,option);f.run(4);
        check(Native950InventionDiscoveryUi.opened(f.player),"Encrypted workbench Discover opens real UI");
        check(f.opened(1708)&&f.last(12121)!=null,"Native1708 and authored blueprint catalogue");check(f.player.getNative950Dialogues().interfaceId()!=1188,"No choice dialogue substitutes for Discovery");
    }
    static void prototypeCorrect(Native950InventionP2Fixture f){
        Native950InventionDiscoveryUi.Board board=b(f);
        for(int i=0;i<5;i++)if(board.tray[i]!=0)click(f,23+i);
        for(int module:board.correct)click(f,42+module);
        click(f,80);check(board.stage==2&&f.last(12146)!=null,"Five correct modules reach native success feedback");
        click(f,111);check(!v(f).prototypeFeedback,"Native Continue returns to track");
    }
    static void perfect(Native950InventionP2Fixture f){
        Native950InventionDiscoveryUi.Board board=b(f);
        for(int i=0;i<5;i++)if(board.track[i]!=0)drag(f,14+i,42);
        int[] icons={29,116,118,120,122};
        for(int i=0;i<5;i++){int module=board.correct[board.slotRank[i]],tray=-1;for(int n=0;n<5;n++)if(board.tray[n]==module)tray=n;
            drag(f,icons[tray],14+i);}
        check(board.quality()==5,"Actual tray-to-track drag solves hidden rank puzzle");
    }
    static void permutations(Native950InventionDiscoveryUi.Board board){
        int[] counts=new int[6];int[] permutation={1,2,3,4,5};enumerate(board,permutation,0,counts);
        check(Arrays.equals(counts,new int[]{44,35,24,12,4,1}),"All120 permutations match Wiki score distribution: "+Arrays.toString(counts));Arrays.fill(board.track,0);
    }
    static void enumerate(Native950InventionDiscoveryUi.Board board,int[] a,int at,int[] counts){if(at==5){System.arraycopy(a,0,board.track,0,5);counts[board.quality()]++;return;}for(int n=at;n<5;n++){int t=a[at];a[at]=a[n];a[n]=t;enumerate(board,a,at+1,counts);t=a[at];a[at]=a[n];a[n]=t;}}
    static void run(Native950InventionP2Fixture f)throws Exception{
        f.inventor();f.run(2);Player p=f.player;WorldObject o=station(f);
        try{
            open(f,o);choose(f,-1);check(v(f).board==null,"Negative project refused");choose(f,159);check(v(f).board==null,"Out of range project refused");
            f.level(Skills.INVENTION,1);choose(f,1);check(v(f).board==null,"Level gate checked on real row click");choose(f,0);
            Native950InventionDiscoveryUi.Board board=b(f);check(board!=null&&board.index==0,"Native catalogue enum index selects charge pack");
            byte[] seed=Native950FeatureState.stored(p).get(206).clone();int[] solution=board.correct.clone(),ranks=board.slotRank.clone(),sprites=board.sprites.clone();
            check(new HashSet<Integer>(){{for(int n:sprites)add(n);}}.size()==10,"Ten distinct native module sprites");
            check(f.last(1093)!=null,"Native sprite setter uses1093 rather than item-art13914");
            click(f,103);check(!Native950InventionDiscovery.discovered(p,0),"Invent cannot skip module stage");click(f,80);check(board.stage==1&&f.last(12145)!=null,"Incomplete prototype refused");
            int wrong=1;while(board.rank(wrong)>=0)wrong++;
            click(f,42+wrong);for(int i=0;i<4;i++)click(f,42+board.correct[i]);click(f,80);
            check(board.stage==1&&(board.blocked&(1<<(wrong-1)))!=0&&f.last(12142)!=null,"Incorrect module rejected through native prototype feedback");
            check(Arrays.stream(board.tray).filter(n->n!=0).count()==4,"Correct four selections preserved");click(f,111);click(f,42+wrong);check(Arrays.stream(board.tray).filter(n->n!=0).count()==4,"Rejected module cannot return");
            prototypeCorrect(f);permutations(board);
            click(f,23);check(board.track[0]==1,"Native tray click places module on track");click(f,23);check(Arrays.stream(board.track).filter(n->n==1).count()==1,"A module cannot occupy two track slots");
            perfect(f);int[] prior=board.track.clone();click(f,14);click(f,15);check(board.track[0]==prior[1]&&board.track[1]==prior[0]&&board.quality()<5,"Two native clicks swap modules and lower score");drag(f,14,15);check(board.quality()==5,"Native track drag restores perfect");
            check(f.last(12126)!=null&&f.last(12126).i(0)==v(f).counter&&f.last(12126).i(1)==board.word1()&&f.last(12126).i(2)==board.word2(),"Authoritative counter/packed board acknowledgement");
            double xp=p.getSkills().getXp(Skills.INVENTION);click(f,103);check(Native950InventionDiscovery.discovered(p,0),"Solved native board commits canonical discovered flag");
            check(Math.abs(p.getSkills().getXp(Skills.INVENTION)-xp-200)<.01,"Perfect charge-pack XP200 exactly once");click(f,103);check(Math.abs(p.getSkills().getXp(Skills.INVENTION)-xp-200)<.01,"Duplicate Invent cannot repeat XP");
            resultContinue(f);check(v(f).board==null&&!v(f).finished,"Success Continue returns native catalogue");choose(f,0);check(v(f).board==null,"Already discovered row cannot restart");
            f.level(Skills.INVENTION,120);choose(f,59);check(b(f)!=null&&b(f).index==59,"Junk reduction uses same real puzzle");prototypeCorrect(f);perfect(f);xp=p.getSkills().getXp(Skills.INVENTION);click(f,103);
            check(Native950InventionResearch.tier(p)==1,"Junk reduction updates canonical tier");check(Math.abs(p.getSkills().getXp(Skills.INVENTION)-xp-Native950InventionBlueprints.byIndex(59).perfectXp)<.01,"Junk blueprint can earn Perfect XP");
            resultContinue(f);choose(f,61);check(v(f).board==null,"Sequential junk reduction prerequisite enforced");choose(f,149);check(v(f).board==null,"Unstudied Ancient gizmos item locks native row");choose(f,13);check(v(f).board==null,"Unbought technology locks native row");choose(f,78);check(v(f).board==null,"Urn enhancer quest prerequisite enforced");
            choose(f,1);int[] first=b(f).correct.clone(),firstRanks=b(f).slotRank.clone();click(f,75);f.button(1708,103,-1,-1,1);check(!Native950InventionDiscovery.discovered(p,1),"Closed board cannot award discovery");
            open(f,o);choose(f,1);check(Arrays.equals(first,b(f).correct)&&Arrays.equals(firstRanks,b(f).slotRank),"Closing/reopening never rerolls blueprint solution");
            java.io.ByteArrayOutputStream bytes=new java.io.ByteArrayOutputStream();Native950FeatureState.capture(p).encode(new java.io.DataOutputStream(bytes));
            Native950FeatureState.decodeSaved(new java.io.DataInputStream(new java.io.ByteArrayInputStream(bytes.toByteArray()))).restore(p);
            click(f,75);open(f,o);choose(f,1);check(Arrays.equals(seed,Native950FeatureState.stored(p).get(206))&&Arrays.equals(first,b(f).correct),"Actual feature encoding/decoding preserves seed and solution");
            p.getControlerManager().startControler(new Controller(){public void start(){}public boolean processButtonClick(int i,int c,int s,int it,int packet){return false;}});click(f,43);check(!Native950InventionDiscoveryUi.opened(p),"Changed controller retires board before mutation");p.getControlerManager().removeControlerWithoutCheck();
            open(f,o);choose(f,1);WorldTile origin=new WorldTile(p);p.setLocation(p.transform(1,0,0));click(f,43);check(!Native950InventionDiscoveryUi.opened(p),"Walking rejects stale selection");p.setLocation(origin);
            open(f,o);choose(f,1);World.removeObject(o);click(f,43);check(!Native950InventionDiscoveryUi.opened(p),"Removed station rejects stale selection");World.spawnObject(o);
            Native950FeatureState.put(p,206,new byte[]{2,7});check(!Native950InventionDiscoveryUi.open(p,o)&&Arrays.equals(new byte[]{2,7},Native950FeatureState.stored(p).get(206)),"Unknown seed version refuses without erasing data");Native950FeatureState.put(p,206,seed);
            check(Native950InventionDiscoveryUi.validSaved(seed)&&!Native950InventionDiscoveryUi.validSaved(Arrays.copyOf(seed,8)),"Saved seed strict current shape");
            open(f,o);choose(f,148);check(v(f).board==null,"Unbought auto-screener blueprint cannot bypass Guild shop");
            Native950ArchaeologyState.Progress arch=Native950ArchaeologyState.progress(p);arch.qualification=Native950ArchaeologyState.ASSOCIATE;Native950ArchaeologyState.store(p,arch);
            f.give(Native950ArchaeologyCollections.CHRONOTES,50000);f.run(2);int[] screener=null;for(int[] u:Native950ArchaeologyGuild.UNLOCKS)if(u[0]==Native950ArchaeologyGuild.SCREENER)screener=u;
            check(Native950ArchaeologyGuild.unlock(p,screener)&&f.amount(Native950ArchaeologyCollections.CHRONOTES)==0,"Guild purchase debits50,000 chronotes");
            check(!Native950InventionDiscovery.discoveredId(p,152)&&Native950InventionUnlocks.unlocked(p,152),"Purchased blueprint requires actual discovery");
            choose(f,148);check(b(f)!=null&&b(f).index==148,"Earned Guild unlock admits native discovery row");prototypeCorrect(f);perfect(f);click(f,103);check(Native950InventionDiscovery.discoveredId(p,152),"Auto-screener discovered by completing real puzzle");resultContinue(f);
            check(Native950InventionDiscovery.nativeRefusal(p,o,94)!=null,"Unbought crystal siphon is locked server-side");
            for(int index=79;index<=82;index++)check(Native950InventionDiscovery.nativeRefusal(p,o,index)!=null,"Faction component locked before reputation "+index);
            for(int faction=0;faction<4;faction++)Native950BSysHeartOfGielinor.addReputation(p,faction,1000);
            for(int index=79;index<=82;index++)check(Native950InventionDiscovery.nativeRefusal(p,o,index)==null,"Current Wiki1,000 faction reputation unlocks component "+index);
            Native950InventionUnlocks.publish(p);f.run(1);for(int bit:new int[]{30919,30893,30881,30907,47350})check(Integer.valueOf(1).equals(f.varbits.get(bit)),"Native prerequisite bit publishes earned state "+bit);
            f.level(Skills.DUNGEONEERING,80);Native950Dungeoneering.changeTokens(p,600000);
            for(int project:new int[]{137,138,142,143,144}){
                int index=Native950InventionBlueprints.byId(project).index;
                check(!Native950InventionUnlocks.unlocked(p,project)&&Native950InventionDiscovery.nativeRefusal(p,o,index)!=null,"Unbought Daemonheim permission locks discovery "+project);
                int tokens=Native950Dungeoneering.tokens(p),cost=Native950DgRewardPurchases.price(p,project);
                check(Native950DgRewardPurchases.buy(p,project,()->true)&&Native950Dungeoneering.tokens(p)==tokens-cost,"Earned shop permission spends exact tokens "+project);
                check(Native950InventionUnlocks.unlocked(p,project)&&!Native950InventionDiscovery.discoveredId(p,project)&&Native950InventionDiscovery.nativeRefusal(p,o,index)==null,"Purchase admits unsolved native discovery "+project);
            }
            f.level(Skills.FARMING,80);Native950PofState farm=Native950PofState.of(p);farm.tutorial=Native950PofTutorial.DONE;farm.beans=1000;Native950PofState.save(p,farm);
            int farmerIndex=Native950InventionBlueprints.byId(139).index;
            check(!Native950InventionUnlocks.unlocked(p,139)&&Native950InventionDiscovery.nativeRefusal(p,o,farmerIndex)!=null,"Unbought farmer blueprint locked");
            Native950FarmingBlueprint.buy(p,farm);check(farm.beans==0&&Native950InventionUnlocks.unlocked(p,139)&&!Native950InventionDiscovery.discoveredId(p,139),"Farmer purchase spends1000beans and leaves discovery unsolved");
            choose(f,farmerIndex);check(b(f)!=null&&b(f).index==farmerIndex,"Earned farmer permission opens real puzzle");prototypeCorrect(f);perfect(f);click(f,103);check(Native950InventionDiscovery.discoveredId(p,139),"Master farmer outfit discovered through native puzzle");resultContinue(f);
            Native950InventionUnlocks.publish(p);f.run(1);for(int bit:new int[]{41043,41064,41687,34064,34062,34063})check(Integer.valueOf(1).equals(f.varbits.get(bit)),"Earned shop permission reaches native catalogue "+bit);
            click(f,75);f.button(1473,9,1,-1,1);f.run(2);check(Native950InventionInfoUi.isOpen(p,1709)&&p.getNative950Dialogues().interfaceId()!=1188,"Backpack Invention icon opens Materials directly");
        }finally{Native950InventionScreens.closeAll(p);World.removeObject(o);}
    }
    public static void main(String[] a)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));Native950World.getInstance().execute(()->{try(Native950InventionP2Fixture f=new Native950InventionP2Fixture("discover-ui")){run(f);}return null;}).get(180,TimeUnit.SECONDS);check(CoresManager.getNative950Scheduler().failed()==0,"Scheduler errors");System.out.println("PASS: "+checks+" native two-stage discovery, reward and stale-state checks.");}
}
