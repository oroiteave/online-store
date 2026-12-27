package com.magicbaits.persistence.utils;

import java.sql.Connection;
import java.sql.SQLException;

import javax.sql.DataSource;

import org.springframework.jdbc.datasource.TransactionAwareDataSourceProxy;

import org.springframework.stereotype.Component;

@Component
public class DBUtils {
	
	private final DataSource dataSource;
	
	public DBUtils(DataSource dataSource) {
        // Las conexiones participan en la transaccion abierta con @Transactional
        this.dataSource = new TransactionAwareDataSourceProxy(dataSource);
    }

    public Connection getConnection() throws SQLException {
        return dataSource.getConnection();
    }
}
