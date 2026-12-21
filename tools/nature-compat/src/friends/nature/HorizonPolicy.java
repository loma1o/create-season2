package friends.nature;

/** One sample per two seconds of active gameplay. */
final class HorizonPolicy {
    int workers=2;
    boolean throttle;
    private int good, slow, recovered;

    void reset(){
        workers=2;
        throttle=false;
        good=slow=recovered=0;
    }

    void sample(double fps,boolean travel){
        if(travel || fps<42){
            workers=fps<42 ? 1 : 2;
            good=0;
        }else if(fps>=50){
            if(++good>=6)workers=4;
            else if(good>=3 && workers<2)workers=2;
        }else good=0;
        if(fps<42){
            recovered=0;
            if(++slow>=2)throttle=true;
        }else{
            slow=0;
            if(fps>=50){
                if(++recovered>=3)throttle=false;
            }else recovered=0;
        }
    }
}
