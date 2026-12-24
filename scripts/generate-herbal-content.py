#!/usr/bin/env python3
"""Original Herbalism resources from the existing farming and forestry identities."""
import argparse,io,json,random
from pathlib import Path
from PIL import Image,ImageDraw,ImageColor,ImageFont
root=Path(__file__).resolve().parents[1];res=root/'src/main/resources';a=res/'assets/rpg_core';d=res/'data/rpg_core'
args=argparse.ArgumentParser();args.add_argument('--check',action='store_true');check=args.parse_args().check
count=0
def write(p,b):
 global count
 count+=1;b=b.encode() if isinstance(b,str) else b
 if check:
  if not p.exists() or p.read_bytes()!=b:raise SystemExit(f'Out of date: {p.relative_to(root)}')
 else:p.parent.mkdir(parents=True,exist_ok=True);p.write_bytes(b)
def js(p,obj):write(p,json.dumps(obj,indent=2,ensure_ascii=False)+'\n')
def png(p,im):
 b=io.BytesIO();im.save(b,format='PNG');write(p,b.getvalue())
def shade(c,f):return tuple(max(0,min(255,round(x*f))) for x in ImageColor.getrgb(c))
def sprite(color,form,idx):
 im=Image.new('RGBA',(16,16));g=ImageDraw.Draw(im);dark,mid,light,bright=[shade(color,f) for f in (.45,.76,1,1.22)]
 if form=='powder':
  # Parchment packet with visible ground herb and distinct color seal.
  g.polygon([(2,7),(5,3),(11,3),(14,7),(13,13),(5,15),(2,12)],fill='#59442f')
  g.polygon([(3,7),(6,4),(11,4),(13,7),(12,12),(5,14),(3,11)],fill='#c3a67b')
  g.polygon([(4,8),(6,5),(10,5),(12,8),(10,11),(5,11)],fill=dark)
  rr=random.Random(118+idx)
  for _ in range(15):g.point((rr.randint(5,10),rr.randint(7,10)),fill=rr.choice([mid,light,bright]))
  g.line((4,12,11,12),fill='#efd6a0');g.rectangle((8,11,10,13),fill=light)
 elif form=='extract':
  g.polygon([(6,1),(9,1),(9,4),(12,7),(13,12),(11,14),(4,14),(2,12),(3,7),(6,4)],fill='#344757')
  g.polygon([(7,3),(8,3),(8,5),(11,8),(12,12),(10,13),(5,13),(3,12),(4,8),(7,5)],fill='#92b9b1')
  g.polygon([(4,9),(11,7),(12,11),(10,12),(5,12),(4,11)],fill=dark)
  g.polygon([(5,9),(10,8),(11,10),(9,11),(5,11)],fill=light);g.point((8,9),fill=bright)
  g.rectangle((6,1,9,2),fill='#bc9762');g.line((4,7,4,10),fill='#e0eff0')
  g.point((10,11),fill=bright)
 elif form=='guide':
  g.polygon([(3,2),(12,3),(13,13),(4,15),(1,12),(1,4)],fill='#3c2d1c')
  g.polygon([(2,4),(11,3),(12,12),(3,14)],fill='#9b7850');g.line((3,13,11,11),fill='#e4d5aa')
  g.line((4,10,9,5),fill='#395a3d',width=2);g.ellipse((4,5,7,8),fill='#8abc70');g.ellipse((7,7,10,10),fill='#467b44')
 else:
  if form=='heal':
   g.polygon([(2,5),(11,2),(14,5),(14,11),(5,14),(2,11)],fill='#68573c')
   g.polygon([(3,5),(11,3),(13,5),(13,10),(5,13),(3,10)],fill='#d9ccb1');g.line((3,8,12,5),fill='#a58f68',width=2)
   g.rectangle((7,7,8,10),fill=light);g.rectangle((6,8,9,9),fill=light)
  else:
   g.ellipse((2,6,13,14),fill='#58442b');g.ellipse((3,7,12,13),fill='#b09264');g.rectangle((4,5,11,10),fill=mid)
   g.ellipse((3,3,12,8),fill=dark);g.ellipse((4,4,11,7),fill=light);g.point((7,5),fill=bright);g.line((5,10,10,10),fill='#e0c9a5')
 return im
