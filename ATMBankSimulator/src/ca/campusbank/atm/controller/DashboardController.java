/**
 * @author rain
 * @date 12/3/2026
 */
package ca.campusbank.atm.controller;

import ca.campusbank.atm.model.Account;
import ca.campusbank.atm.model.BankTransaction;
import ca.campusbank.atm.service.AtmService;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

public class DashboardController {
    private static final DateTimeFormatter TIME_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final AtmService atmService;
    private final Account account;
    private final Runnable onLogout;

    private Label balanceLabel;
    private Label statusLabel;
    private ProgressIndicator spinner;
    private TextField amountField;
    private Button depositButton;
    private Button withdrawButton;
    private Button refreshBalanceButton;
    private Button reloadHistoryButton;
    private Button logoutButton;
    private TableView<BankTransaction> historyTable;

    public DashboardController(AtmService atmService, Account account, Runnable onLogout) {
        this.atmService = atmService;
        this.account = account;
        this.onLogout = onLogout;
    }

    public Parent createView() {
        Label header = new Label("Customer: " + account.getCustomerName() +
                "   |   Account: " + account.getMaskedAccountNumber());
        header.setStyle("-fx-font-size: 15px; -fx-font-weight: bold;");

        balanceLabel = new Label("Balance: $" + account.getBalance().setScale(2));
        balanceLabel.setStyle("-fx-font-size: 16px;");

        spinner = new ProgressIndicator();
        spinner.setPrefSize(20, 20);
        spinner.setVisible(false);

        statusLabel = new Label("Status: Ready");

        amountField = new TextField();
        amountField.setPromptText("Amount (e.g., 50.00)");
        amountField.setPrefWidth(160);

        depositButton = new Button("Deposit");
        withdrawButton = new Button("Withdraw");
        refreshBalanceButton = new Button("Refresh Balance");
        reloadHistoryButton = new Button("Transaction History");
        logoutButton = new Button("Logout");

        HBox topBar = new HBox(15, header, new Region(), logoutButton);
        HBox.setHgrow(topBar.getChildren().get(1), Priority.ALWAYS);
        topBar.setAlignment(Pos.CENTER_LEFT);

        HBox balanceRow = new HBox(15, balanceLabel, refreshBalanceButton, reloadHistoryButton, spinner);
        balanceRow.setAlignment(Pos.CENTER_LEFT);

        HBox actionRow = new HBox(10, new Label("Amount ($):"), amountField, depositButton, withdrawButton);
        actionRow.setAlignment(Pos.CENTER_LEFT);

        historyTable = buildHistoryTable();
        VBox.setVgrow(historyTable, Priority.ALWAYS);

        VBox root = new VBox(12, topBar, balanceRow, actionRow, statusLabel, historyTable);
        root.setPadding(new Insets(18));

        depositButton.setOnAction(e -> runDeposit());
        withdrawButton.setOnAction(e -> runWithdrawal());
        refreshBalanceButton.setOnAction(e -> refreshBalance());
        reloadHistoryButton.setOnAction(e -> loadHistory());
        logoutButton.setOnAction(e -> onLogout.run());

        refreshBalance();
        loadHistory();
        return root;
    }

    private TableView<BankTransaction> buildHistoryTable() {
        TableView<BankTransaction> table = new TableView<>();

        TableColumn<BankTransaction, Long> idCol = new TableColumn<>("Txn ID");
        idCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getTransactionId()));

        TableColumn<BankTransaction, String> timeCol = new TableColumn<>("Date / Time");
        timeCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getTransactionTime() != null
                        ? c.getValue().getTransactionTime().format(TIME_FMT)
                        : ""
        ));

        TableColumn<BankTransaction, String> typeCol = new TableColumn<>("Type");
        typeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTransactionType()));

        TableColumn<BankTransaction, BigDecimal> amtCol = new TableColumn<>("Amount");
        amtCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getAmount()));

        TableColumn<BankTransaction, BigDecimal> balCol = new TableColumn<>("Resulting Balance");
        balCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getBalanceAfter()));

        table.getColumns().addAll(idCol, timeCol, typeCol, amtCol, balCol);
        return table;
    }

    private void runDeposit() {
        BigDecimal validated;
        try {
            validated = atmService.parseAndValidateAmount(amountField.getText());
        } catch (IllegalArgumentException ex) {
            setStatus("Status: Failed — " + ex.getMessage(), true);
            return;
        }
        String raw = validated.toPlainString();

        runBackground(() -> atmService.deposit(account.getAccountId(), raw), res -> {
            balanceLabel.setText("Balance: $" + res.newBalance());
            amountField.clear();
            setStatus("Status: Successful — " + res.message(), false);
            loadHistory();
        });
    }

    private void runWithdrawal() {
        BigDecimal validated;
        try {
            validated = atmService.parseAndValidateAmount(amountField.getText());
        } catch (IllegalArgumentException ex) {
            setStatus("Status: Failed — " + ex.getMessage(), true);
            return;
        }
        String raw = validated.toPlainString();

        runBackground(() -> atmService.withdraw(account.getAccountId(), raw), res -> {
            balanceLabel.setText("Balance: $" + res.newBalance());
            amountField.clear();
            setStatus("Status: Successful — " + res.message(), false);
            loadHistory();
        });
    }

    private void refreshBalance() {
        runBackground(() -> atmService.getBalance(account.getAccountId()), bal -> {
            balanceLabel.setText("Balance: $" + bal.setScale(2));
            setStatus("Status: Successful — Balance refreshed.", false);
        });
    }

    private void loadHistory() {
        runBackground(() -> atmService.getTransactionHistory(account.getAccountId()), rows -> {
            historyTable.setItems(FXCollections.observableArrayList(rows));
            setStatus("Status: Successful — History loaded (" + rows.size() + " records).", false);
        });
    }

    private <T> void runBackground(Callable<T> work, Consumer<T> onSuccess) {
        setControlsBusy(true);
        setStatus("Status: Processing...", false);

        Task<T> task = new Task<>() {
            @Override
            protected T call() throws Exception {
                return work.call();
            }
        };

        task.setOnSucceeded(e -> {
            setControlsBusy(false);
            onSuccess.accept(task.getValue());
        });

        task.setOnFailed(e -> {
            setControlsBusy(false);
            Throwable ex = task.getException();
            String msg = (ex != null && ex.getMessage() != null)
                    ? ex.getMessage()
                    : "Database operation failed.";
            setStatus("Status: Failed — " + msg, true);
        });

        Thread t = new Thread(task, "atm-db-worker");
        t.setDaemon(true);
        t.start();
    }

    private void setControlsBusy(boolean busy) {
        spinner.setVisible(busy);
        depositButton.setDisable(busy);
        withdrawButton.setDisable(busy);
        refreshBalanceButton.setDisable(busy);
        reloadHistoryButton.setDisable(busy);
    }

    private void setStatus(String text, boolean isError) {
        statusLabel.setStyle(isError ? "-fx-text-fill: #b00020;" : "-fx-text-fill: #1b5e20;");
        statusLabel.setText(text);
    }
}