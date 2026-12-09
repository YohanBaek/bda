from pathlib import Path
import base64,json,hashlib,csv,io,re
root=Path('D:/WORKSPACE/bda');work=root/'build/analysis/uiux-preview-20261207';out=root/'outputs/uiux-preview-20261207';out.mkdir(parents=True,exist_ok=True)
data=json.loads((work/'prototype-data.json').read_text(encoding='utf8'))
lookup={f['id']:f for f in data['fields']}
data['fields']=[lookup[k] for g in data['groups'] for k in g['fieldIds']]
assert len(data['fields'])==231 and len({f['id'] for f in data['fields']})==231
instrument=next(s['order'] for s in data['outline'] if s['title'].strip()=='기기')
for s in data['outline']:s['inPhase']=s['scope']!='BODY' or s['order']<=instrument
for c in data['collections']:
 c.setdefault('groupLabel','시약·기기 사용 목록')
 c.setdefault('type','COLLECTION')
 c.setdefault('path','과제·문서 > 분석재료·기기 > '+c['label'])
 c.setdefault('example','프로젝트에서 선택한 N행')
 for col in c['columns']:
  assert col['fieldRowId'] in lookup
template=Path(__file__).with_name('template.html').read_text(encoding='utf8')
logo=base64.b64encode((root/'src/main/resources/static/branding/bda-reference.png').read_bytes()).decode()
raw=json.dumps(data,ensure_ascii=False,separators=(',',':')).replace('<','\\u003c').replace('\u2028','\\u2028').replace('\u2029','\\u2029')
html=template.replace('__LOGO__','data:image/png;base64,'+logo).replace('__DATA__',raw)
assert '__DATA__' not in html and '__LOGO__' not in html
file=out/'BDA_UIUX_Offline_Preview_AllFields_20261207.html';file.write_text(html,encoding='utf8')
script=re.findall(r'<script>([\s\S]*?)</script>',html)[0];(work/'preview-script.js').write_text(script,encoding='utf8')
headers=['한글 항목명','입력 단계','의미 키','물리 원천','Field ID','카탈로그 개정','입력 구분','형식','단위']
buffer=io.StringIO();w=csv.writer(buffer);w.writerow(headers)
for f in data['fields']:w.writerow([f['label'],f['groupLabel'],f['key'],f['physical'],f['fieldId'],f['catalogId'],f['mode'],f['type'],f['unit']])
(out/'BDA_전체_매핑항목_231개_20261207.csv').write_text('\ufeff'+buffer.getvalue(),encoding='utf8')
(work/'embedded-data.json').write_text(json.dumps(data,ensure_ascii=False,indent=2),encoding='utf8')
print(json.dumps({'html':str(file),'bytes':file.stat().st_size,'fields':len(data['fields']),'occurrences':len(data['occurrences']),'toc':len(data['outline']),'collections':len(data['collections'])},ensure_ascii=False))
