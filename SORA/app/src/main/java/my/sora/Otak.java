package my.sora;
import android.content.SharedPreferences;
import java.util.*;
import org.json.*;

// otak SORA: simpan setiap perbualan, fakta, pengajaran dan analisis
class Otak {
  private static String cut(String s, int n) { return s.substring(Math.max(0, s.length() - n)); }
  static synchronized void learn(SharedPreferences p, String q, String say, JSONObject a) {
    String day = new java.text.SimpleDateFormat("dd/MM HH:mm", Locale.ROOT).format(new Date());
    String log = p.getString("log", "") + day + " | User: " + q.replace("\n", " ") + " | SORA: " + say.replace("\n", " ") + "\n";
    String facts = p.getString("facts", ""), lessons = p.getString("lessons", ""), face = a.optString("face");
    JSONArray l = a.optJSONArray("learn");
    for (int i = 0; l != null && i < l.length(); i++) {
      String f = l.optString(i).replace("\n", " ").trim();
      if (!f.isEmpty() && !facts.toLowerCase().contains(f.toLowerCase())) facts += "- " + f + "\n";
    }
    String tip = a.optString("improve").replace("\n", " ").trim();
    if (!tip.isEmpty() && !lessons.contains(tip)) lessons = cut(lessons + "- " + tip + "\n", 4000);
    SharedPreferences.Editor e = p.edit().putString("log", cut(log, 200000)).putString("facts", facts).putString("lessons", lessons).putInt("turns", p.getInt("turns", 0) + 1);
    String seen = a.optString("seen").replace("\n", " ").trim();
    if (!seen.isEmpty()) e.putString("seen", cut(p.getString("seen", "") + day + " | " + seen + "\n", 60000));
    if (!face.isEmpty() && Muka.NAMES.contains(face)) e.putInt("face_" + face, p.getInt("face_" + face, 0) + 1);
    e.apply();
  }
  // cari perbualan lama yang berkaitan dengan soalan sekarang
  static String recall(SharedPreferences p, String q) {
    String[] words = q.toLowerCase().split("\\W+"), lines = p.getString("log", "").split("\n");
    StringBuilder r = new StringBuilder(); int found = 0;
    for (int i = lines.length - 7; i >= 0 && found < 8; i--)
      for (String w : words) if (w.length() > 3 && lines[i].toLowerCase().contains(w)) { r.append(cut(lines[i], 300)).append('\n'); found++; break; }
    return found == 0 ? "" : "\nRelated older conversations:\n" + r;
  }
  static String report(SharedPreferences p) {
    Map<String, Integer> kat = new TreeMap<>(); int total = 0;
    for (String s : p.getString("facts", "").split("\n")) {
      if (s.trim().isEmpty()) continue;
      String k = s.contains("|") ? s.substring(0, s.indexOf('|')).replaceFirst("^- ", "").trim() : "General";
      kat.put(k, kat.containsKey(k) ? kat.get(k) + 1 : 1); total++;
    }
    StringBuilder r = new StringBuilder("SORA'S BRAIN ANALYSIS\n\nConversations: " + p.getInt("turns", 0) + "\nFacts remembered: " + total + "\n");
    for (Map.Entry<String, Integer> e : kat.entrySet()) r.append("  - ").append(e.getKey()).append(": ").append(e.getValue()).append('\n');
    r.append("\nFaces SORA used\n");
    String[] names = Muka.NAMES.split(","), en = "neutral,smile,happy,surprised,excited,sad,crying,calm,annoyed,angry,shy,love,cool,dizzy,sleepy,shocked,worried,wink,idea,cute".split(",");
    for (int i = 0; i < names.length; i++) if (p.getInt("face_" + names[i], 0) > 0) r.append("  - ").append(en[i]).append(": ").append(p.getInt("face_" + names[i], 0)).append('\n');
    r.append("\nWhat SORA learned about treating you\n").append(p.getString("lessons", "(none yet)"));
    r.append("\nWhat SORA saw on screen\n").append(cut(p.getString("seen", "(none yet)"), 3000));
    r.append("\nAll facts\n").append(p.getString("facts", "(none yet)"));
    r.append("\nRecent conversations\n").append(cut(p.getString("log", "(none yet)"), 4000));
    return r.toString();
  }
}
