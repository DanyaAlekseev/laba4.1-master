package org.drivehub.ui;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import org.drivehub.billing.RentalManager;
import org.drivehub.exception.DataAccessException;
import org.drivehub.exception.DuplicateRentalException;
import org.drivehub.exception.InsufficientFundsException;
import org.drivehub.exception.InvalidCarException;
import org.drivehub.exception.InvalidEmailException;
import org.drivehub.exception.InvalidPhoneException;
import org.drivehub.exception.RentalNotFoundException;
import org.drivehub.model.Car;
import org.drivehub.model.CorporateCar;
import org.drivehub.model.Insurance;
import org.drivehub.model.PersonalCar;
import org.drivehub.util.CarCatalog;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class MainController {
    private static final String TYPE_PERSONAL = "PERSONAL";
    private static final String TYPE_CORPORATE = "CORPORATE";
    private static final int DEFAULT_DAYS = 7;
    private static final String DASH = "—";

    private static final double VIP_THRESHOLD = 500_000;
    private static final String VIP_MARK = "★ ";

    private static final String KASKO_NAME = "КАСКО";
    private static final double KASKO_PRICE = 1000;
    private static final String OSAGO_NAME = "ОСАГО";
    private static final double OSAGO_PRICE = 300;
    private static final String GLASS_NAME = "Страховка стекол";
    private static final double GLASS_PRICE = 150;
    private static final String TIRES_NAME = "Страховка шин";
    private static final double TIRES_PRICE = 200;

    @FXML private TextField daysField;
    @FXML private TextField payEmailField;

    @FXML private TableView<Car> rentalsTable;
    @FXML private TableColumn<Car, Car> indexCol;
    @FXML private TableColumn<Car, String> emailCol;
    @FXML private TableColumn<Car, String> phoneCol;
    @FXML private TableColumn<Car, String> ownerCol;
    @FXML private TableColumn<Car, String> typeCol;
    @FXML private TableColumn<Car, String> modelCol;
    @FXML private TableColumn<Car, String> tariffCol;
    @FXML private TableColumn<Car, Double> priceCol;
    @FXML private TableColumn<Car, Double> balanceCol;
    @FXML private TableColumn<Car, String> insurancesCol;
    @FXML private TableColumn<Car, String> statusCol;

    @FXML private TextField emailField;
    @FXML private TextField phoneField;
    @FXML private TextField ownerField;
    @FXML private ComboBox<String> typeCombo;
    @FXML private ComboBox<String> tariffCombo;
    @FXML private ComboBox<String> modelCombo;
    @FXML private TextField priceField;
    @FXML private TextField carsCountField;
    @FXML private TextField balanceField;
    @FXML private CheckBox cbKasko;
    @FXML private CheckBox cbOsago;
    @FXML private CheckBox cbGlass;
    @FXML private CheckBox cbTires;

    @FXML private Label totalClientsLabel;
    @FXML private Label totalRevenueLabel;
    @FXML private Label paidLabel;
    @FXML private Label vipLabel;

    private RentalManager manager;

    private int currentDays = DEFAULT_DAYS;

    private Set<String> vipEmails = Set.of();

    private final ObservableList<Car> tableData = FXCollections.observableArrayList();

    public void setManager(RentalManager manager) {
        this.manager = manager;
        refreshData();
    }

    @FXML
    public void initialize() {
        setupForm();
        setupTable();
        rentalsTable.setItems(tableData);
    }


    private void setupForm() {
        typeCombo.setItems(FXCollections.observableArrayList(TYPE_PERSONAL, TYPE_CORPORATE));
        typeCombo.setValue(TYPE_PERSONAL);
        tariffCombo.setItems(FXCollections.observableArrayList("ECONOMY", "COMFORT", "BUSINESS", "PREMIER"));
        tariffCombo.setValue("ECONOMY");
        updateModelSuggestions("ECONOMY");
        tariffCombo.valueProperty().addListener((obs, oldVal, newVal) -> updateModelSuggestions(newVal));

        typeCombo.valueProperty().addListener((obs, oldVal, newVal) -> {
            boolean corporate = TYPE_CORPORATE.equals(newVal);
            carsCountField.setDisable(!corporate);
            if (!corporate) {
                carsCountField.setText("1");
            }
        });

        rentalsTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            if (newSel != null && newSel.getEmail() != null) {
                payEmailField.setText(newSel.getEmail());
            }
        });
    }

    private void setupTable() {
        rentalsTable.setPlaceholder(new Label("В базе пока нет аренд"));

        rentalsTable.setRowFactory(tv -> {
            TableRow<Car> row = new TableRow<>() {
                @Override
                protected void updateItem(Car car, boolean empty) {
                    super.updateItem(car, empty);
                    applyVipStyle(this);
                }
            };
            row.selectedProperty().addListener((obs, was, now) -> applyVipStyle(row));
            return row;
        });

        indexCol.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue()));
        indexCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Car item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : String.valueOf(getIndex() + 1));
            }
        });

        emailCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEmail()));
        phoneCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPhone()));
        ownerCol.setCellValueFactory(c -> new SimpleStringProperty(
                (isVip(c.getValue()) ? VIP_MARK : "") + c.getValue().getClientName()));
        ownerCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String text, boolean empty) {
                super.updateItem(text, empty);
                if (empty || text == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(text);
                    setStyle(text.startsWith(VIP_MARK) ? "-fx-font-weight: bold; -fx-text-fill: #9c6500;" : "");
                }
            }
        });
        typeCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue() instanceof CorporateCar corp
                        ? "Корпоративная (" + corp.getActiveCarsCount() + " авто)"
                        : "Личная"));
        modelCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getModel()));
        tariffCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTariff()));

        priceCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().calculateBillingPrice(currentDays)));
        balanceCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getClientBalance()));
        applyMoneyFormat(priceCol);
        applyMoneyFormat(balanceCol);

        insurancesCol.setCellValueFactory(c -> {
            List<Insurance> insurances = c.getValue().getAppliedInsurances();
            String text = insurances.isEmpty()
                    ? DASH
                    : insurances.stream().map(Insurance::getName).collect(Collectors.joining(", "));
            return new SimpleStringProperty(text);
        });

        statusCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().isPaid() ? "Оплачено (" + c.getValue().getPaidDays() + " дн.)" : "Не оплачено"));
        statusCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(status);
                    setStyle(status.startsWith("Оплачено")
                            ? "-fx-text-fill: #2e7d32; -fx-font-weight: bold;"
                            : "-fx-text-fill: #c62828;");
                }
            }
        });
    }

    private static <T> void applyMoneyFormat(TableColumn<T, Double> column) {
        column.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Double value, boolean empty) {
                super.updateItem(value, empty);
                setText(empty || value == null ? null : String.format("%,.2f", value));
            }
        });
        column.setStyle("-fx-alignment: CENTER-RIGHT;");
    }


    @FXML
    private void handleDaysChanged() {
        applyDays();
    }

    @FXML
    private void handleRegister() {
        try {
            String email = emailField.getText().trim();
            String phone = phoneField.getText().replaceAll("[\\s()\\-]", "");
            String owner = ownerField.getText().trim();
            String type = typeCombo.getValue();
            String tariff = tariffCombo.getValue();
            String model = modelCombo.getEditor().getText().trim();
            CarCatalog.checkModelMatchesTariff(model, tariff);
            double basePrice = parseDouble(priceField.getText(), "Базовая стоимость");
            double balance = parseDouble(balanceField.getText(), "Баланс клиента");

            Car car;
            if (TYPE_CORPORATE.equals(type)) {
                int carsCount = parseInt(carsCountField.getText(), "Количество машин");
                car = new CorporateCar(model, basePrice, tariff, carsCount, balance);
            } else {
                car = new PersonalCar(model, basePrice, tariff, balance);
            }
            if (!owner.isEmpty()) {
                car.setClientName(owner);
            }
            car.setPhone(phone);

            if (cbKasko.isSelected()) car.addInsurance(new Insurance(KASKO_NAME, KASKO_PRICE));
            if (cbOsago.isSelected()) car.addInsurance(new Insurance(OSAGO_NAME, OSAGO_PRICE));
            if (cbGlass.isSelected()) car.addInsurance(new Insurance(GLASS_NAME, GLASS_PRICE));
            if (cbTires.isSelected()) car.addInsurance(new Insurance(TIRES_NAME, TIRES_PRICE));

            manager.registerRental(email, car);

            clearForm();
            refreshData();
            showAlert(Alert.AlertType.INFORMATION, "Успех", "Аренда для " + email + " успешно зарегистрирована!");
        } catch (NumberFormatException e) {
            showAlert(Alert.AlertType.WARNING, "Ошибка ввода", e.getMessage());
        } catch (DuplicateRentalException | InvalidEmailException | InvalidPhoneException
                 | InvalidCarException | DataAccessException e) {
            showAlert(Alert.AlertType.ERROR, "Ошибка регистрации", e.getMessage());
        } catch (RuntimeException e) {
            showAlert(Alert.AlertType.ERROR, "Непредвиденная ошибка", String.valueOf(e));
        }
    }

    @FXML
    private void handlePay() {
        String email = payEmailField.getText().trim();
        if (email.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Внимание", "Выберите клиента в таблице или введите Email.");
            return;
        }
        if (!applyDays()) {
            return;
        }
        try {
            double charged = manager.processRentalByEmail(email, currentDays);
            refreshData();
            showAlert(Alert.AlertType.INFORMATION, "Оплата проведена", String.format(
                    "Аренда для %s оплачена за %d дн.%nСписано: %.2f руб.%nУведомление клиенту отправлено.",
                    email, currentDays, charged));
        } catch (RentalNotFoundException | InsufficientFundsException e) {
            showAlert(Alert.AlertType.ERROR, "Ошибка оплаты", e.getMessage());
        } catch (InvalidEmailException | DataAccessException e) {
            showAlert(Alert.AlertType.ERROR, "Ошибка оплаты", e.getMessage());
        } catch (RuntimeException e) {
            showAlert(Alert.AlertType.ERROR, "Непредвиденная ошибка", String.valueOf(e));
        }
    }

    private boolean applyDays() {
        try {
            int days = parseInt(daysField.getText(), "Дней аренды");
            if (days <= 0) {
                throw new NumberFormatException("Поле «Дней аренды» должно быть больше нуля.");
            }
            currentDays = days;
            refreshData();
            return true;
        } catch (NumberFormatException e) {
            showAlert(Alert.AlertType.WARNING, "Ошибка ввода", e.getMessage());
            daysField.setText(String.valueOf(currentDays));
            return false;
        }
    }

    private void refreshData() {
        if (manager == null) {
            return;
        }
        try {
            vipEmails = manager.findPremierVipClients(VIP_THRESHOLD, currentDays).stream()
                    .map(Car::getEmail)
                    .collect(Collectors.toSet());
            List<Car> rentals = new ArrayList<>(manager.findAllRentals());
            rentals.sort(Comparator.comparing((Car car) -> !isVip(car)));
            tableData.setAll(rentals);
            vipLabel.setText(String.format("VIP-клиентов: %d (PREMIER, чек за %d дн. от %,.0f руб.)",
                    vipEmails.size(), currentDays, VIP_THRESHOLD));
            priceCol.setText("К оплате за " + currentDays + " дн. (руб.)");
            totalClientsLabel.setText("Активных клиентов: " + manager.getRentalCount());
            totalRevenueLabel.setText(String.format("Прогнозируемая выручка за %d дн.: %,.2f руб.",
                    currentDays, manager.calculateTotalRevenue(currentDays)));
            paidLabel.setText(String.format("Оплачено в этом сеансе: %d на сумму %,.2f руб.",
                    manager.getPaidOrdersCount(), manager.getPaidRevenue()));
        } catch (DataAccessException e) {
            showAlert(Alert.AlertType.ERROR, "Ошибка базы данных", e.getMessage());
        }
    }

    private void updateModelSuggestions(String tariff) {
        modelCombo.setItems(FXCollections.observableArrayList(CarCatalog.modelsFor(tariff)));
        modelCombo.setValue(null);
        modelCombo.getEditor().clear();
    }

    private boolean isVip(Car car) {
        return vipEmails.contains(car.getEmail());
    }

    private void applyVipStyle(TableRow<Car> row) {
        boolean highlight = !row.isEmpty() && row.getItem() != null && isVip(row.getItem()) && !row.isSelected();
        row.setStyle(highlight ? "-fx-background-color: #fff3bf;" : "");
    }

    private void clearForm() {
        emailField.clear();
        phoneField.clear();
        ownerField.clear();
        modelCombo.setValue(null);
        modelCombo.getEditor().clear();
        priceField.clear();
        balanceField.clear();
        carsCountField.setText("1");
        cbKasko.setSelected(false);
        cbOsago.setSelected(false);
        cbGlass.setSelected(false);
        cbTires.setSelected(false);
    }

    private static double parseDouble(String text, String fieldName) {
        try {
            double value = Double.parseDouble(text.trim().replace(',', '.'));
            if (Double.isNaN(value) || Double.isInfinite(value)) {
                throw new NumberFormatException();
            }
            return value;
        } catch (NumberFormatException e) {
            throw new NumberFormatException("Поле «" + fieldName + "» должно быть числом (например, 2500 или 2500.50). "
                    + "Введено: «" + text + "».");
        }
    }

    private static int parseInt(String text, String fieldName) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            throw new NumberFormatException("Поле «" + fieldName + "» должно быть целым числом. "
                    + "Введено: «" + text + "».");
        }
    }

    private void showAlert(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
