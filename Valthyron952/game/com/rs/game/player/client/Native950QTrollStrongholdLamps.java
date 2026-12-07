package com.rs.game.player.client;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.*;
import static com.rs.game.player.client.Native950QTrollStronghold.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/** Two permanent lamp entitlements; rubbing consumes an entitlement, losing a lamp does not. */
final class Native950QTrollStrongholdLamps {
    static boolean allowed(Native950QTrollStronghold q,Player p){return q.at(p,COMPLETE)&&Native950QuestRewards.delivered(p,q)&&lampsUsed(q.questFlags(p))<2;}
    static List<Integer> eligible(Player p){List<Integer> out=new ArrayList<>();for(int skill=0;skill<Skills.SKILL_COUNT;skill++)if(p.getSkills().getLevelForXp(skill)>=30&&(skill!=Skills.INVENTION||Native950InventionTutorial.mayGainXp(p)))out.add(skill);return out;}
    static void rub(Native950QTrollStronghold q,Player p,int slot){if(!allowed(q,p)){p.sendMessage("You have already used your reward lamps.");return;}if(p.isXpLocked()){p.sendMessage("Your experience is locked, so the lamp stays unrubbed.");return;}Item lamp=p.getInventory().getItem(slot);if(lamp==null||lamp.getId()!=LAMP)return;List<Integer> skills=eligible(p);if(skills.isEmpty()){p.sendMessage("You need a skill of at least level 30 to use this lamp.");return;}Native950DndSkillChoice.open(p,slot,LAMP,"Choose a skill.",skills.stream().mapToInt(Integer::intValue).toArray(),skill->grant(q,p,slot,skill));} // DIALOGUE-UI: the retail lamp skill screen (1263)
    static List<Step> page(Native950QTrollStronghold q,Player p,int slot,List<Integer> skills,int from){List<String> labels=new ArrayList<>();List<List<Step>> branches=new ArrayList<>();int room=skills.size()-from>5?4:5;for(int i=from;i<skills.size()&&labels.size()<room;i++){int skill=skills.get(i);labels.add(Skills.SKILL_NAME[skill]);branches.add(steps(act(()->{grant(q,p,slot,skill);return steps(END);})));}if(from+labels.size()<skills.size()){int next=from+labels.size();labels.add("More...");branches.add(steps(act(()->page(q,p,slot,skills,next))));}@SuppressWarnings("unchecked") List<Step>[] choices=branches.toArray(new List[0]);return steps(menu("Choose a skill for 10000 XP",labels.toArray(new String[0]),choices));}
    static boolean grant(Native950QTrollStronghold q,Player p,int slot,int skill){if(!allowed(q,p)||p.isXpLocked()||!eligible(p).contains(skill))return false;int flags=q.flags(p),next=(flags&~LAMPS_MASK)|((lampsUsed(flags)+1)<<LAMPS_SHIFT);boolean result=Native950QuestExchange.exchangeSlot(p,slot,LAMP,new Item[0],()->q.word(p),()->allowed(q,p)&&!p.isXpLocked()&&eligible(p).contains(skill),()->{q.set(p,COMPLETE,next);p.getSkills().addNative950RewardXp(skill,10000);});if(result)p.sendMessage("The lamp grants you 10000 "+Skills.SKILL_NAME[skill]+" XP.");return result;}
    static int owned(Player p){int count=0;for(Item i:p.getInventory().items.getItems())if(i!=null&&i.getId()==LAMP)count+=i.getAmount();if(p.getBank()!=null&&p.getBank().bankTabs!=null)for(Item[] tab:p.getBank().bankTabs)if(tab!=null)for(Item i:tab)if(i!=null&&i.getId()==LAMP)count+=i.getAmount();return count;}
    static boolean reclaim(Native950QTrollStronghold q,Player p,NPC n){if(!allowed(q,p))return false;int need=2-lampsUsed(q.questFlags(p))-owned(p);if(need<=0)return false;Item[] reward=new Item[need];for(int i=0;i<need;i++)reward[i]=new Item(LAMP);boolean delivered=Native950QuestExchange.exchange(p,new Item[0],reward,()->q.word(p),()->allowed(q,p)&&Native950QuestReach.nearNpc(p,n)&&2-lampsUsed(q.questFlags(p))-owned(p)==need,()->p.sendMessage("Dunstan returns your lost reward lamp"+(need==1?".":"s.")));if(!delivered)p.sendMessage("Make room in your backpack for your lost reward lamp"+(need==1?".":"s."));return delivered;}
}
