#!/bin/sh
set -eu
# itzg SERVER_RUNNER invokes this after packwiz, before the actual game JVM.
java --add-exports java.base/jdk.internal.org.objectweb.asm=ALL-UNNAMED \
  -jar /data/config/friends/server-startup-fixes.jar /data
exec mc-server-runner "$@"
