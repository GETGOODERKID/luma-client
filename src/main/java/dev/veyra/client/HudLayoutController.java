package dev.veyra.client;

import java.util.List;

/**
 * Shared pointer-capture and layout controller for every movable Veyra HUD item.
 * Elements expose their rendered bounds and layout values; the controller never
 * guesses from a renderer-specific origin or accumulates frame deltas.
 */
public final class HudLayoutController {
    public record Bounds(int x, int y, int width, int height) {
        public boolean contains(double px, double py) {
            return px >= x && py >= y && px <= x + width && py <= y + height;
        }
    }

    public interface Element {
        int id();
        Bounds bounds();
        boolean locked();
        float offsetX();
        float offsetY();
        float widthScale();
        float heightScale();
        void offsetX(float value);
        void offsetY(float value);
        void widthScale(float value);
        void heightScale(float value);
    }

    private List<Element> elements = List.of();
    private Element selected;
    private Element dragging;
    private Bounds startBounds;
    private double pressX, pressY, grabX, grabY;
    private float startOffsetX, startOffsetY, startWidthScale, startHeightScale;
    private int resizeEdges;

    public void setElements(List<Element> next) {
        elements = List.copyOf(next);
        if (selected != null) selected = find(selected.id());
        if (dragging != null) dragging = find(dragging.id());
        if (selected == null) clearDrag();
    }

    private Element find(int id) {
        for (Element element : elements) if (element.id() == id) return element;
        return null;
    }

    public int selectedId() {
        return selected == null ? -1 : selected.id();
    }

    public boolean dragging() {
        return dragging != null;
    }

    public void clearSelection() {
        selected = null;
        clearDrag();
    }

    public boolean press(double mouseX, double mouseY) {
        // Resize grips extend beyond the visible rectangle. Test the selected
        // element's grips first so an edge press can never fall through to move.
        if (selected != null && !selected.locked()) {
            Bounds selectedBounds = selected.bounds();
            int selectedEdges = hitResize(selectedBounds, mouseX, mouseY);
            if (selectedEdges != 0) {
                beginDrag(selected, selectedBounds, mouseX, mouseY, selectedEdges);
                return true;
            }
        }
        for (int i = elements.size() - 1; i >= 0; i--) {
            Element element = elements.get(i);
            Bounds bounds = element.bounds();
            if (!bounds.contains(mouseX, mouseY)) continue;

            boolean wasSelected = selected != null && selected.id() == element.id();
            selected = element;
            clearDrag();
            if (element.locked()) return true;

            int edges = wasSelected ? hitResize(bounds, mouseX, mouseY) : 0;
            beginDrag(element, bounds, mouseX, mouseY, edges);
            return true;
        }

        selected = null;
        clearDrag();
        return false;
    }

    private void beginDrag(Element element, Bounds bounds, double mouseX, double mouseY, int edges) {
        clearDrag();
        dragging = element;
        startBounds = bounds;
        pressX = mouseX;
        pressY = mouseY;
        grabX = mouseX - bounds.x();
        grabY = mouseY - bounds.y();
        startOffsetX = element.offsetX();
        startOffsetY = element.offsetY();
        startWidthScale = element.widthScale();
        startHeightScale = element.heightScale();
        resizeEdges = edges;
    }

