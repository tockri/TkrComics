# 調査結果: AIがスムーズに開発するための環境

調査日: 2026-12-25

## 結論

| 確認したいこと | 結果 | 補足 |
| --- | --- | --- |
| AIがテストを実行して結果を確認できるか | できる | 単体テスト・端末上のテストとも実行し、結果を読めた |
| AIがUIを確認できるか | できる | エミュレータの画面を画像で取得し、UI要素も読めた |
| AIが静的検証を実行して結果を確認できるか | できる | Android Lint が動く。Kotlin の整形・静的解析ツールは未導入 |

追加インストールなしで開発を始められる。

## 環境

- アプリ: Kotlin + Jetpack Compose のテンプレート状態（`Hello Android!` を表示するだけ）
- AGP 9.5.3 / Gradle 9.6.0 / Kotlin 2.2.10 / minSdk 34 / targetSdk 37
- Java: `JAVA_HOME` は Corretto 26.0.2。Gradle デーモンは `gradle-daemon-jvm.properties` で 25 を指定
- Android SDK: `%LOCALAPPDATA%\Android\Sdk`（platform 37.0、build-tools 36.0.0）
- `adb` と `emulator` は PATH にないため、フルパスで呼ぶ
- AVD: `Pixel_Tablet`（API 36、2560x1600）と `Medium_Phone_API_37.0`

## 確認した内容

### テスト

| 種類 | コマンド | 結果 |
| --- | --- | --- |
| 単体テスト | `.\gradlew.bat testDebugUnitTest` | 1件成功 |
| 端末上のテスト | `.\gradlew.bat connectedDebugAndroidTest` | 既存の1件と、一時的に足した Compose UI テスト1件が成功（約38秒） |

- わざと失敗するテストを一時的に足し、失敗したテスト名・行番号と終了コード 1 が返ることを確認した。
- 一時的に足したテストは2つとも削除済み。
- 結果の場所: `app/build/test-results/`、`app/build/outputs/androidTest-results/`
- 端末上のテストには、起動中のエミュレータか実機が必要。

### UI

起動中の `Pixel_Tablet` で次を確認した。

- `adb install` と `am start` でアプリを入れて起動できる
- `screencap` で画面を画像として取得し、AIが見られる
- `uiautomator dump` で文字・位置などのUI要素を読める
- `input` でスワイプとキー操作を送れる
- `logcat` でログを読める
- AIがエミュレータを起動できる（2台目として `Medium_Phone_API_37.0` を画面なしで起動して確認）

未確認:

- アプリ内のタップ操作（まだ操作できる部品がない）
- 実機での動作と、操作感・滑らかさの評価（最終確認はユーザーに依頼する）

### 静的検証

- `.\gradlew.bat lintDebug`: エラー 0件、警告 17件。結果は `app/build/reports/lint-results-debug.txt`
- 警告の内訳: 依存ライブラリ等の更新 7件、未使用の色 7件、不要なラベル 1件、不要なOSバージョン判定 1件、古い lifecycle の Lint 部品が読み込めない 1件
- 単体テスト + Lint + デバッグビルドの同時実行は約45秒
- ktlint や detekt など、Kotlin の整形・静的解析ツールは設定されていない

## 確認事項（確認済み: すべて推奨どおり）

- A. 上記のコマンドと `adb` の場所を `.claude/rules/testing.md` に書く。`issue-workflow.md` が `testing.md` を参照しているが、まだ存在しない。**推奨: 書く**
- B. Kotlin の整形・静的解析ツールを入れるか。**推奨: 今は入れず Lint だけで始め、コードが増えたら検討する**
- C. 依存ライブラリの更新。**推奨: この issue には含めず、別の issue で行う**
