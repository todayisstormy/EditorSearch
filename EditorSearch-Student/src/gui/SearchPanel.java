package gui;

import editor.Editor;
import history.EditSession;
import search.Hit;
import search.Line;
import search.SearchTracker;
import search.Spans;
import search.WordIndex;
import stats.Words;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * The "Search" tab. Everything it shows comes from the student's WordIndex:
 *   - the line under the box: count(word) and lineCount(word);
 *   - the list of places: the rows of hits(word), read only as far as they are visible;
 *   - the yellow marks in the text: the rows of hits(word, first visible line);
 *   - Next: hits(word, line after the cursor).
 * The window never looks for the word in the text itself; it only reads the lines that the
 * index named, to find the column of the word inside them.
 */
class SearchPanel extends JPanel implements TextCanvas.Highlights {

    private static final long serialVersionUID = 1L;

    private static final Color INK = new Color(0x1E2430);
    private static final Color SOFT = new Color(0x5B6675);
    private static final Color LINE = new Color(0xE3E7ED);
    private static final Color CARD = new Color(0xF4F7FB);
    private static final Color OK = new Color(0x1B7F3B);

    /** What the tab asks of the window: go to a place, and redraw everything. */
    interface Owner {
        void jumpTo(int line, int column, int length);

        void searchChanged();
    }

    private final EditSession session;
    private final Owner owner;
    private final JTextField field = new JTextField();
    private final JButton searchButton = new JButton("Search");
    private final JButton nextButton = new JButton("Next");
    private final JLabel result = new JLabel(" ");
    private final JLabel noteLabel = new JLabel(" ");
    private final JLabel summary = new JLabel(" ");
    private final JLabel reading = new JLabel(" ");
    private final JLabel calls = new JLabel(" ");
    private final HitList list = new HitList();
    private String word = "";                 // the clean word that is searched ("" = none)
    private String problem = "";              // why the text of the box cannot be searched
    private int marksRead;                    // rows read from the index for the marks in the text
    private String markError;

