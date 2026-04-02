package com.baileybakery.util;

import com.baileybakery.model.Order;
import org.springframework.jdbc.core.RowMapper;
import java.sql.ResultSet;
import java.sql.SQLException;

public class OrderRowMapper implements RowMapper<Order> {

    @Override
    public Order mapRow(ResultSet rs, int rowNum) throws SQLException {
        Order order = new Order();
        order.setId(rs.getLong("id"));
        order.setUserId(rs.getLong("user_id"));
        order.setRecipeId(rs.getLong("recipe_id"));
        order.setQuantity(rs.getInt("quantity"));
        order.setTotal(rs.getDouble("total"));
        order.setStatus(rs.getString("status"));
        order.setCustomerName(rs.getString("customer_name"));
        return order;
    }
}
