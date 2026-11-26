import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.List;

/**
 * Smart Canteen Ordering System
 * Compile: javac SmartCanteen.java
 * Run:     java SmartCanteen
 *
 * Demo accounts:
 * Student: student / 1234
 * Admin:   admin   / admin123
 */
public class SmartCanteen {
    private static final String DATA_DIR = "canteen-data";
    private static final String ORDER_FILE = DATA_DIR + "/orders.txt";
    private static final String MENU_FILE = DATA_DIR + "/menu.txt";

    private static final Color BG = new Color(245, 247, 250);
    private static final Color CARD = Color.WHITE;
    private static final Color GREEN = new Color(24, 119, 85);
    private static final Color DARK = new Color(31, 41, 55);
    private static final Color MUTED = new Color(107, 114, 128);
    private static final Color LINE = new Color(229, 231, 235);

    private static final List<MenuItem> menu = new ArrayList<>();
    private static final List<CanteenOrder> orders = new ArrayList<>();
    private static final Map<MenuItem, Integer> cart = new LinkedHashMap<>();
    private static int nextToken = 100;

    private static JFrame frame;
    private static JPanel root;
    private static JLabel cartCountLabel;

    static class MenuItem {
        String name, category;
        double price;
        int stock;

        MenuItem(String name, String category, double price, int stock) {
            this.name = name;
            this.category = category;
            this.price = price;
            this.stock = stock;
        }
    }

    static class CanteenOrder {
        int token;
        LinkedHashMap<MenuItem, Integer> items = new LinkedHashMap<>();
        double total;
        String status = "PLACED";
        String customer = "Student";
        String createdAt = new Date().toString();

        CanteenOrder(Map<MenuItem, Integer> selectedItems) {
            token = ++nextToken;
            for (Map.Entry<MenuItem, Integer> e : selectedItems.entrySet()) {
                items.put(e.getKey(), e.getValue());
                total += e.getKey().price * e.getValue();
            }
        }

