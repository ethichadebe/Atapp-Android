package com.ethichadebe.atapp;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * The app's random colour pairs (frontend/src/colours.ts, randomTheme), for
 * the widget: from an artwork's own colours, two that contrast, picked at
 * random; the darker is the background in dark mode, the lighter in light.
 * Same pool, same rules, so a widget border is a background the app could
 * show behind that artwork.
 */
final class ColourPicker {

    private static final double MIN_CONTRAST = 4.5;
    private static final double PAIR_CONTRAST = 3;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int BLACK = 0xFF000000;

    private ColourPicker() {}

    /** A random background for an artwork, or its fixed one when no pair contrasts. */
    static int background(WidgetSet.Slide slide, boolean night, Random random) {
        Set<Integer> pool = new LinkedHashSet<>(slide.palette);
        pool.add(slide.dark);
        pool.add(slide.light);
        List<int[]> pairs = new ArrayList<>();
        for (int[] pair : contrastingPairs(new ArrayList<>(pool))) {
            if (night ? contrast(pair[0], WHITE) >= MIN_CONTRAST : contrast(pair[1], BLACK) >= MIN_CONTRAST) {
                pairs.add(pair);
            }
        }
        if (pairs.isEmpty()) return slide.frame(night);
        int[] pair = pairs.get(random.nextInt(pairs.size()));
        return night ? pair[0] : pair[1];
    }

    /** Every pair that contrasts, as {darker, lighter}. */
    static List<int[]> contrastingPairs(List<Integer> colours) {
        List<int[]> pairs = new ArrayList<>();
        for (int i = 0; i < colours.size(); i++) {
            for (int j = i + 1; j < colours.size(); j++) {
                int a = colours.get(i), b = colours.get(j);
                if (contrast(a, b) < PAIR_CONTRAST) continue;
                pairs.add(luminance(a) <= luminance(b) ? new int[] { a, b } : new int[] { b, a });
            }
        }
        return pairs;
    }

    static double contrast(int a, int b) {
        double la = luminance(a), lb = luminance(b);
        return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
    }

    static double luminance(int argb) {
        return 0.2126 * channel((argb >> 16) & 0xFF) + 0.7152 * channel((argb >> 8) & 0xFF) + 0.0722 * channel(argb & 0xFF);
    }

    private static double channel(int v) {
        double s = v / 255.0;
        return s <= 0.03928 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4);
    }
}
