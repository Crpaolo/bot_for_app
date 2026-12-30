package pe.carreraclara;

import android.Manifest;
import android.app.Activity;
import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.View;
import android.widget.*;
import java.text.DateFormat;
import java.util.Date;

public final class MainActivity extends Activity implements SharedPreferences.OnSharedPreferenceChangeListener {
    private static final int INK = Color.rgb(19, 43, 40), TEAL = Color.rgb(15, 107, 88);
    private LinearLayout page;
    private EditText minimum, origin, destination, example;
    private TextView result, status, last, response;
    private Button automatic;
    private SharedPreferences prefs;
    private static final String SAMPLE = "Oferta de viaje\nPago: S/ 24\nRecojo: 4 km\nViaje: 8 km\nOrigen: Lince\nDestino: San Isidro";

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = OfferListener.prefs(this);
        OfferListener.channel(this);
        getWindow().setStatusBarColor(INK);
        ScrollView scroll = new ScrollView(this);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(Color.rgb(245, 248, 246));
        page.setPadding(dp(22), dp(22), dp(22), dp(32));
        scroll.addView(page);
        setContentView(scroll);
        heading("Carrera Clara", 31);
        label("Evaluador de ofertas de Uber y Cabify", 16);
        heading("Plataformas del turno", 21);
        RadioGroup scope = new RadioGroup(this);
        scope.setOrientation(RadioGroup.HORIZONTAL);
        String chosen = prefs.getString("scope", "Ambas");
        for (String name : new String[]{"Ambas", "Cabify", "Uber"}) {
            RadioButton option = new RadioButton(this);
            option.setId(View.generateViewId());
            option.setText(name);
            scope.addView(option);
            if (name.equals(chosen)) scope.check(option.getId());
        }
        scope.setOnCheckedChangeListener((group, id) -> {
            RadioButton selected = group.findViewById(id);
            if (selected == null) return;
            OfferListener.stopWaiting();
            prefs.edit().putString("scope", selected.getText().toString()).apply();
            getSystemService(NotificationManager.class).cancelAll();
            refresh();
        });
        page.addView(scope);
        heading("Mis filtros", 21);
        minimum = field("Pago mínimo por km con recojo (S/)", prefs.getString("min", "2.00"), 101);
        minimum.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        origin = field("Distrito de origen (opcional)", prefs.getString("from", ""), 102);
        destination = field("Distrito de destino (opcional)", prefs.getString("to", ""), 103);
        button("Guardar filtros", v -> saveRules());
        heading("Probar una carrera", 21);
        label("Edita los datos del ejemplo. Usa el monto que recibiría el conductor.", 15);
        example = field("Texto de la oferta", SAMPLE, 104);
        example.setSingleLine(false);
        example.setMinLines(5);
        example.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        button("Evaluar con estos filtros", v -> {
            Evaluator.Rules r = currentRules();
            if (r != null) {
                Evaluator.Result evaluation = Evaluator.evaluate(example.getText().toString(), r);
                result.setText(evaluation.text);
                result.setTextColor(evaluation.state == Evaluator.State.MATCH ? TEAL : INK);
            }
        });
        result = label("", 17);
        result.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        heading("Ofertas en el teléfono", 21);
        label("Android concede acceso general a las notificaciones. Carrera Clara procesa solo las de Uber Driver y Cabify Driver, en el teléfono. Guarda el último resultado sin el texto original.", 15);
        Switch active = new Switch(this);
        active.setText("Evaluar ofertas");
        active.setTextSize(17);
        active.setMinHeight(dp(50));
        active.setChecked(prefs.getBoolean("active", false));
        active.setOnCheckedChangeListener((b, checked) -> {
            prefs.edit().putBoolean("active", checked).apply();
            if (!checked) {
                OfferListener.stopWaiting();
                getSystemService(NotificationManager.class).cancelAll();
            }
            refresh();
        });
        page.addView(active);
        button("Acceso a notificaciones", v -> startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
        button("Configurar avisos de resultados", v -> {
            if (Build.VERSION.SDK_INT >= 33 && !getSystemService(NotificationManager.class).areNotificationsEnabled()
                    && (!prefs.getBoolean("asked", false) || shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS))) {
                prefs.edit().putBoolean("asked", true).apply();
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 7);
            } else {
                startActivity(new Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName()).putExtra(Settings.EXTRA_CHANNEL_ID, OfferListener.CHANNEL));
            }
        });
        label("La lectura de pantalla es opcional. El servicio de accesibilidad lee el texto y los botones visibles de las plataformas seleccionadas. Con la búsqueda activa puede pulsar Aceptar. Los datos se procesan en el teléfono.", 15);
        button("Configurar lectura de pantalla", v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        status = label("", 15);
        last = label("", 15);
        heading("Búsqueda automática", 21);
        label("Activa la búsqueda cuando estés libre. Si otro conductor se lleva el viaje y la plataforma lo confirma, la búsqueda continúa. Tras una asignación, vuelve a activarla al terminar. Si aceptas manualmente, detén la búsqueda.", 15);
        automatic = button("Iniciar búsqueda", v -> {
            if (OfferListener.armed() || OfferListener.next.pending()) {
                OfferListener.stopWaiting();
            } else {
                Evaluator.Rules r = currentRules();
                if (r == null) return;
                save(r);
                if (!OfferListener.waitForNext(this))
                    Toast.makeText(this, "Activa Evaluar ofertas y conecta la lectura de pantalla o notificaciones.", Toast.LENGTH_LONG).show();
            }
            refresh();
        });
        response = label("", 16);
    }
    private int dp(int n) { return (int)(getResources().getDisplayMetrics().density * n + 0.5f); }
    private TextView label(String value, int size) {
        TextView t = new TextView(this);
        t.setText(value); t.setTextSize(size); t.setTextColor(INK);
        t.setPadding(0, dp(5), 0, dp(4)); page.addView(t);
        return t;
    }
    private void heading(String name, int size) {
        TextView t = label(name, size);
        t.setPadding(0, dp(15), 0, dp(2));
        t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
    }
    private EditText field(String name, String value, int id) {
        TextView caption = label(name, 15);
        EditText e = new EditText(this);
        e.setId(id); caption.setLabelFor(id); e.setSingleLine(true); e.setText(value);
        e.setTextSize(17); page.addView(e); return e;
    }
    private Button button(String title, View.OnClickListener listener) {
        Button b = new Button(this);
        b.setAllCaps(false); b.setText(title); b.setTextColor(TEAL);
        b.setOnClickListener(listener); page.addView(b); return b;
    }
    private Evaluator.Rules currentRules() {
        try {
            return new Evaluator.Rules(minimum.getText().toString(), origin.getText().toString().trim(),
                    destination.getText().toString().trim());
        } catch (IllegalArgumentException e) {
            minimum.setError(e.getMessage()); minimum.requestFocus(); return null;
        }
    }
    private void saveRules() {
        Evaluator.Rules r = currentRules();
        if (r == null) return;
        save(r);
        Toast.makeText(this, "Filtros guardados", Toast.LENGTH_SHORT).show();
    }
    private void save(Evaluator.Rules r) {
        prefs.edit().putString("min", r.minimum.toPlainString()).putString("from", r.origin)
                .putString("to", r.destination).apply();
        getSystemService(NotificationManager.class).cancelAll();
    }
    private void refresh() {
        if (status == null) return;
        NotificationManager nm = getSystemService(NotificationManager.class);
        boolean read = nm.isNotificationListenerAccessGranted(new ComponentName(this, OfferListener.class));
        android.app.NotificationChannel ch = nm.getNotificationChannel(OfferListener.CHANNEL);
        boolean alerts = nm.areNotificationsEnabled() && ch != null && ch.getImportance() > 0;
        status.setText("Evaluación " + (prefs.getBoolean("active", false) ? "activa" : "en pausa")
                + " · Lectura " + (read ? "permitida" : "pendiente") + " · Pantalla " + (CardReader.ready ? "conectada" : "inactiva")
                + " · Avisos " + (alerts ? "activos" : "pendientes"));
        if (automatic != null && response != null) {
            boolean waiting = OfferListener.armed();
            boolean pending = OfferListener.next.pending();
            automatic.setText(waiting || pending ? "Detener búsqueda" : "Iniciar búsqueda");
            long sent = prefs.getLong("attemptTime", 0);
            String previous = sent == 0 ? "" : "\nÚltimo intento · " +
                    DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(new Date(sent))
                    + "\n" + prefs.getString("lastAttempt", "");
            response.setText((waiting ? "Esperando una oferta compatible." : pending ? "Esperando resultado. Si no aparece, verifica en la plataforma antes de reiniciar." : "Búsqueda en pausa.") + previous);
        }
        long when = prefs.getLong("lastTime", 0);
        last.setText(when == 0 ? "Aún no se ha procesado un aviso de las plataformas." :
                "Último aviso · " + DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(new Date(when))
                        + "\n" + prefs.getString("last", ""));
    }
    @Override protected void onResume() {
        super.onResume(); prefs.registerOnSharedPreferenceChangeListener(this); refresh();
    }
    @Override protected void onPause() {
        prefs.unregisterOnSharedPreferenceChangeListener(this); super.onPause();
    }
    @Override public void onSharedPreferenceChanged(SharedPreferences p, String key) { refresh(); }
    @Override public void onRequestPermissionsResult(int request, String[] permissions, int[] grants) {
        super.onRequestPermissionsResult(request, permissions, grants); refresh();
    }
}
