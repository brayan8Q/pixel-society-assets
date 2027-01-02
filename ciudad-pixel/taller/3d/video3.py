import numpy as np,subprocess; from PIL import Image,ImageDraw,ImageFont,ImageFilter
R=np.load('v1.npz')['R'].reshape(6,16,2,420,270,4); K=2; W,H=1080,1200; PX,PY=125,368
f=lambda s:ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',s)
a=Image.new('RGB',(W,H),(240,231,220)); d=ImageDraw.Draw(a); d.rectangle((0,660,W,H),fill=(216,198,178))
for x in range(-1200,W+1200,120): d.line((x,1200,x+1080,660),fill=(206,186,164),width=3); d.line((x,660,x+1080,1200),fill=(206,186,164),width=3)
d.rectangle((0,648,W,664),fill=(186,164,142)); s=Image.new('RGBA',a.size,(0,0,0,0)); q=ImageDraw.Draw(s)
CX=(290,790); CY=930
for x in CX: q.ellipse((x-118,CY-46,x+118,CY+46),fill=(70,44,36,95))
base=Image.alpha_composite(a.convert('RGBA'),s); nom=['Sudadera · pants · tenis rojos','Se pone la chamarra','Se pone los jeans','Se pone los tenis blancos','Se pone la sudadera','Se pone los pants']
p=subprocess.Popen(['ffmpeg','-y','-loglevel','error','-f','rawvideo','-pix_fmt','rgb24','-s',f'{W}x{H}','-r','24','-i','-','-c:v','libx264','-preset','veryfast','-crf','17','-pix_fmt','yuv420p','-movflags','+faststart','monito-3d.mp4'],stdin=subprocess.PIPE); n=0
for i in range(6):
    L=64 if i==0 else 48
    for t in range(L):
        a=base.copy(); br=max(0,1-t/5) if i else 0
        for v in(0,1):
            im=R[i,n%16,v].copy()
            if br: im[...,:3]=(im[...,:3]*(1-br)+255*br).astype('uint8')
            a.alpha_composite(Image.fromarray(im).resize((270*K,420*K),0),(CX[v]-PX*K,CY-PY*K))
        d=ImageDraw.Draw(a); d.rounded_rectangle((W/2-350,1080,W/2+350,1152),36,fill=(232,112,52) if (i and t<16) else (66,46,44)); d.text((W/2,1116),nom[i],font=f(31),fill=(255,247,236),anchor='mm')
        p.stdin.write(np.asarray(a.convert('RGB')).tobytes()); n+=1
        if (i,t) in((0,20),(1,20),(3,20),(4,2)): a.convert('RGB').resize((540,600)).save('q%d.png'%i)
p.stdin.close(); p.wait(); print(n/24,'s')
o=Image.new('RGB',(2160,600)); [o.paste(Image.open('q%d.png'%k),(540*i,0)) for i,k in enumerate((0,1,3,4))]; o.save('v.png')
