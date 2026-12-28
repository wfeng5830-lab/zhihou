# 知候

**记时令，也记挂人。**

知候是一款离线运行的 Android 日历。翻到一个日子，看看当季吃什么，再选一句话约人见面。比如 2027 年 8 月 8 日，立秋恰逢七夕，可以请对方喝秋天的第一杯奶茶，也可以约一顿晚饭。

[下载 Android 1.0 安装包](https://github.com/wfeng5830-lab/zhihou/releases/download/v1.0/Zhihou-1.0.apk) · [查看发布说明](https://github.com/wfeng5830-lab/zhihou/releases/tag/v1.0) · [浏览 2027 年邀约日历](docs/calendar-2027.md)

支持 Android 8.0 及以上版本，界面为简体中文。内置 2026 至 2035 年的节气、节日和各地饮食习俗。

| 今日 | 月历 | 提醒 |
| :---: | :---: | :---: |
| ![冬至的热奶茶邀约](docs/screenshots/today.png) | ![立秋和七夕在同一天](docs/screenshots/calendar.png) | ![设置时令提醒和含蓄通知](docs/screenshots/reminders.png) |

## 如何用

1. 在自己的手机上打开 Zhihou-1.0.apk 完成安装。打开「提醒」，开启「时令提醒」并允许系统通知。安装本身不会自动开启提醒。
2. 默认在前一天 19:30 提醒精选日子。可切换当天、前三天及具体时间，或选择全部、只看手选。含蓄通知默认开启，锁屏和通知栏只出现日期和简短提示。点通知会打开对应日子。
3. 在月历点年月跳转指定日期，点一条日子查看习俗和邀请。点铃铛可单设时间或跳过一次。关闭总开关会暂停，开启后重新计算。已过的时刻不会补设，可另选当天尚未到的时间。
4. 今日可在请喝一杯和一起吃饭间切换。轻点换一句切换另一种语气，点书签收藏。点加号新建个人日程，可填写口味和备注。分享需自己在系统分享面板选择接收人并确认。
5. 建议首次使用时在「提醒」发送测试通知。普通提醒可能被系统延后，需要更准时可以选择「准时提醒」。Android 12 及以上如有需要，会跳转至系统闹钟和提醒授权页。系统省电、停止应用、通知渠道和厂商后台管理仍可能影响送达。重启手机后会重新排程。强行停止或变更权限后请重开应用。

## 数据

- 公历、农历和节气使用[香港天文台年历](https://www.hko.gov.hk/tc/gts/time/conversion.htm)的 2026 至 2035 年数据。tools/dates.json 保存节气日期与月首。年历使用北京时间的公历日，提醒时间使用设备时区。
- 2027 年共 105 条灵感，94 个不同日期。同日可有多种灵感，同一时刻合并提醒。其他年份单独计算农历、节气、三伏、复活节相关日期和星期规则。只核过 2027 年的诺鲁孜节、慕尼黑啤酒节和印度排灯节只录入该年。
- [食俗日历](tools/source)记录了中国和世界各地的饮食习俗。[邀约文案](tools/ideas.txt)还收录了节气、现代流行习惯和海外趣味日。吃什么、如何开口都可以按个人喜好调整。部分地方习俗因地域而异，小龙虾聚会等日期可以自选。
- 每条数据保留了可用的资料网址。新资料包括[国际茶日](https://www.un.org/zh/observances/list-days-weeks)、[珍珠奶茶日](https://www.kungfutea.com/about-kung-fu-tea/)、[秋天的第一杯奶茶](https://www.news.cn/fortune/20240924/c3c83a84d0ed4ce8b8b41bbc5face053/c.html)、[日本农林水产省的草莓蛋糕日介绍](https://www.maff.go.jp/j/pr/aff/1912/spe1_02.html)和[国际咖啡日](https://ico.org/international-coffee-day/)。
- App 无网络权限，不读取聊天、通讯录或系统日历。收藏和日程保存在应用本地，卸载后会丢失。查看外链时调用 Chrome。图标来自 Lucide 0.468.0，详见[图标许可](app/src/main/assets/LUCIDE_LICENSE.txt)。景物由原生 Canvas 绘制。

## 开发

已提供可供 Android Studio 打开的工程和一个无需联网的 Windows 构建脚本。Python 3.10+、JDK 21、Android SDK Platform 35 与 Build Tools 35.0.0 安装好后，设置 ANDROID_HOME 和 JAVA_HOME，用 PowerShell 7 执行 `python -X utf8 build.py`。脚本会重新生成日历并执行数据检查，使用独立的本机密钥签名和校验 APK。重编译前可清空本项目生成的 build 目录。

如直接用 Gradle，使用 Gradle 8.11.1 和 Android Gradle Plugin 8.9.2，先执行 `python -X utf8 tools/catalog.py` 更新内置年历。源码包不包含签名私钥。要在已有安装上覆盖更新，须保持同一应用 ID 和签名，在本机保管好 .signing 目录，不要外发。
