import json, math, random, os
import numpy as np
from PIL import Image, ImageDraw
R='src/main/resources/assets/kagune/'
for d in ('textures/gui','textures/item','textures/entity','models/item','lang'):
    os.makedirs(R+d,exist_ok=True)
os.makedirs('src/main/resources/data/kagune/recipes',exist_ok=True)
random.seed(5)
TYPES=['rinkaku','ukaku','koukaku','noro','centipede']
COL={'rinkaku':(122,6,14),'ukaku':(150,18,72),'koukaku':(70,108,164),'noro':(74,20,112),'centipede':(140,12,36)}
LIGHT={'rinkaku':(220,60,70),'ukaku':(230,90,150),'koukaku':(150,190,240),'noro':(170,100,230),'centipede':(235,70,95)}
S=128

# ================= текстуры самих кагуне =================
def noise_img(w,h,base,amp):
    a=np.zeros((h,w,4),np.uint8)
    for y in range(h):
        for x in range(w):
            n=random.randint(-amp,amp)
            a[y,x]=(*np.clip(np.array(base)+n,0,255).astype(np.uint8),255)
    return a
# Ринкаку / Норо: органика с прожилками
def organic(name,base,vein):
    a=noise_img(16,16,base,12)
    for y in range(16):
        for x in range(16):
            if (x*3+y*5)%13==0: a[y,x,:3]=np.clip(np.array(vein),0,255)
            if y%8==0: a[y,x,:3]=(a[y,x,:3]*0.6).astype(np.uint8)
    Image.fromarray(a).save(R+f'textures/entity/{name}.png')
organic('rinkaku',(110,8,18),(200,40,55)); organic('noro',(70,22,104),(130,70,190))
# Укаку: кристалл — яркая ось, тёмные грани
a=np.zeros((32,32,4),np.uint8)
for y in range(32):
    for x in range(32):
        u=abs(x-15.5)/15.5
        v=1-y/31
        b=int(235-120*u**1.3-35*(1-v))
        if (x+y)%9==0: b-=22
        if abs(x-15.5)<1.2: b=255
        a[y,x]=(b,int(b*0.93),min(255,int(b*1.02)),255)
Image.fromarray(a).save(R+'textures/entity/ukaku.png')
# Коукаку: детальная сталь — фаски, панели, заклёпки, царапины
a=np.zeros((32,32,4),np.uint8)
for y in range(32):
    for x in range(32):
        g=0.82+0.25*(1-y/31)
        c=np.array([78,112,166],float)*g+random.randint(-7,7)
        if x in (0,1) or y in (0,1): c=c*1.38+20
        if x in (30,31) or y in (30,31): c=c*0.58
        if x==15 or x==16 or y==15 or y==16: c=c*0.7
        if (x in (4,27) and y in (4,27)): c=np.array([200,215,235])
        if (x*2+y*3)%47==0: c=c*1.25
        a[y,x]=(*np.clip(c,0,255).astype(np.uint8),255)
Image.fromarray(a).save(R+'textures/entity/koukaku.png')
# Многоножка: красный хитин с тёмными стыками сегментов и светящимися трещинами
a=np.zeros((16,16,4),np.uint8)
for y in range(16):
    for x in range(16):
        g=0.75+0.35*math.sin(math.pi*y/15)
        c=np.array([138,14,30],float)*g+random.randint(-9,9)
        if y<2 or y>13: c=np.array([40,4,10],float)
        if (x*5+y*3)%17==0 and 2<=y<=13: c=np.array([255,70,80],float)
        a[y,x]=(*np.clip(c,0,255).astype(np.uint8),255)
Image.fromarray(a).save(R+'textures/entity/centipede.png')
a=np.zeros((16,16,4),np.uint8)
for y in range(16):
    for x in range(16):
        t=y/15
        c=np.array([70,22,110],float)*(1-t)+np.array([160,80,220],float)*t+random.randint(-8,8)
        a[y,x]=(*np.clip(c,0,255).astype(np.uint8),255)
