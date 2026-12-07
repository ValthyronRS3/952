package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.Animation;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import java.util.*;
/** Flakes used on one mycelium web are one direct creation, without a Make-X selector. */
public final class Native950CraftingFungal {
    // web, flake, product, flake quantity, current level, baseXP, ticks.
    static final int[][] ROWS={{22452,22449,22458,300,25,15,5},{22454,22449,22462,1000,25,50,5},{22456,22449,22466,2500,25,125,5},
        {22452,22450,22470,400,60,40,4},{22454,22450,22474,1200,60,120,5},{22456,22450,22478,3500,60,350,5},
        {22452,22451,22482,500,75,100,5},{22454,22451,22486,1500,75,300,5},{22456,22451,22490,5000,75,1000,5}};
    private static final Object OPENING=new Object();private static Object verified;
    private Native950CraftingFungal(){ }
    static int[] row(int a,int b){for(int[] r:ROWS)if(a==r[0]&&b==r[1]||b==r[0]&&a==r[1])return r;return null;}
    public static boolean pair(int a,int b){return row(a,b)!=null;}
    static Native950Production.Recipe recipe(int[] row){for(Native950Production.Recipe r:Native950Crafting.recipes())if(r.produced().length==1&&r.produced()[0].getId()==row[2])return r;return null;}
    static synchronized void verify(){if(verified!=null&&verified==Cache.STORE)return;
        for(int[] row:ROWS){Native950Production.Recipe r=recipe(row);if(r==null||r.skill!=Skills.CRAFTING||r.level!=row[4]||r.xp!=row[5]||r.delay!=row[6]||r.animation!=25594)throw new IllegalStateException("Changed fungal crafting row "+row[2]);
            Item[] inputs=r.consumed();if(inputs.length!=3||inputs[0].getId()!=row[0]||inputs[0].getAmount()!=1||inputs[1].getId()!=row[1]||inputs[1].getAmount()!=row[3]||inputs[2].getId()!=1734||inputs[2].getAmount()!=1)throw new IllegalStateException("Changed fungal crafting materials "+row[2]);
            for(int id:new int[]{row[0],row[1],row[2],1733,1734})if(!Native950CraftingAssets.item(id))throw new IllegalStateException("Changed fungal crafting item "+id);
        }verified=Cache.STORE;
    }
    private static final class Selected {
        final Native950RunecraftingBow.Claim claim;final int[] row;final int web,flakes;final Native950FeatureState before,after;final boolean cape;final int threadUse;boolean valid=true;
        Selected(Player p,int web,int flakes,int[] row){this.row=row;this.web=web;this.flakes=flakes;cape=Native950SkillcapePerks.crafting(p);int uses=cape?0:Native950CraftingAction.threadLeft(p);
            before=Native950FeatureState.stored(p);Native950FeatureState next=before;int spend=0;
            if(!cape){byte[] raw=before.get(Native950CraftingAction.THREAD_TAG);if(raw!=null&&!Native950CraftingAction.validThreadSaved(raw))valid=false;
                int left=uses<=0?5:uses;spend=left==1?1:0;
                try{next=before.with(Native950CraftingAction.THREAD_TAG,left==1?null:new byte[]{1,(byte)(left-1)});}catch(IllegalArgumentException full){valid=false;}}
            after=next;threadUse=spend;claim=new Native950RunecraftingBow.Claim(p);
        }
        String refusal(){Player p=claim.player;if(!valid||!claim.current()||Native950FeatureState.stored(p)!=before||Native950SkillcapePerks.crafting(p)!=cape)return "The selected materials or thread-spool state have changed.";
            Item w=p.getInventory().getItem(web),f=p.getInventory().getItem(flakes);
            if(w==null||w.getId()!=row[0]||w.getAmount()!=1||!Native950QuestExchange.ordinary(w)||f==null||f.getId()!=row[1]||f.getAmount()<row[3]||!Native950QuestExchange.ordinary(f))return "You do not have the required web and flakes.";
            if(p.getSkills().getLevel(Skills.CRAFTING)<row[4])return "You need level "+row[4]+" Crafting to sew this armour.";
            if(!p.getInventory().containsItem(1733,1)&&!Native950Toolbelt.has(p,1733))return "You need a needle in your backpack or tool belt.";
            if(!cape&&!Native950QuestExchange.ordinaryHeld(p,1734,1))return "You need thread to sew this armour.";
            return null;
        }
    }
    public static boolean use(Player p,int a,int b,Runnable cleanup){
        if(p==null||a<0||a>=28||b<0||b>=28||a==b||p.getTemporaryAttributtes().containsKey(OPENING))return false;Item ia=p.getInventory().getItem(a),ib=p.getInventory().getItem(b);if(ia==null||ib==null)return false;int[] row=row(ia.getId(),ib.getId());if(row==null)return false;verify();
        Selected s=new Selected(p,ia.getId()==row[0]?a:b,ia.getId()==row[1]?a:b,row);if(!s.claim.custody())return false;p.getTemporaryAttributtes().put(OPENING,Boolean.TRUE);
        try{if(cleanup!=null)cleanup.run();if(p.getActionManager().getAction()!=null||p.getDialogueManager().hasDialogue()||!Native950RunecraftingBow.free(p))return false;
            String refusal=s.refusal();if(refusal!=null){p.sendMessage(refusal);return false;}return p.getActionManager().setAction(new Work(s));
        }finally{p.getTemporaryAttributtes().remove(OPENING);}
    }
    private static final class Work extends Action {
        final Selected selected;boolean committing;
        Work(Selected selected){this.selected=selected;}
        public boolean start(Player p){if(!process(p))return false;setActionDelay(p,selected.row[6]-1);return true;}
        public boolean process(Player p){return p==selected.claim.player&&selected.refusal()==null;}
        int abort(Player p){return p.getActionManager().getAction()==this?-1:0;}
        public int processWithDelay(Player p){
            if(committing)return 0;if(p.getActionManager().getAction()!=this||!process(p))return abort(p);committing=true;
            try{int[] row=selected.row;int thread=-1;if(selected.threadUse>0)for(int n=0;n<28;n++){Item held=p.getInventory().getItem(n);if(held!=null&&held.getId()==1734){thread=n;break;}}
                if(selected.threadUse>0&&thread<0)return abort(p);int[] slots=thread<0?new int[]{selected.web,selected.flakes}:new int[]{selected.web,selected.flakes,thread};
                int[] ids=thread<0?new int[]{row[0],row[1]}:new int[]{row[0],row[1],1734};int[] amounts=thread<0?new int[]{1,row[3]}:new int[]{1,row[3],1};
                Native950Containers c=selected.claim.containers;Native950Containers.EquipmentChange change=c.prepareItemExchange(slots,ids,amounts,new Item[]{new Item(row[2],1)});if(change==null||change.result.moved<1)return abort(p);Object dialogue=p.getDialogueManager().getDialogue();
                for(int n=0;n<ids.length;n++)if(!p.getControlerManager().canDeleteInventoryItem(ids[n],amounts[n])||p.getActionManager().getAction()!=this)return abort(p);
                if(!p.getControlerManager().canAddInventoryItem(row[2],1)||p.getActionManager().getAction()!=this||dialogue!=p.getDialogueManager().getDialogue()||!Native950RunecraftingBow.free(p)||!process(p)||change.commit().moved<1)return abort(p);
                if(!selected.cape){selected.after.commit(p);p.getTemporaryAttributtes().remove(Native950CraftingAction.THREAD_KEY);}
                Native950Production.Recipe recipe=recipe(row);p.getSkills().addXp(Skills.CRAFTING,row[5]);Native950SkillingPets.experience(p,Skills.CRAFTING,row[5]);
                Item[] inputs=new Item[ids.length];for(int n=0;n<ids.length;n++)inputs[n]=new Item(ids[n],amounts[n]);
                Native950CraftingBoosts.completed(p,recipe,inputs);Native950PortableCrafter.completed(p,recipe);Native950Tutorial.produced(p,Skills.CRAFTING,inputs,new Item[]{new Item(row[2],1)});
                p.setNextAnimation(new Animation(recipe.animation));return -1;
            }finally{committing=false;}
        }
        public void stop(Player p){setActionDelay(p,1);}
    }
}
