# 郁离云图库品牌资源

<p><img src="branding/logo.png" width="304" alt="郁离云图库横版标志"></p>

这里保存郁离云图库的横版标志、独立图形和网页图标。更新品牌时从本目录选取对应导出文件，再将网页正在使用的版本同步到前端 `public` 目录。

## 选择资源

| 场景 | 资源 | 说明 |
| --- | --- | --- |
| 桌面页头、登录与注册页 | [横版标志](branding/logo.png) | 609 × 160 透明 PNG，含中英文名称，深色文字适合浅色背景。 |
| 移动端紧凑导航 | [独立图形](branding/logo-symbol.png) | 222 × 152 透明 PNG。当前导航在宽度不超过 480 像素时切换至此图形。 |
| 浏览器标签页 | [多尺寸 ICO](branding/favicon.ico) · [32 像素 PNG](branding/icon-32.png) | 网页同时提供两种格式。ICO 包含 16、32、48、64 像素图层。 |
| 需要指定尺寸的图标 | [16](branding/icon-16.png) · [48](branding/icon-48.png) · [64](branding/icon-64.png) · [192](branding/icon-192.png) · [512](branding/icon-512.png) | 均为方形 PNG。512 像素版本由位图插值放大。 |
| 与原设计比对 | [原始裁剪](branding/logo-original-crop.png) | 630 × 175，保留原稿背景。 |

<p><img src="branding/logo-symbol.png" width="111" alt="用于紧凑导航的独立图形"> &nbsp; <img src="branding/icon-32.png" width="32" alt="浏览器 PNG 图标"></p>

## 同步到前端

在本目录运行以下 PowerShell 命令。三个 PNG 复制到 `public/branding/`，ICO 复制到 `public/favicon.ico`，与前端当前的引用路径一致。

```powershell
$webPublic = '..\yuli-cloud-gallery-web\public'
foreach ($name in 'logo.png', 'logo-symbol.png', 'icon-32.png') {
    Copy-Item -LiteralPath "branding\$name" -Destination "$webPublic\branding\$name"
}
Copy-Item -LiteralPath 'branding\favicon.ico' -Destination "$webPublic\favicon.ico"
```

Vue 组件通过 Vite 的部署基路径读取公共资源。例如，横版标志的地址写作 `${import.meta.env.BASE_URL}branding/logo.png`。入口 HTML 的图标地址写作 `%BASE_URL%favicon.ico` 和 `%BASE_URL%branding/icon-32.png`。这三处引用可在[全局页头](../yuli-cloud-gallery-web/src/components/GlobalHeader.vue)、[登录注册页头](../yuli-cloud-gallery-web/src/components/AuthPageHeader.vue)和[页面入口](../yuli-cloud-gallery-web/index.html)核对。

## 检查结果

在本目录执行以下命令，四行的 `Matches` 都应为 `True`。

```powershell
$webPublic = '..\yuli-cloud-gallery-web\public'
foreach ($name in 'logo.png', 'logo-symbol.png', 'icon-32.png', 'favicon.ico') {
    $target = if ($name -eq 'favicon.ico') { "$webPublic\$name" } else { "$webPublic\branding\$name" }
    [PSCustomObject]@{
        File = $name
        Matches = (Get-FileHash -LiteralPath "branding\$name").Hash -eq (Get-FileHash -LiteralPath $target).Hash
    }
}
```

在前端开发服务打开首页，以桌面宽度和 480 像素宽度分别查看导航，再打开登录页和注册页确认横版标志完整。浏览器标签页应显示网站图标。更换图标后可新开无痕窗口复查，避免使用旧缓存。[品牌图稿说明](branding/README.md)
