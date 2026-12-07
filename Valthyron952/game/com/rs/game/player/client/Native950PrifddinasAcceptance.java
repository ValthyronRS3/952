package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Actual mapped scenery and encrypted input; no live character or listening server. */
public final class Native950PrifddinasAcceptance {
    static int checks;
    static void check(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
    static WorldObject object(int id,int x,int y){WorldTile t=new WorldTile(x,y,1);World.getRegion(t.getRegionId(),true);WorldObject o=World.getObjectWithId(t,id);check(o!=null,"Mapped object "+id);return o;}
    static void click(Native950QuestTestFixture f,WorldObject o,int id){f.approach(o);f.run(2);f.objectClick(o,1,id);f.run(2);}
    static NPC npc(int id,int x,int y){NPC n=NPC.createNative950Diagnostic(id,new WorldTile(x,y,1));Native950World.getInstance().addAuthoredNpc(n,null,0);return n;}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);
        System.out.println("PASS Prifddinas: "+checks+" native district checks");System.exit(0);
    }
    static void run()throws Exception{
        Native950Prifddinas.roll=bound->0;
        Native950QuestTestFixture f=new Native950QuestTestFixture("prif-test",new WorldTile(2131,3330,1));
        try{
            WorldObject barrier=object(94185,2162,3382);
            f.move(2163,3383,1);f.objectClick(barrier,1,94185);f.run(4);
            check(f.player.getX()==2161&&f.player.getY()==3383&&f.player.getPlane()==1,"Enter from the east lands at 2161,3383 (at "+f.player.getX()+","+f.player.getY()+","+f.player.getPlane()+" "+f.messages()+")");
            f.move(2161,3383,1);f.objectClick(barrier,1,94185);f.run(4);
            check(f.player.getX()==2163&&f.player.getY()==3383,"Enter from the west lands at 2163,3383 (at "+f.player.getX()+","+f.player.getY()+")");
            WorldObject south=object(94185,2170,3367);
            f.move(2171,3366,1);f.objectClick(south,1,94185);f.run(4);
            check(f.player.getX()==2171&&f.player.getY()==3368,"Southern barrier crosses north (at "+f.player.getX()+","+f.player.getY()+")");
            f.move(2171,3368,1);f.objectClick(south,1,94185);f.run(4);
            check(f.player.getX()==2171&&f.player.getY()==3366,"Southern barrier crosses back south (at "+f.player.getX()+","+f.player.getY()+")");
            World.getRegion(new WorldTile(2162,3382,2).getRegionId(),true);
            WorldObject upper=World.getObjectWithId(new WorldTile(2162,3382,2),94185);
            check(upper!=null,"Upper light-rift barrier");
            f.move(2161,3383,2);f.objectClick(upper,1,94185);f.run(4);
            check(f.player.getX()==2163&&f.player.getY()==3383&&f.player.getPlane()==2,"Upper barrier crosses east (at "+f.player.getX()+","+f.player.getY()+","+f.player.getPlane()+")");
            WorldObject harp=object(94058,2132,3332),rift=object(94229,2167,3372);
            f.level(Skills.CRAFTING,99);click(f,harp,94059);f.run(15);check(f.amount(32622)==0,"Quest gate forbids harp output");
            Native950FarmingSpiritTreesAcceptance.quest(f.player,204,true);
            f.level(Skills.CRAFTING,74);click(f,harp,94059);f.run(15);check(f.amount(32622)==0,"Crafting74 refused");
            f.level(Skills.CRAFTING,75);click(f,harp,94059);check(f.amount(32622)==0,"No dust on initial click");f.run(8);
            check(f.amount(32622)>0,"Real harp produces dust");int count=f.amount(32622);f.input.walking();f.run(12);check(f.amount(32622)==count,"Walking stops harp");
            // SKILLS15 crafting: wiki "Harp" - tuning needs 75 Construction and "Retuning takes 5 ticks" (50 XP per 10% out of tune); the old check pinned an instant, ungated tune.
            Native950Prifddinas.detune(f.player,30);f.level(Skills.CONSTRUCTION,75);double construction=f.xp(Skills.CONSTRUCTION);click(f,harp,94059);f.run(6);
            check(Math.abs(f.xp(Skills.CONSTRUCTION)-construction-150)<0.01&&Native950Prifddinas.detune(f.player)==0,"Tuning pays construction and resets");f.input.walking();
            Native950Prifddinas.detune(f.player,100);f.run(2);check(((f.varps.getOrDefault(4892,0)>>>24)&15)==1,"Detuned harp model reaches client");click(f,harp,94060);f.input.walking();
            f.clearInventory();f.give(32607,1);f.give(32606,1);f.level(Skills.DIVINATION,71);click(f,rift,94229);f.run(12);
            check(f.amount(32606)==0&&f.amount(32607)==1,"Mixed inventory skips ineligible core");check(f.amount(32609)==1,"Light core produced");check(Native950Prifddinas.state(f.player)[0]==1,"Only consumed cores advance reward");
            f.level(Skills.DIVINATION,81);click(f,rift,94229);f.run(8);check(f.amount(32607)==0&&Native950Prifddinas.state(f.player)[1]==1,"Blissful81 conversion");
            f.give(32608,1);f.level(Skills.DIVINATION,90);click(f,rift,94229);f.run(8);check(f.amount(32608)==1,"Manifest90 refused");
            f.level(Skills.DIVINATION,91);click(f,rift,94229);f.run(8);check(f.amount(32608)==0&&Native950Prifddinas.state(f.player)[2]==1,"Manifest91 conversion");
            f.input.walking();f=f.relog("prif-relog");check(Native950Prifddinas.state(f.player)[0]==1,"Core progress survives whole-character save");
            int[][] heralds={{19862,32198,2155,3383},{19858,32200,2261,3383},{19856,32202,2185,3311},{19860,32203,2155,3339},{19861,32204,2230,3411},{19859,32205,2231,3311}};
            for(int[] h:heralds){NPC n=npc(h[0],h[2],h[3]);try{f.clearInventory();f.give(995,1000000);f.approachNpc(n);f.npcClick(n,3);f.run(3);check(f.dialogue()==1188,"Cape menu "+h[0]+" "+f.messages());f.choose(1);f.run(2);check(f.amount(h[1])==1&&f.amount(995)==0,"Authentic cape cost "+h[0]);}finally{n.finish();}}
            NPC ithell=npc(20282,2176,3345);try{f.clearInventory();f.give(6739,1);f.give(32622,4000);f.approachNpc(ithell);check(Native950Prifddinas.upgrade(f.player,ithell,6739,32645),"Lady Ithell exchange");check(f.amount(6739)==0&&f.amount(32622)==0&&f.amount(32645)==1,"Tool exchange custody");check(!Native950Prifddinas.upgrade(f.player,ithell,6739,32645),"No free repeat tool");}finally{ithell.finish();}
            NPC amlodd=npc(20229,2140,3372);try{f.approachNpc(amlodd);check(!Native950Prifddinas.claim(f.player,amlodd),"Premature lamp refused");int[] s=Native950Prifddinas.state(f.player);s[0]=s[1]=s[2]=15;Native950Prifddinas.save(f.player,s);f.clearInventory();check(Native950Prifddinas.claim(f.player,amlodd),"Earned Divination lamp");check(!Native950Prifddinas.claim(f.player,amlodd),"Lamp only once");}finally{amlodd.finish();}
            Native950XpLamps.verify();for(Native950XpLamps.Lamp l:Native950XpLamps.lamps())if(l.id==32823||l.id==32284)check(Native950XpLamps.reward(l,99)==50000,"Fixed50k lamp "+l.id);
            WorldObject furnace=null;for(int rx=34;rx<=35;rx++)for(int ry=51;ry<=52;ry++)for(WorldObject o:World.getRegion((rx<<8)|ry,true).getAllObjects())if(o.getPlane()==1&&o.getX()>=2200&&o.getY()<3330&&Native950Smelting.isFurnace(o)){furnace=o;break;}
            check(furnace!=null,"Trahaearn furnace");f.clearInventory();f.give(32262,2);f.level(Skills.SMITHING,88);f.approach(furnace);check(!Native950Prifddinas.smelt(f.player,furnace,2),"Smithing88 refused");
            f.level(Skills.SMITHING,89);check(Native950Prifddinas.smelt(f.player,furnace,2),"Smithing89 allowed");f.run(12);check(f.amount(32262)==0&&Native950Prifddinas.state(f.player)[3]==2,"Smelting destroys ore and counts");check(Native950ForgeUi.pathForProduct(32262,true)!=null,"Native furnace UI has corrupted ore row");
            WorldObject pillar=object(94324,2218,3400);f.clearInventory();f.give(5341,1);f.give(5343,1);f.give(32665,1);f.level(Skills.FARMING,75);
            click(f,pillar,94330);f.run(12);check(Native950HarmonyPillars.read(f.player)[0].raked==3,"Rake native pillar");f.input.walking();f.useItemOnObject(32665,pillar);f.run(4);
            Native950HarmonyPillars.Plot q=Native950HarmonyPillars.read(f.player)[0];check(q.planted&&f.amount(32665)==0,"Native seed use plants");int skill=q.skill;f.player.getSkills().addXp(skill,200000);q=Native950HarmonyPillars.read(f.player)[0];check(q.xp==200000&&q.yield>0,"Training XP grows all four stages");f.run(1);check((f.varps.getOrDefault(4894,0)&255)==Native950HarmonyPillars.value(q),"Mature pillar model reaches client");
            f=f.relog("prif-moss");q=Native950HarmonyPillars.read(f.player)[0];check(q.xp==200000,"Mature crop persists");int drawn=pillar.getDefinitions().transforms[Native950HarmonyPillars.value(q)];click(f,pillar,drawn);check(f.amount(32947)==q.yield&&!Native950HarmonyPillars.read(f.player)[0].planted,"One transaction harvests whole crop");
            int moss=f.amount(32947);f.objectClick(pillar,1,drawn);f.run(4);check(f.amount(32947)==moss,"Stale mature model cannot duplicate crop");
            Native950HarmonyPillars.Plot[] plots=Native950HarmonyPillars.read(f.player);plots[1].raked=3;plots[1].skill=Skills.FISHING;plots[1].expires=1;
            plots[2].raked=3;plots[2].skill=Skills.COOKING;plots[2].planted=true;plots[2].xp=12345;plots[2].expires=1;
            check(Native950HarmonyPillars.refreshEmpty(plots,86400001),"Empty pillars reroll at daily reset");check(plots[2].skill==Skills.COOKING&&plots[2].xp==12345,"Daily reset preserves growing pillar");
            for(int i=0;i<8;i++)Native950Prifddinas.slayerTask(f.player,8467,66);check(!Native950Prifddinas.ownsTitle(f.player,29010),"Other masters do not grant Iorwerth title");
            for(int i=0;i<7;i++)Native950Prifddinas.slayerTask(f.player,20112,66);check(!Native950Prifddinas.ownsTitle(f.player,29010),"Seven tasks insufficient");Native950Prifddinas.slayerTask(f.player,20112,66);check(Native950Prifddinas.ownsTitle(f.player,29010),"Eight Morvran dark-beast tasks");
            Native950Prifddinas.mined(f.player,32262,100);check(Native950Prifddinas.ownsTitle(f.player,29009),"Mined-ore title distinct from smelting reward");
            Native950Prifddinas.crafted(f.player,Skills.CRAFTING,new com.rs.game.item.Item[]{new com.rs.game.item.Item(32843,100)});check(Native950Prifddinas.ownsTitle(f.player,29014),"Crystal flask crafting title");
            WorldObject elder=null;for(WorldObject o:World.getRegion(new WorldTile(2250,3380,1).getRegionId(),true).getAllObjects())if(o.getId()==93367&&o.getPlane()==1)elder=o;
            check(elder!=null,"Mapped Crwys elder patch");Native950Prifddinas.checkedElder(f.player,elder,31437);
            check(Native950Prifddinas.ownsTitle(f.player,29012),"Crwys title maps to real cache title");
            f=f.relog("prif-titles");check(Native950Prifddinas.ownsTitle(f.player,29010),"Title state persists");
            com.rs.utils.data.parsers.misc.ShopsDataParser.init();Native950Shops.verifyCacheBindings();
            for(int[] row:new int[][]{{20286,2236,3432,4},{20285,2217,3399,3}}){NPC trader=npc(row[0],row[1],row[2]);try{
                f.clearInventory();f.give(995,200000);f.approachNpc(trader);f.npcClick(trader,row[3]);f.run(4);
                com.rs.game.player.content.shops.ShopViewer shop=Native950ShopUi.viewing(f.player);check(shop!=null,"Meilyr native merchant "+row[0]);
                check(shop.nativeStock(f.player,0).getId()==32665,"Seed stock");check(Native950ShopPrices.buy(32665)==50000,"Client and server quote 50k");
                int stock=shop.nativeStock(f.player,0).getAmount();check(stock==(row[0]==20286?4:3),"Both merchants share player's seed stock");
                check(Native950ShopTransactions.buy(f.player,shop,0,1),"Native seed purchase");check(f.amount(32665)==1&&f.amount(995)==150000&&shop.nativeStock(f.player,0).getAmount()==stock-1,"Paid seed purchase commits stock and coins");
            }finally{f.input.walking();trader.finish();}}
        }finally{f.close();}
    }
}
