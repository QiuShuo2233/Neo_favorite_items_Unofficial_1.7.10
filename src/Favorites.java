package mycraft.yuyears.neofavoriteitems.legacy;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.server.integrated.IntegratedServer;
import mycraft.yuyears.neofavoriteitems.domain.LogicalSlotIndex;

final class Favorites {
    private final Path dir;
    private Object session;
    private Path path;
    long bits, mirrored;
    int gear;
    Favorites(File config) { dir = config.toPath().resolve("NFI/slots"); }

    static long mask(int i) { return PlayerSlots.bit(i); }
    Path scope(){return path;}
    boolean locked(int i) {
        return i>=BagBridge.FIRST ? ClickGuard.active.sorting.bagLocked(i) : (bits&mask(i))!=0 || (gear&PlayerSlots.gearBit(i))!=0;
    }
    boolean any(){return bits!=0 || gear!=0 || Sorting.bag()!=null;}
    void update(Minecraft mc) {
        if (mc.field_71439_g == null || mc.field_71441_e == null) {
            if(path!=null)Vault.loadDefaults();session = null; path = null; bits = mirrored = 0; gear = 0; return;
        }
        if (mc.field_71441_e == session) return;
        IntegratedServer local = mc.func_71401_C();
        ServerData server = mc.func_147104_D();
        if (local == null && server == null) return;
        String scope = (local != null ? "save/" + local.func_71270_I() : "server/" + server.field_78845_b.toLowerCase(Locale.ROOT))
                       + "/" + mc.field_71439_g.func_110124_au();
        session = mc.field_71441_e;
        Path next = dir.resolve(UUID.nameUUIDFromBytes(scope.getBytes(StandardCharsets.UTF_8)) + ".txt");
        if(next.equals(path))return;
        path=next;
        bits = mirrored = 0; gear = 0;
        ServerLocks record=Vault.read(Vault.local(path));
        if(record!=null){bits=record.bits;gear=record.gear;Policy.client.from(record.policy);}
        else Vault.loadDefaults();
        if (Files.isRegularFile(path)) try {
            Path old=path.resolveSibling(path.getFileName()+".v14.bak");
            if(!Files.exists(old))Files.copy(path,old);
            List<String> data = Files.readAllLines(path, StandardCharsets.UTF_8);
            if(record==null)bits = Long.parseLong(data.get(0),16) & Long.MAX_VALUE;
            if (data.size()>1) mirrored = Long.parseLong(data.get(1),16) & bits;
        } catch (IOException | RuntimeException e) {
            Nfi.LOG.warn("Cannot read slot data. Keeping original file intact.", e);
            path = null;
        }
    }
    void save() {
        if(path!=null)Vault.write(Vault.local(path),bits,Policy.client,gear);
        write(path,Arrays.asList(Long.toHexString(bits),Long.toHexString(mirrored)));
    }
    private void write(Path path,List<String> rows) {
        if (path == null) return;
        try {
            Files.createDirectories(dir);
            Path tmp = Files.createTempFile(dir,"nfi",".tmp");
            Files.write(tmp,rows,StandardCharsets.UTF_8);
            try { Files.move(tmp,path,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING); }
            catch (AtomicMoveNotSupportedException e) { Files.move(tmp,path,StandardCopyOption.REPLACE_EXISTING); }
        } catch (IOException e) { Nfi.LOG.warn("Cannot persist favorite slots.",e); }
    }
}
