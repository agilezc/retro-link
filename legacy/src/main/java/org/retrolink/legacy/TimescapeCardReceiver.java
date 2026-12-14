package org.retrolink.legacy;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Opens the controls for the card selected in Sony's original Timescape. */
public final class TimescapeCardReceiver extends BroadcastReceiver {
 @Override public void onReceive(Context context,Intent intent){
  if(!"com.sonyericsson.eventstream.VIEW_EVENT_DETAIL".equals(intent.getAction()))return;
  String key=intent.getStringExtra("event_key");
  if(key==null||!key.startsWith(TimescapeBridge.KEY_PREFIX))return;
  context.startActivity(new Intent(context,MessagesActivity.class)
      .putExtra("notification_key",key.substring(TimescapeBridge.KEY_PREFIX.length()))
      .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
 }
}
