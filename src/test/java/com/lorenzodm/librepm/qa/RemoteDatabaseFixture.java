package com.lorenzodm.librepm.qa;

import ch.vorburger.mariadb4j.DB;
import ch.vorburger.mariadb4j.DBConfigurationBuilder;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.Map;

/** Real, isolated MariaDB server for desktop tests. Stdin ownership controls its lifetime. */
public final class RemoteDatabaseFixture {
    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]);
        Files.createDirectories(root);
        var configuration = DBConfigurationBuilder.newBuilder().setPort(0).addArg("--bind-address=127.0.0.1").addArg("--skip-ssl")
                .setBaseDir(root.resolve("base").toFile()).setDataDir(root.resolve("data").toFile());
        DB database = DB.newEmbeddedDB(configuration.build());
        Runtime.getRuntime().addShutdownHook(new Thread(() -> { try { database.stop(); } catch (Exception ignored) {} }));
        database.start();
        String password = "qa-remote-password-482";
        try (var connection = DriverManager.getConnection(configuration.getURL("mysql"), "root", "");
             var statement = connection.createStatement()) {
            for (String schema : new String[]{"librepm_shared", "librepm_foreign", "librepm_other"}) statement.execute("CREATE DATABASE " + schema);
            statement.execute("CREATE TABLE librepm_foreign.foreign_record (id INT PRIMARY KEY, content VARCHAR(50))");
            statement.execute("INSERT INTO librepm_foreign.foreign_record VALUES (1, 'preserve foreign data')");
            statement.execute("FLUSH PRIVILEGES");
            for (String host : new String[]{"%", "localhost"}) {
                statement.execute("CREATE USER 'librepm_qa'@'" + host + "' IDENTIFIED BY '" + password + "'");
                for (String schema : new String[]{"librepm_shared", "librepm_foreign", "librepm_other"})
                    statement.execute("GRANT ALL ON " + schema + ".* TO 'librepm_qa'@'" + host + "'");
                statement.execute("GRANT SELECT ON mysql.event TO 'librepm_qa'@'" + host + "'");
            }
        }
        try (var connection = DriverManager.getConnection(configuration.getURL("librepm_shared"), "librepm_qa", password)) {
            if (!connection.isValid(2)) throw new IllegalStateException("Fixture account unavailable");
        }
        new ObjectMapper().writeValue(root.resolve("ready.tmp").toFile(), Map.of("port", configuration.getPort(), "password", password, "username", "librepm_qa"));
        Files.move(root.resolve("ready.tmp"), root.resolve("ready.json"), java.nio.file.StandardCopyOption.ATOMIC_MOVE);
        try { while (System.in.read() != -1) { /* Parent owns stdin. */ } }
        finally { database.stop(); }
    }
}
