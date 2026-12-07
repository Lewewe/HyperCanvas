// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Lewewe (HyperCanvas, https://github.com/Lewewe/HyperCanvas)
package com.os4.canvas;

import android.view.View;
import android.view.ViewGroup;
import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * The lock screen's glass and blur (clock, media card, notifications) sample through SystemUI's
 * window, and SystemUI shuts out what its own window draws below them, so they see only the
 * wallpaper under the Canvas. While the Canvas shows, they take in what is drawn below them as
 * well: the wallpaper and the video over it, blended at the video's own alpha, so a Canvas
 * fading in or out carries the glass with it. The card and notifications always do; the clock
 * only with the host's clockGlass setting.
 */
final class ClockGlass {
    /** Each clock blur container and whether SystemUI set it to sample through the window. */
    private static final Map<View, Boolean> asked = new WeakHashMap<>();
    /** Every other keyguard view sampling through the window: whether SystemUI shuts out what is below. */
    private static final Map<View, Boolean> others = new WeakHashMap<>();
    private static WeakReference<View> keyguardRoot = new WeakReference<>(null);
    private static boolean inWindow, clockInWindow, own;
    private static Method passing, containBelow;
    private static Field shutBelow;

    /** Whether the lock screen's glass takes in the Canvas right now. */
    static boolean active() { return inWindow; }

    /** From the hook on com.miui.clock.utils.MiuiBlurUtils.setPassWindowBlurEnabled(View, boolean). */
    static void clockContainer(View view, boolean enabled) {
        if (view == null) return;
        synchronized (asked) { asked.put(view, enabled); }
    }

    /** From the hook on View.setPassWindowBlurEnabled: a card or notification dressed again. */
    static void dressed(View view, boolean enabled) {
        if (inWindow && enabled && !asked.containsKey(view) && view.getRootView() == keyguardRoot.get()) take(view);
    }

    /** From the hook on View.disableMiBackgroundContainBelow: what SystemUI asks is kept for later. */
    static boolean filterBelow(View view, boolean shut) {
        if (own) return shut;
        if (inWindow && others.containsKey(view)) { others.put(view, shut); return false; }
        if (clockInWindow && Boolean.TRUE.equals(asked.get(view))) return false;
        return shut;
    }

    /** Main thread. [root] is the keyguard's root view; [clock] is only ever on with [value]. */
    static void set(boolean value, boolean clock, View root) {
        if (inWindow == value && clockInWindow == clock) return;
        if (!resolve()) return;
        if (clockInWindow != clock) synchronized (asked) {
            clockInWindow = clock;
            for (Map.Entry<View, Boolean> entry : asked.entrySet())
                if (entry.getValue()) below(entry.getKey(), !clock);
        }
        if (inWindow != value) {
            inWindow = value;
            if (value) {
                keyguardRoot = new WeakReference<>(root);
                if (root != null) collect(root);
            } else {
                for (Map.Entry<View, Boolean> entry : others.entrySet()) below(entry.getKey(), entry.getValue());
                others.clear();
            }
        }
        CanvasModule.note("Lock screen glass takes in " + (value ? "the Canvas" : "the wallpaper only")
                + ", clock " + (clockInWindow ? "too" : "not") + " (" + others.size() + " views)");
    }

    private static boolean resolve() {
        if (containBelow != null) return true;
        try {
            passing = View.class.getMethod("getPassWindowBlurEnabled");
            containBelow = View.class.getMethod("disableMiBackgroundContainBelow", boolean.class);
        } catch (NoSuchMethodException e) {
            CanvasModule.note("Glass switch unavailable: " + e);
            return false;
        }
        try {
            shutBelow = View.class.getDeclaredField("mDisableBackgroundContainBelow");
            shutBelow.setAccessible(true);
        } catch (NoSuchFieldException e) { shutBelow = null; }
        return true;
    }

    private static void collect(View view) {
        try {
            if (!asked.containsKey(view) && (Boolean) passing.invoke(view)) take(view);
        } catch (ReflectiveOperationException ignored) { }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) collect(group.getChildAt(i));
        }
    }

    private static void take(View view) {
        if (others.containsKey(view)) return;
        boolean shut = true;
        try { if (shutBelow != null) shut = shutBelow.getBoolean(view); } catch (IllegalAccessException ignored) { }
        others.put(view, shut);
        below(view, false);
    }

    private static void below(View view, boolean shut) {
        if (!resolve()) return;
        own = true;
        try {
            containBelow.invoke(view, shut);
            view.invalidate();
        } catch (ReflectiveOperationException e) {
            CanvasModule.note("Glass switch failed: " + e);
        } finally {
            own = false;
        }
    }
}
