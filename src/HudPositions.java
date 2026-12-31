package mycraft.yuyears.neofavoriteitems.legacy;

import mycraft.yuyears.neofavoriteitems.render.HotbarSlotLayout;
import net.minecraft.item.ItemStack;

/** Sample only the hotbar render pass. Never identify a stack by item ID. */
public final class HudPositions {
    static final HudPositions live=new HudPositions();
    private final int[] x=new int[9],y=new int[9];
    private int seen,ambiguous,width,height;
    private Object[] bar;
    void begin(Object[] items,int w,int h){
        width=w;height=h;bar=items;seen=ambiguous=0;
        for(int i=0;i<9;i++){x[i]=HotbarSlotLayout.x(w,i);y[i]=HotbarSlotLayout.y(h);}
    }
    public static void observe(ItemStack stack,int px,int py){
        if(live.bar!=null)live.record(stack,px,py);
    }
    void record(Object stack,int px,int py){
        if(bar==null||stack==null||px<0||py<0||px+16>width||py+16>height)return;
        int slot=-1;
        for(int i=0;i<9&&i<bar.length;i++)if(stack==bar[i]){
            if(slot!=-1)return;
            slot=i;
        }
        if(slot<0)return;
        int bit=1<<slot;
        if((seen&bit)!=0&&(x[slot]!=px||y[slot]!=py)){ambiguous|=bit;return;}
        x[slot]=px;y[slot]=py;seen|=bit;
    }
    void finish(){
        bar=null;
        int valid=seen&~ambiguous;
        int dx=0,dy=0;
        // Infer an offset for empty slots only when two or more samples agree.
        if(Integer.bitCount(valid)>=2){
            int first=Integer.numberOfTrailingZeros(valid);
            dx=x[first]-HotbarSlotLayout.x(width,first);dy=y[first]-HotbarSlotLayout.y(height);
            for(int i=first+1;i<9;i++)if((valid&(1<<i))!=0&&
                (x[i]!=HotbarSlotLayout.x(width,i)+dx||y[i]!=HotbarSlotLayout.y(height)+dy)){
                dx=dy=0;break;
            }
        }
        for(int i=0;i<9;i++)if((valid&(1<<i))==0){
            x[i]=HotbarSlotLayout.x(width,i)+dx;y[i]=HotbarSlotLayout.y(height)+dy;
        }
    }
    int x(int i){return x[i];}
    int y(int i){return y[i];}
}
