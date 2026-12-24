#!/usr/bin/env python3
"""Capture real UI actions with host-side screen sampling, avoiding emulator MediaCodec failures."""
import sys, time, subprocess, threading, json, hashlib, zipfile, re
from pathlib import Path
from PIL import Image,ImageEnhance
# The existing gallery QA script performs a full test run on import. Load only its
# declarations, stopping before the top-level seed_photos() runner.
import ast,types
source=Path(__file__).with_name('glass_gallery.py');tree=ast.parse(source.read_text(),filename=str(source));decl=[]
for node in tree.body:
 if isinstance(node,ast.Expr) and isinstance(node.value,ast.Call) and isinstance(node.value.func,ast.Name) and node.value.func.id=='seed_photos':break
 decl.append(node)
else: raise RuntimeError('Gallery QA runner boundary missing')
g=types.ModuleType('glass_gallery_declarations');g.__file__=str(source);exec(compile(ast.Module(body=decl,type_ignores=[]),str(source),'exec'),g.__dict__)
OUT=g.OUT; PKG=g.PKG; W,H=393,873
# Use known, previously verified gallery navigation on the exact same app source.
def sample(name,fn):
 folder=OUT/name;folder.mkdir(exist_ok=True);start=time.monotonic();done=threading.Event();frames=[];events=[];errors=[]
 def worker():
  i=0
  while not done.is_set():
   t=time.monotonic()-start
   try:
    png=subprocess.check_output(['adb','exec-out','screencap','-p'],timeout=5)
    if png[:8]!=b'\x89PNG\r\n\x1a\n':raise RuntimeError('invalid PNG')
    p=folder/f'{i:05}.png';p.write_bytes(png);frames.append({'file':p.name,'time':round(t,4)});i+=1
   except Exception as x:errors.append(str(x))
   done.wait(.065)
 th=threading.Thread(target=worker,daemon=True);th.start()
 def mark(label):events.append({'label':label,'time':round(time.monotonic()-start,3)})
 status='ok'
 try:
  time.sleep(.45);mark('start');fn(mark);time.sleep(.65);mark('end')
 except Exception as ex:
  status=str(ex);raise
 finally:
  done.set();th.join(7);(folder/'capture.json').write_text(json.dumps({'frames':frames,'events':events,'errors':errors,'status':status},indent=2));print('CAPTURE',name,len(frames),status,flush=True)

def swipe(x,y,x2,y2,ms=450):
 g.adb('shell','input','swipe',str(round(x*W)),str(round(y*H)),str(round(x2*W)),str(round(y2*H)),str(ms));time.sleep(.55)

def seed():
 source=Image.open('core/resources/src/main/res/drawable/filter_preview_source_3.webp').convert('RGB')
 paths=[]
 for i,img in enumerate([source.resize((1200,768),Image.Resampling.LANCZOS),ImageEnhance.Color(source).enhance(.50),Image.open('core/resources/src/main/res/drawable/filter_preview_source.webp').convert('RGB')],1):
  f=OUT/f'StudioQA-{i}.png';img.save(f);dest='/sdcard/Pictures/StudioQA/'+f.name;g.adb('shell','mkdir','-p','/sdcard/Pictures/StudioQA');g.adb('push',str(f),dest);g.adb('shell','am','broadcast','-a','android.intent.action.MEDIA_SCANNER_SCAN_FILE','-d','file://'+dest);paths.append(dest)
 time.sleep(2);return paths

def dismiss():
 r=g.read_ui()
 if g.find(r,'Donation') and g.find(r,'Close'):g.tap('Close',bottom=True)
 if g.find(r,'Image Toolbox in Telegram 🎉'):g.adb('shell','input','keyevent','KEYCODE_BACK')
 if g.find(r,'Weblate') or g.find(r,'Translate Image Toolbox'):
  if g.find(r,'Close'):g.tap('Close',bottom=True)
  elif g.find(r,'Cancel'):g.tap('Cancel',bottom=True)

def tools_scroll(mark):
 g.tap('Tools',bottom=True);g.wait_for('All tools');mark('tools')
 swipe(.56,.82,.56,.40,420);mark('down1');swipe(.56,.81,.56,.38,420);mark('down2');swipe(.56,.38,.56,.85,430);mark('up1');swipe(.56,.40,.56,.85,430);mark('up2');
 # Navigate to the actual compress tool. UI assertion prevents a false recording.
 if not g.find(g.read_ui(),'Resize by Weight'):
  g.tap('Find a tool');g.adb('shell','input','text','Resize%sby%sWeight');g.adb('shell','input','keyevent','KEYCODE_BACK')
 g.wait_for('Resize by Weight');mark('compress-visible');g.tap('Resize by Weight',bottom=True);mark('compress-enter')

def pick_big(mark):
 r=g.read_ui()
 for label in ['Pick images','Pick image to start','Pick Image']:
  if g.find(r,label):g.tap(label);break
 g.wait_for('StudioQA-1.png');mark('picker');g.tap('StudioQA-1.png');g.wait_for('1 image selected');g.tap('Pick',bottom=True);g.wait_for('Compress image');mark('loaded')

