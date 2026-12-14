package org.retrolink.host;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.provider.Telephony;
import android.telephony.SmsMessage;
import android.util.Log;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.json.JSONException;
import org.json.JSONObject;

public final class SmsRelay extends BroadcastReceiver {
 @Override public void onReceive(Context context,Intent intent){
  if(!Telephony.Sms.Intents.SMS_RECEIVED_ACTION.equals(intent.getAction()))return;
  SmsMessage[] parts=Telephony.Sms.Intents.getMessagesFromIntent(intent);
  if(parts==null||parts.length==0||parts[0]==null)return;
  String address=parts[0].getDisplayOriginatingAddress();
  if(address==null||address.isEmpty())return;
  StringBuilder body=new StringBuilder();
  for(SmsMessage part:parts){
   if(part==null||part.getDisplayMessageBody()==null)return;
   body.append(part.getDisplayMessageBody());
  }
  if(body.length()==0||body.length()>16000)return;
  long time=parts[0].getTimestampMillis();
  String id=UUID.nameUUIDFromBytes((address+"\n"+time+"\n"+body).getBytes(StandardCharsets.UTF_8)).toString();
  try{
   JSONObject sms=new JSONObject().put("type","native_sms").put("id",id)
       .put("address",address).put("body",body.toString()).put("time",time);
   SharedPreferences queue=queue(context);
   SharedPreferences.Editor edit=queue.edit().putString(id,sms.toString());
   List<JSONObject> pending=pending(context);
   for(int i=0;!queue.contains(id)&&i<=pending.size()-32;i++)edit.remove(pending.get(i).optString("id"));
   if(edit.commit())LinkService.smsQueued();
  }catch(JSONException error){Log.w("RetroSms","SMS could not be queued",error);}
 }

 static List<JSONObject> pending(Context context){
  List<JSONObject> messages=new ArrayList<>();
  for(Object entry:queue(context).getAll().values()){
   if(entry instanceof String)try{messages.add(new JSONObject((String)entry));}
   catch(JSONException ignored){}
  }
  messages.sort(Comparator.comparingLong(sms->sms.optLong("time")));
  return messages;
 }

 static void ack(Context context,String id){queue(context).edit().remove(id).apply();}

 private static SharedPreferences queue(Context context){
  return context.getSharedPreferences("sms_relay",Context.MODE_PRIVATE);
 }
}
