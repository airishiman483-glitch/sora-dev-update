package my.sora;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;

// mic dari widget: tulisan terapung di bawah skrin, tekan butang untuk tutup dan hantar
class MicBar {
  private static Dengar d; private static LinearLayout box; private static TextView text, stop;

  static void open(Bubble b) {
    close(b); b.hush();
    if (b.checkSelfPermission("android.permission.RECORD_AUDIO") != 0) { b.status("Open SORA and press Mic once to allow the microphone", 6000); return; }
    box = new LinearLayout(b); box.setOrientation(1); box.setPadding(36, 24, 36, 24);
    GradientDrawable g = new GradientDrawable(); g.setColor((b.getSharedPreferences("sora", 0).getInt("color", 0xff0877d1) & 0xffffff) | 0xf2000000); g.setCornerRadius(48); box.setBackground(g);
    text = new TextView(b); text.setTextColor(-1); text.setTextSize(17); text.setGravity(81); text.setMaxLines(4); text.setText("Listening...");
    stop = new TextView(b); stop.setTextColor(-1); stop.setTextSize(15); stop.setGravity(17); stop.setPadding(0, 24, 0, 0); stop.setText("Stop and send");
    box.addView(text); box.addView(stop);
    TextView cancel = new TextView(b); cancel.setTextColor(-1); cancel.setTextSize(15); cancel.setGravity(17); cancel.setPadding(0, 28, 0, 0); cancel.setText("Cancel");
    cancel.setOnClickListener(v -> close(b)); box.addView(cancel);
    WindowManager.LayoutParams p = new WindowManager.LayoutParams((int)(b.getResources().getDisplayMetrics().widthPixels * 0.7f), -2, 2038, 8, -3);
    p.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL; p.y = 30;
    b.getSystemService(WindowManager.class).addView(box, p);
    Dengar now = new Dengar(b.getSharedPreferences("sora", 0), new Dengar.Out() {
      public void text(String s) { if (text != null) text.setText(s); }
      public void done(String s) { close(b); if (s.isEmpty()) b.status("I didn't hear anything", 4000); else b.command(s); }
      public void error(String s) { close(b); b.status(s, 6000); }
    });
    if (!now.start()) return;
    d = now;
    stop.setOnClickListener(v -> { stop.setEnabled(false); stop.setText("..."); now.stop(); });
  }
  static void close(Bubble b) {
    if (d != null) { d.cancel(); d = null; }
    if (box != null) { b.getSystemService(WindowManager.class).removeView(box); box = null; text = null; }
  }
}
