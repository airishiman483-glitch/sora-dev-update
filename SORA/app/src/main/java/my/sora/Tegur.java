package my.sora;
import android.app.*;
import android.content.*;
import java.util.*;

// SORA mulakan perbualan sendiri pada waktu yang dipilih
public class Tegur extends BroadcastReceiver {
  // terima 8:00, 8.00, 0800, 8pm, 8 malam
  static List<int[]> parse(String s) {
    List<int[]> l = new ArrayList<>();
    java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?<!\\d)(\\d{1,2})[:.]?(\\d{2})?(?!\\d)\\s*(am|pm|pagi|tengah\\w*|petang|malam)?").matcher(s.toLowerCase(Locale.ROOT));
    while (m.find()) {
      int h = Integer.parseInt(m.group(1)), n = m.group(2) == null ? 0 : Integer.parseInt(m.group(2));
      String x = m.group(3) == null ? "" : m.group(3);
      if (h == 12 && (x.equals("am") || x.equals("pagi") || x.equals("malam"))) h = 0;
      else if (h < 12 && (x.equals("pm") || x.equals("petang") || x.equals("malam"))) h += 12;
      if (h < 24 && n < 60) l.add(new int[]{h, n});
    }
    return l;
  }
  // pasang semua penggera, pulangkan senarai masa yang diterima
  static String schedule(Context c) {
    AlarmManager am = c.getSystemService(AlarmManager.class);
    List<int[]> times = parse(c.getSharedPreferences("sora", 0).getString("checkin", ""));
    String ok = "";
    for (int i = 0; i < 8; i++) {
      PendingIntent pi = PendingIntent.getBroadcast(c, 100 + i, new Intent(c, Tegur.class), PendingIntent.FLAG_IMMUTABLE);
      am.cancel(pi);
      if (i >= times.size()) continue;
      int[] t = times.get(i);
      Calendar k = Calendar.getInstance();
      k.set(Calendar.HOUR_OF_DAY, t[0]); k.set(Calendar.MINUTE, t[1]); k.set(Calendar.SECOND, 0); k.set(Calendar.MILLISECOND, 0);
      if (k.getTimeInMillis() <= System.currentTimeMillis()) k.add(Calendar.DATE, 1);
      try {
        am.setAlarmClock(new AlarmManager.AlarmClockInfo(k.getTimeInMillis(), pi), pi);
        ok += (ok.isEmpty() ? "" : ", ") + String.format(Locale.ROOT, "%02d:%02d", t[0], t[1]);
      } catch (SecurityException e) {}
    }
    return ok;
  }
  static void notify(Context c, String text) {
    NotificationManager nm = c.getSystemService(NotificationManager.class);
    nm.createNotificationChannel(new NotificationChannel("tegur", "SORA check-ins", NotificationManager.IMPORTANCE_HIGH));
    PendingIntent pi = PendingIntent.getForegroundService(c, 3, new Intent(c, Bubble.class).setAction("reply"), PendingIntent.FLAG_MUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    Notification.Action a = new Notification.Action.Builder(null, "Reply", pi).addRemoteInput(new RemoteInput.Builder("r").setLabel("Reply to SORA").build()).build();
    nm.notify(3, new Notification.Builder(c, "tegur").setSmallIcon(R.drawable.ic_stat).setContentTitle("SORA").setContentText(text)
      .setStyle(new Notification.BigTextStyle().bigText(text)).addAction(a).setAutoCancel(true)
      .setContentIntent(PendingIntent.getActivity(c, 4, new Intent(c, Main.class), PendingIntent.FLAG_IMMUTABLE)).build());
  }
  static void ask(Context c) { ask(c, null); }
  // AI sendiri fikir cara nak mula sembang
  static void ask(Context c, PendingResult done) {
    android.content.SharedPreferences p = c.getSharedPreferences("sora", 0);
    Api.loadRules(c);
    new Thread(() -> {
      String text = "Hey, what are you up to? Tell me a bit.";
      try {
        org.json.JSONObject a = Api.ask(p, "(Start a chat with me yourself, like a friend, one or two sentences ending in a question, based on what you know and the time. action none.)");
        text = a.optString("say", text);
        Muka.set(a.optString("face"));
        if (Bubble.self != null) Bubble.self.reply = a.optString("lang", "en-US");
      } catch (Exception e) {}
      final String t = text;
      new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
        notify(c, t);
        if (Bubble.self != null) Bubble.self.tegur(t);
        if (done != null) done.finish();
      });
    }).start();
  }
  @Override public void onReceive(Context c, Intent i) { schedule(c); ask(c.getApplicationContext(), goAsync()); }
}
