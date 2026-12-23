package my.sora;
import android.content.SharedPreferences;
import android.media.*;
import android.os.*;
import java.io.*;
import java.net.*;
import java.nio.*;
import java.util.Scanner;
import org.json.JSONObject;

// AI pendengar: rakam suara, tukar jadi tulisan (Groq Whisper). Satu objek untuk satu rakaman.
class Dengar {
  interface Out { void text(String s); void done(String s); void error(String s); }
  final SharedPreferences p; final Out out;
  final Handler h = new Handler(Looper.getMainLooper());
  final ByteArrayOutputStream pcm = new ByteArrayOutputStream();
  volatile boolean on, cancelled, loud;
  boolean busy; int shown; String latest = "", key; Thread rec;
  Dengar(SharedPreferences p, Out out) { this.p = p; this.out = out; }

  // keluarkan satu demi satu perkataan
  final Runnable reveal = new Runnable() { public void run() {
    String[] w = latest.split("\\s+");
    if (!latest.isEmpty() && shown < w.length) out.text(String.join(" ", java.util.Arrays.copyOf(w, ++shown)));
    h.postDelayed(this, 150);
  } };
  // setiap 3.2 saat (bawah had 20 request seminit)
  final Runnable partial = new Runnable() { public void run() {
    if (!busy && loud) {
      busy = true; final byte[] a = pcm.toByteArray();
      new Thread(() -> {
        String t = null; try { t = write(a); } catch (Exception e) {}
        final String r = t; h.post(() -> { busy = false; if (on && r != null) latest = r; });
      }).start();
    }
    h.postDelayed(this, 3200);
  } };

  boolean start() {
    key = p.getString("key", "").trim();
    if (!key.startsWith("gsk_")) { out.error("Voice needs a Groq API key (gsk_) in Settings, Setup"); return false; }
    int min = AudioRecord.getMinBufferSize(16000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
    final AudioRecord r = new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, 16000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, Math.max(min, 6400));
    if (r.getState() != AudioRecord.STATE_INITIALIZED) { r.release(); out.error("Microphone not available"); return false; }
    on = true; Orb.mode = 1; r.startRecording();
    rec = new Thread(() -> {
      byte[] b = new byte[3200];
      while (on && pcm.size() < 32000 * 60) {
        int n = r.read(b, 0, b.length); if (n <= 0) break;
        for (int i = 0; i + 1 < n; i += 2) if (Math.abs((short)((b[i] & 255) | (b[i + 1] << 8))) > 1500) loud = true;
        pcm.write(b, 0, n);
      }
      r.stop(); r.release();
    });
    rec.start(); h.post(reveal); h.postDelayed(partial, 1500);
    return true;
  }
  void cancel() { cancelled = true; on = false; Orb.mode = 0; h.removeCallbacks(reveal); h.removeCallbacks(partial); }
  void stop() {
    on = false; Orb.mode = 2; h.removeCallbacks(reveal); h.removeCallbacks(partial);
    new Thread(() -> {
      try {
        rec.join();
        final String t = loud ? write(pcm.toByteArray()) : "";
        h.post(() -> { if (!cancelled) { Orb.mode = 0; out.done(t); } });
      } catch (Exception e) { h.post(() -> { if (!cancelled) { Orb.mode = 0; out.error(Api.friendly(e)); } }); }
    }).start();
  }

  String write(byte[] a) throws Exception {
    Exception last = null;
    for (String k : Api.keys(p)) {
      try { return write(a, k); }
      catch (Exception e) { last = e; if (!String.valueOf(e.getMessage()).matches("error (401|403|429)")) break; }
    }
    throw last;
  }
  String write(byte[] a, String key) throws Exception {
    ByteBuffer w = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN);
    w.put("RIFF".getBytes()).putInt(36 + a.length).put("WAVEfmt ".getBytes()).putInt(16).putShort((short)1).putShort((short)1)
      .putInt(16000).putInt(32000).putShort((short)2).putShort((short)16).put("data".getBytes()).putInt(a.length);
    String x = "----sora" + System.nanoTime(), lang = p.getString("lang", "").trim();
    lang = lang.length() < 2 ? "" : lang.substring(0, 2);
    String head = "";
    for (String[] f : new String[][]{{"model", p.getString("vmodel", "whisper-large-v3-turbo")}, {"language", lang}})
      if (!f[1].isEmpty()) head += "--" + x + "\r\nContent-Disposition: form-data; name=\"" + f[0] + "\"\r\n\r\n" + f[1] + "\r\n";
    head += "--" + x + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"a.wav\"\r\nContent-Type: audio/wav\r\n\r\n";
    HttpURLConnection c = (HttpURLConnection)new URL("https://api.groq.com/openai/v1/audio/transcriptions").openConnection();
    c.setRequestProperty("Authorization", "Bearer " + key);
    c.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + x);
    c.setConnectTimeout(15000); c.setReadTimeout(30000); c.setDoOutput(true);
    try (OutputStream o = c.getOutputStream()) {
      o.write(head.getBytes("UTF-8")); o.write(w.array()); o.write(a); o.write(("\r\n--" + x + "--\r\n").getBytes("UTF-8"));
    }
    int code = c.getResponseCode();
    if (code >= 300) throw new Exception("error " + code);
    return new JSONObject(new Scanner(c.getInputStream(), "UTF-8").useDelimiter("\\A").next()).optString("text").trim();
  }
}
