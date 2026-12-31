import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import mycraft.yuyears.neofavoriteitems.bootstrap.LateMerge;
public class Scan {
 public static void main(String[] args)throws Exception{
  java.lang.reflect.Method probe=LateMerge.class.getDeclaredMethod("candidate",byte[].class);
  probe.setAccessible(true);int required=0,forward=0;
  LateMerge t=new LateMerge();int n=0,h=0,other=0;long ns=0;
  try(DirectoryStream<Path> mods=Files.newDirectoryStream(Paths.get("work/full/mods"),"*.jar")){
   for(Path p:mods)try(ZipFile z=new ZipFile(p.toFile())){
    Enumeration<? extends ZipEntry> it=z.entries();
    while(it.hasMoreElements()){
     ZipEntry e=it.nextElement();String name=e.getName();
     if(!name.endsWith(".class")||name.startsWith("META-INF/"))continue;
     byte[] b;try(java.io.InputStream in=z.getInputStream(e)){b=in.readAllBytes();}
     long start=System.nanoTime();
     byte[] out=t.transform(name,name,b);
     ns+=System.nanoTime()-start;n++;
     String raw=new String(b,java.nio.charset.StandardCharsets.ISO_8859_1);
     if(raw.contains("(IIILnet/minecraft/entity/player/EntityPlayer;)Lnet/minecraft/item/ItemStack;")||
        raw.contains("(Lnet/minecraft/entity/player/EntityPlayer;I)Lnet/minecraft/item/ItemStack;")||
        raw.contains("(Lnet/minecraft/item/ItemStack;IIZ)Z")){
       required++;
       if(!(Boolean)probe.invoke(null,b))throw new AssertionError(name);
     }
     if(out!=b){
       if(new String(out,java.nio.charset.StandardCharsets.ISO_8859_1).contains("nfi$forward")){System.out.println("delegate "+name);forward++;}
h++;if(!name.contains("Container")){other++;System.out.println(name);}}
    }
   }
  }
  System.out.println("Signature check PASS required="+required+" missed=0 delegates="+forward);
  System.out.println("Offline raw classes="+n+" transformed="+h+" without Container="+other+" transform ms="+ns/1000000);
 }
}
