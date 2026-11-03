from pathlib import Path
import zipfile,io,json,subprocess
from PIL import Image
from fontTools.ttLib import TTFont
from fontTools.pens.svgPathPen import SVGPathPen
font=TTFont('/usr/share/fonts/google-noto-vf/NotoSans[wght].ttf');gs=font.getGlyphSet();cmap=font.getBestCmap();units=font['head'].unitsPerEm
def text(s,x,y,size,color):
 parts=[];cursor=0
 for c in s:
  name=cmap.get(ord(c),'space');p=SVGPathPen(gs);gs[name].draw(p);parts.append(f'<path d="{p.getCommands()}" transform="translate({cursor},0)"/>');cursor+=font['hmtx'][name][0]
 return f'<g fill="{color}" transform="translate({x},{y}) scale({size/units}, {-size/units})">'+''.join(parts)+'</g>'
root=Path(__file__).resolve().parents[1]/'resources/localized';index=json.loads((root/'index.json').read_text());apk=zipfile.ZipFile(Path(__file__).resolve().parents[2]/'original/liquid-glass-3.3.0.apk')
for name in apk.namelist():
 if 'setupclipboard_images_img_clipboard_' not in name:continue
 w,h=Image.open(io.BytesIO(apk.read(name))).size;dark='_dark' in name;bg='#303030'if dark else'#e8e8e8';key='#404040'if dark else'#d3d3d3';fg='#eeeeee'if dark else'#222222';line='#8b8b8b'if dark else'#666666'
 svg=f'<svg xmlns="http://www.w3.org/2000/svg" width="{w}" height="{h}" viewBox="0 0 295 126"><rect width="295" height="126" rx="12" fill="{bg}"/><rect x="14" y="12" width="267" height="40" rx="8" fill="{key}"/><rect x="24" y="23" width="14" height="19" rx="2" fill="none" stroke="{fg}" stroke-width="1.5"/><path d="M27 22h8v3h-8z M27 30h8 M27 34h8 M27 38h6" fill="none" stroke="{fg}"/>'+text('Nội dung đã sao chép',49,38,17,fg)
 for i,label in enumerate(['q','w','e','r','t','y','u','i']):
  x=14+i*34;svg+=f'<rect x="{x}" y="74" width="29" height="36" rx="7" fill="{key}"/>'+text(label,x+8,98,18,fg)
 svg+='</svg>';source=Path('/tmp/buwin-clipboard-'+('dark'if dark else'light')+f'-{w}.svg');source.write_text(svg);dest=root/name;dest.parent.mkdir(parents=True,exist_ok=True);subprocess.run(['magick','-background','none',str(source),str(dest)],check=True);index.append(name)
(root/'index.json').write_text(json.dumps(list(dict.fromkeys(index))));print('Localized clipboard illustrations:',6)
