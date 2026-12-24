package io.github.meepwned4.rpgcore.client;

import io.github.meepwned4.rpgcore.core.*;
import io.github.meepwned4.rpgcore.item.HerbalItems;
import io.github.meepwned4.rpgcore.menu.HerbalMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import java.util.*;

final class HerbalScreen extends AbstractContainerScreen<HerbalMenu> {
    private static final int TEXT=0xffeae6d2,MUTED=0xffb8c5ae,GOLD=0xffc8ac78,GREEN=0xff9acd87,ROWS=6;
    private final Button[] rows=new Button[ROWS];
    private Button previous,next,filter,work,all;
    private int page,category;
    private List<Integer> filtered=List.of();
    HerbalScreen(HerbalMenu menu,Inventory inventory,Component title){super(menu,inventory,title);imageWidth=HerbalMenu.WIDTH;imageHeight=HerbalMenu.HEIGHT;}
    private void send(int id){if(minecraft!=null&&minecraft.gameMode!=null)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,id);}
    @Override protected void init(){
        super.init();
        filter=addRenderableWidget(Button.builder(Component.literal("All preparations"),b->{category=(category+1)%(Herbalism.Method.values().length+2);page=0;rebuild();}).bounds(leftPos+8,topPos+21,116,16).build());
        for(int i=0;i<ROWS;i++){
            final int row=i;rows[i]=addRenderableWidget(Button.builder(Component.empty(),b->{int j=page*ROWS+row;if(j<filtered.size())send(filtered.get(j));})
                    .bounds(leftPos+8,topPos+39+i*16,116,15).build());
        }
        previous=addRenderableWidget(Button.builder(Component.literal("<"),b->{if(page>0){page--;update();}}).bounds(leftPos+8,topPos+137,22,16).build());
        next=addRenderableWidget(Button.builder(Component.literal(">"),b->{if((page+1)*ROWS<filtered.size()){page++;update();}}).bounds(leftPos+102,topPos+137,22,16).build());
        work=addRenderableWidget(Button.builder(Component.literal("Prepare"),b->{if(menu.active())send(HerbalMenu.WORK_BUTTON);}).bounds(leftPos+136,topPos+137,91,16).build());
        all=addRenderableWidget(Button.builder(Component.literal("Make all"),b->{if(menu.active())send(HerbalMenu.BATCH_BUTTON);}).bounds(leftPos+230,topPos+137,62,16).build());
        all.setTooltip(Tooltip.create(Component.literal("Up to 16 batches; stops when ingredients or compatible output space run out.")));
        rebuild();
    }
    private void rebuild(){
        Set<String> loaded=new HashSet<>();if(category==1)for(int i=0;i<Herbalism.INPUTS;i++)if(menu.getSlot(i).hasItem())loaded.add(HerbalItems.id(menu.getSlot(i).getItem()));
        var list=new ArrayList<Integer>();
        for(int i=0;i<HerbalCatalog.RECIPES.size();i++){
            var r=HerbalCatalog.RECIPES.get(i);
            if(category==0||category==1&&r.ingredients().stream().anyMatch(x->x.graded()&&loaded.contains(x.item()))
                    ||category>=2&&r.method()==Herbalism.Method.values()[category-2])list.add(i);
        }
        filtered=List.copyOf(list);page=Math.max(0,Math.min(page,(filtered.size()-1)/ROWS));update();
    }
    @Override protected void containerTick(){super.containerTick();if(category==1&&filter!=null)rebuild();else update();}
    private void update(){
        if(filter==null)return;
        filter.setMessage(Component.literal(category==0?"All preparations":category==1?"Loaded reagents":Herbalism.Method.values()[category-2].label()));
        for(int i=0;i<ROWS;i++){
            int j=page*ROWS+i;var b=rows[i];b.visible=j<filtered.size();if(!b.visible)continue;
            int index=filtered.get(j);var r=HerbalCatalog.RECIPES.get(index);
            b.setMessage(Component.literal(font.plainSubstrByWidth((index==menu.selected()?"* ":"")+r.label(),106)));
            StringBuilder tip=new StringBuilder(r.label()).append("\nAffinity: ").append(r.affinity());
            for(var ingredient:r.ingredients())tip.append("\n").append(ingredient.count()).append(" x ").append(ingredient.label());
            if(r.returned()!=null)tip.append("\nReturns empty container");
            if(r.remedy()!=Herbalism.Remedy.NONE)tip.append("\n").append(r.remedy().label());
            b.setTooltip(Tooltip.create(Component.literal(tip.toString())));
        }
        previous.active=page>0;next.active=(page+1)*ROWS<filtered.size();
        work.active=menu.active();all.active=menu.active();work.setMessage(Component.literal(menu.recipe().method().label()+" x1"));
    }
    @Override public void render(GuiGraphics g,int mx,int my,float partial){super.render(g,mx,my,partial);renderTooltip(g,mx,my);}
    @Override protected void renderBg(GuiGraphics g,float partial,int mx,int my){
        int x=leftPos,y=topPos;g.fill(x,y,x+imageWidth,y+imageHeight,0xff222d24);g.fill(x+1,y+1,x+imageWidth-1,y+imageHeight-1,0xff817a50);
        g.fill(x+3,y+3,x+imageWidth-3,y+imageHeight-3,0xff303d2f);
        g.fill(x+5,y+5,x+imageWidth-5,y+17,0xff1f2a20);g.fill(x+5,y+19,x+128,y+155,0xff394837);
        g.fill(x+132,y+19,x+imageWidth-5,y+155,0xff3b4a35);g.fill(x+5,y+158,x+imageWidth-5,y+imageHeight-5,0xff394837);
        for(var slot:menu.slots){
            int a=x+slot.x,b=y+slot.y;boolean result=slot==menu.getSlot(Herbalism.OUTPUT)||slot==menu.getSlot(Herbalism.RETURN);
            g.fill(a-1,b-1,a+17,b+17,result?GOLD:0xff7b946d);g.fill(a,b,a+16,b+16,result?0xff514b2c:0xff1e2a20);
        }
    }
    @Override protected void renderLabels(GuiGraphics g,int mx,int my){
        g.drawString(font,title,8,6,TEXT,false);String lv=menu.level()>0?"Herbalism Lv. "+menu.level():"Herbalism disabled";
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
            g.drawString(font,"Quality "+MiningProficiency.speedLabel(menu.quality()),136,113,GREEN,false);
            String purpose=r.remedy()==Herbalism.Remedy.NONE?"Affinity: "+r.affinity():r.remedy().label()+" | Up to "+Herbalism.healing(r.remedy(),menu.quality())+" HP";
            g.drawString(font,font.plainSubstrByWidth(purpose,155),136,124,TEXT,false);
        }else{
            String msg=switch(menu.status()){case READY->"Ready";case DISABLED->"Action disabled";case MISSING_INGREDIENTS->"Add listed ingredients";
                case OUTPUT_BLOCKED->"Collect prepared output";case RETURN_BLOCKED->"Collect empty containers";case UNAVAILABLE->"Table unavailable";};
            g.drawString(font,font.plainSubstrByWidth(msg,155),136,115,MUTED,false);
            g.drawString(font,r.method()==Herbalism.Method.EXTRACT?"Water + bottle required":"No fuel or waiting",136,125,TEXT,false);
        }
        g.drawString(font,playerInventoryTitle,8,160,MUTED,false);
    }
}
