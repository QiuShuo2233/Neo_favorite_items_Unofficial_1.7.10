package mycraft.yuyears.neofavoriteitems.bootstrap;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/** BugTorch overwrites CoFH's merge method during mixin application. Filter the final loop. */
public final class LateMerge implements IClassTransformer {
    // Recognize transfer implementations by their calls, not by a list of bag mods.
    // A private two-pass merge is eligible only if both destination checks were hooked.
    // A shared, immutable Horspool table keeps unrelated classes off the ASM path.
    private static final String STACK="Lnet/minecraft/item/ItemStack;";
    private static final int[] SHIFT=new int[256];
    static {
        java.util.Arrays.fill(SHIFT,STACK.length());
        for(int i=0;i<STACK.length()-1;i++)SHIFT[STACK.charAt(i)]=STACK.length()-1-i;
    }
    private static boolean candidate(byte[] b){
        for(int i=STACK.length()-1;i<b.length;i+=SHIFT[b[i]&255]){
            if(b[i]!=';')continue;
            int j=1;
            while(j<STACK.length()&&b[i-j]==STACK.charAt(STACK.length()-1-j))j++;
            if(j==STACK.length()){
                int start=i+1-STACK.length();
                if((start>0&&b[start-1]==')') ||
                   (i+5<b.length&&b[i+1]=='I'&&b[i+2]=='I'&&b[i+3]=='Z'))return true;
            }
        }
        return false;
    }
    // Only trust a forwarding wrapper if every reachable call passes the original
    // arguments to super. Allow simple conditionals and early refusal, no writes.
    private static boolean forwards(ClassNode node,MethodNode m){
        if(!m.tryCatchBlocks.isEmpty())return false;
        boolean seen=false;
        for(AbstractInsnNode n:m.instructions.toArray()){
            int op=n.getOpcode();
            if(op<0||op==Opcodes.ALOAD||op==Opcodes.ILOAD||op==Opcodes.GETFIELD||
               op==Opcodes.GETSTATIC||op==Opcodes.ARETURN||op==Opcodes.IRETURN||
               op==Opcodes.IFNULL||op==Opcodes.IFNONNULL||
               op>=Opcodes.ACONST_NULL&&op<=Opcodes.SIPUSH||
               op>=Opcodes.IFEQ&&op<=Opcodes.GOTO)continue;
            if(op!=Opcodes.INVOKESPECIAL)return false;
            MethodInsnNode k=(MethodInsnNode)n;
            if(!k.owner.equals(node.superName)||!k.name.equals(m.name)||!k.desc.equals(m.desc))return false;
            Type[] args=Type.getArgumentTypes(m.desc);
            AbstractInsnNode a=n;
            for(int j=args.length;j>=0;j--){
                a=a.getPrevious();
                while(a instanceof LineNumberNode)a=a.getPrevious();
                if(!(a instanceof VarInsnNode)||((VarInsnNode)a).var!=j)return false;
            }
            seen=true;
        }
        return seen;
    }
    private byte[] custom(String name,byte[] bytes){
        try {
            ClassNode node=new ClassNode();
            new ClassReader(bytes).accept(node,0);
            boolean transfer=false,merge=false,click=false,shift=false,delegate=false;
            for(Object method:node.methods){
                MethodNode m=(MethodNode)method;
                if((m.access&Opcodes.ACC_STATIC)!=0)continue;
                if((m.name.equals("func_75144_a")||m.name.equals("slotClick"))&&
                    m.desc.equals("(IIILnet/minecraft/entity/player/EntityPlayer;)Lnet/minecraft/item/ItemStack;"))
                    click=forwards(node,m);
                if(m.name.equals("func_75135_a")||m.name.equals("mergeItemStack")){
                    if(m.desc.equals("(Lnet/minecraft/item/ItemStack;IIZ)Z")){
                        delegate=forwards(node,m);
                        if(!delegate&&ClickTransformer.merge(m))merge=true;
                    }
                }
                if(!(m.name.equals("func_82846_b")||m.name.equals("transferStackInSlot"))
                    ||!m.desc.equals("(Lnet/minecraft/entity/player/EntityPlayer;I)Lnet/minecraft/item/ItemStack;"))continue;
                shift=forwards(node,m);
                for(AbstractInsnNode n:m.instructions.toArray())if(n instanceof MethodInsnNode){
                    MethodInsnNode call=(MethodInsnNode)n;
                    if((call.name.equals("func_75135_a")||call.name.equals("mergeItemStack")) &&
                        call.desc.equals("(Lnet/minecraft/item/ItemStack;IIZ)Z") &&
                        (call.owner.equals(node.name)||call.owner.equals(node.superName)))transfer=true;
                }
            }
            if(!transfer&&!merge&&!click&&!shift&&!delegate)return bytes;
            int flags=Opcodes.ACC_PUBLIC|Opcodes.ACC_STATIC|Opcodes.ACC_FINAL|Opcodes.ACC_SYNTHETIC;
            if(click)node.fields.add(new FieldNode(flags,"nfi$forwardClick","Z",null,1));
            if(shift)node.fields.add(new FieldNode(flags,"nfi$forwardShift","Z",null,1));
            if(delegate)node.fields.add(new FieldNode(flags,"nfi$forwardMerge","Z",null,1));
            if(transfer)node.fields.add(new FieldNode(flags,"nfi$standardTransfer","Z",null,1));
            if(merge)node.fields.add(new FieldNode(flags,"nfi$customMerge","Z",null,1));
            ClassWriter writer=new ClassWriter(0);node.accept(writer);return writer.toByteArray();
        }catch(RuntimeException|LinkageError ex){
            System.err.println("[NFI] Cannot inspect transfer in "+name+": "+ex);return bytes;
        }
    }
    @Override public byte[] transform(String raw, String name, byte[] bytes) {
        if(bytes==null||name==null)return bytes;
        if(!"cofh.lib.util.helpers.InventoryHelper".equals(name)){
            if(name.startsWith("net.minecraft.")||!candidate(bytes))return bytes;
            return custom(name,bytes);
        }
        try {
            ClassNode node = new ClassNode();
            new ClassReader(bytes).accept(node, 0);
            for (Object field : node.fields) if (((FieldNode)field).name.equals("nfi$filtered")) return bytes;
            for (Object method : node.methods) {
                if (!ClickTransformer.merge((MethodNode)method)) continue;
                node.fields.add(new FieldNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC | Opcodes.ACC_FINAL |
                    Opcodes.ACC_SYNTHETIC, "nfi$filtered", "Z", null, Integer.valueOf(1)));
                ClassWriter writer = new ClassWriter(0);
                node.accept(writer);
                byte[] result = writer.toByteArray();
                System.out.println("[NFI] Installed final CoFH transfer filter");
                return result;
            }
        } catch (RuntimeException | LinkageError failure) {
            System.err.println("[NFI] CoFH transfer filter unavailable: " + failure);
        }
        return bytes;
    }
}
