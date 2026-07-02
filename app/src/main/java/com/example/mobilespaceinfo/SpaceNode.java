package com.example.mobilespaceinfo;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

final class SpaceNode {
    final String name;
    final File file;
    final boolean directory;
    long size;
    final List<SpaceNode> children = new ArrayList<>();

    SpaceNode(String name, File file, boolean directory) {
        this.name = name;
        this.file = file;
        this.directory = directory;
    }

    void sortChildren() {
        Collections.sort(children, (a, b) -> Long.compare(b.size, a.size));
        for (SpaceNode child : children) {
            child.sortChildren();
        }
    }
}