Image.fromarray(a).save(R+'textures/entity/centipede_legs.png')
a=noise_img(16,16,(225,218,200),10); Image.fromarray(a).save(R+'textures/entity/teeth.png')

# ================= предметы =================
im=Image.new('RGBA',(S,S),(0,0,0,0)); d=ImageDraw.Draw(im)
pts=[(20,100),(40,70),(60,88),(82,52),(104,64),(112,34)]
d.line(pts,fill=(70,10,16,255),width=22,joint='curve'); d.line(pts,fill=(130,24,36,255),width=14,joint='curve')
for p in pts[1:]: d.ellipse((p[0]-9,p[1]-9,p[0]+9,p[1]+9),fill=(160,40,52,255))
d.ellipse((100,24,124,48),fill=(30,0,6,255)); d.ellipse((108,30,116,42),fill=(255,230,60,255)); d.line([(112,31),(112,41)],fill=(0,0,0,255),width=2)
im.resize((16,16),Image.LANCZOS).save(R+'textures/item/parasite.png')
json.dump({"parent":"minecraft:item/generated","textures":{"layer0":"kagune:item/parasite"}},open(R+'models/item/parasite.json','w'))

# кофе: 2D-иконка для инвентаря
im=Image.new('RGBA',(16,16),(0,0,0,0)); d=ImageDraw.Draw(im)
d.rectangle((4,2,11,3),fill=(222,222,228,255)); d.rectangle((3,4,12,4),fill=(205,205,212,255))
d.polygon([(4,5),(11,5),(10,14),(5,14)],fill=(240,235,225,255))
d.rectangle((4,7,11,11),fill=(112,70,40,255)); d.rectangle((5,12,10,14),fill=(240,235,225,255))
d.line([(5,7),(5,11)],fill=(150,100,60,255)); d.line([(7,0),(6,1)],fill=(220,220,220,170)); d.line([(9,0),(8,1)],fill=(220,220,220,170))
im.save(R+'textures/item/coffee.png')
# 3D-текстура стаканчика: 4 цветных квадранта
im=Image.new('RGBA',(16,16)); d=ImageDraw.Draw(im)
d.rectangle((0,0,7,7),fill=(222,222,228,255)); d.rectangle((8,0,15,7),fill=(240,235,225,255))
d.rectangle((0,8,7,15),fill=(112,70,40,255)); d.rectangle((8,8,15,15),fill=(58,34,20,255))
im.save(R+'textures/item/coffee_3d.png')
def box(f,t,uv):
    face={"texture":"#0","uv":uv}
    return {"from":f,"to":t,"faces":{k:dict(face) for k in("north","south","east","west","up","down")}}
CUP=[8,0,16,8]; LID=[0,0,8,8]; SLV=[0,8,8,16]; COF=[8,8,16,16]
els=[box([5.5,0,5.5],[10.5,1,10.5],CUP),box([5,1,5],[11,8,11],CUP),box([4.9,2.5,4.9],[11.1,6.5,11.1],SLV),
     box([4.5,8,4.5],[11.5,9,11.5],LID),box([6.6,9,6.6],[9.4,10,9.4],LID)]
disp={"thirdperson_righthand":{"rotation":[0,0,0],"translation":[0,2.5,1],"scale":[0.75,0.75,0.75]},
      "thirdperson_lefthand":{"rotation":[0,0,0],"translation":[0,2.5,1],"scale":[0.75,0.75,0.75]},
      "firstperson_righthand":{"rotation":[0,45,0],"translation":[1,2,0],"scale":[0.9,0.9,0.9]},
      "firstperson_lefthand":{"rotation":[0,45,0],"translation":[1,2,0],"scale":[0.9,0.9,0.9]},
      "ground":{"translation":[0,2,0],"scale":[0.7,0.7,0.7]},"head":{"translation":[0,12,0],"scale":[0.9,0.9,0.9]}}
