# テストと確認の手順

コマンドは PowerShell で、プロジェクトのルートから実行する。

## 実装後に行うこと

| 変更内容 | 行う確認 |
| --- | --- |
| コードやリソースの変更すべて | detekt・単体テスト・Lint・デバッグビルド |
| 画面や操作の変更 | 上記 + 端末上のテスト + 画面の確認 |
| ドキュメントのみ | 不要 |

- 失敗やスキップは、そのまま報告する。
- detekt の違反は 0件、Lint のエラーは 0件を保つ。変更によって Lint の警告を増やさない。
- detekt の違反は原則コードを直す。ルールの無効化や `@Suppress` は、理由を添えてユーザーに確認する。
- 実機での操作感・滑らかさは、ユーザーに確認を依頼する。

## detekt・単体テスト・Lint・ビルド

```powershell
.\gradlew.bat detektMain detektTest testDebugUnitTest lintDebug assembleDebug --continue --console=plain
```

- detekt 結果: コンソール、または `app/build/reports/detekt/*.md`
- テスト結果: `app/build/test-results/testDebugUnitTest/*.xml`
- Lint 結果: `app/build/reports/lint-results-debug.txt`

### detekt の自動整形

書式の違反は自動で直せる。`detektMain` / `detektTest` では `--auto-correct` を指定できないので、個別のタスクに付ける。

```powershell
.\gradlew.bat detektDebug --auto-correct detektDebugUnitTest --auto-correct detektDebugAndroidTest --auto-correct --continue --console=plain
```

- 実行後に `git diff` で変更を確認し、上の検証をもう一度実行する。整形した直後の実行では、直った違反も表示されることがある。
- 設定は `config/detekt/detekt.yml`（標準設定との差分だけを書く）。
- detekt・ktlint ルール・Compose Rules は対応バージョンが決まっているので、まとめて更新する。

## エミュレータ

`adb` と `emulator` は PATH にないため、フルパスで呼ぶ。

```powershell
$sdk = "$env:LOCALAPPDATA\Android\Sdk"
$adb = "$sdk\platform-tools\adb.exe"
& $adb devices
```

- 基準の端末は `Pixel_Tablet`（API 36、2560x1600）。起動済みならそれを使う。
- 起動していなければ、バックグラウンドで起動する。

```powershell
& "$sdk\emulator\emulator.exe" -avd Pixel_Tablet
```

- `& $adb -s <端末名> shell getprop sys.boot_completed` が `1` になれば起動完了。
- 自分で起動したものだけを `& $adb -s <端末名> emu kill` で終了する。ユーザーが起動したものは終了しない。

## 端末上のテスト

複数の端末がつながっていても対象が1台になるよう、必ず `ANDROID_SERIAL` を指定する。

```powershell
$env:ANDROID_SERIAL = "emulator-5554"
.\gradlew.bat connectedDebugAndroidTest --console=plain
```

- 結果: `app/build/outputs/androidTest-results/connected/debug/*.xml`
- **終了後、アプリは端末からアンインストールされ、アプリ内のデータも消える。** 実機では、ユーザーの了承なしに実行しない。

## 画面の確認

```powershell
$env:ANDROID_SERIAL = "emulator-5554"
.\gradlew.bat installDebug --console=plain
& $adb shell am start -W -n tk.tkr.tkrcomics/.MainActivity
& $adb shell screencap -p /data/local/tmp/ui.png
& $adb pull /data/local/tmp/ui.png app/build/ui.png
```

- `app/build/ui.png` を画像として開いて確認する。
- UI要素の文字と位置: `& $adb shell uiautomator dump /data/local/tmp/ui.xml` の後に `& $adb shell cat /data/local/tmp/ui.xml`
- 操作: `& $adb shell input tap X Y`、`& $adb shell input swipe X1 Y1 X2 Y2 ミリ秒`
- クラッシュログ: `& $adb logcat -b crash -d -t 50`（他のアプリの分も混ざるので、パッケージ名を確認する）
