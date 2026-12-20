package net.thonyy.quickmine.client;

/** Tracks press edges so holding the activation key never repeatedly toggles it. */
public final class ActivationState {
    private boolean active;
    private boolean wasDown;
    private boolean wasToggleMode;
    private boolean modeKnown;

    public boolean update(boolean down, boolean clicked, boolean canActivate, boolean toggleMode) {
        if (!canActivate) {
            active = false;
        } else if (modeKnown && toggleMode != wasToggleMode) {
            active = false;
        } else if (toggleMode) {
            if ((down || clicked) && !wasDown) {
                active = !active;
            }
        } else {
            active = down;
        }
        wasDown = down;
        wasToggleMode = toggleMode;
        modeKnown = true;
        return active;
    }

    /**
     * Action bar message for a change of the active state, or null. Only toggle mode announces it: there the
     * state outlives the key press. In hold mode the preview already shows it, and a message on every press
     * and release would flicker and replace more useful ones, such as the Tool Protection notice.
     */
    public static String messageKey(boolean active, boolean toggleMode) {
        if (!toggleMode) {
            return null;
        }
        return active ? "message.quickmine.enabled" : "message.quickmine.disabled";
    }

    public boolean isActive() {
        return active;
    }

    public void reset() {
        active = false;
        wasDown = false;
        modeKnown = false;
    }
}
