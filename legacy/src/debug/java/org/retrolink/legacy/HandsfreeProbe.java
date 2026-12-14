package org.retrolink.legacy;

import android.app.Activity;
import android.app.Instrumentation;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import android.bluetooth.BluetoothServerSocket;
import android.util.Log;
import android.content.Context;
import android.os.Bundle;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.InvocationTargetException;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/** Bounded HFP transport probe for the paired host. No calls are placed or answered. */
public final class HandsfreeProbe extends Instrumentation {
 private static final UUID AUDIO_GATEWAY=UUID.fromString("0000111f-0000-1000-8000-00805f9b34fb");
 private boolean duringCall,advertise,requestAudio;
 @Override public void onCreate(Bundle args){super.onCreate(args);duringCall=args!=null&&"true".equals(args.getString("call"));advertise=args!=null&&"true".equals(args.getString("advertise"));requestAudio=args!=null&&"true".equals(args.getString("request_audio"));start();}
 @Override public void onStart(){
  Bundle report=new Bundle();
  if(android.os.Looper.myLooper()==null)android.os.Looper.prepare();

  Context context=getTargetContext();
  ScheduledExecutorService timer=Executors.newSingleThreadScheduledExecutor();
  BluetoothSocket control=null,sco=null;
  BluetoothServerSocket listener=null,advertisement=null;
  String stage="create RFCOMM";
  int result=Activity.RESULT_CANCELED;
  try{
   BluetoothAdapter adapter=BluetoothAdapter.getDefaultAdapter();
   BluetoothDevice host=adapter.getRemoteDevice(context.getSharedPreferences("link",0).getString("peer",""));
   if(advertise){
    stage="register Handsfree SDP";
    advertisement=adapter.listenUsingRfcommWithServiceRecord("Retro Link Hands-Free",
        UUID.fromString("0000111e-0000-1000-8000-00805f9b34fb"));
    report.putString("handsfree_sdp","registered");
    Log.i("RetroHfp","Handsfree SDP registered");
   }
   control=host.createRfcommSocketToServiceRecord(AUDIO_GATEWAY);
   timeout(timer,control,requestAudio?145:duringCall?180:15);
   stage="connect HFP RFCOMM";
   control.connect();
   report.putString("rfcomm","connected");
   InputStream input=control.getInputStream();
   OutputStream output=control.getOutputStream();
   for(String cmd:requestAudio?new String[]{"AT+BRSF=128","AT+BAC=1","AT+CIND=?","AT+CIND?","AT+CMER=3,0,0,1"}:new String[]{"AT+BRSF=0","AT+CIND=?","AT+CIND?","AT+CMER=3,0,0,1"}){
    stage=cmd;
    String reply=sendAt(output,input,cmd);
    if((requestAudio||duringCall)&&cmd.startsWith("AT+BRSF=")){
     for(String line:reply.split("\n")){
      if(line.startsWith("+BRSF:")){
       report.putString("gateway_features",line);
       Log.i("RetroHfp",cmd+", gateway "+line);
      }
     }
    }
   }
   report.putString("hfp","handshake passed");
   if(requestAudio){
    stage="wait for active call";
    Log.i("RetroHfp","Active probe ready; waiting for a connected call");
    boolean active=false;
    for(int i=0;i<95;i++){
     if(sendAt(output,input,"AT+CLCC").matches("(?s).*\\+CLCC:\\s*\\d+\\s*,\\s*[01]\\s*,\\s*0\\s*,.*")){
      active=true;break;
     }
     Thread.sleep(1000);
    }
    if(!active)throw new IOException("No active call observed");
    report.putString("call","active");
    Log.i("RetroHfp","Active call confirmed");
    try{
     stage="listen for negotiated SCO";
     listener=(BluetoothServerSocket)adapter.getClass().getMethod("listenUsingScoOn").invoke(adapter);
     stage="AT+BCC";
     ScheduledFuture<?> responseDeadline=timeout(timer,control,4);
     String reply;
     try{
      reply=sendAt(output,input,"AT+BCC");
      report.putString("audio_request","OK");
      Log.i("RetroHfp","AT+BCC -> OK");
     }finally{responseDeadline.cancel(false);}
     stage="codec selection";
     ScheduledFuture<?> codecDeadline=timeout(timer,control,5);
     try{
      String selected=null;
      for(String line:reply.split("\n")){
       if(line.startsWith("+BCS:"))selected=line;
      }
      while(selected==null){
       String line=readLine(input);
       if(line.startsWith("+BCS:"))selected=line;
      }
      report.putString("codec",selected);
      Log.i("RetroHfp",selected);
      if(!"1".equals(selected.substring(5).trim()))throw new IOException("Gateway selected a codec other than CVSD");
     }finally{codecDeadline.cancel(false);}
     stage="AT+BCS=1";
     responseDeadline=timeout(timer,control,4);
     try{
      sendAt(output,input,"AT+BCS=1");
      Log.i("RetroHfp","AT+BCS=1 -> OK");
     }finally{responseDeadline.cancel(false);}
     stage="accept negotiated SCO";
     sco=listener.accept(7000);
     report.putString("sco","accepted from host");
    }catch(IOException rejected){
     report.putString("negotiation",stage+": "+rejected.getMessage());
     Log.i("RetroHfp",stage+": "+rejected.getMessage());
     if(listener!=null){listener.close();listener=null;}
     stage="direct SCO during active call";
     sco=(BluetoothSocket)host.getClass().getMethod("createScoSocket").invoke(host);
     timeout(timer,sco,6);
     sco.connect();
     report.putString("sco","direct connection");
    }
    stage="read SCO audio";
    timeout(timer,sco,6);
    report.putInt("audio_bytes",sco.getInputStream().read(new byte[128]));
   }else if(duringCall){
    stage="open incoming SCO listener";
    listener=(BluetoothServerSocket)adapter.getClass().getMethod("listenUsingScoOn").invoke(adapter);
    stage="listen for SCO";
    Log.i("RetroHfp","Incoming SCO listener ready (120 seconds, legacy CVSD)");
    sco=listener.accept(120000);
    report.putString("sco","accepted from host");
    Log.i("RetroHfp","SCO accepted");
    stage="hold incoming SCO for manual audio test";
    Log.i("RetroHfp","Holding SCO socket open for 45 seconds");
    Thread.sleep(45000);
   }else{
    stage="create SCO";
    sco=(BluetoothSocket)host.getClass().getMethod("createScoSocket").invoke(host);
    report.putString("sco_socket","created");
    timeout(timer,sco,5);
    stage="connect SCO";
    sco.connect();
    report.putString("sco","connected");
   }
   result=Activity.RESULT_OK;
  }catch(Exception error){
   Throwable cause=error instanceof InvocationTargetException?error.getCause():error;
   report.putString("failure",stage+": "+cause);
  }finally{
   if(listener!=null)try{listener.close();}catch(IOException ignored){}
   if(advertisement!=null)try{advertisement.close();}catch(IOException ignored){}
   close(sco);
   close(control);
   timer.shutdownNow();
  }
  finish(result,report);
 }
 private static String sendAt(OutputStream output,InputStream input,String cmd)throws IOException{
  output.write((cmd+"\r").getBytes("US-ASCII"));
  output.flush();
  StringBuilder response=new StringBuilder();
  for(int i=0;i<64;i++){
   String line=readLine(input);
   if("OK".equals(line))return response.toString();
   if("ERROR".equals(line)||line.startsWith("+CME ERROR"))throw new IOException(line);
   response.append(line).append('\n');
  }
  throw new IOException("HFP response too long");
 }
 private static String readLine(InputStream input)throws IOException{
  StringBuilder line=new StringBuilder();
  for(int i=0;i<8192;i++){
   int value=input.read();
   if(value<0)throw new IOException("HFP peer closed connection");
   if(value=='\r'||value=='\n'){
    if(line.length()>0)return line.toString();
   }else line.append((char)value);
  }
  throw new IOException("HFP response line too long");
 }
 private static ScheduledFuture<?> timeout(ScheduledExecutorService timer,final BluetoothSocket socket,int seconds){
  return timer.schedule(new Runnable(){public void run(){close(socket);}},seconds,TimeUnit.SECONDS);
 }
 private static void close(BluetoothSocket socket){
  if(socket!=null)try{socket.close();}catch(IOException ignored){}
 }
}
