"""One offline gate for the browser companion, published tables and local links."""
import csv
import json
from pathlib import Path
import re
import subprocess
import sys
from urllib.parse import unquote, urlsplit

ROOT = Path(__file__).resolve().parents[1]


def run(*args):
    print('+', *args, flush=True)
    subprocess.run(args, cwd=ROOT, check=True)


def links():
    broken = []
    count = 0
    files = [ROOT / 'README.md']
    for folder in ('docs', 'benchmarks', 'tools/science_validation', 'tools/lab'):
        files.extend((ROOT / folder).rglob('*.md'))
    for file in files:
        for path in re.findall(r'\]\(([^)\s]+)\)|(?:src|href)="([^"]+)"', file.read_text()):
            url = urlsplit(''.join(path))
            if url.scheme or not url.path:
                continue
            count += 1
            if not (file.parent / unquote(url.path)).exists():
                broken.append((file.relative_to(ROOT), url.path))
    if broken:
        raise ValueError(broken)
    print(count, 'local document links checked')


def consistency():
    data = json.loads((ROOT / 'docs/research/science/results.json').read_text())
    table = (ROOT / 'benchmarks/evidence/results.csv').read_text().splitlines()
    cases = [r for r in csv.DictReader(table) if r['split'] == 'evaluation']
    score = sum(r['expected']==r['evidence'] for r in cases)
    expected = [f'{score}/{len(cases)}']
    for key in ['ideal', 'finite_amplitude']:
        expected.append(f"{1000 * data['observations'][key]['mae']:.2f} ms")
    for f in ('README.md','docs/research/VALIDATION_REPORT.md'):
        for phrase in expected:
            if phrase not in (ROOT / f).read_text():
                raise ValueError(f'Stale results in {f}, expected {phrase}')


if __name__ == '__main__':
    py = sys.executable
    run(py, '-B', 'tools/science_validation/run_all.py')
    run(py, '-B', 'tools/lab/build.py', '--check')
    run('node', '--test', *sorted(str(p.relative_to(ROOT)) for p in (ROOT/'tools/lab').glob('*.test.js')))
    for folder in ('evidence', 'duo', 'access'):
        run('node', 'benchmarks/'+folder+'/run.js')
    run(py, '-B', '-m', 'unittest', 'discover', '-s', 'benchmarks/access')
    for script in ('tools/demo/check_pendulum.py', 'benchmarks/duo/check_replay.py',
                   'benchmarks/access/check_ui.py', 'tools/lab/check_lab.py'):
        run(py, '-B', script)
    links()
    consistency()
    print('Evidence Lab verification passed.')
