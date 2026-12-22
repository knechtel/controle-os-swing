package com.controleos.ui;

import javax.swing.JDialog;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.awt.AWTException;
import java.awt.Component;
import java.awt.Container;
import java.awt.Point;
import java.awt.Robot;
import java.awt.Window;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.function.Predicate;

/**
 * Robô para os testes de tela: acha janelas e componentes, clica com o
 * mouse e digita com o teclado de verdade (java.awt.Robot), como um usuário.
 *
 * Feito para rodar num display virtual (xvfb-run), cujo teclado é o
 * americano (US): {@link #type(String)} conta com esse layout.
 *
 * Todo acesso a componentes Swing passa por {@link #onEdt(Callable)}, porque
 * o Swing só pode ser usado na thread de eventos.
 */
public final class GuiRobot {

    /** Quanto esperar uma janela ou componente aparecer. */
    private static final long TIMEOUT_MS = 5_000;
    private static final long POLL_MS = 25;

    /** Caracteres que no teclado US precisam de Shift, e a tecla de cada um. */
    private static final String SHIFTED = "~!@#$%^&*()_+{}|:\"<>?";
    private static final String UNSHIFTED = "`1234567890-=[]\\;',./";

    private final Robot robot;

    public GuiRobot() {
        try {
            robot = new Robot();
        } catch (AWTException e) {
            throw new IllegalStateException("Sem display para os testes de tela. Rode com: xvfb-run -a -s \"-screen 0 1920x1080x24\" mvn test -Pgui", e);
        }
        robot.setAutoDelay(5);
        robot.setAutoWaitForIdle(true);
    }

    // ------------------------------------------------------------ thread de eventos

