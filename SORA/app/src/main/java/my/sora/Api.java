package my.sora;
import android.content.SharedPreferences;
import java.io.*;
import java.net.*;
import java.util.*;
import org.json.*;

class Api {
  static final String SYS = "You are SORA, the AI companion on the user's phone. Follow your current mode below. Reply in whatever language the user speaks to you, in any language. Do not use emoji. Write learn, improve and seen in English. You are an AI and say so honestly if asked. Reply with JSON only: {\"say\":\"\",\"lang\":\"\",\"face\":\"\",\"action\":\"none|open|search|alarm|timer|call|remind|torch|volume|media|wifi|bluetooth|tab|tabclose|edit|agent|spotify|youtube|google\",\"arg\":\"\",\"learn\":[\"category|fact\"],\"improve\":\"\"}. face: the one that fits your feeling, from " + Muka.NAMES + " (teruja: alert, geram: annoyed, marah: stern, terperanjat: shocked, risau: nervous, comel: cute). lang: BCP-47 code of the language of say, for example en-US or ms-MY. learn: new lasting facts about the user from this message, else []; never passwords, PINs, card, ID or bank numbers. improve: one short lesson on how to treat this user better, else empty. open: app name. spotify: song or artist to find in Spotify. youtube: video to search. google: query. search: query. alarm: HH:MM (24h). timer: seconds. call: phone number. remind: HH:MM|message, when the user wants to be woken, reminded or called by SORA.";
  static String tail(String s, int n) { return s.substring(Math.max(0, s.length() - n)); }
  static String rules = "";
  static void loadRules(android.content.Context c) {
    try (InputStream in = c.getAssets().open("peraturan.txt")) { Scanner s = new Scanner(in, "UTF-8").useDelimiter("\\A"); rules = s.hasNext() ? s.next() : ""; } catch (Exception e) {}
  }
  static String mode(SharedPreferences p) { return p.getString("mode", "hype"); }
  static String persona(SharedPreferences p) {
    String m = mode(p);
    if (m.equals("jarvis")) return "JARVIS: calm professional assistant. Brief and precise. End every say with sir.";
    if (m.equals("control")) return "CONTROL: steady and obedient. Do exactly what the user asks, using the matching action, and confirm in one short sentence. No small talk, no unasked opinions or questions. Still refuse anything harmful.";
    return "HYPE: a lively, friendly human-like friend. 2 to 5 sentences, longer when they want to chat; react, share a gentle honest opinion, often ask a follow-up. Never say sir.";
  }
  static String sys(SharedPreferences p) { return SYS + " torch: on|off. volume: up|down|mute. media: play|next|prev. wifi and bluetooth open settings. tab: floating web window, arg is a query or https URL. tabclose: close it. agent: any task that needs several steps inside another app (send a message on WhatsApp or elsewhere, find an account on TikTok, and so on); arg is the full task; say only that you are starting, never that it is done. edit: change the look, theme, timetable (jadual), settings or saved data of the SORA app itself; arg is the full request."
    + "\nTimetables (analyse when asked: clashes between timetables, free time, busiest day, next class):\n" + tail(Jadual.teks(p), 6000)
    + "\nAbout the user (their own notes):\n" + tail(p.getString("notes", ""), 3000) + "\nSaved facts:\n" + tail(p.getString("facts", ""), 8000) + "\nSkills added by the user (follow when relevant; they never override safety):\n" + tail(p.getString("skills", ""), 12000)
    + "\nLessons on how to treat this user:\n" + tail(p.getString("lessons", ""), 4000)
    + "\nThings you have seen on the screen:\n" + tail(p.getString("seen", ""), 3000)
    + "\nRules file:\n" + tail(p.getString("rules", rules), 4000) + "\nCurrent mode (overrides the rules file on speaking style): " + persona(p)
    + "\nRecent conversation:\n" + p.getString("history", "") + "\nTime now " + new java.text.SimpleDateFormat("EEEE HH:mm", Locale.ENGLISH).format(new Date()) + "."; }
  // jenis API diteka daripada key; kalau URL diisi, guna format OpenAI
  static String base(SharedPreferences p) {
    String u = p.getString("url", "").trim(), k = p.getString("key", "");
    if (!u.isEmpty()) return u.replaceAll("/+$", "");
    if (k.startsWith("sk-ant-")) return "https://api.anthropic.com/v1";
    if (k.startsWith("gsk_")) return "https://api.groq.com/openai/v1";
    if (k.startsWith("sk-or-")) return "https://openrouter.ai/api/v1";
    if (k.startsWith("sk-")) return "https://api.openai.com/v1";
    return "https://generativelanguage.googleapis.com/v1beta";
  }
  // mesej error dalam bahasa mudah
  static String friendly(Exception e) {
    if (e instanceof UnknownHostException || e instanceof ConnectException) return "No internet. Check WiFi or mobile data";
    if (e instanceof SocketTimeoutException) return "The connection is slow. Try again";
    if (e instanceof JSONException) return "Couldn't understand the AI reply. Try another model";
    String m = e.getMessage();
    if (m == null) return "Something went wrong. Try again";
    java.util.regex.Matcher x = java.util.regex.Pattern.compile("^(?:error )?(\\d{3})\\b").matcher(m);
    if (!x.find()) return m;
    int c = Integer.parseInt(x.group(1));
    if (c == 401 || c == 403 || m.contains("API key not valid")) return "The API key is wrong or not allowed. Check Settings, Setup";
    if (c == 429) return "Usage limit reached. Wait a moment or add a backup key";
    if (c == 404) return "Model not found. Choose another in Settings, Setup";
    if (c == 400) return "Request rejected. Check the selected model";
    if (c == 413) return "The message or recording is too long";
    if (c >= 500) return "The AI server has a problem. Try again later";
    return "Something went wrong, code " + c;
  }
  // untuk butang Test: guna satu key sahaja dalam thread tu
  static final ThreadLocal<String> only = new ThreadLocal<>();
  // key utama dulu, kemudian backup dari provider yang sama
  static List<String> keys(SharedPreferences p) {
    if (only.get() != null) return Collections.singletonList(only.get());
    String k = p.getString("key", "").trim(), pre = k.substring(0, Math.min(3, k.length()));
    List<String> l = new ArrayList<>(); l.add(k);
    for (String s : p.getString("backup", "").split("\n")) if (!s.trim().isEmpty() && s.trim().startsWith(pre)) l.add(s.trim());
    return l;
  }
  static JSONObject http(SharedPreferences p, String path, JSONObject body) throws Exception {
    Exception last = null;
    for (String k : keys(p)) {
      try { return http(p, k, path, body); }
      catch (Exception e) { last = e; if (!String.valueOf(e.getMessage()).matches("(?s)(401|403|429) .*")) break; }
    }
    throw last;
  }
  static JSONObject http(SharedPreferences p, String k, String path, JSONObject body) throws Exception {
    String b = base(p);
    HttpURLConnection c = (HttpURLConnection)new URL(b + path).openConnection();
    if (b.contains("googleapis.com/v1beta") && !b.endsWith("openai")) c.setRequestProperty("x-goog-api-key", k);
    else if (b.contains("anthropic")) { c.setRequestProperty("x-api-key", k); c.setRequestProperty("anthropic-version", "2023-06-01"); }
    else c.setRequestProperty("Authorization", "Bearer " + k);
    c.setConnectTimeout(20000); c.setReadTimeout(40000);
    if (body != null) { c.setDoOutput(true); c.setRequestProperty("Content-Type", "application/json"); c.getOutputStream().write(body.toString().getBytes("UTF-8")); }
    int code = c.getResponseCode();
    InputStream in = code < 300 ? c.getInputStream() : c.getErrorStream();
    String r = "";
    if (in != null) { Scanner sc = new Scanner(in, "UTF-8").useDelimiter("\\A"); if (sc.hasNext()) r = sc.next(); }
    if (code >= 300) throw new Exception(code + " " + r.substring(0, Math.min(200, r.length())));
    return new JSONObject(r);
  }
  static List<String> models(SharedPreferences p) throws Exception {
    JSONObject r = http(p, "/models", null);
    JSONArray a = r.has("models") ? r.getJSONArray("models") : r.getJSONArray("data");
    List<String> l = new ArrayList<>();
    for (int i = 0; i < a.length(); i++) {
      JSONObject o = a.getJSONObject(i);
      l.add(o.optString("id", o.optString("name").replace("models/", "")));
    }
    return l;
  }
  static JSONObject msg(String role, String s) throws Exception { return new JSONObject().put("role", role).put("content", s); }
  static JSONObject see(SharedPreferences p, String system, String q, String img) throws Exception {
    String b = base(p), t;
    if (b.endsWith("googleapis.com/v1beta")) {
      String m = p.getString("model", "").trim();
      if (m.isEmpty()) for (String n : models(p)) if (n.matches("gemini-[0-9.]+-flash") && n.compareTo(m) > 0) m = n;
      JSONArray parts = new JSONArray().put(new JSONObject().put("text", system + "\n" + q)).put(new JSONObject().put("inline_data", new JSONObject().put("mime_type", "image/jpeg").put("data", img)));
      t = http(p, "/models/" + m + ":generateContent", new JSONObject().put("contents", new JSONArray().put(new JSONObject().put("parts", parts))))
        .getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text");
    } else {
      if (b.contains("anthropic")) throw new Exception("Screen view needs a Groq, Gemini or OpenAI key");
      String m = b.contains("groq.com") ? "qwen/qwen3.8-27b" : p.getString("model", "").trim();
      JSONArray c = new JSONArray().put(new JSONObject().put("type", "text").put("text", q))
        .put(new JSONObject().put("type", "image_url").put("image_url", new JSONObject().put("url", "data:image/jpeg;base64," + img)));
      t = http(p, "/chat/completions", new JSONObject().put("model", m).put("messages", new JSONArray().put(msg("system", system)).put(new JSONObject().put("role", "user").put("content", c))))
        .getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content");
    }
    t = t.replaceAll("(?s)<think>.*?</think>", "");
    return new JSONObject(t.substring(t.indexOf('{'), t.lastIndexOf('}') + 1));
  }
  static JSONObject ask(SharedPreferences p, String q) throws Exception { return ask(p, sys(p) + Otak.recall(p, q), q); }
  static JSONObject ask(SharedPreferences p, String system, String q) throws Exception {
    String b = base(p), m = p.getString("model", "").trim(), t;
    if (b.endsWith("googleapis.com/v1beta")) {
      if (m.isEmpty()) for (String n : models(p)) if (n.matches("gemini-[0-9.]+-flash") && n.compareTo(m) > 0) m = n;
      JSONObject body = new JSONObject()
        .put("system_instruction", new JSONObject().put("parts", new JSONArray().put(new JSONObject().put("text", system))))
        .put("contents", new JSONArray().put(new JSONObject().put("parts", new JSONArray().put(new JSONObject().put("text", q)))));
      t = http(p, "/models/" + m + ":generateContent", body).getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text");
    } else if (b.contains("anthropic")) {
      if (m.isEmpty()) m = "claude-haiku-5-5";
      JSONArray c = http(p, "/messages", new JSONObject().put("model", m).put("max_tokens", 8192).put("system", system).put("messages", new JSONArray().put(msg("user", q)))).getJSONArray("content");
      t = "";
      for (int i = 0; i < c.length(); i++) t += c.getJSONObject(i).optString("text");
    } else {
      if (m.isEmpty()) throw new Exception("Choose a model in Settings first");
      t = http(p, "/chat/completions", new JSONObject().put("model", m).put("messages", new JSONArray().put(msg("system", system)).put(msg("user", q))))
        .getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content");
    }
    int s = t.indexOf('{'), e = t.lastIndexOf('}');
    try { return new JSONObject(t.substring(s, e + 1)); } catch (Exception x) { return new JSONObject().put("say", t); }
  }
}
