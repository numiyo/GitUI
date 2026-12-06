# GitUI

Git 可视化桌面客户端，Java Swing 手写界面，内置 JGit 直接操作仓库。

![Java](https://img.shields.io/badge/Java-8+-orange)
![Swing](https://img.shields.io/badge/UI-Java%20Swing-blue)
![JGit](https://img.shields.io/badge/Git-JGit%205.13-green)
![H2](https://img.shields.io/badge/Storage-H2%20Database-9cf)

仓库地址：https://github.com/numiyo/GitUI

---

## 这是什么

把命令行的 Git 操作变成可以点的界面：打开与克隆仓库、暂存与提交、浏览提交图谱与文件差异、
管理分支与标签、合并与回退、配置远程仓库并推拉同步，每一步都写进操作日志。

界面全部由 Graphics2D 手绘：无边框窗口、玻璃质感卡片、矢量图标、矢量小插画、
提交泳道图与柱状统计图，不使用任何位图素材。

## 外观

三套主题，设置里即时切换，字号可 80%–140% 缩放：

| 主题 | 气质 | 预览 |
| --- | --- | --- |
| 若叶青 | 青绿到淡黄，清爽 | ![若叶青](screenshots/02-dashboard.png) |
| 炫酷黑 | 深色，安静 | ![炫酷黑](screenshots/dark-dashboard.png) |

第三套「冷静白」为浅灰白调，适合白天或投影环境。

## 功能

**账号与安全**

- 访问令牌、SSH 私钥（含口令）、本地访客三种登录方式
- 登录时在线校验令牌，错误令牌直接拒绝
- 令牌与口令用 AES-256-GCM 加密入库，日志与错误提示统一脱敏
- 记住登录状态：直接关窗不掉登录，点退出登录才清除

**仓库与提交**

- 打开本地仓库、初始化新仓库、克隆远程仓库（带进度）
- 初始化时可一键在平台创建同名远程仓库（可选公开或私有）并推送首个提交
- 工作区文件状态、暂存、放弃更改、提交与 amend
- 快速上传：拖入文件夹、自动生成说明、一键提交并推送

**历史与分支**

- 提交泳道图、提交详情、变更文件清单、逐行差异
- 版本回退（reset）与撤销提交（revert）
- 分支创建、切换、合并、中止合并，标签增删

**远程与协作**

- fetch / pull / push、强制推送、ahead/behind 计数
- 远程地址与登录平台不一致时，顶栏提醒并一键修复
- 网络不稳时自动重试；HTTPS 握手失败会回退系统 git 的 schannel 后端

**创作与系统**

- README 编辑器：Markdown 实时预览、工具栏插入、图片自动进 assets/、徽章直接渲染
- 可选在文末追加「本仓库使用 GitUI 管理」署名
- 操作日志：关键词搜索、结果筛选、耗时统计、导出
- 设置：三套主题、强调色、字号、凭据管理、数据路径

## 技术实现

| 要求 | 实现 |
| --- | --- |
| 数据库 JDBC | H2 嵌入式库，账号、操作日志、最近仓库、设置四张表，全部 PreparedStatement |
| 多线程 | Git 与网络操作走 SwingWorker，同名任务按仓库去重，状态栏显示进度并可取消 |
| 流处理 | 提交记录、文件状态、作者统计均用 Stream 与 Lambda |
| 网络编程 | JGit HTTP / SSH 传输；GitHub 与 Gitee REST 接口用于建仓与令牌校验 |

## 亮点

- **令牌在线探测**：登录即请求平台接口验证，拒绝用账号密码冒充令牌
- **平台一致性检测**：远程与账号不同平台时主动提醒，可一键改地址或换账号
- **一键建仓**：本地初始化时同步创建远程仓库并推送
- **网络回退**：TLS 握手失败自动重试，仍失败则改用系统 git + schannel
- **截图式引导**：截取当前界面、放大高亮控件、呼吸描边，五步讲完主流程
- **三主题视觉系统**：同一套自绘组件在浅色与深色下都保持可读

## 运行

环境：JDK 8 及以上，无需安装 Git 客户端。

Windows：

~~~
build.bat
run.bat
~~~

macOS / Linux：

~~~
chmod +x build.sh run.sh
./build.sh
./run.sh
~~~

手动编译：

~~~
mkdir -p out
javac -encoding UTF-8 -cp "lib/*" -d out $(find src -name "*.java")
java -cp "out:lib/*" com.gitui.Main
~~~

运行后可直接用访客模式进入，无需账号。

## 第一次使用

项目不自带演示仓库，用你自己的代码目录：

1. 登录：令牌或 SSH 私钥；没有凭据时用访客模式体验本地功能
2. 建仓库：仓库管理 → 初始化选文件夹，或克隆远程地址
3. 提交与推送：工作区暂存并提交，再到远程同步推送

没有现成代码也可以新建空文件夹初始化，放几个文件就能走完整个流程。

## 界面

| 登录 | 仪表盘 |
| --- | --- |
| ![登录](screenshots/01-login.png) | ![仪表盘](screenshots/02-dashboard.png) |

| 提交历史 | 工作区 |
| --- | --- |
| ![历史](screenshots/05-history.png) | ![工作区](screenshots/06-worktree.png) |

| 分支管理 | 远程同步 |
| --- | --- |
| ![分支](screenshots/07-branches.png) | ![远程](screenshots/08-remote.png) |

| README 编辑器 | 设置 |
| --- | --- |
| ![README](screenshots/09-readme.png) | ![设置](screenshots/11-settings.png) |

## 目录

~~~
src/com/gitui/
  Main.java        程序入口
  AppContext.java  全局会话
  core/            Git 引擎、差异算法、泳道图、日志、平台接口
  data/            H2 数据库、账号、加密、会话
  ui/              登录窗口、主窗口、功能面板、自绘组件
lib/               依赖 jar
tools/             冒烟测试、Bug 扫描、截图与推送验证
screenshots/       界面截图
~~~

## 键盘

| 操作 | 快捷键 |
| --- | --- |
| 登录 | Enter 直接提交 |
| 关闭窗口 / 对话框 | Esc |
| 查看文件差异 | 在工作区双击文件 |

## 安全

- 令牌与私钥口令使用 AES-GCM 加密后存入本地 H2 数据库，界面不回显明文
- 操作日志与错误弹窗统一脱敏：URL 内嵌凭据、access_token 参数、Bearer 令牌均替换为 [REDACTED]
- SSH 私钥落盘时使用随机文件名并收紧文件权限

## 自测

~~~
java -cp "out;lib/*" SmokeTest
java -cp "out;lib/*" BugSweep
~~~

冒烟测试 32 项、Bug 扫描 36 项，覆盖 Git 主干流程、边界条件、加密、会话与令牌探测。

## 说明

- SSH 使用新版 OpenSSH 格式私钥时 JGit 无法解析，程序会自动回退调用系统 git
- 令牌登录才能自动创建远程仓库（平台接口需要令牌）

---

> 本仓库使用 **GitUI** 桌面客户端进行版本管理。
