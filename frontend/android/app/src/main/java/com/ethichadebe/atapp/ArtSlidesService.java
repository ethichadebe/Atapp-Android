package com.ethichadebe.atapp;

import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * The widget's slides: today's 10, each a square picture in a frame of its
 * own colour. The launcher shows them in turn, crossfading (widget_art.xml),
 * and a tap opens the app on the artwork showing.
 *
 * Like the app, the frame is a random pick from the artwork's own contrasting
 * colours (ColourPicker). A launcher builds a widget's slides once and loops
 * them, so the slideshow is ROUNDS passes over the 10, each pass with fresh
 * picks: an artwork comes round again in another of its colours. New picks
 * each time the set is refreshed.
 */
public class ArtSlidesService extends RemoteViewsService {

    @Override
    public RemoteViewsFactory onGetViewFactory(Intent intent) {
        return new Slides(getApplicationContext());
    }

    /** Passes over today's 10 before the slideshow loops: 3 minutes at 6 s a slide. */
    static final int ROUNDS = 3;

    static final class Slides implements RemoteViewsFactory {

        private final Context context;
        private List<WidgetSet.Slide> slides = Collections.emptyList();
        private int[] frames = new int[0];

        Slides(Context context) {
            this.context = context;
        }

        @Override
        public void onCreate() {}

        @Override
        public void onDataSetChanged() {
            WidgetSet set = WidgetSet.saved(context);
            slides = set == null ? Collections.emptyList() : set.slides;
            boolean night = (context.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
            frames = frames(slides, night, new Random());
        }

        /** A fresh random frame colour for every slide of every round. */
        static int[] frames(List<WidgetSet.Slide> slides, boolean night, Random random) {
            int[] frames = new int[slides.size() * ROUNDS];
            for (int i = 0; i < frames.length; i++) {
                frames[i] = ColourPicker.background(slides.get(i % slides.size()), night, random);
            }
            return frames;
        }

        @Override
        public void onDestroy() {}

        @Override
        public int getCount() {
            return frames.length;
        }

        @Override
        public RemoteViews getViewAt(int position) {
            WidgetSet.Slide slide = slides.get(position % slides.size());
            RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_slide);
            views.setInt(R.id.slide_root, "setBackgroundColor", frames[position]);
            Bitmap picture = ArtWidget.loadScaled(slide.picture, WidgetSet.SQUARE);
            if (picture != null) views.setImageViewBitmap(R.id.slide_picture, picture);
            String label = slide.artist.isEmpty() ? slide.title : slide.title + ", " + slide.artist;
            views.setContentDescription(R.id.slide_root, label);
            // Joined to the widget's tap template (ArtWidget): open the app on this artwork.
            views.setOnClickFillInIntent(R.id.slide_root, new Intent().putExtra(MainActivity.EXTRA_OBJECT_ID, slide.objectId));
            return views;
        }

        @Override
        public RemoteViews getLoadingView() {
            return null;
        }

        @Override
        public int getViewTypeCount() {
            return 1;
        }

        @Override
        public long getItemId(int position) {
            // The same artwork in another round is another slide.
            return ((long) (position / slides.size()) << 32) | slides.get(position % slides.size()).objectId;
        }

        @Override
        public boolean hasStableIds() {
            return true;
        }
    }
}
