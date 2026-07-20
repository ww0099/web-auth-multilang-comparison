@echo off
REM build.bat — C/CGI 版本编译脚本（Windows）
REM
REM 对应论文：第 4.1.1 节 开发环境
REM 编译器：MinGW-w64 GCC 14.2.0
REM 标准：C99
REM
REM 编译产物：每个 .c 文件编译为对应的 .cgi 可执行文件

echo === C/CGI 版本编译（Windows）===
echo 编译器: MinGW-w64 GCC

for %%f in (index register login profile logout) do (
    echo 编译: %%f.c → %%f.cgi
    gcc -std=c99 -Wall -Wextra -O2 -o %%f.cgi %%f.c auth.c
)

echo === 编译完成 ===
echo 请将 .cgi 文件放置在 Apache 的 cgi-bin/ 目录下。
echo Apache httpd.conf 参考配置：
echo   ScriptAlias /cgi-bin/ "C:/Apache24/cgi-bin/"
echo   ^<Directory "C:/Apache24/cgi-bin/"^>
echo     Options +ExecCGI
echo     AddHandler cgi-script .cgi
echo   ^</Directory^>
