import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.*;
import java.util.List;

public class RBTreeVisualizer extends JFrame {

    static final boolean RED   = true;
    static final boolean BLACK = false;

    static final Color COL_RED_NODE    = new Color(0xE8, 0x45, 0x45);
    static final Color COL_RED_BORDER  = new Color(0x99, 0x18, 0x18);
    static final Color COL_BLK_NODE    = new Color(0x2C, 0x2C, 0x2C);
    static final Color COL_BLK_BORDER  = new Color(0x00, 0x00, 0x00);
    static final Color COL_EDGE        = new Color(0x70, 0x70, 0x70);
    static final Color COL_HIGHLIGHT   = new Color(0xFF, 0xD7, 0x00);
    static final Color COL_UNCLE       = new Color(0x00, 0xBF, 0xFF);
    static final Color COL_GRANDPARENT = new Color(0xFF, 0xA5, 0x00);
    static final Color COL_BG          = new Color(0xF5, 0xF5, 0xF0);
    static final Color COL_PANEL       = new Color(0x1E, 0x1E, 0x2E);
    static final Color COL_EXPLAIN_BG  = new Color(0x12, 0x12, 0x20);

    static final Color COL_BTN_INSERT  = new Color(0x3A, 0xB0, 0x74);
    static final Color COL_BTN_PREV    = new Color(0x46, 0x8B, 0xD6);
    static final Color COL_BTN_NEXT    = new Color(0x9B, 0x59, 0xD6);
    static final Color COL_BTN_END     = new Color(0x55, 0x88, 0x44);
    static final Color COL_BTN_CLEAR   = new Color(0xCC, 0x44, 0x44);

    static final int NODE_R = 26;

    static class Snapshot {
        Map<Integer, Boolean> keyToColor  = new HashMap<>();
        Map<Integer, Integer> keyToLeft   = new HashMap<>();
        Map<Integer, Integer> keyToRight  = new HashMap<>();
        Map<Integer, Integer> keyToParent = new HashMap<>();
        int rootKey = -1;

        Set<Integer> highlight     = new HashSet<>();
        Set<Integer> hlUncle       = new HashSet<>();
        Set<Integer> hlGrandparent = new HashSet<>();
        Set<Integer> hlRotated     = new HashSet<>();

        String title       = "";
        String explanation = "";
        String ruleLabel   = "";
    }

    static class Node {
        int     key;
        boolean color;
        Node    left, right, parent;
        int     px, py;
        Node(int key) { this.key = key; this.color = RED; }
    }

    Node NIL, root;

    List<Snapshot> steps   = new ArrayList<>();
    int            stepIdx = -1;

    TreePanel  treePanel;
    JTextField inputField;
    JLabel     statusLabel;
    JLabel     stepCountLabel;
    JTextArea  explanationArea;
    JLabel     ruleLabel;
    JButton    btnPrev, btnNext, btnEnd;

    public RBTreeVisualizer() {
        initTree();
        buildUI();
    }

    void initTree() {
        NIL        = new Node(0);
        NIL.color  = BLACK;
        NIL.left   = NIL.right = NIL.parent = NIL;
        root       = NIL;
    }

    void buildUI() {
        setTitle("Red-Black Tree — Step-by-Step Visualizer");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout(0, 0));

        treePanel = new TreePanel();
        treePanel.setBackground(COL_BG);
        JScrollPane canvasScroll = new JScrollPane(treePanel);
        canvasScroll.setBorder(null);
        canvasScroll.getViewport().setBackground(COL_BG);

