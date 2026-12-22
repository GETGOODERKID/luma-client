from PIL import Image, ImageDraw, ImageFilter
from pathlib import Path
import math
ROOT=Path(__file__).resolve().parents[1]/'src/main/resources/assets/luma_client'
OUT=ROOT/'textures/gui'
OUT.mkdir(parents=True,exist_ok=True)
S=4
def canvas(w,h): return Image.new('RGBA',(w*S,h*S),(0,0,0,0))
def draw(im): return ImageDraw.Draw(im)
def box(b): return tuple(round(x*S) for x in b)
def rr(d,b,r,c): d.rounded_rectangle(box(b),radius=r*S,fill=c)
def poly(d,p,c): d.polygon([(round(x*S),round(y*S)) for x,y in p],fill=c)
def line(d,p,c,w=1): d.line([(round(x*S),round(y*S)) for x,y in p],fill=c,width=round(w*S),joint='curve')
def circ(d,b,c): d.ellipse(box(b),fill=c)
A='#e4e9ed'; B='#a5b1bb'; C='#6e7d8a'; D='#384651'; T='#75cfc4'; K='#222b34'
def save(im,path,size): im.resize(size,Image.Resampling.LANCZOS).save(path)
# Original folded feather / L mark, readable at launcher sizes.
im=canvas(128,128);d=draw(im)
rr(d,(2,2,126,126),27,'#303942');rr(d,(4,4,124,124),25,'#171e26')
for y in range(15,115,8):
 for x in range(15,115,8): circ(d,(x,y,x+1,y+1),'#303b45')