json.dump({"textures":{"0":"kagune:item/coffee_3d","particle":"kagune:item/coffee_3d"},"elements":els,"display":disp},open(R+'models/item/coffee_3d.json','w'),indent=1)
json.dump({"parent":"minecraft:item/generated","textures":{"layer0":"kagune:item/coffee"}},open(R+'models/item/coffee_2d.json','w'))
# в инвентаре/рамке/на земле — плоский спрайт, в руках — 3D
json.dump({"loader":"forge:separate_transforms","gui_light":"front",
  "base":{"parent":"kagune:item/coffee_3d"},
  "perspectives":{"gui":{"parent":"kagune:item/coffee_2d"},"fixed":{"parent":"kagune:item/coffee_2d"},"ground":{"parent":"kagune:item/coffee_2d"}}},
  open(R+'models/item/coffee.json','w'),indent=1)

# ================= иконки =================
def base(t):
    im=Image.new('RGBA',(S,S),(0,0,0,0)); d=ImageDraw.Draw(im)
    d.ellipse((2,2,S-3,S-3),fill=(14,8,12,255),outline=LIGHT[t]+(255,),width=5); return im,d
def bez(p0,p1,p2,n=14):
    return [((1-t)**2*p0[0]+2*(1-t)*t*p1[0]+t*t*p2[0],(1-t)**2*p0[1]+2*(1-t)*t*p1[1]+t*t*p2[1]) for t in [i/n for i in range(n+1)]]
def crystal(d,x,y,h,w,ang,col,hi):
    ca,sa=math.cos(ang),math.sin(ang)
    P=lambda px,py:(x+px*ca-py*sa,y+px*sa+py*ca)
    d.polygon([P(0,-h),P(w,0),P(0,h*0.6),P(-w,0)],fill=col,outline=hi)
def jaws(d,cx,cy,s,col,tooth,o=0.5):
    for sg in (-1,1):
        d.polygon([(cx-s*0.6,cy+sg*s*0.1),(cx-s*0.2,cy+sg*s*0.9),(cx+s,cy+sg*s*o)],fill=col)
        for k in range(4):
            tx=cx-s*0.1+k*s*0.28; ty=cy+sg*(s*0.12+(tx-cx)*o*0.55)
            d.polygon([(tx,ty),(tx+s*0.1,ty),(tx+s*0.05,ty-sg*s*0.28)],fill=tooth)
def heart(d,cx,cy,s,col):
    d.ellipse((cx-s,cy-s,cx,cy),fill=col); d.ellipse((cx,cy-s,cx+s,cy),fill=col); d.polygon([(cx-s,cy-s*0.3),(cx+s,cy-s*0.3),(cx,cy+s*1.1)],fill=col)
def segs(d,pts,col,leg,w=10):
    for i,p in enumerate(pts):
        d.ellipse((p[0]-w,p[1]-w,p[0]+w,p[1]+w),fill=col)
        d.line([(p[0]-w,p[1]),(p[0]-w-9,p[1]+8)],fill=leg,width=3); d.line([(p[0]+w,p[1]),(p[0]+w+9,p[1]+8)],fill=leg,width=3)
