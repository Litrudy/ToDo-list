# ToDo Schedule Wallpaper

Android 本地 ToDo + Schedule 锁屏壁纸 demo。

## v1.1 功能

- Room 保存每日 ToDo。
- Room 保存两套 Schedule 模板：工作日和周末。
- Schedule 支持新增、编辑、删除。
- 支持多行批量导入，例如：

```text
08:00-09:00 早餐与准备
09:00-12:00 专注工作
12:00-13:30 午餐与休息
```

- 根据当前日期和时间计算：
  - 当前时间段事件
  - 下一个事件
  - 下一个壁纸更新时间
- 壁纸显示当前事件、下一事件和今日未完成 ToDo。
- 内置六套壁纸：午夜曲线、雾山晨光、霓虹流光、月海静蓝、樱花晨曦、赤沙拱门。
- 支持选择本地图片作为背景。
- 自动分析图片明暗和纹理，调整文字颜色、遮罩强度与正文位置。
- App 运行期间若主题商店覆盖锁屏壁纸，会自动重新应用当前 ToDo 壁纸。
- App 打开、Schedule 修改、ToDo 修改、手机重启时自动校正壁纸。
- 使用 AlarmManager 尝试在下一个 Schedule 边界更新壁纸。

## OriginOS 限制

实机测试确认，OriginOS 可能冻结第三方 App 的 Receiver、前台服务甚至精确闹钟目标。因此后台时间点自动换壁纸属于尽力执行，不能保证准点。

App 每次打开时会检查当前时间段并补更新壁纸。可以在 Schedule 页面点击“立即应用当前壁纸”手动更新。

## 批量导入规则

- 一行一个时间段。
- 使用 24 小时制。
- 支持 `-`、`~`、`—` 或 `至` 分隔起止时间。
- 时间段不能重叠。
- `24:00` 只允许作为结束时间。
- 导入会替换当前选择的工作日或周末模板。

## 构建

项目使用 Kotlin、Jetpack Compose、Room 和 AlarmManager。

```powershell
$env:JAVA_HOME='D:\Android Studio\jbr'
# Windows 用户目录含非 ASCII 字符时，改为任一可写的纯 ASCII 缓存路径。
$env:GRADLE_USER_HOME='E:\gradle-cache'
.\gradlew.bat testDebugUnitTest lintDebug assembleDebug
```

APK：

```text
app/build/outputs/apk/debug/app-debug.apk
```

## 内置图片来源

- 雾山晨光：Tony Phan，Unsplash，`https://unsplash.com/photos/asr62h5w66w`
- 午夜曲线：Martin Martz，Unsplash，`https://unsplash.com/photos/Cabvlyqilag`
- 霓虹流光：BoliviaInteligente，Unsplash，`https://unsplash.com/photos/YCWB6TVELqk`
- 月海静蓝、樱花晨曦、赤沙拱门：使用 OpenAI ImageGen 生成。

图片依据 Unsplash License 使用。
