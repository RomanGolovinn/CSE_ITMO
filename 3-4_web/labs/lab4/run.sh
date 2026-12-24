#!/usr/bin/env bash
set -euo pipefail

LAB=$(cd "$(dirname "$0")" && pwd)
export JAVA_HOME="${JAVA_HOME:-/usr/lib/jvm/java-21-openjdk}"
export WILDFLY_HOME="${WILDFLY_HOME:-$HOME/Applications/wildfly/wildfly-35.0.1.Final}"
export PORT_OFFSET="${PORT_OFFSET:-11000}"
export BIND_ADDRESS="${BIND_ADDRESS:-127.0.0.1}"

# Отдельный экземпляр WildFly, чтобы не запускать приложения из других лабораторных.
export JBOSS_BASE_DIR="$LAB/.gradle/wildfly"
config="$JBOSS_BASE_DIR/configuration"
mkdir -p "$config" "$JBOSS_BASE_DIR/deployments"
cp "$WILDFLY_HOME/standalone/configuration/"{standalone.xml,logging.properties} "$config/"
touch "$config/"{application-roles,application-users,mgmt-groups,mgmt-users}.properties

"$LAB/gradlew" -p "$LAB" clean build
cp "$LAB/build/libs/lab4.war" "$JBOSS_BASE_DIR/deployments/"
exec bash "$LAB/deployment/start-standalone.sh"