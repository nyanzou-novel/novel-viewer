# -*- coding: utf-8 -*-
"""PC/Macで単体HTMLとして開ける未発表原稿小説読書ビューワーを生成する。"""
from pathlib import Path
import base64
import hashlib
import re

VERSION = 'v1.4.1'
BUILD_DATE = '20261224'

# このファイルは src/pc/ と作業用フォルダの両方から実行できる。
_here = Path(__file__).resolve()
if (_here.parents[1] / 'android/assets/index.html').exists():
    base = _here.parents[1] / 'android/assets'
    out = _here.parents[2] / f'release-assets/未発表原稿小説読書ビューワー_Mac・PC版_{VERSION}_{BUILD_DATE}.html'
else:
    base = Path.home() / 'workspace/novel_viewer_android/assets'
    out = Path.home() / f'workspace/your_files/novel_viewer_pc/未発表原稿小説読書ビューワー_Mac・PC版_{VERSION}_{BUILD_DATE}.html'

html = (base / 'index.html').read_text(encoding='utf-8')

def replace_once_required(src, target, replacement, label):
    if target not in src:
        raise RuntimeError(f'置換対象が見つかりません: {label}')
    return src.replace(target, replacement, 1)

# ライブラリ展開前にPDF.jsローダーを挿入する。
pdf_b64 = base64.b64encode((base / 'lib/pdf.min.mjs').read_bytes()).decode('ascii')
worker_b64 = base64.b64encode((base / 'lib/pdf.worker.min.mjs').read_bytes()).decode('ascii')
loader = f"""<script>
window.__PDFJS_LOADER__=async()=>{{
  if(window.__PDFJS_MODULE__)return window.__PDFJS_MODULE__;
  const decode=b64=>{{
    const bin=atob(b64),bytes=new Uint8Array(bin.length);
    for(let i=0;i<bin.length;i++)bytes[i]=bin.charCodeAt(i);
    return bytes;
  }};
  const pdfUrl=URL.createObjectURL(new Blob([decode('{pdf_b64}')],{{type:'text/javascript'}}));
  const workerUrl=URL.createObjectURL(new Blob([decode('{worker_b64}')],{{type:'text/javascript'}}));
  try{{
    const mod=await import(pdfUrl);
    mod.GlobalWorkerOptions.workerSrc=workerUrl;
    URL.revokeObjectURL(pdfUrl);
    window.__PDFJS_MODULE__=mod;
    return mod;
  }}catch(err){{
    URL.revokeObjectURL(pdfUrl);
    URL.revokeObjectURL(workerUrl);
    throw err;
  }}
}};
</script>
"""
html = replace_once_required(html, '<style>', loader + '<style>', '<style>')

html = re.sub(r'<link\s+rel="icon"[^>]*>\r?\n?', '', html, count=1)
html, title_count = re.subn(r'<title>.*?</title>', f'<title>未発表原稿小説読書ビューワー Mac・PC版 {VERSION}</title>', html, count=1, flags=re.DOTALL)
if title_count != 1:
    raise RuntimeError('置換対象が見つかりません: <title>')

license_comment = f"""<!--
未発表原稿小説読書ビューワー Mac・PC版 {VERSION}
Required Notice: Copyright (c) 2026 猫蔵
本体ライセンス: PolyForm Noncommercial License 1.0.0
https://polyformproject.org/licenses/noncommercial/1.0.0
非営利目的の利用・再配布・改造再公開は可能。営利目的は不可。
第三者ライブラリ: SheetJS 0.20.3 (Apache License 2.0), Mammoth 1.13.1 (BSD-2-Clause), PDF.js 6.5.438 (Apache License 2.0)
各ライセンス全文は配布ZIPの LICENSE.md と licenses/ フォルダを参照。
-->
"""
html = replace_once_required(html, '<head>', '<head>\n' + license_comment, '<head>')

for name in ('xlsx.full.min.js', 'mammoth.browser.min.js'):
    raw_code = (base / 'lib' / name).read_text(encoding='utf-8')
    code = re.sub(r'</script', '<\\/script', raw_code, flags=re.IGNORECASE)
    tag = f'<script src="./lib/{name}"></script>'
    html = replace_once_required(html, tag, f'<script>\n{code}\n</script>', tag)

out.parent.mkdir(parents=True, exist_ok=True)
out.write_text(html, encoding='utf-8')
data = out.read_bytes()
print(out, len(data), hashlib.md5(data).hexdigest(), hashlib.sha256(data).hexdigest())
