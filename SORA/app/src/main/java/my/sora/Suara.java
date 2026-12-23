package my.sora;
import android.content.*;
import android.media.*;
import android.os.*;
import android.speech.tts.*;
import java.io.*;
import java.nio.*;
import java.nio.file.Files;
import java.util.*;

// suara SORA: lelaki (dipilih di Tetapan), nada rendah, dengan kesan robot
class Suara {
  private final Context c; private final SharedPreferences pref;
  private final Runnable start, done;
  private final Handler h = new Handler(Looper.getMainLooper());
  private TextToSpeech tts; private MediaPlayer mp; private boolean ready = false;
  private String waiting, last; private int id = 0; String lang = "en-US";

  Suara(Context c, Runnable start, Runnable done) {
    this.c = c; this.start = start; this.done = done; pref = c.getSharedPreferences("sora", 0);
    tts = new TextToSpeech(c, s -> h.post(() -> {
      if (s != 0) { if (waiting != null) { waiting = null; done.run(); } return; }
      ready = true; if (tts.setLanguage(new Locale("ms", "MY")) < 0) tts.setLanguage(new Locale("id", "ID"));
      if (waiting != null) { String w = waiting; waiting = null; say(w); }
    }), "com.google.android.tts");
    tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
      public void onStart(String u) { if (u.startsWith("d")) h.post(() -> { if (u.equals("d" + id)) start.run(); }); }
      public void onDone(String u) { h.post(() -> finished(u)); }
      public void onError(String u) { h.post(() -> { if (u.substring(1).equals("" + id)) done.run(); }); }
    });
  }
  List<String> voices() {
    List<String> l = new ArrayList<>();
    if (ready && tts.getVoices() != null) for (Voice v : tts.getVoices()) if (v.getLocale().getLanguage().startsWith(lang.split("-")[0])) l.add(v.getName());
    Collections.sort(l); return l;
  }
  private File file(String n) { return new File(c.getCacheDir(), n + ".wav"); }
  void say(String text) {
    text = text.replaceAll("(?i)\\bS[ .\\-]*O[ .\\-]*R[ .\\-]*A\\b", "Sora"); // supaya disebut, bukan dieja
    stop(); last = text;
    if (!ready) { waiting = text; return; }
    Locale loc = Locale.forLanguageTag(lang);
    if (tts.setLanguage(loc) < 0 && lang.startsWith("ms")) tts.setLanguage(new Locale("id", "ID"));
    String name = pref.getString("voice", "");
    if (tts.getVoices() != null) for (Voice v : tts.getVoices()) if (v.getName().equals(name) && v.getLocale().getLanguage().equals(loc.getLanguage())) tts.setVoice(v);
    tts.setPitch(1.0f); tts.setSpeechRate(1.0f);
    int r = pref.getBoolean("robot", false)
      ? tts.synthesizeToFile(text, null, file("in"), "f" + id)
      : tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "d" + id);
    if (r != TextToSpeech.SUCCESS) h.post(done);
  }
  private void finished(String u) {
    if (!u.substring(1).equals("" + id)) return; // ucapan lama
    if (u.startsWith("d")) { done.run(); return; }
    try {
      File out = file("out");
      robot(file("in"), out);
      mp = new MediaPlayer();
      mp.setDataSource(out.getPath());
      mp.setOnCompletionListener(m -> done.run());
      mp.prepare(); mp.start(); start.run();
    } catch (Exception e) { // kesan robot gagal: cakap terus
      if (tts.speak(last, TextToSpeech.QUEUE_FLUSH, null, "d" + id) != TextToSpeech.SUCCESS) done.run();
    }
  }
  // gema pendek (bunyi logam) + sedikit modulasi gelang pada WAV 16-bit
  private static void robot(File in, File out) throws Exception {
    byte[] b = Files.readAllBytes(in.toPath());
    ByteBuffer w = ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN);
    int rate = w.getInt(24), ch = w.getShort(22);
    if (w.getShort(34) != 16) throw new Exception("format");
    int at = 12;
    while (w.getInt(at) != 0x61746164) at += 8 + w.getInt(at + 4); // "data"
    int from = at + 8, n = (b.length - from) / 2, d = rate * 7 / 1000 * ch;
    short[] x = new short[n];
    for (int i = 0; i < n; i++) x[i] = w.getShort(from + i*2);
    for (int i = 0; i < n; i++) {
      double v = 0.7*x[i] + (i >= d ? 0.4*x[i-d] : 0) + (i >= 2*d ? 0.2*x[i-2*d] : 0);
      v *= 0.85 + 0.15*Math.sin(2*Math.PI*55*(i/ch)/rate);
      w.putShort(from + i*2, (short)Math.max(-32768, Math.min(32767, v)));
    }
    Files.write(out.toPath(), b);
  }
  void stop() {
    id++; waiting = null;
    if (mp != null) { mp.release(); mp = null; }
    if (ready) tts.stop();
  }
  void shutdown() { stop(); tts.shutdown(); }
}
