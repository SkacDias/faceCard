package com.br.facecard.models;

import java.io.Serializable;
import java.util.Date;

public class MacucoAuthResponse implements Serializable {
    private String token;
    private String  expiration;

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getExpiration() {
        return expiration;
    }

    public void setExpiration(String expiration) {
        this.expiration = expiration;
    }

    @Override
    public String toString() {
        return "MacucoAuthResponse{" +
                "token='" + token + '\'' +
                ", expiration=" + expiration +
                '}';
    }
}
