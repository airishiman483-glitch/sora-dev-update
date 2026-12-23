package my.sora;
import android.app.*;
import android.content.*;
import android.os.Bundle;
import android.widget.*;
import java.util.*;
import org.json.*;

// jadual: baris = 7 hari, lajur = setiap 30 minit. Disimpan sebagai {"A":{"0|13:00":"Math"}}
public class Jadual extends Activity {
  static final String[] HARI = {"Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"};
  private SharedPreferences p; private JSONObject all; private String now = "A"; private int scrollX = -1; private HorizontalScrollView hs;

  @Override public void onCreate(Bundle b) {
    p = getSharedPreferences("sora", 0); Main.tema(p);
    setTheme(Main.gelap ? android.R.style.Theme_Material_NoActionBar : android.R.style.Theme_Material_Light_NoActionBar);
    super.onCreate(b);
    getWindow().setStatusBarColor(Main.KAD); getWindow().getDecorView().setSystemUiVisibility(Main.gelap ? 0 : 0x2000);
    if (b != null) now = b.getString("now", "A");
    draw();
  }
  @Override protected void onSaveInstanceState(Bundle b) { b.putString("now", now); super.onSaveInstanceState(b); }
  private int dp(int v) { return (int)(v * getResources().getDisplayMetrics().density); }

