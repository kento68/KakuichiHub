package com.kakuichi.hub.dao;

import com.kakuichi.hub.util.Config;
import java.sql.*;
import java.util.*;

/** MySQLへの接続とPreparedStatement実行を集約する。起動時の接続は行わない。 */
public final class Database {
    private Database() {}
    public static Connection open() throws SQLException {
        // Tomcatの共通クラスローダーが先にDriverManagerを初期化しても、WAR内のドライバーを確実に登録する。
        try { Class.forName("com.mysql.cj.jdbc.Driver"); }
        catch(ClassNotFoundException e) { throw new SQLException("MySQL JDBCドライバーがありません。",e); }
        return DriverManager.getConnection(Config.required("HUB_DB_URL"), Config.required("HUB_DB_USER"), Config.required("HUB_DB_PASSWORD"));
    }
    public static List<Map<String,Object>> query(Connection c, String sql, Object... args) throws SQLException {
        try (PreparedStatement p = c.prepareStatement(sql)) {
            bind(p, args);
            try (ResultSet r = p.executeQuery()) {
                List<Map<String,Object>> rows = new ArrayList<>();
                while (r.next()) {
                    Map<String,Object> row = new LinkedHashMap<>();
                    for (int i=1; i<=r.getMetaData().getColumnCount(); i++) row.put(r.getMetaData().getColumnLabel(i), r.getObject(i));
                    rows.add(row);
                }
                return rows;
            }
        }
    }
    public static long update(Connection c, String sql, Object... args) throws SQLException {
        try (PreparedStatement p = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(p, args); p.executeUpdate();
            try (ResultSet keys = p.getGeneratedKeys()) { return keys.next() ? keys.getLong(1) : 0; }
        }
    }
    private static void bind(PreparedStatement p, Object[] args) throws SQLException {
        for (int i=0; i<args.length; i++) p.setObject(i+1, args[i]);
    }
}
