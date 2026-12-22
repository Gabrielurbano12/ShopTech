package com.br.ShopTech;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.fail;

// Teste quebrado de propósito, só para confirmar que o CI vermelho bloqueia o merge.
class BloqueioCiTest {

    @Test
    void falhaDeProposito() {
        fail("Falha proposital: o merge deste PR deve ficar bloqueado");
    }
}
