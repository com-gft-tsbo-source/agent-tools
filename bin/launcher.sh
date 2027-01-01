#!/bin/sh
# @EXECUTABLE@ - generated from bin/launcher.sh by the assembly module; do not edit in dist/.
# Java: $JAVA_HOME/bin/java if JAVA_HOME is set, else java from PATH.
# Extra JVM options: AGENT_TOOLS_JAVA_OPTS.
dist=$(cd "$(dirname "$0")/.." && pwd -P)
# The JVM decodes its command line in the platform charset: on Windows the ANSI code page, which
# turns an arrow or CJK text into '?'. So the arguments go to the JVM unchanged as UTF-8 in a file,
# each ended by a NUL, named in AGENT_TOOLS_ARGS_FILE; the launcher removes it when the JVM ends.
# Without a writable TMPDIR (or /tmp) it goes to the next writable directory, never to the command line.
arguments_file() {
  mktemp 2>/dev/null && return
  for dir in "$TEMP" "$HOME" "$dist"; do
    [ -n "$dir" ] && mktemp "$dir/agent-tools-args.XXXXXX" 2>/dev/null && return
  done
  return 1
}
args=$(arguments_file) || {
  echo "@EXECUTABLE@: cannot create a file for the arguments; set TMPDIR to a writable directory" >&2
  exit 1
}
trap 'rm -f "$args"' EXIT
trap 'exit 130' INT
trap 'exit 143' TERM
# launcher.cmd passes no arguments but their unsplit text in AGENT_TOOLS_ARGS_LINE; the JVM splits it as Windows
# does. It is unset, so that no launcher the Tool starts takes it for its own.
form=nul
if [ $# -gt 0 ]; then
  printf '%s\0' "$@" >"$args" || exit 1
elif [ -n "$AGENT_TOOLS_ARGS_LINE" ]; then
  form=line
  printf '%s' "$AGENT_TOOLS_ARGS_LINE" >"$args" || exit 1
fi
unset AGENT_TOOLS_ARGS_LINE
# Git Bash / Cygwin run a Windows JVM, which needs Windows paths.
case "$(uname -s)" in CYGWIN*|MINGW*|MSYS*) dist=$(cygpath -m "$dist"); args=$(cygpath -m "$args") ;; esac
# The JVM decodes file names and the like in the locale's charset; under a non-UTF-8 one (LC_ALL=C)
# a character such as a middle dot or an em dash is lost. Linux only: there C.UTF-8 always exists.
if [ "$(uname -s)" = Linux ]; then
  case "$(locale charmap 2>/dev/null)" in UTF-8|utf8) ;; *) LC_ALL=C.UTF-8; export LC_ALL ;; esac
fi
if [ -n "$JAVA_HOME" ]; then java="$JAVA_HOME/bin/java"; else java=java; fi
# The class archive of the assembly only makes the start faster; the JVM ignores one that does not fit. Its warnings
# about that would go to stdout, among the Tool's output, so the JVM logs errors only, to stderr.
set --
if [ -f "$dist/lib/agent-tools.jsa" ]; then
  set -- "-XX:SharedArchiveFile=$dist/lib/agent-tools.jsa" -Xlog:disable -Xlog:all=error:stderr
fi
# shellcheck disable=SC2086
AGENT_TOOLS_ARGS_FILE=$args "$java" "$@" $AGENT_TOOLS_JAVA_OPTS -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 \
  "-Dagent-tools.home=$dist" "-Dagent-tools.args=$form" -cp "$dist/lib/*" com.gft.tsbo.agenttools.common.adapter.cli.Launcher @EXECUTABLE@
exit $?
