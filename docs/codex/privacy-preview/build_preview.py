from pathlib import Path
import argparse
import html
import re

BASE=Path(__file__).resolve().parent
SOURCES=BASE.parent
OUTPUT=BASE.parents[2]/'build/privacy-preview'
CSS=(BASE/'privacy-preview-style.css').read_text()
# Indentation levels inside an article: two spaces per level in the Markdown source.
LEVEL_CSS='.policy p.lv1{padding-left:1.5em}.policy p.lv2{padding-left:3em}.policy p.lv3{padding-left:4.5em}.policy p.lv0,.policy p.lv1,.policy p.lv2,.policy p.lv3{margin-bottom:.45em}'
ARTICLES=13
# Plain host names in the text that become links. http:// addresses stay text: the edge only allows https.
AUTOLINK=re.compile(r'(?<![/\w.])(privacy\.kisa\.or\.kr|www\.kopico\.go\.kr|www\.spo\.go\.kr|datenschutz\.hessen\.de)(?![\w/])')
LOCALES={
 'ko': {
  'path':'/', 'heading':re.compile(r'^## (제(\d+)조.*)$',re.M),
  'description':'프랑크푸르트 한마음교회 개인정보 처리방침',
  'skip':'본문으로 바로가기', 'brand_top':'한마음교회 – 맨 위로', 'language':'언어', 'contact':'개인정보 문의',
  'eyebrow':'개인정보 처리방침', 'meta':'Android & iOS · 한국어',
  'toc_label':'이 페이지의 내용', 'toc_aria':'목차', 'top':'맨 위로',
 },
 'en': {
  'path':'/en/', 'heading':re.compile(r'^## (Article (\d+) .*)$',re.M),
  'description':'Privacy policy of Hanmaum Church Frankfurt',
  'skip':'Skip to content', 'brand_top':'한마음교회 – back to top', 'language':'Language', 'contact':'Privacy contact',
  'eyebrow':'PRIVACY POLICY', 'meta':'Android & iOS · English',
  'toc_label':'ON THIS PAGE', 'toc_aria':'Table of contents', 'top':'Back to top',
 },
}
NAMES={'ko':'한국어','en':'English'}

def esc(value):return html.escape(value)

def inline(value):
 value=esc(value)
 return AUTOLINK.sub(r'<a href="https://\1" target="_blank" rel="noopener noreferrer">\1</a>',value)

def paragraphs(content):
 result=[]
 for line in content.splitlines():
  if not line.strip():continue
  level=min((len(line)-len(line.lstrip(' ')))//2,3)
  result.append(f'<p class="lv{level}">'+inline(line.strip())+'</p>')
 return ''.join(result)

def build(locale,ui):
 text=(SOURCES/f'privacy-policy.{locale}.draft.md').read_text()
 title_match=re.match(r'# (.+)\n',text)
 if not title_match:raise ValueError(f'{locale}: missing title')
 title=title_match.group(1).strip()
 parts=ui['heading'].split(text[title_match.end():])
 intro=parts[0].strip()
 sections=[];toc=[]
 for i in range(1,len(parts),3):
  heading=parts[i];n=int(parts[i+1]);content=parts[i+2]
  if n!=len(sections)+1:raise ValueError(f'{locale}: article {n} out of order')
  slug=f'article-{n}'
  sections.append(f'<section id="{slug}" class="policy-section" aria-labelledby="heading-{n}"><div class="section-heading"><span class="section-number" aria-hidden="true">{n:02}</span><h2 id="heading-{n}">{inline(heading)}</h2></div>'+paragraphs(content)+'</section>')
  toc.append(f'<li><a href="#{slug}"><span aria-hidden="true">{n:02}</span>{esc(heading)}</a></li>')
 if len(sections)!=ARTICLES:raise ValueError(f'{locale}: expected {ARTICLES} articles, got {len(sections)}')
 language_nav='<nav class="language-nav" aria-label="'+esc(ui['language'])+'">'+''.join('<a href="'+LOCALES[lang]['path']+'" lang="'+lang+'" hreflang="'+lang+'"'+(' aria-current="page"' if lang==locale else '')+'>'+NAMES[lang]+'</a>' for lang in LOCALES)+'</nav>'
 alternate=''.join('<link rel="alternate" hreflang="'+lang+'" href="'+value['path']+'">' for lang,value in LOCALES.items())
 page=f'''<!doctype html>
<html lang="{locale}"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1"><meta name="color-scheme" content="light dark"><meta name="robots" content="noindex, nofollow"><meta name="description" content="{esc(ui['description'])}"><title>{esc(title)}</title>{alternate}<style>{CSS}{LEVEL_CSS}</style></head>
<body id="top"><a class="skip" href="#policy">{esc(ui['skip'])}</a>
<div class="container"><header class="site-header"><a class="brand" href="#top" aria-label="{esc(ui['brand_top'])}"><svg class="brand-symbol" viewBox="0 0 90 75" fill="#b6cb33" aria-hidden="true" focusable="false"><rect x="20" y="0" width="17" height="17" rx="2.7"/><rect x="39" y="6" width="12" height="11" rx="1.8"/><rect x="0" y="19" width="17" height="17" rx="2.7"/><rect x="20" y="19" width="17" height="17" rx="2.7"/><rect x="39" y="19" width="17" height="17" rx="2.7"/><rect x="59" y="19" width="8" height="9" rx="1.3"/><rect x="77" y="22" width="6" height="6" rx="1"/><rect x="67" y="29" width="7" height="7" rx="1.1"/><rect x="86" y="29" width="4" height="4" rx="1"/><rect x="20" y="39" width="17" height="17" rx="2.7"/><rect x="39" y="39" width="9" height="8" rx="1.3"/><rect x="20" y="58" width="17" height="17" rx="2.7"/></svg><span><span class="brand-name" lang="ko">한마음교회</span><span class="brand-sub">HANMAUM CHURCH</span></span></a><div class="header-actions">{language_nav}<a class="header-link" href="#article-9">{esc(ui['contact'])} <span aria-hidden="true">↓</span></a></div></header>
<main id="policy"><div class="hero"><p class="eyebrow">{esc(ui['eyebrow'])}</p><h1>{esc(title)}</h1><p class="intro">{inline(intro)}</p><div class="meta"><span>{esc(ui['meta'])}</span></div></div>
<div class="layout"><aside class="sidebar"><nav class="toc" aria-label="{esc(ui['toc_aria'])}"><p class="toc-label">{esc(ui['toc_label'])}</p><ol>{''.join(toc)}</ol></nav></aside><article class="policy" aria-label="{esc(title)}">{''.join(sections)}</article></div></main>
<footer class="site-footer"><div><span class="footer-brand" lang="ko">한마음교회</span> · Leonhard-Heißwolf-Str. 5 · 65936 Frankfurt am Main</div><div><a href="#top">{esc(ui['top'])} ↑</a></div></footer></div></body></html>'''
 output=OUTPUT/('index.html' if ui['path']=='/' else f'{locale}/index.html')
 output.parent.mkdir(parents=True,exist_ok=True);output.write_text(page)
 print(locale,output,'articles=',len(sections))

if __name__=='__main__':
 parser=argparse.ArgumentParser(description='Build the KO/EN privacy policy pages for the edge release.')
 parser.add_argument('--output',type=Path,default=OUTPUT)
 args=parser.parse_args()
 OUTPUT=args.output.resolve()
 for locale,ui in LOCALES.items():build(locale,ui)
