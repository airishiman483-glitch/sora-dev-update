package my.sora;
import android.graphics.*;

// 20 muka ikut gambar rujukan. AI pilih nama muka. Koordinat ikut piksel gambar, r = 150
class Muka {
  static final String NAMES = "neutral,senyum,gembira,terkejut,teruja,sedih,nangis,tenang,geram,marah,malu,sayang,cool,pening,tidur,terperanjat,risau,kenyit,idea,comel";
  // hanya AI yang tukar muka; muka kekal sampai AI pilih yang lain
  static volatile String name = "neutral", lama = "neutral"; static volatile long sejak = 0;
  static void set(String s) { if (!s.equals(name) && ("," + NAMES + ",").contains("," + s + ",")) { lama = name; name = s; sejak = System.currentTimeMillis(); } }
  private static final int GELAP = 0xff0a1530, PINK = 0xfff45aa0, BIRU = 0xff1f6fe0, AIR = 0xff7cbcfb, MERAH = 0xffe02b3c;
  private static Canvas c; private static Paint p;
  private static void fill(int col) { p.setStyle(Paint.Style.FILL); p.setColor(col); }
  private static void pen(int col, float w) { p.setStyle(Paint.Style.STROKE); p.setColor(col); p.setStrokeWidth(w); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND); }
  private static void line(int col, float w, float... v) { pen(col, w); Path q = new Path(); q.moveTo(v[0], v[1]); for (int i = 2; i + 1 < v.length; i += 2) q.lineTo(v[i], v[i+1]); c.drawPath(q, p); }
  private static void curve(float x1, float y1, float cx, float cy, float x2, float y2) { pen(GELAP, 21); Path q = new Path(); q.moveTo(x1, y1); q.quadTo(cx, cy, x2, y2); c.drawPath(q, p); }
  private static void rect(int col, float x, float y, float w, float h, float k) { fill(col); c.drawRoundRect(x-w/2, y-h/2, x+w/2, y+h/2, k, k, p); }
  private static void eyes(float h) { rect(GELAP, -69, -32, 38, h, 19); rect(GELAP, 69, -32, 38, h, 19); }
  private static void open(float top, float w, float bottom) { fill(GELAP); Path q = new Path(); q.moveTo(-w, top); q.lineTo(w, top); q.cubicTo(w, bottom, -w, bottom, -w, top); c.drawPath(q, p); }
  private static void wave() { pen(GELAP, 17); Path q = new Path(); q.moveTo(-36, 52); q.quadTo(-22, 26, -4, 46); q.quadTo(14, 66, 36, 40); c.drawPath(q, p); }
  private static void heart(float x, float y) { fill(PINK); Path q = new Path(); q.moveTo(x, y+36); q.cubicTo(x-60, y-6, x-32, y-52, x, y-20); q.cubicTo(x+32, y-52, x+60, y-6, x, y+36); c.drawPath(q, p); }
  private static void word(String s, float x, float y, float size) { fill(BIRU); p.setTextSize(size); p.setFakeBoldText(true); c.drawText(s, x, y, p); p.setFakeBoldText(false); }

  static void draw(Canvas cv, Paint paint, float cx, float cy, float r, long now) {
    c = cv; p = paint;
    fill(Color.WHITE); c.drawCircle(cx, cy, r, p);
    // peralihan 360ms: muka lama mengecil, muka baru melantun keluar
    float t = Math.min(1, (System.currentTimeMillis() - sejak)/360f), v = t*2 - 2;
    String f = t < .5f ? lama : name;
    float pop = t >= 1 ? 1 : t < .5f ? Math.max(.05f, 1 - t*2) : Math.max(.05f, v*v*(2.7f*v + 1.7f) + 1);
    float blink = now % 3200 < 140 ? 14 : 92;
    c.save(); c.translate(cx, cy + (float)Math.sin(now/500.0)*r*.025f); c.scale(r/160, r/160); c.scale(1, pop);
    // mata dan hiasan
    switch (f) {
      case "gembira": line(GELAP, 27, -91,-22, -60,-58, -28,-22); line(GELAP, 27, 28,-22, 60,-58, 91,-22); break;
      case "geram": line(GELAP, 23, -82,-62, -34,-34, -82,-6); line(GELAP, 23, 82,-62, 34,-34, 82,-6);
        for (int i = -1; i <= 1; i += 2) for (int j = -1; j <= 1; j += 2) line(MERAH, 11, 100+i*24,-70+j*8, 100+i*8,-70+j*8, 100+i*8,-70+j*24); break;
      case "marah": rect(GELAP, -69, -22, 36, 74, 18); rect(GELAP, 69, -22, 36, 74, 18); line(GELAP, 21, -90,-74, -48,-50); line(GELAP, 21, 90,-74, 48,-50); break;
      case "sayang": heart(-58, -34); heart(58, -34); break;
      case "cool": rect(GELAP, 0, -54, 216, 22, 9); fill(GELAP); c.drawRoundRect(-102,-60, -14,18, 40,40, p); c.drawRoundRect(14,-60, 102,18, 40,40, p); break;
      case "pening": for (int i = -58; i <= 58; i += 116) { pen(GELAP, 16); c.drawCircle(i, -28, 29, p); pen(GELAP, 9); c.drawCircle(i, -28, 9, p); } word("?", 92, -66, 76); break;
      case "tidur": line(GELAP, 21, -82,-22, -40,-22); line(GELAP, 21, 40,-22, 82,-22); word("z", 78, -52, 56); word("Z", 108, -74, 70); break;
      case "kenyit": rect(GELAP, -69, -32, 38, blink, 19); line(GELAP, 23, 86,-70, 34,-34, 86,0); break;
      case "nangis": rect(AIR, -69, 24, 34, 100, 12); rect(AIR, 69, 24, 34, 100, 12); eyes(92); break;
      default: eyes(blink);
    }
    switch (f) {
      case "teruja": line(BIRU, 18, 108,-86, 120,-108); line(BIRU, 18, 124,-66, 150,-76); break;
      case "malu": for (int i = 0; i < 3; i++) { line(PINK, 12, -122+i*20,56, -108+i*20,34); line(PINK, 12, 68+i*20,56, 82+i*20,34); } break;
      case "comel": for (int i = 0; i < 2; i++) { line(PINK, 14, -116+i*24,52, -98+i*24,30); line(PINK, 14, 78+i*24,52, 96+i*24,30); } break;
      case "terperanjat": for (int i = 0; i < 3; i++) line(BIRU, 11, 108+i*20,-86, 108+i*20,-42); break;
      case "risau": fill(AIR); c.drawCircle(120, -40, 18, p); Path d = new Path(); d.moveTo(104,-49); d.lineTo(120,-84); d.lineTo(136,-49); c.drawPath(d, p); break;
      case "idea": fill(0xfffbc531); Path s = new Path(); s.moveTo(116,-112); s.quadTo(120,-88, 142,-82); s.quadTo(120,-76, 116,-52); s.quadTo(112,-76, 90,-82); s.quadTo(112,-88, 116,-112); c.drawPath(s, p); break;
    }
    // mulut: masa bercakap, buka tutup
    if (Orb.mode == 3) { float o = (float)Math.abs(Math.sin(now/110.0) * Math.sin(now/290.0 + 1)); fill(GELAP); c.drawOval(-30, 40 - 6 - 30*o, 30, 40 + 6 + 30*o, p); }
    else switch (f) {
      case "senyum": case "kenyit": curve(-32,26, 0,76, 32,26); break;
      case "gembira": open(14, 39, 90); break;
      case "terkejut": pen(GELAP, 20); c.drawOval(-16,22, 16,68, p); break;
      case "teruja": pen(GELAP, 20); c.drawRoundRect(-17,18, 17,72, 8,8, p); break;
      case "sedih": curve(-44,64, 0,4, 44,64); break;
      case "nangis": curve(-26,60, 0,22, 26,60); break;
      case "geram": open(72, 42, -6); break;
      case "tidur": open(66, 30, 6); break;
      case "sayang": open(16, 32, 80); fill(PINK); c.drawCircle(0, 48, 18, p); break;
      case "pening": case "risau": wave(); break;
      case "terperanjat": line(GELAP, 18, -28,24, 28,24, 42,64, -42,64, -28,24); break;
      case "comel": curve(-34,34, -17,68, 0,36); curve(0,36, 17,68, 34,34); break;
      default: line(GELAP, 21, -26,40, 26,40);
    }
    c.restore(); fill(Color.WHITE);
  }
}
