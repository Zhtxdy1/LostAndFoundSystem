package com.example.lostandfoundsystem.util;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class SceneUtil
{
    private static final String CSS_PATH = "/css/style.css";

    public static Scene loadScene(String fxmlPath) throws IOException
    {
        Parent root = FXMLLoader.load(
                SceneUtil.class.getResource(fxmlPath)
        );
        Scene scene = new Scene(root);
        scene.getStylesheets().add(
                SceneUtil.class.getResource(CSS_PATH).toExternalForm()
        );
        return scene;
    }

    public static void switchScene(Stage stage, String fxmlPath,
                                   String title, double width, double height) throws IOException
    {
        Scene scene = loadScene(fxmlPath);
        stage.setScene(scene);
        stage.setTitle(title);
        stage.setWidth(width);
        stage.setHeight(height);
        stage.setResizable(true);
        stage.centerOnScreen();
        stage.show();
    }
}