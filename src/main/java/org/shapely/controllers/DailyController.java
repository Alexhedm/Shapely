package org.shapely.controllers;
import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.*;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.transform.Scale;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.jetbrains.annotations.NotNull;
import org.shapely.db.DailyConstraint;
import org.shapely.db.DailyResponse;
import org.shapely.db.DailyService;
import org.shapely.utils.LanguageManager;
import org.shapely.utils.Strings;
import javax.imageio.ImageIO;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.Executors;
import java.awt.image.BufferedImage;

public class DailyController {

    private static final int BUFFER_WIDTH = 1920;
    private static final int BUFFER_HEIGHT = 1080;
    private final Scale zoomScale = new Scale(1, 1);
    public Button exit;
    private double zoom = 1.0;
    private boolean panning = false;
    private double panStartX;
    private double panStartY;
    private double panNodeStartX;
    private double panNodeStartY;
    private final int[] pixels = new int[BUFFER_WIDTH * BUFFER_HEIGHT];
    private String dailySubject;

    @FXML private Canvas canvas;
    @FXML private Canvas previewCanvas;
    @FXML private StackPane canvasContainer;
    @FXML private Button finishButton;
    @FXML private ColorPicker colorPicker;
    @FXML private TextField brushSizeField;
    @FXML private MenuItem pencilMenu;
    @FXML private MenuItem penMenu;
    @FXML private MenuItem brushMenu;
    @FXML private Button sprayButton;
    @FXML private Button eraserButton;
    @FXML private Button fillButton;
    @FXML private StackPane overlayBox;
    @FXML private VBox constraintBox;
    @FXML private Label subjectLabel;
    @FXML private MenuButton penToolsMenu;
    @FXML private MenuButton shapesMenu;
    @FXML private MenuButton brushSizeMenu;
    @FXML private MenuItem rectangleMenu;
    @FXML private MenuItem circleMenu;
    @FXML private MenuItem triangleMenu;
    @FXML private Button clearCanvasButton;
    @FXML private Button applyBrushSizeButton;
    @FXML private HBox colorPalette;
    @FXML private javafx.scene.Group canvasGroup;

    private GraphicsContext gc;
    private GraphicsContext pg;
    private enum Tool { PENCIL, PEN, BRUSH, SPRAY, RECTANGLE, CIRCLE, TRIANGLE, ERASER, FILL }
    private Tool currentTool = Tool.PENCIL;
    private double startX, startY;
    private double prevX, prevY;
    private int brushSize = 2; // interpreted as diameter from UI
    private final Random random = new Random();
    private final Set<String> allowedTools = new HashSet<>();
    private final Set<String> allowedShapes = new HashSet<>();
    private final List<Color> allowedColors = new ArrayList<>();
    private Integer forcedThickness = null;
    private static final int MAX_UNDO = 25;
    private final Deque<int[]> undoStack = new ArrayDeque<>();
    private boolean shapeConstraintPresent = false;


