package org.retrolink.legacy;
import android.graphics.*;
import android.text.*;
import android.text.style.ReplacementSpan;
import android.widget.*;
/** Original PSP glyphs in native read-only widgets, retaining wrapping and focus. */
final class PlayText {
 private static PlaySkin renderer;
 private static final java.util.WeakHashMap<TextView,Boolean> installed=new java.util.WeakHashMap<TextView,Boolean>();
 static void install(final TextView view){
  if(view instanceof EditText||installed.containsKey(view))return;
  if(renderer==null)renderer=new PlaySkin(view.getContext().getApplicationContext());
  installed.put(view,true);view.setIncludeFontPadding(false);view.setTextScaleX(1f);view.getPaint().setFakeBoldText(false);view.getPaint().setAntiAlias(true);view.setShadowLayer(0,0,0,0);
  view.addTextChangedListener(new TextWatcher(){boolean busy;public void beforeTextChanged(CharSequence s,int st,int count,int after){}public void onTextChanged(CharSequence s,int st,int before,int count){}public void afterTextChanged(Editable s){if(busy)return;busy=true;try{decorate(s);}finally{busy=false;}}});
  SpannableString text=new SpannableString(view.getText());decorate(text);view.setText(text);
 }
 private static void decorate(Spannable text){
  for(Glyph span:text.getSpans(0,text.length(),Glyph.class))text.removeSpan(span);
  for(int i=0;i<text.length();){int n=Character.charCount(Character.codePointAt(text,i));String value=text.subSequence(i,i+n).toString();if(!"\n".equals(value)&&!"\r".equals(value))text.setSpan(new Glyph(value),i,i+n,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);i+=n;}
 }
 private static final class Glyph extends ReplacementSpan {
  final String value;Glyph(String s){value=s;}
  public int getSize(Paint paint,CharSequence text,int start,int end,Paint.FontMetricsInt fm){if(fm!=null){fm.ascent=-(int)Math.ceil(paint.getTextSize()*.85f);fm.descent=(int)Math.ceil(paint.getTextSize()*.25f);fm.top=fm.ascent;fm.bottom=fm.descent;}return (int)Math.ceil(renderer.width(value,paint.getTextSize()));}
  public void draw(Canvas c,CharSequence text,int start,int end,float x,int top,int y,int bottom,Paint paint){renderer.text(c,value,x,y,paint.getTextSize(),paint.getColor());}
 }
 private PlayText(){}
}
