package com.example.lostandfoundsystem.launcher;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class HelloApplication extends Application
{
    @Override
    public void start(Stage stage) throws Exception
    {
        // 加载登录界面
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/fxml/login.fxml")
        );

        Parent root = loader.load();

        Scene scene = new Scene(root);
        // 加载 CSS 样式
        scene.getStylesheets().add(
                getClass().getResource("/css/style.css").toExternalForm()
        );

        stage.setTitle("校园失物招领系统 - 登录");
        stage.setScene(scene);
        stage.setWidth(718.0);
        stage.setHeight(584.0);
        stage.setResizable(true);
        stage.show();
    }

    public static void main(String[] args)
    {
        launch(args);
    }
}