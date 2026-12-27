package es.cabanillas.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import org.json.JSONException;

public class Widget extends AppWidgetProvider {
    private static final String WEB = "https://soria60.github.io/sp-cabanillas/";
    private static final String ACTUALIZAR = "es.cabanillas.widget.ACTUALIZAR";
    private static final String CAMBIAR = "es.cabanillas.widget.CAMBIAR";

    @Override
    public void onReceive(Context c, Intent i) {
        if (ACTUALIZAR.equals(i.getAction())) Descarga.ahora(c);
        else if (CAMBIAR.equals(i.getAction())) cambiar(c, i.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 0));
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
        m.updateAppWidget(id, vista(c, id, alto(m, id)));
    }

    @Override
    public void onDeleted(Context c, int[] ids) {
        SharedPreferences.Editor e = pantallas(c).edit();
        for (int id : ids) e.remove(String.valueOf(id));
        e.apply();
    }

    /** Que ensena cada widget: true, la clasificacion; false, el partido. */
    private static SharedPreferences pantallas(Context c) {
        return c.getSharedPreferences("pantallas", Context.MODE_PRIVATE);
    }

    private void cambiar(Context c, int id) {
        if (id == 0) return;
        String k = String.valueOf(id);
        pantallas(c).edit().putBoolean(k, !pantallas(c).getBoolean(k, false)).commit();
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        m.updateAppWidget(id, vista(c, id, alto(m, id)));
        if (!pantallas(c).getBoolean(k, false)) return;
        // La lista tarda un instante en llenarse; despues se baja hasta el Cabanillas
        PendingResult espera = goAsync();
        Handler h = new Handler(Looper.getMainLooper());
        h.postDelayed(() -> bajar(c, m, id), 500);
        h.postDelayed(() -> {
            bajar(c, m, id);
            espera.finish();
        }, 1500);
    }

    /** Baja la lista hasta que se vea el Cabanillas. */
    private static void bajar(Context c, AppWidgetManager m, int id) {
        if (!pantallas(c).getBoolean(String.valueOf(id), false)) return;
        try {
            RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.tabla);
            List<Resumen.Fila> filas = Resumen.tabla(Descarga.guardado(c));
            for (Resumen.Fila f : filas) {
                if (Resumen.EQUIPO.equals(f.equipo)) v.setScrollPosition(R.id.tabla, Math.min(filas.size() - 1, f.puesto));
            }
            m.partiallyUpdateAppWidget(id, v);
        } catch (JSONException e) {
            Log.w("Cabanillas", "Datos raros", e);
        }
    }

    /** Pinta todos los widgets con los ultimos datos guardados. */
    static void pintar(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        int[] ids = m.getAppWidgetIds(new ComponentName(c, Widget.class));
        for (int id : ids) m.updateAppWidget(id, vista(c, id, alto(m, id)));
        m.notifyAppWidgetViewDataChanged(ids, R.id.tabla);
    }

    private static int alto(AppWidgetManager m, int id) {
        int dp = m.getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT);
        return dp > 0 ? dp : 174;
    }

    /** El widget para un alto en dp: si no cabe todo, se quitan filas y se reduce el titular. */
    static RemoteViews vista(Context c, int id, int alto) {
        String json = Descarga.guardado(c);
        if (json != null && pantallas(c).getBoolean(String.valueOf(id), false)) return tabla(c, id);
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
        float letra = c.getResources().getConfiguration().fontScale;
        boolean bajo = alto < 44 + 104 * letra;
        v.setViewVisibility(R.id.pie, bajo ? View.GONE : View.VISIBLE);
        v.setTextViewTextSize(R.id.cuando, TypedValue.COMPLEX_UNIT_SP, alto < 44 + 80 * letra ? 20 : 27);
        v.setViewVisibility(R.id.detalle, alto < 44 + 64 * letra ? View.GONE : View.VISIBLE);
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
                v.setTextViewText(R.id.liga, r.liga + "  ›");
                v.setViewVisibility(R.id.liga, r.liga.isEmpty() ? View.GONE : View.VISIBLE);
            } catch (JSONException | RuntimeException e) {
                v.setTextViewText(R.id.cuando, "Sin datos");
            }
        }
        PendingIntent cambiar = pulsar(c, CAMBIAR, id);
        v.setOnClickPendingIntent(R.id.liga, cambiar);
        if (bajo) { // sin la fila de abajo, a la tabla se va por el boton de la cabecera
            v.setImageViewResource(R.id.actualizar, R.drawable.lista);
            v.setContentDescription(R.id.actualizar, c.getString(R.string.clasificacion));
        }
        v.setOnClickPendingIntent(R.id.actualizar, bajo ? cambiar : pulsar(c, ACTUALIZAR, id));
        v.setOnClickPendingIntent(android.R.id.background, web(c));
        return v;
    }

    private static RemoteViews tabla(Context c, int id) {
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.tabla);
        v.setRemoteAdapter(R.id.tabla, new Intent(c, Tabla.class).setData(Uri.parse("tabla:" + id)));
        v.setOnClickPendingIntent(R.id.volver, pulsar(c, CAMBIAR, id));
        v.setOnClickPendingIntent(R.id.cabecera, web(c));
        return v;
    }

    private static PendingIntent pulsar(Context c, String accion, int id) {
        return PendingIntent.getBroadcast(c, id,
                new Intent(c, Widget.class).setAction(accion).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static PendingIntent web(Context c) {
        return PendingIntent.getActivity(c, 0, new Intent(Intent.ACTION_VIEW, Uri.parse(WEB)),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
