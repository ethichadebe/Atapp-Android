package com.ethichadebe.atapp;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import android.content.Context;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.RemoteViews;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * The widget's layouts, built the way a launcher builds them (RemoteViews,
 * with Android's own view code). A layout a launcher can't build shows
 * "Couldn't add widget" on the phone; here it fails the build instead.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 36)
public class WidgetLayoutTest {

    private View build(int layout) {
        Context context = RuntimeEnvironment.getApplication();
        return new RemoteViews(context.getPackageName(), layout).apply(context, new FrameLayout(context));
    }

    @Test
    public void theSlideshowBuilds() {
        View widget = build(R.layout.widget_art);
        assertNotNull(widget.findViewById(R.id.widget_flipper));
        assertNotNull(widget.findViewById(R.id.widget_empty));
    }

    @Test
    public void theSlidesCrossfade() {
        android.widget.AdapterViewFlipper flipper = build(R.layout.widget_art).findViewById(R.id.widget_flipper);
        android.animation.ObjectAnimator in = flipper.getInAnimation();
        android.animation.ObjectAnimator out = flipper.getOutAnimation();
        assertNotNull(in);
        assertNotNull(out);
        assertEquals(3, in.getValues().length); // fade, and settle in x and y
        assertEquals("alpha", out.getPropertyName());
        assertEquals(6000, flipper.getFlipInterval());
    }

    @Test
    public void aSlideBuildsAndTakesItsArtworksColour() {
        Context context = RuntimeEnvironment.getApplication();
        RemoteViews slide = new RemoteViews(context.getPackageName(), R.layout.widget_slide);
        slide.setInt(R.id.slide_root, "setBackgroundColor", 0xFF3A2F2A);
        View view = slide.apply(context, new FrameLayout(context));
        assertEquals(0xFF3A2F2A, ((android.graphics.drawable.ColorDrawable) view.getBackground()).getColor());
        assertNotNull(view.findViewById(R.id.slide_picture));
    }
}
