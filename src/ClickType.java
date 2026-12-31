package mycraft.yuyears.neofavoriteitems.legacy;

/** Numeric click modes used by 1.7.10 Container and C0E. */
enum ClickType {
    PICKUP, QUICK_MOVE, SWAP, CLONE, THROW, QUICK_CRAFT, PICKUP_ALL, UNKNOWN;

    private static final ClickType[] MODES = values();

    static ClickType forMode(int mode) {
        return mode >= 0 && mode < UNKNOWN.ordinal() ? MODES[mode] : UNKNOWN;
    }
}
