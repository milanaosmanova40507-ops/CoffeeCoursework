package ru.coursework.client;

import com.caucho.hessian.client.HessianProxyFactory;
import ru.coursework.model.*;
import ru.coursework.server.CoffeeService;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.util.List;

public class ClientApp extends JFrame {
    private final CoffeeService service;

    private final UniversalTableModel<Category> categoryModel = new UniversalTableModel<>(
            new String[]{"ID", "Название категории"},
            c -> new Object[]{c.getId(), c.getName()}
    );

    private final UniversalTableModel<Product> productModel = new UniversalTableModel<>(
            new String[]{"ID", "Название", "Цена (руб.)", "Категория"},
            p -> new Object[]{p.getId(), p.getName(), p.getPrice(), p.getCategory().getName()}
    );

    private final UniversalTableModel<Customer> customerModel = new UniversalTableModel<>(
            new String[]{"ID", "ФИО", "Телефон", "Бонусы"},
            c -> new Object[]{c.getId(), c.getFullName(), c.getPhone(), c.getBonusPoints()}
    );

    private final UniversalTableModel<Order> orderModel = new UniversalTableModel<>(
            new String[]{"ID", "Клиент", "Дата", "Статус"},
            o -> new Object[]{o.getId(), o.getCustomer().getFullName(), o.getOrderDate(), o.getStatus()}
    );

    private final UniversalTableModel<OrderItem> orderItemModel = new UniversalTableModel<>(
            new String[]{"ID", "Заказ", "Товар", "Кол-во", "Сумма"},
            i -> new Object[]{
                    i.getId(),
                    "Заказ №" + i.getOrder().getId() + " (" + i.getOrder().getCustomer().getFullName() + ")",
                    i.getProduct().getName(),
                    i.getQuantity(),
                    i.getProduct().getPrice() * i.getQuantity()
            }
    );

    public ClientApp(CoffeeService service) {
        this.service = service;
        setTitle("Информационная система кофейни (Клиент-Сервер)");
        setSize(850, 520);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("1. Категории", buildCategoryPanel());
        tabs.addTab("2. Товары", buildProductPanel());
        tabs.addTab("3. Клиенты", buildCustomerPanel());
        tabs.addTab("4. Заказы", buildOrderPanel());
        tabs.addTab("5. Позиции заказов", buildOrderItemPanel());

        add(tabs);
        refreshAll();
    }

