package my.sora;
import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.widget.*;
import android.graphics.drawable.GradientDrawable;
import android.view.inputmethod.InputMethodManager;
import java.util.*;

public class Main extends Activity {
  TextView out; SharedPreferences pref; Suara suara;
  final Handler h = new Handler(Looper.getMainLooper());
  final Runnable tick = new Runnable() { public void run() { if (!Bubble.text.isEmpty() && !out.getText().toString().equals(Bubble.text)) { out.setText(Bubble.text); ((ScrollView)out.getParent()).scrollTo(0, 0); muncul(out); } h.postDelayed(this, 300); } };
  // masuk dengan lembut: pudar dan naik
  void muncul(android.view.View v) { v.animate().cancel(); v.setAlpha(0); v.setTranslationY(dp(14)); v.animate().alpha(1).translationY(0).setDuration(260); }

  static int TEKS = 0xff0b1f36, PUDAR = 0xff546b85, GARIS = 0xffcfe0f2, LEMBUT = 0xfff5f9fe, KAD = -1;
  static boolean gelap, lapuk;
  static void tema(SharedPreferences p) {
    gelap = p.getString("theme", "light").equals("dark"); BIRU = p.getInt("color", 0xff0877d1);
    TEKS = gelap ? 0xffe8eefc : 0xff0b1f36; PUDAR = gelap ? 0xff93a4c3 : 0xff546b85; GARIS = gelap ? 0x33ffffff : 0xffcfe0f2;
    LEMBUT = gelap ? 0xff141c2f : 0xfff0f5fd; KAD = gelap ? 0xff1b2540 : 0xffffffff;
  }
  // latar: gradien dengan dua cahaya lembut
  static android.graphics.drawable.Drawable latar(Context c) {
    float d = c.getResources().getDisplayMetrics().density;
    GradientDrawable base = new GradientDrawable(GradientDrawable.Orientation.TL_BR, gelap ? new int[]{0xff070b16, 0xff111a30} : new int[]{0xfffbfdff, 0xffe6eeff});
    return new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[]{base, glow(BIRU, .9f, .1f, 280 * d), glow(0xff8b5cf6, .05f, .85f, 260 * d)});
  }
  private static GradientDrawable glow(int color, float x, float y, float r) {
    GradientDrawable g = new GradientDrawable(); g.setGradientType(GradientDrawable.RADIAL_GRADIENT); g.setGradientRadius(r); g.setGradientCenter(x, y);
    g.setColors(new int[]{(color & 0x00ffffff) | 0x55000000, color & 0x00ffffff}); return g;
  }
  static int BIRU = 0xff0877d1; // warna tema
  LinearLayout root, left, right, row; TextView kb, batal; Dialog dlg;
  EditText in; private static Main shownNow;
  Dengar dengar; TextView mic, live;
  static void refresh() { if (shownNow != null) shownNow.recreate(); }
  static boolean visible() { return shownNow != null; }
  static void back() { if (shownNow != null) shownNow.moveTaskToBack(true); }
  int dp(int v) { return (int)(v * getResources().getDisplayMetrics().density); }
  GradientDrawable box(int color, int line) {
    GradientDrawable g = new GradientDrawable(); g.setColor(color); g.setCornerRadius(dp(22)); g.setStroke(dp(1), line); return g;
  }
  TextView label(String s, int size, int color) { TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color); t.setGravity(17); return t; }
  LinearLayout.LayoutParams lp(int w, int hh, float weight, int top) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, hh, weight); p.topMargin = dp(top); return p; }
  TextView chip(String s, int fill, int line, int color, Runnable r) {
    TextView t = label(s, 14, color); t.setBackground(box(fill, line)); t.setPadding(dp(14), dp(10), dp(14), dp(10)); t.setOnClickListener(v -> { v.setScaleX(0.85f); v.setScaleY(0.85f); v.animate().scaleX(1).scaleY(1).setInterpolator(new android.view.animation.OvershootInterpolator(3)).setDuration(300); r.run(); }); return t;
  }

  @Override public void onCreate(Bundle b) {
    pref = getSharedPreferences("sora", 0); tema(pref);
    setTheme(gelap ? android.R.style.Theme_Material_NoActionBar : android.R.style.Theme_Material_Light_NoActionBar);
    super.onCreate(b);
    suara = new Suara(this, () -> {}, () -> {});
    getWindow().setStatusBarColor(KAD); getWindow().setNavigationBarColor(KAD);
    getWindow().getDecorView().setSystemUiVisibility(gelap ? 0 : 0x2000 | 0x10);
    root = new LinearLayout(this); root.setPadding(dp(20), dp(8), dp(20), dp(8));
    root.setBackground(latar(this));
    left = new LinearLayout(this); right = new LinearLayout(this); left.setOrientation(1); right.setOrientation(1); right.setGravity(80);
    root.addView(left); root.addView(right); orient();
    LinearLayout top = new LinearLayout(this); top.setGravity(16);
    TextView menu = chip("☰", KAD, GARIS, BIRU, this::settings); menu.setTextSize(18); menu.setPadding(0, 0, 0, 0);
    top.addView(menu, new LinearLayout.LayoutParams(dp(40), dp(40)));
    TextView title = label("SORA", 24, TEKS); title.setLetterSpacing(0.12f); title.setTypeface(null, 3); title.setPadding(dp(10), 0, 0, 0);
    top.addView(title);
    top.addView(new android.view.View(this), new LinearLayout.LayoutParams(0, 1, 1));
    ImageView cal = new ImageView(this); cal.setImageResource(R.drawable.ic_jadual); cal.setColorFilter(BIRU); cal.setScaleType(ImageView.ScaleType.CENTER);
    cal.setBackground(box(KAD, GARIS)); cal.setContentDescription("Timetable"); cal.setFocusable(true); cal.setOnClickListener(v -> startActivity(new Intent(this, Jadual.class)));
    top.addView(cal, new LinearLayout.LayoutParams(dp(40), dp(40)));
    TextView mode = chip(gelap ? "☀" : "☾", KAD, GARIS, BIRU, () -> { pref.edit().putString("theme", gelap ? "light" : "dark").apply(); recreate(); });
    mode.setPadding(0, 0, 0, 0); LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(dp(40), dp(40)); mp.leftMargin = mp.rightMargin = dp(6); top.addView(mode, mp);
    top.addView(chip("Memory", KAD, GARIS, BIRU, () -> startActivity(new Intent(this, Graph.class))));
    left.addView(top);
    Orb orb = new Orb(this); left.addView(orb, lp(-1, 0, 1, 4));
    out = label("", 16, TEKS); out.setMinLines(2);
    ScrollView outScroll = new ScrollView(this); outScroll.setFillViewport(true); outScroll.addView(out); right.addView(outScroll, lp(-1, 0, 1, 0));
    live = label("", 18, BIRU); live.setVisibility(8); live.setMaxLines(3); live.setMovementMethod(new android.text.method.ScrollingMovementMethod()); right.addView(live, lp(-1, -2, 0, 4));
    row = new LinearLayout(this); row.setGravity(16); row.setVisibility(8);
    in = new EditText(this); in.setHint("Say anything..."); in.setTextColor(TEKS); in.setHintTextColor(PUDAR); in.setSingleLine();
    in.setImeOptions(0x10000000); // jangan penuhkan skrin masa landskap
    in.setBackground(box(LEMBUT, GARIS)); in.setPadding(dp(18), 0, dp(18), 0);
    row.addView(in, new LinearLayout.LayoutParams(0, dp(50), 1));
    TextView go = chip("➤", BIRU, BIRU, -1, () -> { String s = in.getText().toString().trim(); if (!s.isEmpty()) { in.setText(""); send("q", s); } });
    go.setPadding(0, 0, 0, 0);
    LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(dp(50), dp(50)); gp.leftMargin = dp(10); row.addView(go, gp);
    right.addView(row, lp(-1, -2, 0, 8));
    mic = chip("Mic", BIRU, BIRU, -1, this::micTap); mic.setElevation(dp(4)); right.addView(mic, lp(-1, -2, 0, 8));
    batal = chip("Cancel", KAD, GARIS, 0xffe53935, () -> { if (dengar != null) dengar.cancel(); micIdle(); live.setVisibility(8); });
    batal.setVisibility(8); right.addView(batal, lp(-1, -2, 0, 8));
    kb = chip("Keyboard", KAD, BIRU, BIRU, () -> keyboard(row.getVisibility() != 0)); right.addView(kb, lp(-1, -2, 0, 10));
    setContentView(root);
    Fokus.pasang(getWindow()); mic.requestFocus();
    left.setLayoutTransition(new android.animation.LayoutTransition()); right.setLayoutTransition(new android.animation.LayoutTransition());
    for (int i = 0; i < root.getChildCount(); i++) {
      android.view.View v = root.getChildAt(i); v.setAlpha(0); v.setTranslationY(dp(30));
      v.animate().alpha(1).translationY(0).setStartDelay(i * 70L).setInterpolator(new android.view.animation.OvershootInterpolator()).setDuration(450);
    }
    if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
    if (pref.getString("key", "").isEmpty()) settings();
    if (!pref.getString("html", "").isEmpty()) custom(pref.getString("html", ""));
    textMode(getIntent());
    Tegur.schedule(this); // pasang semula lepas app dikemas kini atau ditutup paksa
  }
  @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); textMode(i); }
  void textMode(Intent i) { if (i.getBooleanExtra("text", false)) keyboard(true); }
  // buka atau sorok kotak taip dan keyboard
  void keyboard(boolean on) {
    InputMethodManager m = (InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);
    row.setVisibility(on ? 0 : 8); kb.setText(on ? "Close keyboard" : "Keyboard");
    if (on) { in.requestFocus(); h.postDelayed(() -> { if (row.getVisibility() == 0) m.showSoftInput(in, 1); }, 350); }
    else { m.hideSoftInputFromWindow(in.getWindowToken(), 0); in.clearFocus(); }
  }
  // menegak: atas bawah. melintang: kiri kanan
  void orient() {
    boolean tall = getResources().getConfiguration().orientation == 1;
    root.setOrientation(tall ? 1 : 0);
    left.setLayoutParams(new LinearLayout.LayoutParams(tall ? -1 : 0, tall ? 0 : -1, 1));
    right.setLayoutParams(new LinearLayout.LayoutParams(tall ? -1 : 0, tall ? 0 : -1, 1));
    right.setPadding(tall ? 0 : dp(16), 0, 0, 0);
  }
  @Override public void onConfigurationChanged(android.content.res.Configuration c) { super.onConfigurationChanged(c); orient(); }
  @Override protected void onResume() { super.onResume(); if (lapuk) { lapuk = false; recreate(); } Jadual.ingat(this); shownNow = this; if (Bubble.self != null) Bubble.self.appChanged(); send(null, null); h.post(tick); }
  // tekan sekali: rakam. tekan lagi: tutup dan hantar ke AI
  void micTap() {
    if (dengar != null) { mic.setText("..."); mic.setEnabled(false); dengar.stop(); return; }
    if (checkSelfPermission("android.permission.RECORD_AUDIO") != 0) { requestPermissions(new String[]{"android.permission.RECORD_AUDIO"}, 2); return; }
    if (Bubble.self != null) { MicBar.close(Bubble.self); Bubble.self.hush(); }
    suara.stop();
    Dengar d = new Dengar(pref, new Dengar.Out() {
      public void text(String s) { live.setText(s); }
      public void done(String s) { micIdle(); if (s.isEmpty()) { live.setText("I didn't hear anything"); return; } live.setText(s); send("q", s); h.postDelayed(() -> { if (dengar == null) live.setVisibility(8); }, 5000); }
      public void error(String s) { micIdle(); live.setVisibility(0); live.setText(s); }
    });
    live.setText("Listening..."); live.setVisibility(0);
    if (d.start()) { dengar = d; mic.setText("Stop and send"); batal.setVisibility(0); }
  }
  void micIdle() { dengar = null; mic.setText("Mic"); mic.setEnabled(true); batal.setVisibility(8); }
  @Override protected void onPause() { if (dengar != null) { dengar.cancel(); micIdle(); live.setVisibility(8); } shownNow = null; if (Bubble.self != null) Bubble.self.appChanged(); h.removeCallbacks(tick); super.onPause(); }
  @Override public void onRequestPermissionsResult(int c, String[] p, int[] g) { send(null, null); }

  @Override protected void onDestroy() { suara.shutdown(); super.onDestroy(); }

  void send(String key, String val) {
    Intent i = new Intent(this, Bubble.class);
    if ("q".equals(key)) i.putExtra("q", val);
    startForegroundService(i);
  }

  EditText area(LinearLayout l, String hint, String value) {
    TextView t = label(hint, 13, PUDAR); t.setGravity(3); l.addView(t, lp(-1, -2, 0, 14));
    EditText e = new EditText(this); e.setTextColor(TEKS); e.setGravity(48); e.setMinLines(6); e.setMaxLines(12); e.setText(value); l.addView(e); return e;
  }
  void addSkill(String s) {
    s = s.trim(); if (s.isEmpty()) return;
    String all = pref.getString("skills", "") + "\n## " + s.substring(0, Math.min(4000, s.length())) + "\n";
    if (all.length() > 12000) { toast("Plugin storage is full"); return; }
    pref.edit().putString("skills", all).apply(); toast("Plugin added");
  }
  @Override protected void onActivityResult(int req, int res, Intent data) {
    if (req != 7 || res != RESULT_OK || data == null) return;
    try (java.io.InputStream in = getContentResolver().openInputStream(data.getData())) {
      Scanner s = new Scanner(in, "UTF-8").useDelimiter("\\A"); addSkill(s.hasNext() ? s.next() : "");
    } catch (Exception e) { toast("Could not read the file"); }
  }
  // skrin utama versi HTML pengguna (tiada akses internet)
  void custom(String html) {
    android.webkit.WebView w = new android.webkit.WebView(this);
    w.getSettings().setJavaScriptEnabled(true); w.getSettings().setBlockNetworkLoads(true);
    w.setWebViewClient(new android.webkit.WebViewClient() { public boolean shouldOverrideUrlLoading(android.webkit.WebView v, android.webkit.WebResourceRequest r) { return true; } });
    w.addJavascriptInterface(new Object() { @android.webkit.JavascriptInterface public void send(String q) { if (q != null && q.toLowerCase().matches("(open|buka|search|cari) [\\w .-]{1,40}")) h.post(() -> Main.this.send("q", q)); } }, "sora");
    w.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null);
    LinearLayout l = new LinearLayout(this); l.setOrientation(1); l.setBackgroundColor(KAD);
    TextView m = chip("Settings", KAD, GARIS, BIRU, this::settings); l.addView(m, -2, -2);
    l.addView(chip("Timetable", KAD, GARIS, BIRU, () -> startActivity(new Intent(this, Jadual.class))), -2, -2);
    l.addView(chip("Keyboard", KAD, GARIS, BIRU, () -> { if (Bubble.self != null) Bubble.self.openBar(); }), -2, -2);
    l.addView(w, new LinearLayout.LayoutParams(-1, 0, 1)); setContentView(l);
  }
  TextView button(LinearLayout l, String t, boolean main, Runnable r) {
    TextView x = chip(t, main ? BIRU : KAD, main ? BIRU : GARIS, main ? -1 : TEKS, r); l.addView(x, lp(-1, -2, 0, 12)); return x;
  }
  EditText field(LinearLayout l, String hint, String key) {
    TextView t = label(hint, 13, PUDAR); t.setGravity(3); l.addView(t, lp(-1, -2, 0, 14));
    EditText e = new EditText(this); e.setTextColor(TEKS); e.setSingleLine(); e.setText(pref.getString(key, "")); l.addView(e); return e;
  }
  void save(String key, EditText e) { pref.edit().putString(key, e.getText().toString().trim()).apply(); }
  void toast(String s) { Toast.makeText(this, s, 0).show(); }

  // tetapan: bar menegak di kiri, isi di kanan
  void settings() {
    Dialog d = new Dialog(this, gelap ? android.R.style.Theme_Material_NoActionBar : android.R.style.Theme_Material_Light_NoActionBar); dlg = d;
    LinearLayout all = new LinearLayout(this); all.setBackgroundColor(KAD);
    LinearLayout nav = new LinearLayout(this); nav.setOrientation(1); nav.setBackgroundColor(LEMBUT); nav.setPadding(0, dp(16), 0, dp(12));
    LinearLayout page = new LinearLayout(this); page.setOrientation(1); page.setPadding(dp(18), dp(20), dp(18), dp(20));
    ScrollView ps = new ScrollView(this); ps.addView(page);
    String[] names = {"Setup", "Apps", "Check-ins", "Widget", "Memory", "Voice", "About me", "Plugins", "Custom UI", "Look"};
    TextView[] tabs = new TextView[names.length];
    for (int i = 0; i < names.length; i++) {
      final int n = i;
      tabs[i] = label(names[i], 14, PUDAR); tabs[i].setGravity(19); tabs[i].setPadding(dp(14), 0, dp(6), 0);
      tabs[i].setOnClickListener(v -> show(n, names, tabs, page));
      nav.addView(tabs[i], lp(-1, dp(44), 0, 0));
    }
    nav.addView(new android.view.View(this), lp(-1, 0, 1, 0));
    TextView back = label("Back", 14, BIRU); back.setOnClickListener(v -> d.dismiss()); nav.addView(back, lp(-1, dp(52), 0, 0));
    ScrollView ns = new ScrollView(this); ns.setFillViewport(true); ns.addView(nav); // 10 tab tak muat masa landskap
    all.addView(ns, new LinearLayout.LayoutParams(dp(112), -1));
    all.addView(ps, new LinearLayout.LayoutParams(0, -1, 1));
    show(0, names, tabs, page);
    d.setContentView(all);
    d.getWindow().setSoftInputMode(16);
    d.getWindow().setStatusBarColor(KAD); d.getWindow().getDecorView().setSystemUiVisibility(gelap ? 0 : 0x2000);
    d.show();
    Fokus.pasang(d.getWindow()); tabs[0].requestFocus();
  }
  void backupField(LinearLayout box, String value) {
    EditText e = new EditText(this); e.setHint("Backup API key"); e.setTextColor(TEKS); e.setSingleLine(); e.setInputType(129); e.setText(value); box.addView(e);
  }
  // uji setiap key satu-satu: main model, dan voice model kalau key Groq
  void testKeys() {
    if (pref.getString("key", "").isEmpty()) { toast("Put an API key first"); return; }
    toast("Testing...");
    new Thread(() -> {
      StringBuilder r = new StringBuilder();
      List<String> keys = Api.keys(pref);
      for (int i = 0; i < keys.size(); i++) {
        r.append(i == 0 ? "Main key" : "Backup " + i).append('\n');
        Api.only.set(keys.get(i));
        try { Api.ask(pref, "Reply with JSON only: {\"say\":\"ok\"}", "test"); r.append("Main model: OK\n"); }
        catch (Exception e) { r.append("Main model: ").append(Api.friendly(e)).append('\n'); }
        if (pref.getString("key", "").startsWith("gsk_")) {
          try { new Dengar(pref, null).write(new byte[32000], keys.get(i)); r.append("Voice model: OK\n"); }
          catch (Exception e) { r.append("Voice model: ").append(Api.friendly(e)).append('\n'); }
        }
        r.append('\n');
      }
      Api.only.remove();
      h.post(() -> { if (!isFinishing()) new AlertDialog.Builder(this).setTitle("Test result").setMessage(r.toString().trim()).setPositiveButton("OK", null).show(); });
    }).start();
  }
  // senarai model: voice = hanya whisper, main = selain whisper
  void pick(EditText target, String key, boolean voice) {
    new Thread(() -> {
      try {
        List<String> l = Api.models(pref); l.removeIf(x -> x.contains("whisper") != voice);
        String[] a = l.toArray(new String[0]);
        h.post(() -> new AlertDialog.Builder(this).setItems(a, (x, i) -> { target.setText(a[i]); save(key, target); }).show());
      } catch (Exception e) { h.post(() -> toast(Api.friendly(e))); }
    }).start();
  }
  // simpan rupa baharu, kemas kini widget dan lukis semula skrin
  void look() { if (Bubble.self != null) Bubble.self.style(); if (dlg != null) dlg.dismiss(); recreate(); }
  void show(int n, String[] names, TextView[] tabs, LinearLayout l) {
    for (int i = 0; i < tabs.length; i++) { tabs[i].setBackgroundColor(i == n ? KAD : LEMBUT); tabs[i].setTextColor(i == n ? BIRU : PUDAR); tabs[i].setTypeface(null, i == n ? 1 : 0); }
    l.removeAllViews(); muncul(l);
    TextView head = label(names[n], 20, TEKS); head.setGravity(3); l.addView(head);
    if (n > 0) n++; // nombor bahagian di bawah bermula 2 selepas Setup
    if (n == 0) {
      EditText k = field(l, "API key (Gemini, OpenAI, Claude, Groq, OpenRouter)", "key"), u = field(l, "Other API URL (optional)", "url");
      k.setInputType(129);
      EditText m = field(l, "Main model (answers)", "model");
      button(l, "Choose main model", false, () -> { save("key", k); save("url", u); pick(m, "model", false); });
      EditText vm = field(l, "Voice model (listens, Groq only). Empty = whisper-large-v3-turbo", "vmodel");
      button(l, "Choose voice model", false, () -> { save("key", k); save("url", u); pick(vm, "vmodel", true); });
      LinearLayout bk = new LinearLayout(this); bk.setOrientation(1); l.addView(bk);
      for (String x : pref.getString("backup", "").split("\n")) if (!x.isEmpty()) backupField(bk, x);
      button(l, "+ Add backup API key (same provider)", false, () -> backupField(bk, ""));
      Runnable store = () -> {
        save("key", k); save("url", u); save("model", m);
        if (vm.getText().toString().trim().isEmpty()) pref.edit().remove("vmodel").apply(); else save("vmodel", vm);
        String all = "";
        for (int i = 0; i < bk.getChildCount(); i++) { String x = ((EditText)bk.getChildAt(i)).getText().toString().trim(); if (!x.isEmpty()) all += x + "\n"; }
        pref.edit().putString("backup", all).apply();
      };
      button(l, "Test API key", false, () -> { store.run(); testKeys(); });
      button(l, "Save", true, () -> { store.run(); toast("Saved"); });
    } else if (n == 2) {
      EditText al = field(l, "App nicknames, e.g. wa=WhatsApp (one per line)", "alias");
      al.setSingleLine(false); al.setText(pref.getString("alias", ""));
      button(l, "Save", true, () -> { save("alias", al); toast("Saved"); });
    } else if (n == 3) {
      EditText ci = field(l, "Times SORA checks in, e.g. 08:00,13:00,21:00", "checkin");
      button(l, "Test check-in now", false, () -> Tegur.ask(this));
      button(l, "Save", true, () -> {
        save("checkin", ci); String ok = Tegur.schedule(this);
        toast(ok.isEmpty() ? (ci.getText().toString().trim().isEmpty() ? "Check-ins off" : "Time not understood. Example: 08:00,13:00") : "Check-ins set: " + ok);
        if (!getSystemService(NotificationManager.class).areNotificationsEnabled()) startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName()));
      });
    } else if (n == 4) {
      for (String m : new String[]{"hype", "jarvis", "control"}) button(l, "Mode " + m.toUpperCase(), Api.mode(pref).equals(m), () -> { pref.edit().putString("mode", m).apply(); show(3, names, tabs, l); });
      button(l, "Turn on floating widget", true, () -> {
        if (!Settings.canDrawOverlays(this)) startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
        else send(null, null);
      });
      button(l, "Close SORA", false, () -> stopService(new Intent(this, Bubble.class)));
    } else if (n == 7) {
      EditText e = area(l, "Who are you? Your habits, likes and how SORA should treat you", pref.getString("notes", ""));
      button(l, "Save", true, () -> { save("notes", e); toast("Saved"); });
      Api.loadRules(this);
      EditText r = area(l, "Sora's rules (read with every message)", pref.getString("rules", Api.rules));
      button(l, "Save rules", true, () -> { save("rules", r); toast("Saved"); });
      button(l, "Use default rules", false, () -> { pref.edit().remove("rules").apply(); r.setText(Api.rules); });
    } else if (n == 8) {
      TextView t = label(pref.getString("skills", "").isEmpty() ? "No skills yet. Only add files you trust." : pref.getString("skills", ""), 13, TEKS); t.setGravity(3); t.setMaxLines(12); l.addView(t);
      button(l, "Import .txt skill", true, () -> startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("text/plain"), 7));
      EditText e = area(l, "Or create one: name, then instructions", "");
      button(l, "Create plugin", false, () -> { addSkill(e.getText().toString()); e.setText(""); });
      button(l, "Remove all plugins", false, () -> { pref.edit().remove("skills").apply(); toast("Removed"); });
    } else if (n == 9) {
      EditText e = area(l, "Your HTML for the home screen. Use sora.send('open youtube') in buttons", pref.getString("html", ""));
      button(l, "Apply", true, () -> { save("html", e); recreate(); });
      button(l, "Reset to default", false, () -> { pref.edit().remove("html").apply(); recreate(); });
    } else if (n == 10) {
      TextView t = label("Theme colour", 13, PUDAR); t.setGravity(3); l.addView(t, lp(-1, -2, 0, 14));
      LinearLayout dots = new LinearLayout(this);
      for (int c : new int[]{0xff0877d1, 0xff12b76a, 0xff7a5af8, 0xfff79009, 0xffe53935, 0xff111827}) {
        android.view.View dot = new android.view.View(this); GradientDrawable g = new GradientDrawable(); g.setShape(1); g.setColor(c); dot.setBackground(g);
        dot.setOnClickListener(v -> { pref.edit().putInt("color", c).apply(); look(); });
        LinearLayout.LayoutParams q = new LinearLayout.LayoutParams(dp(34), dp(34)); q.rightMargin = dp(10); dots.addView(dot, q);
      }
      l.addView(dots, lp(-1, -2, 0, 10));
      String face = pref.getString("face", "muka");
      button(l, "SORA face: Face", face.equals("muka"), () -> { pref.edit().putString("face", "muka").apply(); look(); });
      button(l, "SORA face: Orb", face.equals("orb"), () -> { pref.edit().putString("face", "orb").apply(); look(); });
      button(l, "SORA face: Robot", face.equals("robot"), () -> { pref.edit().putString("face", "robot").apply(); look(); });
    } else if (n == 6) {
      button(l, "Choose voice", false, () -> {
        String[] a = suara.voices().toArray(new String[0]);
        if (a.length == 0) { toast("No voice for this language. Install it in Text-to-speech settings."); return; }
        new AlertDialog.Builder(this).setTitle("Try each and pick a male voice").setItems(a, (x, i) -> {
          pref.edit().putString("voice", a[i]).apply(); suara.say("Hi, I'm Sora. Let's chat.");
        }).show();
      });
      EditText lang = field(l, "Listening language (ms-MY, en-US...). Empty = auto detect", "lang");
      button(l, "Save language", false, () -> { save("lang", lang); toast("Saved"); });
      button(l, "Test voice", true, () -> suara.say("All good. How are you?"));
      button(l, "Robot effect: on / off", false, () -> {
        boolean on = !pref.getBoolean("robot", false); pref.edit().putBoolean("robot", on).apply(); toast(on ? "Robot effect on" : "Robot effect off");
      });
    } else {
      button(l, "View memory graph", true, () -> startActivity(new Intent(this, Graph.class)));
      button(l, "Export all data (JSON)", false, () -> startActivity(new Intent(this, Sandar.class).putExtra("export", true)));
      button(l, "Import data (JSON)", false, () -> { if (dlg != null) dlg.dismiss(); startActivity(new Intent(this, Sandar.class)); });
      button(l, "Erase SORA memory", false, () -> { pref.edit().remove("facts").remove("history").remove("lessons").remove("log").remove("seen").remove("turns").apply(); toast("Memory erased"); });
    }
  }
}
