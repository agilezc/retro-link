"""Extend the existing original PSP atlas with every Java UI literal; no font substitution."""
from pathlib import Path
import sys,re,json,shutil
ROOT=Path(__file__).resolve().parents[1]
RESEARCH=ROOT.parent/'work/psp-research/font-study'
sys.path.insert(0,str(RESEARCH))
from decode_fonts import PGF,BW,FONT
from PIL import Image
out=ROOT/'legacy/src/main/assets/play';old=json.loads((out/'glyphs.json').read_text());chars=set(old)
for p in (ROOT/'legacy/src/main/java').rglob('*.java'):
 for literal in re.findall(r'"(?:[^"\\]|\\.)*"',p.read_text()):
  chars.update(c for c in literal if 32<=ord(c)<65536)
latin=PGF(FONT/'ltn0.pgf');jp=PGF(FONT/'jpn0.pgf');bw=BW();metrics={};items=[];missing=[]
for ch in sorted(chars):
 g=(latin if ord(ch)<128 else bw).glyph(ch)
 if g is None:g=jp.glyph(ch)
 if g is None:missing.append(ch);continue
 items.append((ch,g))
atlas=Image.new('RGBA',(512,((len(items)+15)//16)*40),(255,255,255,0))
for i,(ch,(im,l,t,a)) in enumerate(items):
 x=i%16*32;y=i//16*40;atlas.paste((255,255,255,255),(x,y),im);metrics[ch]=[x,y,im.width,im.height,l,t,a]
atlas.save(out/'glyphs.png',optimize=True);(out/'glyphs.json').write_text(json.dumps(metrics,ensure_ascii=False,separators=(',',':')))
# Dynamic music titles, peers and messages use the same original Chinese source.
shutil.copyfile(FONT/'gb3s1518.bwfon',out/'chinese.bwfon');(out/'chinese-ranges.json').write_text(json.dumps(bw.ranges))
preview=ROOT/'outputs/full-prototype/psp-controls';shutil.copyfile(out/'glyphs.png',preview/'psp-glyphs.png');(preview/'psp-glyphs.js').write_text('window.PSP_GLYPHS='+json.dumps(metrics,ensure_ascii=False,separators=(',',':'))+';\n')
assert all(c in metrics for c in '收件箱新建短信发送笔记')
print(json.dumps({'glyphs':len(metrics),'missing':missing,'atlas':atlas.size},ensure_ascii=False))
