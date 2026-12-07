package com.rs.game.player.client;

import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BooleanSupplier;
import java.util.function.IntUnaryOperator;
import static com.rs.game.player.client.Native950QuestScript.*;

/** The Dig Site, current RS3 quest and transcript (Wiki revisions 37182662/37190345/37098113).
 * Cache273 uses varp2205, stages1..9 and no linked morphs. Intermediate stages follow the exams,
 * talisman, invitation and opened temple. Retail tool chooser/camera are represented by native menus.
 * Panning uses published sampled loot weights; excavation cadence is a local four-tick approximation.
 */
final class Native950QTheDigSite extends Native950QuestBase {
    static final int KEY=32, STAMP=1, TEA=1<<10, PERMIT=1<<11, EAST=1<<12, WEST=1<<13,
        BRICK=1<<14, BARREL=1<<15, BOMB=1<<16, CERT_REWARD=1<<17, TABLET=1<<18, GIVEN=1<<19;
    // Once an exam is passed its first lesson bit records depositing that certificate.
    static final int CERTS=2|16|128;
    static final int[] STUDENTS={615,616,617}, LOST={671,672,673};
    static final Item[] NONE=new Item[0];
    static final Native950QuestRewards.Reward REWARD=Native950QuestRewards.Reward.of(new Item(2357),new Item(2357)).xp(Skills.MINING,15300).xp(Skills.HERBLORE,2000);
    static final WorldTile EAST_IN=new WorldTile(3369,9827,0), WEST_IN=new WorldTile(3352,9817,0),
        EAST_OUT=new WorldTile(3377,3443,0), WEST_OUT=new WorldTile(3356,3432,0);
    private static final List<Native950QuestSpawns.Spawn> POPULATION=Collections.unmodifiableList(Arrays.asList(
        Native950QuestSpawns.at(614,3351,9819,0),Native950QuestSpawns.at(614,3351,9755,0)));
    private final Map<WorldObject,Long> chests=new IdentityHashMap<>();
    private long tick;
    static IntUnaryOperator testRolls;
    static int roll(int bound){return testRolls==null?ThreadLocalRandom.current().nextInt(bound):testRolls.applyAsInt(bound);}
    Native950QTheDigSite(){super(KEY,273,"The Dig Site");}
    static Native950QTheDigSite quest(){return (Native950QTheDigSite)Native950QuestRegistry.implementation(KEY);}
    @Override protected boolean legal(int s,int f){if(s<0||s>9)return false;if(s==0)return (f&~TEA)==0;if(s==1)return (f&~(TEA|STAMP))==0;if(s<7)return (f&~(2047|(s>=5?CERT_REWARD:0)))==0;if(s<9)return (f&~((1<<20)-1))==0;return true;}
    boolean flag(Player p,int bit){return valid(p)&&(questFlags(p)&bit)!=0;}
    @Override protected List<String> journal(Player p,int s,int f){String[] lines={
        "Speak to an examiner in the Exam Centre.","Have Seth Minas stamp my recommendation letter.",
        "Help the three students and learn their exam answers.","Ask the students about the second exam.",
        "Ask the students about the third exam. Katarina wants an opal.","Dig the level 3 grid for something interesting.",
        "Show the ancient talisman to Terry Balando.","Explore both shafts and open the blocked temple.",
        "Take the stone tablet from the temple to Terry Balando.","<col=ffcc66>QUEST COMPLETE!</col>"};
        return Arrays.asList(lines[s],s==9&&Native950QuestRewards.owed(p,this)?"Terry is holding my reward.":"Earth Sciences reveal the history beneath the Dig Site.");}
    @Override protected String owedLine(Player p){return "Terry Balando is holding your reward.";}
    @Override public WorldTile devTile(){return new WorldTile(3351,3344,0);}
    @Override public List<Native950QuestSpawns.Spawn> spawns(){return POPULATION;}
    @Override public int[] npcIds(){return new int[]{613,614,615,616,617,618,619,620,4564,4565,4566,4567,26335,26380,5932,5933,5934,5935,5936,5937};}
    @Override public int[] objectIds(){return Native950DigSiteMuseum.objectIds(new int[]{2350,2351,2352,2353,2355,2357,2358,2359,2360,2361,2362,2363,89767,92710,17369});}
    @Override public int[] itemIds(){return new int[]{669,670,671,672,673,675,676,677,679,681,682,683,691,692,693,696,699,701,703,704,705,706,707,708,709,711,712,973,8018,11175,11176,11177,11178,11179,11180,11181,11182,11183,11190,11191,11192,11193,11194,11195};}
    static boolean inside(WorldTile t,int x0,int y0,int x1,int y1){return t!=null&&t.getPlane()==0&&t.getX()>=x0&&t.getX()<=x1&&t.getY()>=y0&&t.getY()<=y1;}
    boolean npc(NPC n){return n!=null&&(inside(n,3320,3335,3395,3456)||n.getId()==614&&inside(n,3340,9740,3360,9830));}
    static boolean examiner(int id){return id==618||id==4566||id==4567||id==26335;}
    static int student(int id){for(int i=0;i<STUDENTS.length;i++)if(id==STUDENTS[i])return i;return -1;}
    static int learned(int exam,int student){return 1<<(1+(exam-1)*3+student);}
    @Override public boolean handlesNpc(Player p,NPC n,int op){return n!=null&&((op==1&&npc(n)&&n.getId()!=613)||(n.getId()==614&&op==3)||Native950DigSiteMuseum.handlesNpc(p,n,op));}
    @Override public String topic(Player p,NPC n){return n.getId()==26380?"The Dig Site quest.":Native950DigSiteMuseum.museumNpc(n)?"Museum finds.":null;}
    static final class Claim {
        final Player p;final Object controller,channel;final WorldTile origin,place;final NPC n;final WorldObject o;final int id;
        private int selectedSlot=-1,selectedId,selectedAmount; private Item selectedItem;
        Claim(Player p,NPC n,WorldObject o){this.p=p;this.n=n;this.o=o;controller=p.getControlerManager().getControler();channel=p.getRealChannel();origin=new WorldTile(p);place=new WorldTile(n!=null?n:o!=null?o:p);id=n!=null?n.getId():o!=null?o.getId():-1;}
        Claim(Player p,NPC n,WorldObject o,int slot,int item){this(p,n,o);selectedSlot=slot;selectedId=item;selectedItem=p.getInventory().getItem(slot);selectedAmount=selectedItem==null?0:selectedItem.getAmount();if(selectedItem==null||selectedItem.getId()!=item||!Native950QuestExchange.ordinary(selectedItem))selectedItem=null;}
        void released(){selectedSlot=-1;selectedItem=null;}
        boolean context(){return (selectedSlot<0||selectedItem!=null&&p.getInventory().getItem(selectedSlot)==selectedItem&&selectedItem.getId()==selectedId&&selectedItem.getAmount()==selectedAmount&&Native950QuestExchange.ordinary(selectedItem))&&Native950QuestReach.ready(p)&&p.getRealChannel()==channel&&p.getControlerManager().getControler()==controller&&origin.matches(p);}
        boolean current(){return context()&&(n==null||n.getId()==id&&place.matches(n)&&Native950QuestReach.nearNpc(p,n))&&(o==null||o.getId()==id&&place.matches(o)&&Native950QuestReach.current(o)&&Native950QuestReach.beside(p,o));}
    }
    @Override public void interactNpc(Player p,NPC n,int op){if(!handlesNpc(p,n,op))return;if(Native950DigSiteMuseum.museumNpc(n)){Native950DigSiteMuseum.talk(p,n);return;}if(n.getId()==614&&op==3){p.sendMessage("Doug notices your hand and tells you to stop.");return;}Claim c=new Claim(p,n,null);if(!c.current())return;verifyCacheBindings();Native950FaceLock.lock(p,n);p.getDialogueManager().startDialogue(new Native950QuestScript(()->Native950DigSiteDialogue.talk(this,p,n,c),c::current));}
    @Override public boolean start(Player p){if(!at(p,0)||!Native950QuestRequirements.met(p,Native950QuestRequirements.definition(KEY)))return false;verifyCacheBindings();return change(p,1,flags(p),NONE,new Item[]{new Item(682)},()->at(p,0),()->{});}
    boolean change(Player p,int next,int flags,Item[] take,Item[] give,BooleanSupplier guard,Runnable after){if(!valid(p)||!legalRow(next,flags))return false;long from=word(p);return Native950QuestExchange.exchange(p,take,give,()->word(p),()->word(p)==from&&guard.getAsBoolean(),()->{set(p,next,flags);after.run();});}
    boolean advance(Player p,int next,int added,Item[] take,Item[] give,BooleanSupplier guard){return change(p,next,flags(p)|added,take,give,guard,()->{});}
    boolean supply(Player p,int id,BooleanSupplier guard){return !Native950QuestExchange.owns(p,id)&&change(p,stage(p),flags(p),NONE,new Item[]{new Item(id)},guard,()->{});}
    boolean giveLost(Player p,NPC n,Claim c){int i=student(n.getId());if(i<0||!at(p,2)||!flag(p,STAMP)||flag(p,learned(1,i)))return false;return advance(p,2,learned(1,i),new Item[]{new Item(LOST[i])},NONE,c::current);}
    boolean learn(Player p,NPC n,Claim c){int i=student(n.getId()),exam=stage(p)-1;if(i<0||exam<1||exam>3||flag(p,learned(exam,i)))return false;
        Item[] take=exam==3&&i==2?new Item[]{new Item(Native950QuestExchange.ordinaryHeld(p,1625,1)?1625:1609)}:NONE;
        return advance(p,stage(p),learned(exam,i),take,NONE,c::current);}
    boolean pass(Player p,int exam,Claim c){int s=exam+1,mask=7<<(1+(exam-1)*3);if(!at(p,s)||(questFlags(p)&mask)!=mask)return false;
        int tool=exam==1?676:exam==2?675:670;List<Item> out=new ArrayList<>();out.add(new Item(690+exam));if(!Native950QuestExchange.owns(p,tool))out.add(new Item(tool));if(exam==3&&!Native950QuestExchange.owns(p,669))out.add(new Item(669));
        return change(p,s+1,flags(p)&~mask,NONE,out.toArray(new Item[0]),c::current,()->{});}
    @Override protected void extraVars(Player p){writeBit(p,9921,flag(p,BARREL)?1:0);writeBit(p,9922,flag(p,GIVEN)?1:0);Native950DigSiteMuseum.publish(this,p);}
    @Override public boolean matches(WorldObject o,int clicked,Player p){if(o==null)return false;if(o.getId()==2359)return clicked==(flag(p,BARREL)?17297:17296);if(o.getId()==17369)return clicked==(flag(p,GIVEN)?17368:17367);return Native950DigSiteMuseum.matches(this,p,o,clicked);}
    boolean siteObject(WorldObject o){return o!=null&&(inside(o,3320,3335,3395,3456)||inside(o,3340,9740,3395,9860));}
    @Override public boolean acceptsObject(Player p,WorldObject o,int op){if(Native950DigSiteMuseum.acceptsObject(p,o,op))return true;if(o==null||!siteObject(o)||op<1||op>2)return false;int id=o.getId();return op==1&&id!=2360&&(id==2350||id==2351||id==2352||id==2353||id==2355||id==2357||id==2358||id==2359||id==2361||id==2362||id==2363||id==89767||id==92710||id==17369)||id==2360;}
    @Override public WorldTile approach(Player p,WorldObject o,int op){return Native950DigSiteMuseum.approach(p,o);}
    @Override public void useObject(Player p,WorldObject o,int op){if(Native950DigSiteMuseum.acceptsObject(p,o,op)){Native950DigSiteMuseum.object(this,p,o,op);return;}Claim c=new Claim(p,null,o);if(!c.current()||!valid(p))return;verifyCacheBindings();int id=o.getId();
        if(id==92710){List<Item> out=new ArrayList<>();for(int tool:new int[]{676,675,669,670})if(!Native950QuestExchange.owns(p,tool))out.add(new Item(tool));change(p,stage(p),flags(p),NONE,out.toArray(new Item[0]),c::current,()->{});return;}
        if(id==2357||id==2358){if(id==2358&&stage(p)>=2&&stage(p)<9&&!flag(p,learned(1,2)))supply(p,673,c::current);else p.sendMessage("You find nothing of interest.");return;}
        if(id==2363){pan(p,o,c);return;}if(id==89767){dig(p,o,c);return;}
        if(id==2350||id==2351){winch(p,o,c);return;}
        if(id==2352||id==2353){boolean east=o.getX()==3369;travel(p,c,east?EAST_OUT:WEST_OUT);return;}
        if(id==2362){if(!at(p,7))return;advance(p,7,BRICK,NONE,NONE,c::current);p.getDialogueManager().startDialogue(new Native950QuestScript(()->steps(box("A large pile of rocks blocks the temple. What will you use?"),menu("CHOOSE A TOOL",labels("Chemical compound","Tinderbox","Rock pick"),steps(perform(()->placeBomb(p,c))),steps(perform(()->explode(p,c))),steps(box("The rocks are far too large to move with a rock pick.")))),c::current));return;}
        if(id==2359){if(!at(p,7))return;p.getDialogueManager().startDialogue(new Native950QuestScript(()->steps(menu("CHOOSE A TOOL",flag(p,BARREL)?labels("Vial","Specimen jar"):labels("Trowel","Spade"),steps(perform(()->{if(flag(p,BARREL))fill(p,c);else openBarrel(p,c);})),steps(box("That would not work.")))),c::current));return;}
        if(id==2361){openChest(p,c);return;}if(id==2360){if(op==2)closeChest(o);else if(at(p,7))supply(p,701,c::current);return;}
        if(id==2355){if(stage(p)>=7)supply(p,973,c::current);return;}
        if(id==17369&&at(p,8)&&!flag(p,GIVEN)&&!Native950QuestExchange.owns(p,699)){advance(p,8,TABLET,NONE,new Item[]{new Item(699)},c::current);return;}
    }
    void pan(Player p,WorldObject o,Claim c){if(stage(p)>=9){p.sendMessage("You no longer need to pan here.");return;}if(!flag(p,TEA)){p.sendMessage("The panning guide asks for a cup of tea before allowing you to pan.");return;}int slot=Native950QuestExchange.findOrdinary(p,677);if(slot<0){int full=Native950QuestExchange.findOrdinary(p,679);if(full>=0)searchTray(p,full);else p.sendMessage("You need an empty panning tray.");return;}p.getActionManager().setAction(new Work(c,4,()->Native950QuestExchange.exchangeSlot(p,slot,677,new Item[]{new Item(679)},()->word(p),c::current,()->{p.getSkills().addNative950RewardXp(Skills.FISHING,2);p.getSkills().addNative950RewardXp(Skills.MINING,2);})));}
    void searchTray(Player p,int slot){if(!valid(p)||stage(p)>=9)return;Claim c=new Claim(p,null,null);int n=roll(1000),id=n<98?680:n<125?407:n<156?1625:n<186?1627:n<625&&!Native950QuestExchange.owns(p,672)?672:n<726&&n>=625?995:0;
        Item[] out=id==0?new Item[]{new Item(677)}:new Item[]{new Item(677),new Item(id,id==995?1+roll(11):1)};
        Native950QuestExchange.exchangeSlot(p,slot,679,out,()->word(p),c::current,()->p.sendMessage(id==0?"The tray contains only mud.":"You find "+Native950CacheItems.definition(id).name+" in the tray."));}
    boolean digTools(Player p){return Native950QuestExchange.ordinaryHeld(p,669,1)&&Native950QuestExchange.ordinaryHeld(p,670,1)&&stage(p)>=5;}
    void dig(Player p,WorldObject o,Claim c){if(!digTools(p)){p.sendMessage("You need a specimen jar, brush and your level 3 qualification.");return;}p.getActionManager().setAction(new Work(c,4,()->{if(!digTools(p))return false;int n=roll(20),id=n<2?0:n<4?995:n==4?((at(p,5)||at(p,6))&&!Native950QuestExchange.owns(p,681)?681:995):new int[]{2313,689,1061,863,526,1165,697,688,698,710,695,684,434,1733,687}[n-5];return change(p,id==681?6:stage(p),flags(p),NONE,id==0?NONE:new Item[]{new Item(id,id==995?10:1)},()->c.current()&&digTools(p),()->p.getSkills().addNative950RewardXp(Skills.MINING,8));}));}
    static final class Work extends Action {final Claim claim;final int ticks;final BooleanSupplier finish;Work(Claim c,int ticks,BooleanSupplier f){claim=c;this.ticks=ticks;finish=f;}public boolean start(Player p){if(!claim.current())return false;setActionDelay(p,ticks-1);return true;}public boolean process(Player p){return claim.current();}public int processWithDelay(Player p){if(claim.current())finish.getAsBoolean();return -1;}public void stop(Player p){}}
    /**
     * Surface winches (2350 east / 2351 west) into Senntisten Temple. Wiki: west winch is the temple entrance;
     * after the rocks are cleared (stage 8+) the mapped open-temple copy is Y-64 from the mid-quest cavern.
     * A finished Dig Site (or league auto-complete) enters that copy without consuming invitation or rope.
     */
    void winch(Player p,WorldObject o,Claim c){
        boolean east=o.getId()==2350;
        if(status(p)==2||stage(p)>=9){travel(p,c,templeIn(east));return;}
        if(stage(p)<7){p.sendMessage("You need Terry Balando's permission to use the shafts.");return;}
        if(!flag(p,PERMIT)){advance(p,7,PERMIT,new Item[]{new Item(696)},NONE,c::current);return;}
        int rope=east?EAST:WEST;
        if(!flag(p,rope)){advance(p,stage(p),rope,new Item[]{new Item(954)},NONE,c::current);return;}
        WorldTile to=new WorldTile(east?EAST_IN:WEST_IN);
        if(stage(p)>=8)to=templeIn(east);
        travel(p,c,to);
    }
    /** Open-temple cavern under the Dig Site (post-explosion / completed Dig Site). */
    static WorldTile templeIn(boolean east){WorldTile base=east?EAST_IN:WEST_IN;return new WorldTile(base.getX(),base.getY()-64,0);}
    /**
     * Misthalin league auto-complete (wiki Equilibrium League): finished Dig Site with both winch ropes
     * already attached so Operate enters Senntisten Temple without invitation/rope items.
     */
    static void completeForLeague(Player p){
        Object quest=Native950QuestRegistry.implementation(KEY);
        if(!(quest instanceof Native950QTheDigSite)||p==null||!Native950Leagues.enabled())return;
        Native950QTheDigSite q=(Native950QTheDigSite)quest;
        if(q.status(p)==2||(q.stage(p)!=0&&!q.valid(p)))return;
        int access=PERMIT|EAST|WEST|BRICK|BOMB|TABLET|GIVEN|CERT_REWARD|Native950QuestRewards.DELIVERED;
        q.set(p,9,access);
        Native950QuestRegistry.publishOne(p,q);
        Native950QuestCatalog.Quest def=Native950QuestCatalog.get(KEY);
        if(def!=null)Native950QuestRegistry.sendState(p,def);
    }
    boolean travel(Player p,Claim c,WorldTile to){World.getRegion(to.getRegionId(),true);if(!c.current()||!World.isFloorFree(0,to.getX(),to.getY(),1)||!p.getControlerManager().processItemTeleport(new WorldTile(to))||!c.current())return false;p.setNextWorldTile(new WorldTile(to));return true;}
    void openBarrel(Player p,Claim c){if(at(p,7)&&Native950QuestExchange.ordinaryHeld(p,676,1))advance(p,7,BARREL,NONE,NONE,()->c.current()&&Native950QuestExchange.ordinaryHeld(p,676,1));}
    void fill(Player p,Claim c){if(at(p,7)&&flag(p,BARREL))change(p,7,flags(p)&~BARREL,new Item[]{new Item(229)},new Item[]{new Item(703)},c::current,()->{});}
    void openChest(Player p,Claim c){if(!at(p,7))return;change(p,7,flags(p),new Item[]{new Item(709)},NONE,c::current,()->{WorldObject opened=new WorldObject(2360,c.o.getType(),c.o.getRotation(),c.o.getX(),c.o.getY(),c.o.getPlane());World.spawnObject(opened);chests.put(opened,tick+100);});}
    void closeChest(WorldObject o){if(Native950QuestReach.current(o))World.spawnObject(new WorldObject(2361,o.getType(),o.getRotation(),o.getX(),o.getY(),o.getPlane()));chests.remove(o);}
    void placeBomb(Player p,Claim c){if(at(p,7)&&flag(p,BRICK)&&!flag(p,BOMB))advance(p,7,BOMB,new Item[]{new Item(707)},NONE,c::current);}
    void explode(Player p,Claim c){if(!at(p,7)||!flag(p,BOMB)||!Native950Toolbelt.has(p,590))return;WorldTile to=new WorldTile(3377,9763,0);World.getRegion(to.getRegionId(),true);if(!World.isFloorFree(0,to.getX(),to.getY(),1)||!p.getControlerManager().processItemTeleport(to)||!c.current())return;
        if(advance(p,8,0,NONE,NONE,()->c.current()&&Native950Toolbelt.has(p,590))){p.sendMessage("You light the compound, retreat from the blast, and the rocks collapse. The temple is open.");p.setNextWorldTile(to);}}
    @Override public void afterMovement(Player p,int x,int y,int z){Native950DigSiteMuseum.arrived(p);}
    @Override public void onLogout(Player p){Native950DigSiteMuseum.clear(p);}
    @Override public void onPlayerDeath(Player p){Native950DigSiteMuseum.clear(p);}
    @Override public void worldTick(){tick++;for(WorldObject o:new ArrayList<>(chests.keySet()))if(chests.get(o)<=tick)closeChest(o);}
    @Override public void playerTick(Player p){Native950DigSiteMuseum.arrived(p);if(valid(p)&&at(p,7)&&flag(p,PERMIT)&&inside(p,3378,9840,3394,9856))Native950QuestGroundItems.ensurePrivate(p,708,new WorldTile(3384,9845,0));}
    @Override public boolean groundVisible(Player p,FloorItem f){return f.getId()!=708||!inside(f.getTile(),3340,9740,3395,9860)||valid(p)&&stage(p)>=7;}
    @Override public boolean canTake(Player p,FloorItem f){return groundVisible(p,f);}
    @Override public boolean acceptsItemOnNpc(Player p,NPC n,int id){return npc(n)&&(student(n.getId())>=0&&(id==671||id==672||id==673||id==1609||id==1625)||n.getId()==26380&&(id==682||id==683||id>=691&&id<=693)||n.getId()==619&&(id==681||id==699)||n.getId()==620&&id==712)||Native950DigSiteMuseum.acceptsItemOnNpc(n,id);}
    @Override public void useItemOnNpc(Player p,NPC n,int slot,int id){if(Native950DigSiteMuseum.acceptsItemOnNpc(n,id)){Native950DigSiteMuseum.useNpc(this,p,n,slot,id);return;}if(!acceptsItemOnNpc(p,n,id))return;Claim c=new Claim(p,n,null,slot,id);if(!c.current())return;Native950FaceLock.lock(p,n);p.getDialogueManager().startDialogue(new Native950QuestScript(()->Native950DigSiteDialogue.talk(this,p,n,c),c::current));}
    @Override public boolean acceptsItemOnObject(Player p,WorldObject o,int id){return siteObject(o)&&(o.getId()==2359&&(id==676||id==229)||o.getId()==2362&&(id==707||id==590)||o.getId()==2361&&id==709||o.getId()==2363&&(id==677||id==679)||o.getId()==2350||o.getId()==2351)||Native950DigSiteMuseum.acceptsItemOnObject(p,o,id);}
    @Override public void useItemOnObject(Player p,WorldObject o,int slot,int id){if(Native950DigSiteMuseum.acceptsItemOnObject(p,o,id)){Native950DigSiteMuseum.useObject(this,p,o,slot,id);return;}Claim c=new Claim(p,null,o);if(!c.current())return;switch(o.getId()){case 2359:if(id==676)openBarrel(p,c);else fill(p,c);break;case 2362:if(id==707)placeBomb(p,c);else explode(p,c);break;default:useObject(p,o,1);}}
    @Override public boolean handlesPair(Player p,int a,int b){return pair(a,b,701,703)||pair(a,b,705,704)||pair(a,b,706,708)||pair(a,b,973,233)||Native950DigSiteMuseum.pair(a,b);}
    static boolean pair(int a,int b,int x,int y){return a==x&&b==y||a==y&&b==x;}
    @Override public boolean combine(Player p,int sa,int a,int sb,int b){if(Native950DigSiteMuseum.pair(a,b))return Native950DigSiteMuseum.combine(p,sa,a,sb,b);if(!at(p,7)||p.getSkills().getLevel(Skills.HERBLORE)<10)return false;int out=pair(a,b,701,703)?705:pair(a,b,705,704)?706:pair(a,b,706,708)?707:704;Claim c=new Claim(p,null,null);Item ia=p.getInventory().getItem(sa),ib=p.getInventory().getItem(sb);return change(p,7,flags(p),out==704?new Item[]{new Item(973)}:new Item[]{new Item(a),new Item(b)},new Item[]{new Item(out)},()->c.current()&&p.getInventory().getItem(sa)==ia&&p.getInventory().getItem(sb)==ib,()->{if(out==707)p.getSkills().addNative950RewardXp(Skills.HERBLORE,7.5);else if(out==705||out==706)p.getSkills().addNative950RewardXp(Skills.HERBLORE,2.5);});} // SKILLS15 herblore: Mixed chemicals (step 1)/(step 2) "skill1exp = 2.5"
    @Override public boolean handlesItem(Player p,int id,String option){return id==679&&"Search".equalsIgnoreCase(option)||id==973&&"Grind".equalsIgnoreCase(option)||id==699&&"Read".equalsIgnoreCase(option)||id==696&&"Read".equalsIgnoreCase(option)||id>=691&&id<=693&&"Read".equalsIgnoreCase(option)||Native950DigSiteMuseum.handlesItem(id,option);}
    @Override public void useInventory(Player p,int slot,int id,String option){if(Native950DigSiteMuseum.handlesItem(id,option)){Native950DigSiteMuseum.item(p,slot,false,id,option);return;}if(id==679)searchTray(p,slot);else if(id==973){if(at(p,7)&&Native950Toolbelt.has(p,233)){Claim c=new Claim(p,null,null);Native950QuestExchange.exchangeSlot(p,slot,id,new Item[]{new Item(704)},()->word(p),c::current,()->{});}}else if(id==699)p.sendMessage("Tremble, mortal, before the altar of our lord Zaros.");else if(id==696)p.sendMessage("Terry Balando permits the bearer to use the mine shafts.");else p.sendMessage("An Earth Sciences level "+(id-690)+" certificate.");}
    @Override public boolean handlesWorn(Player p,int slot,int id,String option){return Native950DigSiteMuseum.handlesItem(id,option);}
    @Override public void useWorn(Player p,int slot,int id,String option){Native950DigSiteMuseum.item(p,slot,true,id,option);}
    static Item[] pickpocketLoot(Player p,NPC n,Item[] normal,IntUnaryOperator rng){if(n.getId()!=613||!inside(n,3320,3380,3395,3456)||quest().status(p)==2)return normal;for(Item i:normal)if(i.getId()==995&&rng.applyAsInt(4)<3)return new Item[]{new Item(671)};return normal;}
    @Override protected void verifyMore(Native950QuestCatalog.Quest q){if(q.id!=273||q.points!=2||variable()!=2205||varbit()||started()!=1||completed()!=9||!q.prerequisites.isEmpty())throw new IllegalStateException("Dig Site cache quest drift");
        if(!"Level 3 grid".equals(ObjectDefinitions.getObjectDefinitions(89767).name)||!"Dig Site pendant (5)".equals(Native950CacheItems.definition(11194).name))throw new IllegalStateException("Dig Site object/item drift");}
}
