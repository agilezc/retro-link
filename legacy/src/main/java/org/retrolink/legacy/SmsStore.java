package org.retrolink.legacy;
import android.content.*;import org.json.*;import java.util.*;
final class SmsStore {
 static synchronized void put(Context c,JSONObject row){String id=row.optString("id");if(id.length()==0)return;android.content.SharedPreferences p=c.getSharedPreferences("sms_messages",0);android.content.SharedPreferences.Editor e=p.edit().putString(id,row.toString());if(p.getAll().size()>200){ArrayList<JSONObject> all=list(c);for(int i=200;i<all.size();i++)e.remove(all.get(i).optString("id"));}e.commit();}
 static ArrayList<JSONObject> list(Context c){ArrayList<JSONObject> all=new ArrayList<JSONObject>();for(Object v:c.getSharedPreferences("sms_messages",0).getAll().values())try{all.add(new JSONObject((String)v));}catch(Exception ignored){}Collections.sort(all,new Comparator<JSONObject>(){public int compare(JSONObject a,JSONObject b){long d=b.optLong("time")-a.optLong("time");return d>0?1:d<0?-1:0;}});return all;}
}
