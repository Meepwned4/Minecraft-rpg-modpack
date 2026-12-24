#!/usr/bin/env python3
"""Generate reproducible 1.21.1 resources and ORIGINAL 16x16 material artwork.
Catalog is authoritative. Pillow is used only to draw original pixel assets, not copy vanilla textures.
Run from any directory. --check compares every generated file with the committed source.
"""
from __future__ import annotations
import argparse, hashlib, io, json, random
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont
ROOT = Path(__file__).resolve().parents[1]
CAT = json.loads((ROOT/"scripts/material_catalog.json").read_text())
RES = "src/main/resources/"
ART = RES+"assets/rpg_core/"
DATA = RES+"data/rpg_core/"
FILES: dict[str,bytes] = {}
def write(path, data):
    FILES[path] = data if isinstance(data, bytes) else data.encode()
def j(path,data): write(path,json.dumps(data,indent=2,ensure_ascii=False)+"\n")
def png(path,img):
    b=io.BytesIO(); img.save(b, format="PNG", optimize=False, compress_level=9); write(path,b.getvalue())
def rgb(s): return tuple(int(s[i:i+2],16) for i in (0,2,4))
def shade(c,f,offset=0): return tuple(max(0,min(255,round(x*f+offset))) for x in c)
def rng(id): return random.Random(int.from_bytes(hashlib.sha256(id.encode()).digest()[:8],"big"))
def human(id): return id.replace("_"," ").title()
def ismetal(o): return o["kind"] in ("metal","fantasy_metal")
def raw(o): return ("raw_" if ismetal(o) else "")+o["id"]
def ore(o,deep=False): return ("deepslate_" if deep else "")+o["id"]+"_ore"
def rich(o): return "rich_"+o["id"]+"_ore"
def nid(id): return "rpg_core:"+id
def item_model(id):
    j(ART+"models/item/"+id+".json",{"parent":"minecraft:item/generated","textures":{"layer0":nid("item/"+id)}})

# Original faceted rock and material sprites. Every ore has its own hand-designed
# palette and deterministic cluster pattern, shared between its host variants.
def palette(c):
    return [shade(c,.26),shade(c,.50),shade(c,.75),c,shade(c,.65,88)]
