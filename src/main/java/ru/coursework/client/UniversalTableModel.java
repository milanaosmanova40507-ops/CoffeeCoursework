package ru.coursework.client;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public class UniversalTableModel<T> extends AbstractTableModel {
    private final String[] columns;
    private final Function<T, Object[]> rowMapper;
    private List<T> items = new ArrayList<>();

    public UniversalTableModel(String[] columns, Function<T, Object[]> rowMapper) {
        this.columns = columns;
        this.rowMapper = rowMapper;
    }

    public void setItems(List<T> items) {
        this.items = items;
        fireTableDataChanged();
    }

    public T getItemAt(int row) {
        return items.get(row);
    }

    @Override
    public int getRowCount() { return items.size(); }

    @Override
    public int getColumnCount() { return columns.length; }

    @Override
    public String getColumnName(int column) { return columns[column]; }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        return rowMapper.apply(items.get(rowIndex))[columnIndex];
    }
}