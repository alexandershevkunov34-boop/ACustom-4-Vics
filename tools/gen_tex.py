import numpy as np, sys
from PIL import Image
OUT=sys.argv[1]; N=256
def fbm(seed, n, octaves=6):
    rng=np.random.default_rng(seed); out=np.zeros((n,n)); amp=1.0; tot=0
    for o in range(octaves):
        res=4*2**o
        g=rng.random((res+1,res+1))
        # periodic-free bicubic-ish smooth upsample via smoothstep bilinear
        xs=np.linspace(0,res,n,endpoint=False); i=xs.astype(int); f=xs-i; f=f*f*(3-2*f)
        a=g[np.ix_(i,i)]; b=g[np.ix_(i,i+1)]; c=g[np.ix_(i+1,i)]; d=g[np.ix_(i+1,i+1)]
        fx=f[None,:]; fy=f[:,None]
        v=a*(1-fx)*(1-fy)+b*fx*(1-fy)+c*(1-fx)*fy+d*fx*fy
        out+=v*amp; tot+=amp; amp*=0.52
    return out/tot
yy,xx=np.mgrid[0:N,0:N]; cx=(xx-N/2+0.5)/(N/2); cy=(yy-N/2+0.5)/(N/2)
for k in range(4):
    n1=fbm(100+k,N); n2=fbm(200+k,N,5)
    # domain-warped radius for billowy edge
    wx=cx+(n1-0.5)*0.55; wy=cy+(n2-0.5)*0.55
    r=np.sqrt(wx**2+wy**2)
    base=np.clip(1-r/0.92,0,1)
    base=base*base*(3-2*base)                     # smooth falloff
    dens=np.clip(base*(0.55+0.9*n1)-0.06,0,1)     # billowy internal density
    dens=dens**0.9
    # fade hard to zero near the quad border (no square edges)
    edge=np.clip((1-np.sqrt(cx**2+cy**2))/0.18,0,1); edge=edge*edge*(3-2*edge)
    a=np.clip(dens*edge,0,1)
    # fake volumetric shading: light from upper-left, darker lower-right and in thick core
    shade=0.80+0.20*np.clip(-(cx*0.6+cy*0.8)*0.8+0.5,0,1)-0.10*dens
    shade=np.clip(shade,0.45,1.0)
    rgb=np.stack([shade*1.0,shade*0.995,shade*0.985],-1)
    img=np.dstack([np.clip(rgb*255,0,255),np.clip(a*255,0,255)]).astype(np.uint8)
    Image.fromarray(img,'RGBA').save(f'{OUT}/smoke_{k}.png')
print('ok')
