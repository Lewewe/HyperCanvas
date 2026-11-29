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
 * window, so they see the wallpaper under the Canvas. While the Canvas shows, they sample inside
 * the window instead, the way the ColorOS pill's glass does, and so take in the video. The card
 * and notifications always do; the clock only with the host's clockGlass setting.
 */
final class ClockGlass {
    /** Each clock blur container and the pass-through SystemUI last asked for it. */
    private static final Map<View, Boolean> asked = new WeakHashMap<>();
    /** Every other keyguard view sampling through the window: whether it shut out what is below. */
    private static final Map<View, Boolean> others = new WeakHashMap<>();
    private static WeakReference<View> keyguardRoot = new WeakReference<>(null);
    private static boolean inWindow, clockInWindow, switching;
    private static Method pass, passing, containBelow;
    private static Field shutBelow;

    /** Whether the lock screen's glass samples the Canvas right now. */
    static boolean active() { return inWindow; }

    /** From the hook on com.miui.clock.utils.MiuiBlurUtils.setPassWindowBlurEnabled(View, boolean). */
    static boolean filter(View view, boolean enabled) {
        if (view == null) return enabled;
        synchronized (asked) { asked.put(view, enabled); }
        return enabled && !clockInWindow;
    }

    /** From the hook on View.setPassWindowBlurEnabled: a card or notification dressed again. */
    static boolean filterView(View view, boolean enabled) {
        // Our own switch passes through here too and must not overwrite what SystemUI asked.
        if (switching || !inWindow || !enabled || asked.containsKey(view)
                || view.getRootView() != keyguardRoot.get()) return enabled;
        try { take(view); } catch (ReflectiveOperationException e) { return enabled; }
        return false;
    }

    /** Main thread. [root] is the keyguard's root view; [clock] is only ever on with [value]. */
    static void set(boolean value, boolean clock, View root) {
        if (inWindow == value && clockInWindow == clock) return;
        switching = true;
        try {
            if (pass == null) {
                pass = View.class.getMethod("setPassWindowBlurEnabled", boolean.class);
                passing = View.class.getMethod("getPassWindowBlurEnabled");
                containBelow = View.class.getMethod("disableMiBackgroundContainBelow", boolean.class);
                try {
                    shutBelow = View.class.getDeclaredField("mDisableBackgroundContainBelow");
                    shutBelow.setAccessible(true);
                } catch (NoSuchFieldException e) { shutBelow = null; }
            }
            if (clockInWindow != clock) synchronized (asked) {
                clockInWindow = clock;
                for (Map.Entry<View, Boolean> entry : asked.entrySet()) {
                    if (!entry.getValue()) continue;
                    pass.invoke(entry.getKey(), !clock);
                    // SystemUI shuts out what is drawn below the container; the video is drawn there.
                    containBelow.invoke(entry.getKey(), !clock);
                    entry.getKey().invalidate();
                }
            }
            if (inWindow == value) return;
            inWindow = value;
            if (value) {
                keyguardRoot = new WeakReference<>(root);
                if (root != null) collect(root);
            } else {
                for (Map.Entry<View, Boolean> entry : others.entrySet()) {
                    pass.invoke(entry.getKey(), true);
                    containBelow.invoke(entry.getKey(), entry.getValue());
                    entry.getKey().invalidate();
                }
                others.clear();
            }
        } catch (ReflectiveOperationException e) {
            CanvasModule.note("Glass switch failed: " + e);
        } finally {
            switching = false;
        }
        CanvasModule.note("Lock screen glass samples " + (value ? "the Canvas" : "the wallpaper")
                + ", clock " + (clockInWindow ? "too" : "not") + " (" + others.size() + " views)");
    }

    private static void collect(View view) throws ReflectiveOperationException {
        if (!asked.containsKey(view) && (Boolean) passing.invoke(view)) take(view);
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) collect(group.getChildAt(i));
        }
    }

    private static void take(View view) throws ReflectiveOperationException {
        boolean wasSwitching = switching;
        switching = true;
        try {
            if (!others.containsKey(view)) others.put(view, shutBelow == null || shutBelow.getBoolean(view));
            pass.invoke(view, false);
            containBelow.invoke(view, false);
            view.invalidate();
        } finally {
            switching = wasSwitching;
        }
    }
}
