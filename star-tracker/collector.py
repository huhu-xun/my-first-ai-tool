#!/usr/bin/env python3
"""Public-source collector. No logins, cookies, or access-control bypasses."""
import json, re, time, html, urllib.parse, urllib.request
import xml.etree.ElementTree as ET
from datetime import datetime, timezone
from email.utils import parsedate_to_datetime
from pathlib import Path

ROOT=Path(__file__).resolve().parent
OUT=ROOT/"data"/"updates.json"
UA="StarTracker/0.1 (+https://github.com/huhu-xun/my-first-ai-tool)"
NOW=datetime.now(timezone.utc)
QUERIES=[
 ("单依纯","""\"单依纯\" when:7d""","core"),
 ("单依纯社交平台公开索引","""\"单依纯\" (site:weibo.com OR site:xiaohongshu.com OR site:bilibili.com) when:7d""","core"),
 ("单依纯音乐与活动","""\"单依纯\" (新歌 OR 专辑 OR 舞台 OR 演唱会 OR 综艺) when:7d""","core"),
 ("华语音乐圈动态","""(华语歌手 OR 华语音乐) (新歌 OR 演唱会 OR 综艺 OR 音乐节) when:7d""","discovery"),
]
def get(url, extra=None):
 req=urllib.request.Request(url,headers={"User-Agent":UA,**(extra or {})})
 with urllib.request.urlopen(req,timeout=20) as r: return r.read()
def clean(s):
 return re.sub(r"\s+"," ",html.unescape(re.sub(r"<[^>]+>"," ",s or ""))).strip()
def date(s):
 try:return parsedate_to_datetime(s).astimezone(timezone.utc).isoformat()
 except:return None
def category(t):
 x=t.lower()
 for label,words in [
  ("演唱会/活动",["演唱会","巡演","开票","音乐节","见面会","官宣"]),
  ("综艺/节目",["综艺","节目","嘉宾","录制"]),
  ("新歌/专辑",["新歌","单曲","专辑","发行","上线","音源"]),
  ("视频/现场",["现场","live","视频","舞台","直拍","演唱"]),
 ]:
  if any(w in x for w in words):return label
 return "艺人动态"
def platform(url,source):
 h=urllib.parse.urlparse(url).netloc.lower()
 if "bilibili.com" in h or "b23.tv" in h:return "B站"
 if "weibo.com" in h:return "微博"
 if "xiaohongshu.com" in h or "xhslink.com" in h:return "小红书"
 if any(x in h for x in ["music.","spotify","qq.com","163.com"]):return "音乐平台"
 return source or "公开资讯"
def rss(label,q,kind):
 u="https://news.google.com/rss/search?"+urllib.parse.urlencode({"q":q,"hl":"zh-CN","gl":"CN","ceid":"CN:zh-Hans"})
 root=ET.fromstring(get(u,{"Accept":"application/rss+xml, application/xml"}))
 out=[]
 for n in root.findall("./channel/item"):
  title=clean(n.findtext("title",""));link=(n.findtext("link","") or "").strip()
  if not title or not link:continue
  sn=n.find("source");sname=clean(sn.text if sn is not None else "")
  summary=clean(n.findtext("description",""))
  out.append({"id":"rss:"+link,"artist":"单依纯" if kind=="core" else "音乐圈","title":title,"summary":summary[:450],"url":link,"platform":platform(link,sname),"category":category(title+" "+summary),"published_at":date(n.findtext("pubDate","")),"source":label,"provider":"Google News RSS 搜索聚合"})
 return out
def bili(q):
 u="https://api.bilibili.com/x/web-interface/search/type?"+urllib.parse.urlencode({"search_type":"video","keyword":q,"order":"pubdate","page":"1"})
 d=json.loads(get(u,{"Referer":"https://www.bilibili.com/"}).decode())
 if d.get("code")!=0:raise RuntimeError("B站接口状态 "+str(d.get("code")))
 out=[]
 for x in (d.get("data") or {}).get("result") or []:
  b=x.get("bvid");url=x.get("arcurl") or ("https://www.bilibili.com/video/"+b if b else "")
  title=clean(x.get("title",""))
  if not title or not url:continue
  out.append({"id":"bili:"+(b or url),"artist":"单依纯","title":title,"summary":clean(x.get("description",""))[:450],"url":url,"platform":"B站","category":category(title+" "+x.get("description","")),"published_at":datetime.fromtimestamp(int(x["pubdate"]),timezone.utc).isoformat() if x.get("pubdate") else None,"source":"B站公开视频搜索","provider":"B站公开搜索接口（可能受风控影响）","author":clean(x.get("author",""))})
 return out
def main():
 items=[];status=[]
 for label,q,k in QUERIES:
  try:
   got=rss(label,q,k);items+=got;status.append({"name":label,"status":"ok","count":len(got)})
  except Exception as e:status.append({"name":label,"status":"unavailable","message":str(e)[:180]})
 for q in ["单依纯","单依纯 现场"]:
  try:
   got=bili(q);items+=got;status.append({"name":"B站："+q,"status":"ok","count":len(got)})
  except Exception as e:status.append({"name":"B站："+q,"status":"unavailable","message":str(e)[:180]})
  time.sleep(2)
 unique={}
 for x in items:
  k=x["url"] or x["id"]
  if k not in unique:x["collected_at"]=NOW.isoformat();unique[k]=x
 rows=sorted(unique.values(),key=lambda x:x.get("published_at") or "",reverse=True)[:150]
 data={"app":"星迹 · AI追星助手","version":"0.1.0","last_checked_at":NOW.isoformat(),"coverage_note":"第一阶段公开来源试运行版。Google News RSS 是搜索聚合，不是平台官方实时接口；B站搜索可能受风控影响；微博和小红书尚未接入稳定的直接公开接口。结果不保证完整或秒级实时。","source_status":status,"items":rows}
 OUT.parent.mkdir(parents=True,exist_ok=True);OUT.write_text(json.dumps(data,ensure_ascii=False,indent=2),encoding="utf-8")
 print(json.dumps({"items":len(rows),"sources":status},ensure_ascii=False))
if __name__=="__main__":main()
