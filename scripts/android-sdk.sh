# Sourced by release.sh and publish.sh: android_sdk prints the Android SDK's folder, found as Gradle
# finds it: ANDROID_HOME, then ANDROID_SDK_ROOT, then local.properties' sdk.dir, then where Android
# Studio installs it on macOS (~/Library/Android/sdk) or Linux (~/Android/Sdk).
android_sdk() {
  local root dir
  root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
  for dir in "${ANDROID_HOME:-}" "${ANDROID_SDK_ROOT:-}" \
    "$(sed -n 's/^[[:space:]]*sdk\.dir[[:space:]]*[=:][[:space:]]*//p' "$root/local.properties" 2>/dev/null | tail -n 1)" \
    "$HOME/Library/Android/sdk" "$HOME/Android/Sdk"; do
    if [[ -n $dir && -d $dir ]]; then
      printf '%s\n' "$dir"
      return
    fi
  done
  return 1
}

# The newest apksigner among the SDK's build tools, or nothing.
android_apksigner() {
  local sdk
  sdk=$(android_sdk) || return 0
  ls -d "$sdk"/build-tools/*/apksigner 2>/dev/null | sort -V | tail -n 1 || true
}
