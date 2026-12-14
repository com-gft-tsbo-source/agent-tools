#!/bin/sh
# @EXECUTABLE@ - generated from bin/launcher.sh by the assembly module; do not edit in dist/.
# Java: $JAVA_HOME/bin/java if JAVA_HOME is set, else java from PATH.
# Extra JVM options: AGENT_TOOLS_JAVA_OPTS.
dist=$(cd "$(dirname "$0")/.." && pwd -P)
# The JVM decodes its command line in the platform charset: on Windows the ANSI code page, which
# turns an arrow or CJK text into '?'. So the arguments go to the JVM unchanged as UTF-8 in a file,
# each ended by a NUL, named in AGENT_TOOLS_ARGS_FILE; the launcher removes it when the JVM ends.
args=$(mktemp) || { echo "@EXECUTABLE@: cannot create a temporary file for the arguments (TMPDIR)" >&2; exit 1; }
trap 'rm -f "$args"' EXIT
trap 'exit 130' INT
trap 'exit 143' TERM
if [ $# -gt 0 ]; then printf '%s\0' "$@" >"$args" || exit 1; fi
# Git Bash / Cygwin run a Windows JVM, which needs Windows paths.
case "$(uname -s)" in CYGWIN*|MINGW*|MSYS*) dist=$(cygpath -m "$dist"); args=$(cygpath -m "$args") ;; esac
# The JVM decodes file names and the like in the locale's charset; under a non-UTF-8 one (LC_ALL=C)
# a character such as a middle dot or an em dash is lost. Linux only: there C.UTF-8 always exists.
if [ "$(uname -s)" = Linux ]; then
  case "$(locale charmap 2>/dev/null)" in UTF-8|utf8) ;; *) LC_ALL=C.UTF-8; export LC_ALL ;; esac
fi
if [ -n "$JAVA_HOME" ]; then java="$JAVA_HOME/bin/java"; else java=java; fi
# shellcheck disable=SC2086
AGENT_TOOLS_ARGS_FILE=$args "$java" $AGENT_TOOLS_JAVA_OPTS -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 \
  "-Dagent-tools.home=$dist" -cp "$dist/lib/*" com.gft.tsbo.agenttools.common.adapter.cli.Launcher @EXECUTABLE@
exit $?
