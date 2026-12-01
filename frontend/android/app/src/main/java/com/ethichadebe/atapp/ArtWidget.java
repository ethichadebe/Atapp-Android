package com.ethichadebe.atapp;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Build;
import android.widget.RemoteViews;
import java.io.File;

/**
 * The home-screen widget: a slideshow of today's 10, square, each framed in its
 * own colour, crossfading from one to the next. Tap to open the app on the
 * artwork showing. The slides come from ArtSlidesService.
 */
public class ArtWidget extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        render(context, manager, ids);
        Daily.refreshNow(context);
    }

    /** After a new set is fetched: redraw every widget and reload its slides. */
    static void updateAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, ArtWidget.class));
        render(context, manager, ids);
        manager.notifyAppWidgetViewDataChanged(ids, R.id.widget_flipper);
    }

    private static void render(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) {
            RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_art);
            Intent slides = new Intent(context, ArtSlidesService.class).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id);
            // Distinct per widget, so each gets its own slides.
            slides.setData(Uri.parse(slides.toUri(Intent.URI_INTENT_SCHEME)));
            views.setRemoteAdapter(R.id.widget_flipper, slides);
            views.setEmptyView(R.id.widget_flipper, R.id.widget_empty);

            Intent open = new Intent(context, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            // Each slide fills in its artwork, so the template must be mutable.
            int mutable = Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0;
            views.setPendingIntentTemplate(R.id.widget_flipper,
                PendingIntent.getActivity(context, 2, open, mutable | PendingIntent.FLAG_UPDATE_CURRENT));
            views.setOnClickPendingIntent(R.id.widget_empty,
                PendingIntent.getActivity(context, 3, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
            manager.updateAppWidget(id, views);
        }
    }

    /** The picture at most `max` px on its long side, or null. */
    static Bitmap loadScaled(File file, int max) {
        if (file == null || !file.isFile()) return null;
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(file.getPath(), bounds);
        int longest = Math.max(bounds.outWidth, bounds.outHeight);
        if (longest <= 0) return null;
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = Math.max(1, Integer.highestOneBit(longest / max));
        // Half the memory of full colour, and no visible difference at widget size:
        // the launcher holds the slideshow's slides.
        opts.inPreferredConfig = Bitmap.Config.RGB_565;
        Bitmap b = BitmapFactory.decodeFile(file.getPath(), opts);
        if (b == null) return null;
        float scale = Math.min(1f, (float) max / Math.max(b.getWidth(), b.getHeight()));
        return scale < 1f ? Bitmap.createScaledBitmap(b, Math.round(b.getWidth() * scale), Math.round(b.getHeight() * scale), true) : b;
    }
}
