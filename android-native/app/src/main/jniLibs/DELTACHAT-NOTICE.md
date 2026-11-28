Delta Chat Android JNI native library
=====================================

This application bundles architecture-specific builds from:
https://github.com/deltachat/deltachat-android

Pinned Android release tag: v2.69.0
Pinned Android source revision: 04e1861a02b9567027588945cb74a341f3f45da3
Pinned core submodule revision: 189c007b9a343eb4639892fc3defafbf9f367da3
Build toolchain: Rust 1.91.1, Android NDK 26.3.11579264
License: Mozilla Public License 2.0 (MPL-2.0)

The checked-in `com.b44t.messenger` and `chat.delta.rpc` bindings and the JNI
wrapper come from the same pinned Android revision. For each supported ABI,
`scripts/build-deltachat-android.sh` builds the pinned core as `libdeltachat.a`
and links it statically into `libnative-utils.so` with upstream's `Android.mk`.
Java loads only `libnative-utils.so`; no standalone `libdeltachat.so` is packaged.

SHA-256 (reproducible artifacts):

- `arm64-v8a/libnative-utils.so`: `f01fca8b3f8ef0cf112e3d8a3094df25734107d1c0918f55ef7c84a632b2b061`
- `armeabi-v7a/libnative-utils.so`: `2da8be506edc5226a0fec48c3efbf461b050cbd7fb21c0522b004ab6c8d36901`

The corresponding source is available at the repository above at the pinned
release/revisions. The included license text is packaged as
`assets/deltachat/LICENSE.txt`.
