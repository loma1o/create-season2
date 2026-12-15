#!/bin/sh
set -eu
# itzg SERVER_RUNNER invokes this after packwiz, before the actual game JVM.
java --add-exports java.base/jdk.internal.org.objectweb.asm=ALL-UNNAMED \
  -jar /data/config/friends/server-startup-fixes.jar /data
# Probe in a separate JVM. Only seed a verified library on Linux x86_64.
if ! (cd /data && java -Xms8m -Xmx64m -XX:+UseSerialGC -jar config/friends/powergrid-helper.jar); then
  echo "[Friends native7] Optional native check failed. Continuing with PowerGrid's normal backend selection." >&2
fi
exec mc-server-runner "$@"
