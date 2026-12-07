package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.player.Player;

/** The two authored farm deposit boxes use the ordinary native bank-deposit screen11. */
public final class Native950PofBankUi {
    private Native950PofBankUi(){ }
    private static boolean verified;
    static synchronized void verify(){if(verified)return;Native950QuestPinFile.verify("/native950/pof-deposit-box-ui-950.properties");verified=true;}
    static boolean authored(WorldObject o){return o!=null&&o.getId()==112367&&o.getPlane()==0&&
        ((o.getX()==2652&&o.getY()==3351&&o.getType()==10&&o.getRotation()==0)||(o.getX()==5201&&o.getY()==2366&&o.getType()==11&&o.getRotation()==2));}
    static boolean valid(Player p){byte[] raw=Native950FeatureState.stored(p).get(70);return raw==null||Native950PofState.validSaved(raw);}
    static int form(Player p){return Native950PofState.of(p).has(Native950PofState.U_BANK_CHEST)?112369:112368;}
    /** Current drawn child only; no ID-wide transform bypass and no access through an inactive form. */
    public static boolean matches(WorldObject o,int clickedId,Player p){if(p==null||!p.isNative950()||!authored(o)||!valid(p))return false;verify();return clickedId==form(p);}
    static boolean bank(Player p,WorldObject o){return p!=null&&p.isNative950()&&authored(o)&&valid(p)&&form(p)==112369&&p.getPlane()==o.getPlane()&&p.withinDistance(o,48)&&Native950Mining.current(o);}
    /** Delegate the bought chest's authored options through the same guarded owners as any bank booth. */
    static Native950Bankers.Service service(Player p,WorldObject o,int option){
        if(bank(p,o)){verify();return option==2?Native950Bankers.Service.BANK:option==3?Native950Bankers.Service.COLLECT:option==4?Native950Bankers.Service.LAST_PRESET:null;}
        return Native950Bankers.objectService(o,option);
    }
    static void open(Player p,WorldObject o){if(p==null||!Native950Production.Recipe.ready(p)||!authored(o)||!valid(p)||form(p)!=112368||!Native950Mining.current(o)||!Native950Mining.inReach(p,o))return;verify();Native950BankDepositBox.open(p,o);}
}
