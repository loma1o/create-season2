"""Run with the JDK bin folder and the offline mixin work directory containing
mix/transformed.jar and classpath.txt. Compiles isolated test doubles under probe/.
"""
from pathlib import Path
import subprocess,sys
w=Path(sys.argv[2]).resolve();stub=w/'probe';stub.mkdir(exist_ok=True)
j=Path(sys.argv[1])
sources={
'KeyMapping':'package net.minecraft.client; public class KeyMapping {public int calls;public boolean consumeClick(){calls++;return false;}}',
'ModKeyBindings':'package com.titammods.aeronautics_curios_compat.registry; public class ModKeyBindings {public static net.minecraft.client.KeyMapping REMOTE_USE;}',
'LinkedTypewriterInteractionHandler':'package dev.simulated_team.simulated.content.blocks.redstone.linked_typewriter; public class LinkedTypewriterInteractionHandler {public static int ticks;public static void tick(){ticks++;}}',
'KeyProbe':'''import com.titammods.aeronautics_curios_compat.registry.ModKeyBindings;
import com.titammods.aeronautics_curios_compat.event.client.ClientKeyInputHandler;
import dev.simulated_team.simulated.content.blocks.redstone.linked_typewriter.LinkedTypewriterInteractionHandler;
public class KeyProbe{
 public static void main(String[] args){
  for(int i=0;i<100;i++)ClientKeyInputHandler.onClientTick(null);
  if(LinkedTypewriterInteractionHandler.ticks!=0)throw new AssertionError();
  var key=ModKeyBindings.REMOTE_USE=new net.minecraft.client.KeyMapping();
  for(int i=0;i<100;i++)ClientKeyInputHandler.onClientTick(null);
  if(key.calls!=100||LinkedTypewriterInteractionHandler.ticks!=100)throw new AssertionError();
  System.out.println("PASS: 100 early ticks skipped; 100 ready ticks called key and typewriter exactly once.");
 }
}'''}
for k,s in sources.items():(stub/(k+'.java')).write_text(s)
cp=stub.as_posix()+';'+(w/'mix/transformed.jar').as_posix()+';'+(w/'classpath.txt').read_text().strip()
for tool,job in [('javac','-proc:none -d "'+stub.as_posix()+'" -cp "'+cp+'" '+' '.join('"'+(stub/(k+'.java')).as_posix()+'"' for k in sources)),('java','-cp "'+cp+'" KeyProbe')]:
 args=w/'guard.args';args.write_text(job);subprocess.run([str(j/(tool+'.exe')),'@'+str(args)],check=True)