    @FXML public void initialize() {

        canvas.widthProperty().bind(canvasContainer.widthProperty());
        canvas.heightProperty().bind(canvasContainer.heightProperty());
        previewCanvas.widthProperty().bind(canvasContainer.widthProperty());
        previewCanvas.heightProperty().bind(canvasContainer.heightProperty());

        gc = canvas.getGraphicsContext2D();
        pg = previewCanvas.getGraphicsContext2D();

        for (int i = 0; i < pixels.length; i++) {
            pixels[i] = argb(Color.WHITE);
        }
        applyStrings();

        canvas.widthProperty().addListener(_ -> redrawBuffer());
        canvas.heightProperty().addListener(_ -> redrawBuffer());

        colorPicker.setValue(Color.BLACK);
        gc.setStroke(Color.BLACK);
        gc.setLineWidth(2);

        previewCanvas.addEventHandler(MouseEvent.MOUSE_PRESSED, this::onMousePressed);
        previewCanvas.addEventHandler(MouseEvent.MOUSE_DRAGGED, this::onMouseDragged);
        previewCanvas.addEventHandler(MouseEvent.MOUSE_RELEASED, this::onMouseReleased);
        brushSizeField.setOnAction(_ -> applyBrushSize());
        brushSizeField.focusedProperty().addListener((_, _, newV) -> {
            if (!newV) applyBrushSize();
        });

        canvasContainer.addEventFilter(
                javafx.scene.input.ScrollEvent.SCROLL,
                this::handleZoom
        );
        setupUndoShortcut();

        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                String lang = LanguageManager.getCurrentLangCode();
                DailyResponse resp = DailyService.fetchDailyResponse(lang);
                if (resp != null) {
                    Platform.runLater(() -> applyDailyConstraints(resp));
                }
            } catch (Exception ex) {
                ex.printStackTrace();
            }
            canvasGroup.getTransforms().add(zoomScale);
        });
    }

    private boolean isShapeTool(Tool t) {
        return t == Tool.RECTANGLE || t == Tool.CIRCLE || t == Tool.TRIANGLE;
    }

    private void applyStrings() {

        penToolsMenu.setText(Strings.get("penTools"));
        shapesMenu.setText(Strings.get("shapes"));
        brushSizeMenu.setText(Strings.get("brushSize"));

        pencilMenu.setText(Strings.get("pencil"));
        penMenu.setText(Strings.get("pen"));
        brushMenu.setText(Strings.get("brush"));
        sprayButton.setText(Strings.get("spray"));

        rectangleMenu.setText(Strings.get("rectangle"));
        circleMenu.setText(Strings.get("circle"));
        triangleMenu.setText(Strings.get("triangle"));

        eraserButton.setText(Strings.get("eraser"));
        fillButton.setText(Strings.get("fill"));

        applyBrushSizeButton.setText(Strings.get("apply"));
        clearCanvasButton.setText(Strings.get("clearCanvas"));
        finishButton.setText(Strings.get("finish"));
        exit.setText(Strings.get("exit"));
    }

    private void putPixel(int x, int y, int argb) {
        if (x < 0 || x >= BUFFER_WIDTH || y < 0 || y >= BUFFER_HEIGHT) return;
        pixels[y * BUFFER_WIDTH + x] = argb;
    }

    private int getPixel(int x, int y) {
        if (x < 0 || x >= BUFFER_WIDTH || y < 0 || y >= BUFFER_HEIGHT) return 0;
        return pixels[y * BUFFER_WIDTH + x];
    }

    private void redrawBuffer() {
        javafx.scene.image.WritableImage img = new javafx.scene.image.WritableImage(BUFFER_WIDTH, BUFFER_HEIGHT);
        img.getPixelWriter().setPixels(
                0, 0,
                BUFFER_WIDTH, BUFFER_HEIGHT,
                javafx.scene.image.PixelFormat.getIntArgbInstance(),
                pixels,
                0,
                BUFFER_WIDTH
        );

        double w = canvas.getWidth();
        double h = canvas.getHeight();

        gc.drawImage(img, 0, 0, w, h);
    }

    private void onMousePressed(@NotNull MouseEvent e) {
        if (isShapeTool(currentTool) && !isShapeAllowed(currentTool)) {
            clearPreview();
            return;
        }

        pushUndoState();
        double lastX;
        startX = lastX = e.getX();
        double lastY;
        startY = lastY = e.getY();
        prevX = lastX;
        prevY = lastY;

        if (e.isShiftDown() && e.isSecondaryButtonDown()) {
            panning = true;

            panStartX = e.getSceneX();
            panStartY = e.getSceneY();

            panNodeStartX = canvasGroup.getTranslateX();
            panNodeStartY = canvasGroup.getTranslateY();

            e.consume();
            return;
        }

        if (currentTool == Tool.FILL) {
            floodFill(toBufX(startX), toBufY(startY), argb(colorPicker.getValue()));
            redrawBuffer();
            return;
        }

        clearPreview();

        if (currentTool == Tool.BRUSH) {
            drawBrushBlob(startX, startY);
            redrawBuffer();
        }
        if (currentTool == Tool.ERASER) {
            eraseAt(startX, startY);
            redrawBuffer();
        }
    }

    private void onMouseDragged(@NotNull MouseEvent e) {
        double x = e.getX();
        double y = e.getY();
        if (isShapeTool(currentTool) && !isShapeAllowed(currentTool)) {
            clearPreview();
            return;
        }

        if (panning) {
            double dx = e.getSceneX() - panStartX;
            double dy = e.getSceneY() - panStartY;

            canvasGroup.setTranslateX(panNodeStartX + dx);
            canvasGroup.setTranslateY(panNodeStartY + dy);

            e.consume();
            return;
        }

        switch (currentTool) {

            case PENCIL -> {
                // Pencil now respects brushSize (uses diameter from UI)
                int radius = Math.max(1, brushSize / 2);
                drawLine(prevX, prevY, x, y, argb(colorPicker.getValue()), radius);
                redrawBuffer();
            }

            case PEN -> {
                double dxp = x - prevX;
                double dyp = y - prevY;
                double angle = Math.atan2(dyp, dxp);
                double angleFactor = Math.abs(Math.sin(angle));

                double width = brushSize + brushSize * 1.2 * angleFactor; // width interpreted as diameter
                int radius = Math.max(1, (int) (width / 2.0));
                drawLine(prevX, prevY, x, y, argb(colorPicker.getValue()), radius);
                redrawBuffer();
            }

            case BRUSH -> {
                drawBrushBlob(x, y);
                redrawBuffer();
            }

            case SPRAY -> {
                spray(x, y);
                redrawBuffer();
            }

            case ERASER -> {
                eraseAt(x, y);
                redrawBuffer();
            }
            case RECTANGLE, CIRCLE, TRIANGLE -> renderPreview(x, y);
        }
        prevX = x;
        prevY = y;
    }


    private void onMouseReleased(@NotNull MouseEvent e) {
        double x = e.getX(), y = e.getY();

        if (isShapeTool(currentTool) && !isShapeAllowed(currentTool)) {
            clearPreview();
            return;
        }

        if (panning) {
            panning = false;
            e.consume();
            return;
        }

        switch (currentTool) {

            case RECTANGLE -> {
                clearPreview();
                drawRectangle(startX, startY, x, y);
                redrawBuffer();
            }

            case CIRCLE -> {
                clearPreview();
                drawCircle(startX, startY, x, y);
                redrawBuffer();
            }

            case TRIANGLE -> {
                clearPreview();
                drawTriangle(startX, startY, x, y);
                redrawBuffer();
            }
        }
    }

    private int toBufX(double x) {
        return (int) (x / canvas.getWidth() * BUFFER_WIDTH);
    }

    private int toBufY(double y) {
        return (int) (y / canvas.getHeight() * BUFFER_HEIGHT);
    }

    private void floodFill(int sx, int sy, int replacement) {
        int target = getPixel(sx, sy);
        if (target == replacement) return;

        ArrayDeque<int[]> queue = new ArrayDeque<>();
        queue.add(new int[]{sx, sy});

        while (!queue.isEmpty()) {
            int[] p = queue.remove();
            int x = p[0], y = p[1];

            if (x < 0 || x >= BUFFER_WIDTH || y < 0 || y >= BUFFER_HEIGHT) continue;
            if (getPixel(x, y) != target) continue;

            putPixel(x, y, replacement);

            queue.add(new int[]{x + 1, y});
            queue.add(new int[]{x - 1, y});
            queue.add(new int[]{x, y + 1});
            queue.add(new int[]{x, y - 1});
        }
    }

    private int argb(Color c) {
        int a = (int) (c.getOpacity() * 255);
        int r = (int) (c.getRed() * 255);
        int g = (int) (c.getGreen() * 255);
        int b = (int) (c.getBlue() * 255);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private void drawLine(double x1, double y1, double x2, double y2, int argb, int radius) {
        int sx = toBufX(x1), sy = toBufY(y1);
        int ex = toBufX(x2), ey = toBufY(y2);

        int dx = Math.abs(ex - sx), dy = Math.abs(ey - sy);
        int sxSign = sx < ex ? 1 : -1;
        int sySign = sy < ey ? 1 : -1;
        int err = dx - dy;

        while (true) {
            drawCirclePixels(sx, sy, radius, argb);

            if (sx == ex && sy == ey) break;

            int e2 = 2 * err;
            if (e2 > -dy) { err -= dy; sx += sxSign; }
            if (e2 < dx) { err += dx; sy += sySign; }
        }
    }

    private void drawCirclePixels(int cx, int cy, int r, int argb) {
        int r2 = r * r;
        for (int dy = -r; dy <= r; dy++) {
            int yy = cy + dy;
            if (yy < 0 || yy >= BUFFER_HEIGHT) continue;
            for (int dx = -r; dx <= r; dx++) {
                int xx = cx + dx;
                if (xx < 0 || xx >= BUFFER_WIDTH) continue;
                if (dx * dx + dy * dy <= r2) {
                    putPixel(xx, yy, argb);
                }
            }
        }
    }

    private void blendPixel(int x, int y, int srcARGB) {
        if (x < 0 || x >= BUFFER_WIDTH || y < 0 || y >= BUFFER_HEIGHT) return;

        int dst = getPixel(x, y);

        int sa = (srcARGB >> 24) & 0xFF;
        int sr = (srcARGB >> 16) & 0xFF;
        int sg = (srcARGB >> 8) & 0xFF;
        int sb = srcARGB & 0xFF;

        int da = (dst >> 24) & 0xFF;
        int dr = (dst >> 16) & 0xFF;
        int dg = (dst >> 8) & 0xFF;
        int db = dst & 0xFF;

        double a_s = sa / 255.0;
        double a_d = da / 255.0;

        double a_out = a_s + a_d * (1.0 - a_s);
        if (a_out <= 0.0) {
            putPixel(x, y, 0);
            return;
        }

        double r_out = (sr * a_s + dr * a_d * (1.0 - a_s)) / a_out;
        double g_out = (sg * a_s + dg * a_d * (1.0 - a_s)) / a_out;
        double b_out = (sb * a_s + db * a_d * (1.0 - a_s)) / a_out;

        int ia = (int) Math.round(a_out * 255.0);
        int ir = Math.min(255, Math.max(0, (int) Math.round(r_out)));
        int ig = Math.min(255, Math.max(0, (int) Math.round(g_out)));
        int ib = Math.min(255, Math.max(0, (int) Math.round(b_out)));

        int out = (ia << 24) | (ir << 16) | (ig << 8) | ib;
        putPixel(x, y, out);
    }

    private void drawBrushBlob(double x, double y) {
        Color c = colorPicker.getValue();
        int px = toBufX(x), py = toBufY(y);
        int pxPrev = toBufX(prevX), pyPrev = toBufY(prevY);

        int bristles = Math.max(8, brushSize / 2);

        for (int i = 0; i < bristles; i++) {
            if (random.nextDouble() < 0.28) continue;
            int ox = (int)((random.nextDouble() - 0.5) * brushSize);
            int oy = (int)((random.nextDouble() - 0.5) * brushSize);
            int halfW = Math.max(1, brushSize / 14); // thickness
            double alpha = 0.30 + random.nextDouble() * 0.30;
            int col = argb(new Color(c.getRed(), c.getGreen(), c.getBlue(), alpha));
            drawFastRectLine(
                    pxPrev + ox, pyPrev + oy,
                    px + ox,     py + oy,
                    halfW,
                    col
            );
        }
    }

    private void pushUndoState() {
        if (undoStack.size() >= MAX_UNDO) {
            undoStack.removeFirst();
        }
        undoStack.addLast(Arrays.copyOf(pixels, pixels.length));
    }

    private void setupUndoShortcut() {
        canvasContainer.sceneProperty().addListener((_, _, newScene) -> {
            if (newScene == null) return;

            newScene.setOnKeyPressed(e -> {
                if (e.isControlDown() && e.getCode() == javafx.scene.input.KeyCode.Z) {
                    undo();
                    e.consume();
                }
            });
        });
    }

    private void undo() {
        if (undoStack.isEmpty()) return;
        int[] prev = undoStack.removeLast();
        System.arraycopy(prev, 0, pixels, 0, pixels.length);
        redrawBuffer();
    }

    private void drawFastRectLine(int x1, int y1, int x2, int y2, int halfWidth, int col) {
        int dx = Math.abs(x2 - x1);
        int dy = Math.abs(y2 - y1);

        int sx = x1 < x2 ? 1 : -1;
        int sy = y1 < y2 ? 1 : -1;

        int err = dx - dy;

        while (true) {

            for (int w = -halfWidth; w <= halfWidth; w++) {
                putPixel(x1 + w, y1 + w, col);

                if (random.nextDouble() < 0.12) {
                    blendPixel(x1 + w, y1 + w, col);
                }
            }

            if (x1 == x2 && y1 == y2) break;

            int e2 = 2 * err;
            if (e2 > -dy) { err -= dy; x1 += sx; }
            if (e2 < dx) { err += dx; y1 += sy; }
        }
    }

    private void spray(double x, double y) {
        int px = toBufX(x), py = toBufY(y);
        int col = argb(colorPicker.getValue());
        int particles = Math.max(10, brushSize * 8);
        double spread = Math.max(6.0, brushSize * 2.0);

        for (int i = 0; i < particles; i++) {
            int ox = (int) Math.round(random.nextGaussian() * spread);
            int oy = (int) Math.round(random.nextGaussian() * spread);
            putPixel(px + ox, py + oy, col);
        }
    }

    private void eraseAt(double x, double y) {
        int px = toBufX(x), py = toBufY(y);
        int radius = Math.max(1, brushSize / 2);
        // eraser remains hard (erase to white)
        drawCirclePixels(px, py, radius, argb(Color.WHITE));
    }

    private void clearPreview() {
        pg.clearRect(0, 0, previewCanvas.getWidth(), previewCanvas.getHeight());
    }

    private void renderPreview(double x, double y) {
        clearPreview();
        pg.setStroke(colorPicker.getValue());
        pg.setLineWidth(Math.max(1, brushSize / 2.0)); // preview line width roughly matches brushSize

        switch (currentTool) {

            case RECTANGLE -> {
                pg.strokeRect(Math.min(startX, x), Math.min(startY, y),
                        Math.abs(x - startX), Math.abs(y - startY));
            }

            case CIRCLE -> {
                double rx = Math.abs(x - startX);
                double ry = Math.abs(y - startY);
                pg.strokeOval(startX - rx, startY - ry, rx * 2, ry * 2);
            }

            case TRIANGLE -> {
                double[] xs = { startX, x, startX - (x - startX) };
                double[] ys = { startY, y, y };
                pg.strokePolygon(xs, ys, 3);
            }
        }
    }

    private void drawRectangle(double x1, double y1, double x2, double y2) {
        int col = argb(colorPicker.getValue());
        int radius = Math.max(1, brushSize / 2);

        int sx = toBufX(Math.min(x1, x2));
        int sy = toBufY(Math.min(y1, y2));
        int ex = toBufX(Math.max(x1, x2));
        int ey = toBufY(Math.max(y1, y2));

        drawLineBuf(sx, sy, ex, sy, col, radius);
        drawLineBuf(ex, sy, ex, ey, col, radius);
        drawLineBuf(ex, ey, sx, ey, col, radius);
        drawLineBuf(sx, ey, sx, sy, col, radius);
    }

    private void drawCircle(double cx, double cy, double mx, double my) {
        int col = argb(colorPicker.getValue());
        int radius = Math.max(1, brushSize / 2);

        int cxB = toBufX(cx), cyB = toBufY(cy);
        int rx = Math.abs(toBufX(mx) - cxB);
        int ry = Math.abs(toBufY(my) - cyB);
        int steps = Math.max(32, (int)Math.hypot(rx, ry) * 3);

        // sample points around ellipse and connect them with line stamping
        int prevX = cxB + rx;
        int prevY = cyB;
        for (int i = 1; i <= steps; i++) {
            double theta = 2.0 * Math.PI * i / steps;
            int nx = cxB + (int)Math.round(rx * Math.cos(theta));
            int ny = cyB + (int)Math.round(ry * Math.sin(theta));
            drawLineBuf(prevX, prevY, nx, ny, col, radius);
            prevX = nx; prevY = ny;
        }
    }

    private void drawTriangle(double x1, double y1, double x2, double y2) {
        int col = argb(colorPicker.getValue());
        int radius = Math.max(1, brushSize / 2);

        int bx1 = toBufX(x1), by1 = toBufY(y1);
        int bx2 = toBufX(x2), by2 = toBufY(y2);
        int bx3 = toBufX(x1 - (x2 - x1)), by3 = toBufY(y2);

        drawLineBuf(bx1, by1, bx2, by2, col, radius);
        drawLineBuf(bx2, by2, bx3, by3, col, radius);
        drawLineBuf(bx3, by3, bx1, by1, col, radius);
    }

    private void drawLineBuf(int x1, int y1, int x2, int y2, int col, int radius) {

        int dx = Math.abs(x2 - x1);
        int dy = Math.abs(y2 - y1);

        int sx = x1 < x2 ? 1 : -1;
        int sy = y1 < y2 ? 1 : -1;

        int err = dx - dy;

        while (true) {
            drawCirclePixels(x1, y1, radius, col);

            if (x1 == x2 && y1 == y2) break;

            int e2 = 2 * err;
            if (e2 > -dy) { err -= dy; x1 += sx; }
            if (e2 < dx) { err += dx; y1 += sy; }
        }
    }

    @FXML private void setPencilTool() {
        if (isToolAllowed(Tool.PENCIL)) currentTool = Tool.PENCIL;
    }
    @FXML private void setPenTool() {
        if (isToolAllowed(Tool.PEN)) currentTool = Tool.PEN;
    }
    @FXML private void setBrushTool() {
        if (isToolAllowed(Tool.BRUSH)) currentTool = Tool.BRUSH;
    }
    @FXML private void setSprayTool() {
        if (isToolAllowed(Tool.SPRAY)) currentTool = Tool.SPRAY;
    }
    @FXML private void setRectangleTool() {
        if (isShapeAllowed(Tool.RECTANGLE)) currentTool = Tool.RECTANGLE;
    }
    @FXML private void setCircleTool() {
        if (isShapeAllowed(Tool.CIRCLE)) currentTool = Tool.CIRCLE;
    }
    @FXML private void setTriangleTool() {
        if (isShapeAllowed(Tool.TRIANGLE)) currentTool = Tool.TRIANGLE;
    }
    @FXML private void setEraserTool() {
        if (isToolAllowed(Tool.ERASER)) currentTool = Tool.ERASER;
    }
    @FXML private void setFillTool() {
        if (isToolAllowed(Tool.FILL)) currentTool = Tool.FILL;
    }

    @FXML
    private void applyBrushSize() {
        try {
            int v = Integer.parseInt(brushSizeField.getText());
            if (v < 1) v = 1;
            if (v > 128) v = 128;
            // If forcedThickness present, ignore UI input and keep forced value
            if (forcedThickness != null) {
                brushSize = forcedThickness;
                brushSizeField.setText(String.valueOf(forcedThickness));
            } else {
                brushSize = v;
            }
        } catch (Exception ignored) {}
    }

    @FXML
    private void handleClearCanvas() {
        pushUndoState();
        for (int i = 0; i < pixels.length; i++) pixels[i] = argb(Color.WHITE);
        redrawBuffer();
    }

    private void handleZoom(@NotNull javafx.scene.input.ScrollEvent e) {
        if (e.getDeltaY() == 0) return;

        double factor = (e.getDeltaY() > 0) ? 1.1 : 1 / 1.1;

        double newZoom = zoom * factor;
        newZoom = Math.max(0.25, Math.min(4.0, newZoom));
        zoom = newZoom;

        // Mouse position relative to the group
        double mouseX = e.getX();
        double mouseY = e.getY();

        // Set pivot BEFORE scaling
        zoomScale.setPivotX(mouseX);
        zoomScale.setPivotY(mouseY);

        zoomScale.setX(zoom);
        zoomScale.setY(zoom);

        e.consume();
    }
    @FXML
    private void handleFinish() throws IOException {
        goHome();
    }
    @FXML
    private void saveCanvasAsPng() {

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(Strings.get("saveTitle"));
        alert.setHeaderText(Strings.get("saveConfirm"));
        alert.setContentText(Strings.get("saveInfo"));

        ButtonType saveBtn = new ButtonType(Strings.get("save"));
        ButtonType dontSaveBtn = new ButtonType(Strings.get("dontSave"));

        alert.getButtonTypes().setAll(saveBtn, dontSaveBtn);

        Optional<ButtonType> result = alert.showAndWait();

        // User chose not to save
        if (result.isEmpty() || result.get() == dontSaveBtn) {
            return;
        }

        try {
            Path galleryDir = Paths.get(
                    System.getProperty("user.home"),
                    ".shapely",
                    "dailies"
            );
            Files.createDirectories(galleryDir);

            // ---- One save per day ----
            String today = java.time.LocalDate.now().toString();

            // Replace this with your actual subject source
            String subject = dailySubject
                    .replaceAll("[^a-zA-Z0-9_-]", "_");

            String fileName = today + "_" + subject + ".png";
            Path file = galleryDir.resolve(fileName);

            // If today's daily already exists → do nothing
            if (Files.exists(file)) {
                Alert info = new Alert(
                        Alert.AlertType.INFORMATION,
                        Strings.get("dailyAlreadySaved")
                );
                info.showAndWait();
                return;
            }

            //snapshot canvas exactly as seen to prevent colour distortion
            int w = (int) canvas.getWidth();
            int h = (int) canvas.getHeight();

            WritableImage snapshot = new WritableImage(w, h);
            canvas.snapshot(null, snapshot);

            PixelReader pr = snapshot.getPixelReader();

            BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);

            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    img.setRGB(x, y, pr.getArgb(x, y));
                }
            }

            ImageIO.write(img, "png", file.toFile());

        } catch (Exception ex) {
            ex.printStackTrace();
            Alert err = new Alert(
                    Alert.AlertType.ERROR,
                    Strings.get("saveFailed")
            );
            err.showAndWait();
        }
    }




    @FXML
    private void goHome() throws IOException {

        Parent root = FXMLLoader.load(
                Objects.requireNonNull(getClass().getResource("/org/shapely/home.fxml"))
        );

        Stage stage = (Stage) canvas.getScene().getWindow();

        Scene oldScene = stage.getScene();
        Scene newScene = new Scene(
                root,
                oldScene.getWidth(),
                oldScene.getHeight()
        );

        stage.setScene(newScene);
        stage.show();
        stage.setTitle("Shapely");
    }
    @NotNull
    private Label createConstraintLabel(String text) {
        Label lbl = new Label(text);
        lbl.setOpacity(0);
        lbl.setMaxWidth(600);
        lbl.setWrapText(true);
        lbl.setStyle("""
        -fx-font-size: 16px;
        -fx-text-fill: #222;
        -fx-background-color: rgba(255,255,255,0.95);
        -fx-padding: 10 16 10 16;
        -fx-background-radius: 10;
    """);
        return lbl;
    }

    private void showConstraintsAnimated(List<DailyConstraint> constraints) {

        if (constraints == null || constraints.isEmpty()) {
            overlayBox.setOpacity(0);
            return;
        }

        constraintBox.getChildren().clear();
        overlayBox.setOpacity(1);

        SequentialTransition sequence = new SequentialTransition();

        for (DailyConstraint c : constraints) {

            // Prefer localized label if available, fallback to raw description
            String text = c.description != null
                    ? c.description
                    : c.type;

            Label lbl = createConstraintLabel(text);
            constraintBox.getChildren().add(lbl);

            FadeTransition fadeIn = new FadeTransition(Duration.millis(250), lbl);
            fadeIn.setFromValue(0);
            fadeIn.setToValue(1);

            PauseTransition hold = new PauseTransition(Duration.millis(400));

            sequence.getChildren().addAll(fadeIn, hold);
        }

        PauseTransition linger = new PauseTransition(Duration.seconds(1));
        sequence.getChildren().add(linger);

        FadeTransition fadeOut = new FadeTransition(Duration.millis(400), overlayBox);
        fadeOut.setFromValue(1);
        fadeOut.setToValue(0);

        sequence.setOnFinished(_ -> fadeOut.play());
        sequence.play();
    }

    private void applyDailyConstraints(DailyResponse resp) {
        allowedTools.clear();
        allowedShapes.clear();
        allowedColors.clear();
        forcedThickness = null;
        shapeConstraintPresent = false;

        if (resp == null || resp.data == null || resp.data.constraints == null) {
            enforceUIRestrictions();
            return;
        }

        for (DailyConstraint c : resp.data.constraints) {
            if (c.type == null || c.payload == null) continue;

            switch (c.type) {

                case "toolLimit" -> {
                    c.payload.getAsJsonArray().forEach(el ->
                            allowedTools.add(el.getAsString().toLowerCase())
                    );
                }

                case "shapeLimit" -> {
                    shapeConstraintPresent = true;
                    c.payload.getAsJsonArray().forEach(el ->
                            allowedShapes.add(el.getAsString().toLowerCase())
                    );
                }

                case "colorset" -> {
                    c.payload.getAsJsonArray().forEach(el ->
                            allowedColors.add(Color.web(el.getAsString()))
                    );
                }

                case "thickness" -> {
                    forcedThickness = c.payload.getAsJsonArray().get(0).getAsInt();
                    brushSize = forcedThickness;
                    brushSizeField.setText(String.valueOf(forcedThickness));
                }

                case "toolShapeCombo" -> {
                    String tool = c.payload.getAsJsonArray().get(0).getAsString().toLowerCase();
                    String shape = c.payload.getAsJsonArray().get(1).getAsString().toLowerCase();
                    allowedTools.add(tool);
                    allowedShapes.add(shape);
                }
            }
        }

        if (!allowedColors.isEmpty()
                && allowedTools.isEmpty()
                && allowedShapes.isEmpty()) {
            allowedTools.add("pencil");
        }

        System.out.println("Constraints received:");
        resp.data.constraints.forEach(c ->
                System.out.println(c.type + " -> " + c.payload)
        );
        dailySubject = resp.data.subject;
        subjectLabel.setText(resp.data.subject.toUpperCase());

        overlayBox.setOpacity(1);
        showConstraintsAnimated(resp.data.constraints);

        enforceUIRestrictions();
    }


    private void enforceUIRestrictions() {
        // Tools
        boolean toolRestricted = !allowedTools.isEmpty();
        pencilMenu.setDisable(toolRestricted && !allowedTools.contains("pencil"));
        penMenu.setDisable(toolRestricted && !allowedTools.contains("pen"));
        brushMenu.setDisable(toolRestricted && !allowedTools.contains("brush"));
        sprayButton.setDisable(toolRestricted && !allowedTools.contains("spray"));
        eraserButton.setDisable(toolRestricted && !allowedTools.contains("eraser"));
        fillButton.setDisable(toolRestricted && !allowedTools.contains("fill"));

        // Shapes
        boolean shapesAllowed =
                !shapeConstraintPresent || !allowedShapes.isEmpty();

        rectangleMenu.setDisable(!shapesAllowed || !allowedShapes.contains("rectangle"));
        circleMenu.setDisable(!shapesAllowed || !allowedShapes.contains("circle"));
        triangleMenu.setDisable(!shapesAllowed || !allowedShapes.contains("triangle"));

        // Thickness
        if (forcedThickness != null) {
            brushSizeField.setDisable(true);
            brushSize = forcedThickness;
            brushSizeField.setText(String.valueOf(forcedThickness));
        } else {
            brushSizeField.setDisable(false);
        }

        // Colors
        colorPalette.getChildren().clear();
        if (!allowedColors.isEmpty()) {
            colorPicker.setDisable(true);

            for (Color c : allowedColors) {
                Button sw = new Button();
                sw.setPrefWidth(28);
                sw.setPrefHeight(20);
                sw.setMinWidth(28);
                sw.setMinHeight(20);
                sw.setStyle(
                        "-fx-background-color: " + toHex(c) +
                                "; -fx-border-color: #444;" +
                                "; -fx-border-radius: 2;" +
                                "; -fx-background-radius: 2;"
                );
                sw.setOnAction(_ -> colorPicker.setValue(c));
                HBox.setMargin(sw, new Insets(0, 6, 0, 0));
                colorPalette.getChildren().add(sw);
            }

            colorPicker.setValue(allowedColors.getFirst());
        } else {
            colorPicker.setDisable(false);
        }

        // If current tool is now an illegal shape, fallback safely
        if (!shapesAllowed && isShapeTool(currentTool)) {
            currentTool = Tool.PENCIL;
        }

        // Tool fallback
        if (!allowedTools.isEmpty() && !isToolAllowed(currentTool)) {
            Optional<String> firstTool = allowedTools.stream().findFirst();
            if (firstTool.isPresent()) {
                switch (firstTool.get()) {
                    case "pen" -> currentTool = Tool.PEN;
                    case "brush" -> currentTool = Tool.BRUSH;
                    case "spray" -> currentTool = Tool.SPRAY;
                    case "eraser" -> currentTool = Tool.ERASER;
                    case "fill" -> currentTool = Tool.FILL;
                    default -> currentTool = Tool.PENCIL;
                }
            }
        }
    }


    private String toHex(Color c) {
        int r = (int) Math.round(c.getRed() * 255.0);
        int g = (int) Math.round(c.getGreen() * 255.0);
        int b = (int) Math.round(c.getBlue() * 255.0);
        return String.format("#%02x%02x%02x", r, g, b);
    }

    private boolean isToolAllowed(Tool t) {
        if (allowedTools.isEmpty()) return true;
        return switch (t) {
            case PENCIL -> allowedTools.contains("pencil");
            case PEN -> allowedTools.contains("pen");
            case BRUSH -> allowedTools.contains("brush");
            case SPRAY -> allowedTools.contains("spray");
            case ERASER -> allowedTools.contains("eraser");
            case FILL -> allowedTools.contains("fill");
            default -> true;
        };
    }

    private boolean isShapeAllowed(Tool t) {
        if (allowedShapes.isEmpty()) return true;
        return switch (t) {
            case RECTANGLE -> allowedShapes.contains("rectangle");
            case CIRCLE -> allowedShapes.contains("circle");
            case TRIANGLE -> allowedShapes.contains("triangle");
            default -> true;
        };
    }

}
