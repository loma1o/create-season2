package friends.nature;

import com.mojang.logging.LogUtils;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import io.netty.buffer.ByteBuf;
import io.netty.channel.*;
import java.io.*;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.zip.*;
import jdk.jfr.Recording;
import net.irisshaders.iris.api.v0.IrisApi;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.fml.loading.FMLPaths;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;

@EventBusSubscriber(value=Dist.CLIENT, modid="friends_nature_compat")
public final class ClientProbe {
    private static ClientProbe active;
    private static volatile boolean writing;
    private final FrameSeries frames = new FrameSeries();
    private final ProbeMemory memory = new ProbeMemory();
    private final StringBuilder rows = new StringBuilder(
        "elapsed_ms,frames,heap_mib,gc_count,gc_ms,entities,ships,render_chunks,shaders,width,height,gpu_free_kib,tcp_in_bytes,tcp_out_bytes,dh_limit,dh_worker_cap"+ProbeMemory.COLUMNS+"\n");
    private long start, last, sampled;
    private Recording recording;
    private Meter meter;
    private Channel channel;
    private boolean detailed;
    private static final class Meter extends ChannelDuplexHandler {
        volatile long rx,tx;
        @Override public void channelRead(ChannelHandlerContext ctx,Object msg) throws Exception {
            if(msg instanceof ByteBuf bytes) rx+=bytes.readableBytes();
            ctx.fireChannelRead(msg);
        }
        @Override public void write(ChannelHandlerContext ctx,Object msg,ChannelPromise promise) throws Exception {
            if(msg instanceof ByteBuf bytes) tx+=bytes.readableBytes();
            ctx.write(msg,promise);
        }
    }

