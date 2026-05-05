/**
 * Copyright (c) 2026 cloud_code. All rights reserved.
 *
 * Main - 程序启动入口
 * 委托JavaApiViewerApp启动JavaFX应用。
 */
package com.javaapi.viewer;

import com.javaapi.viewer.app.JavaApiViewerApp;
import javafx.application.Application;

public class Main {

    public static void main(String[] args) {
        Application.launch(JavaApiViewerApp.class, args);
    }
}
