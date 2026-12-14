package org.retrolink.legacy;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import android.util.Base64;
import java.io.ByteArrayOutputStream;
import android.os.Bundle;
import org.json.JSONObject;

/** Writes a synthetic notification via the same bridge as real host notifications. */
public final class TimescapeProbe extends Instrumentation {
 private static final String KEY="retro-link-timescape-style-check";

 @Override public void onCreate(Bundle arguments){super.onCreate(arguments);start();}

 @Override public void onStart(){
  Bundle report=new Bundle();
  try{
   Context context=getTargetContext();
   Bitmap artwork=Bitmap.createBitmap(256,256,Bitmap.Config.ARGB_8888);
   artwork.eraseColor(Color.rgb(7,193,96));
   ByteArrayOutputStream png=new ByteArrayOutputStream();
   artwork.compress(Bitmap.CompressFormat.PNG,100,png);
   artwork.recycle();
   TimescapeBridge.publish(context,new JSONObject().put("key",KEY)
       .put("app","Retro Link").put("title","卡片背景测试")
       .put("body","本地样式测试 · 绿色背景与应用图标")
       .put("appArtwork",Base64.encodeToString(png.toByteArray(),Base64.NO_WRAP)));
   Uri events=Uri.parse("content://com.sonyericsson.eventstream/events");
   Cursor cursor=context.getContentResolver().query(events,new String[]{"image_uri","status_icon_uri"},
       "event_key=?",new String[]{TimescapeBridge.KEY_PREFIX+KEY},null);
   try{
    if(cursor==null||!cursor.moveToFirst())throw new IllegalStateException("Test card not found");
    for(int i=0;i<2;i++){
     String asset=cursor.getString(i);
     java.io.InputStream stream=context.getContentResolver().openInputStream(Uri.parse(asset));
     try{
      Bitmap decoded=BitmapFactory.decodeStream(stream);
      if(decoded==null)throw new IllegalStateException("Invalid card asset");
      try{
       if(i==0&&(decoded.getWidth()!=256||decoded.getPixel(128,128)!=Color.rgb(7,193,96)))
        throw new IllegalStateException("Unexpected card background");
      }finally{decoded.recycle();}
     }
     finally{if(stream!=null)stream.close();}
    }
   }finally{if(cursor!=null)cursor.close();}
   String migrationKey="0|com.tencent.mm|timescape-source-probe";
   JSONObject wechat=new JSONObject().put("key",migrationKey).put("app","微信")
       .put("appArtwork",Base64.encodeToString(png.toByteArray(),Base64.NO_WRAP));
   try{
    TimescapeBridge.publish(context,wechat.put("appPackage","test.other"));
    long general=sourceFor(context,events,migrationKey);
    wechat.remove("appPackage");
    TimescapeBridge.publish(context,wechat);
    long separate=sourceFor(context,events,migrationKey);
    if(general<0||separate<0||general==separate)throw new IllegalStateException("WeChat source is shared");
    Cursor source=context.getContentResolver().query(
        Uri.parse("content://com.sonyericsson.eventstream/sources"),new String[]{"name","icon_uri"},
        "_id=?",new String[]{Long.toString(separate)},null);
    try{
     if(source==null||!source.moveToFirst()||!"微信".equals(source.getString(0)))
      throw new IllegalStateException("WeChat filter source missing");
     if(!source.getString(1).endsWith("/drawable/timescape_wechat_launcher"))
      throw new IllegalStateException("WeChat filter is using card artwork");
    }finally{if(source!=null)source.close();}
   }finally{
    TimescapeBridge.remove(context,migrationKey);
    TimescapeBridge.remove(context,KEY);
   }
   if(sourceFor(context,events,migrationKey)!=-1)throw new IllegalStateException("WeChat card remained");
   report.putString("result","Artwork OK; WeChat has independent source; old card migrated; removal OK");
   finish(Activity.RESULT_OK,report);
  }catch(Exception error){
   report.putString("result",error.toString());
   finish(Activity.RESULT_CANCELED,report);
  }
 }
 private static long sourceFor(Context context,Uri events,String key){
  Cursor cursor=context.getContentResolver().query(events,new String[]{"source_id"},
      "event_key=?",new String[]{TimescapeBridge.KEY_PREFIX+key},null);
  try{
   if(cursor==null||!cursor.moveToFirst())return -1;
   long source=cursor.getLong(0);
   if(cursor.moveToNext())throw new IllegalStateException("Duplicate card across sources");
   return source;
  }finally{if(cursor!=null)cursor.close();}
 }

}