def save(im,t,i): im.resize((32,32),Image.LANCZOS).save(R+f'textures/gui/{t}_{i}.png')
L=lambda t:LIGHT[t]+(255,); C=lambda t:COL[t]+(255,)
t='rinkaku'
im,d=base(t)
for k,(sx,ex) in enumerate([(30,98),(98,30),(40,88),(88,40)]): d.line(bez((sx,100),((sx+ex)/2,20+k*8),(ex,70+k*6)),fill=L(t) if k%2 else C(t),width=9,joint='curve')
save(im,t,0)
im,d=base(t)
for k in range(3): d.line(bez((30+k*34,110),(40+k*30,50),(64,56)),fill=L(t),width=8,joint='curve')
d.ellipse((54,46,74,66),fill=(255,255,255,255)); save(im,t,1)
im,d=base(t)
d.line(bez((30,100),(30,34),(84,34)),fill=L(t),width=9,joint='curve'); d.polygon([(84,18),(110,34),(84,52)],fill=L(t)); d.line([(30,100),(30,118)],fill=C(t),width=9); save(im,t,2)
im,d=base(t)
for x in (36,56,76,96): d.line([(x,18),(x,86)],fill=L(t),width=8)
d.ellipse((20,86,108,112),outline=L(t),width=5); d.line([(30,100),(98,100)],fill=C(t),width=4); save(im,t,3)
im,d=base(t)
for k in range(10):
    a=k*math.pi/5; d.line([(64,64),(64+math.cos(a)*50,64+math.sin(a)*50)],fill=L(t) if k%2 else C(t),width=7)
d.ellipse((50,50,78,78),fill=(255,230,230,255)); save(im,t,4)
t='ukaku'
im,d=base(t)
for k in range(5): crystal(d,64+(k-2)*18,70-abs(k-2)*6,34,9,(k-2)*0.28,C(t),L(t))
save(im,t,0)
im,d=base(t)
for k in range(5): d.polygon([(30,56+k*8),(104-k*8,40+k*14),(60,64+k*8)],fill=L(t) if k%2 else C(t))
for y in (36,64,92): d.line([(10,y),(40,y)],fill=(255,255,255,200),width=3)
save(im,t,1)
im,d=base(t)
for k in range(6):
    a=k*math.pi/3; crystal(d,64+math.cos(a)*34,64+math.sin(a)*34,18,6,a+math.pi/2,C(t),L(t))
d.ellipse((52,52,76,76),outline=L(t),width=4); save(im,t,2)
im,d=base(t)
for k in range(8):
    a=k*math.pi/4; crystal(d,64+math.cos(a)*30,64+math.sin(a)*30,28,8,a+math.pi/2,C(t) if k%2 else L(t),(255,255,255,255))
save(im,t,3)
im,d=base(t)
for k in range(4):
    x=30+k*22; crystal(d,x+10,40+k*10,26,8,0.6,C(t) if k%2 else L(t),L(t)); d.line([(x-14,6+k*10),(x+4,34+k*10)],fill=(255,150,190,160),width=4)
d.line([(14,112),(114,112)],fill=L(t),width=5); save(im,t,4)
t='koukaku'
im,d=base(t)
d.polygon([(30,102),(86,24),(106,24),(106,42),(48,112)],fill=L(t)); d.polygon([(30,102),(48,112),(26,118)],fill=C(t)); d.line([(34,94),(92,28)],fill=(255,255,255,255),width=3); save(im,t,0)
im,d=base(t)
d.polygon([(34,26),(94,26),(94,70),(64,108),(34,70)],fill=C(t),outline=L(t)); d.line([(64,30),(64,100)],fill=L(t),width=5); d.line([(38,56),(90,56)],fill=L(t),width=5); save(im,t,1)
im,d=base(t)
d.polygon([(54,14),(74,14),(74,50),(94,50),(94,64),(34,64),(34,50),(54,50)],fill=L(t))
d.line([(20,98),(50,84),(64,112),(80,84),(108,98)],fill=C(t),width=7); d.line([(24,110),(104,110)],fill=L(t),width=4); save(im,t,2)
im,d=base(t)
d.rectangle((28,52,100,100),fill=C(t),outline=L(t))
for x in (28,52,76): d.rectangle((x,36,x+16,52),fill=L(t))
d.rectangle((54,70,74,100),fill=(14,8,12,255)); save(im,t,3)
im,d=base(t)
d.rectangle((54,14,74,70),fill=C(t)); d.rectangle((26,14,102,44),fill=L(t))
for k in range(8):
    a=k*math.pi/4; d.line([(64,96),(64+math.cos(a)*40,96+math.sin(a)*22)],fill=L(t),width=5)
