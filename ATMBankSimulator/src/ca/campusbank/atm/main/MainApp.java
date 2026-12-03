/**
 * @author rain
 * @date 12/3/2026
 */
package ca.campusbank.atm.main;

import ca.campusbank.atm.controller.DashboardController;
import ca.campusbank.atm.controller.LoginController;
import ca.campusbank.atm.model.Account;
import ca.campusbank.atm.service.AtmService;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class MainApp extends Application {
    private Stage primaryStage;
    private final AtmService atmService = new AtmService();

    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;
        this.primaryStage.setTitle("Campus Bank — ATM Simulator");
        showLoginView();
        this.primaryStage.show();
    }

    public void showLoginView() {
        LoginController loginController = new LoginController(atmService, this::showDashboardView);
        Scene scene = new Scene(loginController.createView(), 420, 300);
        primaryStage.setScene(scene);
    }

    public void showDashboardView(Account loggedInAccount) {
        DashboardController dashboardController =
                new DashboardController(atmService, loggedInAccount, this::showLoginView);
        Scene scene = new Scene(dashboardController.createView(), 760, 540);
        primaryStage.setScene(scene);
    }

    public static void main(String[] args) {
        launch(args);
    }
}