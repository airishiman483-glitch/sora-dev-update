package my.sora;
import android.content.*;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;

// panel widget, tetapan, bar tepi (hide) dan command bar
class Widget {
  private final Bubble b; private final WindowManager wm; private final SharedPreferences p;
  private View panel, tab, bar; private TextView msg;
  Widget(Bubble b) { this.b = b; wm = b.getSystemService(WindowManager.class); p = b.getSharedPreferences("sora", 0); }
  private int dp(int v) { return (int)(v * b.getResources().getDisplayMetrics().density); }
  int color() { return p.getInt("color", 0xff0877d1); }
  private GradientDrawable box() { GradientDrawable g = new GradientDrawable(); g.setColor(-1); g.setCornerRadius(dp(20)); g.setStroke(dp(2), color()); return g; }
  private WindowManager.LayoutParams lp(int w, int h, int flags) { return new WindowManager.LayoutParams(w, h, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, flags, PixelFormat.TRANSLUCENT); }
  private void drop(View v) {
    if (v == null || !v.isAttachedToWindow()) return;
    v.animate().alpha(0).scaleX(0.7f).scaleY(0.7f).setDuration(160).withEndAction(() -> { if (v.isAttachedToWindow()) wm.removeViewImmediate(v); });
  }
  private void pop(View v, int fromY) {
    v.setAlpha(0); if (fromY == 0) { v.setScaleX(0.6f); v.setScaleY(0.6f); } else v.setTranslationY(fromY);
    v.animate().alpha(1).scaleX(1).scaleY(1).translationY(0).setInterpolator(new android.view.animation.OvershootInterpolator(1.6f)).setDuration(320);
  }
  private TextView item(LinearLayout l, String s, Runnable r) {
    TextView t = new TextView(b); t.setText(s); t.setTextSize(16); t.setTextColor(0xff0b1f36); t.setPadding(dp(16), dp(11), dp(16), dp(11));
    t.setOnClickListener(v -> r.run()); l.addView(t); return t;
  }
  private LinearLayout card(String title) {
    drop(panel);
    LinearLayout l = new LinearLayout(b); l.setOrientation(1); l.setBackground(box()); l.setPadding(dp(6), dp(8), dp(6), dp(8));
    if (title != null) item(l, title, () -> {}).setTextColor(color());
    wm.addView(l, lp(dp(260), -2, 8)); panel = l; pop(l, 0); return l;
  }
  private void slider(LinearLayout l, String name, int min, int max, int now, java.util.function.IntConsumer set) {
    item(l, name, () -> {});
    SeekBar s = new SeekBar(b); s.setMax(max - min); s.setProgress(now - min); l.addView(s, -1, -2);
    s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
      public void onProgressChanged(SeekBar x, int v, boolean u) { if (u) { set.accept(v + min); b.style(); } }
      public void onStartTrackingTouch(SeekBar x) {} public void onStopTrackingTouch(SeekBar x) {}
    });
  }
  void menu() {
    LinearLayout l = card(null);
    item(l, "Mic", () -> { close(); closeBar(); MicBar.open(b); }).setTextColor(color());
    item(l, "Screen view: " + (Mata.self != null && p.getBoolean("watch", false) ? "ON" : "OFF"), () -> { close(); b.status(Mata.toggle(b), 4000); });
    item(l, "SORA starts chats: " + (p.getBoolean("sapa", true) ? "ON" : "OFF"), () -> { p.edit().putBoolean("sapa", !p.getBoolean("sapa", true)).apply(); close(); });
    item(l, "SORA's brain", () -> { close(); b.startActivity(new android.content.Intent(b, Graph.class).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)); });
    String mod = Api.mode(p), next = mod.equals("hype") ? "jarvis" : mod.equals("jarvis") ? "control" : "hype";
    item(l, "Mode: " + mod.toUpperCase() + " (tap to change)", () -> { p.edit().putString("mode", next).apply(); menu(); });
    item(l, "Resize", this::resize);
    item(l, "Widget settings", this::settings);
    item(l, "Hide widget", this::hide);
    item(l, "Type a command", () -> { close(); bar(); });
    item(l, "Close panel", this::close);
  }
  void confirm(String title, Runnable yes) {
    LinearLayout l = card(title);
    item(l, "Yes", () -> { close(); yes.run(); });
    item(l, "No", () -> { close(); b.status("Cancelled", 3000); });
  }
  private void resize() {
    LinearLayout l = card("Resize");
    slider(l, "Widget size", 50, 160, p.getInt("size", 90), v -> p.edit().putInt("size", v).apply());
    item(l, "Done", this::close);
  }
  private void settings() {
    LinearLayout l = card("Widget settings");
    LinearLayout row = new LinearLayout(b); row.setGravity(17);
    for (int c : new int[]{0xff0877d1, 0xff12b76a, 0xff7a5af8, 0xfff79009, 0xffe53935, 0xff111827}) {
      View dot = new View(b); GradientDrawable g = new GradientDrawable(); g.setShape(1); g.setColor(c); dot.setBackground(g);
      dot.setOnClickListener(v -> { p.edit().putInt("color", c).apply(); b.style(); settings(); });
      LinearLayout.LayoutParams q = new LinearLayout.LayoutParams(dp(30), dp(30)); q.setMargins(dp(5), 0, dp(5), 0); row.addView(dot, q);
    }
    l.addView(row);
    slider(l, "Opacity", 30, 100, p.getInt("alpha", 100), v -> p.edit().putInt("alpha", v).apply());
    slider(l, "Top message size", 50, 100, p.getInt("pill", 100), v -> { p.edit().putInt("pill", v).apply(); b.status("", 0); b.status("Sample message from Sora", 4000); });
    item(l, "Done", this::close);
  }
  void close() { drop(panel); panel = null; }
  private void hide() {
    close(); closeBar(); b.showOrb(false); drop(tab);
    View t = new View(b); GradientDrawable g = new GradientDrawable(); g.setColor(color()); g.setCornerRadius(dp(6)); t.setBackground(g);
    WindowManager.LayoutParams q = lp(dp(14), dp(90), 8); q.gravity = Gravity.RIGHT | Gravity.CENTER_VERTICAL;
    t.setOnTouchListener(new View.OnTouchListener() {
      float x;
      public boolean onTouch(View v, MotionEvent e) {
        if (e.getAction() == 0) x = e.getRawX();
        else if (e.getAction() == 2 && x - e.getRawX() > dp(30)) unhide(); // tarik ke kiri
        return true;
      }
    });
    wm.addView(t, q); tab = t; pop(t, 0);
  }
  void unhide() { drop(tab); tab = null; b.showOrb(true); }
  boolean barOpen() { return bar != null; }
  void say(String s) { if (msg != null) { if (!msg.getText().toString().equals(s)) { msg.setAlpha(0); msg.animate().alpha(1).setDuration(260); } msg.setText(s); msg.setVisibility(s.isEmpty() ? 8 : 0); } }
  void closeBar() { drop(bar); bar = null; msg = null; }
  void bar() {
    closeBar();
    LinearLayout l = new LinearLayout(b); l.setOrientation(1); l.setBackground(box()); l.setPadding(dp(12), dp(4), dp(12), dp(12));
    TextView grip = new TextView(b); grip.setText("━━  drag to resize  ━━"); grip.setGravity(17); grip.setTextColor(color()); grip.setPadding(0, dp(8), 0, dp(8)); l.addView(grip, -1, -2);
    ScrollView sv = new ScrollView(b); msg = new TextView(b); msg.setTextSize(15); msg.setTextColor(0xff0b1f36); msg.setPadding(dp(8), dp(4), dp(8), dp(8)); sv.addView(msg); l.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
    LinearLayout row = new LinearLayout(b); row.setGravity(16);
    EditText in = new EditText(b); in.setHint("Type a command..."); in.setSingleLine(); in.setTextColor(0xff0b1f36); in.setHintTextColor(0xff546b85); in.setImeOptions(EditorInfo.IME_ACTION_SEND);
    row.addView(in, new LinearLayout.LayoutParams(0, -2, 1));
    Runnable send = () -> { String s = in.getText().toString().trim(); if (!s.isEmpty()) { in.setText(""); b.command(s); } };
    in.setOnEditorActionListener((v, a, e) -> { send.run(); return true; });
    item(row, "➤", send); item(row, "✕", this::closeBar); l.addView(row, -1, -2);
    WindowManager.LayoutParams q = lp(-1, p.getInt("barH", dp(190)), 32); q.gravity = Gravity.BOTTOM; q.softInputMode = 16;
    grip.setOnTouchListener(new View.OnTouchListener() {
      float y; int h;
      public boolean onTouch(View v, MotionEvent e) {
        if (e.getAction() == 0) { y = e.getRawY(); h = q.height; }
        else if (e.getAction() == 2) { q.height = Math.max(dp(140), Math.min(dp(520), h + (int)(y - e.getRawY()))); wm.updateViewLayout(l, q); }
        else if (e.getAction() == 1) p.edit().putInt("barH", q.height).apply();
        return true;
      }
    });
    wm.addView(l, q); bar = l; say(""); pop(l, q.height);
  }
  void destroy() { close(); closeBar(); drop(tab); }
}
