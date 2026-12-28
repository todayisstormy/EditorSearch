package history;

import ds.DynamicArray;
import ds.LinkedPositionalList;
import ds.LinkedTree;
import ds.Position;
import editor.Editor;

/**
 * Version history of a document (see the History interface for the exact
 * rules).
 * The versions must be kept in your ds.LinkedTree. You may also use
 * DynamicArray and
 * LinkedPositionalList; java.util collections are not allowed in this class.
 */
public class VersionHistory implements History {

    private class VersionNode implements Version {
        private Position<VersionNode> pos;
        private Position<Version> listPos; // position in the versionList
        private int id;
        private Edit edit;
        private int level;
        private VersionNode redoBranch;

        public VersionNode(int id, Edit edit) {
            this.id = id;
            this.edit = edit;
        }

        public int id() {
            return id;
        }

        public Edit edit() {
            return edit;
        }

    }

    private LinkedTree<VersionNode> versionTree;
    private int limit;
    private VersionNode currentVersion;
    private int nextId; // To keep track of the next version ID
    private LinkedPositionalList<Version> versionList; // To keep track of versions in order of creation

    public VersionHistory() {
        this.versionTree = new LinkedTree<>();
        this.limit = 1000;
        this.versionList = new LinkedPositionalList<>();

        VersionNode first = new VersionNode(1, null);

        first.pos = versionTree.addRoot(first);
        first.listPos = versionList.addLast(first);

        this.currentVersion = first;
        this.nextId = 2;
    }

    // ------------------------------------------------------------ looking at the
    // history

    @Override
    public Version first() {
        return versionTree.root().getElement();
    }

    @Override
    public Version current() {
        return currentVersion;
    }

    @Override
    public Version base(Version v) {
        VersionNode version = validate(v);
        Position<VersionNode> parent = versionTree.parent(version.pos);
        return parent != null ? parent.getElement() : null;
    }

    @Override
    public Iterable<Version> branches(Version v) {
        VersionNode version = validate(v);
        LinkedPositionalList<Version> branchesList = new LinkedPositionalList<>();
        for (Position<VersionNode> childPos : versionTree.children(version.pos)) {
            branchesList.addLast(childPos.getElement());
        }
        return branchesList;
    }

    @Override
    public int branchCount(Version v) {
        VersionNode version = validate(v);
        return versionTree.numChildren(version.pos);
    }

    @Override
    public Iterable<Version> byTime() {
        return versionList;
    }

    @Override
    public int size() {
        return versionList.size();
    }

    @Override
    public int depth(Version v) {
        VersionNode version = validate(v);
        return version.level - versionTree.root().getElement().level;
    }

    @Override
    public Version commonBase(Version a, Version b) {
        VersionNode versionA = validate(a);
        VersionNode versionB = validate(b);

        Position<VersionNode> posA = versionA.pos;
        Position<VersionNode> posB = versionB.pos;

        int depthA = versionTree.depth(posA);
        int depthB = versionTree.depth(posB);

        if (depthA > depthB) {
            // Bring both positions to the same depth
            for (int i = depthB; i < depthA; i++) {
                posA = versionTree.parent(posA);
            }
        } else if (depthA < depthB) {

            for (int i = depthA; i < depthB; i++) {
                posB = versionTree.parent(posB);
            }
        }

        // Move up the tree until we find the common ancestor
        while (posA != null && posB != null && !posA.equals(posB)) {
            posA = versionTree.parent(posA);
            posB = versionTree.parent(posB);
        }

        return posA != null ? posA.getElement() : null;
    }

    // ------------------------------------------------------------ changing the
    // history

    @Override
    public Version record(Edit e) {
        VersionNode newNode = new VersionNode(nextId++, e);
        newNode.pos = versionTree.addChild(currentVersion.pos, newNode);
        newNode.level = currentVersion.level + 1;
        newNode.listPos = versionList.addLast(newNode);
        currentVersion = newNode;
        while (size() > limit) {
            removeOldestVersion();
        }
        return newNode;
    }

