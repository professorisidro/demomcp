package br.com.isiflix.demomcp.storage;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

@Entity
@Table(name = "tbl_connection")
public class ErpConnection {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;
    private String username;
    @Lob
    private String accessToken;
    private long expiresAt;

    protected ErpConnection() {}

    public ErpConnection(String username, String accessToken, long expiresAt) {
        this.username = username;
        this.accessToken = accessToken;
        this.expiresAt = expiresAt;
    }

    public String getId() { return id; }
    public String getUsername() { return username; }
    public String getAccessToken() { return accessToken; }
    public long getExpiresAt() { return expiresAt; }
}