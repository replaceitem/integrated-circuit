package net.replaceitem.integratedcircuit.client.circuit.renderer;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.replaceitem.integratedcircuit.circuit.Circuit;
import net.replaceitem.integratedcircuit.circuit.ComponentState;
import net.replaceitem.integratedcircuit.circuit.Components;
import net.replaceitem.integratedcircuit.circuit.components.PortComponent;
import net.replaceitem.integratedcircuit.client.circuit.ClientCircuit;
import net.replaceitem.integratedcircuit.client.config.DefaultConfig;
import net.replaceitem.integratedcircuit.client.gui.CircuitPlacer;
import net.replaceitem.integratedcircuit.util.ComponentPos;
import net.replaceitem.integratedcircuit.util.FlatDirection;
import org.jspecify.annotations.Nullable;

import static net.replaceitem.integratedcircuit.client.gui.IntegratedCircuitScreen.matchesMouse;

public class CircuitWidget extends AbstractWidget {
    private final ClientCircuit circuit;
    private final int renderComponentSize;
    private final CircuitPlacer placer;

    private boolean statedDragging = false;

    public static final int COMPONENT_SIZE = 16;
    public static final ComponentPos ORIGIN = new ComponentPos(-1, -1);
    public static final ComponentPos MAX = new ComponentPos(Circuit.SIZE + 1, Circuit.SIZE + 1);

    public CircuitWidget(ClientCircuit circuit, CircuitPlacer placer, int x, int y, int renderComponentSize) {
        super(x, y, (MAX.getX() - ORIGIN.getX()) * renderComponentSize, (MAX.getY() - ORIGIN.getY()) * renderComponentSize, Component.empty());
        this.circuit = circuit;
        this.placer = placer;
        this.renderComponentSize = renderComponentSize;
    }

    private void inCircuitTransform(GuiGraphicsExtractor graphics, Runnable runnable) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(getX(), getY());
        graphics.pose().scale(renderComponentSize);
        graphics.pose().translate(-ORIGIN.getX(), -ORIGIN.getY());
        graphics.pose().scale(1f / COMPONENT_SIZE);

        runnable.run();

