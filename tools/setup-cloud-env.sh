#!/bin/bash
# Setup for a cloud Claude session that builds the Forge 1.20.1 mod.
# Needs: apt reachable, maven.minecraftforge.net allowed.
# Why Java 8: ForgeGradle 7 needs a Java 8 to make the 1.20.1 official mappings and tries to
# download one from api.foojay.io, which the agent proxy blocks. A local Java 8 avoids the download.
# Why Java 25: ForgeGradle 7.0.42 runs its Mavenizer tool on a JDK 25 (found missing by thread A, PR 2).
# Why Java 17: the 1.20.1 MDK asks for a Java 17 toolchain.
# Tested 2026-12-18 in a claude.ai chat workspace (Ubuntu 24.04), not yet in Claude Code on the web.
set -e
apt-get update -qq
apt-get install -y -qq openjdk-8-jdk-headless openjdk-17-jdk-headless openjdk-25-jdk-headless
mkdir -p "$HOME/.gradle"
cat > "$HOME/.gradle/gradle.properties" <<'EOF'
org.gradle.java.installations.paths=/usr/lib/jvm/java-8-openjdk-amd64,/usr/lib/jvm/java-17-openjdk-amd64,/usr/lib/jvm/java-25-openjdk-amd64
org.gradle.java.installations.auto-download=false
EOF
echo "Build with: JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 PATH=/usr/lib/jvm/java-17-openjdk-amd64/bin:\$PATH ./gradlew build --no-daemon"
