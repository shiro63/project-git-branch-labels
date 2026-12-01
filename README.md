# Project Git Branch Labels

在 GoLand 的项目树中查看每个本地 Git 仓库及其文件所在的分支。同一个窗口可以打开多个仓库的上级目录。

```text
inventory             [feature-one]
  Example.go          [feature-one] ●
  Reader.go           [feature-one]
gateway               [release]
```

同名分支使用相同的文字颜色。圆点位于分支标签右侧，表示文件有未提交的改动，包括未跟踪、已暂存和未暂存的更改。已忽略的文件和普通目录不显示圆点。分离 HEAD 时显示提交号的前八位。插件使用 IDE 提供的本地 Git 数据和文件状态，无需配置远端账户。

## 安装与升级

适用于 GoLand 2026.2（262 系列）。[下载安装包](./Project-Git-Branch-Labels-1.1.0.zip)，在“设置 → 插件 → 齿轮 → 从磁盘安装插件”中选择 ZIP，按 IDE 提示完成安装。已有 1.0.0 用户可以通过同一路径升级。

## 本地构建

在 macOS 上安装 GoLand 2026.2 和 Python 3 后，从仓库根目录运行：

```sh
python3 build.py
```

脚本使用 GoLand 随附的 Java 编译器和 SDK，默认读取 `/Applications/GoLand.app/Contents`。自定义安装路径可通过 `GOLAND_CONTENTS` 指定。
