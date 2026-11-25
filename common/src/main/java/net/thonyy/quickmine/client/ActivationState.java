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

    public boolean isActive() {
        return active;
    }

    public void reset() {
        active = false;
        wasDown = false;
        modeKnown = false;
    }
}