save(im,t,4)
t='noro'
im,d=base(t); jaws(d,50,64,48,C(t),(255,255,255,255),0.5); save(im,t,0)
im,d=base(t); jaws(d,50,64,40,C(t),(255,255,255,255),0.45); d.polygon([(100,60),(124,64),(100,68)],fill=L(t)); d.line([(124,64),(88,64)],fill=L(t),width=4); save(im,t,1)
im,d=base(t); d.rectangle((52,22,76,106),fill=L(t)); d.rectangle((22,52,106,76),fill=L(t)); d.ellipse((56,56,72,72),fill=(255,255,255,255)); save(im,t,2)
im,d=base(t); jaws(d,44,44,34,C(t),(255,255,255,255),0.5); heart(d,84,92,16,L(t)); save(im,t,3)
im,d=base(t)
for (cx,cy,s) in ((34,34,22),(94,34,22),(34,94,22),(94,94,22)): jaws(d,cx,cy,s,C(t),(255,255,255,255),0.5)
d.ellipse((54,54,74,74),fill=L(t)); save(im,t,4)
t='centipede'
PUR=(140,70,200,255)
im,d=base(t)  # четверной разрыв: четыре многоножки сходятся к цели
for sx,sy in ((24,30),(104,30),(24,100),(104,100)):
    segs(d,[(sx+(64-sx)*k/4,sy+(64-sy)*k/4) for k in range(4)],C(t),PUR,6)
d.ellipse((54,54,74,74),fill=(255,255,255,255)); save(im,t,0)
im,d=base(t)  # хищный захват: две многоножки хватают
segs(d,[(24+k*10,30+k*8) for k in range(5)],C(t),PUR,7); segs(d,[(104-k*10,30+k*8) for k in range(5)],C(t),PUR,7)
d.ellipse((50,70,78,98),fill=(255,230,230,255)); save(im,t,1)
im,d=base(t)  # разящий взмах
pts=bez((24,96),(40,20),(104,34),10); segs(d,pts,C(t),PUR,8); d.polygon([(100,22),(116,38),(96,44)],fill=L(t)); save(im,t,2)
im,d=base(t)  # кошмар: глаз с чёрными лучами
for k in range(12):
    a=k*math.pi/6; d.line([(64,64),(64+math.cos(a)*54,64+math.sin(a)*54)],fill=(0,0,0,255) if k%2 else (90,10,25,255),width=6)
d.ellipse((24,40,104,88),fill=(235,235,240,255)); d.ellipse((44,44,84,84),fill=(170,15,35,255)); d.rectangle((60,44,68,84),fill=(0,0,0,255)); save(im,t,3)
im,d=base(t)  # призыв: многоножка тянет к точке
segs(d,[(30+k*14,100-k*12) for k in range(6)],C(t),PUR,7); d.ellipse((92,22,112,42),fill=(255,255,255,255)); d.polygon([(100,18),(124,10),(112,34)],fill=L(t)); save(im,t,4)
im,d=base(t)  # кровавое перерождение: капли и рост
segs(d,[(40+k*12,86-k*10) for k in range(5)],C(t),PUR,9)
for x,y in ((26,26),(60,16),(98,30),(90,98)):
    d.ellipse((x-8,y-4,x+8,y+12),fill=(190,12,30,255)); d.polygon([(x-7,y),(x+7,y),(x,y-14)],fill=(190,12,30,255))
save(im,t,5)

