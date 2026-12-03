/**
 * @author rain
 * @date 12/3/2026
 */
package ca.campusbank.atm.controller;

import ca.campusbank.atm.model.Account;
import ca.campusbank.atm.service.AtmService;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

public class LoginController {
    private final AtmService atmService;
    private final Consumer<Account> onLoginSuccess;

    private TextField accountNumberField;
    private PasswordField pinField;
    private Button loginButton;
    private ProgressIndicator spinner;
    private Label statusLabel;

    public LoginController(AtmService atmService, Consumer<Account> onLoginSuccess) {
        this.atmService = atmService;
        this.onLoginSuccess = onLoginSuccess;
    }

    public Parent createView() {
        Label title = new Label("Campus Bank ATM");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");

        accountNumberField = new TextField();
        accountNumberField.setPromptText("Account number");

        pinField = new PasswordField();
        pinField.setPromptText("PIN");

        loginButton = new Button("Login");
        loginButton.setDefaultButton(true);

        spinner = new ProgressIndicator();
        spinner.setPrefSize(20, 20);
        spinner.setVisible(false);

        statusLabel = new Label();
        statusLabel.setWrapText(true);

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        form.setAlignment(Pos.CENTER);
        form.add(new Label("Account #:"), 0, 0);
        form.add(accountNumberField, 1, 0);
        form.add(new Label("PIN:"), 0, 1);
        form.add(pinField, 1, 1);

        HBox actionRow = new HBox(10, loginButton, spinner);
        actionRow.setAlignment(Pos.CENTER);

        VBox root = new VBox(14, title, form, actionRow, statusLabel);
        root.setPadding(new Insets(24));
        root.setAlignment(Pos.CENTER);

        loginButton.setOnAction(e -> handleLogin());
        return root;
    }

    private void handleLogin() {
        String accNum = accountNumberField.getText();
        String pin = pinField.getText();

        if (accNum == null || accNum.isBlank() || pin == null || pin.isBlank()) {
            statusLabel.setStyle("-fx-text-fill: #b00020;");
            statusLabel.setText("Please enter both an account number and PIN.");
            return;
        }

        loginButton.setDisable(true);
        spinner.setVisible(true);
        statusLabel.setStyle("-fx-text-fill: #333333;");
        statusLabel.setText("Status: Processing...");

        Task<Account> task = new Task<>() {
            @Override
            protected Account call() throws Exception {
                return atmService.authenticate(accNum, pin);
            }
        };

        task.setOnSucceeded(e -> {
            loginButton.setDisable(false);
            spinner.setVisible(false);
            pinField.clear();
            statusLabel.setText("Status: Successful");
            onLoginSuccess.accept(task.getValue());
        });

        task.setOnFailed(e -> {
            loginButton.setDisable(false);
            spinner.setVisible(false);
            pinField.clear();
            Throwable ex = task.getException();
            String msg = (ex != null && ex.getMessage() != null)
                    ? ex.getMessage()
                    : "Unable to verify credentials.";
            statusLabel.setStyle("-fx-text-fill: #b00020;");
            statusLabel.setText("Status: Failed — " + msg);
        });

        Thread worker = new Thread(task, "atm-login-thread");
        worker.setDaemon(true);
        worker.start();
    }
}