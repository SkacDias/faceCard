package com.br.facecard.models;

import java.io.Serializable;
import java.util.ArrayList;

public class MacucoMatchResponse implements Serializable {
    private String mensagem;
    private int statusCode;
    private ArrayList<String> errors;

    public MacucoMatchResponse(String mensagem, int statusCode, ArrayList<String> errors) {
        this.mensagem = mensagem;
        this.statusCode = statusCode;
        this.errors = errors;
    }

    public String getMensagem() {
        return mensagem;
    }

    public void setMensagem(String mensagem) {
        this.mensagem = mensagem;
    }

    public int getStatusCode() {
        return statusCode;
    }

    public void setStatusCode(int statusCode) {
        this.statusCode = statusCode;
    }

    public ArrayList<String> getErrors() {
        return errors;
    }

    public void setErrors(ArrayList<String> errors) {
        this.errors = errors;
    }

    @Override
    public String toString() {
        return "MacucoMatchResponse{" +
                "mensagem='" + mensagem + '\'' +
                ", statusCode=" + statusCode +
                ", errors=" + errors +
                '}';
    }
}
