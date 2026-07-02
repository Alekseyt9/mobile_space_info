package com.example.mobilespaceinfo;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MainActivity extends Activity {
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Deque<SpaceNode> stack = new ArrayDeque<>();
    private LinearLayout permissionPanel;
    private LinearLayout contentPanel;
    private TextView title;
    private TextView subtitle;
    private TextView scanStatus;
    private Button backButton;
    private Button scanButton;
    private ProgressBar progress;
    private TreemapView treemapView;
    private volatile boolean scanning;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildUi();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshPermissionState();
    }

    @Override
    protected void onDestroy() {
        scanning = false;
        executor.shutdownNow();
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (stack.size() > 1) {
            stack.pop();
            showNode(stack.peek());
            return;
        }
        super.onBackPressed();
    }

    private void buildUi() {
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFFF8FAFC);
        setContentView(root);

        permissionPanel = buildPermissionPanel();
        contentPanel = buildContentPanel();

        root.addView(permissionPanel, match());
        root.addView(contentPanel, match());
    }

    private LinearLayout buildPermissionPanel() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER);
        panel.setPadding(dp(24), dp(24), dp(24), dp(24));

        TextView heading = text("Storage access required", 24, 0xFF0F172A, true);
        TextView body = text("Open Android settings and enable all files access for this app. Without it Android will not allow a full storage scan.", 16, 0xFF475569, false);
        body.setGravity(Gravity.CENTER);

        Button button = new Button(this);
        button.setText("Open permission screen");
        button.setAllCaps(false);
        button.setOnClickListener(v -> PermissionHelper.openAllFilesAccessScreen(this));

        panel.addView(heading, wrapWithBottom(16));
        panel.addView(body, wrapWithBottom(24));
        panel.addView(button, wrap());
        return panel;
    }

    private LinearLayout buildContentPanel() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(12), dp(12), dp(12), dp(12));

        LinearLayout toolbar = new LinearLayout(this);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setOrientation(LinearLayout.HORIZONTAL);

        backButton = new Button(this);
        backButton.setText("Up");
        backButton.setAllCaps(false);
        backButton.setOnClickListener(v -> onBackPressed());

        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);
        title = text("Storage map", 20, 0xFF0F172A, true);
        subtitle = text("", 13, 0xFF64748B, false);
        labels.addView(title, wrap());
        labels.addView(subtitle, wrap());

        scanButton = new Button(this);
        scanButton.setText("Scan");
        scanButton.setAllCaps(false);
        scanButton.setOnClickListener(v -> startScan());

        toolbar.addView(backButton, fixed(dp(72), dp(44)));
        toolbar.addView(labels, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        toolbar.addView(scanButton, fixed(dp(96), dp(44)));

        scanStatus = text("", 13, 0xFF475569, false);
        progress = new ProgressBar(this);
        progress.setIndeterminate(true);
        progress.setVisibility(View.GONE);

        treemapView = new TreemapView(this);
        treemapView.setListener(node -> {
            if (node.directory && !node.children.isEmpty()) {
                stack.push(node);
                showNode(node);
            }
        });

        panel.addView(toolbar, wrapWithBottom(8));
        panel.addView(scanStatus, wrapWithBottom(4));
        panel.addView(progress, wrapWithBottom(4));
        panel.addView(treemapView, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        return panel;
    }

    private void refreshPermissionState() {
        boolean allowed = PermissionHelper.hasStorageAccess();
        permissionPanel.setVisibility(allowed ? View.GONE : View.VISIBLE);
        contentPanel.setVisibility(allowed ? View.VISIBLE : View.GONE);
        if (allowed && stack.isEmpty() && !scanning) {
            startScan();
        }
    }

    private void startScan() {
        if (scanning || !PermissionHelper.hasStorageAccess()) {
            return;
        }

        scanning = true;
        stack.clear();
        scanButton.setEnabled(false);
        progress.setVisibility(View.VISIBLE);
        scanStatus.setText("Scanning storage...");
        treemapView.setRoot(null);

        executor.execute(() -> {
            StorageScanner scanner = new StorageScanner();
            SpaceNode root = scanner.scan(new StorageScanner.Progress() {
                private long lastUiUpdate;

                @Override
                public void onProgress(String path, long scannedBytes) {
                    long now = System.currentTimeMillis();
                    if (now - lastUiUpdate < 250L) {
                        return;
                    }
                    lastUiUpdate = now;
                    runOnUiThread(() -> scanStatus.setText("Scanning: " + compactPath(path)));
                }

                @Override
                public boolean isCancelled() {
                    return !scanning;
                }
            });

            runOnUiThread(() -> {
                scanning = false;
                scanButton.setEnabled(true);
                progress.setVisibility(View.GONE);
                stack.clear();
                stack.push(root);
                showNode(root);
            });
        });
    }

    private void showNode(SpaceNode node) {
        title.setText(node.name);
        subtitle.setText(TreemapView.formatSize(node.size) + " / " + node.file.getAbsolutePath());
        scanStatus.setText(node.children.size() + " items");
        boolean canGoUp = stack.size() > 1;
        backButton.setEnabled(canGoUp);
        backButton.setAlpha(canGoUp ? 1f : 0.45f);
        treemapView.setRoot(node);
    }

    private String compactPath(String path) {
        if (path.length() <= 52) {
            return path;
        }
        return "..." + path.substring(path.length() - 49);
    }

    private TextView text(String value, int sp, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(sp);
        view.setTextColor(color);
        view.setIncludeFontPadding(true);
        if (bold) {
            view.setTypeface(view.getTypeface(), android.graphics.Typeface.BOLD);
        }
        return view;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private FrameLayout.LayoutParams match() {
        return new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT);
    }

    private LinearLayout.LayoutParams wrap() {
        return new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private LinearLayout.LayoutParams wrapWithBottom(int bottomDp) {
        LinearLayout.LayoutParams params = wrap();
        params.setMargins(0, 0, 0, dp(bottomDp));
        return params;
    }

    private LinearLayout.LayoutParams fixed(int width, int height) {
        return new LinearLayout.LayoutParams(width, height);
    }
}
