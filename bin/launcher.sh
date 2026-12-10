#!/bin/sh
# @EXECUTABLE@ - generated from bin/launcher.sh by the assembly module; do not edit in dist/.
# Java: $JAVA_HOME/bin/java if JAVA_HOME is set, else java from PATH.
# Extra JVM options: AGENT_TOOLS_JAVA_OPTS.
dist=$(cd "$(dirname "$0")/.." && pwd -P)
# Git Bash / Cygwin run a Windows JVM, which needs a Windows class path.
case "$(uname -s)" in CYGWIN*|MINGW*|MSYS*) dist=$(cygpath -m "$dist") ;; esac
# The JVM decodes the arguments in the locale's charset; under a non-UTF-8 one (LC_ALL=C) a
# character such as a middle dot or an em dash is lost. Linux only: there C.UTF-8 always exists.
if [ "$(uname -s)" = Linux ]; then
  case "$(locale charmap 2>/dev/null)" in UTF-8|utf8) ;; *) LC_ALL=C.UTF-8; export LC_ALL ;; esac
fi
if [ -n "$JAVA_HOME" ]; then java="$JAVA_HOME/bin/java"; else java=java; fi
# shellcheck disable=SC2086
exec "$java" $AGENT_TOOLS_JAVA_OPTS -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 \
  "-Dagent-tools.home=$dist" -cp "$dist/lib/*" com.gft.tsbo.agenttools.common.adapter.cli.Launcher @EXECUTABLE@ "$@"