def sym(t):
    im=Image.new('RGBA',(S,S),(0,0,0,0)); d=ImageDraw.Draw(im)
    if t=='rinkaku':
        for sx,ex in ((30,20),(54,50),(74,78),(98,108)): d.line(bez((64,104),((sx+64)/2,60),(ex,16)),fill=L(t),width=9,joint='curve')
    elif t=='ukaku':
        for k in range(5): crystal(d,64+(k-2)*22,70-abs(k-2)*10,50-abs(k-2)*6,12,(k-2)*0.35,C(t),L(t))
    elif t=='koukaku':
        d.polygon([(30,100),(40,30),(64,14),(88,30),(98,100),(64,114)],fill=C(t),outline=L(t)); d.line([(64,18),(64,110)],fill=L(t),width=5)
        d.polygon([(14,60),(30,40),(30,86)],fill=L(t)); d.polygon([(114,60),(98,40),(98,86)],fill=L(t))
    elif t=='noro':
        jaws(d,48,64,64,C(t),(255,255,255,255),0.45); d.ellipse((12,50,30,78),fill=L(t))
    else:
        for sx,ex in ((30,18),(54,44),(74,84),(98,110)): segs(d,bez((64,108),((sx+64)/2,56),(ex,16),7),C(t),PUR,7)
    im.resize((64,64),Image.LANCZOS).save(R+f'textures/gui/symbol_{t}.png')
for t in TYPES: sym(t)
im=Image.new('RGBA',(S,S),(0,0,0,0)); d=ImageDraw.Draw(im)
d.ellipse((2,2,S-3,S-3),fill=(14,8,12,255),outline=(200,200,210,255),width=5)
d.pieslice((10,30,118,98),180,360,fill=(235,235,240,255)); d.pieslice((10,30,118,98),0,180,fill=(235,235,240,255))
d.ellipse((38,36,90,92),fill=(150,20,30,255)); d.ellipse((58,40,70,88),fill=(0,0,0,255))
im.resize((32,32),Image.LANCZOS).save(R+'textures/gui/passive.png')

# иконки прокачки: у каждого кагуне свой цвет (up_<ветка>_<тип>.png)
def upicons(t):
    col=COL[t]; lt=LIGHT[t]
    dark=tuple(max(0,int(c*0.22)) for c in col)+(255,)
    ACC=lt+(255,); MID=tuple(min(255,int(c*1.35)) for c in col)+(255,)
    def wrap(name,fn):
        im=Image.new('RGBA',(S,S),(0,0,0,0)); d=ImageDraw.Draw(im)
        d.ellipse((2,2,S-3,S-3),fill=dark,outline=ACC,width=6); fn(d)
        im.resize((32,32),Image.LANCZOS).save(R+f'textures/gui/up_{name}_{t}.png')
    def f_range(d):
        d.line([(26,64),(96,64)],fill=MID,width=10); d.polygon([(90,40),(118,64),(90,88)],fill=ACC); d.line([(26,44),(26,84)],fill=ACC,width=6)
    def f_speed(d):
        for y in (44,64,84): d.line([(20,y),(70,y)],fill=MID,width=7)
        d.polygon([(64,34),(112,64),(64,94)],fill=ACC)
    def f_power(d):
        for k in range(3): d.line(bez((30+k*22,106),(36+k*22,60),(52+k*22,28)),fill=MID if k!=1 else ACC,width=9,joint='curve')
    def f_cd(d):
        d.polygon([(38,24),(90,24),(64,64),(90,104),(38,104),(64,64)],outline=ACC,fill=dark); d.polygon([(52,92),(76,92),(64,76)],fill=MID)
    wrap('range',f_range); wrap('speed',f_speed); wrap('power',f_power); wrap('cd',f_cd)
for t in TYPES: upicons(t)

