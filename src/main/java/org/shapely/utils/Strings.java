package org.shapely.utils;

import java.util.Map;

public class Strings {

    private static final Map<String, String> EN = Map.ofEntries(
            Map.entry("title", "Shapely"),
            Map.entry("freeDraw", "Free Draw"),
            Map.entry("daily", "Daily"),
            Map.entry("coop", "Co-op"),
            Map.entry("gallery", "Gallery"),

            // Canvas UI
            Map.entry("penTools", "Pen Tools"),
            Map.entry("pencil", "Pencil"),
            Map.entry("pen", "Pen"),
            Map.entry("brush", "Brush"),
            Map.entry("spray", "Spray"),
            Map.entry("shapes", "Shapes"),
            Map.entry("rectangle", "Rectangle"),
            Map.entry("circle", "Circle"),
            Map.entry("triangle", "Triangle"),
            Map.entry("eraser", "Eraser"),
            Map.entry("fill", "Fill"),
            Map.entry("brushSize", "Brush Size"),
            Map.entry("apply", "Apply"),
            Map.entry("clearCanvas", "Clear Canvas"),
            Map.entry("returnHome", "Return Home"),
            Map.entry("logout", "Log out"),
            Map.entry("finish", "Finish"),
            Map.entry("finishTitle", "Finish Drawing"),
            Map.entry("finishConfirm", "Are you sure you are done?"),
            Map.entry("finishInfo", "You can save your canvas before returning to the menu."),
            Map.entry("saveExit", "Save & Exit"),
            Map.entry("exitNoSave", "Exit Without Saving"),
            Map.entry("saveTitle", "Save Drawing"),
            Map.entry("saveFailed", "Failed to save image."),
            Map.entry("exit", "Exit"),
            Map.entry("saveConfirm", "Save your drawing?"),
            Map.entry("saveInfo", "Your drawing will be added to the gallery."),
            Map.entry("save", "Save"),
            Map.entry("dontSave", "Don't Save"),
            Map.entry("dailyAlreadySaved", "You have already saved today's daily."),
            Map.entry("galleryTitle","Gallery")

            );

    private static final Map<String, String> ES = Map.ofEntries(
            Map.entry("title", "Shapely"),
            Map.entry("freeDraw", "Dibujo Libre"),
            Map.entry("daily", "Diario"),
            Map.entry("coop", "Cooperativo"),
            Map.entry("gallery", "Galería"),

            // Canvas UI
            Map.entry("penTools", "Herramientas de dibujo"),
            Map.entry("pencil", "Lápiz"),
            Map.entry("pen", "Boligrafo"),
            Map.entry("brush", "Pincel"),
            Map.entry("spray", "Aerosol"),
            Map.entry("shapes", "Figuras"),
            Map.entry("rectangle", "Rectángulo"),
            Map.entry("circle", "Círculo"),
            Map.entry("triangle", "Triángulo"),
            Map.entry("eraser", "Borrador"),
            Map.entry("fill", "Rellenar"),
            Map.entry("brushSize", "Tamaño de Pincel"),
            Map.entry("apply", "Aplicar"),
            Map.entry("clearCanvas", "Borrar todo"),
            Map.entry("returnHome", "Salir"),
            Map.entry("logout", "Cerrar sesión"),
            Map.entry("finish", "Finalizar"),
            Map.entry("finishTitle", "Finalizar dibujo"),
            Map.entry("finishConfirm", "¿Seguro que has terminado?"),
            Map.entry("finishInfo", "Puedes guardar tu dibujo antes de volver al menú."),
            Map.entry("saveExit", "Guardar y salir"),
            Map.entry("exitNoSave", "Salir sin guardar"),
            Map.entry("saveTitle", "Guardar dibujo"),
            Map.entry("saveFailed", "Error al guardar la imagen."),
            Map.entry("exit", "Salir"),
            Map.entry("saveConfirm", "Quieres guardar el dibujo?"),
            Map.entry("saveInfo", "Su dibujo será añadido a la galería."),
            Map.entry("save", "Save"),
            Map.entry("dontSave", "Don't Save"),
            Map.entry("dailyAlreadySaved", "Ya has guardado el diario de hoy."),
            Map.entry("galleryTitle","Galería")
            );

    public static String get(String key) {
        switch (LanguageManager.getCurrentLang()) {
            case ES:
                return ES.getOrDefault(key, key);
            default:
                return EN.getOrDefault(key, key);
        }
    }
}
