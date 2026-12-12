package friends.enchant;

import java.util.*;

/** Registry-independent conservation rules, shared by live hooks and tests. */
public final class Rules {
    public static boolean protectedLevel(boolean rare,int maximum,int level) {
        return level>0 && (rare || maximum>1 && level>=maximum);
    }
    public static boolean conserves(int outputLevel,int outputCount,int[] inputLevels,int[] inputCounts) {
        long stock=0;
        for(int i=0;i<inputLevels.length;i++)if(inputLevels[i]>=outputLevel)stock+=inputCounts[i];
        return outputCount<=stock;
    }
    public static int creditLevel(Map<Integer,Integer> credits,int requested) {
        return credits.keySet().stream().filter(level->level>=requested && credits.get(level)>0).min(Integer::compare).orElse(0);
    }
}
