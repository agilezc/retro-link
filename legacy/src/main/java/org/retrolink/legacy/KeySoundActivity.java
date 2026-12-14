package org.retrolink.legacy;

import android.app.Activity;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.MotionEvent;

public class KeySoundActivity extends Activity {
 @Override protected void onCreate(Bundle state) {
  super.onCreate(state);
  KeySound.acquire(this);
 }

 @Override protected void onDestroy() {
  KeySound.release();
  super.onDestroy();
 }

 @Override public boolean dispatchTouchEvent(MotionEvent event) {
  playTouchSound(event);
  return super.dispatchTouchEvent(event);
 }

 protected void playTouchSound(MotionEvent event){KeySound.onTouch(getWindow().getDecorView(),event);}

 @Override public boolean dispatchKeyEvent(KeyEvent event) {
  if(getCurrentFocus()!=null)getCurrentFocus().setSoundEffectsEnabled(false);
  KeySound.onKey(event);
  return super.dispatchKeyEvent(event);
 }
}
