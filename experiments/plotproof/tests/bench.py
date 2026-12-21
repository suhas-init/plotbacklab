import json
from collections import Counter
from pathlib import Path

def bench(page):
    for name in ('benchmark','measure'):
        page.add_script_tag(content=Path('tests/'+name+'.js').read_text())
    assert page.evaluate('invariants()')
    acoustics=page.evaluate('testAudio()')
    Path('results/acoustics.json').write_text(json.dumps(acoustics,indent=1)+'\n')
    assert max(r['fundamental_error'] for r in acoustics)<1
    assert max(r['dominant_error'] for r in acoustics)<1
    summary={}
    for split,start,count in [('development',3100,2),('evaluation',71200,32)]:
        rows=[]
        for i in range(count):
            rows.extend(page.evaluate('''async start=>{
              const batch=[];
              for(const [j,c] of cases.entries())batch.push(await runCase(start+j,c));
              return batch;
            }''',start+16*i))
        Path('results/'+split+'.jsonl').write_text(''.join(json.dumps(r)+'\n' for r in rows))
        stats={}
        for method in ['actual','baseline']:
            counts=Counter((r['expected'],r[method]) for r in rows)
            stats[method]={key:{out:counts[key,out] for out in ('verified','disputed','refused')}
                           for key in ('verified','disputed','refused')}
        errors=[r['max_error_px'] for r in rows if r['max_error_px'] is not None]
        summary[split]=dict(cases=len(rows),confusion=stats,error_cases=len(errors),
            worst_pixel_error=max(errors),mean_case_max_error=sum(errors)/len(errors))
        print(split,stats['actual'],flush=True)
    summary['audio']={'signals':len(acoustics),'max_fundamental_error_hz':max(r['fundamental_error'] for r in acoustics),
                      'max_dominant_error_hz':max(r['dominant_error'] for r in acoustics)}
    Path('results/summary.json').write_text(json.dumps(summary,indent=2)+'\n')
    # Write every row and the summary before signalling a regression.
    for split in ('development','evaluation'):
        for expected,counts in summary[split]['confusion']['actual'].items():
            assert counts[expected]==sum(counts.values()), (split,expected,counts)
    assert summary['evaluation']['worst_pixel_error']<3
