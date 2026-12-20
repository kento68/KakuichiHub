# WorkHub

Java17 / Tomcat9 / javax.servlet / MySQLによる社内アプリストアです。既存アプリは登録URLから起動します。

## 導入順序

1. ZIPを展開し、Eclipseの「File → Import → Maven → Existing Maven Projects」でこのフォルダーを選びます。
2. Project PropertiesのJava Compilerを17、Targeted RuntimesをTomcat9に設定します。Maven → Update Projectを実行します。
3. MySQL 8.0.16以降に管理用アカウントで接続し、`db/schema.sql`、`db/seed.sql`をこの順で実行します。新規構築用です。既存DBへの再投入は行わないでください。
4. 下記の環境変数をTomcat実行プロセスへ設定します。
5. `mvn clean package`で`target/WorkHub.war`を生成します。Maven初回実行には依存ファイルの取得が必要です。
6. 初期管理者を作成し、WARをTomcat9のwebappsに配置して起動します。
7. `http://サーバーIP:8080/WorkHub/`へアクセスします。

## DB接続アカウント

専用のDBユーザーを作り、kakuichi_hubに対するSELECT、INSERT、UPDATE、DELETE権限のみ付与してください。構築用DDL権限はアプリに不要です。画像をDBへ保存するため、MySQLのmax_allowed_packetを64M以上に設定してください。

## 環境変数

|変数|設定例・用途|
|---|---|
|HUB_DB_URL|jdbc:mysql://127.0.0.1:3306/kakuichi_hub?connectionTimeZone=Asia/Tokyo&characterEncoding=UTF-8|
|HUB_DB_USER|専用DBユーザー名|
|HUB_DB_PASSWORD|専用DBユーザーのパスワード|
|HUB_PUBLIC_ORIGIN|http://社内サーバー名:8080（末尾にWorkHubを付けない）|
|HUB_ALLOWED_ORIGINS|https://apps.example.local,http://別サーバー:8080（追加許可先をカンマ区切り）|

Eclipseから起動する場合はServersのTomcatを開き、Open launch configuration → Environmentへ設定してください。外部Tomcatのバッチ起動ではbin/setenv.batで`set "変数名=値"`を設定します。Windowsサービスの場合はサービス実行アカウントに適用される環境へ設定し、サービスを再起動します。パスワードをGitへ保存しないでください。

接続先の証明書を検証するTLS設定は社内DB環境に合わせて指定してください。JVMとMySQLのタイムゾーンをAsia/Tokyoへ合わせてください。

## 初期管理者

共通パスワードは配布しません。ビルドしたWARを任意の作業フォルダーへ展開し、同じDB環境変数を設定したコマンドプロンプトから実行してください。

```bat
jar xf WorkHub.war
java -cp "WEB-INF/classes;WEB-INF/lib/*" com.kakuichi.hub.util.AdminSetup
```

管理者ID（半角英数字）、表示名、12〜128文字のパスワードを対話入力します。同じIDで実行するとパスワードを再設定します。入力したパスワードは表示しません。PBKDF2-HMAC-SHA256、60万回、ランダムsaltを使用します。

## Tomcat9設定と社内公開

Servlet APIはWARへ含めず、javax.servletを使用します。URLはアノテーションに集約しています。Tomcat10へ配置しないでください。既存アプリと異なるコンテキスト名WorkHubで配置してください。

管理画面でサンプルアプリのURLを実際のURLへ変更し、担当部署等を確認して「公開」を選択します。初期サンプルはすべて非公開です。一般利用者には公開アプリだけ表示されます。

本番では社内DNSとHTTPSを使用してください。HTTPS運用時はweb.xmlのcookie-configへ`<secure>true</secure>`を追加します。リバースプロキシ利用時は信頼するプロキシを限定し、TomcatへHTTPS情報を正しく伝えてください。HUB_PUBLIC_ORIGINにはブラウザーから見えるオリジンを設定します。公開対象ネットワークは社内に限定してください。

DB未設定でもTomcat起動時のDB接続は行いません。アクセス時に設定不足があれば503画面を表示します。詳細はTomcatログで確認してください。別アプリの権限設定・認証は各アプリ側で行います。

## 利用方法

検索はアプリ名・説明・カテゴリの部分一致です。空欄は全件、%と_は文字として検索します。カテゴリ条件と併用できます。お気に入りはブラウザーのlocalStorageへ保存し、他端末とは同期しません。

「開く」は新しいタブで対象アプリを起動します。「デスクトップに追加」で取得した.urlファイルをダウンロードフォルダーからデスクトップへ移動してください。ダブルクリックで対象アプリを直接起動します。URL変更後は再ダウンロードが必要です。ソースコードやアプリ本体は含みません。

画像はPNG/JPEG、1枚5MB以内、4096px以内かつ1000万画素以内です。再エンコード後8MB以内、スクリーンショットは最大6枚です。画像はDBバックアップに含まれます。アプリ削除は画像・更新履歴・起動履歴も削除します。

入力値は全角英数字・記号・スペースの半角化、前後空白削除、連続空白整理を行います。説明・備考も改行や制御文字、指定の危険記号を受け付けません。URLは専用検証、パスワードは正規化せず完全一致で扱います。

利用状況はHubの起動ボタン経由のみを集計します。.urlからの直接起動は集計されません。お知らせは公開日当日から表示します。

PWAは将来拡張項目です。本版は.url方式と既存PWAアプリへのインストール案内を提供し、Hub自体のService Worker・Manifestは含みません。

## 動作確認チェックリスト

- [ ] Java17・Tomcat9で起動、ホーム画面の日本語表示
- [ ] 管理者初期設定、ログイン、ログアウト、5回失敗による15分ロック
- [ ] アプリ新規登録・編集・公開・非公開・削除
- [ ] アイコン・スクリーンショット登録と削除
- [ ] 検索・カテゴリ絞り込み・並べ替え・お気に入り
- [ ] 実アプリの起動と.urlからの直接起動
- [ ] 許可外URL、CSRFなしPOST、不正入力の拒否
- [ ] お知らせ登録・予約公開、カテゴリの追加・更新
- [ ] PC・タブレット・スマートフォンの操作と表示
- [ ] DBバックアップと復元

## 検証状況

Java17互換コンパイル、26件の境界値テスト、全JSPの事前コンパイルを実施しました。検証用Tomcat9.0.85・MySQL8.1で一覧、検索、管理者認証、アプリCRUD、画像登録、公開制御、ショートカット内容、カテゴリ、お知らせ、CSRF、ログアウトを確認しました。認証ロック検証で見つかったDATETIME返却型への依存をDB時刻比較へ修正しています。修正後のロック実機再検証、Mavenコマンドによるビルド、実社内アプリ接続、各端末での最終レイアウト確認は導入時に実施してください。

Mavenがない環境ではscripts/build-local.ps1へTomcatHomeとMysqlJarを渡すとWARを作成できます。scripts/check.ps1で境界値検証を実行できます。通常の開発・配布はMavenを使用してください。
