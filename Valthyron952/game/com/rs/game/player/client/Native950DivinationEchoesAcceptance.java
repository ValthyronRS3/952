package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.controllers.Controller;
import com.rs.game.player.client.Native950DivinationMemorial.Engram;
import com.rs.game.player.client.Native950DivinationMemorial.State;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;
import static com.rs.game.player.client.Native950DivinationMemorial.*;

/** Actual1821 rows, owned native NPC frames,36 colour definitions,stale requests and v1/v2 save compatibility. */
public final class Native950DivinationEchoesAcceptance {
    static int checks;
    static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS Echo plinths: "+checks+" checks; native1821 twelve rows, private NPC frames,36 colour definitions, management options and persisted v1/v2.");System.exit(0);
    }
    static void setup(Native950QuestTestFixture f,int prestige,int echoes){f.player.getControlerManager().forceStop();Native950DivinationEchoes.onLogout(f.player);
        State s=new State();s.tutorial=T_DONE;s.prestige=prestige;s.echoes=echoes;s.unlocked=echoes;save(f.player,s);f.run(1);}
    static void open(Native950QuestTestFixture f,int index){NPC n=plinths().get(index);f.approachNpc(n);f.npcClick(n,1);f.run(3);}
    static void select(Native950QuestTestFixture f,int row){f.button(1821,Native950DivinationEchoes.SELECT[row],1,-1,-1);f.run(1);f.sync();}
    static NPC actor(Native950QuestTestFixture f,int index){return Native950DivinationEchoes.display(f.player,index);}
    static void manage(Native950QuestTestFixture f,int index){f.approachNpc(actor(f,index));f.npcClick(actor(f,index),1);f.run(2);}
    static void run()throws Exception{
        Native950DivinationEchoes.verify();Native950DivinationMemorial.populate(MEMORIAL_REGION);
        Native950QuestTestFixture f=new Native950QuestTestFixture("echo-ui-a",new WorldTile(2260,3552,0));
        Native950QuestTestFixture other=new Native950QuestTestFixture("echo-viewer",new WorldTile(2260,3552,0),2);
        try{
            setup(f,0,Engram.NARAGI.bit());open(f,0);check(Native950InventionScreens.isOpen(f.player,1821)&&f.opened(1477,736,1821),"Empty Check opens native1821");
            check(f.text(1821,37).contains("Naragi")&&f.text(1821,47).contains("[Uncharged]"),"Charged and uncharged native row labels");
            check(Native950HunterMarkShopAcceptance.script(f,13914,1821<<16|45,29173),"Uncharged question-mark checkbox uses verified native sprite");
            select(f,1);check(state(f.player).plinths==0&&Native950DivinationEchoes.view(f.player)!=null,"Unavailable echo cannot be selected");
            f.button(1821,25,1,-1,-1);check(Native950DivinationEchoes.view(f.player)==null&&state(f.player).plinths==0,"Cancel preserves empty plinth");
            open(f,0);f.button(1821,20,1,-1,-1);check(Native950DivinationEchoes.view(f.player)==null,"Native X closes");
            open(f,0);select(f,0);NPC first=actor(f,0);check(first!=null&&first.getId()==23938&&Native950DivinationEchoes.echo(state(f.player),0)==0,"Selected blue Naragi displayed at exact plinth");
            check(f.view.canInteract(f.player,first.getIndex())&&!f.view.canInteract(f.player,plinths().get(0).getIndex()),"Owner receives display and hides replaced empty plinth");
            other.sync();check(!other.view.canInteract(other.player,first.getIndex())&&other.view.canInteract(other.player,plinths().get(0).getIndex()),"Other viewer retains own empty plinth and cannot click owner's echo");
            open(f,1);check(f.text(1821,37).contains("Naragi")&&Native950HunterMarkShopAcceptance.script(f,13914,1821<<16|0,29170),"Already displayed echo is grey and checked");select(f,0);check(Native950DivinationEchoes.echo(state(f.player),1)==-1,"Same echo cannot be placed twice");f.button(1821,25,1,-1,-1);
            manage(f,0);f.choose(2);f.run(1);List<String> colours=Native950PofDialogue.current(f.player).shownLabels();check(colours.size()==1&&colours.get(0).equals("Blue."),"Prestige0 offers only Blue");f.cont();f.run(1);
            manage(f,0);f.choose(3);f.run(1);f.sync();check(actor(f,0)==null&&state(f.player).plinths==0&&state(f.player).colours==0&&f.view.canInteract(f.player,plinths().get(0).getIndex()),"Clear retires owned display and restores empty NPC");
            setup(f,2,ALL_ECHOES);
            for(int i=0;i<12;i++){open(f,i);select(f,i);Engram e=Engram.ofItem(39462+i);check(actor(f,i)!=null&&actor(f,i).getId()==e.echoNpc+2,"Highest unlocked Gold default for echo "+i);
                manage(f,i);f.choose(2);f.run(1);check(Native950PofDialogue.current(f.player).shownLabels().size()==3,"Three earned colour choices "+i);f.choose(1);f.run(1);f.sync();check(actor(f,i).getId()==e.echoNpc,"Blue colour definition "+i);
                manage(f,i);f.choose(2);f.run(1);f.choose(2);f.run(1);f.sync();check(actor(f,i).getId()==e.echoNpc+1,"Green colour definition "+i);}
            int colourMask=state(f.player).colours;long displays=state(f.player).plinths;check(colourMask==0x555555,"All twelve independent colours occupy24bits");
            byte[] old=Arrays.copyOf(state(f.player).encode(),29);old[0]=1;State migrated=State.decode(old);check(migrated.plinths==displays&&migrated.colours==0xAAAAAA,"Version1 retains all echoes and initializes highest earned colours");
            byte[] bad=state(f.player).encode();bad[0]=3;check(!validSaved(bad),"Future version refused");bad=state(f.player).encode();bad[32]=3;check(!validSaved(bad),"Fourth colour refused");
            f=f.relog("echo-ui-b");f.run(2);check(state(f.player).plinths==displays&&state(f.player).colours==colourMask&&state(f.player).encode().length==33,"Real save/login restores exact v2 colours and positions");
            for(int i=0;i<12;i++)check(actor(f,i)!=null&&actor(f,i).getId()==Engram.ofItem(39462+i).echoNpc+1,"Restored native colour "+i);
            setup(f,1,ALL_ECHOES);open(f,0);State changed=state(f.player);changed.pouch=5;save(f.player,changed);select(f,0);check(state(f.player).plinths==0&&state(f.player).pouch==5,"Changed saved state retires selection");
            open(f,0);f.move(2320,3552,0);select(f,0);check(state(f.player).plinths==0,"Remote forged row cannot create echo");
            setup(f,1,ALL_ECHOES);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean processButtonClick(int a,int b,int c,int d,int e){return a!=1821;}});open(f,0);select(f,0);check(state(f.player).plinths==0,"Controller veto prevents display/state");
            setup(f,1,ALL_ECHOES);open(f,0);select(f,0);check(actor(f,0).getId()==23939,"Prestige1 defaults Green");manage(f,0);f.choose(2);f.run(1);check(Native950PofDialogue.current(f.player).shownLabels().size()==2,"Prestige1 offers exactly Blue/Green");
            f.choose(1);f.run(1);f.move(3217,3258,0);check(actor(f,0)==null&&state(f.player).plinths!=0,"Leaving Memorial removes world actors while retaining saved display");
        }finally{Native950DivinationEchoes.onLogout(f.player);Native950DivinationEchoes.onLogout(other.player);f.close();other.close();}
    }
}



