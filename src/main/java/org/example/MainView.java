package org.example;

import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;

import java.io.File;
import java.nio.file.Files;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class MainView {

    private TextArea inputTextArea;
    private ObservableList<ApproxResult> resultsList;
    private LineChart<Number, Number> lineChart;
    private TableView<ApproxResult> resultsTable;

    private Stage primaryStage;

    public void start(Stage stage) {
        this.primaryStage = stage;
        initializeComponents();

        BorderPane root = createRootLayout();

        Scene scene = new Scene(root, 1100, 750);
        stage.setScene(scene);
        stage.show();
    }

    private void initializeComponents() {
        inputTextArea = new TextArea();
        inputTextArea.setText("0.101 51.00\n0.8 38.23\n2.1 33.33\n3.11 31.55\n4.4 24.11\n5.11 20.11\n6.11 19.11\n8.11 15.55\n8.11 15.22");
        inputTextArea.setPrefRowCount(12);

        TextFormatter<String> textFormatter = new TextFormatter<>(change -> {
            String text = change.getText();
            if (text.contains(",")) {
                text = text.replace(",", ".");
                change.setText(text);
            }
            if (Pattern.compile("[0-9.\\s-]*").matcher(text).matches()) {
                String newFullText = change.getControlNewText();
                String[] parts = newFullText.split("\\s+");
                for (String part : parts) {
                    long minusCount = part.chars().filter(ch -> ch == '-').count();
                    boolean hasIllegalMinus = minusCount > 1 || (minusCount == 1 && !part.startsWith("-"));
                    boolean hasTooManyDots = part.chars().filter(ch -> ch == '.').count() > 1;
                    if (hasIllegalMinus || hasTooManyDots) {
                        return null;
                    }
                }
                return change;
            }
            return null;
        });
        inputTextArea.setTextFormatter(textFormatter);

        resultsList = FXCollections.observableArrayList();
        resultsTable = new TableView<>(resultsList);

        TableColumn<ApproxResult, String> nameCol = new TableColumn<>("Функция");
        nameCol.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleStringProperty(cellData.getValue().getName()));

        TableColumn<ApproxResult, Number> rmsCol = new TableColumn<>("СКО");
        rmsCol.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleDoubleProperty(cellData.getValue().getRms()));
        rmsCol.setCellFactory(col -> new TableCell<ApproxResult, Number>() {
            @Override
            protected void updateItem(Number item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) setText(null);
                else setText(String.format("%.4f", item.doubleValue()));
            }
        });

        TableColumn<ApproxResult, Number> r2Col = new TableColumn<>("R²");
        r2Col.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleDoubleProperty(cellData.getValue().getR2()));
        r2Col.setCellFactory(col -> new TableCell<ApproxResult, Number>() {
            @Override
            protected void updateItem(Number item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) setText(null);
                else setText(String.format("%.4f", item.doubleValue()));
            }
        });

        TableColumn<ApproxResult, String> msgCol = new TableColumn<>("Вывод");
        msgCol.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleStringProperty(cellData.getValue().getR2Message()));

        TableColumn<ApproxResult, Void> pearsonCol = new TableColumn<>("Коэффициент Пирсона");
        pearsonCol.setCellFactory(col -> new TableCell<ApproxResult, Void>() {
            private final Button btn = new Button("Показать r");
            {
                btn.setOnAction(e -> {
                    ApproxResult res = getTableView().getItems().get(getIndex());
                    if ("Линейная".equals(res.getName()) && res.getPearson() != null) {
                        showPearsonDialog(res.getPearson());
                    } else {
                        showWarning("Информация", "Коэффициент Пирсона рассчитывается только для линейной функции");
                    }
                });
            }
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : btn);
            }
        });

        TableColumn<ApproxResult, Void> detailsCol = new TableColumn<>("Значения");
        detailsCol.setCellFactory(col -> new TableCell<ApproxResult, Void>() {
            private final Button btn = new Button("Значения");
            {
                btn.setOnAction(e -> {
                    ApproxResult res = getTableView().getItems().get(getIndex());
                    showDetails(res);
                });
            }
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : btn);
            }
        });

        resultsTable.getColumns().addAll(nameCol, rmsCol, r2Col, msgCol, pearsonCol, detailsCol);
        resultsTable.setPrefHeight(200);

        NumberAxis xAxis = new NumberAxis();
        NumberAxis yAxis = new NumberAxis();
        lineChart = new LineChart<>(xAxis, yAxis);
        lineChart.setTitle("График аппроксимации");
        lineChart.setCreateSymbols(true);
        lineChart.setAnimated(false);
    }


    private BorderPane createRootLayout() {
        BorderPane root = new BorderPane();
        root.setPadding(new Insets(10));

        VBox leftPanel = new VBox(10);
        leftPanel.setPrefWidth(250);
        leftPanel.setStyle("-fx-background-color: #ffe4e6; -fx-padding: 10;");

        leftPanel.getChildren().add(new Label("x y"));
        leftPanel.getChildren().add(inputTextArea);

        leftPanel.getChildren().add(new Separator());

        root.setTop(createMenuBar());

        Button calculateBtn = new Button("Рассчитать");
        calculateBtn.setMaxWidth(Double.MAX_VALUE);
        calculateBtn.setStyle("-fx-background-color: #9b59b6; -fx-text-fill: white; -fx-font-weight: bold;");
        calculateBtn.setOnAction(e -> calculate());
        leftPanel.getChildren().add(calculateBtn);

        root.setLeft(leftPanel);

        VBox centerPanel = new VBox(10);
        centerPanel.setPadding(new Insets(0, 0, 0, 15));
        centerPanel.setStyle("-fx-background-color: #ffe4e6; -fx-padding: 10;");
        centerPanel.getChildren().addAll(lineChart, resultsTable);
        VBox.setVgrow(resultsTable, Priority.ALWAYS);

        root.setCenter(centerPanel);

        return root;
    }

    private void showPearsonDialog(Double pearson) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Коэффициент корреляции Пирсона");
        alert.setHeaderText("Линейная корреляция");
        alert.setContentText(String.format("Коэффициент Пирсона (r) = %.4f\n\n" +
                "Интерпретация:\n" +
                "|r| ≥ 0.9 - очень сильная связь\n" +
                "0.7 ≤ |r| < 0.9 - сильная связь\n" +
                "0.5 ≤ |r| < 0.7 - средняя связь\n" +
                "0.3 ≤ |r| < 0.5 - слабая связь\n" +
                "|r| < 0.3 - связь практически отсутствует", pearson));
        alert.showAndWait();
    }

    private void showDetails(ApproxResult res) {
        Stage dialog = new Stage();
        dialog.setTitle("Детали аппроксимации: " + res.getName());

        VBox vbox = new VBox(10);
        vbox.setPadding(new Insets(10));

        Label formulaLabel = new Label("Формула: " + res.getFormula());
        formulaLabel.setStyle("-fx-font-weight: bold;");

        TableView<PointMetrics> table = new TableView<>();
        ObservableList<PointMetrics> data = FXCollections.observableArrayList(res.getPointsData());
        table.setItems(data);

        TableColumn<PointMetrics, Number> xCol = new TableColumn<>("X");
        xCol.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleDoubleProperty(cellData.getValue().getX()));
        xCol.setCellFactory(col -> new TableCell<PointMetrics, Number>() {
            @Override
            protected void updateItem(Number item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) setText(null);
                else setText(String.format("%.4f", item.doubleValue()));
            }
        });

        TableColumn<PointMetrics, Number> yCol = new TableColumn<>("Y");
        yCol.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleDoubleProperty(cellData.getValue().getY()));
        yCol.setCellFactory(col -> new TableCell<PointMetrics, Number>() {
            @Override
            protected void updateItem(Number item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) setText(null);
                else setText(String.format("%.4f", item.doubleValue()));
            }
        });

        TableColumn<PointMetrics, Number> phiCol = new TableColumn<>("Φ(x)");
        phiCol.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleDoubleProperty(cellData.getValue().getPhi()));
        phiCol.setCellFactory(col -> new TableCell<PointMetrics, Number>() {
            @Override
            protected void updateItem(Number item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) setText(null);
                else setText(String.format("%.4f", item.doubleValue()));
            }
        });

        TableColumn<PointMetrics, Number> epsCol = new TableColumn<>("ε");
        epsCol.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleDoubleProperty(cellData.getValue().getEps()));
        epsCol.setCellFactory(col -> new TableCell<PointMetrics, Number>() {
            @Override
            protected void updateItem(Number item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) setText(null);
                else setText(String.format("%.4f", item.doubleValue()));
            }
        });

        table.getColumns().addAll(xCol, yCol, phiCol, epsCol);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(table, Priority.ALWAYS);

        vbox.getChildren().addAll(formulaLabel, table);

        Scene scene = new Scene(vbox, 450, 350);
        dialog.setScene(scene);
        dialog.show();
    }

    private void calculate() {
        try {
            String[] lines = inputTextArea.getText().trim().split("\\r?\\n");
            List<Point> points = new ArrayList<>();

            for (int i = 0; i < lines.length; i++) {
                String line = lines[i].trim();
                if (line.isEmpty()) continue;

                String cleanLine = line.replace(",", ".");
                String[] parts = cleanLine.split("\\s+");

                if (parts.length != 2) {
                    showError("Ошибка валидации",
                            String.format("В строке %d должно быть ровно два числа через пробел.\nТекст: \"%s\"", i + 1, line));
                    return;
                }

                double x, y;
                try {
                    x = Double.parseDouble(parts[0]);
                    y = Double.parseDouble(parts[1]);
                } catch (NumberFormatException e) {
                    showError("Ошибка валидации",
                            String.format("В строке %d введены буквы или недопустимые символы.\nТекст: \"%s\"", i + 1, line));
                    return;
                }

                points.add(new Point(x, y));
            }

            if (points.size() < 8 || points.size() > 12) {
                showWarning("Внимание", "Таблица должна содержать от 8 до 12 точек. Введено: " + points.size());
                return;
            }

            List<ApproxResult> results = new ArrayList<>();

            ApproxResult linear = MathLogic.linear(points);
            if (linear != null) results.add(linear);

            ApproxResult poly2 = MathLogic.poly2(points);
            if (poly2 != null) results.add(poly2);

            ApproxResult poly3 = MathLogic.poly3(points);
            if (poly3 != null) results.add(poly3);

            ApproxResult exp = MathLogic.expApprox(points);
            if (exp != null) results.add(exp);

            ApproxResult log = MathLogic.logApprox(points);
            if (log != null) results.add(log);

            ApproxResult pow = MathLogic.powApprox(points);
            if (pow != null) results.add(pow);

            results.sort(Comparator.comparingDouble(ApproxResult::getRms));

            resultsList.setAll(results);
            drawChart(points, results);

        } catch (Exception e) {
            showError("Ошибка расчетов", e.getMessage() != null ? e.getMessage() : "Проверьте правильность введенных данных.");
            e.printStackTrace();
        }
    }

    private void drawChart(List<Point> points, List<ApproxResult> results) {
        lineChart.getData().clear();

        XYChart.Series<Number, Number> dataSeries = new XYChart.Series<>();
        dataSeries.setName("Исходные данные");
        for (Point p : points) {
            dataSeries.getData().add(new XYChart.Data<>(p.x(), p.y()));
        }
        lineChart.getData().add(dataSeries);

        Platform.runLater(() -> {
            dataSeries.getNode().lookup(".chart-series-line").setStyle("-fx-stroke: transparent;");
            for (XYChart.Data<Number, Number> dataPoint : dataSeries.getData()) {
                if (dataPoint.getNode() != null) {
                    dataPoint.getNode().setStyle("-fx-background-color: #e74c3c; -fx-background-radius: 5px; -fx-padding: 5px;");
                }
            }
        });

        double minX = points.stream().mapToDouble(Point::x).min().orElse(0) - 0.5;
        double maxX = points.stream().mapToDouble(Point::x).max().orElse(10) + 0.5;
        double step = (maxX - minX) / 100.0;

        for (ApproxResult res : results) {
            XYChart.Series<Number, Number> series = new XYChart.Series<>();
            series.setName(res.getName());

            double x = minX;
            while (x <= maxX) {
                double finalX = x;
                double y;
                try {
                    y = res.getF().applyAsDouble(finalX);
                } catch (Exception e) {
                    y = Double.NaN;
                }
                if (Double.isFinite(y)) {
                    series.getData().add(new XYChart.Data<>(x, y));
                }
                x += step;
            }

            lineChart.getData().add(series);

            Platform.runLater(() -> {
                for (XYChart.Data<Number, Number> dataPoint : series.getData()) {
                    if (dataPoint.getNode() != null) {
                        dataPoint.getNode().setVisible(false);
                    }
                }
                series.getNode().lookup(".chart-series-line").setStyle("-fx-stroke-width: 2px;");
            });
        }
    }

    private void saveJson() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Сохранить");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("JSON", "*.json"));
        File file = fileChooser.showSaveDialog(primaryStage);
        if (file == null) return;

        try {
            StringBuilder sb = new StringBuilder();
            sb.append("{\n  \"results\": [\n");

            for (int i = 0; i < resultsList.size(); i++) {
                ApproxResult res = resultsList.get(i);
                String pointsJson = res.getPointsData().stream()
                        .map(p -> String.format(Locale.US, "{\"x\":%.6f,\"y\":%.6f,\"phi\":%.6f,\"eps\":%.6f}",
                                p.getX(), p.getY(), p.getPhi(), p.getEps()))
                        .collect(Collectors.joining(","));

                sb.append("    {\n");
                sb.append("      \"name\": \"").append(res.getName()).append("\",\n");
                sb.append("      \"formula\": \"").append(res.getFormula()).append("\",\n");
                sb.append("      \"rms\": ").append(String.format(Locale.US, "%.6f", res.getRms())).append(",\n");
                sb.append("      \"r2\": ").append(String.format(Locale.US, "%.6f", res.getR2())).append(",\n");
                sb.append("      \"pearson\": ").append(res.getPearson() != null ? String.format(Locale.US, "%.6f", res.getPearson()) : "null").append(",\n");
                sb.append("      \"points\": [").append(pointsJson).append("]\n");
                sb.append("    }");
                if (i < resultsList.size() - 1) sb.append(",");
                sb.append("\n");
            }

            sb.append("  ]\n}");

            Files.writeString(file.toPath(), sb.toString());
            showInformation("Успех", "Данные сохранены");
        } catch (Exception e) {
            showError("Ошибка", e.getMessage());
        }
    }

    private void loadJson() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Загрузить JSON");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("JSON", "*.json"));
        File file = fileChooser.showOpenDialog(primaryStage);
        if (file == null) return;

        try {
            String text = Files.readString(file.toPath());

            java.util.regex.Matcher xMatcher = Pattern.compile("\"x\"\\s*:\\s*\\[(.*?)\\]", Pattern.DOTALL).matcher(text);
            java.util.regex.Matcher yMatcher = Pattern.compile("\"y\"\\s*:\\s*\\[(.*?)\\]", Pattern.DOTALL).matcher(text);

            if (xMatcher.find() && yMatcher.find()) {
                String[] xStrs = xMatcher.group(1).split(",");
                String[] yStrs = yMatcher.group(1).split(",");

                StringBuilder newText = new StringBuilder();
                for (int i = 0; i < xStrs.length && i < yStrs.length; i++) {
                    double x = Double.parseDouble(xStrs[i].trim());
                    double y = Double.parseDouble(yStrs[i].trim());
                    newText.append(x).append(" ").append(y).append("\n");
                }

                inputTextArea.setText(newText.toString());
                calculate();
            } else {
                showError("Ошибка формата", "В JSON нет ключей x и y в нужном формате");
            }
        } catch (Exception e) {
            showError("Ошибка чтения", e.getMessage() != null ? e.getMessage() : "Неверный файл");
        }
    }

    private void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showWarning(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showInformation(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private MenuBar createMenuBar() {
        MenuBar menuBar = new MenuBar();

        Menu fileMenu = new Menu("Файл");

        MenuItem saveItem = new MenuItem("Сохранить");
        saveItem.setOnAction(e -> saveJson());

        MenuItem loadItem = new MenuItem("Загрузить");
        loadItem.setOnAction(e -> loadJson());

        SeparatorMenuItem separator = new SeparatorMenuItem();

        fileMenu.getItems().addAll(saveItem, loadItem, separator);

        menuBar.getMenus().addAll(fileMenu);

        return menuBar;
    }
}