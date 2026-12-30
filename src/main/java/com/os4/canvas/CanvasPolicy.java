// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Lewewe (HyperCanvas, https://github.com/Lewewe/HyperCanvas)
package com.os4.canvas;

import java.net.URI;

/** Only Spotify track identities and HTTPS media CDN URLs cross the extension bridge. */
final class CanvasPolicy {
    static boolean enabled(boolean requested, boolean blocked) { return requested && !blocked; }
    /** Keep a loaded session through buffering/seeking instead of rebuilding its scene. */
    static boolean acceptPlaybackState(int state, boolean currentSession) {
        return state == 2 || state == 3 || state == 4 || state == 5 || state == 6 || state == 8
                || currentSession && state != 7;
    }
    static java.util.LinkedHashSet<String> window(String current, String previous, String next,
                                                java.util.List<String> recent) {
        java.util.LinkedHashSet<String> result = new java.util.LinkedHashSet<>();
        java.util.ArrayList<String> candidates = new java.util.ArrayList<>();
        java.util.Collections.addAll(candidates, current, previous, next);
        candidates.addAll(recent);
        for (String value : candidates) {
            String canonical = track(value);
            if (!canonical.isEmpty()) result.add(canonical);
            if (result.size() == 3) break;
        }
        return result;
    }
    static boolean isApple(String track) { return track.startsWith("spotify:track:AM"); }
    /**
     * Apple Music has no id to match on, so an album (or a lone song) is filed under a made-up
     * track of Spotify's shape, and the window, cache and video paths serve it unchanged.
     */
    static String appleKey(String title, String artist, String album, boolean tall, boolean sharp) {
        if (title == null || title.trim().isEmpty()) return "";
        String al = MotionArt.norm(album);
        String name = MotionArt.norm(MotionArt.firstArtist(artist)) + "|" + (al.isEmpty() ? "s:" + MotionArt.norm(title) : al)
                + (sharp ? "|sharp" : tall ? "|tall" : "");
        try {
            byte[] hash = java.security.MessageDigest.getInstance("SHA-1").digest(name.getBytes("UTF-8"));
            StringBuilder id = new StringBuilder("spotify:track:AM");
            for (int i = 0; i < 10; i++) id.append(String.format(java.util.Locale.ROOT, "%02x", hash[i] & 255));
            return id.toString();
        } catch (java.security.NoSuchAlgorithmException | java.io.UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }
    static String track(String value) {
        if (value == null) return "";
        String id = value;
        if (value.startsWith("spotify:track:")) id = value.substring(14);
        else if (value.startsWith("https://open.spotify.com/track/")) {
            id = value.substring(31).split("[?#]", 2)[0];
        }
        return id.matches("[A-Za-z0-9]{22}") ? "spotify:track:" + id : "";
    }
    static boolean video(String value) {
        if (value == null || value.length() > 4096) return false;
        try {
            URI uri = new URI(value);
            String host = uri.getHost();
            if (!"https".equals(uri.getScheme()) || host == null || uri.getUserInfo() != null
                    || (uri.getPort() != -1 && uri.getPort() != 443)) return false;
            host = host.toLowerCase(java.util.Locale.ROOT);
            return host.equals("scdn.co") || host.endsWith(".scdn.co")
                    || host.equals("spotifycdn.com") || host.endsWith(".spotifycdn.com");
        } catch (Exception ignored) { return false; }
    }
    /** {track, video URL} out of a Canvas message whose field names are unknown, or null. */
    static String[] canvas(Object message) throws IllegalAccessException {
        String track = "", url = null;
        for (java.lang.reflect.Field field : message.getClass().getDeclaredFields()) {
            if (field.getType() != String.class || java.lang.reflect.Modifier.isStatic(field.getModifiers())) continue;
            field.setAccessible(true);
            String value = (String) field.get(message);
            if (value == null) continue;
            if (value.startsWith("spotify:track:")) track = track(value);
            // A still-picture Canvas sits on the same CDN.
            else if (video(value) && value.contains(".mp4")) url = value;
        }
        return track.isEmpty() || url == null ? null : new String[]{track, url};
    }
}
