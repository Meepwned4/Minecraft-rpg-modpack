package io.github.meepwned4.rpgcore.client;

import io.github.meepwned4.rpgcore.core.*;
import io.github.meepwned4.rpgcore.menu.SmithingMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import java.util.*;

final class SmithingScreen extends AbstractContainerScreen<SmithingMenu>{
    private static final int TEXT=0xfff4ead8,MUTED=0xffc8bdaf,ACCENT=0xffe7a85d;
    private final List<Button> buttons=new ArrayList<>();
    private Button recipeGuide;
    private int recipeIndex;

    SmithingScreen(SmithingMenu menu,Inventory inv,Component title){
        super(menu,inv,title);imageWidth=SmithingMenu.WIDTH;imageHeight=SmithingMenu.HEIGHT;
    }
    @Override protected void init(){
        super.init();buttons.clear();
        for(int i=0;i<menu.operations().size();i++){
            int index=i;var op=menu.operations().get(i);int layout=SmithingWork.workOperation(op)?i-9:i;
            buttons.add(addRenderableWidget(Button.builder(Component.literal(op.label()),b->{
                if(minecraft!=null&&minecraft.gameMode!=null&&menu.active(index))minecraft.gameMode.handleInventoryButtonClick(menu.containerId,index);
            }).bounds(leftPos+8+layout%3*72,topPos+54+layout/3*20,70,18).build()));
        }
        if(menu.station()==Smithing.Station.FORGE){
            addRenderableWidget(Button.builder(Component.literal("< Alloy"),b->{recipeIndex=Math.floorMod(recipeIndex-1,SmithingCatalog.ALLOYS.size());updateGuide();})
                    .bounds(leftPos+8,topPos+114,70,18).build());
            recipeGuide=addRenderableWidget(Button.builder(Component.literal("Recipe"),b->{recipeIndex=(recipeIndex+1)%SmithingCatalog.ALLOYS.size();updateGuide();})
                    .bounds(leftPos+80,topPos+114,70,18).build());
            addRenderableWidget(Button.builder(Component.literal("Alloy >"),b->{recipeIndex=(recipeIndex+1)%SmithingCatalog.ALLOYS.size();updateGuide();})
                    .bounds(leftPos+152,topPos+114,70,18).build());
            updateGuide();
        }
        update();
    }
    private void updateGuide(){
        if(recipeGuide==null)return;
        var recipe=SmithingCatalog.ALLOYS.get(recipeIndex);
        recipeGuide.setMessage(Component.literal("Recipe "+(recipeIndex+1)+"/"+SmithingCatalog.ALLOYS.size()));
        var out=Smithing.metal(recipe.metal()).orElseThrow();
        var text=new StringBuilder(recipe.count()+" x "+out.id().replace('_',' ')+" ingot");
        int required=Smithing.refineHeat(out),count=0;
        for(var e:new TreeMap<>(recipe.ingredients()).entrySet()){
            text.append("\n").append(e.getValue()).append(" x ").append(e.getKey().split(":",2)[1].replace('_',' '));
            required=Math.max(required,Smithing.inputMetal(e.getKey()).map(Smithing::refineHeat).orElse(0));
            count+=e.getValue();
        }
        text.append("\nFuel: ").append((count+2)/3).append(" at ").append(required).append("+ heat");
        recipeGuide.setTooltip(Tooltip.create(Component.literal(text.toString())));
    }
    @Override protected void containerTick(){super.containerTick();update();}
    private String needs(Smithing.Operation op){
        return switch(op){
            case REFINE->"Raw metal or mined ore in A/B/C + fuel. Up to 8 ingots per batch; one fuel per ingot.";
            case ALLOY->"Required ingot/additive ratio in A/B/C + fuel.";
            case HEAT_ONE->"Heat one billet, or reheat an unfinished workpiece (1-2 fuel).";
            case HEAT_TWO,HEAT_THREE->"Matching metal ingots or billets across A/B/C + one fuel per billet.";
            case COOL->"Up to three billets, other slots empty. No XP.";
            case WARM->"Warm one quenched component into its tempering range using one fuel.";
            case POUR->"Matching reusable mold + ingots + sufficiently hot fuel. Mold wears.";
            case COOL_CAST->"Water bucket rapidly cools the blank; lowers workmanship. Returns bucket.";
            case DEMOLD->"Open a sufficiently cooled cast blank. XP only on completion.";
            case QUENCH_WATER->"Hot untreated hardenable component + water bucket. Harder but more brittle.";
            case QUENCH_OIL->"Hot untreated hardenable component + oil. Gentler hardening.";
            case TEMPER->"Warm a quenched component at the forge, then temper to improve durability.";
            case ANNEAL->"Controlled cooling of hot unquenched stock; tougher but softer.";
            case HELMET,CHESTPLATE,LEGGINGS,BOOTS,SHIELD->{
                var req=SmithingMetallurgy.ARMOR.get(op);
                yield req.plates()+" matching plates + "+req.fittings()+" matching fittings + "+req.padding()+(req.wooden()?" wooden boards":" leather")+" + hammer.";
            }
            case ASSEMBLE->"One shaped blade/head + one shaped wooden haft + hammer.";
            case REPAIR->"Damaged forged equipment + matching ingot + hammer.";
            case DRAW->"Draw metal to the length target. Avoid exceeding the target.";
            case SPREAD->"Spread metal to the width target. Choose force carefully.";
            case PUNCH->"Open the socket or hole required by the shape.";
            case TURN->"Turn stock to the other face before the next blow.";
            case FORCE->"Toggle heavy blows (2-3 units) or light taps (1 unit).";
            case DRESS->"Planish surface defects with heat and hammer wear. Permanent strain remains.";
            case FINISH->"Complete the component once all geometry targets are reached. Grants XP once.";
            default->"Start a workpiece: "+op.input()+" matching hot billets across A/B/C + hammer.";
        };
    }
    private void update(){
        for(int i=0;i<buttons.size();i++){
            var op=menu.operations().get(i);var b=buttons.get(i);
            boolean workMode=menu.station()==Smithing.Station.ANVIL&&menu.hasWorkpiece();
            b.visible=menu.station()==Smithing.Station.FORGE||SmithingWork.workOperation(op)==workMode;
            b.active=b.visible&&menu.active(i);
            if(op==Smithing.Operation.FORCE)b.setMessage(Component.literal(menu.heavy()?"Heavy":"Light"));
            String s=op.label()+"\n"+needs(op);
            if(op==Smithing.Operation.REFINE&&menu.refiningStock().isPresent()){
                var raw=menu.refiningStock().orElseThrow();
                s+="\n"+raw.ingotsPerItem()+" x "+raw.output().split(":",2)[1].replace('_',' ')+" per ore."
                        +"\nFuel heat: "+menu.heat()+"/"+menu.required();
                if(!b.active&&menu.resultCount(i)==0)s+=menu.heat()<menu.required()?"\nAdd hotter fuel (coal, coke or blaze powder).":"\nNeed enough fuel for the ore.";
            }
            if(menu.resultCount(i)>0){
                s+="\nOutput: "+menu.resultCount(i)+" × "+menu.resultMetal(i);
                if(menu.quality(i)>=0)s+="\nMaterial grade: "+new MaterialQuality.Value("rpg_core:preview",menu.quality(i)).grade().label();
                else s+="\nUngraded source";
                if(menu.workmanship(i)>=0)s+="\nWorkmanship: "+MiningProficiency.speedLabel(menu.workmanship(i));
                if(menu.wear(i)>0)s+="\nHammer wear: "+menu.wear(i);
                if(menu.durability(i)>0)s+="\nDurability: "+menu.durability(i);
                if(!b.active)s+="\nBlocked: check output, heat, hammer, or action recovery.";
            }
            b.setTooltip(Tooltip.create(Component.literal(s)));
        }
    }
    @Override protected void renderBg(GuiGraphics g,float partial,int mx,int my){
        int x=leftPos,y=topPos;
        g.fill(x,y,x+imageWidth,y+imageHeight,0xff25201f);
        g.fill(x+1,y+1,x+imageWidth-1,y+imageHeight-1,0xff8d7770);
        g.fill(x+3,y+3,x+imageWidth-3,y+imageHeight-3,0xff383235);
        g.fill(x+5,y+5,x+imageWidth-5,y+18,0xff282428);
        g.fill(x+5,y+20,x+imageWidth-5,y+51,0xff494143);
        g.fill(x+5,y+115,x+imageWidth-5,y+179,0xff2b2528);
        g.fill(x+5,y+180,x+imageWidth-5,y+imageHeight-5,0xff494143);
        for(var slot:menu.slots)if(slot.isActive()){
            int sx=x+slot.x,sy=y+slot.y;boolean output=slot==menu.getSlot(SmithingMenu.OUTPUT);
            g.fill(sx-1,sy-1,sx+17,sy+17,output?ACCENT:0xff8b7772);
            g.fill(sx,sy,sx+16,sy+16,output?0xff493f29:0xff231f23);
        }
        if(menu.hasWorkpiece()&&menu.station()==Smithing.Station.ANVIL){
            // Three live geometry measurements, plus an abstract shape that grows with the blows.
            for(int i=0;i<3;i++){
                int gy=y+127+10*i,goal=menu.target(i),fill=goal==0?67:67*menu.geometry(i)/goal;
                g.fill(x+58,gy,x+125,gy+5,0xff4c403e);
                g.fill(x+58,gy,x+58+fill,gy+5,goal==menu.geometry(i)?0xff8eb18e:ACCENT);
            }
            int px=x+165,py=y+132;
            int length=8+26*menu.geometry(0)/Math.max(1,menu.target(0)),width=5+12*menu.geometry(1)/Math.max(1,menu.target(1));
            int tint=menu.heat()>=menu.required()?0xffdf9351:0xff96929a;
            g.fill(px-length/2-1,py-width/2-1,px+length/2+1,py+width/2+1,0xff151317);
            g.fill(px-length/2,py-width/2,px+length/2,py+width/2,tint);
            g.fill(px-length/2+1,py-width/2+1,px+length/2-1,py-width/2+3,0xffd5c2aa);
            if(menu.geometry(2)>0){int hole=1+3*menu.geometry(2)/Math.max(1,menu.target(2));g.fill(px-hole,py-hole,px+hole,py+hole,0xff2b2528);}
        }
        if(menu.required()>0){
            int w=(int)Math.min(100,(long)menu.heat()*100/menu.required());
            g.fill(x+8,y+173,x+108,y+176,0xff473334);g.fill(x+8,y+173,x+8+w,y+176,menu.heat()>=menu.required()?0xfff39f48:0xffab5d49);
        }
    }
    @Override protected void renderLabels(GuiGraphics g,int mx,int my){
        g.drawString(font,title,8,7,TEXT,false);String lv=menu.level()>0?"Lv. "+menu.level():"Untrained";
        g.drawString(font,lv,imageWidth-8-font.width(lv),7,ACCENT,false);
        String[] labels=switch(menu.station()){
            case FORGE->new String[]{"Metal A","B","C","Fuel","Output"};
            case ANVIL->new String[]{"Stock A","B","C","Hammer","Output"};
            case CASTING->new String[]{"Stock","Mold/water","","Fuel","Output"};
            case TREATMENT->new String[]{"Stock","Liquid","","","Output"};
            case ARMORER->new String[]{"Plate","Fittings","Lining","Hammer","Output"};
        };
        int[] centers={26,66,106,146,204};
        for(int i=0;i<labels.length;i++)g.drawString(font,labels[i],centers[i]-font.width(labels[i])/2,22,MUTED,false);
        if(menu.hasWorkpiece()&&menu.station()==Smithing.Station.ANVIL){
            g.drawString(font,menu.workpieceName()+" | Face "+(menu.face()+1)+(menu.lastFace()==menu.face()?" (turn)":"")+
                    " | Blow "+menu.impactSize(),8,114,TEXT,false);
            String[] name={"Length","Width","Socket"};
            for(int i=0;i<3;i++){
                g.drawString(font,name[i],8,125+10*i,MUTED,false);
                g.drawString(font,menu.geometry(i)+"/"+menu.target(i),128,125+10*i,TEXT,false);
            }
            g.drawString(font,"Flaws "+menu.defects()+" / Strain "+menu.strain(),8,153,MUTED,false);
            String h=menu.heat()<menu.required()?"Reheat":menu.readyTicks()>0?"Recovering":"Ready";
            g.drawString(font,h,170,153,menu.heat()<menu.required()?0xffe09486:ACCENT,false);
        }else{
            String status=menu.getSlot(SmithingMenu.OUTPUT).hasItem()?"Collect finished stock from Output.":switch(menu.station()){
                case FORGE->menu.refiningStock().isPresent()?"Smelt ore with fuel.":"Ore + fuel: Smelt. Hover alloy recipe.";
                case ANVIL->"Choose a shape to begin forging.";
                case CASTING->"Pour ingots, cool the blank, then demold.";
                case TREATMENT->"Reheat shaped parts at Forge before treatment.";
                case ARMORER->"Cold plates + fittings + lining + hammer.";
            };
            if(minecraft!=null&&minecraft.player!=null&&(minecraft.player.isCreative()||minecraft.player.isSpectator()))
                status="Use Survival or Adventure to work metal.";
            int sy=menu.station()==Smithing.Station.FORGE?137:117;
            g.drawString(font,status,8,sy,TEXT,false);
            if(menu.station()==Smithing.Station.ANVIL){
                g.drawString(font,"Hot billets in A/B/C. Work in Stock A.",8,132,MUTED,false);
                g.drawString(font,"Use B for haft or repair ingot.",8,145,MUTED,false);
            }
            if(menu.hasWorkpiece())g.drawString(font,"Heat 1 preserves the unfinished shape.",8,sy+12,MUTED,false);
            if(menu.station()==Smithing.Station.CASTING)g.drawString(font,"Natural cooling or water-assisted cooling.",8,132,MUTED,false);
            if(menu.station()==Smithing.Station.TREATMENT)g.drawString(font,"Warm quenched parts for tempering.",8,132,MUTED,false);
            if(menu.station()==Smithing.Station.ARMORER)g.drawString(font,"Shields use two shaped boards as lining.",8,132,MUTED,false);
        }
        if(menu.required()>0)g.drawString(font,(menu.station()==Smithing.Station.CASTING?"Cool ":"Heat ")+menu.heat()+"/"+menu.required(),112,171,MUTED,false);
    }
    @Override public void render(GuiGraphics g,int mx,int my,float partial){super.render(g,mx,my,partial);renderTooltip(g,mx,my);}
}
