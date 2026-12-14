package org.retrolink.legacy;
import android.app.*;import android.content.*;import android.os.*;import android.view.*;import android.graphics.*;
/** Lightweight native landscape launcher. No background animation loop. */
@android.annotation.SuppressLint("MissingPermission")
public class MainActivity extends KeySoundActivity {
 private boolean updatesRegistered;private Home view;private final Handler clockHandler=new Handler();private final Runnable tick=new Runnable(){public void run(){view.invalidate();clockHandler.postDelayed(this,DeviceClock.untilNextMinute());}};
 private final BroadcastReceiver updates=new BroadcastReceiver(){public void onReceive(Context c,Intent i){if(i.getBooleanExtra("clock_sync",false)){clockHandler.removeCallbacks(tick);clockHandler.post(tick);}view.invalidate();renderCall();}};
 public void onCreate(Bundle b){super.onCreate(b);if(BuildConfig.PLAY_EDITION&&!getSharedPreferences("link",0).getBoolean("play_edition_initialized_v120",false)){getSharedPreferences("link",0).edit().putString("theme","Play Station").putBoolean("play_edition_initialized_v120",true).commit();}if(PlaySkin.enabled(this)){startActivity(new Intent(this,PlayHomeActivity.class));finish();return;}if(Build.VERSION.SDK_INT < 8){startActivity(new Intent(this,MusicActivity.class));finish();return;}setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);getWindow().setFlags(1024,1024);if(android.os.Build.VERSION.SDK_INT>=19)getWindow().getDecorView().setSystemUiVisibility(5894);view=new Home();setContentView(view);view.setFocusableInTouchMode(true);view.requestFocus();if(getSharedPreferences("link",0).getString("peer","").length()>0&&getSharedPreferences("link",0).getBoolean("connection_enabled",true))startService(new Intent(this,LinkService.class));}
 @android.annotation.SuppressLint("UnspecifiedRegisterReceiverFlag")
 protected void onResume(){super.onResume();if(view==null)return;if(PlaySkin.enabled(this)){startActivity(new Intent(this,PlayHomeActivity.class));finish();return;}registerReceiver(updates,new IntentFilter(LinkService.EVENT));updatesRegistered=true;view.invalidate();renderCall();clockHandler.post(tick);}
 protected void onPause(){if(view==null){super.onPause();return;}closeCallDialog();clockHandler.removeCallbacks(tick);if(updatesRegistered){unregisterReceiver(updates);updatesRegistered=false;}super.onPause();}
 private AlertDialog callDialog;
 private String shownCall="";
 private void closeCallDialog(){if(callDialog!=null)callDialog.dismiss();callDialog=null;shownCall="";}
 private void renderCall(){
  try{
   org.json.JSONObject frame=new org.json.JSONObject(LinkService.callState);
   String id=frame.optString("id"),state=frame.optString("state");
   if(!LinkService.connected||id.length() == 0){closeCallDialog();return;}
   String display=id+":"+state;
   if(display.equals(shownCall))return;
   closeCallDialog();
   shownCall=display;
   AlertDialog.Builder dialog=new AlertDialog.Builder(this).setTitle("主手机通话")
       .setMessage(frame.optString("caller","来电")).setCancelable(false);
   if("ringing".equals(state)){
    dialog.setPositiveButton("接听",(d,w)->callCommand(id,"answer"));
    dialog.setNegativeButton("拒接",(d,w)->callCommand(id,"reject"));
   }else{
    dialog.setPositiveButton("挂断",(d,w)->callCommand(id,"hangup"));
   }
   callDialog=dialog.show();
  }catch(org.json.JSONException ignored){}
 }
 private void callCommand(String id,String operation){
  startService(new Intent(this,LinkService.class).setAction("call_command")
      .putExtra("id",id).putExtra("op",operation));
 }
 private void openPhoto(){
  if(!PhotoSync.enabled(this)){
   PhotoSync.options(this,null);
   return;
  }
  try{
   startActivity(new Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA));
  }catch(ActivityNotFoundException unavailable){
   android.widget.Toast.makeText(this,"找不到系统相机",android.widget.Toast.LENGTH_SHORT).show();
  }
 }
 private class Home extends View {
  final String[] names={"音乐","日程","速记","照片","设置","主手机状态","短信"};final String[] symbols={"♫","▦","✎","▧","⚙","","✉"};final Paint p=new Paint(3);Bitmap[] icons=new Bitmap[5];Rect[] bounds=new Rect[5];float[][] roundDots=new float[names.length][];Bitmap brand;int selected=1;float down;float position=1,animFrom=1,animTarget=1;long started;
  Home(){super(MainActivity.this);setFocusable(true);try{String[] files={"music-round.png","agenda.png","note-round.png","camera-round.png","settings-round.png"};for(int i=0;i<5;i++){icons[i]=BitmapFactory.decodeStream(getAssets().open(files[i]));bounds[i]=glyphBounds(icons[i]);}brand=BitmapFactory.decodeStream(getAssets().open("brand.png"));java.io.InputStream source=getAssets().open("home-round-dots.json");java.io.ByteArrayOutputStream data=new java.io.ByteArrayOutputStream();int v;while((v=source.read())!=-1)data.write(v);source.close();org.json.JSONObject glyphs=new org.json.JSONObject(new String(data.toByteArray(),"UTF-8"));String[] names={"music","agenda","note","camera","settings","phoneStatus"};for(int i=0;i<names.length;i++){org.json.JSONArray a=glyphs.optJSONArray(names[i]);if(a==null)continue;float minX=100,minY=100,maxX=-100,maxY=-100;for(int j=0;j<a.length();j++){org.json.JSONArray q=a.getJSONArray(j);minX=Math.min(minX,(float)q.getDouble(0));maxX=Math.max(maxX,(float)q.getDouble(0));minY=Math.min(minY,(float)q.getDouble(1));maxY=Math.max(maxY,(float)q.getDouble(1));}roundDots[i]=new float[a.length()*2];for(int j=0;j<a.length();j++){roundDots[i][j*2]=(float)a.getJSONArray(j).getDouble(0)-(minX+maxX)/2;roundDots[i][j*2+1]=(float)a.getJSONArray(j).getDouble(1)-(minY+maxY)/2;}}}catch(Exception ignored){}}
  Rect glyphBounds(Bitmap b){int left=b.getWidth(),top=b.getHeight(),right=0,bottom=0;for(int y=0;y<b.getHeight();y++)for(int x=0;x<b.getWidth();x++)if((b.getPixel(x,y)>>>24)>32){left=Math.min(left,x);top=Math.min(top,y);right=Math.max(right,x+1);bottom=Math.max(bottom,y+1);}return right>left?new Rect(left,top,right,bottom):new Rect(0,0,b.getWidth(),b.getHeight());}
  void word(Canvas c,String text,float x,float y,int size,int color){p.setColor(color);p.setTextSize(size);p.setTypeface(text.matches("[A-Z0-9:/ ]+")?UiFonts.dots(MainActivity.this):UiFonts.body(MainActivity.this));c.drawText(text,x,y,p);}
  float currentPosition(long now){if(started==0)return position;float t=Math.min(1f,(now-started)/280f);float ease=1-(float)Math.pow(1-t,3);position=animFrom+(animTarget-animFrom)*ease;if(t>=1){position=animTarget;started=0;}return position;}
  void move(int step){long now=SystemClock.uptimeMillis();animFrom=currentPosition(now);animTarget+=step;selected=((Math.round(animTarget)%names.length)+names.length)%names.length;started=now;invalidate();}
  protected void onDraw(Canvas c){super.onDraw(c);c.save();float scale=Math.min(getWidth()/854f,getHeight()/480f);c.translate((getWidth()-854*scale)/2,(getHeight()-480*scale)/2);c.scale(scale,scale);c.drawColor(0xffeeeee8);int ink=0xff20201e;
   if(brand!=null){p.setColorFilter(new PorterDuffColorFilter(ink,PorterDuff.Mode.SRC_IN));c.drawBitmap(brand,30,18,p);p.setColorFilter(null);}word(c,DeviceClock.time(),743,40,22,ink);p.setColor(0xffd2d3cb);c.drawLine(30,63,824,63,p);c.drawLine(30,421,824,421,p);
   float current=currentPosition(SystemClock.uptimeMillis());if(started!=0)postInvalidateDelayed(16);
   int base=(int)Math.floor(current);
   for(int delta=-2;delta<=3;delta++){int item=base+delta;int idx=((item%names.length)+names.length)%names.length;float offset=item-current;float x=427+247*offset;float weight=Math.max(0,1-Math.abs(offset));float size=112+40*weight;if(x+size/2<0||x-size/2>854)continue;int gray=(int)(222-190*weight);p.setColor(Color.rgb(gray,gray,gray));c.drawRoundRect(new RectF(x-size/2,215-size/2,x+size/2,215+size/2),56-24*weight,56-24*weight,p);int iconShade=Math.round(32+206*weight);int iconColor=Color.rgb(iconShade,iconShade,iconShade);p.setColor(iconColor);p.setTextSize(55);String symbol=symbols[idx];if(roundDots[idx]!=null){p.setAntiAlias(true);for(int k=0;k<roundDots[idx].length;k+=2)c.drawCircle(x+roundDots[idx][k],215+roundDots[idx][k+1],1.5f,p);}else if(idx<5 && icons[idx]!=null){Bitmap icon=icons[idx];p.setColorFilter(new PorterDuffColorFilter(iconColor,PorterDuff.Mode.SRC_IN));Rect source=bounds[idx];float factor=72f/Math.max(source.width(),source.height());int w=Math.round(source.width()*factor),h=Math.round(source.height()*factor);p.setFilterBitmap(false);c.drawBitmap(icon,source,new RectF(Math.round(x-w/2f),Math.round(215-h/2f),Math.round(x-w/2f)+w,Math.round(215-h/2f)+h),p);p.setColorFilter(null);}else c.drawText(symbol,x-p.measureText(symbol)/2,234,p);p.setTypeface(UiFonts.body(MainActivity.this));p.setTextSize(24+4*weight);int labelShade=Math.round(119-87*weight);p.setColor(Color.rgb(labelShade,labelShade,labelShade));c.drawText(names[idx],x-p.measureText(names[idx])/2,334,p);}
   for(int i=0;i<names.length;i++){p.setColor(i==selected?0xffd73729:0xffb6b7af);c.drawCircle(427+(i-(names.length-1)/2f)*16,377,3,p);}word(c,"← →",30,457,18,ink);word(c,"ENTER",397,457,17,ink);
   String peer=getSharedPreferences("link",0).getString("peer","");String name="主手机";try{if(peer.length()>0){String n=android.bluetooth.BluetoothAdapter.getDefaultAdapter().getRemoteDevice(peer).getName();if(n!=null)name=n;}}catch(Exception ignored){}
   String state=name+" · "+(LinkService.connected?"已连接":"已断开");p.setTypeface(UiFonts.body(MainActivity.this));p.setTextSize(15);if(p.measureText(state)>260)state="主手机 · "+(LinkService.connected?"已连接":"已断开");float stateWidth=p.measureText(state);p.setColor(LinkService.connected?0xff77a43c:0xffd73729);c.drawCircle(824-stateWidth-11,450,3.5f,p);word(c,state,824-stateWidth,455,15,0xff565952);c.restore();
  }
  void open(){if(selected==6){startActivity(new Intent(MainActivity.this,SmsActivity.class));return;}Class<?> target=selected==1?AgendaActivity.class:selected==2?NoteActivity.class:selected==0?MusicActivity.class:ToolsActivity.class;if(selected==5)startActivity(new Intent(MainActivity.this,PanelActivity.class).putExtra("screen","phone"));else if(selected==3)openPhoto();else if(selected==0||selected==1)startActivity(new Intent(MainActivity.this,PanelActivity.class).putExtra("screen",selected==0?"music":"agenda"));else startActivity(new Intent(MainActivity.this,target));}
  public boolean onTouchEvent(android.view.MotionEvent e){if(e.getAction()==0){down=e.getX();return true;}if(e.getAction()==1){float scale=Math.min(getWidth()/854f,getHeight()/480f);float dx=(e.getX()-down)/scale;if(Math.abs(dx)>40)move(dx<0?1:-1);else{float x=(e.getX()-(getWidth()-854*scale)/2)/scale;if(x<300)move(-1);else if(x>554)move(1);else open();}return true;}return true;}
  public boolean onKeyDown(int key,KeyEvent e){if(key==KeyEvent.KEYCODE_DPAD_LEFT){move(-1);return true;}if(key==KeyEvent.KEYCODE_DPAD_RIGHT){move(1);return true;}if(key==KeyEvent.KEYCODE_ENTER||key==KeyEvent.KEYCODE_DPAD_CENTER){open();return true;}return super.onKeyDown(key,e);}
 }
}
