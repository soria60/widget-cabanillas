package es.cabanillas.widget;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Los textos del widget, sacados de datos.json. No depende de Android. */
final class Resumen {
    static final String EQUIPO = "Sp. Cabanillas";
    String cuando = "Fin de liga", rival = "", detalle = "", ultimo = "";

    static Resumen de(String json, LocalDateTime ahora) throws JSONException {
        JSONObject datos = new JSONObject(json);
        JSONArray partidos = datos.getJSONArray("partidos");
        JSONObject proximo = null, ultimo = null;
        for (int i = 0; i < partidos.length(); i++) {
            JSONObject p = partidos.getJSONObject(i);
            if (!EQUIPO.equals(p.getString("l")) && !EQUIPO.equals(p.getString("v"))) continue;
            boolean jugado = !p.isNull("gl") && !p.isNull("gv");
            if (jugado) {
                if (ultimo == null || p.getString("f").compareTo(ultimo.getString("f")) > 0) ultimo = p;
            } else if (!fin(datos, p).isBefore(ahora)) {
                if (proximo == null || p.getString("f").compareTo(proximo.getString("f")) < 0) proximo = p;
            }
        }
        Resumen r = new Resumen();
        if (proximo != null) r.ponProximo(datos, proximo, ahora.toLocalDate());
        if (ultimo != null) r.ponUltimo(ultimo);
        return r;
    }

    private static JSONObject extra(JSONObject datos, JSONObject p) throws JSONException {
        JSONObject todos = datos.optJSONObject("extra");
        JSONObject e = todos == null ? null : todos.optJSONObject(String.valueOf(p.getInt("j")));
        return e == null ? new JSONObject() : e;
    }

    /** La hora del partido, o null si aun no se sabe. */
    private static LocalTime hora(JSONObject datos, JSONObject p) throws JSONException {
        String h = extra(datos, p).optString("h", "");
        return h.matches("([01]?\\d|2[0-3]):[0-5]\\d") ? LocalTime.parse(h.length() == 4 ? "0" + h : h) : null;
    }

    private static LocalDateTime fin(JSONObject datos, JSONObject p) throws JSONException {
        LocalDate dia = LocalDate.parse(p.getString("f"));
        LocalTime h = hora(datos, p);
        return h == null ? dia.atTime(23, 59, 59) : dia.atTime(h).plusHours(2);
    }

    private void ponProximo(JSONObject datos, JSONObject p, LocalDate hoy) throws JSONException {
        boolean casa = EQUIPO.equals(p.getString("l"));
        LocalDate dia = LocalDate.parse(p.getString("f"));
        LocalTime h = hora(datos, p);
        long n = ChronoUnit.DAYS.between(hoy, dia);
        String aLas = h == null ? "" : " " + h;
        cuando = n <= 0 ? "Hoy" + aLas : n == 1 ? "Mañana" + aLas : "En " + n + " días";
        rival = "vs " + p.getString(casa ? "v" : "l");
        String lugar = "En casa";
        if (!casa) {
            JSONObject porJornada = datos.optJSONObject("campo_partido"), campos = datos.optJSONObject("campos");
            String campo = porJornada == null ? "" : porJornada.optString(String.valueOf(p.getInt("j")), "");
            if (campo.isEmpty()) campo = extra(datos, p).optString("c", "");
            JSONObject c = campos == null ? null : campos.optJSONObject(campo);
            lugar = c == null ? "Fuera" : c.optString("loc", "Fuera") + (c.optInt("km") > 0 ? " (" + c.optInt("km") + " km)" : "");
        }
        String fecha = dia.format(DateTimeFormatter.ofPattern("EEE d MMM", new Locale("es", "ES"))).replace(".", "");
        detalle = fecha.substring(0, 1).toUpperCase(Locale.ROOT) + fecha.substring(1) + (h == null ? "" : " · " + h) + " · " + lugar;
    }

    private void ponUltimo(JSONObject p) throws JSONException {
        boolean casa = EQUIPO.equals(p.getString("l"));
        int nos = p.getInt(casa ? "gl" : "gv"), ellos = p.getInt(casa ? "gv" : "gl");
        String como = nos > ellos ? "Victoria" : nos < ellos ? "Derrota" : "Empate";
        ultimo = "Último: " + como + " " + nos + "–" + ellos + " vs " + p.getString(casa ? "v" : "l");
    }
}
