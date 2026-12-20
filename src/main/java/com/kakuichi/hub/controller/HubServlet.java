package com.kakuichi.hub.controller;

import com.kakuichi.hub.dao.HubDao;
import com.kakuichi.hub.model.Application;
import com.kakuichi.hub.service.*;
import com.kakuichi.hub.util.*;
import javax.servlet.*;
import javax.servlet.annotation.*;
import javax.servlet.http.*;
import java.io.*;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.*;

/** 一般公開画面と管理画面を振り分ける。DB処理・認証・URL検証は専用クラスへ委譲する。 */
@WebServlet(urlPatterns={"/home","/apps","/favorites","/announcements","/app","/launch","/shortcut","/image","/admin/login","/admin/logout","/admin/dashboard","/admin/apps","/admin/app-edit","/admin/categories","/admin/announcements"})
@MultipartConfig(maxFileSize=5242880,maxRequestSize=36700160,fileSizeThreshold=1048576)
public class HubServlet extends HttpServlet {
    private final HubDao dao=new HubDao();
    private long id(HttpServletRequest r) { return Input.number(r.getParameter("id"),"ID",1,Integer.MAX_VALUE); }
    private boolean admin(HttpServletRequest r) { return r.getSession().getAttribute("admin")!=null; }
    private void page(HttpServletRequest r,HttpServletResponse s,String view) throws ServletException,IOException {
        r.setAttribute("page",r.getServletPath()); r.getRequestDispatcher("/WEB-INF/views/"+view+".jsp").forward(r,s);
    }
    private void redirect(HttpServletRequest r,HttpServletResponse s,String path) throws IOException { s.sendRedirect(r.getContextPath()+path); }
    /** 公開一覧・検索・詳細、およびログイン済み管理者の編集フォームを表示する。 */
    @Override protected void doGet(HttpServletRequest r,HttpServletResponse s) throws IOException,ServletException {
        try { render(r,s); }
        catch(IllegalArgumentException e) { r.setAttribute("error",e.getMessage()); s.setStatus(400); page(r,s,"error"); }
        catch(SQLException | IllegalStateException e) { failure(r,s,e); }
    }
    private void render(HttpServletRequest r,HttpServletResponse s) throws SQLException,IOException,ServletException {
        String path=r.getServletPath();
        if(path.equals("/image")) {
            byte[] data=dao.image(id(r),admin(r)); if(data==null) { s.sendError(404); return; }
            s.setContentType("image/png"); s.setContentLength(data.length); s.getOutputStream().write(data); return;
        }
        if(path.equals("/shortcut")) {
            Map<String,Object> app=dao.app(id(r),false); if(app==null) { s.sendError(404); return; }
            String url=UrlPolicy.resolve(View.s(app,"launch_url"));
            // Windows禁止文字・制御文字・予約名を除外し、Content-Dispositionへの注入も防止する。
            String name=View.s(app,"name").replaceAll("[\\p{Cc}\\p{Cf}<>:\"/\\\\|?*]","_").replaceAll("[. ]+$","");
            if(name.isBlank()) name="application";
            if(name.matches("(?i)(CON|PRN|AUX|NUL|COM[1-9]|LPT[1-9])(\\..*)?")) name="app_"+name;
            if(name.length()>100) name=name.substring(0,100);
            s.setContentType("application/octet-stream");
            s.setHeader("Content-Disposition","attachment; filename=\"application.url\"; filename*=UTF-8''"+URLEncoder.encode(name+".url",StandardCharsets.UTF_8).replace("+","%20"));
            s.getOutputStream().write(("[InternetShortcut]\r\nURL="+url+"\r\n").getBytes(StandardCharsets.UTF_8)); return;
        }
        if(path.equals("/launch") || path.equals("/admin/logout")) { s.sendError(405); return; }
        if(path.equals("/admin/login")) { page(r,s,"admin/login"); return; }
        if(path.equals("/admin/dashboard")) { r.setAttribute("stats",dao.stats()); page(r,s,"admin/dashboard"); return; }
        if(path.equals("/admin/categories")) { r.setAttribute("categories",dao.categories()); page(r,s,"admin/categories"); return; }
        if(path.equals("/admin/announcements") || path.equals("/announcements")) {
            r.setAttribute("announcements",dao.announcements(path.startsWith("/admin/")));
            page(r,s,path.startsWith("/admin/")?"admin/announcements":"announcements"); return;
        }
        if(path.equals("/admin/app-edit")) {
            Map<String,Object> app=new LinkedHashMap<>();
            if(r.getParameter("id")!=null && !r.getParameter("id").equals("0")) {
                app=dao.app(id(r),true); if(app==null) { s.sendError(404); return; }
                r.setAttribute("images",dao.images(id(r)));
            }
            if("POST".equals(r.getMethod())) {
                // エラー時に入力値を保持する。ファイル選択のみブラウザの制約により再選択が必要。
                app=new LinkedHashMap<>(app);
                for(String key:List.of("id","name","description","category_id","launch_url","version","department","developer","usage_text","changes","display_order","color")) app.put(key,r.getParameter(key));
                app.put("published","1".equals(r.getParameter("published")));
            }
            r.setAttribute("app",app); r.setAttribute("categories",dao.categories()); page(r,s,"admin/app-edit"); return;
        }
        if(path.equals("/app")) {
            Map<String,Object> app=dao.app(id(r),false); if(app==null) { s.sendError(404); return; }
            r.setAttribute("app",app); r.setAttribute("images",dao.images(id(r))); r.setAttribute("versions",dao.versions(id(r)));
            page(r,s,"app-detail"); return;
        }
        String q=Input.text(r.getParameter("q"),"検索条件",100,false);
        long category=r.getParameter("category")==null||r.getParameter("category").isBlank()?0:Input.number(r.getParameter("category"),"カテゴリ",0,Integer.MAX_VALUE);
        String sort=Optional.ofNullable(r.getParameter("sort")).orElse("order");
        r.setAttribute("q",q); r.setAttribute("category",category); r.setAttribute("sort",sort);
        r.setAttribute("apps",dao.apps(path.equals("/admin/apps"),q,category,sort)); r.setAttribute("categories",dao.categories());
        page(r,s,path.equals("/admin/apps")?"admin/app-list":path.equals("/favorites")?"favorites":path.equals("/home")?"home":"apps");
    }
    /** CSRF検証済みPOSTのみ更新する。成功後はリダイレクトして再送信を防ぐ。 */
    @Override protected void doPost(HttpServletRequest r,HttpServletResponse s) throws IOException,ServletException {
        String path=r.getServletPath();
        try {
            switch(path) {
                case "/admin/login" -> {
                    String user=Input.text(r.getParameter("username"),"管理者ID",50,true);
                    if(!user.matches("[A-Za-z0-9]+")) throw new IllegalArgumentException("管理者IDは半角英数字で入力してください。");
                    // パスワードは文字列を変換しない。登録時と完全一致で認証する。
                    String name=AuthService.login(user,r.getParameter("password"),r.getRemoteAddr());
                    if(name==null) { s.setStatus(401); r.setAttribute("error","IDまたはパスワードが正しくありません。試行制限時は15分後に再度お試しください。"); page(r,s,"admin/login"); return; }
                    r.changeSessionId(); r.getSession().setAttribute("admin",name); r.getSession().removeAttribute("csrf");
                    redirect(r,s,"/admin/dashboard");
                }
                case "/admin/logout" -> { r.getSession().invalidate(); redirect(r,s,"/home"); }
                case "/launch" -> {
                    Map<String,Object> app=dao.app(id(r),false); if(app==null) { s.sendError(404); return; }
                    String target=UrlPolicy.resolve(View.s(app,"launch_url")); dao.log(id(r)); s.sendRedirect(target);
                }
                case "/admin/app-edit" -> {
                    Application app=Application.from(r);
                    byte[] icon=Images.read(r.getPart("icon")); List<byte[]> screenshots=new ArrayList<>();
                    for(Part p:r.getParts()) if(p.getName().equals("screenshots") && p.getSize()>0) screenshots.add(Images.read(p));
                    List<Long> removed=new ArrayList<>(); String[] ids=r.getParameterValues("remove_image");
                    if(ids!=null) for(String value:ids) removed.add(Input.number(value,"画像ID",1,Integer.MAX_VALUE));
                    dao.save(app,icon,screenshots,removed); redirect(r,s,"/admin/apps?saved=1");
                }
                case "/admin/apps" -> {
                    if("delete".equals(r.getParameter("op"))) dao.deleteApp(id(r));
                    else if("publish".equals(r.getParameter("op"))) dao.publish(id(r),"1".equals(r.getParameter("published")));
                    else throw new IllegalArgumentException("操作が不正です。");
                    redirect(r,s,"/admin/apps?saved=1");
                }
                case "/admin/categories" -> {
                    boolean delete="delete".equals(r.getParameter("op"));
                    dao.category(Input.number(r.getParameter("id"),"ID",0,Integer.MAX_VALUE),
                        delete?"":Input.text(r.getParameter("name"),"カテゴリ名",50,true),
                        delete?0:(int)Input.number(r.getParameter("display_order"),"表示順",0,99999),delete);
                    redirect(r,s,"/admin/categories?saved=1");
                }
                case "/admin/announcements" -> {
                    boolean delete="delete".equals(r.getParameter("op"));
                    dao.announcement(Input.number(r.getParameter("id"),"ID",0,Integer.MAX_VALUE),
                        delete?"":Input.text(r.getParameter("title"),"タイトル",150,true),
                        delete?"":Input.text(r.getParameter("body"),"本文",3000,true),
                        delete?"":Input.date(r.getParameter("publish_date")),"1".equals(r.getParameter("published")),delete);
                    redirect(r,s,"/admin/announcements?saved=1");
                }
                default -> s.sendError(405);
            }
        } catch(IllegalArgumentException e) {
            s.setStatus(400); r.setAttribute("error",e.getMessage()+ (path.equals("/admin/app-edit")?" 画像は再選択してください。":""));
            try { render(r,s); } catch(SQLException ex) { failure(r,s,ex); }
        } catch(java.sql.SQLIntegrityConstraintViolationException e) {
            s.setStatus(409); r.setAttribute("error","同じ名称が登録済み、または使用中のカテゴリです。内容を確認してください。");
            try { render(r,s); } catch(SQLException ex) { failure(r,s,ex); }
        } catch(SQLException | IllegalStateException e) { failure(r,s,e); }
    }
    private void failure(HttpServletRequest r,HttpServletResponse s,Exception e) throws IOException,ServletException {
        getServletContext().log("WorkHubの処理に失敗しました",e);
        s.setStatus(503); r.setAttribute("error","現在処理を完了できません。管理者に接続設定・サーバーログの確認を依頼してください。"); page(r,s,"error");
    }
}
