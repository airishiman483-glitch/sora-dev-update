package my.sora;
import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;

public class Orb extends View {
  public static volatile int mode = 0; // 0 diam, 1 dengar, 2 fikir, 3 cakap
  private static final float[] IN = {.60f, .74f, .87f}, OUT = {.74f, .87f, 1f}, DEG = {26, -40, 16}; // darjah sesaat
  private final Bitmap logo;
  private final Paint p = new Paint(3);
  private final float[] angle = new float[3];
  private long last = 0;
  boolean floating = false; int accent = 0xff0877d1;
  public Orb(Context c) { super(c); logo = BitmapFactory.decodeResource(getResources(), R.drawable.logo); accent = c.getSharedPreferences("sora", 0).getInt("color", accent); }
  private void pill(Canvas c, float x, float y, float w, float h) { float k = Math.min(w, h)/2; c.drawRoundRect(x-w/2, y-h/2, x+w/2, y+h/2, k, k, p); }
  // muka robot LCD: mata dan mulut ikut keadaan SORA
  private void face(Canvas c, float x, float y, float r, long now) {
    p.setColor(0xff07101f); c.drawCircle(x, y, r, p);
    p.setColor(0xff000000 | ((((accent >> 16 & 255) + 255)/2) << 16) | ((((accent >> 8 & 255) + 255)/2) << 8) | (((accent & 255) + 255)/2));
    float t = now/1000f, blink = now % 3200 < 140 ? .12f : 1, dx = 0, dy = (float)Math.sin(t*2)*r*.025f;
    float ew = r*.19f, left = r*.46f, right = r*.46f, mw = r*.42f, mh = r*.09f;
    int mood = mode == 0 ? (int)(now/3500 % 7) : -1;
    if (mode == 1) { ew = r*.23f; left = right = r*.52f; mw = mh = r*(.15f + .03f*(float)Math.sin(t*6)); }
    else if (mode == 2) { dx = r*.14f*(float)Math.sin(t*3); dy = -r*.1f; left = right = r*.34f; mw = r*.24f; }
    else if (mode == 3) { mw = r*(.34f + .1f*(float)Math.sin(t*9)); mh = r*(.08f + .24f*Math.abs((float)Math.sin(t*13))); }
    else if (mood == 1) dx = -r*.14f;
    else if (mood == 3) dx = r*.14f;
    else if (mood == 4) { right = r*.08f; mw = r*.5f; } // kenyit
    else if (mood == 5) { ew = r*.25f; left = right = r*.3f; mw = mh = r*.17f; } // terkejut
    else if (mood == 6) { left = right = r*.1f; mw = r*.2f; dy = r*.06f; } // mengantuk
    float ex = r*.3f, ey = y - r*.14f + dy;
    if (mood == 2) { // senyum
      p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(r*.1f); p.setStrokeCap(Paint.Cap.ROUND);
      c.drawArc(x-ex-r*.16f, ey-r*.1f, x-ex+r*.16f, ey+r*.22f, 200, 140, false, p);
      c.drawArc(x+ex-r*.16f, ey-r*.1f, x+ex+r*.16f, ey+r*.22f, 200, 140, false, p);
      c.drawArc(x-r*.25f, y+r*.1f, x+r*.25f, y+r*.48f, 30, 120, false, p);
      p.setStyle(Paint.Style.FILL); return;
    }
    pill(c, x-ex+dx, ey, ew, left*blink); pill(c, x+ex+dx, ey, ew, right*blink);
    pill(c, x+dx/2, y + r*.42f + dy, mw, mh);
  }
  @Override protected void onDraw(Canvas c) {
    float x = getWidth()/2f, y = getHeight()/2f, r = Math.min(x, y)*0.96f;
    long now = SystemClock.uptimeMillis();
    float dt = last == 0 ? 0 : Math.min(now - last, 100)/1000f; last = now;
    float speed = mode == 2 ? 8 : mode == 1 ? 3.5f : mode == 3 ? 2.5f : 1;
    RectF box = new RectF(x-r, y-r, x+r, y+r);
    String f = getContext().getSharedPreferences("sora", 0).getString("face", "muka");
    if ("muka".equals(f)) Muka.draw(c, p, x, y, r, now);
    else if ("robot".equals(f)) face(c, x, y, r, now);
    else {
    p.setColor(Color.WHITE); c.drawCircle(x, y, r, p);
    Path mid = new Path(); mid.addCircle(x, y, r*IN[0], Path.Direction.CW);
    c.save(); c.clipPath(mid); c.drawBitmap(logo, null, box, p); c.restore();
    for (int i = 0; i < 3; i++) {
      angle[i] = (angle[i] + DEG[i]*speed*dt) % 360;
      Path ring = new Path(); ring.setFillType(Path.FillType.EVEN_ODD);
      ring.addCircle(x, y, r*OUT[i], Path.Direction.CW); ring.addCircle(x, y, r*IN[i], Path.Direction.CW);
      c.save(); c.clipPath(ring); c.rotate(angle[i], x, y); c.drawBitmap(logo, null, box, p); c.restore();
    }
    }
    if (floating) { // gelang status: biru diam, hijau dengar, ungu fikir, jingga cakap, merah pilot
      p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(r*0.07f); p.setStrokeCap(Paint.Cap.ROUND);
      p.setColor(mode == 1 ? 0xff12b76a : mode == 2 ? 0xff7a5af8 : mode == 3 ? 0xfff79009 : accent);
      float a = (now/8f) % 360; c.drawArc(box, a, 100, false, p); c.drawArc(box, a + 180, 100, false, p);
      p.setStyle(Paint.Style.FILL);
    }
    postInvalidateDelayed(16);
  }
}
