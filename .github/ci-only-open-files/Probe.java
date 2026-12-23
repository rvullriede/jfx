import javafx.application.Platform;
import javafx.stage.Stage;

public class Probe extends javafx.application.Application {
    public static void main(String[] args) { launch(args); }
    @Override public void start(Stage stage) {
        System.out.println("started");
        stage.show();
        // AWT must start off the JavaFX thread, which is the AppKit thread on macOS.
        new Thread(() -> {
            try {
                java.awt.Desktop.getDesktop().setOpenURIHandler(e -> System.out.println("openURI=" + e.getURI()));
                System.out.println("awt-ready");
            } catch (Throwable t) {
                System.out.println("awt-failed=" + t);
            }
        }).start();
        // The workflow kills the app; this only keeps a stray probe from living on.
        new Thread(() -> { try { Thread.sleep(120_000); } catch (InterruptedException e) { } Platform.exit(); }).start();
    }
}
