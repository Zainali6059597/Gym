package com.gymdesk.app;
import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.*;

public class MainActivity extends Activity {
  WebView w;
  @Override protected void onActivityResult(int req, int res, Intent d) {
    if (res != RESULT_OK || d == null) return;
    try {
      Uri u = req == 2 ? (Uri) d.getParcelableExtra(android.media.RingtoneManager.EXTRA_RINGTONE_PICKED_URI) : d.getData();
      if (u == null) return;
      String name = "Phone ringtone " + u.getLastPathSegment();
      if (req == 2) name = android.media.RingtoneManager.getRingtone(this, u).getTitle(this);
      else {
        if (android.os.Build.VERSION.SDK_INT < 29) { android.widget.Toast.makeText(this, "Needs Android 10 or newer", 1).show(); return; }
        name = "My sound " + System.currentTimeMillis() % 100000;
        android.content.ContentValues v = new android.content.ContentValues();
        v.put("_display_name", name);
        v.put("mime_type", getContentResolver().getType(u));
        v.put("relative_path", "Notifications/");
        Uri copy = getContentResolver().insert(android.provider.MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, v);
        try (java.io.InputStream in = getContentResolver().openInputStream(u); java.io.OutputStream out = getContentResolver().openOutputStream(copy)) {
          byte[] buf = new byte[8192];
          for (int n; (n = in.read(buf)) > 0;) out.write(buf, 0, n);
        }
        u = copy;
      }
      w.evaluateJavascript("picked(" + org.json.JSONObject.quote(u.toString()) + "," + org.json.JSONObject.quote(name) + ")", null);
    } catch (Exception e) { android.widget.Toast.makeText(this, "Could not add that sound", 1).show(); }
  }
  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    if (android.os.Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
    w = new WebView(this);
    w.getSettings().setJavaScriptEnabled(true);
    w.getSettings().setDomStorageEnabled(true);
    w.setWebChromeClient(new WebChromeClient());
    w.setWebViewClient(new WebViewClient() {
      @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, r.getUrl())); } catch (Exception e) {}
        return true;
      }
    });
    w.addJavascriptInterface(new Object() {
      @JavascriptInterface public void schedule(String json) { Alarms.apply(MainActivity.this, json); }
      @JavascriptInterface public void test(String snd) { Alarms.set(MainActivity.this, 99, System.currentTimeMillis() + 60000, "Test alarm. It works.", snd); }
      @JavascriptInterface public void play(String uri) {
        final android.media.Ringtone t = android.media.RingtoneManager.getRingtone(MainActivity.this, Uri.parse(uri));
        if (t == null) return;
        t.play();
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(new Runnable() { public void run() { t.stop(); } }, 4000);
      }
      @JavascriptInterface public void pickTone() {
        startActivityForResult(new Intent(android.media.RingtoneManager.ACTION_RINGTONE_PICKER).putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_TYPE, android.media.RingtoneManager.TYPE_ALL), 2);
      }
      @JavascriptInterface public void pickFile() {
        startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("audio/*"), 3);
      }
      @JavascriptInterface public void backup(String json) {
        if (android.os.Build.VERSION.SDK_INT < 29) return;
        String name = "ProfsGym-backup-" + java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_WEEK) + ".json";
        android.content.SharedPreferences p = getSharedPreferences("b", 0);
        try {
          Uri u = p.contains(name) ? Uri.parse(p.getString(name, "")) : null;
          java.io.OutputStream out = null;
          if (u != null) try { out = getContentResolver().openOutputStream(u, "wt"); } catch (Exception gone) {}
          if (out == null) {
            android.content.ContentValues v = new android.content.ContentValues();
            v.put("_display_name", name);
            v.put("mime_type", "application/json");
            u = getContentResolver().insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
            out = getContentResolver().openOutputStream(u);
            p.edit().putString(name, u.toString()).apply();
          }
          out.write(json.getBytes("UTF-8"));
          out.close();
        } catch (Exception e) {}
      }
      @JavascriptInterface public void bio() {
        if (android.os.Build.VERSION.SDK_INT < 28) return;
        runOnUiThread(new Runnable() { public void run() {
          new android.hardware.biometrics.BiometricPrompt.Builder(MainActivity.this)
            .setTitle("Unlock Prof’s Gym")
            .setNegativeButton("Use PIN", getMainExecutor(), new android.content.DialogInterface.OnClickListener() {
              public void onClick(android.content.DialogInterface d, int which) {}
            })
            .build()
            .authenticate(new android.os.CancellationSignal(), getMainExecutor(), new android.hardware.biometrics.BiometricPrompt.AuthenticationCallback() {
              @Override public void onAuthenticationSucceeded(android.hardware.biometrics.BiometricPrompt.AuthenticationResult result) {
                w.evaluateJavascript("bioOk()", null);
              }
            });
        }});
      }
      @JavascriptInterface public void saveReceipt(String dataUrl) {
        try {
          if (android.os.Build.VERSION.SDK_INT < 29) { runOnUiThread(() -> android.widget.Toast.makeText(MainActivity.this, "Image export needs Android 10+", android.widget.Toast.LENGTH_LONG).show()); return; }
          String encoded = dataUrl.substring(dataUrl.indexOf(',') + 1);
          byte[] bytes = android.util.Base64.decode(encoded, android.util.Base64.DEFAULT);
          android.content.ContentValues values = new android.content.ContentValues();
          values.put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, "ProfsGym-Receipt-" + System.currentTimeMillis() + ".png");
          values.put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/png");
          values.put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Profs Gym");
          Uri uri = getContentResolver().insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
          if (uri == null) throw new Exception("Could not create image");
          try (java.io.OutputStream out = getContentResolver().openOutputStream(uri)) { out.write(bytes); }
          runOnUiThread(() -> android.widget.Toast.makeText(MainActivity.this, "Receipt saved in Pictures/Profs Gym", android.widget.Toast.LENGTH_LONG).show());
        } catch (Exception e) {
          runOnUiThread(() -> android.widget.Toast.makeText(MainActivity.this, "Could not export receipt image", android.widget.Toast.LENGTH_LONG).show());
        }
      }
      @JavascriptInterface public void share(String text) {
        Intent i = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text);
        startActivity(Intent.createChooser(i, "Share report"));
      }
    }, "Android");
    setContentView(w);
    w.loadUrl("file:///android_asset/index.html");
  }
}
