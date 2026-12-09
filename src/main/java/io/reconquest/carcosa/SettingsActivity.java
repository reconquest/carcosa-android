package io.reconquest.carcosa;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import io.reconquest.carcosa.lib.Carcosa;

public class SettingsActivity extends AppCompatActivity {
  private SharedPreferences preferences;
  private UI ui;
  private Session session;

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);

    setContentView(R.layout.settings);
    EdgeToEdge.apply(findViewById(R.id.toolbar_wrapper));

    ui = new UI(this);

    session = new Session(this, (Carcosa) getIntent().getSerializableExtra("carcosa"), null);

    loadPreferences();

    ui.hide(R.id.settings_saved);
    ui.onEdit(R.id.session_ttl, (chars, start, count, after) -> ui.hide(R.id.settings_saved));
    ui.onClick(R.id.save, (View v) -> {
      updatePreferences();
    });

    Toolbar toolbar = (Toolbar) findViewById(R.id.toolbar_settings);
    toolbar.setTitle("Settings");
    setSupportActionBar(toolbar);
    getSupportActionBar().setDisplayHomeAsUpEnabled(true);
  }

  @Override
  protected void onPause() {
    super.onPause();
    session.onPause();
  }

  @Override
  protected void onResume() {
    super.onResume();
    session.onResume();
  }

  private void loadPreferences() {
    preferences = getBaseContext()
        .getSharedPreferences(getBaseContext().getPackageName(), Context.MODE_PRIVATE);

    ui.text(R.id.session_ttl, Long.toString(preferences.getLong(
        CarcosaApplication.SESSION_TTL_KEY, CarcosaApplication.SESSION_TTL_VALUE_DEFAULT)));
  }

  private void updatePreferences() {
    String sessionTTL = ui.text(R.id.session_ttl);

    long seconds;
    try {
      seconds = Long.parseLong(sessionTTL);
    } catch (NumberFormatException e) {
      ((EditText) findViewById(R.id.session_ttl)).setError("Enter a timeout in whole seconds.");
      return;
    }

    preferences.edit().putLong(CarcosaApplication.SESSION_TTL_KEY, seconds).apply();
    ui.show(R.id.settings_saved);
  }
}
