package com.localrepair.ui;

import com.localrepair.dao.ProviderDAO;
import com.localrepair.exception.ValidationException;
import com.localrepair.model.AdminSummary;
import com.localrepair.model.AvailabilityWindow;
import com.localrepair.model.Booking;
import com.localrepair.model.BookingStatus;
import com.localrepair.model.Customer;
import com.localrepair.model.ServiceCategory;
import com.localrepair.model.ServiceProvider;
import com.localrepair.model.User;
import com.localrepair.model.UserRole;
import com.localrepair.service.AdminService;
import com.localrepair.service.AuthService;
import com.localrepair.service.BookingService;
import com.localrepair.service.BookingStats;
import com.localrepair.service.ProviderAvailabilityService;
import com.localrepair.session.Session;
import com.localrepair.util.FileHandler;
import com.localrepair.util.MoneyFormatter;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.beans.property.ReadOnlyStringWrapper;

import java.awt.Desktop;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public class DashboardController {

    private final BookingService bookingService = new BookingService();
    private final AdminService adminService = new AdminService();
    private final AuthService authService = new AuthService();
    private final ProviderDAO providerDAO = new ProviderDAO();
    private final ProviderAvailabilityService availabilityService = new ProviderAvailabilityService();
    private final FileHandler fileHandler = new FileHandler();
    private User currentUser;
    private ServiceProvider selectedProvider;
    private ServiceCategory selectedCategory;

    @FXML
    private VBox sidebar;
    @FXML
    private VBox content;
    @FXML
    private Label pageTitle;
    @FXML
    private Label welcomeLabel;

    @FXML
    private void initialize() {
        currentUser = Session.getCurrentUser();
        if (currentUser == null) {
            AppNavigator.showLogin();
            return;
        }
        welcomeLabel.setText(currentUser.getWelcomeMessage());
        Label brand = new Label("LOCAL REPAIR");
        brand.getStyleClass().add("sidebar-brand");
        sidebar.getChildren().add(brand);
        addNavigation("Overview", this::showOverview);
        if (currentUser.getRole() == UserRole.CUSTOMER) {
            addNavigation("Browse services", this::showBrowseServices);
            addNavigation("My bookings", this::showCustomerBookings);
            addNavigation("My profile", this::showCustomerProfile);
        } else if (currentUser.getRole() == UserRole.PROVIDER) {
            addNavigation("Incoming requests", this::showProviderRequests);
            addNavigation("My bookings", this::showProviderBookings);
            addNavigation("Availability", this::showProviderAvailability);
            addNavigation("My profile", this::showProviderProfile);
        } else if (currentUser.getRole() == UserRole.ADMIN) {
            addNavigation("Customers", this::showCustomers);
            addNavigation("Service providers", this::showProviders);
            addNavigation("Service categories", this::showCategories);
            addNavigation("All bookings", this::showAdminBookings);
            addNavigation("Reports", this::showReports);
        }
        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        sidebar.getChildren().add(spacer);
        Button logout = new Button("Sign out");
        logout.getStyleClass().addAll("nav-button", "logout-button");
        logout.setMaxWidth(Double.MAX_VALUE);
        logout.setOnAction(event -> AppNavigator.logout());
        sidebar.getChildren().add(logout);
        showOverview();
    }

    private void addNavigation(String title, Runnable action) {
        Button button = new Button(title);
        button.getStyleClass().add("nav-button");
        button.setMaxWidth(Double.MAX_VALUE);
        button.setOnAction(event -> {
            pageTitle.setText(title);
            action.run();
        });
        sidebar.getChildren().add(button);
    }

    private void showOverview() {
        pageTitle.setText(currentUser.getDashboardTitle());
        content.getChildren().clear();
        content.getChildren().add(section("Welcome back, " + currentUser.getName()));
        try {
            if (currentUser.getRole() == UserRole.CUSTOMER) {
                List<Booking> bookings = bookingService.findCustomerBookings(currentUser.getId(), null);
                HBox summaryCards = cards(
                        statCard("Total bookings", String.valueOf(bookings.size())),
                        statCard("Pending", String.valueOf(countStatus(bookings, BookingStatus.PENDING))),
                        statCard("Completed", String.valueOf(countStatus(bookings, BookingStatus.COMPLETED))));
                content.getChildren().add(summaryCards);
                content.getChildren().add(section("Recent bookings"));
                content.getChildren().add(bookingTable(bookings.stream().limit(8).toList()));
            } else if (currentUser instanceof ServiceProvider provider) {
                List<Booking> bookings = bookingService.findProviderBookings(provider.getProviderId(), null);
                content.getChildren().add(cards(
                        statCard("Requests", String.valueOf(countStatus(bookings, BookingStatus.PENDING))),
                        statCard("In progress", String.valueOf(countStatus(bookings, BookingStatus.IN_PROGRESS))),
                        statCard("Completed earnings", MoneyFormatter.format(BookingStats.completedEarnings(bookings)))));
                content.getChildren().add(section("Recent bookings"));
                content.getChildren().add(bookingTable(bookings.stream().limit(8).toList()));
            } else {
                AdminSummary summary = adminService.getSummary();
                content.getChildren().add(cards(
                        statCard("Customers", String.valueOf(summary.getTotalCustomers())),
                        statCard("Providers", String.valueOf(summary.getTotalProviders())),
                        statCard("Bookings", String.valueOf(summary.getTotalBookings())),
                        statCard("Completed revenue", MoneyFormatter.format(summary.getRevenue()))));
                content.getChildren().add(section("Recent bookings"));
                content.getChildren().add(bookingTable(summary.getRecentBookings()));
            }
        } catch (RuntimeException ex) {
            showError(ex);
        }
    }

    private void showBrowseServices() {
        content.getChildren().clear();
        try {
            List<ServiceCategory> categories = adminService.findCategories();
            ComboBox<ServiceCategory> categorySelect = new ComboBox<>(FXCollections.observableArrayList(categories));
            categorySelect.setPromptText("All categories");
            TextField search = new TextField();
            search.setPromptText("Search providers or services");
            DatePicker datePicker = new DatePicker();
            TextField timeField = new TextField();
            timeField.setPromptText("Appointment time (HH:mm)");
            Button find = secondaryButton("Search");
            TableView<ServiceProvider> providers = new TableView<>();
            Map<Integer, Boolean> availability = new java.util.HashMap<>();
            addColumn(providers, "Provider", ServiceProvider::getName);
            addColumn(providers, "Service", ServiceProvider::getCategoryName);
            addColumn(providers, "Phone", ServiceProvider::getPhone);
            addColumn(providers, "Experience", p -> p.getExperience() + " years");
            addColumn(providers, "Price", p -> MoneyFormatter.format(p.getServicePrice()));
            addColumn(providers, "Duration", p -> p.getServiceDurationMinutes() + " min");
            addColumn(providers, "Requested slot", p -> {
                Boolean available = availability.get(p.getProviderId());
                return available == null ? "Choose date/time" : available ? "Available" : "Unavailable";
            });
            addColumn(providers, "About", ServiceProvider::getDescription);
            Runnable searchProviders = () -> {
                try {
                    ServiceCategory selected = categorySelect.getValue();
                    List<ServiceProvider> results = providerDAO.searchProviders(
                            selected == null ? null : selected.getId(), search.getText());
                    availability.clear();
                    if (datePicker.getValue() != null && !timeField.getText().isBlank()) {
                        LocalTime requestedTime = LocalTime.parse(timeField.getText().trim());
                        availability.putAll(availabilityService.findAvailability(
                                results, datePicker.getValue(), requestedTime));
                    }
                    providers.setItems(FXCollections.observableArrayList(results));
                    providers.refresh();
                } catch (SQLException ex) {
                    showError(ex);
                } catch (RuntimeException ex) {
                    showError(ex);
                }
            };
            find.setOnAction(event -> searchProviders.run());
            search.setOnAction(event -> searchProviders.run());
            HBox filters = new HBox(10, categorySelect, search, datePicker, timeField, find);
            HBox.setHgrow(search, Priority.ALWAYS);
            searchProviders.run();

            TextField address = new TextField(currentUser.getAddress());
            address.setPromptText("Service address");
            TextArea problem = new TextArea();
            problem.setPromptText("Describe the repair needed (10-1000 characters)");
            problem.setPrefRowCount(2);
            Button book = primaryButton("Book selected provider");
            Button call = secondaryButton("Call selected provider");
            call.setDisable(true);
            providers.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, selectedProvider) ->
                    call.setDisable(selectedProvider == null
                            || !Boolean.TRUE.equals(availability.get(selectedProvider.getProviderId()))));
            datePicker.valueProperty().addListener((observable, oldValue, newValue) -> {
                availability.clear();
                providers.refresh();
                call.setDisable(true);
            });
            timeField.textProperty().addListener((observable, oldValue, newValue) -> {
                availability.clear();
                providers.refresh();
                call.setDisable(true);
            });
            call.setOnAction(event -> runAction(() -> {
                ServiceProvider selected = requireSelected(providers);
                LocalTime requestedTime = LocalTime.parse(timeField.getText().trim());
                if (!availabilityService.isAvailable(selected, datePicker.getValue(), requestedTime)) {
                    throw new ValidationException("Only providers available for the selected time can be contacted from here.");
                }
                try {
                    if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                        Desktop.getDesktop().browse(URI.create("tel:" + selected.getPhone()));
                    } else {
                        showInfo("Call " + selected.getName() + " at " + selected.getPhone() + ".");
                    }
                } catch (IOException | UnsupportedOperationException ex) {
                    throw new IllegalStateException("Could not open a calling app. Call "
                            + selected.getName() + " at " + selected.getPhone() + ".", ex);
                }
            }));
            Label hint = new Label("Select a date and time to check provider availability before booking or calling.");
            hint.getStyleClass().add("muted");
            book.setOnAction(event -> runAction(() -> {
                ServiceProvider selected = providers.getSelectionModel().getSelectedItem();
                if (selected == null) {
                    throw new ValidationException("Select a service provider first.");
                }
                LocalTime time = LocalTime.parse(timeField.getText().trim());
                if (!Boolean.TRUE.equals(availability.get(selected.getProviderId()))) {
                    throw new ValidationException("Search again to confirm this provider is available for that appointment time.");
                }
                bookingService.createBooking(currentUser.getId(), selected.getProviderId(),
                        datePicker.getValue(), time, address.getText(), problem.getText());
                showInfo("Your service request was sent to " + selected.getName() + ".");
                showCustomerBookings();
            }));
            content.getChildren().addAll(section("Find a provider for your appointment"), filters, providers,
                    section("Book or contact a service provider"), address, problem, new HBox(10, book, call), hint);
            VBox.setVgrow(providers, Priority.ALWAYS);
        } catch (RuntimeException ex) {
            showError(ex);
        }
    }

    private void showCustomerBookings() {
        content.getChildren().clear();
        try {
            List<Booking> bookings = bookingService.findCustomerBookings(currentUser.getId(), null);
            TableView<Booking> table = bookingTable(bookings);
            Button cancel = dangerButton("Cancel pending booking");
            cancel.setOnAction(event -> {
                Booking selected = table.getSelectionModel().getSelectedItem();
                if (selected != null && confirm("Cancel booking #" + selected.getId() + "?")) {
                    runAction(() -> {
                        bookingService.cancelBooking(selected.getId(), currentUser.getId());
                        showCustomerBookings();
                    });
                } else if (selected == null) {
                    showError(new ValidationException("Select a booking first."));
                }
            });
            Button receipt = secondaryButton("Save receipt");
            receipt.setOnAction(event -> runAction(() -> {
                Booking selected = requireSelected(table);
                try {
                    FileHandler.ReceiptFiles files = fileHandler.saveReceipt(selected);
                    showInfo("Receipt saved to " + files.getTextFile().toAbsolutePath());
                } catch (IOException ex) {
                    throw new IllegalStateException("Could not save the receipt: " + ex.getMessage(), ex);
                }
            }));
            content.getChildren().addAll(section("Your booking history"), table, new HBox(10, cancel, receipt));
            VBox.setVgrow(table, Priority.ALWAYS);
        } catch (RuntimeException ex) {
            showError(ex);
        }
    }

    private void showProviderRequests() {
        if (currentUser instanceof ServiceProvider provider) {
            showProviderBookingList(provider, BookingStatus.PENDING, true);
        }
    }

    private void showProviderBookings() {
        if (currentUser instanceof ServiceProvider provider) {
            showProviderBookingList(provider, null, false);
        }
    }

    private void showProviderBookingList(ServiceProvider provider, BookingStatus filter, boolean actions) {
        content.getChildren().clear();
        try {
            List<Booking> bookings = bookingService.findProviderBookings(provider.getProviderId(), filter);
            TableView<Booking> table = bookingTable(bookings);
            HBox buttons = new HBox(10);
            Button accept = primaryButton("Accept");
            accept.setOnAction(event -> updateProviderBooking(table, provider, BookingStatus.ACCEPTED));
            Button reject = dangerButton("Reject");
            reject.setOnAction(event -> {
                Booking selected = table.getSelectionModel().getSelectedItem();
                if (selected != null && confirm("Reject booking #" + selected.getId() + "?")) {
                    updateProviderBooking(table, provider, BookingStatus.REJECTED);
                } else if (selected == null) {
                    showError(new ValidationException("Select a booking first."));
                }
            });
            Button start = secondaryButton("Start work");
            start.setOnAction(event -> updateProviderBooking(table, provider, BookingStatus.IN_PROGRESS));
            Button complete = primaryButton("Mark completed");
            complete.setOnAction(event -> updateProviderBooking(table, provider, BookingStatus.COMPLETED));
            if (actions) {
                buttons.getChildren().addAll(accept, reject);
            } else {
                buttons.getChildren().addAll(accept, reject, start, complete);
            }
            content.getChildren().addAll(section(actions ? "New service requests" : "All your bookings"), table, buttons);
            VBox.setVgrow(table, Priority.ALWAYS);
        } catch (RuntimeException ex) {
            showError(ex);
        }
    }

    private void showProviderAvailability() {
        content.getChildren().clear();
        if (!(currentUser instanceof ServiceProvider provider)) {
            return;
        }
        try {
            Map<DayOfWeek, AvailabilityWindow> schedule = availabilityService.findWeekly(provider.getProviderId());
            GridPane scheduleGrid = new GridPane();
            scheduleGrid.setHgap(12);
            scheduleGrid.setVgap(8);
            scheduleGrid.add(new Label("Day"), 0, 0);
            scheduleGrid.add(new Label("Start"), 1, 0);
            scheduleGrid.add(new Label("End"), 2, 0);
            Map<DayOfWeek, CheckBox> enabledDays = new EnumMap<>(DayOfWeek.class);
            Map<DayOfWeek, TextField> startTimes = new EnumMap<>(DayOfWeek.class);
            Map<DayOfWeek, TextField> endTimes = new EnumMap<>(DayOfWeek.class);
            int row = 1;
            for (DayOfWeek day : DayOfWeek.values()) {
                AvailabilityWindow window = schedule.get(day);
                CheckBox enabled = new CheckBox(day.toString());
                enabled.setSelected(window != null);
                TextField start = new TextField(window == null ? "09:00" : window.start().toString());
                TextField end = new TextField(window == null ? "17:00" : window.end().toString());
                start.setPromptText("HH:mm");
                end.setPromptText("HH:mm");
                enabledDays.put(day, enabled);
                startTimes.put(day, start);
                endTimes.put(day, end);
                scheduleGrid.add(enabled, 0, row);
                scheduleGrid.add(start, 1, row);
                scheduleGrid.add(end, 2, row);
                row++;
            }
            Button saveSchedule = primaryButton("Save weekly hours");
            saveSchedule.setOnAction(event -> runAction(() -> {
                Map<DayOfWeek, AvailabilityWindow> updated = new EnumMap<>(DayOfWeek.class);
                for (DayOfWeek day : DayOfWeek.values()) {
                    if (enabledDays.get(day).isSelected()) {
                        updated.put(day, new AvailabilityWindow(
                                LocalTime.parse(startTimes.get(day).getText().trim()),
                                LocalTime.parse(endTimes.get(day).getText().trim())));
                    }
                }
                availabilityService.saveWeekly(provider.getProviderId(), updated);
                showInfo("Weekly availability saved.");
            }));

            DatePicker unavailableDate = new DatePicker();
            ListView<LocalDate> unavailableDates = new ListView<>(
                    FXCollections.observableArrayList(availabilityService.findUnavailableDates(provider.getProviderId())));
            unavailableDates.setPrefHeight(140);
            Button blockDate = secondaryButton("Mark date unavailable");
            blockDate.setOnAction(event -> runAction(() -> {
                availabilityService.addUnavailableDate(provider.getProviderId(), unavailableDate.getValue());
                unavailableDates.setItems(FXCollections.observableArrayList(
                        availabilityService.findUnavailableDates(provider.getProviderId())));
            }));
            Button unblockDate = dangerButton("Remove selected date");
            unblockDate.setOnAction(event -> runAction(() -> {
                LocalDate selected = requireSelected(unavailableDates);
                availabilityService.removeUnavailableDate(provider.getProviderId(), selected);
                unavailableDates.setItems(FXCollections.observableArrayList(
                        availabilityService.findUnavailableDates(provider.getProviderId())));
            }));
            content.getChildren().addAll(section("Weekly working hours"), scheduleGrid, saveSchedule,
                    section("Unavailable dates"), new HBox(10, unavailableDate, blockDate),
                    unavailableDates, unblockDate,
                    new Label("Customers can request appointments only within these hours and on unblocked dates."));
        } catch (RuntimeException ex) {
            showError(ex);
        }
    }

    private void updateProviderBooking(TableView<Booking> table, ServiceProvider provider, BookingStatus next) {
        runAction(() -> {
            Booking selected = requireSelected(table);
            switch (next) {
                case ACCEPTED -> bookingService.acceptBooking(selected.getId(), provider.getProviderId());
                case REJECTED -> bookingService.rejectBooking(selected.getId(), provider.getProviderId());
                case IN_PROGRESS -> bookingService.startBooking(selected.getId(), provider.getProviderId());
                case COMPLETED -> bookingService.completeBooking(selected.getId(), provider.getProviderId());
                default -> throw new ValidationException("That status cannot be set by a provider.");
            }
            showProviderBookingList(provider, null, false);
        });
    }

    private void showCustomerProfile() {
        if (!(currentUser instanceof Customer customer)) {
            return;
        }
        content.getChildren().clear();
        TextField name = new TextField(customer.getName());
        TextField phone = new TextField(customer.getPhone());
        TextField address = new TextField(customer.getAddress());
        PasswordField newPassword = new PasswordField();
        newPassword.setPromptText("New password (leave blank to keep current)");
        Button save = primaryButton("Save profile");
        save.setOnAction(event -> runAction(() -> {
            currentUser = authService.updateCustomerProfile(customer, name.getText(), phone.getText(),
                    address.getText(), newPassword.getText());
            Session.setCurrentUser(currentUser);
            welcomeLabel.setText(currentUser.getWelcomeMessage());
            showInfo("Profile updated.");
        }));
        content.getChildren().addAll(section("Customer profile"), formGrid(
                new String[]{"Name", "Phone", "Address", "New password"},
                new Node[]{name, phone, address, newPassword}), save);
    }

    private void showProviderProfile() {
        if (!(currentUser instanceof ServiceProvider provider)) {
            return;
        }
        content.getChildren().clear();
        try {
            List<ServiceCategory> categories = adminService.findCategories();
            ComboBox<ServiceCategory> category = new ComboBox<>(FXCollections.observableArrayList(categories));
            categories.stream().filter(item -> item.getId() == provider.getCategoryId()).findFirst().ifPresent(category::setValue);
            TextField name = new TextField(provider.getName());
            TextField email = new TextField(provider.getEmail());
            TextField phone = new TextField(provider.getPhone());
            TextField address = new TextField(provider.getAddress());
            TextField experience = new TextField(String.valueOf(provider.getExperience()));
            TextField price = new TextField(String.valueOf(provider.getServicePrice()));
            TextField duration = new TextField(String.valueOf(provider.getServiceDurationMinutes()));
            TextArea description = new TextArea(provider.getDescription());
            description.setPrefRowCount(3);
            CheckBox available = new CheckBox("Available for new bookings");
            available.setSelected(provider.isAvailable());
            Button save = primaryButton("Save profile");
            save.setOnAction(event -> runAction(() -> {
                ServiceCategory selected = category.getValue();
                if (selected == null) {
                    throw new ValidationException("Select a service category.");
                }
                ServiceProvider updated = adminService.updateProvider(provider, name.getText(), email.getText(), phone.getText(),
                        address.getText(), selected.getId(), Integer.parseInt(experience.getText().trim()),
                        price.getText(), duration.getText(), description.getText(), available.isSelected());
                updated.setCategoryName(selected.getCategoryName());
                currentUser = updated;
                Session.setCurrentUser(currentUser);
                welcomeLabel.setText(currentUser.getWelcomeMessage());
                showInfo("Provider profile updated.");
            }));
            content.getChildren().addAll(section("Provider profile"),
                    formGrid(new String[]{"Name", "Email", "Phone", "Address", "Service category",
                                    "Experience (years)", "Service price", "Duration (minutes)", "About"},
                            new Node[]{name, email, phone, address, category, experience, price, duration, description}),
                    available, save);
        } catch (RuntimeException ex) {
            showError(ex);
        }
    }

    private void showCustomers() {
        content.getChildren().clear();
        try {
            TableView<User> table = new TableView<>(FXCollections.observableArrayList(adminService.findCustomers()));
            addColumn(table, "Name", User::getName);
            addColumn(table, "Email", User::getEmail);
            addColumn(table, "Phone", User::getPhone);
            addColumn(table, "Address", User::getAddress);
            addColumn(table, "Registered", user -> String.valueOf(user.getCreatedAt()));
            content.getChildren().addAll(section("Registered customers"), table);
            VBox.setVgrow(table, Priority.ALWAYS);
        } catch (RuntimeException ex) {
            showError(ex);
        }
    }

    private void showProviders() {
        content.getChildren().clear();
        selectedProvider = null;
        try {
            List<ServiceProvider> providers = adminService.findProviders();
            TableView<ServiceProvider> table = new TableView<>(FXCollections.observableArrayList(providers));
            addColumn(table, "Name", ServiceProvider::getName);
            addColumn(table, "Service", ServiceProvider::getCategoryName);
            addColumn(table, "Email", ServiceProvider::getEmail);
            addColumn(table, "Phone", ServiceProvider::getPhone);
            addColumn(table, "Experience", provider -> provider.getExperience() + " years");
            addColumn(table, "Price", provider -> MoneyFormatter.format(provider.getServicePrice()));
            addColumn(table, "Duration", provider -> provider.getServiceDurationMinutes() + " min");
            addColumn(table, "Available", provider -> provider.isAvailable() ? "Yes" : "No");

            ComboBox<ServiceCategory> category = new ComboBox<>(FXCollections.observableArrayList(adminService.findCategories()));
            category.setPromptText("Service category");
            TextField name = new TextField();
            name.setPromptText("Provider name");
            TextField email = new TextField();
            email.setPromptText("Email");
            PasswordField password = new PasswordField();
            password.setPromptText("Initial password (new provider)");
            TextField phone = new TextField();
            phone.setPromptText("Phone");
            TextField address = new TextField();
            address.setPromptText("Address");
            TextField experience = new TextField();
            experience.setPromptText("Years experience");
            TextField price = new TextField();
            price.setPromptText("Price");
            TextField duration = new TextField("60");
            duration.setPromptText("Duration in minutes");
            TextArea description = new TextArea();
            description.setPromptText("Provider description");
            description.setPrefRowCount(2);
            CheckBox available = new CheckBox("Available");
            available.setSelected(true);
            Button save = primaryButton("Add provider");
            Button clear = secondaryButton("Clear form");
            table.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, selected) -> {
                selectedProvider = selected;
                if (selected != null) {
                    name.setText(selected.getName());
                    email.setText(selected.getEmail());
                    phone.setText(selected.getPhone());
                    address.setText(selected.getAddress());
                    experience.setText(String.valueOf(selected.getExperience()));
                    price.setText(String.valueOf(selected.getServicePrice()));
                    duration.setText(String.valueOf(selected.getServiceDurationMinutes()));
                    description.setText(selected.getDescription());
                    available.setSelected(selected.isAvailable());
                    category.getItems().stream().filter(item -> item.getId() == selected.getCategoryId())
                            .findFirst().ifPresent(category::setValue);
                    save.setText("Update provider");
                }
            });
            save.setOnAction(event -> runAction(() -> {
                ServiceCategory selectedCategory = category.getValue();
                if (selectedCategory == null) {
                    throw new ValidationException("Select a service category.");
                }
                if (selectedProvider == null) {
                    if (password.getText().isBlank()) {
                        throw new ValidationException("Enter an initial password for the provider.");
                    }
                    adminService.addProvider(name.getText(), email.getText(), password.getText(), phone.getText(),
                            address.getText(), selectedCategory.getId(), Integer.parseInt(experience.getText().trim()),
                            price.getText(), duration.getText(), description.getText());
                } else {
                    adminService.updateProvider(selectedProvider, name.getText(), email.getText(), phone.getText(),
                            address.getText(), selectedCategory.getId(), Integer.parseInt(experience.getText().trim()),
                            price.getText(), duration.getText(), description.getText(), available.isSelected());
                }
                selectedProvider = null;
                showProviders();
            }));
            clear.setOnAction(event -> {
                selectedProvider = null;
                name.clear();
                email.clear();
                password.clear();
                phone.clear();
                address.clear();
                experience.clear();
                price.clear();
                duration.setText("60");
                description.clear();
                available.setSelected(true);
                category.setValue(null);
                save.setText("Add provider");
                table.getSelectionModel().clearSelection();
            });
            content.getChildren().addAll(section("Provider management"), table,
                    section("Add or update provider"),
                    formGrid(new String[]{"Name", "Email", "Initial password", "Phone", "Address",
                                    "Category", "Experience", "Price", "Duration (minutes)", "Description"},
                            new Node[]{name, email, password, phone, address, category, experience, price, duration, description}),
                    available, new HBox(10, save, clear));
            VBox.setVgrow(table, Priority.ALWAYS);
        } catch (RuntimeException ex) {
            showError(ex);
        }
    }

    private void showCategories() {
        content.getChildren().clear();
        selectedCategory = null;
        try {
            TableView<ServiceCategory> table = new TableView<>(
                    FXCollections.observableArrayList(adminService.findCategories()));
            addColumn(table, "Category", ServiceCategory::getCategoryName);
            addColumn(table, "Description", ServiceCategory::getDescription);
            TextField name = new TextField();
            name.setPromptText("Category name");
            TextArea description = new TextArea();
            description.setPromptText("Description");
            description.setPrefRowCount(2);
            Button save = primaryButton("Add category");
            Button delete = dangerButton("Delete unused category");
            Button clear = secondaryButton("Clear");
            table.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, selected) -> {
                selectedCategory = selected;
                if (selected != null) {
                    name.setText(selected.getCategoryName());
                    description.setText(selected.getDescription());
                    save.setText("Update category");
                }
            });
            save.setOnAction(event -> runAction(() -> {
                if (selectedCategory == null) {
                    adminService.addCategory(name.getText(), description.getText());
                } else {
                    adminService.updateCategory(selectedCategory.getId(), name.getText(), description.getText());
                }
                selectedCategory = null;
                showCategories();
            }));
            delete.setOnAction(event -> runAction(() -> {
                ServiceCategory selected = requireSelected(table);
                if (confirm("Delete category '" + selected.getCategoryName() + "'?")) {
                    adminService.deleteCategory(selected.getId());
                    showCategories();
                }
            }));
            clear.setOnAction(event -> {
                selectedCategory = null;
                name.clear();
                description.clear();
                save.setText("Add category");
                table.getSelectionModel().clearSelection();
            });
            content.getChildren().addAll(section("Service categories"), table,
                    formGrid(new String[]{"Name", "Description"}, new Node[]{name, description}),
                    new HBox(10, save, delete, clear));
            VBox.setVgrow(table, Priority.ALWAYS);
        } catch (RuntimeException ex) {
            showError(ex);
        }
    }

    private void showAdminBookings() {
        content.getChildren().clear();
        try {
            TableView<Booking> table = bookingTable(bookingService.findAllBookings());
            Button export = secondaryButton("Export all bookings to CSV");
            export.setOnAction(event -> runAction(() -> {
                try {
                    showInfo("Report saved to " + fileHandler.exportBookings(bookingService.findAllBookings()).toAbsolutePath());
                } catch (IOException ex) {
                    throw new IllegalStateException("Could not export the report: " + ex.getMessage(), ex);
                }
            }));
            content.getChildren().addAll(section("All booking records"), table, export);
            VBox.setVgrow(table, Priority.ALWAYS);
        } catch (RuntimeException ex) {
            showError(ex);
        }
    }

    private void showReports() {
        content.getChildren().clear();
        try {
            AdminSummary summary = adminService.getSummary();
            content.getChildren().addAll(section("Booking and revenue report"),
                    cards(statCard("Pending", String.valueOf(summary.getPending())),
                            statCard("Accepted", String.valueOf(summary.getAccepted())),
                            statCard("In progress", String.valueOf(summary.getInProgress())),
                            statCard("Completed", String.valueOf(summary.getCompleted())),
                            statCard("Completed revenue", MoneyFormatter.format(summary.getRevenue()))),
                    section("Completed revenue by category"));
            for (Map.Entry<String, BigDecimal> entry : summary.getRevenueByCategory().entrySet()) {
                content.getChildren().add(new Label(entry.getKey() + "  —  " + MoneyFormatter.format(entry.getValue())));
            }
            Button export = primaryButton("Export booking report (CSV)");
            export.setOnAction(event -> runAction(() -> {
                try {
                    showInfo("Report saved to " + fileHandler.exportBookings(bookingService.findAllBookings()).toAbsolutePath());
                } catch (IOException ex) {
                    throw new IllegalStateException("Could not export the report: " + ex.getMessage(), ex);
                }
            }));
            Button folder = secondaryButton("Open reports folder");
            folder.setOnAction(event -> runAction(() -> {
                try {
                    fileHandler.openReportsFolder();
                } catch (IOException ex) {
                    throw new IllegalStateException(ex.getMessage(), ex);
                }
            }));
            content.getChildren().add(new HBox(10, export, folder));
        } catch (RuntimeException ex) {
            showError(ex);
        }
    }

    private TableView<Booking> bookingTable(List<Booking> bookings) {
        TableView<Booking> table = new TableView<>(FXCollections.observableArrayList(bookings));
        addColumn(table, "ID", booking -> String.valueOf(booking.getId()));
        addColumn(table, "Customer", Booking::getCustomerName);
        addColumn(table, "Provider", Booking::getProviderName);
        addColumn(table, "Service", Booking::getCategoryName);
        addColumn(table, "Appointment", booking -> String.valueOf(booking.getBookingDate()) + " " + booking.getBookingTime());
        addColumn(table, "Duration", booking -> booking.getDurationMinutes() + " min");
        addColumn(table, "Price", booking -> MoneyFormatter.format(booking.getPrice()));
        addColumn(table, "Status", booking -> booking.getStatus().getDisplayName());
        return table;
    }

    private <T> void addColumn(TableView<T> table, String title, Function<T, String> value) {
        TableColumn<T, String> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(safe(value.apply(cell.getValue()))));
        column.setPrefWidth(125);
        table.getColumns().add(column);
    }

    private GridPane formGrid(String[] labels, Node[] fields) {
        GridPane grid = new GridPane();
        grid.getStyleClass().add("form-grid");
        grid.setHgap(12);
        grid.setVgap(10);
        for (int i = 0; i < labels.length; i++) {
            grid.add(new Label(labels[i]), 0, i);
            grid.add(fields[i], 1, i);
            if (fields[i] instanceof Region region) {
                region.setMaxWidth(Double.MAX_VALUE);
                GridPane.setHgrow(region, Priority.ALWAYS);
            }
        }
        return grid;
    }

    private HBox cards(Node... cards) {
        HBox row = new HBox(14, cards);
        for (Node node : cards) {
            HBox.setHgrow(node, Priority.ALWAYS);
        }
        return row;
    }

    private VBox statCard(String title, String value) {
        Label label = new Label(title);
        label.getStyleClass().add("card-label");
        Label result = new Label(value);
        result.getStyleClass().add("card-value");
        VBox card = new VBox(10, label, result);
        card.getStyleClass().add("card");
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    private Label section(String title) {
        Label label = new Label(title);
        label.getStyleClass().add("section-title");
        return label;
    }

    private Button primaryButton(String text) {
        Button button = new Button(text);
        button.getStyleClass().add("primary-button");
        return button;
    }

    private Button secondaryButton(String text) {
        Button button = new Button(text);
        button.getStyleClass().add("secondary-button");
        return button;
    }

    private Button dangerButton(String text) {
        Button button = new Button(text);
        button.getStyleClass().add("danger-button");
        return button;
    }

    private <T> T requireSelected(TableView<T> table) {
        T selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            throw new ValidationException("Select a row first.");
        }
        return selected;
    }

    private <T> T requireSelected(ListView<T> list) {
        T selected = list.getSelectionModel().getSelectedItem();
        if (selected == null) {
            throw new ValidationException("Select a row first.");
        }
        return selected;
    }

    private int countStatus(List<Booking> bookings, BookingStatus status) {
        return (int) bookings.stream().filter(booking -> booking.getStatus() == status).count();
    }

    private boolean confirm(String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.CANCEL, ButtonType.OK);
        alert.setHeaderText(null);
        return alert.showAndWait().filter(button -> button == ButtonType.OK).isPresent();
    }

    private void runAction(Runnable action) {
        try {
            action.run();
        } catch (RuntimeException ex) {
            showError(ex);
        }
    }

    private void showError(Throwable error) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Action could not be completed");
        alert.setHeaderText("Please check the information and try again.");
        alert.setContentText(error.getMessage() == null ? error.toString() : error.getMessage());
        alert.showAndWait();
    }

    private void showInfo(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Local Repair");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }
}
