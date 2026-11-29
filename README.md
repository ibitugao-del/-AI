# 人格形成型AI — Ver.0.3.1（試作）

Pixel 9a / Gemma-4-E2B-it / LiteRT-LM。INTERNET権限なし。端末内保存、クラウドバックアップなし。
会話・設定の2画面。初期人格は未形成。人格を直接編集する画面なし。実際の自我・感情・意識を証明するものではない。

## 0.3
- 会話の直近20発言（最大3600文字）と関連記憶を明確に区別し、直前の話題を優先する指示。モデルによる誤解は残り得る。
- 30秒操作のないフォアグラウンド待機時、最大毎分1回、未整理の発言を分類し、その後未内省の会話を振り返る。低電池20%未満・省電力・中程度以上の発熱では開始しない。入力中は開始しない。設定から停止可能。開始済み処理は完了まで続く場合がある。
- 内省は発言に関連づけて保存。興味・価値観・考察は暫定的なものとして最近の記録を次の会話に渡す。6回目以降の内省で名前をAIが選択することができる（空欄可）。モデルの出力は検証が必要。感情・関係性の独立モデル、任意の話題の自律選択、先回りの発話はまだ未実装。
- JSONバックアップは旧形式を拡張し、原文・分類・内省・命名を保存。旧版から復元できる。外部ファイルの編集を暗号学的に防止するものではない。ローカル保存先を選び個人情報の流出を避ける。
- 同じapplicationId。旧debug署名との互換性はない場合があるため、旧版削除前に必ずバックアップ。

## 固定署名の設定
GitHub Settings > Secrets and variables > Actions に以下を登録。
ANDROID_KEYSTORE_B64: 利用者が管理するPKCS12 keystoreのbase64文字列。
ANDROID_KEYSTORE_PASSWORD: keystoreと鍵の共通パスワード。
鍵aliasは personality。秘密鍵・パスワードはリポジトリにコミットしない。
PCでJava keytoolが使える場合の作成例:
```
keytool -genkeypair -keystore personality.p12 -storetype PKCS12 -alias personality -keyalg RSA -keysize 3072 -validity 10000
```
Windows PowerShellでbase64化する例:
```
[Convert]::ToBase64String([IO.File]::ReadAllBytes((Resolve-Path .\personality.p12))) | Set-Clipboard
```
keystore原本は安全に保管。GitHub Secretsから後で読み戻すことはできない。
両方未設定時はdebug APK、両方設定時は署名済みAPKを生成。一方だけ設定時は失敗する。
署名変更は旧版から一度だけ手動移行が必要。固定鍵で実機検証後、以後同じ鍵を使用する。

## モデル
https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm
.litertlmを端末に取得して導入する。0.3のビルドと実機検証はこれから。

## 0.3.1 会話画像エクスポート
会話画面の「会話を画像化」で、保存された全発言を時系列・話者・時刻付きのPNGに変換する。長文も行境界で複数ページに分割する。Pictures/PersonalityAI に保存し、利用者が選択した場合だけAndroid共有画面を開く。50枚を超える場合は写真アプリから分けて共有。会話原文のみを出力し、内部の記憶・内省・指示は含めない。保存された画像はアプリ内の会話削除と独立しているため、不要なら写真アプリから削除する。0.3.1の実機動作は未検証。署名鍵は未登録の場合debugのまま。
