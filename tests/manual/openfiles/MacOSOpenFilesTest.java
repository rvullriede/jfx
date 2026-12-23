/*
 * DO NOT ALTER OR REMOVE COPYRIGHT NOTICES OR THIS FILE HEADER.
 *
 * This code is free software; you can redistribute it and/or modify it
 * under the terms of the GNU General Public License version 2 only, as
 * published by the Free Software Foundation.  Oracle designates this
 * particular file as subject to the "Classpath" exception as provided
 * by Oracle in the LICENSE file that accompanied this code.
 *
 * This code is distributed in the hope that it will be useful, but WITHOUT
 * ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License
 * version 2 for more details (a copy is included in the LICENSE file that
 * accompanied this code).
 *
 * You should have received a copy of the GNU General Public License version
 * 2 along with this work; if not, write to the Free Software Foundation,
 * Inc., 51 Franklin St, Fifth Floor, Boston, MA 02110-1301 USA.
 *
 * Please contact Oracle, 500 Oracle Parkway, Redwood Shores, CA 94065 USA
 * or visit www.oracle.com if you need additional information or have any
 * questions.
 */

import java.io.File;
import java.util.Arrays;
import java.util.Map;

import com.sun.glass.ui.Application.EventHandler;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class MacOSOpenFilesTest {

    public static class App extends Application {

        @Override
        public void start(Stage stage) {
            Label instructions = new Label("Open a file with this app (Finder: Open With, or "
                    + "'open -a <app> <file>') while it is running. The file must be listed below. "
                    + "The class name shown once at start is the launch argument and does not count.");
            instructions.setWrapText(true);
            Label result = new Label("No file received yet.");
            result.setWrapText(true);
            Button failButton = new Button("Fail");
            failButton.setOnAction(e -> {
                System.out.println("TEST FAILED");
                System.exit(1);
            });

            // There is no public JavaFX API for open-files events, so observe them in Glass.
            // Delegate to the toolkit's handler, which handles quit and platform preferences.
            com.sun.glass.ui.Application glass = com.sun.glass.ui.Application.GetApplication();
            EventHandler toolkitHandler = glass.getEventHandler();
            glass.setEventHandler(new EventHandler() {
                @Override
                public void handleOpenFilesAction(com.sun.glass.ui.Application app, long time, String[] files) {
                    System.out.println("openFiles=" + Arrays.toString(files));
                    // The launch argument arrives here too, as a bare class name. Only a path counts.
                    if (Arrays.stream(files).noneMatch(f -> new File(f).isAbsolute())) {
                        return;
                    }
                    System.out.println("TEST PASSED");
                    Platform.runLater(() -> {
                        result.setText("Received: " + String.join(", ", files)
                                + "\nTEST PASSED. Click Close to exit.");
                        failButton.setText("Close");
                        failButton.setOnAction(e -> Platform.exit());
                    });
                }

                @Override
                public void handleQuitAction(com.sun.glass.ui.Application app, long time) {
                    toolkitHandler.handleQuitAction(app, time);
                }

                @Override
                public void handlePreferencesChanged(Map<String, Object> preferences) {
                    toolkitHandler.handlePreferencesChanged(preferences);
                }
            });

            VBox root = new VBox(10, instructions, result, failButton);
            root.setPadding(new Insets(10));
            stage.setTitle("Open Files Test");
            stage.setScene(new Scene(root, 500, 240));
            stage.show();
            System.out.println("started");
        }
    }

    public static void main(String[] args) {
        try {
            Application.launch(App.class, args);
        } catch (Exception ex) {
            ex.printStackTrace(System.out);
            System.out.println("TEST FAILED");
            System.exit(1);
        }
    }
}
