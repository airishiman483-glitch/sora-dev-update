package my.sora;
import android.app.Activity;
import android.content.*;
import android.os.Bundle;
import android.widget.Toast;
import java.util.*;
import org.json.*;

// export dan import semua data SORA (dipanggil dari Settings, Memory)
public class Sandar extends Activity {
  @Override public void onCreate(Bundle b) {
    super.onCreate(b);
    if (b != null) return; // pemilih fail sudah dibuka
    boolean out = getIntent().getBooleanExtra("export", false);
    Intent i = new Intent(out ? Intent.ACTION_CREATE_DOCUMENT : Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(out ? "application/json" : "*/*");
    if (out) i.putExtra(Intent.EXTRA_TITLE, "sora-backup.json");
    startActivityForResult(i, out ? 1 : 2);
  }
  // API key dan URL tidak diexport atau diimport
  private static boolean secret(String k) { return k.equals("key") || k.equals("backup") || k.equals("url") || k.equals("undo"); }
  @Override protected void onActivityResult(int code, int res, Intent data) {
    if (res == RESULT_OK && data != null) try {
      SharedPreferences p = getSharedPreferences("sora", 0), rem = getSharedPreferences("remind", 0);
      if (code == 1) {
        JSONObject o = new JSONObject();
        for (Map.Entry<String, ?> e : p.getAll().entrySet()) if (!secret(e.getKey())) o.put(e.getKey(), e.getValue());
        o.put("_remind", new JSONObject(rem.getAll()));
        try (java.io.OutputStream s = getContentResolver().openOutputStream(data.getData(), "wt")) { s.write(o.toString(2).getBytes("UTF-8")); }
        Toast.makeText(this, "Data saved", 0).show();
      } else {
        JSONObject o;
        try (java.io.InputStream in = getContentResolver().openInputStream(data.getData())) { o = new JSONObject(new Scanner(in, "UTF-8").useDelimiter("\\A").next()); }
        SharedPreferences.Editor ed = p.edit();
        for (Iterator<String> it = o.keys(); it.hasNext();) {
          String k = it.next(); Object v = o.get(k);
          if (secret(k)) continue;
          if (k.equals("color") || k.equals("size") || k.equals("alpha") || k.equals("turns") || k.startsWith("face_")) { if (v instanceof Integer) ed.putInt(k, (Integer)v); }
          else if (k.equals("robot") || k.equals("sapa")) { if (v instanceof Boolean) ed.putBoolean(k, (Boolean)v); }
          else if (v instanceof String) ed.putString(k, (String)v);
        }
        ed.apply();
        JSONObject r = o.optJSONObject("_remind");
        if (r != null) for (Iterator<String> it = r.keys(); it.hasNext();) {
          String k = it.next(); long when = Long.parseLong(k);
          if (when > System.currentTimeMillis()) Remind.set(this, when, r.getString(k));
        }
        Tegur.schedule(this); Jadual.ingat(this); Main.lapuk = true;
        Toast.makeText(this, "Data restored", 0).show();
      }
    } catch (Exception e) { Toast.makeText(this, "Could not process the file", 1).show(); }
    finish();
  }
}
