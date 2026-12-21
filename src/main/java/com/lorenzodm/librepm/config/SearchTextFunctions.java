package com.lorenzodm.librepm.config;

import com.lorenzodm.librepm.util.TextFold;
import org.hibernate.boot.model.FunctionContributions;
import org.hibernate.boot.model.FunctionContributor;
import org.hibernate.community.dialect.SQLiteDialect;
import org.hibernate.type.StandardBasicTypes;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.stereotype.Component;
import org.springframework.jdbc.datasource.DelegatingDataSource;
import org.sqlite.Function;
import org.sqlite.SQLiteConnection;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * {@code librepm_fold(text)} for queries: on SQLite a function registered on every connection, folding like
 * {@link TextFold}; on other databases {@link TextFold#sql}, their collation already ignoring case and accents.
 * The Hibernate side is found through {@code META-INF/services}; the data source side is a bean post-processor.
 */
@Component
public class SearchTextFunctions implements FunctionContributor, BeanPostProcessor {

    @Override
    public void contributeFunctions(FunctionContributions functions) {
        boolean sqlite = functions.getDialect() instanceof SQLiteDialect;
        functions.getFunctionRegistry().registerPattern(TextFold.SQL_FUNCTION,
                sqlite ? TextFold.SQL_FUNCTION + "(?1)" : TextFold.sql("?1"),
                functions.getTypeConfiguration().getBasicTypeRegistry().resolve(StandardBasicTypes.STRING));
    }

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) {
        return bean instanceof DataSource source && !(bean instanceof Folding) ? new Folding(source) : bean;
    }

    /** Hands out connections with the function in place; each physical SQLite connection gets it once. */
    static final class Folding extends DelegatingDataSource {
        private final Set<SQLiteConnection> ready = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

        Folding(DataSource target) {
            super(target);
        }

        @Override
        public Connection getConnection() throws SQLException {
            return prepare(super.getConnection());
        }

        @Override
        public Connection getConnection(String username, String password) throws SQLException {
            return prepare(super.getConnection(username, password));
        }

        private Connection prepare(Connection connection) throws SQLException {
            if (connection.isWrapperFor(SQLiteConnection.class)) {
                SQLiteConnection sqlite = connection.unwrap(SQLiteConnection.class);
                if (ready.add(sqlite)) Function.create(sqlite, TextFold.SQL_FUNCTION, new FoldFunction());
            }
            return connection;
        }
    }

    private static final class FoldFunction extends Function {
        @Override
        protected void xFunc() throws SQLException {
            String text = value_text(0);
            if (text == null) result();
            else result(TextFold.fold(text));
        }
    }
}
