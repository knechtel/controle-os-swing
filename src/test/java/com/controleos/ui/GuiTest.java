package com.controleos.ui;

import com.controleos.TestDatabase;
import org.assertj.swing.core.BasicRobot;
import org.assertj.swing.core.Robot;
import org.assertj.swing.edt.FailOnThreadViolationRepaintManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;

import java.sql.SQLException;

/**
 * Base dos testes de tela (AssertJ Swing). Ficam fora do {@code mvn test}
 * normal; rode com {@code xvfb-run -a mvn test -Pgui}.
 *
 * Crie as janelas dentro de {@code GuiActionRunner.execute(...)}: Swing só
 * pode ser usado na thread de eventos, e o teste falha se isso for violado.
 */
@Tag("gui")
public abstract class GuiTest {

    protected Robot robot;

    @BeforeAll
    static void instalarVerificacaoDeThread() {
        FailOnThreadViolationRepaintManager.install();
    }

    @BeforeEach
    void iniciarRobo() throws SQLException {
        TestDatabase.reset();
        robot = BasicRobot.robotWithNewAwtHierarchy();
        robot.settings().delayBetweenEvents(10);
    }

    @AfterEach
    void fecharJanelas() {
        // fecha todas as janelas abertas pelo teste (sem disparar EXIT_ON_CLOSE)
        robot.cleanUp();
    }
}
