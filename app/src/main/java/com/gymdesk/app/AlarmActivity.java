package com.gymdesk.app;
import android.app.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;

public class AlarmActivity extends Activity {
  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    LinearLayout box = new LinearLayout(this);
    box.setOrientation(LinearLayout.VERTICAL);
    box.setGravity(Gravity.CENTER);
    box.setPadding(60, 60, 60, 60);
    TextView t = new TextView(this);
    t.setText("\u23F0\n\n" + getIntent().getStringExtra("text"));
    t.setTextSize(28);
    t.setGravity(Gravity.CENTER);
    Button stop = new Button(this);
    stop.setText("Stop alarm");
    stop.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) {
        getSystemService(NotificationManager.class).cancel(getIntent().getIntExtra("nid", 0));
        finish();
      }
    });
    box.addView(t);
    box.addView(stop);
    setContentView(box);
  }
}
