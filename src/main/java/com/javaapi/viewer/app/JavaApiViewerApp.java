/**
 * Copyright (c) 2026 cloud_code. All rights reserved.
 *
 * JavaApiViewerApp - JavaFX应用入口类
 * 初始化主舞台、加载FXML布局、注入HostServices并应用主题样式。
 */
package com.javaapi.viewer.app;

import com.javaapi.viewer.controller.MainController;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class JavaApiViewerApp extends Application {

    @Override
    public void start(Stage primaryStage) throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/main.fxml"));
        Parent root = loader.load();

        MainController controller = loader.getController();
        controller.setHostServices(getHostServices());

        Scene scene = new Scene(root, 1800, 800);
        scene.getStylesheets().add(getClass().getResource("/css/light-theme.css").toExternalForm());

        primaryStage.setTitle("Java API Viewer - Multi-Version Documentation Browser");
        primaryStage.setScene(scene);
        primaryStage.setMinWidth(1200);
        primaryStage.setMinHeight(600);
        primaryStage.show();
    }
}
