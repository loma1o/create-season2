package friends.nature;

/** One sample per two seconds of active gameplay. */
final class HorizonPolicy {
    // In DH 3.5.0 vanilla_fade.frag starts at (clip + 16) * 1.5. The low clip
    // for the background must not paint LODs on top of nearby real geometry.
    static float fadeClip(float clip, int chunks) {
        return Math.max(clip, (chunks - 1) * 16f / 1.5f - 16f);
    }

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
