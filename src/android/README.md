# Android版のビルドについて

このフォルダにはAndroid版のソースと解析ライブラリを置いています。署名鍵とパスワードは公開リポジトリに含めていません。

自分でビルドする場合は、自分の署名鍵を作成し、`signing/` に置いてから `build_apk.sh` を実行してください。`signing/` は `.gitignore` で除外されています。署名鍵を公開したり、他人と共有したりしないでください。

同梱ライブラリ:

- SheetJS 0.20.3
- Mammoth 1.13.1
- PDF.js 6.5.438（legacy build）

- `xlsx.full.min.js` SHA-256 `cc015130aa8521e7f088f88898eba949ccdcbfb38df0bd129b44b7273c3a6f41`
- `mammoth.browser.min.js` SHA-256 `766d130ab1feed41391ca340ac880f04452688d435d696859b9e2f5c8bbbc10e`
- `pdf.min.mjs` SHA-256 `522ad2c83bc8a0010e7f0cc60d0892b77c8d2bf2c9702dc12288311d94270f42`
- `pdf.worker.min.mjs` SHA-256 `b4c8353ded0d88d2e2009574a29eb4e0c3ff7e942ecdf51ef5f71566a9667f31`

Android SDKは `ANDROID_HOME` または `ANDROID_SDK_ROOT` で指定できます。出力先はリポジトリ直下の `release-assets/` です。
