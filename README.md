# 未発表原稿小説読書ビューワー

未発表原稿を、外部へ送らずに読むための無料ビューワーです。

Excel原稿を、そのまま小説として縦書きで読めます。原稿の解析と本棚・読了位置・しおりの保存は、すべて端末内だけで行われます。

製作者：猫蔵（ニャンゾウ）

- X：https://x.com/nyanzou_novel
- BOOTH「猫蔵の創作工房」：https://nyan0099.booth.pm

## ダウンロード

最新版は [GitHub Releases](https://github.com/nyanzou-novel/novel-viewer/releases/tag/v1.5.2) からダウンロードしてください。

- **Android版**：[未発表原稿小説読書ビューワー_Android版_v1.5.2_20261231.apk](https://github.com/nyanzou-novel/novel-viewer/releases/download/v1.5.2/_Android._v1.5.2_20261231.apk)
- **Mac・PC版**：[未発表原稿小説読書ビューワー_Mac・PC版_v1.5.2_20261231.html](https://github.com/nyanzou-novel/novel-viewer/releases/download/v1.5.2/_Mac.PC._v1.5.2_20261231.html)
- **全部入り**：[未発表原稿小説読書ビューワー_v1.5.2_無料公開版_20261231.zip](https://github.com/nyanzou-novel/novel-viewer/releases/download/v1.5.2/_v1.5.2_._20261231.zip)

## 配布ファイルのSHA-256

- `未発表原稿小説読書ビューワー_Android版_v1.5.2_20261231.apk` SHA-256 `f131f9d07a9c853c829f897d21f21433d250c267336fc4b7f2e48d9087391afd`（GitHub上のファイル名 `_Android._v1.5.2_20261231.apk`）
- `未発表原稿小説読書ビューワー_Mac・PC版_v1.5.2_20261231.html` SHA-256 `bc11a4146b5cf809a6d760b7f0349cc8c46b90a03dc28aad7f834b109b3ba77b`（GitHub上のファイル名 `_Mac.PC._v1.5.2_20261231.html`）
- `未発表原稿小説読書ビューワー_v1.5.2_無料公開版_20261231.zip` SHA-256 `980476f2bd7e8460be628ec15a3230758cfc071f17f1cf5cd6b5cd2bbdaab40e`（GitHub上のファイル名 `_v1.5.2_._20261231.zip`）

## iPhone / iPad

iPhone・iPadではPWA版を使います。[iPhone・iPad版](https://nyanzou-novel.github.io/novel-viewer/)をSafariで開き、「共有」→「ホーム画面に追加」を選んでください。

PWA版のファイルは [`docs/`](docs/) にあります。

## できること

- TXT / XLSX / XLS / CSV / DOCX / PDF / 本文貼り付けに対応
- Excelはシート名を見出しとして取り込み、話ごとに目次から移動可能
- 縦書き（横スクロール）／縦書き（縦スクロール）／横書き
- 起動時はホーム画面に本棚が並び、タイトルを選ぶと前回読んだ続きから開く
- 作品ごとに読了位置を自動保存。別に残したい場所へしおりも保存可能
- ルビ（｜漢字《かんじ》）と傍点（《《強調》》）の表示に対応
- 本文検索、文字サイズ、明朝／ゴシック、背景テーマ切り替え
- 本棚バックアップの保存・復元

## 使い方

### Android

APKをAndroid端末で開いてインストールしてください。提供元不明アプリのインストール許可や、Play Protectの警告が出る場合があります。内容を確認したうえで、自己責任でインストールしてください。

### Mac・PC

HTMLファイルをダウンロードし、Safari / Chrome / Edgeで開いてください。単体HTMLなので、ほかのファイルを同じ場所に置く必要はありません。

## プライバシー

読み込んだ小説、本棚、読了位置、しおりは端末・ブラウザ内に保存されます。作品本文を外部サーバーへ送信する機能はありません。PWAの初回表示ではGitHub Pagesへ接続しますが、解析ライブラリも同じ場所から取得します。Android版は自動バックアップ対象から外しています。

ブラウザのサイトデータ削除、アプリ削除、端末容量不足などで本棚が消える場合があります。大事な本棚は「📚 本棚」→「バックアップ保存」で時々保存してください。

## 注意

- PDFは文字情報のあるPDFだけ読めます。画像だけのPDFはOCRが必要です。
- 原稿ファイルそのものは変更しません。
- 無保証です。利用によって生じた損害について、作者は責任を負いません。

## ソース

- [`docs/`](docs/)：iPhone・iPad用PWA／GitHub Pages
- [`src/android/`](src/android/)：Android版
- [`src/pc/`](src/pc/)：Mac・PC単体HTML生成スクリプト
- [`licenses/`](licenses/)：使用ライブラリのライセンス

Android署名鍵とパスワードは公開していません。

## 使用ライブラリ

SheetJS 0.20.3、Mammoth 1.13.1、PDF.js 6.5.438 を使用しています。解析ライブラリは同梱しており、PWAでもCDNへ接続しません。各ライセンスは [`licenses/`](licenses/) をご覧ください。

## ライセンス

未発表原稿小説読書ビューワー本体は PolyForm Noncommercial License 1.0.0 です。非営利目的であれば、自分で使うこと、そのまま再配布すること、改造して再公開することができます。お金を取って売ること、その他営利目的で使うことはできません。詳しくは [`LICENSE.md`](LICENSE.md) をご覧ください。

第三者ライブラリには各ライセンスが適用されます。
