/**
 * Copyright (c) 2026 cloud_code. All rights reserved.
 *
 * MainController - 主界面控制器
 * 管理版本切换、包浏览、搜索防抖、类详情加载、收藏管理、主题切换等核心交互逻辑。
 * 搜索输入防抖300ms，WebView直接加载Oracle官方文档URL。
 */
package com.javaapi.viewer.controller;

import com.javaapi.viewer.model.ApiClass;
import com.javaapi.viewer.model.ApiPackage;
import com.javaapi.viewer.model.FavoriteItem;
import com.javaapi.viewer.model.JavaVersion;
import com.javaapi.viewer.model.SearchResult;
import com.javaapi.viewer.service.ApiService;
import javafx.application.HostServices;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;

import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;
import java.util.stream.Collectors;

public class MainController implements Initializable {

    @FXML
    private ComboBox<JavaVersion> versionComboBox;
    @FXML
    private TextField searchField;
    @FXML
    private Label bottomStatusLabel;
    @FXML
    private Label dbStatusLabel;
    @FXML
    private TreeView<String> packageTreeView;
    @FXML
    private ListView<ApiClass> classListView;
    @FXML
    private Label classListTitle;
    @FXML
    private Label classListCount;
    @FXML
    private Label detailTitle;
    @FXML
    private WebView detailWebView;
    @FXML
    private VBox detailContainer;
    @FXML
    private Button favoriteButton;

    private WebEngine webEngine;
    private ApiService apiService;
    private JavaVersion currentVersion;
    private ApiClass selectedClass;
    private HostServices hostServices;
    private boolean darkMode = false;
    private int fontSize = 14;
    private javafx.animation.Timeline searchDebounce;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        apiService = new ApiService();
        webEngine = detailWebView.getEngine();
        webEngine.setUserStyleSheetLocation(null);

        webEngine.getLoadWorker().stateProperty().addListener((obs, oldState, newState) -> {
            if (newState == javafx.concurrent.Worker.State.SUCCEEDED) {
                if (selectedClass != null) {
                    bottomStatusLabel.setText(selectedClass.getQualifiedName() + " loaded");
                }
            } else if (newState == javafx.concurrent.Worker.State.FAILED) {
                bottomStatusLabel.setText("Failed to load page");
            }
        });

        initVersionComboBox();
        initPackageTreeView();
        initClassListView();
        initSearchField();
        initKeyboardShortcutsDeferred();

