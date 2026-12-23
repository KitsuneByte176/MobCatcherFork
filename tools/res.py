import json,os,zipfile,shutil
from PIL import Image,ImageDraw
I='mobcatcherfork'
def w(p,d):
    p='out/'+p; os.makedirs(os.path.dirname(p),exist_ok=True)
    open(p,'w').write(d if isinstance(d,str) else json.dumps(d,indent=1))
def png(p,im):
    p='out/'+p; os.makedirs(os.path.dirname(p),exist_ok=True); im.save(p)
T=f'assets/{I}/textures/item/'
def net(frame_only=False):
    im=Image.new('RGBA',(16,16)); d=ImageDraw.Draw(im)
    rim=(35,170,160,255); dark=(20,95,95,255); rope=(235,225,190,255); wood=(150,100,55,255)
    if not frame_only:
        for x in range(3,13):
            for y in range(1,11):
                if (x+y)%3==0 or (x-y)%3==0:
                    if (x-7.5)**2+(y-5.5)**2<22: im.putpixel((x,y),rope)
    d.ellipse([2,0,13,11],outline=rim)
    d.line([4,11,11,11],fill=dark); d.line([7,12,7,15],fill=wood); d.line([8,12,8,15],fill=wood)
    return im
png(T+'net.png',Image.open('/home/claude/jar/assets/mobcatcher/textures/item/net.png').convert('RGBA')); pass
png(T+'net_launcher.png',Image.open('/home/claude/jar/assets/mobcatcher/textures/item/net_launcher.png').convert('RGBA'))
png('icon.png',Image.open('/home/claude/jar/assets/mobcatcher/textures/item/net.png').convert('RGBA').resize((128,128),Image.NEAREST))
def model(n,layers): w(f'assets/{I}/models/item/{n}.json',{"parent":"minecraft:item/generated","textures":layers})
model('net',{"layer0":f"{I}:item/net"}); model('net_launcher',{"layer0":f"{I}:item/net_launcher"})
m=lambda n:{"type":"minecraft:model","model":f"{I}:item/{n}"}
eggs=sorted(n[len('assets/minecraft/textures/item/'):-len('_spawn_egg.png')] for n in zipfile.ZipFile('/mnt/user-data/uploads/26_4_1.jar').namelist() if n.startswith('assets/minecraft/textures/item/') and n.endswith('_spawn_egg.png'))
w(f'assets/{I}/items/net.json',{"model":m('net')})
w(f'assets/{I}/items/net_launcher.json',{"model":m('net_launcher')})
lang={f"item.{I}.net":"Catching Net",f"item.{I}.net_launcher":"Net Launcher",f"itemGroup.{I}":"Mob Catcher (Fork)",f"entity.{I}.net":"Net",
"capturing":"Capturing","releasing":"Releasing","name":"Name: %s","health":"Health: %s/%s","baby":"Baby","adult":"Adult","owner":"Owner: %s","job":"Job: %s (level %s)",
"no.blocked":"You can't catch that","no.tamed":"That pet belongs to someone else","no.named":"Only operators can catch named mobs","no.villager":"Only operators can catch villagers"}
w(f'assets/{I}/lang/en_us.json',{(k if k.startswith(('item','entity')) else f'{I}.{k}'):v for k,v in lang.items()})
def recipe(n,key,pat): 
    w(f'data/{I}/recipe/{n}.json',{"type":"minecraft:crafting_shaped","category":"misc","key":key,"pattern":pat,"result":{"id":f"{I}:{n}"}})
recipe('net',{"e":"minecraft:ender_pearl","w":"minecraft:iron_ingot"},[" w ","wew"," w "])
recipe('net_launcher',{"b":"minecraft:ender_pearl","e":"minecraft:bow","i":"minecraft:iron_ingot"},["iii"," eb","iii"])
w(f'data/{I}/tags/entity_type/blacklisted.json',{"values":[{"id":"#c:capturing_not_supported","required":False},"minecraft:ender_dragon","minecraft:wither","minecraft:painting"]})
w(f'{I}.accesswidener','accessWidener v1 official\n'+''.join(f'accessible class net/minecraft/world/item/CreativeModeTab${c}\n' for c in ['Output','ItemDisplayParameters','DisplayItemsGenerator']))
at=''.join(f'public net.minecraft.world.item.CreativeModeTab${c}\n' for c in ['Output','ItemDisplayParameters','DisplayItemsGenerator'])
w('META-INF/accesstransformer.cfg',at)
for f,ldr in [('neoforge.mods.toml','neoforge'),('mods.toml','forge')]:
    w('META-INF/'+f,f'''modLoader="javafml"
loaderVersion="[0,)"
license="Unlicense"
[[mods]]
modId="{I}"
version="1.0.7"
displayName="Mob Catcher (Fork)"
logoFile="icon.png"
authors="Dhruvil (original mod by Tfarcenim)"
description="Catch and move mobs with nets. Fork of Mob Catcher by Tfarcenim."
[[dependencies.{I}]]
modId="minecraft"
{'type="required"' if ldr=='neoforge' else 'mandatory=true'}
versionRange="[26.4,26.5)"
ordering="NONE"
side="BOTH"
''')
w('fabric.mod.json',{"schemaVersion":1,"id":I,"version":"1.0.0+26.4","name":"Mob Catcher (Fork)",
"description":"Catch and move mobs with nets. Fork of Mob Catcher by Tfarcenim.","authors":["Dhruvil"],"contributors":["Tfarcenim (original mod)"],
"license":"Unlicense","icon":"icon.png","environment":"*","accessWidener":f"{I}.accesswidener",
"entrypoints":{"main":["mcf.FabricEntry"],"client":["mcf.Client"]},
"depends":{"fabricloader":">=0.19.2","fabric-api":"*","minecraft":">=26.4 <26.5","java":">=25"}})
print(len(eggs))

w(f'data/{I}/dispense_behavior/net.json',[{'type':f'{I}:net'}])
w('fabric.mod.json',open('out/fabric.mod.json').read().replace('1.0.0+26.4','1.0.5+26.4'))
w('pack.mcmeta',{'pack':{'description':'Mob Catcher (Fork) resources','min_format':129,'max_format':129}})
