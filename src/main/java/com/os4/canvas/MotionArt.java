// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 zyl6932 (HyperMusicCover, https://github.com/zyl6932/HyperMusicCover)
// Adapted for HyperCanvas by Lewewe, 2026-12-30: own HTTP and logging; links come from the
// player instead of a web lookup.
package com.os4.canvas;

import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMuxer;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.ByteBuffer;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Brings Apple Music's motion artwork home as a plain MP4. The links come from the player's own
 * media session, so nothing is searched for and no song is named to anyone.
 *
 *   ALBUM_EDITORIAL_VIDEOS          {"motionDetailTall": {"video": master}, "motionDetailSquare": ...}
 *   master playlist -> an H.264 SDR variant
 *   media playlist  -> one fragmented MP4, addressed in byte ranges: init + fragments
 *   -> downloaded, then re-muxed into an ordinary MP4 whose clock starts at zero, so that
 *      MediaPlayer's loop lands back on the first frame
 *
 * download() blocks: worker thread only.
 */
final class MotionArt {

    private MotionArt() {
    }

    private static final String UA = "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 "
            + "(KHTML, like Gecko) Chrome/130.0 Mobile Safari/537.36";
    private static final int SQUARE_SIDE = 1080, TALL_SIDE = 1440;
    private static final long MAX_BYTES = 40L * 1024 * 1024;

    /** Thrown for a request that did not arrive - worth trying again later, unlike a miss. */
    static final class Transient extends Exception {
        Transient(String why) {
            super(why);
        }
    }

    // ================================================================ source

    /** The wanted shape's master playlist, the other shape's if that one is missing, else null. */
    static String video(String json, boolean tall) {
        try {
            JSONObject all = new JSONObject(json);
            for (String shape : tall ? new String[]{"motionDetailTall", "motionDetailSquare"}
                    : new String[]{"motionDetailSquare", "motionDetailTall"}) {
                JSONObject one = all.optJSONObject(shape);
                String url = one == null ? "" : one.optString("video", "");
                if (fromApple(url)) return url;
            }
        } catch (org.json.JSONException ignored) { }
        return null;
    }