poly(d,[(29,27),(50,27),(50,85),(89,85),(77,101),(29,101)],'#738391')
poly(d,[(29,24),(48,24),(48,81),(91,81),(77,96),(29,96)],'#e3e9ed')
poly(d,[(53,73),(65,45),(103,23),(91,46),(69,59)],'#76d4c7')
poly(d,[(60,74),(73,59),(96,48),(84,64),(67,72)],'#3d9e94')
line(d,[(51,82),(89,40)],'#b9f5ec',2)
save(im,ROOT/'icon.png',(128,128))
for i in range(13):
 im=canvas(64,56);d=draw(im)
 rr(d,(0,0,64,56),9,'#303942');rr(d,(1,1,63,55),8,'#242d36')
 for x in range(7,62,8):
  for y in range(7,54,8): circ(d,(x,y,x+1,y+1),'#38434d')
 # soft shadow under each illustration
 circ(d,(12,42,53,49),'#1a222a')
 if i==0:
  for a in range(0,360,45):
   r=math.radians(a);line(d,[(32+13*math.cos(r),26+13*math.sin(r)),(32+19*math.cos(r),26+19*math.sin(r))],T,2)
  circ(d,(20,14,44,38),'#bd975c');circ(d,(21,13,43,35),'#f5d894');circ(d,(25,16,35,26),'#fff1c0')
 elif i==1:
  circ(d,(11,7,53,49),C);circ(d,(13,8,51,46),K)
  for a in range(200,350,30):
   r=math.radians(a);line(d,[(32+13*math.cos(r),28+13*math.sin(r)),(32+17*math.cos(r),28+17*math.sin(r))],B,2)
  line(d,[(32,29),(43,17)],T,3);circ(d,(29,26,35,32),A)
 elif i==2:
  poly(d,[(10,17),(23,11),(39,17),(53,11),(53,38),(39,44),(23,38),(10,44)],C)
  poly(d,[(10,14),(23,8),(39,14),(53,8),(53,35),(39,41),(23,35),(10,41)],B)
  line(d,[(23,9),(23,35)],C,2);line(d,[(39,14),(39,40)],C,2)
  circ(d,(25,14,39,28),T);poly(d,[(26,24),(38,24),(32,33)],T);circ(d,(29,18,35,24),K)
 elif i==3:
  circ(d,(12,7,52,47),C);circ(d,(14,8,50,44),A);circ(d,(17,11,47,41),K)
  poly(d,[(32,13),(37,26),(32,30),(27,26)],T);poly(d,[(32,39),(27,26),(32,22),(37,26)],B)
 elif i==4:
  circ(d,(12,7,52,47),C);circ(d,(14,8,50,44),A);circ(d,(17,11,47,41),K)
  line(d,[(32,15),(32,26),(40,30)],T,2);circ(d,(30,24,34,28),A)
 elif i==5:
  poly(d,[(14,33),(24,15),(39,13),(49,20),(52,33),(42,42),(24,42)],C)
  poly(d,[(14,29),(24,12),(39,11),(49,18),(51,29),(41,38),(24,38)],A)
  poly(d,[(22,29),(28,19),(41,18),(45,25),(37,29)],T)
  line(d,[(8,28),(19,28)],B,2);line(d,[(7,35),(17,35)],C,2)
 elif i==6:
  circ(d,(16,10,48,42),C);circ(d,(18,12,46,40),K)
  for p in [[(32,10),(32,21)],[(32,31),(32,42)],[(16,26),(27,26)],[(37,26),(48,26)]]:line(d,p,T,2)
  circ(d,(30,24,34,28),A)
 elif i==7:
  poly(d,[(11,20),(16,13),(24,12),(32,18),(39,12),(48,13),(53,20),(52,29),(32,45),(12,29)],'#814b50')
  poly(d,[(11,17),(17,11),(25,11),(32,17),(39,11),(47,11),(53,17),(51,26),(32,41),(13,26)],'#db8387')
  line(d,[(17,18),(22,15),(27,18)],'#f3b5b3',2)
 elif i==8:
  poly(d,[(15,12),(32,7),(49,12),(47,30),(40,39),(32,45),(24,39),(17,30)],C)
  poly(d,[(16,10),(32,6),(48,10),(45,28),(39,36),(32,41),(25,36),(19,28)],A)
  poly(d,[(22,15),(32,12),(42,15),(40,26),(32,34),(24,26)],T)
 elif i==9:
  line(d,[(23,34),(14,42)],B,6);circ(d,(9,38,16,45),A)
  poly(d,[(20,29),(25,16),(36,10),(47,12),(53,22),(48,32),(37,38),(25,36)],'#985e4f')
  poly(d,[(20,26),(25,14),(36,9),(47,11),(51,19),(46,28),(35,34),(25,33)],'#d99874')
  line(d,[(30,17),(40,13),(46,15)],'#f4c4a1',2)
 elif i==10:
  poly(d,[(7,40),(22,17),(30,27),(39,9),(57,40)],C)
  poly(d,[(8,37),(22,15),(31,27),(39,8),(56,37)],B)
  poly(d,[(31,26),(39,8),(47,24),(40,20),(36,24)],A)
  poly(d,[(7,42),(24,33),(35,38),(45,32),(57,40),(57,44),(7,44)],T)
 elif i==11:
  for n in range(4):
   x=12+n*11;h=7+n*8
   rr(d,(x,43-h,x+8,43),2,C);rr(d,(x,41-h,x+8,41),2,T if n==3 else B)
 else:
  rr(d,(18,8,46,12),2,A);rr(d,(18,41,46,45),2,A)
  poly(d,[(21,12),(43,12),(40,20),(34,26),(41,33),(43,41),(21,41),(23,33),(30,26),(23,20)],C)
  poly(d,[(23,15),(41,15),(32,24)],T);poly(d,[(24,39),(32,29),(40,39)],T)
 save(im,OUT/f'module_{i}.png',(64,56))

# Export the monochrome UI palette.
from PIL import ImageOps
for path in [ROOT/'icon.png', *OUT.glob('module_*.png')]:
 im=Image.open(path).convert('RGBA')
 alpha=im.getchannel('A')
 gray=ImageOps.grayscale(im).convert('RGB')
 gray.putalpha(alpha)
 gray.save(path)
