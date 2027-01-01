@echo off
rem @EXECUTABLE@ - generated from bin\launcher.cmd by the assembly module; do not edit in dist\.
rem Java: %JAVA_HOME%\bin\java if JAVA_HOME is set, else java from PATH.
rem Extra JVM options: AGENT_TOOLS_JAVA_OPTS.
setlocal EnableExtensions DisableDelayedExpansion
rem A file or text inherited from a calling launcher is not this call's.
set "AGENT_TOOLS_ARGS_FILE="
set "AGENT_TOOLS_ARGS_LINE="
set "AT_DIST=%~dp0.."
set "AT_SH=%~dp0@EXECUTABLE@"
set "AT_BASH="
if exist "%AT_SH%" call :find_bash
if not defined AT_BASH goto direct

rem Through Git Bash the sh launcher hands the arguments to the JVM in UTF-8. bash.exe must not get them on its
rem command line: it would replace @file by the file's content and expand wildcards. So it gets their text as it is.
set AGENT_TOOLS_ARGS_LINE= %*
"%AT_BASH%" "%AT_SH:\=/%"
exit /b %ERRORLEVEL%

:direct
rem Without Git Bash the arguments go on the command line, where the JVM decodes them in the ANSI code page:
rem characters outside it (an arrow, CJK text) are lost. Install Git for Windows, or pass such text in a file.
if defined JAVA_HOME (set "AT_JAVA=%JAVA_HOME%\bin\java.exe") else (set "AT_JAVA=java")
rem The class archive only makes the start faster. The JVM logs errors only, to stderr: see bin/launcher.sh.
set "AT_ARCHIVE="
if exist "%AT_DIST%\lib\agent-tools.jsa" set AT_ARCHIVE="-XX:SharedArchiveFile=%AT_DIST%\lib\agent-tools.jsa" -Xlog:disable -Xlog:all=error:stderr
"%AT_JAVA%" %AT_ARCHIVE% %AGENT_TOOLS_JAVA_OPTS% -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 "-Dagent-tools.home=%AT_DIST%" -cp "%AT_DIST%\lib\*" com.gft.tsbo.agenttools.common.adapter.cli.Launcher @EXECUTABLE@ %*
exit /b %ERRORLEVEL%

rem Sets AT_BASH as ShellFinder in common does: the first bash.exe on the PATH that is not WSL's, else the one of
rem the Git installation whose git.exe is there.
:find_bash
if not defined PATH exit /b 0
set "AT_PATH=%PATH:"=%"
if not defined AT_PATH exit /b 0
set "AT_SYSTEM=%SystemRoot%"
if not defined AT_SYSTEM set "AT_SYSTEM=C:\Windows"
for %%D in ("%AT_PATH:;=" "%") do (
  set "AT_DIR=%%~D"
  call :bash_in
)
if defined AT_BASH exit /b 0
for %%D in ("%AT_PATH:;=" "%") do (
  set "AT_DIR=%%~D"
  call :bash_of_git_in
)
exit /b 0

:bash_in
if defined AT_BASH exit /b 0
call :usable || exit /b 0
if exist "%AT_DIR%\bash.exe" set "AT_BASH=%AT_DIR%\bash.exe"
exit /b 0

:bash_of_git_in
if defined AT_BASH exit /b 0
call :usable || exit /b 0
if not exist "%AT_DIR%\git.exe" exit /b 0
set "AT_ROOT=%AT_DIR%"
if /i "%AT_DIR:~-4%"=="\cmd" set "AT_ROOT=%AT_DIR:~0,-4%"
if /i "%AT_DIR:~-4%"=="\bin" set "AT_ROOT=%AT_DIR:~0,-4%"
if "%AT_ROOT%"=="%AT_DIR%" goto git_root
if /i "%AT_ROOT:~-8%"=="\mingw64" set "AT_ROOT=%AT_ROOT:~0,-8%"
if /i "%AT_ROOT:~-8%"=="\mingw32" set "AT_ROOT=%AT_ROOT:~0,-8%"
if /i "%AT_ROOT:~-11%"=="\clangarm64" set "AT_ROOT=%AT_ROOT:~0,-11%"
:git_root
if exist "%AT_ROOT%\bin\bash.exe" set "AT_BASH=%AT_ROOT%\bin\bash.exe"
exit /b 0

rem Whether AT_DIR, cleaned up here, is an absolute directory that holds no bash of WSL.
:usable
if not defined AT_DIR exit /b 1
set "AT_DIR=%AT_DIR:/=\%"
:strip
if not "%AT_DIR:~-1%"=="\" goto stripped
set "AT_DIR=%AT_DIR:~0,-1%"
if not defined AT_DIR exit /b 1
goto strip
:stripped
set "AT_TEST=%AT_DIR%\"
if not "%AT_TEST:~1,2%"==":\" if not "%AT_TEST:~0,2%"=="\\" exit /b 1
if /i "%AT_DIR:~-22%"=="\microsoft\windowsapps" exit /b 1
setlocal EnableDelayedExpansion
set "AT_REST=!AT_TEST:*%AT_SYSTEM%\=!"
if /i "!AT_SYSTEM!\!AT_REST!"=="!AT_TEST!" exit /b 1
exit /b 0
