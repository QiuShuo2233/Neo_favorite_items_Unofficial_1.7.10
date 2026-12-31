package mycraft.yuyears.neofavoriteitems.bootstrap;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import static org.objectweb.asm.Opcodes.*;

// Exact descriptors only. Leave the target and all downstream transformations intact.
public final class ClickTransformer implements IClassTransformer {
    private static final String PKG="mycraft/yuyears/neofavoriteitems/legacy/";
    private static final String CLIENT=PKG+"ClickGuard", SERVER=PKG+"ServerLocks";
    private static final String STACK="Lnet/minecraft/item/ItemStack;", TYPE="I";
    private static final String PLAYER="Lnet/minecraft/entity/player/EntityPlayer;", MP="Lnet/minecraft/entity/player/EntityPlayerMP;";
    private static final String GUI="(Lnet/minecraft/inventory/Slot;II"+TYPE+")V";
    private static final String PACKET="(Lnet/minecraft/network/play/client/";
    private static boolean match(MethodNode m,String srg,String mcp,String desc){
        return (m.name.equals(srg)||m.name.equals(mcp)) && m.desc.equals(desc);
    }
    private static final String INV="Lnet/minecraft/entity/player/InventoryPlayer;",HOOK=PKG+"InventoryHooks";
    // Forestry tops off the player's stacks during EntityItemPickupEvent,
    // before vanilla asks InventoryPlayer for a destination. Restrict the
    // view to this one scan. Its later backpack pass must see the real items.
    private static boolean forestry(MethodNode m){
        if((m.access&ACC_STATIC)==0||!m.name.equals("topOffPlayerInventory")
            ||!m.desc.equals("("+PLAYER+STACK+")V"))return false;
        MethodInsnNode read=null;
        for(AbstractInsnNode n:m.instructions.toArray())if(n instanceof MethodInsnNode){
            MethodInsnNode k=(MethodInsnNode)n;
            if(k.getOpcode()==INVOKEVIRTUAL&&k.owner.equals("net/minecraft/entity/player/InventoryPlayer")
                &&(k.name.equals("func_70301_a")||k.name.equals("getStackInSlot"))&&k.desc.equals("(I)"+STACK)){
                if(read!=null)return false;
                read=k;
            }
        }
        if(read==null)return false;
        m.instructions.set(read,new MethodInsnNode(INVOKESTATIC,HOOK,"topOffCandidate","("+INV+"I)"+STACK,false));
        return true;
    }
    private static final String OP=PKG+"InventoryOperation";
    private static boolean inventory(MethodNode m) {
        if(match(m,"func_70298_a","decrStackSize","(II)"+STACK)||
           match(m,"func_70304_b","getStackInSlotOnClosing","(I)"+STACK))
            return add(m,OP,"denyRawTake","("+INV+"I)Z",0,true);
        if(match(m,"func_94041_b","isItemValidForSlot","(I"+STACK+")Z")){
            InsnList pre=new InsnList();
            pre.add(new VarInsnNode(ALOAD,0));pre.add(new VarInsnNode(ILOAD,1));pre.add(new VarInsnNode(ALOAD,2));
            pre.add(new MethodInsnNode(INVOKESTATIC,OP,"denyPut","("+INVENTORY+"I"+STACK+")Z",false));
            return reject(m,pre,IRETURN);
        }
        if (match(m,"func_70436_m","dropAllItems","()V")) {
            int count = 0;
            for (AbstractInsnNode node : m.instructions.toArray()) {
                if (node.getOpcode() != AALOAD || node.getNext().getOpcode() != IFNULL) continue;
                InsnList check = new InsnList();
                check.add(new VarInsnNode(ALOAD,0));
                check.add(new MethodInsnNode(INVOKESTATIC,PKG+"DeathGuard","droppable","("+STACK+INV+")"+STACK,false));
                m.instructions.insert(node,check);
                count++;
            }
            m.maxStack++;
            return count > 0;
        }
        // A later Backhand mixin can return a held slot before vanilla's first instruction.
        // Filter the value observed by the caller, including those early returns.
        if (!match(m,"func_70452_e","storePartialItemStack","("+STACK+")I")
            && !match(m,"func_70441_a","addItemStackToInventory","("+STACK+")Z")) return false;
        int arg = 1;
        int count = 0;
        for(AbstractInsnNode n:m.instructions.toArray())if(n instanceof MethodInsnNode){
            MethodInsnNode call=(MethodInsnNode)n;
            boolean empty=call.name.equals("func_70447_i")||call.name.equals("getFirstEmptyStack");
            if(!empty && !call.name.equals("func_70432_d") && !call.name.equals("storeItemStack"))continue;
            if(!call.owner.equals("net/minecraft/entity/player/InventoryPlayer")||!call.desc.endsWith(")I"))continue;
            InsnList code=new InsnList();
            code.add(new VarInsnNode(ALOAD,0));code.add(new VarInsnNode(ALOAD,arg));code.add(new InsnNode(empty?ICONST_1:ICONST_0));
            code.add(new MethodInsnNode(INVOKESTATIC,HOOK,"choose","(I"+INV+STACK+"Z)I",false));
            m.instructions.insert(n,code);count++;
        }
        m.maxStack+=3;return count>0;
    }
    // The two passes of mergeItemStack share the existing loop continuation labels.
    private static boolean collect(MethodNode m){
        if(!match(m,"func_75144_a","slotClick","(II"+TYPE+PLAYER+")"+STACK))return false;
        for(AbstractInsnNode n:m.instructions.toArray())if(n instanceof MethodInsnNode){
            MethodInsnNode k=(MethodInsnNode)n;
            if((k.name.equals("func_94530_a")||k.name.equals("canMergeSlot"))&&k.desc.equals("("+STACK+"Lnet/minecraft/inventory/Slot;)Z")){
                m.instructions.insertBefore(n,new VarInsnNode(ALOAD,4));
                m.instructions.set(n,new MethodInsnNode(INVOKESTATIC,HOOK,"collect","(Lnet/minecraft/inventory/Container;"+STACK+"Lnet/minecraft/inventory/Slot;"+PLAYER+")Z",false));
                m.maxStack++;return true;
            }
        }
        return false;
    }
    static boolean merge(MethodNode m){
        boolean helper = m.name.equals("mergeItemStack") && m.desc.equals("(Ljava/util/List;"+STACK+"IIZZ)Z");
        if (!helper && !match(m,"func_75135_a","mergeItemStack","("+STACK+"IIZ)Z")) return false;
        // CoFH replaces the entire method with a call to its own two-pass merge.
        // The helper receives the incoming stack in local 1, just like vanilla.
        if (!helper) {
            for (AbstractInsnNode node : m.instructions.toArray()) {
                if (!(node instanceof MethodInsnNode)) continue;
                MethodInsnNode call = (MethodInsnNode)node;
                if (call.owner.equals("cofh/lib/util/helpers/InventoryHelper") && call.name.equals("mergeItemStack")
                        && call.desc.equals("(Ljava/util/List;"+STACK+"IIZZ)Z")) return false;
            }
        }
        java.util.List<JumpInsnNode> branches = new java.util.ArrayList<>();
        for (AbstractInsnNode node : m.instructions.toArray()) {
            if (!(node instanceof MethodInsnNode)) continue;
            MethodInsnNode call = (MethodInsnNode)node;
            if (!call.name.equals("func_75211_c") && !call.name.equals("getStack")) continue;
            AbstractInsnNode check = node.getNext();
            while (check != null && !(check instanceof JumpInsnNode) && !(check instanceof MethodInsnNode)) {
                check = check.getNext();
            }
            if (check instanceof JumpInsnNode && check.getOpcode() == (branches.isEmpty() ? IFNULL : IFNONNULL)) {
                branches.add((JumpInsnNode)check);
            }
        }
        if (branches.size() != 2) {
            if(helper)System.err.println("[NFI] Unknown CoFH merge loop; using conservative transfer checks.");
            return false;
        }
        for (JumpInsnNode branch : branches) {
            AbstractInsnNode getter = branch.getPrevious();
            while (!(getter instanceof MethodInsnNode)) getter = getter.getPrevious();
            AbstractInsnNode load = getter.getPrevious();
            while (load.getOpcode() < 0) load = load.getPrevious();
            if (load.getOpcode() != ALOAD) throw new IllegalStateException("Unexpected merge slot source");
            InsnList guard = new InsnList();
            guard.add(new VarInsnNode(ALOAD, ((VarInsnNode)load).var));
            guard.add(new VarInsnNode(ALOAD, 1));
            guard.add(new MethodInsnNode(INVOKESTATIC,HOOK,"skip","(Lnet/minecraft/inventory/Slot;"+STACK+")Z",false));
            guard.add(new JumpInsnNode(IFNE, branch.label));
            m.instructions.insert(branch,guard);
        }
        m.maxStack += 2;
        return true;
    }
    private static boolean shortcut(MethodNode m){
        if(!m.desc.startsWith("("+PLAYER+"Lnet/minecraft/inventory/Container;"))return false;
        if(m.name.equals("moveItemStack") && m.desc.startsWith("("+PLAYER+"Lnet/minecraft/inventory/Container;Lcom/cleanroommc/bogosorter/mixins/early/minecraft/SlotAccessor;"))
            return add(m,HOOK,"blocked","("+PLAYER+"Lnet/minecraft/inventory/Container;Ljava/lang/Object;)Z",0,false);
        if(!(m.name.equals("withoutPinned")||m.name.equals("moveAllItems")||m.name.equals("dropItems")))return false;
        // Filter the actual candidates (including fallback groups), after Bogo has
        // handled nullable lists and resolved whether the click refers to a source.
        boolean applied=false;
        for(AbstractInsnNode n:m.instructions.toArray())if(n instanceof MethodInsnNode){
            MethodInsnNode k=(MethodInsnNode)n;
            if(!k.name.equals("isPinned") || !k.owner.endsWith("/PinnedSlots") || !k.desc.endsWith("SlotAccessor;[I)Z"))continue;
            AbstractInsnNode mask=n.getPrevious(),slot=mask.getPrevious();
            if(mask.getOpcode()!=ALOAD||slot.getOpcode()!=ALOAD)continue;
            InsnList guard=new InsnList();
            guard.add(new VarInsnNode(ALOAD,0));guard.add(new VarInsnNode(ALOAD,1));
            guard.add(new VarInsnNode(ALOAD,((VarInsnNode)slot).var));
            guard.add(new MethodInsnNode(INVOKESTATIC,HOOK,"blocked","("+PLAYER+"Lnet/minecraft/inventory/Container;Ljava/lang/Object;)Z",false));
            guard.add(new InsnNode(IOR));m.instructions.insert(n,guard);applied=true;
        }
        m.maxStack+=3;
        if(m.name.equals("moveAllItems") && m.desc.equals("("+PLAYER+"Lnet/minecraft/inventory/Container;Lcom/cleanroommc/bogosorter/mixins/early/minecraft/SlotAccessor;Z)V"))
            return add(m,SERVER,"aeShortcut","("+PLAYER+"Lnet/minecraft/inventory/Container;Ljava/lang/Object;Z)Z",0,false);
        return applied;
    }
    private static boolean modular(MethodNode m){
        if(!m.name.equals("transferItem")||!m.desc.endsWith(";"+STACK+")"+STACK))return false;
        int count=0;
        for(AbstractInsnNode node:m.instructions.toArray()){
            if(!(node instanceof MethodInsnNode && ((MethodInsnNode)node).name.equals("getShiftClickSlots")
                    && ((MethodInsnNode)node).desc.equals("()Ljava/util/List;")) &&
               !(node instanceof FieldInsnNode && node.getOpcode()==GETFIELD &&
                    ((FieldInsnNode)node).name.equals("sortedShiftClickSlots")))continue;
            InsnList code=new InsnList();
            code.add(new VarInsnNode(ALOAD,2));
            code.add(new MethodInsnNode(INVOKESTATIC,HOOK,"destinations","(Ljava/util/List;"+STACK+")Ljava/util/List;",false));
            m.instructions.insert(node,code);count++;
        }
        m.maxStack++;
        return count>0;
    }
    private static boolean widget(MethodNode m){
        if(!m.name.equals("draw"))return false;
        for(AbstractInsnNode node:m.instructions.toArray())if(node instanceof MethodInsnNode){
            MethodInsnNode k=(MethodInsnNode)node;
            if(!k.name.equals("drawOverlay")||!k.desc.equals("()V"))continue;
            InsnList code=new InsnList();
            code.add(new VarInsnNode(ALOAD,0));
            code.add(new MethodInsnNode(INVOKEVIRTUAL,k.owner,"getSlot","()Lcom/cleanroommc/modularui/widgets/slot/ModularSlot;",false));
            code.add(new MethodInsnNode(INVOKESTATIC,PKG+"Nfi","widget","(Lnet/minecraft/inventory/Slot;)V",false));
            m.instructions.insert(node,code);m.maxStack++;return true;
        }
        return false;
    }
    private static boolean bogo(MethodNode m,String target){
        if(m.name.equals("getSortableSlots")&&m.desc.endsWith(")Ljava/util/List;")){
            for(AbstractInsnNode n:m.instructions.toArray())if(n.getOpcode()==ARETURN)
                m.instructions.insertBefore(n,new MethodInsnNode(INVOKESTATIC,HOOK,"sortable","(Ljava/util/List;)Ljava/util/List;",false));
            return true;
        }
        if(!m.name.equals("handleRefill")||!m.desc.equals("()Z"))return false;
        InsnList code=new InsnList();
        String[] names={"inventory","hotbarIndex","slots"},types={INV,"I","Lit/unimi/dsi/fastutil/ints/IntList;"};
        for(int i=0;i<3;i++){
            code.add(new VarInsnNode(ALOAD,0));code.add(new FieldInsnNode(GETFIELD,target.replace('.','/'),names[i],types[i]));
        }
        code.add(new MethodInsnNode(INVOKESTATIC,HOOK,"refill","("+INV+"ILjava/util/List;)Z",false));
        LabelNode pass=new LabelNode();code.add(new JumpInsnNode(IFEQ,pass));code.add(new InsnNode(ICONST_0));code.add(new InsnNode(IRETURN));
        code.add(pass);code.add(new FrameNode(F_SAME,0,null,0,null));m.instructions.insert(code);m.maxStack=Math.max(3,m.maxStack);return true;
    }
    private static boolean access(MethodNode m,String hook,String args,int result,int n){
        InsnList pre=new InsnList();
        for(Type arg:Type.getArgumentTypes(args))pre.add(new VarInsnNode(arg.getOpcode(ILOAD),n++));
        pre.add(new MethodInsnNode(INVOKESTATIC,PKG+"UseGuard",hook,args,false));
        LabelNode pass=new LabelNode();pre.add(new JumpInsnNode(IFEQ,pass));
        if (result == DRETURN) pre.add(new InsnNode(DCONST_0));
        if (result == IRETURN) pre.add(new InsnNode(ICONST_0));
        if (result == ARETURN) pre.add(new InsnNode(ACONST_NULL));
        pre.add(new InsnNode(result));pre.add(pass);pre.add(new FrameNode(F_SAME,0,null,0,null));
        m.instructions.insert(pre);m.maxStack=Math.max(m.maxStack,n);return true;
    }
    private static boolean input(MethodNode method) {
        if (!match(method,"func_146269_k","handleInput","()V")) return false;
        int count = 0;
        for (AbstractInsnNode node : method.instructions.toArray()) {
            if (!(node instanceof MethodInsnNode)) continue;
            MethodInsnNode call = (MethodInsnNode) node;
            boolean mouse = call.name.equals("func_146274_d") || call.name.equals("handleMouseInput");
            if (!mouse && !call.name.equals("func_146282_l") && !call.name.equals("handleKeyboardInput")) continue;
            if (!call.desc.equals("()V")) continue;
            // Preserve the original INVOKEVIRTUAL for ModularUI's pre/post events.
            // BogoSorter restores canTakeStack from those events on every ordinary click.
            AbstractInsnNode receiver = node.getPrevious(), next = node.getNext();
            while (receiver != null && receiver.getOpcode() < 0) receiver = receiver.getPrevious();
            while (next != null && next.getOpcode() < 0) next = next.getNext();
            if (call.getOpcode() != INVOKEVIRTUAL || !(receiver instanceof VarInsnNode)
                    || receiver.getOpcode() != ALOAD || ((VarInsnNode)receiver).var != 0
                    || !(next instanceof JumpInsnNode) || next.getOpcode() != GOTO) continue;
            InsnList gate = new InsnList();
            gate.add(new VarInsnNode(ALOAD, 0));
            gate.add(new InsnNode(mouse ? ICONST_1 : ICONST_0));
            gate.add(new MethodInsnNode(INVOKESTATIC,PKG+"Nfi","input","(Lnet/minecraft/client/gui/GuiScreen;Z)Z",false));
            gate.add(new JumpInsnNode(IFNE, ((JumpInsnNode)next).label));
            method.instructions.insertBefore(receiver,gate);
            method.maxStack = Math.max(method.maxStack,2);
            count++;
        }
        return count != 0;
    }

