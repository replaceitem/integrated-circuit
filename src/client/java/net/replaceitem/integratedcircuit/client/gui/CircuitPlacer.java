package net.replaceitem.integratedcircuit.client.gui;

import net.replaceitem.integratedcircuit.circuit.Component;
import net.replaceitem.integratedcircuit.circuit.ComponentState;
import net.replaceitem.integratedcircuit.circuit.components.FacingComponent;
import net.replaceitem.integratedcircuit.util.FlatDirection;
import org.jspecify.annotations.Nullable;

/** Tracks the hand state across circuit screen and circuit widget **/
public class CircuitPlacer {
    private FlatDirection cursorRotation = FlatDirection.NORTH;
    private @Nullable ComponentState cursorState = null;

    @Nullable
    public ComponentState getCursorState() {
        return cursorState;
    }

    public FlatDirection getCursorRotation() {
        return cursorRotation;
    }


    public void updateCursorState(@Nullable Component component) {
        if (component != null) {
            this.cursorState = component.getDefaultState();

            if (component instanceof FacingComponent) {
                this.cursorState = this.cursorState.setValue(
                        FacingComponent.FACING,
                        this.cursorRotation
                );
            }
        } else {
            this.cursorState = null;
        }
    }

    public void rotateComponent(int amount) {
        if (this.cursorState != null && this.cursorState.getComponent() instanceof FacingComponent) {
            this.cursorRotation = this.cursorRotation.rotated(amount);
            this.cursorState = this.cursorState.setValue(FacingComponent.FACING, this.cursorRotation);
        }
    }
}