farm=json.loads((root/'scripts/farm_catalog.json').read_text());trees=json.loads((root/'scripts/magic_tree_catalog.json').read_text())
sources=[]
for t in farm:
 if 'herbal' in t['roles']:sources.append(dict(id=t['id'],raw='rpg_core:'+t['id'],label=t['name'],affinity=t['essence'],wild='rpg_core:'+t['id']+'_wild',color=t['color']))
for id,label,affinity,color in [('nether_wart','Nether Wart','base','#a33b4b'),('cocoa_beans','Cocoa','neutral','#a77b42'),('sweet_berries','Sweet Berry','restoration','#cf4464'),('glow_berries','Glow Berry','clarity','#eac16a')]:
 sources.append(dict(id=id,raw='minecraft:'+id,label=label,affinity=affinity,wild=None,color=color))
for t,affinity,color in zip(trees,['conduction','capacity','suppression','heat','resonance','corruption'],['#74c6a2','#c2b1f0','#718d91','#ed743d','#a2b9e4','#9c638c']):
 sources.append(dict(id=t['id']+'_resin',raw='rpg_core:'+t['id']+'_resin',label=t['name']+' Resin',affinity=affinity,wild=None,color=color))
q=lambda s:'rpg_core:'+s
langpath=a/'lang/en_us.json';lang=json.loads(langpath.read_text())
def item(name,label,img):
 png(a/'textures/item'/f'{name}.png',img);js(a/'models/item'/f'{name}.json',{'parent':'minecraft:item/generated','textures':{'layer0':q('item/'+name)}})
 lang['item.rpg_core.'+name]=label
font=ImageFont.load_default();atlas=Image.new('RGB',(530,46+len(sources)*36+146),'#1c2926');ad=ImageDraw.Draw(atlas)
ad.text((12,9),'HERBALISM / PREPARED REAGENTS',fill='#e8dfc4',font=font)
for x,title in [(12,'Source'),(248,'Powder'),(335,'Extract'),(425,'Affinity')]:ad.text((x,28),title,fill='#aabdaf',font=font)
def quote(s):return json.dumps(s,ensure_ascii=False)
lines=[]
for j,t in enumerate(sources):
 n=t['id'];powder='herb_'+n+'_powder';extract='herb_'+n+'_extract'
 p=sprite(t['color'],'powder',j);e=sprite(t['color'],'extract',j)
 item(powder,t['label']+' Powder',p);item(extract,t['label']+' Extract',e)
 t['powder']=q(powder);t['extract']=q(extract)
 lines.append('        new Source('+', '.join(quote(t[k]) if t[k] is not None else 'null' for k in ['raw','label','affinity','wild','powder','extract'])+')')
 y=46+j*36;ad.text((12,y+12),t['label'],fill='#e3dec9',font=font);ad.text((425,y+12),t['affinity'].title(),fill='#b7cebd',font=font)
 for x,img in [(258,p),(345,e)]:im=img.resize((32,32),Image.Resampling.NEAREST);atlas.paste(im,(x,y),im)
remedies=[('field_poultice','Field Poultice','HEAL',['herb_basil_powder','herb_chamomile_extract'],('minecraft:string','String'),'minecraft:glass_bottle','#77a56d','heal'),
 ('herbal_antidote','Herbal Antidote','CLEANSE',['herb_garlic_powder','herb_ginger_extract'],('minecraft:honeycomb','Honeycomb'),'minecraft:glass_bottle','#d0c28e','salve'),
 ('cooling_salve','Cooling Salve','EXTINGUISH',['herb_mint_powder','herb_lavender_extract'],('minecraft:honeycomb','Honeycomb'),'minecraft:glass_bottle','#82c2bf','salve')]
