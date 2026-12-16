package pl.warstwa.app.ui.login;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;

import androidx.lifecycle.ViewModelProvider;

import pl.warstwa.app.common.UiMessage;
import pl.warstwa.app.data.session.SessionManager;
import pl.warstwa.app.databinding.ActivityLoginBinding;
import pl.warstwa.app.ui.common.SecureActivity;
import pl.warstwa.app.ui.common.ViewModelFactory;
import pl.warstwa.app.ui.main.MainActivity;

public final class LoginActivity extends SecureActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (SessionManager.getInstance(this).isLoggedIn()) {
            openMain();
            return;
        }
        ActivityLoginBinding binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        LoginViewModel viewModel = new ViewModelProvider(this, ViewModelFactory.getInstance(getApplication()))
                .get(LoginViewModel.class);

        binding.buttonLogin.setOnClickListener(view ->
                viewModel.login(text(binding.editUsername), text(binding.editPassword)));
        viewModel.busy().observe(this, busy -> {
            binding.progress.setVisibility(busy ? View.VISIBLE : View.GONE);
            binding.buttonLogin.setEnabled(!busy);
        });
        viewModel.messages().observe(this, event -> {
            UiMessage message = event.getContentIfNotHandled();
            if (message != null) {
                binding.textError.setText(message.resolve(this));
                binding.textError.setVisibility(View.VISIBLE);
                binding.editPassword.setText("");
            }
        });
        viewModel.loggedIn().observe(this, event -> {
            if (event.getContentIfNotHandled() != null) {
                openMain();
            }
        });
    }

    private void openMain() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    private static String text(EditText field) {
        return field.getText() == null ? "" : field.getText().toString();
    }
}
