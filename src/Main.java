import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Stack;

public class Main {
    private static final String[] CATEGORIES = {
            "IDs & Cards",
            "Electronics & Gadgets",
            "Tumblers & Personal Gear",
            "Books & School Supplies",
            "Wallets & Keys"
    };

    private static final Color NAVY = new Color(24, 39, 67);
    private static final Color BLUE = new Color(52, 102, 190);
    private static final Color BACKGROUND = new Color(244, 247, 251);
    private static final Color MUTED = new Color(104, 117, 139);

    private final ActiveInventory inventory = new ActiveInventory();
    private final List<Item> claimedArchive = new ArrayList<Item>();
    private final Stack<Item> undoStack = new Stack<Item>();
    private final LinkedList<Claimant> claimQueue = new LinkedList<Claimant>();
    private final int[] categoryCounts = new int[CATEGORIES.length];
    private int nextId = 106;
    private List<Item> displayOrder = new ArrayList<Item>();

    private final JFrame frame = new JFrame("Campus Lost & Found");
    private final JLabel[] countLabels = new JLabel[CATEGORIES.length];
    private final JTextField nameField = new JTextField();
    private final JComboBox<String> categoryField = new JComboBox<String>(CATEGORIES);
    private final JTextField locationField = new JTextField();
    private final JTextArea descriptionField = new JTextArea(3, 20);
    private final JTextField searchField = new JTextField();
    private final JComboBox<String> searchMode = new JComboBox<String>(
            new String[]{"Linear Search (Keyword)", "Binary Search (Exact Item ID)"});
    private final JTextField claimantField = new JTextField();
    private final JComboBox<Item> claimItemField = new JComboBox<Item>();
    private final DefaultTableModel inventoryModel = new DefaultTableModel(
            new Object[]{"Item ID", "Item Name", "Category", "Location Found", "Description"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final DefaultTableModel queueModel = new DefaultTableModel(
            new Object[]{"#", "Student", "Item ID", "Requested Item"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable inventoryTable = new JTable(inventoryModel);
    private final JTable queueTable = new JTable(queueModel);
    private final JLabel statusLabel = new JLabel("Ready — manage found items and student claims.");

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                new Main().show();
            }
        });
    }

    private Main() {
        seedInventory();
        displayOrder = inventory.getAll();
        buildWindow();
        refreshAll();
    }

    private void show() {
        frame.setVisible(true);
    }

    private void buildWindow() {
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setMinimumSize(new Dimension(1120, 720));
        frame.setSize(1390, 860);
        frame.setLocationRelativeTo(null);
        frame.getContentPane().setBackground(BACKGROUND);
        frame.setLayout(new BorderLayout(0, 0));
        frame.add(buildHeader(), BorderLayout.NORTH);
        frame.add(buildWorkspace(), BorderLayout.CENTER);

        statusLabel.setForeground(MUTED);
        statusLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        statusLabel.setBorder(new EmptyBorder(10, 18, 10, 18));
        statusLabel.setOpaque(true);
        statusLabel.setBackground(Color.WHITE);
        frame.add(statusLabel, BorderLayout.SOUTH);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(0, 18));
        header.setBackground(NAVY);
        header.setBorder(new EmptyBorder(20, 24, 20, 24));

        JPanel titleBlock = new JPanel();
        titleBlock.setOpaque(false);
        titleBlock.setLayout(new BoxLayout(titleBlock, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Campus Lost & Found");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("SansSerif", Font.BOLD, 25));
        JLabel subtitle = new JLabel("Active inventory and claim desk");
        subtitle.setForeground(new Color(190, 204, 226));
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 13));
        titleBlock.add(title);
        titleBlock.add(Box.createVerticalStrut(4));
        titleBlock.add(subtitle);
        header.add(titleBlock, BorderLayout.NORTH);