    /** The links are another app's data: only Apple's own servers, over https, are asked. */
    static boolean fromApple(String url) {
        try {
            URI uri = URI.create(url);
            return "https".equals(uri.getScheme()) && uri.getHost() != null && uri.getHost().endsWith(".apple.com");
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    // ================================================================ text

    /** For comparing names: width, case and every character that is not a letter or digit. */
    static String norm(String s) {
        if (s == null) return "";
        String n = Normalizer.normalize(s, Normalizer.Form.NFKC).toLowerCase(java.util.Locale.ROOT);
        StringBuilder b = new StringBuilder(n.length());
        for (int i = 0; i < n.length(); ) {
            int c = n.codePointAt(i);
            if (Character.isLetterOrDigit(c)) b.appendCodePoint(c);
            i += Character.charCount(c);
        }
        return b.toString();
    }

    /** The first of several credited artists, which is what the store searches well on. */
    static String firstArtist(String s) {
        if (s == null) return "";
        String[] parts = s.split("\\s*(/|、|,|，|&| feat\\.? | ft\\. | x )\\s*");
        return parts.length == 0 ? s.trim() : parts[0].trim();
    }

    // ================================================================ network

    /** Why the last request got nothing, for the diagnostics line. */
    private static volatile String lastFailure = "";

    private static String fetch(String url) {
        HttpURLConnection c = null;
        try {
            if (!fromApple(url)) return null;
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(6000);
            c.setReadTimeout(10000);
            c.setRequestProperty("User-Agent", UA);
            if (c.getResponseCode() != 200) {
                lastFailure = "HTTP " + c.getResponseCode();
                return null;
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            try (InputStream in = c.getInputStream()) {
                byte[] buf = new byte[32768];
                int n;
                while ((n = in.read(buf)) > 0 && out.size() < 8 * 1024 * 1024) out.write(buf, 0, n);
            }
            return out.toString("UTF-8");
        } catch (java.io.IOException e) {
            lastFailure = e.toString();
            return null;
        } finally {
            if (c != null) c.disconnect();
        }
    }

    // ================================================================ download

    /**
     * The motion artwork into `out` as a plain MP4. False for a variant this cannot use; a
     * Transient for a network that failed on the way.
     */
    static boolean download(String master, File out, boolean tall) throws Transient {
        String m3u = fetch(master);
        if (m3u == null) throw new Transient("master: " + lastFailure);
        String variant = pickVariant(master, m3u, tall ? TALL_SIDE : SQUARE_SIDE);
        if (variant == null) {
            return false;
        }
        String media = fetch(variant);
        if (media == null) throw new Transient("media playlist");
        List<long[]> ranges = new ArrayList<>();
        String uri = rangesOf(variant, media, ranges);
        if (uri == null || ranges.isEmpty()) {
            return false;
        }
        File raw = new File(out.getPath() + ".frag");
        File tmp = new File(out.getPath() + ".tmp");
        try {
            long bytes = 0;
            try (FileOutputStream os = new FileOutputStream(raw)) {
                // Contiguous ranges of one file are asked for as one; there is no gap to skip.
                int i = 0;
                while (i < ranges.size()) {
                    long from = ranges.get(i)[0], to = from + ranges.get(i)[1];
                    int j = i + 1;
                    while (j < ranges.size() && ranges.get(j)[0] == to) {
                        to += ranges.get(j)[1];
                        j++;
                    }
                    bytes += get(uri, from, to, os, MAX_BYTES - bytes);
                    i = j;
                }
            }
            remux(raw, tmp);
            if (!tmp.renameTo(out)) throw new java.io.IOException("rename");
            return true;
        } catch (Transient t) {
            throw t;
        } catch (Throwable t) {
            return false;
        } finally {
            raw.delete();
            tmp.delete();
        }
    }

    /**
     * The H.264 SDR stream at the largest size up to maxSide, the leanest of those at that
     * size. Apple lists several bitrates per size; the card is not 1080 wide anyway.
     */
    private static String pickVariant(String base, String m3u, int maxSide) {
        String best = null;
        int bestSide = 0;
        long bestBw = Long.MAX_VALUE;
        String[] lines = m3u.split("\n");
        for (int i = 0; i + 1 < lines.length; i++) {
            String l = lines[i].trim();
            if (!l.startsWith("#EXT-X-STREAM-INF:")) continue;
            String codecs = attr(l, "CODECS");
            String range = attr(l, "VIDEO-RANGE");
            String res = attr(l, "RESOLUTION");
            long bw = parseLong(attr(l, "BANDWIDTH"));
            if (codecs == null || !codecs.startsWith("avc1") || !"SDR".equals(range)
                    || res == null) {
                continue;
            }
            String[] wh = res.split("x");
            if (wh.length != 2) continue;
            int w = (int) parseLong(wh[0]), h = (int) parseLong(wh[1]);
            int side = Math.max(w, h);
            if (side > maxSide || w <= 0 || h <= 0) continue;
            if (side > bestSide || (side == bestSide && bw < bestBw)) {
                best = resolve(base, lines[i + 1].trim());
                bestSide = side;
                bestBw = bw;
            }
        }
        return best;
    }

    /** The ranges of the one file the media playlist addresses, init first. Null otherwise. */
    private static String rangesOf(String base, String media, List<long[]> out) {
        String file = null;
        long next = 0;
        String pendingRange = null;
        for (String raw : media.split("\n")) {
            String l = raw.trim();
            if (l.startsWith("#EXT-X-MAP:")) {
                String u = resolve(base, attr(l, "URI"));
                long[] r = range(attr(l, "BYTERANGE"), 0);
                if (u == null || r == null) return null;
                file = u;
                out.add(r);
                next = r[0] + r[1];
            } else if (l.startsWith("#EXT-X-BYTERANGE:")) {
                pendingRange = l.substring("#EXT-X-BYTERANGE:".length()).trim();
            } else if (!l.isEmpty() && !l.startsWith("#")) {
                String u = resolve(base, l);
                long[] r = pendingRange == null ? null : range(pendingRange, next);
                pendingRange = null;
                if (u == null || r == null) return null;
                if (file == null) file = u;
                if (!file.equals(u)) return null;   // segments in separate files: not handled
                out.add(r);
                next = r[0] + r[1];
            }
        }
        return file;
    }

    /** "len@offset", or "len" continuing from `next`, as {offset, len}. */
    private static long[] range(String spec, long next) {
        if (spec == null) return null;
        spec = spec.replace("\"", "").trim();
        int at = spec.indexOf('@');
        long len = parseLong(at < 0 ? spec : spec.substring(0, at));
        long off = at < 0 ? next : parseLong(spec.substring(at + 1));
        return len > 0 && off >= 0 ? new long[]{off, len} : null;
    }

    private static long get(String uri, long from, long to, FileOutputStream os, long budget)
            throws Transient, java.io.IOException {
        if (to - from > budget) throw new java.io.IOException("over " + MAX_BYTES + " bytes");
        HttpURLConnection c = null;
        try {
            if (!fromApple(uri)) throw new java.io.IOException("not an Apple server");
            c = (HttpURLConnection) new URL(uri).openConnection();
            c.setConnectTimeout(6000);
            c.setReadTimeout(10000);
            c.setRequestProperty("User-Agent", UA);
            c.setRequestProperty("Range", "bytes=" + from + "-" + (to - 1));
            int code = c.getResponseCode();
            if (code != 206 && !(code == 200 && from == 0)) {
                throw new Transient("range answered " + code);
            }
            long want = to - from, got = 0;
            byte[] buf = new byte[64 * 1024];
            try (InputStream in = c.getInputStream()) {
                int n;
                while (got < want && (n = in.read(buf, 0, (int) Math.min(buf.length, want - got))) > 0) {
                    os.write(buf, 0, n);
                    got += n;
                }
            }
            if (got != want) throw new Transient("short read " + got + "/" + want);
            return got;
        } catch (java.net.SocketException | java.net.SocketTimeoutException
                 | java.net.UnknownHostException e) {
            throw new Transient(e.toString());
        } finally {
            if (c != null) c.disconnect();
        }
    }

    /**
     * Fragments to a plain MP4 with its first sample at zero. Samples are copied, never decoded.
     * Apple's fragments start their clock wherever the master did; looped as they are, the player
     * would wait out that offset on every pass.
     */
    private static void remux(File src, File dst) throws java.io.IOException {
        MediaExtractor ex = new MediaExtractor();
        MediaMuxer mux = null;
        boolean started = false;
        try {
            ex.setDataSource(src.getPath());
            int track = -1;
            for (int i = 0; i < ex.getTrackCount(); i++) {
                String mime = ex.getTrackFormat(i).getString(MediaFormat.KEY_MIME);
                if (mime != null && mime.startsWith("video/avc")) {
                    track = i;
                    break;
                }
            }
            if (track < 0) throw new java.io.IOException("no H.264 track");
            ex.selectTrack(track);
            MediaFormat fmt = ex.getTrackFormat(track);
            mux = new MediaMuxer(dst.getPath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
            int out = mux.addTrack(fmt);
            mux.start();
            started = true;
            int cap = fmt.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)
                    ? fmt.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE) : 4 * 1024 * 1024;
            ByteBuffer buf = ByteBuffer.allocate(Math.max(cap, 1024 * 1024));
            MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
            long origin = -1;
            int samples = 0;
            while (true) {
                buf.clear();
                int n = ex.readSampleData(buf, 0);
                if (n < 0) break;
                long t = ex.getSampleTime();
                if (origin < 0) origin = t;
                int flags = (ex.getSampleFlags() & MediaExtractor.SAMPLE_FLAG_SYNC) != 0
                        ? MediaCodec.BUFFER_FLAG_KEY_FRAME : 0;
                info.set(0, n, Math.max(0L, t - origin), flags);
                mux.writeSampleData(out, buf, info);
                samples++;
                ex.advance();
            }
            if (samples == 0) throw new java.io.IOException("no samples");
        } finally {
            ex.release();
            if (mux != null) {
                try {
                    if (started) mux.stop();
                } catch (Throwable ignored) {
                }
                mux.release();
            }
        }
    }

    // ================================================================ playlist text

    private static String attr(String line, String name) {
        Matcher m = Pattern.compile("(?:^|[:,])" + Pattern.quote(name)
                + "=(\"[^\"]*\"|[^,]*)").matcher(line);
        if (!m.find()) return null;
        String v = m.group(1);
        return v.startsWith("\"") ? v.substring(1, v.length() - 1) : v;
    }

    private static String resolve(String base, String ref) {
        if (ref == null || ref.isEmpty()) return null;
        try {
            return new URL(new URL(base), ref).toString();
        } catch (Throwable t) {
            return null;
        }
    }

    private static long parseLong(String s) {
        try {
            return s == null ? 0L : Long.parseLong(s.trim());
        } catch (NumberFormatException e) {
            return 0L;
        }
    }
}
