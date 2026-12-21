package ru.coursework.server;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.cfg.Configuration;
import ru.coursework.model.*;

import java.util.List;

public class CoffeeServiceImpl implements CoffeeService {
    private final SessionFactory sessionFactory;

    public CoffeeServiceImpl() {
        this.sessionFactory = new Configuration().configure().buildSessionFactory();
        seedInitialData();
    }

    // Заполняем базу стартовыми данными, если она пустая
    private void seedInitialData() {
        if (!getAllCategories().isEmpty()) return;
        try {
            Category coffee = new Category(null, "Кофе");
            Category bakery = new Category(null, "Выпечка");
            saveCategory(coffee);
            saveCategory(bakery);

            Category savedCoffee = getAllCategories().get(0);
            Category savedBakery = getAllCategories().get(1);

            saveProduct(new Product(null, "Капучино", 220.0, savedCoffee));
            saveProduct(new Product(null, "Латте", 250.0, savedCoffee));
            saveProduct(new Product(null, "Круассан", 160.0, savedBakery));

            saveCustomer(new Customer(null, "Федосеева Александра", "+79991112233", 50));
            saveCustomer(new Customer(null, "Османова Милана", "+79994445566", 120));

            Customer c1 = getAllCustomers().get(0);
            Product p1 = getAllProducts().get(0);

            saveOrder(new Order(null, c1, "2026-12-12", "NEW"));
            Order o1 = getAllOrders().get(0);

            saveOrderItem(new OrderItem(null, o1, p1, 2));
        } catch (BusinessException ignored) {
        }
    }

    //1. КАТЕГОРИИ
    @Override
    public List<Category> getAllCategories() {
        try (Session s = sessionFactory.openSession()) {
            return s.createQuery("from Category order by id", Category.class).list();
        }
    }
    @Override
    public void saveCategory(Category category) throws BusinessException {
        if (category.getName() == null || category.getName().trim().isEmpty()) {
            throw new BusinessException("Название категории не может быть пустым.");
        }
        try (Session s = sessionFactory.openSession()) {
            Long sameName = s.createQuery(
                            "select count(c) from Category c where lower(c.name) = :name and (:id is null or c.id <> :id)",
                            Long.class)
                    .setParameter("name", category.getName().trim().toLowerCase())
                    .setParameter("id", category.getId())
                    .uniqueResult();
            if (sameName != null && sameName > 0) {
                throw new BusinessException("Категория с таким названием уже существует.");
            }
            Transaction tx = s.beginTransaction();
            s.merge(category);
            tx.commit();
        }
    }

    @Override
    public void deleteCategory(Long id) throws BusinessException {
        try (Session s = sessionFactory.openSession()) {
            Long productCount = s.createQuery(
                            "select count(p) from Product p where p.category.id = :id", Long.class)
                    .setParameter("id", id)
                    .uniqueResult();
            if (productCount != null && productCount > 0) {
                throw new BusinessException("Нельзя удалить категорию: к ней привязано товаров: " + productCount);
            }
            Transaction tx = s.beginTransaction();
            Category c = s.get(Category.class, id);
            if (c != null) s.remove(c);
            tx.commit();
        }
    }

    //2. ТОВАРЫ
    @Override
    public List<Product> getAllProducts() {
        try (Session s = sessionFactory.openSession()) {
            return s.createQuery("from Product order by id", Product.class).list();
        }
    }

    @Override
    public void saveProduct(Product product) throws BusinessException {
        if (product.getName() == null || product.getName().trim().isEmpty()) {
            throw new BusinessException("Название товара не может быть пустым.");
        }
        if (product.getPrice() <= 0) {
            throw new BusinessException("Цена товара должна быть больше 0.");
        }
        if (product.getCategory() == null) {
            throw new BusinessException("Выберите категорию для товара.");
        }
        try (Session s = sessionFactory.openSession()) {
            Transaction tx = s.beginTransaction();
            s.merge(product);
            tx.commit();
        }
    }
    @Override
    public void deleteProduct(Long id) throws BusinessException {
        try (Session s = sessionFactory.openSession()) {
            Long usedInOrders = s.createQuery(
                            "select count(i) from OrderItem i where i.product.id = :id", Long.class)
                    .setParameter("id", id)
                    .uniqueResult();
            if (usedInOrders != null && usedInOrders > 0) {
                throw new BusinessException("Нельзя удалить товар: он уже есть в позициях заказов (" + usedInOrders + " шт.).");
            }
            Transaction tx = s.beginTransaction();
            Product p = s.get(Product.class, id);
            if (p != null) s.remove(p);
            tx.commit();
        }
    }

    //3. КЛИЕНТЫ
    @Override
    public List<Customer> getAllCustomers() {
        try (Session s = sessionFactory.openSession()) {
            return s.createQuery("from Customer order by id", Customer.class).list();
        }
    }

