package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.player.Skills;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Native-centred ghost geometry versus durable room/furniture anchors, using the paired cache. */
public final class Native950HousingPlacementAcceptance {
    private static int checks;
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
    private static Native950HousingState state(Native950ProductionThirdPassAcceptance.Fixture f){return Native950HousingState.get(f.player);}
    private static void settle(Native950ProductionThirdPassAcceptance.Fixture f){Native950HousingConfirmUiAcceptance.settle(f);}
    private static void clickCentre(Native950ProductionThirdPassAcceptance.Fixture f,int x,int y,int rotation){
        int packed=(Native950HousingScene.baseX(f.player)+x)<<14|Native950HousingScene.baseY(f.player)+y;
        ByteBuf b=Unpooled.buffer(6);b.writeByte(128+f.clientCipher.getAsInt());b.writeByte(rotation+128);
        b.writeByte(packed>>>16);b.writeByte(packed>>>24);b.writeByte(packed);b.writeByte(packed>>>8);
        Native950HousingConfirmUiAcceptance.send(f,b);
    }
    private static void beginRoom(Native950ProductionThirdPassAcceptance.Fixture f,int kind,int move){
        check(Native950HousingUi.selectRoom(f.player,kind,move),"Admit room selection");
        if(Native950HousingConfirmUi.pending(f.player))Native950HousingConfirmUiAcceptance.response(f,21,-1);
        check(Native950HousingUi.activePlacement(f.player),"Native preview is active");
    }

