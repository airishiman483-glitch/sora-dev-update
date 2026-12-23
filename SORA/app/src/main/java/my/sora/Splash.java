package my.sora;
import android.app.Activity;
import android.content.Intent;
import android.media.MediaPlayer;
import android.os.*;
import android.view.animation.OvershootInterpolator;
import android.widget.*;

public class Splash extends Activity {
  private MediaPlayer mp; private final Handler h = new Handler(Looper.getMainLooper());
  @Override public void onCreate(Bundle b) {
    super.onCreate(b);
    getWindow().setStatusBarColor(-1); getWindow().setNavigationBarColor(-1); getWindow().getDecorView().setSystemUiVisibility(0x2010);
    LinearLayout l = new LinearLayout(this); l.setOrientation(1); l.setGravity(17); l.setBackgroundColor(-1);
    int s = (int)(240*getResources().getDisplayMetrics().density);
    Orb o = new Orb(this); l.addView(o, s, s);
    TextView t = new TextView(this); t.setText("SORA is starting"); t.setTextColor(0xff0877d1); t.setTextSize(18); t.setGravity(17); l.addView(t);
    setContentView(l);
    o.setScaleX(0); o.setScaleY(0); o.setRotation(-90); o.animate().scaleX(1).scaleY(1).rotation(0).setInterpolator(new OvershootInterpolator(1.8f)).setDuration(900);
    t.setAlpha(0); t.animate().alpha(1).setStartDelay(500).setDuration(600);
    mp = MediaPlayer.create(this, R.raw.boot); if (mp != null) mp.start();
    h.postDelayed(() -> { startActivity(new Intent(this, Main.class)); overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out); finish(); }, 1800);
  }
  @Override protected void onDestroy() { h.removeCallbacksAndMessages(null); if (mp != null) mp.release(); super.onDestroy(); }
}
