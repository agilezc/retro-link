package org.retrolink.legacy;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.util.Base64;
import android.util.Log;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Comparator;

/** Serves bounded, content-addressed PNG artwork to Sony's Timescape renderer. */
public final class TimescapeArtworkProvider extends ContentProvider {
 private static File directory(Context context){
  return new File(context.getFilesDir(),"timescape-artwork");
 }

 static synchronized String save(Context context,String encoded){
  if(encoded.isEmpty()||encoded.length()>56000)return null;
  try{
   byte[] png=Base64.decode(encoded,Base64.DEFAULT);
   BitmapFactory.Options bounds=new BitmapFactory.Options();
   bounds.inJustDecodeBounds=true;
   BitmapFactory.decodeByteArray(png,0,png.length,bounds);
   if(bounds.outWidth<96||bounds.outWidth>256||bounds.outHeight!=bounds.outWidth||!"image/png".equals(bounds.outMimeType))return null;
   StringBuilder name=new StringBuilder();
   for(byte value:MessageDigest.getInstance("SHA-256").digest(png)){
    name.append(Character.forDigit((value>>4)&15,16));
    name.append(Character.forDigit(value&15,16));
   }

   File directory=directory(context);
   if(!directory.isDirectory()&&!directory.mkdirs())return null;
   File file=new File(directory,name.toString()+".png");
   if(!file.isFile()){
    File temporary=File.createTempFile("artwork-", ".tmp",directory);
    try{
     FileOutputStream output=new FileOutputStream(temporary);
     try{output.write(png);}finally{output.close();}
     if(!temporary.renameTo(file))return null;
    }finally{temporary.delete();}
    prune(directory);
   }else file.setLastModified(System.currentTimeMillis());
   return "content://"+context.getPackageName()+".timescape-artwork/"+file.getName();
  }catch(IOException|NoSuchAlgorithmException|IllegalArgumentException error){
   Log.w("RetroTimescape","Artwork could not be stored",error);
   return null;
  }
 }

 private static void prune(File directory){
  File[] files=directory.listFiles();
  if(files==null||files.length<=128)return;
  Arrays.sort(files,new Comparator<File>(){
   public int compare(File first,File second){
    long a=first.lastModified(),b=second.lastModified();
    return a<b?-1:a==b?0:1;
   }
  });
  for(int i=0;i<files.length-128;i++)files[i].delete();
 }

 @Override public ParcelFileDescriptor openFile(Uri uri,String mode)throws FileNotFoundException{
  String name=uri.getLastPathSegment();
  if(!"r".equals(mode)||uri.getPathSegments().size()!=1||name==null
      ||!name.matches("[a-f0-9]{64}\\.png"))throw new FileNotFoundException();
  return ParcelFileDescriptor.open(new File(directory(getContext()),name),ParcelFileDescriptor.MODE_READ_ONLY);
 }

 @Override public boolean onCreate(){return true;}
 @Override public String getType(Uri uri){return "image/png";}
 @Override public Cursor query(Uri uri,String[] projection,String selection,String[] args,String order){return null;}
 @Override public Uri insert(Uri uri,ContentValues values){throw new UnsupportedOperationException();}
 @Override public int update(Uri uri,ContentValues values,String selection,String[] args){throw new UnsupportedOperationException();}
 @Override public int delete(Uri uri,String selection,String[] args){throw new UnsupportedOperationException();}
}
