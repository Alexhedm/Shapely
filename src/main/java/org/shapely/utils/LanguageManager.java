package org.shapely.utils;

public class LanguageManager {

    public enum Lang {
        EN, ES
    }

    private static Lang currentLang = Lang.EN; // default

    public static Lang getCurrentLang() {
        return currentLang;
    }

    public static void setCurrentLang(Lang lang) {
        currentLang = lang;
    }


    public static String getCurrentLangCode() {
        return switch (currentLang) {
            case ES -> "es";
            default -> "en";
        };
    }
}
