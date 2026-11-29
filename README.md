# 人格形成型AI — Ver.0.1（未検証の試作）

Pixel 9aを主対象、Pixel 6aを軽量化検証対象とするAndroidアプリ。
初期人格は未形成。名前・価値観・興味・関係性は経験から形成し、直接編集は提供しない。学習済みモデルの性質は残る。自我や実際の感情を実証するものではない。

## この版
- LiteRT-LM / Gemma-4-E2B-it の端末内推論（GPU・CPU切替）
- Androidファイル選択からモデルを導入。モデルはAPKに同梱しない。
- 会話履歴を内部ストレージに保存、再起動後も閲覧可能。直近の履歴を推論へ渡す。
- 人格情報の閲覧専用画面。初期人格の未形成状態を表示する。
- 自動内省・人格更新・感情・命名はまだ未実装。会話の生成結果を人格形成済みとは扱わない。
- INTERNET権限なし、Androidクラウドバックアップ無効。

## ビルド
GitHub Actionsの Android build を実行し、Artifactsの personality-ai-v0.1-debug を取得する。ZIPを展開しAPKをインストールする。開発用署名のAPKであり、以後の更新時は同じ署名が必要。GitHubの一時環境で生成したdebug鍵は固定されないため、正式な継続利用前に署名鍵の管理を決める。

## モデル導入
https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm からモデルファイルをブラウザで取得し、アプリの「モデルを選択」から選ぶ。配布元で利用条件を確認する。AI Edge Galleryの専用領域にあるモデルは直接利用できない場合がある。コピーのためモデル容量相当の空き領域が追加で必要。導入後は機内モードで検証する。

## 検証状況
ソース段階。実機での推論・ビルドは未確認。GPU失敗時はCPUを選択して再試行。長文・長時間利用の発熱やメモリ不足は要検証。

参考: https://developer.android.com/agents/skills/device-ai/litert/litert-lm/skill
