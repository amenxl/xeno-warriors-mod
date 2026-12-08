"""Story menu banners (textures/gui/story/<path>.png, 512x256): the user's banner background (Dec 2026), recoloured to each
storyline's colour, with its characters - the user's art (tools/xw/story/art) or their HUD portraits - and group logos.
Run: python3 -I tools/xw/story/banners2.py [out dir (default: the mod's gui/story)]"""
import sys, math, os, colorsys
import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageChops
R='/home/claude/xeno-warriors-mod/src/main/resources/assets/xenowarriors/textures/gui/'
HERE=os.path.dirname(os.path.abspath(__file__))
ART=HERE+'/art/'
OUT=sys.argv[1] if len(sys.argv)>1 else R+'story'
W,H=512,256
def rgb(c): return ((c>>16)&255,(c>>8)&255,c&255)
BASE=np.asarray(Image.open(ART+'banner_base.png').convert('RGB').resize((W,H),Image.LANCZOS)).astype(float)/255
def bg(col):
    """The user's purple banner, turned to this colour: its hue swapped, its light and shade kept."""
    th,ts,tv=colorsys.rgb_to_hsv(*[v/255 for v in rgb(col)])
    out=np.zeros_like(BASE)
    import numpy as _np
    r,g,b=BASE[...,0],BASE[...,1],BASE[...,2]
    mx=_np.maximum(_np.maximum(r,g),b); mn=_np.minimum(_np.minimum(r,g),b)
    s=_np.where(mx>0,(mx-mn)/_np.maximum(mx,1e-6),0); v=mx
    s2=_np.clip(s*(0.55+0.6*ts),0,1)
    i=int(th*6)%6; f=th*6-int(th*6)
    p=v*(1-s2); q=v*(1-f*s2); t=v*(1-(1-f)*s2)
    sel=[(v,t,p),(q,v,p),(p,v,t),(p,q,v),(t,p,v),(v,p,q)][i]
    out=_np.dstack(sel)
    a=_np.full((H,W,1),1.0)
    return Image.fromarray((_np.dstack([out,a])*255).clip(0,255).astype(_np.uint8),'RGBA')
def portrait(im,who,cx,cy,r,col):
    p=Image.open(R+'hud/portrait_'+who+'_normal.png').convert('RGBA').resize((2*r,2*r),Image.NEAREST)
    sh=Image.new('RGBA',(W,H),(0,0,0,0)); sh.paste((0,0,0,140),(cx-r+4,cy-r+6),p)
    im.alpha_composite(sh.filter(ImageFilter.GaussianBlur(6)))
    im.alpha_composite(p,(cx-r,cy-r))
CROP={'rhalix':(0,0.36),'mikiko':(0.03,0.46),'ultima':(0,0.6),'aioni':(0.1,0.5),'foxgirl':(0,0.5),'kaeru':(0.3,0.62),'mimicry':(0.15,0.6)}
def art(im,name,cx,h,flip=False,top=10):
    a=Image.open(ART+name+'.png').convert('RGBA'); a=a.crop(a.getbbox())
    t,b=CROP.get(name,(0,1)); a=a.crop((0,int(a.height*t),a.width,int(a.height*b)))
    if flip: a=a.transpose(Image.FLIP_LEFT_RIGHT)
    w=int(a.width*h/a.height); a=a.resize((w,h),Image.LANCZOS)
    if t > 0 or name == 'foxgirl':                      # (a cut edge fades out instead of a hard line)
        al=a.split()[3]; px=al.load(); F=26
        for yy in range(min(F,a.height)):
            for xx in range(a.width): px[xx,yy]=int(px[xx,yy]*yy/F)
        if name == 'foxgirl':
            for xx in range(min(F,a.width)):
                for yy in range(a.height): px[xx,yy]=int(px[xx,yy]*xx/F); px[a.width-1-xx,yy]=int(px[a.width-1-xx,yy]*xx/F)
        a.putalpha(al)
    big=Image.new('RGBA',(W,H),(0,0,0,0)); big.alpha_composite(a,(max(0,cx-w//2),top)) if cx-w//2>=0 else big.paste(a,(cx-w//2,top),a)
    sh=Image.new('RGBA',(W,H),(0,0,0,0)); sh.paste((0,0,0,110),(6,4),big)
    im.alpha_composite(sh.filter(ImageFilter.GaussianBlur(5)))
    im.alpha_composite(big)
def logo(im,name,x,y,w,alpha=0.55):
    l=Image.open(R+name+'.png').convert('RGBA'); h=int(l.height*w/l.width); l=l.resize((w,h),Image.LANCZOS)
    a=l.split()[3].point(lambda v:int(v*alpha)); l.putalpha(a); im.alpha_composite(l,(x,y))
def save(im,name): im.save(OUT+'/'+name+'.png')


P=94
T=30
# Season 1
im=bg(0xA02CD2); art(im,'rhalix',256,250,top=T); save(im,'rhalix')
im=bg(0xE8801A); art(im,'mikiko',256,250,top=T); save(im,'mikiko')
im=bg(0x1FE07A); art(im,'mikiko',150,240,top=T); art(im,'rhalix',372,240,True,top=T); save(im,'finale')
im=bg(0xC03030); portrait(im,'senju',256,P,52,0); logo(im,'logo_sky_rebellion',372,48,110,0.55); save(im,'sr')
im=bg(0x6A3AC8); portrait(im,'kyle',256,P,52,0); logo(im,'logo_government',372,48,110,0.55); save(im,'gov')
# Season 2
im=bg(0x40B060); portrait(im,'ava',196,P,50,0); portrait(im,'persephone',316,P,50,0); save(im,'past')
im=bg(0xE8801A); art(im,'mikiko',150,236,top=T); art(im,'ultima',370,240,top=T); save(im,'s2_xeno')
im=bg(0x5AA0E0); portrait(im,'sam',196,P,50,0); portrait(im,'max',316,P,50,0); logo(im,'logo_sky_patrol',394,48,96); save(im,'s2_sp')
im=bg(0x30C070); art(im,'ultima',256,250,top=T); logo(im,'logo_government',396,48,100); save(im,'s2_fall')
im=bg(0xD040A0); art(im,'kyrie',350,240,top=T); portrait(im,'athrea',70,P,42,0); portrait(im,'ranrea',170,P,42,0); save(im,'s2_royals')
im=bg(0xF0A040); art(im,'kaeru',220,240,top=T); art(im,'foxgirl',396,236,top=T); portrait(im,'kyle',62,P,40,0); save(im,'s2_blade')
im=bg(0x8040C0); art(im,'aioni',380,236,top=T+6); portrait(im,'zack',62,P,36,0); portrait(im,'technica',172,P,50,0); save(im,'s2_demons')
im=bg(0xA02CD2); art(im,'mikiko',100,230,top=T); art(im,'ultima',256,230,top=T); art(im,'rhalix',416,236,True,top=T); save(im,'s2_finale')
im=bg(0x5AA0E0); art(im,'kyrie',150,236,top=T); art(im,'rhalix',372,240,True,top=T); logo(im,'logo_sky_patrol',394,48,96); save(im,'s2_spr')
im=bg(0xE04A2A); art(im,'mikiko',300,240,top=T); art(im,'ultima',440,236,True,top=T); portrait(im,'garry',62,P,38,0); portrait(im,'stevie',150,P,38,0); logo(im,'logo_freedom_fighters',8,170,110,0.6); save(im,'s2_ffr')
