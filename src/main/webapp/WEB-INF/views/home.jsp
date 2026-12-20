<%@ include file="header.jspf" %>
<%-- 添付デザインを基にしたウェルカムバナー。装飾画像と本文を分けて小画面でも読めるようにする。 --%>
<section class="hero"><div class="hero-copy"><div class="hero-title"><img src="<%=ctx%>/assets/images/logo.svg" alt=""><h1>WorkHub</h1></div><h2>社内の業務アプリを、ここから</h2><p>必要なアプリにすぐアクセスできる、社内アプリストアです。</p></div><img class="hero-art" src="<%=ctx%>/assets/images/hero.svg" alt="業務アプリをまとめたノートパソコンのイラスト"></section>
<%@ include file="catalog.jspf" %><%@ include file="footer.jspf" %>
