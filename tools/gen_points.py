import json, glob, os, sys
ROOT = sys.argv[1]; OUT = sys.argv[2]
items = sorted(glob.glob(f'{ROOT}/data/pointblank/items/*.json'))
KEYS = ['bolt','slide','pump','charging','cocking','chamber','handle','carrier']
SKIP = ['left','right','arm','hand','mag','scope','sight','laser','launcher','shotgun','cannon','reticle','glow','shell','attach','grenade']
LAUNCHERS = {'at4','smaw','javelin'}
OVERRIDE = {'citoricxs':'shell','hs12':'shell','m134minigun':'bone','gm6lynx':'action','m950':'action','p90':'action'}

def bbox(cubes):
    xs=[];ys=[];zs=[]
    for c in cubes:
        o=c['origin'];s=c['size']
        xs+= [o[0],o[0]+s[0]]; ys+=[o[1],o[1]+s[1]]; zs+=[o[2],o[2]+s[2]]
    return (min(xs),max(xs),min(ys),max(ys),min(zs),max(zs)) if xs else None

report=[]; out={}
for f in items:
    d=json.load(open(f))
    if d.get('type')!='gun': continue
    n=d['name']
    g=f'{ROOT}/assets/pointblank/geo/item/{n}.geo.json'
    if not os.path.exists(g):
        report.append((n,'NO GEO')); continue
    bones=json.load(open(g))['minecraft:geometry'][0]['bones']
    byname={b['name']:b for b in bones}
    # body bbox (all cubes, excluding noisy bones)
    body=[c for b in bones if not any(k in b['name'].lower() for k in SKIP) for c in b.get('cubes',[])]
    bb=bbox(body) or (0,0,0,0,0,0)
    msrc='muzzleflash'
    m=byname.get('muzzleflash') or byname.get('muzzle')
    if m: mpos=list(m['pivot'])
    else:
        msrc='bbox-front'; mpos=[0,(bb[2]+bb[3])/2+2,bb[4]]
    bsrc=None; bpos=None
    e=byname.get('_shelleject_')
    if n in OVERRIDE and OVERRIDE[n] in byname:
        b=byname[OVERRIDE[n]]; bx=bbox(b.get('cubes',[]))
        if bx:
            bpos=[min(max((bx[0]+bx[1])/2,-2.0),2.0)+0.0, bx[3]-0.5, bx[4]+(bx[5]-bx[4])*0.5]
        else:
            bpos=list(b['pivot'])
        bsrc='override:'+OVERRIDE[n]
    elif e:
        bpos=list(e['pivot']); bsrc='_shelleject_'
    else:
        cand=[b for b in bones if any(k in b['name'].lower() for k in KEYS) and b.get('cubes') and not any(k in b['name'].lower() for k in ['launcher','shotgun','cannon','left','right'])]
        if cand:
            # prefer the largest-by-volume candidate
            def vol(b): return sum(c['size'][0]*c['size'][1]*c['size'][2] for c in b['cubes'])
            b=max(cand,key=vol); bx=bbox(b['cubes'])
            bpos=[ (bx[0]+bx[1])/2 + (1.0 if (bx[0]+bx[1])/2<0.5 else 0)*0, bx[3]-0.5, bx[4]+(bx[5]-bx[4])*0.6 ]
            bpos[0]=min(max(bpos[0],-2.0),2.0)
            bsrc='bone:'+b['name']
        else:
            bsrc='bbox-rear'
            bpos=[-1.0, bb[3]-3.0, bb[4]+(bb[5]-bb[4])*0.7]
    if n in LAUNCHERS:
        bsrc+=' +launcher-rear'; bpos=[0, mpos[1], bb[5]]
    r=lambda v:[round(x,3) for x in v]
    out[n]={'ref':r(mpos),'muzzle':r(mpos),'breech':r(bpos),'muzzlePower':1.0,'breechPower':0.0 if n in LAUNCHERS and False else 1.0}
    report.append((n,msrc,bsrc,round((bpos[2]-mpos[2])/16,2)))
json.dump(out,open(OUT,'w'),indent=1)
for r in report: print(r)
print(len(out),'guns')
