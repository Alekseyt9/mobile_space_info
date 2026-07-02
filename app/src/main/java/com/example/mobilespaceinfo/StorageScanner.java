package com.example.mobilespaceinfo;

import android.os.Environment;

import java.io.File;
import java.io.IOException;
import java.util.HashSet;
import java.util.Set;

final class StorageScanner {
    private static final int MAX_DEPTH = 18;
    private static final int MAX_CHILDREN_PER_DIR = 80;

    interface Progress {
        void onProgress(String path, long scannedBytes);
        boolean isCancelled();
    }

    SpaceNode scan(Progress progress) {
        File rootFile = Environment.getExternalStorageDirectory();
        Set<String> visited = new HashSet<>();
        SpaceNode root = scanFile(rootFile, 0, visited, progress);
        root.sortChildren();
        return root;
    }

    private SpaceNode scanFile(File file, int depth, Set<String> visited, Progress progress) {
        String name = file.getName();
        if (name == null || name.isEmpty()) {
            name = file.getAbsolutePath();
        }

        SpaceNode node = new SpaceNode(name, file, file.isDirectory());
        if (progress.isCancelled()) {
            return node;
        }

        if (!file.isDirectory()) {
            node.size = Math.max(0L, file.length());
            progress.onProgress(file.getAbsolutePath(), node.size);
            return node;
        }

        if (depth > MAX_DEPTH || !markVisited(file, visited)) {
            return node;
        }

        File[] files = file.listFiles();
        if (files == null) {
            return node;
        }

        long total = 0L;
        int added = 0;
        SpaceNode other = new SpaceNode("Other files", file, false);

        for (File childFile : files) {
            if (progress.isCancelled()) {
                break;
            }

            SpaceNode child = scanFile(childFile, depth + 1, visited, progress);
            total += child.size;

            if (child.size <= 0L) {
                continue;
            }

            if (added < MAX_CHILDREN_PER_DIR) {
                node.children.add(child);
                added++;
            } else {
                other.size += child.size;
            }
        }

        if (other.size > 0L) {
            node.children.add(other);
        }

        node.size = total;
        progress.onProgress(file.getAbsolutePath(), total);
        return node;
    }

    private boolean markVisited(File file, Set<String> visited) {
        try {
            return visited.add(file.getCanonicalPath());
        } catch (IOException ignored) {
            return visited.add(file.getAbsolutePath());
        }
    }
}
