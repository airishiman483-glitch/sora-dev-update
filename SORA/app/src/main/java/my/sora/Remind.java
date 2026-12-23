package my.sora;
import android.app.*;
import android.content.*;
import java.util.*;

public class Remind extends BroadcastReceiver {
  static void at(Context c, String hhmm, String msg) {
    String[] t = hhmm.trim().split(":");
    Calendar k = Calendar.getInstance();
    k.set(Calendar.HOUR_OF_DAY, Integer.parseInt(t[0])); k.set(Calendar.MINUTE, Integer.parseInt(t[1])); k.set(Calendar.SECOND, 0);
    if (k.getTimeInMillis() <= System.currentTimeMillis()) k.add(Calendar.DATE, 1);
    set(c, k.getTimeInMillis(), msg);
  }
  static void set(Context c, long when, String msg) {
    c.getSharedPreferences("remind", 0).edit().putString(String.valueOf(when), msg).apply();
    PendingIntent pi = PendingIntent.getBroadcast(c, (int)(when/1000), new Intent(c, Remind.class).putExtra("when", when).putExtra("msg", msg), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    c.getSystemService(AlarmManager.class).setAlarmClock(new AlarmManager.AlarmClockInfo(when, pi), pi);
  }
  @Override public void onReceive(Context c, Intent i) {
    SharedPreferences p = c.getSharedPreferences("remind", 0);
    if (Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())) {
      Tegur.schedule(c); Jadual.ingat(c);
      for (Map.Entry<String, ?> e : new HashMap<>(p.getAll()).entrySet()) {
        long w = Long.parseLong(e.getKey());
        set(c, Math.max(w, System.currentTimeMillis() + 5000), (String)e.getValue());
        if (w < System.currentTimeMillis()) p.edit().remove(e.getKey()).apply();
      }
      return;
    }
    p.edit().remove(String.valueOf(i.getLongExtra("when", 0))).apply();
    if (i.getBooleanExtra("kelas", false)) Jadual.ingat(c); // pasang untuk kelas berikutnya
    Intent call = new Intent(c, Call.class).putExtra("msg", i.getStringExtra("msg")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    NotificationManager nm = c.getSystemService(NotificationManager.class);
    nm.createNotificationChannel(new NotificationChannel("call", "SORA calls", NotificationManager.IMPORTANCE_HIGH));
    PendingIntent open = PendingIntent.getActivity(c, 2, call, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    nm.notify(2, new Notification.Builder(c, "call").setSmallIcon(R.drawable.ic_stat).setContentTitle("SORA is calling").setContentText(i.getStringExtra("msg"))
      .setCategory(Notification.CATEGORY_CALL).setContentIntent(open).setFullScreenIntent(open, true).setAutoCancel(true).build());
    try { c.startActivity(call); } catch (Exception e) {}
  }
}
