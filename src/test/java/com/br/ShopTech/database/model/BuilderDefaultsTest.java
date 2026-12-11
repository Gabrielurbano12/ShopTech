package com.br.ShopTech.database.model;

import enums.StatusPedidoEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Sem @Builder.Default, o Lombok IGNORA o valor inicial do campo quando o objeto é criado
 * pelo builder: "= new HashSet<>()" vira null e "= CRIADO" vira null.
 * Aqui garantimos que builder e "new" produzem o mesmo estado inicial.
 */
class BuilderDefaultsTest {

    @Test
    @DisplayName("Order.builder() nasce CRIADO e com lista de itens vazia (não null)")
    void orderBuilderDefaults() {
        Order viaBuilder = Order.builder().build();

        assertThat(viaBuilder.getStatusPedido()).isEqualTo(StatusPedidoEnum.CRIADO);
        assertThat(viaBuilder.getItems()).isNotNull().isEmpty();
        assertThat(viaBuilder.getStatusPedido()).isEqualTo(new Order().getStatusPedido());
    }

    @Test
    @DisplayName("Product.builder() nasce com lista de categorias vazia (não null)")
    void productBuilderDefaults() {
        assertThat(Product.builder().build().getCategorias()).isNotNull().isEmpty();
    }

    @Test
    @DisplayName("User.builder() nasce ativo e com lista de papéis vazia (não null)")
    void userBuilderDefaults() {
        User user = User.builder().build();

        assertThat(user.getRoles()).isNotNull().isEmpty();
        assertThat(user.isAtivo()).isTrue();
    }
}
