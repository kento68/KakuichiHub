package com.kakuichi.hub.util;

import java.util.Map;

/** JSP出力時のHTMLエスケープ。入力制限に依存せず表示時にもXSSを防ぐ。 */
public final class View {
    private View() {}
    public static String h(Object value) {
        return value == null ? "" : value.toString().replace("&", "&amp;").replace("<", "&lt;")
            .replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
    }
    public static String s(Map<String,Object> row, String key) {
        Object value = row.get(key); return value == null ? "" : value.toString();
    }
    public static boolean yes(Object value) { return Boolean.TRUE.equals(value) || "1".equals(String.valueOf(value)); }
    /** カテゴリ名に応じた同梱SVGを選ぶ。任意のパスをHTMLへ出力しない。 */
    public static String icon(Object category) {
        return switch(String.valueOf(category)) { case "生産管理" -> "factory"; case "品質管理" -> "shield";
            case "人事・労務" -> "users"; case "情報共有" -> "book"; case "業務支援" -> "folder"; default -> "chart"; };
    }
}