    public boolean drag(double mouseX, double mouseY, int screenWidth, int screenHeight) {
        if (dragging == null || startBounds == null || dragging.locked()) return false;
        Element element = dragging;
        double dx = mouseX - pressX;
        double dy = mouseY - pressY;
        float sw = Math.max(1, screenWidth);
        float sh = Math.max(1, screenHeight);

        if (resizeEdges == 0) {
            // Keep movement tied to the original grab point so the element
            // never jumps under the cursor. Integer screen coordinates are
            // the renderer's natural precision; alignment is applied only nearby.
            int targetX = (int) Math.round(mouseX - grabX);
            int targetY = (int) Math.round(mouseY - grabY);
            int[] aligned = snapPosition(element, targetX, targetY, screenWidth, screenHeight);
            element.offsetX(clampOffset(startOffsetX + (aligned[0] - startBounds.x()) / sw));
            element.offsetY(clampOffset(startOffsetY + (aligned[1] - startBounds.y()) / sh));
            return true;
        }

        boolean left = (resizeEdges & 1) != 0;
        boolean right = (resizeEdges & 2) != 0;
        boolean top = (resizeEdges & 4) != 0;
        boolean bottom = (resizeEdges & 8) != 0;

        if (left || right) {
            float targetWidth = startBounds.width() + (float) (right ? dx : -dx);
            float next = startWidthScale * targetWidth / Math.max(12, startBounds.width());
            element.widthScale(clampScale(next));
        }
        if (top || bottom) {
            float targetHeight = startBounds.height() + (float) (bottom ? dy : -dy);
            float next = startHeightScale * targetHeight / Math.max(10, startBounds.height());
            element.heightScale(clampScale(next));
        }

        // Resizing changes dimensions only. Preserve the element's original
        // top-left position even for right-anchored scoreboard/chat renderers.
        Bounds resized = element.bounds();
        element.offsetX(clampOffset(startOffsetX + (startBounds.x() - resized.x()) / sw));
        element.offsetY(clampOffset(startOffsetY + (startBounds.y() - resized.y()) / sh));
        return true;
    }

    public boolean release() {
        boolean wasDragging = dragging != null;
        clearDrag();
        return wasDragging;
    }

    private void clearDrag() {
        dragging = null;
        startBounds = null;
        resizeEdges = 0;
    }

    /**
     * Snap only when the moving element approaches another HUD element's
     * edges or centre. There is deliberately no permanent grid: the pointer
     * remains smooth and can be placed freely between alignment points.
     */
    private int[] snapPosition(Element moving, int x, int y, int screenWidth, int screenHeight) {
        int snappedX = x;
        int snappedY = y;
        // Keep snapping subtle: a two-pixel capture radius gives alignment
        // assistance without pulling the HUD toward nearby elements.
        final int tolerance = 2;
        int movingW = moving.bounds().width();
        int movingH = moving.bounds().height();
        int bestX = tolerance + 1, bestY = tolerance + 1;
        for (Element other : elements) {
            if (other.id() == moving.id()) continue;
            Bounds b = other.bounds();
            int[] xTargets = {b.x(), b.x() + b.width() - movingW, b.x() + b.width(), b.x() - movingW, b.x() + b.width() / 2 - movingW / 2};
            int[] yTargets = {b.y(), b.y() + b.height() - movingH, b.y() + b.height(), b.y() - movingH, b.y() + b.height() / 2 - movingH / 2};
            // Compare every candidate to the original pointer target, not to a
            // previously snapped candidate. This prevents chained magnetic jumps.
            for (int candidate : xTargets) {
                int distance = Math.abs(candidate - x);
                if (distance <= tolerance && distance < bestX) {
                    snappedX = candidate;
                    bestX = distance;
                }
            }
            for (int candidate : yTargets) {
                int distance = Math.abs(candidate - y);
                if (distance <= tolerance && distance < bestY) {
                    snappedY = candidate;
                    bestY = distance;
                }
            }
        }
        return new int[]{snappedX, snappedY};
    }

    private static float clampOffset(float value) {
        return Math.max(-1f, Math.min(1f, value));
    }

    private static float clampScale(float value) {
        return Math.max(0.35f, Math.min(3f, value));
    }

    private static int hitResize(Bounds b, double mx, double my) {
        double[][] points = {
                {b.x(), b.y()}, {b.x() + b.width(), b.y()},
                {b.x(), b.y() + b.height()}, {b.x() + b.width(), b.y() + b.height()},
                {b.x() + b.width() / 2.0, b.y()},
                {b.x() + b.width() / 2.0, b.y() + b.height()},
                {b.x(), b.y() + b.height() / 2.0},
                {b.x() + b.width(), b.y() + b.height() / 2.0}
        };
        int[] masks = {5, 6, 9, 10, 4, 8, 1, 2};
        double radiusSquared = 100.0;
        double best = radiusSquared;
        int result = 0;
        for (int i = 0; i < points.length; i++) {
            double dx = mx - points[i][0];
            double dy = my - points[i][1];
            double distance = dx * dx + dy * dy;
            if (distance <= best) {
                best = distance;
                result = masks[i];
            }
        }
        return result;
    }
}
