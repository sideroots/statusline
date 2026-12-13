#!/bin/sh
# Compiles the status line and its tests, then runs every test suite.
#
#   ./test.sh
#
# Checks the JDK version, fetches the library if it isn't there yet (tools/Pin.java) and then runs
# tools/Build.java from source. Exits with a non-zero code if a test fails. The jar and the startup
# cache that build.sh made are left alone.
#
# Uses $JAVA_HOME/bin/java if JAVA_HOME is set, and the java on PATH otherwise.
set -eu
here="$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)"
java="${JAVA_HOME:+$JAVA_HOME/bin/}java"
"$java" "$here/tools/Requires.java"
"$java" "$here/tools/Pin.java" "$here"
exec "$java" -cp "$here/out/core-java/out/sideroots-core.jar" "$here/tools/Build.java" test "$here"