    @Override
    public boolean canUndo() {
        return base(currentVersion) != null;
    }

    @Override
    public boolean canRedo() {
        return branchCount(currentVersion) > 0;
    }

    @Override
    public void undo(Editor editor) {
        if (!canUndo())
            return;

        VersionNode parent = (VersionNode) base(currentVersion);
        currentVersion.edit.revert(editor);
        parent.redoBranch = currentVersion;
        currentVersion = parent;
    }

    @Override
    public void redo(Editor editor) {
        if (!canRedo())
            return;

        VersionNode next = currentVersion.redoBranch;
        if (next == null || !versionTree.contains(next.pos)) {
            for (Position<VersionNode> childPos : versionTree.children(currentVersion.pos)) {
                next = childPos.getElement();
            }
        }
        currentVersion = next;
        currentVersion.edit.apply(editor);
    }

    @Override
    public void goTo(Version target, Editor editor) {
        VersionNode targetNode = validate(target);
        VersionNode common = (VersionNode) commonBase(currentVersion, targetNode);

        while (currentVersion != common) {
            undo(editor);
        }

        DynamicArray<VersionNode> path = new DynamicArray<>();
        for (VersionNode v = targetNode; v != common; v = (VersionNode) base(v)) {
            path.addLast(v);
        }

        while (!path.isEmpty()) {
            currentVersion.redoBranch = path.remove(path.size() - 1);
            redo(editor);
        }
    }

    @Override
    public int limit() {
        return limit;
    }

    @Override
    public void setLimit(int k) {
        if (k < 2) {
            throw new IllegalArgumentException("Limit must be at least 2");
        }
        limit = k;
        while (size() > limit) {
            removeOldestVersion();
        }
    }

    // ------------------------------------------------------------ optional part

    @Override
    public String describe() {
        // preorder with an explicit stack; a marker ")" closes the branches of a
        // version
        StringBuilder sb = new StringBuilder();
        DynamicArray<Object> stack = new DynamicArray<>();
        stack.addLast(versionTree.root());
        while (!stack.isEmpty()) {
            Object top = stack.remove(stack.size() - 1);
            if (top instanceof String) { // ")" or ", "
                sb.append((String) top);
                continue;
            }
            @SuppressWarnings("unchecked")
            Position<VersionNode> p = (Position<VersionNode>) top;
            sb.append(p.getElement().id);
            if (versionTree.isInternal(p)) {
                sb.append(" (");
                stack.addLast(")");
                DynamicArray<Position<VersionNode>> kids = new DynamicArray<>();
                for (Position<VersionNode> c : versionTree.children(p)) {
                    kids.addLast(c);
                }
                for (int k = kids.size() - 1; k >= 0; k--) {
                    stack.addLast(kids.get(k));
                    if (k > 0) {
                        stack.addLast(", ");
                    }
                }
            }
        }
        return sb.toString();
    }

    // ------------------------------------------------------------ helper methods
    private VersionNode validate(Version v) {
        if (!(v instanceof VersionNode)) {
            throw new IllegalArgumentException("Not a version of this history");
        }
        VersionNode version = (VersionNode) v;
        if (!versionTree.contains(version.pos)) {
            throw new IllegalArgumentException("Not a version of this history");
        }
        return version;
    }

    private void removeOldestVersion() {
        for (Position<Version> listPosition : versionList.positions()) {
            VersionNode version = (VersionNode) listPosition.getElement();
            if (version == currentVersion) {
                continue;
            }

            if (version.pos == versionTree.root() && versionTree.numChildren(version.pos) == 1) {
                Position<VersionNode> childPos = versionTree.children(version.pos).iterator().next();
                VersionNode child = childPos.getElement();
                versionTree.remove(version.pos);
                child.edit = null;
                versionList.remove(listPosition);
                return;
            }

            if (versionTree.isExternal(version.pos)) {
                versionTree.remove(version.pos);
                versionList.remove(listPosition);
                return;
            }
        }
    }
}
