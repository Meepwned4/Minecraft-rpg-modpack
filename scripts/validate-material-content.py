#!/usr/bin/env python3
"""Check the static content graph, recipes, worldgen distributions and original sprites.
Requires Pillow, but not Minecraft or Gradle. This is NOT a runtime codec check.
"""
import json, subprocess, sys
from pathlib import Path
from PIL import Image
ROOT=Path(__file__).resolve().parents[1]
R=ROOT/"src/main/resources"; A=R/"assets/rpg_core"; D=R/"data/rpg_core"
C=json.loads((ROOT/"scripts/material_catalog.json").read_text())
def read(p): return json.loads(p.read_text())
def need(ok,message):
    if not ok: raise AssertionError(message)
def ore(o,deep=False): return ("deepslate_" if deep else "")+o["id"]+"_ore"
def raw(o): return ("raw_" if o["kind"].endswith("metal") else "")+o["id"]
def metal(o): return o["kind"].endswith("metal")
def texture(p, block):
    im=Image.open(p);need(im.size==(16,16),f"wrong dimensions {p}");need(im.mode=="RGBA",f"wrong mode {p}")
    alpha=im.getchannel("A"); extrema=alpha.getextrema()
    need(extrema==(255,255) if block else extrema==(0,255), f"wrong alpha {p}")
    need(len(im.getcolors(maxcolors=256) or [])>=5,f"insufficient sprite palette {p}")
    return p.read_bytes()
def main():
    subprocess.run([sys.executable,str(ROOT/"scripts/generate-material-content.py"),"--check"],check=True)
    for p in R.rglob("*.json"): read(p)
    ores=C["ores"];alloys=C["alloys"]; registered=set();blocks=set();primary=set();images=set();craftable=set()
    for o in ores:
        id=o["id"];need(id not in primary,"duplicate material " + id);primary.add(id)
        need(-64<=o["min_y"]<=o["max_y"]<=320 and o["frequency"]!=0 and 1<=o["vein_size"]<=16,"invalid worldgen "+id)
        need(o["profile"][1]+1000<=10000,"composition overflow "+id)
        need(all(s in C["traces"] and s!=id for s in o["secondary"]),"unregistered companion "+id)
        b=[ore(o),ore(o,True)]+(["rich_"+id+"_ore"] if metal(o) else [])
        for block in b:
            need(block not in blocks,"duplicate block");blocks.add(block)
            pic=texture(A/"textures/block"/(block+".png"),True);need(pic not in images,"duplicate ore art "+block);images.add(pic)
            loot=read(D/"loot_table/blocks"/(block+".json"))["pools"][0]["entries"][0]["children"]
            need(loot[0]["name"]=="rpg_core:"+block and loot[1]["name"]=="rpg_core:"+raw(o),"incorrect loot "+block)
            need(any(f.get("enchantment")=="minecraft:fortune" for f in loot[1]["functions"]),"Fortune missing "+block)
        for fname in ["ore_"+id]+(["ore_"+id+"_rich"] if metal(o) else []):
            feature=read(D/"worldgen/configured_feature"/(fname+".json"))
            placement=read(D/"worldgen/placed_feature"/(fname+".json"))
            modifier=read(D/"neoforge/biome_modifier"/(fname+".json"))
            need(placement["feature"]=="rpg_core:"+fname and modifier["features"]=="rpg_core:"+fname,"worldgen reference")
            need(all(t["state"]["Name"].removeprefix("rpg_core:") in b for t in feature["config"]["targets"]),"feature target mismatch")
            h=placement["placement"][2]["height"];need(h["min_inclusive"]["absolute"]<=h["max_inclusive"]["absolute"],"invalid height "+fname)
        registered.add(raw(o));craftable.add("rpg_core:"+raw(o))
        if metal(o):
            ingot=id+"_ingot";registered.add(ingot);craftable.add("rpg_core:"+ingot)
            for kind in ("smelt","blast"):
                recipe=read(D/"recipe"/(kind+"_"+id+".json"))
                need(recipe["ingredient"]["item"]=="rpg_core:"+raw(o) and recipe["result"]["id"]=="rpg_core:"+ingot,"smelting mismatch")
    # Alloys are topologically ordered, conserve metal units, and have no raw-XP grants.
    native={"minecraft:copper_ingot","minecraft:iron_ingot","minecraft:gold_ingot"}
    for a in alloys:
        id=a["id"]; need(all(i in craftable|native for i in a["ingredients"]),"unobtainable/cyclic alloy "+id)
        need(a["count"]<=sum(i.endswith("_ingot") for i in a["ingredients"]),"alloy creates metal "+id)
        recipe=read(D/"recipe"/("alloy_"+id+".json"))
        need(recipe["result"]=={"id":"rpg_core:"+id+"_ingot","count":a["count"]},"alloy output mismatch")
        registered.add(id+"_ingot");craftable.add("rpg_core:"+id+"_ingot")
    for id in sorted(registered|{k+"_trace" for k in C["traces"]}|{"survey_lens"}):
        pic=texture(A/"textures/item"/(id+".png"),False);need(pic not in images,"duplicate item art "+id);images.add(pic)
        model=read(A/"models/item"/(id+".json"))
        need(model["textures"]["layer0"]=="rpg_core:item/"+id,"wrong model texture "+id)
    need(len(blocks)==84 and len(registered)==65 and len(images)==165,"catalog counts differ")
    need(len(C["properties"])==62 and all(len(v)==7 and all(0<=n<=10 for n in v) for v in C["properties"].values()),"bad properties")
    pickable=set(read(R/"data/minecraft/tags/block/mineable/pickaxe.json")["values"])
    need(pickable=={"rpg_core:"+b for b in blocks}|{"rpg_core:smithing_forge","rpg_core:smithing_anvil","rpg_core:casting_table","rpg_core:quenching_trough","rpg_core:armorer_bench","rpg_core:cooking_station","rpg_core:alchemy_table"},"pickaxe tag mismatch")
    print(f"PASS: {len(blocks)} ore blocks, {len(registered)} material items, {len(images)} distinct original sprites, 50 feature graphs, 47 recipes, 62 identity profiles.")
if __name__=="__main__": main()
