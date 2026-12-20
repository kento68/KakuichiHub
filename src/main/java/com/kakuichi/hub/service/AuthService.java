package com.kakuichi.hub.service;

import com.kakuichi.hub.dao.Database;
import java.sql.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** 管理者のDB認証と試行制限。セッションだけで制限しないため再接続でも制限を維持する。 */
public final class AuthService {
    private static final Map<String,long[]> IP_ATTEMPTS=new ConcurrentHashMap<>();
    private static final String DUMMY=Passwords.hash(UUID.randomUUID().toString());
    private AuthService() {}
    public static String login(String user,String password,String ip) throws SQLException {
        long now=System.currentTimeMillis();
        synchronized(IP_ATTEMPTS) {
            IP_ATTEMPTS.entrySet().removeIf(e->now-e.getValue()[0]>900000);
            if(IP_ATTEMPTS.size()>=10000 && !IP_ATTEMPTS.containsKey(ip)) return null;
            long[] a=IP_ATTEMPTS.computeIfAbsent(ip,k->new long[]{now,0});
            if (++a[1]>20) return null;
        }
        try(Connection c=Database.open()) {
            c.setAutoCommit(false);
            try {
                // ロック期限はDB時刻で比較し、JVMとMySQLのタイムゾーン差やDATETIMEの返却型に依存しない。
                var rows=Database.query(c,"SELECT *,COALESCE(locked_until>CURRENT_TIMESTAMP,0) is_locked FROM administrators WHERE username=? FOR UPDATE",user);
                if(rows.isEmpty()) { Passwords.verify(password,DUMMY); c.commit(); return null; }
                var admin=rows.get(0); Object locked=admin.get("locked_until");
                if(((Number)admin.get("is_locked")).intValue()!=0) { c.commit(); return null; }
                boolean ok=Passwords.verify(password,admin.get("password_hash").toString());
                if(ok) {
                    Database.update(c,"UPDATE administrators SET failed_attempts=0,locked_until=NULL WHERE id=?",admin.get("id"));
                    c.commit(); return admin.get("display_name").toString();
                }
                int failures=locked!=null?1:((Number)admin.get("failed_attempts")).intValue()+1;
                Database.update(c,"UPDATE administrators SET failed_attempts=?,locked_until=CASE WHEN ?>=5 THEN DATE_ADD(CURRENT_TIMESTAMP,INTERVAL 15 MINUTE) ELSE NULL END WHERE id=?",failures,failures,admin.get("id"));
                c.commit(); return null;
            } catch(SQLException | RuntimeException e) { c.rollback(); throw e; }
        }
    }
}
