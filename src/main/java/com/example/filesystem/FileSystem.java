package com.example.filesystem;

import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Objects;

/**
 * In-memory file system with basic operations backed by a tree of nodes.
 */
public class FileSystem {
    private final DirectoryTreeNode root;
    private DirectoryTreeNode current;

    public FileSystem() {
        this.root = new DirectoryTreeNode("/", null);
        this.current = root;
    }

    public DirectoryTreeNode getRoot() {
        return root;
    }

    public DirectoryTreeNode getCurrent() {
        return current;
    }

    public void mkdir(String path) {
        Objects.requireNonNull(path, "path");
        PathSplit split = splitParent(path);
        DirectoryTreeNode parentDir = resolveDirectory(split.parent);
        String dirName = split.leaf;
        ensureName(dirName);
        if (parentDir.hasChild(dirName)) {
            throw new IllegalArgumentException("directory already exists: " + dirName);
        }
        parentDir.addChild(new DirectoryTreeNode(dirName, parentDir));
    }

    public void touch(String path) {
        touch(path, new byte[0]);
    }

    public void touch(String path, byte[] data) {
        Objects.requireNonNull(path, "path");
        PathSplit split = splitParent(path);
        DirectoryTreeNode parentDir = resolveDirectory(split.parent);
        String fileName = split.leaf;
        ensureName(fileName);
        if (parentDir.hasChild(fileName)) {
            throw new IllegalArgumentException("file already exists: " + fileName);
        }
        parentDir.addChild(new FileTreeNode(fileName, parentDir, data));
    }

    public void del(String path) {
        FileTreeNode node = resolveNode(path);
        if (node == root) {
            throw new IllegalArgumentException("cannot delete root");
        }
        DirectoryTreeNode parent = node.getParent();
        if (parent == null) {
            throw new IllegalStateException("orphan node cannot be deleted");
        }
        parent.removeChild(node.getName());
    }

    public void move(String sourcePath, String targetPath) {
        FileTreeNode source = resolveNode(sourcePath);
        if (source == root) {
            throw new IllegalArgumentException("cannot move root");
        }

        PathSplit targetSplit = splitParent(targetPath);
        DirectoryTreeNode targetParent = resolveDirectory(targetSplit.parent);
        String newName = targetSplit.leaf;
        ensureName(newName);

        if (isDescendant(targetParent, source)) {
            throw new IllegalArgumentException("cannot move a directory into its descendant");
        }
        if (targetParent.hasChild(newName)) {
            throw new IllegalArgumentException("target already exists: " + newName);
        }

        DirectoryTreeNode oldParent = source.getParent();
        if (oldParent == null) {
            throw new IllegalStateException("source is orphaned");
        }
        oldParent.removeChild(source.getName());
        source.setName(newName);
        targetParent.addChild(source);
    }

    public void copy(String sourcePath, String targetPath) {
        FileTreeNode source = resolveNode(sourcePath);
        PathSplit targetSplit = splitParent(targetPath);
        DirectoryTreeNode targetParent = resolveDirectory(targetSplit.parent);
        String newName = targetSplit.leaf;
        ensureName(newName);

        if (targetParent.hasChild(newName)) {
            throw new IllegalArgumentException("target already exists: " + newName);
        }
        if (source.isDirectory() && isDescendant(targetParent, (DirectoryTreeNode) source)) {
            throw new IllegalArgumentException("cannot copy a directory into its descendant");
        }

        FileTreeNode clone = deepCopy(source, newName, targetParent);
        targetParent.addChild(clone);
    }

    public void cd(String path) {
        DirectoryTreeNode dest = resolveDirectory(path);
        this.current = dest;
    }

    public List<String> pwd() {
        List<String> parts = new ArrayList<>();
        DirectoryTreeNode node = current;
        while (node != null && node != root) {
            parts.add(0, node.getName());
            node = node.getParent();
        }
        parts.add(0, "root");
        return parts;
    }

    public byte[] readFile(String path) {
        FileTreeNode node = resolveNode(path);
        if (node.isDirectory()) {
            throw new IllegalArgumentException("path is a directory: " + path);
        }
        return node.getData();
    }

    public void write(String path, String content) {
        write(path, content.getBytes(StandardCharsets.UTF_8));
    }

