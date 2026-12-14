package org.retrolink.legacy;

import android.content.*;import android.graphics.*;import android.os.*;import android.text.*;import android.view.*;import android.widget.*;
import org.json.*;import java.util.*;

/** Approved browser SMS layout mapped once from the 854x480 reference grid. */
final class PlaySmsLayout extends android.widget.FrameLayout {
 final SmsActivity owner;final PlaySkin skin;final Handler frames=new Handler();
 final java.util.IdentityHashMap<View,RectF> slots=new java.util.IdentityHashMap<View,RectF>();
 String screen="list";int level;boolean charging,active;float scale=1,offsetX,offsetY;ArrayList<JSONObject> rows=new ArrayList<JSONObject>();JSONObject selected;
 final Runnable frame=new Runnable(){public void run(){if(!active)return;invalidate();frames.postDelayed(this,33);}};
 PlaySmsLayout(SmsActivity c){super(c);owner=c;skin=new PlaySkin(c);setWillNotDraw(false);setFocusable(true);setDescendantFocusability(FOCUS_AFTER_DESCENDANTS);}
 void resume(){active=true;frames.removeCallbacks(frame);frames.post(frame);}void pause(){active=false;frames.removeCallbacks(frame);}
 void battery(Intent i){level=PlaySkin.level(i);charging=PlaySkin.charging(i);invalidate();}
 void clear(){removeAllViews();slots.clear();owner.number=null;owner.body=null;}
 void place(View v,float x,float y,float w,float h){slots.put(v,new RectF(x,y,x+w,y+h));addView(v,new LayoutParams(1,1));requestLayout();}
 View button(final String title,float x,float y,float w,float h,final Runnable action){View v=new View(getContext()){
  final Paint p=new Paint(3);
  protected void onDraw(Canvas c){float s=getWidth()/w;c.save();c.scale(s,s);if(isFocused()||isPressed())skin.focus(c,0,0,w,h);float size=18;skin.text(c,title,(w-skin.width(title,size))/2,(h+size*.7f)/2,size,isEnabled()?Color.WHITE:0xff89a8c7);c.restore();}
  protected void onFocusChanged(boolean b,int d,Rect r){super.onFocusChanged(b,d,r);invalidate();}};
  v.setContentDescription(title);v.setFocusable(true);v.setClickable(true);v.setSoundEffectsEnabled(false);v.setOnClickListener(a->action.run());place(v,x,y,w,h);return v;}
 void backButton(){button("",28,12,40,44,()->owner.onBackPressed()).setContentDescription("返回");}
 void inbox(){screen="list";clear();rows=SmsStore.list(owner);owner.page=Math.max(0,Math.min(owner.page,Math.max(0,(rows.size()-1)/2)));backButton();button("+ 新建",730,88,82,44,()->owner.compose(""));
  for(int i=0;i<2;i++){final int at=owner.page*2+i;if(at>=rows.size())break;final JSONObject row=rows.get(at);final float y=138+i*80;
   View item=new View(getContext()){
    protected void onDraw(Canvas c){float s=getWidth()/770f;c.save();c.scale(s,s);if(isFocused()||isPressed())skin.focus(c,0,0,770,80);skin.icon(c,"FW",34,40,28,255);skin.text(c,skin.fit(format(row.optString("address")),22,550),72,31,22,-1);skin.text(c,skin.fit(row.optString("body").replace('\n',' '),16,550),72,65,16,0xffc0d9ef);String time=time(row.optLong("time"));skin.text(c,time,716-skin.width(time,15),46,15,0xffc0d9ef);skin.text(c,"›",740,46,20,-1);c.restore();}
    protected void onFocusChanged(boolean b,int d,Rect r){super.onFocusChanged(b,d,r);invalidate();}};
   item.setContentDescription(row.optString("address")+" "+row.optString("body"));item.setFocusable(true);item.setClickable(true);item.setSoundEffectsEnabled(false);item.setOnClickListener(v->owner.detail(row));place(item,42,y,770,80);}
  if(rows.size()>2){button("‹ 上一页",42,350,110,44,()->{owner.page--;inbox();});button("下一页 ›",166,350,110,44,()->{owner.page++;inbox();});}
  owner.status.setText("");if(getChildCount()>2)getChildAt(2).requestFocus();invalidate();}
 void compose(String address){screen="compose";clear();backButton();
  owner.number=editor("输入手机号码",20,false);owner.number.setSingleLine(true);owner.number.setInputType(InputType.TYPE_CLASS_PHONE);owner.number.setText(address.length()>0?address:owner.getPreferences(0).getString("address",""));place(owner.number,112,143,700,40);
  owner.body=editor("输入短信内容",18,true);owner.body.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE);owner.body.setFilters(new InputFilter[]{new InputFilter.LengthFilter(500)});owner.body.setText(owner.getPreferences(0).getString("draft",""));place(owner.body,42,196,770,136);
  owner.body.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){}public void onTextChanged(CharSequence s,int st,int b,int n){invalidate();}public void afterTextChanged(Editable e){}});
  // Keep the existing Button reference used by acknowledgement handling; no default layout/size.
  owner.send=new Button(owner);owner.send.setText(owner.request.length()>0?"查询发送状态":"确认发送");owner.send.setMinHeight(0);owner.send.setMinimumHeight(0);owner.send.setPadding(0,0,0,0);owner.send.setGravity(Gravity.CENTER);owner.send.setTypeface(android.graphics.Typeface.DEFAULT);owner.send.setTextColor(-1);owner.send.setBackgroundDrawable(PlayWidgets.button());PlayText.install(owner.send);owner.send.setOnClickListener(v->owner.confirm());place(owner.send,680,348,132,48);
  if(owner.request.length()>0)button("另写短信",520,348,140,48,()->new android.app.AlertDialog.Builder(owner).setTitle("另写新短信").setMessage("上一条结果未确认，请先核对主手机。是否另写一条？").setNegativeButton("取消",null).setPositiveButton("新建",(d,w)->{owner.request="";owner.getPreferences(0).edit().remove("request").remove("draft").remove("address").commit();owner.compose("");}).show());
  owner.status.setText("");invalidate();}
 EditText editor(String hint,float size,boolean multiline){EditText e=new EditText(owner);e.setTypeface(android.graphics.Typeface.DEFAULT);e.setTextColor(-1);e.setHintTextColor(0xffbad1e7);e.setHint(hint);e.setGravity(Gravity.TOP|Gravity.LEFT);e.setIncludeFontPadding(false);e.setTag(Float.valueOf(size));e.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0x2212346a));e.setSingleLine(!multiline);return e;}
 void detail(JSONObject row){screen="thread";selected=row;clear();backButton();TextView text=new TextView(owner);text.setText(row.optString("body"));text.setTextColor(-1);text.setTag(Float.valueOf(21));PlayText.install(text);ScrollView scroll=new ScrollView(owner);scroll.addView(text);place(scroll,60,154,734,176);button("回复",680,348,132,48,()->owner.compose(row.optString("address")));invalidate();}
 protected void onMeasure(int w,int h){int width=MeasureSpec.getSize(w),height=MeasureSpec.getSize(h);setMeasuredDimension(width,height);scale=Math.min(width/854f,height/480f);offsetX=(width-854*scale)/2;offsetY=(height-480*scale)/2;
  for(int i=0;i<getChildCount();i++){View child=getChildAt(i);RectF r=slots.get(child);if(r==null)continue;int cw=Math.round(r.width()*scale),ch=Math.round(r.height()*scale);if(child instanceof ScrollView&&((ScrollView)child).getChildAt(0) instanceof TextView)((TextView)((ScrollView)child).getChildAt(0)).setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,21*scale);if(child instanceof TextView){float size=child.getTag() instanceof Float?(Float)child.getTag():18;((TextView)child).setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,size*scale);if(child instanceof EditText)child.setPadding(Math.round(12*scale),Math.round((r.height()>50?12:7)*scale),Math.round(12*scale),0);}child.measure(MeasureSpec.makeMeasureSpec(cw,MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(ch,MeasureSpec.EXACTLY));}}
 protected void onLayout(boolean changed,int l,int t,int r,int b){for(int i=0;i<getChildCount();i++){View child=getChildAt(i);RectF box=slots.get(child);if(box!=null){int x=Math.round(offsetX+box.left*scale),y=Math.round(offsetY+box.top*scale);child.layout(x,y,x+child.getMeasuredWidth(),y+child.getMeasuredHeight());}}}
 protected void onDraw(Canvas canvas){super.onDraw(canvas);canvas.save();canvas.translate(offsetX,offsetY);canvas.scale(scale,scale);skin.background(canvas,SystemClock.uptimeMillis());skin.header(canvas,true,level,charging);
  if("compose".equals(screen)){skin.icon(canvas,"AP",56,102,24,255);skin.text(canvas,"新建短信",92,108,24,-1);}else skin.text(canvas,"list".equals(screen)?"短信":format(selected.optString("address")),42,108,24,-1);
  if("list".equals(screen)&&rows.isEmpty())skin.text(canvas,"等待主手机收到新短信",62,182,18,0xffc0d9ef);
  if("compose".equals(screen)){skin.text(canvas,"收件人",42,169,17,-1);skin.p.setColor(0x66ffffff);skin.p.setStyle(Paint.Style.STROKE);skin.p.setStrokeWidth(1);canvas.drawRect(112,143,812,183,skin.p);canvas.drawRect(42,196,812,332,skin.p);canvas.drawRect(680,348,812,396,skin.p);skin.p.setStyle(Paint.Style.FILL);skin.text(canvas,(owner.body==null?0:owner.body.length())+" / 500",42,377,14,-1);skin.text(canvas,skin.fit(owner.status.getText().toString(),14,530),120,377,14,0xffffcebd);}
  skin.footer(canvas,"list".equals(screen)?"↑ ↓ 选择　Enter 查看　N 新建":"compose".equals(screen)?"Tab 切换输入　返回键 返回":"R 回复　返回键 返回");canvas.restore();}
 public boolean onKeyDown(int key,KeyEvent event){if(key==KeyEvent.KEYCODE_N&&"list".equals(screen)){owner.compose("");return true;}if(key==KeyEvent.KEYCODE_R&&"thread".equals(screen)){owner.compose(selected.optString("address"));return true;}return super.onKeyDown(key,event);}
 static String format(String n){return n.matches("[0-9]{11}")?n.substring(0,3)+" "+n.substring(3,7)+" "+n.substring(7):n;}
 static String time(long value){if(value<=0)return "";Calendar now=Calendar.getInstance(),date=Calendar.getInstance();date.setTimeInMillis(value);if(now.get(Calendar.YEAR)==date.get(Calendar.YEAR)&&now.get(Calendar.DAY_OF_YEAR)==date.get(Calendar.DAY_OF_YEAR))return new java.text.SimpleDateFormat("HH:mm",java.util.Locale.getDefault()).format(new Date(value));now.add(Calendar.DAY_OF_YEAR,-1);if(now.get(Calendar.YEAR)==date.get(Calendar.YEAR)&&now.get(Calendar.DAY_OF_YEAR)==date.get(Calendar.DAY_OF_YEAR))return "昨天";return new java.text.SimpleDateFormat("MM-dd",java.util.Locale.getDefault()).format(new Date(value));}
}
