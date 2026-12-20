package dev.orbit.floatclock;

import android.app.*;
import android.content.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.*;

public class Main extends Activity {
  static final int mint = 0xff88f3cf, navy = 0xff101827;
  SharedPreferences prefs;
  TextClock face;
  TextView place;
  boolean pending;
  Intent service;

  static int dp(Context c, int n) {
    return Math.round(n * c.getResources().getDisplayMetrics().density);
  }

  static GradientDrawable box(int color, float r) {
    GradientDrawable b = new GradientDrawable();
    b.setColor(color);
    b.setCornerRadius(r);
    return b;
  }

  static String city(String zone) {
    return zone.substring(zone.lastIndexOf('/') + 1).replace('_', ' ');
  }

  public void onCreate(Bundle state) {
    super.onCreate(state);
    prefs = getSharedPreferences("clock", 0);
    service = new Intent(this, FloatClock.class);
    final LinearLayout page = new LinearLayout(this);
    page.setOrientation(1);
    page.setBackgroundColor(navy);
    final int p = dp(this, 18);
    page.setPadding(p, p, p, p);
    page.setOnApplyWindowInsetsListener(
        new View.OnApplyWindowInsetsListener() {
          public WindowInsets onApplyWindowInsets(View v, WindowInsets i) {
            page.setPadding(
                p, p + i.getSystemWindowInsetTop(), p, p + i.getSystemWindowInsetBottom());
            return i;
          }
        });
    setContentView(page);
    TextView title = new TextView(this);
    title.setText("O R B I T    /    WORLD CLOCK");
    title.setTextColor(mint);
    title.setTextSize(13);
    page.addView(title);
    face = new TextClock(this);
    face.setTextSize(43);
    face.setGravity(17);
    page.addView(face);
    place = new TextView(this);
    place.setGravity(17);
    place.setTextColor(mint);
    place.setTextSize(18);
    place.setPadding(0, 0, 0, p);
    page.addView(place);
    LinearLayout row = new LinearLayout(this);
    page.addView(row);
    Button start = new Button(this);
    start.setText("Show clock");
    start.setTextColor(navy);
    start.setBackground(box(mint, p));
    row.addView(start, new LinearLayout.LayoutParams(0, dp(this, 50), 2));
    Button stop = new Button(this);
    stop.setText("Stop");
    row.addView(stop, new LinearLayout.LayoutParams(0, dp(this, 50), 1));
    stop.setOnClickListener(
        new View.OnClickListener() {
          public void onClick(View v) {
            stopService(service);
          }
        });
    start.setOnClickListener(
        new View.OnClickListener() {
          public void onClick(View v) {
            if (Settings.canDrawOverlays(Main.this)) {
              showClock();
              return;
            }
            pending = true;
            Toast.makeText(
                    Main.this, "Allow Orbit Clock to display over other apps, then go back.", 1)
                .show();
            startActivity(
                new Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())));
          }
        });
    TextView hint = new TextView(this);
    hint.setText("Drag to move  •  Tap the clock for settings");
    hint.setGravity(17);
    hint.setPadding(0, p / 2, 0, p / 2);
    page.addView(hint);
    EditText search = new EditText(this);
    search.setSingleLine();
    search.setHint("Search country or city");
    page.addView(search);
    final TreeMap<String, String> zones = new TreeMap<String, String>();
    for (String code : Locale.getISOCountries()) {
      String country = new Locale("", code).getDisplayCountry(Locale.ENGLISH);
      for (String id :
          android.icu.util.TimeZone.getAvailableIDs(
              android.icu.util.TimeZone.SystemTimeZoneType.CANONICAL_LOCATION, code, null))
        zones.put(country + "  ·  " + city(id), id);
    }
    zones.put("UTC", "UTC");
    final ArrayAdapter<String> adapter =
        new ArrayAdapter<String>(
            this, android.R.layout.simple_list_item_1, new ArrayList<String>(zones.keySet()));
    ListView list = new ListView(this);
    list.setAdapter(adapter);
    page.addView(list, new LinearLayout.LayoutParams(-1, 0, 1));
    search.addTextChangedListener(
        new TextWatcher() {
          public void beforeTextChanged(CharSequence s, int a, int b, int c) {}

          public void onTextChanged(CharSequence s, int a, int b, int c) {
            adapter.getFilter().filter(s);
          }

          public void afterTextChanged(Editable e) {}
        });
    list.setOnItemClickListener(
        new AdapterView.OnItemClickListener() {
          public void onItemClick(AdapterView<?> a, View v, int pos, long key) {
            prefs.edit().putString("zone", zones.get(adapter.getItem(pos))).apply();
            refresh();
            if (FloatClock.active && Settings.canDrawOverlays(Main.this))
              startForegroundService(service);
          }
        });
    page.setFocusableInTouchMode(true);
    page.requestFocus();
    refresh();
  }

  void refresh() {
    String z = prefs.getString("zone", "Europe/London");
    face.setTimeZone(z);
    place.setText(city(z));
  }

  void showClock() {
    startForegroundService(service);
    moveTaskToBack(true);
  }

  protected void onResume() {
    super.onResume();
    if (pending) {
      pending = false;
      if (Settings.canDrawOverlays(this)) showClock();
    }
  }
}
