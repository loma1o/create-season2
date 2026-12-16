import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

// Original 64x32 slime skin. Outer cube, inner cube, then two eyes and mouth.
class Rose {
 public static void main(String[] args)throws Exception{
  BufferedImage skin=new BufferedImage(64,32,BufferedImage.TYPE_INT_ARGB);
  for(int y=0;y<32;y++)for(int x=0;x<64;x++){
   int c=0;
   if(y<16 && x<32){
    int u=x%8, v=y%8;
    c= v==7 ? 0xb9ff7fab : u==0||v==0||u==7 ? 0x9ffff1fa : 0x49ffbad7;
    if((u==1&&v==1)||(u==2&&v==1)||(u==1&&v==2)) c=0xcaffffff;
   }
   if(y>=16 && y<28 && x<24)c=y>=26?0xffdc527f:y<23?0xffffa7c7:0xffff84af;
   if(y>=16 && y<20 && x>=32 && x<48)c=y==18 && x%8==2?0xfffff6fb:0xff51273d;
   if(y>=16 && y<=17 && x>=48 && x<52)c=0xff95264f;
   skin.setRGB(x,y,c);
  }
  File file=new File(args[0]);file.getParentFile().mkdirs();ImageIO.write(skin,"png",file);
 }
}
