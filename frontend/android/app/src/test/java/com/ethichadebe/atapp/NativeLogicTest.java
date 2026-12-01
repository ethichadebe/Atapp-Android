package com.ethichadebe.atapp;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.util.Calendar;
import java.util.TimeZone;
import org.junit.Test;

public class NativeLogicTest {

    private static Calendar at(int hour, int minute) {
        Calendar c = Calendar.getInstance(TimeZone.getTimeZone("Africa/Johannesburg"));
        c.set(2026, Calendar.NOVEMBER, 26, hour, minute, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c;
    }

    @Test
    public void theMorningRunIsAtEightToday() {
        assertEquals((60 + 30) * 60 * 1000L, Daily.millisUntil(8, at(6, 30)));
    }

    @Test
    public void theNewDayRefreshIsJustAfterMidnightUtc() {
        Calendar utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        utc.set(2026, Calendar.DECEMBER, 1, 23, 0, 0);
        utc.set(Calendar.MILLISECOND, 0);
        assertEquals(65 * 60 * 1000L, Daily.millisUntil(0, 5, utc));
    }

    @Test
    public void theMorningRunIsTomorrowOncePastEight() {
        assertEquals(23 * 60 * 60 * 1000L, Daily.millisUntil(8, at(9, 0)));
        assertEquals(24 * 60 * 60 * 1000L, Daily.millisUntil(8, at(8, 0)));
    }

    private static final String DAILY = "{\"date\":\"2026-11-30\",\"artworks\":["
        + "{\"objectId\":26000,\"title\":\"Antony Thouret\",\"artist\":\"Honoré Daumier\","
        + "\"image\":{\"sizes\":[{\"width\":480,\"url\":\"https://img/480\"},{\"width\":800,\"url\":\"https://img/800\"}]},"
        + "\"colours\":{\"dark\":\"#3a2f2a\",\"light\":\"#e8dfa0\",\"palette\":[\"#9c733b\",\"nope\"]}},"
        + "{\"objectId\":7,\"title\":\"Untitled\",\"artist\":null,\"image\":{\"sizes\":[]},\"colours\":null}]}";

    @Test
    public void readsTodaysTenInOrder() throws Exception {
        WidgetSet set = WidgetSet.parse(DAILY, new File("w"));
        assertEquals("2026-11-30", set.date);
        assertEquals(2, set.slides.size());
        WidgetSet.Slide first = set.slides.get(0);
        assertEquals(26000, first.objectId);
        assertEquals("Antony Thouret", first.title);
        assertEquals("Honoré Daumier", first.artist);
        assertEquals(new File("w", "26000.jpg"), first.picture);
        assertEquals("", set.slides.get(1).artist);
        assertEquals(java.util.Collections.singletonList(0xFF9C733B), first.palette); // bad entries skipped
        assertTrue(set.slides.get(1).palette.isEmpty());
    }

    @Test
    public void framesEachSlideInItsOwnColourDarkOrLightLikeThePhone() throws Exception {
        WidgetSet.Slide first = WidgetSet.parse(DAILY, new File("w")).slides.get(0);
        assertEquals(0xFF3A2F2A, first.frame(true));
        assertEquals(0xFFE8DFA0, first.frame(false));
    }

    @Test
    public void anArtworkWithoutColoursYetGetsTheAppsOwn() throws Exception {
        WidgetSet.Slide second = WidgetSet.parse(DAILY, new File("w")).slides.get(1);
        assertEquals(WidgetSet.FALLBACK_DARK, second.frame(true));
        assertEquals(WidgetSet.FALLBACK_LIGHT, second.frame(false));
        assertEquals(WidgetSet.FALLBACK_DARK, WidgetSet.colour("not a colour", WidgetSet.FALLBACK_DARK));
    }

    @Test
    public void picksTheSmallestPictureForTheSquare() throws Exception {
        org.json.JSONArray artworks = new org.json.JSONObject(DAILY).getJSONArray("artworks");
        assertEquals("https://img/480", WidgetSet.imageUrl(artworks.getJSONObject(0)));
        assertNull(WidgetSet.imageUrl(artworks.getJSONObject(1)));
    }

    @Test
    public void beforeTheFirstImportThereAreNoSlides() throws Exception {
        assertTrue(WidgetSet.parse("{\"date\":\"2026-11-30\",\"artworks\":[]}", new File("w")).slides.isEmpty());
    }

    @Test
    public void savedImagesAreNamedByTheirAddress() {
        String a = ImageCache.fileName("https://img/1");
        assertEquals(a, ImageCache.fileName("https://img/1"));
        assertTrue(a.matches("[0-9a-f]{40}\\.jpg"));
        assertTrue(!a.equals(ImageCache.fileName("https://img/2")));
    }

    @Test
    public void everyDancerHasALauncherEntry() {
        assertEquals(10, IconSwitcher.DANCERS.size());
        assertTrue(IconSwitcher.DANCERS.contains(IconSwitcher.DEFAULT));
        assertEquals("com.ethichadebe.atapp.Icon_cargo", IconSwitcher.alias("cargo"));
    }
}
