#!/usr/bin/env bash
set -euo pipefail
: "${WILDFLY_HOME:?Set WILDFLY_HOME to the dedicated WildFly installation}"
: "${PORT_OFFSET:?Set PORT_OFFSET calculated from the assigned portbase rules}"
[[ "$PORT_OFFSET" =~ ^(0|[1-9][0-9]{0,4})$ ]] && ((PORT_OFFSET <= 55542)) || {
    echo 'PORT_OFFSET must be an integer from 0 to 55542' >&2; exit 1;
}
[[ -f "$WILDFLY_HOME/bin/standalone.sh" ]] || { echo 'WildFly not found' >&2; exit 1; }
echo "HTTP: $((8080 + PORT_OFFSET)); management (loopback only): $((9990 + PORT_OFFSET))"
exec bash "$WILDFLY_HOME/bin/standalone.sh" -c standalone.xml \
    -b "${BIND_ADDRESS:-0.0.0.0}" -bmanagement 127.0.0.1 \
    -Djboss.socket.binding.port-offset="$PORT_OFFSET"
