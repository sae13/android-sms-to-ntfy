#!/usr/bin/env bash
set -euo pipefail

AETHER_REPOSITORY="https://github.com/CluvexStudio/Aether.git"
AETHER_TAG="v2.4.0"
AETHER_COMMIT="d58f9d568083129ce2c767c85054021eb3ee6a38"
RUST_TOOLCHAIN="1.98.0"
CARGO_NDK_VERSION="3.5.4"
ANDROID_NDK_VERSION="26.3.11579264"
ANDROID_PLATFORM="29"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
SOURCE="${AETHER_SOURCE_DIR:-$ROOT/.aether-src}"
OUT="${AETHER_OUTPUT_DIR:-$ROOT/app/src/main/jniLibs}"
AETHER_ABIS="${AETHER_ABIS:-arm64-v8a}"

ANDROID_SDK_ROOT="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
if [[ -z "${ANDROID_NDK_HOME:-}" ]]; then
  : "${ANDROID_SDK_ROOT:?Set ANDROID_SDK_ROOT/ANDROID_HOME or ANDROID_NDK_HOME}"
  ANDROID_NDK_HOME="$ANDROID_SDK_ROOT/ndk/$ANDROID_NDK_VERSION"
fi
# boring-sys (BoringSSL) aborts with "Please set ANDROID_NDK_HOME" unless the
# variable reaches the build scripts, so export it rather than keeping it local.
export ANDROID_NDK_HOME
test -d "$ANDROID_NDK_HOME/toolchains/llvm/prebuilt"
shopt -s nullglob
ndk_clang_candidates=("$ANDROID_NDK_HOME"/toolchains/llvm/prebuilt/*/bin/clang)
shopt -u nullglob
if [[ "${#ndk_clang_candidates[@]}" -eq 0 ]] || [[ ! -x "${ndk_clang_candidates[0]}" ]]; then
  echo "clang was not found in ANDROID_NDK_HOME" >&2
  exit 1
fi
command -v git >/dev/null
command -v cargo >/dev/null
command -v rustup >/dev/null
command -v cmake >/dev/null

# bindgen loads libclang on the host, but its generated BoringSSL bindings must
# use the matching Android target and Clang resource headers for each ABI. Keep
# the resource headers paired with the selected libclang: mixing host libclang
# 18 with the NDK's Clang 17 headers breaks stdint.h include_next resolution.
# Local hosts without an explicit libclang use the NDK fallback.
if [[ -z "${LIBCLANG_PATH:-}" ]]; then
  shopt -s nullglob
  libclang_candidates=("$ANDROID_NDK_HOME"/toolchains/llvm/prebuilt/*/lib/libclang.so)
  shopt -u nullglob
  if [[ "${#libclang_candidates[@]}" -eq 0 ]]; then
    echo "libclang.so was not found in ANDROID_NDK_HOME" >&2
    exit 1
  fi
  LIBCLANG_PATH="$(dirname "${libclang_candidates[0]}")"
  export LIBCLANG_PATH
fi

