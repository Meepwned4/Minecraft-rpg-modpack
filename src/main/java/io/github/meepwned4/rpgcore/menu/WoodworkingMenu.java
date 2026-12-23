package io.github.meepwned4.rpgcore.menu;

import io.github.meepwned4.rpgcore.core.Woodworking;
import io.github.meepwned4.rpgcore.item.MaterialQualityItems;
import io.github.meepwned4.rpgcore.item.WoodworkingContent;
import io.github.meepwned4.rpgcore.item.WoodworkingItems;
import io.github.meepwned4.rpgcore.server.RpgCoreApi;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.util.FakePlayer;

import java.util.Optional;

/** A private, temporary workshop inventory, with completed operations committed only on the server. */
public final class WoodworkingMenu extends AbstractContainerMenu {
    public static final int WIDTH=224, HEIGHT=199;
    public static final int STOCK=0, KIT=1, STRING=2, OUTPUT=3, PLAYER_START=4, HOTBAR_START=31, END=40;
    private final SimpleContainer work=new SimpleContainer(4);
    private final ContainerLevelAccess access;
    private final Player owner;
    private final DataSlot enabled=DataSlot.standalone(), level=DataSlot.standalone();
    private final DataSlot[] workmanship=new DataSlot[Woodworking.Operation.values().length];
    private final DataSlot[] quality=new DataSlot[workmanship.length], durability=new DataSlot[workmanship.length], wear=new DataSlot[workmanship.length];
    private boolean returned;

