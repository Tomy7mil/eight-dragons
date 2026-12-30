"""The square logo: the eye of a dragon, with the gems of the eight elements around it. Everything is drawn here, and the gems are our own. python3 icon.py <out.png> <folder with the gems> [wide]
Wide: the banner for the list of mods, with the name."""
import numpy as np, sys
from PIL import Image, ImageDraw
from pathlib import Path
GEMS=Path(sys.argv[2]); WIDE=len(sys.argv)>3
N=160; K=5
yy,xx=np.mgrid[0:N,0:N].astype(float); cx,cy=(49,84) if WIDE else (80,84)
# a little tilt: it looks down at whoever looks at it
a=np.radians(-13); X=(xx-cx)*np.cos(a)+(yy-cy)*np.sin(a); Y=-(xx-cx)*np.sin(a)+(yy-cy)*np.cos(a)
W=47.0
up=lambda x: -18*np.clip(1-(np.abs(x+6)/(W+6))**2.6,0,1)**0.9
lo=lambda x: 25*np.clip(1-(np.abs(x-3)/(W+3))**1.8,0,1)**1.05
open_=(np.abs(X)<W)&(Y>up(X))&(Y<lo(X))
def noise(seed,s):
    r=np.random.default_rng(seed).random((N//s+3,N//s+3)); im=Image.fromarray((r*255).astype('uint8')).resize(((N//s+3)*s,)*2,Image.BICUBIC); return np.asarray(im)[:N,:N]/255
def ramp(cols,v):
    c=np.array([[int(h[i:i+2],16) for i in (0,2,4)] for h in cols],float); v=np.clip(v,0,0.9999)*len(cols); return c[v.astype(int)]
# scales, in rows that follow the lids
img=np.zeros((N,N,3))
R=np.hypot(X/1.25,Y); rows=np.where(Y<0,np.abs(Y-up(X)),np.abs(Y-lo(X)))
best=np.full((N,N),9e9); val=np.zeros((N,N)); rng=np.random.default_rng(5)
s=15.0
for j in range(-9,10):
    for i in range(-9,10):
        px=(i+(j%2)*0.5)*s; py=j*s*0.72
        d=np.hypot((X-px)/1.0,(Y-py)/0.92+ (X-px)**2*0.035)
        t=rng.random()*0.16
        m=d<best; best=np.where(m,d,best); val=np.where(m,0.62-d/s*0.62-(Y-py)/s*0.34+t,val)
edge=np.clip(rows/34,0,1); shade=val*(1-0.30*edge)*(1.25-np.clip(np.hypot(xx-cx,yy-80)/112,0,1)*1.0)
img[:]=ramp(['0a0810','14111f','201b33','2e2748','40365f','564a7c','74659c'],shade*1.35)
# warm light that the eye throws on the scales beside it
near=np.exp(-rows/7.0)*(~open_); lit=near*(0.35+val)
img+=np.stack([lit*150,lit*78,lit*22],-1)*np.clip(1-np.abs(X)/60,0,1)[...,None]
# the lids: a ridge that stands out
rim=(np.minimum(rows,np.where(np.abs(X)>W,np.hypot(np.abs(X)-W,Y),99))<4.2)&(~open_)&(np.abs(X)<W+4)
img=np.where(rim[...,None],ramp(['1b1420','33222c','5a3630','8a5534','c08246'],np.clip(1-rows/4.2,0,1)*np.where(Y<0,0.55,0.95)+noise(3,4)*0.12),img)
# heavy plates over the eye, one upon the other: they hang over the lid and make it look angry
base=Image.fromarray(np.clip(img,0,255).astype('uint8')); PLATES=[]
def at(x,y): return (cx+x*np.cos(-a)+y*np.sin(-a), cy-x*np.sin(-a)+y*np.cos(-a))
def plates(d):
    for x,h,w in ((47,9,8),(36,13,9.5),(22,16,10.5),(6,18,11.5),(-11,19,12),(-28,18,12),(-44,14,10.5)):
        y=float(up(np.array(float(np.clip(x,-44,40)))))+2.2-0.05*x
        p=lambda u,v: at(x+u*w,y-v*h)
        d.polygon([p(-1.18,-.12),p(-1.12,.72),p(-.35,1.16),p(.72,1.02),p(1.12,.5),p(1.0,-.14),p(0,-.3)],fill='#07050c')
        d.polygon([p(-1.0,0),p(-.96,.64),p(-.3,1.0),p(.62,.88),p(.96,.44),p(.86,-.02),p(0,-.14)],fill='#342b50')
        d.polygon([p(-.96,.64),p(-.3,1.0),p(.62,.88),p(.96,.44),p(.1,.52)],fill='#574a7e')
        d.polygon([p(-.3,1.0),p(.62,.88),p(.96,.44),p(.42,.62)],fill='#7a6ba6')
        d.line([p(-.9,.68),p(-.3,.98),p(.6,.86)],fill='#a99bd0')
        d.line([p(-.9,.02),p(0,-.1),p(.8,0)],fill='#8a4a22')
img=np.asarray(base).astype(float)
# the white of it, that is not white
ball=np.clip(1-np.hypot(X/52,Y/28),0,1); img=np.where(open_[...,None],ramp(['0b0508','1e0c0c','3a1710','5c2814'],ball*1.0+0.05),img)
# iris: eight colours that run into each other
r=np.hypot(X,Y-1); cols=np.array([[255,236,150],[255,196,70],[250,140,34],[214,78,20],[140,34,16]],float)
q=np.clip(r/21*4,0,3.999); k=q.astype(int); f=(np.round((q-k)*3)/3)[...,None]; iris=cols[k]*(1-f)+cols[k+1]*f
RI=21.5; ang=np.arctan2(Y-1,X); fibre=0.5+0.5*np.sin(ang*46+np.sin(r*0.9)*1.3); 
lum=0.80+0.30*np.round(fibre*2)/2; lum=np.where(r>RI-2.2,0.34,lum)
img=np.where((open_&(r<RI))[...,None],iris*lum[...,None],img)
# the slit
half=4.6*np.clip(1-(np.abs(Y-2)/23)**2,0,1)**0.8; slit=open_&(np.abs(X)<half)&(r<RI-0.5)
img=np.where((open_&(np.abs(X)<half+1.3)&(r<RI-1)&~slit)[...,None],img*0.45,img); img=np.where(slit[...,None],np.array([5,3,8.]),img)
# the shadow of the upper lid, and a light
sh=np.clip(1-(Y-up(X))/9,0,1)*open_; img*=(1-0.72*np.round(sh*4)/4)[...,None]
for (hx,hy,hw,hh,v) in ((-9,-7,3.2,2.2,1),(8,10,1.5,1.1,.6)):
    m=open_&(np.abs(X-hx)/hw+np.abs(Y-hy)/hh<1.25); img=np.where(m[...,None],img*(1-v)+np.array([255,250,236])*v,img)
im=Image.fromarray(np.clip(img,0,255).astype('uint8')); plates(ImageDraw.Draw(im))
if WIDE:
    from PIL import ImageFont, ImageFilter
    im=im.crop((0,44,160,124)).resize((640,320),Image.NEAREST).convert('RGBA'); x0=512
    dark=Image.new('L',(640,1)); dark.putdata([int(150*min(1,max(0,(x-330)/110))) for x in range(640)]); im.paste(Image.new('RGBA',im.size,(6,4,10,255)),(0,0),dark.resize(im.size))
    d=ImageDraw.Draw(im); font=ImageFont.truetype('/usr/share/fonts/truetype/liberation/LiberationSerif-Bold.ttf',60)
    for t,y in (('Eight',62),('Dragons',122)):
        x=x0-d.textlength(t,font=font)/2; d.text((x+3,y+3),t,font=font,fill=(0,0,0,255)); d.text((x,y),t,font=font,fill=(232,200,120,255))
    for n,e in enumerate('fire ice lightning water plant earth wind arcane'.split()):
        g=Image.open(GEMS/f'{e}_gem.png').convert('RGBA'); g=g.crop((0,0,g.width,g.width)); g=g.crop(g.getbbox()); im.alpha_composite(g,(int(x0-116+n*29+14.5-g.width/2),int(216-g.height/2)))
    im.convert('RGB').save(sys.argv[1]); raise SystemExit
im=im.convert('RGBA')
order='fire earth lightning wind ice water plant arcane'.split()
for n,e in enumerate(order):
    g=Image.open(GEMS/f'{e}_gem.png').convert('RGBA'); g=g.crop((0,0,g.width,g.width)); g=g.crop(g.getbbox()); t=2*np.pi*(n+0.5)/8-np.pi/2
    x,y=80+np.cos(t)*67-g.width/2,80+np.sin(t)*67-g.height/2; x,y=int(round(x)),int(round(y))
    dark=Image.new('RGBA',g.size,(6,4,10,255)); 
    for ox,oy in ((-1,0),(1,0),(0,-1),(0,1),(1,1),(1,2),(0,2)): im.paste(dark,(x+ox,y+oy),g.getchannel('A').point(lambda v:255*(v>90)))
    im.alpha_composite(g,(x,y))
im=im.convert('RGB')
im.resize((N*K,)*2,Image.NEAREST).save(sys.argv[1])
