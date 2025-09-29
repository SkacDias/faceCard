package com.br.facecard;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

public class ProgressDialog {
    private AlertDialog dialog;
    private TextView txtMessage;
    private Button btnAction;
    private ProgressBar progressBar;

    interface ActionListener{
        public void onClick();
    }

    public ProgressDialog(Context context) {
        AlertDialog.Builder builder = new AlertDialog.Builder(context);

        LayoutInflater inflater = LayoutInflater.from(context);
        View view = inflater.inflate(R.layout.progress_dialog, null);

        txtMessage = view.findViewById(R.id.tvMessage);
        progressBar = view.findViewById(R.id.dialogProgressBar);
        btnAction = view.findViewById(R.id.btAction);

        builder.setView(view);
        builder.setCancelable(false);

        dialog = builder.create();
    }

    public void show(String message) {
        txtMessage.setText(message);
        dialog.show();
    }

    public void dismiss() {
        if (dialog != null && dialog.isShowing()) {
            dialog.dismiss();
        }
    }

    public void setMessage(String message) {
        if (txtMessage != null) {
            txtMessage.setText(message);
        }
    }

    public void resultMode(ActionListener listener){
        progressBar.setVisibility(View.GONE);
        btnAction.setVisibility(View.VISIBLE);
        btnAction.setText("Fechar");
        btnAction.setOnClickListener(v -> {
            dialog.dismiss();
            listener.onClick();
        });
    }

    public boolean isShowing() {
        return dialog != null && dialog.isShowing();
    }
}