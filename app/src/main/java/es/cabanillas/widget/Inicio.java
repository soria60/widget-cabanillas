package es.cabanillas.widget;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.os.Bundle;
import android.view.View;

/** Una sola pantalla, con el boton que pone el widget. */
public class Inicio extends Activity {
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
}
