package com.ozzo.pixelcat;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;

/**
 * Optional. It reports two things and nothing else:
 *   - which app just came to the front (a package name, so the cat can react to games,
 *     social apps and music players),
 *   - "a scroll just happened" (no direction, no content).
 * It never reads window content (canRetrieveWindowContent=false in the XML), never stores
 * text, and the whole app works without it - it just has less to react to.
 */
public class CatAccessibilityService extends AccessibilityService {
    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null) return;
        int type = event.getEventType();
        CharSequence pkg = event.getPackageName();
        if (type == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            if (pkg != null) Scene.setApp(pkg.toString());
        } else if (type == AccessibilityEvent.TYPE_VIEW_SCROLLED) {
            if (pkg != null) Scene.setApp(pkg.toString());
            ScrollBus.mark();
        }
    }

    @Override
    public void onInterrupt() { }
}
