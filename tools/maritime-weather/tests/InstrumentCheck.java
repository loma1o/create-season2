package friends.maritime;

/** JDK 21. No level, graphics or network needed. */
public final class InstrumentCheck {
    private static void verify(boolean ok,String name){if(!ok)throw new AssertionError(name);}
    private static void wind(double east,double north,double speed,double vx,double vz,double expected,int bearing){
        AirVector w=AirVector.apparent(east,-north,speed,vx,vz);
        verify(Math.abs(w.speed()-expected)<1e-6,"speed "+w);
        verify(AirVector.bearing(w.x(),w.z(),w.speed())==bearing,"direction "+w);
    }
    public static void main(String[] args){
        double v=30/3.6;
        wind(0,1,10,0,0,10,0);
        wind(0,1,10,0,v,40,0);
        wind(0,1,10,0,-v,20,180);
        wind(0,1,10,v,0,Math.sqrt(1000),288);
        wind(0,1,30,0,-v,0,-1);
        wind(1,0,0,0,v,30,0);
        wind(1,0,0.499,0,0,0.499,-1);
        wind(1,0,0.5,0,0,0.5,90);
        for(int[] world:new int[][]{{-256,144,768},{-64,63,320}}){
            int min=world[0],sea=world[1],top=world[2],prev=-1;
            verify(DepthScale.frame(min-5,min,sea,top)==0,"bottom");
            verify(DepthScale.frame(sea,min,sea,top)==16,"sea");
            for(int y=min;y<top;y++){
                int next=DepthScale.frame(y,min,sea,top);
                verify(prev<=next&&next<=prev+1,"skipped frame at "+y);
                int nativeY=8*next-63;
                verify((Math.clamp(nativeY-1,-64,320)+64)/8==next,"sprite at "+y);
                prev=next;
            }
            verify(prev==47 && DepthScale.frame(top+5,min,sea,top)==47,"summit");
        }
        verify(DepthScale.cover(144,143)==0&&DepthScale.cover(110,90)==0&&DepthScale.cover(-126,151)==278,"ground");
        System.out.println("PASS true/apparent wind, cancellation, bearings, all dial frames and ground depth");
    }
}
