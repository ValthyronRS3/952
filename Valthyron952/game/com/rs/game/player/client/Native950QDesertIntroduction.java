package com.rs.game.player.client;
import com.rs.cache.loaders.*;import com.rs.game.*;import com.rs.game.item.Item;import com.rs.game.npc.NPC;import com.rs.game.player.*;import java.util.*;import java.util.function.BooleanSupplier;
import static com.rs.game.player.client.Native950QuestScript.*;
import static com.rs.game.player.client.Native950QDesertTreasure.*;

/** Opening investigation, partial mirror supplies and Eblis's single heirloom sale. */
final class Native950QDesertIntroduction implements Native950QuestModule {
 final Native950QDesertTreasure q;
 static final int SMITH=1918,TERRY=619,BARMAN=1921,EBLIS=1923,EBLIS_MIRRORS=1925,ETCHINGS=4654,TRANSLATION=4655,BREW=4627,STAFF=4675;
 static final int[] MATERIALS={526,592,973,565,1513,2353,1775},NEEDED={1,1,1,1,12,6,6},SHIFTS={0,1,2,3,4,8,11},WIDTHS={1,1,1,1,4,3,3};
 Native950QDesertIntroduction(Native950QDesertTreasure q){this.q=q;}
 @Override public int key(){return KEY;}@Override public int status(Player p){return q.status(p);}@Override public boolean start(Player p){return false;}@Override public void publish(Player p){}
 static int count(int f,int i){return (f>>>SHIFTS[i])&((1<<WIDTHS[i])-1);}
 static boolean legalMaterials(int intro,int f){if(intro<7)return f==0;if(intro!=7||(f&~16383)!=0)return false;for(int i=0;i<7;i++)if(count(f,i)>NEEDED[i])return false;return true;}
 boolean allMaterials(Player p){for(int i=0;i<7;i++)if(count(q.flags(p),i)!=NEEDED[i])return false;return true;}
 boolean startQuest(Player p){if(!Native950QDesertTrace.valid(p)||!Native950QuestReach.ready(p)||!q.at(p,0)||!Native950QuestRequirements.met(p,Native950QuestRequirements.definition(KEY)))return false;q.verifyCacheBindings();boolean done=Native950QuestExchange.exchange(p,new Item[0],new Item[]{new Item(ETCHINGS)},()->q.word(p),()->q.at(p,0)&&Native950QuestRequirements.met(p,Native950QuestRequirements.definition(KEY)),()->q.set(p,STARTED,0));if(!done)p.sendMessage("Make room for Asgarnia's etchings.");return done;}
 @Override public int[] npcIds(){return new int[]{SMITH,TERRY,BARMAN,1922,EBLIS,1924,EBLIS_MIRRORS};}
 @Override public int[] itemIds(){return new int[]{ETCHINGS,TRANSLATION,BREW,STAFF,526,592,973,565,1513,1514,2353,2354,1775,1776};}
 @Override public int[] objectIds(){return new int[]{6422,6424,6426,6428,6430,6432};}
 @Override public List<Native950QuestSpawns.Spawn> spawns(){return Collections.singletonList(Native950QuestSpawns.at(EBLIS,3185,2983,0));}
 static WorldTile home(int id){return id==SMITH?t(3178,3043,0):id==TERRY?t(3363,3346,0):id==BARMAN?t(3159,2981,0):id==EBLIS?t(3185,2983,0):id==EBLIS_MIRRORS?t(3213,2957,0):null;}
 static boolean actor(NPC n){WorldTile h=n==null?null:home(n.getId());return h!=null&&n.getPlane()==h.getPlane()&&n.withinDistance(h,8);}
 boolean close(Player p,NPC n){return q.valid(p)&&Native950QDesertTrace.valid(p)&&actor(n)&&Native950QuestReach.nearNpc(p,n)&&visible(p,n);}
 static boolean hostileGod(Player p){for(Item i:p.getEquipment().getItems().getItems())if(i!=null){int mask=Native950Gwd1GodEquipment.mask(i.getId());if(mask!=15&&(mask&10)!=0||i.getId()==1033||i.getId()==1035)return true;}return false;}
 @Override public boolean visible(Player p,NPC n){if(n==null)return true;if(n.getId()==EBLIS&&actor(n))return q.valid(p)&&q.stage(p)<MIRRORS;if(n.getId()==EBLIS_MIRRORS&&actor(n))return q.valid(p)&&q.stage(p)>=MIRRORS;return true;}
 @Override public boolean handlesNpc(Player p,NPC n,int op){if(op!=1||!actor(n)||!q.valid(p)||!visible(p,n))return false;return n.getId()==SMITH||q.stage(p)>0;}
 @Override public void interactNpc(Player p,NPC n,int op){if(!handlesNpc(p,n,op)||!close(p,n))return;p.getDialogueManager().startDialogue(new Native950QuestScript(()->lines(p,n),()->close(p,n)&&handlesNpc(p,n,1)));}
 List<Step> lines(Player p,NPC n){int id=n.getId(),stage=q.stage(p),intro=q.intro(p);
  if(id==SMITH){
   if(stage==0)return steps(say(id,"I'm investigating an ancient tablet. Would you take my etchings to Terry Balando at the Exam Centre?"),menu("Select an option",labels("Do you have any quests?","Not now."),steps(accept(p,KEY,"Desert Treasure",steps(say(id,"Only Terry should examine these. Bring me his translation."),END),steps(END))),steps(END)));
   if(stage>=MIRRORS)return steps(say(id,"Keep searching the desert. There must be something behind that tablet."),END);
   if(intro==0)return steps(act(()->{reclaim(p,n,ETCHINGS,0);return steps(say(id,"Take those etchings to Terry at the Exam Centre."),END);}));
   if(intro==1)return steps(say(id,"Terry is translating the etchings. Please collect his work."),END);
   if(intro==2)return steps(say(id,"Let me see Terry's translation."),menu("Read the translation?",labels("Don't read book","Read book"),steps(act(()->{advance(p,n,new Item[]{new Item(TRANSLATION)},new Item[0],3);return steps(say(id,"I'll read this. Speak to me again shortly."),END);})),steps(box("The tablet describes a concealed desert fortress, guarded by the dead and protected by four diamonds."),END)));
   if(intro==3)return steps(say(id,"There may be treasure in the desert. Shall we search together and split what we find?"),menu("Help Asgarnia?",labels("Help him","Don't help him"),steps(act(()->{advance(p,n,new Item[0],new Item[0],4);return steps(say(id,"Investigate the bandit village to the south while I continue here."),END);})),steps(END)));
   return steps(say(id,"Try the Bandit Camp to the south."),END);
  }
  if(id==TERRY){
   if(stage!=STARTED||intro>2)return steps(say(id,"My translation should help Asgarnia's investigation."),END);
   if(intro==0)return steps(say(id,"Asgarnia sent these etchings? I can translate them."),act(()->{advance(p,n,new Item[]{new Item(ETCHINGS)},new Item[0],1);return steps(say(id,"Speak to me again for the translation."),END);}));
   if(intro==1)return steps(act(()->{advance(p,n,new Item[0],new Item[]{new Item(TRANSLATION)},2);return steps(item(TRANSLATION,"Terry gives you his translation."),END);}));
   return steps(act(()->{reclaim(p,n,TRANSLATION,2);return steps(say(id,"Take the translation back to Asgarnia."),END);}));
  }
  if(id==BARMAN){
   if(intro<4&&stage==STARTED)return steps(say(id,"The locals prefer to keep their affairs to themselves."),END);
   return steps(menu("Ask the bartender",labels("I'd like a bandit's brew (650 coins).","Tell me about the four diamonds."),steps(act(()->{boolean done=purchase(p,n,650,BREW,()->q.stage(p)>0,()->{if(q.at(p,STARTED)&&q.intro(p)==4)q.set(p,STARTED,q.introFlags(p,5));});return steps(done?item(BREW,"You buy a bandit's brew."):box("You cannot buy a brew right now."),END);})),steps(act(()->{if(q.at(p,STARTED)&&q.intro(p)==5){advance(p,n,new Item[0],new Item[0],6);return steps(say(id,"Ask Eblis in the eastern house about the diamonds of Azzanadra."),END);}return steps(say(id,q.intro(p)<5?"Buy a drink before asking about our history.":"Eblis knows about those diamonds."),END);}))));
  }
  if(hostileGod(p))return steps(say(id,"Remove those symbols of Saradomin and Zamorak before speaking to me."),END);
  if(stage==COMPLETE){if(Native950QuestRewards.owed(p,q))return steps(act(()->{Native950QuestRewards.claim(p,q,REWARD,()->close(p,n));return steps(END);}));if(intro==8)return steps(say(id,"You already bought my ancient staff. I have no other to sell."),END);return steps(say(id,"For freeing Azzanadra, I can sell you my family's ancient staff for 80,000 coins."),menu("Buy the ancient staff?",labels("Yes, for 80,000 coins.","No."),steps(act(()->{purchase(p,n,80000,STAFF,()->q.at(p,COMPLETE)&&q.intro(p)==7&&!hostileGod(p),()->{q.set(p,COMPLETE,q.introFlags(p,8));Native950AchievementEvents.mark(p,2130,0);});return steps(END);})),steps(END)));
  }
  if(stage==STARTED){
   if(intro<6)return steps(say(id,"Speak to the people here before asking about our heritage."),END);
   if(intro==6)return steps(say(id,"The four diamonds carry Azzanadra's power. I can locate them with six enchanted mirrors if you supply the materials."),menu("Gather the materials?",labels("Yes, I will gather the ingredients.","No."),steps(act(()->{advance(p,n,new Item[0],new Item[0],7);return steps(box(materialLine(p)),END);})),steps(END)));
   if(allMaterials(p))return steps(say(id,"Everything is ready. I will set up the mirrors to the south-east."),act(()->{Native950QuestExchange.exchange(p,new Item[0],new Item[0],()->q.word(p),()->close(p,n)&&!hostileGod(p)&&allMaterials(p),()->q.set(p,MIRRORS,MATERIAL_MASK|(7<<INTRO_SHIFT)));return steps(END);}));
   return steps(box(materialLine(p)),END);
  }
  if(q.diamondsWon(p)&&stage==MIRRORS)return steps(say(id,"Those diamonds contain the power stolen from Azzanadra. Place them in the four obelisks around the pyramid to the south and release him."),act(()->{Native950QuestExchange.exchange(p,new Item[0],new Item[0],()->q.word(p),()->close(p,n)&&q.diamondsWon(p)&&carriedDiamonds(p),()->q.set(p,PYRAMID,q.flags(p)));return steps(END);}));
  return steps(say(id,"The mirrors show where the diamonds' power has touched the world. Find all four and bring them here."),END);
 }
 boolean carriedDiamonds(Player p){for(int i:DIAMONDS)if(!Native950QuestExchange.ordinaryHeld(p,i,1))return false;return true;}
 String materialLine(Player p){StringBuilder out=new StringBuilder("Eblis still needs:");for(int i=0;i<7;i++)if(count(q.flags(p),i)<NEEDED[i])out.append("<br>").append(NEEDED[i]-count(q.flags(p),i)).append(" ").append(ItemDefinitions.getItemDefinitions(MATERIALS[i]).getName());return out.toString();}
 @Override public List<String> journal(Player p){int i=q.intro(p);return Arrays.asList(i<3?"Take Asgarnia's etchings to Terry Balando and return with the translation.":i<4?"Asgarnia has read the translation. I should discuss his proposal.":i<6?"Investigate the Bandit Camp. The bartender may tell me about the diamonds.":i==6?"Eblis knows a spell that can locate the diamonds.":materialLine(p));}
 void advance(Player p,NPC n,Item[]take,Item[]give,int next){Native950QuestExchange.exchange(p,take,give,()->q.word(p),()->close(p,n)&&q.at(p,STARTED),()->q.set(p,STARTED,q.introFlags(p,next)));}
 void reclaim(Player p,NPC n,int item,int intro){if(q.intro(p)!=intro||Native950QuestExchange.owns(p,item))return;Native950QuestExchange.exchange(p,new Item[0],new Item[]{new Item(item)},()->q.word(p),()->close(p,n)&&q.at(p,STARTED)&&q.intro(p)==intro&&!Native950QuestExchange.owns(p,item),()->{});}
 int material(int item){ItemDefinitions def=ItemDefinitions.getItemDefinitions(item);int raw=def.certTemplateId==-1?item:def.certId;for(int i=0;i<MATERIALS.length;i++)if(MATERIALS[i]==raw&&(i>=4||item==raw))return i;return -1;}
 @Override public boolean acceptsItemOnNpc(Player p,NPC n,int item){return q.at(p,STARTED)&&q.intro(p)==7&&n!=null&&n.getId()==EBLIS&&actor(n)&&material(item)>=0;}
 @Override public void useItemOnNpc(Player p,NPC n,int slot,int item){if(!acceptsItemOnNpc(p,n,item)||!close(p,n)||hostileGod(p))return;Item held=p.getInventory().getItem(slot);if(held==null||held.getId()!=item)return;int i=material(item),previous=count(q.flags(p),i),left=NEEDED[i]-previous;if(left<=0){p.sendMessage("Eblis already has enough of that ingredient.");return;}int amount=Math.min(left,p.getInventory().getNumberOf(item)),mask=((1<<WIDTHS[i])-1)<<SHIFTS[i],next=(q.flags(p)&~mask)|((previous+amount)<<SHIFTS[i]);Native950QuestExchange.exchange(p,new Item[]{new Item(item,amount)},new Item[0],()->q.word(p),()->close(p,n)&&!hostileGod(p)&&q.at(p,STARTED)&&q.intro(p)==7&&p.getInventory().getItem(slot)==held,()->{q.set(p,STARTED,next);p.sendMessage("You hand the ingredients to Eblis.");});}
 @Override public boolean handlesItem(Player p,int id,String option){return id==TRANSLATION&&"Read".equalsIgnoreCase(option);}
 @Override public void useInventory(Player p,int slot,int id,String option){Item i=p.getInventory().getItem(slot);if(i!=null&&i.getId()==id&&handlesItem(p,id,option))p.getDialogueManager().startDialogue(new Native950QuestScript(()->steps(box("The tablet describes a fortress in the desert, protected by four diamonds and guarded by the dead."),END),()->p.getInventory().getItem(slot)==i));}
 @Override public boolean matches(WorldObject o,int clicked,Player p){return o!=null&&q.valid(p)&&q.stage(p)>=MIRRORS&&o.getId()>=6422&&o.getId()<=6432&&(o.getId()&1)==0&&clicked==o.getId()+1&&o.getX()>=3211&&o.getX()<=3217&&o.getY()>=2951&&o.getY()<=2959&&o.getPlane()==0;}
 @Override public boolean acceptsObject(Player p,WorldObject o,int op){return op==1&&q.valid(p)&&q.stage(p)>=MIRRORS&&o.getId()>=6422&&o.getId()<=6432&&(o.getId()&1)==0&&o.getPlane()==0&&o.getX()>=3211&&o.getX()<=3217&&o.getY()>=2951&&o.getY()<=2959;}
 @Override public void useObject(Player p,WorldObject o,int op){if(acceptsObject(p,o,op)&&Native950QuestReach.beside(p,o)){p.sendMessage("Through the enchanted mirrors you glimpse smoke, shadows, an icy mountain, a graveyard, the bandit village and a desert pyramid.");for(int id:DIAMONDS)if(Native950QuestExchange.ordinaryHeld(p,id,1))Native950QDesertStranger.received(p,q,id,true);}}
 boolean purchase(Player p,NPC n,int cost,int product,BooleanSupplier guard,Runnable commit){int cash=Math.max(0,p.getInventory().getNumberOf(995));long pouch=p.getMoneyPouchValue();if((long)cash+pouch<cost){p.sendMessage("You need "+cost+" coins.");return false;}int cashDebit=Math.min(cash,cost),pouchDebit=cost-cashDebit;Item[] take=cashDebit==0?new Item[0]:new Item[]{new Item(995,cashDebit)};return Native950QuestExchange.exchange(p,take,new Item[]{new Item(product)},()->q.word(p),()->close(p,n)&&guard.getAsBoolean()&&p.getMoneyPouchValue()==pouch,()->{if(pouchDebit>0)p.setMoneyPouchValue(pouch-pouchDebit);commit.run();},()->pouchDebit==0||p.getControlerManager().processMoneyPouch());}
 @Override public void verifyCacheBindings(){int[]ids={SMITH,TERRY,BARMAN,EBLIS,EBLIS_MIRRORS};String[] names={"Asgarnia Smith","Terry Balando","Bartender","Eblis","Eblis"};for(int i=0;i<ids.length;i++)if(!names[i].equals(NPCDefinitions.getNPCDefinitions(ids[i]).name))throw new IllegalStateException("Desert introduction actor changed");Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(2130);if(d==null||!"Buying Up Ancient Artefacts".equals(d.name)||d.completion.size()!=1||d.completion.get(0).target!=1||d.completion.get(0).kind!=Native950AchievementDefinitions.Kind.VARBIT||!Arrays.equals(d.completion.get(0).ids,new int[]{9515}))throw new IllegalStateException("Ancient staff receipt changed");}
}
