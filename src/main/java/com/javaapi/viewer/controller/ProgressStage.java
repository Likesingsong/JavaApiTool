/**
 * Copyright (c) 2026 cloud_code. All rights reserved.
 *
 * ProgressStage - 索引进度对话框
 * 在API索引下载过程中显示进度状态信息。
 */
package com.javaapi.viewer.controller;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

public class ProgressStage {

    private final Stage stage;
    private final Label statusLabel;
    private final ProgressBar progressBar;

    public ProgressStage(String title) {
        stage = new Stage(StageStyle.UTILITY);
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setTitle(title);
        stage.setResizable(false);
        stage.setWidth(400);

        VBox root = new VBox(15);
        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(20));
        root.setStyle("-fx-background-color: white;");

        Label titleLabel = new Label(title);
        titleLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");

        progressBar = new ProgressBar();
        progressBar.setPrefWidth(350);
        progressBar.setProgress(-1);

        statusLabel = new Label("Initializing...");
        statusLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #666;");

        root.getChildren().addAll(titleLabel, progressBar, statusLabel);
        stage.setScene(new Scene(root));
    }

    public void show() {
        stage.show();
    }

    public void close() {
        stage.close();
    }

    public void updateStatus(String message) {
        statusLabel.setText(message);
    }

    public void setProgress(double progress) {
        progressBar.setProgress(progress);
    }
}
