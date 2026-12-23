# Compiling and Running

`MacOSOpenFilesTest` verifies that a running JavaFX application on macOS receives files
that are opened through the open-documents Apple event (Finder "Open With", or
`open -a <app> <file>`).
JavaFX has no public API for this, so the test observes the event through
`com.sun.glass.ui.Application.EventHandler.handleOpenFilesAction`.
`java.awt.Desktop.setOpenFileHandler` would also see the event in a Swing/AWT application,
but it does not exercise the JavaFX path.

The test needs an application bundle that declares `CFBundleDocumentTypes`, otherwise macOS
does not offer the app for the file.
Run the gradle build first (`bash gradlew sdk`), set `JAVA_HOME` to a JDK, then run the
commands below from this directory.
The bundle is built under `$HOME` because macOS does not launch applications from `/tmp`.

```sh
T="$HOME/openfiles-test"
rm -rf "$T"
mkdir -p "$T/classes" "$T/OpenFiles.app/Contents/MacOS"
javac @../../../build/compile.args --add-exports javafx.graphics/com.sun.glass.ui=ALL-UNNAMED \
    -d "$T/classes" MacOSOpenFilesTest.java

cat > "$T/OpenFiles.app/Contents/MacOS/openfiles" <<SCRIPT
#!/bin/sh
exec "$JAVA_HOME/bin/java" @"$PWD/../../../build/run.args" \
    --add-exports javafx.graphics/com.sun.glass.ui=ALL-UNNAMED \
    -cp "$T/classes" MacOSOpenFilesTest >> "$T/out.txt" 2>&1
SCRIPT
chmod +x "$T/OpenFiles.app/Contents/MacOS/openfiles"

cat > "$T/OpenFiles.app/Contents/Info.plist" <<'PLIST'
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
<plist version="1.0"><dict>
<key>CFBundleExecutable</key><string>openfiles</string>
<key>CFBundleIdentifier</key><string>test.javafx.openfiles</string>
<key>CFBundleName</key><string>OpenFiles</string>
<key>CFBundlePackageType</key><string>APPL</string>
<key>CFBundleDocumentTypes</key><array><dict>
<key>CFBundleTypeName</key><string>Text file</string>
<key>CFBundleTypeRole</key><string>Viewer</string>
<key>LSItemContentTypes</key><array><string>public.plain-text</string></array>
</dict></array></dict></plist>
PLIST

codesign --force --sign - "$T/OpenFiles.app"
/System/Library/Frameworks/CoreServices.framework/Frameworks/LaunchServices.framework/Support/lsregister \
    -f "$T/OpenFiles.app"
```

# Steps

Start the application, wait until it has printed `started`, then open a file with it.

```sh
echo hello > "$T/a.txt"
open -a "$T/OpenFiles.app"
until grep -q '^started' "$T/out.txt" 2>/dev/null; do sleep 1; done
open -a "$T/OpenFiles.app" "$T/a.txt"
```

The test passes if the window lists the absolute path of `a.txt` and shows "TEST PASSED".
The same output goes to `$T/out.txt`, which then contains the line `TEST PASSED`.
The launch argument arrives through the same handler as the bare class name
`MacOSOpenFilesTest` (`openFiles=[MacOSOpenFilesTest]` in `out.txt`). It is not a file and
does not count.
The test fails if the window still shows "No file received yet." after the file was opened.
Click Fail to report that.
Click Close to exit after a pass.
