Aether core
===========

This application bundles an arm64-v8a build of Aether from:
https://github.com/CluvexStudio/Aether

Pinned release tag: v2.4.0
Pinned source revision: d58f9d568083129ce2c767c85054021eb3ee6a38
Build toolchain: Rust 1.98.0, cargo-ndk 3.5.4, Android NDK 26.3.11579264
Minimum Android API for the bundled binary: 29
License: GNU Affero General Public License v3.0 (AGPL-3.0)

Android packages the Aether executable as lib/<abi>/libaether.so so it is
installed with native libraries. The app executes it as a subprocess and does
not load it through JNI. The corresponding source for the bundled executable is
the repository above at the pinned release and revision. Reproducible build
instructions are in scripts/build-aether-android.sh.

Only the arm64-v8a binary is packaged. Aether v2.4.0 requires Android 10 (API 29)
or later, and its 32-bit ARM bindings do not build with the pinned host libclang.
On devices without a packaged binary the app falls back to the direct route.
