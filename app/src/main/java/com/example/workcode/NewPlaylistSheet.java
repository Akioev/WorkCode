package com.example.workcode;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.widget.EditText;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;

/** Шторка создания плейлиста, переиспользуемая вне CollectionFragment. */
final class NewPlaylistSheet {

    interface OnCreate {
        void onCreate(String name);
    }

    private final Context context;
    private final OnCreate callback;

    NewPlaylistSheet(Context context, OnCreate callback) {
        this.context = context;
        this.callback = callback;
    }

    void show() {
        BottomSheetDialog sheet = new BottomSheetDialog(context);
        View content = LayoutInflater.from(context).inflate(R.layout.sheet_new_playlist, null);
        sheet.setContentView(content);

        EditText input = content.findViewById(R.id.playlistName);
        MaterialButton cancel = content.findViewById(R.id.cancel);
        MaterialButton create = content.findViewById(R.id.create);

        final Runnable submit = () -> {
            String name = input.getText() == null ? "" : input.getText().toString().trim();
            if (name.isEmpty()) {
                input.setError("Введите название");
                return;
            }
            sheet.dismiss();
            callback.onCreate(name);
        };
        create.setOnClickListener(v -> submit.run());
        cancel.setOnClickListener(v -> sheet.dismiss());
        input.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_DONE) {
                submit.run();
                return true;
            }
            return false;
        });

        input.requestFocus();
        sheet.show();
        if (sheet.getWindow() != null) {
            sheet.getWindow().setSoftInputMode(
                    WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        input.post(input::requestFocus);
    }
}
