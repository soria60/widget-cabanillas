package es.cabanillas.widget;

import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.text.SpannableString;
import android.text.style.StyleSpan;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONException;

/** Las filas de la clasificacion que se deslizan en el widget. */
public class Tabla extends RemoteViewsService {
    @Override
    public RemoteViewsFactory onGetViewFactory(Intent i) {
        return new Filas(getApplicationContext());
    }

    private static final class Filas implements RemoteViewsFactory {
        private final Context c;
        private List<Resumen.Fila> filas = new ArrayList<>();

        Filas(Context c) {
            this.c = c;
        }

        @Override
        public void onDataSetChanged() {
            String json = Descarga.guardado(c);
            if (json == null) return;
            try {
                filas = Resumen.tabla(json);
            } catch (JSONException e) {
                android.util.Log.w("Cabanillas", "Datos raros", e);
            }
        }

        @Override
        public RemoteViews getViewAt(int n) {
            if (n >= filas.size()) return null;
            Resumen.Fila f = filas.get(n);
            boolean nuestro = Resumen.EQUIPO.equals(f.equipo);
            RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.fila);
            v.setTextViewText(R.id.puesto, texto(String.valueOf(f.puesto), nuestro));
            v.setTextViewText(R.id.equipo, texto(f.equipo, nuestro));
            v.setTextViewText(R.id.jugados, texto(String.valueOf(f.jugados), nuestro));
            v.setTextViewText(R.id.puntos, texto(String.valueOf(f.puntos), true));
            v.setInt(R.id.fila, "setBackgroundResource", nuestro ? R.drawable.resaltada : 0);
            return v;
        }

        private static CharSequence texto(String t, boolean negrita) {
            if (!negrita) return t;
            SpannableString s = new SpannableString(t);
            s.setSpan(new StyleSpan(Typeface.BOLD), 0, t.length(), 0);
            return s;
        }

        @Override public void onCreate() { }
        @Override public void onDestroy() { }
        @Override public int getCount() { return filas.size(); }
        @Override public RemoteViews getLoadingView() { return null; }
        @Override public int getViewTypeCount() { return 1; }
        @Override public long getItemId(int n) { return n; }
        @Override public boolean hasStableIds() { return true; }
    }
}
