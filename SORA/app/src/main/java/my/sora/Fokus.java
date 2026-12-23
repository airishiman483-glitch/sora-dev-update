package my.sora;
import android.graphics.drawable.GradientDrawable;
import android.view.*;

// penanda remote TV: butang yang sedang dipilih diberi bingkai jingga
class Fokus {
  static void pasang(Window w) {
    View root = w.getDecorView();
    float d = root.getResources().getDisplayMetrics().density;
    root.getViewTreeObserver().addOnGlobalFocusChangeListener((lama, baru) -> {
      if (lama != null) lama.setForeground(null);
      if (baru != null) {
        GradientDrawable g = new GradientDrawable(); g.setColor(0x44ff9800); g.setStroke((int)(5*d), 0xffff9800); g.setCornerRadius(18*d);
        baru.setForeground(g);
      }
    });
  }
}
