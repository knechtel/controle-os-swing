package com.controleos.ui;

import com.controleos.TestDatabase;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;

import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Base dos testes de tela. Ficam fora do {@code mvn test} normal;
 * rode com {@code xvfb-run -a -s "-screen 0 1920x1080x24" mvn test -Pgui}.
 *
 * Crie e leia componentes Swing com {@link GuiRobot#onEdt}: o Swing só pode
 * ser usado na thread de eventos. Uma exceção não tratada nessa thread
 * (por exemplo, num botão) faz o teste falhar.
 */
@Tag("gui")
public abstract class GuiTest {

    protected GuiRobot robot;

    private final List<Throwable> edtErrors = new CopyOnWriteArrayList<>();
    private Thread.UncaughtExceptionHandler previousHandler;

    @BeforeEach
    void iniciarRobo() throws SQLException {
        TestDatabase.reset();
        previousHandler = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> edtErrors.add(e));
        robot = new GuiRobot();
    }

    @AfterEach
    void fecharJanelas() {
        try {
            robot.disposeAllWindows();
        } finally {
            Thread.setDefaultUncaughtExceptionHandler(previousHandler);
        }
        if (!edtErrors.isEmpty()) {
            AssertionError error = new AssertionError("Exceção na thread de eventos do Swing");
            edtErrors.forEach(error::addSuppressed);
            throw error;
        }
    }
}
