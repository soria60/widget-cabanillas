package es.cabanillas.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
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

    @Override
    public void onAppWidgetOptionsChanged(Context c, AppWidgetManager m, int id, Bundle opciones) {
        m.updateAppWidget(id, vista(c, alto(m, id)));
    }

    /** Pinta todos los widgets con los ultimos datos guardados. */
    static void pintar(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        for (int id : m.getAppWidgetIds(new ComponentName(c, Widget.class))) m.updateAppWidget(id, vista(c, alto(m, id)));
    }

    private static int alto(AppWidgetManager m, int id) {
        int dp = m.getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT);
        return dp > 0 ? dp : 174;
    }

    /** El widget para un alto en dp: si no cabe todo, se quitan filas y se reduce el titular. */
    static RemoteViews vista(Context c, int alto) {
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
        float letra = c.getResources().getConfiguration().fontScale;
        v.setViewVisibility(R.id.pie, alto < 44 + 104 * letra ? View.GONE : View.VISIBLE);
        v.setTextViewTextSize(R.id.cuando, TypedValue.COMPLEX_UNIT_SP, alto < 44 + 80 * letra ? 20 : 27);
        v.setViewVisibility(R.id.detalle, alto < 44 + 64 * letra ? View.GONE : View.VISIBLE);
        String json = Descarga.guardado(c);
        if (json != null) {
            try {
                Resumen r = Resumen.de(json, LocalDateTime.now(ZoneId.of("Europe/Madrid")));
                v.setTextViewText(R.id.cuando, r.cuando);
                v.setTextViewText(R.id.rival, r.rival);
                v.setTextViewText(R.id.detalle, r.detalle);
                v.setTextViewText(R.id.ultimo, r.ultimo);
                v.setTextViewText(R.id.letra, r.letra);
                v.setViewVisibility(R.id.letra, r.letra.isEmpty() ? View.GONE : View.VISIBLE);
                v.setInt(R.id.letra, "setBackgroundResource", "V".equals(r.letra) ? R.drawable.victoria
                        : "D".equals(r.letra) ? R.drawable.derrota : R.drawable.empate);
                v.setTextViewText(R.id.liga, r.liga);
                v.setViewVisibility(R.id.liga, r.liga.isEmpty() ? View.GONE : View.VISIBLE);
            } catch (JSONException | RuntimeException e) {
                v.setTextViewText(R.id.cuando, "Sin datos");
            }
        }
        int fijo = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        v.setOnClickPendingIntent(android.R.id.background,
                PendingIntent.getActivity(c, 0, new Intent(Intent.ACTION_VIEW, Uri.parse(WEB)), fijo));
        v.setOnClickPendingIntent(R.id.actualizar,
                PendingIntent.getBroadcast(c, 0, new Intent(c, Widget.class).setAction(ACTUALIZAR), fijo));
        return v;
    }
}
