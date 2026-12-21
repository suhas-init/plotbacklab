"""Assemble a dependency-free, file:// compatible offline laboratory."""
import argparse
import csv
import json
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
TARGET = ROOT / 'docs/media/evidence-lab.html'


def render():
    series = []
    data = ROOT / 'docs/research/science/periods.csv'
    with data.open(encoding='utf8') as f:
        for r in csv.DictReader(f):
            if r['damping'] == 'air' and r['trial'] == '1':
                series.append([float(r[k]) for k in ('length_m', 'period_s', 'finite_s')])
    assert len(series) == 5
    parts = ['const labMeasurements = ' + json.dumps(sorted(series)) + ';']
    for source in ('../../benchmarks/evidence/policy', '../../benchmarks/duo/replay',
                   'graph', 'teacher', 'access', 'measure', 'cases', 'models', 'lab'):
        code = (HERE / (source + '.js')).read_text(encoding='utf8')
        assert '</script' not in code.lower(), source
        parts.append(code)
    return (HERE / 'shell.html').read_text(encoding='utf8').replace(
        '/* STYLES */', (HERE / 'lab.css').read_text(encoding='utf8')).replace(
        '/* APP */', '\n;\n'.join(parts))


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--check', action='store_true')
    if parser.parse_args().check:
        if TARGET.read_bytes() != render().encode():
            raise SystemExit('Rebuild with python3 tools/lab/build.py')
    else:
        TARGET.write_bytes(render().encode())
