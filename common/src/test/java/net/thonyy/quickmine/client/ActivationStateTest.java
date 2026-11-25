package net.thonyy.quickmine.client;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ActivationStateTest {
    @Test void shortTapBetweenTicksStillToggles() {
        var state = new ActivationState();
        assertTrue(state.update(false, true, true, true));
        assertTrue(state.update(false, false, true, true));
        assertFalse(state.update(false, true, true, true));
    }

    @Test void repeatEventsDuringAHeldKeyDoNotToggleAgain() {
        var state = new ActivationState();
        assertTrue(state.update(true, true, true, true));
        assertTrue(state.update(true, true, true, true));
        assertTrue(state.update(false, true, true, true));
    }

    @Test void holdModeRequiresTheKeyToRemainDown() {
        var state = new ActivationState();
        assertTrue(state.update(true, false, true, false));
        assertTrue(state.update(true, false, true, false));
        assertFalse(state.update(false, false, true, false));
    }

    @Test void toggleUsesPressEdgesAndStartsOnTheFirstPress() {
        var state = new ActivationState();
        assertTrue(state.update(true, false, true, true));
        for (int tick = 0; tick < 20; tick++) {
            assertTrue(state.update(true, false, true, true));
        }
        assertTrue(state.update(false, false, true, true));
        assertFalse(state.update(true, false, true, true));
        assertFalse(state.update(false, false, true, true));
    }

    @Test void MenuOrLostFocusDisablesToggleAndRequiresANewPress() {
        var state = new ActivationState();
        assertTrue(state.update(true, false, true, true));
        assertFalse(state.update(true, false, false, true));
        assertFalse(state.update(true, false, true, true));
        assertFalse(state.update(false, false, true, true));
        assertTrue(state.update(true, false, true, true));
    }

    @Test void typingInAMenuDoesNotArmToggle() {
        var state = new ActivationState();
        assertFalse(state.update(true, false, false, true));
        assertFalse(state.update(false, false, false, true));
        assertFalse(state.update(false, false, true, true));
    }

    @Test void reconnectResetsAnActiveToggle() {
        var state = new ActivationState();
        state.update(true, false, true, true);
        state.reset();
        assertFalse(state.isActive());
        assertFalse(state.update(false, false, true, true));
        assertTrue(state.update(true, false, true, true));
    }

    @Test void changingModeDoesNotCarryActiveStateAcrossModes() {
        var state = new ActivationState();
        assertTrue(state.update(true, false, true, false));
        assertFalse(state.update(true, false, true, true));
        assertFalse(state.update(false, false, true, true));
        assertTrue(state.update(true, false, true, true));
    }
}
