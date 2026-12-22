-- 默认来源为官方机构；商业媒体的 RSS 请确认授权后在后台添加
insert into feed_source (name, url, category) values
  ('美联储新闻稿', 'https://www.federalreserve.gov/feeds/press_all.xml', 'NEWS'),
  ('SEC 招股书 S-1', 'https://www.sec.gov/cgi-bin/browse-edgar?action=getcurrent&type=S-1&count=40&output=atom', 'LISTING'),
  ('SEC 定价招股书 424B4', 'https://www.sec.gov/cgi-bin/browse-edgar?action=getcurrent&type=424B4&count=40&output=atom', 'LISTING'),
  ('SEC 重大事项 8-K', 'https://www.sec.gov/cgi-bin/browse-edgar?action=getcurrent&type=8-K&count=40&output=atom', 'FILING');
