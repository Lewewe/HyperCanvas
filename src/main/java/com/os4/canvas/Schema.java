// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Lewewe (HyperCanvas, https://github.com/Lewewe/HyperCanvas)
package com.os4.canvas;

import android.content.Context;
import android.content.res.Configuration;
import android.os.Bundle;
import android.widget.RemoteViews;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Locale;

/**
 * HyperCanvas's settings page as data, for HMC-E's Extensions page to draw (the provider's
 * {@code schema}). The format is HMC-E's, see its ExtensionSchema.kt. Strings come in the
 * language tag HMC-E passes, its own.
 */
final class Schema {
    private Schema() {}

    /** An HMC-E from before Apple Music covers and the cover styles would leave them looking broken. */
    static boolean hostPlaysVideos(Context context) {
        return hostHas(context, "hypercanvas.videoCovers");
    }

    static boolean hostHas(Context context, String flag) {
        try {
            Bundle meta = context.getPackageManager().getApplicationInfo("top.yzc26623.HMCEnhanced",
                    android.content.pm.PackageManager.GET_META_DATA).metaData;
            return meta != null && meta.getBoolean(flag);
        } catch (android.content.pm.PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    static Bundle build(Context context, String localeTag, boolean dark, boolean spotifyLoaded, int cached, int appleCached) {
        Context c = context;
        if (localeTag != null) {
            Configuration config = new Configuration(context.getResources().getConfiguration());
            config.setLocale(Locale.forLanguageTag(localeTag));
            c = context.createConfigurationContext(config);
        }
        Bundle enabled = item(c, "switch", "enabled", R.string.schema_canvas, R.string.schema_canvas_summary);
        Bundle renderer = item(c, "choice", "renderer", R.string.schema_renderer, R.string.schema_renderer_summary, "enabled");
        renderer.putStringArrayList("choices", new ArrayList<>(Arrays.asList(
            c.getString(R.string.schema_renderer_texture), c.getString(R.string.schema_renderer_gles))));
        // The OpenGL renderer has its own surface, which the glass cannot sample.
        Bundle glass = item(c, "switch", "clockGlass", R.string.schema_clock_glass, R.string.schema_clock_glass_summary,
            "enabled", "renderer=0");
        Bundle cache = item(c, "text", "count", 0, 0, "enabled");
        cache.putString("text", c.getString(R.string.schema_cache));
        Bundle note = item(c, "text", null, 0, 0);
        note.putString("text", c.getString(R.string.schema_note));
        ArrayList<Bundle> groups = new ArrayList<>();
        groups.add(group(null, enabled));
        boolean views = hostHas(context, "hypercanvas.spotifyCard");
        boolean card = views && installed(context, "com.spotify.music");
        if (hostPlaysVideos(context)) {
            if (card)
                groups.add(group("Spotify", spotifyCard(c, dark, spotifyLoaded, cached)));
            groups.add(group("Spotify", style(c, "styleSpotify")));
            if (views && installed(context, "com.apple.android.music"))
                groups.add(group("Apple Music", appleCard(c, dark, appleCached)));
            groups.add(group("Apple Music", style(c, "styleApple")));
        } else {
            Bundle update = item(c, "text", null, 0, 0);
            update.putString("text", c.getString(R.string.schema_update_host));
            groups.add(group(null, update));
        }
        groups.add(group(null, renderer,
            item(c, "switch", "showInPill", R.string.schema_show_in_pill, R.string.schema_show_in_pill_summary, "enabled"),
            glass));
        groups.add(group(null, slider(c, "dim", R.string.schema_dim, 80, 35, "%"),
            slider(c, "blur", R.string.schema_cover_blur, 40, 18, ""),
            slider(c, "coverDim", R.string.schema_cover_dim, 80, 45, "%")));
        // The cards carry their own counts.
        if (!card && !(views && installed(context, "com.apple.android.music"))) groups.add(group(null, cache));
        groups.add(group(null, note));
        Bundle out = new Bundle();
        out.putParcelableArrayList("groups", groups);
        return out;
    }

    /**
     * Canvas comes from a hook inside Spotify: the card asks for its scope, restarts Spotify until
     * the hook has loaded there, and then only reports. Drawn
     * here, so its look can change without a new HMC-E; [dark] is HMC-E's theme, not the system's.
     */
    private static Bundle spotifyCard(Context c, boolean dark, boolean loaded, int cached) {
        boolean scoped = ScopeRequester.spotifyScoped();
        RemoteViews card = new RemoteViews(BuildConfig.APPLICATION_ID, R.layout.card_state);
        card.setTextViewText(R.id.title, c.getString(R.string.schema_spotify_hook));
        card.setTextViewText(R.id.summary, c.getString(!scoped ? R.string.schema_spotify_unhooked
                : loaded ? R.string.schema_spotify_running : R.string.schema_spotify_hooked)
                + "\n" + c.getString(R.string.schema_cache, cached));
        card.setTextColor(R.id.title, dark ? 0xFFF2F2F2 : 0xFF000000);
        card.setTextColor(R.id.summary, dark ? 0xB3FFFFFF : 0x99000000);
        card.setImageViewResource(R.id.icon, scoped && loaded ? R.drawable.ic_state_ok : R.drawable.ic_state_off);
        // Amber between the two: allowed, not yet loaded.
        if (scoped && !loaded) card.setInt(R.id.icon, "setColorFilter", 0xFFE0A100);
        Bundle b = item(c, "view", null, 0, 0);
        b.putParcelable("views", card);
        if (!scoped || !loaded) b.putString("method", scoped ? "restartSpotify" : "requestSpotify");
        return b;
    }

    /** Apple's covers need no hook, so this only reports; in Apple Music's red. */
    private static Bundle appleCard(Context c, boolean dark, int cached) {
        RemoteViews card = new RemoteViews(BuildConfig.APPLICATION_ID, R.layout.card_state);
        card.setTextViewText(R.id.title, "Apple Music");
        card.setTextViewText(R.id.summary, c.getString(R.string.schema_apple_summary)
                + "\n" + c.getString(R.string.schema_cache_apple, cached));
        card.setTextColor(R.id.title, dark ? 0xFFF2F2F2 : 0xFF000000);
        card.setTextColor(R.id.summary, dark ? 0xB3FFFFFF : 0x99000000);
        card.setImageViewResource(R.id.icon, R.drawable.ic_state_apple);
        card.setInt(R.id.card, "setBackgroundColor", 0x40FA2D48);
        Bundle b = item(c, "view", null, 0, 0);
        b.putParcelable("views", card);
        return b;
    }

    private static boolean installed(Context context, String pkg) {
        try { context.getPackageManager().getPackageInfo(pkg, 0); return true; }
        catch (android.content.pm.PackageManager.NameNotFoundException e) { return false; }
    }

    private static Bundle item(Context c, String type, String key, int title, int summary, String... requires) {
        Bundle b = new Bundle();
        b.putString("type", type);
        if (key != null) b.putString("key", key);
        if (title != 0) b.putString("title", c.getString(title));
        if (summary != 0) b.putString("summary", c.getString(summary));
        if (requires.length > 0) b.putStringArray("requires", requires);
        return b;
    }

    /** How one player's video shows: behind the player page, or in the place of the big cover art. */
    private static Bundle style(Context c, String key) {
        Bundle b = item(c, "choice", key, R.string.schema_style, R.string.schema_style_summary, "enabled");
        b.putStringArrayList("choices", new ArrayList<>(Arrays.asList(
            c.getString(R.string.schema_style_full), c.getString(R.string.schema_style_cover))));
        b.putInt("fullCover", 1);
        return b;
    }

    private static Bundle slider(Context c, String key, int title, int max, int detent, String unit) {
        Bundle b = item(c, "slider", key, title, 0, "enabled");
        b.putInt("min", 0);
        b.putInt("max", max);
        b.putInt("detent", detent);
        b.putString("unit", unit);
        return b;
    }

    /** [tab] puts the card under that tab in HMC-E's tab row; older HMC-E ignores it and stacks the cards. */
    private static Bundle group(String tab, Bundle... items) {
        Bundle b = new Bundle();
        if (tab != null) b.putString("tab", tab);
        b.putParcelableArrayList("items", new ArrayList<>(Arrays.asList(items)));
        return b;
    }
}
