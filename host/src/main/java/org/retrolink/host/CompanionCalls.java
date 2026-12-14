package org.retrolink.host;

import android.telecom.Call;
import android.telecom.CallAudioState;
import android.telecom.InCallService;
import android.util.Log;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.json.JSONException;
import org.json.JSONObject;

/** Uses the system's wearable InCallService binding while keeping the original dialer. */
public final class CompanionCalls extends InCallService {
 private static final Map<Call,String> calls=new LinkedHashMap<>();
 private final Call.Callback updates=new Call.Callback(){
  @Override public void onStateChanged(Call call,int state){publish();}
  @Override public void onDetailsChanged(Call call,Call.Details details){publish();}
 };

 @Override public void onCallAdded(Call call){
  calls.put(call,UUID.randomUUID().toString());
  call.registerCallback(updates);
  publish();
 }

 @Override public void onCallRemoved(Call call){
  call.unregisterCallback(updates);
  calls.remove(call);
  publish();
 }

 @Override public void onDestroy(){
  for(Call call:calls.keySet())call.unregisterCallback(updates);
  calls.clear();
  publish();
  super.onDestroy();
 }

 @Override public void onCallAudioStateChanged(CallAudioState audio){
  if(audio!=null)Log.i("RetroCalls","route="+CallAudioState.audioRouteToString(audio.getRoute())
      +" supported="+CallAudioState.audioRouteToString(audio.getSupportedRouteMask()));
 }

 private static void publish(){
  Log.i("RetroCalls","call state="+selectedState());
  LinkService.syncCall();
 }

 private static Call selected(){
  Call active=null;
  for(Call call:calls.keySet()){
   if(call.getState()==Call.STATE_RINGING)return call;
   if(call.getState()==Call.STATE_ACTIVE)active=call;
  }
  return active;
 }

 private static int selectedState(){
  Call call=selected();
  return call==null?-1:call.getState();
 }

 static JSONObject snapshot()throws JSONException{
  JSONObject frame=new JSONObject().put("type","call_state");
  Call call=selected();
  if(call==null)return frame;
  Call.Details details=call.getDetails();
  String caller=details.getCallerDisplayName();
  if((caller==null||caller.isEmpty())&&details.getHandle()!=null)
   caller=details.getHandle().getSchemeSpecificPart();
  return frame.put("id",calls.get(call))
      .put("caller",caller==null?"未知号码":caller)
      .put("state",call.getState()==Call.STATE_RINGING?"ringing":"active");
 }

 static void control(String id,String operation){
  for(Map.Entry<Call,String> entry:calls.entrySet()){
   if(!entry.getValue().equals(id))continue;
   Call call=entry.getKey();
   int state=call.getState();
   if("answer".equals(operation)&&state==Call.STATE_RINGING)call.answer(0);
   else if("reject".equals(operation)&&state==Call.STATE_RINGING)call.reject(false,null);
   else if("hangup".equals(operation)&&state==Call.STATE_ACTIVE)call.disconnect();
   else return;
   Log.i("RetroCalls","command="+operation);
   return;
  }
 }
}
