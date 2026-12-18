package cl.duoc.analoglab.controller;

import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.layout.BorderPane;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FxmlViewSmokeTest {

    @BeforeAll
    static void startJavaFxToolkit() throws InterruptedException {
        CountDownLatch started = new CountDownLatch(1);
        Platform.startup(started::countDown);
        assertTrue(started.await(10, TimeUnit.SECONDS), "JavaFX toolkit did not start.");
    }

    @AfterAll
    static void stopJavaFxToolkit() {
        Platform.exit();
    }

    @Test
    void loadsBothViewsAndInitializesTheirControllers() throws InterruptedException {
        CountDownLatch completed = new CountDownLatch(1);
        AtomicReference<Throwable> failure = new AtomicReference<>();
        Platform.runLater(() -> {
            try {
                Parent mainView = new FXMLLoader(getClass().getResource(
                        "/cl/duoc/analoglab/view/main-view.fxml")).load();
                Parent orderView = new FXMLLoader(getClass().getResource(
                        "/cl/duoc/analoglab/view/order-view.fxml")).load();
                assertInstanceOf(BorderPane.class, mainView);
                assertInstanceOf(BorderPane.class, orderView);
            } catch (Throwable throwable) {
                failure.set(throwable);
            } finally {
                completed.countDown();
            }
        });

        assertTrue(completed.await(20, TimeUnit.SECONDS), "FXML loading timed out.");
        if (failure.get() != null) {
            throw new AssertionError("JavaFX view could not initialize.", failure.get());
        }
    }
}