    public WoodworkingMenu(int id, Inventory player) { this(id,player,ContainerLevelAccess.NULL); }
    public WoodworkingMenu(int id, Inventory player, ContainerLevelAccess access) {
        super(WoodworkingContent.MENU.get(),id);
        this.access=access; owner=player.player;
        addSlot(new Slot(work,STOCK,24,32){
            @Override public boolean mayPlace(ItemStack item){return !item.isEmpty()&&Woodworking.acceptsStock(id(item));}
        });
        addSlot(new Slot(work,KIT,80,32){
            @Override public boolean mayPlace(ItemStack item){return !item.isEmpty()&&WoodworkingContent.kit(id(item));}
            @Override public int getMaxStackSize(){return 1;}
        });
        addSlot(new Slot(work,STRING,136,32){
            @Override public boolean mayPlace(ItemStack item){return item.is(Items.STRING);}
        });
        addSlot(new Slot(work,OUTPUT,192,32){
            @Override public boolean mayPlace(ItemStack item){return false;}
        });
        for(int row=0;row<3;row++) for(int column=0;column<9;column++)
            addSlot(new Slot(player,column+row*9+9,31+column*18,118+row*18));
        for(int column=0;column<9;column++) addSlot(new Slot(player,column,31+column*18,176));
        addDataSlot(enabled);addDataSlot(level);
        for(int i=0;i<workmanship.length;i++) {
            workmanship[i]=addDataSlot(DataSlot.standalone());workmanship[i].set(-1);
            quality[i]=addDataSlot(DataSlot.standalone());quality[i].set(-1);
            durability[i]=addDataSlot(DataSlot.standalone());
            wear[i]=addDataSlot(DataSlot.standalone());
        }
    }
    private static String id(ItemStack item){return BuiltInRegistries.ITEM.getKey(item.getItem()).toString();}
    public boolean active(int i){return i>=0&&i<workmanship.length&&(enabled.get()&(1<<i))!=0;}
    public int level(){return level.get();}
    public int workmanship(int i){return workmanship[i].get();}
    public int quality(int i){return quality[i].get();}
    public int durability(int i){return durability[i].get();}
    public int wear(int i){return wear[i].get();}
    @Override public boolean stillValid(Player player){
        return !returned&&player==owner&&stillValid(access,player,WoodworkingContent.BENCH.get());
    }
    private boolean permitted(ServerPlayer player) {
        return player==owner && player.containerMenu==this && !(player instanceof FakePlayer)
                && !player.isCreative()&&!player.isSpectator()&&player.isAlive()&&stillValid(player)
                && player.getServer()!=null&&RpgCoreApi.isReady(player.getServer());
    }
    private Optional<Woodworking.Result> plan(ServerPlayer player,Woodworking.Operation operation){
        ItemStack stock=work.getItem(STOCK), kit=work.getItem(KIT), binder=work.getItem(STRING);
        if(stock.isEmpty()||stock.getCount()>99||kit.isEmpty()||kit.getCount()!=1||!kit.isDamageableItem())return Optional.empty();
        int prior = Woodworking.stock(id(stock)).filter(s -> Woodworking.PRODUCTS.contains(s.form()))
                .map(s -> WoodworkingItems.workmanship(stock)).orElse(-1);
        var input=new Woodworking.Input(id(stock),stock.getCount(),MaterialQualityItems.read(stock).orElse(null),
                MaterialQualityItems.readTraits(stock).orElse(null),prior);
        var server=player.serverLevel().getServer();
        return Woodworking.plan(RpgCoreApi.woodworking(server),RpgCoreApi.woodworkingProgress(server,player.getUUID()),
                input,id(kit),kit.getMaxDamage()-kit.getDamageValue(),binder.is(Items.STRING)?binder.getCount():0,operation);
    }
    private boolean fits(ItemStack result){
        ItemStack old=work.getItem(OUTPUT);
        return Woodworking.canFit(old.getCount(),result.getCount(),result.getMaxStackSize(),
                old.isEmpty()||ItemStack.isSameItemSameComponents(old,result));
    }
    private void refresh(ServerPlayer player){
        int mask=0;
        var p=RpgCoreApi.isReady(player.serverLevel().getServer())
                ?RpgCoreApi.woodworkingProgress(player.serverLevel().getServer(),player.getUUID()):null;
        level.set(p==null?0:p.level());
        boolean allowed=permitted(player);
        for(var operation:Woodworking.Operation.values()){
            int i=operation.ordinal();
            var preview=allowed?plan(player,operation):Optional.<Woodworking.Result>empty();
            workmanship[i].set(-1);quality[i].set(-1);durability[i].set(0);wear[i].set(0);
            if(preview.isPresent()){
                var result=preview.get();
                workmanship[i].set(result.workmanship());
                quality[i].set(result.grade()==null?-1:result.grade().quality());
                durability[i].set(result.durability());wear[i].set(result.wear());
                if(fits(WoodworkingItems.output(result))) mask|=1<<i;
            }
        }
        enabled.set(mask);
    }
    @Override public void broadcastChanges(){
        if(owner instanceof ServerPlayer serverPlayer&&!returned) refresh(serverPlayer);
        super.broadcastChanges();
    }
    @Override public boolean clickMenuButton(Player player,int button) {
        if(!(player instanceof ServerPlayer sp)||!permitted(sp)) return false;
        var operation=Woodworking.Operation.button(button);
        if(operation.isEmpty())return false;
        var maybe=plan(sp,operation.get());
        if(maybe.isEmpty())return false;
        var result=maybe.get();
        // Prepare output and validate exact stack capacity before ANY input, durability or XP changes.
        ItemStack produced=WoodworkingItems.output(result);
        if(!fits(produced))return false;
        ItemStack tool=work.getItem(KIT), old=work.getItem(OUTPUT);
        work.removeItem(STOCK,1);
        if(result.operation().string()>0)work.removeItem(STRING,result.operation().string());
        tool.hurtAndBreak(result.wear(),sp.serverLevel(),sp,ignored->{});
        if(tool.isEmpty())work.setItem(KIT,ItemStack.EMPTY);
        if(old.isEmpty())work.setItem(OUTPUT,produced);else old.grow(produced.getCount());
        work.setChanged();
        var server=sp.serverLevel().getServer();
        if(RpgCoreApi.woodworkingAwardEnabled(server,result.operation().action()))
            RpgCoreApi.awardCompletedAction(server,sp.getUUID(),result.operation().action());
        broadcastChanges();
        return true;
    }
    @Override public ItemStack quickMoveStack(Player player,int index){
        if(index<0||index>=slots.size()||returned||player!=owner)return ItemStack.EMPTY;
        Slot slot=slots.get(index);
        if(!slot.hasItem())return ItemStack.EMPTY;
        ItemStack moving=slot.getItem(),original=moving.copy();
        if(index<PLAYER_START){
            if(!moveItemStackTo(moving,PLAYER_START,END,true))return ItemStack.EMPTY;
        }else if(WoodworkingContent.kit(id(moving))){
            if(!moveItemStackTo(moving,KIT,KIT+1,false))return ItemStack.EMPTY;
        }else if(moving.is(Items.STRING)){
            if(!moveItemStackTo(moving,STRING,STRING+1,false))return ItemStack.EMPTY;
        }else if(Woodworking.acceptsStock(id(moving))){
            if(!moveItemStackTo(moving,STOCK,STOCK+1,false))return ItemStack.EMPTY;
        }else if(index<HOTBAR_START){
            if(!moveItemStackTo(moving,HOTBAR_START,END,false))return ItemStack.EMPTY;
        }else if(!moveItemStackTo(moving,PLAYER_START,HOTBAR_START,false))return ItemStack.EMPTY;
        if(moving.isEmpty())slot.set(ItemStack.EMPTY);else slot.setChanged();
        if(moving.getCount()==original.getCount())return ItemStack.EMPTY;
        slot.onTake(player,moving);
        return original;
    }
    @Override public boolean canTakeItemForPickAll(ItemStack stack,Slot slot) {
        return slot!=getSlot(OUTPUT)&&super.canTakeItemForPickAll(stack,slot);
    }
    @Override public void removed(Player player){
        super.removed(player);
        if(!returned&&!player.level().isClientSide)clearContainer(player,work);
        returned=true;
    }
}