    static boolean running(){return active!=null;}
    static boolean saving(){return writing;}
    private static void message(String text) {
        Minecraft mc=Minecraft.getInstance();
        if(mc.player!=null) mc.player.displayClientMessage(Component.literal(text),false);
    }
    static void click(boolean detailed) {
        if(writing) return;
        Minecraft mc=Minecraft.getInstance();
        mc.setScreen(null);
        if(active!=null){active.finish("manual");return;}
        if(mc.level==null || mc.getConnection()==null) return;
        ClientProbe probe=new ClientProbe();
        try {
            probe.detailed=detailed;
            if(detailed){
                probe.recording=new Recording();
                probe.recording.setMaxSize(32L<<20);
                probe.recording.enable("jdk.ExecutionSample").withPeriod(Duration.ofMillis(10));
                probe.recording.enable("jdk.NativeMethodSample").withPeriod(Duration.ofMillis(20));
                probe.recording.enable("jdk.GarbageCollection");
                probe.recording.enable("jdk.GCPhasePause");
                probe.recording.start();
            }
            var connection=mc.getConnection().getConnection();
            if(!connection.isMemoryConnection() && connection.channel()!=null){
                probe.channel=connection.channel();
                probe.meter=new Meter();
                probe.channel.pipeline().addFirst("friends_probe",probe.meter);
            }
            active=probe;
            message("Замер на 60 секунд запущен. Для досрочного сохранения нажми F8 и «Завершить».");
        } catch(RuntimeException | LinkageError failure){
            probe.detach();
            if(probe.recording!=null) probe.recording.close();
            LogUtils.getLogger().warn("Could not start client probe",failure);
            message("Замер не запустился. Проверь журнал или попробуй обычный режим.");
        }
    }
    @SubscribeEvent public static void leave(ClientPlayerNetworkEvent.LoggingOut event){
        if(active!=null) active.finish("disconnect");
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event){
        ClientProbe probe=active;
        if(probe==null)return;
        try {probe.update(Minecraft.getInstance(),System.nanoTime());}
        catch(RuntimeException | LinkageError error){
            LogUtils.getLogger().warn("Probe stopped early",error);
            probe.finish("sample_error");
        }
    }
    private void update(Minecraft mc,long now){
        if(mc.level==null){finish("left_world");return;}
        if(start==0){start=now;last=now;}
        else if(now>last && !frames.add(now-last)){finish("capacity");return;}
        last=now;
        boolean done=now-start>=60_000_000_000L;
        if(sampled==0 || now-sampled>=1_000_000_000L || done){
            sampled=now;
            long count=0,time=0;
            for(var gc:ManagementFactory.getGarbageCollectorMXBeans()){
                count+=Math.max(0,gc.getCollectionCount());
                time+=Math.max(0,gc.getCollectionTime());
            }
            var runtime=Runtime.getRuntime();
            var ships=SubLevelContainer.getContainer(mc.level);
            int free=GL.getCapabilities().GL_NVX_gpu_memory_info ? GL11.glGetInteger(0x9049) : -1;
            rows.append((now-start)/1000000).append(',').append(frames.size()).append(',')
                .append((runtime.totalMemory()-runtime.freeMemory())>>20).append(',').append(count).append(',').append(time)
                .append(',').append(mc.level.getEntityCount()).append(',').append(ships==null?0:ships.getAllSubLevels().size())
                .append(',').append(mc.options.getEffectiveRenderDistance()).append(',').append(IrisApi.getInstance().isShaderPackInUse())
                .append(',').append(mc.getWindow().getWidth()).append(',').append(mc.getWindow().getHeight())
                .append(',').append(free).append(',').append(meter==null?-1:meter.rx).append(',').append(meter==null?-1:meter.tx)
                .append(',').append(DistantBudget.limit()).append(',').append(DistantBudget.workers());
            memory.append(rows,runtime);
            rows.append('\n');
        }
        if(done)finish("complete");
    }
    private void detach(){
        if(channel!=null){
            try {if(channel.pipeline().context(meter)!=null)channel.pipeline().remove(meter);}
            catch(RuntimeException closing){LogUtils.getLogger().debug("Probe channel closed",closing);}
            channel=null;
        }
    }
    private void finish(String reason){
        active=null;
        detach();
        writing=true;
        CompletableFuture.runAsync(()->save(reason));
    }
    private static void entry(ZipOutputStream zip,String name,String text)throws IOException{
        zip.putNextEntry(new ZipEntry(name));
        zip.write(text.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }
    private void save(String reason){
        String result;
        Path tmp=null;
        try(Recording profile=recording){
            if(profile!=null)profile.stop();
            Path folder=Files.createDirectories(FMLPaths.GAMEDIR.get().resolve("friends-diagnostics"));
            String file="client-"+System.currentTimeMillis()+".zip";
            tmp=Files.createTempFile(folder,"probe-",".part");
            try(var zip=new ZipOutputStream(new BufferedOutputStream(Files.newOutputStream(tmp)))){
                entry(zip,"summary.txt",frames.summary()+"\nstop="+reason+" jfr="+detailed+
                    "\nFrame intervals include menus and shader reloads. 1% low uses mean time of slowest 1%.\n"+
                    "Heap is used Java heap. GC and TCP counts are cumulative. TCP excludes Sable UDP.\n"+
                    "Heap committed and max are different from process memory. Windows private = private commit (includes committed heap), RSS = resident working set.\n"+
                    "commit_available = additional Windows commit available to this process. ram_available = available physical memory. Unavailable counters are -1.\n"+
                    "GPU free memory is device-wide NVX. -1 means unavailable. dh_limit (runtime fraction) and dh_worker_cap are 0 when not overridden by Friends.\n");
                entry(zip,"samples.csv",rows.toString());
                entry(zip,"frames.csv",frames.csv());
                if(profile!=null){
                    zip.putNextEntry(new ZipEntry("client.jfr"));
                    try(InputStream stream=profile.getStream(null,null)){
                        if(stream==null)throw new IOException("Empty recording");
                        stream.transferTo(zip);
                    }
                    zip.closeEntry();
                }
            }
            Files.move(tmp,folder.resolve(file));
            result="Замер сохранён в friends-diagnostics/"+file;
        }catch(Exception|LinkageError failure){
            LogUtils.getLogger().warn("Cannot save diagnostic archive",failure);
            result="Не удалось записать замер. Подробности в журнале.";
            if(tmp!=null)try{Files.deleteIfExists(tmp);}catch(IOException ignored){}
        }finally{writing=false;}
        String notice=result;
        Minecraft.getInstance().execute(()->message(notice));
    }
}
