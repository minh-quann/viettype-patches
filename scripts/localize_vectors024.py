from pathlib import Path
import io,json,zipfile,copy,re
from fontTools.ttLib import TTFont
from fontTools.pens.basePen import BasePen
from fontTools.pens.boundsPen import BoundsPen
from fontTools.pens.transformPen import TransformPen
font=TTFont('/usr/share/fonts/google-noto-vf/NotoSans[wght].ttf');glyphs=font.getGlyphSet();cmap=font.getBestCmap()
class Pen(BasePen):
 def __init__(self):super().__init__(glyphs);self.paths=[];self.p=None
 def _moveTo(self,p):self.p={'v':[list(p)],'i':[[0,0]],'o':[[0,0]],'c':True}
 def _lineTo(self,p):self.p['v'].append(list(p));self.p['i'].append([0,0]);self.p['o'].append([0,0])
 def _curveToOne(self,a,b,c):
  old=self.p['v'][-1];self.p['o'][-1]=[a[0]-old[0],a[1]-old[1]];self._lineTo(c);self.p['i'][-1]=[b[0]-c[0],b[1]-c[1]]
 def _closePath(self):
  if self.p['v'][-1]==self.p['v'][0] and len(self.p['v'])>1:
   self.p['i'][0]=self.p['i'].pop();self.p['o'].pop();self.p['v'].pop()
  self.paths.append(self.p);self.p=None
 def _endPath(self):self.p['c']=False;self.paths.append(self.p);self.p=None
mapping={'你好':'Chào','中':'VI','英':'EN','候选字':'gợi ý','生日快乐':'Chúc mừng','换行':'xuống dòng','换行 2':'xuống dòng','上面 2':'Trên','下面 2':'Dưới','语音转文字中... 2':'Đang nhận giọng nói…','输入框文字':'Chào bạn'}
def each(x):
 if isinstance(x,dict):
  yield x
  for v in x.values():yield from each(v)
 elif isinstance(x,list):
  for v in x:yield from each(v)
def outlines(text,old):
 points=[p for node in each(old) for p in node.get('v',[]) if isinstance(p,list) and len(p)==2]
 if not points:return None
 lo=[min(p[i] for p in points)for i in [0,1]];hi=[max(p[i]for p in points)for i in [0,1]]
 pen=Pen();x=0
 for c in text:
  name=cmap.get(ord(c),'space');glyphs[name].draw(TransformPen(pen,(1,0,0,-1,x,0)));x+=font['hmtx'][name][0]
 pts=[v for p in pen.paths for v in p['v']];a=[min(p[i]for p in pts)for i in [0,1]];b=[max(p[i]for p in pts)for i in [0,1]];scale=min((hi[i]-lo[i])/max(1,b[i]-a[i])for i in [0,1]);dy=(lo[1]+hi[1]-(a[1]+b[1])*scale)/2;dx=lo[0]-a[0]*scale
 shapes=[]
 for path in pen.paths:
  path['v']=[[round(v[0]*scale+dx,3),round(v[1]*scale+dy,3)]for v in path['v']]
  for key in ['i','o']:path[key]=[[round(v[0]*scale,3),round(v[1]*scale,3)]for v in path[key]]
  shapes.append({'ty':'sh','ks':{'a':0,'k':path},'nm':'Vietnamese outline'})
 fill=next((copy.deepcopy(n)for n in each(old)if n.get('ty')=='fl'),{'ty':'fl','c':{'a':0,'k':[.7,.7,.7,1]},'o':{'a':0,'k':100},'r':1});shapes.append(fill);shapes.append({'ty':'tr','p':{'a':0,'k':[0,0]},'a':{'a':0,'k':[0,0]},'s':{'a':0,'k':[100,100]},'r':{'a':0,'k':0},'o':{'a':0,'k':100}})
 return shapes
root=Path(__file__).resolve().parents[1]/'resources/localized';root.mkdir(exist_ok=True);index=[];changes=0
with zipfile.ZipFile(Path(__file__).resolve().parents[2]/'original/liquid-glass-3.3.0.apk')as apk:
 for name in apk.namelist():
  if not(name.startswith('assets/assets/raw/')and name.endswith('.lottie')):continue
  original=apk.read(name);src=zipfile.ZipFile(io.BytesIO(original));buf=io.BytesIO();count=0
  with zipfile.ZipFile(buf,'w',zipfile.ZIP_DEFLATED)as out:
   for entry in src.infolist():
    data=src.read(entry)
    if entry.filename.startswith('animations/')and entry.filename.endswith('.json'):
     doc=json.loads(data)
     def visit(node):
      global count
      if isinstance(node,dict):
       nm=node.get('nm','');match=re.search('“([^”]+)”轮廓',nm);label=match.group(1)if match else nm
       key='shapes'if 'shapes'in node else 'it'if node.get('ty')=='gr'else None
       if key and label in mapping:
        shapes=outlines(mapping[label],node[key])
        if shapes:
         if key=='shapes':node[key]=[{'ty':'gr','it':shapes,'nm':'Vietnamese example'}]
         else:node[key]=shapes
         node['nm']='Vietnamese '+mapping[label];count+=1;return
       for v in list(node.values()):visit(v)
      elif isinstance(node,list):
       for v in node:visit(v)
     visit(doc);data=json.dumps(doc,ensure_ascii=False,separators=(',',':')).encode()
    out.writestr(entry,data)
  if count:
   dest=root/name;dest.parent.mkdir(parents=True,exist_ok=True);dest.write_bytes(buf.getvalue());index.append(name);changes+=count;print(name.rsplit('/',1)[1],count)
(root/'index.json').write_text(json.dumps(list(dict.fromkeys(index))));print('localized',changes,'outlined labels in',len(index),'animations')
