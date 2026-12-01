# Project Git Branch Labels

在 GoLand 项目树中，每个最外层 Git 仓库的文件夹显示当前分支。同一窗口里并列的仓库各自显示。嵌套仓库与最外层分支不同时，标签显示在该嵌套仓库的文件名后。

```text
workspace/
  inventory/  [feature-one]
    Example.go ●
    Reader.go
    shared/
      Types.go  [release] ●
  gateway/  [main]
```

示例中，`shared` 是嵌套 Git 仓库。切回 `feature-one` 后，`Types.go` 的分支标签消失，未提交圆点保留。同名分支使用相同颜色。圆点显示在文件名或分支标签的右侧，涵盖未跟踪、已暂存和未暂存的文件。分离 HEAD 时使用提交号的前八位显示，两边都处于分离 HEAD 时按完整提交号比较。插件读取 GoLand 识别的本地 Git 仓库及文件状态。

## 安装与升级

适用于 GoLand 2026.2（262 系列）。[下载安装包](./Project-Git-Branch-Labels-1.2.0.zip)，在“设置 → 插件 → 齿轮 → 从磁盘安装插件”中选择 ZIP，按 IDE 提示完成安装。已有旧版可通过同一路径升级。

## 本地构建

在 macOS 上安装 GoLand 2026.2 和 Python 3 后，从仓库根目录运行：

```sh
python3 build.py
```

脚本使用 GoLand 随附的 Java 编译器和 SDK，默认读取 `/Applications/GoLand.app/Contents`。自定义安装路径可通过 `GOLAND_CONTENTS` 指定。
