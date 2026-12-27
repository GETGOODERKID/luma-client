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
        for (int i = elements.size() - 1; i >= 0; i--) {
            Element element = elements.get(i);
            Bounds bounds = element.bounds();
            if (!bounds.contains(mouseX, mouseY)) continue;

            boolean wasSelected = selected != null && selected.id() == element.id();
            selected = element;
            clearDrag();
            if (element.locked()) return true;

            resizeEdges = wasSelected ? hitResize(bounds, mouseX, mouseY) : 0;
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
            return true;
        }

        selected = null;
        clearDrag();
        return false;
    }

    public boolean drag(double mouseX, double mouseY, int screenWidth, int screenHeight) {
        if (dragging == null || startBounds == null || dragging.locked()) return false;
        Element element = dragging;
        double dx = mouseX - pressX;
        double dy = mouseY - pressY;
        float sw = Math.max(1, screenWidth);
        float sh = Math.max(1, screenHeight);

        if (resizeEdges == 0) {
            int targetX = (int) Math.round(mouseX - grabX);
            int targetY = (int) Math.round(mouseY - grabY);
            element.offsetX(clampOffset(startOffsetX + (targetX - startBounds.x()) / sw));
            element.offsetY(clampOffset(startOffsetY + (targetY - startBounds.y()) / sh));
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

        Bounds resized = element.bounds();
        element.offsetX(left
                ? clampOffset(startOffsetX + (startBounds.x() + (float) dx - resized.x()) / sw)
                : startOffsetX);
        element.offsetY(top
                ? clampOffset(startOffsetY + (startBounds.y() + (float) dy - resized.y()) / sh)
                : startOffsetY);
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
        double radiusSquared = 64.0;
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
