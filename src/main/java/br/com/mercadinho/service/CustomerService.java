package br.com.mercadinho.service;

import br.com.mercadinho.dao.CustomerDao;
import br.com.mercadinho.model.Customer;
import br.com.mercadinho.util.Session;

import java.time.LocalDateTime;
import java.util.List;

public class CustomerService {

    private final CustomerDao customerDao;

    public CustomerService() {
        this(new CustomerDao());
    }

    public CustomerService(CustomerDao customerDao) {
        this.customerDao = customerDao;
    }

    public List<Customer> listAll() {
        requireLoggedIn();
        return customerDao.findAll();
    }

    public Customer create(String name, String phone) {
        requireLoggedIn();
        validateName(name);
        Customer customer = new Customer();
        customer.setName(name.trim());
        customer.setPhone(normalizePhone(phone));
        customer.setCreatedAt(LocalDateTime.now());
        return customerDao.insert(customer);
    }

    public Customer update(int id, String name, String phone) {
        requireLoggedIn();
        validateName(name);
        Customer existing = customerDao.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Cliente não encontrado"));
        existing.setName(name.trim());
        existing.setPhone(normalizePhone(phone));
        customerDao.update(existing);
        return existing;
    }

    public void delete(int id) {
        requireLoggedIn();
        customerDao.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Cliente não encontrado"));
        customerDao.deleteById(id);
    }

    private void validateName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Nome do cliente é obrigatório");
        }
    }

    private String normalizePhone(String phone) {
        if (phone == null || phone.isBlank()) {
            return null;
        }
        return phone.trim();
    }

    private void requireLoggedIn() {
        if (!Session.isLoggedIn()) {
            throw new IllegalStateException("É necessário estar autenticado");
        }
    }
}