    /** Independent transcription of 0x1403aa150/0x1403aa870: rotate dimension-aware
     * object offsets, then centre the inclusive bounds with a ceiling midpoint.
     * The floating-point midpoint used during native rotation is a common translation
     * of all objects and cancels when the final bounding box is centred.
     */
    private static List<int[]> nativeGhost(List<WorldObject> original,int rotation){
        List<int[]> result=new ArrayList<int[]>();int loX=Integer.MAX_VALUE,loY=Integer.MAX_VALUE,hiX=Integer.MIN_VALUE,hiY=Integer.MIN_VALUE;
        for(WorldObject o:original){ObjectDefinitions d=o.getDefinitions();int w=(o.getRotation()&1)==0?d.sizeX:d.sizeY,h=(o.getRotation()&1)==0?d.sizeY:d.sizeX;
            int x=o.getX(),y=o.getY(),rx=x,ry=y;
            if(rotation==1){rx=y;ry=-x-w+1;}else if(rotation==2){rx=-x-w+1;ry=-y-h+1;}else if(rotation==3){rx=-y-h+1;ry=x;}
            if((rotation&1)!=0){int swap=w;w=h;h=swap;}
            result.add(new int[]{rx,ry,(o.getRotation()+rotation)&3});
            loX=Math.min(loX,rx);loY=Math.min(loY,ry);hiX=Math.max(hiX,rx+w-1);hiY=Math.max(hiY,ry+h-1);
        }
        int centreX=(int)Math.ceil((loX+hiX)/2.0),centreY=(int)Math.ceil((loY+hiY)/2.0);
        for(int[] p:result){p[0]-=centreX;p[1]-=centreY;}return result;
    }
    private static void geometry(){
        for(Native950HousingCatalog.Room room:Native950HousingCatalog.rooms())for(int stairs=0;stairs<2;stairs++){
            List<WorldObject> original=Native950HousingScene.roomObjects(new Native950HousingState.Room(1,room.kind,0,0,0,0,0,stairs==1,new int[4]),0);
            for(int rotation=0;rotation<4;rotation++){
                List<int[]> ghost=nativeGhost(original,rotation);int[] offset=Native950HousingPlacement.roomOffset(room.kind,0,stairs==1,rotation);
                List<WorldObject> actual=Native950HousingScene.roomObjects(new Native950HousingState.Room(1,room.kind,0,0,0,rotation,0,stairs==1,new int[4]),0);
                check(ghost.size()==actual.size(),"Same preview/committed objects for "+room.name);
                for(int n=0;n<ghost.size();n++){WorldObject o=actual.get(n);int[] expected=ghost.get(n);
                    check(o.getX()-offset[0]==expected[0]&&o.getY()-offset[1]==expected[1]&&o.getRotation()==expected[2],"Ghost and placed object align: "+room.name+" rotation "+rotation+" object "+n);
                }
            }
        }
        check(Arrays.equals(new int[]{4,4},Native950HousingPlacement.roomOffset(1,0,false,0)),"Native8x8 square reports its centre, four tiles from southwest");
        check(Arrays.equals(new int[]{8,8},Native950HousingPlacement.roomOffset(3,0,false,3)),"Native16x16 square centre stays eight tiles from southwest after rotation");
        // An asymmetric synthetic definition exercises the packet contract independently
        // of the present catalogue (which contains 1x2 but no 2x3 furniture).
        Native950HousingCatalog.Furniture asymmetric=new Native950HousingCatalog.Furniture(new String[]{"1","1","1","1","10","2","3","0","0","0","1","0","0","2x3 preview fixture"});
        for(int r=0;r<4;r++)check(Arrays.equals(new int[]{1,1},Native950HousingPlacement.furnitureOffset(asymmetric,r)),"2x3 furniture centre, rotation "+r);
        Native950HousingCatalog.Furniture bench=Native950HousingCatalog.furniture(62005);
        check(bench.width!=bench.height,"Real bench is asymmetric");
        for(int r=0;r<4;r++){int[] c=Native950HousingPlacement.furnitureOffset(bench,r);check(c[0]==(int)Math.ceil((bench.width(r)-1)/2.0)&&c[1]==(int)Math.ceil((bench.height(r)-1)/2.0),"Real furniture midpoint rounds native inclusive bounds");}
    }
    private static void placement(Native950ProductionThirdPassAcceptance.Fixture f){
        f.level(Skills.CONSTRUCTION,120);Native950HousingDisplacementAcceptance.enter(f,Native950HousingState.EMPTY.withStored(62005,1));
        beginRoom(f,8,0);clickCentre(f,12,12,0);check(state(f).rooms().size()==1,"Centred corner room builds");int id=state(f).rooms().get(0).id;
        check(state(f).room(id).x==8&&state(f).room(id).y==8,"Click12,12 places the shown room at8,8 rather than12,12");
        for(int rotation=1;rotation<4;rotation++){
            beginRoom(f,8,id);clickCentre(f,28,28,rotation);Native950HousingState.Room room=state(f).room(id);
            check(room.x==24&&room.y==24&&room.rotation==rotation,"Moving asymmetrical room keeps ghost location at every rotation");
        }
        beginRoom(f,8,id);byte[] before=state(f).encode();int coins=f.amount(995);clickCentre(f,2,2,0);
        check(Arrays.equals(before,state(f).encode())&&f.amount(995)==coins&&Native950HousingUi.activePlacement(f.player),"A centre inside plot cannot admit a footprint outside it");
        clickCentre(f,4,4,0);check(state(f).room(id).x==0&&state(f).room(id).y==0,"Corrected preview can occupy the southwest plot edge");
        beginRoom(f,8,id);clickCentre(f,44,44,2);check(state(f).room(id).x==40&&state(f).room(id).y==40,"Rotated preview can occupy northeast plot edge");
        Native950HousingCatalog.Furniture bench=Native950HousingCatalog.furniture(62005);
        check(Native950HousingUi.selectFurniture(f.player,bench.key,0,-1),"Admit real multi-tile bench");clickCentre(f,20,20,0);
        Native950HousingState.Furniture placed=state(f).furniture().get(0);int furnitureId=placed.id;
        check(placed.x==20-bench.width/2&&placed.y==20-bench.height/2&&state(f).stored(62005)==0,"Multi-tile furniture consumes one item at shown ghost anchor");
        for(int rotation=1;rotation<4;rotation++){
            check(Native950HousingUi.selectFurniture(f.player,bench.key,furnitureId,-1),"Admit existing furniture move");clickCentre(f,20,20,rotation);placed=state(f).furniture(furnitureId);
            check(placed.x==20-bench.width(rotation)/2&&placed.y==20-bench.height(rotation)/2&&placed.rotation==rotation,"Furniture anchor tracks rotated dimensions");
        }
        byte[] saved=state(f).encode();clickCentre(f,22,22,0);check(Arrays.equals(saved,state(f).encode()),"Retired centre-coordinate replay cannot move furniture again");
    }
    public static void main(String[] args)throws Exception{
        Cache.initFlatReadOnly(Paths.get(args[0]));System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Native950World.getInstance().execute(()->{geometry();try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){placement(f);}finally{Native950Instances.releaseAll();}return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS housing centred preview: "+checks+" checks; all12 room shapes/4 rotations/stairs, encrypted placement/move, plot edges and multi-tile furniture.");System.exit(0);
    }
}
