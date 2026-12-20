package com.kakuichi.hub.model;

import com.kakuichi.hub.util.Input;
import com.kakuichi.hub.service.UrlPolicy;
import javax.servlet.http.HttpServletRequest;

/** applicationsテーブルへ保存する検証済みデータ。各record項目は同名のフォーム項目に対応する。 */
public record Application(long id, String name, String description, long categoryId, String launchUrl,
        String version, String department, String developer, String usageText, String changes, int displayOrder, boolean published, String color) {
    /** サーバー側で再検証し、不正値の場合はDAOへ渡さない。 */
    public static Application from(HttpServletRequest r) {
        String url = Input.normalize(r.getParameter("launch_url")); UrlPolicy.resolve(url);
        String color = Input.text(r.getParameter("color"), "色", 10, true);
        if (!java.util.Set.of("blue","green","purple","orange","cyan").contains(color)) throw new IllegalArgumentException("色を選択してください。");
        return new Application(Input.number(r.getParameter("id"), "ID", 0, Integer.MAX_VALUE),
            Input.text(r.getParameter("name"), "アプリ名", 100, true),
            Input.text(r.getParameter("description"), "説明", 2000, true),
            Input.number(r.getParameter("category_id"), "カテゴリ", 1, Integer.MAX_VALUE), url,
            Input.text(r.getParameter("version"), "バージョン", 30, true),
            Input.text(r.getParameter("department"), "担当部署", 100, false),
            Input.text(r.getParameter("developer"), "開発担当者", 100, false),
            Input.text(r.getParameter("usage_text"), "利用方法", 2000, false),
            Input.text(r.getParameter("changes"), "更新内容", 2000, false),
            (int)Input.number(r.getParameter("display_order"), "表示順", 0, 99999), "1".equals(r.getParameter("published")), color);
    }
}
