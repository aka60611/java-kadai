package com.example.attendance.dto;

public class User {
	private String username;
	private String password;
	private String role;
	private boolean enabled;

	// コンストラクタ（有効フラグなし：デフォルトで有効）
	public User(String username, String password, String role) {
		this(username, password, role, true);
	}

	// コンストラクタ（全フィールド）
	public User(String username, String password, String role, boolean enabled) {
		this.username = username;
		this.password = password;
		this.role = role;
		this.enabled = enabled;
	}

	// Getter
	public String getUsername() {
		return username;
	}

	public String getPassword() {
		return password;
	}

	public String getRole() {
		return role;
	}

	public boolean isEnabled() {
		return enabled;
	}

	// Setter
	public void setPassword(String password) {
		this.password = password;
	}

	public void setEnabled(boolean enabled) {
		this.enabled = enabled;
	}

	public void setRole(String role) {
		this.role = role;
	}
}