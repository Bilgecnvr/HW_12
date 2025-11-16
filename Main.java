package org.example;

import java.sql.*;
import org.jdbi.v3.core.Jdbi;

public class Main {
    public static void main(String[] args) {
        // ---------- Local Docker MySQL (PreparedStatement) ----------
        String localUrl = "jdbc:mysql://localhost:3306/testdb";
        String localUser = "root";
        String localPass = "1234";

        System.out.println("Bağlanılıyor: " + localUrl);
        try (Connection conn = DriverManager.getConnection(localUrl, localUser, localPass)) {
            System.out.println("Local MySQL bağlantısı başarılı.");

            String createTable = "CREATE TABLE IF NOT EXISTS ad_soyad (" +
                                 "id INT AUTO_INCREMENT PRIMARY KEY, " +
                                 "isim VARCHAR(50), " +
                                 "soyisim VARCHAR(50))";
            try (PreparedStatement stmt = conn.prepareStatement(createTable)) {
                stmt.execute();
            }

            String insertSQL = "INSERT INTO ad_soyad (isim, soyisim) VALUES (?, ?)";
            try (PreparedStatement stmt = conn.prepareStatement(insertSQL)) {
                stmt.setString(1, "Ali"); stmt.setString(2, "Veli"); stmt.executeUpdate();
                stmt.setString(1, "Ayşe"); stmt.setString(2, "Yılmaz"); stmt.executeUpdate();
                stmt.setString(1, "Mehmet"); stmt.setString(2, "Kara"); stmt.executeUpdate();
            }

            String selectSQL = "SELECT * FROM ad_soyad";
            try (PreparedStatement stmt = conn.prepareStatement(selectSQL);
                 ResultSet rs = stmt.executeQuery()) {
                System.out.println("=== Local DB Verileri ===");
                while (rs.next()) {
                    System.out.println(rs.getInt("id") + " | " + rs.getString("isim") + " | " + rs.getString("soyisim"));
                }
            }

            String deleteSQL = "DELETE FROM ad_soyad WHERE isim=?";
            try (PreparedStatement stmt = conn.prepareStatement(deleteSQL)) {
                stmt.setString(1, "Ayşe");
                int deleted = stmt.executeUpdate();
                System.out.println(deleted + " kayıt silindi (local).");
            }

            try (PreparedStatement stmt = conn.prepareStatement(selectSQL);
                 ResultSet rs = stmt.executeQuery()) {
                System.out.println("=== Local DB Verileri (silme sonrası) ===");
                while (rs.next()) {
                    System.out.println(rs.getInt("id") + " | " + rs.getString("isim") + " | " + rs.getString("soyisim"));
                }
            }

        } catch (SQLException e) {
            System.err.println("Local DB hatası:"); e.printStackTrace();
        }

        // ---------- Remote DB (JDBI) ----------
        // DEĞİŞTİR: [HOST], [PORT], [DB_NAME], [USERNAME], [PASSWORD] bilgilerini Aiven'den alıp yaz.
        String remoteUrl = "jdbc:mysql://[HOST]:[PORT]/[DB_NAME]";
        String remoteUser = "[USERNAME]";
        String remotePass = "[PASSWORD]";

        System.out.println("Remote JDBC URL: " + remoteUrl);
        Jdbi jdbi = Jdbi.create(remoteUrl, remoteUser, remotePass);

        try {
            jdbi.useHandle(handle -> {
                handle.execute("CREATE TABLE IF NOT EXISTS ad_soyad (" +
                               "id INT AUTO_INCREMENT PRIMARY KEY, " +
                               "isim VARCHAR(50), soyisim VARCHAR(50))");
            });

            jdbi.useHandle(handle -> {
                handle.execute("INSERT INTO ad_soyad (isim, soyisim) VALUES (?, ?)", "Ali", "Veli");
                handle.execute("INSERT INTO ad_soyad (isim, soyisim) VALUES (?, ?)", "Ayşe", "Yılmaz");
                handle.execute("INSERT INTO ad_soyad (isim, soyisim) VALUES (?, ?)", "Mehmet", "Kara");
            });

            jdbi.useHandle(handle -> {
                System.out.println("=== Remote DB Verileri ===");
                handle.createQuery("SELECT * FROM ad_soyad")
                      .mapToMap()
                      .forEach(System.out::println);
            });

            jdbi.useHandle(handle -> {
                int del = handle.execute("DELETE FROM ad_soyad WHERE isim = ?", "Ayşe");
                System.out.println(del + " kayıt silindi (remote).");
            });

            jdbi.useHandle(handle -> {
                System.out.println("=== Remote DB Verileri (silme sonrası) ===");
                handle.createQuery("SELECT * FROM ad_soyad")
                      .mapToMap()
                      .forEach(System.out::println);
            });

        } catch (Exception ex) {
            System.err.println("Remote DB hatası:"); ex.printStackTrace();
        }

        System.out.println("Tüm işlemler tamamlandı."); 
    }
}
