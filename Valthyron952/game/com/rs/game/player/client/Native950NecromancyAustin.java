package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.dialogue.Dialogue;
import java.util.ArrayList;
import java.util.List;

/** NECROFEATURES: Austin and Austin's Place in the City of Um, routed by module 166 (sys:necromancy).
 * - https://runescape.wiki/w/Austin : he appears "after reaching level 68 Necromancy" (cache wrapper 30349 -> 30350 on
 *   varbit 53632); giving him a ghost impling jar adds 25 souls to the Well of Souls.
 * - https://runescape.wiki/w/Austin%27s_Place : the ritualist's outfit for ectoplasm "taken from the backpack (any stored in a
 *   nexus will not count)"; "a one-time payment of a ghost impling jar is needed to access the shop"; the add-on needs 70
 *   caught deathshead moths, with the "You have caught X/70 moths ..." message on access.
 * - https://runescape.wiki/w/Transcript:Austin : every dialogue line below.
 * - https://runescape.wiki/w/Ritualist%27s_mask_add-on : added to the ritualist's mask to make the modified ritualist's mask.
 * Interpretations: the jar payment is one account flag; "Trade" before paying runs the same conversation as "Talk to";
 * a level-68 boost does not reveal him (base level, like the cape spirits). */
final class Native950NecromancyAustin {
    static final int AUSTIN=30350,JAR=55195,ECTOPLASM=55336,LEVEL=68,SOULS=25,MOTHS=70;
    static final int MASK=Native950NecromancyRitualGear.MASK,MODIFIED_MASK=Native950NecromancyRitualGear.MODIFIED_MASK,ADD_ON=57695;
    static final String PAID="austin_ghost_impling";
    /** itemId, ectoplasm. Austin's Place stock. */
    static final int[][] STOCK={{MASK,1500},{57698,1500},{57699,1500},{57700,1500},{57701,1500},{ADD_ON,2500}};
    private Native950NecromancyAustin(){}

    static boolean visible(Player viewer,NPC n){return viewer==null||n==null||n.getId()!=AUSTIN||viewer.getSkills().getLevelForXp(Skills.NECROMANCY)>=LEVEL;}
    static boolean handlesNpc(NPC n,int option){
        if(n==null||n.getId()!=AUSTIN)return false;String label=n.getNative950MenuOption(option);
        return "Talk to".equalsIgnoreCase(label)||"Trade".equalsIgnoreCase(label);
    }
    static boolean paid(Player p){return Native950AbilityUnlocks.has(p,PAID);}
    static void interact(Player p,NPC n,int option){
        if(!visible(p,n))return;
        if("Trade".equalsIgnoreCase(n.getNative950MenuOption(option))&&paid(p)){openShop(p);return;}
        p.getDialogueManager().startDialogue(new Talk(n));
    }

    /** One jar for 25 Well of Souls souls and permanent shop access. */
    static boolean giveJar(Player p){
        if(paid(p))return false;
        int slot=p.getInventory().getItems().getThisItemSlot(JAR);
        if(slot<0||!Native950Skilling.exchangeSlot(p,slot,JAR,1,new Item[0]))return false;
        Native950AbilityUnlocks.grant(p,PAID);Native950Rituals.addSouls(p,SOULS);
        p.sendMessage("<col=00ff00>25 souls fly over to power the vessel.</col>");return true;
    }

    static List<Native950ProductionMenu.Choice> choices(final Player p){
        List<Native950ProductionMenu.Choice> out=new ArrayList<Native950ProductionMenu.Choice>();
        for(final int[] row:STOCK)out.add(new Native950ProductionMenu.Choice(Native950Production.name(row[0])+" ("+String.format("%,d",row[1])+" ectoplasm)",new Runnable(){public void run(){buy(p,row[0],row[1]);}}));
        return out;
    }
    static boolean openShop(Player p){
        if(!paid(p))return false;
        int caught=Native950NecromancyStorage.mothsCaught(p);
        if(caught<MOTHS&&!Native950QuestExchange.owns(p,ADD_ON))p.sendMessage("You have caught "+caught+"/"+MOTHS+" moths needed to purchase the ritualist's mask add-on.");
        Native950ProductionMenu menu=p.getInterfaceManager().getNative950ProductionMenu();if(menu==null)return false;
        menu.openChoices("Austin's Place",choices(p));return true;
    }
    /** Ectoplasm comes from the backpack stack only, never a nexus. */
    static boolean buy(Player p,int item,int price){
        if(!paid(p))return false;
        if(item==ADD_ON&&Native950NecromancyStorage.mothsCaught(p)<MOTHS){p.sendMessage("You must capture "+MOTHS+" deathshead moths before you can buy this.");return false;}
        int slot=p.getInventory().getItems().getThisItemSlot(ECTOPLASM);
        if(slot<0||p.getInventory().getItem(slot).getAmount()<price){p.sendMessage("You need "+String.format("%,d",price)+" ectoplasm in your backpack to buy that.");return false;}
        if(!Native950Skilling.exchangeSlot(p,slot,ECTOPLASM,price,new Item[]{new Item(item,1)})){p.sendMessage("You need a free backpack space for that.");return false;}
        p.sendMessage("You buy "+Native950Production.name(item)+" for "+String.format("%,d",price)+" ectoplasm.");return true;
    }

