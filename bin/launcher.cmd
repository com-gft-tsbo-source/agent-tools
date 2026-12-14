@echo off
rem @EXECUTABLE@ - generated from bin\launcher.cmd by the assembly module; do not edit in dist\.
rem Java: %JAVA_HOME%\bin\java if JAVA_HOME is set, else java from PATH.
rem Extra JVM options: AGENT_TOOLS_JAVA_OPTS.
setlocal
rem The arguments go on the command line; a file inherited from a calling launcher.sh is not theirs.
set "AGENT_TOOLS_ARGS_FILE="
set "AT_DIST=%~dp0.."
if defined JAVA_HOME (set "AT_JAVA=%JAVA_HOME%\bin\java.exe") else (set "AT_JAVA=java")
"%AT_JAVA%" %AGENT_TOOLS_JAVA_OPTS% -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 "-Dagent-tools.home=%AT_DIST%" -cp "%AT_DIST%\lib\*" com.gft.tsbo.agenttools.common.adapter.cli.Launcher @EXECUTABLE@ %*
exit /b %ERRORLEVEL%
