package pe.carreraclara;

import static pe.carreraclara.TurnLayout.*;

import android.Manifest;
import android.app.Activity;
import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.View;
import android.widget.*;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class MainActivity extends Activity
    implements SharedPreferences.OnSharedPreferenceChangeListener {
  private static final String SAMPLE =
      "Oferta de viaje\nPago: S/ 24\nRecojo: 4 km\nViaje: 8 km\nOrigen: Lince\nDestino: San Isidro";
  private static final String[] TABS = {"Turno", "Filtros", "Ajustes"},
      SCOPES = {"Ambas", "Cabify", "Uber"};
  private static final int[] ICONS = {
    R.drawable.ic_turn, R.drawable.ic_filters, R.drawable.ic_settings
  };
  private final Button[] tabs = new Button[3], scopes = new Button[3];
  private TurnLayout ui;
  private SharedPreferences prefs;
  private ViewFlipper pages;
  private TextView stateTitle,
      stateDetail,
      rate,
      zones,
      latest,
      attempt,
      timing,
      access,
      simulation;
  private Button automatic, demoToggle;
  private LinearLayout demoBody;
  private EditText minimum, origin, destination, example;
  private Switch active;
  private final Runnable paint = this::refresh;

  @Override
  public void onCreate(Bundle state) {
    super.onCreate(state);
    ui = new TurnLayout(this);
    prefs = OfferListener.prefs(this);
    OfferListener.channel(this);
    LinearLayout root = ui.column();
    root.setBackgroundColor(PAPER);
    root.setFocusableInTouchMode(true);
    LinearLayout brand = ui.row(root);
    ui.pad(brand, 20, 10);
    ImageView mark = new ImageView(this);
    mark.setBackground(ui.shape(DARK, 10, 0));
    mark.setImageResource(R.drawable.ic_road);
    mark.setColorFilter(MINT);
    ui.pad(mark, 6, 6);
    brand.addView(mark, ui.dp(32), ui.dp(32));
    TextView wordmark = ui.text("Carrera Clara", 19, INK, true);
    wordmark.setPadding(ui.dp(9), 0, 0, 0);
    ui.flex(brand, wordmark);
    TextView date =
        ui.text(
            new SimpleDateFormat("d MMM", new Locale("es", "PE")).format(new Date()),
            14,
            MUTED,
            false);
    brand.addView(date);
    pages = new ViewFlipper(this);
    root.addView(pages, new LinearLayout.LayoutParams(-1, 0, 1));
    buildTurn(page());
    buildFilters(page());
    buildSettings(page());
    LinearLayout nav = ui.row(root);
    nav.setBackgroundColor(WHITE);
    ui.pad(nav, 8, 4);
    for (int i = 0; i < tabs.length; i++) {
      final int index = i;
      tabs[i] = ui.button(TABS[i], v -> open(index));
      tabs[i].setTextSize(13);
      ui.flex(nav, tabs[i]);
    }
    setContentView(root);
    if (state != null && state.getBoolean("demo")) toggleDemo();
    open(state == null ? 0 : state.getInt("tab"));
  }

  private LinearLayout page() {
    ScrollView scroll = new ScrollView(this);
    scroll.setFillViewport(true);
    pages.addView(scroll);
    LinearLayout col = ui.column();
    ui.pad(col, 18, 12);
    scroll.addView(col);
    return col;
  }

  private void open(int index) {
    pages.setDisplayedChild(index);
    for (int i = 0; i < tabs.length; i++) {
      boolean selected = i == index;
      int fg = selected ? GREEN : MUTED;
      ui.style(tabs[i], selected ? SOFT : WHITE, fg, 14);
      ui.icon(tabs[i], ICONS[i], fg);
      tabs[i].setSelected(selected);
    }
  }

  private void title(LinearLayout p, String title) {
    ui.line(p, title, 27, INK, true);
    ui.gap(p, 14);
  }

  private void buildTurn(LinearLayout p) {
    title(p, "Mi turno");
    LinearLayout hero = ui.card(p, DARK);
    TextView eyebrow = ui.line(hero, "BÚSQUEDA AUTOMÁTICA", 11, MINT, true);
    eyebrow.setLetterSpacing(0.1f);
    LinearLayout head = ui.row(hero);
    stateTitle = ui.text("", 30, WHITE, true);
    ui.flex(head, stateTitle);
    ImageView route = new ImageView(this);
    route.setImageResource(R.drawable.route_signal);
    head.addView(route, ui.dp(72), ui.dp(60));
    stateDetail = ui.line(hero, "", 14, 0xffd2e8dc, false);
    ui.gap(hero, 15);
    automatic = ui.addButton(hero, "Iniciar búsqueda", v -> toggleSearch());
    ui.style(automatic, MINT, INK, 14);
    ui.gap(p, 14);
    LinearLayout settings = ui.card(p, WHITE);
    ui.line(settings, "Plataformas del turno", 16, INK, true);
    ui.gap(settings, 10);
    LinearLayout segment = ui.row(settings);
    segment.setBackground(ui.shape(PAPER, 14, BORDER));
    ui.pad(segment, 3, 3);
    for (int i = 0; i < scopes.length; i++) {
      String name = SCOPES[i];
      scopes[i] = ui.button(name, v -> selectScope(name));
      ui.flex(segment, scopes[i]);
    }
    ui.gap(settings, 16);
    LinearLayout metric = ui.row(settings);
    LinearLayout values = ui.column();
    ui.flex(metric, values);
    ui.line(values, "Mínimo por km", 13, MUTED, false);
    rate = ui.line(values, "", 25, INK, true);
    metric.addView(ui.button("Editar filtros", v -> open(1)));
    ui.gap(settings, 6);
    zones = ui.line(settings, "", 14, MUTED, false);
    ui.gap(p, 16);
    ui.line(p, "Última actividad", 18, INK, true);
    ui.gap(p, 8);
    LinearLayout activity = ui.card(p, WHITE);
    latest = ui.line(activity, "", 15, INK, false);
    attempt = ui.line(activity, "", 14, MUTED, false);
    timing = ui.line(activity, "", 13, GREEN, true);
  }

  private void buildFilters(LinearLayout p) {
    title(p, "Filtros");
    LinearLayout box = ui.card(p, WHITE);
    minimum = ui.field(box, "Mínimo por kilómetro (S/)", prefs.getString("min", "2.00"), 101);
    minimum.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
    ui.gap(box, 6);
    ui.line(box, "Incluye el recorrido hasta el pasajero.", 13, MUTED, false);
    ui.gap(box, 16);
    origin = ui.field(box, "Distrito de origen", prefs.getString("from", ""), 102);
    origin.setHint("Cualquier distrito");
    ui.gap(box, 12);
    destination = ui.field(box, "Distrito de destino", prefs.getString("to", ""), 103);
    destination.setHint("Cualquier distrito");
    ui.gap(box, 16);
    Button save =
        ui.addButton(
            box,
            "Guardar filtros",
            v -> {
              Evaluator.Rules r = draft();
              if (r == null) return;
              save(r);
              Toast.makeText(this, "Filtros guardados", Toast.LENGTH_SHORT).show();
            });
    ui.style(save, DARK, WHITE, 14);
    ui.gap(p, 14);
    demoToggle = ui.addButton(p, "Abrir simulador de oferta", v -> toggleDemo());
    demoBody = ui.card(p, WHITE);
    demoBody.setVisibility(View.GONE);
    example = ui.field(demoBody, "Oferta de ejemplo", SAMPLE, 104);
    example.setSingleLine(false);
    example.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
    example.setMinLines(5);
    ui.gap(demoBody, 10);
    ui.addButton(
        demoBody,
        "Evaluar ejemplo",
        v -> {
          Evaluator.Rules r = draft();
          if (r == null) return;
          Evaluator.Result value = Evaluator.evaluate(example.getText().toString(), r);
          simulation.setText(value.text);
          simulation.setTextColor(value.state == Evaluator.State.MATCH ? GREEN : INK);
        });
    simulation = ui.line(demoBody, "", 16, INK, true);
    simulation.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
  }

  private void toggleDemo() {
    boolean show = demoBody.getVisibility() != View.VISIBLE;
    demoBody.setVisibility(show ? View.VISIBLE : View.GONE);
    demoToggle.setText(show ? "Cerrar simulador" : "Abrir simulador de oferta");
  }

  private void buildSettings(LinearLayout p) {
    title(p, "Ajustes");
    LinearLayout evaluation = ui.card(p, WHITE);
    active = new Switch(this);
    active.setText("Evaluar ofertas");
    active.setTextColor(INK);
    active.setTextSize(17);
    active.setMinHeight(ui.dp(48));
    active.setChecked(prefs.getBoolean("active", false));
    evaluation.addView(active);
    active.setOnCheckedChangeListener(
        (b, on) -> {
          if (!on) {
            OfferListener.stopWaiting();
            getSystemService(NotificationManager.class).cancelAll();
          }
          prefs.edit().putBoolean("active", on).apply();
          refresh();
        });
    ui.line(
        evaluation,
        "Puedes evaluar ofertas con la búsqueda automática en pausa.",
        14,
        MUTED,
        false);
    ui.gap(p, 14);
    LinearLayout accessBox = ui.card(p, WHITE);
    ui.line(accessBox, "Accesos del teléfono", 18, INK, true);
    ui.gap(accessBox, 8);
    ui.line(
        accessBox,
        "Elige cómo leer las ofertas. La lectura de pantalla usa accesibilidad para leer la tarjeta"
            + " visible y pulsar Aceptar cuando activas la búsqueda. La lectura de notificaciones"
            + " requiere acceso general. Carrera Clara procesa localmente las plataformas"
            + " seleccionadas.",
        14,
        MUTED,
        false);
    ui.gap(accessBox, 12);
    access = ui.line(accessBox, "", 14, GREEN, true);
    ui.gap(accessBox, 12);
    ui.addButton(
        accessBox,
        "Lectura de pantalla",
        v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
    ui.gap(accessBox, 6);
    ui.addButton(
        accessBox,
        "Lectura de notificaciones",
        v -> startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
    ui.gap(accessBox, 6);
    ui.addButton(accessBox, "Avisos de resultados", v -> configureAlerts());
  }

  private void configureAlerts() {
    if (Build.VERSION.SDK_INT >= 33
        && !getSystemService(NotificationManager.class).areNotificationsEnabled()
        && (!prefs.getBoolean("asked", false)
            || shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS))) {
      prefs.edit().putBoolean("asked", true).apply();
      requestPermissions(new String[] {Manifest.permission.POST_NOTIFICATIONS}, 7);
    } else {
      startActivity(
          new Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
              .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName())
              .putExtra(Settings.EXTRA_CHANNEL_ID, OfferListener.CHANNEL));
    }
  }

  private void selectScope(String name) {
    if (name.equals(prefs.getString("scope", "Ambas"))) return;
    OfferListener.stopWaiting();
    prefs.edit().putString("scope", name).apply();
    getSystemService(NotificationManager.class).cancelAll();
    refresh();
  }

  private Evaluator.Rules draft() {
    try {
      return new Evaluator.Rules(
          minimum.getText().toString(),
          origin.getText().toString().trim(),
          destination.getText().toString().trim());
    } catch (IllegalArgumentException e) {
      open(1);
      minimum.setError(e.getMessage());
      minimum.requestFocus();
      return null;
    }
  }

  private void save(Evaluator.Rules r) {
    prefs
        .edit()
        .putString("min", r.minimum.toPlainString())
        .putString("from", r.origin)
        .putString("to", r.destination)
        .apply();
    getSystemService(NotificationManager.class).cancelAll();
    refresh();
  }

  private void toggleSearch() {
    if (OfferListener.armed() || OfferListener.next.pending()) OfferListener.stopWaiting();
    else {
      if (!OfferListener.waitForNext(this)) {
        open(2);
        Toast.makeText(
                this, "Activa Evaluar ofertas y habilita un acceso de lectura.", Toast.LENGTH_LONG)
            .show();
      }
    }
    refresh();
  }

  private static String clock(long when) {
    return DateFormat.getTimeInstance(DateFormat.SHORT).format(new Date(when));
  }

  private void refresh() {
    if (access == null) return;
    boolean waiting = OfferListener.armed(), pending = OfferListener.next.pending();
    stateTitle.setText(waiting ? "Buscando" : pending ? "En espera" : "En pausa");
    stateDetail.setText(
        waiting
            ? "Esperando una oferta que cumpla tus filtros."
            : pending
                ? "Intento realizado. Verifica la asignación en la plataforma."
                : "Inicia la búsqueda cuando estés libre.");
    automatic.setText(waiting || pending ? "Detener búsqueda" : "Iniciar búsqueda");
    String scope = prefs.getString("scope", "Ambas");
    for (int i = 0; i < scopes.length; i++) {
      boolean selected = SCOPES[i].equals(scope);
      scopes[i].setSelected(selected);
      ui.style(scopes[i], selected ? DARK : PAPER, selected ? WHITE : MUTED, 11);
    }
    String from = prefs.getString("from", ""), to = prefs.getString("to", "");
    rate.setText("S/ " + prefs.getString("min", "2.00").replace('.', ','));
    zones.setText(
        from.isEmpty() && to.isEmpty()
            ? "Todos los distritos"
            : (from.isEmpty() ? "Cualquier origen" : from)
                + " → "
                + (to.isEmpty() ? "Cualquier destino" : to));
    long latestAt = prefs.getLong("lastTime", 0), triedAt = prefs.getLong("attemptTime", 0);
    latest.setText(
        latestAt == 0
            ? "Aquí aparecerá la primera oferta evaluada."
            : clock(latestAt) + " · " + prefs.getString("last", ""));
    attempt.setVisibility(triedAt == 0 ? View.GONE : View.VISIBLE);
    if (triedAt != 0) {
      attempt.setPadding(0, ui.dp(10), 0, 0);
      attempt.setText(clock(triedAt) + " · " + prefs.getString("lastAttempt", ""));
    }
    long micros = prefs.getLong("dispatchMicros", -1);
    timing.setVisibility(micros < 0 ? View.GONE : View.VISIBLE);
    if (micros >= 0) {
      timing.setPadding(0, ui.dp(8), 0, 0);
      timing.setText(
          String.format(
              new Locale("es", "PE"), "Último intento · %.1f ms hasta el envío", micros / 1000.0));
    }
  }

  private void refreshAccess() {
    NotificationManager nm = getSystemService(NotificationManager.class);
    boolean read =
        nm.isNotificationListenerAccessGranted(new ComponentName(this, OfferListener.class));
    android.app.NotificationChannel channel = nm.getNotificationChannel(OfferListener.CHANNEL);
    boolean alerts = nm.areNotificationsEnabled() && channel != null && channel.getImportance() > 0;
    access.setText(
        "Pantalla "
            + (CardReader.ready ? "conectada" : "inactiva")
            + " · Notificaciones "
            + (read ? "habilitadas" : "inactivas")
            + " · Avisos "
            + (alerts ? "activos" : "inactivos"));
  }

  @Override
  protected void onResume() {
    super.onResume();
    prefs.registerOnSharedPreferenceChangeListener(this);
    refreshAccess();
    refresh();
  }

  @Override
  protected void onPause() {
    prefs.unregisterOnSharedPreferenceChangeListener(this);
    pages.removeCallbacks(paint);
    super.onPause();
  }

  @Override
  public void onSharedPreferenceChanged(SharedPreferences p, String key) {
    pages.removeCallbacks(paint);
    pages.post(paint);
  }

  @Override
  public void onRequestPermissionsResult(int req, String[] perm, int[] grants) {
    super.onRequestPermissionsResult(req, perm, grants);
    refreshAccess();
  }

  @Override
  protected void onSaveInstanceState(Bundle out) {
    super.onSaveInstanceState(out);
    out.putInt("tab", pages.getDisplayedChild());
    out.putBoolean("demo", demoBody.getVisibility() == View.VISIBLE);
  }
}
