package com.kakuichi.hub.service;

import com.kakuichi.hub.util.*;
import java.net.URI;
import java.util.*;

/** 許可されたHTTP/HTTPSオリジンだけを起動先として認める。Hostヘッダーは信用しない。 */
public final class UrlPolicy {
    private UrlPolicy() {}
    public static String resolve(String raw) {
        return resolve(raw, Config.required("HUB_PUBLIC_ORIGIN"), Config.get("HUB_ALLOWED_ORIGINS", ""));
    }
    public static String resolve(String raw, String publicOrigin, String allowed) {
        String value = Input.normalize(raw);
        if (value.isEmpty() || value.length() > 2000 || value.matches(".*[\\s\\\\<>\"'`].*") ||
            value.codePoints().anyMatch(c -> Character.isISOControl(c) || Character.getType(c) == Character.FORMAT) ||
            value.matches("(?i).*(%0[ad]|%00|%5c|%25).*"))
            throw new IllegalArgumentException("起動URLに使用できない文字が含まれています。");
        try {
            URI base = URI.create(publicOrigin);
            String baseOrigin = origin(base);
            if (!(base.getPath().isEmpty() || base.getPath().equals("/")) || base.getQuery() != null || base.getFragment() != null)
                throw new IllegalArgumentException();
            URI uri = URI.create(value);
            if (!uri.isAbsolute()) {
                if (!value.startsWith("/") || value.startsWith("//")) throw new IllegalArgumentException();
                uri = URI.create(baseOrigin).resolve(uri);
            }
            Set<String> origins = new HashSet<>(); origins.add(baseOrigin);
            for (String item : allowed.split(",")) if (!item.isBlank()) origins.add(origin(URI.create(item.trim())));
            if (!origins.contains(origin(uri))) throw new IllegalArgumentException();
            return uri.normalize().toASCIIString();
        } catch (RuntimeException e) { throw new IllegalArgumentException("起動URLは /コンテキストパス/ または許可されたHTTP/HTTPS接続先を指定してください。"); }
    }
    private static String origin(URI u) {
        String scheme = u.getScheme();
        if (scheme == null || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https")) ||
            u.getHost() == null || u.getUserInfo() != null || u.getPort() > 65535) throw new IllegalArgumentException();
        int port = u.getPort();
        return scheme.toLowerCase(Locale.ROOT) + "://" + u.getHost().toLowerCase(Locale.ROOT) +
            (port == -1 || port == 80 && scheme.equalsIgnoreCase("http") || port == 443 && scheme.equalsIgnoreCase("https") ? "" : ":" + port);
    }
}
