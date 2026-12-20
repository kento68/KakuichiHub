USE kakuichi_hub;
-- 新規DBに1回だけ投入する。既存アプリの実URLは管理画面で確認・変更してから公開する。
INSERT INTO categories(name,display_order) VALUES ('生産管理',10),('品質管理',20),('設備管理',30),('人事・労務',40),('情報共有',50),('業務支援',60),('その他',70);
INSERT INTO applications(name,description,category_id,launch_url,version,department,usage_text,color,published,display_order) VALUES
('生産管理システム','生産計画・実績の管理を行います。',1,'/ProductionManagement/','1.2.0','生産管理部','「開く」から業務画面へアクセスしてください。','blue',0,10),
('品質管理システム','検査結果や不良情報の管理を行います。',2,'/QualitySystem/','1.1.0','品質管理部','「開く」から業務画面へアクセスしてください。','green',0,20),
('人事管理システム','従業員情報・勤怠・申請の管理です。',4,'/HumanResources/','2.0.0','総務部','「開く」から業務画面へアクセスしてください。','purple',0,30),
('社内Wiki','業務マニュアルや手順書を共有します。',5,'/kakuichiWiki/','1.0.0','総務部','カテゴリやキーワードから必要な情報を探してください。','orange',0,40),
('文書管理システム','社内文書の登録・検索・管理を行います。',6,'/DocumentManagement/','1.3.0','総務部','「開く」から文書の検索を開始してください。','cyan',0,50),
('経営ダッシュボード','各種の業績データを可視化します。',7,'/ManagementDashboard/','1.0.0','経営企画部','表示対象の期間を選択してください。','purple',0,60);
INSERT INTO app_versions(application_id,version,changes) SELECT id,version,'WorkHubへ初回登録' FROM applications;
INSERT INTO announcements(title,body,publish_date,published) VALUES
('WorkHubへようこそ','社内の業務アプリをまとめて検索・起動できます。お気に入りを登録すると、よく使うアプリにすぐアクセスできます。',CURRENT_DATE,1),
('デスクトップにアプリを追加できます','「デスクトップに追加」でダウンロードした.urlファイルをデスクトップへ移動してください。',CURRENT_DATE,1),
('ショートカットの更新について','アプリのURLが変更された場合は、ショートカットを再ダウンロードしてください。',CURRENT_DATE,1);
-- 管理者はAdminSetup CLIで作成する。共通の初期パスワードは配布しない。
