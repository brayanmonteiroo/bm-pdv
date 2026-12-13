package br.com.mercadinho.service;

import br.com.mercadinho.dao.ProductDao;
import br.com.mercadinho.model.Product;
import br.com.mercadinho.util.Session;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class ProductService {

    private final ProductDao productDao;

    public ProductService() {
        this(new ProductDao());
    }

    public ProductService(ProductDao productDao) {
        this.productDao = productDao;
    }

    public List<Product> listAll() {
        requireLoggedIn();
        return productDao.findAll();
    }

    public List<Product> listLowStock() {
        requireLoggedIn();
        return productDao.findLowStock();
    }

    public Optional<Product> findBySku(String sku) {
        requireLoggedIn();
        return productDao.findBySku(sku);
    }

    public List<Product> searchAvailable(String term) {
        requireLoggedIn();
        return productDao.searchAvailable(term);
    }

    public Product create(
            String name,
            String sku,
            BigDecimal price,
            int quantity,
            String category,
            String unit,
            int minQuantity
    ) {
        requireLoggedIn();
        validate(name, sku, price, quantity, minQuantity, null);

        Product product = new Product();
        product.setName(name.trim());
        product.setSku(normalize(sku));
        product.setPrice(price);
        product.setQuantity(quantity);
        product.setCategory(normalize(category));
        product.setUnit(normalizeUnit(unit));
        product.setMinQuantity(minQuantity);
        product.setCreatedAt(LocalDateTime.now());
        return productDao.insert(product);
    }

    public Product update(
            int id,
            String name,
            String sku,
            BigDecimal price,
            int quantity,
            String category,
            String unit,
            int minQuantity
    ) {
        requireLoggedIn();
        Product existing = productDao.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Produto não encontrado"));
        validate(name, sku, price, quantity, minQuantity, id);

        existing.setName(name.trim());
        existing.setSku(normalize(sku));
        existing.setPrice(price);
        existing.setQuantity(quantity);
        existing.setCategory(normalize(category));
        existing.setUnit(normalizeUnit(unit));
        existing.setMinQuantity(minQuantity);
        productDao.update(existing);
        return existing;
    }

    public void delete(int id) {
        requireLoggedIn();
        productDao.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Produto não encontrado"));
        productDao.deleteById(id);
    }

    private void validate(
            String name,
            String sku,
            BigDecimal price,
            int quantity,
            int minQuantity,
            Integer excludeId
    ) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Nome do produto é obrigatório");
        }
        if (price == null || price.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Preço deve ser zero ou positivo");
        }
        if (quantity < 0) {
            throw new IllegalArgumentException("Quantidade deve ser zero ou positiva");
        }
        if (minQuantity < 0) {
            throw new IllegalArgumentException("Estoque mínimo deve ser zero ou positivo");
        }
        String normalizedSku = normalize(sku);
        if (normalizedSku != null && productDao.existsBySku(normalizedSku, excludeId)) {
            throw new IllegalArgumentException("Já existe um produto com este SKU");
        }
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private String normalizeUnit(String unit) {
        if (unit == null || unit.isBlank()) {
            return "UN";
        }
        return unit.trim().toUpperCase();
    }

    private void requireLoggedIn() {
        if (!Session.isLoggedIn()) {
            throw new IllegalStateException("É necessário estar autenticado");
        }
    }
}