    public void write(String path, byte[] data) {
        Objects.requireNonNull(path, "path");
        PathSplit split = splitParent(path);
        DirectoryTreeNode parentDir = resolveDirectory(split.parent);
        String fileName = split.leaf;
        ensureName(fileName);
        FileTreeNode existing = parentDir.getChild(fileName);
        if (existing == null) {
            parentDir.addChild(new FileTreeNode(fileName, parentDir, data));
            return;
        }
        if (existing.isDirectory()) {
            throw new IllegalArgumentException("path is a directory: " + path);
        }
        existing.setData(data);
    }

    public void append(String path, String content) {
        append(path, content.getBytes(StandardCharsets.UTF_8));
    }

    public void append(String path, byte[] data) {
        Objects.requireNonNull(path, "path");
        PathSplit split = splitParent(path);
        DirectoryTreeNode parentDir = resolveDirectory(split.parent);
        String fileName = split.leaf;
        ensureName(fileName);
        FileTreeNode existing = parentDir.getChild(fileName);
        if (existing == null) {
            parentDir.addChild(new FileTreeNode(fileName, parentDir, data));
            return;
        }
        if (existing.isDirectory()) {
            throw new IllegalArgumentException("path is a directory: " + path);
        }
        byte[] current = existing.getData();
        byte[] combined = new byte[current.length + data.length];
        System.arraycopy(current, 0, combined, 0, current.length);
        System.arraycopy(data, 0, combined, current.length, data.length);
        existing.setData(combined);
    }

    private FileTreeNode resolveNode(String path) {
        Objects.requireNonNull(path, "path");
        DirectoryTreeNode start = path.startsWith("/") ? root : current;
        Deque<String> segments = tokenize(path);
        FileTreeNode cursor = start;
        while (!segments.isEmpty()) {
            String segment = segments.removeFirst();
            if (".".equals(segment) || segment.isEmpty()) {
                continue;
            }
            if ("..".equals(segment)) {
                DirectoryTreeNode parent = cursor.getParent();
                cursor = parent == null ? root : parent;
                continue;
            }
            if (!(cursor instanceof DirectoryTreeNode dir)) {
                throw new IllegalArgumentException("path traverses through a file: " + segment);
            }
            FileTreeNode next = dir.getChild(segment);
            if (next == null) {
                throw new IllegalArgumentException("path not found: " + path);
            }
            cursor = next;
        }
        return cursor;
    }

    private DirectoryTreeNode resolveDirectory(String path) {
        FileTreeNode node = resolveNode(path);
        if (!(node instanceof DirectoryTreeNode dir)) {
            throw new IllegalArgumentException("not a directory: " + path);
        }
        return dir;
    }

    private Deque<String> tokenize(String path) {
        Deque<String> queue = new ArrayDeque<>();
        for (String part : path.split("/")) {
            queue.add(part);
        }
        return queue;
    }

    private PathSplit splitParent(String path) {
        int idx = path.lastIndexOf('/');
        if (idx < 0) {
            return new PathSplit(".", path);
        }
        String parent = idx == 0 ? "/" : path.substring(0, idx);
        String leaf = path.substring(idx + 1);
        return new PathSplit(parent, leaf);
    }

    private void ensureName(String name) {
        if (name == null || name.isEmpty() || name.contains("/")) {
            throw new IllegalArgumentException("invalid name: " + name);
        }
    }

    private boolean isDescendant(DirectoryTreeNode candidateParent, FileTreeNode node) {
        FileTreeNode cursor = candidateParent;
        while (cursor != null) {
            if (cursor == node) {
                return true;
            }
            cursor = cursor.getParent();
        }
        return false;
    }

    private FileTreeNode deepCopy(FileTreeNode source, String newName, DirectoryTreeNode newParent) {
        if (source instanceof DirectoryTreeNode dirSource) {
            DirectoryTreeNode cloneDir = new DirectoryTreeNode(newName, newParent);
            for (FileTreeNode child : dirSource.getChildren()) {
                FileTreeNode childCopy = deepCopy(child, child.getName(), cloneDir);
                cloneDir.addChild(childCopy);
            }
            return cloneDir;
        }
        return new FileTreeNode(newName, newParent, source.getData());
    }

    private record PathSplit(String parent, String leaf) {}
}

