package com.example.filesystem;

/**
 * Represents a node in the in-memory file tree.
 * Stores common metadata shared by files and directories.
 */
public class FileTreeNode {
    private String name;
    private DirectoryTreeNode parent;
    private byte[] data;
    private final boolean directory;

    public FileTreeNode(String name, DirectoryTreeNode parent, byte[] data) {
        this(name, parent, data, false);
    }

    protected FileTreeNode(String name, DirectoryTreeNode parent, byte[] data, boolean directory) {
        if (name == null || name.isEmpty()) {
            throw new IllegalArgumentException("name cannot be empty");
        }
        this.name = name;
        this.parent = parent;
        this.data = data != null ? data.clone() : new byte[0];
        this.directory = directory;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (name == null || name.isEmpty()) {
            throw new IllegalArgumentException("name cannot be empty");
        }
        this.name = name;
    }

    public DirectoryTreeNode getParent() {
        return parent;
    }

    public void setParent(DirectoryTreeNode parent) {
        this.parent = parent;
    }

    public byte[] getData() {
        return data.clone();
    }

    public void setData(byte[] data) {
        this.data = data != null ? data.clone() : new byte[0];
    }

    public boolean isDirectory() {
        return directory;
    }
}

