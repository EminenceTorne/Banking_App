import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionListener;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class OnlineBankingApp extends JFrame {

    // ----- Simple in-memory "account" -----
    static class Account {
        private BigDecimal balance = BigDecimal.ZERO;

        public BigDecimal getBalance() {
            return balance;
        }

        public void deposit(BigDecimal amount) {
            balance = balance.add(amount);
        }

        public boolean withdraw(BigDecimal amount) {
            if (balance.compareTo(amount) >= 0) {
                balance = balance.subtract(amount);
                return true;
            }
            return false;
        }
    }

    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);

    // Login components
    private JTextField txtUser;
    private JPasswordField txtPass;
    private JLabel lblLoginStatus;

    // App components
    private JLabel lblBalance;
    private JTextField txtDeposit;
    private JTextField txtWithdraw;
    private JTextField txtTransferAmount;
    private JTextField txtTransferTo;

    private DefaultTableModel historyModel;
    private JTable historyTable;

    private final Account account = new Account();
    private final NumberFormat money = NumberFormat.getCurrencyInstance(new Locale("en", "PH"));
    private final DateTimeFormatter stamp = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public OnlineBankingApp() {
        super("Simple Online Banking (Swing)");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(900, 600);
        setLocationRelativeTo(null);

        root.add(buildLoginPanel(), "login");
        root.add(buildAppPanel(), "app");

        setContentPane(root);
        cards.show(root, "login");
    }

    // ----------------- Panels -----------------
    private JPanel buildLoginPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        JPanel card = new JPanel();
        card.setLayout(new GridBagLayout());
        card.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(8, 8, 8, 8);
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.gridx = 0; gc.gridy = 0;

        JLabel title = new JLabel("Welcome — Demo Banking");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        card.add(title, gc);

        gc.gridy++;
        card.add(new JLabel("Username"), gc);

        gc.gridy++;
        txtUser = new JTextField(18);
        txtUser.setText("user");
        card.add(txtUser, gc);

        gc.gridy++;
        card.add(new JLabel("Password"), gc);

        gc.gridy++;
        txtPass = new JPasswordField(18);
        txtPass.setText("1234");
        card.add(txtPass, gc);

        gc.gridy++;
        JButton btnLogin = new JButton("Login");
        btnLogin.addActionListener(e -> tryLogin());
        card.add(btnLogin, gc);

        gc.gridy++;
        lblLoginStatus = new JLabel("Use demo: user / 1234");
        lblLoginStatus.setForeground(Color.DARK_GRAY);
        card.add(lblLoginStatus, gc);

        p.add(card);
        return p;
    }

    private JPanel buildAppPanel() {
        JPanel container = new JPanel(new BorderLayout(12, 12));
        container.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        // Top bar
        JPanel top = new JPanel(new BorderLayout());
        JLabel title = new JLabel("Dashboard");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 18f));
        top.add(title, BorderLayout.WEST);

        JButton btnLogout = new JButton("Logout");
        btnLogout.addActionListener(e -> {
            clearInputs();
            cards.show(root, "login");
        });
        top.add(btnLogout, BorderLayout.EAST);
        container.add(top, BorderLayout.NORTH);

        // Center: left controls + right history
        JPanel center = new JPanel(new GridLayout(1, 2, 12, 12));

        // Left controls
        JPanel left = new JPanel();
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        // Balance card
        JPanel balCard = new JPanel(new BorderLayout());
        balCard.setBorder(BorderFactory.createTitledBorder("Balance"));
        lblBalance = new JLabel(money.format(account.getBalance()));
        lblBalance.setFont(lblBalance.getFont().deriveFont(Font.BOLD, 24f));
        lblBalance.setHorizontalAlignment(SwingConstants.CENTER);
        balCard.add(lblBalance, BorderLayout.CENTER);
        left.add(balCard);
        left.add(Box.createVerticalStrut(10));

        // Deposit card
        left.add(buildActionCard(
                "Deposit",
                txtDeposit = new JTextField(),
                "Deposit",
                evt -> handleDeposit()
        ));
        left.add(Box.createVerticalStrut(10));

        // Withdraw card
        left.add(buildActionCard(
                "Withdraw",
                txtWithdraw = new JTextField(),
                "Withdraw",
                evt -> handleWithdraw()
        ));
        left.add(Box.createVerticalStrut(10));

        // Transfer card
        JPanel transfer = new JPanel(new GridBagLayout());
        transfer.setBorder(BorderFactory.createTitledBorder("Transfer"));
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(6, 6, 6, 6);
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.gridx = 0; gc.gridy = 0;
        transfer.add(new JLabel("Amount"), gc);
        gc.gridx = 1;
        txtTransferAmount = new JTextField();
        transfer.add(txtTransferAmount, gc);

        gc.gridx = 0; gc.gridy++;
        transfer.add(new JLabel("To Account #"), gc);
        gc.gridx = 1;
        txtTransferTo = new JTextField();
        transfer.add(txtTransferTo, gc);

        gc.gridx = 0; gc.gridy++; gc.gridwidth = 2;
        JButton btnTransfer = new JButton("Send");
        btnTransfer.addActionListener(e -> handleTransfer());
        transfer.add(btnTransfer, gc);
        left.add(Box.createVerticalStrut(10));
        left.add(transfer);

        // Right: history table
        JPanel right = new JPanel(new BorderLayout());
        right.setBorder(BorderFactory.createTitledBorder("Transaction History"));

        historyModel = new DefaultTableModel(
                new Object[]{"Date/Time", "Type", "Amount", "Details", "Balance After"},
                0
        ) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        historyTable = new JTable(historyModel);
        historyTable.setFillsViewportHeight(true);
        right.add(new JScrollPane(historyTable), BorderLayout.CENTER);

        JPanel histBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton btnClear = new JButton("Clear History");
        btnClear.addActionListener(e -> historyModel.setRowCount(0));
        histBtns.add(btnClear);
        right.add(histBtns, BorderLayout.SOUTH);

        center.add(left);
        center.add(right);

        container.add(center, BorderLayout.CENTER);
        return container;
    }

    private JPanel buildActionCard(String title, JTextField amountField, String buttonText, ActionListener onClick) {
        JPanel card = new JPanel(new GridBagLayout());
        card.setBorder(BorderFactory.createTitledBorder(title));
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(6, 6, 6, 6);
        gc.fill = GridBagConstraints.HORIZONTAL;

        gc.gridx = 0; gc.gridy = 0;
        card.add(new JLabel("Amount"), gc);
        gc.gridx = 1;
        amountField.setColumns(12);
        card.add(amountField, gc);

        gc.gridx = 0; gc.gridy = 1; gc.gridwidth = 2;
        JButton btn = new JButton(buttonText);
        btn.addActionListener(onClick);
        card.add(btn, gc);

        return card;
    }

    // ----------------- Actions -----------------
    private void tryLogin() {
        String u = txtUser.getText().trim();
        String p = new String(txtPass.getPassword());

        // Demo credentials
        if ("user".equalsIgnoreCase(u) && "1234".equals(p)) {
            lblLoginStatus.setText("Login successful.");
            lblLoginStatus.setForeground(new Color(0, 128, 0));
            cards.show(root, "app");
        } else {
            lblLoginStatus.setText("Invalid credentials. Try user / 1234");
            lblLoginStatus.setForeground(new Color(180, 0, 0));
        }
    }

    private void handleDeposit() {
        BigDecimal amt = parseAmount(txtDeposit.getText());
        if (amt == null) return;
        if (amt.compareTo(BigDecimal.ZERO) <= 0) {
            toast("Enter an amount greater than 0.");
            return;
        }
        account.deposit(amt);
        updateBalance();
        addHistory("DEPOSIT", amt, "", account.getBalance());
        txtDeposit.setText("");
        toast("Deposit successful.");
    }

    private void handleWithdraw() {
        BigDecimal amt = parseAmount(txtWithdraw.getText());
        if (amt == null) return;
        if (amt.compareTo(BigDecimal.ZERO) <= 0) {
            toast("Enter an amount greater than 0.");
            return;
        }
        if (!account.withdraw(amt)) {
            toast("Insufficient funds.");
            return;
        }
        updateBalance();
        addHistory("WITHDRAW", amt, "", account.getBalance());
        txtWithdraw.setText("");
        toast("Withdrawal successful.");
    }

    private void handleTransfer() {
        BigDecimal amt = parseAmount(txtTransferAmount.getText());
        if (amt == null) return;
        if (amt.compareTo(BigDecimal.ZERO) <= 0) {
            toast("Enter an amount greater than 0.");
            return;
        }
        String to = txtTransferTo.getText().trim();
        if (to.isEmpty()) {
            toast("Please enter a destination account number.");
            return;
        }
        if (!account.withdraw(amt)) {
            toast("Insufficient funds for transfer.");
            return;
        }
        updateBalance();
        addHistory("TRANSFER", amt, "To: " + to, account.getBalance());
        txtTransferAmount.setText("");
        txtTransferTo.setText("");
        toast("Transfer sent.");
    }

    // ----------------- Helpers -----------------
    private void updateBalance() {
        lblBalance.setText(money.format(account.getBalance()));
    }

    private void addHistory(String type, BigDecimal amount, String details, BigDecimal balanceAfter) {
        historyModel.addRow(new Object[]{
                LocalDateTime.now().format(stamp),
                type,
                money.format(amount),
                details,
                money.format(balanceAfter)
        });
        // scroll to bottom
        SwingUtilities.invokeLater(() -> {
            int last = historyModel.getRowCount() - 1;
            if (last >= 0) {
                historyTable.scrollRectToVisible(historyTable.getCellRect(last, 0, true));
            }
        });
    }

    private void clearInputs() {
        txtUser.setText("user");
        txtPass.setText("1234");
        lblLoginStatus.setText("Use demo: user / 1234");
        historyModel.setRowCount(0);
        account.balance = BigDecimal.ZERO;
        updateBalance();
        if (txtDeposit != null) txtDeposit.setText("");
        if (txtWithdraw != null) txtWithdraw.setText("");
        if (txtTransferAmount != null) txtTransferAmount.setText("");
        if (txtTransferTo != null) txtTransferTo.setText("");
    }

    private BigDecimal parseAmount(String raw) {
        try {
            String cleaned = raw.replace(",", "").trim();
            if (cleaned.isEmpty()) {
                toast("Please enter an amount.");
                return null;
            }
            // Use string constructor to avoid floating point issues
            return new BigDecimal(cleaned);
        } catch (Exception ex) {
            toast("Invalid amount. Example: 1500.00");
            return null;
        }
    }

    private void toast(String message) {
        JOptionPane.showMessageDialog(this, message);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new OnlineBankingApp().setVisible(true));
    }
}