        showWelcomePage();
        updateDbStatus();
        checkAndPromptIndex();
    }

    public void setHostServices(HostServices hostServices) {
        this.hostServices = hostServices;
    }

    private void initVersionComboBox() {
        versionComboBox.setItems(FXCollections.observableArrayList(JavaVersion.values()));
        versionComboBox.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(JavaVersion item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getDisplayName());
            }
        });
        versionComboBox.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(JavaVersion item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getDisplayName());
            }
        });
        versionComboBox.getSelectionModel().select(JavaVersion.JAVA_21);
        currentVersion = JavaVersion.JAVA_21;
    }

    private void initPackageTreeView() {
        TreeItem<String> root = new TreeItem<>("Packages");
        root.setExpanded(true);
        packageTreeView.setRoot(root);
        packageTreeView.setShowRoot(false);

        packageTreeView.getSelectionModel().selectedItemProperty().addListener(
                (obs, oldVal, newVal) -> {
                    if (newVal != null) {
                        String packageName = getFullPackageName(newVal);
                        loadClassesByPackagePrefix(packageName);
                    }
                });

        packageTreeView.setOnMouseClicked(event -> {
            if (event.getClickCount() == 1) {
                TreeItem<String> item = packageTreeView.getSelectionModel().getSelectedItem();
                if (item != null) {
                    String packageName = getFullPackageName(item);
                    loadClassesByPackagePrefix(packageName);
                }
            }
        });
    }

    private void initClassListView() {
        classListView.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(ApiClass item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setStyle("");
                } else {
                    VBox box = new VBox(2);
                    box.setPadding(new Insets(4, 0, 4, 0));

                    HBox nameRow = new HBox(6);
                    nameRow.setAlignment(Pos.CENTER_LEFT);

                    Label typeLabel = new Label(getTypeShortText(item.getType()));
                    typeLabel.getStyleClass().addAll("type-badge", "type-" + item.getType());

                    Label classLabel = new Label(item.getClassName());
                    classLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 13px;");
                    if (item.isDeprecated()) {
                        classLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; "
                                + "-fx-text-fill: #999; -fx-strikethrough: true;");
                    }

                    nameRow.getChildren().addAll(typeLabel, classLabel);

                    Label pkgLabel = new Label(item.getPackageName());
                    pkgLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #888;");

                    box.getChildren().addAll(nameRow, pkgLabel);
                    setGraphic(box);
                    setStyle("");
                }
            }
        });

        classListView.getSelectionModel().selectedItemProperty().addListener(
                (obs, oldVal, newVal) -> {
                    if (newVal != null) {
                        loadClassDetail(newVal);
                    }
                });
    }

    private void initSearchField() {
        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal == null || newVal.trim().isEmpty()) {
                if (searchDebounce != null) {
                    searchDebounce.stop();
                }
                if (currentVersion != null) {
                    loadPackages(currentVersion.getVersion());
                }
                return;
            }

            if (searchDebounce != null) {
                searchDebounce.stop();
            }
            searchDebounce = new javafx.animation.Timeline(
                    new javafx.animation.KeyFrame(javafx.util.Duration.millis(300), e -> performSearch()));
            searchDebounce.play();
        });
    }

    private void initKeyboardShortcutsDeferred() {
        detailContainer.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene != null) {
                newScene.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
                    if (event.isControlDown() && event.getCode() == KeyCode.K) {
                        searchField.requestFocus();
                        searchField.selectAll();
                        event.consume();
                    }
                });
            }
        });
    }

    @FXML
    private void onVersionChanged() {
        JavaVersion selected = versionComboBox.getValue();
        if (selected == null) {
            return;
        }

        currentVersion = selected;
        String version = selected.getVersion();

        if (!apiService.isVersionIndexed(version)) {
            showIndexPrompt(selected);
        } else {
            loadPackages(version);
            updateDbStatus();
        }
    }

    @FXML
    private void onSearchKeyReleased(KeyEvent event) {
        if (event.getCode() == KeyCode.ENTER) {
            performSearch();
        } else if (event.getCode() == KeyCode.ESCAPE) {
            searchField.clear();
        }
    }

    private void performSearch() {
        String query = searchField.getText().trim();
        if (query.isEmpty()) {
            return;
        }

        String version = currentVersion.getVersion();
        bottomStatusLabel.setText("Searching: " + query + "...");

        Task<List<SearchResult>> task = new Task<>() {
            @Override
            protected List<SearchResult> call() {
                return apiService.search(query, version);
            }
        };

        task.setOnSucceeded(e -> {
            List<SearchResult> results = task.getValue();
            ObservableList<ApiClass> classes = FXCollections.observableArrayList(
                    results.stream().map(SearchResult::getApiClass).collect(Collectors.toList()));
            classListView.setItems(classes);
            classListTitle.setText("Search Results");
            classListCount.setText(String.valueOf(classes.size()));
            bottomStatusLabel.setText("Found " + classes.size() + " results for \"" + query + "\"");
        });

        task.setOnFailed(e -> bottomStatusLabel.setText("Search failed: " + task.getException().getMessage()));

        Thread thread = new Thread(task, "search-thread");
        thread.setDaemon(true);
        thread.start();
    }

    private void loadPackages(String version) {
        Task<List<ApiPackage>> task = new Task<>() {
            @Override
            protected List<ApiPackage> call() {
                return apiService.getPackages(version);
            }
        };

        task.setOnSucceeded(e -> {
            List<ApiPackage> packages = task.getValue();
            buildPackageTree(packages);
            bottomStatusLabel.setText("Loaded " + packages.size()
                    + " packages for " + currentVersion.getDisplayName());
        });

        task.setOnFailed(e -> bottomStatusLabel.setText(
                "Failed to load packages: " + task.getException().getMessage()));

        Thread thread = new Thread(task, "load-packages-thread");
        thread.setDaemon(true);
        thread.start();
    }

    private void buildPackageTree(List<ApiPackage> packages) {
        TreeItem<String> root = new TreeItem<>("Packages");
        root.setExpanded(true);

        for (ApiPackage pkg : packages) {
            String[] parts = pkg.getPackageName().split("\\.");
            TreeItem<String> current = root;

            for (String part : parts) {
                TreeItem<String> child = findChild(current, part);
                if (child == null) {
                    child = new TreeItem<>(part);
                    current.getChildren().add(child);
                }
                current = child;
            }
        }

        root.getChildren().sort(this::compareTreeItems);
        for (TreeItem<String> child : root.getChildren()) {
            sortTreeRecursive(child);
        }

        packageTreeView.setRoot(root);
    }

    private void sortTreeRecursive(TreeItem<String> item) {
        item.getChildren().sort(this::compareTreeItems);
        for (TreeItem<String> child : item.getChildren()) {
            sortTreeRecursive(child);
        }
    }

    private int compareTreeItems(TreeItem<String> a, TreeItem<String> b) {
        boolean aLeaf = a.getChildren().isEmpty();
        boolean bLeaf = b.getChildren().isEmpty();
        if (aLeaf != bLeaf) {
            return aLeaf ? 1 : -1;
        }
        return a.getValue().compareToIgnoreCase(b.getValue());
    }

    private TreeItem<String> findChild(TreeItem<String> parent, String name) {
        for (TreeItem<String> child : parent.getChildren()) {
            if (child.getValue().equals(name)) {
                return child;
            }
        }
        return null;
    }

    private String getFullPackageName(TreeItem<String> item) {
        StringBuilder sb = new StringBuilder(item.getValue());
        TreeItem<String> parent = item.getParent();
        while (parent != null && parent.getValue() != null && !parent.getValue().equals("Packages")) {
            sb.insert(0, parent.getValue() + ".");
            parent = parent.getParent();
        }
        return sb.toString();
    }

    private void loadClassesByPackagePrefix(String packageName) {
        String version = currentVersion.getVersion();

        Task<List<ApiClass>> task = new Task<>() {
            @Override
            protected List<ApiClass> call() {
                return apiService.getClassesByPackagePrefix(packageName, version);
            }
        };

        task.setOnSucceeded(e -> {
            List<ApiClass> classes = task.getValue();
            classListView.setItems(FXCollections.observableArrayList(classes));
            classListTitle.setText(packageName);
            classListCount.setText(String.valueOf(classes.size()));
            bottomStatusLabel.setText("Loaded " + classes.size() + " classes from " + packageName);
        });

        Thread thread = new Thread(task, "load-classes-prefix-thread");
        thread.setDaemon(true);
        thread.start();
    }

    private void loadClassDetail(ApiClass apiClass) {
        selectedClass = apiClass;
        detailTitle.setText(apiClass.getQualifiedName());
        updateFavoriteButton();

        String url = apiService.getClassUrl(apiClass);
        bottomStatusLabel.setText("Loading " + apiClass.getQualifiedName() + "...");
        webEngine.load(url);
    }

    private void showWelcomePage() {
        String bg = darkMode ? "#1e1e1e" : "#ffffff";
        String fg = darkMode ? "#d4d4d4" : "#333333";
        String linkColor = darkMode ? "#569cd6" : "#0066cc";

        StringBuilder html = new StringBuilder();
        html.append("<html><head><style>");
        html.append("body { font-family: 'Segoe UI', 'Consolas', monospace; font-size: ")
                .append(fontSize).append("px; ");
        html.append("color: ").append(fg).append("; background: ").append(bg)
                .append("; margin: 8px; line-height: 1.5; } ");
        html.append("h3 { color: ").append(linkColor).append("; } ");
        html.append("</style></head><body>");
        html.append("<div style='text-align:center; padding: 60px 20px;'>");
        html.append("<h1 style='color: #4CAF50;'>Java API Viewer</h1>");
        html.append("<p style='font-size: 1.2em; color: #888;'>")
                .append("Multi-Version Java API Documentation Browser</p>");
        html.append("<hr style='margin: 30px auto; width: 60%; border-color: #e0e0e0;'>");
        html.append("<h3>Supported Versions</h3>");
        html.append("<div style='display: flex; justify-content: center; gap: 20px; flex-wrap: wrap;'>");
        for (JavaVersion v : JavaVersion.values()) {
            html.append("<div style='padding: 15px 25px; background: #f5f5f5; ")
                    .append("border-radius: 8px; border: 1px solid #e0e0e0;'>");
            html.append("<strong>").append(v.getDisplayName()).append("</strong>");
            html.append("</div>");
        }
        html.append("</div>");
        html.append("<hr style='margin: 30px auto; width: 60%; border-color: #e0e0e0;'>");
        html.append("<h3>Getting Started</h3>");
        html.append("<ol style='text-align: left; max-width: 400px; margin: 0 auto; line-height: 2;'>");
        html.append("<li>Select a Java version from the toolbar</li>");
        html.append("<li>Click <strong>OK</strong> to download the API index</li>");
        html.append("<li>Browse packages or search for classes</li>");
        html.append("<li>Press <strong>Ctrl+K</strong> to focus the search bar</li>");
        html.append("</ol>");
        html.append("</div>");
        html.append("</body></html>");
        webEngine.loadContent(html.toString());
    }

    private void checkAndPromptIndex() {
        if (currentVersion != null && !apiService.isVersionIndexed(currentVersion.getVersion())) {
            Platform.runLater(() -> {
                Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
                alert.setTitle("Download API Index");
                alert.setHeaderText("No index data for " + currentVersion.getDisplayName());
                alert.setContentText("Do you want to download the API index now?\n"
                        + "This requires an internet connection and may take a moment.");

                if (alert.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
                    startIndexing(currentVersion);
                }
            });
        }
    }

    private void showIndexPrompt(JavaVersion version) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Index Required");
        alert.setHeaderText("No index data for " + version.getDisplayName());
        alert.setContentText("Do you want to download the API index? "
                + "This requires an internet connection.");

        if (alert.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            startIndexing(version);
        }
    }

    private void startIndexing(JavaVersion version) {
        ProgressStage progressStage = new ProgressStage("Indexing " + version.getDisplayName());
        progressStage.show();

        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws Exception {
                apiService.indexVersion(version, msg -> Platform.runLater(() -> {
                    updateMessage(msg);
                    progressStage.updateStatus(msg);
                }));
                return null;
            }
        };

        task.setOnSucceeded(e -> {
            progressStage.close();
            loadPackages(version.getVersion());
            updateDbStatus();
            bottomStatusLabel.setText(version.getDisplayName() + " indexing complete!");
        });

        task.setOnFailed(e -> {
            progressStage.close();
            Throwable ex = task.getException();
            bottomStatusLabel.setText("Indexing failed: " + ex.getMessage());
            showError("Indexing Failed", ex.getMessage());
        });

        Thread thread = new Thread(task, "indexing-thread");
        thread.setDaemon(true);
        thread.start();
    }

    @FXML
    private void onRefreshIndex() {
        if (currentVersion == null) {
            return;
        }
        startIndexing(currentVersion);
    }

    @FXML
    private void onToggleFavorite() {
        if (selectedClass == null) {
            return;
        }
        String qualifiedName = selectedClass.getQualifiedName();
        String version = selectedClass.getVersion();

        if (apiService.isFavorite(qualifiedName, version)) {
            apiService.removeFavorite(qualifiedName, version);
        } else {
            apiService.addFavorite(qualifiedName, version, "default");
        }
        updateFavoriteButton();
    }

    private void updateFavoriteButton() {
        if (selectedClass == null) {
            favoriteButton.setText("☆");
            return;
        }
        boolean isFav = apiService.isFavorite(selectedClass.getQualifiedName(), selectedClass.getVersion());
        favoriteButton.setText(isFav ? "★" : "☆");
    }

    @FXML
    private void onShowFavorites() {
        List<FavoriteItem> favorites = apiService.getAllFavorites();
        if (favorites.isEmpty()) {
            showInfo("Favorites", "No favorites yet. Click ☆ to add a class to favorites.");
            return;
        }

        ObservableList<ApiClass> classes = FXCollections.observableArrayList();
        for (FavoriteItem fav : favorites) {
            ApiClass cls = apiService.getClassByQualifiedName(fav.getQualifiedName(), fav.getVersion());
            if (cls != null) {
                classes.add(cls);
            } else {
                cls = new ApiClass();
                cls.setQualifiedName(fav.getQualifiedName());
                cls.setVersion(fav.getVersion());
                int lastDot = fav.getQualifiedName().lastIndexOf('.');
                if (lastDot > 0) {
                    cls.setClassName(fav.getQualifiedName().substring(lastDot + 1));
                    cls.setPackageName(fav.getQualifiedName().substring(0, lastDot));
                } else {
                    cls.setClassName(fav.getQualifiedName());
                }
                classes.add(cls);
            }
        }
        classListView.setItems(classes);
        classListTitle.setText("★ Favorites");
        classListCount.setText(String.valueOf(classes.size()));
    }

    @FXML
    private void onOpenInBrowser() {
        if (selectedClass == null) {
            return;
        }
        String url = apiService.getClassUrl(selectedClass);
        if (hostServices != null) {
            hostServices.showDocument(url);
        }
    }

    @FXML
    private void onToggleTheme() {
        darkMode = !darkMode;
        applyTheme();
        if (selectedClass != null) {
            loadClassDetail(selectedClass);
        } else {
            showWelcomePage();
        }
    }

    @FXML
    private void onIncreaseFont() {
        fontSize = Math.min(fontSize + 2, 24);
        if (selectedClass != null) {
            loadClassDetail(selectedClass);
        }
    }

    @FXML
    private void onDecreaseFont() {
        fontSize = Math.max(fontSize - 2, 10);
        if (selectedClass != null) {
            loadClassDetail(selectedClass);
        }
    }

    @FXML
    private void onExit() {
        Platform.exit();
    }

    @FXML
    private void onAbout() {
        showInfo("About Java API Viewer",
                "Java API Multi-Version Viewer v1.0\n\n"
                        + "A desktop tool for browsing Java 8/11/17/21 API documentation.\n\n"
                        + "Built with JavaFX + SQLite + jsoup");
    }

    @FXML
    private void onShortcuts() {
        showInfo("Keyboard Shortcuts",
                "Ctrl+K  - Focus search bar\n"
                        + "Enter   - Execute search\n"
                        + "Escape  - Clear search\n"
                        + "Ctrl+Q  - Exit application");
    }

    private void applyTheme() {
        String stylesheet = darkMode
                ? getClass().getResource("/css/dark-theme.css").toExternalForm()
                : getClass().getResource("/css/light-theme.css").toExternalForm();

        if (detailContainer.getScene() != null) {
            detailContainer.getScene().getStylesheets().clear();
            detailContainer.getScene().getStylesheets().add(stylesheet);
        }
    }

    private void updateDbStatus() {
        StringBuilder sb = new StringBuilder("DB: ");
        for (JavaVersion v : JavaVersion.values()) {
            int count = apiService.isVersionIndexed(v.getVersion()) ? 1 : 0;
            sb.append(v.getDisplayName()).append(count > 0 ? " ✓" : " ✗").append("  ");
        }
        dbStatusLabel.setText(sb.toString().trim());
    }

    private String getTypeShortText(String type) {
        return switch (type) {
            case "interface" -> "I";
            case "enum" -> "E";
            case "annotation" -> "A";
            case "record" -> "R";
            default -> "C";
        };
    }

    private void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showInfo(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
