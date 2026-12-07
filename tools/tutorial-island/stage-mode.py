from pathlib import Path
p=Path('tools/tutorial-island/appearance-stage/Native950TutorialAppearance.java')
s=p.read_text(encoding='latin1')
s=s.replace('boolean male;int tab,revision;boolean committing;','boolean male;int tab,revision;boolean committing,modeOpen;')
s=s.replace('for(int id:new int[]{50,51,71,75,79,83,87,91,105,113,122,132})','for(int id:new int[]{50,51,58,71,75,79,83,87,91,105,113,122,132})')
s=s.replace('for(int id:new int[]{3,58,150,163,179,180,181,194})','for(int id:new int[]{3,150,163,179,180,181,194})')
s=s.replace('hideInterface(INTERFACE,56,true)','hideInterface(INTERFACE,56,false)')
s=s.replace('if(a.interfaceId()!=INTERFACE)return false;','if(a.interfaceId()==798)return modeHandle(p,a);\n        if(a.interfaceId()!=INTERFACE)return false;')
s=s.replace('int component=a.componentId(),slot=a.slot();Style style=null;','if(s.modeOpen)return true;\n        int component=a.componentId(),slot=a.slot();Style style=null;')
s=s.replace('boolean fixed=component==50||component==51||','boolean fixed=component==58||component==50||component==51||')
s=s.replace('if(component==50||component==51){commit(p,s);return true;}','if(component==58){modeOpen(p,s);return true;}\n        if(component==50||component==51){commit(p,s);return true;}')
s=s.replace('public static void close(Player p){State s=view(p);if(s==null||s.owner!=Thread.currentThread())return;p.getTemporaryAttributtes().remove(KEY);}','public static void close(Player p){State s=view(p);if(s==null||s.owner!=Thread.currentThread())return;modeClose(p,s);p.getTemporaryAttributtes().remove(KEY);}')
insert='''    /** Original798 account-type child. Standard is the only supported server ruleset. */
    private static void modeOpen(Player p,State s){
        Native950QuestPinFile.verify("/native950/tutorial-game-mode-950.properties");
        s.modeOpen=true;modeVars(p,s);
        s.channel.write(Native950Packets.openSub(INTERFACE,186,798,true));p.getInterfaceManager().registerNativeOpen(798,INTERFACE,186);
        s.channel.write(Native950Packets.hideInterface(INTERFACE,186,false));s.channel.write(Native950Packets.runClientScript(15585));
        for(int id:new int[]{6,7,12,51})s.channel.write(Native950Packets.interfaceEvents(798,id,-1,-1,2));
        for(int id:new int[]{22,32,33})s.channel.write(Native950Packets.interfaceEvents(798,id,-1,-1,0));
        s.channel.write(Native950Packets.interfaceText(798,25,"Ironman (unavailable)"));
        s.channel.write(Native950Packets.interfaceText(798,37,"Hardcore Ironman (unavailable)"));
        s.channel.write(Native950Packets.interfaceText(798,80,"Group Ironman (unavailable)"));
        s.channel.write(Native950Packets.interfaceText(798,27,"This server currently supports Standard accounts."));
        s.channel.write(Native950Packets.interfaceText(798,39,"This server currently supports Standard accounts."));
        s.channel.write(Native950Packets.interfaceText(798,82,"This server currently supports Standard accounts."));s.channel.flush();
    }
    private static void modeVars(Player p,State s){for(int id:new int[]{25406,49039,56619}){p.getVarsManager().setVarBit(id,0);s.channel.write(Native950Packets.varbitLarge(id,0));}}
    private static boolean modeHandle(Player p,InterfaceAction a){
        State s=view(p);if(!current(p,s)||!s.modeOpen||p.getInterfaceManager().getInterfaceParentId(798)!=((INTERFACE<<16)|186)||a.option()!=1||a.slot()!=-1||a.itemId()!=-1)return true;
        int id=a.componentId();if(id!=6&&id!=7&&id!=12&&id!=51)return true;
        if(!p.getControlerManager().processButtonClick(798,id,-1,-1,PacketRepository.ACTION_BUTTON1_PACKET)||!current(p,s)||!s.modeOpen||p.getInterfaceManager().getInterfaceParentId(798)!=((INTERFACE<<16)|186))return true;
        modeVars(p,s);if(id==12){s.channel.write(Native950Packets.runClientScript(15585));s.channel.flush();}else modeClose(p,s);return true;
    }
    private static void modeClose(Player p,State s){
        if(!s.modeOpen)return;s.modeOpen=false;
        if(p.getInterfaceManager().getInterfaceParentId(798)==((INTERFACE<<16)|186)){p.getInterfaceManager().unregisterNativeOpen(798);if(p.getRealChannel()==s.channel&&s.channel.isActive()){s.channel.write(Native950Packets.closeSub(INTERFACE,186));s.channel.write(Native950Packets.hideInterface(INTERFACE,186,true));s.channel.flush();}}
    }
'''
s=s.replace('    private static void commit(Player p,State s){',insert+'    private static void commit(Player p,State s){')
p.write_bytes(s.replace('\n','\r\n').encode('latin1'))