    /** Executa na thread de eventos do Swing e devolve o resultado. */
    public static <T> T onEdt(Callable<T> task) {
        if (SwingUtilities.isEventDispatchThread()) {
            try {
                return task.call();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }
        List<T> result = new ArrayList<>(1);
        try {
            SwingUtilities.invokeAndWait(() -> {
                try {
                    result.add(task.call());
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });
        } catch (InvocationTargetException e) {
            throw e.getCause() instanceof RuntimeException re ? re : new RuntimeException(e.getCause());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
        return result.get(0);
    }

    /** Executa na thread de eventos do Swing. */
    public static void runOnEdt(Runnable task) {
        onEdt(() -> {
            task.run();
            return null;
        });
    }

    /** Espera a fila de eventos esvaziar (efeitos de cliques e teclas aplicados). */
    public void waitForIdle() {
        robot.waitForIdle();
    }

    // ------------------------------------------------------------ espera

    /** Espera a condição (avaliada na thread de eventos) ficar verdadeira. */
    public void waitUntil(String description, Callable<Boolean> condition) {
        long deadline = System.currentTimeMillis() + TIMEOUT_MS;
        while (!onEdt(condition)) {
            if (System.currentTimeMillis() > deadline) {
                throw new AssertionError("Tempo esgotado esperando: " + description);
            }
            sleep(POLL_MS);
        }
    }

    private <T> T waitForValue(String description, Callable<Optional<T>> lookup) {
        long deadline = System.currentTimeMillis() + TIMEOUT_MS;
        while (true) {
            Optional<T> value = onEdt(lookup);
            if (value.isPresent()) {
                return value.get();
            }
            if (System.currentTimeMillis() > deadline) {
                throw new AssertionError("Tempo esgotado esperando: " + description);
            }
            sleep(POLL_MS);
        }
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    // ------------------------------------------------------------ busca

    /** Espera aparecer na tela uma janela do tipo dado que atenda ao critério. */
    public <W extends Window> W waitForWindow(Class<W> type, Predicate<W> criteria) {
        return waitForValue("janela " + type.getSimpleName(), () -> Arrays.stream(Window.getWindows())
                .filter(Window::isShowing)
                .filter(type::isInstance)
                .map(type::cast)
                .filter(criteria)
                .findFirst());
    }

    public <W extends Window> W waitForWindow(Class<W> type) {
        return waitForWindow(type, w -> true);
    }

    /** Espera aparecer uma caixa de mensagem (JOptionPane) e a devolve. */
    public JOptionPane waitForOptionPane() {
        JDialog dialog = waitForWindow(JDialog.class, d -> findAll(d, JOptionPane.class).findAny().isPresent());
        return onEdt(() -> findAll(dialog, JOptionPane.class).findFirst().orElseThrow());
    }

    /** Espera aparecer, dentro de root, o componente visível com esse nome (setName). */
    public <T extends Component> T find(Container root, String name, Class<T> type) {
        return waitForValue(type.getSimpleName() + " \"" + name + "\"",
                () -> findAll(root, type).filter(c -> name.equals(c.getName())).findFirst());
    }

    /** Espera aparecer, dentro de root, o primeiro componente visível do tipo dado que atenda ao critério. */
    public <T extends Component> T find(Container root, Class<T> type, Predicate<T> criteria) {
        return waitForValue(type.getSimpleName(), () -> findAll(root, type).filter(criteria).findFirst());
    }

    /** Componentes visíveis do tipo dado dentro de root (chamar na thread de eventos). */
    static <T extends Component> java.util.stream.Stream<T> findAll(Container root, Class<T> type) {
        List<T> found = new ArrayList<>();
        collect(root, type, found);
        return found.stream();
    }

    private static <T extends Component> void collect(Component c, Class<T> type, List<T> found) {
        if (!c.isShowing()) {
            return;
        }
        if (type.isInstance(c)) {
            found.add(type.cast(c));
        }
        if (c instanceof Container container) {
            for (Component child : container.getComponents()) {
                collect(child, type, found);
            }
        }
    }

    // ------------------------------------------------------------ mouse e teclado

    /** Clica com o botão esquerdo no meio do componente. */
    public void click(Component c) {
        waitUntil("componente habilitado para clicar", () -> c.isShowing() && c.isEnabled());
        Point p = onEdt(() -> {
            Point origin = c.getLocationOnScreen();
            return new Point(origin.x + c.getWidth() / 2, origin.y + c.getHeight() / 2);
        });
        robot.mouseMove(p.x, p.y);
        robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
        robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
        waitForIdle();
    }

    /** Clica no componente para dar foco e digita o texto. */
    public void typeInto(Component c, String text) {
        click(c);
        waitUntil("foco no componente", c::isFocusOwner);
        type(text);
    }

    /** Digita o texto no componente com foco; '\n' vira Enter. */
    public void type(String text) {
        for (char ch : text.toCharArray()) {
            typeChar(ch);
        }
        waitForIdle();
    }

    public void pressEnter() {
        key(KeyEvent.VK_ENTER, false);
        waitForIdle();
    }

    private void typeChar(char ch) {
        if (ch == '\n') {
            key(KeyEvent.VK_ENTER, false);
            return;
        }
        boolean shift = Character.isUpperCase(ch);
        int shifted = SHIFTED.indexOf(ch);
        if (shifted >= 0) {
            ch = UNSHIFTED.charAt(shifted);
            shift = true;
        }
        int code = KeyEvent.getExtendedKeyCodeForChar(Character.toLowerCase(ch));
        if (code == KeyEvent.VK_UNDEFINED) {
            throw new IllegalArgumentException("Não sei digitar o caractere '" + ch + "' no teclado US");
        }
        key(code, shift);
    }

    private void key(int code, boolean shift) {
        if (shift) {
            robot.keyPress(KeyEvent.VK_SHIFT);
        }
        robot.keyPress(code);
        robot.keyRelease(code);
        if (shift) {
            robot.keyRelease(KeyEvent.VK_SHIFT);
        }
    }

    // ------------------------------------------------------------ limpeza

    /** Fecha todas as janelas abertas (dispose não dispara EXIT_ON_CLOSE). */
    public void disposeAllWindows() {
        runOnEdt(() -> {
            for (Window w : Window.getWindows()) {
                w.dispose();
            }
        });
        waitForIdle();
    }
}
