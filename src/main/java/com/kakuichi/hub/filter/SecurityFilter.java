package com.kakuichi.hub.filter;

import javax.servlet.*;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.*;
import java.io.IOException;
import java.security.SecureRandom;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/** 文字コード、セキュリティヘッダー、認証、全POSTのCSRF検証を一元管理する。 */
@WebFilter("/*")
public class SecurityFilter implements Filter {
    public void doFilter(ServletRequest req,ServletResponse res,FilterChain chain) throws IOException,ServletException {
        HttpServletRequest r=(HttpServletRequest)req; HttpServletResponse s=(HttpServletResponse)res;
        r.setCharacterEncoding("UTF-8"); s.setCharacterEncoding("UTF-8");
        s.setHeader("X-Content-Type-Options","nosniff"); s.setHeader("X-Frame-Options","DENY");
        s.setHeader("Referrer-Policy","same-origin");
        s.setHeader("Content-Security-Policy","default-src 'self'; script-src 'self'; style-src 'self'; img-src 'self' data:; object-src 'none'; base-uri 'self'; frame-ancestors 'none'; form-action 'self'");
        String path=r.getServletPath();
        if(path.startsWith("/assets/")) { chain.doFilter(r,s); return; }
        s.setHeader("Cache-Control","no-store");
        HttpSession session=r.getSession();
        if(session.getAttribute("csrf")==null) {
            byte[] token=new byte[32]; new SecureRandom().nextBytes(token);
            session.setAttribute("csrf",Base64.getUrlEncoder().withoutPadding().encodeToString(token));
        }
        if(path.startsWith("/admin") && !path.equals("/admin/login") && session.getAttribute("admin")==null) {
            s.sendRedirect(r.getContextPath()+"/admin/login"); return;
        }
        if("POST".equals(r.getMethod())) {
            String token;
            try { token=r.getParameter("csrf"); }
            catch(IllegalStateException e) { s.sendError(413,"送信サイズが上限を超えています。"); return; }
            if(token==null || !MessageDigest.isEqual(token.getBytes(StandardCharsets.UTF_8),session.getAttribute("csrf").toString().getBytes(StandardCharsets.UTF_8))) {
                s.sendError(403,"画面の有効期限が切れました。画面を再表示してください。"); return;
            }
        }
        chain.doFilter(r,s);
    }
}