    SearchPanel(EditSession session, Owner owner) {
        super(new BorderLayout(0, 6));
        this.session = session;
        this.owner = owner;
        setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));

        JPanel card = new JPanel(new BorderLayout(0, 4));
        card.setBackground(CARD);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(0xD5DAE1)), BorderFactory.createEmptyBorder(8, 10, 6, 10)));
        JPanel box = new JPanel(new BorderLayout(6, 0));
        box.setOpaque(false);
        field.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 15));
        field.setToolTipText("One word; press Enter");
        field.addActionListener(e -> search());
        box.add(field, BorderLayout.CENTER);
        JPanel buttons = new JPanel(new GridLayout(1, 2, 4, 0));
        buttons.setOpaque(false);
        searchButton.setFocusable(false);
        searchButton.setToolTipText("Ask your index about this word");
        searchButton.addActionListener(e -> search());
        nextButton.setFocusable(false);
        nextButton.setToolTipText("Go to the next place after the cursor");
        nextButton.addActionListener(e -> next());
        buttons.add(searchButton);
        buttons.add(nextButton);
        box.add(buttons, BorderLayout.EAST);
        card.add(box, BorderLayout.NORTH);
        JPanel texts = new JPanel(new GridLayout(2, 1, 0, 0));
        texts.setOpaque(false);
        result.setFont(result.getFont().deriveFont(Font.BOLD, 14f));
        noteLabel.setFont(noteLabel.getFont().deriveFont(Font.PLAIN, 11f));
        noteLabel.setForeground(SOFT);
        texts.add(result);
        texts.add(noteLabel);
        card.add(texts, BorderLayout.CENTER);
        add(card, BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(list);
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.setColumnHeaderView(new Header());
        scroll.getViewport().addChangeListener(e -> updateReading());
        add(scroll, BorderLayout.CENTER);

        JPanel south = new JPanel(new BorderLayout(0, 4));
        JPanel lines = new JPanel(new GridLayout(3, 1, 0, 2));
        for (JLabel l : new JLabel[] {summary, reading, calls}) {
            l.setFont(l.getFont().deriveFont(Font.PLAIN, 12f));
            lines.add(l);
        }
        south.add(lines, BorderLayout.CENTER);
        JButton check = new JButton("Check");
        check.setToolTipText("Read the whole text again and compare with your index");
        check.setFocusable(false);
        check.addActionListener(e -> showCheck());
        JPanel east = new JPanel(new BorderLayout());
        east.add(check, BorderLayout.NORTH);
        south.add(east, BorderLayout.EAST);
        add(south, BorderLayout.SOUTH);

        list.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                Row row = list.rowAt(e.getY());
                if (row != null) owner.jumpTo(row.line, row.column, row.length);
            }
        });
    }

    // ------------------------------------------------------------ the three actions

    /** Enter in the box, or the Search button: the text of the box must be one word. */
    void search() {
        List<String> typed = Words.of(field.getText());
        problem = "";
        if (typed.size() == 1) {
            word = typed.get(0);
        } else {
            word = "";
            problem = typed.isEmpty() ? "" : "Only one word can be searched.";
        }
        owner.searchChanged();
    }

    /** The Next button: the first place of the word after the cursor (starts again at the top). */
    void next() {
        Editor ed = session.editor();
        WordIndex index = session.search().index();
        if (word.isEmpty() || ed == null || index == null) return;
        try {
            int line = ed.cursorLine(), column = ed.cursorColumn();
            int[] here = Spans.find(ed.lineText(line), word);
            for (int k = 0; k + 1 < here.length; k += 2) {
                if (here[k] > column) {
                    owner.jumpTo(line, here[k], here[k + 1] - here[k]);
                    return;
                }
            }
            Line below = session.search().line(line + 1);
            Iterator<Hit> it = below == null ? index.hits(word) : index.hits(word, below);
            if (!it.hasNext()) it = index.hits(word);              // start again at the top
            while (it.hasNext()) {
                int n = it.next().line().number();
                int[] spans = Spans.find(ed.lineText(n), word);
                if (spans.length >= 2) {
                    owner.jumpTo(n, spans[0], spans[1] - spans[0]);
                    return;
                }
            }
        } catch (RuntimeException e) {
            showProblem(result, SearchTracker.describe(e));
        }
    }

    /** Called after every action in the window. */
    void refresh() {
        SearchTracker tracker = session.search();
        WordIndex index = tracker.index();
        marksRead = 0;
        markError = null;
        list.modelChanged(index, session.editor(), word);
        noteLabel.setText(tracker.pending() ? "the word at the cursor is being edited: it is indexed when you leave it"
            : word.isEmpty() ? "type one word in the box and press Enter" : "click a row to go there; Next goes to the place after the cursor");
        if (!problem.isEmpty()) {
            showProblem(result, problem);
        } else if (word.isEmpty()) {
            result.setForeground(SOFT);
            result.setText("No search");
        } else {
            try {
                if (index == null) throw new IllegalStateException(tracker.lastError());
                int c = index.count(word), m = index.lineCount(word);
                result.setForeground(INK);
                result.setText("\"" + word + "\": " + (c == 0 ? "not in the text"
                    : c + (c == 1 ? " time in " : " times in ") + m + (m == 1 ? " line" : " lines")));
            } catch (RuntimeException e) {
                showProblem(result, e instanceof IllegalStateException ? e.getMessage() : SearchTracker.describe(e));
            }
        }
        try {
            if (index == null) throw new IllegalStateException(tracker.lastError());
            summary.setForeground(SOFT);
            summary.setText("Different words in your index: " + index.words());
        } catch (RuntimeException e) {
            showProblem(summary, e instanceof IllegalStateException ? e.getMessage() : SearchTracker.describe(e));
        }
        if (!tracker.lastError().isEmpty()) {
            showProblem(calls, tracker.lastError());
        } else {
            calls.setForeground(SOFT);
            calls.setText(tracker.lastCall().isEmpty() ? "Last call: none yet" : "Last call: " + tracker.lastCall());
        }
        updateReading();
    }

    private static void showProblem(JLabel label, String text) {
        label.setForeground(TextCanvas.ERROR);
        label.setText(text);
    }

    private void updateReading() {
        int read = list.fetchVisible();
        if (markError != null) {
            showProblem(reading, markError);
            return;
        }
        String text = word.isEmpty() ? "Rows read from your index: -"
            : "Rows read from your index: " + read + " of " + list.lineCount() + " (list),  " + marksRead + " (marks in the text)";
        if (!text.equals(reading.getText())) {
            reading.setForeground(SOFT);
            reading.setText(text);
        }
    }

    // ------------------------------------------------------------ the marks in the text

    /** For TextCanvas: the places of the word in the visible lines, asked from the index. */
    @Override
    public int[][] spans(int first, int last) {
        Editor ed = session.editor();
        WordIndex index = session.search().index();
        Line from = session.search().line(first);
        if (word.isEmpty() || ed == null || index == null || from == null) return null;
        int[][] out = new int[last - first + 1][];
        try {
            Iterator<Hit> it = index.hits(word, from);
            int read = 0;
            while (it.hasNext() && read <= last - first) {         // never more rows than visible lines
                int n = it.next().line().number();
                read++;
                if (n > last) break;
                if (n >= first) out[n - first] = Spans.find(ed.lineText(n), word);
            }
            marksRead = read;
        } catch (RuntimeException e) {
            markError = SearchTracker.describe(e);
            out = null;
        }
        updateReading();
        return out;
    }

    // ------------------------------------------------------------ checking

    private void showCheck() {
        String report = check();
        JTextArea area = new JTextArea(report, 12, 60);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        if (isShowing()) JOptionPane.showMessageDialog(this, new JScrollPane(area), "Check the index", JOptionPane.PLAIN_MESSAGE);
    }

    /** Runs SearchTracker.check() and shows the first line at the bottom of the tab. */
    String check() {
        String report = session.search().check();
        refresh();
        boolean ok = report.startsWith("OK");
        calls.setForeground(ok ? OK : TextCanvas.ERROR);
        calls.setText("Check: " + report.split("\n")[0]);
        return report;
    }

    // ------------------------------------------------------------ for tests

    JTextField field() {
        return field;
    }

    JButton searchButton() {
        return searchButton;
    }

    JButton nextButton() {
        return nextButton;
    }

    String word() {
        return word;
    }

    String resultText() {
        return result.getText();
    }

    String infoText() {
        return summary.getText() + " | " + reading.getText() + " | " + calls.getText();
    }

    HitList hitList() {
        return list;
    }

    // ------------------------------------------------------------ the header of the list

    private static final class Header extends JComponent {

        private static final long serialVersionUID = 1L;

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(100, 22);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0;
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(new Color(0xEEF1F5));
            g.fillRect(0, 0, getWidth(), getHeight());
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
            g.setColor(SOFT);
            g.drawString("#", 10, 15);
            g.drawString("line : col", HitList.PLACE_X, 15);
            g.drawString("text of the line", HitList.TEXT_X, 15);
        }
    }

    /** One place of the word: a line, a column, and the text of that line. */
    static final class Row {
        final int line, column, length;
        final String text;

        Row(int line, int column, int length, String text) {
            this.line = line;
            this.column = column;
            this.length = length;
            this.text = text;
        }

        @Override
        public String toString() {
            return (line + 1) + ":" + (column + 1);
        }
    }

    // ------------------------------------------------------------ the list

    /**
     * Draws the places of the word. A new iterator is taken after every change; rows are read
     * from it only when they have to be drawn, and remembered until the next change.
     */
    static final class HitList extends JComponent implements Scrollable {

        private static final long serialVersionUID = 1L;
        static final int ROW = 22, PLACE_X = 44, TEXT_X = 128;

        private final Font mono = new Font(Font.MONOSPACED, Font.PLAIN, 13);
        private final Font small = new Font(Font.SANS_SERIF, Font.PLAIN, 11);
        private final List<Row> rows = new ArrayList<>();          // places found so far
        private Iterator<Hit> it;
        private Editor editor;
        private String word = "";
        private int places;                   // count(word) when the iterator was made
        private int lines;                    // lineCount(word)
        private int linesRead;                // rows read from the iterator
        private String error;

        void modelChanged(WordIndex index, Editor ed, String w) {
            rows.clear();
            it = null;
            error = null;
            editor = ed;
            word = w;
            places = 0;
            lines = 0;
            linesRead = 0;
            if (!w.isEmpty()) {
                try {
                    if (index == null) throw new IllegalStateException("new LiveWordIndex() failed");
                    places = index.count(w);
                    lines = index.lineCount(w);
                    it = index.hits(w);
                } catch (RuntimeException e) {
                    error = e instanceof IllegalStateException ? e.getMessage() : SearchTracker.describe(e);
                }
            }
            setPreferredSize(new Dimension(120, Math.max(1, places) * ROW + 4));
            revalidate();
            repaint();
        }

        int lineCount() {
            return lines;
        }

        String error() {
            return error;
        }

        /** Reads rows from the iterator until place `last` is known (or the iterator ends). */
        private void fetch(int last) {
            if (error != null || it == null || editor == null) return;
            try {
                while (rows.size() <= last && linesRead < lines && it.hasNext()) {
                    Hit hit = it.next();
                    linesRead++;
                    int n = hit.line().number();
                    String text = editor.lineText(n);
                    int[] spans = Spans.find(text, word);
                    for (int k = 0; k + 1 < spans.length; k += 2) rows.add(new Row(n, spans[k], spans[k + 1] - spans[k], text));
                }
            } catch (RuntimeException e) {
                error = SearchTracker.describe(e);
            }
        }

        /** Reads the rows that are visible now; returns the number of rows read from the index. */
        int fetchVisible() {
            Rectangle r = getVisibleRect();
            if (r.height > 0) fetch((r.y + r.height) / ROW);
            return linesRead;
        }

        /** The row at a y coordinate, or null. */
        Row rowAt(int y) {
            int i = y / ROW;
            fetch(i);
            return i >= 0 && i < rows.size() ? rows.get(i) : null;
        }

        /** The first places as text, for tests: "1:5 1:17 3:1". */
        String firstRows(int k) {
            fetch(k - 1);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < k && i < rows.size(); i++) sb.append(i == 0 ? "" : " ").append(rows.get(i));
            return sb.toString();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0;
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            Rectangle clip = g.getClipBounds() != null ? g.getClipBounds() : new Rectangle(0, 0, getWidth(), getHeight());
            g.setColor(Color.WHITE);
            g.fill(clip);
            int first = Math.max(0, clip.y / ROW), last = Math.min(places - 1, (clip.y + clip.height) / ROW);
            fetch(last);
            if (error != null) {
                g.setFont(small.deriveFont(Font.BOLD, 12f));
                g.setColor(TextCanvas.ERROR);
                g.drawString("Cannot show the places:", 10, 20);
                g.drawString(error, 10, 38);
                return;
            }
            if (word.isEmpty() || places == 0) {
                g.setFont(small);
                g.setColor(SOFT);
                g.drawString(word.isEmpty() ? "The places of the word are listed here." : "This word is not in the text.", 10, 20);
                return;
            }
            FontMetrics fm = g.getFontMetrics(mono);
            int w = getWidth(), cw = fm.charWidth('m');
            int room = Math.max(8, (w - TEXT_X - 8) / cw);         // characters of the line that fit
            for (int i = first; i <= last && i < rows.size(); i++) {
                Row row = rows.get(i);
                int y = i * ROW;
                g.setColor(LINE);
                g.drawLine(0, y + ROW - 1, w, y + ROW - 1);
                g.setFont(small);
                g.setColor(SOFT);
                g.drawString(String.valueOf(i + 1), 10, y + 15);
                g.setFont(mono);
                g.setColor(INK);
                g.drawString(row.toString(), PLACE_X, y + 16);
                // the part of the line around the word
                int start = row.column + row.length <= room ? 0 : Math.max(0, row.column - room / 3);
                String shown = row.text.substring(start, Math.min(row.text.length(), start + room));
                int markX = TEXT_X + (row.column - start) * cw;
                g.setColor(TextCanvas.FOUND);
                g.fillRect(markX, y + 3, row.length * cw, ROW - 7);
                g.setColor(INK);
                TextCanvas.drawCells(g, shown, TEXT_X, y + 16, cw, null);
            }
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return new Dimension(260, 300);
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle r, int orientation, int direction) {
            return ROW;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle r, int orientation, int direction) {
            return orientation == SwingConstants.VERTICAL ? Math.max(ROW, r.height - ROW) : 40;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return getParent() != null && getParent().getHeight() > getPreferredSize().height;
        }
    }
}
