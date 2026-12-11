package com.example.workcode;

import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

/** Шторка «Сервисы»: подключение VK Музыки и YouTube Music. */
public class ServicesSheet extends BottomSheetDialogFragment {

    private ServicesVkCard vkCard;
    private ServicesYtCard ytCard;
    private ActivityResultLauncher<Intent> oauthLauncher;
    private ActivityResultLauncher<Intent> ytLauncher;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        oauthLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(), result -> {
                    if (vkCard == null) return;
                    if (result.getResultCode() == android.app.Activity.RESULT_OK) {
                        vkCard.onOAuthResult(result.getData());
                    }
                });
        ytLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(), result -> {
                    if (ytCard == null) return;
                    if (result.getResultCode() == android.app.Activity.RESULT_OK) {
                        ytCard.onAuthResult();
                    }
                });
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.sheet_services, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        VkSessionManager session = new VkSessionManager(requireContext(), listenerOf());
        session.setSheet(this);
        vkCard = new ServicesVkCard(this, session, view, oauthLauncher);
        ytCard = new ServicesYtCard(this, view, listenerOf(), ytLauncher);
    }

    @Override
    public void onDismiss(@NonNull DialogInterface dialog) {
        super.onDismiss(dialog);
        // Подключение могло произойти уже после закрытия шторки.
        ServicesListener listener = listenerOf();
        if (listener != null) listener.onVkSessionChanged();
    }

    /** Перерисовывает карточку после ответа VK. */
    void refreshCard() {
        if (vkCard != null) vkCard.render();
    }

    private ServicesListener listenerOf() {
        Fragment parent = getParentFragment();
        if (parent instanceof ServicesListener) return (ServicesListener) parent;
        if (getActivity() instanceof ServicesListener) return (ServicesListener) getActivity();
        return null;
    }
}
