package mycraft.yuyears.neofavoriteitems.legacy;

import java.util.List;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.entity.player.InventoryPlayer;

final class PlayerSlots {
    // 0..40 player, 96..117 Baubles, 118..127 Galacticraft, 128+ bag.
    // The legacy long is full. Store the ten equipment flags separately.
    static final int GEAR = 118, GEAR_MASK = (1 << 10) - 1;
    private static final String GC = "micdoodle8.mods.galacticraft.core.inventory.";
    static int gearBit(int index) {
        return index >= GEAR && index < GEAR + 10 ? 1 << (index - GEAR) : 0;
    }

    static int size(InventoryPlayer inventory) {
        return Math.min(41, inventory.func_70302_i_());
    }

    static int offhand(InventoryPlayer inventory) {
        if (inventory.field_70462_a.length <= 36) return -1;
        try {
            return (Integer) inventory.getClass().getMethod("backhand$getOffhandSlot").invoke(inventory);
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return -1;
        }
    }

    @SuppressWarnings("unchecked")
    static List<Slot> slots(Container container) {
        return container.field_75151_b;
    }

    // ModularUI 1 and 2 use a shared dummy IInventory. Only accept the actual player
    // object held by their player handler, never a machine slot with the same index.
    private static final ClassValue<java.util.Optional<java.lang.reflect.Method>> HANDLERS =
        new ClassValue<java.util.Optional<java.lang.reflect.Method>>() {
            protected java.util.Optional<java.lang.reflect.Method> computeValue(Class<?> k) {
                for(Class<?> t=k;t!=null;t=t.getSuperclass()){
                    String n=t.getName();
                    if(n.equals("com.cleanroommc.modularui.utils.item.SlotItemHandler") ||
                       n.equals("com.gtnewhorizons.modularui.api.forge.SlotItemHandler")){
                        try{return java.util.Optional.of(t.getMethod("getItemHandler"));}
                        catch(ReflectiveOperationException ignored){break;}
                    }
                }
                return java.util.Optional.empty();
            }
        };
    static InventoryPlayer owner(Slot s) {
        if(s==null)return null;
        if(s.field_75224_c instanceof InventoryPlayer)return (InventoryPlayer)s.field_75224_c;
        java.lang.reflect.Method method=HANDLERS.get(s.getClass()).orElse(null);
        if(method==null)return null;
        try {
            Object h=method.invoke(s);
            if(h==null)return null;
            if(h instanceof Iterable && h.getClass().getSimpleName().equals("PlayerInvWrapper")){
                java.util.Iterator<?> it=((Iterable<?>)h).iterator();
                if(!it.hasNext())return null;
                h=it.next();
            }
            String type=h.getClass().getSimpleName();
            if(!type.equals("PlayerMainInvWrapper")&&!type.equals("InvWrapper"))return null;
            Object inv=h.getClass().getMethod(type.equals("InvWrapper")?"getInv":"getInventoryPlayer").invoke(h);
            if(inv instanceof InventoryPlayer && s.getSlotIndex()>=0 && s.getSlotIndex()<36)return (InventoryPlayer)inv;
        } catch(ReflectiveOperationException|LinkageError ignored){}
        return null;
    }
    static int resolve(Slot slot, InventoryPlayer inventory) {
        if (slot == null || inventory == null) return -1;
        if (owner(slot) != inventory) {
            if (slot.getClass().getName().equals(GC + "SlotExtendedInventory")
                    && slot.field_75224_c != null && slot.field_75224_c.getClass().getName().equals(GC + "InventoryExtended")) {
                int index = slot.getSlotIndex();
                return index >= 0 && index < 10 ? GEAR + index : -1;
            }
            if (!slot.getClass().getName().startsWith("baubles.common.container.SlotBauble")) return -1;
            try {
                Object baubles = Class.forName("baubles.api.BaublesApi")
                    .getMethod("getBaubles", net.minecraft.entity.player.EntityPlayer.class)
                    .invoke(null, inventory.field_70458_d);
                int index = slot.getSlotIndex();
                if (baubles == slot.field_75224_c && index >= 0 && index < 22) return 96 + index;
            } catch (ReflectiveOperationException | LinkageError ignored) {}
            return -1;
        }
        int index = slot.getSlotIndex();
        return index >= 0 && index < size(inventory) ? index : -1;
    }

    static long bit(int index) {
        if (index >= 0 && index < 41) return 1L << index;
        return index >= 96 && index < GEAR ? 1L << (index - 55) : 0;
    }
}
