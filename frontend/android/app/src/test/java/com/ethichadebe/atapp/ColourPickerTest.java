package com.ethichadebe.atapp;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.Test;

/** The widget's colour picks follow the app's own rules (frontend/src/colours.test.ts). */
public class ColourPickerTest {

    private static final int WHITE = 0xFFFFFFFF;
    private static final int BLACK = 0xFF000000;

    private static WidgetSet.Slide slide(int dark, int light, Integer... palette) {
        return new WidgetSet.Slide(1, "t", "a", dark, light, Arrays.asList(palette), new File("x"));
    }

    // The same palette as the app's randomTheme tests.
    private final WidgetSet.Slide art = slide(0xFF1B2A4A, 0xFFF2EAD8, 0xFF1B2A4A, 0xFFC8A24A, 0xFFF2EAD8, 0xFF7A2E22, 0xFF2F5D3A);

    @Test
    public void picksOnlyPairsThatContrast() {
        List<int[]> pairs = ColourPicker.contrastingPairs(Arrays.asList(0xFF1B2A4A, 0xFFC8A24A, 0xFFF2EAD8, 0xFF7A2E22, 0xFF2F5D3A));
        assertTrue(pairs.size() > 0);
        for (int[] p : pairs) {
            assertTrue(ColourPicker.contrast(p[0], p[1]) >= 3);
            assertTrue(ColourPicker.luminance(p[0]) <= ColourPicker.luminance(p[1]));
        }
    }

    @Test
    public void darkModeKeepsADarkBorderAndLightModeALightOne() {
        Random random = new Random(1);
        for (int i = 0; i < 50; i++) {
            assertTrue(ColourPicker.contrast(ColourPicker.background(art, true, random), WHITE) >= 4.5);
            assertTrue(ColourPicker.contrast(ColourPicker.background(art, false, random), BLACK) >= 4.5);
        }
    }

    @Test
    public void picksFromTheArtworksOwnColoursAndVaries() {
        Set<Integer> seen = new HashSet<>();
        Random random = new Random(2);
        for (int i = 0; i < 50; i++) {
            int c = ColourPicker.background(art, true, random);
            assertTrue(art.palette.contains(c) || c == art.dark || c == art.light);
            seen.add(c);
        }
        assertTrue("several colours, not one", seen.size() > 1);
    }

    @Test
    public void fallsBackToTheFixedFrameWhenNothingContrasts() {
        WidgetSet.Slide flat = slide(0xFFC5BBA4, 0xFFD1C6B1, 0xFFC5BBA4, 0xFFD1C6B1);
        assertEquals(flat.frame(true), ColourPicker.background(flat, true, new Random(3)));
        assertEquals(flat.frame(false), ColourPicker.background(flat, false, new Random(3)));
    }

    @Test
    public void eachRoundOfTheSlideshowPicksAfresh() {
        List<WidgetSet.Slide> slides = Arrays.asList(art, slide(0xFF3A2F2A, 0xFFE8DFA0));
        int[] frames = ArtSlidesService.Slides.frames(slides, true, new Random(4));
        assertEquals(slides.size() * ArtSlidesService.ROUNDS, frames.length);
        Set<Integer> first = new HashSet<>();
        for (int round = 0; round < ArtSlidesService.ROUNDS; round++) first.add(frames[round * slides.size()]);
        assertTrue("the first artwork comes round in more than one colour", first.size() > 1);
    }
}
