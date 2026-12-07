// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Lewewe (HyperCanvas, https://github.com/Lewewe/HyperCanvas)
package com.os4.canvas;

import android.app.Activity;
import android.os.Bundle;

/** Starts the module in the foreground so LSPosed can deliver its service and approval UI. */
public final class ActivationActivity extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        ScopeRequester.request();
        finish();
    }
}
