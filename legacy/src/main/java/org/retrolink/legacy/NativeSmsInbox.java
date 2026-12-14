package org.retrolink.legacy;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.util.Log;
import org.json.JSONObject;

final class NativeSmsInbox {
 private static final Uri INBOX=Uri.parse("content://sms/inbox");

 static synchronized boolean store(Context context,JSONObject sms){
  String id=sms.optString("id"),address=sms.optString("address"),body=sms.optString("body");
  long time=sms.optLong("time");
  if(id.isEmpty()||address.isEmpty()||address.length()>128||body.isEmpty()||body.length()>16000||time<=0)return false;
  ContentResolver resolver=context.getContentResolver();
  try{
   Cursor result=resolver.query(INBOX,new String[]{"_id"},"address=? AND date=? AND body=?",
       new String[]{address,Long.toString(time),body},null);
   if(result==null)return false;
   try{if(result.moveToFirst())return true;}finally{result.close();}

   ContentValues values=new ContentValues();
   values.put("address",address);
   values.put("body",body);
   values.put("date",time);
   values.put("read",0);
   values.put("seen",1);
   boolean saved=resolver.insert(INBOX,values)!=null;
   if(saved)Log.i("RetroSms","Incoming SMS saved to native inbox");
   return saved;
  }catch(RuntimeException error){
   Log.w("RetroSms","Native SMS insert failed",error);
   return false;
  }
 }

 static boolean hasMatchingNotification(Context context,JSONObject notification){
  if(!notification.optBoolean("smsApp"))return false;
  String body=notification.optString("body");
  long time=notification.optLong("time");
  // Truncated notification bodies cannot reliably identify an SMS.
  if(body.isEmpty()||body.length()>=1500||time<=0)return false;
  try{
   Cursor cursor=context.getContentResolver().query(INBOX,new String[]{"_id"},
       "body=? AND date BETWEEN ? AND ?",new String[]{body,Long.toString(time-300000),Long.toString(time+300000)},null);
   try{return cursor!=null&&cursor.moveToFirst();}finally{if(cursor!=null)cursor.close();}
  }catch(RuntimeException error){
   Log.w("RetroSms","Native SMS lookup failed",error);
   return false;
  }
 }

 private NativeSmsInbox(){}
}
