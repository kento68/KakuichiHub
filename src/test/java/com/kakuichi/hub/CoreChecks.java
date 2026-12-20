package com.kakuichi.hub;

import com.kakuichi.hub.util.*;
import com.kakuichi.hub.service.*;

/** 外部ライブラリ不要の境界値検証。scripts/check.ps1から実行する。 */
public final class CoreChecks {
    private static int count;
    private static void eq(Object expected,Object actual) { count++; if(!expected.equals(actual)) throw new AssertionError(expected+" != "+actual); }
    private static void rejects(Runnable action) { count++; try { action.run(); } catch(IllegalArgumentException e) { return; } throw new AssertionError("拒否すべき入力が受理されました。"); }
    public static void main(String[] args) {
        eq("ABC123",Input.normalize("　ＡＢＣ１２３　"));
        eq("田中 太郎",Input.text(" 田中　 太郎 ","名前",100,true));
        eq("",Input.normalize("　　　")); eq(123L,Input.number("１２３","数量",0,999));
        rejects(()->Input.text("<script>","名前",100,true)); rejects(()->Input.text("a\nb","名前",100,true));
        rejects(()->Input.number("-1","数量",0,999)); rejects(()->Input.date("2026-02-30"));
        eq("2024-02-29",Input.date("２０２４-０２-２９"));
        String base="https://hub.example.test"; String allowed="https://apps.example.test:8443";
        eq(base+"/ProductionManagement/",UrlPolicy.resolve("/ProductionManagement/",base,allowed));
        eq("https://apps.example.test:8443/a?q=x&b=y",UrlPolicy.resolve("https://apps.example.test:8443/a?q=x&b=y",base,allowed));
        for(String url:new String[]{"//evil.test/a","javascript:alert(1)","https://hub.example.test.evil.test/","https://hub.example.test@evil.test/","/x\r\nURL=evil","/x%0d%0aURL=evil","/x%250a","/\\evil.test/","https://apps.example.test/a","file:///C:/a","data:text/html,a"}) rejects(()->UrlPolicy.resolve(url,base,allowed));
        eq("&lt;&amp;&quot;&#39;",View.h("<&\"'"));
        String hash=Passwords.hash("test-password-123"); eq(true,Passwords.verify("test-password-123",hash)); eq(false,Passwords.verify("wrong",hash));
        eq(false,Passwords.verify("abc","invalid"));
        System.out.println("CoreChecks: "+count+" assertions passed");
    }
}
