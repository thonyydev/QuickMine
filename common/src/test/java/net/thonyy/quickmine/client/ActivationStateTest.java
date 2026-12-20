package net.thonyy.quickmine.client;

import net.thonyy.quickmine.MiningShape;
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

    @Test void holdModeShowsNoEnabledOrDisabledMessage() {
        assertNull(ActivationState.messageKey(true, false));
        assertNull(ActivationState.messageKey(false, false));
    }

    @Test void toggleModeAnnouncesBothStates() {
        assertEquals("message.quickmine.enabled", ActivationState.messageKey(true, true));
        assertEquals("message.quickmine.disabled", ActivationState.messageKey(false, true));
    }

    @Test void activeShapesStayOnTheHudLine() {
        assertTrue(ActivationState.hudShowsShape(true, MiningShape.STAIRS, 60_000L));
        assertTrue(ActivationState.hudShowsShape(true, MiningShape.TUNNEL, 0L));
    }

    @Test void veinIsShownOnTheSameLineOnlyRightAfterSwitchingToIt() {
        assertTrue(ActivationState.hudShowsShape(true, MiningShape.VEIN, 0L));
        assertTrue(ActivationState.hudShowsShape(true, MiningShape.VEIN, ActivationState.VEIN_LABEL_MILLIS - 1));
        assertFalse(ActivationState.hudShowsShape(true, MiningShape.VEIN, ActivationState.VEIN_LABEL_MILLIS));
    }

    @Test void changesWhileInactiveAreNotOnTheHudLine() {
        // Then KeyBindings shows the shape in the action bar instead.
        assertFalse(ActivationState.hudShowsShape(false, MiningShape.LAYER, 0L));
    }
}
