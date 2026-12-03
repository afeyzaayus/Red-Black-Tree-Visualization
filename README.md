# Red-Black Tree — Step-by-Step Visualizer

An interactive Java Swing application for learning Red-Black Tree insertion and fix-up operations through step-by-step visualization.

## Community Translations

- 🇧🇷 **Brazilian Portuguese** – [arvore-rubro-negra-visualizador-pt-br](https://github.com/iamgustavodev/arvore-rubro-negra-visualizador-pt-br) by Gustavo Silva Mesquita

---

## 📸 Screenshots
<!-- 
> **Replace the placeholders below with your own screenshots.**
> Suggested shots:
> - **Screenshot 1** — The main window after inserting a few nodes (e.g. 10, 20, 30)
> - **Screenshot 2** — A Case 1 recoloring step mid fix-up (uncle highlighted in blue, grandparent in orange)
> - **Screenshot 3** — A Case 3 rotation step with the explanation panel visible on the right -->


![Main window](screenshots/main.png)
*The final state after inserting 10, 20, 30, 15, 25. The tree is balanced with 20 as the black root, demonstrating how RBT automatically maintains structure through recoloring and rotations.*

![Recoloring step](screenshots/case1_recolor.png)
*Case 1 fix-up in action: inserting 15 triggers a recoloring. The uncle (30, blue ring) is red, so the parent and uncle are painted black and the grandparent (20, orange ring) turns red — preserving black-height without any rotation.*

![Rotation step](screenshots/case2_rotate.png)
*Case 2 fix-up while inserting 25: the node (25, gold ring) is the RIGHT child of its red parent (20), creating an "elbow" shape. A left rotation on the parent straightens the path, converting it into a Case 3 — after which a single right rotation and recolor will fully resolve the violation.*

---

## 1. Purpose

This project provides an interactive visual tool to help students and developers understand **how a Red-Black Tree maintains its balance** during insertion.

Standard algorithm textbooks describe the fix-up procedure in pseudocode, which can be hard to follow because multiple structural changes happen invisibly in a single call. This visualizer solves that by **recording every individual step** — BST placement, recoloring, and rotations — and letting you walk through them one by one with `Back` and `Next` buttons.

For each step you can see:
- The exact state of the tree (node colors, structure)
- Which nodes are involved (highlighted in gold, blue, or orange)
- A plain-English explanation of **why** that step is being taken and which RBT rule it enforces

---

## 2. How to Run

### Requirements

- **Java 11 or later** must be installed.
  Check with: `java -version`
  Download from: https://www.java.com/download/

### Option A — Run the JAR (recommended)

```bash
java -jar RBTreeVisualizer.jar
```

Or simply **double-click** `RBTreeVisualizer.jar` if your system has Java associated with `.jar` files.

### Option B — Compile and run from source

```bash
javac RBTreeVisualizer.java
java RBTreeVisualizer
```

---

## 3. What is a Red-Black Tree?

A **Red-Black Tree** is a self-balancing binary search tree where every node carries an extra bit of information: its **color** (red or black). This color bit, together with a set of structural rules, guarantees that the tree stays approximately balanced after every insertion or deletion — keeping search, insert, and delete at **O(log n)** in the worst case.

### The five RBT rules

| # | Rule |
|---|------|
| 1 | Every node is either **red** or **black**. |
| 2 | The **root** is always black. |
| 3 | Every **leaf** (NIL sentinel) is black. |
| 4 | A **red node's children** must both be black (no two consecutive reds on any path). |
| 5 | Every path from a node to any of its descendant leaves has the same number of **black nodes** (the *black-height*). |

### Why insert new nodes as red?

Inserting a new node as **black** would immediately violate Rule 5 on the new node's path, which requires a complex structural fix. Inserting as **red** only *potentially* violates Rule 4 (two consecutive reds), which can always be resolved locally through recoloring or at most two rotations.

### The three fix-up cases

After a red node is placed, the algorithm walks up the tree and applies one of three cases until all rules are satisfied:

| Case | Condition | Fix |
|------|-----------|-----|
| **Case 1** | Uncle is **red** | Recolor parent, uncle → black; grandparent → red. Move check up. |
| **Case 2** | Uncle is **black**, z is an "elbow" child | Rotate parent to convert to Case 3. |
| **Case 3** | Uncle is **black**, z is a "straight-line" child | Recolor + single rotation on grandparent. Done. |

Cases 2 and 3 each have a **mirror version** for when the parent is a right child instead of a left child (right-left and left-right elbows respectively).

---

## 4. How to Use the Application

1. **Type a number** in the input field (integers only — letters are rejected with a shake animation).
2. Press **Insert ↵** or hit `Enter`. The node appears in the tree immediately at its BST position, colored red.
3. Use **Next ▶** to step forward through the fix-up operations one at a time.
4. Use **◀ Back** to revisit a previous step.
5. Use **⏭ Last** to jump directly to the final state.
6. The **right panel** shows a plain-English explanation for every step, including which RBT rule is being enforced and why.
7. Press **Clear** to reset the tree and start over.

### Color coding

| Color | Meaning |
|-------|---------|
| 🔴 Red fill | Red node |
| ⚫ Dark fill | Black node |
| 🟡 Gold ring | Current node being processed |
| 🔵 Blue ring | Uncle node |
| 🟠 Orange ring | Grandparent node |
