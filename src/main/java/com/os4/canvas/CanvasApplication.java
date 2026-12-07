// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Lewewe (HyperCanvas, https://github.com/Lewewe/HyperCanvas)
package com.os4.canvas;
import android.app.Application;
public final class CanvasApplication extends Application {
    @Override public void onCreate() { super.onCreate(); ScopeRequester.init(this); }
}