        JPanel counters = new JPanel(new GridLayout(1, CATEGORIES.length, 10, 0));
        counters.setOpaque(false);
        for (int i = 0; i < CATEGORIES.length; i++) {
            JPanel card = new JPanel(new BorderLayout(8, 2));
            card.setBackground(new Color(38, 57, 91));
            card.setBorder(new EmptyBorder(9, 12, 9, 12));
            JLabel category = new JLabel(CATEGORIES[i]);
            category.setForeground(new Color(202, 215, 235));
            category.setFont(new Font("SansSerif", Font.PLAIN, 11));
            countLabels[i] = new JLabel("0");
            countLabels[i].setForeground(Color.WHITE);
            countLabels[i].setFont(new Font("SansSerif", Font.BOLD, 21));
            card.add(category, BorderLayout.NORTH);
            card.add(countLabels[i], BorderLayout.CENTER);
            counters.add(card);
        }
        header.add(counters, BorderLayout.CENTER);
        return header;
    }

    private JSplitPane buildWorkspace() {
        JPanel leftColumn = new JPanel();
        leftColumn.setOpaque(false);
        leftColumn.setLayout(new BoxLayout(leftColumn, BoxLayout.Y_AXIS));
        leftColumn.add(buildLogPanel());
        leftColumn.add(Box.createVerticalStrut(14));
        leftColumn.add(buildQueuePanel());

        JPanel rightColumn = buildInventoryPanel();
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftColumn, rightColumn);
        split.setBorder(new EmptyBorder(18, 18, 18, 18));
        split.setOpaque(false);
        split.setDividerSize(10);
        split.setResizeWeight(0.31);
        split.setDividerLocation(390);
        return split;
    }

    private JPanel buildLogPanel() {
        JPanel panel = panelCard();
        panel.setLayout(new BorderLayout(0, 10));
        panel.setBorder(new EmptyBorder(16, 16, 16, 16));
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 400));
        panel.add(sectionHeading("Log a found item", "New items are added to the active list"), BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(3, 0, 4, 0);

        addFormRow(form, c, "Item name", nameField);
        addFormRow(form, c, "Category", categoryField);
        addFormRow(form, c, "Location found", locationField);
        descriptionField.setLineWrap(true);
        descriptionField.setWrapStyleWord(true);
        descriptionField.setFont(new Font("SansSerif", Font.PLAIN, 13));
        JScrollPane descriptionScroll = new JScrollPane(descriptionField);
        descriptionScroll.setPreferredSize(new Dimension(240, 66));
        addFormRow(form, c, "Description", descriptionScroll);

        JPanel buttons = new JPanel(new GridLayout(1, 2, 8, 0));
        buttons.setOpaque(false);
        JButton logButton = button("Log Item", BLUE, Color.WHITE);
        JButton undoButton = button("Undo Last", new Color(237, 241, 247), NAVY);
        logButton.addActionListener(e -> logItem());
        undoButton.addActionListener(e -> undoLast());
        buttons.add(logButton);
        buttons.add(undoButton);

        JPanel center = new JPanel(new BorderLayout(0, 10));
        center.setOpaque(false);
        center.add(form, BorderLayout.CENTER);
        center.add(buttons, BorderLayout.SOUTH);
        panel.add(center, BorderLayout.CENTER);
        return panel;
    }

    private void addFormRow(JPanel form, GridBagConstraints c, String label, Component field) {
        JLabel caption = new JLabel(label);
        caption.setForeground(MUTED);
        caption.setFont(new Font("SansSerif", Font.BOLD, 11));
        c.weighty = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        form.add(caption, c);
        c.gridy++;
        if (field instanceof JTextField || field instanceof JComboBox) {
            field.setPreferredSize(new Dimension(100, 32));
        }
        form.add(field, c);
        c.gridy++;
    }

    private JPanel buildQueuePanel() {
        JPanel panel = panelCard();
        panel.setLayout(new BorderLayout(0, 10));
        panel.setBorder(new EmptyBorder(16, 16, 16, 16));
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(sectionHeading("Student Claim Verification Line", "FIFO queue · first in, first served"), BorderLayout.NORTH);
        styleTable(queueTable);

        JPanel controls = new JPanel(new GridBagLayout());
        controls.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(2, 0, 4, 0);
        JLabel studentLabel = smallLabel("Student name");
        controls.add(studentLabel, c);
        c.gridy++;
        claimantField.setPreferredSize(new Dimension(100, 32));
        controls.add(claimantField, c);
        c.gridy++;
        c.insets = new Insets(3, 0, 4, 0);
        controls.add(smallLabel("Claiming item"), c);
        c.gridy++;
        claimItemField.setPreferredSize(new Dimension(100, 32));
        controls.add(claimItemField, c);
        c.gridy++;

        JButton addClaimant = button("+ Add Claimant", new Color(237, 241, 247), NAVY);
        JButton serveNext = button("Serve Next in Queue", BLUE, Color.WHITE);
        addClaimant.addActionListener(e -> addClaimant());
        serveNext.addActionListener(e -> serveNext());
        JPanel queueButtons = new JPanel(new GridLayout(1, 2, 8, 0));
        queueButtons.setOpaque(false);
        queueButtons.add(addClaimant);
        queueButtons.add(serveNext);
        c.insets = new Insets(8, 0, 0, 0);
        controls.add(queueButtons, c);

        JPanel content = new JPanel(new BorderLayout(0, 9));
        content.setOpaque(false);
        content.add(new JScrollPane(queueTable), BorderLayout.CENTER);
        content.add(controls, BorderLayout.SOUTH);
        panel.add(content, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildInventoryPanel() {
        JPanel panel = panelCard();
        panel.setLayout(new BorderLayout(0, 12));
        panel.setBorder(new EmptyBorder(16, 16, 14, 16));
        JPanel toolbar = new JPanel(new BorderLayout(0, 10));
        toolbar.setOpaque(false);
        toolbar.add(sectionHeading("Active Lost & Found Inventory", "Unclaimed items currently held at the desk"), BorderLayout.NORTH);

        JPanel actions = new JPanel(new GridBagLayout());
        actions.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = 0;
        c.insets = new Insets(0, 0, 0, 7);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        c.gridx = 0;
        actions.add(searchField, c);
        searchField.setPreferredSize(new Dimension(130, 34));
        searchField.setToolTipText("Keyword or exact item ID, depending on search mode");
        c.weightx = 0;
        c.gridx = 1;
        actions.add(searchMode, c);
        searchMode.setPreferredSize(new Dimension(205, 34));
        JButton searchButton = button("Search", BLUE, Color.WHITE);
        searchButton.addActionListener(e -> searchItems());
        c.gridx = 2;
        actions.add(searchButton, c);
        JButton mergeSortButton = button("Merge Sort (A–Z)", new Color(237, 241, 247), NAVY);
        mergeSortButton.addActionListener(e -> sortByName());
        c.gridx = 3;
        actions.add(mergeSortButton, c);
        JButton quickSortButton = button("Quick Sort (ID)", new Color(237, 241, 247), NAVY);
        quickSortButton.addActionListener(e -> sortById());
        c.gridx = 4;
        c.insets = new Insets(0, 0, 0, 0);
        actions.add(quickSortButton, c);
        toolbar.add(actions, BorderLayout.CENTER);
        panel.add(toolbar, BorderLayout.NORTH);

        styleTable(inventoryTable);
        inventoryTable.setRowHeight(34);
        inventoryTable.getColumnModel().getColumn(0).setPreferredWidth(85);
        inventoryTable.getColumnModel().getColumn(1).setPreferredWidth(190);
        inventoryTable.getColumnModel().getColumn(2).setPreferredWidth(175);
        inventoryTable.getColumnModel().getColumn(3).setPreferredWidth(155);
        inventoryTable.getColumnModel().getColumn(4).setPreferredWidth(220);
        JScrollPane tableScroll = new JScrollPane(inventoryTable);
        tableScroll.setBorder(BorderFactory.createLineBorder(new Color(228, 233, 241)));
        panel.add(tableScroll, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout(8, 0));
        footer.setOpaque(false);
        JButton claimButton = button("Mark Selected Item as Claimed", new Color(35, 145, 105), Color.WHITE);
        claimButton.addActionListener(e -> claimSelectedItem());
        footer.add(claimButton, BorderLayout.WEST);
        JLabel hint = smallLabel("Select a row to release an item directly");
        footer.add(hint, BorderLayout.CENTER);
        panel.add(footer, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel panelCard() {
        JPanel panel = new JPanel();
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(229, 234, 241)),
                new EmptyBorder(1, 1, 1, 1)));
        return panel;
    }

    private JPanel sectionHeading(String titleText, String subtitleText) {
        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        JLabel title = new JLabel(titleText);
        title.setForeground(NAVY);
        title.setFont(new Font("SansSerif", Font.BOLD, 15));
        JLabel subtitle = new JLabel(subtitleText);
        subtitle.setForeground(MUTED);
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 11));
        heading.add(title);
        heading.add(Box.createVerticalStrut(3));
        heading.add(subtitle);
        return heading;
    }

    private JLabel smallLabel(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(MUTED);
        label.setFont(new Font("SansSerif", Font.PLAIN, 11));
        return label;
    }

    private JButton button(String text, Color background, Color foreground) {
        JButton button = new JButton(text);
        button.setFont(new Font("SansSerif", Font.BOLD, 12));
        button.setBackground(background);
        button.setForeground(foreground);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(background.equals(BLUE) ? BLUE : new Color(223, 229, 238)),
                new EmptyBorder(8, 10, 8, 10)));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    private void styleTable(JTable table) {
        table.setFont(new Font("SansSerif", Font.PLAIN, 12));
        table.setForeground(new Color(43, 54, 72));
        table.setBackground(Color.WHITE);
        table.setGridColor(new Color(235, 239, 245));
        table.setSelectionBackground(new Color(222, 234, 252));
        table.setSelectionForeground(NAVY);
        table.setFillsViewportHeight(true);
        table.setAutoCreateRowSorter(false);
        JTableHeader tableHeader = table.getTableHeader();
        tableHeader.setFont(new Font("SansSerif", Font.BOLD, 11));
        tableHeader.setForeground(MUTED);
        tableHeader.setBackground(new Color(247, 249, 252));
        tableHeader.setReorderingAllowed(false);
    }

    private void logItem() {
        String name = nameField.getText().trim();
        String location = locationField.getText().trim();
        String description = descriptionField.getText().trim();
        if (name.isEmpty() || location.isEmpty() || description.isEmpty()) {
            showError("Enter an item name, location, and description before logging.");
            return;
        }
        String id = String.format("LF-%03d", nextId++);
        Item item = new Item(id, name, (String) categoryField.getSelectedItem(), location, description);
        inventory.add(item);
        categoryCounts[categoryIndex(item.category)]++;
        undoStack.push(item);
        displayOrder = inventory.getAll();
        nameField.setText("");
        locationField.setText("");
        descriptionField.setText("");
        searchField.setText("");
        refreshAll();
        setStatus("Logged " + id + " — added to the active inventory and undo stack.");
    }

    private void undoLast() {
        if (undoStack.empty()) {
            setStatus("Nothing to undo — the item log stack is empty.");
            return;
        }
        Item item = undoStack.pop();
        if (inventory.remove(item.id)) {
            categoryCounts[categoryIndex(item.category)]--;
            removeFromQueue(item.id);
            displayOrder = inventory.getAll();
            refreshAll();
            setStatus("Undid the most recent log: " + item.id + " was removed.");
        } else {
            setStatus(item.id + " is no longer active; there is no logged item to undo.");
        }
    }

    private void addClaimant() {
        String student = claimantField.getText().trim();
        Item item = (Item) claimItemField.getSelectedItem();
        if (student.isEmpty()) {
            showError("Enter the student's name before adding them to the queue.");
            return;
        }
        if (item == null || !inventory.contains(item.id)) {
            showError("Choose an item that is still in the active inventory.");
            return;
        }
        claimQueue.addLast(new Claimant(student, item.id, item.name));
        claimantField.setText("");
        refreshQueue();
        setStatus(student + " joined the claim verification line for " + item.id + ".");
    }

    private void serveNext() {
        if (claimQueue.isEmpty()) {
            setStatus("The claim verification line is empty.");
            return;
        }
        Claimant next = claimQueue.peekFirst();
        Item item = inventory.find(next.itemId);
        if (item == null) {
            claimQueue.removeFirst();
            refreshQueue();
            setStatus(next.student + "'s request was removed because " + next.itemId + " is no longer active.");
            return;
        }
        int answer = JOptionPane.showConfirmDialog(frame,
                "Verify that " + next.student + " has proven ownership of " + item.id + " — " + item.name
                        + "?\nConfirming releases the item and serves the next student.",
                "Confirm item release", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (answer != JOptionPane.YES_OPTION) {
            setStatus("Verification was not confirmed; " + next.student + " remains at the front of the queue.");
            return;
        }
        claimQueue.removeFirst();
        removeActiveItem(item);
        setStatus("Verified and released " + item.id + " to " + next.student + ".");
    }

    private void claimSelectedItem() {
        int row = inventoryTable.getSelectedRow();
        if (row < 0) {
            showError("Select an active inventory row first.");
            return;
        }
        String id = (String) inventoryModel.getValueAt(row, 0);
        Item item = inventory.find(id);
        if (item == null) {
            setStatus("That item is no longer active.");
            return;
        }
        int answer = JOptionPane.showConfirmDialog(frame,
                "Mark " + item.id + " — " + item.name + " as claimed?",
                "Confirm claimed item", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (answer == JOptionPane.YES_OPTION) {
            removeActiveItem(item);
            setStatus(item.id + " was marked as claimed and removed from active inventory.");
        }
    }

    private void removeActiveItem(Item item) {
        if (!inventory.remove(item.id)) {
            return;
        }
        claimedArchive.add(item);
        categoryCounts[categoryIndex(item.category)]--;
        removeUndoEntry(item.id);
        removeFromQueue(item.id);
        displayOrder = inventory.getAll();
        refreshAll();
    }

    private void removeUndoEntry(String id) {
        Stack<Item> retained = new Stack<Item>();
        while (!undoStack.empty()) {
            Item item = undoStack.pop();
            if (!item.id.equals(id)) {
                retained.push(item);
            }
        }
        while (!retained.empty()) {
            undoStack.push(retained.pop());
        }
    }

    private void removeFromQueue(String id) {
        for (int i = claimQueue.size() - 1; i >= 0; i--) {
            if (claimQueue.get(i).itemId.equals(id)) {
                claimQueue.remove(i);
            }
        }
    }

    private void searchItems() {
        String query = searchField.getText().trim();
        if (query.isEmpty()) {
            renderInventory(displayOrder);
            setStatus("Search cleared — showing all active items.");
            return;
        }
        long start = System.nanoTime();
        List<Item> matches = new ArrayList<Item>();
        if (searchMode.getSelectedIndex() == 0) {
            String keyword = query.toLowerCase();
            for (Item item : inventory.getAll()) {
                if ((item.id + " " + item.name + " " + item.category + " " + item.location + " " + item.description)
                        .toLowerCase().contains(keyword)) {
                    matches.add(item);
                }
            }
        } else {
            List<Item> byId = inventory.getAll();
            quickSortById(byId, 0, byId.size() - 1);
            Item match = binarySearch(byId, query.toUpperCase());
            if (match != null) {
                matches.add(match);
            }
        }
        long elapsed = (System.nanoTime() - start) / 1000;
        renderInventory(matches);
        if (matches.isEmpty()) {
            setStatus("No active items matched \"" + query + "\" · search took " + elapsed + " µs.");
        } else {
            setStatus(matches.size() + " matching item(s) · search took " + elapsed + " µs.");
        }
    }

    private void sortByName() {
        long start = System.nanoTime();
        displayOrder = mergeSortByName(inventory.getAll());
        long elapsed = (System.nanoTime() - start) / 1000;
        searchField.setText("");
        renderInventory(displayOrder);
        setStatus("Inventory sorted by item name using Merge Sort · " + elapsed + " µs.");
    }

    private void sortById() {
        long start = System.nanoTime();
        displayOrder = inventory.getAll();
        quickSortById(displayOrder, 0, displayOrder.size() - 1);
        long elapsed = (System.nanoTime() - start) / 1000;
        searchField.setText("");
        renderInventory(displayOrder);
        setStatus("Inventory sorted by item ID using Quick Sort · " + elapsed + " µs.");
    }

    private List<Item> mergeSortByName(List<Item> items) {
        if (items.size() < 2) {
            return items;
        }
        int middle = items.size() / 2;
        List<Item> left = mergeSortByName(new ArrayList<Item>(items.subList(0, middle)));
        List<Item> right = mergeSortByName(new ArrayList<Item>(items.subList(middle, items.size())));
        List<Item> merged = new ArrayList<Item>(items.size());
        int i = 0;
        int j = 0;
        while (i < left.size() && j < right.size()) {
            if (left.get(i).name.compareToIgnoreCase(right.get(j).name) <= 0) {
                merged.add(left.get(i++));
            } else {
                merged.add(right.get(j++));
            }
        }
        while (i < left.size()) {
            merged.add(left.get(i++));
        }
        while (j < right.size()) {
            merged.add(right.get(j++));
        }
        return merged;
    }

    private void quickSortById(List<Item> items, int low, int high) {
        if (low >= high) {
            return;
        }
        int pivot = partitionById(items, low, high);
        quickSortById(items, low, pivot - 1);
        quickSortById(items, pivot + 1, high);
    }

    private int partitionById(List<Item> items, int low, int high) {
        int pivot = items.get(high).numericId;
        int boundary = low - 1;
        for (int i = low; i < high; i++) {
            if (items.get(i).numericId <= pivot) {
                boundary++;
                Item temporary = items.get(boundary);
                items.set(boundary, items.get(i));
                items.set(i, temporary);
            }
        }
        Item temporary = items.get(boundary + 1);
        items.set(boundary + 1, items.get(high));
        items.set(high, temporary);
        return boundary + 1;
    }

    private Item binarySearch(List<Item> sortedItems, String id) {
        int low = 0;
        int high = sortedItems.size() - 1;
        while (low <= high) {
            int middle = low + (high - low) / 2;
            int comparison = sortedItems.get(middle).id.compareToIgnoreCase(id);
            if (comparison == 0) {
                return sortedItems.get(middle);
            }
            if (comparison < 0) {
                low = middle + 1;
            } else {
                high = middle - 1;
            }
        }
        return null;
    }

    private void renderInventory(List<Item> items) {
        inventoryModel.setRowCount(0);
        for (Item item : items) {
            inventoryModel.addRow(new Object[]{item.id, item.name, item.category, item.location, item.description});
        }
    }

    private void refreshAll() {
        for (int i = 0; i < CATEGORIES.length; i++) {
            countLabels[i].setText(String.valueOf(categoryCounts[i]));
        }
        refreshQueue();
        refreshClaimItemChoices();
        renderInventory(displayOrder);
    }

    private void refreshQueue() {
        queueModel.setRowCount(0);
        int position = 1;
        for (Claimant claimant : claimQueue) {
            queueModel.addRow(new Object[]{position++, claimant.student, claimant.itemId, claimant.itemName});
        }
    }

    private void refreshClaimItemChoices() {
        String selectedId = null;
        Item selected = (Item) claimItemField.getSelectedItem();
        if (selected != null) {
            selectedId = selected.id;
        }
        claimItemField.removeAllItems();
        for (Item item : inventory.getAll()) {
            claimItemField.addItem(item);
            if (item.id.equals(selectedId)) {
                claimItemField.setSelectedItem(item);
            }
        }
    }

    private int categoryIndex(String category) {
        for (int i = 0; i < CATEGORIES.length; i++) {
            if (CATEGORIES[i].equals(category)) {
                return i;
            }
        }
        throw new IllegalArgumentException("Unknown item category: " + category);
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(frame, message, "Check item details", JOptionPane.WARNING_MESSAGE);
    }

    private void setStatus(String message) {
        statusLabel.setText(message);
    }

    private void seedInventory() {
        addSeed("LF-101", "Student ID Card", 0, "Main Hall", "Blue university ID card");
        addSeed("LF-102", "Wireless Earbuds", 1, "Science Building", "White charging case");
        addSeed("LF-103", "Blue Insulated Tumbler", 2, "CCS Lobby", "Blue bottle with silver lid");
        addSeed("LF-104", "Calculus Textbook", 3, "Library 2nd Floor", "Calculus II, name inside cover");
        addSeed("LF-105", "Wallet with Keys", 4, "Cafeteria", "Brown wallet with two keys");
    }

    private void addSeed(String id, String name, int category, String location, String description) {
        Item item = new Item(id, name, CATEGORIES[category], location, description);
        inventory.add(item);
        categoryCounts[category]++;
    }

    private static final class Item {
        private final String id;
        private final int numericId;
        private final String name;
        private final String category;
        private final String location;
        private final String description;

        private Item(String id, String name, String category, String location, String description) {
            this.id = id;
            this.numericId = Integer.parseInt(id.substring(id.indexOf('-') + 1));
            this.name = name;
            this.category = category;
            this.location = location;
            this.description = description;
        }

        @Override
        public String toString() {
            return id + " — " + name;
        }
    }

    private static final class Claimant {
        private final String student;
        private final String itemId;
        private final String itemName;

        private Claimant(String student, String itemId, String itemName) {
            this.student = student;
            this.itemId = itemId;
            this.itemName = itemName;
        }
    }

    private static final class ActiveInventory {
        private Node head;
        private Node tail;

        private void add(Item item) {
            Node node = new Node(item);
            if (head == null) {
                head = node;
            } else {
                tail.next = node;
            }
            tail = node;
        }

        private boolean remove(String id) {
            Node previous = null;
            Node current = head;
            while (current != null) {
                if (current.item.id.equals(id)) {
                    if (previous == null) {
                        head = current.next;
                    } else {
                        previous.next = current.next;
                    }
                    if (tail == current) {
                        tail = previous;
                    }
                    return true;
                }
                previous = current;
                current = current.next;
            }
            return false;
        }

        private boolean contains(String id) {
            return find(id) != null;
        }

        private Item find(String id) {
            Node current = head;
            while (current != null) {
                if (current.item.id.equalsIgnoreCase(id)) {
                    return current.item;
                }
                current = current.next;
            }
            return null;
        }

        private List<Item> getAll() {
            List<Item> items = new ArrayList<Item>();
            Node current = head;
            while (current != null) {
                items.add(current.item);
                current = current.next;
            }
            return items;
        }

        private static final class Node {
            private final Item item;
            private Node next;

            private Node(Item item) {
                this.item = item;
            }
        }
    }
}
