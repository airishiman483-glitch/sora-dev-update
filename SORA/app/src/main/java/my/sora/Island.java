package my.sora;
import android.animation.*;
import android.content.*;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.view.animation.OvershootInterpolator;
import android.webkit.*;
import android.widget.*;
import java.util.*;

// pulau dinamik di atas + tab web terapung
class Island {
  private final Context c; private final WindowManager wm; private final Handler h = new Handler(Looper.getMainLooper());
  private LinearLayout pill; private TextView teks; private final List<View> tabs = new ArrayList<>(); private final List<WebView> webs = new ArrayList<>();
  Island(Context c) { this.c = c; wm = c.getSystemService(WindowManager.class); }
  private int dp(int v) { return (int)(v * c.getResources().getDisplayMetrics().density); }
  private GradientDrawable box(int color, int radius) { GradientDrawable g = new GradientDrawable(); g.setColor(color); g.setCornerRadius(dp(radius)); g.setStroke(dp(1), 0xff33bfff); return g; }
  private WindowManager.LayoutParams lp(int w, int ht, int flags) { return new WindowManager.LayoutParams(w, ht, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, flags, PixelFormat.TRANSLUCENT); }
  private final Runnable hide = () -> { if (pill != null) pill.animate().scaleX(0.3f).scaleY(0.3f).alpha(0).setDuration(220).withEndAction(this::removePill); };
  private void removePill() { if (pill != null) { wm.removeView(pill); pill = null; } }

