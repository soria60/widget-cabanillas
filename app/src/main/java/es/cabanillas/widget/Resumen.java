package es.cabanillas.widget;

import java.text.Collator;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Los textos del widget, sacados de datos.json. No depende de Android. */
final class Resumen {
    static final String EQUIPO = "Sp. Cabanillas";
    /** Sus partidos cuentan en la tabla con el resultado de la federacion, pero no se juegan. */
    private static final String RETIRADO = "Escuela de Fútbol Futbcuenca";
    /** Letra del ultimo resultado: V, E, D, o vacia si no se ha jugado nada. */
    String cuando = "Fin de liga", rival = "", detalle = "", letra = "", ultimo = "Sin resultados", liga = "";

    static Resumen de(String json, LocalDateTime ahora) throws JSONException {
        JSONObject datos = new JSONObject(json);
        JSONArray partidos = datos.getJSONArray("partidos");
        JSONObject proximo = null, ultimo = null;
        for (int i = 0; i < partidos.length(); i++) {
            JSONObject p = partidos.getJSONObject(i);
            if (!EQUIPO.equals(p.getString("l")) && !EQUIPO.equals(p.getString("v"))) continue;
            if (retirado(datos, p.getString("l")) || retirado(datos, p.getString("v"))) continue;
            boolean jugado = !p.isNull("gl") && !p.isNull("gv");
            if (jugado) {
                if (ultimo == null || p.getString("f").compareTo(ultimo.getString("f")) > 0) ultimo = p;
            } else if (!fin(datos, p).isBefore(ahora)) {
                if (proximo == null || p.getString("f").compareTo(proximo.getString("f")) < 0) proximo = p;
            }
        }
        Resumen r = new Resumen();
        if (proximo != null) r.ponProximo(datos, proximo, ahora.toLocalDate());
        if (ultimo != null) {
            r.ponUltimo(ultimo);
            r.ponLiga(partidos);
        }
        return r;
    }

    /** datos.json puede traer mas equipos en una lista "retirados". */
    private static boolean retirado(JSONObject datos, String equipo) {
        JSONArray otros = datos.optJSONArray("retirados");
        for (int i = 0; otros != null && i < otros.length(); i++) if (equipo.equals(otros.optString(i))) return true;
        return RETIRADO.equals(equipo);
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
        letra = nos > ellos ? "V" : nos < ellos ? "D" : "E";
        ultimo = nos + "–" + ellos + " " + p.getString(casa ? "v" : "l");
    }

    /** Una fila de la clasificacion. */
    static final class Fila {
        final String equipo;
        int puesto, jugados, puntos, diferencia, goles;

        Fila(String equipo) {
            this.equipo = equipo;
        }
    }

    private void ponLiga(JSONArray partidos) throws JSONException {
        for (Fila f : tabla(partidos)) if (EQUIPO.equals(f.equipo)) liga = f.puesto + "º · " + f.puntos + " pts";
    }

    static List<Fila> tabla(String json) throws JSONException {
        return tabla(new JSONObject(json).getJSONArray("partidos"));
    }

    /** Mismo orden que la web: puntos, diferencia, goles y nombre. */
    private static List<Fila> tabla(JSONArray partidos) throws JSONException {
        Map<String, Fila> filas = new HashMap<>();
        for (int i = 0; i < partidos.length(); i++) {
            JSONObject p = partidos.getJSONObject(i);
            Fila l = filas.computeIfAbsent(p.getString("l"), Fila::new), v = filas.computeIfAbsent(p.getString("v"), Fila::new);
            if (p.isNull("gl") || p.isNull("gv")) continue;
            sumar(l, p.getInt("gl"), p.getInt("gv"));
            sumar(v, p.getInt("gv"), p.getInt("gl"));
        }
        Collator es = Collator.getInstance(new Locale("es", "ES"));
        List<Fila> orden = new ArrayList<>(filas.values());
        orden.sort((a, b) -> a.puntos != b.puntos ? b.puntos - a.puntos
                : a.diferencia != b.diferencia ? b.diferencia - a.diferencia
                : a.goles != b.goles ? b.goles - a.goles : es.compare(a.equipo, b.equipo));
        for (int i = 0; i < orden.size(); i++) orden.get(i).puesto = i + 1;
        return orden;
    }

    private static void sumar(Fila f, int favor, int contra) {
        f.jugados++;
        f.puntos += favor > contra ? 3 : favor == contra ? 1 : 0;
        f.diferencia += favor - contra;
        f.goles += favor;
    }
}
