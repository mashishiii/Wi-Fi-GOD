#!/usr/bin/env bash
# iperf3 を Android arm64-v8a 向けにビルドして app/src/main/jniLibs/arm64-v8a/libiperf3.so に置く。
# 使い方: ANDROID_NDK_HOME=/path/to/ndk third_party/iperf3/build-android.sh
# 確認済み: NDK r29 (29.0.14206865) / iperf 3.22.1
set -euo pipefail
VERSION="${IPERF_VERSION:-3.22.1}"
API=30
NDK="${ANDROID_NDK_HOME:?ANDROID_NDK_HOME を NDK のパスにしてください}"
TC="$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin"
export PATH="$NDK/prebuilt/linux-x86_64/bin:$PATH"   # NDK 同梱の make
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT
cd "$WORK"
curl -fsSL -o iperf.tar.gz "https://downloads.es.net/pub/iperf/iperf-$VERSION.tar.gz"
tar xzf iperf.tar.gz
cd "iperf-$VERSION"
CC="$TC/aarch64-linux-android$API-clang" AR="$TC/llvm-ar" RANLIB="$TC/llvm-ranlib" \
  CFLAGS="-O2 -fPIE" LDFLAGS="-pie" \
  ./configure --host=aarch64-linux-android --disable-shared --enable-static --without-openssl --without-sctp
make -j"$(nproc)"
OUT="$ROOT/app/src/main/jniLibs/arm64-v8a"
mkdir -p "$OUT"
"$TC/llvm-strip" -o "$OUT/libiperf3.so" src/iperf3
cp LICENSE "$ROOT/third_party/iperf3/LICENSE"
sha256sum "$OUT/libiperf3.so"
