package io.github.meepwned4.rpgcore.menu;

import io.github.meepwned4.rpgcore.core.*;
import io.github.meepwned4.rpgcore.item.*;
import io.github.meepwned4.rpgcore.server.*;
import net.minecraft.server.level.*;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.FakePlayer;

/** Private, returned-on-close work inventory; only selection and revalidated work buttons cross the network. */
public final class HerbalMenu extends AbstractContainerMenu {
    public static final int WIDTH=300,HEIGHT=248,WORK_BUTTON=120,BATCH_BUTTON=121,MAX_BATCH=16;
    private static final int PLAYER_START=Herbalism.SLOTS,HOTBAR_START=PLAYER_START+27,END=HOTBAR_START+9;
    private final SimpleContainer work=new SimpleContainer(Herbalism.SLOTS);
    private final ContainerLevelAccess access;private final Player owner;
    private final DataSlot selected=DataSlot.standalone(),status=DataSlot.standalone(),level=DataSlot.standalone(),quality=DataSlot.standalone();
    private boolean returned;
    public HerbalMenu(int id,Inventory player){this(id,player,ContainerLevelAccess.NULL);}
    public HerbalMenu(int id,Inventory player,ContainerLevelAccess access){
        super(HerbalContent.MENU.get(),id);this.access=access;owner=player.player;
        for(int i=0;i<Herbalism.SLOTS;i++){
            final int index=i;int x=i<Herbalism.INPUTS?139+18*i:i==Herbalism.OUTPUT?235:267;
            int y=i<Herbalism.INPUTS?46:84;
            addSlot(new Slot(work,i,x,y){@Override public boolean mayPlace(ItemStack stack){return index<Herbalism.INPUTS&&accepts(stack);}});
        }
        for(int row=0;row<3;row++)for(int col=0;col<9;col++)addSlot(new Slot(player,row*9+col+9,69+18*col,166+18*row));
        for(int col=0;col<9;col++)addSlot(new Slot(player,col,69+18*col,224));
        addDataSlot(selected);addDataSlot(status);addDataSlot(level);addDataSlot(quality);
        status.set(Herbalism.Status.UNAVAILABLE.ordinal());quality.set(-1);
    }
    public int selected(){return selected.get();}
    public Herbalism.Recipe recipe(){int i=selected();return HerbalCatalog.RECIPES.get(i>=0&&i<HerbalCatalog.RECIPES.size()?i:0);}
    public Herbalism.Status status(){int i=status.get();return i>=0&&i<Herbalism.Status.values().length?Herbalism.Status.values()[i]:Herbalism.Status.UNAVAILABLE;}
    public int level(){return level.get();}public int quality(){return quality.get();}public boolean active(){return status()==Herbalism.Status.READY;}
    private static boolean accepts(ItemStack stack){return !stack.isEmpty()&&HerbalCatalog.accepts(HerbalItems.id(stack));}
    @Override public boolean stillValid(Player player){return !returned&&player==owner&&stillValid(access,player,HerbalContent.TABLE.get());}
    private boolean permitted(ServerPlayer p){
        return p==owner&&p.containerMenu==this&&!returned&&!(p instanceof FakePlayer)&&!p.isCreative()&&!p.isSpectator()
                &&p.isAlive()&&stillValid(p)&&RpgCoreApi.isReady(p.serverLevel().getServer());
    }
    private void refresh(ServerPlayer p){
        var server=p.serverLevel().getServer();var progress=RpgCoreApi.isReady(server)?RpgCoreApi.herbalProgress(server,p.getUUID()):null;
        level.set(progress==null?0:progress.level());quality.set(-1);
        var d=permitted(p)?access.evaluate((l,pos)->l instanceof ServerLevel sl
                ?HerbalStationActions.advise(p,sl,pos,work,recipe().id()):Herbalism.Decision.blocked(Herbalism.Status.UNAVAILABLE),
                Herbalism.Decision.blocked(Herbalism.Status.UNAVAILABLE)):Herbalism.Decision.blocked(Herbalism.Status.UNAVAILABLE);
        status.set(d.status().ordinal());if(d.plan()!=null)quality.set(d.plan().batch().quality());
    }
    @Override public void broadcastChanges(){if(owner instanceof ServerPlayer p&&!returned)refresh(p);super.broadcastChanges();}
    @Override public boolean clickMenuButton(Player player,int button){
        if(!(player instanceof ServerPlayer p)||!permitted(p))return false;
        if(button>=0&&button<HerbalCatalog.RECIPES.size()){selected.set(button);broadcastChanges();return true;}
        if(button!=WORK_BUTTON&&button!=BATCH_BUTTON)return false;
        boolean committed=access.evaluate((l,pos)->{
            if(!(l instanceof ServerLevel sl))return false;
            String id=recipe().id();int done=0,limit=button==BATCH_BUTTON?MAX_BATCH:1;
            while(done<limit&&permitted(p)&&HerbalStationActions.execute(p,sl,pos,work,id).isPresent())done++;
            return done>0;
        },false);
        broadcastChanges();return committed;
    }
    @Override public ItemStack quickMoveStack(Player player,int index){
        if(index<0||index>=slots.size()||returned||player!=owner)return ItemStack.EMPTY;
        Slot slot=getSlot(index);if(!slot.hasItem())return ItemStack.EMPTY;
        var moving=slot.getItem();var original=moving.copy();boolean moved;
        if(index<PLAYER_START)moved=moveItemStackTo(moving,PLAYER_START,END,true);
        else if(accepts(moving))moved=moveItemStackTo(moving,0,Herbalism.INPUTS,false);
        else if(index<HOTBAR_START)moved=moveItemStackTo(moving,HOTBAR_START,END,false);
        else moved=moveItemStackTo(moving,PLAYER_START,HOTBAR_START,false);
        if(!moved||moving.getCount()==original.getCount())return ItemStack.EMPTY;
        if(moving.isEmpty())slot.set(ItemStack.EMPTY);else slot.setChanged();
        slot.onTake(player,moving);return original;
    }
    @Override public boolean canTakeItemForPickAll(ItemStack stack,Slot slot){
        return slot!=getSlot(Herbalism.OUTPUT)&&slot!=getSlot(Herbalism.RETURN)&&super.canTakeItemForPickAll(stack,slot);
    }
    @Override public void removed(Player player){super.removed(player);if(!returned&&!player.level().isClientSide)clearContainer(player,work);returned=true;}
}
