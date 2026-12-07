package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.dialogue.Dialogue;

/** Selene's lessons: https://runescape.wiki/w/Transcript:Selene and /w/Selene.
 * Uses the existing server quest policy and durable achievement journal for learned prayers.
 * Prayer activation still applies the separate Prayer/Defence level requirements.
 */
public final class Native950Selene {
    private Native950Selene(){}
    static boolean handles(NPC npc,int option){return npc!=null&&npc.getId()==30340&&"Selene".equals(com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(npc.getId()).getName())
            &&"Talk to".equalsIgnoreCase(npc.getNative950MenuOption(option));}
    static void open(Player p,NPC npc){p.getDialogueManager().startDialogue(new Lessons(npc));}
    private static boolean learned(Player p,int step){return Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(Native950AchievementEvents.TAG)).getOrDefault((3375<<16)|step,0)>0;}
    static boolean learn(Player p,int lesson){
        int level=p.getSkills().getLevelForXp(Skills.NECROMANCY);
        if(lesson==0){
            if(learned(p,0)&&learned(p,1)){p.sendMessage("You have already learned these prayers.");return false;}
            Native950AchievementEvents.mark(p,3375,0);Native950AchievementEvents.mark(p,3375,1);Native950AchievementEvents.mark(p,3384,0);
            p.sendMessage("Selene teaches you Hand of Doom and Accelerated Decay.");return true;
        }
        if(lesson==1){
            String refusal=Native950HousingPortals.questRefusal(p,"King's Ransom");
            if(refusal!=null){p.sendMessage(refusal);return false;}
            if(level<60||p.getVarsManager().getBitValue(11319)<8){p.sendMessage("You need 60 Necromancy and the pious prayers from Knight Waves training to learn Sanctity.");return false;}
            if(learned(p,2)){p.sendMessage("You have already learned Sanctity.");return false;}
            Native950AchievementEvents.mark(p,3375,2);p.sendMessage("Selene teaches you Sanctity.");return true;
        }
        if(lesson<2||lesson>3)return false;
        String refusal=Native950HousingPortals.questRefusal(p,"The Temple at Senntisten");
        if(refusal!=null){p.sendMessage(refusal);return false;}
        if(lesson==2){
            boolean changed=false;
            for(int step=3;step<=7;step++)if(!learned(p,step)&&level>=(step<=4?1:step<=6?70:90)){
                Native950AchievementEvents.mark(p,3375,step);changed=true;
                p.sendMessage("Selene teaches you "+Native950AchievementDefinitions.get(3375).completion.get(step).text+".");
            }
            if(!changed)p.sendMessage("You have learned all curses available at your Necromancy level. Leech curses require 70; Sorrow requires 90.");
            return changed;
        }
        if(level<95){p.sendMessage("You need 95 Necromancy to learn Ruination.");return false;}
        if(p.getPrayer().hasCodexPrayer(Native950PrayerCodex.RUINATION)){p.sendMessage("You have already learned Ruination.");return false;}
        int slot=p.getInventory().items.lookupSlot(Native950PrayerCodex.PRAESUL_CODEX);
        if(slot<0){p.sendMessage("Bring Selene a praesul codex to learn Ruination.");return false;}
        return Native950PrayerCodex.unlock(p,slot,Native950PrayerCodex.PRAESUL_CODEX,Native950PrayerCodex.RUINATION);
    }
    private static final class Lessons extends Dialogue {
        final NPC npc;Object channel;int page;
        Lessons(NPC npc){this.npc=npc;}
        boolean live(){return player.getDialogueManager().getDialogue()==this&&player.getRealChannel()==channel&&World.containsNPC(npc)&&!npc.hasFinished()
                &&!player.isDead()&&!player.hasFinished()&&player.getPlane()==npc.getPlane()&&Math.max(Math.abs(player.getX()-npc.getX()),Math.abs(player.getY()-npc.getY()))<=3;}
        @Override public void start(){channel=player.getRealChannel();page=0;sendOptionsDialogue("Learn from Selene","Hand of Doom and Accelerated Decay","Sanctity","Necromancy curses","Ruination (one praesul codex)","Leave");}
        @Override public void run(int face,int component){
            if(!live()){end();return;}if(face!=1188)return;
            if(page==1){if(component==OPTION_1)learn(player,3);if(component==OPTION_1||component==OPTION_2)end();return;}
            int choice=(component-OPTION_1)/5;if(component<OPTION_1||component>OPTION_5||(component-OPTION_1)%5!=0)return;
            if(choice==3){page=1;sendOptionsDialogue("Consume one praesul codex to learn Ruination?","Yes","No");return;}
            if(choice<3)learn(player,choice);end();
        }
        @Override public void finish(){}
    }
}