        String itemSummary() {
            StringBuilder s = new StringBuilder();
            for (Map.Entry<MenuItem, Integer> e : items.entrySet()) {
                if (s.length() > 0) s.append(", ");
                s.append(e.getKey().name).append(" x").append(e.getValue());
            }
            return s.toString();
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            loadMenu();
            loadOrders();
            frame = new JFrame("Smart Canteen");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setMinimumSize(new Dimension(900, 620));
            frame.setSize(1120, 740);
            frame.setLocationRelativeTo(null);
            showLogin();
            frame.setVisible(true);
        });
    }

    private static void loadMenu() {
        File f = new File(MENU_FILE);
        if (!f.exists()) {
            menu.add(new MenuItem("Veg Burger", "Snacks", 60, 30));
            menu.add(new MenuItem("Masala Dosa", "South Indian", 50, 25));
            menu.add(new MenuItem("Cold Coffee", "Drinks", 40, 20));
            menu.add(new MenuItem("Samosa (2)", "Snacks", 20, 40));
            menu.add(new MenuItem("Veg Sandwich", "Snacks", 45, 20));
            menu.add(new MenuItem("Lemon Juice", "Drinks", 25, 30));
            saveMenu();
            return;
        }
        try (BufferedReader r = new BufferedReader(new FileReader(f))) {
            String line;
            while ((line = r.readLine()) != null) {
                String[] p = line.split("\\|", -1);
                if (p.length == 4) {
                    try { menu.add(new MenuItem(p[0], p[1], Double.parseDouble(p[2]), Integer.parseInt(p[3]))); }
                    catch (NumberFormatException ignored) { }
                }
            }
        } catch (IOException ex) { showError("Could not load menu: " + ex.getMessage()); }
    }

    private static void saveMenu() {
        try {
            Files.createDirectories(Paths.get(DATA_DIR));
            try (PrintWriter w = new PrintWriter(new FileWriter(MENU_FILE))) {
                for (MenuItem m : menu)
                    w.println(clean(m.name) + "|" + clean(m.category) + "|" + m.price + "|" + m.stock);
            }
        } catch (IOException ex) { showError("Could not save menu: " + ex.getMessage()); }
    }

    private static String clean(String s) { return s.replace("|", "/").replace("\n", " "); }

    private static void showLogin() {
        root = new JPanel(new GridBagLayout());
        root.setBackground(BG);

        JPanel card = panel(new BorderLayout(0, 18));
        card.setBorder(new EmptyBorder(34, 42, 34, 42));
        card.setPreferredSize(new Dimension(410, 430));

        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        JLabel logo = label("SMART CANTEEN", 27, GREEN, Font.BOLD);
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel subtitle = label("Good food. Less waiting.", 14, MUTED, Font.PLAIN);
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        heading.add(logo);
        heading.add(Box.createVerticalStrut(8));
        heading.add(subtitle);

        JTextField username = new JTextField();
        JPasswordField password = new JPasswordField();
        styleField(username);
        styleField(password);

        JPanel fields = new JPanel(new GridLayout(0, 1, 0, 8));
        fields.setOpaque(false);
        fields.add(label("Username", 13, DARK, Font.BOLD));
        fields.add(username);
        fields.add(label("Password", 13, DARK, Font.BOLD));
        fields.add(password);

        JButton login = primaryButton("Sign in");
        login.addActionListener(e -> {
            String u = username.getText().trim();
            String p = new String(password.getPassword());
            if (u.equals("student") && p.equals("1234")) showStudentScreen();
            else if (u.equals("admin") && p.equals("admin123")) showAdminScreen();
            else JOptionPane.showMessageDialog(frame, "Incorrect username or password.", "Login failed", JOptionPane.ERROR_MESSAGE);
        });

        JLabel hint = label("<html><center>Student: student / 1234<br>Admin: admin / admin123</center></html>", 12, MUTED, Font.PLAIN);
        hint.setHorizontalAlignment(SwingConstants.CENTER);

        card.add(heading, BorderLayout.NORTH);
        card.add(fields, BorderLayout.CENTER);
        JPanel bottom = new JPanel(new BorderLayout(0, 12));
        bottom.setOpaque(false);
        bottom.add(login, BorderLayout.NORTH);
        bottom.add(hint, BorderLayout.SOUTH);
        card.add(bottom, BorderLayout.SOUTH);

        root.add(card);
        frame.setContentPane(root);
        frame.revalidate();
        frame.repaint();
        password.addActionListener(e -> login.doClick());
    }

    private static void showStudentScreen() {
        JPanel page = page("Student Menu", "Choose your food and add it to your cart.");
        JPanel content = new JPanel(new BorderLayout(16, 16));
        content.setOpaque(false);

        JPanel top = new JPanel(new BorderLayout(12, 10));
        top.setOpaque(false);
        JTextField search = new JTextField();
        search.setToolTipText("Search food or category");
        styleField(search);
        JComboBox<String> category = new JComboBox<>(new String[]{"All categories", "Snacks", "South Indian", "Drinks"});
        styleCombo(category);
        top.add(search, BorderLayout.CENTER);
        top.add(category, BorderLayout.EAST);

        JPanel cards = new JPanel(new GridLayout(0, 3, 14, 14));
        cards.setOpaque(false);
        Runnable refresh = () -> {
            cards.removeAll();
            String q = search.getText().trim().toLowerCase();
            String c = String.valueOf(category.getSelectedItem());
            for (MenuItem item : menu) {
                if ((!q.isEmpty() && !item.name.toLowerCase().contains(q) && !item.category.toLowerCase().contains(q))
                        || (!c.equals("All categories") && !item.category.equals(c))) continue;
                cards.add(menuCard(item));
            }
            if (cards.getComponentCount() == 0) {
                JPanel empty = panel(new GridBagLayout());
                empty.add(label("No menu items found.", 15, MUTED, Font.PLAIN));
                cards.add(empty);
            }
            cards.revalidate();
            cards.repaint();
        };
        search.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { refresh.run(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { refresh.run(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { refresh.run(); }
        });
        category.addActionListener(e -> refresh.run());
        refresh.run();

        JScrollPane scroll = new JScrollPane(cards);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(BG);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        cartCountLabel = label(cartText(), 14, DARK, Font.BOLD);
        JButton viewCart = primaryButton("View cart  →");
        viewCart.addActionListener(e -> showCart());
        JButton myOrders = secondaryButton("My orders");
        myOrders.addActionListener(e -> showStudentOrders());
        JButton logout = textButton("Logout");
        logout.addActionListener(e -> { cart.clear(); showLogin(); });

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(myOrders);
        actions.add(viewCart);
        actions.add(logout);
        footer.add(cartCountLabel, BorderLayout.WEST);
        footer.add(actions, BorderLayout.EAST);

        content.add(top, BorderLayout.NORTH);
        content.add(scroll, BorderLayout.CENTER);
        content.add(footer, BorderLayout.SOUTH);
        page.add(content, BorderLayout.CENTER);
        setPage(page);
    }

    private static JPanel menuCard(MenuItem item) {
        JPanel card = panel(new BorderLayout(8, 10));
        card.setBorder(new EmptyBorder(16, 16, 16, 16));
        JLabel icon = label(categoryIcon(item.category), 30, GREEN, Font.PLAIN);
        JLabel name = label(item.name, 17, DARK, Font.BOLD);
        JLabel cat = label(item.category, 12, MUTED, Font.PLAIN);
        JLabel price = label("₹" + money(item.price), 17, GREEN, Font.BOLD);
        JLabel stock = label(item.stock > 0 ? item.stock + " available" : "Sold out", 12,
                item.stock > 0 ? MUTED : Color.RED, Font.PLAIN);
        JPanel info = new JPanel();
        info.setOpaque(false);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.add(name); info.add(Box.createVerticalStrut(4)); info.add(cat);
        JPanel lower = new JPanel(new BorderLayout());
        lower.setOpaque(false);
        JPanel priceInfo = new JPanel();
        priceInfo.setOpaque(false);
        priceInfo.setLayout(new BoxLayout(priceInfo, BoxLayout.Y_AXIS));
        priceInfo.add(price); priceInfo.add(stock);
        JButton add = primaryButton("Add +");
        add.setEnabled(item.stock > 0);
        add.addActionListener(e -> {
            int count = cart.getOrDefault(item, 0);
            if (count >= item.stock) {
                JOptionPane.showMessageDialog(frame, "Only " + item.stock + " units are available.");
                return;
            }
            cart.put(item, count + 1);
            if (cartCountLabel != null) cartCountLabel.setText(cartText());
        });
        lower.add(priceInfo, BorderLayout.WEST);
        lower.add(add, BorderLayout.EAST);
        card.add(icon, BorderLayout.NORTH);
        card.add(info, BorderLayout.CENTER);
        card.add(lower, BorderLayout.SOUTH);
        return card;
    }

    private static void showCart() {
        JPanel page = page("Your Cart", "Review quantities before confirming your order.");
        JPanel body = new JPanel(new BorderLayout(16, 16));
        body.setOpaque(false);

        JPanel rows = new JPanel();
        rows.setOpaque(false);
        rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS));
        if (cart.isEmpty()) {
            JPanel empty = panel(new GridBagLayout());
            empty.add(label("Your cart is empty. Add something delicious!", 15, MUTED, Font.PLAIN));
            rows.add(empty);
        } else {
            for (MenuItem item : new ArrayList<>(cart.keySet())) rows.add(cartRow(item));
        }

        JScrollPane scroll = new JScrollPane(rows);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(BG);

        JPanel summary = panel(new BorderLayout(12, 12));
        summary.setBorder(new EmptyBorder(18, 20, 18, 20));
        JLabel total = label("Order total   ₹" + money(cartTotal()), 21, DARK, Font.BOLD);
        JLabel count = label(cartText(), 13, MUTED, Font.PLAIN);
        JPanel totalPanel = new JPanel();
        totalPanel.setOpaque(false);
        totalPanel.setLayout(new BoxLayout(totalPanel, BoxLayout.Y_AXIS));
        totalPanel.add(total); totalPanel.add(Box.createVerticalStrut(5)); totalPanel.add(count);

        JButton back = secondaryButton("← Continue shopping");
        back.addActionListener(e -> showStudentScreen());
        JButton confirm = primaryButton("Confirm order");
        confirm.setEnabled(!cart.isEmpty());
        confirm.addActionListener(e -> placeOrder());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.setOpaque(false);
        buttons.add(back); buttons.add(confirm);
        summary.add(totalPanel, BorderLayout.WEST);
        summary.add(buttons, BorderLayout.SOUTH);

        body.add(scroll, BorderLayout.CENTER);
        body.add(summary, BorderLayout.SOUTH);
        page.add(body, BorderLayout.CENTER);
        setPage(page);
    }

    private static JPanel cartRow(MenuItem item) {
        JPanel row = panel(new BorderLayout(12, 8));
        row.setBorder(new EmptyBorder(12, 15, 12, 15));
        int qty = cart.get(item);
        JLabel details = label("<html><b>" + item.name + "</b><br><font color='#6B7280'>₹" +
                money(item.price) + " each</font></html>", 14, DARK, Font.PLAIN);
        JLabel subtotal = label("₹" + money(item.price * qty), 15, GREEN, Font.BOLD);
        JButton minus = smallButton("−");
        JButton plus = smallButton("+");
        JButton remove = textButton("Remove");
        JLabel quantity = label(String.valueOf(qty), 15, DARK, Font.BOLD);
        minus.addActionListener(e -> changeQty(item, -1));
        plus.addActionListener(e -> changeQty(item, 1));
        remove.addActionListener(e -> { cart.remove(item); showCart(); });
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 7, 0));
        controls.setOpaque(false);
        controls.add(minus); controls.add(quantity); controls.add(plus); controls.add(remove);
        JPanel right = new JPanel(new BorderLayout());
        right.setOpaque(false);
        right.add(subtotal, BorderLayout.NORTH);
        right.add(controls, BorderLayout.SOUTH);
        row.add(details, BorderLayout.CENTER);
        row.add(right, BorderLayout.EAST);
        return row;
    }

    private static void changeQty(MenuItem item, int change) {
        int current = cart.getOrDefault(item, 0);
        int next = current + change;
        if (next <= 0) cart.remove(item);
        else if (next > item.stock) JOptionPane.showMessageDialog(frame, "Available stock: " + item.stock);
        else cart.put(item, next);
        showCart();
    }

    private static void placeOrder() {
        if (cart.isEmpty()) {
            JOptionPane.showMessageDialog(frame, "Your cart is empty.");
            return;
        }
        for (Map.Entry<MenuItem, Integer> e : cart.entrySet()) {
            if (e.getValue() > e.getKey().stock) {
                JOptionPane.showMessageDialog(frame, "Not enough stock for " + e.getKey().name);
                return;
            }
        }
        int confirm = JOptionPane.showConfirmDialog(frame,
                "Place this order for ₹" + money(cartTotal()) + "?\nYou can track its status in My orders.",
                "Confirm order", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        CanteenOrder order = new CanteenOrder(cart);
        for (Map.Entry<MenuItem, Integer> e : cart.entrySet()) e.getKey().stock -= e.getValue();
        orders.add(order);
        cart.clear();
        saveMenu();
        saveOrders();
        showOrderSuccess(order);
    }

    private static void showOrderSuccess(CanteenOrder order) {
        JPanel page = page("Order placed!", "Your order has been sent to the canteen.");
        JPanel card = panel(new GridBagLayout());
        card.setBorder(new EmptyBorder(35, 30, 35, 30));
        JPanel inside = new JPanel();
        inside.setOpaque(false);
        inside.setLayout(new BoxLayout(inside, BoxLayout.Y_AXIS));
        JLabel tick = label("✓", 46, GREEN, Font.BOLD); tick.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel token = label("Token #" + order.token, 28, DARK, Font.BOLD); token.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel amount = label("Total paid at counter: ₹" + money(order.total), 15, MUTED, Font.PLAIN); amount.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel status = label("STATUS: PLACED", 13, GREEN, Font.BOLD); status.setAlignmentX(Component.CENTER_ALIGNMENT);
        JButton ordersButton = primaryButton("Track my order");
        ordersButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        ordersButton.addActionListener(e -> showStudentOrders());
        inside.add(tick); inside.add(Box.createVerticalStrut(10)); inside.add(token);
        inside.add(Box.createVerticalStrut(8)); inside.add(amount); inside.add(Box.createVerticalStrut(8));
        inside.add(status); inside.add(Box.createVerticalStrut(22)); inside.add(ordersButton);
        card.add(inside);
        page.add(card, BorderLayout.CENTER);
        setPage(page);
    }

    private static void showStudentOrders() {
        JPanel page = page("My Orders", "Follow each order from placement to collection.");
        String[] columns = {"Token", "Items", "Total", "Status"};
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        for (CanteenOrder o : orders)
            model.addRow(new Object[]{"#" + o.token, o.itemSummary(), "₹" + money(o.total), o.status});
        JTable table = styledTable(model);
        page.add(new JScrollPane(table), BorderLayout.CENTER);
        JButton back = secondaryButton("← Back to menu");
        back.addActionListener(e -> showStudentScreen());
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.setOpaque(false); bottom.add(back);
        page.add(bottom, BorderLayout.SOUTH);
        setPage(page);
    }

    private static void showAdminScreen() {
        JPanel page = page("Admin Dashboard", "Manage incoming orders, update progress and maintain the menu.");
        JPanel stats = new JPanel(new GridLayout(1, 3, 12, 0));
        stats.setOpaque(false);
        stats.add(statCard("TOTAL ORDERS", String.valueOf(orders.size())));
        stats.add(statCard("PENDING", String.valueOf(countStatus("PLACED") + countStatus("PREPARING"))));
        stats.add(statCard("COLLECTED", String.valueOf(countStatus("COLLECTED"))));

        String[] columns = {"Token", "Items", "Total", "Status", "Placed at"};
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        for (CanteenOrder o : orders)
            model.addRow(new Object[]{"#" + o.token, o.itemSummary(), "₹" + money(o.total), o.status, o.createdAt});
        JTable table = styledTable(model);
        int selected = table.getSelectedRow();

        JComboBox<String> status = new JComboBox<>(new String[]{"PLACED", "PREPARING", "READY", "COLLECTED", "CANCELLED"});
        styleCombo(status);
        JButton update = primaryButton("Update status");
        update.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row < 0) { JOptionPane.showMessageDialog(frame, "Select an order first."); return; }
            CanteenOrder o = orders.get(row);
            String next = String.valueOf(status.getSelectedItem());
            if (!validTransition(o.status, next)) {
                JOptionPane.showMessageDialog(frame, "Invalid status change: " + o.status + " → " + next);
                return;
            }
            if (next.equals("CANCELLED") && !o.status.equals("CANCELLED")) {
                for (Map.Entry<MenuItem, Integer> it : o.items.entrySet()) it.getKey().stock += it.getValue();
                saveMenu();
            }
            o.status = next;
            saveOrders();
            showAdminScreen();
        });
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && table.getSelectedRow() >= 0)
                status.setSelectedItem(orders.get(table.getSelectedRow()).status);
        });

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        controls.setOpaque(false);
        JButton menuButton = secondaryButton("Menu & stock");
        menuButton.addActionListener(e -> showStock());
        JButton addButton = secondaryButton("Add menu item");
        addButton.addActionListener(e -> addMenuItem());
        JButton logout = textButton("Logout");
        logout.addActionListener(e -> showLogin());
        controls.add(status); controls.add(update); controls.add(menuButton); controls.add(addButton); controls.add(logout);

        JPanel center = new JPanel(new BorderLayout(10, 12));
        center.setOpaque(false);
        center.add(stats, BorderLayout.NORTH);
        center.add(new JScrollPane(table), BorderLayout.CENTER);
        page.add(center, BorderLayout.CENTER);
        page.add(controls, BorderLayout.SOUTH);
        setPage(page);
    }

    private static boolean validTransition(String old, String next) {
        if (old.equals(next)) return true;
        if (old.equals("PLACED")) return next.equals("PREPARING") || next.equals("CANCELLED");
        if (old.equals("PREPARING")) return next.equals("READY") || next.equals("CANCELLED");
        if (old.equals("READY")) return next.equals("COLLECTED") || next.equals("CANCELLED");
        return false;
    }

    private static int countStatus(String s) {
        int n = 0; for (CanteenOrder o : orders) if (o.status.equals(s)) n++; return n;
    }

    private static void showStock() {
        String[] columns = {"Item", "Category", "Price", "Stock"};
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        for (MenuItem m : menu) model.addRow(new Object[]{m.name, m.category, "₹" + money(m.price), m.stock});
        JTable table = styledTable(model);
        JPanel content = new JPanel(new BorderLayout(10, 10));
        content.add(new JScrollPane(table), BorderLayout.CENTER);
        JButton close = secondaryButton("Close");
        close.addActionListener(e -> showAdminScreen());
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT)); bottom.add(close);
        content.add(bottom, BorderLayout.SOUTH);
        JOptionPane.showMessageDialog(frame, content, "Menu & Stock", JOptionPane.PLAIN_MESSAGE);
    }

    private static void addMenuItem() {
        JTextField name = new JTextField(), category = new JTextField(), price = new JTextField(), stock = new JTextField();
        styleField(name); styleField(category); styleField(price); styleField(stock);
        JPanel form = new JPanel(new GridLayout(0, 1, 5, 5));
        form.add(new JLabel("Item name")); form.add(name);
        form.add(new JLabel("Category")); form.add(category);
        form.add(new JLabel("Price (₹)")); form.add(price);
        form.add(new JLabel("Available quantity")); form.add(stock);
        int result = JOptionPane.showConfirmDialog(frame, form, "Add menu item", JOptionPane.OK_CANCEL_OPTION);
        if (result != JOptionPane.OK_OPTION) return;
        try {
            String n = name.getText().trim(), c = category.getText().trim();
            double p = Double.parseDouble(price.getText().trim());
            int s = Integer.parseInt(stock.getText().trim());
            if (n.isEmpty() || c.isEmpty() || p <= 0 || s < 0) throw new IllegalArgumentException();
            menu.add(new MenuItem(n, c, p, s));
            saveMenu();
            JOptionPane.showMessageDialog(frame, "Menu item added successfully.");
            showAdminScreen();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(frame, "Enter a name, category, positive price and stock of 0 or more.",
                    "Invalid details", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static void saveOrders() {
        try {
            Files.createDirectories(Paths.get(DATA_DIR));
            try (PrintWriter w = new PrintWriter(new FileWriter(ORDER_FILE))) {
                for (CanteenOrder o : orders) {
                    // Store each line item as name~category~price~quantity; fields are escaped simply.
                    StringBuilder items = new StringBuilder();
                    for (Map.Entry<MenuItem, Integer> e : o.items.entrySet()) {
                        if (items.length() > 0) items.append(";");
                        MenuItem m = e.getKey();
                        items.append(enc(m.name)).append("~").append(enc(m.category)).append("~")
                                .append(m.price).append("~").append(e.getValue());
                    }
                    w.println(o.token + "|" + o.status + "|" + o.total + "|" + enc(o.customer) + "|" +
                            enc(o.createdAt) + "|" + items);
                }
            }
        } catch (IOException ex) { showError("Could not save orders: " + ex.getMessage()); }
    }

    private static void loadOrders() {
        File f = new File(ORDER_FILE);
        if (!f.exists()) return;
        try (BufferedReader r = new BufferedReader(new FileReader(f))) {
            String line;
            while ((line = r.readLine()) != null) {
                String[] p = line.split("\\|", 6);
                if (p.length < 4) continue;
                try {
                    CanteenOrder o = new CanteenOrder(new LinkedHashMap<>());
                    o.token = Integer.parseInt(p[0]);
                    o.status = p[1];
                    o.total = Double.parseDouble(p[2]);
                    o.customer = dec(p[3]);
                    if (p.length > 4) o.createdAt = dec(p[4]);
                    if (p.length > 5 && !p[5].isEmpty()) {
                        for (String part : p[5].split(";")) {
                            String[] it = part.split("~", 4);
                            if (it.length != 4) continue;
                            MenuItem m = findOrCreate(dec(it[0]), dec(it[1]), Double.parseDouble(it[2]));
                            o.items.put(m, Integer.parseInt(it[3]));
                        }
                    }
                    orders.add(o);
                    nextToken = Math.max(nextToken, o.token);
                } catch (Exception ignored) { }
            }
        } catch (IOException ex) { System.err.println("Could not read orders: " + ex.getMessage()); }
    }

    private static MenuItem findOrCreate(String name, String category, double price) {
        for (MenuItem m : menu) if (m.name.equals(name) && m.category.equals(category)) return m;
        return new MenuItem(name, category, price, 0);
    }

    private static String enc(String s) { return Base64.getEncoder().encodeToString(s.getBytes(StandardCharsets.UTF_8)); }
    private static String dec(String s) { return new String(Base64.getDecoder().decode(s), StandardCharsets.UTF_8); }

    private static JPanel page(String title, String subtitle) {
        JPanel p = new JPanel(new BorderLayout(18, 18));
        p.setBorder(new EmptyBorder(24, 28, 24, 28));
        p.setBackground(BG);
        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.add(label(title, 25, DARK, Font.BOLD));
        header.add(Box.createVerticalStrut(5));
        header.add(label(subtitle, 13, MUTED, Font.PLAIN));
        p.add(header, BorderLayout.NORTH);
        return p;
    }

    private static void setPage(JPanel p) {
        frame.setContentPane(p);
        frame.revalidate();
        frame.repaint();
    }

    private static JPanel panel(LayoutManager layout) {
        JPanel p = new JPanel(layout);
        p.setBackground(CARD);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE), new EmptyBorder(12, 12, 12, 12)));
        return p;
    }

    private static JLabel label(String text, int size, Color color, int style) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Segoe UI", style, size));
        l.setForeground(color);
        return l;
    }

    private static JButton primaryButton(String text) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", Font.BOLD, 13));
        b.setForeground(Color.WHITE);
        b.setBackground(GREEN);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(new EmptyBorder(10, 17, 10, 17));
        return b;
    }

    private static JButton secondaryButton(String text) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", Font.BOLD, 13));
        b.setForeground(DARK);
        b.setBackground(Color.WHITE);
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE),
                new EmptyBorder(9, 14, 9, 14)));
        return b;
    }

    private static JButton textButton(String text) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        b.setForeground(MUTED);
        b.setFocusPainted(false);
        b.setContentAreaFilled(false);
        b.setBorder(new EmptyBorder(8, 10, 8, 10));
        return b;
    }

    private static JButton smallButton(String text) {
        JButton b = secondaryButton(text);
        b.setPreferredSize(new Dimension(34, 30));
        return b;
    }

    private static void styleField(JTextField f) {
        f.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        f.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE),
                new EmptyBorder(9, 10, 9, 10)));
    }

    private static void styleCombo(JComboBox<String> c) {
        c.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        c.setBackground(Color.WHITE);
    }

    private static JTable styledTable(DefaultTableModel model) {
        JTable t = new JTable(model);
        t.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        t.setRowHeight(34);
        t.setGridColor(LINE);
        t.setSelectionBackground(new Color(220, 240, 231));
        t.setSelectionForeground(DARK);
        t.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 13));
        t.getTableHeader().setBackground(new Color(240, 243, 246));
        t.setFillsViewportHeight(true);
        return t;
    }

    private static JPanel statCard(String title, String value) {
        JPanel p = panel(new GridLayout(0, 1, 0, 5));
        p.add(label(title, 11, MUTED, Font.BOLD));
        p.add(label(value, 25, DARK, Font.BOLD));
        return p;
    }

    private static String categoryIcon(String category) {
        if (category.toLowerCase().contains("drink")) return "☕";
        if (category.toLowerCase().contains("south")) return "🥘";
        return "🍽";
    }

    private static String money(double value) { return String.format(Locale.US, "%.2f", value); }
    private static double cartTotal() {
        double total = 0;
        for (Map.Entry<MenuItem, Integer> e : cart.entrySet()) total += e.getKey().price * e.getValue();
        return total;
    }
    private static String cartText() {
        int count = 0; for (int q : cart.values()) count += q;
        return "Cart  •  " + count + " item(s)  •  ₹" + money(cartTotal());
    }
    private static void showError(String message) {
        if (frame != null) JOptionPane.showMessageDialog(frame, message, "Error", JOptionPane.ERROR_MESSAGE);
        else System.err.println(message);
    }
}
