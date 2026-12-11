package com.example.workcode;

import android.content.Intent;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;

/**
 * Нативная форма входа в VK: поля, переключатель клиента, блоки 2FA и капчи,
 * кнопка входа и текст ошибки.
 */
final class VkLoginForm {

    static final String EXTRA_TOKEN = "access_token";
    static final String EXTRA_USER_ID = "user_id";
    static final String EXTRA_USER_AGENT = "user_agent";

    private final AppCompatActivity activity;
    private final VkDirectAuth auth = new VkDirectAuth();

    private final EditText loginInput;
    private final EditText passwordInput;
    private final TextView passwordToggle;
    private final TextView clientKate;
    private final TextView clientAndroid;
    private final View twoFactorBlock;
    private final TextView twoFactorHint;
    private final EditText twoFactorInput;
    private final TextView smsCode;
    private final View captchaBlock;
    private final ImageView captchaImage;
    private final EditText captchaInput;
    private final TextView error;
    private final MaterialButton submit;
    private final View loading;

    private VkClientProfile profile = VkClientProfile.KATE;
    private boolean passwordVisible;
    private boolean busy;

    // Данные последнего ответа VK: нужны для повторной отправки.
    private String validationSid = "";
    private String captchaSid = "";

    VkLoginForm(AppCompatActivity activity) {
        this.activity = activity;
        loginInput = activity.findViewById(R.id.vkLoginInput);
        passwordInput = activity.findViewById(R.id.vkPasswordInput);
        passwordToggle = activity.findViewById(R.id.vkPasswordToggle);
        clientKate = activity.findViewById(R.id.vkClientKate);
        clientAndroid = activity.findViewById(R.id.vkClientAndroid);
        twoFactorBlock = activity.findViewById(R.id.vkTwoFactorBlock);
        twoFactorHint = activity.findViewById(R.id.vkTwoFactorHint);
        twoFactorInput = activity.findViewById(R.id.vkTwoFactorInput);
        smsCode = activity.findViewById(R.id.vkSmsCode);
        captchaBlock = activity.findViewById(R.id.vkCaptchaBlock);
        captchaImage = activity.findViewById(R.id.vkCaptchaImage);
        captchaInput = activity.findViewById(R.id.vkCaptchaInput);
        error = activity.findViewById(R.id.vkError);
        submit = activity.findViewById(R.id.vkSubmit);
        loading = activity.findViewById(R.id.vkLoading);

        passwordToggle.setOnClickListener(v -> togglePassword());
        clientKate.setOnClickListener(v -> selectProfile(VkClientProfile.KATE));
        clientAndroid.setOnClickListener(v -> selectProfile(VkClientProfile.VK_ANDROID));
        smsCode.setOnClickListener(v -> requestSms());
        submit.setOnClickListener(v -> submit());

        styleClients();
    }