    private static boolean draw(MethodNode method) {
        if (!match(method,"func_73863_a","drawScreen","(IIF)V")) return false;
        for (AbstractInsnNode node : method.instructions.toArray()) {
            if (!(node instanceof MethodInsnNode)) continue;
            MethodInsnNode call=(MethodInsnNode)node;
            if (!call.name.equals("func_146979_b") && !call.name.equals("drawGuiContainerForegroundLayer")) continue;
            InsnList draw = new InsnList();
            draw.add(new VarInsnNode(ALOAD,0));
            draw.add(new MethodInsnNode(INVOKESTATIC,PKG+"Nfi","foreground",
                "(Lnet/minecraft/client/gui/inventory/GuiContainer;)V",false));
            method.instructions.insert(node,draw);
            method.maxStack++;
            return true;
        }
        return false;
    }

    private static void scopeClick(MethodNode m){
        for(AbstractInsnNode n:m.instructions.toArray())if(n instanceof MethodInsnNode){
            MethodInsnNode k=(MethodInsnNode)n;
            if(k.getOpcode()!=INVOKEVIRTUAL||!k.owner.equals("net/minecraft/inventory/Container")||
                !(k.name.equals("func_75144_a")||k.name.equals("slotClick"))||
                !k.desc.equals("(III"+PLAYER+")"+STACK))continue;
            m.instructions.set(k,new MethodInsnNode(INVOKESTATIC,PKG+"InventoryOperation","click",
                "(Lnet/minecraft/inventory/Container;III"+PLAYER+")"+STACK,false));
        }
    }
    private static final String AE_VIEW="appeng/util/inv/AdaptorPlayerInventory", INVENTORY="Lnet/minecraft/inventory/IInventory;";
    private static boolean aeView(MethodNode m){
        boolean ctor=m.name.equals("<init>")&&m.desc.equals("("+INVENTORY+"Z)V");
        if(!ctor&&!match(m,"func_94041_b","isItemValidForSlot","(I"+STACK+")Z"))return false;
        for(AbstractInsnNode n:m.instructions.toArray())if(n.getOpcode()==(ctor?RETURN:IRETURN)){
            InsnList code=new InsnList();
            for(int i=0;i<2;i++){
                code.add(new VarInsnNode(ALOAD,0));
                if(ctor)code.add(new VarInsnNode(i==0?ALOAD:ILOAD,i+1));
                code.add(new FieldInsnNode(ctor?PUTFIELD:GETFIELD,AE_VIEW,i==0?"nfi$owner":"nfi$mainFirst",i==0?INVENTORY:"Z"));
            }
            if(!ctor){
                code.add(new VarInsnNode(ILOAD,1));code.add(new VarInsnNode(ALOAD,2));
                code.add(new MethodInsnNode(INVOKESTATIC,PKG+"InventoryOperation","aeValid","(Z"+INVENTORY+"ZI"+STACK+")Z",false));
            }
            m.instructions.insertBefore(n,code);
        }
        m.maxStack=Math.max(5,m.maxStack);
        return true;
    }
    private static InsnList hotbarArgs(String target){
        InsnList args=new InsnList();
        args.add(new VarInsnNode(ALOAD,1));
        for(String field:new String[]{"hotbarIndex","swapIndex"}){
            args.add(new VarInsnNode(ALOAD,0));
            args.add(new FieldInsnNode(GETFIELD,target.replace('.','/'),field,"I"));
        }
        return args;
    }
    private static boolean hotbar(MethodNode m,String target){
        String args="(Lnet/minecraft/network/NetHandlerPlayServer;";
        if(!m.name.equals("executeServer")||!m.desc.equals(args+")Lcom/cleanroommc/bogosorter/common/network/IPacket;"))return false;
        int writes=0;
        for(AbstractInsnNode n:m.instructions.toArray())if(n.getOpcode()==AASTORE&&++writes==2){
            InsnList after=hotbarArgs(target);
            after.add(new MethodInsnNode(INVOKESTATIC,PKG+"FavoriteMove","bogo",args+"II)V",false));
            m.instructions.insert(n,after);
        }
        if(writes!=2)return false;
        InsnList pre=hotbarArgs(target);
        pre.add(new MethodInsnNode(INVOKESTATIC,SERVER,"blockHotbar",args+"II)Z",false));
        LabelNode pass=new LabelNode();
        pre.add(new JumpInsnNode(IFEQ,pass));pre.add(new InsnNode(ACONST_NULL));pre.add(new InsnNode(ARETURN));
        pre.add(pass);pre.add(new FrameNode(F_SAME,0,null,0,null));
        m.instructions.insert(pre);m.maxStack=Math.max(3,m.maxStack);
        return true;
    }
    // Return the entire remainder on failed insertion, null on denied extraction.
    private static boolean reject(MethodNode m,InsnList code,int result){
        LabelNode pass=new LabelNode();code.add(new JumpInsnNode(IFEQ,pass));
        if(result==IRETURN)code.add(new InsnNode(ICONST_0));
        if(result==ARETURN)code.add(new InsnNode(ACONST_NULL));
        if(result==ALOAD)code.add(new VarInsnNode(ALOAD,2));
        code.add(new InsnNode(result==ALOAD?ARETURN:result));code.add(pass);
        code.add(new FrameNode(F_SAME,0,null,0,null));
        m.instructions.insert(code);m.maxStack=Math.max(3,m.maxStack);return true;
    }
    private static boolean wrapper(MethodNode m,String target){
        boolean put=m.name.equals("insertItem")&&m.desc.equals("(I"+STACK+"Z)"+STACK);
        boolean take=m.name.equals("extractItem")&&m.desc.equals("(IIZ)"+STACK);
        boolean write=m.name.equals("setStackInSlot")&&m.desc.equals("(I"+STACK+")V");
        if(!put&&!take&&!write)return false;
        InsnList code=new InsnList();
        code.add(new VarInsnNode(ALOAD,0));
        code.add(new MethodInsnNode(INVOKEVIRTUAL,target.replace('.','/'),"getInv","()"+INVENTORY,false));
        code.add(new VarInsnNode(ILOAD,1));
        if(!take)code.add(new VarInsnNode(ALOAD,2));
        code.add(new MethodInsnNode(INVOKESTATIC,OP,take?"denyTake":put?"denyPut":"denyWrite",
            "("+INVENTORY+"I"+(take?"":STACK)+")Z",false));
        return reject(m,code,take?ARETURN:put?ALOAD:RETURN);
    }
    private static void exposeAEFields(ClassNode c){
        c.interfaces.add(OP+"$View");
        for(int i=0;i<2;i++){
            String desc=i==0?INVENTORY:"Z";
            MethodNode getter=new MethodNode(ACC_PUBLIC|ACC_SYNTHETIC,i==0?"nfiOwner":"nfiMainFirst","()"+desc,null,null);
            getter.instructions.add(new VarInsnNode(ALOAD,0));
            getter.instructions.add(new FieldInsnNode(GETFIELD,AE_VIEW,i==0?"nfi$owner":"nfi$mainFirst",desc));
            getter.instructions.add(new InsnNode(i==0?ARETURN:IRETURN));
            getter.maxLocals=getter.maxStack=1;c.methods.add(getter);
        }
    }
    private static boolean apply(MethodNode m,String target){
        switch(target){
        case "binnie.core.craftgui.minecraft.control.ControlSlot":
            if(!m.name.equals("onRenderOverlay")||!m.desc.equals("()V"))return false;
            for(AbstractInsnNode i:m.instructions.toArray())if(i.getOpcode()==RETURN){
                InsnList code=new InsnList();
                code.add(new VarInsnNode(ALOAD,0));
                code.add(new FieldInsnNode(GETFIELD,target.replace('.','/'),"slot","Lnet/minecraft/inventory/Slot;"));
                code.add(new MethodInsnNode(INVOKESTATIC,PKG+"Nfi","widget","(Lnet/minecraft/inventory/Slot;)V",false));
                m.instructions.insertBefore(i,code);
            }
            m.maxStack=Math.max(1,m.maxStack);return true;
        case "net.minecraft.item.ItemArmor":{
            if(!match(m,"func_77659_a","onItemRightClick","("+STACK+"Lnet/minecraft/world/World;"+PLAYER+")"+STACK))return false;
            InsnList code=new InsnList();LabelNode pass=new LabelNode();
            code.add(new VarInsnNode(ALOAD,1));code.add(new VarInsnNode(ALOAD,3));
            code.add(new MethodInsnNode(INVOKESTATIC,PKG+"UseGuard","blockedArmor","("+STACK+PLAYER+")Z",false));
            code.add(new JumpInsnNode(IFEQ,pass));code.add(new VarInsnNode(ALOAD,1));code.add(new InsnNode(ARETURN));
            code.add(pass);code.add(new FrameNode(F_SAME,0,null,0,null));m.instructions.insert(code);
            m.maxStack=Math.max(2,m.maxStack);return true;
        }
        case "codechicken.nei.NEISPH":
            if(!m.name.equals("setInventorySlot")||!m.desc.equals("("+MP+"Lcodechicken/lib/packet/PacketCustom;)V"))return false;
            for(AbstractInsnNode i:m.instructions.toArray())if(i instanceof MethodInsnNode){
                MethodInsnNode read=(MethodInsnNode)i;
                if(!read.name.equals("readShort")||!(i.getNext() instanceof VarInsnNode)||i.getNext().getOpcode()!=ISTORE||((VarInsnNode)i.getNext()).var!=4)continue;
                InsnList guard=new InsnList();LabelNode ok=new LabelNode();
                guard.add(new VarInsnNode(ALOAD,1));guard.add(new VarInsnNode(ILOAD,4));guard.add(new VarInsnNode(ILOAD,3));
                guard.add(new MethodInsnNode(INVOKESTATIC,SERVER,"invalidNEI","("+MP+"IZ)Z",false));
                guard.add(new JumpInsnNode(IFEQ,ok));guard.add(new InsnNode(RETURN));guard.add(ok);
                guard.add(new FrameNode(F_APPEND,2,new Object[]{INTEGER,INTEGER},0,null));
                m.instructions.insert(i.getNext(),guard);m.maxStack=Math.max(3,m.maxStack);return true;
            }
            return false;
        case "appeng.core.sync.packets.PacketNEIRecipe":
        case "net.p455w0rd.wirelesscraftingterminal.core.sync.packets.PacketNEIRecipe":
            if(!m.name.equals("extractItemFromPlayerInventory"))return false;
            for(AbstractInsnNode node:m.instructions.toArray())if(node instanceof MethodInsnNode){
                MethodInsnNode call=(MethodInsnNode)node;
                if(call.owner.equals("appeng/util/InventoryAdaptor")&&call.name.equals("getAdaptor")&&call.desc.endsWith(")Lappeng/util/InventoryAdaptor;")){
                    InsnList mark=new InsnList();
                    mark.add(new InsnNode(DUP));
                    mark.add(new MethodInsnNode(INVOKESTATIC,OP,"recipeView","(Ljava/lang/Object;)V",false));
                    m.instructions.insert(call,mark);m.maxStack++;return true;
                }
            }
            return false;
        case "codechicken.nei.recipe.DefaultOverlayHandler":
            if(!m.name.equals("moveIngredients"))return false;
            for(AbstractInsnNode node:m.instructions.toArray())if(node instanceof MethodInsnNode){
                MethodInsnNode call=(MethodInsnNode)node;
                if(call.owner.equals("net/minecraft/inventory/Slot")&&call.name.equals("func_82869_a")&&call.desc.equals("("+PLAYER+")Z")){
                    m.instructions.set(call,new MethodInsnNode(INVOKESTATIC,OP,"recipeSource","(Lnet/minecraft/inventory/Slot;"+PLAYER+")Z",false));
                    return true;
                }
            }
            return false;
        case "appeng.util.inv.AdaptorPlayerInventory":return aeView(m);
        case "appeng.util.inv.AdaptorIInventory":{
            if(m.name.equals("removeItems")||m.name.equals("removeSimilarItems")){
                boolean changed=false;
                for(AbstractInsnNode node:m.instructions.toArray())if(node instanceof MethodInsnNode){
                    MethodInsnNode call=(MethodInsnNode)node;
                    if(!call.owner.equals("net/minecraft/inventory/IInventory")||
                        !(call.name.equals("func_70298_a")||call.name.equals("decrStackSize"))||!call.desc.equals("(II)"+STACK))continue;
                    m.instructions.insertBefore(call,new VarInsnNode(ALOAD,0));
                    m.instructions.set(call,new MethodInsnNode(INVOKESTATIC,OP,"aeRemove","("+INVENTORY+"IILjava/lang/Object;)"+STACK,false));
                    changed=true;
                }
                if(changed)m.maxStack++;
                return changed;
            }
            if(!m.name.equals("canRemoveStackFromSlot")||!m.desc.equals("(I"+STACK+")Z"))return false;
            InsnList code=new InsnList();
            code.add(new VarInsnNode(ALOAD,0));
            code.add(new FieldInsnNode(GETFIELD,target.replace('.','/'),"i",INVENTORY));
            code.add(new VarInsnNode(ILOAD,1));
            code.add(new VarInsnNode(ALOAD,0));
            code.add(new MethodInsnNode(INVOKESTATIC,OP,"aeTake","("+INVENTORY+"ILjava/lang/Object;)Z",false));
            m.maxStack=Math.max(m.maxStack,3);
            return reject(m,code,IRETURN);
        }
        case "com.cleanroommc.modularui.utils.item.InvWrapper":
        case "com.gtnewhorizons.modularui.api.forge.InvWrapper":return wrapper(m,target);
        case "com.cleanroommc.bogosorter.BogoSortAPI":{
            String prefix="(Lnet/minecraft/inventory/Container;Ljava/util/List;"+STACK;
            if(!m.name.equals("insert")||(m.access&ACC_STATIC)==0||
                !(m.desc.equals(prefix+")"+STACK)||m.desc.equals(prefix+"Z)"+STACK)))return false;
            InsnList filter=new InsnList();
            filter.add(new VarInsnNode(ALOAD,1));filter.add(new VarInsnNode(ALOAD,2));
            filter.add(new MethodInsnNode(INVOKESTATIC,HOOK,"insertTargets","(Ljava/util/List;"+STACK+")Ljava/util/List;",false));
            filter.add(new VarInsnNode(ASTORE,1));m.instructions.insert(filter);m.maxStack=Math.max(2,m.maxStack);
            return true;
        }
        case "com.cleanroommc.bogosorter.common.network.CHotbarSwap":return hotbar(m,target);
        case "yalter.mousetweaks.Runtime":
            return m.name.equals("onUpdateInGui")&&m.desc.equals("(Lnet/minecraft/client/gui/GuiScreen;)V")&&
                add(m,CLIENT,"capturingMouse","()Z",0,false);
        case "com.cleanroommc.modularui.screen.ModularContainer":
        case "com.gtnewhorizons.modularui.common.internal.wrapper.ModularUIContainer":return modular(m);
        case "com.cleanroommc.modularui.widgets.slot.ItemSlot":return widget(m);
        case "net.minecraft.client.renderer.entity.RenderItem":{
            String render="(Lnet/minecraft/client/gui/FontRenderer;Lnet/minecraft/client/renderer/texture/TextureManager;"+STACK+"II)V";
            if(!match(m,"func_82406_b","renderItemAndEffectIntoGUI",render)&&
               !match(m,"func_77015_a","renderItemIntoGUI",render))return false;
            InsnList observe=new InsnList();
            observe.add(new VarInsnNode(ALOAD,3));observe.add(new VarInsnNode(ILOAD,4));observe.add(new VarInsnNode(ILOAD,5));
            observe.add(new MethodInsnNode(INVOKESTATIC,PKG+"HudPositions","observe","("+STACK+"II)V",false));
            m.instructions.insert(observe);m.maxStack=Math.max(3,m.maxStack);return true;
        }
        case "net.minecraft.client.gui.GuiScreen": return input(m);
        case "net.minecraft.client.gui.inventory.GuiContainer":
            if (draw(m)) return true;
        case "net.minecraft.client.gui.inventory.GuiContainerCreative":
            if (match(m,"func_146984_a","handleMouseClick",GUI))
                return add(m,CLIENT,"gui","(Lnet/minecraft/client/gui/inventory/GuiContainer;"+GUI.substring(1,GUI.length()-1)+"Z",0,false);
            return false;
        case "xonin.backhand.CommonProxy":
            return match(m,"swapOffhand","swapOffhand","("+MP+"Lcom/gtnewhorizon/gtnhlib/keybind/SyncedKeybind;Z)V")
                && add(m,SERVER,"swapOffhand","("+MP+")Z",0,false);
        case "forestry.storage.PickupHandlerStorage":return forestry(m);
        case "net.minecraft.tileentity.TileEntityHopper":
            return match(m,"func_145890_b","canExtractItemFromSlot","(Lnet/minecraft/inventory/IInventory;"+STACK+"II)Z") &&
                access(m,"extract","(Lnet/minecraft/inventory/IInventory;"+STACK+"I)Z",IRETURN,0);
        case "net.minecraft.entity.player.InventoryPlayer":return inventory(m);

        case "net.minecraft.inventory.Container":return merge(m)||collect(m);
        case "com.cleanroommc.bogosorter.ShortcutHandler":return shortcut(m);
        case "com.cleanroommc.bogosorter.common.network.NetworkHandler":
            return m.name.equals("sendToServer")&&m.desc.equals("(Lcom/cleanroommc/bogosorter/common/network/IPacket;)V")&&add(m,CLIENT,"bogoPacket","(Ljava/lang/Object;)Z",0,false);
        case "com.cleanroommc.bogosorter.common.refill.RefillHandler":return bogo(m,target);
        case "com.cleanroommc.bogosorter.common.sort.SortHandler":return bogo(m,target);

        case "net.minecraft.client.multiplayer.PlayerControllerMP":
            if(match(m,"func_78753_a","windowClick","(IIII"+PLAYER+")"+STACK))scopeClick(m);
            if(match(m,"func_78753_a","windowClick","(III"+TYPE+PLAYER+")"+STACK))
                return add(m,CLIENT,"window","(III"+TYPE+PLAYER+")Z",1,true);
            if(match(m,"func_78761_a","sendSlotPacket","("+STACK+"I)V"))
                return add(m,CLIENT,"creative","("+STACK+"I)Z",1,false);
            break;
        case "net.minecraft.network.NetHandlerPlayServer":
            if(match(m,"func_147351_a","processClickWindow",PACKET+"C0EPacketClickWindow;)V"))scopeClick(m);
            if(match(m,"func_147351_a","processClickWindow",PACKET+"C0EPacketClickWindow;)V") ||
               match(m,"func_147344_a","processCreativeInventoryAction",PACKET+"C10PacketCreativeInventoryAction;)V") ||
               match(m,"func_147345_a","processPlayerDigging",PACKET+"C07PacketPlayerDigging;)V"))
                return add(m,SERVER,"packet","(Lnet/minecraft/network/NetHandlerPlayServer;Ljava/lang/Object;)Z",0,false);
            break;
        case "appeng.container.AEBaseContainer":
            if(match(m,"func_82846_b","transferStackInSlot","("+PLAYER+"I)"+STACK)){
                for(AbstractInsnNode i:m.instructions.toArray())if(i instanceof MethodInsnNode){
                    MethodInsnNode call=(MethodInsnNode)i;
                    if(call.name.equals("getValidDestinationSlots")&&call.desc.equals("(Z"+STACK+")Ljava/util/List;")){
                        // Preserve the actual input, independent of compiler local numbering.
                        m.instructions.insertBefore(i,new InsnNode(DUP));
                        m.instructions.insertBefore(i,new VarInsnNode(ASTORE,m.maxLocals));
                        InsnList after=new InsnList();
                        after.add(new VarInsnNode(ALOAD,m.maxLocals++));
                        after.add(new MethodInsnNode(INVOKESTATIC,HOOK,"destinations","(Ljava/util/List;"+STACK+")Ljava/util/List;",false));
                        m.instructions.insert(i,after);m.maxStack++;return true;
                    }
                }
            }
            if(match(m,"doAction","doAction","("+MP+"Lappeng/helpers/InventoryAction;IJ)V"))
                return add(m,SERVER,"ae","(Lnet/minecraft/inventory/Container;"+MP+"Ljava/lang/Object;I)Z",0,false);
            break;
        default:
            if(match(m,"func_146984_a","handleMouseClick",GUI))
                return add(m,CLIENT,"gui","(Lnet/minecraft/client/gui/inventory/GuiContainer;"+GUI.substring(1,GUI.length()-1)+"Z",0,false);
        }
        return false;
    }
    private static boolean add(MethodNode m,String owner,String hook,String desc,int local,boolean returnsStack){
        for(AbstractInsnNode i=m.instructions.getFirst();i!=null;i=i.getNext())
            if(i instanceof MethodInsnNode && owner.equals(((MethodInsnNode)i).owner)&&hook.equals(((MethodInsnNode)i).name))return false;
        InsnList code=new InsnList();
        for(Type arg:Type.getArgumentTypes(desc))code.add(new VarInsnNode(arg.getOpcode(ILOAD),local++));
        code.add(new MethodInsnNode(INVOKESTATIC,owner,hook,desc,false));
        LabelNode pass=new LabelNode();
        code.add(new JumpInsnNode(IFEQ,pass));
        if(returnsStack)code.add(new InsnNode(ACONST_NULL));
        code.add(new InsnNode(returnsStack?ARETURN:RETURN));
        code.add(pass);
        code.add(new FrameNode(F_SAME,0,null,0,null));
        m.instructions.insert(code);
        m.maxStack=Math.max(m.maxStack,local);
        return true;
    }
    public byte[] transform(String raw,String name,byte[] bytes){
        if(bytes==null||name==null)return bytes;
        switch(name){
        case "appeng.core.sync.packets.PacketNEIRecipe":
        case "net.p455w0rd.wirelesscraftingterminal.core.sync.packets.PacketNEIRecipe":
        case "codechicken.nei.recipe.DefaultOverlayHandler":
            case "net.minecraft.item.ItemArmor":
            case "codechicken.nei.NEISPH":
            case "binnie.core.craftgui.minecraft.control.ControlSlot":
            case "com.cleanroommc.bogosorter.BogoSortAPI":
            case "com.cleanroommc.modularui.utils.item.InvWrapper":
            case "com.gtnewhorizons.modularui.api.forge.InvWrapper":
            case "appeng.util.inv.AdaptorIInventory":
            case "appeng.util.inv.AdaptorPlayerInventory":
            case "com.cleanroommc.bogosorter.common.network.CHotbarSwap":
            case "yalter.mousetweaks.Runtime":
            case "com.cleanroommc.modularui.screen.ModularContainer":
            case "com.gtnewhorizons.modularui.common.internal.wrapper.ModularUIContainer":
            case "com.cleanroommc.modularui.widgets.slot.ItemSlot":
            case "net.minecraft.client.renderer.entity.RenderItem":
            case "net.minecraft.client.gui.GuiScreen":
            case "net.minecraft.client.gui.inventory.GuiContainer":
            case "xonin.backhand.CommonProxy":
            case "forestry.storage.PickupHandlerStorage":
            case "net.minecraft.tileentity.TileEntityHopper":
            case "net.minecraft.entity.player.InventoryPlayer":
            case "net.minecraft.inventory.Container":

            case "com.cleanroommc.bogosorter.ShortcutHandler":
            case "com.cleanroommc.bogosorter.common.network.NetworkHandler":
            case "com.cleanroommc.bogosorter.common.refill.RefillHandler":
            case "com.cleanroommc.bogosorter.common.sort.SortHandler":

            case "net.minecraft.client.multiplayer.PlayerControllerMP":
            case "net.minecraft.client.gui.inventory.GuiContainerCreative":
            case "net.minecraft.network.NetHandlerPlayServer":
            case "appeng.container.AEBaseContainer":
            case "appeng.client.gui.AEBaseGui":break;
            default:return bytes;
        }
        try{
            ClassNode c=new ClassNode();
            new ClassReader(bytes).accept(c,0);
            int count=0;
            for(Object o:c.methods)if(apply((MethodNode)o,name))count++;
            if(name.equals("appeng.util.inv.AdaptorPlayerInventory")){
                if(count!=2)return bytes;
                exposeAEFields(c);
                c.fields.add(new FieldNode(ACC_PRIVATE|ACC_SYNTHETIC,"nfi$owner",INVENTORY,null,null));
                c.fields.add(new FieldNode(ACC_PRIVATE|ACC_SYNTHETIC,"nfi$mainFirst","Z",null,null));
            }
            if(name.equals("appeng.util.inv.AdaptorIInventory")){
                boolean found=false;
                for(Object field:c.fields)if(((FieldNode)field).name.equals("i")&&((FieldNode)field).desc.equals(INVENTORY))found=true;
                if(!found)return bytes;
            }
            if(count==0){System.err.println("[NFI] no matched hooks: "+name);return bytes;}
            if(name.equals("com.cleanroommc.modularui.screen.ModularContainer")||name.equals("com.gtnewhorizons.modularui.common.internal.wrapper.ModularUIContainer"))
                c.fields.add(new FieldNode(ACC_PUBLIC|ACC_STATIC|ACC_FINAL|ACC_SYNTHETIC,"nfi$destinations","Z",null,Integer.valueOf(1)));
            if(name.equals("net.minecraft.inventory.Container")&&count==2)c.fields.add(new FieldNode(ACC_PRIVATE|ACC_STATIC|ACC_FINAL|ACC_SYNTHETIC,"nfi15$merge","Z",null,Integer.valueOf(1)));
            if(name.equals("appeng.container.AEBaseContainer")&&count==2)c.fields.add(new FieldNode(ACC_PUBLIC|ACC_STATIC|ACC_FINAL|ACC_SYNTHETIC,"nfi$aeDestinations","Z",null,1));
            if(name.equals("appeng.container.AEBaseContainer"))c.fields.add(new FieldNode(ACC_PUBLIC|ACC_STATIC|ACC_FINAL|ACC_SYNTHETIC,"nfi151$region","Z",null,Integer.valueOf(1)));
            ClassWriter w=new ClassWriter(0);
            c.accept(w);
            byte[] result=w.toByteArray();
            System.out.println("[NFI] Click guard installed on "+name+" ("+count+")");
            return result;
        }catch(RuntimeException|LinkageError ex){
            System.err.println("[NFI] Click guard skipped on "+name+" "+ex);
            return bytes;
        }
    }
}
