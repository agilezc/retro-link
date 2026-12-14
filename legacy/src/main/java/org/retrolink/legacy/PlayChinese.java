package org.retrolink.legacy;
import android.content.Context;
import android.graphics.Bitmap;
import org.json.JSONArray;
import java.io.*;
/** Lazy original BWFON glyphs for song titles and messages absent from the UI atlas. */
final class PlayChinese {
 private static byte[] data;private static int[][] ranges;private static boolean loaded;
 private static final java.util.LinkedHashMap<String,Bitmap> cache=new java.util.LinkedHashMap<String,Bitmap>(64,.75f,true){protected boolean removeEldestEntry(java.util.Map.Entry<String,Bitmap> e){return size()>256;}};
 private static byte[] read(Context c,String file)throws IOException{InputStream in=c.getAssets().open(file);try{ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1)out.write(b,0,n);return out.toByteArray();}finally{in.close();}}
 static int index(Context c,String ch){if(!loaded){loaded=true;try{data=read(c,"play/chinese.bwfon");JSONArray a=new JSONArray(new String(read(c,"play/chinese-ranges.json"),"UTF-8"));ranges=new int[a.length()][2];for(int i=0;i<a.length();i++){ranges[i][0]=a.getJSONArray(i).getInt(0);ranges[i][1]=a.getJSONArray(i).getInt(1);}}catch(Exception e){ranges=null;}}
  if(ranges==null||ch.length()!=1)return -1;int code=ch.charAt(0),offset=0;for(int[] range:ranges){if(code>=range[0]&&code<range[0]+range[1])return offset+code-range[0];offset+=range[1];}return -1;}
 static Bitmap glyph(Context c,String ch){int idx=index(c,ch);if(idx<0||data==null||idx*36+36>data.length)return null;Bitmap result=cache.get(ch);if(result==null){int[] pixels=new int[288];for(int i=0;i<288;i++)pixels[i]=((data[idx*36+i/8]>>(7-i%8))&1)!=0?0xffffffff:0;result=Bitmap.createBitmap(pixels,16,18,Bitmap.Config.ARGB_8888);cache.put(ch,result);}return result;}
 private PlayChinese(){}
}
