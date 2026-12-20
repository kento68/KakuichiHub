package com.kakuichi.hub.util;

import com.kakuichi.hub.dao.Database;
import com.kakuichi.hub.service.Passwords;
import java.sql.Connection;
import java.io.Console;
import java.util.Arrays;

/** 初期管理者作成・パスワード再設定用CLI。HTTP経由の初期設定機能は公開しない。 */
public final class AdminSetup {
    public static void main(String[] args) throws Exception {
        Console console=System.console();
        if(console==null) throw new IllegalStateException("コマンドプロンプトから実行してください。");
        String user=Input.text(console.readLine("管理者ID: "),"管理者ID",50,true);
        if(!user.matches("[A-Za-z0-9]{1,50}")) throw new IllegalArgumentException("IDは半角英数字のみです。");
        String name=Input.text(console.readLine("表示名: "),"表示名",100,true);
        char[] password=console.readPassword("パスワード（12〜128文字）: ");
        char[] confirm=console.readPassword("パスワード（確認）: ");
        try {
            if(!Arrays.equals(password,confirm)) throw new IllegalArgumentException("パスワードが一致しません。");
            String hash=Passwords.hash(new String(password));
            try(Connection c=Database.open()) {
                Database.update(c,"INSERT INTO administrators(username,display_name,password_hash) VALUES(?,?,?) ON DUPLICATE KEY UPDATE display_name=?,password_hash=?,failed_attempts=0,locked_until=NULL",user,name,hash,name,hash);
            }
            console.printf("管理者を設定しました。%n");
        } finally { Arrays.fill(password,'\0'); Arrays.fill(confirm,'\0'); }
    }
}
