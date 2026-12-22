#!/usr/bin/env bash
# 不依赖 Maven 的构建脚本：JDK8 + 本地游戏/模组 jar。
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

JDK_HOME="${JDK_HOME:-C:/Users/10797/.jdks/jdk8u512-b09}"
LIB_DIR="${LIB_DIR:-C:/Users/10797/ZCodeWorkspace/spire-zixiu/lib}"

JAVAC="$JDK_HOME/bin/javac.exe"
JAR="$JDK_HOME/bin/jar.exe"
CP="$LIB_DIR/desktop-1.0.jar;$LIB_DIR/BaseMod.jar;$LIB_DIR/ModTheSpire.jar;$LIB_DIR/StSLib.jar"

if [ ! -x "$JAVAC" ]; then
  echo "找不到 javac：$JAVAC" >&2
  echo "请设置 JDK_HOME 指向 JDK8。" >&2
  exit 1
fi

for f in desktop-1.0.jar BaseMod.jar ModTheSpire.jar StSLib.jar; do
  if [ ! -f "$LIB_DIR/$f" ]; then
    echo "缺少依赖：$LIB_DIR/$f" >&2
    echo "请设置 LIB_DIR 指向包含这些 jar 的目录。" >&2
    exit 1
  fi
done

BUILD="build"
CLASSES="$BUILD/classes"
DIST="dist"
rm -rf "$CLASSES"
mkdir -p "$CLASSES" "$DIST"

echo "编译源码..."
find src/main/java -name '*.java' -print > "$BUILD/sources.txt"
"$JAVAC" -encoding UTF-8 -source 1.8 -target 1.8 \
  -cp "$CP" \
  -d "$CLASSES" \
  @"$BUILD/sources.txt"

echo "复制资源..."
cp -R src/main/resources/. "$CLASSES/"

echo "打包..."
rm -f "$DIST/fangao.jar"
"$JAR" cf "$DIST/fangao.jar" -C "$CLASSES" .

echo "完成：$DIST/fangao.jar"