        graphics.pose().popMatrix();
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        inCircuitTransform(graphics, () -> {
            for (FlatDirection direction : FlatDirection.VALUES) {
                ComponentState port = circuit.getPorts()[direction.getIndex()];
                ComponentPos pos = Circuit.PORT_POSITIONS.get(direction);
                renderStateInTransformAtComponentPos(graphics, port, pos.getX(), pos.getY(), 1);
            }

            for (int i = 0; i < Circuit.SIZE; i++) {
                for (int j = 0; j < Circuit.SIZE; j++) {
                    ComponentState componentState = circuit.getSection().getComponentState(i, j);
                    renderStateInTransformAtComponentPos(graphics, componentState, i, j, 1);
                }
            }
        });
    }

    public record CircuitStatusTexts(@Nullable Component left, @Nullable Component right) {}
    public CircuitStatusTexts getStatusText(int mouseX, int mouseY) {
        ComponentPos pos = getComponentPosAt(mouseX, mouseY);
        ComponentState componentState = circuit.getComponentState(pos);
        net.replaceitem.integratedcircuit.circuit.Component component = componentState.getComponent();

        int gridX = getGridXAt(mouseX);
        int gridY = getGridYAt(mouseY);

        Component leftSideText = null;
        Component rightSideText = null;

        if (circuit.isInside(pos)) {
            String componentName = component != Components.AIR
                    ? component.getName().getString()
                    : "";

            leftSideText = Component.literal(
                    String.format(
                            "(%d, %d) %s",
                            gridX,
                            gridY,
                            componentName
                    )
            );
        } else if (componentState.getComponent() instanceof PortComponent portComponent) {
            leftSideText = portComponent.getName();
        }

        var renderer = ComponentRenderers.get(component);
        if (renderer != null) {
            rightSideText = renderer.getHoverInfoText(componentState);
        }

        return new CircuitStatusTexts(leftSideText, rightSideText);
    }


    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        var clickedPos = getComponentPosAt((int) mouseX, (int) mouseY);
        return circuit.isInside(clickedPos) || Circuit.isPortPos(clickedPos);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {}

    @Override
    protected boolean isValidClickButton(MouseButtonInfo buttonInfo) {
        return true;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!this.isActive()) {
            return false;
        }

        if (this.isValidClickButton(event.buttonInfo())) {
            boolean isMouseOver = this.isMouseOver(event.x(), event.y());
            if (isMouseOver) {
                this.onClick(event, doubleClick);
                return true;
            }
        }

        return false;
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        boolean isPlace = matchesMouse(DefaultConfig.getConfig().getPlaceKeybind(), event.button());
        boolean isDestroy = !isPlace && matchesMouse(DefaultConfig.getConfig().getDestroyKeybind(), event.button());
        boolean isPick = !isDestroy && matchesMouse(DefaultConfig.getConfig().getPickKeybind(), event.button());

        var clickedPos = getComponentPosAt((int) event.x(), (int) event.y());

        if (circuit.isInside(clickedPos)) {
            if (isPlace) {
                ComponentState state = circuit.getComponentState(clickedPos);
                if (state.isAir()) {
                    placeComponent(clickedPos);
                    statedDragging = true;
                } else {
                    circuit.useComponent(clickedPos, circuit.getContext().getPlayer());
                }
                return;
            }

            if (isDestroy) {
                breakComponent(clickedPos);
                statedDragging = true;
                return;
            }

            if (isPick) {
                ComponentState state = circuit.getComponentState(clickedPos);
                net.replaceitem.integratedcircuit.circuit.Component component = state.getComponent();
                this.placer.updateCursorState(component);
                return;
            }
        } else if(Circuit.isPortPos(clickedPos)) {
            if (isPlace && Circuit.isPortPos(clickedPos)) {
                circuit.useComponent(clickedPos, circuit.getContext().getPlayer());
                return;
            }
        }
    }

    @Override
    protected void onDrag(MouseButtonEvent event, double dx, double dy) {
        if (statedDragging) {
            ComponentPos mousePos = getComponentPosAt((int) event.x(), (int) event.y());
            if (circuit.isInside(mousePos)) {
                boolean isPlace = matchesMouse(DefaultConfig.getConfig().getPlaceKeybind(), event.button());
                boolean isDestroy = !isPlace && matchesMouse(DefaultConfig.getConfig().getDestroyKeybind(), event.button());
                if (isPlace) {
                    placeComponent(mousePos);
                } else if (isDestroy) {
                    breakComponent(mousePos);
                }
            }
        }
    }


    private void breakComponent(ComponentPos pos) {
        circuit.breakComponentState(pos);
    }

    private void placeComponent(ComponentPos pos) {
        ComponentState state = circuit.getComponentState(pos);

        var cursorState = this.placer.getCursorState();
        if (state.isAir() && cursorState != null) {
            circuit.placeComponentState(
                    pos,
                    cursorState.getComponent(),
                    placer.getCursorRotation()
            );
        }
    }

    public int getGridPosX(int gridX) {
        return this.getX() + (gridX - ORIGIN.getX()) * renderComponentSize;
    }
    public int getGridPosY(int gridY) {
        return this.getY() + (gridY - ORIGIN.getY()) * renderComponentSize;
    }

    public int getGridXAt(int pixelX) {
        return Math.floorDiv(pixelX - this.getX(), renderComponentSize) + ORIGIN.getX();
    }
    public int getGridYAt(int pixelY) {
        return Math.floorDiv(pixelY - this.getY(), renderComponentSize) + ORIGIN.getY();
    }

    public ComponentPos getComponentPosAt(int pixelX, int pixelY) {
        return new ComponentPos(getGridXAt(pixelX), getGridYAt(pixelY));
    }

    private void renderStateInTransformAtComponentPos(GuiGraphicsExtractor graphics, ComponentState state, int x, int y, float a) {
        renderStateInTransformAt(graphics, state, x * COMPONENT_SIZE, y * COMPONENT_SIZE, a);
    }

    protected static void renderStateInTransformAt(GuiGraphicsExtractor graphics, ComponentState state, int x, int y, float a) {
        var renderer = ComponentRenderers.get(state.getComponent());
        if(renderer != null) {
            renderer.extractRenderState(graphics, x, y, a, state);
        }
    }

    public void renderStateAtComponentPos(GuiGraphicsExtractor graphics, ComponentState state, int x, int y, float a) {
        inCircuitTransform(graphics, () -> {
            renderStateInTransformAtComponentPos(graphics, state, x, y, a);
        });
    }

    public static Component getSignalStrengthText(int signalStrength) {
        int color = RedstoneWireBlock.getColorForPower(signalStrength);
        return Component.literal(String.valueOf(signalStrength)).withStyle(style -> style.withColor(color));
    }
}
