package com.controleos.ui;

import org.junit.jupiter.api.Test;

import java.awt.GraphicsEnvironment;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class ScreenUtilTest {

    @Test
    void fatorNuncaEhMenorQueUm() {
        assertTrue(ScreenUtil.screenFactor() >= 1.0);
    }

    @Test
    void semTelaOFatorEhUmEOsTamanhosNaoMudam() {
        assumeTrue(GraphicsEnvironment.isHeadless());
        assertEquals(1.0, ScreenUtil.screenFactor());
        assertEquals(1.0, ScreenUtil.scaleUi());
        assertEquals(1.0, ScreenUtil.scaleUi(), "chamar de novo devolve o mesmo fator");
        assertEquals(10, ScreenUtil.scaled(10));
        assertEquals(0, ScreenUtil.scaled(0));
    }
}
