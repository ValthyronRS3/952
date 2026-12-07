package com.rs.utils.mysql;

public enum DatabaseCredential {
    LOCAL("192.168.0.4", "docker_db", "MJy^_hL+b3ydejY4F$-BR+Cskp8@%qRZ"),
    LIVE("192.168.0.4", "docker_db", "MJy^_hL+b3ydejY4F$-BR+Cskp8@%qRZ"),
    ;

    private final String host;
    private final String user;
    private final String pass;

    DatabaseCredential(final String host, final String user, final String pass) {
        this.host = host;
        this.user = user;
        this.pass = pass;
    }

    public String getHost() {
        return host;
    }

    public String getUser() {
        return user;
    }

    public String getPass() {
        return pass;
    }
}
