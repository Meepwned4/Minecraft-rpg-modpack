package io.github.meepwned4.rpgcore.menu;

import io.github.meepwned4.rpgcore.core.*;
import io.github.meepwned4.rpgcore.item.*;
import io.github.meepwned4.rpgcore.server.RpgCoreApi;
import io.github.meepwned4.rpgcore.server.SmithingStationActions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.FakePlayer;
import java.util.*;

public final class SmithingMenu extends AbstractContainerMenu {
    public static final int WIDTH=230,HEIGHT=264,OUTPUT=5,PLAYER_START=6,HOTBAR_START=33,END=42;
    private final SimpleContainer work=new SimpleContainer(6);
    private final ContainerLevelAccess access;
    private final Player owner;
    private final Smithing.Station station;
    private final List<Smithing.Operation> operations;
    private final DataSlot enabled=DataSlot.standalone(),level=DataSlot.standalone(),heat=DataSlot.standalone(),required=DataSlot.standalone();
    private final DataSlot[] grade,finish,wear,durability,resultMetal,resultCount;
    // recipe, geometry, targets, face, force, last face, flaws, strain, ready ticks, impact size.
    private final DataSlot[] shape=new DataSlot[14];
    private boolean returned;
    public SmithingMenu(int id,Inventory inv,Smithing.Station station){this(id,inv,station,ContainerLevelAccess.NULL);}
    public SmithingMenu(int id,Inventory inv,Smithing.Station station,ContainerLevelAccess access){
        super(SmithingContent.menu(station),id);
        this.station=station;this.access=access;owner=inv.player;operations=Smithing.operations(station);
        for(int i=0;i<6;i++){
            final int index=i;
            int x=switch(i){case 0->18;case 1->58;case 2->98;case 3,4->138;default->196;};
            addSlot(new Slot(work,i,x,32){
                @Override public boolean isActive(){return visible(index);}
                @Override public boolean mayPlace(ItemStack stack){return accepts(index,stack);}
                @Override public int getMaxStackSize(){return index==4||index==1&&(station==Smithing.Station.CASTING||station==Smithing.Station.TREATMENT)?1:super.getMaxStackSize();}
            });
        }
        for(int row=0;row<3;row++)for(int column=0;column<9;column++)addSlot(new Slot(inv,column+row*9+9,35+column*18,183+row*18));
        for(int column=0;column<9;column++)addSlot(new Slot(inv,column,35+column*18,241));
        addDataSlot(enabled);addDataSlot(level);addDataSlot(heat);addDataSlot(required);
        grade=data(-1);finish=data(-1);wear=data(0);durability=data(0);resultMetal=data(-1);resultCount=data(0);
        for(int i=0;i<shape.length;i++){shape[i]=addDataSlot(DataSlot.standalone());shape[i].set(i==0?-1:0);}
    }
    private DataSlot[] data(int initial){
        var arr=new DataSlot[operations.size()];
        for(int i=0;i<arr.length;i++){arr[i]=addDataSlot(DataSlot.standalone());arr[i].set(initial);}
        return arr;
    }
    public Smithing.Station station(){return station;}
    public List<Smithing.Operation> operations(){return operations;}
    public boolean hasWorkpiece(){return shape[0].get()>=0;}
    public String workpieceName(){int i=shape[0].get();return i>=0&&i<Smithing.Operation.values().length?Smithing.Operation.values()[i].label():"";}
    public int geometry(int i){return shape[1+i].get();} public int target(int i){return shape[4+i].get();}
    public int face(){return shape[7].get();} public boolean heavy(){return shape[8].get()!=0;} public int lastFace(){return shape[9].get();}
    public int defects(){return shape[10].get();} public int strain(){return shape[11].get();} public int readyTicks(){return shape[12].get();} public int impactSize(){return shape[13].get();}
    public int level(){return level.get();} public int heat(){return heat.get();} public int required(){return required.get();}
    public boolean active(int i){return i>=0&&i<operations.size()&&(enabled.get()&(1<<i))!=0;}
    public int quality(int i){return grade[i].get();} public int workmanship(int i){return finish[i].get();}
    public int wear(int i){return wear[i].get();} public int durability(int i){return durability[i].get();}
    public int resultCount(int i){return resultCount[i].get();}
    public String resultMetal(int i){
        int n=resultMetal[i].get();if(n<0||n>=SmithingCatalog.METALS.size())return "";
        String name=SmithingCatalog.METALS.get(n).id().replace('_',' ');
        return operations.get(i)==Smithing.Operation.REFINE&&name.equals("netherite")?"netherite scrap":
                operations.get(i)==Smithing.Operation.REFINE||operations.get(i)==Smithing.Operation.ALLOY?name+" ingot":name;
    }
    /** Server and client both choose the first actual raw input in A/B/C. */
    public Optional<Smithing.RefiningInput> refiningStock(){
        if(station!=Smithing.Station.FORGE)return Optional.empty();
        for(int i=0;i<3;i++){
            var stack=getSlot(i).getItem();
            if(!stack.isEmpty()){
                var raw=Smithing.refiningInput(id(stack));
                if(raw.isPresent())return raw;
            }
        }
        return Optional.empty();
    }
    private boolean visible(int i){
        if(i==0||i==5)return true;
        return switch(station){case FORGE->i==1||i==2||i==3;case ANVIL->i==1||i==2||i==4;case CASTING->i==1||i==3;case TREATMENT->i==1;case ARMORER->i==1||i==2||i==4;};
    }
    private static String id(ItemStack item){return BuiltInRegistries.ITEM.getKey(item.getItem()).toString();}
    private boolean accepts(int i,ItemStack stack){
        if(stack.isEmpty()||!visible(i)||i==OUTPUT)return false;
        String id=id(stack);var st=Smithing.stock(id).orElse(null);
        if(i==4)return Smithing.HAMMERS.contains(id);
        if(i==3)return true; // custom fuel is validated by server policy
        return switch(station){
            case FORGE->Smithing.forgeInput(id);
            case ANVIL->i==0?st!=null&&(st.form()==Smithing.Form.HOT||st.form()==Smithing.Form.WORKPIECE||st.form().assembled()!=null||st.form().equipment()):
                    (st!=null&&st.form()==Smithing.Form.HOT)||i==1&&(Woodworking.stock(id).filter(s->s.form()==Woodworking.Form.HAFT).isPresent()
                            ||Smithing.inputMetal(id).filter(m->m.ingot().equals(id)).isPresent());
            case CASTING->i==0?st!=null&&st.form()==Smithing.Form.CAST_BLANK||Smithing.inputMetal(id).filter(m->m.ingot().equals(id)).isPresent():
                    SmithingMetallurgy.MOLDS.containsKey(id)||id.equals("minecraft:water_bucket");
            case TREATMENT->i==0?st!=null&&SmithingMetallurgy.component(st.form()):id.equals("minecraft:water_bucket")||id.equals(SmithingMetallurgy.OIL);
            case ARMORER->i==0?st!=null&&st.form()==Smithing.Form.PLATE:i==1?st!=null&&st.form()==Smithing.Form.FITTING:
                    id.equals("minecraft:leather")||Woodworking.stock(id).filter(s->s.form()==Woodworking.Form.BOARD).isPresent();
        };
    }
    @Override public boolean stillValid(Player player){
        return !returned&&player==owner&&stillValid(access,player,SmithingContent.block(station));
    }
    private boolean permitted(ServerPlayer sp){
        return sp==owner&&sp.containerMenu==this&&!(sp instanceof FakePlayer)&&!sp.isCreative()&&!sp.isSpectator()&&sp.isAlive()
                &&stillValid(sp)&&RpgCoreApi.isReady(sp.serverLevel().getServer());
    }
    private Optional<Smithing.Plan> plan(ServerPlayer sp,Smithing.Operation op){
        return access.evaluate((world,pos)->world instanceof ServerLevel sl
                ?SmithingStationActions.preview(sp,sl,pos,station,work,op):Optional.<Smithing.Plan>empty(),Optional.empty());
    }
    private boolean fits(Smithing.Plan plan){
        return SmithingStationActions.fits(work,plan,SmithingItems.output(plan,work.getItem(0)));
    }
    private void refresh(ServerPlayer sp){
        int mask=0;var server=sp.serverLevel().getServer();
        boolean allowed=permitted(sp);
        var p=RpgCoreApi.isReady(server)?RpgCoreApi.smithingProgress(server,sp.getUUID()):null;
        level.set(p==null?0:p.level());heat.set(0);required.set(0);
        for(int i=0;i<shape.length;i++)shape[i].set(i==0?-1:0);
        if(allowed){
            var stack=work.getItem(0);var h=SmithingItems.heat(stack);
            Smithing.stock(id(stack)).filter(s->s.form()==Smithing.Form.HOT||s.form()==Smithing.Form.WORKPIECE||s.form()==Smithing.Form.CAST_BLANK||SmithingMetallurgy.component(s.form())).ifPresent(s->{
                var advanced=SmithingItems.treatment(stack);
                required.set(s.form()==Smithing.Form.CAST_BLANK?RpgCoreApi.smithing(server).metallurgy().castRelease():
                        SmithingMetallurgy.component(s.form())?(advanced!=null&&advanced.quenched()?SmithingMetallurgy.temperHeat(s.metal()):SmithingMetallurgy.quenchHeat(s.metal())):Smithing.workHeat(s.metal()));
                if(h!=null)heat.set(h.current(server.overworld().getGameTime(),RpgCoreApi.smithing(server)));
                if(station==Smithing.Station.ANVIL&&s.form()==Smithing.Form.HOT){
                    for(int i=1;i<3;i++){
                        var extra=work.getItem(i);
                        if(extra.isEmpty()||Smithing.stock(id(extra)).filter(st->st.metal().equals(s.metal())&&st.form()==Smithing.Form.HOT).isEmpty())continue;
                        var extraHeat=SmithingItems.heat(extra);
                        heat.set(Math.min(heat.get(),extraHeat==null?0:extraHeat.current(server.overworld().getGameTime(),RpgCoreApi.smithing(server))));
                    }
                }
                SmithingItems.workpiece(stack).ifPresent(w->{
                    int[] fields={w.recipe().ordinal(),w.length(),w.width(),w.socket(),w.target().length(),w.target().width(),w.target().socket(),
                            w.face(),w.heavy()?1:0,w.lastFace(),w.defects(),w.strain(),(int)Math.min(100,Math.max(0,w.readyAt()-server.overworld().getGameTime())),
                            SmithingWork.impactSize(w,s.metal(),heat.get(),level.get())};
                    for(int i=0;i<fields.length;i++)shape[i].set(fields[i]);
                });
            });
            refiningStock().ifPresent(raw->{
                required.set(Smithing.refineHeat(raw.metal()));
                var fuel=work.getItem(3);
                heat.set(fuel.isEmpty()?0:RpgCoreApi.smithing(server).fuels().getOrDefault(id(fuel),0));
            });
        }
        for(int i=0;i<operations.size();i++){
            grade[i].set(-1);finish[i].set(-1);wear[i].set(0);durability[i].set(0);resultMetal[i].set(-1);resultCount[i].set(0);
            var result=allowed?plan(sp,operations.get(i)):Optional.<Smithing.Plan>empty();
            if(result.isEmpty())continue;
            var r=result.get();
            grade[i].set(r.grade()==null?-1:r.grade().quality());finish[i].set(r.work());wear[i].set(r.costs().wear());
            durability[i].set(r.stats()!=null?r.stats().durability():r.metallurgy().protection()!=null?r.metallurgy().protection().durability():0);resultCount[i].set(r.count());
            resultMetal[i].set(Smithing.inputMetal(r.item()).map(SmithingCatalog.METALS::indexOf).orElse(-1));
            if(fits(r))mask|=1<<i;
        }
        enabled.set(mask);
    }
    @Override public void broadcastChanges(){
        if(owner instanceof ServerPlayer sp&&!returned)refresh(sp);super.broadcastChanges();
    }
    @Override public boolean clickMenuButton(Player player,int button){
        if(!(player instanceof ServerPlayer sp)||!permitted(sp)||button<0||button>=operations.size())return false;
        boolean done=access.evaluate((world,pos)->world instanceof ServerLevel sl&&
                SmithingStationActions.execute(sp,sl,pos,station,work,operations.get(button)).isPresent(),false);
        if(done)broadcastChanges();return done;
    }
    @Override public ItemStack quickMoveStack(Player player,int index){
        if(index<0||index>=slots.size()||returned||player!=owner)return ItemStack.EMPTY;
        Slot slot=slots.get(index);if(!slot.hasItem()||!slot.isActive())return ItemStack.EMPTY;
        var moving=slot.getItem();var original=moving.copy();boolean moved=false;
        if(index<PLAYER_START)moved=moveItemStackTo(moving,PLAYER_START,END,true);
        else if(station==Smithing.Station.FORGE){
            if(Smithing.forgeInput(id(moving)))moved=moveItemStackTo(moving,0,3,false);
            else if(List.of("minecraft:coal","minecraft:charcoal","rpg_core:forge_coke","minecraft:blaze_powder").contains(id(moving)))moved=moveItemStackTo(moving,3,4,false);
        }else{
            for(int i:new int[]{4,0,1,2,3}){
                if(!accepts(i,moving)||i==3&&!List.of("minecraft:coal","minecraft:charcoal","rpg_core:forge_coke","minecraft:blaze_powder").contains(id(moving)))continue;
                if(moveItemStackTo(moving,i,i+1,false)){moved=true;break;}
            }
        }
        if(!moved&&index>=PLAYER_START)moved=index<HOTBAR_START?moveItemStackTo(moving,HOTBAR_START,END,false):moveItemStackTo(moving,PLAYER_START,HOTBAR_START,false);
        if(!moved||moving.getCount()==original.getCount())return ItemStack.EMPTY;
        if(moving.isEmpty())slot.set(ItemStack.EMPTY);else slot.setChanged();slot.onTake(player,moving);return original;
    }
    @Override public boolean canTakeItemForPickAll(ItemStack item,Slot slot){return slot!=getSlot(OUTPUT)&&super.canTakeItemForPickAll(item,slot);}
    @Override public void removed(Player player){
        super.removed(player);
        if(!returned&&!player.level().isClientSide)clearContainer(player,work);returned=true;
    }
}
