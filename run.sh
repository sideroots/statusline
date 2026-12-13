#!/bin/sh
# Prints the status line. Reads Claude Code's JSON from stdin and writes the lines to stdout.
#
#   "statusLine": { "type": "command", "command": "/absolute/path/to/statusline/run.sh" }
#
# This script doesn't build anything. Claude Code runs it every time the status line updates, so
# run build.sh once beforehand, and again after any change.
#
# The JVM is out/jdk/bin/java. out/jdk is a link that the build made (see recordJdk in
# tools/Build.java).
#
# JVM warnings go to stderr. If the startup cache is missing or stale, the JVM starts without it.
# If the java command fails, whatever the reason, the script prints one line that points to stderr,
# because Claude Code hides the status line when its command fails.
set -eu
# The script may have been called through a symbolic link.
self="$0"
while [ -L "$self" ]; do
  target="$(readlink -- "$self")"
  case "$target" in
    /*) self="$target" ;;
    *) self="$(dirname -- "$self")/$target" ;;
  esac
done
here="$(CDPATH= cd -- "$(dirname -- "$self")" && pwd)"
"$here/out/jdk/bin/java" -Xlog:disable -Xlog:all=warning:stderr -XX:AOTCache="$here/out/statusline.aot" \
  -cp "$here/out/statusline.jar:$here/out/core-java/out/sideroots-core.jar" RenderMain ||
  echo "statusline: could not start, see standard error. If nothing is built, run build.sh (it needs JDK 25 or newer)."
