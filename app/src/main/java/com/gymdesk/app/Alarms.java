package com.gymdesk.app;
import android.app.*;
import android.content.*;
import android.media.*;
import org.json.*;

public class Alarms extends BroadcastReceiver {
  static PendingIntent pi(Context c, int id, String text, String snd) {
    Intent i = new Intent(c, Alarms.class).setAction("ring" + id).putExtra("text", text).putExtra("snd", snd);
    return PendingIntent.getBroadcast(c, id, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
  }
  static void set(Context c, int id, long at, String text, String snd) {
    AlarmManager am = c.getSystemService(AlarmManager.class);
    PendingIntent open = PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
    try { am.setAlarmClock(new AlarmManager.AlarmClockInfo(at, open), pi(c, id, text, snd)); }
    catch (SecurityException e) { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi(c, id, text, snd)); }
  }
  static void apply(Context c, String json) {
    c.getSharedPreferences("a", 0).edit().putString("list", json).apply();
    for (int i = 0; i < 60; i++) c.getSystemService(AlarmManager.class).cancel(pi(c, i, "", ""));
    try {
      JSONArray a = new JSONArray(json);
      for (int i = 0; i < a.length() && i < 60; i++) {
        JSONObject o = a.getJSONObject(i);
        if (o.getLong("at") > System.currentTimeMillis()) set(c, i, o.getLong("at"), o.getString("text"), o.optString("snd", "beep"));
      }
    } catch (JSONException e) {}
  }
  @Override public void onReceive(Context c, Intent i) {
    String text = i.getStringExtra("text");
    if (text == null) { apply(c, c.getSharedPreferences("a", 0).getString("list", "[]")); return; }
    NotificationManager nm = c.getSystemService(NotificationManager.class);
    String snd = i.getStringExtra("snd");
    if (snd == null) snd = "beep";
    String cid = "a_" + snd.hashCode();
    NotificationChannel ch = new NotificationChannel(cid, "Gym alarms: " + (snd.startsWith("content:") ? "my sound" : snd), NotificationManager.IMPORTANCE_HIGH);
    ch.setSound(snd.equals("off") ? null : android.net.Uri.parse(snd.startsWith("content:") ? snd : "android.resource://com.gymdesk.app/raw/" + snd),
        new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build());
    ch.enableVibration(true);
    nm.createNotificationChannel(ch);
    int nid = text.hashCode();
    PendingIntent full = PendingIntent.getActivity(c, nid, new Intent(c, AlarmActivity.class).putExtra("text", text).putExtra("nid", nid), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    Notification n = new Notification.Builder(c, cid)
        .setSmallIcon(android.R.drawable.ic_lock_idle_alarm).setContentTitle("Prof’s Gym").setContentText(text)
        .setStyle(new Notification.BigTextStyle().bigText(text)).setCategory(Notification.CATEGORY_ALARM).setAutoCancel(true)
        .setContentIntent(full).setFullScreenIntent(full, true)
        .build();
    n.flags |= Notification.FLAG_INSISTENT;
    nm.notify(nid, n);
  }
}
