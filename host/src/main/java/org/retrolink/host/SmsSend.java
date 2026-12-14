package org.retrolink.host;
import android.app.*;import android.content.*;import android.content.pm.PackageManager;import android.telephony.*;import org.json.*;import java.util.*;
/** Durable at-most-once submission. Uncertain requests must be queried, never automatically resubmitted. */
@android.annotation.SuppressLint("MissingPermission")
public final class SmsSend extends BroadcastReceiver {
 static android.content.SharedPreferences db(Context c){return c.getSharedPreferences("sms_outgoing",0);}
 static JSONObject status(Context c,String id){try{return new JSONObject(db(c).getString(id,"{}"));}catch(Exception e){return new JSONObject();}}
 static synchronized JSONObject send(Context c,JSONObject request){String id=request.optString("id"),address=request.optString("address"),body=request.optString("body");JSONObject old=status(c,id);if(old.has("status"))return old;
  JSONObject row=new JSONObject();try{row.put("type","sms_send_ack").put("id",id).put("address",address).put("body",body).put("time",System.currentTimeMillis());
   if(!id.matches("[a-fA-F0-9-]{36}")||!address.matches("\\+?[0-9]{3,20}")||body.trim().isEmpty()||body.length()>500)return result(row,"failed","号码或内容无效");
   if(c.checkSelfPermission(android.Manifest.permission.SEND_SMS)!=PackageManager.PERMISSION_GRANTED)return result(row,"failed","请在主手机授权短信发送");
   int sub=SubscriptionManager.getDefaultSmsSubscriptionId();if(sub<0)return result(row,"failed","请在主手机选择默认短信 SIM 卡");
   SmsManager manager=SmsManager.getSmsManagerForSubscriptionId(sub);ArrayList<String> parts=manager.divideMessage(body);row.put("parts",parts.size()).put("status","sending").put("result","等待运营商发送结果");
   if(!db(c).edit().putString(id,row.toString()).commit())return result(row,"failed","无法保存发送记录，未发送");
   ArrayList<PendingIntent> sent=new ArrayList<>();for(int i=0;i<parts.size();i++){Intent callback=new Intent(c,SmsSend.class).setAction("org.retrolink.host.SMS_SENT").setData(android.net.Uri.parse("retrolink-sms://sent/"+id+"/"+i)).putExtra("id",id).putExtra("part",i);sent.add(PendingIntent.getBroadcast(c,0,callback,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));}
   try{manager.sendMultipartTextMessage(address,null,parts,sent,null);}catch(RuntimeException e){result(row,"unknown","未能确认提交结果，请核对主手机，勿重复发送");db(c).edit().putString(id,row.toString()).commit();}return row;
  }catch(JSONException e){return result(row,"failed","短信数据无效");}}
 static JSONObject result(JSONObject j,String state,String message){try{j.put("status",state).put("result",message);}catch(JSONException ignored){}return j;}
 @Override public void onReceive(Context c,Intent intent){if(!"org.retrolink.host.SMS_SENT".equals(intent.getAction()))return;synchronized(SmsSend.class){String id=intent.getStringExtra("id");JSONObject row=status(c,id);if(!"sending".equals(row.optString("status")))return;try{String key="part_"+intent.getIntExtra("part",-1);if(row.has(key))return;row.put(key,getResultCode());int count=0;boolean failure=false;for(int i=0;i<row.optInt("parts");i++){String k="part_"+i;if(row.has(k)){count++;failure|=row.optInt(k)!=Activity.RESULT_OK;}}if(count==row.optInt("parts"))result(row,failure?"failed":"sent",failure?"部分或全部短信发送失败，请核对，勿直接重发":"已发送（不代表对方已收到）");db(c).edit().putString(id,row.toString()).commit();LinkService.smsResult(row);}catch(JSONException ignored){}}}
}
