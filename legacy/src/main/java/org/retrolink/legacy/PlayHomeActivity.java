package org.retrolink.legacy;
import android.app.*;import android.content.*;import android.bluetooth.*;import android.graphics.*;import android.os.*;import android.view.*;import android.widget.*;import java.util.*;
/** Native Play special edition. Existing service/protocol and feature activities are shared. */
@android.annotation.SuppressLint("MissingPermission")
public class PlayHomeActivity extends KeySoundActivity {
 private Home view;private Handler handler=new Handler();private int battery;private boolean charging,resumed,registered;private long now;
 private String section="home";private int category=0,child=0,settingsPage=0,row=0;private int candidate=1;
 private final String[] labels={"音乐","日程","速记","照片","设置","主手机状态","游戏","短信"};private final String[] glyphs={"AM","BZ","BJ","AL","AJ","BX","AO","FW"};
 private final Runnable frame=new Runnable(){public void run(){if(!resumed)return;now=SystemClock.uptimeMillis();view.invalidate();handler.postDelayed(this,33);}};
 private final BroadcastReceiver updates=new BroadcastReceiver(){public void onReceive(Context c,Intent i){if(Intent.ACTION_BATTERY_CHANGED.equals(i.getAction())){battery=PlaySkin.level(i);charging=PlaySkin.charging(i);}view.invalidate();renderCall();}};
 public void onCreate(Bundle saved){super.onCreate(saved);setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);getWindow().setFlags(1024,1024);view=new Home();setContentView(view);view.setFocusableInTouchMode(true);view.requestFocus();if(getSharedPreferences("link",0).getString("peer","").length()>0&&getSharedPreferences("link",0).getBoolean("connection_enabled",true))startService(new Intent(this,LinkService.class));}
 protected void onResume(){super.onResume();if(!PlaySkin.enabled(this)){finish();return;}IntentFilter f=new IntentFilter(LinkService.EVENT);f.addAction(Intent.ACTION_BATTERY_CHANGED);Intent i=registerReceiver(updates,f);registered=true;if(i!=null&&Intent.ACTION_BATTERY_CHANGED.equals(i.getAction())){battery=PlaySkin.level(i);charging=PlaySkin.charging(i);}resumed=true;renderCall();handler.post(frame);}
 protected void playTouchSound(MotionEvent event){
  if(event.getAction()!=MotionEvent.ACTION_UP)return;
  float scale=Math.min(view.getWidth()/854f,view.getHeight()/480f);
  float x=(event.getX()-(view.getWidth()-854*scale)/2)/scale,y=(event.getY()-(view.getHeight()-480*scale)/2)/scale;
  if(!"home".equals(section)&&y<65&&x<80)KeySound.play(ThemeSounds.CANCEL);
  else if("home".equals(section)&&y>90&&y<205)KeySound.play(ThemeSounds.CURSOR);
  else KeySound.play();
 }
 protected void onPause(){closeCallDialog();resumed=false;handler.removeCallbacks(frame);if(registered){unregisterReceiver(updates);registered=false;}super.onPause();}
 protected void onDestroy(){handler.removeCallbacksAndMessages(null);super.onDestroy();}
 public void onBackPressed(){if(!"home".equals(section)){section="home";row=0;view.invalidate();}else super.onBackPressed();}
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
   if(PlaySkin.enabled(this)){PlayWidgets.style(callDialog.getWindow().getDecorView());callDialog.getWindow().setBackgroundDrawable(new PlayWidgets.Background(this));}
  }catch(org.json.JSONException ignored){}
 }
 private void callCommand(String id,String operation){
  startService(new Intent(this,LinkService.class).setAction("call_command")
      .putExtra("id",id).putExtra("op",operation));
 }

 private void launch(String screen){startActivity(new Intent(this,PanelActivity.class).putExtra("screen",screen));}
 private String[] children(){switch(category){case 7:return new String[]{"收件箱","新建短信"};case 0:return new String[]{"正在播放","曲目信息"};case 1:return new String[]{"今天的日程","新增日程"};case 2:return new String[]{"打开速记","开始录音"};case 3:return new String[]{"打开相机","照片自动备份"};case 4:return new String[]{"连接手机","主题","更多设置"};case 5:return new String[]{"主手机状态","音乐遥控","找手机"};default:return new String[]{"Xperia PLAY"};}}
 private String childIcon(int i){switch(category){case 7:return i==0?"FW":"AK";case 0:return i==0?"cover":"EX";case 1:return i==0?"BZ":"AK";case 2:return i==0?"BJ":"CB";case 3:return i==0?"AL":"BW";case 4:return i==0?"CG":i==1?"BX":"AJ";case 5:return i==0?"BX":i==1?"AM":"CB";default:return "xperia-play";}}
 private void open(){if("theme".equals(section)){applyTheme();return;}if("settings".equals(section)){settingAction(row);return;}if("experiments".equals(section)){startActivity(new Intent(this,row==0?MessagesActivity.class:ChatGptActivity.class));return;}if("photos".equals(section)){photo();return;}
 switch(category){case 7:startActivity(new Intent(this,SmsActivity.class).putExtra("compose",child==1));break;case 0:if(child==0)launch("music");else startActivity(new Intent(this,PanelActivity.class).putExtra("screen","music").putExtra("info",true));break;case 1:startActivity(new Intent(this,PanelActivity.class).putExtra("screen","agenda").putExtra("create",child==1));break;case 2:startActivity(new Intent(this,NoteActivity.class).putExtra("record",child==1));break;case 3:if(child==0)photo();else{section="photos";view.invalidate();}break;case 4:if(child==0)selectPeer();else{section=child==1?"theme":"settings";row=0;candidate=1;view.invalidate();}break;case 5:if(child==1)launch("music");else{launch("phone");if(child==2)startService(new Intent(this,LinkService.class).setAction("phone_ring").putExtra("id",java.util.UUID.randomUUID().toString()));}break;case 6:openGames();break;}}
 private void photo(){if(!PhotoSync.enabled(this)){PhotoSync.options(this,()->view.invalidate());return;}try{startActivity(new Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA));}catch(ActivityNotFoundException e){Toast.makeText(this,"找不到系统相机",Toast.LENGTH_SHORT).show();}}
 private void openGames(){Intent intent=getPackageManager().getLaunchIntentForPackage("com.sonyericsson.semcsuite");if(intent==null)intent=getPackageManager().getLaunchIntentForPackage("com.sonyericsson.android.playstation");if(intent!=null)try{startActivity(intent);return;}catch(ActivityNotFoundException ignored){}RetroDialog.show(this,"Xperia PLAY","这台手机未安装原装 Xperia PLAY 游戏中心。其他功能可正常使用。",new String[]{"返回"},-1,null);}
 private void applyTheme(){String theme=candidate==0?"Nothing":"Play Station";getSharedPreferences("link",0).edit().putString("theme",theme).commit();section="settings";if(candidate==0){startActivity(new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP));finish();}else view.invalidate();}
 private String[] settings(){return settingsPage==0?new String[]{"连接手机","系统蓝牙","主题","照片自动备份"}:new String[]{"按键音","恢复连接","断开连接","实验功能"};}
 private void settingAction(int n){if(settingsPage==0){if(n==0)selectPeer();if(n==1)startActivity(new Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS));if(n==2){section="theme";candidate=1;}if(n==3)PhotoSync.options(this,()->view.invalidate());}else{if(n==0){boolean on=getSharedPreferences("link",0).getBoolean("key_sound",true);getSharedPreferences("link",0).edit().putBoolean("key_sound",!on).commit();}if(n==1){getSharedPreferences("link",0).edit().putBoolean("connection_enabled",true).commit();startService(new Intent(this,LinkService.class));}if(n==2){getSharedPreferences("link",0).edit().putBoolean("connection_enabled",false).commit();stopService(new Intent(this,LinkService.class));}if(n==3){section="experiments";row=0;}}view.invalidate();}
 private void selectPeer(){BluetoothAdapter a=BluetoothAdapter.getDefaultAdapter();if(a==null||!a.isEnabled()){RetroDialog.show(this,"蓝牙","请先打开蓝牙并配对主手机",new String[]{"打开蓝牙设置"},-1,n->startActivity(new Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS)));return;}final ArrayList<BluetoothDevice> devices=new ArrayList<BluetoothDevice>(a.getBondedDevices());if(devices.isEmpty()){startActivity(new Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS));return;}String[] names=new String[devices.size()];for(int i=0;i<names.length;i++)names[i]=devices.get(i).getName()==null?devices.get(i).getAddress():devices.get(i).getName();RetroDialog.show(this,"选择手机","选择已配对的主手机",names,-1,n->{stopService(new Intent(this,LinkService.class));getSharedPreferences("link",0).edit().putString("peer",devices.get(n).getAddress()).putBoolean("connection_enabled",true).commit();startService(new Intent(this,LinkService.class));});}
 private class Home extends View {
  final PlaySkin skin=new PlaySkin(PlayHomeActivity.this);final Bitmap[] nothingIcons=new Bitmap[5];float downX,downY;long changed;int direction;
  Home(){super(PlayHomeActivity.this);setFocusable(true);String[] files={"music-round.png","agenda.png","note-round.png","camera-round.png","settings-round.png"};for(int i=0;i<5;i++)try{nothingIcons[i]=BitmapFactory.decodeStream(getAssets().open(files[i]));}catch(Exception ignored){}}
  void moveCategory(int d){category=(category+d+labels.length)%labels.length;child=0;changed=SystemClock.uptimeMillis();direction=d;invalidate();}
  protected void onDraw(Canvas c){float scale=Math.min(getWidth()/854f,getHeight()/480f);c.save();c.translate((getWidth()-854*scale)/2,(getHeight()-480*scale)/2);c.scale(scale,scale);skin.background(c,now);skin.header(c,!"home".equals(section),battery,charging);
   if("home".equals(section)){float progress=Math.min(1,(SystemClock.uptimeMillis()-changed)/180f);float shift=direction*(1-progress)*(1-progress)*16;for(int i=0;i<6;i++){int n=(category+i-1+labels.length)%labels.length;float x=100+i*124+shift;skin.icon(c,glyphs[n],x,126,i==1?48:40,i==1?255:140);float labelSize=i==1?22:20;float w=skin.width(labels[n],labelSize);skin.text(c,labels[n],x-w/2,184,labelSize,i==1?-1:0xff8bb4df);}String[] entries=children();for(int i=0;i<entries.length;i++){int y=252+i*60;if(child==i)skin.focus(c,165,y-26,600,y+30);if(category==0&&i==0){Bitmap art=LinkService.albumArt;skin.cover(c,art,new RectF(192,y-20,256,y+20));}else skin.icon(c,childIcon(i),224,y,child==i?32:28,child==i?255:145);String title=entries[i],sub="";if(category==0&&i==0)try{org.json.JSONObject j=new org.json.JSONObject(LinkService.latestData);title=j.optString("title","等待音乐");sub=j.optString("artist","");}catch(Exception ignored){}if(category==6)sub="本机游戏中心";skin.text(c,skin.fit(title,child==i?24:22,540),270,y-1,child==i?24:22,child==i?-1:0xff9bc3e6);skin.text(c,sub,270,y+23,16,0xff9bc3e6);}skin.footer(c,"← → 分类　↑ ↓ 子项目　Enter 打开");
   }else if("settings".equals(section)){skin.text(c,"设置　"+(settingsPage+1)+" / 2",65,99,24,-1);skin.icon(c,"AJ",40,91,28,255);String[] names=settings();String[] sub=settingsPage==0?new String[]{"选择与配对","配对与管理手机","Nothing / Play Station",PhotoSync.enabled(PlayHomeActivity.this)?"已开启":"已关闭"}:new String[]{getSharedPreferences("link",0).getBoolean("key_sound",true)?"已开启":"已关闭","重新连接已选手机","暂停连接与重连","消息查看 / ChatGPT 文字转交"};for(int i=0;i<4;i++){int y=142+i*55;if(row==i)skin.focus(c,30,y-25,824,y+27);skin.icon(c,settingsPage==0?(i==3?"AL":i==2?"BX":"CG"):(i==0?"CB":i==3?"FW":"CG"),70,y,28,255);skin.text(c,names[i],125,y-2,row==i?24:22,-1);skin.text(c,sub[i],125,y+22,16,0xffc1d6ee);skin.icon(c,"tex_arrow_left",790,y,10,200);}skin.text(c,"‹ 上一页",45,390,18,-1);skin.text(c,"下一页 ›",170,390,18,-1);skin.footer(c,"← → 翻页　↑ ↓ 选择　Enter 打开");
   }else if("theme".equals(section)){skin.text(c,"主题",42,100,24,-1);for(int i=0;i<2;i++){if(candidate==i)skin.focus(c,42,120+i*55,812,170+i*55);skin.text(c,i==0?"Nothing":"Play Station",80,153+i*55,22,-1);}c.save();c.clipRect(42,245,812,350);if(candidate==0){skin.p.setColor(0xffeeeee8);c.drawRect(42,245,812,350,skin.p);for(int i=0;i<5;i++){skin.p.setColor(i==1?0xff20201e:0xffdcdcdc);c.drawCircle(126+i*145,296,24,skin.p);Bitmap b=nothingIcons[i];if(b!=null){skin.p.setColorFilter(new PorterDuffColorFilter(i==1?-1:0xff20201e,PorterDuff.Mode.SRC_IN));c.drawBitmap(b,null,new RectF(112+i*145,282,140+i*145,310),skin.p);skin.p.setColorFilter(null);}}}else{skin.p.setColor(0xff0455a7);c.drawRect(42,245,812,350,skin.p);for(int i=0;i<5;i++)skin.icon(c,glyphs[i],126+i*145,296,32,i==1?255:170);}c.restore();skin.text(c,"○ 取消",550,393,18,-1);skin.text(c,"× 应用",690,393,18,-1);skin.footer(c,"↑ ↓ 预览　Enter 应用　返回键 取消");
   }else if("photos".equals(section)){skin.text(c,"照片自动备份",42,110,24,-1);skin.icon(c,"AL",138,223,64,255);skin.text(c,PhotoSync.enabled(PlayHomeActivity.this)?"自动备份已开启":"开启照片自动备份",225,213,24,-1);skin.text(c,"新拍照片发送到主手机相册",225,255,18,0xffc1d6ee);skin.text(c,PhotoSync.enabled(PlayHomeActivity.this)?"× 打开相机":"× 开启自动备份",225,330,20,-1);skin.footer(c,"Enter 打开　返回键 返回");
   }else{skin.text(c,"实验功能",42,100,24,-1);String[] names={"消息（仅查看）","ChatGPT 文字转交"};for(int i=0;i<2;i++){if(row==i)skin.focus(c,42,130+i*75,812,195+i*75);skin.icon(c,i==0?"FW":"AP",85,162+i*75,32,255);skin.text(c,names[i],145,170+i*75,22,-1);}skin.footer(c,"↑ ↓ 选择　Enter 打开");}c.restore();}
  public boolean onKeyDown(int key,KeyEvent e){if(key==KeyEvent.KEYCODE_BACK){onBackPressed();return true;}if(key==66||key==23||key==KeyEvent.KEYCODE_BUTTON_X){open();return true;}if(key==21||key==22){if("home".equals(section))moveCategory(key==21?-1:1);else if("settings".equals(section)){settingsPage=key==21?0:1;row=0;}invalidate();return true;}if(key==19||key==20){int d=key==19?-1:1;if("home".equals(section))child=Math.max(0,Math.min(children().length-1,child+d));else if("theme".equals(section))candidate=Math.max(0,Math.min(1,candidate+d));else row=Math.max(0,Math.min("experiments".equals(section)?1:3,row+d));invalidate();return true;}return super.onKeyDown(key,e);}
  public boolean onTouchEvent(MotionEvent e){float scale=Math.min(getWidth()/854f,getHeight()/480f),x=(e.getX()-(getWidth()-854*scale)/2)/scale,y=(e.getY()-(getHeight()-480*scale)/2)/scale;if(e.getAction()==0){downX=x;downY=y;return true;}if(e.getAction()!=1)return true;if(y<65&&x<80&&!"home".equals(section)){onBackPressed();return true;}if("home".equals(section)){if(Math.abs(x-downX)>45){moveCategory(x<downX?1:-1);return true;}if(y>90&&y<205){int slot=Math.max(0,Math.min(5,Math.round((x-100)/124)));category=(category+slot-1+labels.length)%labels.length;child=0;}else if(y>220&&y<410){child=Math.max(0,Math.min(children().length-1,(int)((y-226)/60)));open();}}else if("theme".equals(section)){if(y>=120&&y<230)candidate=y<175?0:1;else if(y>360){if(x<660)section="settings";else applyTheme();}}else if("settings".equals(section)){if(y>360){settingsPage=x<150?0:1;row=0;}else if(y>115){row=Math.max(0,Math.min(3,(int)((y-117)/55)));settingAction(row);}}else if("photos".equals(section))photo();else if(y>130){row=y<205?0:1;open();}invalidate();return true;}
 }
}
