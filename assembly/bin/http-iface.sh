#!/bin/sh
#
# HttpIface start/stop script for Linux.
# Usage: http-iface.sh {start|stop|restart|status}
#

usage="Usage: http-iface.sh {start|stop|restart|status}"

if [ $# -lt 1 ]; then
  echo "$usage"
  exit 1
fi

startStop=$1

BIN_DIR=`dirname "$0"`
BIN_DIR=`cd "$BIN_DIR"; pwd`
APP_HOME=`cd "$BIN_DIR/.."; pwd`
cd "$APP_HOME"

if [ -f "$APP_HOME/conf/http-iface-env.sh" ]; then
  . "$APP_HOME/conf/http-iface-env.sh"
fi

if [ -z "$JAVA_HOME" ] && [ -x "$APP_HOME/jdk/bin/java" ]; then
  JAVA_HOME="$APP_HOME/jdk"
fi

if [ -n "$JAVA_HOME" ] && [ -x "$JAVA_HOME/bin/java" ]; then
  JAVA_CMD="$JAVA_HOME/bin/java"
else
  JAVA_CMD="java"
fi

if ! command -v "$JAVA_CMD" >/dev/null 2>&1 && [ ! -x "$JAVA_CMD" ]; then
  echo "ERROR: java not found. Set JAVA_HOME or install JDK 21."
  exit 1
fi

if [ -z "$JAVA_OPTS" ]; then
  JAVA_OPTS="-Xms256m -Xmx512m"
fi

APP_JAR=`ls "$APP_HOME"/jar/http-iface-*.jar 2>/dev/null | head -n 1`
if [ -z "$APP_JAR" ]; then
  echo "ERROR: jar not found under $APP_HOME/jar"
  exit 1
fi

PID_DIR="$APP_HOME/bin"
PID_FILE="$PID_DIR/http-iface.pid"
LOG_DIR="$APP_HOME/logs"
OUT_FILE="$LOG_DIR/http-iface.out"
STOP_TIMEOUT=8

if [ ! -d "$LOG_DIR" ]; then
  mkdir -p "$LOG_DIR"
fi
if [ ! -d "$APP_HOME/data" ]; then
  mkdir -p "$APP_HOME/data"
fi

is_running() {
  if [ -f "$PID_FILE" ]; then
    pid=`cat "$PID_FILE"`
    if [ -n "$pid" ] && kill -0 "$pid" >/dev/null 2>&1; then
      return 0
    fi
  fi
  return 1
}

do_start() {
  if is_running; then
    echo "HttpIface is already running as process `cat "$PID_FILE"`."
    exit 1
  fi

  echo "Starting HttpIface..."
  nohup "$JAVA_CMD" $JAVA_OPTS \
    -Dhttp-iface.home="$APP_HOME" \
    -DLOG_HOME="$LOG_DIR" \
    -Dlogging.config="conf/logback.xml" \
    -Dspring.config.additional-location="optional:file:$APP_HOME/conf/" \
    -jar "$APP_JAR" \
    > "$OUT_FILE" 2>&1 < /dev/null &
  echo $! > "$PID_FILE"
  sleep 1
  if is_running; then
    echo "HttpIface started. pid=`cat "$PID_FILE"`, console=$OUT_FILE, log=$LOG_DIR/http-iface.log"
    echo "Open http://127.0.0.1:8080 in a browser (change server.address in conf if needed)."
  else
    echo "HttpIface failed to start. See $OUT_FILE"
    rm -f "$PID_FILE"
    exit 1
  fi
}

do_stop() {
  if is_running; then
    pid=`cat "$PID_FILE"`
    echo "Stopping HttpIface (pid=$pid)..."
    kill "$pid"
    waited=0
    while [ $waited -lt $STOP_TIMEOUT ]; do
      if ! kill -0 "$pid" >/dev/null 2>&1; then
        break
      fi
      sleep 1
      waited=`expr $waited + 1`
    done
    if kill -0 "$pid" >/dev/null 2>&1; then
      echo "Process did not stop after ${STOP_TIMEOUT}s, kill -9"
      kill -9 "$pid"
    fi
    rm -f "$PID_FILE"
    echo "HttpIface stopped."
  else
    echo "HttpIface is not running."
    rm -f "$PID_FILE"
  fi
}

do_status() {
  if is_running; then
    echo "HttpIface is running. pid=`cat "$PID_FILE"`"
    exit 0
  fi
  echo "HttpIface is not running."
  exit 1
}

case $startStop in
  start)
    do_start
    ;;
  stop)
    do_stop
    ;;
  restart)
    do_stop
    do_start
    ;;
  status)
    do_status
    ;;
  *)
    echo "$usage"
    exit 1
    ;;
esac
