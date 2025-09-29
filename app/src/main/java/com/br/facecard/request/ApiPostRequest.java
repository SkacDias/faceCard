package com.br.facecard.request;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import com.br.facecard.R;
import com.br.facecard.models.MacucoAuthResponse;
import com.google.gson.Gson;

import java.io.IOException;
import java.io.Serializable;
import java.time.Instant;
import java.time.format.DateTimeParseException;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.Headers;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class ApiPostRequest<T extends Serializable> {

    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");
    private final OkHttpClient httpClient = new OkHttpClient();
    private final Gson gson;

    public ApiPostRequest() {
        this.gson = new Gson();
    }

    public static boolean isTokenValid(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(context.getString(R.string.pref_key), Context.MODE_PRIVATE);
        String rawJson = prefs.getString("pref_api_token", null);

        if (rawJson == null) {
            return false;
        }

        try {
            MacucoAuthResponse auth = new Gson().fromJson(rawJson, MacucoAuthResponse.class);

            if (auth.getToken() == null || auth.getToken().isEmpty()) {
                return false;
            }

            if (auth.getExpiration() != null) {
                Instant expiration = Instant.parse(auth.getExpiration());
                Instant now = Instant.now();

                return expiration.isAfter(now);
            }

            return false;
        } catch (DateTimeParseException e) {
            e.printStackTrace();
            return false;
        }
    }

    public void post(String url, Object bodyObject, Class<T> responseType, ApiListener<T> listener) {
        String jsonBody = gson.toJson(bodyObject);
        RequestBody body = RequestBody.create(jsonBody, JSON);

        Request request = new Request.Builder()
                .url(url)
                .post(body)
                .build();

        httpClient.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                if (listener != null) {
                    listener.onError(e);
                }
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                String respostaJson = response.body().string();

                try {
                    T resposta = gson.fromJson(respostaJson, responseType);

                    if (listener != null) {
                        listener.onSuccess(resposta, respostaJson);
                    }

                } catch (Exception e) {
                    if (listener != null) {
                        listener.onError(e);
                    }
                }
            }
        });
    }

    public void post(String url, Headers headers, String bodyObject, Class<T> responseType, ApiListener<T> listener) {
        RequestBody body = RequestBody.create("{ \"request\": \"" + bodyObject + "\" }", JSON);

        Request request = new Request.Builder()
                .url(url)
                .headers(headers)
                .post(body)
                .build();

        httpClient.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                if (listener != null) {
                    listener.onError(e);
                }
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                String respostaJson = response.body().string();

                try {
                    T resposta = gson.fromJson(respostaJson, responseType);

                    if (listener != null) {
                        listener.onSuccess(resposta, respostaJson);
                    }

                } catch (Exception e) {
                    if (listener != null) {
                        listener.onError(e);
                    }
                }
            }
        });
    }

    public interface ApiListener<T> {
        void onSuccess(T responseObject, String rawJson);

        void onError(Exception e);
    }
}
