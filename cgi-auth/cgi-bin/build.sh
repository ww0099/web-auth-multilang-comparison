#!/bin/bash
# build.sh — C/CGI 版本编译脚本（Linux / Git Bash / WSL）
#
# 对应论文：第 4.1.1 节 开发环境与工具配置
# 编译器：GCC 14.2.0 (MinGW-w64) 或系统 GCC
# 标准：C99
#
# 编译产物：每个 .c 文件编译为对应的 .cgi 可执行文件

set -e

CC=${CC:-gcc}
CFLAGS="-std=c99 -Wall -Wextra -O2"
SRC_DIR="$(dirname "$0")"
OUT_DIR="$SRC_DIR"

echo "=== C/CGI 版本编译 ==="
echo "编译器: $CC"
echo "标准: C99"

for src in "$SRC_DIR"/index.c "$SRC_DIR"/register.c "$SRC_DIR"/login.c \
           "$SRC_DIR"/profile.c "$SRC_DIR"/logout.c; do
    base=$(basename "$src" .c)
    out="$OUT_DIR/${base}.cgi"
    echo "编译: $src → $out"
    $CC $CFLAGS -o "$out" "$src" "$SRC_DIR/auth.c"
done

echo "=== 编译完成 ==="
echo "请将 .cgi 文件放置在 Apache 的 cgi-bin/ 目录下"
echo "或配置 Apache ScriptAlias 指向本目录。"