if [[ -z "${CLANG_RESOURCE_INCLUDE:-}" ]]; then
  shopt -s nullglob
  clang_resource_include_candidates=("$LIBCLANG_PATH"/clang/*/include)
  if [[ "${#clang_resource_include_candidates[@]}" -eq 0 ]]; then
    clang_resource_include_candidates=("$ANDROID_NDK_HOME"/toolchains/llvm/prebuilt/*/lib/clang/*/include)
  fi
  shopt -u nullglob
  if [[ "${#clang_resource_include_candidates[@]}" -eq 0 ]]; then
    echo "Clang resource headers were not found for LIBCLANG_PATH or ANDROID_NDK_HOME" >&2
    exit 1
  fi
  CLANG_RESOURCE_INCLUDE="${clang_resource_include_candidates[0]}"
fi
test -f "$CLANG_RESOURCE_INCLUDE/stdint.h"

rustup toolchain install "$RUST_TOOLCHAIN" --profile minimal
installed_cargo_ndk="$(cargo +"$RUST_TOOLCHAIN" ndk --version 2>/dev/null || true)"
if [[ "$installed_cargo_ndk" != "cargo-ndk $CARGO_NDK_VERSION" ]]; then
  cargo +"$RUST_TOOLCHAIN" install cargo-ndk --version "$CARGO_NDK_VERSION" --locked --force
fi
declare -A ABI_TARGETS=(
  [arm64-v8a]=aarch64-linux-android
  [armeabi-v7a]=armv7-linux-androideabi
  [x86_64]=x86_64-linux-android
)
read -r -a requested_abis <<< "$AETHER_ABIS"
rust_targets=()
for abi in "${requested_abis[@]}"; do
  target="${ABI_TARGETS[$abi]:-}"
  if [[ -z "$target" ]]; then
    echo "Unsupported Aether ABI: $abi" >&2
    exit 1
  fi
  rust_targets+=("$target")
done
rustup target add --toolchain "$RUST_TOOLCHAIN" "${rust_targets[@]}"

if [[ ! -d "$SOURCE/.git" ]]; then
  git clone --filter=blob:none --no-checkout "$AETHER_REPOSITORY" "$SOURCE"
fi
git -C "$SOURCE" fetch --depth 1 origin "refs/tags/$AETHER_TAG:refs/tags/$AETHER_TAG"
test "$(git -C "$SOURCE" rev-parse "$AETHER_TAG^{}")" = "$AETHER_COMMIT"
git -C "$SOURCE" checkout --detach --force "$AETHER_COMMIT"
git -C "$SOURCE" reset --hard "$AETHER_COMMIT"
git -C "$SOURCE" clean -ffdx
test "$(git -C "$SOURCE" rev-parse HEAD)" = "$AETHER_COMMIT"
test -z "$(git -C "$SOURCE" status --porcelain --untracked-files=all)"
test -f "$SOURCE/aether/Cargo.lock"
manifest_version="$(python3 - "$SOURCE/aether/Cargo.toml" <<'PY'
import sys, tomllib
with open(sys.argv[1], "rb") as manifest:
    print(tomllib.load(manifest)["package"]["version"])
PY
)"
if [[ "$manifest_version" != "${AETHER_TAG#v}" ]]; then
  echo "Aether manifest version $manifest_version does not match tag $AETHER_TAG." >&2
  exit 1
fi

mkdir -p "$OUT"
for abi in "${requested_abis[@]}"; do
  rm -f "$OUT/$abi/libaether.so"
done

for abi in "${requested_abis[@]}"; do
  rust_target="${ABI_TARGETS[$abi]}"
  # The host libclang does not search the NDK's resource headers by default, so
  # bindgen needs them on its include path. Do not pass --target here: cargo-ndk
  # already gives bindgen the right clang triple per ABI, and overriding it (with
  # the Rust spelling, or even "armv7a-") makes bindgen skip BoringSSL's
  # anonymous-enum alias `_bindgen_ty_1`, which breaks the armv7 build.
  target_bindgen_var="BINDGEN_EXTRA_CLANG_ARGS_${rust_target//-/_}"
  target_bindgen_args="${BINDGEN_EXTRA_CLANG_ARGS:-}"
  if [[ -n "${!target_bindgen_var:-}" ]]; then
    target_bindgen_args+=" ${!target_bindgen_var}"
  fi
  printf -v "$target_bindgen_var" -- '%s -I%s' \
    "$target_bindgen_args" "$CLANG_RESOURCE_INCLUDE"
  export "${target_bindgen_var?}"
  # Upstream links libc++ statically so the APK needs no libc++_shared.so.
  target_cpplib_var="BORING_BSSL_RUST_CPPLIB_${rust_target//-/_}"
  export "${target_cpplib_var?}=static:-bundle=c++"
  (
    cd "$SOURCE/aether"
    cargo +"$RUST_TOOLCHAIN" ndk \
      -t "$abi" \
      --platform "$ANDROID_PLATFORM" \
      build --locked --release --bin aether
  )
  unset "$target_bindgen_var" "$target_cpplib_var"
  mkdir -p "$OUT/$abi"
  install -m 0755 "$SOURCE/aether/target/$rust_target/release/aether" "$OUT/$abi/libaether.so"
  test -s "$OUT/$abi/libaether.so"
  case "$(file -b "$OUT/$abi/libaether.so")" in
    *ELF*executable*) ;;
    *) echo "Unexpected Aether artifact for $abi" >&2; exit 1 ;;
  esac
done