  private TextView cell(String s, int w, int h, int fill, int color, Runnable r) {
    TextView t = new TextView(this); t.setText(s); t.setTextSize(12); t.setGravity(17); t.setTextColor(color); t.setMaxLines(3);
    android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable(); g.setColor(fill); g.setCornerRadius(dp(10)); g.setStroke(1, Main.GARIS);
    t.setBackground(g); t.setPadding(dp(8), 0, dp(8), 0);
    LinearLayout.LayoutParams q = new LinearLayout.LayoutParams(w < 0 ? -2 : dp(w), dp(h)); q.setMargins(dp(2), dp(2), dp(2), dp(2)); t.setLayoutParams(q);
    if (r != null) t.setOnClickListener(v -> r.run());
    return t;
  }
  private void draw() {
    if (hs != null) scrollX = hs.getScrollX();
    try { all = new JSONObject(p.getString("jadual", "{\"A\":{},\"B\":{}}")); } catch (JSONException e) { all = new JSONObject(); }
    if (!all.has(now)) now = all.length() > 0 ? all.keys().next() : "A";
    JSONObject j = all.optJSONObject(now); if (j == null) j = new JSONObject();

    LinearLayout page = new LinearLayout(this); page.setOrientation(1); page.setPadding(dp(12), dp(10), dp(12), dp(10)); page.setBackground(Main.latar(this));
    LinearLayout tabs = new LinearLayout(this);
    tabs.addView(cell("‹ Back", -1, 40, Main.KAD, Main.BIRU, this::finish));
    for (Iterator<String> it = all.keys(); it.hasNext();) {
      String n = it.next(); boolean on = n.equals(now);
      TextView t = cell("Timetable " + n, -1, 40, on ? Main.BIRU : Main.KAD, on ? -1 : Main.TEKS, () -> { now = n; draw(); });
      t.setOnLongClickListener(v -> { new AlertDialog.Builder(this).setMessage("Delete Timetable " + n + "?").setPositiveButton("Delete", (d, i) -> { all.remove(n); save(); }).setNegativeButton("Cancel", null).show(); return true; });
      tabs.addView(t);
    }
    tabs.addView(cell("+ Timetable", -1, 40, Main.KAD, Main.BIRU, () -> {
      char c = 'A'; while (all.has(String.valueOf(c))) c++;
      now = String.valueOf(c); try { all.put(now, new JSONObject()); } catch (JSONException e) {} save();
    }));
    tabs.addView(cell(aktif(now) ? "Reminders: ON" : "Reminders: OFF", -1, 40, Main.KAD, Main.BIRU, this::tukarIngat));
    HorizontalScrollView ts = new HorizontalScrollView(this); ts.addView(tabs); page.addView(ts);

    LinearLayout days = new LinearLayout(this); days.setOrientation(1);
    LinearLayout grid = new LinearLayout(this); grid.setOrientation(1);
    days.addView(cell("Day", 62, 34, Main.LEMBUT, Main.PUDAR, null));
    LinearLayout head = new LinearLayout(this);
    for (int s = 0; s < 48; s++) head.addView(cell(time(s) + "–" + time(s + 1), 92, 34, Main.LEMBUT, Main.PUDAR, null));
    grid.addView(head);
    for (int d = 0; d < 7; d++) {
      days.addView(cell(HARI[d], 62, 58, Main.KAD, Main.TEKS, null));
      LinearLayout row = new LinearLayout(this);
      for (int s = 0; s < 48; s++) {
        final int day = d, slot = s; String v = j.optString(d + "|" + time(s));
        row.addView(cell(v, 92, 58, v.isEmpty() ? Main.KAD : Main.BIRU, v.isEmpty() ? Main.TEKS : -1, () -> edit(day, slot, v)));
      }
      grid.addView(row);
    }
    hs = new HorizontalScrollView(this); hs.addView(grid);
    LinearLayout table = new LinearLayout(this); table.addView(days); table.addView(hs);
    ScrollView vs = new ScrollView(this); vs.addView(table); page.addView(vs, new LinearLayout.LayoutParams(-1, 0, 1));

    setContentView(page);
    final int x = scrollX < 0 ? dp(96 * 14) : scrollX; // mula pada 07:00
    hs.post(() -> hs.scrollTo(x, 0));
  }
  private static String time(int s) { return String.format(Locale.ROOT, "%02d:%02d", s / 2 % 24, s % 2 * 30); }
  private void save() { p.edit().putString("jadual", all.toString()).apply(); ingat(this); draw(); }
  private boolean aktif(String n) { return Arrays.asList(p.getString("ingat", "A").split(",")).contains(n); }
  private void tukarIngat() {
    List<String> l = new ArrayList<>(Arrays.asList(p.getString("ingat", "A").split(",")));
    if (!l.remove(now)) l.add(now);
    p.edit().putString("ingat", String.join(",", l)).apply(); ingat(this); draw();
  }
  // ringkasan untuk AI: slot bersambung digabungkan
  static String teks(SharedPreferences p) {
    StringBuilder r = new StringBuilder();
    try {
      JSONObject all = new JSONObject(p.getString("jadual", "{}"));
      for (Iterator<String> it = all.keys(); it.hasNext();) {
        String n = it.next(); JSONObject j = all.getJSONObject(n);
        for (int d = 0; d < 7; d++) for (int s = 0, e; s < 48; s = e) {
          String v = j.optString(d + "|" + time(s)); e = s + 1;
          if (v.isEmpty()) continue;
          while (e < 48 && v.equals(j.optString(d + "|" + time(e)))) e++;
          r.append("Timetable ").append(n).append(", ").append(HARI[d]).append(' ').append(time(s)).append('-').append(time(e)).append(' ').append(v).append('\n');
        }
      }
    } catch (JSONException x) {}
    return r.length() == 0 ? "(empty)\n" : r.toString();
  }
  // pasang penggera untuk kelas seterusnya, 10 minit awal
  static void ingat(Context c) {
    SharedPreferences p = c.getSharedPreferences("sora", 0);
    long now = System.currentTimeMillis(), best = Long.MAX_VALUE; String msg = "";
    try {
      JSONObject all = new JSONObject(p.getString("jadual", "{}"));
      for (String n : p.getString("ingat", "A").split(",")) {
        JSONObject j = all.optJSONObject(n); if (j == null) continue;
        for (Iterator<String> it = j.keys(); it.hasNext();) {
          String key = it.next(), v = j.optString(key);
          if (!key.matches("[0-6]\\|\\d\\d:(00|30)")) continue;
          int d = key.charAt(0) - '0', h = Integer.parseInt(key.substring(2, 4)), m = Integer.parseInt(key.substring(5));
          int s = h * 2 + m / 30;
          if (s > 0 && v.equals(j.optString(d + "|" + time(s - 1)))) continue; // sambungan kelas sama
          Calendar k = Calendar.getInstance();
          k.add(Calendar.DATE, (d - (k.get(Calendar.DAY_OF_WEEK) + 5) % 7 + 7) % 7);
          k.set(Calendar.HOUR_OF_DAY, h); k.set(Calendar.MINUTE, m); k.set(Calendar.SECOND, 0); k.set(Calendar.MILLISECOND, 0); k.add(Calendar.MINUTE, -10);
          if (k.getTimeInMillis() <= now + 60000) k.add(Calendar.DATE, 7);
          long t = k.getTimeInMillis(); String text = v + " at " + time(s) + " (in 10 minutes)";
          if (t < best) { best = t; msg = text; } else if (t == best) msg += ", " + text;
        }
      }
    } catch (JSONException x) {}
    android.app.AlarmManager am = c.getSystemService(android.app.AlarmManager.class);
    Intent i = new Intent(c, Remind.class).setAction("kelas").putExtra("kelas", true).putExtra("msg", msg);
    android.app.PendingIntent pi = android.app.PendingIntent.getBroadcast(c, 77, i, android.app.PendingIntent.FLAG_IMMUTABLE | android.app.PendingIntent.FLAG_UPDATE_CURRENT);
    if (msg.isEmpty()) am.cancel(pi); else am.setAlarmClock(new android.app.AlarmManager.AlarmClockInfo(best, pi), pi);
  }

  private void edit(int day, int slot, String old) {
    LinearLayout l = new LinearLayout(this); l.setOrientation(1); l.setPadding(dp(20), 0, dp(20), 0);
    EditText name = new EditText(this); name.setHint("Class name (empty = delete)"); name.setText(old); l.addView(name);
    EditText len = new EditText(this); len.setHint("How many 30-minute slots? (1)"); len.setInputType(2); l.addView(len);
    new AlertDialog.Builder(this).setTitle(HARI[day] + " " + time(slot)).setView(l).setNegativeButton("Cancel", null).setPositiveButton("Save", (d, i) -> {
      int n = 1; try { n = Integer.parseInt(len.getText().toString()); } catch (Exception e) {}
      try {
        all = new JSONObject(p.getString("jadual", all.toString())); // ambil perubahan terkini (contoh daripada AI)
        JSONObject j = all.optJSONObject(now); if (j == null) j = new JSONObject();
        String v = name.getText().toString().trim();
        for (int s = slot; s < Math.min(48, slot + n); s++) if (v.isEmpty()) j.remove(day + "|" + time(s)); else j.put(day + "|" + time(s), v);
        all.put(now, j); save();
      } catch (JSONException e) {}
    }).show();
  }
}
