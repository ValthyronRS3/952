package com.rs.game.player.client;

import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Impressing the Locals: Wiki 37152852, transcript 36851688; paired cache 950 quest 224/387.
 * Recruitment is independent: ask Stan, obtain a lead, recruit. The cache's stage 2 moves Gully
 * out of the port after all three recruits; stage 3 is committed only by the final Stan conversation.
 * Arc travel retains its existing ungated project policy. Completion durably owns the cache's
 * Stan-ing Around reward; the existing Customizations catalog selects its cache BAS rest override.
 */
final class Native950QImpressingTheLocals extends Native950QuestBase {
    static final int KEY=224, VAR=33059, STARTED=1, ASSEMBLED=2, COMPLETE=3;
    static final int STAN=4650, SURULA=16550, UMI=16518, ROARKWIN=22930, GULLY=22941,
            QUARTERMASTER=22942, JEMI=22945, NAVIGATOR=22946, SERGEANT=22949, BOSUN=22950, COINS=995;
    static final int Q=0, N=2, B=4, ALL=63, TAB_HEARD=64, REST_SELECTED=128;
    static final int REST_STRUCT=11413, REST_BAS=3770, REST_SEQUENCE=29045, REST_UNLOCK=33065;
    static final WorldTile STAN_TILE=new WorldTile(3033,3190,0), ROARKWIN_TILE=new WorldTile(3013,3185,0),
            JEMI_TILE=new WorldTile(2956,3208,0), SERGEANT_TILE=new WorldTile(3092,3284,1),
            GULLY_QUAY=new WorldTile(3054,3247,0), NAVIGATOR_TILE=new WorldTile(3054,3258,0), BOSUN_TILE=new WorldTile(3054,3256,0),
            SURULA_TILE=new WorldTile(4052,7286,0), UMI_TILE=new WorldTile(4072,7269,0),
            // Wiki specifies the upstairs bar balcony, but publishes no pin there. Native port template:
            // free balcony tile south of bar, reached by cache stairs 81214/81215. Placement approximation only.
            GULLY_BALCONY=new WorldTile(4056,7285,1);
    private static final List<Native950QuestSpawns.Spawn> SPAWNS=Collections.singletonList(
            Native950QuestSpawns.at(GULLY,4056,7285,1));
    Native950QImpressingTheLocals(){super(KEY,387,"Impressing the Locals");}
    static int branch(int flags,int shift){return(flags>>>shift)&3;}
    int branch(Player p,int shift){return branch(questFlags(p),shift);}
    @Override protected boolean legal(int s,int f){
        if((f&~(ALL|TAB_HEARD|REST_SELECTED))!=0||(f&TAB_HEARD)!=0&&branch(f,Q)==0
                ||(f&REST_SELECTED)!=0&&s!=COMPLETE)return false;
        if(s==0)return f==0;
        if(s==STARTED)return(f&ALL)!=ALL;
        return(s==ASSEMBLED||s==COMPLETE)&&(f&ALL)==ALL;
    }
    @Override public int[] completedState(){return new int[]{COMPLETE,ALL|Native950QuestRewards.DELIVERED};}
    @Override public WorldTile devTile(){return STAN_TILE.transform(1,0,0);}
    @Override public int[] npcIds(){return new int[]{STAN,SURULA,UMI,ROARKWIN,GULLY,QUARTERMASTER,JEMI,NAVIGATOR,SERGEANT,BOSUN};}
    @Override public List<Native950QuestSpawns.Spawn> spawns(){return SPAWNS;}
    @Override protected void extraVars(Player p){
        int f=legalRow(stage(p),flags(p))?questFlags(p):0;
        writeBit(p,33061,branch(f,Q));writeBit(p,33062,branch(f,N));writeBit(p,33063,branch(f,B));
        writeBit(p,REST_UNLOCK,ownsRest(p)?1:0);
    }
    // Durable choice uses an unused quest flag, so no global customisation save format changes.
    static boolean ownsRest(Player p){
        Object module=Native950QuestRegistry.implementation(KEY);
        if(p==null||!(module instanceof Native950QImpressingTheLocals))return false;
        Native950QImpressingTheLocals q=(Native950QImpressingTheLocals)module;
        return q.stage(p)==COMPLETE&&q.legalRow(q.stage(p),q.flags(p));
    }
    static long restState(Player p){return((long)Native950QuestProgress.stage(p,KEY)<<32)|(Native950QuestProgress.flags(p,KEY)&0xffffffffL);}
    static boolean restSelected(Player p){return ownsRest(p)&&(Native950QuestProgress.flags(p,KEY)&REST_SELECTED)!=0;}
    static boolean toggleRest(Player p){
        if(!ownsRest(p))return false;
        Native950QImpressingTheLocals q=(Native950QImpressingTheLocals)Native950QuestRegistry.implementation(KEY);
        q.verifyCacheBindings();int next=q.flags(p)^REST_SELECTED;
        return Native950QuestExchange.exchange(p,new Item[0],new Item[0],()->q.word(p),()->ownsRest(p),()->q.set(p,COMPLETE,next));
    }
    @Override protected List<String> journal(Player p,int s,int f){
        if(s==0)return Arrays.asList("I can speak to Trader Stan on Port Sarim's southern pier.","I will need 1,000 coins to recruit a crew.");
        if(s==COMPLETE)return Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>","I assembled the crew of Sarim's Revenge.","I promised to pursue Jed and rescue his captives.");
        if(s==ASSEMBLED)return Arrays.asList("I have recruited Gully, Jemi and Evie Higgs.","I should report back to Trader Stan.");
        String[] q={"Ask Stan about a quartermaster.","Ask Surula in the port bar and settle Stan's 1,000-coin tab.","Recruit Mister Gully on the port bar's upstairs balcony.","Gully has agreed to be my quartermaster."};
        String[] n={"Ask Stan about a navigator.","Talk to Seasinger Umi in the port.","Find Umi's sister Jemi by Rimmington's well.","Jemi has agreed to be my navigator."};
        String[] b={"Ask Stan about a bosun.","Talk to Guard Captain Roarkwin at Port Sarim jail.","Tell the Black Knight sergeant above Draynor pottery.","Evie Higgs has agreed to be my bosun."};
        return Arrays.asList(q[branch(f,Q)],n[branch(f,N)],b[branch(f,B)]);
    }
    private static boolean atHome(NPC n,WorldTile t){WorldTile h=n.getRespawnTile();return h!=null&&h.matches(t)&&n.getPlane()==t.getPlane()&&n.withinDistance(t,4);}
    boolean questNpc(NPC n){
        if(n==null||n.hasFinished()||n.isDead())return false;
        switch(n.getId()){
            case STAN:return atHome(n,STAN_TILE);
            case SURULA:return atHome(n,SURULA_TILE);
            case UMI:return atHome(n,UMI_TILE)||atHome(n,UMI_TILE.transform(1,1,0));
            case ROARKWIN:return atHome(n,ROARKWIN_TILE);
            case GULLY:return atHome(n,GULLY_BALCONY)||atHome(n,GULLY_QUAY);
            case JEMI:return atHome(n,JEMI_TILE);
            case NAVIGATOR:return atHome(n,NAVIGATOR_TILE);
            case SERGEANT:return atHome(n,SERGEANT_TILE);
            case BOSUN:return atHome(n,BOSUN_TILE);
            default:return false;
        }
    }
    @Override public boolean visible(Player p,NPC n){
        if(p==null||!questNpc(n))return true;
        int s=stage(p),f=questFlags(p);boolean valid=legalRow(s,flags(p));
        switch(n.getId()){
            case GULLY:return valid&&s==(atHome(n,GULLY_BALCONY)?STARTED:ASSEMBLED);
            case JEMI:case SERGEANT:return valid&&s==STARTED;
            case NAVIGATOR:return valid&&branch(f,N)==3;
            case BOSUN:return valid&&branch(f,B)==3;
            default:return true;
        }
    }
    @Override public boolean handlesNpc(Player p,NPC n,int option){
        if(p==null||!questNpc(n)||!visible(p,n)||!"Talk to".equalsIgnoreCase(n.getNative950MenuOption(option)))return false;
        if(n.getId()==STAN)return true;
        if(!legalRow(stage(p),flags(p)))return false;
        if(n.getId()==SURULA)return stage(p)==STARTED&&branch(p,Q)>=1&&branch(p,Q)<3;
        if(n.getId()==UMI)return stage(p)==STARTED&&branch(p,N)>=1&&branch(p,N)<3;
        if(n.getId()==ROARKWIN)return stage(p)==STARTED&&branch(p,B)>=1;
        return true;
    }
    @Override public String topic(Player p,NPC n){return n.getId()==STAN?"Talk about the Skulls pirate, Jed.":null;}
    @Override public void interactNpc(Player p,NPC n,int option){
        if(!handlesNpc(p,n,option)||!Native950QuestReach.nearNpc(p,n)||!valid(p))return;
        verifyCacheBindings();Native950QImpressingTheLocalsDialogue.open(this,p,n);
    }
    boolean advance(Player p,NPC n,int shift,int expected,int next){
        if(!at(p,STARTED)||branch(p,shift)!=expected||!questNpc(n)||!Native950QuestReach.nearNpc(p,n))return false;
        int flags=(questFlags(p)&~(3<<shift))|(next<<shift),stage=(flags&ALL)==ALL?ASSEMBLED:STARTED;
        if(!legalRow(stage,flags))return false;
        return Native950QuestExchange.exchange(p,new Item[0],new Item[0],()->word(p),
                ()->at(p,STARTED)&&branch(p,shift)==expected&&questNpc(n)&&Native950QuestReach.nearNpc(p,n),()->set(p,stage,flags));
    }
    boolean payTab(Player p,NPC n){
        if(!at(p,STARTED)||branch(p,Q)!=1||n.getId()!=SURULA||!questNpc(n)||!Native950QuestReach.nearNpc(p,n))return false;
        int bag=Math.min(1000,p.getInventory().getNumberOf(COINS)),fromPouch=1000-bag;long pouch=Native950MoneyPouch.total(p);
        if(fromPouch>pouch){p.sendMessage("You can not afford that.");return false;}
        int next=(questFlags(p)&~3)|2|TAB_HEARD;
        return Native950QuestExchange.exchange(p,bag==0?new Item[0]:new Item[]{new Item(COINS,bag)},new Item[0],()->word(p),
                ()->at(p,STARTED)&&branch(p,Q)==1&&Native950MoneyPouch.total(p)==pouch&&questNpc(n)&&Native950QuestReach.nearNpc(p,n),
                ()->{if(fromPouch>0)p.setMoneyPouchValue(pouch-fromPouch);set(p,STARTED,next);},
                ()->fromPouch==0||p.getControlerManager().processMoneyPouch());
    }
    void complete(Player p,NPC n){
        if(n.getId()!=STAN)return;
        Native950QuestRewards.complete(p,this,ASSEMBLED,questFlags(p),Native950QuestRewards.Reward.none(),
                ()->questNpc(n)&&Native950QuestReach.nearNpc(p,n)&&at(p,ASSEMBLED));
    }
    @Override protected void verifyMore(Native950QuestCatalog.Quest d){
        if(!varbit()||variable()!=VAR||started()!=STARTED||completed()!=COMPLETE||d.points!=1||!d.skills.isEmpty()
                ||!d.text(7823).contains("Stan-ing Around"))throw new IllegalStateException("Impressing the Locals cache quest changed");
        com.rs.cache.loaders.GeneralRequirementMap rest=com.rs.cache.loaders.GeneralRequirementMap.getMap(REST_STRUCT);
        com.rs.cache.loaders.RenderAnimDefinitions bas=com.rs.cache.loaders.RenderAnimDefinitions.getRenderAnimDefinitions(REST_BAS);
        if(!"Stan-ing Around".equals(rest.getStringValue(2533))||rest.getIntValue(2531)!=4||rest.getIntValue(2532)!=6
                ||rest.getIntValue(2535)!=REST_SEQUENCE||rest.getIntValue(4269)!=REST_BAS||bas.standAnimation!=REST_SEQUENCE||bas.decodeFailure!=null)
            throw new IllegalStateException("Stan-ing Around cache binding changed");
        int[] ids={STAN,SURULA,UMI,ROARKWIN,GULLY,JEMI,NAVIGATOR,SERGEANT,BOSUN};
        String[] names={"Trader Stan","The Barmaid","Seasinger Umi","Guard Captain Roarkwin","Mister Gully","Seasinger Jemi","Navigator Jemi","Black Knight sergeant","Bosun Higgs"};
        for(int i=0;i<ids.length;i++)if(!names[i].equals(NPCDefinitions.getNPCDefinitions(ids[i]).name))throw new IllegalStateException("Quest NPC changed "+ids[i]);
        morph(22939,VAR,new int[]{-1,GULLY,-1});morph(22940,VAR,new int[]{-1,-1,GULLY,QUARTERMASTER,-1});
        morph(22943,VAR,new int[]{-1,JEMI,-1});morph(22947,VAR,new int[]{-1,SERGEANT,-1});
        morph(22944,33062,new int[]{-1,-1,-1,NAVIGATOR,-1});morph(22948,33063,new int[]{-1,-1,-1,BOSUN,-1});
    }
    private static void morph(int id,int var,int[] forms){NPCDefinitions d=NPCDefinitions.getNPCDefinitions(id);if(d.varbitId!=var||!Arrays.equals(d.transformTo,forms))throw new IllegalStateException("Quest morph changed "+id);}
}
