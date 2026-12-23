package my.sora;
import android.app.*;
import android.media.*;
import android.os.*;
import android.widget.*;

public class Call extends Activity {
  private MediaPlayer ring; private Suara tts; private Vibrator vib; private String msg;
  private final Handler h = new Handler(Looper.getMainLooper());

  @Override public void onCreate(Bundle b) {
    super.onCreate(b);
    getWindow().addFlags(0x00080000 | 0x00200000 | 0x00000080); // atas lock screen, hidupkan skrin
    msg = getIntent().getStringExtra("msg");
    getSystemService(NotificationManager.class).cancel(2);
    LinearLayout l = new LinearLayout(this); l.setOrientation(1); l.setBackgroundColor(-1); l.setPadding(48, 96, 48, 64);
    TextView t = new TextView(this); t.setText("SORA is calling\n\n" + msg); t.setTextSize(22); t.setTextColor(0xff0b1f36); t.setGravity(17); l.addView(t);
    l.addView(new Orb(this), new LinearLayout.LayoutParams(-1, 0, 1));
    Button yes = new Button(this), no = new Button(this);
    yes.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff0877d1)); yes.setTextColor(-1); yes.setText("Answer"); no.setText("Snooze 5 minutes"); l.addView(yes); l.addView(no);
    setContentView(l);
    Fokus.pasang(getWindow()); yes.requestFocus();
    getWindow().setStatusBarColor(-1); getWindow().setNavigationBarColor(-1); getWindow().getDecorView().setSystemUiVisibility(0x2000 | 0x10);
    tts = new Suara(this, () -> Orb.mode = 3, () -> Orb.mode = 0);
    try {
      ring = new MediaPlayer();
      ring.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build());
      ring.setDataSource(this, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE));
      ring.setLooping(true); ring.prepare(); ring.start();
    } catch (Exception e) {}
    vib = getSystemService(Vibrator.class);
    vib.vibrate(VibrationEffect.createWaveform(new long[]{0, 800, 800}, 0));
    Runnable later = () -> { Remind.set(this, System.currentTimeMillis() + 300000, msg); finish(); };
    h.postDelayed(later, 60000);
    no.setOnClickListener(v -> later.run());
    yes.setOnClickListener(v -> {
      h.removeCallbacksAndMessages(null); quiet(); Orb.mode = 3; t.setText(msg);
      tts.say("Hi, it's Sora. " + msg);
      yes.setText("Repeat"); no.setText("End"); no.setOnClickListener(w -> finish());
    });
  }
  private void quiet() { if (ring != null) { ring.release(); ring = null; } vib.cancel(); }
  @Override protected void onDestroy() { h.removeCallbacksAndMessages(null); quiet(); tts.shutdown(); Orb.mode = 0; super.onDestroy(); }
}
