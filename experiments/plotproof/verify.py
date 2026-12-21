"""Build PlotProof, run offline checks and regenerate the evidence."""
import sys
import os
from pathlib import Path
import shutil


ROOT = Path(__file__).resolve().parent
os.chdir(ROOT)

def build():
    code = '\n'.join(Path(f'src/{name}.js').read_text() for name in (
        'graph', 'scan', 'audio', 'app', 'editor', 'verify', 'tools', 'events'))
    html = Path('src/shell.html').read_text().replace('/*STYLE*/', Path('src/style.css').read_text())
    target = ROOT / 'index.html'
    target.write_text(html.replace('/*CODE*/', code))
    return target.read_text()

if __name__ == '__main__':
    for directory in ('screenshots','results'):
        Path(directory).mkdir(exist_ok=True)
    app = build()
    if '--build' in sys.argv:
        sys.exit()
    sys.path.insert(0,str(ROOT/'tests'))
    from playwright.sync_api import sync_playwright
    from bench import bench
    from ui import verify_ui
    with sync_playwright() as pw:
        b=pw.chromium.launch(executable_path=shutil.which('chromium') or shutil.which('google-chrome'))
        p=b.new_page(offline=True)
        p.set_content(app)
        if '--ui' not in sys.argv:
            bench(p)
        verify_ui(b,app)
        b.close()
