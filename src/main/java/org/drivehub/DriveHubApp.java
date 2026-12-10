package org.drivehub;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;
import lombok.extern.slf4j.Slf4j;
import org.drivehub.billing.RentalManager;
import org.drivehub.repository.RentalRepository;
import org.drivehub.service.impl.EmailNotification;
import org.drivehub.ui.MainController;
import org.drivehub.util.RentalDataGenerator;

import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;


@Slf4j
public class DriveHubApp extends Application {
    static {
        System.setOut(new PrintStream(new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8));
    }

    private static final String JDBC_URL = "jdbc:h2:./data/drivehub_db";
    private static final String DB_USER = "sa";
    private static final String DB_PASSWORD = "";

    private static final int SEED_CLIENTS = 30;

    private RentalManager manager;
    private RuntimeException startupError;

    @Override
    public void init() {
        try {
            RentalRepository repository = new RentalRepository(JDBC_URL, DB_USER, DB_PASSWORD);
            repository.initDatabase();
            manager = new RentalManager(new EmailNotification(), repository);
            if (manager.getRentalCount() == 0) {
                RentalDataGenerator.generate(manager, SEED_CLIENTS);
                log.info("Первый запуск: в БД сгенерировано клиентов: {}", manager.getRentalCount());
            }
        } catch (RuntimeException e) {
            startupError = e;
        }
    }

    @Override
    public void start(Stage primaryStage) throws Exception {
        if (startupError != null) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Ошибка запуска");
            alert.setHeaderText("Не удалось подключиться к базе данных");
            alert.setContentText(startupError.getMessage());
            alert.showAndWait();
            Platform.exit();
            return;
        }

        FXMLLoader loader = new FXMLLoader(getClass().getResource("/view/main_view.fxml"));
        Parent root = loader.load();

        MainController controller = loader.getController();
        controller.setManager(manager);

        primaryStage.setTitle("DriveHub — Управление прокатом автомобилей");
        primaryStage.setScene(new Scene(root));
        primaryStage.setMinWidth(1000);
        primaryStage.setMinHeight(600);
        primaryStage.show();
    }

    @Override
    public void stop() {
        log.info("Приложение закрыто. Данные сохранены в файловой БД ./data/drivehub_db");
    }

    public static void main(String[] args) {
        launch(args);
    }
}
