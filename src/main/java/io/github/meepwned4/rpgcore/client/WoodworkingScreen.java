package io.github.meepwned4.rpgcore.client;

import io.github.meepwned4.rpgcore.core.MiningProficiency;
import io.github.meepwned4.rpgcore.core.MaterialQuality;
import io.github.meepwned4.rpgcore.core.Woodworking;
import io.github.meepwned4.rpgcore.menu.WoodworkingMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.EnumMap;

/** Compact, original workshop panel. Slots and recipe previews synchronize through the vanilla menu. */
final class WoodworkingScreen extends AbstractContainerScreen<WoodworkingMenu> {
    private static final int TEXT=0xfff4e5cd, MUTED=0xffb9ac9a, GOLD=0xffedbd71;
    private static final String[] SHORT={"Saw x4","Beam","Haft","Shaft x2","Stave","Staff","Fit x2","Bow"};
    private static final String[] NEEDS={"One log","One log","Board or plank","Board or plank",
            "Squared beam","Squared beam","Board or plank","Bow stave + 3 string"};
    private final EnumMap<Woodworking.Operation,Button> buttons=new EnumMap<>(Woodworking.Operation.class);
    WoodworkingScreen(WoodworkingMenu menu,Inventory inventory,Component title){
        super(menu,inventory,title);
        imageWidth=WoodworkingMenu.WIDTH;imageHeight=WoodworkingMenu.HEIGHT;
    }
    @Override protected void init(){
        super.init();
        buttons.clear();
        for(var operation:Woodworking.Operation.values()){
            int i=operation.ordinal();
            var button=addRenderableWidget(Button.builder(Component.literal(SHORT[i]),b->{
                if(minecraft!=null&&minecraft.gameMode!=null&&menu.active(i))
                    minecraft.gameMode.handleInventoryButtonClick(menu.containerId,i);
            }).bounds(leftPos+8+(i%4)*53,topPos+54+(i/4)*20,50,18).build());
            buttons.put(operation,button);
        }
        updateButtons();
    }
    @Override protected void containerTick(){super.containerTick();updateButtons();}
    private void updateButtons(){
        for(var e:buttons.entrySet()){
            var op=e.getKey();
            int i=op.ordinal();
            Button button=e.getValue();
            button.active=menu.active(i);
            String message=op.label()+" — "+NEEDS[i]+"; woodworking kit required.\nOutput: "+op.count();
            if(menu.workmanship(i)>=0){
                String grade=menu.quality(i)<0?"Ungraded source":new MaterialQuality.Value("rpg_core:preview",menu.quality(i)).grade().label()
                        +" ("+MiningProficiency.speedLabel(menu.quality(i))+")";
                message+="\nWorkmanship: "+MiningProficiency.speedLabel(menu.workmanship(i))+"\nMaterial quality: "+grade
                        +"\nTool wear: "+menu.wear(i);
                if(menu.durability(i)>0)message+="\nBow durability: "+menu.durability(i);
                if(!button.active)message+="\nCollect incompatible/full output first.";
            }
            button.setTooltip(Tooltip.create(Component.literal(message)));
        }
    }
    @Override public void render(GuiGraphics graphics,int mouseX,int mouseY,float partialTick){
        super.render(graphics,mouseX,mouseY,partialTick);
        renderTooltip(graphics,mouseX,mouseY);
    }
    @Override protected void renderBg(GuiGraphics g,float partialTick,int mouseX,int mouseY){
        int x=leftPos,y=topPos;
        g.fill(x,y,x+imageWidth,y+imageHeight,0xff271f1c);
        g.fill(x+1,y+1,x+imageWidth-1,y+imageHeight-1,0xff9c7650);
        g.fill(x+3,y+3,x+imageWidth-3,y+imageHeight-3,0xff382b25);
        g.fill(x+5,y+5,x+imageWidth-5,y+17,0xff241f1d);
        g.fill(x+5,y+19,x+imageWidth-5,y+51,0xff49372c);
        g.fill(x+5,y+94,x+imageWidth-5,y+114,0xff241f1d);
        g.fill(x+5,y+115,x+imageWidth-5,y+imageHeight-5,0xff49372c);
        for(var slot:menu.slots){
            int sx=x+slot.x,sy=y+slot.y;
            boolean output=slot==menu.getSlot(WoodworkingMenu.OUTPUT);
            g.fill(sx-1,sy-1,sx+17,sy+17,output?GOLD:0xff967557);
            g.fill(sx,sy,sx+16,sy+16,output?0xff493f29:0xff201b19);
        }
    }
    @Override protected void renderLabels(GuiGraphics g,int mouseX,int mouseY){
        g.drawString(font,title,8,6,TEXT,false);
        String level=menu.level()>0?"Lv. "+menu.level():"Untrained";
        g.drawString(font,level,imageWidth-8-font.width(level),6,GOLD,false);
        String[] labels={"Timber","Kit","String","Output"};
        for(int i=0;i<labels.length;i++)g.drawString(font,labels[i],32+56*i-font.width(labels[i])/2,21,MUTED,false);
        String status=menu.getSlot(WoodworkingMenu.OUTPUT).hasItem()?"Collect finished stock from Output."
                :menu.getSlot(WoodworkingMenu.STOCK).hasItem()?"Choose an available operation."
                :"Insert timber and a woodworking kit.";
        g.drawString(font,status,9,96,TEXT,false);
        g.drawString(font,playerInventoryTitle,9,106,MUTED,false);
    }
}
