package org.retrolink.host;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.util.Base64;
import java.io.ByteArrayOutputStream;
import android.os.*;
import android.service.notification.*;
import org.json.*;
import java.util.*;
/** Exports notifications to the paired companion according to the host opt-in. */
public class MediaAccess extends NotificationListenerService {
 interface Sink { void deliver(JSONObject message); }
 static volatile Sink sink;
 static volatile String latestDiagnostics="尚未检测微信通知";
 private static MediaAccess instance;
 private final LinkedHashMap<String,Entry> entries=new LinkedHashMap<String,Entry>();
 private static class Entry { StatusBarNotification sbn; String token; Notification.Action action; String source; }
 private boolean allApps(){return getSharedPreferences("link",0).getBoolean("timescape_all",false);}
 private boolean timescapeWeChat(){return getSharedPreferences("link",0).getBoolean("timescape_wechat",false);}
 private boolean enabled(){return allApps()||timescapeWeChat()||getSharedPreferences("link",0).getBoolean("wechat",false);}
 private boolean exports(StatusBarNotification sbn){
  Notification notification=sbn.getNotification();
  if(getPackageName().equals(sbn.getPackageName())||notification.visibility==Notification.VISIBILITY_SECRET)return false;
  return allApps()||("com.tencent.mm".equals(sbn.getPackageName())&&enabled());
 }
 private String appLabel(String pkg){
  try{return getPackageManager().getApplicationLabel(
      getPackageManager().getApplicationInfo(pkg,0)).toString();}
  catch(android.content.pm.PackageManager.NameNotFoundException error){return "com.tencent.mm".equals(pkg)?"微信":pkg;}
 }
 public void onListenerConnected(){instance=this;sync();}
 public void onListenerDisconnected(){instance=null;entries.clear();emit("notification_reset",null);}
 public void onDestroy(){if(instance==this)instance=null;entries.clear();super.onDestroy();}
 public void onNotificationPosted(StatusBarNotification sbn){if(exports(sbn))publish(sbn);}
 public void onNotificationRemoved(StatusBarNotification sbn){Entry old=entries.remove(sbn.getKey());if(old!=null)emit("notification_remove",old);}
 static void snapshot(){if(instance!=null)instance.sync();}
 private void sync(){entries.clear();emit("notification_reset",null);if(!enabled())return;try{
  StatusBarNotification[] all=getActiveNotifications();if(all==null)return;
  int count=0;for(int i=all.length-1;i>=0 && count<20;i--)if(exports(all[i])&&(all[i].getNotification().flags&Notification.FLAG_GROUP_SUMMARY)==0){publish(all[i]);count++;}
 }catch(SecurityException ignored){}}
 private void publish(StatusBarNotification sbn){
  Notification n=sbn.getNotification();
  ReplyDetector.Result detection=ReplyDetector.inspect(n);
  if("com.tencent.mm".equals(sbn.getPackageName())){
   latestDiagnostics=detection.summary();
   if((n.flags & Notification.FLAG_GROUP_SUMMARY)!=0)latestDiagnostics+="\n此条为汇总通知";
   try{
    JSONObject diagnostics=new JSONObject().put("type","reply_diagnostics").put("summary",latestDiagnostics);
    Sink target=sink;if(target!=null)target.deliver(diagnostics);
   }catch(JSONException ignored){}
  }
  if((n.flags & Notification.FLAG_GROUP_SUMMARY)!=0)return;
  Entry e=new Entry();e.sbn=sbn;e.token=UUID.randomUUID().toString();e.action=detection.action;e.source=detection.source;
  entries.put(sbn.getKey(),e);while(entries.size()>20){String key=entries.keySet().iterator().next();Entry removed=entries.remove(key);emit("notification_remove",removed);}
  emit("notification",e);
 }
 private String text(CharSequence s){if(s==null)return "";String v=s.toString();return v.substring(0,Math.min(v.length(),1500));}
 private String appArtwork(String pkg,Notification notification){
  try{
   Drawable icon;
   try{icon=getPackageManager().getApplicationIcon(pkg);}
   catch(PackageManager.NameNotFoundException unavailable){
    icon=notification.getSmallIcon()==null?null:notification.getSmallIcon().loadDrawable(this);
   }
   if(icon==null)return null;
   for(int size:new int[]{256,160,96}){
    Bitmap bitmap=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888);
    try{
     icon.setBounds(0,0,size,size);
     icon.draw(new Canvas(bitmap));
     ByteArrayOutputStream bytes=new ByteArrayOutputStream();
     if(bitmap.compress(Bitmap.CompressFormat.PNG,100,bytes)&&bytes.size()<=42000)
      return Base64.encodeToString(bytes.toByteArray(),Base64.NO_WRAP);
    }finally{bitmap.recycle();}
   }
   return null;
  }catch(RuntimeException unavailable){return null;}
 }
 private void emit(String type,Entry e){try{JSONObject j=new JSONObject();j.put("type",type);
  if(e!=null){j.put("key",e.sbn.getKey());j.put("token",e.token);
   if("notification".equals(type)){
    Notification notification=e.sbn.getNotification();
    Bundle extras=notification.extras==null?Bundle.EMPTY:notification.extras;
    String pkg=e.sbn.getPackageName(), app=appLabel(pkg);
    String title=text(extras.getCharSequence(Notification.EXTRA_TITLE));
    CharSequence content=extras.getCharSequence(Notification.EXTRA_BIG_TEXT);
    if(content==null)content=extras.getCharSequence(Notification.EXTRA_TEXT);
    j.put("appPackage",pkg);
    if(pkg.equals(android.provider.Telephony.Sms.getDefaultSmsPackage(this)))j.put("smsApp",true);
    j.put("app",app);j.put("title",title.isEmpty()?app:title);j.put("body",text(content));
    j.put("category","com.tencent.mm".equals(pkg)?Notification.CATEGORY_MESSAGE:notification.category);
    boolean timescape=allApps()||("com.tencent.mm".equals(pkg)&&timescapeWeChat());
    j.put("timescape",timescape);
    if(timescape)j.put("appArtwork",appArtwork(pkg,notification));
    j.put("replyable",e.action!=null);j.put("clearable",e.sbn.isClearable());
    j.put("replySource",e.source);j.put("time",e.sbn.getPostTime());
   }}

  Sink target=sink;if(target!=null)target.deliver(j);
 }catch(Exception ignored){}}
 static String notificationAction(String token,String operation){
  MediaAccess self=instance;
  if(self==null||!self.enabled())return "通知同步未开启";
  if(!"dismiss".equals(operation))return "不支持此操作";
  Entry entry=null;
  for(Entry candidate:self.entries.values())if(candidate.token.equals(token)){entry=candidate;break;}
  if(entry==null)return "通知已更新，请重新选择";
  if(!entry.sbn.isClearable())return "这条通知无法从主手机移除";
  try{
   StatusBarNotification[] active=self.getActiveNotifications(new String[]{entry.sbn.getKey()});
   if(active==null||active.length!=1||active[0].getPostTime()!=entry.sbn.getPostTime())
    return "通知已失效";
   self.cancelNotification(entry.sbn.getKey());
   return "已请求清除通知";
  }catch(RuntimeException error){return "系统未接受通知操作";}
 }
 static String reply(String token,String text){
  MediaAccess self=instance;if(self==null || !self.enabled())return "通知同步未开启或通知权限已断开";
  if(text==null || text.trim().length()==0 || text.length()>1000)return "请输入1–1000字回复";
  Entry chosen=null;for(Entry e:self.entries.values())if(e.token.equals(token)){chosen=e;break;}
  if(chosen==null || chosen.action==null)return "通知已更新或不支持回复，请重新选择";
  try{boolean active=false;for(StatusBarNotification n:self.getActiveNotifications())if(n.getKey().equals(chosen.sbn.getKey()) && n.getPostTime()==chosen.sbn.getPostTime())active=true;
   if(!active)return "通知已失效，未发送";
   Intent fill=new Intent();Bundle results=new Bundle();for(RemoteInput r:chosen.action.getRemoteInputs())if(r.getAllowFreeFormInput())results.putCharSequence(r.getResultKey(),text);
   RemoteInput.addResultsToIntent(chosen.action.getRemoteInputs(),fill,results);if(Build.VERSION.SDK_INT>=28)RemoteInput.setResultsSource(fill,RemoteInput.SOURCE_FREE_FORM_INPUT);
   chosen.action.actionIntent.send(self,0,fill);self.entries.remove(chosen.sbn.getKey());self.emit("notification_remove",chosen);
   return "已提交回复，送达状态请在主手机确认";
  }catch(Exception e){return "应用回复入口失效，未确认发送，请查看主手机";}
 }
}
