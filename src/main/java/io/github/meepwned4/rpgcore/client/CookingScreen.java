package io.github.meepwned4.rpgcore.client;

import io.github.meepwned4.rpgcore.core.*;
import io.github.meepwned4.rpgcore.menu.CookingMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import java.util.*;

final class CookingScreen extends AbstractContainerScreen<CookingMenu> {
    private static final int TEXT=0xffeee3cf, MUTED=0xffbbae99, GOLD=0xffe6ba78, GREEN=0xff9acd87;
    private static final int ROWS=6;
    private final Button[] choices=new Button[ROWS];
    private Button prev,next,filter,cook,all;
    private int page,category;
    private List<Integer> filtered=List.of();
    CookingScreen(CookingMenu menu,Inventory inventory,Component title){super(menu,inventory,title);imageWidth=CookingMenu.WIDTH;imageHeight=CookingMenu.HEIGHT;}
    private void send(int id){if(minecraft!=null&&minecraft.gameMode!=null)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,id);}
    @Override protected void init(){
        super.init();
        filter=addRenderableWidget(Button.builder(Component.literal("All recipes"),b->{category=(category+1)%(Cooking.Method.values().length+2);page=0;rebuild();}).bounds(leftPos+8,topPos+21,116,16).build());
        for(int i=0;i<ROWS;i++){
            final int row=i;
            choices[i]=addRenderableWidget(Button.builder(Component.empty(),b->{int j=page*ROWS+row;if(j<filtered.size())send(filtered.get(j));})
                    .bounds(leftPos+8,topPos+39+i*16,116,15).build());
        }
        prev=addRenderableWidget(Button.builder(Component.literal("<"),b->{if(page>0){page--;update();}}).bounds(leftPos+8,topPos+137,22,16).build());
        next=addRenderableWidget(Button.builder(Component.literal(">"),b->{if((page+1)*ROWS<filtered.size()){page++;update();}}).bounds(leftPos+102,topPos+137,22,16).build());
        cook=addRenderableWidget(Button.builder(Component.literal("Prepare batch"),b->{if(menu.active())send(CookingMenu.COOK_BUTTON);}).bounds(leftPos+136,topPos+137,101,16).build());
        all=addRenderableWidget(Button.builder(Component.literal("Cook all"),b->{if(menu.active())send(CookingMenu.BATCH_BUTTON);}).bounds(leftPos+240,topPos+137,62,16).build());
        all.setTooltip(Tooltip.create(Component.literal("Up to 16 batches. Stops when ingredients, fuel, or compatible output space runs out.")));
        rebuild();
    }
    private void rebuild(){
        var indices=new ArrayList<Integer>();
        for(int i=0;i<CookingCatalog.RECIPES.size();i++)if(category==0||category==1&&CookingCatalog.RECIPES.get(i).enchanted()||category>=2&&CookingCatalog.RECIPES.get(i).method()==Cooking.Method.values()[category-2])indices.add(i);
        filtered=List.copyOf(indices);update();
    }
    @Override protected void containerTick(){super.containerTick();update();}
    private void update(){
        if(filter==null)return;
        filter.setMessage(Component.literal(category==0?"All recipes":category==1?"Enchanted meals":Cooking.Method.values()[category-2].label()));
        for(int i=0;i<ROWS;i++){
            int j=page*ROWS+i;var b=choices[i];b.visible=j<filtered.size();
            if(!b.visible)continue;
            int index=filtered.get(j);var r=CookingCatalog.RECIPES.get(index);
            b.active=true;b.setMessage(Component.literal(font.plainSubstrByWidth((index==menu.selected()?"* ":"")+(r.enchanted()?"+ ":"")+r.label(),106)));
            StringBuilder tip=new StringBuilder(r.label()).append("\nOutput: ").append(r.count()).append(" x ").append(name(r.output()));
            for(var ingredient:r.ingredients()){
                tip.append("\n").append(ingredient.count()).append(" x ").append(ingredient.label());
                if(ingredient.ids().size()>1)tip.append(" (any of: ").append(String.join(", ",ingredient.ids().stream().map(CookingScreen::name).toList())).append(")");
            }
            for(var infusion:r.magic())tip.append("\n").append(infusion.kind().label()).append(" I: ").append(infusion.minimumSeconds()).append("-").append(infusion.maximumSeconds()).append("s");
            if(r.heat()>0)tip.append("\nHeat: ").append(r.heat()).append(" fuel units");
            b.setTooltip(Tooltip.create(Component.literal(tip.toString())));
        }
        prev.active=page>0;next.active=(page+1)*ROWS<filtered.size();
        cook.active=menu.active();all.active=menu.active();cook.setMessage(Component.literal(menu.recipe().method().label()+" x"+menu.recipe().count()));
        if(menu.recipe().enchanted()){
            StringBuilder tip=new StringBuilder("Granted when the meal is consumed");
            if(menu.quality()>=0)for(var e:EnchantedCuisine.effects(menu.recipe(),menu.quality()))tip.append("\n").append(e.description());
            else for(var i:menu.recipe().magic())tip.append("\n").append(i.kind().label()).append(" I: ").append(i.minimumSeconds()).append("-").append(i.maximumSeconds()).append("s");
            cook.setTooltip(Tooltip.create(Component.literal(tip.toString())));
        }else cook.setTooltip(Tooltip.create(Component.literal("Complete one batch")));

    }
    private static String name(String id){return id.substring(id.indexOf(':')+1).replace("cook_","").replace("meal_","").replace('_',' ');}
    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float partial){super.render(g,mouseX,mouseY,partial);renderTooltip(g,mouseX,mouseY);}
    @Override protected void renderBg(GuiGraphics g,float partial,int mouseX,int mouseY){
        int x=leftPos,y=topPos;
        g.fill(x,y,x+imageWidth,y+imageHeight,0xff29241e);g.fill(x+1,y+1,x+imageWidth-1,y+imageHeight-1,0xff8c704f);
        g.fill(x+3,y+3,x+imageWidth-3,y+imageHeight-3,0xff332a22);
        g.fill(x+5,y+5,x+imageWidth-5,y+17,0xff24201b);g.fill(x+5,y+19,x+128,y+155,0xff40352a);
        g.fill(x+132,y+19,x+imageWidth-5,y+155,0xff493a2b);g.fill(x+5,y+158,x+imageWidth-5,y+imageHeight-5,0xff40352a);
        for(var slot:menu.slots){
            int a=x+slot.x,b=y+slot.y;
            boolean result=slot==menu.getSlot(Cooking.OUTPUT)||slot==menu.getSlot(Cooking.REMAINDER);
            g.fill(a-1,b-1,a+17,b+17,result?GOLD:0xff947654);g.fill(a,b,a+16,b+16,result?0xff493f29:0xff201a16);
        }
    }
    @Override protected void renderLabels(GuiGraphics g,int mouseX,int mouseY){
        g.drawString(font,title,8,6,TEXT,false);String lv=menu.level()>0?"Cooking Lv. "+menu.level():"Cooking disabled";
        g.drawString(font,lv,imageWidth-8-font.width(lv),6,GOLD,false);
        String p=(page+1)+"/"+Math.max(1,(filtered.size()+ROWS-1)/ROWS);g.drawString(font,p,66-font.width(p)/2,141,MUTED,false);
        var r=menu.recipe();
        g.drawString(font,font.plainSubstrByWidth(r.label(),166),136,23,GOLD,false);
        g.drawString(font,"Ingredients (any order)",136,35,MUTED,false);g.drawString(font,"Fuel",260,35,MUTED,false);
        for(int j=0;j<r.ingredients().size();j++){
            var i=r.ingredients().get(j);String s=i.count()+" x "+i.label();g.drawString(font,font.plainSubstrByWidth(s,112),136,66+j*9,TEXT,false);
        }
        g.drawString(font,"Meal",250,73,MUTED,false);g.drawString(font,"Return",274,73,MUTED,false);
        if(menu.quality()>=0){
            String q="Quality "+MiningProficiency.speedLabel(menu.quality())+(r.enchanted()?" | Enchanted":"");g.drawString(font,q,136,113,GREEN,false);
            if(r.edible())g.drawString(font,"Hunger "+menu.nutrition()+" | Sat. "+String.format(Locale.ROOT,"%.1f",2*menu.nutrition()*menu.saturation()/10000.0),136,124,TEXT,false);
            else g.drawString(font,"Prepared ingredient | Fuel "+menu.fuel(),136,124,TEXT,false);
        }else{
            String msg=switch(menu.status()){
                case READY->"Ready";case DISABLED->"Cooking action disabled";case MISSING_INGREDIENTS->"Add listed ingredients";
                case NEED_FUEL->"Add fuel ("+r.heat()+" heat units)";case OUTPUT_BLOCKED->"Collect meal output";
                case RETURN_BLOCKED->"Collect empty containers";case UNAVAILABLE->"Kitchen unavailable";
            };
            g.drawString(font,font.plainSubstrByWidth(msg,164),136,115,MUTED,false);
            g.drawString(font,r.heat()==0?"No fuel needed":"Heat required: "+r.heat(),136,125,TEXT,false);
        }
        g.drawString(font,playerInventoryTitle,8,160,MUTED,false);
    }
}
