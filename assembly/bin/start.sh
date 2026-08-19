#!/bin/sh
exec "$(cd "$(dirname "$0")" && pwd)/http-iface.sh" start
