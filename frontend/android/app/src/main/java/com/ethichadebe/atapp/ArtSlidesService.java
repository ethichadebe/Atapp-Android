package com.ethichadebe.atapp;

import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;
import java.util.Collections;
import java.util.List;

/**
 * The widget's slides: today's 10, each a square picture in a frame of its
 * own colour. The launcher shows them in turn, crossfading (widget_art.xml),
 * and a tap opens the app on the artwork showing.
 */
public class ArtSlidesService extends RemoteViewsService {

    @Override
    public RemoteViewsFactory onGetViewFactory(Intent intent) {
        return new Slides(getApplicationContext());
    }

    static final class Slides implements RemoteViewsFactory {

        private final Context context;
        private List<WidgetSet.Slide> slides = Collections.emptyList();
        private boolean night;

        Slides(Context context) {
            this.context = context;
        }

        @Override
        public void onCreate() {}

        @Override
        public void onDataSetChanged() {
            WidgetSet set = WidgetSet.saved(context);
            slides = set == null ? Collections.emptyList() : set.slides;
            night = (context.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        }

        @Override
        public void onDestroy() {}

        @Override
        public int getCount() {
            return slides.size();
        }

        @Override
        public RemoteViews getViewAt(int position) {
            WidgetSet.Slide slide = slides.get(position);
            RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_slide);
            views.setInt(R.id.slide_root, "setBackgroundColor", slide.frame(night));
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
            return slides.get(position).objectId;
        }

        @Override
        public boolean hasStableIds() {
            return true;
        }
    }
}