    @Override
    public void saveCustomer(Customer customer) throws BusinessException {
        if (customer.getFullName() == null || customer.getFullName().trim().isEmpty()) {
            throw new BusinessException("Введите ФИО клиента.");
        }
        if (customer.getPhone() == null || customer.getPhone().trim().isEmpty()) {
            throw new BusinessException("Введите телефон клиента.");
        }
        if (customer.getBonusPoints() < 0) {
            throw new BusinessException("Бонусные баллы не могут быть отрицательными.");
        }
        try (Session s = sessionFactory.openSession()) {
            Transaction tx = s.beginTransaction();
            s.merge(customer);
            tx.commit();
        }
    }
    @Override
    public void deleteCustomer(Long id) throws BusinessException {
        try (Session s = sessionFactory.openSession()) {
            Long ordersCount = s.createQuery(
                            "select count(o) from Order o where o.customer.id = :id", Long.class)
                    .setParameter("id", id)
                    .uniqueResult();
            if (ordersCount != null && ordersCount > 0) {
                throw new BusinessException("Нельзя удалить клиента: у него есть заказы (" + ordersCount + " шт.).");
            }
            Transaction tx = s.beginTransaction();
            Customer c = s.get(Customer.class, id);
            if (c != null) s.remove(c);
            tx.commit();
        }
    }

    //4. ЗАКАЗЫ
    @Override
    public List<Order> getAllOrders() {
        try (Session s = sessionFactory.openSession()) {
            return s.createQuery("from Order order by id", Order.class).list();
        }
    }

    @Override
    public void saveOrder(Order order) throws BusinessException {
        if (order.getCustomer() == null) {
            throw new BusinessException("Выберите клиента для заказа.");
        }
        if (order.getOrderDate() == null || order.getOrderDate().trim().isEmpty()) {
            throw new BusinessException("Укажите дату заказа.");
        }
        try (Session s = sessionFactory.openSession()) {
            if (order.getId() != null) {
                Order existing = s.get(Order.class, order.getId());
                if (existing != null && "PAID".equals(existing.getStatus()) && !"PAID".equals(order.getStatus())) {
                    throw new BusinessException("Нельзя изменить статус уже оплаченного заказа (PAID).");
                }
            }
            Transaction tx = s.beginTransaction();
            s.merge(order);
            tx.commit();
        }
    }
    @Override
    public void deleteOrder(Long id) throws BusinessException {
        try (Session s = sessionFactory.openSession()) {
            Order o = s.get(Order.class, id);
            if (o == null) return;
            if ("PAID".equals(o.getStatus())) {
                throw new BusinessException("Нельзя удалить оплаченный заказ (PAID).");
            }
            Long itemsCount = s.createQuery(
                            "select count(i) from OrderItem i where i.order.id = :id", Long.class)
                    .setParameter("id", id)
                    .uniqueResult();
            if (itemsCount != null && itemsCount > 0) {
                throw new BusinessException("Нельзя удалить заказ, пока в нём есть позиции (" + itemsCount + " шт.). Сначала удалите позиции.");
            }
            Transaction tx = s.beginTransaction();
            s.remove(o);
            tx.commit();
        }
    }

    //5. ПОЗИЦИИ ЗАКАЗА
    @Override
    public List<OrderItem> getAllOrderItems() {
        try (Session s = sessionFactory.openSession()) {
            return s.createQuery("from OrderItem order by id", OrderItem.class).list();
        }
    }

    @Override
    public void saveOrderItem(OrderItem item) throws BusinessException {
        if (item.getOrder() == null) {
            throw new BusinessException("Выберите заказ.");
        }
        if (item.getProduct() == null) {
            throw new BusinessException("Выберите товар.");
        }
        if (item.getQuantity() <= 0) {
            throw new BusinessException("Количество товара должно быть больше 0.");
        }
        if ("PAID".equals(item.getOrder().getStatus())) {
            throw new BusinessException("Нельзя изменять состав уже оплаченного заказа (PAID).");
        }
        try (Session s = sessionFactory.openSession()) {
            Transaction tx = s.beginTransaction();
            s.merge(item);
            tx.commit();
        }
    }

    @Override
    public void deleteOrderItem(Long id) throws BusinessException {
        try (Session s = sessionFactory.openSession()) {
            OrderItem item = s.get(OrderItem.class, id);
            if (item == null) return;
            if ("PAID".equals(item.getOrder().getStatus())) {
                throw new BusinessException("Нельзя удалить позицию из оплаченного заказа (PAID).");
            }
            Transaction tx = s.beginTransaction();
            s.remove(item);
            tx.commit();
        }
    }
}