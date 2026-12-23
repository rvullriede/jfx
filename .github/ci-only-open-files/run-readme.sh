#!/bin/bash
# Usage: run-readme.sh <expect-pass|expect-no-pass> <jfx-checkout>
# Runs the shell blocks of tests/manual/openfiles/README.md verbatim, then waits for TEST PASSED
# in the output file the README names. Needs JAVA_HOME, a built SDK and a GUI session.
set -eu
expect=$1
dir=$2/tests/manual/openfiles
commands=$(mktemp)
lsregister=/System/Library/Frameworks/CoreServices.framework/Frameworks/LaunchServices.framework/Support/lsregister

awk '/^```sh$/ { on = 1; next } /^```$/ { on = 0 } on' "$dir/README.md" > "$commands"
bash -n "$commands"

cd "$dir"
# shellcheck disable=SC1090
. "$commands"
# From here on T is the README's work directory.
trap 'pkill -f "$T/classes" || true; "$lsregister" -u "$T/OpenFiles.app" || true' EXIT

show_output() { echo "--- test output ---"; cat "$T/out.txt" 2>/dev/null || echo "(none)"; echo "-------------------"; }
for _ in $(seq 40); do grep -qx 'TEST PASSED' "$T/out.txt" 2>/dev/null && break; sleep 0.5; done
show_output

if grep -qx 'TEST PASSED' "$T/out.txt"; then
  [ "$expect" = expect-pass ] || { echo "::error::Test passed, but the open-files fix is not part of this build"; exit 1; }
  echo "Test passed as expected"
else
  [ "$expect" = expect-no-pass ] || { echo "::error::Test did not print TEST PASSED within 20 s"; exit 1; }
  echo "Test did not pass, as expected without the fix"
fi
