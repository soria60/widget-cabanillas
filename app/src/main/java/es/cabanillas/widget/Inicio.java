package es.cabanillas.widget;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;

/** Una sola pantalla: como queda el widget y el boton que lo pone. */
public class Inicio extends Activity {
    private final SharedPreferences.OnSharedPreferenceChangeListener alCambiar = (s, k) -> runOnUiThread(this::mostrar);

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.inicio);
        AppWidgetManager m = getSystemService(AppWidgetManager.class);
        View poner = findViewById(R.id.poner);
        if (m.isRequestPinAppWidgetSupported()) {
            poner.setOnClickListener(v -> m.requestPinAppWidget(new ComponentName(this, Widget.class), null, null));
        } else {
            poner.setVisibility(View.GONE);
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        getSharedPreferences("datos", MODE_PRIVATE).registerOnSharedPreferenceChangeListener(alCambiar);
        mostrar();
        // Al abrir la app se bajan al momento; si no hay red, queda pedido para cuando la haya
        Context app = getApplicationContext();
        new Thread(() -> {
            if (!Descarga.traer(app)) Descarga.ahora(app);
        }).start();
    }

    @Override
    protected void onStop() {
        getSharedPreferences("datos", MODE_PRIVATE).unregisterOnSharedPreferenceChangeListener(alCambiar);
        super.onStop();
    }

    private void mostrar() {
        FrameLayout hueco = findViewById(R.id.muestra);
        int alto = getIntent().getIntExtra("alto", 174);
        hueco.getLayoutParams().height = Math.round(alto * getResources().getDisplayMetrics().density);
        hueco.removeAllViews();
        hueco.addView(Widget.vista(this, 0, alto).apply(this, hueco));
    }
}