    // ---- the ritualist's mask add-on: backpack "Add to mask" or add-on on mask
    static boolean handlesItem(int id,String option){return id==ADD_ON&&"Add to mask".equalsIgnoreCase(option);}
    static boolean handlesPair(int a,int b){return a==ADD_ON&&b==MASK||a==MASK&&b==ADD_ON;}
    static boolean addToMask(Player p){
        if(!p.getInventory().containsItem(MASK,1)||!p.getInventory().containsItem(ADD_ON,1)){p.sendMessage("You need a ritualist's mask in your backpack to attach the add-on to.");return false;}
        if(!Native950Skilling.exchange(p,new Item[]{new Item(MASK,1),new Item(ADD_ON,1)},new Item[]{new Item(MODIFIED_MASK,1)}))return false;
        p.sendMessage("You attach the add-on to your ritualist's mask.");return true;
    }

    private static final class Talk extends Dialogue {
        static final int GREET=0,NO_JAR=1,JAR_ASK=10,GIVE=15,THANKS=16,REFUSED=17,SMALL=20,WHAT=22,WHAT_NPC=23,WARES=24,VIEW=25;
        final NPC npc;Object channel;int variant;
        Talk(NPC npc){this.npc=npc;}
        boolean live(){return player.getDialogueManager().getDialogue()==this&&player.getRealChannel()==channel&&World.containsNPC(npc)&&!npc.hasFinished()
            &&!player.isDead()&&!player.hasFinished()&&player.getPlane()==npc.getPlane()&&Math.max(Math.abs(player.getX()-npc.getX()),Math.abs(player.getY()-npc.getY()))<=3;}
        void npc(String... text){sendNPCDialogue(AUSTIN,NORMAL,text);}
        void self(String... text){sendPlayerDialogue(NORMAL,text);}
        void page(int next){
            stage=(byte)next;
            switch(next){
                case GREET:npc("The name's Austin. How d'ya do?");break;
                case NO_JAR:npc("I'd be doin' better if I hads one of them thar ghost impling varmints in a jar. Thank'ee kindly.");break;
                case JAR_ASK:npc("Say there, is that ghost impling for me?");break;
                case JAR_ASK+1:self("The one in the jar?");break;
                case JAR_ASK+2:npc("Yessir. The jar keeps 'em fresher for longer.");break;
                case JAR_ASK+3:self("What?");break;
                case JAR_ASK+4:npc("What?");break;
                case GIVE:sendOptionsDialogue("Give ghost impling in jar to Austin?","Yes.","No.");break;
                case THANKS:npc("Thank'ee, pardner. You got yourself a friend for...well, for death?");break;
                case REFUSED:npc("Aww. I'd take good care of the little mite.");break;
                case SMALL:
                    if(variant==0)self("Austin. How did you lose your arm, if you don't mind me asking.");
                    else if(variant==1)self("Hi, Austin. You know, that is a glorious beard you have.");
                    else self("Why do you have so many trophies down here in Um, Austin?");break;
                case SMALL+1:
                    if(variant==0)npc("Huntin' accident. The hunter gots me arm, but I gots away.");
                    else if(variant==1)npc("Thank'ee, sir. I caught it myself!");
                    else npc("Gots to have someone to talk wit'.");break;
                case WHAT:self("What?");break;
                case WHAT_NPC:npc("What?");break;
                case WARES:npc("Any ways, would ye like to see me wares?");break;
                case VIEW:sendOptionsDialogue("View Austin's shop?","Yes.","No.");break;
                default:end();
            }
        }
        @Override public void start(){channel=player.getRealChannel();variant=com.rs.utils.Utils.random(3);if(!live()){end();return;}page(GREET);}
        @Override public void run(int face,int component){
            if(!live()){end();return;}
            switch(stage){
                case GREET:page(paid(player)?SMALL:player.getInventory().containsItem(JAR,1)?JAR_ASK:NO_JAR);break;
                case JAR_ASK:case JAR_ASK+1:case JAR_ASK+2:case JAR_ASK+3:page(stage+1);break;
                case JAR_ASK+4:page(GIVE);break;
                case GIVE:if(component==OPTION_1){if(giveJar(player))page(THANKS);else end();}else if(component==OPTION_2)page(REFUSED);break;
                case SMALL:case SMALL+1:page(stage==SMALL?SMALL+1:WHAT);break;
                case WHAT:case WHAT_NPC:page(stage+1);break;
                case WARES:page(VIEW);break;
                case VIEW:end();if(component==OPTION_1)openShop(player);break;
                default:end();
            }
        }
        @Override public void finish(){}
    }
}