  void hidePill() { h.removeCallbacks(hide); removePill(); }
  void show(String text) {
    if (!android.provider.Settings.canDrawOverlays(c)) return;
    if (text.isEmpty()) { hidePill(); return; }
    h.removeCallbacks(hide);
    if (pill == null) {
      // saiz boleh dikecilkan: 50 hingga 100 peratus
      float k = c.getSharedPreferences("sora", 0).getInt("pill", 100) / 100f;
      pill = new LinearLayout(c); pill.setOrientation(1); pill.setPadding(dp((int)(16*k)), dp((int)(8*k)), dp((int)(16*k)), dp((int)(6*k))); pill.setBackground(box(0xff07101f, 26));
      teks = new TextView(c); teks.setTextColor(-1); teks.setTextSize(14*k); teks.setGravity(17); teks.setMaxWidth(dp((int)(300*k)));
      // ayat panjang boleh diskrol; bila disentuh, mesej tak terus hilang
      ScrollView sv = new ScrollView(c) { @Override protected void onMeasure(int w, int ht) { super.onMeasure(w, View.MeasureSpec.makeMeasureSpec(dp((int)(220*k)), View.MeasureSpec.AT_MOST)); } };
      sv.addView(teks); pill.addView(sv);
      sv.setOnTouchListener((v, e) -> { h.removeCallbacks(hide); if (e.getAction() == 1 || e.getAction() == 3) h.postDelayed(hide, 15000); return false; });
      LinearLayout row = new LinearLayout(c); row.setGravity(17); pill.addView(row);
      key(row, "Talk", 0, () -> { hidePill(); ((Bubble)c).balasMic(); }).setTextSize(15*k);
      key(row, "Message", 0, () -> { hidePill(); ((Bubble)c).openBar(); }).setTextSize(15*k);
      WindowManager.LayoutParams p = lp(-2, -2, 8); p.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL; p.y = dp(8);
      wm.addView(pill, p);
    }
    pill.animate().cancel(); teks.setText(text); ((ScrollView)teks.getParent()).scrollTo(0, 0);
    teks.setAlpha(0); teks.animate().alpha(1).setDuration(260);
    pill.setAlpha(1); pill.setScaleX(0.6f); pill.setScaleY(0.6f);
    pill.animate().scaleX(1).scaleY(1).setInterpolator(new OvershootInterpolator(2)).setDuration(380);
    h.postDelayed(hide, 10000 + text.length() * 80L);
  }
  private TextView key(LinearLayout bar, String s, float weight, Runnable r) {
    TextView t = new TextView(c); t.setText(s); t.setTextColor(-1); t.setTextSize(15); t.setPadding(dp(10), dp(10), dp(10), dp(10)); t.setSingleLine();
    t.setOnClickListener(v -> r.run()); bar.addView(t, new LinearLayout.LayoutParams(weight > 0 ? 0 : -2, -2, weight)); return t;
  }
  void multi(List<String> names) {
    while (closeLast());
    for (String n : names) tab(n);
  }
  void tab(String q) {
    if (!android.provider.Settings.canDrawOverlays(c)) return;
    if (tabs.size() >= 4) close(tabs.get(0));
    String url = q.equals("whatsapp") ? "https://web.whatsapp.com" : q.equals("youtube") ? "https://m.youtube.com" : q.startsWith("https://") || q.startsWith("http://") ? q : q.isEmpty() || q.equalsIgnoreCase("google") ? "https://www.google.com" : "https://www.google.com/search?q=" + Uri.encode(q);
    LinearLayout box = new LinearLayout(c); box.setOrientation(1); box.setBackground(box(0x8033aaff, 22)); box.setPadding(dp(6), dp(4), dp(6), dp(2));
    LinearLayout bar = new LinearLayout(c); box.addView(bar);
    WebView w = new WebView(c); w.getSettings().setJavaScriptEnabled(true); w.getSettings().setDomStorageEnabled(true); w.setWebViewClient(new WebViewClient()); if (q.equals("whatsapp")) { w.getSettings().setUserAgentString("Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0 Safari/537.36"); w.getSettings().setUseWideViewPort(true); w.getSettings().setLoadWithOverviewMode(true); w.getSettings().setBuiltInZoomControls(true); w.getSettings().setDisplayZoomControls(false); }
    w.loadUrl(url);
    box.addView(w, new LinearLayout.LayoutParams(-1, 0, 1));
    final int[] tall = {0}; final WindowManager.LayoutParams p = lp(dp(340), dp(320), 32); p.gravity = Gravity.TOP | Gravity.LEFT; p.width = Math.min(p.width, c.getResources().getDisplayMetrics().widthPixels); p.y = dp(40) + (tabs.size() % 2) * dp(330); p.x = (c.getResources().getDisplayMetrics().widthPixels - p.width) / 2 + (tabs.size() / 2) * dp(20);
    TextView title = key(bar, "⠿ Tab " + (tabs.size() + 1) + (q.isEmpty() ? "" : ": " + q), 1, () -> {});
    key(bar, "‹", 0, () -> { if (w.canGoBack()) w.goBack(); });
    key(bar, "—", 0, () -> { boolean small = w.getVisibility() == 0; if (small) tall[0] = p.height; w.setVisibility(small ? 8 : 0); p.height = small ? -2 : tall[0]; wm.updateViewLayout(box, p); });
    key(bar, "✕", 0, () -> close(box));
    LinearLayout grips = new LinearLayout(c); box.addView(grips, -1, -2);
    for (final boolean left : new boolean[]{true, false}) {
      TextView grip = new TextView(c); grip.setText(left ? "◣" : "◢"); grip.setTextColor(-1); grip.setTextSize(24); grip.setGravity(left ? Gravity.LEFT : Gravity.RIGHT);
      grips.addView(grip, new LinearLayout.LayoutParams(0, -2, 1));
      grip.setOnTouchListener(new View.OnTouchListener() {
        float x, y; int ox, ow, oh;
        public boolean onTouch(View v, MotionEvent e) {
          if (e.getAction() == 0) { x = e.getRawX(); y = e.getRawY(); ox = p.x; ow = p.width; oh = box.getHeight(); }
          else if (e.getAction() == 2 && w.getVisibility() == View.VISIBLE) {
            android.util.DisplayMetrics m = c.getResources().getDisplayMetrics();
            int dx = (int)(e.getRawX() - x);
            p.width = Math.max(dp(120), Math.min(m.widthPixels, ow + (left ? -dx : dx)));
            p.height = Math.max(dp(100), Math.min(m.heightPixels, oh + (int)(e.getRawY() - y)));
            if (left) p.x = ox + ow - p.width;
            wm.updateViewLayout(box, p);
          }
          return true;
        }
      });
    }
    title.setOnTouchListener(new View.OnTouchListener() {
      float sx, sy; int ox, oy;
      public boolean onTouch(View v, MotionEvent e) {
        if (e.getAction() == 0) { sx = e.getRawX(); sy = e.getRawY(); ox = p.x; oy = p.y; }
        else if (e.getAction() == 2) { p.x = ox + (int)(e.getRawX() - sx); p.y = oy + (int)(e.getRawY() - sy); wm.updateViewLayout(box, p); }
        return true;
      }
    });
    box.setScaleX(0.5f); box.setScaleY(0.5f); box.setAlpha(0);
    wm.addView(box, p); tabs.add(box); webs.add(w);
    box.animate().scaleX(1).scaleY(1).alpha(1).setInterpolator(new OvershootInterpolator()).setDuration(400);
  }
  // tab disedut ke bahagian bawah tengah skrin
  private void close(View v) {
    int i = tabs.indexOf(v); if (i < 0) return;
    final WebView w = webs.remove(i); tabs.remove(i);
    final WindowManager.LayoutParams p = (WindowManager.LayoutParams) v.getLayoutParams();
    final int x = p.x, y = p.y;
    android.util.DisplayMetrics m = c.getResources().getDisplayMetrics();
    final int tx = (m.widthPixels - v.getWidth()) / 2, ty = m.heightPixels - v.getHeight() / 2;
    android.animation.ValueAnimator a = android.animation.ValueAnimator.ofFloat(0, 1);
    a.addUpdateListener(n -> {
      float f = (float) n.getAnimatedValue();
      v.setScaleX(1 - 0.96f * f); v.setScaleY(1 - 0.96f * f); v.setAlpha(1 - f * f);
      p.x = x + (int)((tx - x) * f); p.y = y + (int)((ty - y) * f);
      if (v.isAttachedToWindow()) wm.updateViewLayout(v, p);
    });
    a.addListener(new android.animation.AnimatorListenerAdapter() {
      @Override public void onAnimationEnd(android.animation.Animator n) { if (v.isAttachedToWindow()) wm.removeView(v); w.destroy(); }
    });
    a.setInterpolator(new android.view.animation.AccelerateInterpolator()); a.setDuration(380); a.start();
  }
  boolean closeLast() { if (tabs.isEmpty()) return false; close(tabs.get(tabs.size() - 1)); return true; }
  void scroll(boolean down) { if (!webs.isEmpty()) { WebView w = webs.get(webs.size() - 1); w.scrollBy(0, down ? dp(300) : -dp(300)); } }
  void destroy() { while (closeLast()); h.removeCallbacks(hide); removePill(); }
}
