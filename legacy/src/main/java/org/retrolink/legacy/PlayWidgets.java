package org.retrolink.legacy;
import android.content.Context;import android.graphics.*;import android.graphics.drawable.*;import android.view.*;import android.widget.*;
/** Shared native widgets retain text editing, IME, focus navigation and accessibility. */
final class PlayWidgets {
 static class Background extends Drawable implements Runnable {
  final PlaySkin skin;
  Background(Context c){skin=new PlaySkin(c);}
  public void draw(Canvas c){c.save();c.translate(getBounds().left,getBounds().top);c.scale(getBounds().width()/854f,getBounds().height()/480f);skin.background(c,android.os.SystemClock.uptimeMillis());c.restore();unscheduleSelf(this);if(isVisible())scheduleSelf(this,android.os.SystemClock.uptimeMillis()+33);}
  public void run(){if(isVisible())invalidateSelf();}
  public boolean setVisible(boolean visible,boolean restart){boolean changed=super.setVisible(visible,restart);if(visible)invalidateSelf();else unscheduleSelf(this);return changed;}
  public void setAlpha(int a){}public void setColorFilter(ColorFilter f){}public int getOpacity(){return PixelFormat.OPAQUE;}
 }

 static StateListDrawable button(){StateListDrawable d=new StateListDrawable();d.addState(new int[]{android.R.attr.state_pressed},new ColorDrawable(0x557bb6fa));d.addState(new int[]{android.R.attr.state_focused},new ColorDrawable(0x337bb6fa));d.addState(new int[]{},new ColorDrawable(Color.TRANSPARENT));return d;}
 static void style(View v){if(v==null)return;if(v instanceof TextView){TextView t=(TextView)v;t.setTypeface(UiFonts.body(v.getContext()));t.setTextColor(0xffeff6ff);t.setShadowLayer(1,1,1.5f,0x99000000);PlayText.install(t);if(v instanceof EditText){t.setHintTextColor(0xffacc7e2);v.setBackgroundColor(0x221a385a);}else if(v instanceof Button)v.setBackgroundDrawable(button());}
 if(v instanceof LinearLayout||v instanceof FrameLayout||v instanceof ScrollView){v.setBackgroundColor(Color.TRANSPARENT);if("setting-row".equals(v.getTag()))v.setBackgroundDrawable(button());}
 if(v instanceof ImageView)((ImageView)v).setColorFilter(0xffedf5ff);
 if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++)style(g.getChildAt(i));}}
}
