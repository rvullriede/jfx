#!/bin/bash
# Usage: run-probe.sh <sdk-dir> <work-dir>
# Non-file URL: the probe starts the AWT toolkit and sets Desktop.setOpenURIHandler, then the bundle
# is asked to open a custom-scheme URL. Fails unless the AWT handler gets it within 20 s.
# Behaviour must be the same on master and with the fix. Needs JAVA_HOME and a GUI session.
set -eu
sdk=$1
work=$2
url=org-example-openfilesprobe://hello
here=$(cd "$(dirname "$0")" && pwd)
lsregister=/System/Library/Frameworks/CoreServices.framework/Frameworks/LaunchServices.framework/Support/lsregister

rm -rf "$work" && mkdir -p "$work/classes"
app="$work/OpenFilesProbe.app"
out="$work/probe.out"

"$JAVA_HOME/bin/javac" --module-path "$sdk/lib" --add-modules javafx.graphics \
  -d "$work/classes" "$here/Probe.java" "$here/ProbeMain.java"

mkdir -p "$app/Contents/MacOS"
cp "$here/Info.plist" "$app/Contents/Info.plist"
cat > "$app/Contents/MacOS/probe" <<LAUNCHER
#!/bin/sh
exec "$JAVA_HOME/bin/java" --module-path "$sdk/lib" --add-modules javafx.graphics \\
  -cp "$work/classes" ProbeMain >> "$out" 2>&1
LAUNCHER
chmod +x "$app/Contents/MacOS/probe"
codesign --force --sign - "$app"
"$lsregister" -f "$app"

show_output() { echo "--- probe output ---"; cat "$out" 2>/dev/null || echo "(none)"; echo "--------------------"; }
wait_for() { for _ in $(seq 40); do grep -q "$1" "$out" 2>/dev/null && return 0; sleep 0.5; done; return 1; }
cleanup() { pkill -f "$work/classes" || true; "$lsregister" -u "$app" || true; }
trap cleanup EXIT

open -a "$app"
if ! wait_for '^awt-ready'; then
  show_output
  echo "::error::Probe app did not start the AWT toolkit within 20 s"
  exit 1
fi
open -a "$app" "$url"
wait_for "^openURI=$url" || true
show_output
if ! grep -q "^openURI=$url" "$out"; then
  echo "::error::AWT open-URI handler did not receive $url"
  exit 1
fi
echo "AWT handler received $url"
