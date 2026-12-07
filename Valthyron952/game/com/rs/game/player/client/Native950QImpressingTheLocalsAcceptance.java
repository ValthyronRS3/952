package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.controllers.Controller;
import static com.rs.game.player.client.Native950QImpressingTheLocals.*;

/** Complete native quest walkthrough, real encrypted packets and durable codec relogs; no prerequisite fabrication. */
public final class Native950QImpressingTheLocalsAcceptance {
    static final String TOPIC="Talk about the Skulls pirate, Jed.";
    public static void main(String[] args){Native950QuestAcceptanceKit.main(args,"Impressing the Locals",KEY,STAN_TILE.transform(1,0,0),k->{
        Native950QImpressingTheLocals q=(Native950QImpressingTheLocals)Native950QuestRegistry.implementation(KEY);
        k.check(q!=null,"real quest module loaded").check(Native950BossQuestGates.mode(KEY)==Native950BossQuestGates.Mode.ENFORCED,"AUTO Aminishi gate enforces the real quest");
        k.check(!Native950BossQuestGates.satisfied(k.p(),KEY),"fresh player cannot pass quest gate");
        animations(k);selectRest(k);k.button(1311,478,1,-1,-1);
        k.check(!ownsRest(k.p())&&!restSelected(k.p()),"locked catalog entry cannot fabricate quest reward");
        k.p().getVarsManager().setVarBit(REST_UNLOCK,1);selectRest(k);k.button(1311,478,1,-1,-1);
        k.check(!restSelected(k.p()),"forged presentation unlock cannot grant ownership");q.publish(k.p());k.tick(1).expectVarbit(REST_UNLOCK,0);
        k.button(1477,718,1,1,-1);
        WorldTile[] sites={STAN_TILE,ROARKWIN_TILE,JEMI_TILE,SERGEANT_TILE,GULLY_BALCONY,GULLY_QUAY,NAVIGATOR_TILE,BOSUN_TILE};
        k.liveWorld(sites);Native950PortArea.populateRegion(Native950PortArea.REGION);k.liveWorld(sites);
        for(int i=0;i<2;i++){Native950QuestHooks.populateRegion(GULLY_BALCONY.getRegionId());k.expectPlacedOnce(GULLY,GULLY_BALCONY);}
        NPC stan=k.npc(STAN,STAN_TILE),surula=k.npc(SURULA,SURULA_TILE),umi=k.npc(UMI,UMI_TILE),gully=k.npc(GULLY,GULLY_BALCONY),
                jemi=k.npc(JEMI,JEMI_TILE),roark=k.npc(ROARKWIN,ROARKWIN_TILE),higgs=k.npc(SERGEANT,SERGEANT_TILE);
        for(NPC n:new NPC[]{stan,jemi,roark,higgs})k.expectPlacedOnce(n.getId(),n.getRespawnTile());
        k.check(!q.visible(k.p(),gully)&&!q.visible(k.p(),jemi)&&!q.visible(k.p(),higgs),"cache stage-zero quest NPCs are hidden");
        k.at(4056,7286,1);k.f.npcClick(gully,3);k.tick(3).expectStage(0,0).check(!k.conversing(),"forged hidden-NPC input opens no dialogue");
        k.talk(stan,TOPIC,"Not Right Now").expectStage(0,0).expectStatus(0);k.relog();
        k.talk(stan,TOPIC,"Accept Quest","Never mind.").expectStage(STARTED,0).expectVarbit(VAR,STARTED);
        k.check(k.stoodIn().isEmpty(),"no prerequisite or quest stage was fabricated in walkthrough");k.relog();
        talk(k,gully).expectStage(STARTED,0);talk(k,jemi).expectStage(STARTED,0);talk(k,higgs).expectStage(STARTED,0);
        k.check(!q.handlesNpc(k.p(),surula,1)&&!q.handlesNpc(k.p(),umi,1)&&!q.handlesNpc(k.p(),roark,1),"Stan must explain each role before its contact helps");
        ask(k,stan,"About a quartermaster.");k.expectStage(STARTED,1).expectVarbit(33061,1);k.relog();
        k.p().setMoneyPouchValue(0);k.give(COINS,999);
        talk(k,surula,"Yes.").expectStage(STARTED,1).expectItem(COINS,999).expectMessage("can not afford");
        k.give(COINS,1);talk(k,surula,"No.").expectStage(STARTED,1).expectItem(COINS,1000);
        k.vetoDeletes(()->talk(k,surula,"Yes.")).expectStage(STARTED,1).expectItem(COINS,1000);
        open(k,surula).dialogue();k.at(STAN_TILE);k.respond(1188,8,-1).expectStage(STARTED,1).expectItem(COINS,1000);
        // Full backpack must not prevent a consumption-only payment. Typed states are checked by the shared exchange.
        k.fill(0);talk(k,surula,"Yes.").expectStage(STARTED,2|TAB_HEARD).expectItem(COINS,0).expectVarbit(33061,2);
        k.replay().expectStage(STARTED,2|TAB_HEARD).expectItem(COINS,0);k.relog();
        talk(k,surula).expectStage(STARTED,2|TAB_HEARD).expectItem(COINS,0);k.unfill();
        // Enter the port through the actual portal, then climb the bar stairs and walk to the balcony.
        k.at(3033,3241,0);WorldObject portal=k.object(3219,3032,3241,0);k.object(portal,"Enter");unlock(k);
        k.check(Native950PortArea.inPort(k.p()),"level-one player enters the port without Ports tutorial requirements");
        WorldObject up=k.object(81214,4049,7291,0);k.object(up,"Climb up");unlock(k);
        k.check(k.p().matches(new WorldTile(4052,7293,1)),"cache stairs reach the bar upper floor");
        k.walkTo(4056,7286).check(World.isFloorFree(1,4056,7285,1),"Gully's balcony floor is free");
        talk(k,gully).expectStage(STARTED,3|TAB_HEARD).expectVarbit(33061,3);k.relog();
        ask(k,stan,"About a navigator.");k.expectStage(STARTED,7|TAB_HEARD);k.relog();
        talk(k,jemi).expectStage(STARTED,7|TAB_HEARD);
        talk(k,umi).expectStage(STARTED,11|TAB_HEARD).expectVarbit(33062,2);k.relog();
        talk(k,jemi).expectStage(STARTED,15|TAB_HEARD).expectVarbit(33062,3);k.relog();
        ask(k,stan,"About a bosun.");k.expectStage(STARTED,31|TAB_HEARD);k.relog();
        talk(k,higgs).expectStage(STARTED,31|TAB_HEARD);
        talk(k,roark).expectStage(STARTED,47|TAB_HEARD).expectVarbit(33063,2);k.relog();
        WorldObject pottery=k.object(2347,3092,3281,0);k.object(pottery,"Climb-up");unlock(k);
        k.check(k.p().getPlane()==1,"actual Draynor pottery stairs reach the sergeant");
        talk(k,higgs).expectStage(ASSEMBLED,ALL|TAB_HEARD).expectVarbit(VAR,ASSEMBLED).expectVarbit(33063,3);k.relog();
        k.check(!q.visible(k.p(),gully)&&!q.visible(k.p(),jemi)&&!q.visible(k.p(),higgs),"assembled crew leaves original quest sites");
        k.check(q.visible(k.p(),k.npc(GULLY,GULLY_QUAY)),"assembled stage draws Gully on the quay");
        k.check(!Native950BossQuestGates.satisfied(k.p(),KEY),"recruits alone do not finish the prerequisite");
        k.fill(0);k.open(stan).dialogue(TOPIC); // all final pages complete the quest; no item or XP reward requires room.
        k.expectStage(COMPLETE,ALL|TAB_HEARD|Native950QuestRewards.DELIVERED).expectStatus(2).expectVarbit(VAR,COMPLETE);
        k.check(k.questPoints()==1,"exactly one derived quest point").check(Native950BossQuestGates.satisfied(k.p(),KEY),"real completion satisfies Aminishi gate");
        k.check(q.rewards(k.p()).contains("Stan-ing Around"),"cache completion text preserves cosmetic reward entitlement");
        k.relog();k.talk(stan,TOPIC).expectLine("Bring our people home").expectStatus(2);
        k.check(k.questPoints()==1,"post-quest dialogue cannot duplicate rewards");
        reward(k);
        // Independent order and mixed money source, followed by malformed and stale controls.
        k.stage(STARTED,1|12|48);k.clearBackpack().give(COINS,400);k.p().setMoneyPouchValue(600);
        k.withController(new Controller(){public void start(){} public boolean processMoneyPouch(){return false;}},()->talk(k,surula,"Yes."));
        k.expectStage(STARTED,61).expectItem(COINS,400).check(k.p().getMoneyPouchValue()==600,"pouch veto retains both sources");
        talk(k,surula,"Yes.").expectStage(STARTED,62|TAB_HEARD).expectItem(COINS,0).check(k.p().getMoneyPouchValue()==0,"mixed payment charges exactly 1,000");
        k.p().getAppearence().setMale(false);talk(k,gully).expectStage(ASSEMBLED,ALL|TAB_HEARD).expectLine("normal terms are fine, miss");k.relog();
        k.stage(COMPLETE,0);k.talk(stan,TOPIC).expectStatus(1).expectVarbit(VAR,STARTED).check(Native950QuestProgress.stage(k.p(),KEY)==COMPLETE&&Native950QuestProgress.flags(k.p(),KEY)==0,"malformed row preserved");
        k.check(!Native950BossQuestGates.satisfied(k.p(),KEY),"malformed completion never satisfies quest gate");
        k.check(!ownsRest(k.p())&&!restSelected(k.p()),"malformed completion cannot use reward").expectVarbit(REST_UNLOCK,0);
        k.stage(STARTED,1);k.give(COINS,1000);open(k,surula).dialogue();k.stage(STARTED,5);k.respond(1188,8,-1).expectStage(STARTED,5).expectItem(COINS,1000);
        k.stage(STARTED,1);k.clearBackpack().give(COINS,1000);final boolean[] reentered={false};
        k.withController(new Controller(){public void start(){} public boolean canDeleteInventoryItem(int id,int amount){reentered[0]=q.payTab(k.p(),surula);return true;}},()->talk(k,surula,"Yes."));
        k.expectStage(STARTED,2|TAB_HEARD).expectItem(COINS,0).check(!reentered[0],"recursive payment refused by shared transaction custody");
        k.stage(STARTED,1);k.give(COINS,1000);
        k.withController(new Controller(){public void start(){} public boolean canDeleteInventoryItem(int id,int amount){int slot=0;while(k.p().getInventory().getItem(slot)==null||k.p().getInventory().getItem(slot).getId()!=COINS)slot++;k.p().getInventory().items.set(slot,new com.rs.game.item.Item(COINS,1000));return true;}},()->talk(k,surula,"Yes."));
        k.expectStage(STARTED,1).expectItem(COINS,1000);
        k.stage(STARTED,1);
        k.withController(new Controller(){public void start(){} public boolean canDeleteInventoryItem(int id,int amount){Native950QuestProgress.set(k.p(),KEY,STARTED,5);return true;}},()->talk(k,surula,"Yes."));
        k.check(Native950QuestProgress.flags(k.p(),KEY)==5,"controller state mutation survives aborted payment").expectItem(COINS,1000);
        k.summary("all three independent branches; real portal/stairs; 1,000-coin payment; real completion gate; earned rest override selected through native catalog, applied as cache BAS3770, saved and cleared on movement");
    });}
    static void animations(Native950QuestAcceptanceKit k){
        java.util.List<com.rs.network.protocol.modern950.Native950Packets.Packet> ribbon=java.util.Arrays.asList(com.rs.network.protocol.modern950.Native950Packets.openSub(1477,65,1431,true));
        Native950World.mirrorBootstrapInterfaces(k.p(),ribbon);for(com.rs.network.protocol.modern950.Native950Packets.Packet packet:ribbon)k.f.channel.write(packet);
        k.button(1431,0,1,1,-1).button(1477,715,1,11,-1);
        k.check(k.p().getVarsManager().getBitValue(673)==4,"encrypted ribbon opens Animations");
    }
    static void selectRest(Native950QuestAcceptanceKit k){
        k.check(com.rs.cache.loaders.rs3.RS3ClientScriptMap.getMap(5992).getIntValue(236)==REST_STRUCT
                &&(com.rs.cache.loaders.rs3.RS3ClientScriptMap.getMap(5961).getIntValue(6)&65535)==179,"cache reward catalog row and rest grid");
        k.button(1311,179,1,236*3,-1);
    }
    static int bas(Native950QuestAcceptanceKit k){
        k.p().getAppearence().generateAppearenceData();byte[] body=k.p().getAppearence().getAppeareanceData();k.check(body!=null,"native appearance body exists");
        io.netty.buffer.ByteBuf b=io.netty.buffer.Unpooled.wrappedBuffer(body);try{
            int flags=b.readUnsignedByte();if((flags&64)!=0){if(b.getUnsignedByte(b.readerIndex())<128)b.readUnsignedByte();else b.readUnsignedShort();}
            b.readUnsignedByte();
            for(int slot=0;slot<19;slot++)if(com.rs.cache.loaders.BodyDefinitions.disabledSlots[slot]!=1){int n,shift=0;do{n=b.readUnsignedByte();shift+=7;k.check(shift<=28,"bounded native equipment varint");}while((n&128)!=0);}
            k.check(b.readUnsignedShort()==0,"native body has no cosmetic equipment blocks");b.skipBytes(20);return b.readUnsignedShort();
        }finally{b.release();}
    }
    static void orb(Native950QuestAcceptanceKit k){k.button(1465,15,2,-1,-1).tick(1);}
    static void reward(Native950QuestAcceptanceKit k)throws Exception{
        k.expectVarbit(REST_UNLOCK,1).check(ownsRest(k.p())&&!restSelected(k.p()),"actual completed quest owns inactive rest reward");
        animations(k);selectRest(k);k.check("Activate".equals(k.f.text(1311,481)),"native Apply control shows Activate");
        k.withController(new Controller(){public void start(){} public boolean processButtonClick(int i,int c,int s,int item,int packet){return false;}},()->k.button(1311,478,1,-1,-1));
        k.check(!restSelected(k.p()),"controller veto cannot activate reward");
        final int[] callbacks={0};k.withController(new Controller(){public void start(){} public boolean processButtonClick(int i,int c,int s,int item,int packet){
            callbacks[0]++;Native950CustomizationsUi.handle(k.p(),(com.rs.network.protocol.modern950.Native950Actions.InterfaceAction)k.f.lastAction);return true;
        }},()->k.button(1311,478,1,-1,-1));
        k.check(callbacks[0]==1&&restSelected(k.p()),"reentrant apply is refused and outer toggle commits once");
        k.button(1311,478,1,-1,-1).check(restSelected(k.p()),"duplicate consumed Apply cannot toggle choice again");
        k.check(k.questPoints()==1&&Native950Achievements.complete(k.p(),227),"selection preserves quest point and exact quest achievement");
        k.button(1477,718,1,1,-1);orb(k);
        k.check(k.p().isResting()&&bas(k)==REST_BAS,"actual orb starts continuous cache rest BAS");
        k.tick(100).check(k.p().isResting()&&bas(k)==REST_BAS,"override remains active beyond its first sequence");
        k.check(k.p().getAppearence().getNative950WithheldBodies()==0,"cache rest appearance is serializable");
        orb(k);k.check(!k.p().isResting()&&bas(k)!=REST_BAS,"orb toggle clears render override");
        k.relog();k.check(restSelected(k.p())&&!k.p().isResting(),"saved reward choice survives real codec relog without logging in resting").expectVarbit(REST_UNLOCK,1);
        orb(k);k.check(k.p().isResting()&&bas(k)==REST_BAS,"saved selection drives next real rest");
        k.walkTo(k.p().getX()+1,k.p().getY());k.check(!k.p().isResting()&&bas(k)!=REST_BAS,"real movement clears custom rest appearance");
        animations(k);selectRest(k);k.check("Deactivate".equals(k.f.text(1311,481)),"selected reward offers Deactivate");
        k.button(1311,398,1,-1,-1).check(restSelected(k.p()),"pet button cannot apply rest selection");
        k.button(1311,478,1,-1,-1).check(!restSelected(k.p()),"native Deactivate restores ordinary rest choice");
        selectRest(k);k.button(1477,718,1,1,-1).button(1311,478,1,-1,-1).check(!restSelected(k.p()),"closed animation page refuses stale Apply");
        k.relog();orb(k);k.check(k.p().isResting()&&bas(k)!=REST_BAS,"deactivated choice persists and ordinary rest still works");orb(k);
    }
    static Native950QuestAcceptanceKit open(Native950QuestAcceptanceKit k,NPC n){k.open(n);if(k.f.dialogue()==1188&&k.menu().contains("Impressing the Locals"))k.choose("Impressing the Locals");return k;}
    static Native950QuestAcceptanceKit talk(Native950QuestAcceptanceKit k,NPC n,Object... choices){return open(k,n).dialogue(choices);}
    static void ask(Native950QuestAcceptanceKit k,NPC stan,String role){k.talk(stan,TOPIC,role,"Never mind.");}
    static void unlock(Native950QuestAcceptanceKit k)throws InterruptedException {for(int i=0;i<50&&k.p().isLocked();i++)Thread.sleep(50);k.tick(4);k.check(!k.p().isLocked(),"native movement lock expired");}
}