def rock_tile(id, deep, rich=False):
    r=rng("host:"+id+":"+str(deep)); im=Image.new("RGBA",(16,16))
    base=(72,70,77) if deep else (115,115,119)
    for y in range(16):
        for x in range(16):
            # Grain, diagonal fracture, and broad coherent patches; original art.
            f=(.88+((x//3+y//4)%3)*.09+r.choice([-.10,-.04,.02,.05,.10]))
            if (x+2*y+r.randrange(3))%17==0: f*=.82
            im.putpixel((x,y),(*shade(base,f),255))
    return im
def ore_texture(o,deep=False,dense=False):
    im=rock_tile(o["id"],deep); d=ImageDraw.Draw(im)
    p=palette(rgb(o["color"])); r=rng("clusters:"+o["id"]+":"+str(dense))
    centers=[(4,4),(11,5),(6,11),(12,12)] if dense else [(4,4),(11,5),(7,11)]
    for cx,cy in centers:
        cx=max(3,min(12,cx+r.choice([-1,0,1]))); cy=max(3,min(12,cy+r.choice([-1,0,1])))
        if o["kind"]=="gem":
            points=[(cx,cy-3),(cx+2,cy-1),(cx+1,cy+3),(cx-2,cy+1)]
        elif o["kind"]=="mineral":
            points=[(cx-2,cy-1),(cx,cy-2),(cx+2,cy-1),(cx+1,cy+2),(cx-1,cy+2)]
        else:
            points=[(cx-2,cy),(cx-1,cy-2),(cx+2,cy-1),(cx+2,cy+1),(cx,cy+2),(cx-2,cy+1)]
        d.polygon([(x+1,y+1) for x,y in points],fill=p[0])
        d.polygon(points,fill=p[2],outline=p[1])
        d.line(points[:3],fill=p[4]); d.point((cx,cy),fill=p[3])
        if o["kind"]=="gem": d.line([(cx,cy-2),(cx,cy+1)],fill=p[3])
        if o["kind"]=="fantasy_metal" or o["id"].endswith("crystal"):
            d.point((cx-1,cy-1),fill=shade(p[4],.75,63))
    if dense:
        for x,y in [(2,10),(9,2),(13,8)]: d.point((x,y),fill=p[4])
    return im
def item_texture(id, color, kind):
    im=Image.new("RGBA",(16,16),(0,0,0,0)); d=ImageDraw.Draw(im); p=palette(rgb(color)); r=rng(id)
    if kind=="ingot":
        # A beveled, faceted cast bar with asymmetric highlights.
        d.polygon([(1,9),(4,5),(12,3),(15,7),(14,11),(5,14),(1,12)],fill=p[0])
        d.polygon([(2,9),(5,6),(12,4),(14,7),(11,10),(4,12)],fill=p[3])
        d.polygon([(4,12),(11,10),(14,7),(14,10),(11,12),(5,14),(2,12)],fill=p[1])
        d.line([(2,9),(5,6),(12,4)],fill=p[4],width=1)
        d.line([(5,11),(11,9)],fill=p[2]); d.point((6,7),fill=p[4])
        # Individually varied stamp and sheen, not indistinguishable recolors.
        for x,y in r.sample([(7,7),(8,7),(9,6),(10,6),(8,8),(10,8)],2): d.point((x,y),fill=p[2])
        if id in ("veyral_ingot","hushmetal_ingot","aethral_ingot","emberite_ingot","spellsteel_ingot","wardsteel_ingot","aethral_bronze_ingot","embersteel_ingot"):
            d.line([(6,9),(8,7),(9,8),(11,6)],fill=p[4])
    elif kind=="gem":
        # Vary crystal silhouettes and cutting facets by mineral.
        shape=r.randrange(3)
        if shape==0:
            pts=[(8,1),(13,5),(14,10),(9,14),(4,12),(2,7),(5,3)]
        elif shape==1:
            pts=[(7,1),(11,3),(13,8),(10,14),(5,14),(2,9),(3,4)]
        else:
            pts=[(5,2),(11,2),(14,6),(12,12),(7,14),(2,11),(2,6)]
        d.polygon(pts,fill=p[2],outline=p[0]); d.polygon([pts[0],pts[1],pts[2],(8,7)],fill=p[4])
        d.polygon([(8,7),pts[2],pts[3],pts[4]],fill=p[1]); d.polygon([pts[0],(8,7),pts[4],pts[5]],fill=p[3])
        d.line([(8,3),(8,7),(12,10)],fill=p[4]); d.point((5,5),fill=p[4])
        if id.endswith("crystal"): d.line([(8,1),(8,7),(7,13)],fill=shade(p[4],.64,92))
    elif kind=="trace":
        for x,y in [(4,10),(8,12),(11,6),(7,5),(12,11)]:
            w=2 if x==4 else r.choice([1,2]); d.polygon([(x-w,y),(x,y-w-1),(x+w,y),(x,y+w)],fill=p[2],outline=p[0]);d.point((x,y-1),fill=p[4]);d.point((x,y),fill=p[3])
    else:
        # Raw nodules and minerals: irregular 3-piece cluster with rough faces.
        if kind=="mineral":
            centers=[(5,7,4),(10,9,4),(8,4,3)]
        else: centers=[(5,10,4),(10,9,4),(8,5,4)]
        for x,y,w in centers:
            x+=r.choice([-1,0,1]); y+=r.choice([-1,0,1])
            pts=[(x-w,y),(x-2,y-w),(x+1,y-w+1),(x+w,y-1),(x+w-1,y+2),(x-1,y+3)]
            d.polygon(pts,fill=p[2],outline=p[0]); d.polygon([pts[1],pts[2],pts[3],(x,y)],fill=p[3])
            d.line([pts[0],pts[1],pts[2]],fill=p[4]); d.point((x,y),fill=p[1])
    return im

def loot(id, output, count=1):
    funcs=[]
    if count>1: funcs.append({"function":"minecraft:set_count","count":count})
    funcs += [{"function":"minecraft:apply_bonus","enchantment":"minecraft:fortune","formula":"minecraft:ore_drops"},
              {"function":"minecraft:explosion_decay"}]
    return {"type":"minecraft:block","pools":[{"rolls":1,"entries":[{"type":"minecraft:alternatives","children":[
        {"type":"minecraft:item","name":nid(id),"conditions":[{"condition":"minecraft:match_tool","predicate":{"predicates":{"minecraft:enchantments":[{"enchantments":"minecraft:silk_touch","levels":{"min":1}}]}}}]},
        {"type":"minecraft:item","name":nid(output),"functions":funcs}]}]}],"random_sequence":nid("blocks/"+id)}
def block_resources(id,o,deep=False,dense=False):
    j(ART+"blockstates/"+id+".json",{"variants":{"":{"model":nid("block/"+id)}}})
    j(ART+"models/block/"+id+".json",{"parent":"minecraft:block/cube_all","textures":{"all":nid("block/"+id)}})
    j(ART+"models/item/"+id+".json",{"parent":nid("block/"+id)})
    png(ART+"textures/block/"+id+".png",ore_texture(o,deep,dense))
    j(DATA+"loot_table/blocks/"+id+".json",loot(id,raw(o),2 if dense else 1))
def feature(id,targets,lo,hi,frequency,size,biomes):
    j(DATA+"worldgen/configured_feature/"+id+".json",{"type":"minecraft:ore","config":{"size":size,"discard_chance_on_air_exposure":.25 if frequency<0 else 0,"targets":targets}})
    placement=[{"type":"minecraft:count","count":frequency}] if frequency>0 else [{"type":"minecraft:rarity_filter","chance":-frequency}]
    placement += [{"type":"minecraft:in_square"},{"type":"minecraft:height_range","height":{"type":"minecraft:uniform","min_inclusive":{"absolute":lo},"max_inclusive":{"absolute":hi}}},{"type":"minecraft:biome"}]
    j(DATA+"worldgen/placed_feature/"+id+".json",{"feature":nid(id),"placement":placement})
    j(DATA+"neoforge/biome_modifier/"+id+".json",{"type":"neoforge:add_features","biomes":biomes,"features":nid(id),"step":"underground_ores"})
def target(tag,id):
    return {"target":{"predicate_type":"minecraft:tag_match","tag":"minecraft:"+tag},"state":{"Name":nid(id)}}
def cooking(id, src, result, mode, time):
    j(DATA+"recipe/"+id+".json",{"type":"minecraft:"+mode,"category":"misc","ingredient":{"item":nid(src)},"result":{"id":nid(result),"count":1},"experience":0.35,"cookingtime":time})
def tag(path, ids): j(path,{"replace":False,"values":sorted(ids)})
biomes={
    "all":"#minecraft:is_overworld",
    "caves":["minecraft:lush_caves","minecraft:dripstone_caves","minecraft:deep_dark"],
    "deep":["minecraft:deep_dark","minecraft:dripstone_caves"],
    "hot":["minecraft:badlands","minecraft:wooded_badlands","minecraft:eroded_badlands","minecraft:dripstone_caves"]
}
ore_ids=[]; rich_ids=[]; tiers={"stone":[],"iron":[],"diamond":[]}; item_ids=[]; lang={}; geo=[]; quality=[]
for o in CAT["ores"]:
    id=o["id"]; base=ore(o); deep=ore(o,True); block_ids=[base,deep]
    for this, isdeep in [(base,False),(deep,True)]:
        block_resources(this,o,isdeep); lang["block.rpg_core."+this]=human(this); ore_ids.append(nid(this)); tiers[o["tool"]].append(nid(this))
    feature("ore_"+id,[target("stone_ore_replaceables",base),target("deepslate_ore_replaceables",deep)],
            o["min_y"],o["max_y"],o["frequency"],o["vein_size"],biomes[o["biomes"]])
    if ismetal(o):
        dense=rich(o); block_resources(dense,o,True,True); lang["block.rpg_core."+dense]=human(dense)
        rich_ids.append(nid(dense)); tiers[o["tool"]].append(nid(dense)); block_ids.append(dense)
        # Rare, physically rich pockets, and same spatial geology family.
        feature("ore_"+id+"_rich",[target("deepslate_ore_replaceables",dense)],min(-16,o["min_y"]),min(-2,max(-12,o["max_y"])),
                -max(10,abs(o["frequency"])*5 if o["frequency"]<0 else 14-o["frequency"]),min(4,o["vein_size"]),biomes[o["biomes"]])
    output=raw(o); item_ids.append(output); item_model(output)
    png(ART+"textures/item/"+output+".png",item_texture(output,o["color"],"raw" if ismetal(o) else o["kind"]))
    lang["item.rpg_core."+output]=human(output)
    if ismetal(o):
        ingot=id+"_ingot"; item_ids.append(ingot); item_model(ingot); lang["item.rpg_core."+ingot]=human(ingot)
        png(ART+"textures/item/"+ingot+".png",item_texture(ingot,o["color"],"ingot"))
        cooking("smelt_"+id,output,ingot,"smelting",200)
        cooking("blast_"+id,output,ingot,"blasting",100)
    geo.append("material "+nid(id)+" "+" ".join(map(str,o["profile"])))
    geo.append("blocks "+nid(id)+" "+" ".join(nid(b) for b in block_ids))
    # Every new deposit has real secondary composition; max 600+400 leaves room in all purity ranges.
    for k,secondary in enumerate(o["secondary"]):
        geo.append(f"secondary {nid(id)} {nid(secondary)} {6000 if k==0 else 3500} 50 {600 if k==0 else 400}")
    quality.append("drops "+nid(id)+" "+nid(output))
# Existing native mineral blocks need no duplicate registration. They get new profile mappings.
for name,params in [("calcite",[4500,8500,4500,9000,100,1900]),("obsidian",[5000,8500,7000,9800,400,3800])]:
    geo.append("material "+nid(name)+" "+" ".join(map(str,params)))
    geo.append("blocks "+nid(name)+" minecraft:"+name)
    quality.append("drops "+nid(name)+" minecraft:"+name)
for a in CAT["alloys"]:
    ingot=a["id"]+"_ingot"; item_ids.append(ingot); item_model(ingot); lang["item.rpg_core."+ingot]=human(ingot)
    png(ART+"textures/item/"+ingot+".png",item_texture(ingot,a["color"],"ingot"))
    j(DATA+"recipe/alloy_"+a["id"]+".json",{"type":"minecraft:crafting_shapeless","category":"misc","ingredients":[{"item":v} for v in a["ingredients"]],"result":{"id":nid(ingot),"count":a["count"]}})
for id,color in CAT["traces"].items():
    name=id+"_trace"; lang["item.rpg_core."+name]=human(name) if id!="tainted_residue" else "Tainted Residue"
    item_model(name); png(ART+"textures/item/"+name+".png",item_texture(name,color,"trace"))
# Original custom Survey Lens as well; no vanilla alias.
lens=Image.new("RGBA",(16,16),(0,0,0,0)); d=ImageDraw.Draw(lens)
d.polygon([(9,8),(14,13),(12,15),(7,10)],fill="#543a30"); d.line([(9,9),(13,13)],fill="#c48645",width=2)
d.ellipse((1,1,11,11),fill="#5b3a2b",outline="#352922",width=1);d.ellipse((2,2,10,10),fill="#d6a55e")
d.ellipse((3,3,9,9),fill="#3a778c");d.arc((3,3,9,9),180,285,fill="#c5f3f2",width=1);d.point((5,4),fill="#e5ffff")
item_model("survey_lens"); png(ART+"textures/item/survey_lens.png",lens)
# Catalog additions use dedicated tags referenced from the existing training tags.
tag(DATA+"tags/block/catalog_ores.json",ore_ids)
tag(DATA+"tags/block/catalog_rich_ores.json",rich_ids)
tag(RES+"data/minecraft/tags/block/mineable/pickaxe.json",["rpg_core:smithing_forge","rpg_core:smithing_anvil","rpg_core:casting_table","rpg_core:quenching_trough","rpg_core:armorer_bench","rpg_core:cooking_station","rpg_core:alchemy_table"]+ore_ids+rich_ids)
for tier,ids in tiers.items(): tag(RES+"data/minecraft/tags/block/needs_"+tier+"_tool.json",ids)
# Explicit negative-tool tags also enforce requirements on the 1.21 tool component API.
for tool,ids in {"wooden":ore_ids+rich_ids,"gold":ore_ids+rich_ids,
                 "stone":tiers["iron"]+tiers["diamond"],"iron":tiers["diamond"]}.items():
    tag(RES+"data/minecraft/tags/block/incorrect_for_"+tool+"_tool.json",ids)
# No registry overlay or copy of vanilla assets. Keep base language file separate from generated content.
# Java's registration source and rules fragments share the manifest.
base_lang=json.loads((ROOT/ART/"lang/en_us.json").read_text())
base_lang.update(lang);j(ART+"lang/en_us.json",dict(sorted(base_lang.items())))
write(RES+"rpg_catalog_geology.rules","# Phase 2.6 catalog additions\n"+"\n".join(geo)+"\n")
write(RES+"rpg_catalog_quality.rules","# Phase 2.6 catalog additions\n"+"\n".join(quality)+"\n")
# Generated pure-Java inventory; registry and tests depend on these IDs.
java='''package io.github.meepwned4.rpgcore.core;

import java.util.*;

/** Generated by scripts/generate-material-content.py from material_catalog.json. */
public final class MaterialCatalog {
    public record Ore(String id, boolean metal) {
        public String primary() { return "rpg_core:" + id; }
        public String raw() { return (metal ? "raw_" : "") + id; }
        public String stone() { return id + "_ore"; }
        public String deep() { return "deepslate_" + id + "_ore"; }
        public String rich() { return metal ? "rich_" + id + "_ore" : null; }
        public List<String> blocks() { return metal ? List.of(stone(), deep(), rich()) : List.of(stone(), deep()); }
    }
    private MaterialCatalog() {}
    public static final List<Ore> ORES = List.of(
'''+",\n".join('        new Ore("'+o["id"]+'", '+str(ismetal(o)).lower()+')' for o in CAT["ores"])+'''
    );
    public static final List<String> ITEMS = List.of(
'''+",\n".join('        "'+id+'"' for id in item_ids)+'''
    );
    public static final Set<String> TRACES = Set.of(
'''+",\n".join('        "'+nid(id)+'"' for id in sorted(CAT["traces"]))+'''
    );
    public static final Set<String> BLOCKS = ORES.stream().flatMap(o -> o.blocks().stream())
            .map(id -> "rpg_core:" + id).collect(java.util.stream.Collectors.toUnmodifiableSet());
    public static final int VANILLA_MATERIALS = '''+str(sum(len(v) for v in CAT["vanilla"].values()))+''';
    public static final int TOTAL_MATERIALS = VANILLA_MATERIALS + ORES.size() + '''+str(len(CAT["alloys"]))+''';
}
'''
write("src/main/java/io/github/meepwned4/rpgcore/core/MaterialCatalog.java",java)
# Game material properties are intentionally static identity data, distinct from recovered quality.
props=CAT["properties"]
qids=set(CAT["vanilla"]["natural_metals"]+CAT["vanilla"]["minerals"]+CAT["vanilla"]["gems"]+CAT["vanilla"]["alloys"])
qids.update(o["id"] for o in CAT["ores"]);qids.update(a["id"] for a in CAT["alloys"])
assert set(props)==qids
aliases={}
for id in CAT["vanilla"]["natural_metals"]:
    for item in ("raw_"+id,id+"_ingot",id+"_ore","deepslate_"+id+"_ore","raw_"+id+"_block"):
        aliases["minecraft:"+item]=id
for id in CAT["vanilla"]["minerals"]+CAT["vanilla"]["gems"]:
    aliases["minecraft:"+{"lapis":"lapis_lazuli","amethyst":"amethyst_shard"}.get(id,id)]=id
for id in ("coal","diamond","emerald","redstone","lapis"):
    aliases["minecraft:"+id+"_ore"]=id; aliases["minecraft:deepslate_"+id+"_ore"]=id
for item,id in {"nether_quartz_ore":"quartz","amethyst_cluster":"amethyst","amethyst_block":"amethyst",
                "nether_gold_ore":"gold","gold_nugget":"gold","iron_nugget":"iron","gilded_blackstone":"gold"}.items():
    aliases["minecraft:"+item]=id
aliases["minecraft:netherite_ingot"]="netherite"
aliases["minecraft:ancient_debris"]="netherite"
aliases["minecraft:netherite_scrap"]="netherite"
for o in CAT["ores"]:
    aliases[nid(raw(o))]=o["id"]
    aliases[nid(ore(o))]=o["id"];aliases[nid(ore(o,True))]=o["id"]
    if ismetal(o): aliases[nid(o["id"]+"_ingot")]=o["id"];aliases[nid(rich(o))]=o["id"]
for a in CAT["alloys"]: aliases[nid(a["id"]+"_ingot")]=a["id"]
propcode="""package io.github.meepwned4.rpgcore.core;

import java.util.*;

/** Generated game-design attributes, not scientific material measurements. */
public final class MaterialProperties {
    public record Properties(int hardness, int toughness, int density, int heatResistance,
                             int conduction, int capacity, int suppression) {
        public Properties {
            for (int value : new int[]{hardness,toughness,density,heatResistance,conduction,capacity,suppression})
                if (value < 0 || value > 10) throw new IllegalArgumentException("Material property out of bounds");
        }
    }
    private MaterialProperties() {}
    public static final Map<String,Properties> BY_MATERIAL = Map.ofEntries(
"""+",\n".join('        Map.entry("rpg_core:'+key+'", new Properties('+', '.join(map(str,values))+'))' for key,values in props.items())+"""
    );
    private static final Map<String,String> BY_ITEM = Map.ofEntries(
"""+",\n".join('        Map.entry("'+key+'", "rpg_core:'+value+'")' for key,value in sorted(aliases.items()))+"""
    );
    public static Optional<Properties> forItem(String id) {
        return Optional.ofNullable(BY_ITEM.get(id)).map(BY_MATERIAL::get)
                .or(() -> MagicTreeCatalog.forItem(id).map(MagicTreeCatalog.Tree::properties))
                .or(() -> Woodworking.propertiesForItem(id))\n                .or(() -> Smithing.propertiesForItem(id));
    }
}
"""
write("src/main/java/io/github/meepwned4/rpgcore/core/MaterialProperties.java",propcode)

# A review atlas is generated from original sprites, not a game screenshot.
# Use Pillow's embedded bitmap font to keep regeneration independent of host fonts.
font=ImageFont.load_default()
all_tiles=[]
for o in CAT["ores"]: all_tiles.append((human(o["id"]),[ore_texture(o),ore_texture(o,True),item_texture(raw(o),o["color"],"raw" if ismetal(o) else o["kind"])]+([item_texture(o["id"]+"_ingot",o["color"],"ingot"),ore_texture(o,True,True)] if ismetal(o) else [])))
for a in CAT["alloys"]: all_tiles.append((human(a["id"]),[item_texture(a["id"]+"_ingot",a["color"],"ingot")]))
for id,color in CAT["traces"].items(): all_tiles.append((human(id)+" Trace",[item_texture(id+"_trace",color,"trace")]))
all_tiles.append(("Survey Lens",[lens]))
cols=4; cw=244; ch=75; title=44
atlas=Image.new("RGB",(cols*cw, title+((len(all_tiles)+cols-1)//cols)*ch),"#18202a"); ad=ImageDraw.Draw(atlas)
ad.text((12,12),"RPG CORE  /  ORE AND MATERIAL ARTWORK",font=font,fill="#e6e0d2")
ad.text((12,27),"Stone | deep | raw | ingot | rich • original 16×16 sprites",font=font,fill="#a7b4c2")
for i,(label,icons) in enumerate(all_tiles):
    x=(i%cols)*cw; y=title+(i//cols)*ch;ad.rounded_rectangle((x+3,y+3,x+cw-3,y+ch-3),radius=5,fill="#262f3b")
    ad.text((x+10,y+8),label,font=font,fill="#edf0f2")
    for k,icon in enumerate(icons):
        z=icon.resize((40,40),Image.Resampling.NEAREST); atlas.paste(z,(x+10+k*45,y+26),z)
png("docs/material-artwork-atlas.png",atlas)
def main():
    parser=argparse.ArgumentParser();parser.add_argument("--check",action="store_true");args=parser.parse_args()
    errors=[]
    for path,data in sorted(FILES.items()):
        p=ROOT/path
        if args.check:
            if not p.exists() or p.read_bytes()!=data: errors.append(path)
        else:
            p.parent.mkdir(parents=True,exist_ok=True);p.write_bytes(data)
    if errors:
        print("Generated files differ:",*errors,sep="\n");raise SystemExit(1)
    print(f"{'Verified' if args.check else 'Generated'} {len(FILES)} files; {len(CAT['ores'])} custom ore families, {len(ore_ids)+len(rich_ids)} blocks, {len(item_ids)} materials, {len(CAT['traces'])} traces.")
if __name__=="__main__": main()