        JPanel explPanel = buildExplPanel();
        explPanel.setPreferredSize(new Dimension(300, 0));

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, canvasScroll, explPanel);
        split.setDividerLocation(700);
        split.setDividerSize(4);
        split.setBorder(null);
        add(split, BorderLayout.CENTER);

        add(buildLegend(), BorderLayout.NORTH);
        add(buildControls(), BorderLayout.SOUTH);

        setSize(1100, 680);
        setLocationRelativeTo(null);
        setVisible(true);
        inputField.requestFocus();
    }

    JPanel buildExplPanel() {
        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setBackground(COL_EXPLAIN_BG);
        p.setBorder(new EmptyBorder(12, 12, 12, 12));

        JLabel header = new JLabel("Step Explanation");
        header.setForeground(new Color(0xAA, 0xBB, 0xFF));
        header.setFont(new Font("SansSerif", Font.BOLD, 14));
        p.add(header, BorderLayout.NORTH);

        ruleLabel = new JLabel(" ");
        ruleLabel.setForeground(new Color(0xFF, 0xD7, 0x00));
        ruleLabel.setFont(new Font("SansSerif", Font.BOLD, 13));

        explanationArea = new JTextArea();
        explanationArea.setEditable(false);
        explanationArea.setLineWrap(true);
        explanationArea.setWrapStyleWord(true);
        explanationArea.setBackground(new Color(0x1A, 0x1A, 0x2A));
        explanationArea.setForeground(new Color(0xDD, 0xDD, 0xEE));
        explanationArea.setFont(new Font("SansSerif", Font.PLAIN, 13));
        explanationArea.setBorder(new EmptyBorder(8, 8, 8, 8));
        explanationArea.setText("Enter a number and press Insert.\nUse the \u25b6 button to step through the fix-up.");

        JScrollPane sc = new JScrollPane(explanationArea);
        sc.setBorder(BorderFactory.createLineBorder(new Color(0x33, 0x33, 0x55), 1));

        JPanel center = new JPanel(new BorderLayout(0, 6));
        center.setOpaque(false);
        center.add(ruleLabel, BorderLayout.NORTH);
        center.add(sc, BorderLayout.CENTER);

        p.add(center, BorderLayout.CENTER);
        return p;
    }

    JPanel buildLegend() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 6));
        p.setBackground(COL_PANEL);
        p.add(legendDot(COL_RED_NODE,    "Red node"));
        p.add(legendDot(COL_BLK_NODE,    "Black node"));
        p.add(legendRing(COL_HIGHLIGHT,  "Current node"));
        p.add(legendRing(COL_UNCLE,      "Uncle node"));
        p.add(legendRing(COL_GRANDPARENT,"Grandparent"));
        return p;
    }

    JPanel legendDot(Color c, String t) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        p.setOpaque(false);
        JPanel dot = new JPanel() {
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D)g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(c); g2.fillOval(0, 2, 14, 14);
            }
        };
        dot.setPreferredSize(new Dimension(14, 18));
        dot.setOpaque(false);
        JLabel l = new JLabel(t);
        l.setForeground(Color.WHITE);
        l.setFont(new Font("SansSerif", Font.PLAIN, 12));
        p.add(dot); p.add(l); return p;
    }

    JPanel legendRing(Color c, String t) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        p.setOpaque(false);
        JPanel ring = new JPanel() {
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D)g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(c);
                g2.setStroke(new BasicStroke(2.5f));
                g2.drawOval(1, 3, 12, 12);
            }
        };
        ring.setPreferredSize(new Dimension(14, 18));
        ring.setOpaque(false);
        JLabel l = new JLabel(t);
        l.setForeground(Color.WHITE);
        l.setFont(new Font("SansSerif", Font.PLAIN, 12));
        p.add(ring); p.add(l); return p;
    }

    JPanel buildControls() {
        JPanel outer = new JPanel(new BorderLayout(0, 4));
        outer.setBackground(COL_PANEL);
        outer.setBorder(new EmptyBorder(8, 16, 10, 16));

        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        row1.setOpaque(false);

        JLabel lbl = new JLabel("Number:");
        lbl.setForeground(Color.WHITE);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 14));

        inputField = new JTextField(6);
        inputField.setFont(new Font("Monospaced", Font.BOLD, 16));
        inputField.setHorizontalAlignment(JTextField.CENTER);
        inputField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(0x88, 0x88, 0xAA), 1, true),
            new EmptyBorder(4, 8, 4, 8)));
        inputField.addKeyListener(new KeyAdapter() {
            public void keyTyped(KeyEvent e) {
                char c = e.getKeyChar();
                if (!Character.isDigit(c) && c != '-' && c != '\b') {
                    e.consume(); shake(inputField);
                }
            }
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) doInsert();
            }
        });

        JButton btnInsert = makeButton("Insert  \u21b5", COL_BTN_INSERT);
        btnInsert.addActionListener(e -> doInsert());

        btnPrev = makeButton("\u25c4  Back", COL_BTN_PREV);
        btnPrev.addActionListener(e -> navigateStep(-1));
        btnPrev.setEnabled(false);

        btnNext = makeButton("Next  \u25ba", COL_BTN_NEXT);
        btnNext.addActionListener(e -> navigateStep(+1));
        btnNext.setEnabled(false);

        btnEnd = makeButton("\u23ed  Last", COL_BTN_END);
        btnEnd.addActionListener(e -> goToEnd());
        btnEnd.setEnabled(false);

        JButton btnClear = makeButton("Clear", COL_BTN_CLEAR);
        btnClear.addActionListener(e -> doClear());

        row1.add(lbl);
        row1.add(inputField);
        row1.add(btnInsert);
        row1.add(Box.createHorizontalStrut(16));
        row1.add(btnPrev);
        row1.add(btnNext);
        row1.add(btnEnd);
        row1.add(Box.createHorizontalStrut(16));
        row1.add(btnClear);

        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        row2.setOpaque(false);
        statusLabel = new JLabel("Enter a number and press Insert.");
        statusLabel.setForeground(Color.WHITE);
        statusLabel.setFont(new Font("SansSerif", Font.PLAIN, 13));
        stepCountLabel = new JLabel("");
        stepCountLabel.setForeground(new Color(0xAA, 0xCC, 0xFF));
        stepCountLabel.setFont(new Font("Monospaced", Font.PLAIN, 12));
        row2.add(statusLabel);
        row2.add(Box.createHorizontalStrut(20));
        row2.add(stepCountLabel);

        outer.add(row1, BorderLayout.NORTH);
        outer.add(row2, BorderLayout.SOUTH);
        return outer;
    }

    void doInsert() {
        String txt = inputField.getText().trim();
        if (txt.isEmpty()) { shake(inputField); return; }
        int val;
        try { val = Integer.parseInt(txt); }
        catch (NumberFormatException ex) {
            setStatus("Please enter an integer only!", Color.ORANGE);
            shake(inputField); inputField.selectAll(); return;
        }
        inputField.setText("");

        if (search(root, val) != NIL) {
            setStatus("\u26a0  " + val + " is already in the tree.", Color.ORANGE);
            return;
        }

        steps.clear();
        insertWithSteps(val);
        stepIdx = 0;
        showStep(stepIdx);
        updateNavButtons();
        setStatus("\u2713  " + val + " inserted \u2014 step through the fix-up \u25ba", new Color(0x66, 0xFF, 0x88));
        inputField.requestFocus();
    }

    void doClear() {
        initTree();
        steps.clear();
        stepIdx = -1;
        treePanel.currentSnap = null;
        treePanel.repaint();
        explanationArea.setText("Tree cleared.\nEnter a new number.");
        ruleLabel.setText(" ");
        setStatus("Tree cleared.", Color.WHITE);
        stepCountLabel.setText("");
        updateNavButtons();
    }

    void navigateStep(int delta) {
        stepIdx = Math.max(0, Math.min(steps.size() - 1, stepIdx + delta));
        showStep(stepIdx);
        updateNavButtons();
    }

    void goToEnd() {
        stepIdx = steps.size() - 1;
        showStep(stepIdx);
        updateNavButtons();
    }

    void showStep(int idx) {
        if (idx < 0 || idx >= steps.size()) return;
        Snapshot s = steps.get(idx);
        treePanel.currentSnap = s;
        treePanel.repaint();
        explanationArea.setText(s.explanation);
        explanationArea.setCaretPosition(0);
        ruleLabel.setText(s.ruleLabel.isEmpty() ? " " : "\uD83D\uDCCC " + s.ruleLabel);
        stepCountLabel.setText("Step " + (idx + 1) + " / " + steps.size()
            + (s.title.isEmpty() ? "" : "  |  " + s.title));
    }

    void updateNavButtons() {
        boolean has = !steps.isEmpty();
        btnPrev.setEnabled(has && stepIdx > 0);
        btnNext.setEnabled(has && stepIdx < steps.size() - 1);
        btnEnd.setEnabled(has && stepIdx < steps.size() - 1);
    }

    void insertWithSteps(int val) {
        Node z = new Node(val);
        z.left = z.right = z.parent = NIL;

        // BST insert first — node visible from step 1
        Node y = NIL, x = root;
        while (x != NIL) { y = x; x = val < x.key ? x.left : x.right; }
        z.parent = y;
        if      (y == NIL)        root    = z;
        else if (val < y.key)     y.left  = z;
        else                      y.right = z;

        captureStep(z, null, null,
            val + " inserted (red)",
            "Step 1 \u2014 BST Placement",
            val + " has been placed in its correct BST position.\n\n" +
            "New nodes are always inserted as RED.\n" +
            "Why? To preserve the black-height property. " +
            "Inserting a black node would increase the black-height of that path and break the balance.\n\n" +
            "BST rule: left subtree < node < right subtree.\n\n" +
            "Now we check and fix any RBT violations \u2192 press Next.");

        insertFixupWithSteps(z);

        root.color = BLACK;
        captureStep(null, null, null,
            "Done \u2014 root painted black",
            "Final Step",
            "RBT Rule: The root must always be BLACK.\n\n" +
            "This rule is enforced after every insertion. " +
            "Coloring the root black increases the black-height of all paths by 1, " +
            "which is balanced and does not violate any property.\n\n" +
            "\u2713 Insertion complete. The tree satisfies all RBT rules.");
    }

    void insertFixupWithSteps(Node z) {
        while (z.parent.color == RED) {
            if (z.parent == z.parent.parent.left) {
                Node uncle = z.parent.parent.right;

                if (uncle.color == RED) {
                    // ── Case 1 ──────────────────────────────────────────
                    captureStep(z, uncle, z.parent.parent,
                        "Case 1: uncle is red",
                        "Case 1 \u2014 Recoloring",
                        "SITUATION: " + z.key + " is red, parent is red, uncle is also RED.\n\n" +
                        "Two consecutive red nodes violate the RBT rule " +
                        "(\"a red node's children must be black\").\n\n" +
                        "FIX \u2014 Recolor:\n" +
                        "\u2022 Parent \u2192 BLACK\n" +
                        "\u2022 Uncle \u2192 BLACK\n" +
                        "\u2022 Grandparent \u2192 RED\n\n" +
                        "Black-height is preserved. Because the grandparent is now red, " +
                        "the check moves up there and the loop continues.");

                    z.parent.color        = BLACK;
                    uncle.color           = BLACK;
                    z.parent.parent.color = RED;
                    z = z.parent.parent;

                    captureStep(z, null, null,
                        "Case 1 applied \u2014 moved up to grandparent",
                        "Case 1 \u2014 Result",
                        "Recoloring done:\n" +
                        "\u2022 Old parent \u2192 BLACK \u2713\n" +
                        "\u2022 Old uncle \u2192 BLACK \u2713\n" +
                        "\u2022 z moved to grandparent (appearing red here is temporary)\n\n" +
                        "The loop continues for the grandparent \u2014 if it also has a red parent, " +
                        "the violation will be checked again.\n" +
                        "The root will be painted black at the very end.");

                } else {
                    if (z == z.parent.right) {
                        // ── Case 2 ──────────────────────────────────────
                        captureStep(z, uncle, z.parent.parent,
                            "Case 2: left-right (Left Rotate)",
                            "Case 2 \u2014 Left Rotation",
                            "SITUATION: " + z.key + " is red, parent is red, uncle is BLACK.\n" +
                            "z is the RIGHT child of its parent (\"elbow\" case).\n\n" +
                            "Case 2 cannot be fixed directly; it must first be converted to Case 3.\n\n" +
                            "FIX:\n" +
                            "\u2022 z is moved up to its parent\n" +
                            "\u2022 LEFT ROTATE is applied on the (old) parent\n\n" +
                            "This moves z into the left-child position \u2192 Case 3.");

                        z = z.parent;
                        leftRotate(z);

                        captureStep(z, uncle, z.parent.parent,
                            "Case 2 \u2192 converted to Case 3",
                            "Case 2 \u2014 Left Rotate Result",
                            "Left Rotate complete.\n\n" +
                            "z is now the LEFT child of its parent. " +
                            "This is the starting condition for Case 3.\n\n" +
                            "Now applying Case 3 \u2192 Right Rotate + recolor.");
                    }

                    // ── Case 3 ──────────────────────────────────────────
                    captureStep(z, uncle, z.parent.parent,
                        "Case 3: Right Rotate + recolor",
                        "Case 3 \u2014 Right Rotation",
                        "SITUATION: " + z.key + " is red, parent is red, uncle is BLACK.\n" +
                        "z is the LEFT child of its parent (straight-line case).\n\n" +
                        "FIX:\n" +
                        "\u2022 Parent \u2192 BLACK\n" +
                        "\u2022 Grandparent \u2192 RED\n" +
                        "\u2022 RIGHT ROTATE on grandparent\n\n" +
                        "This pushes the grandparent down and brings the parent up, " +
                        "resolving the two consecutive red nodes.");

                    z.parent.color        = BLACK;
                    z.parent.parent.color = RED;
                    Node gp = z.parent.parent;
                    rightRotate(gp);

                    captureStep(z, null, null,
                        "Case 3 complete",
                        "Case 3 \u2014 Right Rotate Result",
                        "Right Rotate complete!\n\n" +
                        "\u2022 Old parent rose up as BLACK\n" +
                        "\u2022 Grandparent descended into the right subtree as RED\n\n" +
                        "The two consecutive red nodes are resolved. " +
                        "The parent is now black, so the loop ends.");
                }

            } else {
                // ── Mirror (parent is right child) ──────────────────────
                Node uncle = z.parent.parent.left;

                if (uncle.color == RED) {
                    captureStep(z, uncle, z.parent.parent,
                        "Case 1 (mirror): uncle is red",
                        "Case 1 (Mirror) \u2014 Recoloring",
                        "SITUATION: Parent is the RIGHT child of the grandparent (mirror symmetry).\n\n" +
                        "Uncle is RED \u2192 Case 1 applies identically:\n" +
                        "\u2022 Parent \u2192 BLACK\n" +
                        "\u2022 Uncle \u2192 BLACK\n" +
                        "\u2022 Grandparent \u2192 RED\n\n" +
                        "Left and right sides are symmetric; the same logic applies.");

                    z.parent.color        = BLACK;
                    uncle.color           = BLACK;
                    z.parent.parent.color = RED;
                    z = z.parent.parent;

                    captureStep(z, null, null,
                        "Case 1 (mirror) applied",
                        "Case 1 (Mirror) \u2014 Result",
                        "Recoloring done.\n" +
                        "\u2022 Old parent \u2192 BLACK \u2713\n" +
                        "\u2022 Old uncle \u2192 BLACK \u2713\n" +
                        "\u2022 z moved to grandparent (appearing red here is temporary)\n\n" +
                        "Loop continues. Root will be painted black at the end.");

                } else {
                    if (z == z.parent.left) {
                        captureStep(z, uncle, z.parent.parent,
                            "Case 2 (mirror): right-left (Right Rotate)",
                            "Case 2 (Mirror) \u2014 Right Rotation",
                            "SITUATION: z is the LEFT child of its parent (mirror \"elbow\" case).\n\n" +
                            "To convert to Case 3 first:\n" +
                            "\u2022 z is moved up to its parent\n" +
                            "\u2022 RIGHT ROTATE is applied on the (old) parent\n\n" +
                            "This moves z into the right-child position \u2192 mirror Case 3.");

                        z = z.parent;
                        rightRotate(z);

                        captureStep(z, uncle, z.parent.parent,
                            "Case 2 (mirror) \u2192 converted to Case 3",
                            "Case 2 (Mirror) \u2014 Right Rotate Result",
                            "Right Rotate complete.\nz is now the RIGHT child.\nApplying Case 3 (mirror)...");
                    }

                    captureStep(z, uncle, z.parent.parent,
                        "Case 3 (mirror): Left Rotate + recolor",
                        "Case 3 (Mirror) \u2014 Left Rotation",
                        "SITUATION: z is the RIGHT child, uncle is BLACK (mirror).\n\n" +
                        "FIX:\n" +
                        "\u2022 Parent \u2192 BLACK\n" +
                        "\u2022 Grandparent \u2192 RED\n" +
                        "\u2022 LEFT ROTATE on grandparent\n\n" +
                        "Mirror of the left case: LEFT ROTATE pushes the grandparent into the left subtree.");

                    z.parent.color        = BLACK;
                    z.parent.parent.color = RED;
                    leftRotate(z.parent.parent);

                    captureStep(z, null, null,
                        "Case 3 (mirror) complete",
                        "Case 3 (Mirror) \u2014 Left Rotate Result",
                        "Left Rotate complete!\n\n" +
                        "Old parent rose up as BLACK.\n" +
                        "Grandparent descended into the left subtree as RED.\n\n" +
                        "Violation resolved. Loop ends.");
                }
            }
        }
    }

    void captureStep(Node current, Node uncle, Node grandparent,
                     String title, String ruleLabel, String explanation) {
        Snapshot s = new Snapshot();
        s.title       = title;
        s.ruleLabel   = ruleLabel;
        s.explanation = explanation;
        cloneTree(root, s);
        s.rootKey = (root == NIL) ? -1 : root.key;
        if (current     != null && current     != NIL) s.highlight    .add(current.key);
        if (uncle       != null && uncle       != NIL) s.hlUncle      .add(uncle.key);
        if (grandparent != null && grandparent != NIL) s.hlGrandparent.add(grandparent.key);
        if (current != null && current != NIL && current.parent != NIL)
            s.highlight.add(current.parent.key);
        steps.add(s);
    }

    void cloneTree(Node n, Snapshot s) {
        if (n == NIL) return;
        s.keyToColor .put(n.key, n.color);
        s.keyToLeft  .put(n.key, n.left   == NIL ? -1 : n.left.key);
        s.keyToRight .put(n.key, n.right  == NIL ? -1 : n.right.key);
        s.keyToParent.put(n.key, n.parent == NIL ? -1 : n.parent.key);
        cloneTree(n.left,  s);
        cloneTree(n.right, s);
    }

    Node search(Node n, int key) {
        if (n == NIL) return NIL;
        if (key == n.key) return n;
        return key < n.key ? search(n.left, key) : search(n.right, key);
    }

    void leftRotate(Node x) {
        Node y  = x.right;
        x.right = y.left;
        if (y.left != NIL) y.left.parent = x;
        y.parent = x.parent;
        if      (x.parent == NIL)        root           = y;
        else if (x == x.parent.left)     x.parent.left  = y;
        else                             x.parent.right = y;
        y.left   = x;
        x.parent = y;
    }

    void rightRotate(Node y) {
        Node x  = y.left;
        y.left  = x.right;
        if (x.right != NIL) x.right.parent = y;
        x.parent = y.parent;
        if      (y.parent == NIL)        root           = x;
        else if (y == y.parent.left)     y.parent.left  = x;
        else                             y.parent.right = x;
        x.right  = y;
        y.parent = x;
    }

    void setStatus(String msg, Color c) {
        statusLabel.setForeground(c);
        statusLabel.setText(msg);
    }

    void shake(JComponent c) {
        Point orig = c.getLocation();
        javax.swing.Timer t = new javax.swing.Timer(28, null);
        int[] step = {0};
        int[] off  = {-6, 6, -5, 5, -3, 3, -1, 1, 0};
        t.addActionListener(e -> {
            if (step[0] >= off.length) { t.stop(); c.setLocation(orig); return; }
            c.setLocation(orig.x + off[step[0]++], orig.y);
        });
        t.start();
    }

    class TreePanel extends JPanel {
        static final int H_GAP = 64;
        static final int V_GAP = 76;
        Snapshot currentSnap = null;

        public Dimension getPreferredSize() {
            if (currentSnap == null) return new Dimension(800, 400);
            int n = currentSnap.keyToColor.size();
            int d = snapDepth(currentSnap);
            return new Dimension(Math.max(800, n * H_GAP + 100),
                                 Math.max(400, d * V_GAP + 100));
        }

        int snapDepth(Snapshot s) {
            if (s.rootKey == -1) return 0;
            return snapDepth(s, s.rootKey, new HashMap<>());
        }
        int snapDepth(Snapshot s, int key, Map<Integer,Integer> memo) {
            if (key == -1) return 0;
            if (memo.containsKey(key)) return memo.get(key);
            int l = snapDepth(s, s.keyToLeft .getOrDefault(key, -1), memo);
            int r = snapDepth(s, s.keyToRight.getOrDefault(key, -1), memo);
            int d = 1 + Math.max(l, r);
            memo.put(key, d);
            return d;
        }

        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            if (currentSnap == null || currentSnap.rootKey == -1) {
                g2.setColor(new Color(0xAA, 0xAA, 0xAA));
                g2.setFont(new Font("SansSerif", Font.ITALIC, 16));
                g2.drawString("No nodes yet \u2014 enter a number and press Insert.", 60, 60);
                return;
            }

            Map<Integer,Integer> xPos = new HashMap<>(), yPos = new HashMap<>();
            int[] counter = {0};
            assignLayout(currentSnap, currentSnap.rootKey, 0, counter, xPos, yPos);

            int n     = counter[0];
            int baseX = Math.max(50, (getWidth() - (n - 1) * H_GAP) / 2);
            int baseY = 55;

            Map<Integer,Integer> px = new HashMap<>(), py = new HashMap<>();
            for (int key : xPos.keySet()) {
                px.put(key, baseX + xPos.get(key) * H_GAP);
                py.put(key, baseY + yPos.get(key) * V_GAP);
            }

            g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (int key : currentSnap.keyToColor.keySet()) {
                int lk = currentSnap.keyToLeft .getOrDefault(key, -1);
                int rk = currentSnap.keyToRight.getOrDefault(key, -1);
                if (lk != -1) { g2.setColor(COL_EDGE); g2.drawLine(px.get(key), py.get(key), px.get(lk), py.get(lk)); }
                if (rk != -1) { g2.setColor(COL_EDGE); g2.drawLine(px.get(key), py.get(key), px.get(rk), py.get(rk)); }
            }

            for (int key : currentSnap.keyToColor.keySet()) {
                int cx = px.get(key), cy = py.get(key);
                boolean isRed   = currentSnap.keyToColor.get(key);
                boolean hiGold  = currentSnap.highlight    .contains(key);
                boolean hiUncle = currentSnap.hlUncle      .contains(key);
                boolean hiGP    = currentSnap.hlGrandparent.contains(key);

                g2.setStroke(new BasicStroke(3f));
                if (hiGP)    { g2.setColor(COL_GRANDPARENT); g2.drawOval(cx-NODE_R-5, cy-NODE_R-5, (NODE_R+5)*2, (NODE_R+5)*2); }
                if (hiUncle) { g2.setColor(COL_UNCLE);       g2.drawOval(cx-NODE_R-5, cy-NODE_R-5, (NODE_R+5)*2, (NODE_R+5)*2); }
                if (hiGold)  { g2.setColor(COL_HIGHLIGHT);   g2.drawOval(cx-NODE_R-4, cy-NODE_R-4, (NODE_R+4)*2, (NODE_R+4)*2); }

                g2.setColor(new Color(0, 0, 0, 40));
                g2.fillOval(cx-NODE_R+2, cy-NODE_R+3, NODE_R*2, NODE_R*2);

                g2.setColor(isRed ? COL_RED_NODE : COL_BLK_NODE);
                g2.fillOval(cx-NODE_R, cy-NODE_R, NODE_R*2, NODE_R*2);

                g2.setStroke(new BasicStroke(2f));
                g2.setColor(isRed ? COL_RED_BORDER : COL_BLK_BORDER);
                g2.drawOval(cx-NODE_R, cy-NODE_R, NODE_R*2, NODE_R*2);

                g2.setColor(Color.WHITE);
                String s = String.valueOf(key);
                int fs = s.length() >= 4 ? 10 : (s.length() == 3 ? 11 : 13);
                g2.setFont(new Font("SansSerif", Font.BOLD, fs));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(s, cx - fm.stringWidth(s)/2, cy + fm.getAscent()/2 - 1);

                g2.setFont(new Font("SansSerif", Font.BOLD, 9));
                g2.setColor(isRed ? new Color(0xFF,0xAA,0xAA) : new Color(0xAA,0xAA,0xAA));
                g2.drawString(isRed ? "R" : "B", cx + NODE_R - 10, cy - NODE_R + 10);
            }
        }

        void assignLayout(Snapshot s, int key, int depth, int[] counter,
                          Map<Integer,Integer> xPos, Map<Integer,Integer> yPos) {
            if (key == -1) return;
            int lk = s.keyToLeft .getOrDefault(key, -1);
            int rk = s.keyToRight.getOrDefault(key, -1);
            assignLayout(s, lk, depth+1, counter, xPos, yPos);
            xPos.put(key, counter[0]++);
            yPos.put(key, depth);
            assignLayout(s, rk, depth+1, counter, xPos, yPos);
        }
    }

    JButton makeButton(String text, Color bg) {
        JButton b = new JButton(text) {
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color base = isEnabled() ? bg : bg.darker().darker();
                g2.setColor(getModel().isPressed() ? base.darker() :
                            getModel().isRollover() ? base.brighter() : base);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.setColor(isEnabled() ? Color.WHITE : new Color(0xAA,0xAA,0xAA));
                g2.setFont(getFont());
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(getText(), (getWidth()-fm.stringWidth(getText()))/2,
                              (getHeight()+fm.getAscent()-fm.getDescent())/2);
                g2.dispose();
            }
        };
        b.setFont(new Font("SansSerif", Font.BOLD, 13));
        b.setPreferredSize(new Dimension(text.length()*9+24, 34));
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    public static void main(String[] args) {
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); }
        catch (Exception ignored) {}
        SwingUtilities.invokeLater(RBTreeVisualizer::new);
    }
}
