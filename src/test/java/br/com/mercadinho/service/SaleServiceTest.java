package br.com.mercadinho.service;

import br.com.mercadinho.model.PaymentMethod;
import br.com.mercadinho.model.Product;
import br.com.mercadinho.model.Sale;
import br.com.mercadinho.model.SaleItem;
import br.com.mercadinho.model.SaleStatus;
import br.com.mercadinho.util.Database;
import br.com.mercadinho.util.Session;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SaleServiceTest {

    private Path tempDb;
    private ProductService productService;
    private SaleService saleService;
    private Product product;

    @BeforeEach
    void setUp() throws Exception {
        tempDb = Files.createTempFile("bmpdv-test-", ".db");
        Files.deleteIfExists(tempDb);
        Database.configure(tempDb);
        Database.initialize();

        AuthService auth = new AuthService();
        assertTrue(auth.login("admin", "admin123").isPresent());

        productService = new ProductService();
        saleService = new SaleService();
        product = productService.create(
                "Arroz", "ARZ1", new BigDecimal("10.00"), 10, "Mercearia", "UN", 2);
    }

    @AfterEach
    void tearDown() throws Exception {
        Session.clear();
        Database.close();
        Database.resetToDefault();
        Files.deleteIfExists(tempDb);
    }

    @Test
    void checkoutBaixaEstoqueERegistraCaixa() {
        Sale sale = saleService.checkout(
                List.of(SaleItem.of(product, 3)),
                PaymentMethod.PIX,
                null,
                null
        );

        assertEquals(SaleStatus.COMPLETED, sale.getStatus());
        assertEquals(new BigDecimal("30.00"), sale.getTotal());
        assertEquals(PaymentMethod.PIX, sale.getPaymentMethod());
        assertEquals(new BigDecimal("30.00"), sale.getAmountPaid());
        assertEquals(new BigDecimal("0.00"), sale.getChangeAmount());

        Product updated = productService.listAll().getFirst();
        assertEquals(7, updated.getQuantity());
        assertEquals(new BigDecimal("30.00"), saleService.cashTotal());
    }

    @Test
    void checkoutDinheiroCalculaTroco() {
        Sale sale = saleService.checkout(
                List.of(SaleItem.of(product, 2)),
                PaymentMethod.DINHEIRO,
                new BigDecimal("50.00"),
                null
        );

        assertEquals(new BigDecimal("20.00"), sale.getTotal());
        assertEquals(new BigDecimal("50.00"), sale.getAmountPaid());
        assertEquals(new BigDecimal("30.00"), sale.getChangeAmount());
    }

    @Test
    void checkoutDinheiroInsuficienteFalha() {
        assertThrows(IllegalArgumentException.class, () ->
                saleService.checkout(
                        List.of(SaleItem.of(product, 2)),
                        PaymentMethod.DINHEIRO,
                        new BigDecimal("5.00"),
                        null
                ));
        assertEquals(10, productService.listAll().getFirst().getQuantity());
    }

    @Test
    void cancelDevolveEstoqueERemoveDoCaixa() {
        Sale sale = saleService.checkout(
                List.of(SaleItem.of(product, 4)),
                PaymentMethod.CARTAO,
                null,
                null
        );

        saleService.cancel(sale.getId());
        Sale cancelled = saleService.getSale(sale.getId());

        assertEquals(SaleStatus.CANCELLED, cancelled.getStatus());
        assertEquals(10, productService.listAll().getFirst().getQuantity());
        assertEquals(new BigDecimal("0.00"), saleService.cashTotal());
        assertThrows(IllegalArgumentException.class, () -> saleService.cancel(sale.getId()));
    }

    @Test
    void estoqueInsuficienteBloqueiaVenda() {
        assertThrows(IllegalArgumentException.class, () ->
                saleService.checkout(
                        List.of(SaleItem.of(product, 99)),
                        PaymentMethod.PIX,
                        null,
                        null
                ));
    }
}
