// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Lewewe (HyperCanvas, https://github.com/Lewewe/HyperCanvas)
package com.os4.canvas;
import org.junit.Test;
import static org.junit.Assert.*;
public class CanvasPolicyTest {
    @org.junit.Test public void hostBlockSuspendsAndRestoresTheExistingChoice() {
        org.junit.Assert.assertTrue(CanvasPolicy.enabled(true, false));
        org.junit.Assert.assertFalse(CanvasPolicy.enabled(true, true));
        org.junit.Assert.assertTrue(CanvasPolicy.enabled(true, false));
        org.junit.Assert.assertFalse(CanvasPolicy.enabled(false, false));
        org.junit.Assert.assertFalse(CanvasPolicy.enabled(false, true));
    }

    @Test public void seekingAndBufferingKeepTheActiveSession() {
        for (int state : new int[]{2, 3, 4, 5, 6, 8})
            assertTrue(CanvasPolicy.acceptPlaybackState(state, false));
        assertTrue(CanvasPolicy.acceptPlaybackState(0, true));
        assertTrue(CanvasPolicy.acceptPlaybackState(1, true));
    }
    @Test public void inactiveAndErroredSessionsDoNotClaimANewCanvas() {
        assertFalse(CanvasPolicy.acceptPlaybackState(0, false));
        assertFalse(CanvasPolicy.acceptPlaybackState(1, false));
        assertFalse(CanvasPolicy.acceptPlaybackState(7, false));
        assertFalse(CanvasPolicy.acceptPlaybackState(7, true));
    }
    private static final String A = "spotify:track:0123456789abcdefghijkl";
    private static final String B = "spotify:track:1123456789abcdefghijkl";
    private static final String C = "spotify:track:2123456789abcdefghijkl";
    private static final String D = "spotify:track:3123456789abcdefghijkl";
    @Test public void missingQueueKeepsPreviousCanvas() {
        assertEquals(java.util.Arrays.asList(B, A), new java.util.ArrayList<>(
                CanvasPolicy.window(B, null, null, java.util.Arrays.asList(B, A))));
    }
    @Test public void reverseSkipReusesTheSameThreeVideos() {
        java.util.List<String> forward = new java.util.ArrayList<>(
                CanvasPolicy.window(C, B, null, java.util.Arrays.asList(B, A)));
        assertEquals(java.util.Arrays.asList(B, C, A), new java.util.ArrayList<>(
                CanvasPolicy.window(B, C, null, forward)));
    }
    @Test public void knownNeighborsHavePriorityAndCacheStaysBounded() {
        assertEquals(java.util.Arrays.asList(C, B, D), new java.util.ArrayList<>(
                CanvasPolicy.window(C, B, D, java.util.Arrays.asList(A, B, C))));
    }
    @Test public void anAppleMusicAlbumIsOneTrackTheCacheAccepts() {
        String key = CanvasPolicy.appleKey("One", "A & B", "Album", false, false);
        assertEquals(key, CanvasPolicy.track(key));
        assertEquals(key, CanvasPolicy.appleKey("Two", "A", "album", false, false));
        assertNotEquals(key, CanvasPolicy.appleKey("One", "C", "Album", false, false));
        assertNotEquals(CanvasPolicy.appleKey("One", "A", "", false, false), CanvasPolicy.appleKey("Two", "A", null, false, false));
        assertNotEquals(key, CanvasPolicy.appleKey("One", "A & B", "Album", true, false));
        assertNotEquals(CanvasPolicy.appleKey("One", "A & B", "Album", true, false),
                CanvasPolicy.appleKey("One", "A & B", "Album", true, true));
        org.junit.Assert.assertTrue(MotionArt.fromApple("https://mvod.itunes.apple.com/a.m3u8"));
        org.junit.Assert.assertFalse(MotionArt.fromApple("http://mvod.itunes.apple.com/a.m3u8"));
        org.junit.Assert.assertFalse(MotionArt.fromApple("https://apple.com.example.org/a.m3u8"));
        assertEquals("", CanvasPolicy.appleKey(null, "A", "Album", false, false));
    }

    @Test public void identitiesMatchAcrossSpotifyFormats() {
        String id = "0123456789abcdefghijkl";
        assertEquals("spotify:track:" + id, CanvasPolicy.track(id));
        assertEquals(CanvasPolicy.track(id), CanvasPolicy.track("spotify:track:" + id));
        assertEquals(CanvasPolicy.track(id), CanvasPolicy.track("https://open.spotify.com/track/" + id + "?si=test"));
    }
    @Test public void wrongTrackTypesAreRejected() {
        assertEquals("", CanvasPolicy.track("spotify:episode:0123456789abcdefghijkl"));
        assertEquals("", CanvasPolicy.track(null));
        assertEquals("", CanvasPolicy.track("short"));
    }
    /** Stands in for Spotify's message, whose field names change with each version. */
    static final class Message {
        String b = "id", c, f = "spotify:track:38mQTWDoefx54IS4cjuh3l", x = "spotify:canvas:abc";
        Message(String url) { c = url; }
    }
    @Test public void canvasIsReadByContentNotByFieldName() throws Exception {
        String url = "https://canvaz.scdn.co/upload/a.cnvs.mp4";
        assertArrayEquals(new String[]{"spotify:track:38mQTWDoefx54IS4cjuh3l", url}, CanvasPolicy.canvas(new Message(url)));
        assertNull(CanvasPolicy.canvas(new Message("https://canvaz.scdn.co/upload/a.jpg")));
    }
    @Test public void onlyTrustedHttpsMediaIsAccepted() {
        assertTrue(CanvasPolicy.video("https://canvaz.scdn.co/video.mp4"));
        assertTrue(CanvasPolicy.video("https://canvas.spotifycdn.com/video.mp4?token=test"));
        assertFalse(CanvasPolicy.video("http://canvaz.scdn.co/video.mp4"));
        assertFalse(CanvasPolicy.video("https://canvaz.scdn.co.attacker.test/video.mp4"));
        assertFalse(CanvasPolicy.video("https://user@canvaz.scdn.co/video.mp4"));
        assertFalse(CanvasPolicy.video("https://127.0.0.1/video.mp4"));
        assertFalse(CanvasPolicy.video("file:///data/private.mp4"));
    }
}
