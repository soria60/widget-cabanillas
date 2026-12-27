package es.cabanillas.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.RemoteViews;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.json.JSONException;

public class Widget extends AppWidgetProvider {
    private static final String WEB = "https://soria60.github.io/sp-cabanillas/";
    private static final String ACTUALIZAR = "es.cabanillas.widget.ACTUALIZAR";

    @Override
    public void onReceive(Context c, Intent i) {
        if (ACTUALIZAR.equals(i.getAction())) Descarga.ahora(c);
        else super.onReceive(c, i);
    }

    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        pintar(c);
        Descarga.programar(c);
        if (Descarga.guardado(c) == null) Descarga.ahora(c);
    }

    @Override
    public void onDisabled(Context c) {
        Descarga.parar(c);
    }

    /** Pinta todos los widgets con los ultimos datos guardados. */
    static void pintar(Context c) {
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
        String json = Descarga.guardado(c);
        if (json != null) {
            try {
                Resumen r = Resumen.de(json, LocalDateTime.now(ZoneId.of("Europe/Madrid")));
                v.setTextViewText(R.id.cuando, r.cuando);
                v.setTextViewText(R.id.rival, r.rival);
                v.setTextViewText(R.id.detalle, r.detalle);
                v.setTextViewText(R.id.ultimo, r.ultimo);
            } catch (JSONException | RuntimeException e) {
                v.setTextViewText(R.id.cuando, "Sin datos");
            }
        }
        int fijo = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        v.setOnClickPendingIntent(android.R.id.background,
                PendingIntent.getActivity(c, 0, new Intent(Intent.ACTION_VIEW, Uri.parse(WEB)), fijo));
        v.setOnClickPendingIntent(R.id.actualizar,
                PendingIntent.getBroadcast(c, 0, new Intent(c, Widget.class).setAction(ACTUALIZAR), fijo));
        AppWidgetManager.getInstance(c).updateAppWidget(new ComponentName(c, Widget.class), v);
    }
}
