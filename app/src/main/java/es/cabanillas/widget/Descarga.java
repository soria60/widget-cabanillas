package es.cabanillas.widget;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import org.json.JSONException;
import org.json.JSONObject;

/** Baja datos.json en segundo plano y lo guarda; si falla, se queda lo que hubiera. */
public class Descarga extends JobService {
    private static final String DATOS = "https://raw.githubusercontent.com/soria60/sp-cabanillas/main/datos.json";
    private static final int CADA_RATO = 1, YA = 2;
    private static final long HORA = 3600000L;

    static String guardado(Context c) {
        return c.getSharedPreferences("datos", MODE_PRIVATE).getString("json", null);
    }

    static void programar(Context c) {
        JobScheduler s = c.getSystemService(JobScheduler.class);
        for (JobInfo j : s.getAllPendingJobs()) if (j.getId() == CADA_RATO) return;
        s.schedule(trabajo(c, CADA_RATO).setPeriodic(3 * HORA).setPersisted(true).build());
    }

    static void ahora(Context c) {
        c.getSystemService(JobScheduler.class).schedule(trabajo(c, YA).build());
    }

    static void parar(Context c) {
        c.getSystemService(JobScheduler.class).cancelAll();
    }

    private static JobInfo.Builder trabajo(Context c, int id) {
        return new JobInfo.Builder(id, new ComponentName(c, Descarga.class))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY);
    }

    @Override
    public boolean onStartJob(JobParameters p) {
        new Thread(() -> {
            boolean bien = traer(this);
            jobFinished(p, !bien);
        }).start();
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters p) {
        return true;
    }

    /** Baja y guarda los datos y repinta los widgets. Fuera del hilo principal. */
    static boolean traer(Context c) {
        boolean bien = false;
        try {
            String json = bajar();
            if (new JSONObject(json).getJSONArray("partidos").length() > 0) {
                c.getSharedPreferences("datos", MODE_PRIVATE).edit().putString("json", json).commit();
                bien = true;
            }
        } catch (IOException | JSONException e) {
            android.util.Log.w("Cabanillas", "No se pudieron bajar los datos", e);
        }
        Widget.pintar(c);
        return bien;
    }

    private static String bajar() throws IOException {
        HttpURLConnection h = (HttpURLConnection) new URL(DATOS).openConnection();
        h.setConnectTimeout(15000);
        h.setReadTimeout(15000);
        try {
            if (h.getResponseCode() != 200) throw new IOException("HTTP " + h.getResponseCode());
            try (InputStream in = h.getInputStream()) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] trozo = new byte[8192];
                for (int n; (n = in.read(trozo)) > 0; ) out.write(trozo, 0, n);
                return new String(out.toByteArray(), StandardCharsets.UTF_8);
            }
        } finally {
            h.disconnect();
        }
    }
}