remedyLines=[]
for j,(n,label,r,ins,third,ret,color,shape) in enumerate(remedies):
 im=sprite(color,shape,j);item(n,label,im);x=16+j*174;y=46+len(sources)*36+3;big=im.resize((32,32),Image.Resampling.NEAREST);atlas.paste(big,(x,y),big);ad.text((x,y+36),label,fill='#e3dec9',font=font)
 ingredients=[f'ingredient({quote(q(i))}, {quote(i.removeprefix("herb_").replace("_"," ").title())},1,true)' for i in ins]+[f'ingredient({quote(third[0])},{quote(third[1])},1,{"true" if third[0]=="minecraft:honey_bottle" else "false"})']
 remedyLines.append(f'        recipes.add(new Recipe({quote(q(n))},{quote(label)},Method.COMPOUND,{quote(q(n))},List.of({",".join(ingredients)}),{quote(ret) if ret else "null"},{quote(r.lower())},Remedy.{r}));')
guide='herbal_field_guide';guide_img=sprite('#91b36a','guide',0);item(guide,'Herbal Field Guide',guide_img)
atlas_y=46+len(sources)*36+70
big=guide_img.resize((32,32),Image.Resampling.NEAREST);atlas.paste(big,(16,atlas_y),big);ad.text((16,atlas_y+36),'Field Guide',fill='#e3dec9',font=font)
for side in ['top','side','front']:
 im=Image.new('RGBA',(16,16),'#72563a');g=ImageDraw.Draw(im)
 for y in range(0,16,4):
  g.rectangle((0,y,15,y+3),fill=['#90704a','#80633f','#95734c','#785c3b'][y//4]);g.line((0,y,15,y),fill='#4d3b28')
 if side=='top':
  g.ellipse((3,3,10,11),fill='#505c57');g.ellipse((4,4,9,9),fill='#a8b4a3');g.ellipse((5,5,8,8),fill='#4e7547')
  g.line((7,7,11,2),fill='#d6c7a5',width=2);g.line((12,8,14,13),fill='#446640');g.point((12,9),fill='#acbd65')
 elif side=='front':
  g.rectangle((1,3,14,13),fill='#423a2a');g.rectangle((2,4,13,12),fill='#b09462');g.line((2,8,13,8),fill='#61472c');g.rectangle((7,6,8,7),fill='#d4b46e');g.rectangle((7,10,8,11),fill='#d4b46e')
 else:
  g.rectangle((3,5,12,12),outline='#4d3b28');g.line((4,6,11,11),fill='#b49362',width=2)
 png(a/'textures/block'/f'herbalist_table_{side}.png',im)
 x=175+85*['top','side','front'].index(side);big=im.resize((32,32),Image.Resampling.NEAREST);atlas.paste(big,(x,atlas_y),big);ad.text((x,atlas_y+36),side.title(),fill='#e3dec9',font=font)
name='herbalist_table'
js(a/'blockstates'/f'{name}.json',{'variants':{'':{'model':q('block/'+name)}}})
js(a/'models/block'/f'{name}.json',{'parent':'minecraft:block/cube','textures':{k:q('block/'+name+'_'+v) for k,v in {'down':'side','up':'top','north':'front','south':'side','east':'side','west':'side','particle':'side'}.items()}})
js(a/'models/item'/f'{name}.json',{'parent':q('block/'+name)})
js(d/'loot_table/blocks'/f'{name}.json',{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':q(name)}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]})
js(d/'recipe'/f'{name}.json',{'type':'minecraft:crafting_shaped','category':'equipment','pattern':['SBS','PCP',' P '],'key':{'S':{'item':'minecraft:stone'},'B':{'item':'minecraft:bowl'},'P':{'tag':'minecraft:planks'},'C':{'item':'minecraft:crafting_table'}},'result':{'id':q(name),'count':1}})
js(d/'recipe'/f'{guide}.json',{'type':'minecraft:crafting_shapeless','category':'equipment','ingredients':[{'item':'minecraft:book'},{'item':'minecraft:glass_bottle'},{'item':'minecraft:gold_nugget'}],'result':{'id':q(guide),'count':1}})
js(d/'tags/entity_type/herbalism_actors.json',{'replace':False,'values':['minecraft:villager']})
for tag,values in [('herbal_raw',[t['raw'] for t in sources]),('herbal_powders',[t['powder'] for t in sources]),('herbal_extracts',[t['extract'] for t in sources]),('herbal_remedies',[q(r[0]) for r in remedies]),('alchemy_reagents',[t['powder'] for t in sources]+[t['extract'] for t in sources])]:
 js(d/'tags/item'/f'{tag}.json',{'replace':False,'values':values})
axe=res/'data/minecraft/tags/block/mineable/axe.json';axe_data=json.loads(axe.read_text())
if check:
 if q(name) not in axe_data['values']:raise SystemExit('Missing herbalist table axe tag')
elif q(name) not in axe_data['values']:
 axe_data['values'].append(q(name));js(axe,axe_data)
lang.update({'block.rpg_core.herbalist_table':'Herbalist’s Table','screen.rpg_core.herbalism':'Herbalist’s Table','track.rpg_core.herbalism':'Herbalism'})
js(langpath,lang)
png(root/'docs/herbalism-artwork-atlas.png',atlas)
java='''package io.github.meepwned4.rpgcore.core;

import java.util.*;
import static io.github.meepwned4.rpgcore.core.Herbalism.*;

/** Generated from the canonical crop/tree catalogs and herbal preparation rules. */
public final class HerbalCatalog {
    private HerbalCatalog(){}
    public static final List<Source> SOURCES=List.of(
'''+',\n'.join(lines)+'''
    );
    public static final List<Recipe> RECIPES;
    private static final Map<String,Recipe> IDS,PRODUCTS;
    private static final Map<String,Source> WILD,RAW;
    private static final Set<String> INPUT_ITEMS;
    private static Ingredient ingredient(String item,String label,int count,boolean graded){return new Ingredient(item,label,count,graded);}
    static {
        var recipes=new ArrayList<Recipe>();var wild=new LinkedHashMap<String,Source>();var raw=new LinkedHashMap<String,Source>();
        for(var s:SOURCES){
            if(raw.putIfAbsent(s.raw(),s)!=null||s.wildBlock()!=null&&wild.putIfAbsent(s.wildBlock(),s)!=null)throw new IllegalStateException("Duplicate source "+s.raw());
            recipes.add(new Recipe(s.powder(),s.label()+" Powder",Method.PREPARE,s.powder(),
                    List.of(ingredient(s.raw(),s.label(),1,true)),null,s.affinity(),Remedy.NONE));
            recipes.add(new Recipe(s.extract(),s.label()+" Extract",Method.EXTRACT,s.extract(),
                    List.of(ingredient(s.powder(),s.label()+" Powder",2,true),ingredient("minecraft:water_bucket","Water bucket",1,false),
                            ingredient("minecraft:glass_bottle","Glass bottle",1,false)),"minecraft:bucket",s.affinity(),Remedy.NONE));
        }
'''+ '\n'.join(remedyLines)+'''
        Set<String> inputs=new HashSet<>();var ids=new LinkedHashMap<String,Recipe>();var products=new LinkedHashMap<String,Recipe>();
        for(var r:recipes){
            if(ids.putIfAbsent(r.id(),r)!=null||products.putIfAbsent(r.output(),r)!=null)throw new IllegalStateException("Duplicate herbal recipe "+r.id());
            r.ingredients().forEach(i->inputs.add(i.item()));
        }
        RECIPES=List.copyOf(recipes);IDS=Map.copyOf(ids);PRODUCTS=Map.copyOf(products);INPUT_ITEMS=Set.copyOf(inputs);WILD=Map.copyOf(wild);RAW=Map.copyOf(raw);
    }
    public static Optional<Recipe> recipe(String id){return Optional.ofNullable(IDS.get(id));}
    public static Optional<Recipe> product(String id){return Optional.ofNullable(PRODUCTS.get(id));}
    public static Optional<Source> wild(String block){return Optional.ofNullable(WILD.get(block));}
    public static Optional<Source> raw(String item){return Optional.ofNullable(RAW.get(item));}
    public static boolean accepts(String item){return INPUT_ITEMS.contains(item);}
}
'''
write(root/'src/main/java/io/github/meepwned4/rpgcore/core/HerbalCatalog.java',java)
print(f'Herbalism: {len(sources)} sources, {2*len(sources)+len(remedies)} recipes, {count} generated files {"verified" if check else "written"}')
