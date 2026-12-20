package dev.orbit.floatclock;

import android.app.*;
import android.content.*;
import android.graphics.PixelFormat;
import android.os.IBinder;
import android.view.*;
import android.widget.*;

public class FloatClock extends Service {
  static boolean active;
  WindowManager wm;
  WindowManager.LayoutParams params;
  LinearLayout panel;
  SharedPreferences prefs;

  public IBinder onBind(Intent i) {
    return null;
  }

  public int onStartCommand(Intent i, int flags, int id) {
    if (i != null && "stop".equals(i.getAction())) {
      stopSelf();
      return START_NOT_STICKY;
    }
    NotificationManager nm = getSystemService(NotificationManager.class);
    nm.createNotificationChannel(new NotificationChannel("time", "Floating clock", 2));
    prefs = getSharedPreferences("clock", 0);
    String zone = prefs.getString("zone", "Europe/London");
    final Intent open =
        new Intent(this, Main.class)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
    startForeground(
        1,
        new Notification.Builder(this, "time")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(Main.city(zone) + " clock")
            .setContentText("Tap to change time zone")
            .setOngoing(true)
            .setContentIntent(
                PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_IMMUTABLE))
            .addAction(
                android.R.drawable.ic_delete,
                "Stop",
                PendingIntent.getService(
                    this,
                    1,
                    new Intent(this, FloatClock.class).setAction("stop"),
                    PendingIntent.FLAG_IMMUTABLE))
            .build());
    wm = getSystemService(WindowManager.class);
    if (panel != null) wm.removeView(panel);
    panel = new LinearLayout(this);
    panel.setOrientation(1);
    panel.setGravity(17);
    int p = Main.dp(this, 12);
    panel.setPadding(p, p / 2, p, p / 2);
    panel.setBackground(Main.box(0xf3101827, 2 * p));
    TextClock time = new TextClock(this);
    time.setTimeZone(zone);
    time.setTextSize(21);
    time.setTextColor(-1);
    panel.addView(time);
    TextView label = new TextView(this);
    label.setText(Main.city(zone));
    label.setTextColor(Main.mint);
    label.setTextSize(12);
    panel.addView(label);
    params =
        new WindowManager.LayoutParams(
            -2,
            -2,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT);
    params.gravity = Gravity.TOP | Gravity.LEFT;
    params.x = prefs.getInt("x", p);
    params.y = prefs.getInt("y", 8 * p);
    panel.setOnTouchListener(
        new View.OnTouchListener() {
          float x, y;
          int left, top;
          boolean moved;

          public boolean onTouch(View v, MotionEvent e) {
            float dx = e.getRawX() - x, dy = e.getRawY() - y;
            switch (e.getAction()) {
              case 0:
                x = e.getRawX();
                y = e.getRawY();
                left = v.getLeft() + params.x;
                top = params.y;
                moved = false;
                break;
              case 2:
                if (Math.hypot(dx, dy) > Main.dp(FloatClock.this, 5)) moved = true;
                if (moved) {
                  android.util.DisplayMetrics d = getResources().getDisplayMetrics();
                  params.x = Math.max(0, Math.min(d.widthPixels - v.getWidth(), left + (int) dx));
                  params.y = Math.max(0, Math.min(d.heightPixels - v.getHeight(), top + (int) dy));
                  wm.updateViewLayout(panel, params);
                }
                break;
              case 1:
                if (!moved) startActivity(open);
                else prefs.edit().putInt("x", params.x).putInt("y", params.y).apply();
                break;
            }
            return true;
          }
        });
    try {
      wm.addView(panel, params);
      active = true;
    } catch (RuntimeException ex) {
      panel = null;
      stopSelf();
      Toast.makeText(this, "Unable to display clock. Check overlay permission.", 1).show();
    }
    return START_STICKY;
  }

  public void onDestroy() {
    active = false;
    if (panel != null) wm.removeView(panel);
    super.onDestroy();
  }
}
