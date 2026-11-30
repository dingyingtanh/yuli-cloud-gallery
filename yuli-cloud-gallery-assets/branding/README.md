# 郁离云图库｜Web Logo 资源

从原品牌设计稿提取，保留蓝青金色图形和原中英文名称。

- `logo.png`：横版透明 PNG，用于网页页头、登录页。
- `logo-symbol.png`：独立透明图形，用于紧凑导航和侧栏。
- `favicon.ico`：16/32/48/64 像素多尺寸浏览器图标。
- `icon-16.png`、`icon-32.png`、`icon-48.png`、`icon-64.png`：透明 PNG 图标。
- `icon-192.png`、`icon-512.png`：方形 PNG 图标，可供后续 PWA 配置参考。512px 版本是从原图插值放大的，并非原生高分辨率矢量图。
- `logo-original-crop.png`：未去底的原始横版裁剪，供对照。

## 网页引用

将需要的文件复制到前端项目的 `public/branding/` 下（路径以站点根目录部署为例）。在 HTML 的 `head` 中加入：

```html
<title>郁离云图库</title>
<link rel="icon" type="image/x-icon" href="/branding/favicon.ico">
<link rel="icon" type="image/png" sizes="32x32" href="/branding/icon-32.png">
```

登录页或导航栏引用：

```html
<img src="/branding/logo.png" alt="郁离云图库" style="width: 240px; max-width: 100%; height: auto;">
```

如果部署在子路径下，请相应调整资源 URL。浏览器可能缓存旧 favicon；替换后可强制刷新，或更改图标 URL 的版本参数。

注意：原稿为位图，透明底是基于原稿浅色背景近似提取，未重绘成 SVG 矢量文件。Logo 文字为深蓝，建议用于浅色背景。
