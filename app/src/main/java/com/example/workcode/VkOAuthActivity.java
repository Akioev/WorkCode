package com.example.workcode;

import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

/**
 * Нативный вход в VK Музыку (Direct Auth через oauth.vk.com/token).
 * Возвращает access_token, user_id и user_agent в setResult.
 */
public class VkOAuthActivity extends AppCompatActivity {

    private VkLoginForm form;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_vk_oauth);
        form = new VkLoginForm(this);
        findViewById(R.id.oauthBack).setOnClickListener(v -> finish());
    }
}
