package com.example.filesystem;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Directory node that holds children using HashMap (unordered_map equivalent).
 */
public class DirectoryTreeNode extends FileTreeNode {
    private final Map<String, FileTreeNode> children = new HashMap<>();

    public DirectoryTreeNode(String name, DirectoryTreeNode parent) {
        super(name, parent, new byte[0], true);
    }

    public boolean hasChild(String name) {
        return children.containsKey(name);
    }

    public FileTreeNode getChild(String name) {
        return children.get(name);
    }

    public Collection<FileTreeNode> getChildren() {
        return Collections.unmodifiableCollection(children.values());
    }

    public void addChild(FileTreeNode child) {
        if (child == null) {
            throw new IllegalArgumentException("child cannot be null");
        }
        if (children.containsKey(child.getName())) {
            throw new IllegalArgumentException("child already exists: " + child.getName());
        }
        children.put(child.getName(), child);
        child.setParent(this);
    }

    public void removeChild(String name) {
        FileTreeNode removed = children.remove(name);
        if (removed != null) {
            removed.setParent(null);
        }
    }

    public Map<String, FileTreeNode> getChildrenMap() {
        return Collections.unmodifiableMap(children);
    }
}

