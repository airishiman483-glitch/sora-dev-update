package my.sora;
import android.accessibilityservice.AccessibilityService;
import android.app.KeyguardManager;
import android.graphics.Bitmap;
import android.os.*;
import android.util.Base64;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

// mata SORA: ambil gambar skrin bila dibenarkan. App bank dan skrin password dilangkau
public class Mata extends AccessibilityService {
  static Mata self;
  private final Handler h = new Handler(Looper.getMainLooper());
  private final Runnable loop = new Runnable() { public void run() {
    if (boleh()) shoot(null);
    h.postDelayed(this, 90000);
  } };
  private int lastHash = 0; private long lastShot = 0; private CharSequence lastApp = "";
  private final Runnable tukar = () -> { if (boleh() && System.currentTimeMillis() - lastShot > 60000) shoot(null); };
  private boolean boleh() { return !Api.mode(getSharedPreferences("sora", 0)).equals("control") && getSharedPreferences("sora", 0).getBoolean("watch", false) && !Main.visible() && Bubble.self != null && !Bubble.self.busy(); }
  // hidup atau mati; kalau kebenaran belum ada, buka Settings
  static String toggle(android.content.Context c) {
    android.content.SharedPreferences p = c.getSharedPreferences("sora", 0);
    boolean on = self == null || !p.getBoolean("watch", false);
    p.edit().putBoolean("watch", on).apply();
    if (on && self == null) c.startActivity(new android.content.Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK));
    return on ? "SORA screen view: on" : "SORA screen view: off";
  }
  @Override protected void onServiceConnected() { self = this; h.postDelayed(loop, 20000); }
  // tukar app: tunggu 8 saat, baru komen
  @Override public void onAccessibilityEvent(AccessibilityEvent e) {
    CharSequence app = e.getPackageName();
    if (app == null || app.toString().equals(getPackageName()) || app.toString().equals(lastApp.toString())) return;
    lastApp = app; h.removeCallbacks(tukar); h.postDelayed(tukar, 8000);
  }
  @Override public void onInterrupt() {}
  @Override public void onDestroy() { self = null; h.removeCallbacksAndMessages(null); super.onDestroy(); }
  boolean secret(AccessibilityNodeInfo n, int depth) {
    if (n == null || depth > 30) return false;
    if (n.isPassword()) return true;
    for (int i = 0; i < n.getChildCount(); i++) if (secret(n.getChild(i), depth + 1)) return true;
    return false;
  }
  // q = null: SORA mula bual sendiri
  void shoot(final String q) {
    if (Build.VERSION.SDK_INT < 30 || Bubble.self == null) return;
    if (!getSystemService(PowerManager.class).isInteractive() || getSystemService(KeyguardManager.class).isKeyguardLocked()) return;
    AccessibilityNodeInfo root = getRootInActiveWindow();
    if (root == null || String.valueOf(root.getPackageName()).matches("(?i).*(bank|maybank|cimb|rhb|wallet|tng|touchngo|boost|pay|authenticator|password|bitwarden|lastpass|keepass|otp).*") || secret(root, 0)) {
      if (q != null) Bubble.self.tegur("This screen looks sensitive, so I won't look at it");
      return;
    }
    takeScreenshot(0, getMainExecutor(), new TakeScreenshotCallback() {
      @Override public void onSuccess(ScreenshotResult r) {
        Bitmap hw = Bitmap.wrapHardwareBuffer(r.getHardwareBuffer(), r.getColorSpace());
        Bitmap b = hw.copy(Bitmap.Config.ARGB_8888, false); r.getHardwareBuffer().close();
        Bitmap s = Bitmap.createScaledBitmap(b, 720, b.getHeight()*720/b.getWidth(), true);
        java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream(); s.compress(Bitmap.CompressFormat.JPEG, 60, o);
        int hash = java.util.Arrays.hashCode(o.toByteArray());
        if (Bubble.self == null || (q == null && hash == lastHash)) return;
        lastHash = hash; lastShot = System.currentTimeMillis();        Bubble.self.lihat(q, Base64.encodeToString(o.toByteArray(), Base64.NO_WRAP));
      }
      @Override public void onFailure(int code) {}
    });
  }
}