    private void refreshAll() {
        try {
            categoryModel.setItems(service.getAllCategories());
            productModel.setItems(service.getAllProducts());
            customerModel.setItems(service.getAllCustomers());
            orderModel.setItems(service.getAllOrders());
            orderItemModel.setItems(service.getAllOrderItems());
        } catch (Exception ex) {
            showError("Не удалось связаться с сервером: " + ex.getMessage());
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Ошибка", JOptionPane.ERROR_MESSAGE);
    }

    // Универсальный каркас вкладки: кнопки сверху + таблица по центру
    private <T> JPanel createCrudPanel(UniversalTableModel<T> model,
                                       Runnable onAdd,
                                       java.util.function.Consumer<T> onEdit,
                                       java.util.function.Consumer<T> onDelete) {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JTable table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);

        JButton addBtn = new JButton("Добавить");
        JButton editBtn = new JButton("Редактировать");
        JButton deleteBtn = new JButton("Удалить");
        JButton refreshBtn = new JButton("Обновить");

        addBtn.addActionListener(e -> onAdd.run());

        editBtn.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row < 0) {
                showError("Сначала выберите строку в таблице.");
                return;
            }
            onEdit.accept(model.getItemAt(row));
        });

        deleteBtn.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row < 0) {
                showError("Сначала выберите строку в таблице.");
                return;
            }
            int confirm = JOptionPane.showConfirmDialog(this, "Удалить выбранную запись?", "Подтверждение", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                onDelete.accept(model.getItemAt(row));
            }
        });

        refreshBtn.addActionListener(e -> refreshAll());

        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        topBar.add(addBtn);
        topBar.add(editBtn);
        topBar.add(deleteBtn);
        topBar.add(refreshBtn);

        panel.add(topBar, BorderLayout.NORTH);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        return panel;
    }

    //1. ВКЛАДКА КАТЕГОРИИ
    private JPanel buildCategoryPanel() {
        return createCrudPanel(
                categoryModel,
                () -> showCategoryForm(null),
                this::showCategoryForm,
                c -> {
                    try {
                        service.deleteCategory(c.getId());
                        refreshAll();
                    } catch (BusinessException ex) {
                        showError(ex.getMessage());
                    }
                }
        );
    }

    private void showCategoryForm(Category existing) {
        JTextField nameField = new JTextField(existing != null ? existing.getName() : "", 20);
        JPanel form = new JPanel(new GridLayout(1, 2, 8, 8));
        form.add(new JLabel("Название категории:"));
        form.add(nameField);

        int res = JOptionPane.showConfirmDialog(this, form,
                existing == null ? "Новая категория" : "Редактировать категорию",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res == JOptionPane.OK_OPTION) {
            try {
                service.saveCategory(new Category(existing != null ? existing.getId() : null, nameField.getText().trim()));
                refreshAll();
            } catch (BusinessException ex) {
                showError(ex.getMessage());
            }
        }
    }
    //2. ВКЛАДКА ТОВАРЫ
    private JPanel buildProductPanel() {
        return createCrudPanel(
                productModel,
                () -> showProductForm(null),
                this::showProductForm,
                p -> {
                    try {
                        service.deleteProduct(p.getId());
                        refreshAll();
                    } catch (BusinessException ex) {
                        showError(ex.getMessage());
                    }
                }
        );
    }

    private void showProductForm(Product existing) {
        List<Category> categories = service.getAllCategories();
        if (categories.isEmpty()) {
            showError("Сначала создайте хотя бы одну категорию.");
            return;
        }
        JTextField nameField = new JTextField(existing != null ? existing.getName() : "", 20);
        JTextField priceField = new JTextField(existing != null ? String.valueOf(existing.getPrice()) : "", 20);
        JComboBox<Category> categoryBox = new JComboBox<>(categories.toArray(new Category[0]));
        if (existing != null) categoryBox.setSelectedItem(existing.getCategory());

        JPanel form = new JPanel(new GridLayout(3, 2, 8, 8));
        form.add(new JLabel("Название товара:"));
        form.add(nameField);
        form.add(new JLabel("Цена (руб.):"));
        form.add(priceField);
        form.add(new JLabel("Категория:"));
        form.add(categoryBox);

        int res = JOptionPane.showConfirmDialog(this, form,
                existing == null ? "Новый товар" : "Редактировать товар",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res == JOptionPane.OK_OPTION) {
            try {
                double price = Double.parseDouble(priceField.getText().trim().replace(",", "."));
                service.saveProduct(new Product(
                        existing != null ? existing.getId() : null,
                        nameField.getText().trim(),
                        price,
                        (Category) categoryBox.getSelectedItem()
                ));
                refreshAll();
            } catch (NumberFormatException ex) {
                showError("Цена должна быть числом.");
            } catch (BusinessException ex) {
                showError(ex.getMessage());
            }
        }
    }

    //3. ВКЛАДКА КЛИЕНТЫ
    private JPanel buildCustomerPanel() {
        return createCrudPanel(
                customerModel,
                () -> showCustomerForm(null),
                this::showCustomerForm,
                c -> {
                    try {
                        service.deleteCustomer(c.getId());
                        refreshAll();
                    } catch (BusinessException ex) {
                        showError(ex.getMessage());
                    }
                }
        );
    }

    private void showCustomerForm(Customer existing) {
        JTextField nameField = new JTextField(existing != null ? existing.getFullName() : "", 20);
        JTextField phoneField = new JTextField(existing != null ? existing.getPhone() : "", 20);
        JTextField bonusField = new JTextField(existing != null ? String.valueOf(existing.getBonusPoints()) : "0", 20);

        JPanel form = new JPanel(new GridLayout(3, 2, 8, 8));
        form.add(new JLabel("ФИО клиента:"));
        form.add(nameField);
        form.add(new JLabel("Телефон:"));
        form.add(phoneField);
        form.add(new JLabel("Бонусные баллы:"));
        form.add(bonusField);

        int res = JOptionPane.showConfirmDialog(this, form,
                existing == null ? "Новый клиент" : "Редактировать клиента",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res == JOptionPane.OK_OPTION) {
            try {
                int bonus = Integer.parseInt(bonusField.getText().trim());
                service.saveCustomer(new Customer(
                        existing != null ? existing.getId() : null,
                        nameField.getText().trim(),
                        phoneField.getText().trim(),
                        bonus
                ));
                refreshAll();
            } catch (NumberFormatException ex) {
                showError("Бонусы должны быть целым числом.");
            } catch (BusinessException ex) {
                showError(ex.getMessage());
            }
        }
    }

    //4. ВКЛАДКА ЗАКАЗЫ
    private JPanel buildOrderPanel() {
        return createCrudPanel(
                orderModel,
                () -> showOrderForm(null),
                this::showOrderForm,
                o -> {
                    try {
                        service.deleteOrder(o.getId());
                        refreshAll();
                    } catch (BusinessException ex) {
                        showError(ex.getMessage());
                    }
                }
        );
    }
    private void showOrderForm(Order existing) {
        List<Customer> customers = service.getAllCustomers();
        if (customers.isEmpty()) {
            showError("Сначала добавьте хотя бы одного клиента.");
            return;
        }
        JComboBox<Customer> customerBox = new JComboBox<>(customers.toArray(new Customer[0]));
        if (existing != null) customerBox.setSelectedItem(existing.getCustomer());

        JTextField dateField = new JTextField(existing != null ? existing.getOrderDate() : LocalDate.now().toString(), 20);
        JComboBox<String> statusBox = new JComboBox<>(new String[]{"NEW", "PAID", "CANCELLED"});
        if (existing != null) statusBox.setSelectedItem(existing.getStatus());

        JPanel form = new JPanel(new GridLayout(3, 2, 8, 8));
        form.add(new JLabel("Клиент:"));
        form.add(customerBox);
        form.add(new JLabel("Дата (ГГГГ-ММ-ДД):"));
        form.add(dateField);
        form.add(new JLabel("Статус:"));
        form.add(statusBox);

        int res = JOptionPane.showConfirmDialog(this, form,
                existing == null ? "Новый заказ" : "Редактировать заказ",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res == JOptionPane.OK_OPTION) {
            try {
                service.saveOrder(new Order(
                        existing != null ? existing.getId() : null,
                        (Customer) customerBox.getSelectedItem(),
                        dateField.getText().trim(),
                        (String) statusBox.getSelectedItem()
                ));
                refreshAll();
            } catch (BusinessException ex) {
                showError(ex.getMessage());
            }
        }
    }

    //5. ВКЛАДКА ПОЗИЦИИ ЗАКАЗА
    private JPanel buildOrderItemPanel() {
        return createCrudPanel(
                orderItemModel,
                () -> showOrderItemForm(null),
                this::showOrderItemForm,
                i -> {
                    try {
                        service.deleteOrderItem(i.getId());
                        refreshAll();
                    } catch (BusinessException ex) {
                        showError(ex.getMessage());
                    }
                }
        );
    }

    private void showOrderItemForm(OrderItem existing) {
        List<Order> orders = service.getAllOrders();
        List<Product> products = service.getAllProducts();
        if (orders.isEmpty() || products.isEmpty()) {
            showError("Нужны хотя бы один заказ и один товар.");
            return;
        }
        JComboBox<Order> orderBox = new JComboBox<>(orders.toArray(new Order[0]));
        if (existing != null) orderBox.setSelectedItem(existing.getOrder());

        JComboBox<Product> productBox = new JComboBox<>(products.toArray(new Product[0]));
        if (existing != null) productBox.setSelectedItem(existing.getProduct());

        JTextField qtyField = new JTextField(existing != null ? String.valueOf(existing.getQuantity()) : "1", 20);
        JPanel form = new JPanel(new GridLayout(3, 2, 8, 8));
        form.add(new JLabel("Заказ:"));
        form.add(orderBox);
        form.add(new JLabel("Товар:"));
        form.add(productBox);
        form.add(new JLabel("Количество:"));
        form.add(qtyField);

        int res = JOptionPane.showConfirmDialog(this, form,
                existing == null ? "Новая позиция" : "Редактировать позицию",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res == JOptionPane.OK_OPTION) {
            try {
                int qty = Integer.parseInt(qtyField.getText().trim());
                service.saveOrderItem(new OrderItem(
                        existing != null ? existing.getId() : null,
                        (Order) orderBox.getSelectedItem(),
                        (Product) productBox.getSelectedItem(),
                        qty
                ));
                refreshAll();
            } catch (NumberFormatException ex) {
                showError("Количество должно быть целым числом.");
            } catch (BusinessException ex) {
                showError(ex.getMessage());
            }
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                HessianProxyFactory factory = new HessianProxyFactory();
                CoffeeService service = (CoffeeService) factory.create(
                        CoffeeService.class,
                        "http://localhost:8080/coffee"
                );
                new ClientApp(service).setVisible(true);
            } catch (Exception e) {
                JOptionPane.showMessageDialog(null,
                        "Сначала запустите ServerApp! Ошибка: " + e.getMessage(),
                        "Нет связи с сервером",
                        JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}