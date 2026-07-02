package com.example.mobilespaceinfo;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.text.TextPaint;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class TreemapView extends View {
    private static final int[] PALETTE = {
            Color.rgb(15, 118, 110),
            Color.rgb(37, 99, 235),
            Color.rgb(220, 38, 38),
            Color.rgb(202, 138, 4),
            Color.rgb(22, 163, 74),
            Color.rgb(147, 51, 234),
            Color.rgb(234, 88, 12),
            Color.rgb(8, 145, 178),
            Color.rgb(79, 70, 229),
            Color.rgb(190, 24, 93)
    };

    interface Listener {
        void onNodeSelected(SpaceNode node);
    }

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint titlePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint sizePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final List<Tile> tiles = new ArrayList<>();
    private final List<Tile> touchTiles = new ArrayList<>();
    private SpaceNode root;
    private Listener listener;

    public TreemapView(Context context) {
        super(context);
        init();
    }

    public TreemapView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        setBackgroundColor(Color.rgb(248, 250, 252));
        setFocusable(true);

        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(dp(1));
        strokePaint.setColor(Color.WHITE);

        titlePaint.setColor(Color.WHITE);
        titlePaint.setTextSize(sp(13));
        titlePaint.setFakeBoldText(true);

        sizePaint.setColor(Color.argb(220, 255, 255, 255));
        sizePaint.setTextSize(sp(11));
    }

    void setListener(Listener listener) {
        this.listener = listener;
    }

    void setRoot(SpaceNode root) {
        this.root = root;
        rebuildTiles();
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        rebuildTiles();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (root == null || root.children.isEmpty()) {
            drawEmpty(canvas);
            return;
        }

        for (Tile tile : tiles) {
            fillPaint.setColor(tile.color);
            fillPaint.setStyle(Paint.Style.FILL);
            canvas.drawRect(tile.rect, fillPaint);
            canvas.drawRect(tile.rect, strokePaint);
            drawLabel(canvas, tile);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() != MotionEvent.ACTION_UP) {
            return true;
        }

        for (int i = 0; i < touchTiles.size(); i++) {
            Tile tile = touchTiles.get(i);
            if (tile.rect.contains(event.getX(), event.getY())) {
                if (listener != null) {
                    listener.onNodeSelected(tile.node);
                }
                return true;
            }
        }
        return true;
    }

    private void rebuildTiles() {
        tiles.clear();
        touchTiles.clear();
        if (root == null || getWidth() <= 0 || getHeight() <= 0) {
            return;
        }

        RectF area = new RectF(0, 0, getWidth(), getHeight());
        layoutNodes(root.children, area, 0, true);
    }

    private void layoutNodes(List<SpaceNode> nodes, RectF area, int depth, boolean touchable) {
        long total = 0L;
        for (SpaceNode node : nodes) {
            total += Math.max(0L, node.size);
        }
        if (total <= 0L || area.width() < 2 || area.height() < 2) {
            return;
        }

        boolean horizontal = area.width() >= area.height();
        float offset = horizontal ? area.left : area.top;

        for (int i = 0; i < nodes.size(); i++) {
            SpaceNode node = nodes.get(i);
            float fraction = node.size / (float) total;
            boolean last = i == nodes.size() - 1;
            RectF rect;

            if (horizontal) {
                float right = last ? area.right : offset + area.width() * fraction;
                rect = new RectF(offset, area.top, right, area.bottom);
                offset = right;
            } else {
                float bottom = last ? area.bottom : offset + area.height() * fraction;
                rect = new RectF(area.left, offset, area.right, bottom);
                offset = bottom;
            }

            addTile(node, rect, depth, i, touchable);

            if (node.directory && !node.children.isEmpty() && rect.width() > dp(96) && rect.height() > dp(72)) {
                RectF childArea = inset(rect, dp(4));
                layoutNodes(node.children, childArea, depth + 1, false);
            }
        }
    }

    private void addTile(SpaceNode node, RectF rect, int depth, int index, boolean touchable) {
        if (rect.width() < 1 || rect.height() < 1) {
            return;
        }
        int base = PALETTE[(index + depth * 3) % PALETTE.length];
        Tile tile = new Tile(node, rect, shade(base, depth));
        tiles.add(tile);
        if (touchable) {
            touchTiles.add(tile);
        }
    }

    private void drawLabel(Canvas canvas, Tile tile) {
        RectF r = tile.rect;
        if (r.width() < dp(52) || r.height() < dp(36)) {
            return;
        }

        float padding = dp(6);
        float maxWidth = r.width() - padding * 2;
        String name = ellipsize(tile.node.name, titlePaint, maxWidth);
        String size = ellipsize(formatSize(tile.node.size), sizePaint, maxWidth);

        canvas.drawText(name, r.left + padding, r.top + padding + Math.abs(titlePaint.ascent()), titlePaint);
        if (r.height() >= dp(52)) {
            canvas.drawText(size, r.left + padding, r.top + padding + Math.abs(titlePaint.ascent()) + dp(16), sizePaint);
        }
    }

    private void drawEmpty(Canvas canvas) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(Color.rgb(71, 85, 105));
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(sp(16));
        canvas.drawText("No scan data", getWidth() / 2f, getHeight() / 2f, paint);
    }

    private RectF inset(RectF rect, float amount) {
        return new RectF(rect.left + amount, rect.top + amount, rect.right - amount, rect.bottom - amount);
    }

    private int shade(int color, int depth) {
        float factor = Math.max(0.68f, 1f - depth * 0.08f);
        return Color.rgb(
                Math.round(Color.red(color) * factor),
                Math.round(Color.green(color) * factor),
                Math.round(Color.blue(color) * factor)
        );
    }

    private String ellipsize(String value, Paint paint, float maxWidth) {
        if (paint.measureText(value) <= maxWidth) {
            return value;
        }
        String suffix = "...";
        int end = value.length();
        while (end > 1 && paint.measureText(value.substring(0, end) + suffix) > maxWidth) {
            end--;
        }
        return value.substring(0, Math.max(1, end)) + suffix;
    }

    static String formatSize(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        double value = bytes;
        String[] units = {"B", "KB", "MB", "GB", "TB"};
        int unit = 0;
        while (value >= 1024 && unit < units.length - 1) {
            value /= 1024;
            unit++;
        }
        return String.format(Locale.US, "%.1f %s", value, units[unit]);
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }

    private float sp(float value) {
        return value * getResources().getDisplayMetrics().scaledDensity;
    }

    private static final class Tile {
        final SpaceNode node;
        final RectF rect;
        final int color;

        Tile(SpaceNode node, RectF rect, int color) {
            this.node = node;
            this.rect = rect;
            this.color = color;
        }
    }
}
