package com.example.attendance.dao;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

import com.example.attendance.dto.User;

public class UserDAO {

    private static final Map<String, User> users = new HashMap<>();

    static {
        users.put("aka", new User("aka", hashPassword("password"), "employee", true));
        users.put("admin1", new User("admin1", hashPassword("adminpass"), "admin", true));
        users.put("employee2", new User("employee2", hashPassword("password"), "employee", true));
    }

    public User findByUsername(String username) {
        return users.get(username);
    }

    public boolean verifyPassword(String username, String password) {
        User user = findByUsername(username);
        return user != null && user.isEnabled() && user.getPassword().equals(hashPassword(password));
    }

    public Collection<User> getAllUsers() {
        return users.values();
    }

    public void addUser(User user) {
        users.put(user.getUsername(), user);
    }

    public void updateUser(User user) {
        users.put(user.getUsername(), user);
    }

    public void deleteUser(String username) {
        users.remove(username);
    }

    public void resetPassword(String username, String newPassword) {
        User user = users.get(username);
        if (user != null) {
            user.setPassword(hashPassword(newPassword));
            users.put(username, user);
        } else {
            System.err.println("resetPassword: ユーザー " + username + " が見つかりません");
        }
    }

    public void toggleUserEnabled(String username, boolean enabled) {
        User user = users.get(username);
        if (user != null) {
            user.setEnabled(enabled);
            users.put(username, user);
        } else {
            System.err.println("toggleUserEnabled: ユーザー " + username + " が見つかりません");
        }
    }

    public static String hashPassword(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hashedBytes = md.digest(password.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : hashedBytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException | java.io.UnsupportedEncodingException e) {
            throw new RuntimeException("パスワードのハッシュ化に失敗しました", e);
        }
    }
}