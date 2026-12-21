package ru.coursework.server;

import ru.coursework.model.*;
import java.util.List;

public interface CoffeeService {
    List<Category> getAllCategories();
    void saveCategory(Category category) throws BusinessException;
    void deleteCategory(Long id) throws BusinessException;

    List<Product> getAllProducts();
    void saveProduct(Product product) throws BusinessException;
    void deleteProduct(Long id) throws BusinessException;

    List<Customer> getAllCustomers();
    void saveCustomer(Customer customer) throws BusinessException;
    void deleteCustomer(Long id) throws BusinessException;

    List<Order> getAllOrders();
    void saveOrder(Order order) throws BusinessException;
    void deleteOrder(Long id) throws BusinessException;

    List<OrderItem> getAllOrderItems();
    void saveOrderItem(OrderItem item) throws BusinessException;
    void deleteOrderItem(Long id) throws BusinessException;
}