package friends.nature;

import java.util.Arrays;

public final class RadarRules {
 private RadarRules(){}
 // Missing columns are -1. Only a majority of loaded samples should decide.
 public static int radius(int[] samples){
  Arrays.sort(samples);
  int first=0;
  while(first<samples.length && samples[first]<0)first++;
  if(first==samples.length)return 48;
  int depth=samples[(first+samples.length-1)/2];
  return depth<5?48:depth<9?36:depth<13?24:depth<17?12:0;
 }
 public static boolean within(int radius,double distanceSquared){
  return radius>0 && distanceSquared<=radius*radius;
 }
}
