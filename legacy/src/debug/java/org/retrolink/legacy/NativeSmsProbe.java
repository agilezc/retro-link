package org.retrolink.legacy;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import org.json.JSONObject;

/** Verifies whether the stock SMS provider accepts a local inbound test record. */
public final class NativeSmsProbe extends Instrumentation {
 private static final Uri INBOX=Uri.parse("content://sms/inbox");
 private static final String ADDRESS="+12025550147";
 private static final String BODY="Retro Link 测试短信 · 来自 Nothing 的短信同步验证";
 private boolean cleanup;

 @Override public void onCreate(Bundle args){
  super.onCreate(args);
  cleanup=args!=null&&"true".equals(args.getString("cleanup"));
  start();
 }

 @Override public void onStart(){
  Bundle report=new Bundle();
  try{
   ContentResolver resolver=getTargetContext().getContentResolver();
   resolver.delete(Uri.parse("content://sms"),"address=? AND body=?",new String[]{ADDRESS,BODY});
   if(!cleanup){
    JSONObject sms=new JSONObject().put("id","native-sms-probe")
        .put("address",ADDRESS).put("body",BODY).put("time",System.currentTimeMillis());
    if(!NativeSmsInbox.store(getTargetContext(),sms)||!NativeSmsInbox.store(getTargetContext(),sms))
     throw new IllegalStateException("Native SMS store or replay failed");
    JSONObject notification=new JSONObject().put("smsApp",true).put("body",BODY)
        .put("time",sms.getLong("time"));
    if(!NativeSmsInbox.hasMatchingNotification(getTargetContext(),notification)
        ||NativeSmsInbox.hasMatchingNotification(getTargetContext(),notification.put("smsApp",false)))
     throw new IllegalStateException("Duplicate notification match failed");
    Cursor result=resolver.query(INBOX,new String[]{"_id"},"address=? AND body=?",
        new String[]{ADDRESS,BODY},null);
    try{
     if(result==null||result.getCount()!=1)throw new IllegalStateException("Expected exactly one SMS after replay");
    }finally{
     if(result!=null)result.close();
     resolver.delete(Uri.parse("content://sms"),"address=? AND body=?",new String[]{ADDRESS,BODY});
    }
    report.putString("result","Test SMS stored once across two deliveries and cleaned up");
   }else report.putString("result","Test SMS removed");
   finish(Activity.RESULT_OK,report);
  }catch(Exception error){
   report.putString("result",error.toString());
   finish(Activity.RESULT_CANCELED,report);
  }
 }
}
