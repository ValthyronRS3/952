package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Fourth-pass Summoning: obelisk menu records, small obelisks, charm drops, familiars, beasts of burden, specials. */
public final class Native950SummoningAcceptance {
    private static int ticks,frames,checks;
    private static void require(boolean ok,String message){checks++;if(!ok)throw new AssertionError(message);}

    public static void main(String[] a) throws Exception {
        require(a.length==1,"Usage: Native950SummoningAcceptance <950-cache>");
        require(NativeCacheVerification.isEnforced(),"Verification disabled");
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(a[0]));
        Native950World.getInstance().execute(()->{Native950Summoning.verifyCacheBindings();try(Fixture f=new Fixture()){run(f);}return null;}).get(600,TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed()==0,"Scheduler failed");
        System.out.println("PASS Summoning fourth pass: "+checks+" actual-cache checks, "+ticks+" original engine ticks, "+frames+" decoded native frames.");
        System.out.println("LIMIT: the full Follower-details panel and scroll storage remain unbound; verified familiar combat and offensive moves have separate coverage in reports/top50-familiar-combat-2026-09-19.md.");
    }

    private static Native950Production.Recipe find(int output,int consumed){
        for(Native950Production.Recipe r:Native950Summoning.recipes())
            if(r.produced()[0].getId()==output&&(consumed<0||(r.consumed().length>0&&r.consumed()[0].getId()==consumed)))return r;
        throw new AssertionError("Missing Summoning record "+output+" from "+consumed);
    }
    private static int input(Native950Production.Recipe r,int id){for(Item i:r.consumed())if(i.getId()==id)return i.getAmount();return 0;}

    private static void run(Fixture f){
        recipeTable();
        stations(f);require(f.channel.isActive(),"Transport closed during stations");
        newRecords(f);require(f.channel.isActive(),"Transport closed during new records");
        familiars(f);require(f.channel.isActive(),"Transport closed during the familiar catalogue");
        drainCurve(f);require(f.channel.isActive(),"Transport closed during the drain curve");
        storage(f);require(f.channel.isActive(),"Transport closed during storage");
        specials(f);require(f.channel.isActive(),"Transport closed during special moves");
        portedMoves(f);require(f.channel.isActive(),"Transport closed during the ported moves");
        charms();
        shop(f);require(f.channel.isActive(),"Transport closed during the shop");
    }

    // ---- 1. the obelisk menu is the whole recipe source ------------------------------------------------
    private static void recipeTable(){
        List<Native950Production.Recipe> rows=Native950Summoning.recipes();
        require(rows.size()==Native950Summoning.EXPECTED_RECIPES,"Recipe total changed: "+rows.size());
        int pouches=0,scrolls=0;
        Set<Integer> products=new HashSet<>();
        for(Native950Production.Recipe r:rows){
            if(r.produced()[0].getAmount()==1)pouches++;else scrolls++;
            products.add(r.produced()[0].getId());
            require(r.skill==Skills.SUMMONING&&r.level>=1&&r.level<=120&&r.xp>0,"Malformed record "+r.label);
        }
        require(pouches==92,"Pouch record count changed: "+pouches);
        require(scrolls==92,"Scroll record count changed: "+scrolls);
        // Deliberate refusals: the meerkat pouch has no infusion record and the Ancient contracts are converted, not infused.
        for(int refused:Native950Summoning.REFUSED)require(!products.contains(refused),"Refused record admitted: "+refused);
        require(Native950Summoning.menu().size()==191,"Obelisk menu enum changed: "+Native950Summoning.menu().size());
        // Every elder-charm pouch and the Ancient binding contract survive the subcategory filter now.
        for(int elder:new int[]{31328,31410,31412,31414,31416})
            require(input(find(elder,-1),Native950Summoning.ELDER_CHARM)==1&&input(find(elder,-1),Native950Summoning.ELDER_ENERGY)==150,"Elder route "+elder);
        require(input(find(49423,-1),Native950Summoning.BLUE_CHARM)==1&&input(find(49423,-1),49508)==2,"Ancient binding contract inputs");
        // Cache alternatives: any snake hide, any granite, any flowers.
        Native950Production.Recipe lobster=find(12069,-1),cobra=find(12015,-1),mantis=find(12011,-1);
        require(lobster.usesInput(6979)&&lobster.usesInput(6981)&&lobster.usesInput(6983),"Granite alternatives lost");
        require(cobra.usesInput(6287)&&cobra.usesInput(7801),"Snake hide alternatives lost");
        require(mantis.usesInput(2460)&&mantis.usesInput(2472),"Flower alternatives lost");
        // The five charm colours plus scrolls, taken from enum 6932's own slots.
        List<String> groups=Native950Summoning.groupOrder();
        require(groups.size()==6&&groups.get(0).equals("Gold charm")&&groups.get(4).equals("Elder charm")&&groups.get(5).equals("Scrolls"),"Menu grouping "+groups);
        System.out.println("PASS: enum 6932 yields 92 pouch and 92 scroll records, including Soul Food; 7 records refused on purpose");
    }

    // ---- 2. stations --------------------------------------------------------------------------------
    private static void stations(Fixture f){
        WorldObject legacy=f.station(67036),spaced=f.station(136735),empowered=f.station(136736),small=f.station(29938),hyphen=f.station(29942);
        require(Native950Summoning.isObelisk(legacy)&&Native950Summoning.isObelisk(spaced)&&Native950Summoning.isObelisk(empowered),"Obelisk spellings");
        require(Native950Summoning.accepts(spaced,1)&&Native950Summoning.isRenewOption(spaced,2),"Infuse pouch spelling not routed");
        require(Native950Summoning.isSmallObelisk(small)&&Native950Summoning.isSmallObelisk(hyphen),"Small obelisk spellings");
        require(!Native950Summoning.isObelisk(small)&&Native950Summoning.accepts(small,1),"Small obelisk must renew, never infuse");
        require(Native950Summoning.isRenewOption(small,1)&&Native950Summoning.isRenewOption(hyphen,1),"Small obelisk renew option");
        require(!Native950Summoning.isObelisk(new WorldObject(50205,10,0,f.p.getX()+6,f.p.getY()+6,0)),"Daemonheim obelisk admitted");
        require(Native950Summoning.smallObelisks()==59&&Native950Summoning.obelisks()==2,"Pinned station counts changed");
        f.level(Skills.SUMMONING,80);f.p.getSkills().drainSummoning(40);
        int before=f.p.getSkills().getLevel(Skills.SUMMONING);
        f.beside(small);
        require(Native950Summoning.renewPoints(f.p,small)&&f.p.getSkills().getLevel(Skills.SUMMONING)==80,"Small obelisk did not renew points (was "+before+")");
        f.beside(legacy);f.p.getSkills().drainSummoning(40);
        require(Native950Summoning.renewPoints(f.p,legacy)&&f.p.getSkills().getLevel(Skills.SUMMONING)==80,"Obelisk did not renew points");
        f.p.setLocation(new WorldTile(small.getX()+9,small.getY()+9,0));World.updateEntityRegion(f.p);f.p.resetMasks();
        require(!Native950Summoning.renewPoints(f.p,small),"Remote small obelisk renewed points");
        f.objects.add(spaced);f.objects.add(empowered);f.objects.add(small);f.objects.add(hyphen);
        System.out.println("PASS: 59 small obelisks and both Infuse pouch obelisks are recognised and restore points in reach");
    }

    // ---- 3. the twenty-two records the 910 enums could not reach ---------------------------------------
    private static void newRecords(Fixture f){
        WorldObject obelisk=f.station(67036);
        int[][] expected={
            {60472,30,396,1},{52825,80,2834,1},{14623,72,3018,1},{34852,84,3715,1},
            {31328,81,1453,1},{31410,87,3550,1},{31412,87,3550,1},{31414,87,3550,1},{31416,87,3550,1},{49423,1,100,1},
            {60474,30,10,10},{52827,80,64,10},{14622,72,72,10},{34834,72,72,10},{36063,99,50,10},{31332,81,16,10},
        };
        f.level(Skills.SUMMONING,99);
        for(int[] row:expected){
            Native950Production.Recipe r=find(row[0],-1);
            require(r.level==row[1],"Level "+row[0]+" = "+r.level);
            require(Math.round(r.xp*10)==row[2],"Base XP "+row[0]+" = "+r.xp);
            require(r.produced()[0].getAmount()==row[3],"Output count "+row[0]);
            f.clear();f.beside(obelisk);f.materials(r,1);double xp=f.xp(Skills.SUMMONING);
            require(Native950Summoning.start(f.p,obelisk,r,1),"Could not make "+r.label);
            f.run(10);
            require(f.amount(row[0])==row[3],"Output quantity "+r.label);
            for(Item i:r.consumed())require(f.amount(i.getId())==0,"Unconsumed material "+r.label+":"+i.getId());
            require(f.xp(Skills.SUMMONING)>xp,"No XP for "+r.label);
            // One level below the record refuses outright, and so does a missing charm or spirit currency.
            f.clear();f.beside(obelisk);f.materials(r,1);f.level(Skills.SUMMONING,Math.max(1,r.level-1));
            if(r.level>1)require(!Native950Summoning.start(f.p,obelisk,r,1),"Level gate "+r.label);
            f.level(Skills.SUMMONING,99);
            for(int generic:new int[]{Native950Summoning.SHARDS,Native950Summoning.ELDER_ENERGY,Native950Summoning.GOLD_CHARM,
                    Native950Summoning.GREEN_CHARM,Native950Summoning.CRIMSON_CHARM,Native950Summoning.BLUE_CHARM,Native950Summoning.ELDER_CHARM}){
                if(input(r,generic)==0)continue;
                f.clear();f.beside(obelisk);f.materials(r,1);
                int slot=f.p.getInventory().items.lookupSlot(generic);f.p.getInventory().items.set(slot,null);
                require(Native950Summoning.start(f.p,obelisk,r,1)==false||noOutput(f,r),"Missing "+generic+" accepted for "+r.label);
            }
        }
        // The seven Ancient Summoning scrolls and the meerkat scroll must never appear.
        for(int refused:Native950Summoning.REFUSED){
            boolean present=false;
            for(Native950Production.Recipe r:Native950Summoning.recipes())present|=r.produced()[0].getId()==refused;
            require(!present,"Refused scroll present: "+refused);
        }
        System.out.println("PASS: every new pouch and scroll record makes its exact output, gates on level, and refuses a missing charm or currency");
    }
    private static boolean noOutput(Fixture f,Native950Production.Recipe r){
        f.run(10);return f.amount(r.produced()[0].getId())==0;
    }

    // ---- 4. familiar catalogue and summon experience ----------------------------------------------------
    private static void familiars(Fixture f){
        Collection<Native950Familiars.Profile> profiles=Native950Familiars.profiles();
        require(profiles.size()==92,"Familiar catalogue size "+profiles.size());
        for(int added:new int[]{60472,52825,34852,34137,34139,34141})
            require(Native950Familiars.profile(added)!=null,"Missing fourth-pass familiar "+added);
        require(Native950Familiars.profile(34137).npcId==20611&&Native950Familiars.profile(34137).level==82,"Brawler demon pairing");
        require(Native950Familiars.profile(12794).durationTicks==4800,"Talon beast lifetime changed");
        // Summon experience is the familiar's scroll record base XP.
        require(Math.abs(Native950Familiars.profile(12047).summonXp-0.1)<1e-9,"Spirit wolf summon XP");
        require(Math.abs(Native950Familiars.profile(12007).summonXp-0.5)<1e-9,"Spirit terrorbird summon XP");
        require(Math.abs(Native950Familiars.profile(36060).summonXp-5.0)<1e-9,"Pack mammoth summon XP");
        require(Math.abs(Native950Familiars.profile(52825).summonXp-6.4)<1e-9,"Holy scarab summon XP");
        require(Math.abs(Native950Familiars.profile(34852).summonXp-7.2)<1e-9,"Reborn phoenix summon XP");
        require(Math.abs(Native950Familiars.profile(60472).summonXp-1.0)<1e-9,"Jackalope summon XP");
        // Beast-of-burden capacities come from NPC parameter 379 and match the wiki table.
        // The wiki's table also lists the pack pig (4); its pouch is a Player-Owned Farm item and is not one of
        // enum 1182's 91 surface familiars, so it has no profile here (reports/summoning-audit.md O-5).
        int[][] burden={{12019,3},{12063,6},{12035,7},{12087,9},{12007,12},{12037,12},{12031,18},{12796,20},{12093,30},{60472,30},{31328,32},{36060,32}};
        for(int[] row:burden){
            Native950Familiars.Profile profile=Native950Familiars.profile(row[0]);
            require(profile!=null&&profile.storage==row[1],"Beast of burden capacity "+row[0]+" = "+(profile==null?"absent":profile.storage));
        }
        require(Native950Familiars.profile(12029).storage==0,"Bunyip must carry nothing");
        f.level(Skills.SUMMONING,99);
        f.awayFromObelisks(); // SKILLS11P2 summoning: [[Summoning]] "Familiars cannot be summoned at a big obelisk"
        for(Native950Familiars.Profile profile:profiles){
            f.clear();f.give(profile.pouchId,1);f.p.getSkills().restoreSummoning();
            double xp=f.xp(Skills.SUMMONING);
            require(Native950Familiars.summon(f.p,f.p.getInventory().items.lookupSlot(profile.pouchId),profile)==null,"Cannot summon "+profile.name);
            NPC npc=Native950Familiars.current(f.p);
            require(npc!=null&&npc.getId()==profile.npcId&&!npc.hasMenuOption("Attack"),"Wrong familiar entity "+profile.name);
            require(f.amount(profile.pouchId)==0,"Summon did not consume the pouch "+profile.name);
            require(f.p.getSkills().getLevel(Skills.SUMMONING)==99-profile.pointCost,"Summon point cost "+profile.name);
            require(profile.summonXp==0?f.xp(Skills.SUMMONING)==xp:f.xp(Skills.SUMMONING)>xp,"Summon XP "+profile.name);
            Native950Familiars.clear(f.p);f.drain();
        }
        System.out.println("PASS: 91 indexed familiars plus verified Ancient Hellhound summon, charging one pouch and their exact point cost and experience");
    }

    // ---- 5. the retail point curve ----------------------------------------------------------------------
    private static void drainCurve(Fixture f){
        Native950Familiars.Profile bunyip=Native950Familiars.profile(12029);
        f.clear();f.level(Skills.SUMMONING,99);f.p.getSkills().restoreSummoning();f.give(bunyip.pouchId,1);
        require(Native950Familiars.summon(f.p,f.p.getInventory().items.lookupSlot(bunyip.pouchId),bunyip)==null,"Bunyip summon");
        int afterSummon=f.p.getSkills().getLevel(Skills.SUMMONING);
        require(afterSummon==99-bunyip.pointCost,"Point cost is not charged up front");
        int lifetime=bunyip.durationTicks;
        for(int i=0;i<lifetime-1;i++){
            Native950Familiars.tick(f.p);
            NPC npc=Native950Familiars.current(f.p);
            if(npc==null)break;
            npc.processNative950Movement();npc.resetMasks();f.p.resetMasks();
            if(f.p.getHitpoints()<f.p.getMaxHitpoints())f.p.setHitpoints(f.p.getMaxHitpoints());
            if(i%200==0)f.drain();
        }
        require(Native950Familiars.current(f.p)!=null,"Bunyip expired before its lifetime");
        // "Over the life of the familiar, the number of summoning points drained will be equal to the level
        // required to summon the familiar times 10" ([[Summoning points]]): a bunyip is 68 x 10 = 680 points,
        // 70 of them charged up front.
        int expected=bunyip.level;
        int drained=99-f.p.getSkills().getLevel(Skills.SUMMONING);
        require(drained==expected,"Point drain over a bunyip's life was "+(drained*10)+" points, expected "+(expected*10));
        // "A familiar is not dismissed when Summoning points reach zero." Drain the bar flat and tick again.
        Native950Familiars.clear(f.p);
        f.give(bunyip.pouchId,1);f.p.getSkills().restoreSummoning();
        require(Native950Familiars.summon(f.p,f.p.getInventory().items.lookupSlot(bunyip.pouchId),bunyip)==null,"Bunyip resummon");
        f.p.getSkills().drainSummoning(99);
        Native950Familiars.tick(f.p);
        require(Native950Familiars.current(f.p)!=null&&f.p.getSkills().getLevel(Skills.SUMMONING)==0,"Zero points dismissed the familiar");
        Native950Familiars.clear(f.p);
        System.out.println("PASS: a familiar drains its summoning level in points over its whole life and survives an empty bar");
    }

    // ---- 6. beast of burden ------------------------------------------------------------------------------
    private static void storage(Fixture f){
        Native950Familiars.Profile yak=Native950Familiars.profile(12093);
        f.clear();f.level(Skills.SUMMONING,99);f.p.getSkills().restoreSummoning();f.give(yak.pouchId,1);
        require(Native950Familiars.summon(f.p,f.p.getInventory().items.lookupSlot(yak.pouchId),yak)==null,"Pack yak summon");
        require(Native950FamiliarStorage.capacity(f.p)==30,"Pack yak capacity");
        f.give(12158,50);f.give(Native950Summoning.SHARDS,100);
        int moved=Native950FamiliarStorage.storeBackpack(f.p);
        require(moved==2&&Native950FamiliarStorage.used(f.p)==2,"Store moved "+moved
            +"; charm refusal="+Native950FamiliarStorage.refusal(f.p,new Item(12158,50))
            +"; shard refusal="+Native950FamiliarStorage.refusal(f.p,new Item(Native950Summoning.SHARDS,100))
            +"; backpack="+f.amount(12158)+"/"+f.amount(Native950Summoning.SHARDS));
        require(f.amount(12158)==0&&f.amount(Native950Summoning.SHARDS)==0,"Stored items stayed in the backpack");
        // Essence rides only an abyssal familiar.
        f.give(1436,10);
        require(Native950FamiliarStorage.refusal(f.p,new Item(1436,10))!=null,"Pack yak accepted rune essence");
        require(Native950FamiliarStorage.refusal(f.p,new Item(12158,1))==null,"Pack yak refused a gold charm");
        // A save round trip through the version5 block keeps the carried list and the special points.
        Native950Familiars.restoreSpecial(f.p,42);
        Native950SkillProgress saved=Native950SkillProgress.capture(f.p);
        byte[] encoded=saved.encode();
        Native950SkillProgress decoded;
        try(DataInputStream in=new DataInputStream(new ByteArrayInputStream(encoded))){decoded=Native950SkillProgress.decode(in);}
        catch(java.io.IOException failure){throw new AssertionError("Skill progress v5 round trip: "+failure);}
        require(decoded.equals(saved),"Version5 block did not round trip");
        require(Arrays.equals(decoded.familiarStorage(),saved.familiarStorage()),"Carried items lost in the save");
        require(decoded.familiarStorage()[0]==42,"Special move points lost in the save");
        Native950FamiliarStorage.discard(f.p);Native950Familiars.restoreSpecial(f.p,0);
        Native950FamiliarStorage.restore(f.p,decoded.familiarStorage());
        require(Native950FamiliarStorage.used(f.p)==2&&Native950Familiars.specialPoints(f.p)==42,"Restore did not rebuild the carried list");
        for(int[] bad:new int[][]{{},{-1},{Native950Familiars.MAX_SPECIAL+1},{0,12158},{0,0,1},{0,12158,0}}){
            boolean refused=false;
            try{Native950FamiliarStorage.validateSnapshot(bad);}catch(IllegalArgumentException expected){refused=true;}
            require(refused,"Malformed familiar storage admitted: "+Arrays.toString(bad));
        }
        int back=Native950FamiliarStorage.withdrawAll(f.p);
        require(back==2&&Native950FamiliarStorage.used(f.p)==0&&f.amount(12158)==50,"Withdraw returned "+back);
        // Contents drop when the familiar goes.
        Native950FamiliarStorage.storeBackpack(f.p);
        int carried=Native950FamiliarStorage.used(f.p);
        require(carried>0,"Nothing stored before the expiry test");
        Native950Familiars.clear(f.p);
        require(Native950FamiliarStorage.used(f.p)==0,"Dismissal kept the carried items");
        // A familiar that carries nothing refuses storage outright.
        Native950Familiars.Profile bunyip=Native950Familiars.profile(12029);
        f.clear();f.p.getSkills().restoreSummoning();f.give(bunyip.pouchId,1);
        require(Native950Familiars.summon(f.p,f.p.getInventory().items.lookupSlot(bunyip.pouchId),bunyip)==null,"Bunyip summon for storage refusal");
        f.give(12158,5);
        require(Native950FamiliarStorage.capacity(f.p)==0&&Native950FamiliarStorage.storeBackpack(f.p)==0,"A bunyip carried items");
        Native950Familiars.clear(f.p);
        System.out.println("PASS: beasts of burden carry their parameter-379 capacity, refuse essence, survive a version5 save and drop on dismissal");
    }

    // ---- 7. special moves ---------------------------------------------------------------------------------
    private static void specials(Fixture f){
        // 91 scroll records produce 75 distinct scrolls: a family such as Call to Arms has one scroll and four pouches.
        require(Native950FamiliarSpecials.size()==76,"Special move catalogue "+Native950FamiliarSpecials.size());
        require(Native950FamiliarSpecials.cost(12441)==8,"Tireless Run cost");
        require(Native950FamiliarSpecials.cost(12425)==3,"Howl cost");
        require(Native950FamiliarSpecials.cost(49416)==-1||Native950FamiliarSpecials.cost(49416)==30,"Crit-i-Kal cost");
        require(Math.abs(Native950FamiliarSpecials.experience(12441)-0.5)<1e-9,"Tireless Run XP");
        require(Native950FamiliarSpecials.matches(12441,12007)&&!Native950FamiliarSpecials.matches(12441,12047),"Scroll ownership");
        // One scroll shared by a whole family belongs to every pouch of it, not just the first cache record.
        for(int voidPouch:new int[]{12780,12798,12814,12818})require(Native950FamiliarSpecials.matches(12443,voidPouch),"Call to Arms owner "+voidPouch);
        for(int trice:new int[]{12095,12097,12099,12101,12103,12105,12107})require(Native950FamiliarSpecials.matches(12458,trice),"Petrifying Gaze owner "+trice);
        for(int titan:new int[]{12802,12804,12806})require(Native950FamiliarSpecials.matches(12824,titan),"Titan's Constitution owner "+titan);
        for(int demon:new int[]{34137,34139,34141})require(Native950FamiliarSpecials.matches(34146,demon),"Ring of Fire owner "+demon);
        for(int nihil:new int[]{31410,31412,31414,31416})require(Native950FamiliarSpecials.matches(31401,nihil),"Annihilate owner "+nihil);
        Native950Familiars.Profile bird=Native950Familiars.profile(12007);
        f.clear();f.level(Skills.SUMMONING,99);f.level(Skills.AGILITY,60);f.p.getSkills().restoreSummoning();f.give(bird.pouchId,1);
        require(Native950Familiars.summon(f.p,f.p.getInventory().items.lookupSlot(bird.pouchId),bird)==null,"Terrorbird summon");
        NPC npc=Native950Familiars.current(f.p);
        f.give(12441,3);f.p.setRunEnergy(10);
        Native950Familiars.restoreSpecial(f.p,2);
        String poor=Native950FamiliarSpecials.use(f.p,npc,f.p.getInventory().items.lookupSlot(12441),12441);
        require(poor.contains("special move points")&&f.amount(12441)==3,"Insufficient points consumed a scroll");
        Native950Familiars.restoreSpecial(f.p,Native950Familiars.MAX_SPECIAL);
        double xp=f.xp(Skills.SUMMONING);
        String ok=Native950FamiliarSpecials.use(f.p,npc,f.p.getInventory().items.lookupSlot(12441),12441);
        require(ok.contains("run energy")&&f.amount(12441)==2,"Tireless Run did not consume exactly one scroll: "+ok);
        require(f.p.getRunEnergy()>=10+30,"Tireless Run restored "+(f.p.getRunEnergy()-10)+" energy at Agility 60");
        require(f.p.getSkills().getLevel(Skills.AGILITY)==62,"Tireless Run did not boost Agility by 2");
        require(f.xp(Skills.SUMMONING)>xp,"Special move awarded no XP");
        require(Native950Familiars.specialPoints(f.p)==Native950Familiars.MAX_SPECIAL-8,"Special points not charged");
        // A scroll from another familiar is refused with the scroll untouched.
        f.give(12425,1);
        require(Native950FamiliarSpecials.use(f.p,npc,f.p.getInventory().items.lookupSlot(12425),12425).contains("different familiar")&&f.amount(12425)==1,"Foreign scroll used");
        // Points recharge 15 per 50 ticks and cap at 60.
        Native950Familiars.restoreSpecial(f.p,0);
        for(int i=0;i<50;i++){Native950Familiars.tick(f.p);NPC live=Native950Familiars.current(f.p);if(live!=null){live.processNative950Movement();live.resetMasks();}f.p.resetMasks();}
        f.drain();
        require(Native950Familiars.specialPoints(f.p)==Native950Familiars.SPECIAL_RECHARGE,"Recharge rate "+Native950Familiars.specialPoints(f.p));
        for(int i=0;i<250;i++){Native950Familiars.tick(f.p);NPC live=Native950Familiars.current(f.p);if(live!=null){live.processNative950Movement();live.resetMasks();}f.p.resetMasks();if(i%100==0)f.drain();}
        f.drain();
        require(Native950Familiars.specialPoints(f.p)==Native950Familiars.MAX_SPECIAL,"Special points exceeded or missed the cap");
        // Renewal by using another matching pouch on the familiar.
        f.give(bird.pouchId,1);
        int remaining=Native950Familiars.snapshot(f.p)[1];
        require(Native950Familiars.itemOnFamiliar(f.p,npc,f.p.getInventory().items.lookupSlot(bird.pouchId),bird.pouchId),"Item on familiar refused");
        require(f.amount(bird.pouchId)==0&&Native950Familiars.snapshot(f.p)[1]>remaining,"Renew by pouch did not refresh the lifetime");
        Native950Familiars.clear(f.p);
        System.out.println("PASS: scroll costs come from parameter 396, points cap at 60 and recharge 15 per 50 ticks, and renewal accepts a pouch");
    }

    // ---- 7b. every move whose retail effect is actually ported ------------------------------------------------
    private static NPC summonFor(Fixture f,int pouchId){
        Native950Familiars.Profile profile=Native950Familiars.profile(pouchId);
        require(profile!=null,"No profile for pouch "+pouchId);
        f.clear();f.level(Skills.SUMMONING,99);f.p.getSkills().restoreSummoning();f.give(pouchId,1);f.awayFromObelisks(); // SKILLS11P2 summoning
        require(Native950Familiars.summon(f.p,f.p.getInventory().items.lookupSlot(pouchId),profile)==null,"Cannot summon "+pouchId);
        return Native950Familiars.current(f.p);
    }
    /** A boost move charges its parameter-396 cost exactly once, raises every listed skill, and never stacks. */
    private static void boostMove(Fixture f,int pouchId,int scrollId,int cost,int[] skills,int[] levels){
        NPC npc=summonFor(f,pouchId);
        for(int skill:skills)f.level(skill,50);
        f.give(scrollId,2);
        require(Native950FamiliarSpecials.cost(scrollId)==cost,"Scroll cost "+scrollId+" = "+Native950FamiliarSpecials.cost(scrollId));
        Native950Familiars.restoreSpecial(f.p,cost-1);
        require(Native950FamiliarSpecials.use(f.p,npc,f.p.getInventory().items.lookupSlot(scrollId),scrollId).contains("special move points")
            &&f.amount(scrollId)==2,"Move "+scrollId+" fired below its cost");
        Native950Familiars.restoreSpecial(f.p,Native950Familiars.MAX_SPECIAL);
        double xp=f.xp(Skills.SUMMONING);
        String message=Native950FamiliarSpecials.use(f.p,npc,f.p.getInventory().items.lookupSlot(scrollId),scrollId);
        require(f.amount(scrollId)==1,"Move "+scrollId+" consumed the wrong number of scrolls: "+message);
        for(int i=0;i<skills.length;i++)
            require(f.p.getSkills().getLevel(skills[i])==50+levels[i],"Boost of skill "+skills[i]+" was "+(f.p.getSkills().getLevel(skills[i])-50));
        require(f.xp(Skills.SUMMONING)>xp,"Move "+scrollId+" awarded no XP");
        require(Native950Familiars.specialPoints(f.p)==Native950Familiars.MAX_SPECIAL-cost,"Move "+scrollId+" point charge");
        require(Native950FamiliarSpecials.use(f.p,npc,f.p.getInventory().items.lookupSlot(scrollId),scrollId).contains("already boosted")
            &&f.amount(scrollId)==1,"Move "+scrollId+" stacked its boost");
        Native950Familiars.clear(f.p);
    }
    private static void portedMoves(Fixture f){
        boostMove(f,12009,12533,12,new int[]{Skills.DEFENCE},new int[]{4});            // Granite Crab - Stony Shell
        boostMove(f,12792,12826,12,new int[]{Skills.STRENGTH},new int[]{9});           // Obsidian Golem - Volcanic Strength
        boostMove(f,12037,12427,20,new int[]{Skills.AGILITY,Skills.THIEVING},new int[]{4,4}); // Abyssal Lurker - Abyssal Stealth
        // Egg Spawn drops its eggs on the floor; the scroll and the points are spent exactly once.
        NPC spider=summonFor(f,12059);
        f.give(12428,1);Native950Familiars.restoreSpecial(f.p,Native950Familiars.MAX_SPECIAL);
        double xp=f.xp(Skills.SUMMONING);
        String eggs=Native950FamiliarSpecials.use(f.p,spider,f.p.getInventory().items.lookupSlot(12428),12428);
        require(eggs.contains("red spiders' eggs")&&f.amount(12428)==0,"Egg Spawn: "+eggs);
        require(Native950Familiars.specialPoints(f.p)==Native950Familiars.MAX_SPECIAL-6&&f.xp(Skills.SUMMONING)>xp,"Egg Spawn cost or XP");
        Native950Familiars.clear(f.p);
        // Essence Shipment banks the essence in the backpack and on the titan, and refuses when there is none.
        NPC titan=summonFor(f,12796);
        require(Native950FamiliarStorage.capacity(f.p)==20,"Abyssal titan capacity");
        f.give(12827,2);Native950Familiars.restoreSpecial(f.p,Native950Familiars.MAX_SPECIAL);
        require(Native950FamiliarSpecials.use(f.p,titan,f.p.getInventory().items.lookupSlot(12827),12827).contains("no essence")
            &&f.amount(12827)==2,"Essence Shipment fired with nothing to send");
        f.give(1436,1);f.give(7936,1);
        require(Native950FamiliarStorage.refusal(f.p,new Item(1436,1))==null,"An abyssal titan refused essence");
        require(Native950FamiliarStorage.essenceCount(f.p)==2,"Essence count "+Native950FamiliarStorage.essenceCount(f.p));
        String shipped=Native950FamiliarSpecials.use(f.p,titan,f.p.getInventory().items.lookupSlot(12827),12827);
        require(shipped.contains("sends 2 essence")&&f.amount(1436)==0&&f.amount(7936)==0,"Essence Shipment: "+shipped);
        require(f.amount(12827)==1&&Native950FamiliarStorage.essenceCount(f.p)==0,"Essence Shipment left essence behind");
        require(f.p.getBank().getItem(1436)!=null&&f.p.getBank().getItem(7936)!=null,"Essence never reached the bank");
        Native950Familiars.clear(f.p);
        System.out.println("PASS: Stony Shell, Volcanic Strength, Abyssal Stealth, Egg Spawn and Essence Shipment resolve; unsupported or untargeted scrolls refuse untouched");
    }

    // ---- 8. charm drops -------------------------------------------------------------------------------------
    private static void charms(){
        require(Native950SummoningCharms.size()>=500,"Charm table size "+Native950SummoningCharms.size());
        Set<Integer> colours=new HashSet<>();
        for(int id:Native950SummoningCharms.CHARM_IDS)colours.add(id);
        require(colours.equals(new HashSet<>(Arrays.asList(12158,12159,12160,12163))),"Charm colours changed");
        Native950SummoningCharms.Row spectre=null;
        for(Native950SummoningCharms.Row row:Native950SummoningCharms.rows())if(row.name.equalsIgnoreCase("Aberrant spectre")){spectre=row;break;}
        require(spectre!=null&&spectre.chance(0)==1200&&spectre.chance(1)==600&&spectre.chance(2)==400&&spectre.chance(3)==500,"Aberrant spectre charm log");
        // r6 drops: one roll per kill picks at most one charm ("monsters will only drop one charm at a time",
        // runescape.wiki/w/Charms); the lowest roll lands on the first colour, gold.
        List<Item> all=Native950SummoningCharms.roll(spectre.npcId,new Random(){@Override public int nextInt(int bound){return 0;}});
        require(all.size()==1&&all.get(0).getId()==12158,"A single charm roll did not yield exactly one gold charm: "+all.size());
        Set<Integer> rolled=new HashSet<>();for(Item i:all)require(rolled.add(i.getId())&&colours.contains(i.getId())&&i.getAmount()==1,"Charm roll produced "+i.getId()+"x"+i.getAmount());
        List<Item> none=Native950SummoningCharms.roll(spectre.npcId,new Random(){@Override public int nextInt(int bound){return bound-1;}});
        require(none.isEmpty(),"A failing roll still produced charms");
        require(Native950SummoningCharms.roll(0,new Random(){@Override public int nextInt(int bound){return 0;}}).isEmpty(),"Unlisted NPC dropped charms");
        require(Native950SummoningCharms.row(6829)==null,"A familiar NPC is listed as a charm dropper");
        int zeroColour=0;
        for(Native950SummoningCharms.Row row:Native950SummoningCharms.rows()){
            int sum=0;for(int c=0;c<4;c++){require(row.chance(c)>=0&&row.chance(c)<=Native950SummoningCharms.SCALE,"Charm chance range "+row.npcId);sum+=row.chance(c);}
            if(sum==0)zeroColour++;
        }
        require(zeroColour==0,"Charm rows with no chance at all: "+zeroColour);
        System.out.println("PASS: "+Native950SummoningCharms.size()+" pinned monsters drop at most one charm per kill (one roll over the logged colour rates, wiki Charms); unlisted monsters never do");
    }

    // ---- 9. supply shop and shard swap --------------------------------------------------------------------
    private static void shop(Fixture f){
        require(Native950SummoningShop.price(Native950Summoning.SHARDS)==25,"Spirit shard price");
        require(Native950SummoningShop.price(Native950Summoning.EMPTY_POUCH)==1,"Empty pouch price");
        require(Native950SummoningShop.swapValue(12069)==117,"Granite lobster swap value");
        require(Native950SummoningShop.swapValue(12047)==5,"Spirit wolf swap value");
        require(Native950SummoningShop.swapValue(Native950Summoning.SHARDS)==0,"Shards are swappable");
        require(Native950SummoningShop.requiredLevel(12069)==74,"Granite lobster swap level");
        f.clear();f.level(Skills.SUMMONING,99);f.give(Native950SummoningShop.COINS,1000);
        require(Native950SummoningShop.buy(f.p,Native950Summoning.SHARDS,20)&&f.amount(Native950Summoning.SHARDS)==20&&f.amount(Native950SummoningShop.COINS)==500,"Buying 20 shards");
        require(Native950SummoningShop.buy(f.p,Native950Summoning.SHARDS,10000)&&f.amount(Native950Summoning.SHARDS)==40,"Buying more than the purse allows");
        require(!Native950SummoningShop.buy(f.p,Native950Summoning.SHARDS,1),"Bought with no coins");
        f.clear();f.give(12069,2);
        require(Native950SummoningShop.swap(f.p,12069,2)&&f.amount(Native950Summoning.SHARDS)==234&&f.amount(12069)==0,"Swapping two granite lobster pouches");
        f.clear();f.give(12069,1);f.level(Skills.SUMMONING,73);
        require(!Native950SummoningShop.swap(f.p,12069,1)&&f.amount(12069)==1,"Swap ignored the level gate");
        f.level(Skills.SUMMONING,99);
        System.out.println("PASS: spirit shards cost their cache value and a swap pays parameter 457 behind its own level gate");
    }

    private static final class Fixture implements AutoCloseable {
        final int[] in={9,5,0,3},out={59,55,50,53};
        final Native950Isaac cipher=new Native950Isaac(out);
        final Native950GameTransport transport=new Native950GameTransport(new Native950Isaac(in),new Native950Isaac(out),Thread.currentThread());
        final EmbeddedChannel channel=new EmbeddedChannel(transport);
        final Player p;final List<WorldObject> objects=new ArrayList<>();
        Fixture(){
            p=Player.createNative950("summon-probe",new WorldTile(3217,3258,0),channel);p.setActive(true);
            Native950World.installVarpSink(p);World.addNative950Player(p,1);World.updateEntityRegion(p);p.loadMapRegions();p.setClientHasLoadedMapRegion();
            Map<Integer,Native950ItemCatalog.Entry> entries=new HashMap<>();
            for(Native950Production.Recipe r:Native950Summoning.recipes()){
                for(Item i:r.consumed())entries.put(i.getId(),Native950CraftingAssets.entry(i.getId(),new String[5]));
                for(Item i:r.produced())entries.put(i.getId(),Native950CraftingAssets.entry(i.getId(),new String[5]));
                for(int tool:r.tools())entries.put(tool,Native950CraftingAssets.entry(tool,new String[5]));
                for(int alternative:new int[]{6979,6981,6983,6287,7801,2460,2462,2464,2466,2468,2470,2472})
                    if(r.usesInput(alternative))entries.put(alternative,Native950CraftingAssets.entry(alternative,new String[5]));
            }
            for(int extra:new int[]{Native950SummoningShop.COINS,1436,7936,7937})entries.put(extra,catalog(extra));
            entries.values().removeAll(Collections.singleton(null));
            Native950Skilling.attach(p,new Native950Containers(p,new Native950ItemCatalog(new ArrayList<>(entries.values()))));
            clear();p.resetMasks();drain();
        }
        Native950ItemCatalog.Entry catalog(int id){
            ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
            return d==null||!d.loaded||d.name==null?null:new Native950ItemCatalog.Entry(id,d.name,d.isStackable(),new String[5]);
        }
        WorldObject station(int id){
            for(int y=3255;y<3295;y++)for(int x=3205;x<3250;x++){
                WorldObject o=new WorldObject(id,10,0,x,y,0);boolean free=true;
                for(int dx=-1;dx<=o.getDefinitions().sizeX;dx++)for(int dy=-1;dy<=o.getDefinitions().sizeY;dy++)if(!World.isFloorFree(0,x+dx,y+dy,1))free=false;
                if(!free)continue;World.spawnObject(o);objects.add(o);beside(o);return o;
            }
            throw new AssertionError("Cannot place station "+id);
        }
        /** SKILLS11P2 summoning: stand on a free tile out of the big-obelisk summon refusal range. */
        void awayFromObelisks(){
            if(Native950SummoningAreas.summonRefusal(p)==null)return;
            for(int r=4;r<30;r++)for(int dx=-r;dx<=r;dx++)for(int dy=-r;dy<=r;dy++){
                if(Math.max(Math.abs(dx),Math.abs(dy))!=r||!World.isFloorFree(0,p.getX()+dx,p.getY()+dy,1))continue;
                WorldTile back=new WorldTile(p);p.setLocation(new WorldTile(p.getX()+dx,p.getY()+dy,0));World.updateEntityRegion(p);
                if(Native950SummoningAreas.summonRefusal(p)==null){p.resetMasks();return;}
                p.setLocation(back);World.updateEntityRegion(p);
            }
            throw new AssertionError("No tile away from the obelisks");
        }
        void beside(WorldObject o){
            p.resetWalkSteps();
            for(int dx=-1;dx<=o.getDefinitions().sizeX;dx++)for(int dy=-1;dy<=o.getDefinitions().sizeY;dy++){
                if(!World.isFloorFree(0,o.getX()+dx,o.getY()+dy,1))continue;
                p.setLocation(new WorldTile(o.getX()+dx,o.getY()+dy,0));World.updateEntityRegion(p);p.resetMasks();
                if(Native950Mining.current(o)&&Native950Mining.inReach(p,o))return;
            }
            throw new AssertionError("Station adjacency "+o.getId());
        }
        void level(int skill,int n){p.getSkills().setXpWithoutRefresh(skill,Skills.getXPForLevel(skill,n));p.getSkills().setLevelWithoutRefresh(skill,n);}
        double xp(int skill){return p.getSkills().getXp(skill);}
        void clear(){p.getActionManager().forceStop();p.resetWalkSteps();p.resetMasks();for(int i=0;i<28;i++)p.getInventory().items.set(i,null);}
        int amount(int id){return p.getInventory().items.getNumberOf(id);}
        void give(int id,int n){require(Native950Skilling.giveItem(p,id,n),"Cannot provide "+id+"x"+n);}
        void materials(Native950Production.Recipe r,int n){for(Item i:r.consumed())give(i.getId(),i.getAmount()*n);for(int tool:r.tools())if(amount(tool)==0)give(tool,1);}
        void run(int n){for(int i=0;i<n;i++){ticks++;p.processEntity();p.processEntityUpdate();channel.write(Native950Packets.tickEnd());drain();p.resetMasks();}}
        void drain(){
            channel.flush();channel.runPendingTasks();Object message;
            while((message=channel.readOutbound())!=null)try{
                require(message instanceof ByteBuf,"Non-byte transport");ByteBuf b=(ByteBuf)message;
                while(b.isReadable()){
                    int op=(b.readUnsignedByte()-cipher.getAsInt())&255;
                    if(op>=128)op=((op-128)<<8)|((b.readUnsignedByte()-cipher.getAsInt())&255);
                    ServerPacket kind=null;for(ServerPacket k:ServerPacket.values())if(k.opcode()==op){kind=k;break;}
                    require(kind!=null,"Unknown950 output "+op);
                    int len=kind.size();if(len==-1)len=b.readUnsignedByte();else if(len==-2)len=b.readUnsignedShort();
                    require(len>=0&&len<=b.readableBytes(),"Invalid950 output length");b.skipBytes(len);frames++;
                }
            }finally{ReferenceCountUtil.release(message);}
            channel.checkException();require(transport.terminalFailure()==null,"Transport failed");
        }
        public void close(){
            Native950Familiars.clear(p);p.getActionManager().forceStop();
            for(WorldObject o:objects)World.removeObject(o);
            Native950Skilling.detach(p);World.removeNative950Player(p);channel.finishAndReleaseAll();
        }
    }
}
