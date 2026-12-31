package mycraft.yuyears.neofavoriteitems.legacy;

import net.minecraft.item.ItemStack;

final class Stacks {
    static boolean empty(ItemStack stack) {
        return stack == null || stack.field_77994_a <= 0;
    }

    static boolean compatible(ItemStack left, ItemStack right) {
        return !empty(left) && !empty(right) && left.func_77969_a(right)
            && ItemStack.func_77970_a(left, right);
    }
}
