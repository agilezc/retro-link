package org.retrolink.legacy;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.util.Log;
import org.json.JSONObject;

/** Publishes opted-in host notifications to the original Sony EventStream provider. */
final class TimescapeBridge {
 static final String KEY_PREFIX="retro-link:";
 private static final String RETRO_LINK="Retro Link";
 private static final String WECHAT="微信";
 private static final String WECHAT_PACKAGE="com.tencent.mm";
 private static final Uri BASE=Uri.parse("content://com.sonyericsson.eventstream");
 private static final Uri SOURCES=Uri.withAppendedPath(BASE,"sources");
 private static final Uri EVENTS=Uri.withAppendedPath(BASE,"events");

 static void publish(Context context,JSONObject notification){
  String key=notification.optString("key");
  if(key.isEmpty())return;
  try{
   ContentResolver resolver=context.getContentResolver();
   // Older hosts still identify the package in the Android notification key.
   String pkg=notification.optString("appPackage");
   String[] keyParts=key.split("\\|",3);
   boolean wechat=WECHAT_PACKAGE.equals(pkg)
       ||(pkg.isEmpty()&&keyParts.length>1&&WECHAT_PACKAGE.equals(keyParts[1]));
   String artwork=TimescapeArtworkProvider.save(context,notification.optString("appArtwork"));
   long source=source(context,resolver,wechat?WECHAT:RETRO_LINK);
   ContentValues card=new ContentValues();
   card.put("source_id",source);
   card.put("event_key",KEY_PREFIX+key);
   String app=notification.optString("app","微信");
   String title=notification.optString("title",app);
   card.put("title",app.equals(title)?app:app+" · "+title);
   card.put("status_icon_uri",appIcon(context));
   if(artwork!=null)card.put("image_uri",artwork);
   card.put("message",notification.optString("body"));
   card.put("published_time",notification.optLong("time",System.currentTimeMillis()));
   card.put("outgoing",0);
   card.put("personal",0);
   insert(resolver,EVENTS,card);
   if(wechat)removeFrom(resolver,RETRO_LINK,key);
  }catch(RuntimeException error){
   Log.w("RetroTimescape","EventStream did not accept notification",error);
  }
 }

 static void remove(Context context,String key){
  if(key.isEmpty()||context.getPackageManager().resolveContentProvider(BASE.getAuthority(),0)==null)return;
  try{
   ContentResolver resolver=context.getContentResolver();
   removeFrom(resolver,WECHAT,key);
   removeFrom(resolver,RETRO_LINK,key);
  }catch(RuntimeException error){Log.w("RetroTimescape","Could not remove notification card",error);}
 }

 private static void removeFrom(ContentResolver resolver,String name,String key){
  long source=find(resolver,SOURCES,"name=?",new String[]{name});
  if(source>=0)resolver.delete(EVENTS,"source_id=? AND event_key=?",
      new String[]{Long.toString(source),KEY_PREFIX+key});
 }

 private static long source(Context context,ContentResolver resolver,String name){
  Uri plugins=Uri.withAppendedPath(BASE,"plugins");
  String icon=appIcon(context);
  long pluginId=find(resolver,plugins,null,null);
  if(pluginId<0){
   ContentValues plugin=new ContentValues();
   plugin.put("name",RETRO_LINK);
   plugin.put("icon_uri",icon);
   plugin.put("api_version",1);
   plugin.put("config_state",2);
   plugin.put("status_support",0);
   insert(resolver,plugins,plugin);
  }else updateIcon(resolver,plugins,pluginId,icon);
  long source=find(resolver,SOURCES,"name=?",new String[]{name});
  String sourceIcon=WECHAT.equals(name)?wechatIcon(context):icon;
  if(source>=0){
   if(WECHAT.equals(name))updateIcon(resolver,SOURCES,source,sourceIcon);
   return source;
  }
  ContentValues values=new ContentValues();
  values.put("name",name);
  values.put("icon_uri",sourceIcon);
  values.put("enabled",1);
  return insert(resolver,SOURCES,values);
 }

 static void refreshWeChatIcon(Context context){
  if(context.getPackageManager().resolveContentProvider(BASE.getAuthority(),0)==null)return;
  try{
   ContentResolver resolver=context.getContentResolver();
   long id=find(resolver,SOURCES,"name=?",new String[]{WECHAT});
   if(id>=0)updateIcon(resolver,SOURCES,id,wechatIcon(context));
  }catch(RuntimeException error){Log.w("RetroTimescape","WeChat source icon could not be refreshed",error);}
 }

 private static String wechatIcon(Context context){
  return "android.resource://"+context.getPackageName()+"/drawable/timescape_wechat_launcher";
 }

 private static String appIcon(Context context){
  int icon=context.getApplicationInfo().icon;
  return "android.resource://"+context.getResources().getResourcePackageName(icon)+"/"+icon;
 }

 private static void updateIcon(ContentResolver resolver,Uri collection,long id,String icon){
  ContentValues values=new ContentValues();
  values.put("icon_uri",icon);
  try{resolver.update(ContentUris.withAppendedId(collection,id),values,null,null);}
  catch(RuntimeException error){Log.w("RetroTimescape","Source icon could not be refreshed",error);}
 }

 private static long find(ContentResolver resolver,Uri uri,String where,String[] args){
  Cursor cursor=resolver.query(uri,new String[]{"_id"},where,args,null);
  try{return cursor!=null&&cursor.moveToFirst()?cursor.getLong(0):-1;}
  finally{if(cursor!=null)cursor.close();}
 }

 private static long insert(ContentResolver resolver,Uri uri,ContentValues values){
  Uri saved=resolver.insert(uri,values);
  if(saved==null)throw new IllegalStateException("EventStream insert failed");
  return ContentUris.parseId(saved);
 }

 private TimescapeBridge(){}
}