    private void togglePassword() {
        passwordVisible = !passwordVisible;
        passwordInput.setInputType(passwordVisible
                ? InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                : InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        passwordInput.setSelection(passwordInput.getText() == null
                ? 0 : passwordInput.getText().length());
        passwordToggle.setText(passwordVisible ? "Скрыть" : "Показать");
        passwordToggle.setTextColor(activity.getColor(
                passwordVisible ? R.color.accent : R.color.text_dim));
    }

    private void selectProfile(VkClientProfile selected) {
        profile = selected;
        styleClients();
    }

    private void styleClients() {
        boolean kate = profile == VkClientProfile.KATE;
        styleChip(clientKate, kate);
        styleChip(clientAndroid, !kate);
    }

    private void styleChip(TextView chip, boolean on) {
        chip.setBackgroundResource(on
                ? R.drawable.chip_bg_active : R.drawable.chip_bg_inactive);
        chip.setTextColor(activity.getColor(
                on ? R.color.on_primary : R.color.text_chip_inactive));
        chip.setTypeface(on
                ? android.graphics.Typeface.DEFAULT_BOLD
                : android.graphics.Typeface.DEFAULT);
    }

    /** Отправляет форму (или код 2FA / капчу, если они уже запрошены). */
    private void submit() {
        if (busy) return;
        String username = text(loginInput);
        String password = text(passwordInput);
        if (username.isEmpty()) {
            showError("Введите телефон или email");
            return;
        }
        if (password.isEmpty() && validationSid.isEmpty()) {
            showError("Введите пароль");
            return;
        }
        String code = twoFactorBlock.getVisibility() == View.VISIBLE ? text(twoFactorInput) : "";
        String captchaKey = captchaBlock.getVisibility() == View.VISIBLE
                ? text(captchaInput) : "";
        if (twoFactorBlock.getVisibility() == View.VISIBLE && code.isEmpty()) {
            showError("Введите код подтверждения");
            return;
        }
        if (captchaBlock.getVisibility() == View.VISIBLE && captchaKey.isEmpty()) {
            showError("Введите символы с картинки");
            return;
        }
        setBusy(true);
        hideError();
        auth.signIn(profile, username, password, code, captchaSid, captchaKey,
                new VkLoginResult(this));
    }

    /** Ответ VK: успех, 2FA, капча или ошибка. */
    void onAuthResult(VkAuthResult result) {
        setBusy(false);
        if (result == null) {
            showError("VK не ответил");
            return;
        }
        if (result.isSuccess()) {
            Intent data = new Intent();
            data.putExtra(EXTRA_TOKEN, result.accessToken);
            data.putExtra(EXTRA_USER_ID, result.userId);
            data.putExtra(EXTRA_USER_AGENT, result.userAgent);
            activity.setResult(AppCompatActivity.RESULT_OK, data);
            activity.finish();
            return;
        }
        if (result.need2fa) {
            validationSid = result.validationSid;
            showTwoFactor(result);
            return;
        }
        if (result.needCaptcha) {
            captchaSid = result.captchaSid;
            showCaptcha(result);
            return;
        }
        showError(result.error.isEmpty() ? "Не удалось войти в VK" : result.error);
    }

    private void showTwoFactor(VkAuthResult result) {
        twoFactorBlock.setVisibility(View.VISIBLE);
        captchaBlock.setVisibility(View.GONE);
        String mask = result.phoneMask;
        twoFactorHint.setText(mask.isEmpty()
                ? "Введите код подтверждения"
                : "Код отправлен на " + mask);
        twoFactorInput.requestFocus();
    }

    private void showCaptcha(VkAuthResult result) {
        captchaBlock.setVisibility(View.VISIBLE);
        twoFactorBlock.setVisibility(View.GONE);
        captchaInput.setText("");
        captchaImage.setImageDrawable(null);
        if (!result.captchaImg.isEmpty()) {
            AlbumArt.loadUrlAsync(result.captchaImg, bitmap -> {
                if (bitmap != null) captchaImage.setImageBitmap(bitmap);
            });
        }
        captchaInput.requestFocus();
    }

    private void requestSms() {
        if (validationSid.isEmpty()) return;
        smsCode.setText("Отправляю…");
        auth.requestSmsCode(validationSid, profile.userAgent(), new VkSmsResult(this));
    }

    void onSmsResult(boolean sent, String message) {
        smsCode.setText(sent ? "Код отправлен" : "Отправить код по SMS");
        if (sent) {
            twoFactorHint.setText(message);
        } else {
            showError(message);
        }
    }

    private void setBusy(boolean value) {
        busy = value;
        submit.setEnabled(!value);
        submit.setText(value ? "Вход…" : "Войти");
        loading.setVisibility(value ? View.VISIBLE : View.GONE);
    }

    private void showError(String message) {
        error.setText(message);
        error.setVisibility(View.VISIBLE);
    }

    private void hideError() {
        error.setVisibility(View.GONE);
    }

    private static String text(EditText input) {
        return input.getText() == null ? "" : input.getText().toString().trim();
    }
}
