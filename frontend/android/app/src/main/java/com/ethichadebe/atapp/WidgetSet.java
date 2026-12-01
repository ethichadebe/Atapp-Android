package com.ethichadebe.atapp;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Today's 10, for the widget's slideshow and the morning notification: fetched
 * from the server's /api/artworks/daily and kept on the phone, each with a
 * square crop of its picture and its colours, so the widget works offline too.
 * The first is the art of the day.
 */
final class WidgetSet {

    /** One slide: an artwork, its square picture, and the colours it's framed in. */
    static final class Slide {
        final int objectId;
        final String title;
        final String artist;
        /** The artwork's darkest and brightest colours, made readable, as the app has them. */
        final int dark;
        final int light;
        /** The artwork's main colours, which the app pairs at random (ColourPicker). */
        final List<Integer> palette;
        final File picture;

        Slide(int objectId, String title, String artist, int dark, int light, List<Integer> palette, File picture) {
            this.objectId = objectId;
            this.title = title;
            this.artist = artist;
            this.dark = dark;
            this.light = light;
            this.palette = Collections.unmodifiableList(palette);
            this.picture = picture;
        }

        /** The fixed frame colour, when no pair contrasts: darkest at night, brightest by day. */
        int frame(boolean night) {
            return night ? dark : light;
        }
    }

    // The app's own colours (frontend/src/colours.ts) for an artwork whose
    // colours aren't worked out yet.
    static final int FALLBACK_DARK = 0xFF4D3D38;
    static final int FALLBACK_LIGHT = 0xFFE4DC8C;

    /** A square crop's side, in px: sharp on a large widget, small enough to send to the launcher. */
    static final int SQUARE = 480;

    final String date;
    final List<Slide> slides;

    WidgetSet(String date, List<Slide> slides) {
        this.date = date;
        this.slides = Collections.unmodifiableList(slides);
    }

    static File dir(Context context) {
        File dir = new File(context.getFilesDir(), "widget");
        //noinspection ResultOfMethodCallIgnored
        dir.mkdirs();
        return dir;
    }

    /** Today's set from the server's JSON, its pictures expected in `dir`. */
    static WidgetSet parse(String json, File dir) throws JSONException {
        JSONObject body = new JSONObject(json);
        JSONArray artworks = body.getJSONArray("artworks");
        List<Slide> slides = new ArrayList<>();
        for (int i = 0; i < artworks.length(); i++) {
            JSONObject a = artworks.getJSONObject(i);
            int id = a.getInt("objectId");
            JSONObject colours = a.optJSONObject("colours");
            List<Integer> palette = new ArrayList<>();
            JSONArray main = colours == null ? null : colours.optJSONArray("palette");
            for (int k = 0; main != null && k < main.length(); k++) {
                int c = colour(main.optString(k), 0);
                if (c != 0) palette.add(c);
            }
            slides.add(new Slide(
                id,
                a.getString("title"),
                a.isNull("artist") ? "" : a.optString("artist", ""),
                colours == null ? FALLBACK_DARK : colour(colours.optString("dark"), FALLBACK_DARK),
                colours == null ? FALLBACK_LIGHT : colour(colours.optString("light"), FALLBACK_LIGHT),
                palette,
                new File(dir, id + ".jpg")));
        }
        return new WidgetSet(body.getString("date"), slides);
    }

    /** "#rrggbb" as an opaque colour, or the fallback. */
    static int colour(String hex, int fallback) {
        if (hex == null || !hex.matches("#[0-9a-fA-F]{6}")) return fallback;
        return 0xFF000000 | Integer.parseInt(hex.substring(1), 16);
    }

    /** The smallest rendition the server offers: plenty for a widget square. */
    static String imageUrl(JSONObject artwork) throws JSONException {
        JSONArray sizes = artwork.getJSONObject("image").getJSONArray("sizes");
        return sizes.length() == 0 ? null : sizes.getJSONObject(0).getString("url");
    }

    /** Fetch today's set and its pictures; keep both, and drop older pictures. */
    static WidgetSet refresh(Context context, String apiBase) throws IOException, JSONException {
        String json = get(apiBase.replaceAll("/+$", "") + "/api/artworks/daily");
        File dir = dir(context);
        JSONArray artworks = new JSONObject(json).getJSONArray("artworks");
        Set<String> keep = new HashSet<>();
        keep.add("set.json");
        for (int i = 0; i < artworks.length(); i++) {
            JSONObject a = artworks.getJSONObject(i);
            File square = new File(dir, a.getInt("objectId") + ".jpg");
            keep.add(square.getName());
            String url = imageUrl(a);
            if (square.length() > 0 || url == null) continue;
            try {
                saveSquare(url, square);
            } catch (IOException e) {
                // One missing picture shouldn't cost the others: that slide shows its frame only.
            }
        }
        writeText(new File(dir, "set.json"), json);
        File[] files = dir.listFiles();
        if (files != null) {
            for (File f : files) {
                if (!keep.contains(f.getName())) {
                    //noinspection ResultOfMethodCallIgnored
                    f.delete();
                }
            }
        }
        return parse(json, dir);
    }

    /** The last set fetched, or null before the first. */
    static WidgetSet saved(Context context) {
        File dir = dir(context);
        File json = new File(dir, "set.json");
        if (!json.isFile()) return null;
        try {
            return parse(read(json), dir);
        } catch (IOException | JSONException e) {
            return null;
        }
    }

    /** Download a picture and keep a square from its middle, SQUARE px a side. */
    private static void saveSquare(String url, File to) throws IOException {
        File part = new File(to.getPath() + ".part");
        ImageCache.download(url, part);
        try {
            Bitmap full = BitmapFactory.decodeFile(part.getPath());
            if (full == null) throw new IOException("not a picture: " + url);
            int side = Math.min(full.getWidth(), full.getHeight());
            Bitmap middle = Bitmap.createBitmap(full, (full.getWidth() - side) / 2, (full.getHeight() - side) / 2, side, side);
            Bitmap square = side > SQUARE ? Bitmap.createScaledBitmap(middle, SQUARE, SQUARE, true) : middle;
            try (OutputStream out = new FileOutputStream(to)) {
                square.compress(Bitmap.CompressFormat.JPEG, 90, out);
            }
        } finally {
            //noinspection ResultOfMethodCallIgnored
            part.delete();
        }
    }

    private static String read(File file) throws IOException {
        try (InputStream in = new FileInputStream(file)) {
            return readAll(in);
        }
    }

    private static String readAll(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
        return out.toString(StandardCharsets.UTF_8.name());
    }

    private static void writeText(File to, String text) throws IOException {
        File part = new File(to.getPath() + ".part");
        try (OutputStream out = new FileOutputStream(part)) {
            out.write(text.getBytes(StandardCharsets.UTF_8));
        }
        if (!part.renameTo(to)) throw new IOException("could not save " + to.getName());
    }

    private static String get(String url) throws IOException {
        if (!url.startsWith("https://")) throw new IOException("the server address must be https");
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setConnectTimeout(20000);
        conn.setReadTimeout(20000);
        try {
            if (conn.getResponseCode() != 200) throw new IOException("HTTP " + conn.getResponseCode());
            try (InputStream in = conn.getInputStream()) {
                return readAll(in);
            }
        } finally {
            conn.disconnect();
        }
    }
}