# ================= lang =================
N={
'rinkaku':[('Кровавый шквал','Четыре щупальца поочерёдно бьют справа и слева серией быстрых ударов.'),
 ('Хватка хищника','Щупальца хватают противника и притягивают его к тебе.'),
 ('Кагуне-крюк','Щупальце цепляется за поверхность и тянет тебя к точке зацепления.'),
 ('Кровавый разлом','Все четыре щупальца разом бьют по области вокруг тебя.'),
 ('Кровавый апокалипсис','Серия мощных ударов щупалец по ближайшим противникам.'),
 ('Жажда крови','Здоровье ниже 50%: скорость +30%, урон +50%, перезарядка в 3 раза быстрее.')],
'ukaku':[('Кристальный залп','Крылья выпускают веер острых красных кристаллов по взгляду.'),
 ('Воздушный рывок','Быстрый рывок вперёд на крыльях.'),
 ('Крылья бури','Кристаллы вращаются вокруг тебя и поражают ближайших врагов.'),
 ('Кристальный шторм','Большой залп кристаллов по выбранному направлению.'),
 ('Метеоритный дождь','На выбранную область обрушивается множество красных кристаллов.'),
 ('Лёгкость хищника','Здоровье ниже 50%: скорость +30%, прыжок выше.')],
'koukaku':[('Клинок разрушения','Броня превращается в огромный клинок и наносит мощный удар.'),
 ('Стена защиты','На короткое время резко снижает входящий урон.'),
 ('Землетрясение','Удар по земле: ударная волна отбрасывает ближайших врагов.'),
 ('Стальной бастион','Броня усиливается и даёт дополнительную защиту.'),
 ('Абсолютное крушение','Кагуне становится огромным молотом и бьёт по большой области.'),
 ('Железная плоть','При низком здоровье даёт дополнительное сопротивление урону.')],
'noro':[('Укус чудовища','Четыре щупальца по очереди бросаются на врага и кусают.'),
 ('Пожирающий захват','Пасти хватают противника и притягивают к тебе.'),
 ('Регенерация','Ты восстанавливаешь часть здоровья.'),
 ('Плоть бездны','Щупальца атакуют ближайших врагов, часть урона лечит тебя.'),
 ('Пожирание','Все четыре щупальца разом атакуют ближайших врагов.'),
 ('Бессмертная плоть','Здоровье ниже 30%: сильнее регенерация и выше защита.')],
'centipede':[('Четверной разрыв','Четыре многоножки вырываются из спины и одновременно бьют выбранную цель серией мощных ударов.'),
 ('Хищный захват','Две многоножки хватают врага, наносят большой урон, притягивают к тебе и ненадолго оглушают.'),
 ('Разящий взмах','Мощный взмах одной многоножкой по врагам перед тобой.'),
 ('Кошмар','Все в радиусе 20 блоков: замедление II, слабость II и слепота на 5 с. Ты невосприимчив и получаешь +15% урона, +10% скорости, перезарядка в 1,5 раза быстрее.'),
 ('Призыв многоножки','Многоножка притягивает тебя к точке, на которую ты смотришь (до 40 блоков).'),
 ('Кровавое перерождение','Многоножки кровоточат, растут и удлиняются. Перезарядка в 2 раза быстрее, +10% урона, 30% шанс наложить Метку смерти.'),
 ('Инстинкт многоножки','Здоровье ниже 40%: +50% урона, +40% скорости, перезарядка в 3,5 раза быстрее, 60% шанс Метки смерти (10% макс. здоровья в секунду 3 с).')]}
