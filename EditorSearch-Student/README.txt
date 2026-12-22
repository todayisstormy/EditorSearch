Text Editor with Instant Search - Data Structures assignment
===========================================================

Open this folder in IntelliJ IDEA (File > Open, choose the folder).
If IntelliJ asks for a JDK: File > Project Structure > Project > SDK, choose any JDK 11 or newer.

Two run configurations are ready (top-right of the IntelliJ window):
  Editor (GUI)   the editor window (class gui.Main)
  Self Check     the automatic tests of this assignment (class check.SelfCheck)

Packages
  search    WordMap, WordIndex, Line, Hit, Spans, SearchTracker - given, do not change
            FastWordMap, LiveWordIndex - YOUR CLASSES of this assignment
  stats     the word statistics of the earlier assignment
  ds        the data structures of the earlier assignments
  editor    the editor of the first assignment
  history   the version history of the earlier assignment
  gui       the window - given, do not change
  check     SelfCheck - given, do not change

Your task: write search/FastWordMap.java and search/LiveWordIndex.java
(design your own fields and classes; no java.util collections).

Self Check tests only these two classes. It works at once: you do not need anything else for it.

The window needs the editor of the earlier assignments, and this project does NOT contain their
solutions. Copy YOUR OWN files of the earlier assignments over the empty ones:

  src/ds/DynamicArray.java            (assignment "multi-line editor")
  src/ds/LinkedPositionalList.java    (assignment "multi-line editor")
  src/editor/TextEditor.java          (assignment "multi-line editor")   <- needed to see the text
  src/ds/LinkedTree.java              (assignment "tree and history")    <- needed for Undo / History
  src/history/VersionHistory.java     (assignment "tree and history")
  src/stats/LiveWordStats.java        (assignment "word statistics")     <- needed for the Words tab

Copy only these six files; every other file of this project is newer than yours.
Without the first three the window says "Cannot draw the text". Without the others the editor
works, but Undo, the History tab or the Words tab show "not implemented yet" in red.
Until your two new classes work, the Search tab shows "not implemented yet" in red.
