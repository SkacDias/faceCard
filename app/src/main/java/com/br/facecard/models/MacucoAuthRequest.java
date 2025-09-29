package com.br.facecard.models;

import android.app.Activity;

import com.br.facecard.R;
import com.google.gson.Gson;

public class MacucoAuthRequest {
    private String username;
    private String password;
    private String token;

    public MacucoAuthRequest(String username, String password, String token) {
        this.username = username;
        this.password = password;
        this.token = token;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String buildJsonByStrings(Activity activity){
        setUsername(activity.getString(R.string.macucp_api_user));
        setPassword(activity.getString(R.string.macuco_api_password));
        setToken(activity.getString(R.string.macuco_api_key));
        return new Gson().toJson(this);
    }

    @Override
    public String toString() {
        return "MacucoAuth{" +
                "username='" + username + '\'' +
                ", password='" + password + '\'' +
                ", token='" + token + '\'' +
                '}';
    }
}