lang={"item.kagune.parasite":"Паразит","item.kagune.coffee":"Кофе","itemGroup.kagune":"Токийский гуль — Кагуне",
 "key.categories.kagune":"Tokyo Ghoul — Kagune Controls",
 "key.kagune.wheel":"Колесо способностей","key.kagune.use":"Использовать выбранную способность","key.kagune.upgrade":"Прокачка кагуне",
 "key.kagune.skill1":"Способность 1","key.kagune.skill2":"Способность 2","key.kagune.skill3":"Способность 3",
 "key.kagune.skill4":"Способность 4","key.kagune.skill5":"Способность 5","key.kagune.skill6":"Способность 6","key.kagune.crawl":"Режим передвижения кагуне",
 "entity.kagune.crystal":"Кристалл",
 "message.kagune.got":"Ты получил кагуне: %s","message.kagune.none":"У тебя нет кагуне. Съешь «Паразита».",
 "message.kagune.cooldown":"Перезарядка: %s с","message.kagune.notarget":"Нет цели","message.kagune.crawl.on":"Режим передвижения: ВКЛ","message.kagune.crawl.off":"Режим передвижения: ВЫКЛ",
 "message.kagune.point":"+1 очко кагуне","message.kagune.pkcool":"С этого игрока очко пока не получить (20 минут)","message.kagune.coffee":"Кофе бодрит: Сила II на 1 минуту",
 "message.kagune.fp.on":"От первого лица: кагуне видны при ходьбе","message.kagune.fp.off":"От первого лица: кагуне видны только при атаках","key.kagune.fp":"Показ кагуне от 1-го лица при ходьбе (вкл/выкл)",
 "message.kagune.nocrawl":"У этого кагуне нет режима передвижения",
 "commands.kagune.unknown":"Неизвестный тип кагуне: %s","commands.kagune.none":"никакого","commands.kagune.done":"Готово: затронуто игроков — %s","commands.kagune.points":"Очки кагуне: %s",
 "message.kagune.upgraded":"Улучшено: %s","message.kagune.nopoints":"Недостаточно очков",
 "kagune.wheel.passive":"Пассивная способность","kagune.wheel.cooldown":"Перезарядка: %s с","kagune.wheel.select":"ЛКМ — выбрать",
 "kagune.type.rinkaku":"Ринкаку","kagune.type.ukaku":"Укаку","kagune.type.koukaku":"Коукаку","kagune.type.noro":"Норо","kagune.type.centipede":"Многоножка",
 "kagune.up.title":"Эволюция","kagune.up.title.rinkaku":"Кровавая эволюция","kagune.up.title.ukaku":"Кристальная огранка","kagune.up.title.koukaku":"Закалка брони","kagune.up.title.noro":"Мутация плоти","kagune.up.title.centipede":"Рост хитина","kagune.up.points":"Очки: %s","kagune.up.kills":"Убито мобов: %s (каждые 30 — очко)","kagune.up.max":"МАКС","kagune.up.cost":"Цена: %s","kagune.up.click":"ЛКМ — улучшить",
 "kagune.up.range.name":"Дальность","kagune.up.range.desc":"Дальность атак способностей",
 "kagune.up.speed.name":"Скорость","kagune.up.speed.desc":"Скорость передвижения",
 "kagune.up.power.name":"Сила","kagune.up.power.desc":"Сила кагуне (урон способностей)",
 "kagune.up.cd.name":"Перезарядка","kagune.up.cd.desc":"Время перезарядки способностей"}
for t in TYPES:
    for i,(n,ds) in enumerate(N[t]):
        lang[f"kagune.{t}.{i}.name"]=n; lang[f"kagune.{t}.{i}.desc"]=ds
for l in ('ru_ru','en_us'): json.dump(lang,open(R+f'lang/{l}.json','w'),ensure_ascii=False,indent=1)
json.dump({"pack":{"description":"Kagune","pack_format":15}},open('src/main/resources/pack.mcmeta','w'))
json.dump({"type":"minecraft:crafting_shapeless","ingredients":[{"item":"minecraft:rotten_flesh"},{"item":"minecraft:spider_eye"},{"item":"minecraft:fermented_spider_eye"}],
 "result":{"item":"kagune:parasite"}},open('src/main/resources/data/kagune/recipes/parasite.json','w'),indent=1)
json.dump({"type":"minecraft:crafting_shapeless","ingredients":[{"item":"minecraft:cocoa_beans"},{"item":"minecraft:cocoa_beans"},{"item":"minecraft:sugar"},{"item":"minecraft:paper"}],
 "result":{"item":"kagune:coffee"}},open('src/main/resources/data/kagune/recipes/coffee.json','w'),indent=1)
