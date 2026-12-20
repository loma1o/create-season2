package friends.nature;

/** One sample per two seconds of active gameplay. */
final class HorizonPolicy {
    int workers=1;
    boolean throttle;
    private int good, slow, recovered;

    void reset(){
        workers=1;
        throttle=false;
        good=slow=recovered=0;
    }

    void sample(long elapsedNanos,double fps,boolean travel){
        if(travel || fps<42 || elapsedNanos<60_000_000_000L){
            workers=1;
            good=0;
        }else if(fps>=50){
            if(++good>=6)workers=2;
        }else good=0;
        if(fps<42 || travel){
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
