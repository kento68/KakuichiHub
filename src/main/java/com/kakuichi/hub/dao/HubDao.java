package com.kakuichi.hub.dao;

import com.kakuichi.hub.model.Application;
import java.sql.*;
import java.util.*;

/** アプリ、カテゴリ、更新履歴、お知らせ、画像、起動履歴の永続化を担当する。 */
public final class HubDao {
    private static final String APP_SELECT = "SELECT a.*, c.name category_name, (SELECT MIN(i.id) FROM application_images i WHERE i.application_id=a.id AND i.kind='icon') icon_id FROM applications a JOIN categories c ON c.id=a.category_id ";
    public List<Map<String,Object>> apps(boolean admin, String search, long category, String sort) throws SQLException {
        StringBuilder sql = new StringBuilder(APP_SELECT + "WHERE 1=1 "); List<Object> args = new ArrayList<>();
        if (!admin) sql.append("AND a.published=1 ");
        // 空欄検索は条件なし。%と_を文字として扱う部分一致検索を3項目に適用する。
        if (!search.isEmpty()) {
            sql.append("AND (a.name LIKE ? ESCAPE '!' OR a.description LIKE ? ESCAPE '!' OR c.name LIKE ? ESCAPE '!') ");
            String like = "%" + search.replace("!","!!").replace("%","!%").replace("_","!_") + "%";
            args.add(like); args.add(like); args.add(like);
        }
        if (category > 0) { sql.append("AND a.category_id=? "); args.add(category); }
        // ORDER BYは固定候補から選び、パラメータをSQLへ直接連結しない。
        sql.append(switch (sort) { case "name" -> "ORDER BY a.name,a.id"; case "updated" -> "ORDER BY a.updated_at DESC,a.id"; default -> "ORDER BY a.display_order,a.id"; });
        try (Connection c=Database.open()) { return Database.query(c, sql.toString(), args.toArray()); }
    }
    public Map<String,Object> app(long id, boolean admin) throws SQLException {
        try (Connection c=Database.open()) {
            var rows = Database.query(c, APP_SELECT + "WHERE a.id=?" + (admin ? "" : " AND a.published=1"), id);
            return rows.isEmpty() ? null : rows.get(0);
        }
    }
    public List<Map<String,Object>> categories() throws SQLException {
        try (Connection c=Database.open()) { return Database.query(c,"SELECT * FROM categories ORDER BY display_order,id"); }
    }
    public List<Map<String,Object>> announcements(boolean admin) throws SQLException {
        try (Connection c=Database.open()) { return Database.query(c,"SELECT * FROM announcements " + (admin ? "" : "WHERE published=1 AND publish_date<=CURRENT_DATE ") + "ORDER BY publish_date DESC,id DESC"); }
    }
    public List<Map<String,Object>> versions(long id) throws SQLException {
        try (Connection c=Database.open()) { return Database.query(c,"SELECT * FROM app_versions WHERE application_id=? ORDER BY id DESC",id); }
    }
    public List<Map<String,Object>> images(long id) throws SQLException {
        try (Connection c=Database.open()) { return Database.query(c,"SELECT id,kind FROM application_images WHERE application_id=? ORDER BY id",id); }
    }
    public byte[] image(long id, boolean admin) throws SQLException {
        try (Connection c=Database.open()) {
            var rows=Database.query(c,"SELECT i.content FROM application_images i JOIN applications a ON a.id=i.application_id WHERE i.id=?" + (admin ? "" : " AND a.published=1"),id);
            return rows.isEmpty() ? null : (byte[])rows.get(0).get("content");
        }
    }
    /** 本体、履歴、画像を同一トランザクションで保存し、途中失敗時には全体を戻す。 */
    public long save(Application a, byte[] icon, List<byte[]> screenshots, List<Long> removed) throws SQLException {
        try (Connection c=Database.open()) {
            c.setAutoCommit(false);
            try {
                long id=a.id(); String oldVersion="";
                if (id > 0) {
                    var rows=Database.query(c,"SELECT version FROM applications WHERE id=? FOR UPDATE",id);
                    if (rows.isEmpty()) throw new IllegalArgumentException("アプリが見つかりません。");
                    oldVersion=rows.get(0).get("version").toString();
                }
                Object[] data={a.name(),a.description(),a.categoryId(),a.launchUrl(),a.version(),a.department(),a.developer(),a.usageText(),a.displayOrder(),a.published(),a.color()};
                if (id==0) id=Database.update(c,"INSERT INTO applications(name,description,category_id,launch_url,version,department,developer,usage_text,display_order,published,color) VALUES(?,?,?,?,?,?,?,?,?,?,?)",data);
                else {
                    List<Object> values=new ArrayList<>(Arrays.asList(data)); values.add(id);
                    Database.update(c,"UPDATE applications SET name=?,description=?,category_id=?,launch_url=?,version=?,department=?,developer=?,usage_text=?,display_order=?,published=?,color=?,updated_at=CURRENT_TIMESTAMP WHERE id=?",values.toArray());
                }
                if (!oldVersion.equals(a.version()) || !a.changes().isEmpty()) Database.update(c,"INSERT INTO app_versions(application_id,version,changes) VALUES(?,?,?)",id,a.version(),a.changes().isEmpty()?"初回登録・バージョン更新":a.changes());
                for (long imageId:removed) Database.update(c,"DELETE FROM application_images WHERE id=? AND application_id=?",imageId,id);
                if (icon!=null) { Database.update(c,"DELETE FROM application_images WHERE application_id=? AND kind='icon'",id); putImage(c,id,"icon",icon); }
                long count=((Number)Database.query(c,"SELECT COUNT(*) n FROM application_images WHERE application_id=? AND kind='screenshot'",id).get(0).get("n")).longValue();
                if (count+screenshots.size()>6) throw new IllegalArgumentException("スクリーンショットは最大6枚です。");
                for (byte[] bytes:screenshots) putImage(c,id,"screenshot",bytes);
                c.commit(); return id;
            } catch (SQLException | RuntimeException e) { c.rollback(); throw e; }
        }
    }
    private void putImage(Connection c,long id,String kind,byte[] data) throws SQLException {
        Database.update(c,"INSERT INTO application_images(application_id,kind,content) VALUES(?,?,?)",id,kind,data);
    }
    public void deleteApp(long id) throws SQLException {
        try(Connection c=Database.open()) { Database.update(c,"DELETE FROM applications WHERE id=?",id); }
    }
    public void publish(long id,boolean published) throws SQLException {
        try(Connection c=Database.open()) { Database.update(c,"UPDATE applications SET published=?,updated_at=CURRENT_TIMESTAMP WHERE id=?",published,id); }
    }
    public void category(long id,String name,int order,boolean delete) throws SQLException {
        try(Connection c=Database.open()) {
            if(delete) Database.update(c,"DELETE FROM categories WHERE id=?",id);
            else if(id==0) Database.update(c,"INSERT INTO categories(name,display_order) VALUES(?,?)",name,order);
            else Database.update(c,"UPDATE categories SET name=?,display_order=? WHERE id=?",name,order,id);
        }
    }
    public void announcement(long id,String title,String body,String date,boolean published,boolean delete) throws SQLException {
        try(Connection c=Database.open()) {
            if(delete) Database.update(c,"DELETE FROM announcements WHERE id=?",id);
            else if(id==0) Database.update(c,"INSERT INTO announcements(title,body,publish_date,published) VALUES(?,?,?,?)",title,body,date,published);
            else Database.update(c,"UPDATE announcements SET title=?,body=?,publish_date=?,published=? WHERE id=?",title,body,date,published,id);
        }
    }
    /** 公開アプリのみ起動を記録する。利用者の氏名・IPアドレスは保存しない。 */
    public void log(long id) throws SQLException {
        try(Connection c=Database.open()) { Database.update(c,"INSERT INTO launch_logs(application_id) SELECT id FROM applications WHERE id=? AND published=1",id); }
    }
    public List<Map<String,Object>> stats() throws SQLException {
        try(Connection c=Database.open()) { return Database.query(c,"SELECT a.id,a.name,a.published,COUNT(l.id) total,SUM(CASE WHEN l.launched_at>=CURRENT_DATE THEN 1 ELSE 0 END) today,MAX(l.launched_at) last_launch FROM applications a LEFT JOIN launch_logs l ON l.application_id=a.id GROUP BY a.id,a.name,a.published ORDER BY total DESC,a.id"); }
    }
}
