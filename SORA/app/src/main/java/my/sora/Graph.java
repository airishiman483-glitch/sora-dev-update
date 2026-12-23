package my.sora;
import android.app.Activity;
import android.content.Context;
import android.graphics.*;
import android.os.*;
import android.view.*;
import java.util.*;

// graf memori: pusat "Meta data" → kategori → fakta
public class Graph extends Activity {
  @Override public void onCreate(Bundle b) {
    super.onCreate(b);
    float d = getResources().getDisplayMetrics().density;
    android.widget.LinearLayout l = new android.widget.LinearLayout(this); l.setOrientation(1); l.setBackgroundColor(-1);
    android.widget.Button g = new android.widget.Button(this); g.setText("View memory graph"); g.setOnClickListener(v -> { Web web = new Web(this); web.setAlpha(0); setContentView(web); web.animate().alpha(1).setDuration(350); }); l.addView(g);
    android.widget.TextView t = new android.widget.TextView(this); t.setText(Otak.report(getSharedPreferences("sora", 0))); t.setTextColor(0xff0b1f36); t.setTextSize(15); t.setTextIsSelectable(true); t.setPadding((int)(18*d), (int)(12*d), (int)(18*d), (int)(24*d));
    android.widget.ScrollView s = new android.widget.ScrollView(this); s.addView(t); l.addView(s);
    setContentView(l); l.setAlpha(0); l.animate().alpha(1).setDuration(350);
    Fokus.pasang(getWindow()); g.requestFocus();
  }
  static class Node { String label; float x, y; int parent; Node(String l, double x, double y, int p) { label = l; this.x = (float)x; this.y = (float)y; parent = p; } }
  static class Web extends View {
    private final List<Node> n = new ArrayList<>(); private final List<int[]> links = new ArrayList<>();
    private final Paint p = new Paint(1); private final long born = SystemClock.uptimeMillis(); private final float d;
    private float px, py, lx, ly, sx, sy; private int picked = -1;
    Web(Context c) {
      super(c); d = getResources().getDisplayMetrics().density; setBackgroundColor(-1);
      Map<String, List<String>> groups = new LinkedHashMap<>();
      String[] lines = c.getSharedPreferences("sora", 0).getString("facts", "").split("\n");
      for (int i = Math.max(0, lines.length - 150); i < lines.length; i++) {
        String s = lines[i].replaceFirst("^- ", "").trim(); if (s.isEmpty()) continue;
        String[] a = s.split("\\|", 2); String k = a.length > 1 ? a[0].trim() : "General";
        if (!groups.containsKey(k)) groups.put(k, new ArrayList<>());
        groups.get(k).add(a[a.length - 1].trim());
      }
      n.add(new Node("Meta data", 0, 0, -1));
      int g = 0;
      for (Map.Entry<String, List<String>> e : groups.entrySet()) {
        double a = 2 * Math.PI * g++ / groups.size(); int hub = n.size();
        n.add(new Node(e.getKey(), Math.cos(a) * 130, Math.sin(a) * 130, 0));
        int i = 0;
        for (String f : e.getValue()) {
          double b = a + (i % 5 - 2) * 0.28, r = 220 + (i / 5) * 55 + (i % 2) * 25; i++;
          n.add(new Node(f, Math.cos(b) * r, Math.sin(b) * r, hub));
        }
      }
      // sambungan silang: fakta yang berkongsi perkataan
      for (int i = 1; i < n.size(); i++) for (int j = i + 1; j < n.size() && links.size() < 120; j++) {
        if (n.get(i).parent == 0 || n.get(j).parent == 0) continue;
        for (String w : n.get(i).label.toLowerCase().split("\\W+"))
          if (w.length() > 4 && !w.equals("pengguna") && n.get(j).label.toLowerCase().contains(w)) { links.add(new int[]{i, j}); break; }
      }
    }
    private float[] pos(int i, long age) {
      float t = Math.max(0, Math.min(1, (age - i * 35) / 500f)), u = t - 1, pop = u * u * (3 * u + 2) + 1; // overshoot
      float wob = i == 0 ? 0 : (float)Math.sin(age / 700.0 + i) * 4;
      return new float[]{getWidth()/2f + px + (n.get(i).x + wob) * d * pop, getHeight()/2f + py + (n.get(i).y - wob) * d * pop, pop};
    }
    @Override protected void onDraw(Canvas c) {
      long age = SystemClock.uptimeMillis() - born;
      p.setStrokeWidth(d);
      for (int i = 1; i < n.size(); i++) line(c, i, n.get(i).parent, 0xffcfe0f2, age);
      for (int[] l : links) line(c, l[0], l[1], 0x667a5af8, age);
      for (int i = 0; i < n.size(); i++) {
        float[] a = pos(i, age); if (a[2] <= 0) continue;
        boolean hub = n.get(i).parent <= 0;
        p.setColor(i == 0 ? 0xff0b1f36 : hub ? 0xff0877d1 : 0xff33bfff);
        c.drawCircle(a[0], a[1], (i == 0 ? 26 : hub ? 14 : 7) * d * a[2], p);
        p.setColor(0xff0b1f36); p.setTextAlign(Paint.Align.CENTER); p.setTextSize((hub ? 14 : 11) * d);
        String s = n.get(i).label;
        c.drawText(s.length() > 18 ? s.substring(0, 17) + "…" : s, a[0], a[1] + (i == 0 ? 44 : 27) * d, p);
      }
      p.setTextSize(15 * d); p.setTextAlign(Paint.Align.LEFT);
      String top = picked > 0 ? n.get(picked).label : n.size() == 1 ? "No memories yet. Say: SORA, remember that..." : "Drag to move, tap a dot to read";
      for (int i = 0, y = 1; i < top.length(); i += 40, y++) c.drawText(top.substring(i, Math.min(top.length(), i + 40)), 16 * d, (30 + 20 * y) * d, p);
      postInvalidateDelayed(16);
    }
    private void line(Canvas c, int i, int j, int color, long age) { float[] a = pos(i, age), b = pos(j, age); p.setColor(color); c.drawLine(a[0], a[1], b[0], b[1], p); }
    @Override public boolean onTouchEvent(MotionEvent e) {
      if (e.getAction() == 0) { sx = lx = e.getX(); sy = ly = e.getY(); }
      else if (e.getAction() == 2) { px += e.getX() - lx; py += e.getY() - ly; lx = e.getX(); ly = e.getY(); }
      else if (e.getAction() == 1 && Math.hypot(e.getX() - sx, e.getY() - sy) < 10 * d) {
        picked = -1;
        for (int i = 1; i < n.size(); i++) { float[] a = pos(i, 1000000); if (Math.hypot(a[0] - e.getX(), a[1] - e.getY()) < 24 * d) picked = i; }
      }
      return true;
    }
  }
}
