package org.retrolink.legacy;

import android.content.Context;
import android.media.AudioManager;
import android.media.SoundPool;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import java.util.HashMap;
import java.util.HashSet;

/** Preloaded theme palettes; every event reads the current theme, including after a switch. */
final class KeySound {
 private static Context context;
 private static SoundPool pool;
 private static AudioManager audio;
 private static final HashMap<Integer,Integer> samples=new HashMap<Integer,Integer>();
 private static final HashSet<Integer> ready=new HashSet<Integer>();
 private static int owners;
 static void acquire(Context owner){
  if(android.os.Build.VERSION.SDK_INT<8)return;
  if(owners++!=0)return;
  context=owner.getApplicationContext();
  audio=(AudioManager)context.getSystemService(Context.AUDIO_SERVICE);
  pool=new SoundPool(2,AudioManager.STREAM_SYSTEM,0);
  pool.setOnLoadCompleteListener((source,id,status)->{if(source==pool&&status==0)ready.add(id);});
  for(int[] palette:new int[][]{ThemeSounds.NOTHING,ThemeSounds.PLAY})for(int res:palette)
   if(!samples.containsKey(res))samples.put(res,pool.load(context,res,1));
 }
 static void release(){
  if(android.os.Build.VERSION.SDK_INT<8||owners==0)return;
  if(--owners!=0)return;
  if(pool!=null)pool.release();pool=null;audio=null;context=null;samples.clear();ready.clear();
 }
 static void onKey(KeyEvent event){
  if(event.getAction()!=KeyEvent.ACTION_DOWN||event.getRepeatCount()!=0)return;
  int key=event.getKeyCode();
  if(key==KeyEvent.KEYCODE_BACK||key==KeyEvent.KEYCODE_BUTTON_B)play(ThemeSounds.CANCEL);
  else if(key==KeyEvent.KEYCODE_MENU||key==KeyEvent.KEYCODE_BUTTON_Y)play(ThemeSounds.OPTION);
  else if(key>=KeyEvent.KEYCODE_DPAD_UP&&key<=KeyEvent.KEYCODE_DPAD_RIGHT)play(ThemeSounds.CURSOR);
  else if(key==KeyEvent.KEYCODE_ENTER||key==KeyEvent.KEYCODE_DPAD_CENTER||key==KeyEvent.KEYCODE_BUTTON_X||key==KeyEvent.KEYCODE_SPACE)play();
 }
 static void play(){play(ThemeSounds.CONFIRM);}
 static void play(int cue){
  if(pool==null||context==null||audio==null||!context.getSharedPreferences("link",0).getBoolean("key_sound",true)||audio.getRingerMode()!=AudioManager.RINGER_MODE_NORMAL)return;
  String theme=context.getSharedPreferences("link",0).getString("theme",BuildConfig.PLAY_EDITION?"Play Station":"Nothing");
  Integer sample=samples.get(ThemeSounds.resource(theme,cue));
  if(sample!=null&&ready.contains(sample)){float gain=ThemeSounds.gain(theme);pool.play(sample,gain,gain,1,0,1f);}
 }
 static void onTouch(View root,MotionEvent event){
  if((event.getAction()&MotionEvent.ACTION_MASK)!=MotionEvent.ACTION_UP)return;
  View target=target(root,(int)event.getRawX(),(int)event.getRawY());
  for(View v=target;v!=null;v=v.getParent() instanceof View?(View)v.getParent():null)v.setSoundEffectsEnabled(false);
  if(target instanceof android.widget.EditText)return;
  String label=target instanceof TextView?((TextView)target).getText().toString():"";
  if(label.contains("返回")||label.contains("取消")||label.equals("关闭"))play(ThemeSounds.CANCEL);
  else if(label.contains("选项")||label.equals("⋯"))play(ThemeSounds.OPTION);
  else if(label.equals("←")||label.equals("→")||label.contains("上一页")||label.contains("下一页"))play(ThemeSounds.CURSOR);
  else play();
 }
 private static View target(View view,int x,int y){
  if(view instanceof ViewGroup){ViewGroup group=(ViewGroup)view;int[] pos=new int[2];
   for(int i=group.getChildCount()-1;i>=0;i--){View child=group.getChildAt(i);if(child.getVisibility()!=View.VISIBLE)continue;child.getLocationOnScreen(pos);if(x>=pos[0]&&x<pos[0]+child.getWidth()&&y>=pos[1]&&y<pos[1]+child.getHeight())return target(child,x,y);}}
  return view;
 }
 private KeySound(){}
}