def compress(mark):
 g.tap('Format',bottom=True);g.wait_for('Image Format');g.tap('JPG');mark('jpg');g.tap('Target',bottom=True);g.scroll_dialog_to('File size');g.tap('File size');g.scroll_dialog_to('Max size in KB');g.tap('Max size in KB');g.adb('shell','input','keyevent','KEYCODE_MOVE_END');g.adb('shell','input','keyevent',*(['KEYCODE_DEL']*12));g.adb('shell','input','text','250');g.adb('shell','input','keyevent','KEYCODE_BACK');mark('target-set');time.sleep(3);g.capture('compress-target','Save output');g.tap('Save output',bottom=True);mark('save');time.sleep(2);r=g.read_ui()
 if g.find(r,'Output folder') and g.find(r,'Save'):g.tap('Save',bottom=True);mark('folder-save')
 time.sleep(3)

def jpgs():return set(g.adb('shell',r"find /sdcard/Download /sdcard/Documents /sdcard/Pictures -type f \( -iname '*.jpg' -o -iname '*.jpeg' \) 2>/dev/null || true").decode().splitlines())

def proof(before,src):
 deadline=time.monotonic()+30
 while time.monotonic()<deadline:
  paths=sorted(jpgs()-before)
  if len(paths)==1:break
  time.sleep(1)
 assert len(paths)==1,'Expected one new native JPEG'
 p=OUT/'compressed.jpg';g.adb('pull',paths[0],str(p));original=(OUT/'StudioQA-1.png').stat().st_size
 with Image.open(p) as im: dims=im.size;im.verify()
 assert 0<p.stat().st_size<=250*1024 and p.stat().st_size<original,'Native size target not met'
 assert g.adb('shell','sha256sum',src).decode().split()[0]==hashlib.sha256((OUT/'StudioQA-1.png').read_bytes()).hexdigest()
 (OUT/'compress-proof.json').write_text(json.dumps({'original_bytes':original,'output_bytes':p.stat().st_size,'dimensions':dims,'target_kib':250},indent=2))

def batch(mark):
 g.open_picker(2);mark('picked');
 if not g.find(g.read_ui(),'One workflow. Many images.'):g.scroll_dialog_to('One workflow. Many images.')
 g.tap('One workflow. Many images.');g.scroll_dialog_to('Workflow steps');mark('workflow');g.scroll_dialog_to('+ Rotate 90°');g.tap('+ Rotate 90°');mark('rotate');g.tap('Run workflow');mark('run');g.wait_for('2 of 2 images ready',60);mark('both-ready');g.tap('Review ZIP');g.wait_for('2 validated files in this ZIP.');mark('validated');g.tap('Save all as ZIP');g.tap('SAVE',bottom=True);g.wait_for('New file saved and its bytes verified.');mark('saved')
 paths=g.adb('shell',"find /sdcard/Download /sdcard/Documents /sdcard/Pictures -name ImageStudio-batch.zip 2>/dev/null || true").decode().splitlines();assert len(paths)==1
 p=OUT/'batch.zip';g.adb('pull',paths[0],str(p));
 with zipfile.ZipFile(p) as z:
  assert z.testzip() is None and len(z.namelist())==2
  for n in z.namelist():
   import io
   with Image.open(io.BytesIO(z.read(n))) as im:im.verify()
 for i in (1,2):
  dst=f'/sdcard/Pictures/StudioQA/StudioQA-{i}.png';assert g.adb('shell','sha256sum',dst).decode().split()[0]==hashlib.sha256((OUT/f'StudioQA-{i}.png').read_bytes()).hexdigest()

def compare(mark):
 g.open_picker(2);g.find_action('Compare');g.wait_for('Before / After');mark('compare');swipe(.5,.53,.80,.53,1050);mark('original');swipe(.80,.53,.22,.53,1300);mark('edited');swipe(.22,.53,.50,.53,550);mark('split')

def ready(mark):
 g.launch_home();dismiss();g.tap('Ready to upload');g.tap('Choose photos');g.shared_media_pick(1,single=True);g.wait_for('Image selected');mark('loaded');g.tap('Prepare image');mark('prepare');g.wait_for('Meets your requirements',60);mark('verified');g.tap('Original');mark('original');g.tap('Output');mark('output');g.scroll_dialog_to('Dimensions, file size and format were checked from the actual encoded image.');mark('facts')

def main():
 g.adb('shell','am','start','-W','-n',PKG+'/com.t8rin.imagetoolbox.app.presentation.AppActivity');g.wait_for('Welcome to Image Studio');g.tap('Continue');g.tap('Continue');g.wait_for('Make it yours');g.scroll_dialog_to('Dark');g.tap('Dark');g.tap('Get started');g.wait_for('Start with an image');dismiss();g.adb('shell','pm','grant',PKG,'android.permission.READ_MEDIA_IMAGES');src=seed();fail=[]
 for name,fn in [('tools',lambda:sample('01-tools',tools_scroll)),('batch',lambda:sample('04-batch',batch)),('compare',lambda:sample('05-compare',compare)),('ready',lambda:sample('06-ready',ready))]:
  try:fn()
  except Exception as x:
   fail.append([name,str(x)]);print('FAIL',name,x,flush=True)
   try:g.snapshot('failure-'+name)
   except Exception:pass
 (OUT/'capture-status.json').write_text(json.dumps({'failures':fail},indent=2));assert not fail,fail
if __name__=='__main__':main()
