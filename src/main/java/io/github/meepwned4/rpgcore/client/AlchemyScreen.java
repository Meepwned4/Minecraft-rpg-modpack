package io.github.meepwned4.rpgcore.client;

import io.github.meepwned4.rpgcore.core.*;
import io.github.meepwned4.rpgcore.item.AlchemyItems;
import io.github.meepwned4.rpgcore.menu.AlchemyMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import java.util.*;

final class AlchemyScreen extends AbstractContainerScreen<AlchemyMenu> {
    private static final int TEXT=0xffece4d5,MUTED=0xffb6c3cb,GOLD=0xffe0ba7a,GREEN=0xff9acd87,ROWS=6;
    private final Button[] rows=new Button[ROWS];
    private Button previous,next,filter,work;
    private int page,category;
    private List<Integer> filtered=List.of();
    AlchemyScreen(AlchemyMenu menu,Inventory inventory,Component title){super(menu,inventory,title);imageWidth=AlchemyMenu.WIDTH;imageHeight=AlchemyMenu.HEIGHT;}
    private void send(int id){if(minecraft!=null&&minecraft.gameMode!=null)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,id);}
    @Override protected void init(){
        super.init();
        filter=addRenderableWidget(Button.builder(Component.literal("All potions"),b->{category=(category+1)%(Alchemy.Method.values().length+2);page=0;rebuild();}).bounds(leftPos+8,topPos+21,116,16).build());
        for(int i=0;i<ROWS;i++){
            final int row=i;rows[i]=addRenderableWidget(Button.builder(Component.empty(),b->{int j=page*ROWS+row;if(j<filtered.size())send(filtered.get(j));})
                    .bounds(leftPos+8,topPos+39+i*16,116,15).build());
        }
        previous=addRenderableWidget(Button.builder(Component.literal("<"),b->{if(page>0){page--;update();}}).bounds(leftPos+8,topPos+137,22,16).build());
        next=addRenderableWidget(Button.builder(Component.literal(">"),b->{if((page+1)*ROWS<filtered.size()){page++;update();}}).bounds(leftPos+102,topPos+137,22,16).build());
        work=addRenderableWidget(Button.builder(Component.literal("Brew"),b->{if(menu.active())send(AlchemyMenu.WORK_BUTTON);}).bounds(leftPos+136,topPos+137,156,16).build());
        rebuild();
    }
    private void rebuild(){
        Set<String> loaded=new HashSet<>();if(category==1)for(int i=0;i<Alchemy.INPUTS;i++)if(menu.getSlot(i).hasItem())loaded.add(AlchemyItems.id(menu.getSlot(i).getItem()));
        var list=new ArrayList<Integer>();
        for(int i=0;i<AlchemyCatalog.RECIPES.size();i++){
            var r=AlchemyCatalog.RECIPES.get(i);
            if(category==0||category==1&&r.ingredients().stream().anyMatch(x->x.graded()&&loaded.contains(x.item()))
                    ||category>=2&&r.method()==Alchemy.Method.values()[category-2])list.add(i);
        }
        filtered=List.copyOf(list);page=Math.max(0,Math.min(page,(filtered.size()-1)/ROWS));update();
    }
    @Override protected void containerTick(){super.containerTick();if(category==1&&filter!=null)rebuild();else update();}
    private void update(){
        if(filter==null)return;
        filter.setMessage(Component.literal(category==0?"All potions":category==1?"Loaded reagents":Alchemy.Method.values()[category-2].label()));
        for(int i=0;i<ROWS;i++){
            int j=page*ROWS+i;var b=rows[i];b.visible=j<filtered.size();if(!b.visible)continue;
            int index=filtered.get(j);var r=AlchemyCatalog.RECIPES.get(index);
            b.setMessage(Component.literal(font.plainSubstrByWidth((index==menu.selected()?"* ":"")+r.label(),106)));
            StringBuilder tip=new StringBuilder(r.label());
            for(var ingredient:r.ingredients())tip.append("\n").append(ingredient.count()).append(" x ").append(ingredient.label());
            for(var profile:r.profiles()){
                tip.append("\n").append(profile.kind().label());
                if(!profile.kind().instant())tip.append(": ").append(profile.minimumSeconds()).append("-").append(profile.maximumSeconds()).append("s");
                if(profile.rankTwoQuality()>=0)tip.append(" | II at ").append(profile.rankTwoQuality()/100).append("%");
            }
            if(r.returnedBottles()>0)tip.append("\nReturns ").append(r.returnedBottles()).append(" empty bottle");
            if(r.splash())tip.append("\nRetains exact source grade; impact scales by distance");
            b.setTooltip(Tooltip.create(Component.literal(tip.toString())));
        }
        previous.active=page>0;next.active=(page+1)*ROWS<filtered.size();
        work.active=menu.active();work.setMessage(Component.literal(menu.recipe().method().label()+" x1"));
        if(menu.quality()>=0){
            StringBuilder tip=new StringBuilder(menu.recipe().splash()?"Full-impact effects":"Actual potion effects");
            for(var effect:menu.recipe().effects(menu.quality()))tip.append("\n").append(effect.description());
            work.setTooltip(Tooltip.create(Component.literal(tip.toString())));
        }else work.setTooltip(Tooltip.create(Component.literal("Complete one validated potion batch")));
    }
    @Override public void render(GuiGraphics g,int mx,int my,float partial){super.render(g,mx,my,partial);renderTooltip(g,mx,my);}
    @Override protected void renderBg(GuiGraphics g,float partial,int mx,int my){
        int x=leftPos,y=topPos;g.fill(x,y,x+imageWidth,y+imageHeight,0xff22282e);g.fill(x+1,y+1,x+imageWidth-1,y+imageHeight-1,0xff8a7557);
        g.fill(x+3,y+3,x+imageWidth-3,y+imageHeight-3,0xff343e46);
        g.fill(x+5,y+5,x+imageWidth-5,y+17,0xff202830);g.fill(x+5,y+19,x+128,y+155,0xff38444e);
        g.fill(x+132,y+19,x+imageWidth-5,y+155,0xff3d4952);g.fill(x+5,y+158,x+imageWidth-5,y+imageHeight-5,0xff38444e);
        for(var slot:menu.slots){
            int a=x+slot.x,b=y+slot.y;boolean result=slot==menu.getSlot(Alchemy.OUTPUT)||slot==menu.getSlot(Alchemy.RETURN);
            g.fill(a-1,b-1,a+17,b+17,result?GOLD:0xff82949d);g.fill(a,b,a+16,b+16,result?0xff514734:0xff21282e);
        }
    }
    @Override protected void renderLabels(GuiGraphics g,int mx,int my){
        g.drawString(font,title,8,6,TEXT,false);String lv=menu.level()>0?"Alchemy Lv. "+menu.level():"Alchemy disabled";
        g.drawString(font,lv,imageWidth-8-font.width(lv),6,GOLD,false);
        String pageLabel=(page+1)+"/"+Math.max(1,(filtered.size()+ROWS-1)/ROWS);g.drawString(font,pageLabel,66-font.width(pageLabel)/2,141,MUTED,false);
        if(filtered.isEmpty())g.drawString(font,"Load a reagent",14,63,MUTED,false);
        var r=menu.recipe();g.drawString(font,font.plainSubstrByWidth(r.label(),155),136,23,GOLD,false);
        g.drawString(font,"Ingredients (any order)",136,35,MUTED,false);
        for(int j=0;j<r.ingredients().size();j++){
            var i=r.ingredients().get(j);g.drawString(font,font.plainSubstrByWidth(i.count()+" x "+i.label(),95),136,66+j*9,TEXT,false);
        }
        g.drawString(font,"Result",231,73,MUTED,false);g.drawString(font,"Return",265,73,MUTED,false);
        if(menu.quality()>=0){
            g.drawString(font,"Quality "+MiningProficiency.speedLabel(menu.quality()),136,103,GREEN,false);
            var effects=r.effects(menu.quality());
            for(int i=0;i<effects.size();i++)g.drawString(font,font.plainSubstrByWidth(effects.get(i).description(),155),136,113+i*10,TEXT,false);
        }else{
            String msg=switch(menu.status()){case READY->"Ready";case DISABLED->"Action disabled";case MISSING_INGREDIENTS->"Add listed ingredients";
                case OUTPUT_BLOCKED->"Collect potion";case RETURN_BLOCKED->"Collect empty bottle";case UNAVAILABLE->"Table/input unavailable";};
            g.drawString(font,font.plainSubstrByWidth(msg,155),136,113,MUTED,false);
            g.drawString(font,r.splash()?"Retains potion grade":r.returnedBottles()>0?"Returns empty bottle":"Extract supplies bottle",136,125,TEXT,false);
        }
        g.drawString(font,playerInventoryTitle,8,160,MUTED,false);
    }
}
